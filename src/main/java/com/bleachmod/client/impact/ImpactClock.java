package com.bleachmod.client.impact;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.common.network.s2c.ImpactS2C;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.visual.*;
import com.bleachmod.init.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What a confirmed blow looks like: the pause, the lean of who was hit and the mark on the ground, all at the moment the drawn blade reaches the body.
 * The damage stays on its own tick. The pause is seen only by who hit and by who was hit (IF-6). It holds poses and the trail; camera, movement, input, sound and server never wait.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ImpactClock {
    /** Nozarashi has no wind-up: its damage lands on the click, and the blade only reaches the body about this many ticks later. In first person its arm is drawn apart from the world, so the wait is fixed; otherwise the blade is measured, for at most HAMMER_WAIT. */
    private static final double HAMMER = 3.1, HAMMER_FIRST_PERSON = 2.5, HAMMER_WAIT = 4.4;
    /** From the body to the ground: the crater opens when the blade gets there. */
    private static final double SLAM = 1.4; private static final int MAX = 32; private static final boolean QA = Boolean.getBoolean("bleachmod.fluxoQa");
    private static final class Lean { final double start, x, z; final float degrees; Lean(double start, double x, double z, float degrees) { this.start = start; this.x = x; this.z = z; this.degrees = degrees; } }
    /** Confirmed by the server, waiting for the blade. {@code walk}: how fast the legs went before the blow, since Minecraft kicks them on the damage tick. */
    private record Blow(ImpactS2C message, double confirmed, double due, boolean seen, float walk, BladeContact.Pass pass) { }
    private static final Map<Integer, Lean> LEANS = new LinkedHashMap<>(); private static final List<Blow> WAITING = new ArrayList<>();
    private static int attacker = -1, target = -1; private static double start = -1e9, hold;
    /** Last contact seen before the server confirmed it: in first person the blade is faster than the damage. */
    private static int touched = -1, toucher = -1; private static double touch = -1e9;
    private ImpactClock() { }

    /** Ticks this client really ran. The world's own time is set again by the server every second and may jump, which would tear a pause of one tick. */
    private static long ticks;
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) { var mc = Minecraft.getInstance(); if (e.phase == TickEvent.Phase.END && mc.level != null && !mc.isPaused()) ticks++; }
    public static long ticks() { return ticks; }
    public static double now(float partial) { return ticks + partial; }
    /** Now, for something a packet starts: the time of the picture on screen, as close as the clock can tell. */
    public static double arrival() { double now = now(Minecraft.getInstance().getFrameTime()); return Math.abs(now - shown) < 2 ? shown : now; }

    /** Time of the last frame on screen. A pause starts there: packets arrive between frames, when the partial tick is already the next one, and the picture must never go back. */
    private static double shown = -1e9;
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e) {
        double now = now(e.renderTickTime); if (e.phase == TickEvent.Phase.END) { shown = now; return; }
        for (int i = WAITING.size() - 1; i >= 0; i--) { var b = WAITING.get(i); if (now >= b.due || now < b.confirmed - 2) { WAITING.remove(i); if (now - b.due < 20) land(b, b.due, b.seen && b.pass.near() ? b.pass.time : b.due, b.seen ? "limit" : "fixed"); } }
    }

    public static void accept(ImpactS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; double now = arrival(); if (m.flow() != null) { flow(m, now); return; }
        var who = mc.level.getEntity(m.attacker()); float walk = mc.level.getEntity(m.target()) instanceof LivingEntity body ? body.walkAnimation.speed(1) : 1;
        if (toucher == m.attacker() && touched == m.target() && now - touch < 2) { toucher = -1; land(new Blow(m, now, now, true, walk, null), now, touch, "touch"); return; }
        double due; boolean seen = false;
        if (who instanceof LivingEntity l && l.getMainHandItem().is(ModItems.NOZARASHI.get()) && !SheathedWeapon.is(l.getMainHandItem())) { boolean hand = who == mc.player && mc.options.getCameraType().isFirstPerson(); seen = !hand && BladeTrail.drawn(m.attacker(), now); due = now + (hand ? HAMMER_FIRST_PERSON : seen ? HAMMER_WAIT : HAMMER); }
        else { seen = BladeTrail.drawn(m.attacker(), now); due = now + (seen ? BladeContact.WAIT : BladeContact.unseen(BladeTrail.swingName(m.attacker()))); }
        var blow = new Blow(m, now, due, seen, walk, new BladeContact.Pass());
        if (seen && mc.level.getEntity(m.target()) instanceof LivingEntity body && BladeTrail.replay(m.attacker(), box(body, 0, 0), blow.pass)) { pause(m, now); land(blow, now, blow.pass.time, "beside"); return; } // the strike is already behind us
        if (WAITING.size() >= MAX) WAITING.remove(0); WAITING.add(blow);
        if (!seen) pause(m, due); // known ahead: the pose holds exactly there
    }
    /** A blow of a flow: its head is on the body on the tick of the damage, so nothing waits. Who conducts it holds the pose only while the attack itself lasts; a prison that closes later does not stop his sword. */
    private static void flow(ImpactS2C m, double now) {
        if (!(Minecraft.getInstance().level.getEntity(m.target()) instanceof LivingEntity body)) return;
        now = com.bleachmod.client.flow.FlowClient.hit(m, now); if (com.bleachmod.client.flow.FlowClient.conducted(m, now)) pause(m, now);
        if (LEANS.size() >= MAX && !LEANS.containsKey(m.target())) LEANS.remove(LEANS.keySet().iterator().next());
        LEANS.put(m.target(), new Lean(now, m.direction().x, m.direction().z, HitReaction.degrees(false, body.getBbHeight())));
    }
    /** A weapon that is not a held blade, already on the body when the server confirms it: only the lean, and nothing waits. */
    public static void struck(LivingEntity body, Vec3 way) { if (LEANS.size() >= MAX && !LEANS.containsKey(body.getId())) LEANS.remove(LEANS.keySet().iterator().next()); LEANS.put(body.getId(), new Lean(arrival(), way.x, way.z, HitReaction.degrees(true, body.getBbHeight()))); }
    /** The heavy pause for a weapon like that: poses and the cut hold; nothing that moves, and never the damage. */
    public static void hold(int by, int on) { var self = Minecraft.getInstance().player; double at = arrival(); if (self == null || !VisualComfort.hitPause() || self.getId() != by && self.getId() != on || at - start < HitPause.MIN_GAP) return; attacker = by; target = on; start = at; hold = HitPause.HEAVY; }
    /** The drawn blade went from {@code a} to {@code b}, in the world, between these two times. */
    static void swept(AbstractClientPlayer who, double[] a, double[] b, double from, double to) {
        var mc = Minecraft.getInstance(); float partial = mc.getFrameTime(); double real = now(partial);
        for (int i = WAITING.size() - 1; i >= 0; i--) {
            var blow = WAITING.get(i); if (!blow.seen || blow.message.attacker() != who.getId() || !(mc.level.getEntity(blow.message.target()) instanceof LivingEntity body)) continue;
            double f = enters(who, body, a, b, partial); blow.pass.move(a, b, box(body, partial, 0), real - (to - from), real); if (f < 0 && !BladeTrail.passed(who.getId(), blow.pass, body.getY() + body.getBbHeight() * .6)) continue; WAITING.remove(i); double contact = f >= 0 ? real - (to - from) * (1 - f) : blow.pass.time, at = f >= 0 ? BladeContact.hold(contact, real) : real; // passing beside is only known afterwards: hold here, do not go back
            pause(blow.message, at); land(blow, at, contact, f >= 0 ? "touch" : "beside");
        }
        if (who != mc.player || BladeTrail.shape(who) == TrailShape.PLATE || !VisualComfort.hitPause() || now(partial) - start < HitPause.MIN_GAP) return; // our own blade: the pose may hold before the answer comes back
        for (var body : mc.level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(4), x -> x != who && x.isAlive() && x.isPickable() && !x.isInvulnerable() && x.invulnerableTime <= 10 && !x.isAlliedTo(who))) {
            double f = enters(who, body, a, b, partial); if (f < 0) continue; double contact = real - (to - from) * (1 - f); toucher = who.getId(); touched = body.getId(); touch = contact; attacker = toucher; target = touched; start = BladeContact.hold(contact, real); hold = HitPause.LIGHT; return;
        }
    }
    private static double enters(AbstractClientPlayer who, LivingEntity body, double[] a, double[] b, float partial) {
        var way = body.getPosition(partial).subtract(who.getPosition(partial)); boolean thrust = BladeTrail.thrusts(who.getId()); return BladeContact.enters(a, b, box(body, partial, thrust ? 0 : BladeTrail.shape(who) == TrailShape.PLATE ? .35 : .1), thrust ? 0 : BladeContact.REACH, way.x, way.z);
    }
    private static double[] box(LivingEntity body, float partial, double wider) { var box = body.getBoundingBox().move(body.getPosition(partial).subtract(body.position())).inflate(wider, 0, wider); return new double[]{box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ}; }
    private static void pause(ImpactS2C m, double at) {
        var self = Minecraft.getInstance().player; if (self == null || !VisualComfort.hitPause() || self.getId() != m.attacker() && self.getId() != m.target() || at - start < HitPause.MIN_GAP) return;
        attacker = m.attacker(); target = m.target(); start = at; hold = m.weight() == ImpactS2C.HEAVY ? HitPause.HEAVY : HitPause.LIGHT;
    }
    private static void land(Blow blow, double at, double contact, String how) {
        var mc = Minecraft.getInstance(); var m = blow.message; if (mc.level == null || !(mc.level.getEntity(m.target()) instanceof LivingEntity body)) return; var who = mc.level.getEntity(m.attacker());
        if (QA) LogUtils.getLogger().info("FLUXOHIT {} seen={} confirmed={} contact={} reaction={} difference={} onScreen={} frame={}", BladeTrail.swingName(m.attacker()), how, blow.confirmed, contact, at, at - contact, at - (m.attacker() == attacker && at > start ? at - start - HitPause.warp(at - start, hold) : 0) - contact, com.bleachmod.client.flow.FluxoQaBootstrap.frameAt(contact - now(mc.getFrameTime())));
        // Away from the attacker, and with the sweep of the blade when its trail is running.
        Vec3 way = m.direction(), sweep = BladeTrail.sweep(m.attacker()); way = way.add(sweep.x * .9, 0, sweep.z * .9).multiply(1, 0, 1); way = way.lengthSqr() < 1e-3 ? m.direction() : way.normalize();
        if (LEANS.size() >= MAX && !LEANS.containsKey(m.target())) LEANS.remove(LEANS.keySet().iterator().next());
        LEANS.put(m.target(), new Lean(at, way.x, way.z, HitReaction.degrees(m.weight() == ImpactS2C.HEAVY, body.getBbHeight())));
        var weapon = who instanceof LivingEntity l ? BladeTrail.shape(l) : null; if (weapon == null) return; // fists leave no mark
        var ground = mc.level.clip(new ClipContext(body.position().add(0, .3, 0), body.position().add(0, -1.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)); if (ground.getType() == HitResult.Type.MISS || ground.getDirection() != net.minecraft.core.Direction.UP) return;
        if (weapon == TrailShape.FIRE && com.bleachmod.client.kido.FlameBlade.brands(m.attacker(), ground.getLocation())) return; // its fire dries the ground instead
        GroundGlyph.mark(weapon.mark, ground.getLocation(), weapon.markSize, Math.atan2(way.z, way.x), weapon == TrailShape.PLATE && blow.seen ? SLAM + (m.attacker() == attacker && at == start ? hold : 0) : 0, m.attacker() * 31 + (int) ticks);
    }

    /** Hurt by a blow whose blade is still on the way: the red and the kick of the legs wait for it too. */
    public static boolean waiting(int entity) { for (int i = 0; i < WAITING.size(); i++) if (WAITING.get(i).message.target() == entity) return true; return false; }
    public static float walk(int entity, float amount) { for (int i = 0; i < WAITING.size(); i++) if (WAITING.get(i).message.target() == entity) return Math.min(amount, WAITING.get(i).walk); return amount; }

    /** Ticks the presentation of this entity is behind real time: subtract from its animation age. 0 when it is not paused. */
    public static float lag(int entity, float partial) {
        if (entity != attacker && entity != target) return 0; double since = now(partial) - start; return (float) (since - HitPause.warp(since, hold));
    }
    /** Lean of a body right now: degrees, and the axis to turn around in the world; null when it stands. */
    public static float[] lean(int entity, float partial) {
        var l = LEANS.get(entity); if (l == null) return null; double real = now(partial) - l.start, k = HitReaction.lean(real, real - lag(entity, partial));
        if (real > HitReaction.SETTLE + HitPause.HEAVY + HitPause.CATCH_UP) LEANS.remove(entity); return k <= 0 ? null : new float[]{(float) (l.degrees * k), (float) l.z, 0, (float) -l.x};
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { attacker = target = touched = toucher = -1; start = touch = -1e9; LEANS.clear(); WAITING.clear(); BladeTrail.clear(); }
}
