package com.bleachmod.common.quest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.network.s2c.SphereStateS2C;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.server.events.QuestNavigationEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Practice with the cannon orb: the force follows the player's use of the item, near their own Kukaku. Nothing here
 * can fail the mission; leaving, releasing or bursting only loses the force and the count.
 */
public final class CannonSphere {
    /** Ticks between the force updates sent to the player and to those who see them. */
    public static final int SYNC_TICKS = 4;
    private static final int BURST_COOLDOWN = 20;

    private static final class State {
        double force;
        int held, full, age;
        boolean far, ready;
        int required, low, high;
    }

    /** What the server holds for one player's orb right now. */
    public record Reading(double force, int held) {}

    private static final Map<MinecraftServer, Map<UUID, State>> ACTIVE = new WeakHashMap<>();

    private CannonSphere() {}

    // ---- the item ----

    public static boolean isSphere(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.REISHUKAKU.get());
    }

    /** True when the orb is in the inventory or on the cursor. */
    public static boolean carries(ServerPlayer player) {
        return isSphere(player.containerMenu.getCarried()) || carries(player.getInventory());
    }

    public static boolean carries(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) if (isSphere(inventory.getItem(i))) return true;
        return false;
    }

    /** Hands the orb over (to the hand when it is free). False with a full inventory. */
    static boolean give(ServerPlayer player, QuestProgress progress, CampaignSites.Cannon cannon) {
        if (!carries(player)) {
            Inventory inventory = player.getInventory();
            var stack = new ItemStack(ModItems.REISHUKAKU.get());
            if (inventory.getSelected().isEmpty()) inventory.setItem(inventory.selected, stack);
            else if (inventory.getFreeSlot() >= 0) inventory.setItem(inventory.getFreeSlot(), stack);
            else {
                ActionFeedbackS2C.refuse(player, Component.translatable("screen.bleachmod.npc_talk.reason.no_room"));
                return false;
            }
            player.inventoryMenu.broadcastChanges();
        }
        progress.setSphereGauge(new QuestProgress.SphereGauge(0, cannon.low(), cannon.high(), 0, cannon.holdTicks()));
        SyncHelper.progression(player);
        return true;
    }

    /** One orb while the mission runs, none otherwise: covers commands, creative copies and the end of the mission. */
    static void reconcile(ServerPlayer player, PlayerData data) {
        var progress = data.getPlayerQuestData().getProgress(CampaignMission.Activity.CANNON.key());
        boolean allowed = progress != null && progress.getStatus() == QuestStatus.ACCEPTED;
        boolean kept = false, changed = false;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!isSphere(stack)) continue;
            if (allowed && !kept) {
                kept = true;
                if (stack.getCount() > 1) { stack.setCount(1); changed = true; }
            } else {
                inventory.setItem(i, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (isSphere(player.containerMenu.getCarried()) && (!allowed || kept)) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            changed = true;
        }
        if (changed) player.containerMenu.broadcastChanges();
    }

    // ---- the training ----

    private record Context(Quest quest, QuestProgress progress, CampaignSites.Cannon cannon, int stage) {}

    private static Context context(ServerPlayer player, PlayerData data) {
        String key = CampaignMission.Activity.CANNON.key();
        var quest = QuestRegistry.getQuest(key);
        var progress = data.getPlayerQuestData().getProgress(key);
        if (quest == null || progress == null || progress.getStatus() != QuestStatus.ACCEPTED || !progress.matchesDefinition(quest)
                || CampaignMission.Activity.forQuest(quest) != CampaignMission.Activity.CANNON
                || StoryQuestService.pendingReason(quest) != null
                || !(QuestRegistry.campaignSite(key) instanceof CampaignSites.Cannon cannon)
                || !player.isAlive() || player.isSpectator() || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())
                || progress.getQuestGiverUuid() == null
                || !quest.getStory().dimension().equals(player.level().dimension().location())
                || !(player.serverLevel().getEntity(progress.getQuestGiverUuid()) instanceof QuestNpcEntity npc) || !npc.isAlive()
                || !CampaignMission.isBoundGiver(quest, progress, npc)
                || npc.blockPosition().distToCenterSqr(player.position()) > cannon.arenaRadius() * cannon.arenaRadius())
            return null;
        return new Context(quest, progress, cannon, CampaignMission.stage(quest, progress));
    }

    private static State state(ServerPlayer player) {
        var world = ACTIVE.get(player.server);
        return world == null ? null : world.get(player.getUUID());
    }

    public static Reading reading(ServerPlayer player) {
        var state = state(player);
        return state == null ? new Reading(0, 0) : new Reading(state.force, state.held);
    }

    /** Every server tick of every player. */
    static void tick(ServerPlayer player) {
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter()) return;
        reconcile(player, data);
        boolean using = player.isUsingItem() && isSphere(player.getUseItem());
        State state = state(player);
        if (state == null) {
            if (!using) return;
            state = new State();
            ACTIVE.computeIfAbsent(player.server, ignored -> new HashMap<>()).put(player.getUUID(), state);
        }
        var context = context(player, data);
        if (context == null || context.stage() >= context.quest().getObjectives().size()) {
            if (using && !state.far) {
                player.displayClientMessage(Component.translatable("hud.bleachmod.campaign.sphere_far"), true);
                state.far = true;
            }
            if (state.force > 0) {
                reset(player, state);
                send(player, state, 0);
            }
            if (!using) drop(player);
            return;
        }
        state.far = false;
        var cannon = context.cannon();
        state.required = cannon.holdTicks();
        state.low = cannon.low();
        state.high = cannon.high();
        state.ready = context.stage() > 0;
        double before = state.force;
        state.force = using ? Math.min(100, state.force + cannon.risePerSecond() / 20.0)
                : Math.max(0, state.force - cannon.fallPerSecond() / 20.0);
        boolean inBand = state.force >= cannon.low() - 1e-6 && state.force <= cannon.high() + 1e-6;
        state.held = !state.ready && inBand ? state.held + 1 : 0;
        state.full = state.force >= 100 ? state.full + 1 : 0;
        if (state.full >= cannon.burstTicks()) {
            burst(player, state);
        } else if (state.held >= cannon.holdTicks()) {
            complete(player, data, context, state);
            return;
        }
        int held = state.ready ? cannon.holdTicks() : state.held;
        context.progress().setSphereGauge(new QuestProgress.SphereGauge((int) Math.round(state.force), cannon.low(),
                cannon.high(), held, cannon.holdTicks()));
        if (++state.age % SYNC_TICKS == 0 && (state.force > 0 || before > 0)) send(player, state, 0);
        if (state.force <= 0 && !using) drop(player);
    }

    private static void complete(ServerPlayer player, PlayerData data, Context context, State state) {
        var progress = context.progress();
        progress.setEncounterStarted(true); // Story objectives only count inside an encounter; it ends right below.
        QuestService.incrementObjective(player, data, context.quest().getQuestKey(), context.quest(), 0, 1);
        if (progress.getObjectiveProgress(0) == 0) {
            progress.setEncounterStarted(false);
            return;
        }
        progress.finishCampaignStage();
        state.ready = true;
        state.held = 0;
        progress.setSphereGauge(new QuestProgress.SphereGauge((int) Math.round(state.force), state.low, state.high,
                state.required, state.required));
        send(player, state, 0);
        QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }

    /** Too much for too long: the barrier breaks, without damage or push, and the force starts over. */
    private static void burst(ServerPlayer player, State state) {
        reset(player, state);
        player.stopUsingItem();
        player.getCooldowns().addCooldown(ModItems.REISHUKAKU.get(), BURST_COOLDOWN);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1F, .7F);
        send(player, state, SphereStateS2C.BURST);
    }

    private static void reset(ServerPlayer player, State state) {
        state.force = 0;
        state.held = 0;
        state.full = 0;
        clearGauge(player);
    }

    /** Zeroes the saved gauge, keeping it: its presence says the orb was already handed over. */
    private static void clearGauge(ServerPlayer player) {
        PlayerCapability.get(player).ifPresent(data -> {
            var progress = data.getPlayerQuestData().getProgress(CampaignMission.Activity.CANNON.key());
            var gauge = progress == null ? null : progress.getSphereGauge();
            if (gauge != null) progress.setSphereGauge(new QuestProgress.SphereGauge(0, gauge.low(), gauge.high(), 0, gauge.required()));
        });
    }

    private static void drop(ServerPlayer player) {
        var world = ACTIVE.get(player.server);
        if (world != null) world.remove(player.getUUID());
    }

    /** Death and logout: the item stays, force and count do not. */
    static void clear(ServerPlayer player) {
        var state = state(player);
        if (state == null) return;
        reset(player, state);
        send(player, state, 0);
        drop(player);
    }

    static void launched(ServerPlayer player) {
        drop(player);
        if (player.connection != null) NetworkHandler.sendToPlayer(
                new SphereStateS2C(player.getId(), 0, 0, 0, 0, 0, SphereStateS2C.LAUNCH), player);
    }

    private static void send(ServerPlayer player, State state, int flags) {
        if (player.connection == null) return;
        NetworkHandler.sendToTrackingAndSelf(new SphereStateS2C(player.getId(), (float) state.force,
                state.ready ? state.required : state.held, state.required, state.low, state.high,
                flags | (state.ready ? SphereStateS2C.READY : 0)), player);
    }
}
