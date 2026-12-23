package com.bleachmod.client.impact;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.posture.SheathedWeapon;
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
 * and in first person, for every player on screen. It fades from the guard to the tip. Drawn cutout: no sorting, nothing white over the target.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class BladeTrail {
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(Reference.id("textures/entity/impact/trail.png"));
    private static final int SAMPLES = 48, STEPS = 6, MAX_TRACKS = 24, ROWS = 8; private static final double RANGE = 48;
    /** Slower than this, in blocks per tick at the tip, the blade is being carried and not swung. */
    private static final float SWUNG = .34F;
    /** Farther than an arm and a blade can go between two frames: a teleport. A distance and not a speed, because as a hit pause starts the pose still moves while this clock almost stands. */
    private static final double JUMP = 7;
    /** The trail is the strike, not the wind-up: from a little before the blow lands until the arm has crossed. */
    private static final double BEFORE = 1.6, AFTER = 3.6, TURN = .9;

    /** Ring of blade positions of one player. In the vanilla first person hand they are in view space; otherwise in the world. */
    private static final class Track {
        final double[] time = new double[SAMPLES]; final double[][] at = new double[SAMPLES][6]; final boolean[] cut = new boolean[SAMPLES]; int head = -1, count; boolean view; TrailShape shape; double blow = -1000; boolean swinging; double sweepX, sweepZ, sweepTime = -1e9;
        int index(int back) { return (head - back + SAMPLES * 2) % SAMPLES; }
    }
    private static final Map<Integer, Track> TRACKS = new LinkedHashMap<>();
    private static final Matrix4f UNVIEW = new Matrix4f(); private static double camX, camY, camZ; private static float worldScale = 1; private static boolean level;
    private BladeTrail() { }

    static void clear() { TRACKS.clear(); level = false; }
    private static Track track(int id) { if (TRACKS.size() >= MAX_TRACKS && !TRACKS.containsKey(id)) TRACKS.remove(TRACKS.keySet().iterator().next()); return TRACKS.computeIfAbsent(id, k -> new Track()); }
    /** A swing began; its blow lands after this many ticks. */
    public static void swing(AbstractClientPlayer p, float upswing) { track(p.getId()).blow = p.level().getGameTime() + upswing; }
    /** Horizontal direction the tip is going, for the reaction of who was hit; zero when nothing swung just now. */
    static Vec3 sweep(int id) { var t = TRACKS.get(id); var world = Minecraft.getInstance().level; return t == null || t.view || world == null || world.getGameTime() - t.sweepTime > 3 ? Vec3.ZERO : new Vec3(t.sweepX, 0, t.sweepZ); }

    /** Null for fists and for anything that is not a Zanpakuto. A sealed blade is always the katana, whoever it belongs to. */
    static TrailShape shape(LivingEntity who) {
        var stack = who.getMainHandItem(); if (SheathedWeapon.is(stack)) return null; if (stack.is(ModItems.NOZARASHI.get())) return TrailShape.PLATE; if (stack.is(ModItems.ASAUCHI.get())) return TrailShape.KATANA;
        TrailShape own = stack.is(ModItems.SENBONZAKURA.get()) ? TrailShape.PETAL : stack.is(ModItems.HYORINMARU.get()) ? TrailShape.ICE : stack.is(ModItems.RYUJIN_JAKKA.get()) ? TrailShape.FIRE : stack.is(ModItems.BENIHIME.get()) ? TrailShape.THREAD : null;
        return own == null ? null : PlayerCapability.get(who instanceof net.minecraft.world.entity.player.Player p ? p : null).map(d -> d.getCharacter().getActiveForm().equals("sealed")).orElse(true) ? TrailShape.KATANA : own;
    }
    private static double clock(int id, float partial) { return Minecraft.getInstance().level.getGameTime() + partial - ImpactClock.lag(id, partial); }

    public static void capture(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        var mc = Minecraft.getInstance(); if (!(who instanceof AbstractClientPlayer p) || mc.level == null || stack != p.getMainHandItem()) return; boolean hand = context.firstPerson(); if (!hand && !level) return; // the inventory draws players too
        if (!hand && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
        var shape = shape(p); if (shape == null) { TRACKS.remove(p.getId()); return; }
        var t = track(p.getId()); if (t.view != hand || t.shape != shape) { t.count = 0; t.head = -1; t.view = hand; t.shape = shape; }
        double now = clock(p.getId(), mc.getFrameTime()); if (t.count > 0 && now - t.time[t.head] < .02) return;
        if (shape == TrailShape.PLATE) { if (p.swinging && (!t.swinging || p.swingTime == 0)) t.blow = mc.level.getGameTime() + (hand ? 1.8 : 3.6); t.swinging = p.swinging; } // vanilla swing: no wind-up in the rules, but the arm has one
        pose.pushPose(); mc.getItemRenderer().getModel(stack, mc.level, p, 0).getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5, -.5, -.5); var m = pose.last().pose();
        boolean big = shape == TrailShape.PLATE, cleaver = big && !PlayerCapability.get(p).map(d -> d.getCharacter().getActiveForm().equals("sealed")).orElse(true);
        Vector3f guard = cleaver ? new Vector3f(3, 4, 8) : new Vector3f(7.6F, 8.4F, 8), tip = cleaver ? new Vector3f(22.3F, 26.7F, 8) : big ? new Vector3f(25.2F, 24, 8) : new Vector3f(22.9F, 21.6F, 8);
        m.transformPosition(guard.div(16)); m.transformPosition(tip.div(16)); pose.popPose(); t.head = (t.head + 1) % SAMPLES; t.count = Math.min(SAMPLES, t.count + 1); double[] a = t.at[t.head]; t.time[t.head] = now;
        if (hand) { // the hand has its own field of view: same place on the screen, seen by the camera of the world
            float k = RenderSystem.getProjectionMatrix().m11() / worldScale; a[0] = guard.x * k; a[1] = guard.y * k; a[2] = guard.z; a[3] = tip.x * k; a[4] = tip.y * k; a[5] = tip.z;
        } else { UNVIEW.transformPosition(guard); UNVIEW.transformPosition(tip); a[0] = guard.x + camX; a[1] = guard.y + camY; a[2] = guard.z + camZ; a[3] = tip.x + camX; a[4] = tip.y + camY; a[5] = tip.z + camZ; }
        t.cut[t.head] = false; if (t.count < 2) return; double[] b = t.at[t.index(1)]; double dt = now - t.time[t.index(1)]; if (dt > 3) return;
        double wx = hand ? 0 : (p.getX() - p.xo) * dt, wy = hand ? 0 : (p.getY() - p.yo) * dt, wz = hand ? 0 : (p.getZ() - p.zo) * dt, dx = a[3] - b[3] - wx, dy = a[4] - b[4] - wy, dz = a[5] - b[5] - wz, speed = Math.sqrt(dx * dx + dy * dy + dz * dz) / dt; // walking is not swinging
        boolean attacking = now > t.blow - BEFORE && now < t.blow + AFTER; t.cut[t.head] = attacking && speed > (hand ? SWUNG * .5F : SWUNG) && speed * dt < JUMP;
        if (t.cut[t.head] && t.count > 2 && t.cut[t.index(1)]) { // the blade turned back: before the blow lands, what came so far was the wind-up; after it, the arm is returning
            double[] c = t.at[t.index(2)]; double px = b[3] - c[3], py = b[4] - c[4], pz = b[5] - c[5]; if (dx * px + dy * py + dz * pz < -.25 * speed * dt * Math.sqrt(px * px + py * py + pz * pz)) {
                if (now > t.blow + TURN) { t.cut[t.head] = false; t.blow = now - AFTER; } else for (int i = 1; i < t.count; i++) t.cut[t.index(i)] = false;
            }
        }
        if (t.cut[t.head] && !hand) { double l = Math.max(.01, Math.sqrt(dx * dx + dz * dz)); t.sweepX = dx / l; t.sweepZ = dz / l; t.sweepTime = mc.level.getGameTime(); }
    }

    @SubscribeEvent public static void stage(RenderLevelStageEvent e) {
        var mc = Minecraft.getInstance(); if (mc.level == null) { clear(); return; }
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { e.getPoseStack().last().pose().invert(UNVIEW); var c = e.getCamera().getPosition(); camX = c.x; camY = c.y; camZ = c.z; worldScale = e.getProjectionMatrix().m11(); level = true; return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; level = false; if (TRACKS.isEmpty()) return;
        var view = e.getPoseStack().last().pose(); var buffers = mc.renderBuffers().bufferSource(); VertexConsumer out = null;
        for (var it = TRACKS.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next(); var t = entry.getValue(); var who = mc.level.getEntity(entry.getKey()); if (who == null) { it.remove(); continue; } if (t.count < 2 || t.shape == null || who.distanceToSqr(camX, camY, camZ) > RANGE * RANGE) continue;
            if (t.view && !(who == mc.player && mc.options.getCameraType().isFirstPerson())) continue; double now = clock(entry.getKey(), e.getPartialTick()); if (now - t.time[t.head] > t.shape.life) continue;
            if (out == null) out = buffers.getBuffer(TYPE); draw(t, now, view, out);
        }
        if (out != null) buffers.endBatch(TYPE);
    }

    // one column of the ribbon: guard side, tip side, age and distance along the tip
    private static final int COLUMNS = (SAMPLES - 1) * STEPS + 1; private static final double[][] COLUMN = new double[COLUMNS][8];
    private static void draw(Track t, double now, Matrix4f view, VertexConsumer out) {
        int n = 0;
        for (int back = 0; back < t.count - 1 && now - t.time[t.index(back)] < t.shape.life; back++) {
            if (!t.cut[t.index(back)]) { if (n > 1) ribbon(t, n, view, out); n = 0; continue; }
            int a = t.index(back), b = t.index(back + 1), before = back > 0 && t.cut[t.index(back - 1)] ? t.index(back - 1) : a, after = back + 2 < t.count ? t.index(back + 2) : b;
            for (int k = n == 0 ? 0 : 1; k <= STEPS; k++) { double f = k / (double) STEPS; double[] c = COLUMN[n]; for (int i = 0; i < 6; i++) c[i] = curve(t.at[before][i], t.at[a][i], t.at[b][i], t.at[after][i], f); turn(t.at[a], t.at[b], f, c); c[6] = (now - (t.time[a] + (t.time[b] - t.time[a]) * f)) / t.shape.life; double[] p = COLUMN[Math.max(0, n - 1)]; c[7] = n == 0 ? 0 : p[7] + Math.sqrt((c[3] - p[3]) * (c[3] - p[3]) + (c[4] - p[4]) * (c[4] - p[4]) + (c[5] - p[5]) * (c[5] - p[5])); n++; }
        }
        if (n > 1) ribbon(t, n, view, out);
    }
    /** A fast blade crosses half a circle between two frames: the tip then goes around the guard, and not straight through the body. */
    private static void turn(double[] a, double[] b, double f, double[] c) {
        double ax = a[3] - a[0], ay = a[4] - a[1], az = a[5] - a[2], bx = b[3] - b[0], by = b[4] - b[1], bz = b[5] - b[2], la = Math.sqrt(ax * ax + ay * ay + az * az), lb = Math.sqrt(bx * bx + by * by + bz * bz); if (la < .05 || lb < .05) return;
        double angle = Math.acos(Math.max(-1, Math.min(1, (ax * bx + ay * by + az * bz) / (la * lb)))), sin = Math.sin(angle); if (angle < .6 || sin < .02) return;
        double from = Math.sin((1 - f) * angle) / sin / la, to = Math.sin(f * angle) / sin / lb, length = la + (lb - la) * f;
        c[3] = c[0] + (ax * from + bx * to) * length; c[4] = c[1] + (ay * from + by * to) * length; c[5] = c[2] + (az * from + bz * to) * length;
    }
    private static double curve(double a, double b, double c, double d, double f) { return .5 * (2 * b + f * ((c - a) + f * ((2 * a - 5 * b + 4 * c - d) + f * (3 * b - a - 3 * c + d)))); }

    private static final float[] IN = new float[3], OUT = new float[3], LAST_IN = new float[3], LAST_OUT = new float[3];
    private static void ribbon(Track t, int n, Matrix4f view, VertexConsumer out) {
        double total = COLUMN[n - 1][7]; if (total < .25) return; var shape = t.shape; float row = shape.ordinal() / (float) ROWS, lastU = 0; int lastColor = 0;
        for (int i = 0; i < n; i++) {
            double[] c = COLUMN[i], q = COLUMN[Math.min(n - 1, i + 1)], p = COLUMN[Math.max(0, i - 1)]; double bx = c[3] - c[0], by = c[4] - c[1], bz = c[5] - c[2], length = Math.max(.01, Math.sqrt(bx * bx + by * by + bz * bz)), vx = p[3] - q[3], vy = p[4] - q[4], vz = p[5] - q[5], v = Math.max(1e-6, Math.sqrt(vx * vx + vy * vy + vz * vz));
            // A thrust moves along the blade, and a ribbon between guard and tip would have no width: there the trail is a strip that faces the camera.
            double along = Math.abs(bx * vx + by * vy + bz * vz) / (length * v), thrust = smooth((along - .72) / .22); double ex = c[3] - (t.view ? 0 : camX), ey = c[4] - (t.view ? 0 : camY), ez = c[5] - (t.view ? 0 : camZ), sx = vy * ez - vz * ey, sy = vz * ex - vx * ez, sz = vx * ey - vy * ex, s = Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz)), wide = .06 + (1 - shape.inner) * length * .16; sx *= wide / s; sy *= wide / s; sz *= wide / s;
            double age = Math.max(0, Math.min(1, c[6])), from = shape.inner + (1 - shape.inner) * age * age, to = 1 + shape.outer * (1 - age * .6), shrink = 1 - age, rise = shape.rise * age * age;
            for (int k = 0; k < 3; k++) { double g = c[k], b = k == 0 ? bx : k == 1 ? by : bz, side = k == 0 ? sx : k == 1 ? sy : sz, tip = c[k + 3], up = k == 1 && !t.view ? rise : 0; IN[k] = (float) (lerp(g + b * from, tip - side * shrink, thrust) + up * .35 - origin(t, k)); OUT[k] = (float) (lerp(g + b * to, tip + side * shrink, thrust) + up - origin(t, k)); }
            float u = (float) (1 - c[7] / total); int color = mix(shape.fresh, shape.old, age); 
            if (i > 0) { vertex(out, view, t.view, LAST_OUT, lastU, row + .002F, lastColor); vertex(out, view, t.view, OUT, u, row + .002F, color); vertex(out, view, t.view, IN, u, row + 1F / ROWS - .002F, color); vertex(out, view, t.view, LAST_IN, lastU, row + 1F / ROWS - .002F, lastColor); }
            System.arraycopy(IN, 0, LAST_IN, 0, 3); System.arraycopy(OUT, 0, LAST_OUT, 0, 3); lastU = u; lastColor = color;
        }
    }
    private static double origin(Track t, int axis) { return t.view ? 0 : axis == 0 ? camX : axis == 1 ? camY : camZ; }
    private static double lerp(double a, double b, double f) { return a + (b - a) * f; }
    private static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static int mix(int a, int b, double f) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return r; }
    private static final Matrix4f IDENTITY = new Matrix4f();
    private static void vertex(VertexConsumer out, Matrix4f view, boolean local, float[] p, float u, float v, int c) { out.vertex(local ? IDENTITY : view, p[0], p[1], p[2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex(); }
}
