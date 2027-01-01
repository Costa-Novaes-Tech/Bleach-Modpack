package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.NozarashiArtS2C;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.util.function.Consumer;

/**
 * Tells who is near what the sealed Nozarashi does, in the same way as {@link RyujinArtService}: once when an art begins, once when its blow lands, once per tick with who it reached, once when it is cut short.
 * Damage, area, cost and time stay with the technique, which also says when an art ends before its time. What already landed stays on the ground whatever happens to its owner.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class NozarashiArtService {
    private static final double RANGE = 96;
    private static final class Art {
        final int id, task, life; final float size; final ServerPlayer owner; final ServerLevel level; final long start; Vec3 from; float yaw; boolean bare, landed, changed, over, cut;
        /** Players as objects: who dies comes back as another one, with an empty screen. */
        final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>()); final Set<Integer> hurt = new LinkedHashSet<>();
        Art(int id, ServerPlayer owner, int task, int life, float size, boolean bare) { this.id = id; this.owner = owner; level = owner.serverLevel(); this.task = task; this.life = life; this.size = size; this.bare = bare; start = level.getGameTime(); place(); }
        void place() { from = owner.position(); yaw = Mth.wrapDegrees(owner.getYRot()); }
        int age() { return (int) (level.getGameTime() - start); }
        NozarashiArtS2C message(int task, List<Integer> targets) { return new NozarashiArtS2C(id, owner.getId(), task, Mth.clamp(age(), 0, NozarashiArtS2C.MAX_AGE), from, yaw, size, bare, targets); }
    }
    private static final Map<Integer, Art> ACTIVE = new LinkedHashMap<>(); private static final Map<UUID, Consumer<NozarashiArtS2C>> WATCHERS = new HashMap<>(); private static int next;
    private NozarashiArtService() { }
    private static Art art(int id) { var a = ACTIVE.get(id); return a == null || a.over ? null : a; }

    /** Returns the id to follow it with; 0 is nobody. It is told for {@code life} ticks. */
    static int open(ServerPlayer p, int task, int life, float size, boolean bare) { next = next == Integer.MAX_VALUE ? 1 : next + 1; ACTIVE.put(next, new Art(next, p, task, life, Mth.clamp(size, 0, 1), bare)); return next; }
    /** The blow is down, from where its owner stands now and the way he looks now. */
    static void landed(int id, boolean bare) { var a = art(id); if (a == null) return; a.place(); a.bare = bare; a.landed = a.changed = true; }
    /** This one was reached on this tick. */
    static void hurt(int id, LivingEntity target) { var a = art(id); if (a != null && a.hurt.size() < NozarashiArtS2C.MAX_TARGETS) a.hurt.add(target.getId()); }
    static void end(int id) { var a = art(id); if (a != null) a.cut = true; }
    static void endAll(ServerPlayer owner) { for (var a : ACTIVE.values()) if (a.owner == owner && !a.landed) a.cut = true; }

    /** On the tick, with its age, and after the technique has struck on it. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        for (var it = ACTIVE.values().iterator(); it.hasNext(); ) {
            var a = it.next(); a.over = a.cut || a.age() >= a.life;
            var events = new ArrayList<NozarashiArtS2C>(2); if (!a.hurt.isEmpty()) events.add(a.message(NozarashiArtS2C.HIT, List.copyOf(a.hurt))); if (a.cut) events.add(a.message(NozarashiArtS2C.END, List.of()));
            var state = a.message(a.task, List.of()); var players = a.level.players(); a.told.removeIf(p -> !players.contains(p) || p.isRemoved());
            for (var p : players) {
                boolean fresh = !a.told.contains(p); if (fresh && (a.over && events.isEmpty() || p.position().distanceToSqr(a.from) > RANGE * RANGE)) continue;
                if (fresh || a.changed) { a.told.add(p); NetworkHandler.sendToPlayer(state, p); } for (var event : events) NetworkHandler.sendToPlayer(event, p);
            }
            var watcher = WATCHERS.get(a.owner.getUUID()); if (watcher != null) { watcher.accept(state); events.forEach(watcher); }
            a.hurt.clear(); a.changed = false; if (a.over) it.remove();
        }
    }
    /** For tests: what a player who arrived on each tick would be told, and every event. Null to stop. */
    public static void watch(ServerPlayer owner, Consumer<NozarashiArtS2C> watcher) { if (watcher == null) WATCHERS.remove(owner.getUUID()); else WATCHERS.put(owner.getUUID(), watcher); }
    /** For tests: arts of this player still running. */
    public static int running(ServerPlayer owner) { return (int) ACTIVE.values().stream().filter(a -> a.owner == owner && !a.over && !a.cut).count(); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) endAll(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); WATCHERS.clear(); }
}
