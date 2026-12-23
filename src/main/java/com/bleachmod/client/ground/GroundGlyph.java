package com.bleachmod.client.ground;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.visual.WarningArea;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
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
    private static final int MAX = 24, SWEEP = 5, FLASH = 2, FADE = 12, MARK = 15; private static final float CELL = .125F; private static final double VISIBLE = 48;
    /** Nothing, faint texture, line of the motif, outline. */
    private static final byte NONE = 0, FAINT = 1, LINE = 2, RIM = 3;
    private static final int[][] COLORS = {{0xFF8FBF, 0xFFE3EF}, {0x6FC8F2, 0xE6FBFF}, {0xF0661E, 0xFFD36B}, {0xB5122B, 0xFF9AA6}, {0xB9A58A, 0xFFF1D6}, {0x4FA8FF, 0xE0F2FF}, {0x7D2BD6, 0xE3C4FF}};
    private static final int CONTRAST = 0xFFFFFF, CONTRAST_INSIDE = 0xFFD400;
    private static final class CellType extends RenderType {
        private CellType() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, true, () -> { }, () -> { }); }
        static final RenderType TYPE = create("bleachmod_ground_glyph", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, true, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setLayeringState(VIEW_OFFSET_Z_LAYERING).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
    /** Cells are computed once, when the drawing appears. front: 0..1 from the origin of the blow; turn: 0..1 around the outline. */
    private static final class Glyph {
        Vec3 at; long start; int fill, motif, count; boolean outlineOnly, mark; float delay; float dim = 1; float[] x, z, front, turn, noise; byte[] kind;
        void room(int n) { x = new float[n]; z = new float[n]; front = new float[n]; turn = new float[n]; noise = new float[n]; kind = new byte[n]; }
        void put(double px, double pz, double f, double a, double h, byte k) { x[count] = (float) px; z[count] = (float) pz; front[count] = (float) f; turn[count] = (float) a; noise[count] = (float) h; kind[count++] = k; }
    }
    private static final List<Glyph> ALL = new ArrayList<>();
    private GroundGlyph() { }

    public static void warn(AreaWarningS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.player.position().distanceToSqr(m.center()) > VISIBLE * VISIBLE) return;
        var source = mc.level.getEntity(m.source()); var g = new Glyph(); g.at = m.center(); g.start = mc.level.getGameTime() - m.age(); g.fill = m.fill(); g.motif = m.motif();
        boolean own = source == mc.player, ally = !own && source != null && mc.player.isAlliedTo(source); g.outlineOnly = own || ally; g.dim = ally ? .5F : 1; // IF-12: complete only for who is at risk
        var area = m.area(); int n = (int) Math.ceil(area.reach() / CELL) + 1; if (area.shape() == WarningArea.LINE) n = (int) Math.ceil(Math.hypot(area.reach(), area.width() / 2) / CELL) + 1; g.room(Math.min(4 * n * n, area(area)));
        for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
            double px = (i + .5) * CELL, pz = (j + .5) * CELL; if (!area.contains(px, pz) || g.count == g.x.length) continue;
            double front = area.front(px, pz), a = Math.atan2(area.side(px, pz), area.ahead(px, pz)) / (Math.PI * 2) + .5;
            g.put(px - CELL / 2, pz - CELL / 2, front, a, hash(i, j), area.inset(px, pz) < .2 ? RIM : motif(m.motif(), front, a, area.reach(), i, j));
        }
        add(g);
    }
    /** Cells the area can hold, with room for the ragged border. */
    private static int area(WarningArea a) { double blocks = a.shape() == WarningArea.LINE ? (a.reach() + 1) * (a.width() + 1) : Math.PI * (a.reach() + .5) * (a.reach() + .5); return (int) (blocks / (CELL * CELL)) + 64; }

    /** Marks a blow leaves: a gash, a patch of frost, a burn, a crater with cracks. */
    public static final int CUT = 0, FROST = 1, BURN = 2, CRATER = 3;
    private static final int[][] MARKS = {{0xFFE9F2, 0x6E6874}, {0xF2FDFF, 0x9BD8F2}, {0xFFB347, 0x2A1712}, {0xE8DFC8, 0x3B352E}};

    /** Appears with the blow, stays, and breaks apart cell by cell. The world does not change. {@code delay}: ticks until the blade arrives. */
    public static void mark(int kind, Vec3 at, double size, double yaw, double delay, int seed) {
        var level = Minecraft.getInstance().level; if (level == null) return; var g = new Glyph(); g.at = at; g.start = level.getGameTime(); g.delay = (float) delay; g.mark = true; g.motif = kind; int n = (int) Math.ceil(size * 1.3 / CELL) + 1; g.room(4 * n * n); double c = Math.cos(yaw), s = Math.sin(yaw);
        for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
            double px = (i + .5) * CELL, pz = (j + .5) * CELL, along = px * c + pz * s, side = pz * c - px * s, r = Math.sqrt(px * px + pz * pz) / size, a = Math.atan2(side, along), h = hash(i + seed, j - seed); byte k = NONE;
            switch (kind) {
                case CUT -> { if (Math.abs(along) < size && Math.abs(side + .12 * Math.sin(along * 2)) < .16 * (1 - Math.abs(along) / size)) k = LINE; r = Math.abs(along) / size; }
                case FROST -> { double sector = Math.PI / 3, t = Math.abs((a + Math.PI * 2) % sector - sector / 2); if (r < 1 && t * r < .07) k = LINE; else if (r < .8 - .35 * t && h > .35) k = FAINT; }
                case BURN -> { double edge = .72 + .24 * Math.sin(a * 5 + seed) * Math.cos(a * 3); if (r < edge) k = r > edge - .16 && h > .45 ? LINE : h > .12 ? FAINT : NONE; }
                default -> { double ray = Math.abs((a + Math.PI * 2 + .25 * Math.sin(r * 6 + seed)) % (Math.PI * 2 / 7) - Math.PI / 7); if (r < .42 + .1 * h) k = h > .8 ? LINE : FAINT; else if (r < 1.25 && ray * r < .06 * (1.35 - r)) k = FAINT; else if (r > .42 && r < .56 && h > .4) k = LINE; }
            }
            if (k != NONE) g.put(px - CELL / 2, pz - CELL / 2, Math.min(1, r), 0, hash(i, j), k);
        }
        add(g);
    }
    private static void add(Glyph g) { if (ALL.size() >= MAX) ALL.remove(0); ALL.add(g); }
    private static double hash(int x, int y) { long h = x * 374761393L + y * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1023.0; }

    /** Shape first, color second, so the kind of danger reads without telling colors apart. r: 0..1; turn: 0..1. */
    private static byte motif(int motif, double r, double turn, double reach, int i, int j) {
        double a = turn * Math.PI * 2; boolean line = switch (motif) {
            case AreaWarningS2C.ICE -> { double s = a % (Math.PI / 3), off = Math.min(s, Math.PI / 3 - s) * r; yield off < .028 || Math.abs(r * 4 % 1 - off * 3.2) < .14 && off < .22; }
            case AreaWarningS2C.FIRE -> Math.sin(r * 16 + 1.6 * Math.sin(a * 3)) > .62;
            case AreaWarningS2C.STITCH -> Math.abs(r - .62) < .03 || Math.abs(r - .62) < .11 && a * 9 % 1 < .22;
            case AreaWarningS2C.CRACK -> Math.abs((a * 7 / (Math.PI * 2) + .22 * Math.sin(r * 9 + Math.floor(a * 7 / (Math.PI * 2)) * 2)) % 1 - .5) < .05 / Math.max(.15, r);
            case AreaWarningS2C.STAR -> { double s = Math.abs((a + Math.PI / 5) % (Math.PI * 2 / 5) - Math.PI / 5); yield Math.abs(r * Math.cos(s + Math.PI / 5 * 1.0) - .31) < .035; }
            case AreaWarningS2C.CLAW -> Math.abs((r * Math.sin(a) * 3.4 + .4 * r * Math.cos(a) + 10) % 1 - .5) < .1 && Math.abs(r * Math.cos(a)) < .75;
            default -> Math.abs(r - (.52 + .34 * Math.abs(Math.cos(2.5 * a)))) < .04 || Math.abs(Math.sin(2.5 * a)) < .09 && r < .5; };
        return line ? LINE : (i + j & 3) == 0 ? FAINT : NONE;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { ALL.clear(); }
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ALL.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null) { ALL.clear(); return; }
        float partial = e.getPartialTick(); long time = mc.level.getGameTime(); var cam = e.getCamera().getPosition(); var m = e.getPoseStack().last().pose(); var buffers = mc.renderBuffers().bufferSource(); var out = buffers.getBuffer(CellType.TYPE); boolean contrast = VisualComfort.highContrastWarnings();
        for (int i = ALL.size() - 1; i >= 0; i--) { var g = ALL.get(i); float t = time - g.start + partial - g.delay; if (t < 0) continue; if (t > (g.mark ? MARK : g.fill + FLASH + FADE)) { ALL.remove(i); continue; } if (g.mark) mark(g, t, cam, m, out); else warning(g, t, contrast, cam, m, out); }
        buffers.endBatch(CellType.TYPE);
    }
    private static void mark(Glyph g, float t, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float open = Math.min(1, (t + .5F) / 1.5F), gone = (t - 5) / (MARK - 5F); int[] c = MARKS[g.motif]; boolean fresh = t < 2.5F;
        for (int i = 0; i < g.count; i++) if (g.front[i] <= open && g.noise[i] > gone) { boolean line = g.kind[i] == LINE; cell(g, i, line == (fresh || g.motif != CUT) ? c[0] : c[1], line ? 220 : 170, cam, m, out); }
    }
    private static void warning(Glyph g, float t, boolean contrast, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float filled = Math.min(1, t / g.fill), after = t - g.fill, sweep = t / SWEEP, edge = .2F; int body = contrast ? CONTRAST_INSIDE : COLORS[g.motif][0], light = contrast ? CONTRAST : COLORS[g.motif][1];
        for (int i = 0; i < g.count; i++) {
            byte k = g.kind[i]; int color, alpha;
            if (k == RIM) { if (g.turn[i] > sweep || after > FLASH && g.noise[i] < (after - FLASH) / FADE) continue; color = light; alpha = 230; }
            else if (g.outlineOnly) continue;
            else if (after < 0) { if (g.front[i] > filled) continue; boolean front = g.front[i] > filled - edge / 2; color = front || k == LINE ? light : body; alpha = front ? 235 : k == LINE ? 200 : k == FAINT ? 130 : 62; }
            else { if (after > FLASH && g.noise[i] < (after - FLASH) / FADE) continue; boolean lit = after < FLASH; color = lit && k >= FAINT ? light : body; alpha = lit ? k >= FAINT ? 220 : 110 : k >= FAINT ? 150 : 50; }
            cell(g, i, color, (int) (alpha * (contrast ? 1 : g.dim)), cam, m, out);
        }
    }
    private static void cell(Glyph g, int i, int color, int alpha, Vec3 cam, Matrix4f m, VertexConsumer out) {
        float x = (float) (g.at.x + g.x[i] - cam.x), y = (float) (g.at.y + .015 - cam.y), z = (float) (g.at.z + g.z[i] - cam.z); int r = color >> 16 & 255, gr = color >> 8 & 255, b = color & 255;
        out.vertex(m, x, y, z).color(r, gr, b, alpha).endVertex(); out.vertex(m, x, y, z + CELL).color(r, gr, b, alpha).endVertex(); out.vertex(m, x + CELL, y, z + CELL).color(r, gr, b, alpha).endVertex(); out.vertex(m, x + CELL, y, z).color(r, gr, b, alpha).endVertex();
    }
}
