package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.SenbonArtS2C;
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
 * Tells who is near what the sword arts of the sealed Senbonzakura do: once when one begins or changes, once per tick with confirmed blows, once when it is cut short. Whoever comes near in the middle is told how it stands, with its age.
 * Damage, area, cost and time stay with the technique.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class SenbonArtService {
    private static final double RANGE = 96;
    private static final class Art {
        final int id, task; final ServerPlayer owner; final ServerLevel level; final long start; Vec3 from, to; float yaw, size; List<Integer> targets = List.of(); boolean changed, over;
        /** Players as objects: who dies comes back as another one, with an empty screen. */
        final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>()); final List<SenbonArtS2C> events = new ArrayList<>();
        Art(int id, ServerPlayer owner, int task, Vec3 to, float size) { this.id = id; this.owner = owner; level = owner.serverLevel(); this.task = task; from = owner.position(); this.to = to; this.size = size; yaw = look(owner); start = level.getGameTime(); }
        SenbonArtS2C message(int task, Vec3 to, float size, List<Integer> targets) { return new SenbonArtS2C(id, owner.getId(), task, (int) Math.min(SenbonArtS2C.MAX_AGE, level.getGameTime() - start), from, to, yaw, size, targets); }
        SenbonArtS2C state() { return message(task, to, size, targets); }
    }
    private static final Map<Integer, Art> ACTIVE = new LinkedHashMap<>(); private static final Map<UUID, Consumer<SenbonArtS2C>> WATCHERS = new HashMap<>(); private static int next;
    private SenbonArtService() { }
    private static float look(ServerPlayer p) { return net.minecraft.util.Mth.wrapDegrees(p.getYRot()); }
    private static Art art(int id) { var a = ACTIVE.get(id); return a == null || a.over ? null : a; }

    /** Returns the id to follow it with; 0 is nobody. */
    static int open(ServerPlayer p, int task, Vec3 to, float size) { next = next == Integer.MAX_VALUE ? 1 : next + 1; ACTIVE.put(next, new Art(next, p, task, to, size)); return next; }
    /** The blade leaves now, from where its owner is and looks. */
    static void swing(int id) { var a = art(id); if (a == null) return; a.from = a.owner.position(); a.yaw = look(a.owner); a.changed = true; }
    /** The step of the Senka: from there to there, through those. */
    static void step(int id, Vec3 from, Vec3 to, boolean went, Collection<? extends LivingEntity> through) {
        var a = art(id); if (a == null) return; a.from = from; a.to = to; a.size = went ? 1 : 0; a.targets = ids(through); a.events.add(a.message(SenbonArtS2C.STEP, to, a.size, a.targets));
    }
    /** Before it closes: those who are inside now, whom its owner is seen going to. Only an image: who is hurt is decided when it closes. */
    static void aim(int id, Collection<? extends LivingEntity> targets) { var a = art(id); if (a == null) return; a.targets = ids(targets); a.changed = true; }
    /** It closed, and holds those for so long. */
    static void held(int id, int ticks, Collection<? extends LivingEntity> targets) { var a = art(id); if (a == null) return; a.size = ticks; a.targets = ids(targets); a.changed = true; }
    /** Of those it holds, only these stay. */
    static void keep(int id, int ticks, java.util.function.IntPredicate stays) { var a = art(id); if (a == null) return; a.size = ticks; var left = a.targets.stream().filter(stays::test).toList(); if (left.size() == a.targets.size()) return; a.targets = left; a.changed = true; }
    /** This one was hurt on this tick by that blow. */
    static void hurt(int id, int blow, LivingEntity target) {
        var a = art(id); if (a == null) return; var last = a.events.isEmpty() ? null : a.events.get(a.events.size() - 1);
        if (last == null || last.task() != SenbonArtS2C.HIT || last.size() != blow) { a.events.add(a.message(SenbonArtS2C.HIT, a.to, blow, List.of(target.getId()))); return; }
        if (last.targets().contains(target.getId()) || last.targets().size() >= SenbonArtS2C.MAX_TARGETS) return; var all = new ArrayList<>(last.targets()); all.add(target.getId()); a.events.set(a.events.size() - 1, a.message(SenbonArtS2C.HIT, a.to, blow, List.copyOf(all)));
    }
    /** The blade held a blow from there. */
    static void touched(int id, Vec3 from) { var a = art(id); if (a == null) return; a.from = a.owner.position(); var way = from.subtract(a.from); if (way.lengthSqr() > 30 * 30) from = a.from.add(way.normalize().scale(30)); a.events.add(a.message(SenbonArtS2C.TOUCH, from, 0, List.of())); }
    /** It ran to its end: the client knows how long it is. */
    static void over(int id) { var a = art(id); if (a != null) a.over = true; }
    /** It was cut short. Harmless when it is already over. */
    static void end(int id) { var a = art(id); if (a == null) return; a.over = true; a.events.add(a.message(SenbonArtS2C.END, a.to, 0, List.of())); }
    static void endAll(ServerPlayer owner) { for (var a : List.copyOf(ACTIVE.values())) if (a.owner == owner) end(a.id); }
    private static List<Integer> ids(Collection<? extends LivingEntity> targets) { return targets.stream().limit(SenbonArtS2C.MAX_TARGETS).map(LivingEntity::getId).distinct().toList(); }

    /** On the tick, with its age: a key is handled between two ticks, but the damage lands on one. */
    @SubscribeEvent public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        for (var a : ACTIVE.values()) {
            var players = a.level.players(); a.told.removeIf(p -> !players.contains(p) || p.isRemoved()); var state = a.state(); var watcher = WATCHERS.get(a.owner.getUUID());
            for (var p : players) { boolean fresh = !a.told.contains(p); if (fresh && (a.over && a.events.isEmpty() || p.position().distanceToSqr(a.to) > RANGE * RANGE && p.position().distanceToSqr(a.owner.position()) > RANGE * RANGE)) continue;
                if (fresh || a.changed) { a.told.add(p); NetworkHandler.sendToPlayer(state, p); } for (var event : a.events) NetworkHandler.sendToPlayer(event, p); }
            if (watcher != null) { watcher.accept(state); a.events.forEach(watcher); } a.events.clear(); a.changed = false;
        }
        ACTIVE.values().removeIf(a -> a.over);
    }
    /** For tests: what a player who arrived on each tick would be told, and every event. Null to stop. */
    public static void watch(ServerPlayer owner, Consumer<SenbonArtS2C> watcher) { if (watcher == null) WATCHERS.remove(owner.getUUID()); else WATCHERS.put(owner.getUUID(), watcher); }
    /** For tests: arts of this player still running. */
    public static int running(ServerPlayer owner) { return (int) ACTIVE.values().stream().filter(a -> a.owner == owner && !a.over).count(); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) endAll(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); WATCHERS.clear(); }
}
