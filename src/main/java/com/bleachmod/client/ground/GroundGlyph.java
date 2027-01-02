package com.bleachmod.client.ground;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.visual.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.*;

/**
 * Drawings on the ground in cells of 1/8 block: the area warning (RV-2) and the mark a blow leaves (RV-1).
 * The outline of a warning is always the real damage area; the motif only decorates the inside.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class GroundGlyph {
    private static final int MAX = 24, SWEEP = 5, FLASH = 2, FADE = 12, MARK = 15; private static final float CELL = .125F; 
    /** Nothing, faint texture, line of the motif, outline. */
    private static final byte NONE = 0, FAINT = 1, LINE = 2, RIM = 3, GONE = -1;
    private static final int[][] COLORS = {{0xFF8FBF, 0xFFE3EF}, {0x6FC8F2, 0xE6FBFF}, {0xF0661E, 0xFFD36B}, {0xB5122B, 0xFF9AA6}, {0xB9A58A, 0xFFF1D6}, {0x4FA8FF, 0xE0F2FF}, {0x7D2BD6, 0xE3C4FF}, {0xE0348C, 0xFFD9E6}, {0x9DAABC, 0xFBFCFF}};
    private static final int CONTRAST = 0xFFFFFF, CONTRAST_INSIDE = 0xFFD400;
    private static final class CellType extends RenderType {
        private CellType() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, true, () -> { }, () -> { }); }
        static final RenderType TYPE = create("bleachmod_ground_glyph", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, true, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setLayeringState(VIEW_OFFSET_Z_LAYERING).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
    /** Cells are computed once, when the drawing appears. front: 0..1 from the origin of the blow; turn: 0..1 around the outline. */
    private static final class Glyph {
        Vec3 at; double start; int id, fill, hold, motif, count; boolean outlineOnly, mark; Ground ground; long[] order; int ready; WarningArea beam; float reach; GroundBurst burst; float delay, end = Float.POSITIVE_INFINITY, cell = CELL; float dim = 1; float[] x, y, z, front, turn, noise; byte[] kind; boolean[] known; Aim aim;
        void room(int n) { x = new float[n]; y = new float[n]; z = new float[n]; front = new float[n]; turn = new float[n]; noise = new float[n]; kind = new byte[n]; known = new boolean[n]; }
        void put(double px, double py, double pz, double f, double a, double h, byte k) {
            if (count == x.length) { int n = Math.max(64, count * 2); x = Arrays.copyOf(x, n); y = Arrays.copyOf(y, n); z = Arrays.copyOf(z, n); front = Arrays.copyOf(front, n); turn = Arrays.copyOf(turn, n); noise = Arrays.copyOf(noise, n); kind = Arrays.copyOf(kind, n); known = Arrays.copyOf(known, n); }
            x[count] = (float) px; y[count] = (float) py; z[count] = (float) pz; front[count] = (float) f; turn[count] = (float) a; noise[count] = (float) h; kind[count++] = k;
        }
    }
    private static final List<Glyph> ALL = new ArrayList<>();
    private GroundGlyph() { }

    public static void warn(AreaWarningS2C m) { if (Minecraft.getInstance().level == null || Minecraft.getInstance().player == null) return; long began = System.nanoTime(); add(build(m)); warnNs = System.nanoTime() - began; spent += warnNs; }
    /** The first warning of a session has to cost the same as the tenth: Java only optimizes what already ran. Computed and thrown away, a few times after joining. */
    public static void rehearse() { var p = Minecraft.getInstance().player; if (p == null) return; settle(build(new AreaWarningS2C(1, 0, 0, WarningArea.circle(4), p.position(), 1.6F, .9F, 20, 0, 0, true)), 99, 0); var wide = build(new AreaWarningS2C(1, 0, 0, WarningArea.circle(35), p.position(), 1.6F, .9F, 20, 0, 0, true)); settle(wide, 0, System.nanoTime() + 1_000_000); }
    private static Glyph build(AreaWarningS2C m) {
        var mc = Minecraft.getInstance();
        var g = new Glyph(); g.id = m.id(); g.at = m.center(); g.start = ImpactClock.arrival() - m.age(); g.fill = m.fill(); g.hold = m.hold(); g.motif = m.motif();
        boolean own = m.source() == mc.player.getId(); g.outlineOnly = !m.risk() && !asRival; g.dim = own || m.risk() ? 1 : .5F; // IF-12: complete only for who is at risk
        if (m.area().aimed()) { aimed(mc, m, g); return g; }
        var area = m.area(); double[] box = area.bounds(); double size = (box[2] - box[0]) * (box[3] - box[1]); if (area.shape() >= WarningArea.LINE) size = area.reach() * (area.width() + area.slope() * (area.shape() == WarningArea.CONE ? area.reach() : 0));
        double cell = size < 170 ? CELL : size < 800 ? CELL * 2 : CELL * 4, thick = m.motif() == AreaWarningS2C.STEEL ? cell * 1.15 : Math.max(.2, cell * 1.1); g.cell = (float) cell; g.room(1024); var ground = new Ground(mc, m, cell < .5 ? .5 : 1);
        for (int i = (int) Math.floor(box[0] / cell); i <= box[2] / cell; i++) for (int j = (int) Math.floor(box[1] / cell); j <= box[3] / cell; j++) {
            double px = (i + .5) * cell, pz = (j + .5) * cell; if (area.shape() != WarningArea.BEAM && !area.contains(px, Mth.clamp(0, area.low(), area.high()), pz)) continue;
            double py = 0, a = Math.atan2(area.side(px, pz), area.ahead(px, pz)) / (Math.PI * 2) + .5; if (area.shape() == WarningArea.BEAM) { py = ground.height(px, pz); if (Double.isNaN(py) || !area.contains(px, py, pz)) continue; }
            double front = area.front(px, py, pz); byte k = area.rim(px, Mth.clamp(py, area.low(), area.high()), pz, thick) ? RIM : m.motif() == AreaWarningS2C.CRACK && area.shape() == WarningArea.LINE ? crack(area.ahead(px, pz), area.side(px, pz), area.width() / 2, i) : motif(m.motif(), front, a, area.reach(), i, j); if (k != RIM && g.outlineOnly) continue;
            g.put(px - cell / 2, py, pz - cell / 2, front, a, hash(i, j), k);
        }
        if (area.shape() == WarningArea.BEAM) { g.beam = area; g.reach = (float) aim(mc, m); g.ready = g.count; return g; }
        g.ground = ground; g.burst = GroundBurst.of(m, ground::height); return g;
    }
    /**
     * A strip that turns with who aims it. Its cells never change: they are laid along its own axis, once, and only turn; so nothing blinks, and nothing is computed again but the height of the ground, which is kept for each place it has seen.
     * It stops turning when the blow leaves.
     */
    private static final class Aim {
        final AreaWarningS2C message; Ground ground; double x, z, yaw = Double.NaN, wide = 1, sin, cos = 1, gx = Double.NaN, gz; boolean locked; /** Every cell has been looked at. */ boolean whole; /** How much of its length is left before what would stop the body. */ double far = 1; Aim(AreaWarningS2C m) { message = m; x = m.center().x; z = m.center().z; }
    }
    private static void aimed(Minecraft mc, AreaWarningS2C m, Glyph g) {
        var area = m.area(); double half = area.width() / 2, thick = .2; g.room(1024); g.aim = new Aim(m); int sides = (int) Math.ceil(half / CELL), n = (int) Math.ceil(area.reach() / CELL);
        for (int i = -sides; i < sides; i++) for (int j = 0; j < n; j++) {
            double side = (i + .5) * CELL, ahead = (j + .5) * CELL; if (Math.abs(side) > half || ahead > area.reach()) continue; boolean rim = Math.abs(side) > half - thick || ahead < thick || ahead > area.reach() - thick; double tip = (ahead - Math.abs(side) * -.9) % 2.75;
            byte k = rim ? RIM : m.motif() == AreaWarningS2C.CRACK ? crack(ahead, side, half, j) : tip < .3 && Math.abs(side) < half - .45 ? LINE : (i & 3) == 0 ? FAINT : NONE; if (k != RIM && g.outlineOnly) continue; g.put(side - CELL / 2, 0, ahead - CELL / 2, ahead / area.reach(), ahead / area.reach(), hash(i, j), k);
        }
        g.ready = g.count;
    }
    /** Where it points on this frame. */
    private static void follow(Glyph g, float partial, float t) {
        var a = g.aim; var mc = Minecraft.getInstance(); double x = a.x, z = a.z, yaw = Double.isNaN(a.yaw) ? a.message.area().yaw() : a.yaw; var who = mc.level.getEntity(a.message.source());
        if (!a.locked && who != null) { x = Mth.lerp(partial, who.xo, who.getX()); z = Mth.lerp(partial, who.zo, who.getZ()); yaw = who.getViewYRot(partial); } boolean same = yaw == a.yaw && x == a.x && z == a.z; if (a.whole && same) return; a.whole = true; a.x = x; a.z = z; a.yaw = yaw; double r = Math.toRadians(yaw); a.sin = Math.sin(r); a.cos = Math.cos(r); a.wide = WarningArea.square(yaw); if (!same) a.far = free(mc, a) / a.message.area().reach();
        if (Double.isNaN(a.gx) || Math.abs(x - a.gx) + Math.abs(z - a.gz) > .5) { a.gx = x; a.gz = z; var m = a.message; a.ground = new Ground(mc, new AreaWarningS2C(m.id(), m.source(), m.motif(), m.area(), new Vec3(x, m.center().y, z), m.eye(), m.body(), m.fill(), m.hold(), m.age(), m.risk()), .5); }
        for (int i = 0; i < g.count; i++) { if (same && g.known[i]) continue; if (needed(g, i) > t + 1) { a.whole = false; continue; } /* its ground is found when its turn comes: never all of it in one frame */ double side = (g.x[i] + CELL / 2) * a.wide, ahead = (g.z[i] + CELL / 2) * a.far, h = a.ground.height(a.cos * side - a.sin * ahead + x - a.gx, a.sin * side + a.cos * ahead + z - a.gz); g.known[i] = !Double.isNaN(h); if (g.known[i]) g.y[i] = (float) h; }
    }
    /** The body stops at the first block in its way, so the strip closes there: as far as the blow still gets from that place. */
    private static double free(Minecraft mc, Aim a) {
        double reach = a.message.area().reach(), best = reach; for (int s = -1; s <= 1; s++) for (double up : new double[]{.12, 1, 1.7}) { var from = new Vec3(a.x + a.cos * .29 * s, a.message.center().y + up, a.z + a.sin * .29 * s); var hit = mc.level.clip(new ClipContext(from, from.add(-a.sin * (reach + .3), 0, a.cos * (reach + .3)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) best = Math.min(best, hit.getLocation().distanceTo(from) - .3 + a.message.area().width() / 2); }
        return Math.max(1, best);
    }
    /** The blow left, from here and that way: the strip stays where it is going to hurt. */
    public static void lock(int source, float yaw, Vec3 from) { for (var g : ALL) if (g.aim != null && g.aim.message.source() == source && !g.aim.locked) { var m = g.aim.message; var a = m.area(); var fixed = new Aim(new AreaWarningS2C(m.id(), m.source(), m.motif(), new WarningArea(a.shape(), a.reach(), a.width(), Mth.wrapDegrees(yaw), a.start(), a.slope(), a.low(), a.high()), new Vec3(from.x, m.center().y, from.z), m.eye(), m.body(), m.fill(), m.hold(), m.age(), m.risk())); fixed.locked = true; fixed.ground = g.aim.ground; fixed.gx = g.aim.gx; fixed.gz = g.aim.gz; g.aim = fixed; } }
    /** Tick on which a cell may be drawn for the first time: the outline runs around, the filling grows from the origin. */
    private static float needed(Glyph g, int i) { return g.kind[i] == RIM ? VisualComfort.reducedMotion() ? 0 : g.turn[i] * SWEEP : g.front[i] * g.fill; }
    /** The height of the ground is the slow part. It is found a few cells at a time, in the order they are needed, for at most this long per frame; only what is due right now does not wait. */
    private static final long BUDGET = 1_600_000; private static long spent; // since the last frame, on new warnings: it comes out of the same budget
    private static void settle(Glyph g, float t, long until) {
        if (g.order == null) { if (t < .5F && System.nanoTime() > until) return; g.order = new long[g.count]; for (int i = 0; i < g.count; i++) g.order[i] = (long) (needed(g, i) * 1000) << 32 | i; Arrays.sort(g.order); }
        while (g.ready < g.order.length) {
            int i = (int) g.order[g.ready]; if (needed(g, i) > t + .5F && (g.ready & 7) == 0 && System.nanoTime() > until) return; g.ready++;
            double px = g.x[i] + g.cell / 2, pz = g.z[i] + g.cell / 2, py = g.ground.height(px, pz); if (Double.isNaN(py) || !g.ground.m.area().contains(px, py, pz)) g.kind[i] = GONE; else { g.y[i] = (float) py; g.known[i] = true; }
        }
        g.ground = null;
    }
    /** How far the line of a beam goes before the first wall. */
    private static double aim(Minecraft mc, AreaWarningS2C m) {
        double[] a = m.area().axis(0), b = m.area().axis(m.area().reach()); var from = m.center().add(a[0], a[1], a[2]); var hit = mc.level.clip(new ClipContext(from, m.center().add(b[0], b[1], b[2]), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); return hit.getLocation().distanceTo(from);
    }
    /** The attack was interrupted. */
    public static void end(int id) { double now = ImpactClock.arrival(); for (var g : ALL) if (!g.mark && g.id == id) g.end = Math.min(g.end, (float) (now - g.start)); }

    /** Height of the ground around the center, two rays per block. No number where there is a wall, a hole, or a corner the attack cannot see: the drawing stops there. */
    private static final class Ground {
        final Minecraft mc; final AreaWarningS2C m; final double step; final Map<Long, Double> known = new HashMap<>();
        Ground(Minecraft mc, AreaWarningS2C m, double step) { this.mc = mc; this.m = m; this.step = step; }
        double height(double dx, double dz) {
            double x = m.center().x + dx, z = m.center().z + dz; long i = (long) Math.floor(x / step), j = (long) Math.floor(z / step); return known.computeIfAbsent(i << 32 ^ j & 0xFFFFFFFFL, k -> look((i + .5) * step, (j + .5) * step));
        }
        private double look(double x, double z) {
            double y = m.center().y, top = y + Math.min(m.area().high(), 2.8) + .02, bottom = y + m.area().low() - .02; if (!mc.level.hasChunkAt(net.minecraft.core.BlockPos.containing(x, y, z))) return Double.NaN;
            var hit = mc.level.clip(new ClipContext(new Vec3(x, top, z), new Vec3(x, bottom, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() == HitResult.Type.MISS || hit.isInside() || hit.getDirection() != net.minecraft.core.Direction.UP) return Double.NaN;
            double h = hit.getLocation().y; if (m.eye() >= 0) { var from = m.center().add(0, m.eye(), 0); if (mc.level.clip(new ClipContext(from, new Vec3(x, h + m.body(), z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return Double.NaN; }
            return h - y;
        }
    }

    /** Marks a blow leaves: a gash, a patch of frost, a burn, a crater with cracks. */
    public static final int CUT = 0, FROST = 1, BURN = 2, CRATER = 3;
    private static final int[][] MARKS = {{0xFFE9F2, 0x6E6874}, {0xF2FDFF, 0x9BD8F2}, {0xFFB347, 0x2A1712}, {0xE8DFC8, 0x3B352E}};

    /** Appears with the blow, stays, and breaks apart cell by cell. The world does not change. {@code delay}: ticks until the blade arrives. */
    public static void mark(int kind, Vec3 at, double size, double yaw, double delay, int seed) {
        var level = Minecraft.getInstance().level; if (level == null) return; var g = new Glyph(); g.at = at; g.start = ImpactClock.arrival(); g.delay = (float) delay; g.mark = true; g.motif = kind; int n = (int) Math.ceil(size * 1.3 / CELL) + 1; g.room(4 * n * n); double c = Math.cos(yaw), s = Math.sin(yaw);
        for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
            double px = (i + .5) * CELL, pz = (j + .5) * CELL, along = px * c + pz * s, side = pz * c - px * s, r = Math.sqrt(px * px + pz * pz) / size, a = Math.atan2(side, along), h = hash(i + seed, j - seed); byte k = NONE;
            switch (kind) {
                case CUT -> { if (Math.abs(along) < size && Math.abs(side + .12 * Math.sin(along * 2)) < .16 * (1 - Math.abs(along) / size)) k = LINE; r = Math.abs(along) / size; }
                case FROST -> { double sector = Math.PI / 3, t = Math.abs((a + Math.PI * 2) % sector - sector / 2); if (r < 1 && t * r < .07) k = LINE; else if (r < .8 - .35 * t && h > .35) k = FAINT; }
                case BURN -> { double edge = .72 + .24 * Math.sin(a * 5 + seed) * Math.cos(a * 3); if (r < edge) k = r > edge - .16 && h > .45 ? LINE : h > .12 ? FAINT : NONE; }
                default -> { double ray = Math.abs((a + Math.PI * 2 + .25 * Math.sin(r * 6 + seed)) % (Math.PI * 2 / 7) - Math.PI / 7); if (r < .42 + .1 * h) k = h > .8 ? LINE : FAINT; else if (r < 1.25 && ray * r < .06 * (1.35 - r)) k = FAINT; else if (r > .42 && r < .56 && h > .4) k = LINE; }
            }
            if (k != NONE) g.put(px - CELL / 2, 0, pz - CELL / 2, Math.min(1, r), 0, hash(i, j), k);
        }
        add(g);
    }
    private static void add(Glyph g) { if (ALL.size() >= MAX) ALL.remove(0); ALL.add(g); }
    private static double hash(int x, int y) { long h = x * 374761393L + y * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1023.0; }

    /** The crack of a long strip: it zigzags down the middle and splits to both sides. Around a center, one crack would open like a wedge. */
    private static byte crack(double along, double side, double half, int i) {
        double u = along / CrackLine.STRETCH - Math.floor(along / CrackLine.STRETCH);
        return Math.abs(side - CrackLine.middle(along, half)) < .19 || u < CrackLine.BRANCH && Math.abs(side - CrackLine.branch(along, half)) < .13 ? LINE : (i & 3) == 0 ? FAINT : NONE;
    }
    /** Shape first, color second, so the kind of danger reads without telling colors apart. r: 0..1; turn: 0..1. */
    private static byte motif(int motif, double r, double turn, double reach, int i, int j) {
        double a = turn * Math.PI * 2; boolean line = switch (motif) {
            case AreaWarningS2C.ICE -> { double s = a % (Math.PI / 3), off = Math.min(s, Math.PI / 3 - s) * r; yield off < .028 || Math.abs(r * 4 % 1 - off * 3.2) < .14 && off < .22; }
            case AreaWarningS2C.FIRE -> Math.sin(r * 16 + 1.6 * Math.sin(a * 3)) > .62;
            case AreaWarningS2C.STITCH -> Math.abs(r - .62) < .03 || Math.abs(r - .62) < .11 && a * 9 % 1 < .22;
            case AreaWarningS2C.CRACK -> Math.abs((a * 7 / (Math.PI * 2) + .22 * Math.sin(r * 9 + Math.floor(a * 7 / (Math.PI * 2)) * 2)) % 1 - .5) < .05 / Math.max(.15, r);
            case AreaWarningS2C.STAR -> { double s = Math.abs((a + Math.PI / 5) % (Math.PI * 2 / 5) - Math.PI / 5); yield Math.abs(r * Math.cos(s + Math.PI / 5 * 1.0) - .31) < .035; }
            case AreaWarningS2C.CLAW -> Math.abs((r * Math.sin(a) * 3.4 + .4 * r * Math.cos(a) + 10) % 1 - .5) < .1 && Math.abs(r * Math.cos(a)) < .75;
            case AreaWarningS2C.SENJU -> { // ten bolts that point at the middle
                double side = Math.abs((turn * 10) % 1 - .5), half = .4 * Math.sqrt(Math.max(0, Math.min(1, (r - .34) / .3))) * Math.min(1, (1.02 - r) / .22); yield r > .34 && Math.abs(side - half) < .055 / r; }
            default -> Math.abs(r - (.52 + .34 * Math.abs(Math.cos(2.5 * a)))) < .04 || Math.abs(Math.sin(2.5 * a)) < .09 && r < .5; };
        return line ? LINE : (i & 3) == 0 ? FAINT : NONE;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { ALL.clear(); }
    /** Only for the capture: shows the techniques of our own player as a rival sees them. */
    public static boolean asRival;
    /** Counters for the QA capture: time to compute the last warning, and to draw the last frame. */
    public static long warnNs, drawNs, burstNs, /** Of drawNs, what the card took. */ sendNs; public static int cells;
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ALL.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null) { ALL.clear(); return; }
        long began = System.nanoTime(); cells = 0; double now = ImpactClock.now(e.getPartialTick()); var cam = e.getCamera().getPosition(); var m = e.getPoseStack().last().pose(); var buffers = mc.renderBuffers().bufferSource(); var out = buffers.getBuffer(CellType.TYPE); boolean contrast = VisualComfort.highContrastWarnings();
        long until = began + BUDGET - spent; spent = 0; for (int i = ALL.size() - 1; i >= 0; i--) { var g = ALL.get(i); if (g.ground != null) settle(g, (float) (now - g.start), until); float t = (float) (now - g.start) - g.delay; if (t < 0) continue; if (t > (g.mark ? MARK : Math.min(g.end, g.fill + FLASH + g.hold) + FADE)) { ALL.remove(i); continue; } if (g.mark) mark(g, t, cam, m, out); else if (g.aim != null) { follow(g, e.getPartialTick(), t); flush(m, out); var a = g.aim; turned = true; turnSin = (float) a.sin; turnCos = (float) a.cos; turnWide = (float) a.wide; turnFar = (float) a.far; turnX = (float) (a.x - cam.x); turnY = (float) (g.at.y - cam.y); turnZ = (float) (a.z - cam.z); warning(g, t, contrast, cam, m, out); flush(m, out); turned = false; } else { warning(g, t, contrast, cam, m, out); if (g.beam != null) { flush(m, out); line(g, t, contrast, cam, m, out); } if (g.burst != null && g.end >= g.burst.at - 1.5F) { flush(m, out); long from = System.nanoTime(); g.burst.draw(t, g.at, cam, m, out); burstNs += System.nanoTime() - from; } } }
        flush(m, out); sendNs = System.nanoTime(); buffers.endBatch(CellType.TYPE); drawNs = System.nanoTime() - began; sendNs = System.nanoTime() - sendNs;
    }
    private static void mark(Glyph g, float t, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float open = Math.min(1, (t + .5F) / 1.5F), gone = (t - 5) / (MARK - 5F); int[] c = MARKS[g.motif]; boolean fresh = t < 2.5F;
        for (int i = 0; i < g.count; i++) if (g.front[i] <= open && g.noise[i] > gone) { boolean line = g.kind[i] == LINE; cell(g, i, line == (fresh || g.motif != CUT) ? c[0] : c[1], line ? 220 : 170, cam, m, out); }
    }
    /** Outline, filling, blow. While the place goes on hurting, the outline and the lines of the motif stay. Less motion: the outline is there at once and it fades evenly. No flashes: the blow does not light up. */
    private static void warning(Glyph g, float t, boolean contrast, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float filled = Math.min(1, t / g.fill), after = t - g.fill, sweep = VisualComfort.reducedMotion() ? 1 : t / SWEEP, edge = .2F, gone = (t - Math.min(g.end, g.fill + FLASH + g.hold)) / FADE, flash = VisualComfort.flash(); boolean cut = g.end < g.fill, soft = VisualComfort.reducedMotion(); int body = contrast ? CONTRAST_INSIDE : COLORS[g.motif][0], light = contrast ? CONTRAST : COLORS[g.motif][1];
        for (int i = 0; i < g.count; i++) {
            byte k = g.kind[i]; int color, alpha; if (k == GONE || (g.ground != null || g.aim != null) && !g.known[i]) continue; if (gone > 0 && !soft && g.noise[i] < gone) continue;
            if (k == RIM) { if (g.turn[i] > sweep) continue; color = light; alpha = 230; }
            else if (after < 0 || cut) { if (g.front[i] > filled) continue; boolean front = !cut && g.front[i] > filled - edge / 2; color = front || k == LINE ? light : body; alpha = front ? 235 : k == LINE ? 200 : k == FAINT ? 130 : 62; }
            else { boolean lit = after < FLASH && flash > 0; color = lit && k >= FAINT || k == LINE ? light : body; alpha = lit ? k >= FAINT ? 150 + (int) (70 * flash) : 62 + (int) (48 * flash) : k == LINE ? 170 : k == FAINT ? 90 : g.hold > 0 ? 30 : 50; }
            if (gone > 0 && soft) alpha *= Math.max(0, 1 - gone); cell(g, i, color, (int) (alpha * (contrast ? 1 : g.dim)), cam, m, out);
        }
    }
    /**
     * The line of sight of a beam, in the air and on its very axis, from the lock to the shot: who is aimed at has the ellipse under the feet and would not see it. It starts as a thread and grows, but never past the
     * width of the beam, and a bright front runs along it and arrives with the damage. Seen from inside, the two edges open to the sides and meet at the mouth; the filling clears near the camera, and everything clears
     * around the middle of the screen of who has the line on them, so it never covers what is being aimed at.
     */
    private static void line(Glyph g, float t, boolean contrast, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float after = t - g.fill, gone = Math.max(0, (t - Math.min(g.end, g.fill + FLASH)) / 5); if (gone >= 1) return; boolean soft = VisualComfort.reducedMotion(); float filled = Math.min(1, t / g.fill), shown = soft ? g.reach : g.reach * Math.min(1, t / 3), wide = (float) g.beam.beam() * (g.outlineOnly ? .08F : .06F + .94F * filled * filled), front = filled * g.reach;
        int body = contrast ? CONTRAST_INSIDE : COLORS[g.motif][0], light = contrast ? CONTRAST : COLORS[g.motif][1]; boolean lit = after >= 0 && after < FLASH && VisualComfort.flash() > 0 && g.end >= g.fill;
        double[] a = g.beam.axis(0), b = g.beam.axis(1); double ox = g.at.x + a[0] - cam.x, oy = g.at.y + a[1] - cam.y, oz = g.at.z + a[2] - cam.z, dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        var see = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector(); double near = -(ox * dx + oy * dy + oz * dz), px = ox + dx * near, py = oy + dy * near, pz = oz + dz * near; boolean inside = near > 0 && near < g.reach + 1 && px * px + py * py + pz * pz < 6.25;
        double nx = dy * oz - dz * oy, ny = dz * ox - dx * oz, nz = dx * oy - dy * ox, l = Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-4) return; nx /= l; ny /= l; nz /= l;
        for (float s = 0; s < shown; s += .5F) {
            float e = Math.min(shown, s + .5F); double x0 = ox + dx * s, y0 = oy + dy * s, z0 = oz + dz * s, away = Math.sqrt(x0 * x0 + y0 * y0 + z0 * z0), clear = Mth.clamp((away - 2) / 7, 0, 1), rim = wide * .5, thin = Math.min(rim, .014 + away * .008), show = (1 - gone) * (contrast ? 1 : g.dim) * Mth.clamp((away - .8) / 1.2, 0, 1);
            if (inside) { double facing = (x0 * see.x() + y0 * see.y() + z0 * see.z()) / Math.max(.01, away); show *= .15 + .85 * Mth.clamp((.9986 - facing) / .006, 0, 1); }
            boolean head = !soft && after < 0 && s <= front && s > front - 1.5F; int color = head || lit ? light : body;
            strip(x0, y0, z0, dx * (e - s), dy * (e - s), dz * (e - s), nx, ny, nz, -Math.min(rim, .03 + clear * away * .045), Math.min(rim, .03 + clear * away * .045), color, (head ? 170 : lit ? 95 + 60 * VisualComfort.flash() : 95) * (.12 + .88 * clear) * show, m, out); if (g.outlineOnly) continue;
            strip(x0, y0, z0, dx * (e - s), dy * (e - s), dz * (e - s), nx, ny, nz, -Math.min(rim * .24, thin), Math.min(rim * .24, thin), light, 215 * show, m, out);
            strip(x0, y0, z0, dx * (e - s), dy * (e - s), dz * (e - s), nx, ny, nz, -rim, -rim + thin, light, 200 * show, m, out); strip(x0, y0, z0, dx * (e - s), dy * (e - s), dz * (e - s), nx, ny, nz, rim - thin, rim, light, 200 * show, m, out);
        }
    }
    /** One piece along the line, from {@code from} to {@code to} across it. */
    private static void strip(double x, double y, double z, double dx, double dy, double dz, double nx, double ny, double nz, double from, double to, int color, double alpha, Matrix4f m, VertexConsumer out) {
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255, a = (int) alpha; if (a <= 0) return; cells++;
        out.vertex(m, (float) (x + nx * from), (float) (y + ny * from), (float) (z + nz * from)).color(r, g, b, a).endVertex(); out.vertex(m, (float) (x + dx + nx * from), (float) (y + dy + ny * from), (float) (z + dz + nz * from)).color(r, g, b, a).endVertex();
        out.vertex(m, (float) (x + dx + nx * to), (float) (y + dy + ny * to), (float) (z + dz + nz * to)).color(r, g, b, a).endVertex(); out.vertex(m, (float) (x + nx * to), (float) (y + ny * to), (float) (z + nz * to)).color(r, g, b, a).endVertex();
    }
    // Cells of one row that look the same become a single strip: most of a warning is that.
    private static float runX, runY, runZ, runEnd, runWide; private static int runColor, runAlpha = -1;
    /** A strip that turns is drawn along its own axis: x to its side, z ahead. */
    private static boolean turned; private static float turnSin, turnCos, turnWide, turnFar, turnX, turnY, turnZ;
    private static void turn(float x, float y, float z, int r, int g, int b, int a, Matrix4f m, VertexConsumer out) { x *= turnWide; z *= turnFar; out.vertex(m, turnX + turnCos * x - turnSin * z, turnY + y, turnZ + turnSin * x + turnCos * z).color(r, g, b, a).endVertex(); }
    private static void cell(Glyph g, int i, int color, int alpha, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float x = turned ? g.x[i] : (float) (g.at.x + g.x[i] - cam.x), y = turned ? g.y[i] + .015F : (float) (g.at.y + g.y[i] + .015 - cam.y), z = turned ? g.z[i] : (float) (g.at.z + g.z[i] - cam.z);
        if (alpha == runAlpha && color == runColor && Math.abs(x - runX) < 1e-3F && Math.abs(y - runY) < 1e-3F && Math.abs(z - runEnd) < 1e-3F && g.cell == runWide) { runEnd = z + g.cell; return; }
        flush(m, out); runX = x; runY = y; runZ = z; runEnd = z + g.cell; runWide = g.cell; runColor = color; runAlpha = alpha;
    }
    private static void flush(Matrix4f m, VertexConsumer out) {
        if (runAlpha < 0) return; int r = runColor >> 16 & 255, g = runColor >> 8 & 255, b = runColor & 255, a = runAlpha; float x = runX, y = runY, z = runZ, s = runWide; runAlpha = -1; cells++;
        if (turned) { turn(x, y, z, r, g, b, a, m, out); turn(x, y, runEnd, r, g, b, a, m, out); turn(x + s, y, runEnd, r, g, b, a, m, out); turn(x + s, y, z, r, g, b, a, m, out); return; }
        out.vertex(m, x, y, z).color(r, g, b, a).endVertex(); out.vertex(m, x, y, runEnd).color(r, g, b, a).endVertex(); out.vertex(m, x + s, y, runEnd).color(r, g, b, a).endVertex(); out.vertex(m, x + s, y, z).color(r, g, b, a).endVertex();
    }
}
