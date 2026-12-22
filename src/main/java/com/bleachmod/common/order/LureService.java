package com.bleachmod.common.order;

import com.bleachmod.Reference;
import com.bleachmod.common.BleachServerConfig;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.order.lure.LureEvent;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Hollow lure event on the server, one per player, in memory only. */
public final class LureService {
    private LureService() {}

    private static final Map<UUID, LureEvent> EVENTS = new LinkedHashMap<>();
    private static final List<Lingering> LINGERING = new ArrayList<>();

    /** Hollows of a finished lure: they vanish a while after the end. */
    private static final class Lingering {
        final UUID owner;
        final List<Mob> mobs;
        int ticks = LureEvent.LINGER_TICKS;

        Lingering(UUID owner, List<Mob> mobs) {
            this.owner = owner;
            this.mobs = mobs;
        }
    }

    /** The server option; tests replace it, because writing the real config file triggers an asynchronous reload. */
    public static BooleanSupplier enabled = BleachServerConfig::lureEnabled;

    /** Starts the lure around the player. False when it cannot start (disabled, locked, Peaceful, already running). */
    public static boolean start(ServerPlayer player) {
        if (refusal(player, false) != null) return false;
        LureEvent event = new LureEvent(player);
        EVENTS.put(player.getUUID(), event);
        event.sync();
        return true;
    }

    public static boolean isActive(ServerPlayer player) { return EVENTS.containsKey(player.getUUID()); }

    /** Development and QA: jumps a running lure to the cracking sky, which ends in the Menos. */
    public static void forceMenos(ServerPlayer player) {
        LureEvent event = EVENTS.get(player.getUUID());
        if (event != null) event.forceMenos();
    }

    /** The running event of this player, or null. */
    @Nullable
    public static LureEvent event(ServerPlayer player) { return EVENTS.get(player.getUUID()); }

    @Nullable
    public static LureEvent find(UUID owner) { return EVENTS.get(owner); }

    /** Why the player cannot use a lure now, or null. {@code needsUnlock} is false for the development command. */
    @Nullable
    public static Component refusal(ServerPlayer player, boolean needsUnlock) {
        if (isActive(player)) return message("running");
        return ruleRefusal(player, PlayerCapability.get(player).orElse(null), needsUnlock);
    }

    /** The rules both sides can read; the client uses them before asking for the confirmation. */
    @Nullable
    public static Component ruleRefusal(Player player, @Nullable PlayerData data, boolean needsUnlock) {
        if (!enabled.getAsBoolean()) return message("disabled");
        if (data == null || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) return message("not_shinigami");
        if (needsUnlock && !data.getPlayerQuestData().isCompleted(OrderEligibility.LURE_UNLOCK_KEY)) return message("locked");
        if (MissionDifficultyService.isPeaceful(player.level())) return message("peaceful");
        if (player.level().dimension() != Level.OVERWORLD) return message("dimension");
        for (String key : data.getPlayerQuestData().getAcceptedQuestIds()) {
            Quest quest = QuestRegistry.getQuest(key);
            QuestProgress progress = data.getPlayerQuestData().getProgress(key);
            if (quest != null && quest.isStory() && progress != null && progress.isEncounterStarted()
                    && MissionDifficultyService.isCombatMission(quest)) return message("mission");
        }
        return null;
    }

    private static Component message(String key) { return Component.translatable("bleachmod.lure." + key); }

    public static void tickAll() {
        for (LureEvent event : new ArrayList<>(EVENTS.values())) event.tick();
        for (Iterator<Lingering> it = LINGERING.iterator(); it.hasNext(); ) {
            Lingering lingering = it.next();
            if (--lingering.ticks > 0) continue;
            lingering.mobs.forEach(LureEvent::vanish);
            it.remove();
        }
    }

    /** Removes the event; {@code immediate} discards its enemies now, otherwise the Hollows linger before vanishing. */
    public static void end(LureEvent event, boolean immediate) {
        ServerPlayer player = event.player();
        if (!EVENTS.remove(player.getUUID(), event)) return;
        event.close(immediate);
        if (!immediate) LINGERING.add(new Lingering(player.getUUID(), new ArrayList<>(event.hollows())));
    }

    /** Death, logout, dimension change: ends the event and removes every enemy of this player's lures. */
    public static void abort(ServerPlayer player) {
        LureEvent event = EVENTS.get(player.getUUID());
        if (event != null) end(event, true);
        for (Iterator<Lingering> it = LINGERING.iterator(); it.hasNext(); ) {
            Lingering lingering = it.next();
            if (!lingering.owner.equals(player.getUUID())) continue;
            lingering.mobs.forEach(LureEvent::vanish);
            it.remove();
        }
    }

    public static void abortAll() {
        for (LureEvent event : new ArrayList<>(EVENTS.values())) end(event, true);
        LINGERING.forEach(lingering -> lingering.mobs.forEach(LureEvent::vanish));
        LINGERING.clear();
    }

    /** True when this enemy still belongs to a running or lingering lure. */
    public static boolean tracks(Mob mob) {
        for (LureEvent event : EVENTS.values()) if (event.hollows().contains(mob) || event.menos() == mob) return true;
        for (Lingering lingering : LINGERING) if (lingering.mobs.contains(mob)) return true;
        return false;
    }
}
