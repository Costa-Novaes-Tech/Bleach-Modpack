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
import java.util.*;

/**
 * The swords of light of the Senkei: four rows of katana, points down, that condense out of a cloud of petals in a wave and close an arena around the caster and his enemies; and the same swords laid down and
 * shot at their targets in Ikka Senjinka. Each one is a white core in a magenta outline, and every row hangs in its own veil of light, so they read as light by day too.
 * The server says what they do and since when; everything drawn here is a function of the time, so whatever ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SenkeiSwords {
    /** Shared with {@link HakuteikenLight}. */
    static final class Types extends RenderType {
        private Types() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
        static final RenderType BLADE = create("bleachmod_senkei_blade", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 18, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType VEIL = create("bleachmod_senkei_veil", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType LIGHT = create("bleachmod_senkei_light", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
    private static final int N = SenkeiFormation.COUNT, MAX = 8; private static final double WINDOW = 160, PETAL = 24, LATE = 8, CLEAR = .9, ROOM = 2.5, GLINT = 3, SPARE = SenkeiFormation.LENGTH + 1, FLASH = 3; private static final int BINS = SenkeiFormation.PER_ROW;
    private static final class Cast {
        final int owner; double began, ikka = Double.NaN, hit = Double.NaN, end = Double.NaN, seen; double cx, cy, cz; boolean placed;
        final double[][] from = new double[N][6], goal = new double[N][3], old = new double[N][3]; final double[] swapped = new double[N]; final int[] aim = new int[N], nth = new int[N], of = new int[N]; int[] ids = {}, share; double[][] body = {}; double fx, fz = 1; double[] ground;
        /** How far each row reaches in each direction before a wall: as it is, and as it is drawn, since it follows the caster softly. Zero where a row is over the ceiling. */
        final double[][] room = new double[SenkeiFormation.ROWS][BINS], open = new double[SenkeiFormation.ROWS][BINS]; /** How much each direction rises over the ground there, and how far the hilts are from a wall. */ final double[] rise = new double[BINS], lift = new double[BINS]; final double[][] gap = new double[SenkeiFormation.ROWS][BINS]; final double[] push = new double[N]; double rx = Double.NaN, ry, rz; int measured; final boolean[] known = new boolean[SenkeiFormation.ROWS * 2]; final boolean[] hidden = new boolean[N]; final double[][] struck = new double[8][]; int hits; boolean free; /** When they start to go into the white blade, and where it is. */ double into = Double.NaN, ix, iy, iz;
        Cast(int owner) { this.owner = owner; Arrays.fill(swapped, -1e9); Arrays.fill(aim, -1); for (int r = 0; r < open.length; r++) { Arrays.fill(open[r], SenkeiFormation.radius(r)); Arrays.fill(room[r], SenkeiFormation.radius(r)); Arrays.fill(gap[r], SPARE); } }
    }
    private static final Map<Integer, Cast> CASTS = new LinkedHashMap<>();
    /** Cost of the last frame in nanoseconds, and quads, for the QA capture. */
    public static long costNs, drawNs; public static int quads;
    private SenkeiSwords() { }

    public static void accept(SenkeiS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null) return; double now = ImpactClock.arrival(); var c = CASTS.get(m.owner());
        if (m.task() == SenkeiS2C.END) { if (c != null && Double.isNaN(c.end) && Double.isNaN(c.hit)) c.end = now; return; }
        if (m.task() == SenkeiS2C.HIT) { if (c != null && !Double.isNaN(c.ikka)) { c.hit = now; for (int id : m.targets()) if (c.hits < c.struck.length && mc.level.getEntity(id) instanceof LivingEntity b) c.struck[c.hits++] = new double[]{b.getX(), b.getY() + b.getBbHeight() * .55, b.getZ(), b.getBbHeight()}; } for (int k = 0; k < m.targets().size(); k++) struck(mc, m.targets().get(k), m.center(), k < 8); return; }
        if (c == null || m.task() == SenkeiS2C.STAND || !Double.isNaN(c.end) || !Double.isNaN(c.hit)) { if (CASTS.size() >= MAX && c == null) CASTS.remove(CASTS.keySet().iterator().next()); CASTS.put(m.owner(), c = new Cast(m.owner())); c.began = now - m.age(); }
        if (m.task() == SenkeiS2C.STAND) return;
        boolean first = Double.isNaN(c.ikka); if (first) {
            c.ikka = now - m.age(); if (!c.placed) { c.cx = m.center().x; c.cy = m.center().y; c.cz = m.center().z; c.placed = true; if (c.ikka - c.began < SenkeiFormation.FORMED + 5) c.began = c.ikka - SenkeiFormation.FORMED - 5; } // who arrives late finds them standing
            double turned = turned(c, c.ikka); if (c.measured < c.known.length) measure(mc, c, true); for (int i = 0; i < N; i++) { c.hidden[i] = !stand(c, i, c.ikka - c.began, turned, c.from[i]); if (c.hidden[i]) stand(c, i % SenkeiFormation.PER_ROW, c.ikka - c.began, turned, c.from[i]); }
            var who = mc.level.getEntity(m.owner()); double yaw = Math.toRadians(who == null ? 0 : who.getYRot()); c.fx = -Math.sin(yaw); c.fz = Math.cos(yaw);
        }
        int[] before = null; if (c.share != null && c.ids.length > 0) { before = new int[N]; for (int i = 0; i < N; i++) before[i] = c.ids[c.share[i]]; }
        int[] ids = m.targets().stream().mapToInt(Integer::intValue).toArray(); c.share = SenkeiFormation.share(ids, before); c.ids = ids; c.body = new double[ids.length][]; int[] count = new int[Math.max(1, ids.length)]; for (int i = 0; i < N; i++) if (ids.length > 0) c.nth[i] = count[c.share[i]]++;
        for (int i = 0; i < N; i++) { int to = ids.length == 0 ? -2 : ids[c.share[i]]; if (ids.length > 0) c.of[i] = count[c.share[i]]; if (!first && c.aim[i] != to) { System.arraycopy(c.goal[i], 0, c.old[i], 0, 3); c.swapped[i] = now; } c.aim[i] = to; }
        if (ids.length == 0 && c.ground == null) { c.ground = new double[N]; for (int i = 0; i < N; i++) c.ground[i] = ground(mc, c, i); }
    }
    /** The white blade calls them: from now on they are light that goes into it. True when there were any. */
    static boolean gather(int owner, double now) { var c = CASTS.get(owner); if (c == null || !c.placed || !Double.isNaN(c.end) || !Double.isNaN(c.hit) || !Double.isNaN(c.ikka)) return false; c.into = c.end = now; return true; }
    /** 0..1 of the way of this one, bent and faster at the end; 1: it is in the blade. Moves P. */
    private static double gathered(Cast c, int i, double now) {
        double k = Math.max(0, Math.min(1, (now - c.into - 3.2 * SenkeiFormation.hash(i, 31)) / 6.3)); if (k <= 0 || k >= 1) return k; double go = k * k * (1.6 - .6 * k), x = c.ix - P[0], z = c.iz - P[2], bow = Math.sin(Math.PI * k) * .16 * (SenkeiFormation.hash(i, 32) < .5 ? -1 : 1); double dx = x - P[3] * 2, dy = c.iy - P[1] - P[4] * 2, dz = z - P[5] * 2;
        P[0] += x * go - z * bow; P[1] += (c.iy - P[1]) * go + Math.sin(Math.PI * k) * .5; P[2] += z * go + x * bow; double l = Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), turn = SenkeiFormation.smooth(k * 2.2); P[3] += (dx / l - P[3]) * turn; P[4] += (dy / l - P[4]) * turn; P[5] += (dz / l - P[5]) * turn; l = Math.max(.01, Math.sqrt(P[3] * P[3] + P[4] * P[4] + P[5] * P[5])); P[3] /= l; P[4] /= l; P[5] /= l; return k;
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

    /** Half a row per frame, from the lowest, which stands first, and only when the caster has moved: how far it is to the walls at its height, and where the ground stands higher. */
    private static void measure(Minecraft mc, Cast c, boolean all) {
        boolean moved = Double.isNaN(c.rx) || Math.abs(c.cx - c.rx) + Math.abs(c.cy - c.ry) + Math.abs(c.cz - c.rz) > 1.5; if (moved && c.measured >= c.known.length || Double.isNaN(c.rx)) { c.measured = 0; c.rx = c.cx; c.ry = c.cy; c.rz = c.cz; }
        while (c.measured < c.known.length) {
            int part = c.measured++, row = part / 2; boolean first = !c.known[part]; c.known[part] = true; double y = c.ry + SenkeiFormation.height(row) + SenkeiFormation.LENGTH * .6, reach = SenkeiFormation.radius(row); boolean shut = mc.level.clip(new ClipContext(new Vec3(c.rx, c.ry + 1, c.rz), new Vec3(c.rx, y, c.rz), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS;
            for (int b = part % 2 * BINS / 2, to = b + BINS / 2; b < to; b++) { double a = 2 * Math.PI * b / BINS, free = 0; if (!shut) { var from = new Vec3(c.rx, y, c.rz); var hit = mc.level.clip(new ClipContext(from, from.add(Math.cos(a) * (reach + SPARE), 0, Math.sin(a) * (reach + SPARE)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)); double wall = hit.getType() == HitResult.Type.MISS ? reach + SPARE : hit.getLocation().distanceTo(from); free = Math.min(reach, wall - .5); c.gap[row][b] = wall - free; } c.room[row][b] = free < ROOM ? 0 : free; if (first) c.open[row][b] = c.room[row][b];
                if (row == 0) { double top = 0; if (free >= ROOM) { double gx = c.rx + Math.cos(a) * free, gz = c.rz + Math.sin(a) * free; var ground = mc.level.clip(new ClipContext(new Vec3(gx, y, gz), new Vec3(gx, c.ry, gz), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)); if (ground.getType() != HitResult.Type.MISS) top = ground.getLocation().y + .3 - c.ry - SenkeiFormation.height(0); } c.rise[b] = Math.max(0, top); if (first) c.lift[b] = c.rise[b]; } }
            if (!all) break;
        }
    }
    /** False where there is no room for it. */
    private static boolean stand(Cast c, int i, double t, double turned, double[] out) {
        SenkeiFormation.stand(i, t, turned, out); if (c.free) { c.push[i] = 0; out[0] += c.cx; out[1] += c.cy; out[2] += c.cz; return true; } int row = SenkeiFormation.row(i); double turn = SenkeiFormation.angle(i, turned) / (2 * Math.PI) * BINS; int b = Math.floorMod((int) Math.floor(turn), BINS); double f = turn - Math.floor(turn), a = c.open[row][b], z = c.open[row][(b + 1) % BINS], free = a == 0 || z == 0 ? 0 : a + (z - a) * f, k = Math.max(ROOM, free) / SenkeiFormation.radius(row);
        out[0] = c.cx + out[0] * k; out[1] += c.cy + c.lift[b] + (c.lift[(b + 1) % BINS] - c.lift[b]) * f; out[2] = c.cz + out[2] * k; c.push[i] = Math.max(0, SPARE - Math.min(c.gap[row][b], c.gap[row][(b + 1) % BINS])); return free > 0;
    }

    // ---- one frame ----
    private static double camX, camY, camZ; private static float lookX, lookY, lookZ;
    private static final double[] P = new double[6];

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || CASTS.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null) { CASTS.clear(); return; }
        long start = System.nanoTime(), drawing = 0; quads = 0; double now = ImpactClock.now(e.getPartialTick()); var cam = e.getCamera().getPosition(); camX = cam.x; camY = cam.y; camZ = cam.z; var l = e.getCamera().getLookVector(); lookX = l.x(); lookY = l.y(); lookZ = l.z(); var buffers = mc.renderBuffers().bufferSource();
        var model = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); // the card turns the corners, not this loop
        for (var it = CASTS.values().iterator(); it.hasNext(); ) if (!step(mc, it.next(), now, e.getPartialTick())) it.remove();
        for (int pass = 0; pass < 3; pass++) {
            var type = pass == 0 ? Types.VEIL : pass == 1 ? Types.BLADE : Types.LIGHT; var out = buffers.getBuffer(type); used = 0; for (var c : CASTS.values()) if (c.placed) { if (pass == 0) veil(c, now); else draw(c, now, pass == 2); if (pass == 2) flash(c, now); }
            hand(out); long from = System.nanoTime(); buffers.endBatch(type); drawing += System.nanoTime() - from;
        }
        model.popPose(); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); drawNs = drawing; costNs = System.nanoTime() - start - drawing;
    }
    /** Follows the caster and the targets. False when nothing of it is left. */
    private static boolean step(Minecraft mc, Cast c, double now, float partial) {
        double left = !Double.isNaN(c.end) ? c.end : !Double.isNaN(c.hit) ? c.hit : Double.isNaN(c.ikka) ? c.began + WINDOW : c.ikka + SenkeiFormation.HIT + LATE; if (now > left + SenkeiFormation.FALL + PETAL + 4) return false;
        if (Double.isNaN(c.end) && Double.isNaN(c.hit) && now > left) c.end = left; // the last packet never came
        var who = mc.level.getEntity(c.owner); if (Double.isNaN(c.ikka) && Double.isNaN(c.end)) {
            if (who == null) { if (c.placed) c.end = now; return c.placed; }
            double x = Mth.lerp(partial, who.xo, who.getX()), y = Mth.lerp(partial, who.yo, who.getY()), z = Mth.lerp(partial, who.zo, who.getZ()), dx = x - c.cx, dy = y - c.cy, dz = z - c.cz, k = !c.placed || dx * dx + dy * dy + dz * dz > 100 ? 1 : 1 - Math.exp(-.35 * Math.max(0, now - c.seen)); c.cx += dx * k; c.cy += dy * k; c.cz += dz * k; c.placed = true;
            measure(mc, c, false); double soft = 1 - Math.exp(-.3 * Math.max(0, now - c.seen)); for (int r = 0; r < c.open.length; r++) for (int b = 0; b < BINS; b++) { double to = c.room[r][b], was = c.open[r][b]; c.open[r][b] = to == 0 || was == 0 ? to : was + (to - was) * soft; }
            for (int b = 0; b < BINS; b++) { c.lift[b] += (c.rise[b] - c.lift[b]) * soft; if (Math.abs(c.lift[b]) < .01) c.lift[b] = 0; }
            c.free = true; for (double up : c.lift) if (up > 0) c.free = false; for (int r = 0; r < c.open.length && c.free; r++) for (double reach : c.open[r]) if (reach < SenkeiFormation.radius(r) - .02) { c.free = false; break; }
        }
        if (!Double.isNaN(c.into) && who != null) { double[] held = HakuteikenLight.held(c.owner); double yaw = Math.toRadians(who.getViewYRot(partial)); c.ix = held != null ? (held[0] + held[3]) * .5 : Mth.lerp(partial, who.xo, who.getX()) - Math.cos(yaw) * .7 - Math.sin(yaw) * .3; c.iy = held != null ? (held[1] + held[4]) * .5 : Mth.lerp(partial, who.yo, who.getY()) + .9; c.iz = held != null ? (held[2] + held[5]) * .5 : Mth.lerp(partial, who.zo, who.getZ()) - Math.sin(yaw) * .7 + Math.cos(yaw) * .3; }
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
        if (!Double.isNaN(c.into)) return Double.POSITIVE_INFINITY; if (!Double.isNaN(c.end)) return c.end + SenkeiFormation.hash(i, 11); if (Double.isNaN(c.hit)) return Double.POSITIVE_INFINITY; return Math.max(c.hit, c.ikka + arrives(c, i));
    }
    private static double arrives(Cast c, int i) { return SenkeiFormation.arrives(i, c.ids.length > 0 && c.nth[i] < SenkeiFormation.IN_BODY); }

    /** 0..1: how much of the formation still stands, for what hangs around it. */
    private static double standing(Cast c, double now) { double k = 1; if (!Double.isNaN(c.ikka)) k = 1 - SenkeiFormation.smooth((now - c.ikka - 1) / 8); if (!Double.isNaN(c.end)) k = Math.min(k, 1 - SenkeiFormation.smooth((now - c.end) / 5)); return k; }
    /** The night behind the rows comes and goes in no less than eight ticks: it never blinks. */
    private static double dusk(Cast c, double now) { double k = SenkeiFormation.smooth((now - c.began) / SenkeiFormation.FORMED); if (!Double.isNaN(c.ikka)) k = Math.min(k, 1 - SenkeiFormation.smooth((now - c.ikka - 1) / 9)); if (!Double.isNaN(c.end)) k *= 1 - SenkeiFormation.smooth((now - c.end) / 9); return k; }
    private static final double[] SKY_R = {15.2, 15.2, 15.2, 14.6, 8, 0}, SKY_Y = {.2, 3, 7, 16.5, 21.5, 23}, SKY_A = {0, .22, .58, .62, .5, .42};
    /** What hangs around the rows: the veil of light of each one, and, for who is inside, a night behind them, clear near the ground, where enemies and warnings are. */
    private static void veil(Cast c, double now) {
        double k = standing(c, now), dusk = dusk(c, now); if (k <= 0 && dusk <= 0) return; double ox = c.cx - camX, oy = c.cy - camY, oz = c.cz - camZ, away = Math.sqrt(ox * ox + oy * oy + oz * oz); if (away > 64) return; boolean still = VisualComfort.reducedMotion(), far = away > 36; double t = now - c.began;
        double out = Math.sqrt(ox * ox + oz * oz), dark = still || VisualComfort.flash() <= 0 ? 0 : (VisualComfort.flash() < 1 ? .5 : 1) * dusk * (1 - SenkeiFormation.smooth((out - 10.5) / 3));
        if (dark > 0) { int step = 2; for (int b = 0; b < BINS; b += step) for (int h = 0; h + 1 < SKY_R.length; h++) {
            int n = (b + step) % BINS; double ca = COS[b], sa = SIN[b], cb = COS[n], sb = SIN[n], r = SKY_R[h], q = SKY_R[h + 1];
            veil(ox + ca * r, oy + SKY_Y[h], oz + sa * r, ox + cb * r, oy + SKY_Y[h], oz + sb * r, ox + cb * q, oy + SKY_Y[h + 1], oz + sb * q, ox + ca * q, oy + SKY_Y[h + 1], oz + sa * q, 0x0B0718, SKY_A[h] * dark, SKY_A[h + 1] * dark); } }
        float sun = Minecraft.getInstance().level.getSkyDarken(1); k *= 1 - .6 * SenkeiFormation.smooth((sun - .3) / .6); // by day it would paint the sky
        int step = far ? 2 : 1; for (int row = 0; row < SenkeiFormation.ROWS; row++) { double base = oy + SenkeiFormation.height(row); double[] open = c.open[row];
            for (int b = 0; b < BINS; b += step) { int n = (b + step) % BINS; double ra = open[b], rb = open[n]; if (ra == 0 || rb == 0 || Math.abs(ra - rb) > 3) continue; double ax = ox + COS[b] * ra, az = oz + SIN[b] * ra, bx = ox + COS[n] * rb, bz = oz + SIN[n] * rb, low = base + Math.max(c.lift[b], c.lift[n]), high = low + SenkeiFormation.LENGTH; if (ax * lookX + low * lookY + az * lookZ < -4) continue;
                double a = (ax * COS[b] + az * SIN[b] < 0 ? .12 : .34) * k * (still ? SenkeiFormation.smooth(t / 10) : SenkeiFormation.smooth((t - SenkeiFormation.born(row * SenkeiFormation.PER_ROW + b) - 3) / 5)); if (a <= .01) continue;
                veil(ax, low + .3, az, bx, low + .3, bz, bx, high - .4, bz, ax, high - .4, az, 0xE63FA6, a, a); if (far) continue; veil(ax, low - .5, az, bx, low - .5, bz, bx, low + .3, bz, ax, low + .3, az, 0xE63FA6, 0, a); veil(ax, high - .4, az, bx, high - .4, bz, bx, high + .4, bz, ax, high + .4, az, 0xE63FA6, a, 0); }
        }
    }
    private static final double[] COS = new double[BINS], SIN = new double[BINS]; static { for (int b = 0; b < BINS; b++) { COS[b] = Math.cos(2 * Math.PI * b / BINS); SIN[b] = Math.sin(2 * Math.PI * b / BINS); } }
    private static void veil(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz, double dx, double dy, double dz, int color, double from, double to) {
        int rgb = swapped(color), f = (int) (from * 255), t = (int) (to * 255); corner(ax, ay, az, rgb | f << 24); corner(bx, by, bz, rgb | f << 24); corner(cx, cy, cz, rgb | t << 24); corner(dx, dy, dz, rgb | t << 24); quads++;
    }
    /** The blow: a rosy light on each body, for three ticks. It takes one place of the flash budget, whatever the number of bodies. */
    private static void flash(Cast c, double now) {
        if (Double.isNaN(c.hit) || c.hits == 0) return; double age = now - c.hit; if (age > FLASH + 1) return; float power = com.bleachmod.client.comfort.FlashBudget.level("ikka" + c.owner, (float) Math.max(0, Math.min(1, 1.3 - Math.max(0, age) / FLASH))); if (power <= .02F) return;
        for (int h = 0; h < c.hits; h++) { double x = c.struck[h][0] - camX, y = c.struck[h][1] - camY, z = c.struck[h][2] - camZ, d = Math.sqrt(x * x + y * y + z * z); if (d < 1.5 || d > 64) continue; double near = Math.max(.3, 1 - .7 / d); x *= near; y *= near; z *= near; double sx = -z / d, sz = x / d, l = Math.max(.01, Math.hypot(sx, sz)); sx /= l; sz /= l; double ux = -sz * y / d, uy = (sz * x - sx * z) / d, uz = sx * y / d, r = c.struck[h][3] * (.9 + .5 * age / FLASH), in = r * .4; int a = (int) (215 * power);
            for (int s = 0; s < 8; s++) { double p = s * Math.PI / 4, q = p + Math.PI / 4, cp = Math.cos(p) * r, sp = Math.sin(p) * r, cq = Math.cos(q) * r, sq = Math.sin(q) * r, m = in / r;
                light(x, y, z, 0xFFE2F2, a); light(x + (sx * cp + ux * sp) * m, y + uy * sp * m, z + (sz * cp + uz * sp) * m, 0xFF8CCB, a * 3 / 5); light(x + (sx * cq + ux * sq) * m, y + uy * sq * m, z + (sz * cq + uz * sq) * m, 0xFF8CCB, a * 3 / 5); light(x, y, z, 0xFFE2F2, a);
                light(x + (sx * cp + ux * sp) * m, y + uy * sp * m, z + (sz * cp + uz * sp) * m, 0xFF8CCB, a * 3 / 5); light(x + sx * cp + ux * sp, y + uy * sp, z + sz * cp + uz * sp, 0xFF4FB0, 0); light(x + sx * cq + ux * sq, y + uy * sq, z + sz * cq + uz * sq, 0xFF4FB0, 0); light(x + (sx * cq + ux * sq) * m, y + uy * sq * m, z + (sz * cq + uz * sq) * m, 0xFF8CCB, a * 3 / 5); quads += 2; } }
    }

    private static void draw(Cast c, double now, boolean light) { swords(c, now, light); pale = 0; }
    private static void swords(Cast c, double now, boolean light) {
        double dx = c.cx - camX, dy = c.cy + 3 - camY, dz = c.cz - camZ, away = Math.sqrt(dx * dx + dy * dy + dz * dz); if (away > 64) return; int lod = away < 18 ? 0 : away < 36 ? 1 : 2; if (light && lod == 2) return;
        boolean still = VisualComfort.reducedMotion(), flying = !Double.isNaN(c.ikka); float glow = light ? .25F + .55F * VisualComfort.flash() : 0, close = (float) Math.min(1, (18 - away) / 4);
        int petals = light || lod == 2 ? 0 : switch (Minecraft.getInstance().options.particles().get()) { case ALL -> lod == 0 ? 4 : 2; case DECREASED -> lod == 0 ? 2 : 1; case MINIMAL -> 1; }; boolean minimal = petals == 1 && lod == 0; if (still) petals = (petals + 1) / 2;
        double frozen = Double.isNaN(c.end) ? now : Math.min(now, c.end), turned = turned(c, frozen), age0 = frozen - c.began;
        for (int i = 0; i < N; i++) {
            double fall = falls(c, i), age = now - fall, grown = still ? SenkeiFormation.smooth(age0 / 10) : SenkeiFormation.grown(i, age0), before = still ? 9 : SenkeiFormation.born(i) - age0; if (light && lod == 1 && (flying ? now < c.ikka + 7 : still || before + 5 > 0 || before + 5 < -GLINT)) continue; if (grown <= 0 && before > 6 || age > SenkeiFormation.FALL + PETAL) continue; double t = Math.min(frozen, fall) - c.ikka, trail = 0;
            double into = 0; if (!flying) { if (!stand(c, i, age0, turned, P)) continue; if (!Double.isNaN(c.into)) { into = gathered(c, i, now); if (into >= 1) continue; trail = into * .8; } }
            else if (c.hidden[i] && c.nth[i] >= SenkeiFormation.IN_BODY) continue; // it had no room to stand: under a low ceiling fewer of them fly, and the targets stay in sight
            else { double arrives = arrives(c, i), leaves = SenkeiFormation.leaves(i); SenkeiFormation.dive(i, t, arrives, c.from[i], c.goal[i], P); if (c.hidden[i]) grown = SenkeiFormation.smooth(t / 5);
                if (c.push[i] > 0) { double k = c.push[i] * SenkeiFormation.smooth(t / 5) * (1 - SenkeiFormation.smooth((t - leaves) / (arrives - leaves))); P[0] += P[3] * k; P[1] += P[4] * k; P[2] += P[5] * k; } // a wall behind it: it lies down inwards, its hilt stays in the room
                trail = Math.max(0, Math.min(1, (t - leaves) / 2)) * (now > fall ? Math.max(0, 1 - age / 1.5) : 1); }
            double x = P[0] - camX, y = P[1] - camY, z = P[2] - camZ; if (x * lookX + y * lookY + z * lookZ < -SenkeiFormation.LENGTH - 1) continue; double near = Math.sqrt(x * x + y * y + z * z); pale = Math.min(1, into * 2.5); if (into > 0) grown *= Math.max(.05, Math.min(1, (near - 1.4) / 4)); // they turn into light, and none crosses the eyes
            double whole = age <= 0 ? 1 : 1 - SenkeiFormation.smooth(age / SenkeiFormation.FALL), tall = SenkeiFormation.LENGTH * grown * whole * (1 - .72 * into); if (grown < 1) { double k = SenkeiFormation.LENGTH * (1 - grown); x -= P[3] * k; y -= P[4] * k; z -= P[5] * k; }
            if (grown > 0 && whole > .03 && clear(x, y, z, tall)) {
                double wide = (into > 0 ? (1 - .4 * into) * Math.min(1, .1 + 1.5 * tall / SenkeiFormation.LENGTH) : 1) * Math.min(1, grown * 1.6) * Math.min(1, whole * 1.5); if (!light) sword(i, x, y, z, P[3], P[4], P[5], tall, wide, lod == 2 ? 3 : near < 9 && lod == 0 ? 0 : near < 24 ? 1 : 2);
                else { double since = -before - 5, glint = still || flying || since < 0 || since > GLINT ? 0 : (1 - since / GLINT) * VisualComfort.flash(); if (lod == 0 || glint > 0 || trail > 0) halo(x, y, z, P[3], P[4], P[5], tall, (.30 + .5 * glint) * wide, trail * 3.2, glow * (float) (Math.max(close, Math.max(glint, trail)) + 1.6 * glint)); }
            }
            if (petals > 0 && age > 0) for (int k = 0; k < petals; k++) petal(i, k, age, x, y, z, P, c.cy - camY, still);
            else if (petals > 0 && grown < 1 && !still && !flying) for (int k = 0; k < (minimal ? 1 : petals * 3); k++) gather(i, k, 1 - Math.max(0, Math.min(1, (before + 4) / 10)), P);
        }
    }
    /** Not across the eyes of who is looking, whoever that is. */
    private static boolean clear(double x, double y, double z, double tall) {
        double k = Math.max(0, Math.min(tall, x * P[3] + y * P[4] + z * P[5])), a = x - P[3] * k, b = y - P[4] * k, c = z - P[5] * k; return a * a + b * b + c * c > CLEAR * CLEAR;
    }

    // ---- corners: gathered here and handed over in one piece, four integers each, as POSITION_COLOR lays them out ----
    private static int[] corners = new int[1 << 14]; private static int used; private static java.nio.ByteBuffer block = com.mojang.blaze3d.platform.MemoryTracker.create(1 << 16);
    static int swapped(int rgb) { return (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255; }
    static void corner(double x, double y, double z, int abgr) {
        if (used + 4 > corners.length) corners = Arrays.copyOf(corners, corners.length * 2); corners[used] = Float.floatToRawIntBits((float) x); corners[used + 1] = Float.floatToRawIntBits((float) y); corners[used + 2] = Float.floatToRawIntBits((float) z); corners[used + 3] = abgr; used += 4;
    }
    /** Whatever was gathered is not drawn. */
    static void drop() { used = 0; }
    static void hand(VertexConsumer to) { hand(to, false); }
    static int pending() { return used / 16; }
    /** {@code keep}: the same corners go once more. */
    static void hand(VertexConsumer to, boolean keep) {
        if (used == 0) return;
        if (to instanceof BufferBuilder builder && java.nio.ByteOrder.nativeOrder() == java.nio.ByteOrder.LITTLE_ENDIAN) { if (block.capacity() < used * 4) block = com.mojang.blaze3d.platform.MemoryTracker.resize(block, corners.length * 4); block.clear(); block.asIntBuffer().put(corners, 0, used); block.limit(used * 4); builder.putBulkData(block); }
        else for (int i = 0; i < used; i += 4) { int c = corners[i + 3]; to.vertex(Float.intBitsToFloat(corners[i]), Float.intBitsToFloat(corners[i + 1]), Float.intBitsToFloat(corners[i + 2])).color(c & 255, c >> 8 & 255, c >> 16 & 255, c >>> 24).endVertex(); }
        if (!keep) used = 0;
    }

    // ---- shapes, relative to the camera ----
    /** Along the sword, from the pommel: where the guard is, where the blade begins, where the slanted point begins. */
    private static final double GUARD = .25, HEEL = .27, KISSAKI = .925, CURVE = .04;
    private static final int CORE = 0xFFF4FB, RIM = 0xFF4FB4, SPINE = 0xFFC9E6, FAR = 0xFFB4DE;
    /** Almost straight: the blade bends away from its edge only as it nears the point. */
    private static double bend(double u) { double x = Math.max(0, (u - HEEL) / (1 - HEEL)); return -CURVE * x * x * x; }
    private static double bx, by, bz, ax, ay, az, sx, sy, sz, nx, ny, nz, TALL;
    /** A corner of the profile: so far along, so far towards the edge, so far out of its plane. Result in Q. */
    private static double q0, q1, q2;
    private static void at(double u, double side, double off) { double b = side + bend(u) * TALL; q0 = bx + ax * TALL * u + sx * b + nx * off; q1 = by + ay * TALL * u + sy * b + ny * off; q2 = bz + az * TALL * u + sz * b + nz * off; }
    private static void put(double u, double side, double off, int color) { at(u, side, off); vertex(q0, q1, q2, color); }
    private static void sword(int i, double px, double py, double pz, double dx, double dy, double dz, double tall, double wide, int lod) {
        if (lod == 3) { thread(px, py, pz, dx * tall, dy * tall, dz * tall, wide); return; }
        ax = dx; ay = dy; az = dz; TALL = tall; bx = px - ax * tall; by = py - ay * tall; bz = pz - az * tall; double mx = (px + bx) * .5, my = (py + by) * .5, mz = (pz + bz) * .5, near = Math.sqrt(mx * mx + my * my + mz * mz);
        int k0 = i % SenkeiFormation.PER_ROW; double tx = -SIN[k0], tz = COS[k0]; // the edge looks along the row
        if (lod == 0) { double k = Math.abs(ax * tx + az * tz); sx = tx * (1 - k); sy = k; sz = tz * (1 - k); double d = sx * ax + sy * ay + sz * az; sx -= ax * d; sy -= ay * d; sz -= az * d; }
        else { sx = ay * mz - az * my; sy = az * mx - ax * mz; sz = ax * my - ay * mx; if (sx * tx + sz * tz < 0) { sx = -sx; sy = -sy; sz = -sz; } } // the profile always shows
        double l = Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-5) return; sx /= l; sy /= l; sz /= l; nx = ay * sz - az * sy; ny = az * sx - ax * sz; nz = ax * sy - ay * sx; if (nx * mx + ny * my + nz * mz > 0) { nx = -nx; ny = -ny; nz = -nz; } // towards the camera
        if (lod == 0) { solid(wide); return; }
        double core = Math.max(.052, near * .0019) * wide, rim = core + Math.max(.042, near * .0021) * wide, lift = .02 + near * .0015;
        profile(rim, 0, RIM, lod); profile(core, lift, CORE, lod == 2 ? 2 : 1);
    }
    /** From very far: one stroke of light. */
    private static void thread(double x, double y, double z, double dx, double dy, double dz, double wide) {
        double cx = dy * z - dz * y, cy = dz * x - dx * z, cz = dx * y - dy * x, c = cx * cx + cy * cy + cz * cz; if (c < 1e-6) return; double m = .0025 * wide * Math.sqrt((x * x + y * y + z * z) / c); cx *= m; cy *= m; cz *= m; double hx = x - dx, hy = y - dy, hz = z - dz;
        quad(hx - cx, hy - cy, hz - cz, FAR, hx + cx, hy + cy, hz + cz, FAR, x + cx * .6, y + cy * .6, z + cz * .6, FAR, x - cx * .6, y - cy * .6, z - cz * .6, FAR);
    }
    /** Flat silhouette of a katana: long hilt, small guard, curved blade, point cut at a slant towards the back. {@code lod} 1: whole, 2: two pieces of blade, 3 and more: one. */
    private static void profile(double w, double off, int color, int lod) {
        if (lod == 1) { band(HEEL, .55, w, w, off, color); band(.55, .78, w, w, off, color); band(.78, KISSAKI, w, w, off, color); }
        else band(HEEL, KISSAKI, w, w, off, color);
        if (lod == 2 && off > 0) { put(0, -w, off, color); put(0, w, off, color); put(HEEL, w, off, color); put(HEEL, -w, off, color); quads++; }
        put(KISSAKI, -w, off, color); put(KISSAKI, w, off, color); put(1 + w * .15, -w * .8, off, color); put(1 + w * .15, -w * .8, off, color); quads++; if (lod == 2 && off > 0) return;
        band(0, GUARD, w * .92, w * .92, off, color); double g = w + .085 * Math.min(1, w * 12), h = (.028 + w * .22) / Math.max(.3, TALL); band(GUARD - h, GUARD + h, g, g, off * 1.05, color);
    }
    private static void band(double u, double v, double wu, double wv, double off, int color) { put(u, -wu, off, color); put(u, wu, off, color); put(v, wv, off, color); put(v, -wv, off, color); quads++; }
    /** Close by it has a body: a back, a ridge on each side and one edge; a square guard; a wrapped hilt. */
    private static void solid(double wide) {
        double w = .062 * wide, t = .026 * wide, ridge = -.018 * wide; double[] along = {HEEL, .45, .63, .79, KISSAKI};
        for (int s = -1; s <= 1; s += 2) { int flat = s > 0 ? 0xFFE3F3 : 0xFFD3EC; for (int k = 0; k < 4; k++) { double u = along[k], v = along[k + 1];
                put(u, w, 0, 0xFFFFFF); put(u, ridge, t * s, flat); put(v, ridge, t * s, flat); put(v, w, 0, 0xFFFFFF); put(u, ridge, t * s, SPINE); put(u, -w, t * s * .7, 0xFFE3F3); put(v, -w, t * s * .7, 0xFFE3F3); put(v, ridge, t * s, SPINE); quads += 2; }
            put(KISSAKI, w, 0, 0xFFFFFF); put(KISSAKI, ridge, t * s, 0xFFFFFF); put(1, -w * .85, 0, 0xFFFFFF); put(1, -w * .85, 0, 0xFFFFFF); put(KISSAKI, ridge, t * s, SPINE); put(KISSAKI, -w, t * s * .7, 0xFFE3F3); put(1, -w * .85, 0, 0xFFFFFF); put(1, -w * .85, 0, 0xFFFFFF); quads += 2; }
        for (int k = 0; k < 4; k++) { put(along[k], -w, t * .7, SPINE); put(along[k], -w, -t * .7, SPINE); put(along[k + 1], -w, -t * .7, SPINE); put(along[k + 1], -w, t * .7, SPINE); quads++; }
        double g = TALL * GUARD; box(bx + ax * g, by + ay * g, bz + az * g, ax, ay, az, .024 * wide, sx, sy, sz, .15 * wide, nx, ny, nz, .125 * wide, 0xFFE9F5, 0xE8529F, true);
        double m = g * .5, hw = .054 * wide, hn = .042 * wide; box(bx + ax * m, by + ay * m, bz + az * m, ax, ay, az, m, sx, sy, sz, hw, nx, ny, nz, hn, 0xFFEEF8, 0xFFD6EC, true);
        for (int k = 0; k < 6; k++) for (int s = -1; s <= 1; s += 2) { double u = GUARD * (k + .5) / 6.4 + .006, h = GUARD / 15; put(u - h, -bend(u) * TALL, (hn + .003) * s, 0xFFC6E4); put(u, hw * .7, (hn + .003) * s, 0xFFC6E4); put(u + h, 0, (hn + .003) * s, 0xFFC6E4); put(u, -hw * .7, (hn + .003) * s, 0xFFC6E4); quads++; } // the wrapping, barely darker
        profile(w + .04 * wide, 0, RIM, 1); // the outline lies in the middle plane, so it shows the same on both sides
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
    /** Light around a sword, and behind one that flies: bright along the middle, nothing at both sides. {@code tail}: blocks behind the pommel. */
    private static void halo(double x, double y, double z, double dx, double dy, double dz, double tall, double wide, double tail, float glow) {
        double cx = dy * z - dz * y, cy = dz * x - dx * z, cz = dx * y - dy * x, c = Math.sqrt(cx * cx + cy * cy + cz * cz); if (c < 1e-4) return; double m = wide / c; cx *= m; cy *= m; cz *= m; int a = (int) Math.min(200, 95 * glow); if (a <= 0) return; double hx = x - dx * tall, hy = y - dy * tall, hz = z - dz * tall;
        for (int k = -1; k <= 1; k += 2) { light(hx, hy, hz, RIM, a); light(hx + cx * k, hy + cy * k, hz + cz * k, RIM, 0); light(x + cx * k * .5, y + cy * k * .5, z + cz * k * .5, RIM, 0); light(x, y, z, RIM, a); quads++;
            if (tail > .1) { double tx = hx - dx * tail, ty = hy - dy * tail, tz = hz - dz * tail; light(hx, hy, hz, 0xFF9AD6, Math.min(255, a * 2)); light(hx + cx * k * .5, hy + cy * k * .5, hz + cz * k * .5, RIM, 0); light(tx, ty, tz, RIM, 0); light(tx, ty, tz, RIM, 0); quads++; } }
    }
    static void light(double x, double y, double z, int c, int a) { if (pale > 0) c = mix(c, 0xD9CCFF, pale); corner(x, y, z, swapped(c) | a << 24); }
    /** A piece of a broken sword: it leaves the blade, keeps some of its way, then drifts down and closes on the ground. {@code floor}: relative to the camera. */
    private static void petal(int i, int k, double age, double x, double y, double z, double[] p, double floor, boolean still) {
        int seed = i * 16 + k; double at = (k + .5) / 4 * SenkeiFormation.LENGTH, born = 1.8 * at / SenkeiFormation.LENGTH, t = age - born, life = PETAL * (.55 + .4 * SenkeiFormation.hash(seed, 21)); if (t <= 0 || t >= life) return;
        double a = SenkeiFormation.hash(seed, 22) * 6.283, push = still ? .02 : .08 + .26 * SenkeiFormation.hash(seed, 23), run = (1 - Math.exp(-.24 * t)) / .24, up = still ? 0 : .06 + .2 * SenkeiFormation.hash(seed, 24), sway = still ? 0 : .10 * Mth.sin((float) (t * .4 + a));
        double px = x - p[3] * at + (Mth.cos((float) a) * push + p[3] * .05) * run + sway, pz = z - p[5] * at + (Mth.sin((float) a) * push + p[5] * .05) * run, py = Math.max(floor + .05, y - p[4] * at + up * run - .010 * t * t); leaf(seed, px, py, pz, a + t * .22, t * .3 + a, .145 * Math.min(1, t) * Math.min(1, (life - t) / 6));
    }
    /** The cloud a sword condenses from: its petals swirl in from all around, and are in the blade when it is whole. {@code k01}: 0 far away, 1 there. */
    private static void gather(int i, int k, double k01, double[] p) {
        int seed = i * 16 + k + 8; double a = SenkeiFormation.hash(seed, 25) * 6.283 + k01 * 2.6, away = 1 - k01, r = (.3 + 2.1 * SenkeiFormation.hash(seed, 28)) * away * away + .04, up = SenkeiFormation.LENGTH * SenkeiFormation.hash(seed, 26); leaf(seed, p[0] - camX - p[3] * up + Mth.cos((float) a) * r, p[1] - camY - p[4] * up + (SenkeiFormation.hash(seed, 29) - .6) * 2.4 * away, p[2] - camZ - p[5] * up + Mth.sin((float) a) * r, a, a * 2, .21 * Math.min(1, k01 * 4) * Math.min(1, away * 3));
    }
    static void leaf(int seed, double x, double y, double z, double yaw, double roll, double size) {
        if (size <= .004 || x * x + y * y + z * z < .8) return; double cx = Mth.cos((float) yaw), sx = Mth.sin((float) yaw), cr = Mth.cos((float) roll), sr = Mth.sin((float) roll), lx = cx * size, ly = sr * size * .6, lz = sx * size, wx = -sx * cr * size * .62, wy = sr * size * .5 + cr * size * .2, wz = cx * cr * size * .62; double tone = SenkeiFormation.hash(seed, 27); int body = mix(0xF08CC0, 0xFFD3EA, tone), tip = mix(0xFFC4E2, 0xFFF6FB, tone);
        quad(x - lx, y - ly, z - lz, body, x + wx - lx * .1, y + wy, z + wz - lz * .1, body, x + lx, y + ly, z + lz, tip, x - wx - lx * .1, y - wy, z - wz - lz * .1, body);
    }
    private static void quad(double ax, double ay, double az, int a, double bx, double by, double bz, int b, double cx, double cy, double cz, int c, double dx, double dy, double dz, int d) { vertex(ax, ay, az, a); vertex(bx, by, bz, b); vertex(cx, cy, cz, c); vertex(dx, dy, dz, d); quads++; }
    /** 0..1: how much of its color a sword has lost to the white. */
    private static double pale;
    static void vertex(double x, double y, double z, int c) { corner(x, y, z, swapped(pale > 0 ? mix(c, c == RIM ? 0xB79BFF : 0xFFFFFF, pale) : c) | 0xFF000000); }
    static int mix(int a, int b, double f) { f = Math.max(0, Math.min(1, f)); int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return r; }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { CASTS.clear(); }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e) { if (e.getLevel().isClientSide()) CASTS.clear(); }
}
