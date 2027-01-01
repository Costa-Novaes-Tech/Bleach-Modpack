package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.RyujinArtS2C;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Tells who is near what the sealed Ryujin Jakka does, in the same way as {@link BladeArtService}: once when an art begins or changes, once per tick with confirmed blows, once when it is cut short.
 * Damage, area, cost, movement and time stay with the technique.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class RyujinArtService {
    private static final double RANGE = 96;
    private static final class Art {
        final int id, task, life; final ServerPlayer owner; final ServerLevel level; final long start; final BooleanSupplier holds; Vec3 from; float yaw; List<Integer> body = List.of(); boolean changed, over;
        /** Players as objects: who dies comes back as another one, with an empty screen. */
        final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>()); final Set<Integer> hurt = new LinkedHashSet<>();
        Art(int id, ServerPlayer owner, int task, int life, BooleanSupplier holds) { this.id = id; this.owner = owner; level = owner.serverLevel(); this.task = task; this.life = life; this.holds = holds; from = owner.position(); yaw = net.minecraft.util.Mth.wrapDegrees(owner.getYRot()); start = level.getGameTime(); }
        int age() { return (int) (level.getGameTime() - start); }
        RyujinArtS2C message(int task, List<Integer> targets) { return new RyujinArtS2C(id, owner.getId(), task, Math.min(RyujinArtS2C.MAX_AGE, age()), from, yaw, targets); }
    }
    private static final Map<Integer, Art> ACTIVE = new LinkedHashMap<>(); private static final Map<UUID, Consumer<RyujinArtS2C>> WATCHERS = new HashMap<>(); private static int next;
    private RyujinArtService() { }
    private static Art art(int id) { var a = ACTIVE.get(id); return a == null || a.over ? null : a; }

    /** Returns the id to follow it with; 0 is nobody. It runs for {@code life} ticks while {@code holds} says so. */
    static int open(ServerPlayer p, int task, int life, BooleanSupplier holds) { next = next == Integer.MAX_VALUE ? 1 : next + 1; ACTIVE.put(next, new Art(next, p, task, life, holds)); return next; }
    /** The fists go for this body now, from where their owner stands; null when it got away. */
    static void aim(int id, LivingEntity target) {
        var a = art(id); if (a == null) return; a.body = target == null ? List.of() : List.of(target.getId()); a.changed = true; if (target == null) return;
        a.from = a.owner.position(); var way = target.position().subtract(a.from); if (way.horizontalDistanceSqr() > 1e-4) a.yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }
    /** The fists are on the body they went for. */
    static void arrived(int id) { var a = art(id); if (a != null) a.changed = true; }
    /** This one was hurt on this tick. */
    static void hurt(int id, LivingEntity target) { var a = art(id); if (a != null && a.hurt.size() < RyujinArtS2C.MAX_TARGETS) a.hurt.add(target.getId()); }
    static void endAll(ServerPlayer owner) { for (var a : ACTIVE.values()) if (a.owner == owner) a.over = true; }

    /** On the tick, with its age, and after the technique has struck on it. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        for (var it = ACTIVE.values().iterator(); it.hasNext(); ) {
            var a = it.next(); boolean done = !a.over && a.age() >= a.life, cut = !done && (a.over || !a.holds.getAsBoolean()); a.over = done || cut;
            var events = new ArrayList<RyujinArtS2C>(2); if (!a.hurt.isEmpty()) events.add(a.message(RyujinArtS2C.HIT, List.copyOf(a.hurt))); if (cut) events.add(a.message(RyujinArtS2C.END, List.of()));
            var state = a.message(a.task, a.body); var players = a.level.players(); a.told.removeIf(p -> !players.contains(p) || p.isRemoved());
            for (var p : players) {
                boolean fresh = !a.told.contains(p); if (fresh && (a.over && events.isEmpty() || p.position().distanceToSqr(a.from) > RANGE * RANGE)) continue;
                if (fresh || a.changed) { a.told.add(p); NetworkHandler.sendToPlayer(state, p); } for (var event : events) NetworkHandler.sendToPlayer(event, p);
            }
            var watcher = WATCHERS.get(a.owner.getUUID()); if (watcher != null) { watcher.accept(state); events.forEach(watcher); }
            a.hurt.clear(); a.changed = false; if (a.over) it.remove();
        }
    }
    /** For tests: what a player who arrived on each tick would be told, and every event. Null to stop. */
    public static void watch(ServerPlayer owner, Consumer<RyujinArtS2C> watcher) { if (watcher == null) WATCHERS.remove(owner.getUUID()); else WATCHERS.put(owner.getUUID(), watcher); }
    /** For tests: arts of this player still running. */
    public static int running(ServerPlayer owner) { return (int) ACTIVE.values().stream().filter(a -> a.owner == owner && !a.over).count(); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) endAll(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); WATCHERS.clear(); }
}
