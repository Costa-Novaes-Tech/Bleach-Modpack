package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.NozarashiArtS2C;
import com.bleachmod.common.visual.NozarashiSealedChoreography;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import java.util.*;

/**
 * What the server told about the arts of the sealed Nozarashi: where each one stands and since when, where the blade went, who bows under the weight, and who has the eyepatch off. How each one looks is in {@link NozarashiShow}; the body and the hands of its owner take their clock from here too.
 * Every answer is a function of the time, so what ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class NozarashiArts {
    private static final int MAX = 16, MAX_HITS = 64; private static final double GONE = 4; private static final double[] LASTS = {45, 67, 51, 11, 71};
    /** One body: its feet and size, as seen last; {@code t}: when it was reached. */
    static final class Body { final int id; final double t; double x = Double.NaN, y, z, tall = 1.8, wide = .6; Body(int id, double t) { this.id = id; this.t = t; } boolean seen() { return !Double.isNaN(x); } }
    /** One use of one of them. Times are ticks since it began; no number: it did not happen. */
    static final class Art {
        final int id, owner, task; final float size; double start, end = Double.NaN; Vec3 from; float yaw; boolean bare; final double seed; final List<Body> hits = new ArrayList<>();
        /** Where the blow landed is known, and does not move any more. */ boolean landed;
        /** Feet of its owner, where he looks and where his body is turned, now. */ double x, y, z, look, body; boolean there; float side = 1;
        /** Where the blade went: age, guard, point; filled as it goes, and never further apart than a twentieth of a tick whatever the frames do. */ final double[][] swept = new double[44][7]; int sweptCount; double sweptTo = Double.NaN;
        /** For the drawing: anything it finds once and keeps. */ Object kept;
        Art(NozarashiArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task(); size = m.size(); this.start = start; seed = id * 7.31 % 50; tell(m); x = from.x; y = from.y; z = from.z; look = body = yaw; }
        void tell(NozarashiArtS2C m) { from = m.from(); yaw = m.yaw(); bare = m.bare(); landed = m.age() >= NozarashiArtS2C.lands(task); }
        double lands() { return NozarashiArtS2C.lands(task); }
        double last() { return LASTS[task]; }
        /** 0 while it runs, 1 when it was cut short and is gone. */
        double gone(double t) { return Double.isNaN(end) ? 0 : SealedShow.smooth((t - end) / GONE); }
        boolean alive(double t) { return t <= last() && (Double.isNaN(end) || t <= end + GONE); }
    }
    /** Who has the eyepatch off: how much reiatsu is left, as it is drawn and as it was told, from 0 to 1. */
    static final class Bare { double level, told, since = Double.NaN; double seen = Double.NaN; }
    private static final Map<Integer, Art> ARTS = new LinkedHashMap<>(); private static final Map<Integer, Bare> BARE = new HashMap<>(); private static final Map<Integer, Integer> VIEW = new HashMap<>(); private static ClientLevel world;
    private NozarashiArts() { }

    private static boolean here() { var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return false; if (world != mc.level) { clear(); world = mc.level; } return true; }
    public static void accept(NozarashiArtS2C m) {
        if (!here()) return; var mc = Minecraft.getInstance(); double now = ImpactClock.arrival(); var a = ARTS.get(m.id());
        if (m.state()) {
            if (a == null) { ARTS.values().removeIf(old -> !old.alive(now - old.start)); if (ARTS.size() >= MAX) ARTS.remove(ARTS.keySet().iterator().next()); ARTS.put(m.id(), a = new Art(m, now - m.age())); }
            late(a, m, now); a.tell(m); return;
        }
        if (a == null) return; double t = late(a, m, now);
        if (m.task() == NozarashiArtS2C.END) { if (Double.isNaN(a.end)) a.end = t; return; }
        for (int id : m.targets()) {
            if (a.hits.size() >= MAX_HITS) break; var b = new Body(id, t); follow(mc, b, 1); a.hits.add(b);
            if (a.task == NozarashiArtS2C.CUT && mc.level.getEntity(id) instanceof LivingEntity who) { double q = Math.toRadians(a.yaw), wx = -Math.sin(q), wz = Math.cos(q); double s = a.side; wx += Math.cos(q) * .7 * s; wz += Math.sin(q) * .7 * s; ImpactClock.struck(who, new Vec3(wx, 0, wz).normalize()); } // the diagonal goes to his other side
        }
    }
    /** Its age now; the drawing is never behind the tick the server is on. */
    private static double late(Art a, NozarashiArtS2C m, double now) { if (now - a.start < m.age()) a.start = now - m.age(); return now - a.start; }

    // ---- the eyepatch ----
    /** With the looks of a player: see NozarashiTechniqueService.eyepatchView. */
    public static void eyepatch(int owner, int view) {
        if (!here()) return; VIEW.put(owner, view); int level = view & 3; var b = BARE.get(owner);
        if (level == 0) { if (b != null) b.told = 0; return; } double told = level == 3 ? 1 : level == 2 ? .5 : .2; if (b == null) { BARE.put(owner, b = new Bare()); b.since = ImpactClock.arrival(); } b.told = told;
    }
    /** What the face of this player shows: it goes with the hand that takes it, whatever arrived first. */
    public static boolean onFace(int owner, float partial) {
        boolean off = (VIEW.getOrDefault(owner, 0) & 3) > 0; var g = gesture(owner, partial);
        if (g != null && g.cut() != g.cut()) { if (g.kind().equals(NozarashiSealedChoreography.BARE)) return g.age() < NozarashiSealedChoreography.OFF_FACE; if (g.kind().equals(NozarashiSealedChoreography.COVERED)) return g.age() >= NozarashiSealedChoreography.ON_FACE; }
        return !off;
    }
    /** Its owner does not want it drawn. */
    public static boolean hidden(int owner) { return (VIEW.getOrDefault(owner, 0) & 4) != 0; }
    /** Age of the eyepatch that flies away, and the art it belongs to; null when none does. */
    static Art flying(int owner, float partial) { Art found = null; double now = ImpactClock.now(partial); for (var a : ARTS.values()) if (a.owner == owner && a.task == NozarashiArtS2C.BARE && Double.isNaN(a.end) && now - a.start < 13) found = a; return found; }

    /** The art the body of this player shows: its kind, its age, and how long ago it was cut short, not a number while it was not. */
    public record Gesture(int id, String kind, double age, double cut) { }
    public static Gesture gesture(int owner, float partial) {
        if (ARTS.isEmpty() || Minecraft.getInstance().level != world) return null; double now = ImpactClock.now(partial); Art found = null; for (var a : ARTS.values()) if (a.owner == owner && a.alive(now - a.start)) found = a;
        return found == null ? null : new Gesture(found.id, NozarashiSealedChoreography.KINDS.get(found.task), now - found.start, now - found.start - found.end);
    }

    /** How who is under the weight bows now: degrees, the axis to turn around in the world, and how far down it sinks; null when it stands. It lasts as long as the rule holds it. */
    public static float[] bow(LivingEntity who, float partial) {
        if (ARTS.isEmpty()) return null; double now = ImpactClock.now(partial), k = 0, t = 0; int seed = 0;
        for (var a : ARTS.values()) { if (a.task != NozarashiArtS2C.PRESSURE) continue; double age = now - a.start; for (var b : a.hits) if (b.id == who.getId() && a.alive(age)) { double held = SteelArts.out((age - b.t) / 4) * (1 - SealedShow.smooth((age - NozarashiArtS2C.PRESSURE_LASTS + 2) / 8)) * (1 - a.gone(age)); if (held > k) { k = held; t = age; seed = b.id; } } }
        for (var a : ARTS.values()) { if (a.task != NozarashiArtS2C.KENDO) continue; double age = now - a.start; for (var b : a.hits) if (b.id == who.getId() && a.alive(age)) { double held = SteelArts.out((age - b.t) / 2.5) * (1 - SealedShow.smooth((age - b.t - 16) / 12)) * (1 - a.gone(age)); if (held > k) { k = held; t = 60; seed = b.id; } } } // cut where he stands: he folds, and is not thrown (ep. 202)
        if (k <= 0 || who.deathTime > 0) return null; boolean person = who.getBbHeight() > who.getBbWidth() * 1.6; double tremble = VisualComfort.reducedMotion() ? 0 : .03 * Math.sin(t * 1.9 + seed * 2) * (1 - SealedShow.clamp((t - 8) / 32)), lean = (person ? .46 : .20) * k + tremble * k;
        double yaw = Math.toRadians(Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)); return new float[]{(float) Math.toDegrees(lean), (float) Math.cos(yaw), 0, (float) Math.sin(yaw), who.onGround() ? (float) (.17 * k * Math.min(1, who.getBbHeight() / 1.8)) : 0};
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */
    public static long costNs, drawNs; public static int drawn; /** The camera of the QA capture stands where this body has its eyes, or -1. */ public static int through = -1;
    private static double before = Double.NaN;
    /** Steel, stone and dust among the other things of the world; reiatsu by {@link KidoStage}, which with a shader pack comes after it. */
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        boolean entities = e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES, shining = KidoStage.ours(e); if (!entities && !shining) return; if (entities) { drawn = 0; costNs = drawNs = 0; } if (ARTS.isEmpty() && BARE.isEmpty()) return;
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.level != world) { clear(); return; } float partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition();
        if (entities) solid(mc, e.getPoseStack(), cam, now, partial); if (shining && !(ARTS.isEmpty() && BARE.isEmpty())) KidoStage.draw(e, (pose, late) -> shining(mc, pose, cam, now, partial, late));
    }
    private static void solid(Minecraft mc, com.mojang.blaze3d.vertex.PoseStack pose, Vec3 cam, double now, float partial) {
        long start = OwnLight.time(); double passed = Double.isNaN(before) ? 0 : Mth.clamp(now - before, 0, 2); before = now; ARTS.values().removeIf(a -> !a.alive(now - a.start));
        for (var it = BARE.entrySet().iterator(); it.hasNext(); ) { var b = it.next().getValue(); b.level += Mth.clamp(b.told - b.level, -passed * (b.told == 0 ? .25 : .04), passed * .25); if (b.told == 0 && b.level <= 0) it.remove(); }
        if (ARTS.isEmpty()) return; for (var a : ARTS.values()) follow(mc, a, now - a.start, partial);
        NozarashiShow.begin(mc, partial); KidoMaterial.begin(cam.x, cam.y, cam.z); for (var a : ARTS.values()) NozarashiShow.solid(a, now - a.start); long built = System.nanoTime(); var model = world(pose, false); try { KidoMaterial.end(); } finally { model.popPose(); RenderSystem.applyModelViewMatrix(); }
        drawn += KidoMaterial.quads; fling(mc, pose, cam, now); for (var a : ARTS.values()) NozarashiShow.lifted(a, now - a.start, pose); drawn += PaperDust.flush(pose.last().pose(), cam); costNs += built - start; drawNs += OwnLight.time() - built;
    }
    private static void shining(Minecraft mc, com.mojang.blaze3d.vertex.PoseStack pose, Vec3 cam, double now, float partial, boolean late) {
        long start = OwnLight.time(); OwnLight.shineNs = 0; NozarashiShow.begin(mc, partial); ZarakiLight.begin(cam.x, cam.y, cam.z, VisualComfort.reducedMotion() ? 40 : now); for (var a : ARTS.values()) NozarashiShow.shining(a, now - a.start); for (var b : BARE.entrySet()) if (mc.level.getEntity(b.getKey()) instanceof AbstractClientPlayer p && !p.isInvisible() && p.isAlive()) NozarashiShow.aura(p, b.getValue().level * bare(p.getId(), now), now);
        long built = System.nanoTime(); var model = world(pose, late); try { ZarakiLight.end(); } finally { model.popPose(); RenderSystem.applyModelViewMatrix(); } drawn += ZarakiLight.quads; costNs += built - start; drawNs += OwnLight.time() - built - OwnLight.shineNs;
    }
    /** Everything goes out from the camera: the pose of the world turns it. */
    private static com.mojang.blaze3d.vertex.PoseStack world(com.mojang.blaze3d.vertex.PoseStack pose, boolean late) { var model = RenderSystem.getModelViewStack(); model.pushPose(); if (late) model.setIdentity(); model.mulPoseMatrix(pose.last().pose()); RenderSystem.applyModelViewMatrix(); return model; }
    /** The eyepatch he threw away: a short arc to the side of the hand that held it, turning, and smaller at the end. */
    private static void fling(Minecraft mc, com.mojang.blaze3d.vertex.PoseStack pose, Vec3 cam, double now) {
        for (var a : ARTS.values()) {
            double t = now - a.start, age = t - NozarashiSealedChoreography.LET_GO; if (a.task != NozarashiArtS2C.BARE || !Double.isNaN(a.end) || age < 0 || t > 12 || hidden(a.owner)) continue; double q = Math.toRadians(a.yaw), right = (-1 - .32 * age) * a.side, ahead = .5 + .10 * age, x = a.from.x - Math.cos(q) * right - Math.sin(q) * ahead, y = a.from.y + 1.75 + .16 * age - .030 * age * age, z = a.from.z - Math.sin(q) * right + Math.cos(q) * ahead;
            int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(x, y, z)); var buffers = mc.renderBuffers().bufferSource(); pose.pushPose(); pose.translate(x - cam.x, y - cam.y, z - cam.z); pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-a.yaw)); com.bleachmod.client.model.EyepatchLayer.flying(pose, buffers, (float) age, (float) SealedShow.clamp((12 - t) / 2), light); pose.popPose(); buffers.endBatch();
        }
    }
    /** The fire comes after the strap, and leaves with the hand that puts it back. */
    private static double bare(int owner, double now) {
        double k = 1; for (var a : ARTS.values()) { if (a.owner != owner || !Double.isNaN(a.end)) continue; double t = now - a.start; if (a.task == NozarashiArtS2C.BARE) k = SealedShow.clamp((t - 6) / 4); else if (a.task == NozarashiArtS2C.COVERED) k = 1 - SealedShow.clamp((t - 2.6) / 3.9); } return k;
    }
    private static void follow(Minecraft mc, Art a, double t, float partial) {
        a.there = mc.level.getEntity(a.owner) instanceof LivingEntity;
        if (a.there) { var who = (LivingEntity) mc.level.getEntity(a.owner); a.x = Mth.lerp(partial, who.xo, who.getX()); a.y = Mth.lerp(partial, who.yo, who.getY()); a.z = Mth.lerp(partial, who.zo, who.getZ()); a.look = who.getViewYRot(partial); a.body = Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot); a.side = who.getMainArm() == HumanoidArm.LEFT ? -1 : 1; if (a.task == NozarashiArtS2C.CUT && who instanceof AbstractClientPlayer p) sweep(a, p, t, partial); }
        for (var b : a.hits) follow(mc, b, partial);
    }
    /** From the shoulder to the ground: the ticks on which the blade of the first cuts the air. */
    static final double SWING = 3.7, SWUNG = 5.8;
    /** The blade is where the pose has it: every twentieth of a tick since the last frame gets its place, so that the cut is a curve with few frames too. */
    private static void sweep(Art a, AbstractClientPlayer p, double t, float partial) {
        if (t < SWING || !Double.isNaN(a.end)) return; double from = Double.isNaN(a.sweptTo) ? SWING : a.sweptTo, to = Math.min(t, SWUNG); if (to <= from && a.sweptCount > 0) return; int steps = Math.max(1, (int) Math.ceil((to - from) / .055)); boolean inside = NozarashiShow.eyes(a.owner); double[] tip = new double[3], guard = new double[3];
        for (int i = a.sweptCount == 0 ? 0 : 1; i <= steps && a.sweptCount < a.swept.length; i++) {
            double age = from + (to - from) * i / steps; double[] row = a.swept[a.sweptCount++]; row[0] = age;
            if (inside && p == Minecraft.getInstance().player) { var edge = NozarashiHands.edge(age); if (edge == null || !KidoHands.world(p, new Vector3f(edge[0], edge[1], edge[2]), partial, guard) || !KidoHands.world(p, new Vector3f(edge[3], edge[4], edge[5]), partial, tip)) { a.sweptCount--; continue; } System.arraycopy(guard, 0, row, 1, 3); System.arraycopy(tip, 0, row, 4, 3); }
            else { var edge = NozarashiSealedChoreography.edge(NozarashiSealedChoreography.CUT, age, a.side); double q = Math.toRadians(a.body), s = Math.sin(q), c = Math.cos(q); for (int k = 0; k < 6; k += 3) { row[1 + k] = a.x - c * edge[k] - s * edge[k + 1]; row[2 + k] = a.y + edge[k + 2]; row[3 + k] = a.z - s * edge[k] + c * edge[k + 1]; } }
        }
        a.sweptTo = to;
    }
    private static void follow(Minecraft mc, Body b, float partial) { if (mc.level.getEntity(b.id) instanceof LivingEntity e && (e.isAlive() || !b.seen())) { b.x = Mth.lerp(partial, e.xo, e.getX()); b.y = Mth.lerp(partial, e.yo, e.getY()); b.z = Mth.lerp(partial, e.zo, e.getZ()); b.tall = e.getBbHeight(); b.wide = e.getBbWidth(); } }

    public static void clear() { ARTS.clear(); BARE.clear(); VIEW.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
