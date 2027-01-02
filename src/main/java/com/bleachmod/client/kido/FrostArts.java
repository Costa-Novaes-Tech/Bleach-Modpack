package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What the server told about the arts of the sealed Hyorinmaru: where each one stands and since when; how each one looks is in {@link FrostShow}.
 * Every answer is a function of the time, so what ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FrostArts {
    private static final int MAX = 16, MAX_HITS = 32, MAX_TOUCHES = 8; private static final double GONE = 4, DRAWN = 46, SWEPT = 43, COATED = 120;
    /** One blow on one body: its feet and size, as seen last. */
    static final class Hit { final int target; final double t; double x = Double.NaN, y, z, tall = 1.8, wide = .6; Hit(int target, double t) { this.target = target; this.t = t; } }
    /** A blow the frost held. */
    static final class Touch { final double t; final Vec3 from; Touch(double t, Vec3 from) { this.t = t; this.from = from; } }
    /** One use of one of them. Times are ticks since it began; no number: it did not happen. */
    static final class Art {
        final int id, owner, task; double start; Vec3 from, to; float yaw; double until = Double.NaN, end = Double.NaN; int chilled = -1;
        final List<Hit> hits = new ArrayList<>(); final List<Touch> touches = new ArrayList<>();
        /** Feet of its owner, where he looks and where his body is turned, now. */ double x, y, z, look, body; final double[] blade = new double[6]; boolean bladeSeen, there;
        /** Where the point of the blade was on the last frames. */ final double[][] tips = new double[20][7]; int tip = -1, tipCount;
        /** Where the scabbard was when it came apart: its mouth, and the way to its end. */ double[] scabbard; final FrostGround[] ground = new FrostGround[4]; double seed;
        Art(BladeArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task(); this.start = start; tell(m); seed = id * 7.31 % 50; x = from.x; y = from.y; z = from.z; look = body = m.yaw(); }
        void tell(BladeArtS2C m) { from = m.from(); to = m.to(); yaw = m.yaw(); }
        void chill(BladeArtS2C m) { if (task == BladeArtS2C.SHOVE && m.size() > 0 && !m.targets().isEmpty()) { chilled = m.targets().get(0); until = m.size(); } }
        double last() { return task == BladeArtS2C.DRAW ? DRAWN : task == BladeArtS2C.SWEEP ? SWEPT : task == BladeArtS2C.COAT ? COATED : Double.isNaN(until) ? 20 : until; }
        /** 0 while it runs, 1 when it was cut short and is gone. */
        double gone(double t) { return Double.isNaN(end) ? 0 : SealedShow.smooth((t - end) / GONE); }
        boolean alive(double t) { return t <= last() && (Double.isNaN(end) || t <= end + GONE); }
    }
    private static final Map<Integer, Art> ARTS = new LinkedHashMap<>(); private static ClientLevel world;
    private FrostArts() { }

    public static void accept(BladeArtS2C m) {
        if (DragonArts.accept(m) || CrescentThrow.accept(m)) return;
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; if (world != mc.level) { clear(); world = mc.level; } double now = ImpactClock.arrival(); var a = ARTS.get(m.id());
        if (m.state()) {
            if (a == null) { ARTS.values().removeIf(old -> !old.alive(now - old.start)); if (ARTS.size() >= MAX) ARTS.remove(ARTS.keySet().iterator().next()); ARTS.put(m.id(), a = new Art(m, now - m.age())); }
            else a.tell(m);
            late(a, m, now); a.chill(m); return;
        }
        if (a == null) return; double t = late(a, m, now);
        switch (m.task()) {
            case BladeArtS2C.HIT -> { a.chill(m); for (int id : m.targets()) { if (a.hits.size() >= MAX_HITS) a.hits.remove(0); var hit = new Hit(id, t); follow(mc, hit, 1); a.hits.add(hit); if (mc.level.getEntity(id) instanceof LivingEntity body) { double q = Math.toRadians(a.yaw); ImpactClock.struck(body, new Vec3(-Math.sin(q), 0, Math.cos(q))); } } }
            case BladeArtS2C.TOUCH -> { if (a.touches.size() >= MAX_TOUCHES) a.touches.remove(0); a.touches.add(new Touch(t, m.to())); }
            case BladeArtS2C.END -> { if (Double.isNaN(a.end)) a.end = t; }
            default -> { }
        }
    }
    /** Its age now; the drawing is never behind the tick the server is on. */
    private static double late(Art a, BladeArtS2C m, double now) { if (now - a.start < m.age()) a.start = now - m.age(); return now - a.start; }

    /** The newest art of this kind still alive that matches, or null. */
    private static Art find(int task, java.util.function.Predicate<Art> which, double now) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.level != world) return null; Art found = null; for (var a : ARTS.values()) if (a.task == task && which.test(a) && a.alive(now - a.start)) found = a; return found;
    }
    private static double age(int task, int owner, float partial) { double now = ImpactClock.now(partial); var a = find(task, x -> x.owner == owner, now); return a == null ? Double.NaN : now - a.start; }
    /** Age of the last draw still alive. */
    public static double draw(int owner, float partial) { return age(BladeArtS2C.DRAW, owner, partial); }
    /** Age of the frost over the body of its owner. */
    public static double coat(int owner, float partial) { return age(BladeArtS2C.COAT, owner, partial); }
    /** Ticks since the frost held a blow. */
    public static double sinceTouch(int owner, float partial) {
        double now = ImpactClock.now(partial); var a = find(BladeArtS2C.COAT, x -> x.owner == owner, now); return a == null || a.touches.isEmpty() ? Double.NaN : now - a.start - a.touches.get(a.touches.size() - 1).t;
    }
    /** Age of the frost on who was shoved. */
    public static double chilled(int target, float partial) { double now = ImpactClock.now(partial); var a = find(BladeArtS2C.SHOVE, x -> x.chilled == target, now); return a == null ? Double.NaN : now - a.start; }
    /** The age, of the same clock as {@link #chilled}, at which that frost ends. */
    public static double chilledUntil(int target) { var a = find(BladeArtS2C.SHOVE, x -> x.chilled == target, ImpactClock.now(0)); return a == null ? Double.NaN : Double.isNaN(a.end) ? a.until : Math.min(a.end, a.until); }

    // ---- what is white, and how much ----
    private static double ph(double t, double a, double b) { return SealedShow.smooth((t - a) / (b - a)); }
    /** How much of its frost each part of a body has, 0 to 1. {@code spread}: for a body of any shape, how far from the chest it goes; 0 to 1. */
    public record Coat(float head, float chest, float sword, float arm, float legs, float spread, boolean chill) { }
    private static Art coated(int owner, double now) { return ARTS.isEmpty() ? null : find(BladeArtS2C.COAT, x -> x.owner == owner, now); }
    /** The frost over this body now, or null: its own, or what a shove left on it. */
    public static Coat on(int entity, float partial) { var own = own(entity, partial); if (own != null) return own; var bound = CrescentThrow.bound(entity, partial); return bound != null ? bound : DragonArts.bitten(entity, partial); }
    private static Coat own(int entity, float partial) {
        if (ARTS.isEmpty()) return null; double now = ImpactClock.now(partial); var a = coated(entity, now);
        if (a != null) {
            double t = now - a.start, all = (1 - .30 * SealedShow.clamp((t - 30) / 82)) * (1 - Math.pow(SealedShow.clamp((t - 113) / 6), 2)) * (1 - a.gone(t)), held = 0; for (var h : a.touches) if (t >= h.t) held = Math.max(held, .45 * Math.exp(-(t - h.t) / 7)); // where a blow fell some of it is gone for a while
            return all <= .01 ? null : new Coat((float) (all * ph(t, 5, 12)), (float) (all * ph(t, 3.5, 10) * (1 - held)), (float) (all * ph(t, 1, 5.5)), (float) (all * ph(t, 5, 11) * (1 - held)), (float) (all * ph(t, 7, 13)), 1, false);
        }
        a = find(BladeArtS2C.SHOVE, x -> x.chilled == entity, now); if (a == null) return null; double t = now - a.start, whole = a.until - 6, k = (t - 6) / Math.max(8, whole), left = 1 - a.gone(t); if (t < 6 || Double.isNaN(whole)) return null; boolean brief = whole < 40; // who shakes it off soon has it on the chest and the arms only
        double chest = ph(t, 6, 8) * (1 - ph(k, .70, 1.06)) * left, arms = ph(t, 6.6, 9.5) * (1 - ph(k, .47, .87)) * left, legs = brief ? 0 : ph(t, 7.5, 11) * (1 - ph(k, .57, .95)) * left, head = brief ? 0 : ph(t, 7, 10) * (1 - ph(k, .43, .77)) * left;
        return chest <= .01 ? null : new Coat((float) seen(head), (float) seen(chest), (float) seen(arms), (float) (seen(arms) * 1.16), (float) (seen(legs) * 1.35), (float) ((brief ? .45 : 1) * SealedShow.clamp(.25 + .75 * ph(t, 6, 11)) * (1 - .8 * ph(k, .45, 1))), true);
    }
    /** The last of it goes all at once: under four fifths of that amount the texture has little to show, and it must last as long as the cold. */
    static double seen(double k) { return (.80 + .20 * k) * Math.min(1, k * 9); }
    /** How much of the blade is white, from the guard: the clock of the frost. From 22 to 116 it goes back from the point to the guard. */
    static double rime(int owner, float partial) {
        double now = ImpactClock.now(partial); var a = coated(owner, now); if (a == null) return 0; double t = now - a.start; return ph(t, .6, 5) * (1 - .94 * SealedShow.clamp((t - 22) / 94)) * (t < 117 ? 1 : SealedShow.clamp((119.5 - t) / 2.5)) * (1 - a.gone(t));
    }
    /** The sleeve seen from inside keeps the same time as the blade: whole at first, only the hand at the end. */
    public static float sleeve(int owner, float partial) {
        double now = ImpactClock.now(partial); var a = coated(owner, now); if (a == null) return 0; double t = now - a.start; return (float) (ph(t, 1, 5) * (1 - .70 * SealedShow.clamp((t - 22) / 94)) * (1 - ph(t, 115, 119.5)) * (1 - a.gone(t)));
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. {@code worn}: what the frost on bodies and blades took since then; it counts as building. */
    public static long costNs, drawNs, worn; public static int drawn;
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; drawn = 0; if (ARTS.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.level != world) { clear(); return; }
        long start = System.nanoTime(); float partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition(); ARTS.values().removeIf(a -> !a.alive(now - a.start)); if (ARTS.isEmpty()) return;
        FrostShow.begin(mc, partial); KidoMaterial.begin(cam.x, cam.y, cam.z); for (var a : ARTS.values()) { double t = now - a.start; follow(mc, a, t, partial); FrostShow.draw(a, t); }
        long built = System.nanoTime(); var model = RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); RenderSystem.applyModelViewMatrix(); KidoMaterial.end(); model.popPose(); RenderSystem.applyModelViewMatrix(); drawn = KidoMaterial.quads; FrostSheet.flush(e.getPoseStack().last().pose(), cam); drawNs = System.nanoTime() - built; costNs = built - start + worn; worn = 0;
    }
    private static void follow(Minecraft mc, Art a, double t, float partial) {
        a.there = mc.level.getEntity(a.owner) instanceof LivingEntity who; if (a.there) { var who = (LivingEntity) mc.level.getEntity(a.owner); a.x = Mth.lerp(partial, who.xo, who.getX()); a.y = Mth.lerp(partial, who.yo, who.getY()); a.z = Mth.lerp(partial, who.zo, who.getZ()); a.look = who.getViewYRot(partial); a.body = Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot); }
        a.bladeSeen = BladeTrail.point(a.owner, a.blade); if (a.bladeSeen && a.task <= BladeArtS2C.SWEEP && t < 9) { a.tip = (a.tip + 1) % a.tips.length; a.tipCount = Math.min(a.tips.length, a.tipCount + 1); a.tips[a.tip][0] = t; System.arraycopy(a.blade, 0, a.tips[a.tip], 1, 6); }
        for (var h : a.hits) follow(mc, h, partial);
    }
    private static void follow(Minecraft mc, Hit h, float partial) { if (mc.level.getEntity(h.target) instanceof LivingEntity e && (e.isAlive() || Double.isNaN(h.x))) { h.x = Mth.lerp(partial, e.xo, e.getX()); h.y = Mth.lerp(partial, e.yo, e.getY()); h.z = Mth.lerp(partial, e.zo, e.getZ()); h.tall = e.getBbHeight(); h.wide = e.getBbWidth(); } }

    public static void clear() { ARTS.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
