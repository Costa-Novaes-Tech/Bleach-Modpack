package com.bleachmod.client.kido;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/**
 * Frost that settled on the ground: a flat mesh laid along a way and pressed on the blocks under it, once, when it is born. It climbs and goes down one block, stops at a wall or at a deeper fall, and a face that would hang between two heights is left out.
 */
final class FrostGround {
    /** From so many blocks ahead and to the side to a place, x and z in blocks from where the art began. */
    interface Way { void at(double ahead, double side, double[] out); }
    private static final double STEP = 1.01, EVERY = .25;
    final KidoMesh sheet, bloom, like; /** How much each point holds once it has settled, and where it is on the picture that stands for the sheet. */ final float[] last, spread; private final float[] ahead, bloomAhead, bloomHeat;
    /** How far along the way the ground lets it go, and its heights there, from the feet of who cut. */
    final double reach; final double[] heights;

    FrostGround(Minecraft mc, Vec3 from, Way way, double length, KidoMesh sheet, KidoMesh bloom) {
        double[] p = new double[2]; int n = (int) (length / EVERY) + 2; heights = new double[n]; double before = Double.NaN; int k = 0;
        for (; k < n; k++) { way.at(k * EVERY, 0, p); double h = under(mc, from, p[0], Double.isNaN(before) ? 0 : before, p[1]); if (Double.isNaN(h) || !Double.isNaN(before) && Math.abs(h - before) > STEP) break; heights[k] = before = h; }
        like = sheet; spread = FrostSheet.spread(sheet); reach = (k - 1) * EVERY; for (int i = Math.max(1, k); i < n; i++) heights[i] = k == 0 ? 0 : heights[k - 1];
        var known = new HashMap<Long, Double>(); this.sheet = lay(mc, from, way, sheet, .014, known); this.bloom = lay(mc, from, way, bloom, .030, known);
        ahead = along(sheet); last = this.sheet.last.clone(); bloomAhead = along(bloom); bloomHeat = this.bloom.heat = this.bloom.heat.clone(); // the strength of a veil is its heat
        full = bloomHeat.clone();
    }
    private final float[] full;
    private static float[] along(KidoMesh m) { var a = new float[m.vertices]; for (int i = 0; i < a.length; i++) a[i] = m.at[i * 3]; return a; }
    double height(double ahead) { double g = Math.max(0, Math.min(heights.length - 1.001, ahead / EVERY)); int i = (int) g; return heights[i] + (heights[i + 1] - heights[i]) * (g - i); }

    private KidoMesh lay(Minecraft mc, Vec3 from, Way way, KidoMesh like, double lift, Map<Long, Double> known) {
        var m = like.copy(); double[] p = new double[2]; boolean[] good = new boolean[m.vertices];
        for (int i = 0; i < m.vertices; i++) {
            double a = m.at[i * 3], middle = height(a); way.at(a, m.at[i * 3 + 2], p); long cx = (long) Math.floor((from.x + p[0]) * 2), cz = (long) Math.floor((from.z + p[1]) * 2); // one look for each half block: slabs and stairs are that wide
            double h = known.computeIfAbsent(cx << 32 ^ cz & 0xFFFFFFFFL ^ (long) Math.floor(middle) << 60, c -> under(mc, from, cx / 2.0 + .25 - from.x, middle, cz / 2.0 + .25 - from.z)); good[i] = a <= reach + .1 && Math.abs(h - middle) <= STEP; m.at[i * 3] = (float) p[0]; m.at[i * 3 + 1] = (float) (h + lift + m.at[i * 3 + 1]); m.at[i * 3 + 2] = (float) p[1];
        }
        int[] c = m.corners, kept = new int[c.length]; int n = 0;
        for (int q = 0; q < c.length; q += 4) { double low = 1e9, high = -1e9; boolean whole = true; for (int i = 0; i < 4; i++) { whole &= good[c[q + i]]; double y = m.at[c[q + i] * 3 + 1]; low = Math.min(low, y); high = Math.max(high, y); } if (whole && high - low < .1) { System.arraycopy(c, q, kept, n, 4); n += 4; } }
        m.corners = Arrays.copyOf(kept, n); m.quads = n / 4; return m;
    }
    /** Height of what one stands on there, from the feet, or not a number. Snow that is thin enough to walk through counts too. */
    private static double under(Minecraft mc, Vec3 from, double x, double y, double z) {
        double h = SteelArts.floor(mc, from.x + x, from.y + y, from.z + z); if (Double.isNaN(h)) return h; var at = BlockPos.containing(from.x + x, h + .001, from.z + z); var on = mc.level.getBlockState(at);
        if (on.getBlock() instanceof SnowLayerBlock) h = Math.max(h, at.getY() + on.getValue(SnowLayerBlock.LAYERS) / 8.0); return h - from.y;
    }
    /** How far it has settled: what is beyond is not there yet, and its front is as loose as its border. */
    void settle(double front) {
        for (int i = 0; i < ahead.length; i++) sheet.last[i] = (float) Math.min(last[i], SealedShow.clamp((front - ahead[i]) / .8)); for (int i = 0; i < bloomAhead.length; i++) bloomHeat[i] = (float) (full[i] * SealedShow.clamp((front - bloomAhead[i]) / 1.1));
    }
}
