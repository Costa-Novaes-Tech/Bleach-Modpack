package com.bleachmod.client.impact;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.visual.BladeContact;
import com.bleachmod.init.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.*;

/**
 * Trail of a basic attack (RV-1). The blade is sampled from the matrix the weapon was really drawn with, so guard and tip are exact in third
 * and in first person, for every player on screen. Two layers: a cutout body that burns away instead of fading (no sorting, the target stays
 * readable) and a soft additive light over it that follows the flash option. Pieces come loose from the edge.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class BladeTrail {
    private static final RenderType BODY = RenderType.entityCutoutNoCull(Reference.id("textures/entity/impact/trail.png")), LIGHT = RenderType.eyes(Reference.id("textures/entity/impact/trail_glow.png"));
    private static final int SAMPLES = 64, MAX_TRACKS = 24, ROWS = 8, COLUMNS = 40, SMOOTH = 7, FINE = 640, LOOSE = 256; private static final double RANGE = 48, CUTOFF = .1;
    /** Farther than an arm and a blade can go between two frames: a teleport. A distance and not a speed, because as a hit pause starts the pose still moves while this clock almost stands. */
    private static final double JUMP = 7;
    /** The strike begins when the tip comes forward again after the wind-up, from less than BEHIND blocks in front of the body unless it is a thrust (that one is only real if the tip got STRETCHED blocks ahead; before that the arm is just swaying), not before these ticks of the swing, and lasts at most this long or until the arm has been STILL, in blocks per tick at the tip, for STOPPED ticks: after the body the blade goes on much slower than it came. */
    private static final double READY = 1.6, FORWARD = .7, STRIKE = 2.6, BEHIND = 1, STRETCHED = 2.1, STOPPED = .4, STILL = .9, HAMMER_BEFORE = 1.6, HAMMER_AFTER = 3;

    // Scale the local first-person plate around the tip, including its glow and camera-facing edge.
    private static final double PLATE_VIEW_WIDTH = .23, PLATE_VIEW_LIFE = 1.5, PLATE_VIEW_PIECES = 3;

    /** Ring of blade positions of one player. In the vanilla first person hand they are in view space; otherwise in the world. */
    private static final class Track {
        final double[] time = new double[SAMPLES]; final double[][] at = new double[SAMPLES][6]; final boolean[] cut = new boolean[SAMPLES]; int head = -1, count; boolean view, swinging; TrailShape shape; String name;
        final double[][] even = new double[COLUMNS][8]; boolean shaped; double low; double swing = -1000, strike = -1000, end = -1000, slow, reach, sweepX, sweepZ, sweepTime = -1e9, shed; int seed;
        int index(int back) { return (head - back + SAMPLES * 2) % SAMPLES; }
    }
    private static final Map<Integer, Track> TRACKS = new LinkedHashMap<>();
    private static final Matrix4f UNVIEW = new Matrix4f(); private static double camX, camY, camZ; private static float worldScale = 1; private static boolean level;
    /** Cost of the last frame in nanoseconds, for the QA capture. */
    public static long buildNs, drawNs; public static int quads; private static long captureNs;
    private BladeTrail() { }

    static void clear() { TRACKS.clear(); level = false; Arrays.fill(BORN, -1e9); }
    private static Track track(int id) { if (TRACKS.size() >= MAX_TRACKS && !TRACKS.containsKey(id)) TRACKS.remove(TRACKS.keySet().iterator().next()); return TRACKS.computeIfAbsent(id, k -> new Track()); }
    /** A swing began. */
    public static void swing(AbstractClientPlayer p, float upswing, String animation) { var t = track(p.getId()); t.swing = ImpactClock.ticks(); t.strike = -1000; t.end = -1000; t.name = animation; t.seed = (int) t.swing * 31 + p.getId(); }
    static String swingName(int id) { var t = TRACKS.get(id); return t == null ? null : t.name; }
    /** Where the point of this blade is in the world, as it was drawn last, into {@code out}; the guard goes into the next three. False when it is not on screen. */
    public static boolean point(int id, double[] out) {
        var t = TRACKS.get(id); if (t == null || t.count == 0 || Math.abs(ImpactClock.now(Minecraft.getInstance().getFrameTime()) - t.time[t.head]) > 4) return false; double[] a = t.at[t.head]; var tip = new Vector3f((float) a[3], (float) a[4], (float) a[5]); var guard = new Vector3f((float) a[0], (float) a[1], (float) a[2]);
        if (!t.view) { System.arraycopy(a, 3, out, 0, 3); System.arraycopy(a, 0, out, 3, 3); return true; } UNVIEW.transformPosition(tip); UNVIEW.transformPosition(guard); out[0] = tip.x + camX; out[1] = tip.y + camY; out[2] = tip.z + camZ; out[3] = guard.x + camX; out[4] = guard.y + camY; out[5] = guard.z + camZ; return true;
    }
    /** The blade was drawn just now on a body in the world, and not in the hand of the first person view. */
    public static boolean onBody(int id) { var t = TRACKS.get(id); return t != null && t.count > 0 && !t.view && Math.abs(clock(id, Minecraft.getInstance().getFrameTime()) - t.time[t.head]) < .6; }
    /** This blade is in the part of its blow that leaves a trail. */
    public static boolean cutting(int id) { var t = TRACKS.get(id); return t != null && t.count > 0 && t.cut[t.head]; }
    /** Was this blade on screen just now? */
    static boolean drawn(int id, double now) { var t = TRACKS.get(id); return t != null && t.count > 1 && t.shape != null && Math.abs(now - t.time[t.head]) < 1.5; }
    /** Walks the strike that already happened when the server answers; true when the blade is past the body, or has stopped. */
    static boolean replay(int id, double[] box, BladeContact.Pass pass) {
        var t = TRACKS.get(id); if (t == null || t.shape == TrailShape.PLATE || t.strike < t.swing) return false; double late = ImpactClock.ticks() - clock(id, 0);
        for (int back = t.count - 2; back >= 0; back--) { int a = t.index(back + 1), b = t.index(back); if (t.time[b] >= t.strike && t.time[b] <= t.strike + STRIKE) pass.move(t.at[a], t.at[b], box, t.time[a] + late, t.time[b] + late); }
        return passed(t, pass);
    }
    /** A sweep is over when the blade leaves the body behind; the tip of a thrust wobbles, so it is only over when the arm stops. */
    private static boolean passed(Track t, BladeContact.Pass pass) { return pass.over() && (t.shape != TrailShape.PLATE || t.at[t.head][4] < t.low) && !thrusts(t) || pass.near() && t.strike >= t.swing && t.end >= t.strike; }
    /** {@code low}: height the heavy blade has to come down to before passing beside the body counts. */
    static boolean passed(int id, BladeContact.Pass pass, double low) { var t = TRACKS.get(id); if (t != null) t.low = low; return t != null && passed(t, pass); }
    /** Horizontal direction the tip is going, for the reaction of who was hit; zero when nothing swung just now. */
    static Vec3 sweep(int id) { var t = TRACKS.get(id); var world = Minecraft.getInstance().level; return t == null || t.view || world == null || ImpactClock.ticks() - t.sweepTime > 3 ? Vec3.ZERO : new Vec3(t.sweepX, 0, t.sweepZ); }

    /** Null for fists and for anything that is not a Zanpakuto. A sealed blade is always the katana, whoever it belongs to. */
    static TrailShape shape(LivingEntity who) {
        var stack = who.getMainHandItem(); if (SheathedWeapon.is(stack)) return null; if (stack.is(ModItems.NOZARASHI.get())) return TrailShape.PLATE; if (stack.is(ModItems.ASAUCHI.get())) return TrailShape.KATANA;
        TrailShape own = stack.is(ModItems.SENBONZAKURA.get()) ? TrailShape.PETAL : stack.is(ModItems.HYORINMARU.get()) ? TrailShape.ICE : stack.is(ModItems.RYUJIN_JAKKA.get()) ? TrailShape.FIRE : stack.is(ModItems.BENIHIME.get()) ? TrailShape.THREAD : null;
        return own == null ? null : PlayerCapability.get(who instanceof net.minecraft.world.entity.player.Player p ? p : null).map(d -> d.getCharacter().getActiveForm().equals("sealed")).orElse(true) ? TrailShape.KATANA : own;
    }
    private static boolean localPlate(Minecraft mc, Track t, int key) {
        return t.shape == TrailShape.PLATE && key >= 0 && mc.player != null && key == mc.player.getId() && mc.options.getCameraType().isFirstPerson();
    }
    private static double clock(int id, float partial) { return ImpactClock.ticks() + partial - ImpactClock.lag(id, partial); }

    public static void capture(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        if (com.bleachmod.client.kido.SteelGhost.drawing()) return; // an image of him, somewhere else
        var mc = Minecraft.getInstance(); if (!(who instanceof AbstractClientPlayer p) || mc.level == null || stack != p.getMainHandItem()) return; boolean hand = context.firstPerson(); if (!hand && !level) return; // the inventory draws players too
        if (!hand && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
        var shape = shape(p); if (shape == null) { TRACKS.remove(p.getId()); return; } long began = System.nanoTime();
        var t = track(p.getId()); if (t.view != hand || t.shape != shape) { t.count = 0; t.head = -1; t.view = hand; t.shape = shape; }
        double now = clock(p.getId(), mc.getFrameTime()); if (t.count > 0 && now - t.time[t.head] < .02) return; boolean big = shape == TrailShape.PLATE;
        if (big) { if (p.swinging && (!t.swinging || p.swingTime == 0)) { t.swing = ImpactClock.ticks() + (hand ? 1.8 : 3.6); t.seed = (int) t.swing * 31 + p.getId(); t.name = "nozarashi"; } t.swinging = p.swinging; } // vanilla swing: no wind-up in the rules, but the arm has one
        pose.pushPose(); mc.getItemRenderer().getModel(stack, mc.level, p, 0).getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5, -.5, -.5); var m = pose.last().pose();
        boolean cleaver = big && !PlayerCapability.get(p).map(d -> d.getCharacter().getActiveForm().equals("sealed")).orElse(true);
        Vector3f guard = cleaver ? new Vector3f(3, 4, 8) : new Vector3f(7.6F, 8.4F, 8), tip = cleaver ? new Vector3f(22.3F, 26.7F, 8) : big ? new Vector3f(22.7F, 21, 8) : new Vector3f(22.9F, 21.6F, 8);
        m.transformPosition(guard.div(16)); m.transformPosition(tip.div(16)); pose.popPose(); t.head = (t.head + 1) % SAMPLES; t.count = Math.min(SAMPLES, t.count + 1); double[] a = t.at[t.head]; t.time[t.head] = now;
        if (hand) { // the hand has its own field of view: same place on the screen, seen by the camera of the world
            float k = RenderSystem.getProjectionMatrix().m11() / worldScale; a[0] = guard.x * k; a[1] = guard.y * k; a[2] = guard.z; a[3] = tip.x * k; a[4] = tip.y * k; a[5] = tip.z;
        } else { UNVIEW.transformPosition(guard); UNVIEW.transformPosition(tip); a[0] = guard.x + camX; a[1] = guard.y + camY; a[2] = guard.z + camZ; a[3] = tip.x + camX; a[4] = tip.y + camY; a[5] = tip.z + camZ; }
        t.cut[t.head] = false; if (t.count < 2) return; double[] b = t.at[t.index(1)]; double dt = now - t.time[t.index(1)]; if (dt > 3) return;
        double wx = hand ? 0 : (p.getX() - p.xo) * dt, wy = hand ? 0 : (p.getY() - p.yo) * dt, wz = hand ? 0 : (p.getZ() - p.zo) * dt, dx = a[3] - b[3] - wx, dy = a[4] - b[4] - wy, dz = a[5] - b[5] - wz, gone = Math.sqrt(dx * dx + dy * dy + dz * dz), speed = gone / dt; // walking is not swinging
        if (gone > JUMP) return;
        if (big) t.cut[t.head] = now > t.swing - HAMMER_BEFORE && now < t.swing + HAMMER_AFTER && speed > (hand ? .17 : .34);
        else {
            double yaw = Math.toRadians(p.getYRot()), ahead = (dz * Math.cos(yaw) - dx * Math.sin(yaw)) / dt, since = now - t.swing, front = (a[5] - p.getZ()) * Math.cos(yaw) - (a[3] - p.getX()) * Math.sin(yaw);
            if ((t.strike < t.swing || t.end >= t.strike && now - t.end > .3) && since > READY && since < 9 && ahead > FORWARD && (thrusts(t) || front < BEHIND)) { t.strike = now; t.slow = t.reach = 0; t.end = -1000; }
            if (t.strike >= t.swing && t.end < t.strike) { t.slow = speed < STILL ? t.slow + dt : 0; t.reach = Math.max(t.reach, front);
                if (now - t.strike > STRIKE || t.slow > STOPPED) { t.end = now; if (thrusts(t) && t.reach < STRETCHED) { t.strike = -1000; Arrays.fill(t.cut, false); } } else t.cut[t.head] = true; }
            if (t.strike >= t.swing && now - t.strike < STRIKE + 1 && !hand) ImpactClock.swept(p, b, a, t.time[t.index(1)], now);
        }
        if (big && !hand) ImpactClock.swept(p, b, a, t.time[t.index(1)], now);
        if (t.cut[t.head]) {
            if (!hand) { double l = Math.max(.01, Math.sqrt(dx * dx + dz * dz)); t.sweepX = dx / l; t.sweepZ = dz / l; t.sweepTime = ImpactClock.ticks(); }
            if (t.shape != TrailShape.FIRE || !com.bleachmod.client.kido.FlameBlade.burns(p.getId())) shed(t, b, a, dt, gone, mc, localPlate(mc, t, p.getId()));
        }
        captureNs += System.nanoTime() - began;
    }

    // The weapon of a story boss is not a held item: its renderer says where it is. One boss may leave several trails, so they have keys of their own, below zero.
    private static final int LANES = 8;
    private static int entity(int key) { return key < 0 ? (-1 - key) / LANES : key; }
    /** From {@code guard} to {@code tip}, in the world. {@code first}: a new cut begins here. {@code back}: ticks ago, since a fast weapon needs several positions per frame. */
    public static void boss(int id, int lane, TrailShape shape, Vec3 guard, Vec3 tip, double back, boolean first) {
        if (tip.distanceToSqr(camX, camY, camZ) > RANGE * RANGE) return; long began = System.nanoTime(); var t = track(-1 - (id * LANES + lane)); if (first || t.shape != shape) { t.count = 0; t.head = -1; t.shape = shape; } double now = clock(id, Minecraft.getInstance().getFrameTime()) - back; if (t.count > 0 && now - t.time[t.head] < .02) return;
        t.head = (t.head + 1) % SAMPLES; t.count = Math.min(SAMPLES, t.count + 1); double[] a = t.at[t.head]; a[0] = guard.x; a[1] = guard.y; a[2] = guard.z; a[3] = tip.x; a[4] = tip.y; a[5] = tip.z; t.time[t.head] = now; t.cut[t.head] = true; captureNs += System.nanoTime() - began;
    }

    @SubscribeEvent public static void stage(RenderLevelStageEvent e) {
        var mc = Minecraft.getInstance(); if (mc.level == null) { clear(); return; }
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { e.getPoseStack().last().pose().invert(UNVIEW); var c = e.getCamera().getPosition(); camX = c.x; camY = c.y; camZ = c.z; worldScale = e.getProjectionMatrix().m11(); level = true; return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; level = false; if (TRACKS.isEmpty()) return;
        long began = System.nanoTime(); var view = e.getPoseStack().last().pose(); var buffers = mc.renderBuffers().bufferSource(); float light = VisualComfort.flash(); quads = 0; VertexConsumer out = null;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1 && light <= 0) break; out = null;
            for (var it = TRACKS.entrySet().iterator(); it.hasNext(); ) {
                var entry = it.next(); var t = entry.getValue(); int id = entity(entry.getKey()); var who = mc.level.getEntity(id); if (who == null) { it.remove(); continue; } if (t.count < 2 || t.shape == null || who.distanceToSqr(camX, camY, camZ) > RANGE * RANGE) continue;
                if (t.view && !(who == mc.player && mc.options.getCameraType().isFirstPerson())) continue;
                boolean compact = localPlate(mc, t, entry.getKey()); double life = compact ? PLATE_VIEW_LIFE : t.shape.life;
                double now = clock(id, e.getPartialTick()); if (now - t.time[t.head] > life + 1) continue;
                EVEN = t.even; if (pass == 0) t.shaped = arc(t, now, life) > 0; if (!t.shaped) continue; if (t.shape == TrailShape.FIRE && com.bleachmod.client.kido.FlameBlade.burns(id)) { if (pass == 0) com.bleachmod.client.kido.FlameBlade.sweep(id, t.even, life, t.view ? UNVIEW : null, camX, camY, camZ); continue; } if (out == null) out = buffers.getBuffer(pass == 0 ? BODY : LIGHT); white = t.shape == TrailShape.PETAL && com.bleachmod.client.particle.HakuteikenLight.phase(id) == com.bleachmod.client.particle.HakuteikenLight.FORM; ribbon(t, view, out, pass == 1 ? light : 0, life, compact);
            }
            if (pass == 0) out = loose(ImpactClock.ticks() + e.getPartialTick(), view, out, buffers);
            if (out != null) { long t = System.nanoTime(); buffers.endBatch(pass == 0 ? BODY : LIGHT); spent += System.nanoTime() - t; }
        }
        drawNs = spent; buildNs = System.nanoTime() - began - spent + captureNs; spent = captureNs = 0;
    }
    private static long spent;

    // ---- shape: guard, tip, age and distance along the tip; first every sample joined by arcs, then evenly spaced and smoothed ----
    private static final double[][] RAW = new double[FINE][8], NEXT = new double[COLUMNS][8]; private static double[][] EVEN; private static final double[] C = new double[6];
    private static int arc(Track t, double now, double life) {
        if (thrusts(t)) return lance(t, now);
        int n = 0;
        for (int back = 0; back < t.count - 1 && n < FINE - 14; back++) {
            int a = t.index(back), b = t.index(back + 1); if (!t.cut[a]) { if (n > 0) break; continue; } if (now - t.time[a] > life) break;
            double[] A = t.at[a], Z = t.at[b]; double far = Math.sqrt((A[3] - Z[3]) * (A[3] - Z[3]) + (A[4] - Z[4]) * (A[4] - Z[4]) + (A[5] - Z[5]) * (A[5] - Z[5])); int steps = Math.max(1, Math.min(12, (int) Math.ceil(far / .2)));
            for (int k = n == 0 ? 0 : 1; k <= steps; k++) { double f = k / (double) steps; BladeContact.between(A, Z, f, C); double[] c = RAW[n]; System.arraycopy(C, 0, c, 0, 6); c[6] = now - (t.time[a] + (t.time[b] - t.time[a]) * f); double[] p = RAW[Math.max(0, n - 1)]; c[7] = n == 0 ? 0 : p[7] + Math.sqrt((c[3] - p[3]) * (c[3] - p[3]) + (c[4] - p[4]) * (c[4] - p[4]) + (c[5] - p[5]) * (c[5] - p[5])); n++; }
        }
        if (n < 2 || RAW[n - 1][7] < .25) return 0; double total = RAW[n - 1][7];
        for (int i = 0, j = 0; i < COLUMNS; i++) { double at = total * i / (COLUMNS - 1); while (j < n - 2 && RAW[j + 1][7] < at) j++; double[] p = RAW[j], q = RAW[j + 1]; double f = Math.max(0, Math.min(1, (at - p[7]) / Math.max(1e-6, q[7] - p[7]))); for (int k = 0; k < 8; k++) EVEN[i][k] = p[k] + (q[k] - p[k]) * f; }
        for (int pass = 0; pass < SMOOTH; pass++) { // no corner survives; the blade keeps its length
            for (int i = 1; i < COLUMNS - 1; i++) for (int k = 0; k < 6; k++) NEXT[i][k] = (EVEN[i - 1][k] + 2 * EVEN[i][k] + EVEN[i + 1][k]) / 4;
            for (int i = 1; i < COLUMNS - 1; i++) { double[] c = EVEN[i], s = NEXT[i]; double was = length(c), is = Math.max(.01, length(s)), k = was / is; for (int q = 0; q < 3; q++) { c[q + 3] = s[q] + (s[q + 3] - s[q]) * k; c[q] = s[q]; } }
        }
        return COLUMNS;
    }
    static boolean thrusts(int id) { var t = TRACKS.get(id); return t != null && thrusts(t); }
    private static boolean thrusts(Track t) { return t.name != null && (t.name.contains("stab") || t.name.contains("thrust")); }
    /** In a thrust the tip hardly travels and the arm wobbles, so its path would be a knot: the trail is a lance along the blade, longer as the arm stretches. */
    private static int lance(Track t, double now) {
        int back = 0; while (back < t.count - 1 && !t.cut[t.index(back)]) back++; int i = t.index(back); if (!t.cut[i] || t.time[i] < t.strike || now - t.time[i] > t.shape.life) return 0;
        double[] a = t.at[i]; double size = Math.max(.01, length(a)), x = (a[3] - a[0]) / size, y = (a[4] - a[1]) / size, z = (a[5] - a[2]) / size, reach = .5 + 1.35 * smooth((t.time[i] - t.strike) / 1.1), nose = .45 * smooth((t.time[i] - t.strike) / .8);
        for (int k = 0; k < COLUMNS; k++) { double u = k / (COLUMNS - 1.0), d = nose - (nose + reach) * u; double[] c = EVEN[k]; c[3] = a[3] + x * d; c[4] = a[4] + y * d; c[5] = a[5] + z * d; c[0] = c[3] - x; c[1] = c[4] - y; c[2] = c[5] - z; c[6] = now - t.time[i] + u; c[7] = (nose + reach) * u; }
        return COLUMNS;
    }
    private static double length(double[] c) { double x = c[3] - c[0], y = c[4] - c[1], z = c[5] - c[2]; return Math.sqrt(x * x + y * y + z * z); }

    /** The blade of the Hakuteiken cuts in white. */
    private static boolean white;
    private static final float[] IN = new float[3], OUT = new float[3], LAST_IN = new float[3], LAST_OUT = new float[3];
    /** {@code light} 0: the body. Otherwise the additive layer at that strength. */
    private static void ribbon(Track t, Matrix4f view, VertexConsumer out, float light, double life, boolean compact) {
        var shape = t.shape; quads += COLUMNS - 1; float row = (white ? TrailShape.KATANA : shape).row() / (float) ROWS, lastU = 0; int lastColor = 0, lastAlpha = 0; boolean glow = light > 0; double widen = thrusts(t) && !t.view && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? 1.35 : 1;
        for (int i = 0; i < COLUMNS; i++) {
            double[] c = EVEN[i], q = EVEN[Math.min(COLUMNS - 1, i + 1)], p = EVEN[Math.max(0, i - 1)]; double bx = c[3] - c[0], by = c[4] - c[1], bz = c[5] - c[2], length = Math.max(.01, Math.sqrt(bx * bx + by * by + bz * bz)), vx = p[3] - q[3], vy = p[4] - q[4], vz = p[5] - q[5], v = Math.max(1e-6, Math.sqrt(vx * vx + vy * vy + vz * vz));
            // A thrust moves along the blade, and a ribbon between guard and tip would have no width: there the trail is a strip that faces the camera.
            double along = Math.abs(bx * vx + by * vy + bz * vz) / (length * v), thrust = smooth((along - .62) / .3); double ex = c[3] - (t.view ? 0 : camX), ey = c[4] - (t.view ? 0 : camY), ez = c[5] - (t.view ? 0 : camZ), sx = vy * ez - vz * ey, sy = vz * ex - vx * ez, sz = vx * ey - vy * ex, s = Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
            // A flat cut at eye height shows only its edge: it leans towards the camera just enough to be seen.
            double nx = by * vz - bz * vy, ny = bz * vx - bx * vz, nz = bx * vy - by * vx, facing = Math.abs(nx * ex + ny * ey + nz * ez) / Math.max(1e-6, Math.sqrt((nx * nx + ny * ny + nz * nz) * (ex * ex + ey * ey + ez * ez))); if (thrust < 1) thrust = Math.max(thrust, .55 * smooth((.34 - facing) / .26));
            double u = i / (COLUMNS - 1.0), age = Math.max(0, Math.min(1, c[6] / life)), taper = Math.sqrt(smooth(u / .16)) * Math.pow(Math.max(0, 1 - Math.pow(u, 2.2)), .75); if (i == 0) taper = .12; // u: 0 at the blade, 1 where the strike began; thin at both ends
            double outer = 1 + shape.outer * (.35 + .65 * taper), from = outer - (outer - shape.inner) * taper * (1 - .35 * age * age), wide = (.05 + (outer - shape.inner) * length * .2) * taper * (glow ? 1.5 : 1) * widen, rise = shape.rise * age * age; if (glow) { from -= .12 * taper; outer += .14 * taper; }
            if (compact) { from = lerp(1, from, PLATE_VIEW_WIDTH); outer = lerp(1, outer, PLATE_VIEW_WIDTH); wide *= PLATE_VIEW_WIDTH; }
            sx *= wide / s; sy *= wide / s; sz *= wide / s;
            for (int k = 0; k < 3; k++) { double g = c[k], b = k == 0 ? bx : k == 1 ? by : bz, side = k == 0 ? sx : k == 1 ? sy : sz, tip = c[k + 3], up = k == 1 && !t.view ? rise : 0; IN[k] = (float) (lerp(g + b * from, tip - side, thrust) + up * .5 - origin(t, k)); OUT[k] = (float) (lerp(g + b * outer, tip + side, thrust) + up - origin(t, k)); }
            // The texture's alpha says when each pixel goes: raising the bar with age makes the trail fall apart from its far end.
            double gone = Math.min(1, age * (.62 + .5 * u) + .25 * u * u * u); int alpha = (int) Math.max(26, 255 * CUTOFF / Math.max(CUTOFF, gone)), color = mix(white ? 0xFFFFFF : shape.fresh, white ? 0xB9A4FF : shape.old, age); float tu = (float) (1 - u);
            if (gone >= 1) alpha = 0; if (glow) { double k = light * .62 * (1 - age) * (1 - age) * (1 - .6 * u); color = scale(white ? 0xA98BFF : shape.light, k); alpha = 255; }
            if (i > 0) { vertex(out, view, t.view, LAST_OUT, lastU, row + .002F, lastColor, lastAlpha); vertex(out, view, t.view, OUT, tu, row + .002F, color, alpha); vertex(out, view, t.view, IN, tu, row + 1F / ROWS - .002F, color, alpha); vertex(out, view, t.view, LAST_IN, lastU, row + 1F / ROWS - .002F, lastColor, lastAlpha); }
            System.arraycopy(IN, 0, LAST_IN, 0, 3); System.arraycopy(OUT, 0, LAST_OUT, 0, 3); lastU = tu; lastColor = color; lastAlpha = alpha;
        }
    }
    private static double origin(Track t, int axis) { return t.view ? 0 : axis == 0 ? camX : axis == 1 ? camY : camZ; }

    // ---- loose pieces: embers, splinters, petals, chips. A fixed pool, always in the world ----
    private static final double[] BORN = new double[LOOSE]; private static final float[][] PIECE = new float[LOOSE][11]; private static int slot; static { Arrays.fill(BORN, -1e9); }
    private static final java.util.Random RANDOM = new java.util.Random();
    private static void shed(Track t, double[] from, double[] to, double dt, double gone, Minecraft mc, boolean compact) {
        var s = t.shape; if (s.pieces == 0) return; float share = switch (mc.options.particles().get()) { case ALL -> 1; case DECREASED -> .5F; case MINIMAL -> .15F; } * (VisualComfort.reducedMotion() ? .5F : 1);
        t.shed += gone / 5 * (compact ? PLATE_VIEW_PIECES : s.pieces) * share; RANDOM.setSeed(t.seed + t.head * 7919L); double[] c = C;
        while (t.shed >= 1) {
            t.shed--; double f = RANDOM.nextDouble(), q = .62 + .5 * RANDOM.nextDouble(); if (compact) q = lerp(1, q, PLATE_VIEW_WIDTH); BladeContact.between(from, to, f, c); double x = c[0] + (c[3] - c[0]) * q, y = c[1] + (c[4] - c[1]) * q, z = c[2] + (c[5] - c[2]) * q, vx = (to[3] - from[3]) / dt, vy = (to[4] - from[4]) / dt, vz = (to[5] - from[5]) / dt;
            if (t.view) { var a = new Vector3f((float) x, (float) y, (float) z); UNVIEW.transformPosition(a); x = a.x + camX; y = a.y + camY; z = a.z + camZ; a.set((float) vx, (float) vy, (float) vz); UNVIEW.transformDirection(a); vx = a.x; vy = a.y; vz = a.z; }
            float keep = s == TrailShape.ICE ? .055F : s == TrailShape.PLATE ? .05F : .028F, spread = s == TrailShape.FIRE ? .05F : s == TrailShape.PLATE ? .1F : .035F, size = switch (s) { case FIRE -> .032F; case ICE -> .085F; case PETAL -> .085F; case PLATE -> .075F; default -> .05F; };
            float[] p = PIECE[slot]; BORN[slot] = ImpactClock.ticks() + mc.getFrameTime(); slot = (slot + 1) % LOOSE; p[0] = (float) (x - Math.floor(camX)); p[1] = (float) (y - Math.floor(camY)); p[2] = (float) (z - Math.floor(camZ)); p[3] = (float) (vx * keep + (RANDOM.nextDouble() - .5) * spread); p[4] = (float) (vy * keep + (RANDOM.nextDouble() - .3) * spread); p[5] = (float) (vz * keep + (RANDOM.nextDouble() - .5) * spread);
            p[6] = size * (.65F + .7F * RANDOM.nextFloat()); p[7] = s.ordinal() * 4 + RANDOM.nextInt(4); p[8] = 7 + 7 * RANDOM.nextFloat(); p[9] = RANDOM.nextFloat() * 6.283F; p[10] = (RANDOM.nextFloat() - .5F) * .7F; BASE[(slot + LOOSE - 1) % LOOSE] = new long[]{(long) Math.floor(camX), (long) Math.floor(camY), (long) Math.floor(camZ)};
        }
    }
    private static final long[][] BASE = new long[LOOSE][];
    /** Gravity per shape, in blocks per tick squared; embers go up. */
    private static float pull(int shape) { return shape == TrailShape.FIRE.ordinal() ? .0035F : shape == TrailShape.PETAL.ordinal() ? -.0022F : shape == TrailShape.PLATE.ordinal() ? -.018F : -.010F; }
    private static VertexConsumer loose(double now, Matrix4f view, VertexConsumer out, MultiBufferSource buffers) {
        float rx = view.m00(), ry = view.m10(), rz = view.m20(), ux = view.m01(), uy = view.m11(), uz = view.m21();
        for (int i = 0; i < LOOSE; i++) {
            float[] p = PIECE[i]; float age = (float) (now - BORN[i]); if (age < 0 || age > p[8]) continue; int shape = (int) p[7] / 4; float drag = (1 - (float) Math.exp(-.16F * age)) / .16F, left = age / p[8], size = p[6] * (left > .7F ? (1 - left) / .3F : 1), turn = p[9] + p[10] * age;
            float x = (float) (BASE[i][0] - camX) + p[0] + p[3] * drag, y = (float) (BASE[i][1] - camY) + p[1] + p[4] * drag + pull(shape) * age * age, z = (float) (BASE[i][2] - camZ) + p[2] + p[5] * drag; if (x * x + y * y + z * z < .5F || x * x + y * y + z * z > RANGE * RANGE) continue; // never glued to the eye
            float c = (float) Math.cos(turn) * size, s = (float) Math.sin(turn) * size, fold = shape == TrailShape.PETAL.ordinal() ? .35F + .65F * Math.abs((float) Math.sin(age * .45F + p[9])) : 1, ax = rx * c + ux * s, ay = ry * c + uy * s, az = rz * c + uz * s, bx = (ux * c - rx * s) * fold, by = (uy * c - ry * s) * fold, bz = (uz * c - rz * s) * fold;
            quads++; if (out == null) out = buffers.getBuffer(BODY); float u0 = p[7] % 4 / 16F + (shape % 2) * .5F, v0 = .75F + (shape / 2) / 16F; int color = shape == TrailShape.FIRE.ordinal() ? mix(0xFFFFFF, 0xC03010, left) : 0xFFFFFF;
            corner(out, view, x - ax - bx, y - ay - by, z - az - bz, u0, v0 + .0625F, color); corner(out, view, x + ax - bx, y + ay - by, z + az - bz, u0 + .0625F, v0 + .0625F, color); corner(out, view, x + ax + bx, y + ay + by, z + az + bz, u0 + .0625F, v0, color); corner(out, view, x - ax + bx, y - ay + by, z - az + bz, u0, v0, color);
        }
        return out;
    }
    private static void corner(VertexConsumer out, Matrix4f view, float x, float y, float z, float u, float v, int c) { out.vertex(view, x, y, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex(); }

    private static double lerp(double a, double b, double f) { return a + (b - a) * f; }
    private static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static int mix(int a, int b, double f) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return r; }
    private static int scale(int c, double k) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) ((c >> s & 255) * k) << s; return r; }
    private static final Matrix4f IDENTITY = new Matrix4f();
    private static void vertex(VertexConsumer out, Matrix4f view, boolean local, float[] p, float u, float v, int c, int alpha) { out.vertex(local ? IDENTITY : view, p[0], p[1], p[2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex(); }
}
