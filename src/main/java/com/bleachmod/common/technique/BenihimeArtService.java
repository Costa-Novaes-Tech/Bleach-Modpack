package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.util.function.Consumer;

/**
 * Tells who is near what the crimson arts do: once when one begins or changes, once per confirmed blow, once when it is over. Whoever comes near in the middle is told how it stands, with its age.
 * Damage, area, cost and time stay with the technique.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class BenihimeArtService {
    private static final double RANGE = 96;
    private static final class Art {
        final int id; final ServerPlayer owner; final ServerLevel level; Vec3 from, to; int task; long since; float size; List<Integer> targets = List.of(); boolean changed, over;
        /** Players as objects: who dies comes back as another one, with an empty screen. */
        final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>()); final List<BenihimeArtS2C> events = new ArrayList<>();
        Art(int id, ServerPlayer owner, int task, Vec3 from, Vec3 to, float size) { this.id = id; this.owner = owner; level = owner.serverLevel(); this.task = task; this.from = from; this.to = to; this.size = size; since = level.getGameTime(); }
        BenihimeArtS2C state() { return message(task, to, targets); }
        BenihimeArtS2C message(int task, Vec3 to, List<Integer> targets) { return new BenihimeArtS2C(id, owner.getId(), task, (int) Math.min(BenihimeArtS2C.MAX_AGE, level.getGameTime() - since), from, to, size, targets); }
    }
    private static final Map<Integer, Art> ACTIVE = new LinkedHashMap<>(); private static final Map<UUID, Consumer<BenihimeArtS2C>> WATCHERS = new HashMap<>(); private static int next;
    private BenihimeArtService() { }

    /** Returns the id to follow it with; 0 is nobody. */
    static int open(ServerPlayer p, int task, Vec3 from, Vec3 to, float size) { next = next == Integer.MAX_VALUE ? 1 : next + 1; ACTIVE.put(next, new Art(next, p, task, from, to, size)); return next; }
    static void change(int id, int task, double size, Collection<? extends LivingEntity> targets) { var a = ACTIVE.get(id); if (a == null || a.over) return; a.task = task; a.since = a.level.getGameTime(); a.size = (float) size; a.targets = ids(targets); a.changed = true; }
    /** The same art goes on somewhere else. */
    static void move(int id, int task, Vec3 from, Vec3 to, double size) { var a = ACTIVE.get(id); if (a == null || a.over) return; a.from = from; a.to = to; change(id, task, size, List.of()); }
    /** A single stitch on that body, and nothing more to tell. */
    static void stitch(ServerPlayer p, LivingEntity on) { int id = open(p, BenihimeArtS2C.MEND, on.position(), on.position(), 0); change(id, BenihimeArtS2C.MEND, 0, List.of(on)); ACTIVE.get(id).over = true; }
    /** The six rods found nobody: a spark on the finger that goes out, and nothing more to tell. */
    static void spark(ServerPlayer p) { ACTIVE.get(open(p, BenihimeArtS2C.RODS, p.position(), p.position(), 0)).over = true; }
    /** Of those it holds, only these stay, and its age goes on. With none left it is over, and there is nothing to end on the screen. */
    static void keep(int id, java.util.function.IntPredicate stays) { var a = ACTIVE.get(id); if (a == null || a.over) return; var left = a.targets.stream().filter(stays::test).toList(); if (left.size() == a.targets.size()) return; a.targets = left; a.changed = true; a.over = left.isEmpty(); }
    /** These were hurt on this tick. */
    static void hurt(int id, int task, Vec3 at, Collection<? extends LivingEntity> targets) { var a = ACTIVE.get(id); if (a == null || a.over) return; a.events.add(a.message(task, at, ids(targets))); if (task == BenihimeArtS2C.BLAST) a.over = true; }
    /** The shield took a blow from there. With nothing left, it breaks. */
    static void touched(int id, Vec3 from, float left) { var a = ACTIVE.get(id); if (a == null || a.over) return; a.size = Math.max(0, left); var way = from.subtract(a.owner.position()); if (way.lengthSqr() > 30 * 30) from = a.owner.position().add(way.normalize().scale(30)); a.over = left <= 0; a.events.add(new BenihimeArtS2C(a.id, a.owner.getId(), a.over ? BenihimeArtS2C.BREAK : BenihimeArtS2C.TOUCH, (int) Math.min(BenihimeArtS2C.MAX_AGE, a.level.getGameTime() - a.since), a.owner.position(), from, a.size, List.of())); }
    /** Harmless when it is already over. */
    static void end(int id, Vec3 at) { var a = ACTIVE.get(id); if (a == null || a.over) return; a.over = true; a.events.add(a.message(BenihimeArtS2C.END, at == null ? a.to : at, List.of())); }
    private static List<Integer> ids(Collection<? extends LivingEntity> targets) { return targets.stream().limit(BenihimeArtS2C.MAX_TARGETS).map(LivingEntity::getId).distinct().toList(); }

    /** On the tick, with its age: a key is handled between two ticks, but the damage lands on one. */
    @SubscribeEvent public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        for (var a : ACTIVE.values()) {
            var players = a.level.players(); a.told.removeIf(p -> !players.contains(p) || p.isRemoved()); var state = a.state(); var watcher = WATCHERS.get(a.owner.getUUID());
            for (var p : players) { boolean fresh = !a.told.contains(p); if (fresh && (p.position().distanceToSqr(a.to) > RANGE * RANGE && p.position().distanceToSqr(a.owner.position()) > RANGE * RANGE)) continue;
                if (fresh || a.changed) { a.told.add(p); NetworkHandler.sendToPlayer(state, p); } for (var event : a.events) NetworkHandler.sendToPlayer(event, p); }
            if (watcher != null) { watcher.accept(state); a.events.forEach(watcher); } a.events.clear(); a.changed = false;
        }
        ACTIVE.values().removeIf(a -> a.over);
    }
    /** For tests: what a player who arrived on each tick would be told, and every event. Null to stop. */
    public static void watch(ServerPlayer owner, Consumer<BenihimeArtS2C> watcher) { if (watcher == null) WATCHERS.remove(owner.getUUID()); else WATCHERS.put(owner.getUUID(), watcher); }
    /** For tests: arts of this player still running. */
    public static int running(ServerPlayer owner) { return (int) ACTIVE.values().stream().filter(a -> a.owner == owner && !a.over).count(); }
    private static void endAll(ServerPlayer owner) { for (var a : List.copyOf(ACTIVE.values())) if (a.owner == owner) end(a.id, null); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) endAll(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); WATCHERS.clear(); }
}
