package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.common.network.s2c.SenkeiS2C;
import com.bleachmod.common.visual.SenkeiFormation;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.*;

/**
 * The swords of light of the Senkei: four floating rows that form in a wave and turn slowly around the caster, and the same swords diving into their targets in Ikka Senjinka.
 * The server says what they do and since when; everything drawn here is a function of the time, so whatever ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SenkeiSwords {
    private static final class Types extends RenderType {
        private Types() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
        static final RenderType BLADE = create("bleachmod_senkei_blade", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 18, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType LIGHT = create("bleachmod_senkei_light", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
    private static final int N = SenkeiFormation.COUNT, MAX = 8; private static final double WINDOW = 160, PETAL = 24, LATE = 8, CLEAR = .9;
    private static final class Cast {
        final int owner; double began, ikka = Double.NaN, hit = Double.NaN, end = Double.NaN, seen; double cx, cy, cz; boolean placed;
        final double[][] from = new double[N][6], goal = new double[N][3], old = new double[N][3]; final double[] swapped = new double[N]; final int[] aim = new int[N], nth = new int[N], of = new int[N]; int[] ids = {}, share; double[][] body = {}; double fx, fz = 1; double[] ground;
        Cast(int owner) { this.owner = owner; Arrays.fill(swapped, -1e9); Arrays.fill(aim, -1); }
    }
    private static final Map<Integer, Cast> CASTS = new LinkedHashMap<>();
    /** Cost of the last frame in nanoseconds, and quads, for the QA capture. */
    public static long costNs; public static int quads;
    private SenkeiSwords() { }

    public static void accept(SenkeiS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null) return; double now = ImpactClock.arrival(); var c = CASTS.get(m.owner());
        if (m.task() == SenkeiS2C.END) { if (c != null && Double.isNaN(c.end) && Double.isNaN(c.hit)) c.end = now; return; }
        if (m.task() == SenkeiS2C.HIT) { if (c != null && !Double.isNaN(c.ikka)) c.hit = now; for (int k = 0; k < m.targets().size(); k++) struck(mc, m.targets().get(k), m.center(), k < 8); return; }
        if (c == null || m.task() == SenkeiS2C.STAND || !Double.isNaN(c.end) || !Double.isNaN(c.hit)) { if (CASTS.size() >= MAX && c == null) CASTS.remove(CASTS.keySet().iterator().next()); CASTS.put(m.owner(), c = new Cast(m.owner())); c.began = now - m.age(); }
        if (m.task() == SenkeiS2C.STAND) return;
        boolean first = Double.isNaN(c.ikka); if (first) {
            c.ikka = now - m.age(); if (!c.placed) { c.cx = m.center().x; c.cy = m.center().y; c.cz = m.center().z; c.placed = true; if (c.ikka - c.began < SenkeiFormation.FORMED + 5) c.began = c.ikka - SenkeiFormation.FORMED - 5; } // who arrives late finds them standing
            double turned = turned(c, c.ikka); for (int i = 0; i < N; i++) { SenkeiFormation.stand(i, c.ikka - c.began, turned, c.from[i]); c.from[i][0] += c.cx; c.from[i][1] += c.cy; c.from[i][2] += c.cz; }
            var who = mc.level.getEntity(m.owner()); double yaw = Math.toRadians(who == null ? 0 : who.getYRot()); c.fx = -Math.sin(yaw); c.fz = Math.cos(yaw);
        }
        int[] before = null; if (c.share != null && c.ids.length > 0) { before = new int[N]; for (int i = 0; i < N; i++) before[i] = c.ids[c.share[i]]; }
        int[] ids = m.targets().stream().mapToInt(Integer::intValue).toArray(); c.share = SenkeiFormation.share(ids, before); c.ids = ids; c.body = new double[ids.length][]; int[] count = new int[Math.max(1, ids.length)]; for (int i = 0; i < N; i++) if (ids.length > 0) c.nth[i] = count[c.share[i]]++;
        for (int i = 0; i < N; i++) { int to = ids.length == 0 ? -2 : ids[c.share[i]]; if (ids.length > 0) c.of[i] = count[c.share[i]]; if (!first && c.aim[i] != to) { System.arraycopy(c.goal[i], 0, c.old[i], 0, 3); c.swapped[i] = now; } c.aim[i] = to; }
        if (ids.length == 0 && c.ground == null) { c.ground = new double[N]; for (int i = 0; i < N; i++) c.ground[i] = ground(mc, c, i); }
    }
    private static final double[] G = new double[3];
    private static double ground(Minecraft mc, Cast c, int i) {
        SenkeiFormation.nobody(i, c.fx, c.fz, G); double x = c.cx + G[0], z = c.cz + G[2]; var hit = mc.level.clip(new ClipContext(new Vec3(x, c.cy + 2.5, z), new Vec3(x, c.cy - 6, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return hit.getType() == HitResult.Type.MISS ? c.cy : hit.getLocation().y;
    }
    /** The server confirmed the damage: the body gives way, and the ground under it is cut. */
    private static void struck(Minecraft mc, int id, Vec3 center, boolean mark) {
        if (!(mc.level.getEntity(id) instanceof LivingEntity body)) return; var way = body.position().subtract(center).multiply(1, 0, 1); way = way.lengthSqr() < 1e-3 ? new Vec3(0, 0, 1) : way.normalize(); ImpactClock.struck(body, way); if (mark) GroundGlyph.mark(GroundGlyph.CUT, body.position(), 1, Math.atan2(way.z, way.x), 0, id * 31);
    }
    /** Less motion: the rows stand still. */
    private static double turned(Cast c, double now) { return VisualComfort.reducedMotion() ? 0 : SenkeiFormation.turned(now - c.began); }

    // ---- one frame ----
    private static VertexConsumer out; private static Matrix4f view; private static double camX, camY, camZ; private static float lookX, lookY, lookZ;
    private static final double[] P = new double[6];

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || CASTS.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null) { CASTS.clear(); return; }
        long start = System.nanoTime(); quads = 0; double now = ImpactClock.now(e.getPartialTick()); var cam = e.getCamera().getPosition(); camX = cam.x; camY = cam.y; camZ = cam.z; var l = e.getCamera().getLookVector(); lookX = l.x(); lookY = l.y(); lookZ = l.z(); view = e.getPoseStack().last().pose(); var buffers = mc.renderBuffers().bufferSource();
        for (var it = CASTS.values().iterator(); it.hasNext(); ) if (!step(mc, it.next(), now, e.getPartialTick())) it.remove();
        for (int pass = 0; pass < 2; pass++) { var type = pass == 0 ? Types.BLADE : Types.LIGHT; out = buffers.getBuffer(type); for (var c : CASTS.values()) draw(c, now, pass == 1); buffers.endBatch(type); }
        out = null; costNs = System.nanoTime() - start;
    }
    /** Follows the caster and the targets. False when nothing of it is left. */
    private static boolean step(Minecraft mc, Cast c, double now, float partial) {
        double left = !Double.isNaN(c.end) ? c.end : !Double.isNaN(c.hit) ? c.hit : Double.isNaN(c.ikka) ? c.began + WINDOW : c.ikka + SenkeiFormation.HIT + LATE; if (now > left + SenkeiFormation.FALL + PETAL + 4) return false;
        if (Double.isNaN(c.end) && Double.isNaN(c.hit) && now > left) c.end = left; // the last packet never came
        var who = mc.level.getEntity(c.owner); if (Double.isNaN(c.ikka) && Double.isNaN(c.end)) {
            if (who == null) { if (c.placed) c.end = now; return c.placed; }
            double x = Mth.lerp(partial, who.xo, who.getX()), y = Mth.lerp(partial, who.yo, who.getY()), z = Mth.lerp(partial, who.zo, who.getZ()), dx = x - c.cx, dy = y - c.cy, dz = z - c.cz, k = !c.placed || dx * dx + dy * dy + dz * dz > 100 ? 1 : 1 - Math.exp(-.35 * Math.max(0, now - c.seen)); c.cx += dx * k; c.cy += dy * k; c.cz += dz * k; c.placed = true;
        }
        c.seen = now; if (Double.isNaN(c.ikka) || !Double.isNaN(c.end) || !Double.isNaN(c.hit) && now > c.hit + 1) return true;
        for (int k = 0; k < c.ids.length; k++) if (mc.level.getEntity(c.ids[k]) instanceof LivingEntity b) c.body[k] = new double[]{Mth.lerp(partial, b.xo, b.getX()), Mth.lerp(partial, b.yo, b.getY()), Mth.lerp(partial, b.zo, b.getZ()), b.getBbWidth(), b.getBbHeight()}; // who died is hit where he fell
        double t = now - c.ikka; for (int i = 0; i < N; i++) {
            double[] g = c.goal[i]; if (c.ids.length == 0) { SenkeiFormation.nobody(i, c.fx, c.fz, g); g[0] += c.cx; g[1] = c.ground == null ? c.cy : c.ground[i]; g[2] += c.cz; }
            else { double[] b = c.body[c.share[i]]; if (b == null) continue; SenkeiFormation.goal(i, c.nth[i], c.of[i], b[0], b[1], b[2], b[3], b[4], c.from[i][0], c.from[i][2], c.cx, c.cz, g); }
            double span = Math.max(.01, Math.min(2.5, c.ikka + SenkeiFormation.HIT - c.swapped[i])), k = (now - c.swapped[i]) / span; if (k < 1) { k = SenkeiFormation.smooth(k); for (int q = 0; q < 3; q++) g[q] = c.old[i][q] + (g[q] - c.old[i][q]) * k; } // another target: it bends its way, it does not jump
        }
        return true;
    }
    /** When this sword starts to fall apart. */
    private static double falls(Cast c, int i) {
        if (!Double.isNaN(c.end)) return c.end + SenkeiFormation.hash(i, 11); if (Double.isNaN(c.hit)) return Double.POSITIVE_INFINITY; return Math.max(c.hit, c.ikka + arrives(c, i));
    }
    private static double arrives(Cast c, int i) { return SenkeiFormation.arrives(i, c.ids.length > 0 && c.nth[i] < SenkeiFormation.IN_BODY); }

    private static void draw(Cast c, double now, boolean light) {
        double dx = c.cx - camX, dy = c.cy + 3 - camY, dz = c.cz - camZ, away = Math.sqrt(dx * dx + dy * dy + dz * dz); if (!c.placed || away > 64) return; int lod = away < 18 ? 0 : away < 34 ? 1 : 2; if (light && lod == 2) return;
        boolean still = VisualComfort.reducedMotion(); float glow = light ? .25F + .55F * VisualComfort.flash() : 0;
        int petals = light || lod == 2 ? 0 : switch (Minecraft.getInstance().options.particles().get()) { case ALL -> lod == 0 ? 8 : 3; case DECREASED -> lod == 0 ? 4 : 2; case MINIMAL -> 1; }; if (still) petals = (petals + 1) / 2;
        double turned = turned(c, Double.isNaN(c.end) ? now : Math.min(now, c.end)), frozen = Double.isNaN(c.end) ? now : Math.min(now, c.end);
        for (int i = 0; i < N; i++) {
            double fall = falls(c, i), age = now - fall, grown = still ? SenkeiFormation.smooth((frozen - c.began) / 10) : SenkeiFormation.grown(i, frozen - c.began); if (grown <= 0 || age > SenkeiFormation.FALL + PETAL) continue;
            if (Double.isNaN(c.ikka)) { SenkeiFormation.stand(i, frozen - c.began, turned, P); P[0] += c.cx; P[1] += c.cy; P[2] += c.cz; }
            else SenkeiFormation.dive(i, Math.min(frozen, fall) - c.ikka, arrives(c, i), c.from[i], c.goal[i], P);
            double x = P[0] - camX, y = P[1] - camY, z = P[2] - camZ; if (x * lookX + y * lookY + z * lookZ < -SenkeiFormation.LENGTH - 1) continue;
            double whole = age <= 0 ? 1 : 1 - SenkeiFormation.smooth(age / SenkeiFormation.FALL), tall = SenkeiFormation.LENGTH * grown * whole; if (grown < 1) { double k = SenkeiFormation.LENGTH * (1 - grown); x -= P[3] * k; y -= P[4] * k; z -= P[5] * k; }
            if (whole > .03 && clear(x, y, z, tall)) sword(i, x, y, z, P[3], P[4], P[5], tall, Math.min(1, grown * 1.6) * Math.min(1, whole * 1.5), lod, light, glow);
            if (petals > 0 && age > 0) for (int k = 0; k < petals; k++) petal(i, k, age, x, y, z, P, c.cy - 1 - camY, still);
            else if (petals > 0 && grown < 1 && !still) for (int k = 0; k < Math.min(3, petals); k++) gather(i, k, grown, x, y, z);
        }
    }
    /** Not across the eyes of who is looking, whoever that is. */
    private static boolean clear(double x, double y, double z, double tall) {
        double k = Math.max(0, Math.min(tall, x * P[3] + y * P[4] + z * P[5])), a = x - P[3] * k, b = y - P[4] * k, c = z - P[5] * k; return a * a + b * b + c * c > CLEAR * CLEAR;
    }

    // ---- shapes, relative to the camera ----
    private static final float GRIP = .19F, GUARD = .225F, HEEL = .215F, NECK = .86F;
    /** Point, direction, length left. From the pommel: grip, square guard, and a blade with a ridge, so its four faces take the light apart. */
    private static void sword(int i, double px, double py, double pz, double ax, double ay, double az, double tall, double wide, int lod, boolean light, float glow) {
        double bx = px - ax * tall, by = py - ay * tall, bz = pz - az * tall; // pommel
        // The flat of the blade: across the radius of its row while it stands, and it only rolls as much as the turn asks.
        double a0 = 2 * Math.PI * (i % SenkeiFormation.PER_ROW) / SenkeiFormation.PER_ROW, tx = -Math.sin(a0), tz = Math.cos(a0), k = Math.abs(ax * tx + az * tz), sx = tx * (1 - k), sy = k, sz = tz * (1 - k), d = sx * ax + sy * ay + sz * az; sx -= ax * d; sy -= ay * d; sz -= az * d; double l = Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-4) return; sx /= l; sy /= l; sz /= l;
        double nx = ay * sz - az * sy, ny = az * sx - ax * sz, nz = ax * sy - ay * sx, w = .15 * wide, h = .05 * wide;
        if (light) { ribbon(px, py, pz, bx + ax * tall * HEEL, by + ay * tall * HEEL, bz + az * tall * HEEL, .42 * wide, glow); return; }
        double hx = bx + ax * tall * HEEL, hy = by + ay * tall * HEEL, hz = bz + az * tall * HEEL, qx = bx + ax * tall * NECK, qy = by + ay * tall * NECK, qz = bz + az * tall * NECK;
        if (lod == 2) { // a single blade turned to the camera
            double cx = ay * pz - az * py, cy = az * px - ax * pz, cz = ax * py - ay * px, c = Math.max(1e-4, Math.sqrt(cx * cx + cy * cy + cz * cz)), m = .13 * wide / c; quad(bx - cx * m, by - cy * m, bz - cz * m, 0xE58ABF, bx + cx * m, by + cy * m, bz + cz * m, 0xE58ABF, px, py, pz, 0xFFF2FA, px, py, pz, 0xFFF2FA); return;
        }
        if (lod == 1) { // the flat of the blade: its thickness is thinner than a pixel from here
            double lit = Math.abs(nx * .35 + ny * .75 + nz * .56); int flat = mix(0xF39CCB, 0xFFE3F2, lit), rim = mix(0xFFB9DD, 0xFFFFFF, lit);
            for (int side = -1; side <= 1; side += 2) { double s = w * side; quad(hx, hy, hz, flat, hx + sx * s, hy + sy * s, hz + sz * s, rim, qx + sx * s, qy + sy * s, qz + sz * s, rim, qx, qy, qz, flat); quad(qx, qy, qz, flat, qx + sx * s, qy + sy * s, qz + sz * s, rim, px, py, pz, 0xFFFFFF, px, py, pz, 0xFFFFFF); }
        } else for (int side = -1; side <= 1; side += 2) for (int face = -1; face <= 1; face += 2) {
            double lit = Math.abs((nx * face * .94 + sx * side * .34) * .35 + (ny * face * .94 + sy * side * .34) * .75 + (nz * face * .94 + sz * side * .34) * .56); int ridge = mix(0xE874B4, 0xFFC9E6, lit), edge = mix(0xFFC2E2, 0xFFFFFF, .35 + .65 * lit); double s = w * side, n = h * face;
            quad(hx + sx * s, hy + sy * s, hz + sz * s, edge, hx + nx * n, hy + ny * n, hz + nz * n, ridge, qx + nx * n, qy + ny * n, qz + nz * n, ridge, qx + sx * s, qy + sy * s, qz + sz * s, edge);
            quad(qx + sx * s, qy + sy * s, qz + sz * s, edge, qx + nx * n, qy + ny * n, qz + nz * n, ridge, px, py, pz, 0xFFFFFF, px, py, pz, 0xFFFFFF);
        }
        double gx = bx + ax * tall * GUARD, gy = by + ay * tall * GUARD, gz = bz + az * tall * GUARD; box(gx, gy, gz, ax, ay, az, .045 * wide, sx, sy, sz, .30 * wide, nx, ny, nz, .10 * wide, 0xF7A9D3, 0xC2559A, lod == 0);
        if (lod == 0) { double m = tall * GRIP * .5; box(bx + ax * m, by + ay * m, bz + az * m, ax, ay, az, m, sx, sy, sz, .05 * wide, nx, ny, nz, .05 * wide, 0xA64B8C, 0x6E2C66, false); }
    }
    /** Two of its axes make the long sides; {@code caps} closes the ends of the first one. */
    private static void box(double x, double y, double z, double ax, double ay, double az, double a, double sx, double sy, double sz, double s, double nx, double ny, double nz, double n, int bright, int dark, boolean caps) {
        ax *= a; ay *= a; az *= a; sx *= s; sy *= s; sz *= s; nx *= n; ny *= n; nz *= n;
        for (int k = -1; k <= 1; k += 2) {
            quad(x - ax - sx + nx * k, y - ay - sy + ny * k, z - az - sz + nz * k, bright, x - ax + sx + nx * k, y - ay + sy + ny * k, z - az + sz + nz * k, bright, x + ax + sx + nx * k, y + ay + sy + ny * k, z + az + sz + nz * k, bright, x + ax - sx + nx * k, y + ay - sy + ny * k, z + az - sz + nz * k, bright);
            quad(x - ax - nx + sx * k, y - ay - ny + sy * k, z - az - nz + sz * k, dark, x - ax + nx + sx * k, y - ay + ny + sy * k, z - az + nz + sz * k, dark, x + ax + nx + sx * k, y + ay + ny + sy * k, z + az + nz + sz * k, dark, x + ax - nx + sx * k, y + ay - ny + sy * k, z + az - nz + sz * k, dark);
            if (caps) quad(x - sx - nx + ax * k, y - sy - ny + ay * k, z - sz - nz + az * k, dark, x + sx - nx + ax * k, y + sy - ny + ay * k, z + sz - nz + az * k, dark, x + sx + nx + ax * k, y + sy + ny + ay * k, z + sz + nz + az * k, dark, x - sx + nx + ax * k, y - sy + ny + ay * k, z - sz + nz + az * k, dark);
        }
    }
    /** Halo of a blade: bright along the middle, nothing at both sides. */
    private static void ribbon(double x, double y, double z, double bx, double by, double bz, double wide, float glow) {
        double dx = x - bx, dy = y - by, dz = z - bz, cx = dy * z - dz * y, cy = dz * x - dx * z, cz = dx * y - dy * x, c = Math.sqrt(cx * cx + cy * cy + cz * cz); if (c < 1e-4) return; double m = wide / c; cx *= m; cy *= m; cz *= m; int a = (int) (110 * glow); if (a <= 0) return;
        for (int k = -1; k <= 1; k += 2) { light(bx, by, bz, a); light(bx + cx * k, by + cy * k, bz + cz * k, 0); light(x + cx * k * .3, y + cy * k * .3, z + cz * k * .3, 0); light(x, y, z, a); quads++; }
    }
    private static void light(double x, double y, double z, int a) { out.vertex(view, (float) x, (float) y, (float) z).color(255, 96, 176, a).endVertex(); }
    /** A piece of a broken sword: it leaves the blade, keeps some of its way, then drifts down and closes on the ground. {@code floor}: relative to the camera. */
    private static void petal(int i, int k, double age, double x, double y, double z, double[] p, double floor, boolean still) {
        int seed = i * 16 + k; double at = (k + .5) / 8 * SenkeiFormation.LENGTH, born = 1.8 * at / SenkeiFormation.LENGTH, t = age - born, life = PETAL * (.55 + .4 * SenkeiFormation.hash(seed, 21)); if (t <= 0 || t >= life) return;
        double a = SenkeiFormation.hash(seed, 22) * 6.283, push = still ? .02 : .05 + .13 * SenkeiFormation.hash(seed, 23), run = (1 - Math.exp(-.17 * t)) / .17, up = still ? 0 : .04 + .12 * SenkeiFormation.hash(seed, 24), sway = still ? 0 : .10 * Math.sin(t * .4 + a);
        double px = x - p[3] * at + (Math.cos(a) * push + p[3] * .05) * run + sway, pz = z - p[5] * at + (Math.sin(a) * push + p[5] * .05) * run, py = Math.max(floor + .05, y - p[4] * at + up * run - .010 * t * t); leaf(seed, px, py, pz, a + t * .22, t * .3 + a, .115 * Math.min(1, t) * Math.min(1, (life - t) / 6));
    }
    /** Petals that come together into a sword that is still growing. */
    private static void gather(int i, int k, double grown, double x, double y, double z) {
        int seed = i * 16 + k + 8; double a = SenkeiFormation.hash(seed, 25) * 6.283 + grown * 3, r = 1.5 * (1 - grown) + .1; leaf(seed, x + Math.cos(a) * r, y - SenkeiFormation.LENGTH * .5 * SenkeiFormation.hash(seed, 26) - .6 * (1 - grown), z + Math.sin(a) * r, a, a * 2, .10 * Math.sin(Math.PI * Math.min(1, grown * 1.1)));
    }
    private static void leaf(int seed, double x, double y, double z, double yaw, double roll, double size) {
        if (size <= .004 || x * x + y * y + z * z < .8) return; double cx = Math.cos(yaw), sx = Math.sin(yaw), cr = Math.cos(roll), sr = Math.sin(roll), lx = cx * size, ly = sr * size * .6, lz = sx * size, wx = -sx * cr * size * .62, wy = sr * size * .5 + cr * size * .2, wz = cx * cr * size * .62; double tone = SenkeiFormation.hash(seed, 27); int body = mix(0xF08CC0, 0xFFD3EA, tone), tip = mix(0xFFC4E2, 0xFFF6FB, tone);
        quad(x - lx, y - ly, z - lz, body, x + wx - lx * .1, y + wy, z + wz - lz * .1, body, x + lx, y + ly, z + lz, tip, x - wx - lx * .1, y - wy, z - wz - lz * .1, body);
    }
    private static void quad(double ax, double ay, double az, int a, double bx, double by, double bz, int b, double cx, double cy, double cz, int c, double dx, double dy, double dz, int d) { vertex(ax, ay, az, a); vertex(bx, by, bz, b); vertex(cx, cy, cz, c); vertex(dx, dy, dz, d); quads++; }
    private static void vertex(double x, double y, double z, int c) { out.vertex(view, (float) x, (float) y, (float) z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex(); }
    private static int mix(int a, int b, double f) { f = Math.max(0, Math.min(1, f)); int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return r; }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { CASTS.clear(); }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e) { if (e.getLevel().isClientSide()) CASTS.clear(); }
}
