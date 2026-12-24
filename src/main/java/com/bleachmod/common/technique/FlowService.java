package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.*;
import com.bleachmod.common.visual.FlowTimeline;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * Announces the flows of techniques: one packet per use, and one more only when the task changes. It remembers what is running just to stop it and
 * to show it to who arrives halfway. Damage, cost and time stay with the technique.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class FlowService {
    /** Petals are seen from here; past sixty-four blocks nothing is drawn, but who walks closer already has the cast. */
    private static final double RANGE = 96;
    private static final class Running {
        final FlowTimeline flow; final int seed; final long start; int[] captives = {}; int target; Vec3 aim; boolean sent;
        Running(FlowTimeline flow, int target, Vec3 aim, long start, int seed) { this.flow = flow; this.target = target; this.aim = aim; this.start = start; this.seed = seed; }
        int age(ServerLevel l) { return (int) (l.getGameTime() - start); }
    }
    private record Caster(ServerPlayer owner, ServerLevel level, List<Running> flows) { }
    private static final Map<UUID, Caster> ACTIVE = new HashMap<>();
    private FlowService() { }

    public static void cast(ServerPlayer p, FlowTimeline flow, LivingEntity target, Vec3 aim) { cast(p, flow, target, aim, 0); }
    /** {@code from}: tick of its table where it starts, for a wind-up shorter than usual. */
    public static void cast(ServerPlayer p, FlowTimeline flow, LivingEntity target, Vec3 aim, int from) {
        var level = p.serverLevel(); var caster = ACTIVE.get(p.getUUID()); if (caster == null || caster.owner != p || caster.level != level) ACTIVE.put(p.getUUID(), caster = new Caster(p, level, new ArrayList<>()));
        caster.flows.removeIf(r -> r.flow == flow || r.age(level) > r.flow.end);
        var run = new Running(flow, id(target), aim, level.getGameTime() - from, (int) (level.getGameTime() * 31 + p.getId())); caster.flows.add(run);
    }
    /** A key is handled between two ticks, but damage always lands on one. The cast leaves on the tick too, with its age, so both sides count the same time and the head is on the body when the damage is told. */
    @SubscribeEvent public static void announce(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.START && !ACTIVE.isEmpty()) for (var caster : ACTIVE.values()) for (var r : caster.flows) if (!r.sent) { r.sent = true; near(caster, message(caster, r)); if (r.captives.length > 0) near(caster, new PetalCaptivesS2C(caster.owner.getId(), r.captives)); }
    }
    private static FlowCastS2C message(Caster c, Running r) { return new FlowCastS2C(c.owner.getId(), r.flow.ordinal(), r.target, r.aim, r.seed, Math.min(r.flow.end, r.age(c.level))); }
    /** Follows somebody else from now on, or a place. Says nothing when it already does. */
    public static void aim(ServerPlayer p, FlowTimeline flow, LivingEntity target, Vec3 aim) {
        var run = running(p, flow); if (run == null || run.target == id(target)) return; run.target = id(target); run.aim = aim; if (run.sent) near(ACTIVE.get(p.getUUID()), new FlowTaskS2C(p.getId(), flow.ordinal(), FlowTaskS2C.AIM, run.target, aim));
    }
    /** Who the bloom holds now, nearest first. Says nothing when nothing changed. */
    public static void captives(ServerPlayer p, Collection<? extends net.minecraft.world.entity.Entity> held) {
        var run = running(p, FlowTimeline.PETAL_BLOOM); if (run == null) return; int[] ids = held.stream().limit(PetalCaptivesS2C.MAX).mapToInt(net.minecraft.world.entity.Entity::getId).toArray(); if (Arrays.equals(ids, run.captives)) return;
        run.captives = ids; if (run.sent) near(ACTIVE.get(p.getUUID()), new PetalCaptivesS2C(p.getId(), ids));
    }
    /** For tests: who the petals hold on the clients. */
    public static int[] captives(ServerPlayer p) { var run = running(p, FlowTimeline.PETAL_BLOOM); return run == null ? new int[0] : run.captives; }
    /** Nobody left to hold: back to the sword. */
    public static void home(ServerPlayer p, FlowTimeline flow) {
        var run = running(p, flow); if (run == null) return; var caster = ACTIVE.get(p.getUUID()); caster.flows.remove(run); near(caster, new FlowTaskS2C(p.getId(), flow.ordinal(), FlowTaskS2C.HOME, FlowCastS2C.NO_TARGET, Vec3.ZERO));
    }
    /** The wall held a blow that came from this place. */
    public static void block(ServerPlayer p, Vec3 from) {
        if (running(p, FlowTimeline.PETAL_GUARD) != null) near(ACTIVE.get(p.getUUID()), new FlowTaskS2C(p.getId(), FlowTimeline.PETAL_GUARD.ordinal(), FlowTaskS2C.BLOCK, FlowCastS2C.NO_TARGET, from));
    }
    /** A technique really hurt. {@code way} is where its petals were going. */
    public static void hit(ServerPlayer p, LivingEntity target, FlowTimeline flow, Vec3 way) {
        way = way.multiply(1, 0, 1); way = way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        var message = new ImpactS2C(p.getId(), target.getId(), ImpactS2C.FLOW + flow.ordinal(), way); for (var viewer : p.serverLevel().players()) if (viewer.position().distanceToSqr(target.position()) <= RANGE * RANGE) NetworkHandler.sendToPlayer(message, viewer); hits++;
    }
    public static void cancel(ServerPlayer p) {
        var caster = ACTIVE.remove(p.getUUID()); if (caster == null) return; caster.flows.removeIf(r -> r.age(caster.level) > r.flow.end); if (!caster.flows.isEmpty()) near(caster, FlowTaskS2C.cancel(caster.owner.getId()));
    }
    private static Running running(ServerPlayer p, FlowTimeline flow) {
        var caster = ACTIVE.get(p.getUUID()); if (caster == null || caster.owner != p || caster.level != p.level()) return null; for (var r : caster.flows) if (r.flow == flow && r.age(caster.level) <= flow.end) return r; return null;
    }
    /** For tests: whether this flow is on, whom it follows, and how many blows were announced. */
    public static boolean active(ServerPlayer p, FlowTimeline flow) { return running(p, flow) != null; }
    public static int target(ServerPlayer p, FlowTimeline flow) { var r = running(p, flow); return r == null ? FlowCastS2C.NO_TARGET : r.target; }
    private static int hits; public static int hits() { return hits; }

    private static int id(LivingEntity e) { return e == null ? FlowCastS2C.NO_TARGET : e.getId(); }
    private static void near(Caster c, Object message) { for (var viewer : c.level.players()) if (viewer.position().distanceToSqr(c.owner.position()) <= RANGE * RANGE) NetworkHandler.sendToPlayer(message, viewer); }

    /** Who arrives halfway rebuilds the path from the age. */
    @SubscribeEvent public static void seen(PlayerEvent.StartTracking e) {
        if (!(e.getTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof ServerPlayer viewer)) return; var caster = ACTIVE.get(p.getUUID()); if (caster == null || caster.owner != p || caster.level != p.level()) return;
        for (var r : caster.flows) if (r.sent && r.age(caster.level) <= r.flow.end) { NetworkHandler.sendToPlayer(message(caster, r), viewer); if (r.captives.length > 0) NetworkHandler.sendToPlayer(new PetalCaptivesS2C(p.getId(), r.captives), viewer); }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) cancel(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); }
}
