package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.FlameArtS2C;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.util.function.Consumer;

/** Tells who is near what the released Ryujin Jakka does: when the Taimatsu begins, to whoever arrives while it turns, when it is cut short, and who burns. Damage, area, cost and time stay with {@link RyujinTechniqueService}. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class FlameArtService {
    private static final double RANGE = 128;
    /** R-1, only to compare in the game: ticks between the key and the first blow of the Taimatsu. Off, 0, unless someone turns it on with /bleachdev taimatsu_preparo, and off again when the server stops. */
    public static final int READY = 4; private static boolean prepares;
    public static boolean prepares() { return prepares; } public static void prepares(boolean on) { prepares = on; }

    private static final class Turning { final ServerPlayer owner; final ServerLevel level; final long start; final int ready, lasts; boolean over; /** Players as objects: who dies comes back as another one, with an empty screen. */ final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>()); Turning(ServerPlayer owner, int ready, int lasts) { this.owner = owner; level = owner.serverLevel(); start = level.getGameTime(); this.ready = ready; this.lasts = lasts; } }
    private static final Map<UUID, Turning> TURNING = new LinkedHashMap<>(); private static final Map<ServerPlayer, Map<LivingEntity, Integer>> BURNS = new LinkedHashMap<>(); private static final Map<UUID, Consumer<FlameArtS2C>> WATCHERS = new HashMap<>();
    private FlameArtService() { }

    static void taimatsu(ServerPlayer owner, int ready, int lasts) { TURNING.put(owner.getUUID(), new Turning(owner, ready, ready + lasts)); }
    /** It stopped before its time. */
    static void end(ServerPlayer owner) { var t = TURNING.get(owner.getUUID()); if (t != null) t.over = true; }
    /** This fire is on that body, for so many seconds. */
    static void burns(ServerPlayer owner, LivingEntity target, int seconds) { var all = BURNS.computeIfAbsent(owner, k -> new LinkedHashMap<>()); if (all.size() < FlameArtS2C.MAX_TARGETS || all.containsKey(target)) all.merge(target, seconds * 20, Math::max); } // one blow may burn twice, as a blow and as a technique: the longer one holds

    /** On the tick, after the technique has struck on it. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        for (var it = TURNING.values().iterator(); it.hasNext(); ) {
            var t = it.next(); int age = (int) (t.level.getGameTime() - t.start); if (age >= t.lasts) { it.remove(); continue; } var players = t.level.players(); t.told.removeIf(p -> !players.contains(p) || p.isRemoved());
            var state = new FlameArtS2C(t.owner.getId(), t.over ? FlameArtS2C.END : FlameArtS2C.TAIMATSU, age, t.ready, List.of());
            for (var p : players) if (t.over ? t.told.contains(p) : !t.told.contains(p) && p.distanceToSqr(t.owner) <= RANGE * RANGE) { NetworkHandler.sendToPlayer(state, p); t.told.add(p); }
            tell(t.owner.getUUID(), state); if (t.over) it.remove();
        }
        BURNS.forEach((owner, who) -> who.values().stream().distinct().forEach(ticks -> {
            var bodies = who.entrySet().stream().filter(x -> x.getValue().equals(ticks) && !x.getKey().isRemoved() && x.getKey().level() == owner.serverLevel()).map(Map.Entry::getKey).toList(); if (bodies.isEmpty()) return; var m = new FlameArtS2C(owner.getId(), FlameArtS2C.BURN, ticks, 0, bodies.stream().map(LivingEntity::getId).toList());
            for (var p : owner.serverLevel().players()) if (p.distanceToSqr(bodies.get(0)) <= RANGE * RANGE) NetworkHandler.sendToPlayer(m, p); tell(owner.getUUID(), m);
        })); BURNS.clear();
    }
    private static void tell(UUID owner, FlameArtS2C m) { var w = WATCHERS.get(owner); if (w != null) w.accept(m); }
    /** For tests: what a player who arrived on each tick would be told, and every event. Null to stop. */
    public static void watch(ServerPlayer owner, Consumer<FlameArtS2C> watcher) { if (watcher == null) WATCHERS.remove(owner.getUUID()); else WATCHERS.put(owner.getUUID(), watcher); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { TURNING.clear(); BURNS.clear(); WATCHERS.clear(); prepares = false; }
}
