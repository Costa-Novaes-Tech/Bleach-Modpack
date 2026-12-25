package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.StoryToastS2C;
import com.bleachmod.common.quest.BondFights;
import com.bleachmod.common.quest.CampaignActivities;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.quest.ZanpakutoQuestline;
import com.bleachmod.common.technique.TechniqueProgression;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.dialogue.ConversationService;
import com.bleachmod.server.world.BleachDimensions;
import com.bleachmod.server.world.DangaiPassageService;
import com.bleachmod.server.world.InnerWorldService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * B4: the world side of the Zanpakuto questline. The spirit waits for its Shinigami inside the Inner World and speaks in
 * the conversation box, line by line; outside, Hollow blows and deaths feed {@link BondFights}. The spirit is only an
 * entity placed here: the scenery of each world belongs to whoever builds it.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class ZanpakutoQuestEvents {
    public static final int VOICE_LINES = 5;
    /** The line that leaves a silence for the player to answer. */
    private static final int ASKED_LINE = 4;
    /** A held or doubled click does not skip lines. */
    private static final int CLICK_TICKS = 15;
    private static final double AHEAD = 3.5;

    private static final Map<UUID, ZanpakutoSpiritEntity> SPIRITS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LINE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CLICKED = new ConcurrentHashMap<>();

    private ZanpakutoQuestEvents() {}

    public static ZanpakutoSpiritEntity spirit(ServerPlayer player) { return SPIRITS.get(player.getUUID()); }

    public static void forget(ServerPlayer player) {
        var spirit = SPIRITS.remove(player.getUUID());
        if (spirit != null) {
            spirit.discard();
            ConversationService.forget(player);
        }
        LINE.remove(player.getUUID());
        CLICKED.remove(player.getUUID());
    }

    // ---- the spirit ----

    /** The sword whose world the player is visiting, when its spirit has something to do with them. */
    private static String visiting(ServerPlayer player, PlayerData data) {
        if (!data.getInnerWorld().inside() || !BleachDimensions.isInnerWorld(player.level().dimension())) return null;
        for (String identity : new String[] {"senbonzakura", "benihime"})
            if (player.level().dimension() == InnerWorldService.dimensionOf(identity)
                    && data.getPlayerQuestData().getStatus(ZanpakutoQuestline.voiceKey(identity)) != QuestStatus.NOT_STARTED)
                return identity;
        return null;
    }

    /** Puts the spirit in the visitor's place and takes it away when they leave. */
    public static void attend(ServerPlayer player, PlayerData data) {
        String identity = player.isAlive() ? visiting(player, data) : null;
        if (identity == null) {
            forget(player);
            return;
        }
        var spirit = SPIRITS.get(player.getUUID());
        if (spirit != null && spirit.isAlive() && spirit.level() == player.level()) return;
        ServerLevel level = player.serverLevel();
        var type = "benihime".equals(identity) ? ModEntities.SPIRIT_BENIHIME.get() : ModEntities.SPIRIT_SENBONZAKURA.get();
        var made = type.create(level);
        if (made == null) return;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        BlockPos ahead = BlockPos.containing(player.getX() - Mth.sin(yaw) * AHEAD, player.getY(), player.getZ() + Mth.cos(yaw) * AHEAD);
        level.getChunk(ahead);
        var spot = DangaiPassageService.findSafe(ahead, 0, 4, 3, 6, pos -> CampaignActivities.safeArrival(player, level, pos))
                .orElse(player.blockPosition());
        float back = player.getYRot() + 180;
        made.moveTo(spot.getX() + .5, spot.getY(), spot.getZ() + .5, back, 0);
        made.setYHeadRot(back);
        made.setYBodyRot(back);
        if (level.addFreshEntity(made)) SPIRITS.put(player.getUUID(), made);
    }

    /** The spirit was spoken to: the next line of the conversation. False when it has nothing to say to this player. */
    public static boolean speak(ServerPlayer player, PlayerData data, String identity, long now) {
        Long last = CLICKED.get(player.getUUID());
        if (last != null && now - last < CLICK_TICKS) return true;
        var quests = data.getPlayerQuestData();
        String voice = ZanpakutoQuestline.voiceKey(identity), bond = ZanpakutoQuestline.bondKey(identity);
        String base = "dialog.bleachmod.zanpakuto." + identity + ".";
        if (quests.getStatus(voice) == QuestStatus.NOT_STARTED) return false;
        CLICKED.put(player.getUUID(), now);
        if (quests.isAccepted(voice)) {
            voice(player, data, identity);
            return true;
        }
        if (quests.isCompleted(bond)) say(player, identity, Component.translatable(base + "done"));
        else if (data.getCharacter().getMastery("zanpakuto", "sealed") < TechniqueProgression.SHIKAI_MASTERY)
            say(player, identity, Component.translatable(base + "mastery"));
        else {
            var progress = quests.getProgress(bond);
            say(player, identity, Component.translatable(base + "waiting",
                    (progress == null ? 0 : progress.getObjectiveProgress(0)) + "/" + ZanpakutoQuestline.FIGHTS));
        }
        return true;
    }

    /** The next line of the first conversation. Its last line is the end of the mission. */
    private static void voice(ServerPlayer player, PlayerData data, String identity) {
        String voice = ZanpakutoQuestline.voiceKey(identity), base = "dialog.bleachmod.zanpakuto." + identity + ".";
        if (!data.getPlayerQuestData().isAccepted(voice)) return;
        int line = LINE.merge(player.getUUID(), 1, Integer::sum);
        Component text = Component.translatable(base + "voice." + line);
        Runnable next = () -> voice(player, data, identity);
        if (line == ASKED_LINE) {
            say(player, identity, text, List.of(
                    new ConversationService.Reply(Component.translatable("dialog.bleachmod.zanpakuto.ask.want"), next),
                    new ConversationService.Reply(Component.translatable("dialog.bleachmod.zanpakuto.ask.name"),
                            () -> say(player, identity, Component.translatable(base + "voice.name"), List.of(), next))), null);
            return;
        }
        if (line < VOICE_LINES) {
            say(player, identity, text, List.of(), next);
            return;
        }
        say(player, identity, text);
        LINE.remove(player.getUUID());
        ZanpakutoQuestline.advance(player, data, voice);
        startNext(player, data);
    }

    private static void say(ServerPlayer player, String identity, Component text) { say(player, identity, text, List.of(), null); }

    /** The name has not reached the player yet: the speaker is unnamed. */
    private static void say(ServerPlayer player, String identity, Component text, List<ConversationService.Reply> replies, Runnable next) {
        var spirit = SPIRITS.get(player.getUUID());
        if (spirit != null) ConversationService.say(player, spirit, Component.translatable("dialog.bleachmod.zanpakuto.unheard"),
                text, replies, next);
    }

    /** Accepts whatever mission of the sword comes next and tells the player. */
    public static void startNext(ServerPlayer player, PlayerData data) {
        String accepted = ZanpakutoQuestline.ensure(data);
        if (accepted == null) return;
        NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.START, accepted, -1, 0, 0), player);
        SyncHelper.progression(player);
    }

    @SubscribeEvent
    public static void talk(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getTarget() instanceof ZanpakutoSpiritEntity spirit) || SPIRITS.get(player.getUUID()) != spirit) return;
        PlayerCapability.get(player).ifPresent(data -> {
            String identity = spirit.isBenihime() ? "benihime" : "senbonzakura";
            if (!speak(player, data, identity, player.server.overworld().getGameTime())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        });
    }

    // ---- the fights ----

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void blow(LivingDamageEvent event) {
        if (event.getAmount() <= 0) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerCapability.get(player).ifPresent(data ->
                    BondFights.hurt(player, data, event.getSource().getEntity(), player.server.overworld().getGameTime()));
        } else if (event.getEntity() instanceof HollowEntity hollow && event.getSource().getEntity() instanceof ServerPlayer player) {
            PlayerCapability.get(player).ifPresent(data ->
                    BondFights.struck(player, data, hollow, player.server.overworld().getGameTime()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BondFights.abandon(player, true);
        } else if (event.getEntity() instanceof HollowEntity hollow && hollow.level() instanceof ServerLevel level) {
            // Everyone fighting it, whoever struck last.
            for (ServerPlayer player : level.players())
                PlayerCapability.get(player).ifPresent(data -> BondFights.died(player, data, hollow,
                        event.getSource().getEntity(), level.getServer().overworld().getGameTime()));
        }
    }

    // ---- upkeep ----

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer || player.tickCount % 10 != 3) return;
        PlayerCapability.get(player).ifPresent(data -> {
            if (!data.getStatus().hasCreatedCharacter()) return;
            startNext(player, data);
            attend(player, data);
            BondFights.tick(player, data, player.server.overworld().getGameTime());
        });
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            forget(player);
            BondFights.forget(player);
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        SPIRITS.clear();
        LINE.clear();
        CLICKED.clear();
        BondFights.clear();
    }
}
