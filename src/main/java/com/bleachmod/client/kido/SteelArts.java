package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.network.s2c.SenbonArtS2C;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What the sealed Senbonzakura draws: the flat cut, the Senka, the tendon cut and the standing blade. Here is what the server said and where everything stands; how each one looks is in {@link SteelShow}.
 * Every place is a function of the time, so what ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SteelArts {
    static final int CUT = SenbonArtS2C.CUT, SENKA = SenbonArtS2C.SENKA, TENDON = SenbonArtS2C.TENDON, STILL = SenbonArtS2C.STILL; static final double CUT_OFF = 4, STEP = 14, CLOSE = 12; private static final int MAX = 16, MAX_WOUNDS = 96;
    /** A body the art touches: feet, height and width, as seen last. Who dies or goes away leaves them here, and the cut opens where it was. */
    static final class Body { final int id; double x = Double.NaN, y, z, tall = 1.8, wide = .6; /** While it is held; the end is not a number until somebody lets it go. */ double held = Double.NaN, free = Double.NaN; Body(int id) { this.id = id; } }
    /** One blow on one body. {@code nx, nz}: towards who looked when it opened. */
    static final class Wound { final Body body; final int blow; final double t; double nx = Double.NaN, nz; Wound(Body body, int blow, double t) { this.body = body; this.blow = blow; this.t = t; } }
    /** A blow the still blade held. */
    static final class Touch { final double t; final Vec3 from; double x = Double.NaN, y, z; Touch(double t, Vec3 from) { this.t = t; this.from = from; } }
    /** One use of one of them. Times are ticks since it began; no number: it did not happen. */
    static final class Art {
        final int id, owner, task; double start; Vec3 from, to; float yaw; double step = Double.NaN, until = Double.NaN, end = Double.NaN; boolean went; final double seed;
        final Map<Integer, Body> bodies = new LinkedHashMap<>(); final List<Wound> wounds = new ArrayList<>(); final List<Touch> touches = new ArrayList<>();
        /** Feet of its owner and where he looks, now. */ double x, y, z, fx, fz = 1; boolean ground = true; final double[] blade = new double[6]; boolean bladeSeen;
        /** Where the point and the guard were on the last frames. */ final double[][] tips = new double[20][7]; int tip = -1, tipCount; double[] floor;
        Art(SenbonArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task(); this.start = start; seed = id * 7.31 % 50; tell(m); x = from.x; y = from.y; z = from.z; look(m.yaw()); }
        void tell(SenbonArtS2C m) { from = m.from(); to = m.to(); yaw = m.yaw(); }
        void look(float yaw) { double a = Math.toRadians(yaw); fx = -Math.sin(a); fz = Math.cos(a); }
        Body body(int id) { return bodies.computeIfAbsent(id, Body::new); }
        /** 0 while it runs, 1 when it was cut short and is gone. */
        double gone(double t) { return Double.isNaN(end) ? 0 : SealedShow.smooth((t - end) / CUT_OFF); }
        /** The way of the art over the ground: the look of the cut, the line of the step. */
        void way(double[] out) { double wx = to.x - from.x, wz = to.z - from.z, l = Math.sqrt(wx * wx + wz * wz); if (task == CUT || l < .05) { double a = Math.toRadians(yaw); out[0] = -Math.sin(a); out[1] = Math.cos(a); } else { out[0] = wx / l; out[1] = wz / l; } }
    }
    private static final Map<Integer, Art> ARTS = new LinkedHashMap<>(); private static ClientLevel world;
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */
    public static long costNs, drawNs; public static int drawn;
    private SteelArts() { }

    public static void accept(SenbonArtS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; if (world != mc.level) { clear(); world = mc.level; } double now = ImpactClock.arrival(); var a = ARTS.get(m.id());
        if (m.state()) {
            if (a == null) { if (ARTS.size() >= MAX) ARTS.remove(ARTS.keySet().iterator().next()); ARTS.put(m.id(), a = new Art(m, now - m.age())); if (m.task() == SENKA && m.age() > STEP) step(mc, a, m, STEP); }
            else a.tell(m);
            double t = late(a, m, now); if (m.task() == TENDON && m.size() > 0) hold(a, m, Math.max(CLOSE, t)); if (m.task() == STILL) a.until = m.size(); return;
        }
        if (a == null) return; double t = late(a, m, now);
        switch (m.task()) {
            case SenbonArtS2C.STEP -> step(mc, a, m, t);
            case SenbonArtS2C.HIT -> { double[] way = new double[2]; a.way(way); for (int id : m.targets()) { var b = wound(mc, a, id, (int) m.size(), t); if (b == null || a.task == TENDON || !(mc.level.getEntity(id) instanceof LivingEntity body)) continue; // who is held has a bow of its own
                double wx = m.size() > 0 ? -way[0] : way[0], wz = m.size() > 0 ? -way[1] : way[1]; /* what opens behind his back folds the body away from him */ if (a.task == CUT) { double rx = b.x - a.x, rz = b.z - a.z, l = Math.max(.1, Math.sqrt(rx * rx + rz * rz)); wx = rz / l + wx * .3; wz = -rx / l + wz * .3; } ImpactClock.struck(body, new Vec3(wx, 0, wz).normalize()); } }
            case SenbonArtS2C.TOUCH -> { if (a.touches.size() >= 8) a.touches.remove(0); a.touches.add(new Touch(t, m.to())); }
            case SenbonArtS2C.END -> { if (!Double.isNaN(a.end)) return; a.end = t; for (var b : a.bodies.values()) if (Double.isNaN(b.free)) b.free = t; }
            default -> { }
        }
    }
    /** Its age now; the drawing is never behind the tick the server is on. */
    private static double late(Art a, SenbonArtS2C m, double now) { if (now - a.start < m.age()) a.start = now - m.age(); return now - a.start; }
    private static void step(Minecraft mc, Art a, SenbonArtS2C m, double t) {
        a.tell(m); a.went = m.size() > 0; a.step = t; for (int id : m.targets()) wound(mc, a, id, 0, t);
        if (m.targets().isEmpty()) { var hit = mc.level.clip(new ClipContext(a.to, a.to.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); a.to = hit.getType() == HitResult.Type.MISS ? a.to.add(0, -1.4, 0) : hit.getLocation(); } // with nobody there, it is told from the eyes
    }
    private static void hold(Art a, SenbonArtS2C m, double t) { a.until = Math.max(t, m.age() + m.size()); for (int id : m.targets()) { var b = a.body(id); if (Double.isNaN(b.held)) b.held = t; } for (var b : a.bodies.values()) if (Double.isNaN(b.free) && !m.targets().contains(b.id)) b.free = t; }
    /** The same blow is told twice when it is also the step: only the first one counts. */
    private static Body wound(Minecraft mc, Art a, int id, int blow, double t) {
        for (var w : a.wounds) if (w.body.id == id && w.blow == blow) return null; if (a.wounds.size() >= MAX_WOUNDS) return null; var b = a.body(id); follow(mc, b, 1); a.wounds.add(new Wound(b, blow, t)); return b;
    }
    private static void follow(Minecraft mc, Body b, float partial) { if (mc.level.getEntity(b.id) instanceof LivingEntity e && (e.isAlive() || Double.isNaN(b.x))) { b.x = Mth.lerp(partial, e.xo, e.getX()); b.y = Mth.lerp(partial, e.yo, e.getY()); b.z = Mth.lerp(partial, e.zo, e.getZ()); b.tall = e.getBbHeight(); b.wide = e.getBbWidth(); } }
    public static void clear() { ARTS.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }

    /** Whose tendon was cut bows and sinks, and tries to rise before each new cut: degrees, the axis to turn around in the world, and how far down; null when it stands. */
    public static float[] bow(LivingEntity who, float partial) {
        if (ARTS.isEmpty()) return null; double now = ImpactClock.now(partial); for (var a : ARTS.values()) { if (a.task != TENDON) continue; var b = a.bodies.get(who.getId()); if (b == null || Double.isNaN(b.held)) continue; double t = now - a.start, free = Double.isNaN(b.free) ? a.until : b.free, k = 1 - SealedShow.smooth((t - free) / 5); if (k <= 0 || t < b.held) continue;
            double lean = 17 * out((t - b.held) / 2.5), sink = .13 * SealedShow.smooth((t - b.held) / 2); if (!still()) for (int next = 32; next < free + 5; next += 20) { double u = SealedShow.smooth((t - next + 5) / 4.5) * (1 - out((t - next) / 2.5)); lean -= 11 * u; sink -= .09 * u; }
            double yaw = Math.toRadians(Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)); return new float[]{(float) (lean * k), (float) Math.cos(yaw), 0, (float) Math.sin(yaw), who.onGround() ? (float) (Math.max(0, sink) * k * Math.min(1, who.getBbHeight() / 1.8)) : 0}; }
        return null;
    }
    static double out(double v) { v = 1 - SealedShow.clamp(v); return 1 - v * v * v; }
    static boolean still() { return SealedArts.still(); }

    // ---- one frame ----
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; drawn = 0; if (ARTS.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.level != world) { clear(); return; }
        long start = System.nanoTime(); float partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition(); ARTS.values().removeIf(a -> now - a.start > SteelShow.length(a) || !Double.isNaN(a.end) && now - a.start - a.end > CUT_OFF + 1); if (ARTS.isEmpty()) return;
        SteelShow.begin(mc, partial); KidoMaterial.begin(cam.x, cam.y, cam.z); for (var a : ARTS.values()) { double t = now - a.start; follow(mc, a, t, partial); SteelShow.draw(a, t); }
        long built = System.nanoTime(); var model = RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); RenderSystem.applyModelViewMatrix(); KidoMaterial.end(); model.popPose(); RenderSystem.applyModelViewMatrix(); drawn = KidoMaterial.quads; drawNs = System.nanoTime() - built; costNs = built - start;
    }
    /** The owner, his blade and the bodies move while it lasts. */
    private static void follow(Minecraft mc, Art a, double t, float partial) {
        var who = mc.level.getEntity(a.owner); if (who != null && (a.task == STILL || t < STEP)) { a.x = Mth.lerp(partial, who.xo, who.getX()); a.y = Mth.lerp(partial, who.yo, who.getY()); a.z = Mth.lerp(partial, who.zo, who.getZ()); a.ground = who.onGround(); if (a.task == STILL) a.look(who.getViewYRot(partial)); }
        a.bladeSeen = BladeTrail.point(a.owner, a.blade); if (a.bladeSeen && (a.task == CUT || a.task == TENDON) && t < 16) { a.tip = (a.tip + 1) % a.tips.length; a.tipCount = Math.min(a.tips.length, a.tipCount + 1); a.tips[a.tip][0] = t; System.arraycopy(a.blade, 0, a.tips[a.tip], 1, 6); }
        for (var b : a.bodies.values()) follow(mc, b, partial);
    }
    /** Height of the ground under a place, or not a number. */
    static double floor(Minecraft mc, double x, double y, double z) { var hit = mc.level.clip(new ClipContext(new Vec3(x, y + 1.2, z), new Vec3(x, y - 3, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return hit.getType() == HitResult.Type.MISS || hit.isInside() ? Double.NaN : hit.getLocation().y; }
}
