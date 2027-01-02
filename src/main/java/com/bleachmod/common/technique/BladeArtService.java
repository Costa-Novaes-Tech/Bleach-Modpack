package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.MobEffects;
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
 * Tells who is near what the arts of a blade do: once when one begins or changes, once per tick with confirmed blows, once when it is cut short. Whoever comes near in the middle is told how it stands, with its age.
 * Damage, area, cost and time stay with the technique.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class BladeArtService {
    private static final double RANGE = 96;
    private static final class Art {
        final int id, task, life; final ServerPlayer owner; final ServerLevel level; final long start; final BooleanSupplier holds; Vec3 from, to; float yaw, size; List<Integer> targets = List.of(); boolean changed, over;
        /** The body a shove keeps cold; from then on only that body decides how long the art lasts. */
        LivingEntity held; long touched = -1;
        /** Players as objects: who dies comes back as another one, with an empty screen. */
        final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>()); final List<BladeArtS2C> events = new ArrayList<>();
        Art(int id, ServerPlayer owner, int task, int life, float size, BooleanSupplier holds) { this.id = id; this.owner = owner; level = owner.serverLevel(); this.task = task; this.life = life; this.holds = holds; from = to = owner.position(); this.size = size; yaw = look(owner); start = level.getGameTime(); }
        int age() { return (int) (level.getGameTime() - start); }
        BladeArtS2C message(int task, Vec3 from, Vec3 to, float size, List<Integer> targets) { return new BladeArtS2C(id, owner.getId(), task, Math.min(BladeArtS2C.MAX_AGE, age()), from, to, yaw, size, targets); }
        BladeArtS2C message(int task, float size, List<Integer> targets) { return message(task, from, to, size, targets); }
        BladeArtS2C state() { return message(task, size, targets); }
        void cut() { over = true; events.add(message(BladeArtS2C.END, 0, List.of())); }
    }
    private static final Map<Integer, Art> ACTIVE = new LinkedHashMap<>(); private static final Map<UUID, Consumer<BladeArtS2C>> WATCHERS = new HashMap<>(); private static int next;
    private BladeArtService() { }
    private static float look(ServerPlayer p) { return net.minecraft.util.Mth.wrapDegrees(p.getYRot()); }
    private static Art art(int id) { var a = ACTIVE.get(id); return a == null || a.over ? null : a; }

    /** Returns the id to follow it with; 0 is nobody. It runs for {@code life} ticks while {@code holds} says so. */
    static int open(ServerPlayer p, int task, int life, float size, BooleanSupplier holds) { next = next == Integer.MAX_VALUE ? 1 : next + 1; ACTIVE.put(next, new Art(next, p, task, life, size, holds)); return next; }
    /** The blade leaves now, from where its owner is and looks. */
    static void strike(int id) { var a = art(id); if (a == null) return; a.from = a.to = a.owner.position(); a.yaw = look(a.owner); a.changed = true; }
    /** This one was hurt on this tick. */
    public static void hurt(int id, LivingEntity target) {
        var a = art(id); if (a == null) return; var last = a.events.isEmpty() ? null : a.events.get(a.events.size() - 1);
        if (last == null || last.task() != BladeArtS2C.HIT) { a.events.add(a.message(BladeArtS2C.HIT, 0, List.of(target.getId()))); return; }
        if (last.targets().contains(target.getId()) || last.targets().size() >= BladeArtS2C.MAX_TARGETS) return; var all = new ArrayList<>(last.targets()); all.add(target.getId()); a.events.set(a.events.size() - 1, a.message(BladeArtS2C.HIT, 0, List.copyOf(all)));
    }
    /** The shove reached that body. {@code until}: the age at which its slowness ends, 0 when it was not chilled. */
    static void shoved(int id, LivingEntity target, int until) {
        var a = art(id); if (a == null || a.held != null) return; a.to = target.position(); var one = List.of(target.getId());
        if (until > 0) { a.held = target; a.size = until; a.targets = one; a.changed = true; }
        a.events.add(a.message(BladeArtS2C.HIT, until, one));
    }
    /** The chain is on its way to that body, or to that place when there is nobody. */
    static void aim(int id, LivingEntity target, Vec3 to) { var a = art(id); if (a == null) return; a.to = target == null ? to : target.position(); a.targets = target == null ? List.of() : List.of(target.getId()); a.changed = true; }
    /** It holds that body, which is cold until that age; 0 when it was not chilled. */
    static void caught(int id, LivingEntity target, int until) { var a = art(id); if (a == null) return; a.size = until; aim(id, target, null); a.events.add(a.message(BladeArtS2C.HIT, 0, a.targets)); }
    /** It pulled that body on this tick. */
    static void pulled(int id, LivingEntity target) { var a = art(id); if (a != null) a.events.add(a.message(BladeArtS2C.PULL, 0, List.of(target.getId()))); }
    /** The frost held a blow from there; null is from the owner's own feet. */
    static void touched(int id, Vec3 from) {
        var a = art(id); if (a == null || a.touched == a.level.getGameTime()) return; a.touched = a.level.getGameTime(); var feet = a.owner.position(); if (from == null) from = feet; var way = from.subtract(feet); if (way.lengthSqr() > 30 * 30) from = feet.add(way.normalize().scale(30));
        a.events.add(a.message(BladeArtS2C.TOUCH, feet, from, 0, List.of()));
    }
    /** It was cut short. Harmless when it is already over; a shove that holds a body is not the owner's to end, the slowness stays on it. */
    static void end(int id) { var a = art(id); if (a != null && a.held == null) a.cut(); }
    static void endAll(ServerPlayer owner) { for (var a : List.copyOf(ACTIVE.values())) if (a.owner == owner) end(a.id); }

    private static void judge(Art a) {
        if (a.held != null) {
            if (a.age() >= a.size) a.over = true;
            else if (!a.held.isAlive() || a.held.isRemoved() || a.held.level() != a.level || !a.held.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) a.cut();
        } else if (!a.holds.getAsBoolean()) a.cut();
        else if (a.age() >= a.life) a.over = true;
    }
    /** On the tick, with its age, and after the technique has struck on it. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        for (var a : ACTIVE.values()) {
            if (!a.over) judge(a);
            var players = a.level.players(); a.told.removeIf(p -> !players.contains(p) || p.isRemoved()); var state = a.state(); var watcher = WATCHERS.get(a.owner.getUUID());
            for (var p : players) { boolean fresh = !a.told.contains(p); if (fresh && (a.over && a.events.isEmpty() || p.position().distanceToSqr(a.to) > RANGE * RANGE && p.position().distanceToSqr(a.owner.position()) > RANGE * RANGE)) continue;
                if (fresh || a.changed) { a.told.add(p); NetworkHandler.sendToPlayer(state, p); } for (var event : a.events) NetworkHandler.sendToPlayer(event, p); }
            if (watcher != null) { watcher.accept(state); a.events.forEach(watcher); } a.events.clear(); a.changed = false;
        }
        ACTIVE.values().removeIf(a -> a.over);
    }
    /** For tests: what a player who arrived on each tick would be told, and every event. Null to stop. */
    public static void watch(ServerPlayer owner, Consumer<BladeArtS2C> watcher) { if (watcher == null) WATCHERS.remove(owner.getUUID()); else WATCHERS.put(owner.getUUID(), watcher); }
    /** For tests: arts of this player still running. */
    public static int running(ServerPlayer owner) { return (int) ACTIVE.values().stream().filter(a -> a.owner == owner && !a.over).count(); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) endAll(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); WATCHERS.clear(); }
}
