package com.bleachmod.client.world.sewn;

import com.bleachmod.common.world.sewn.SewnScene;

/** Gathers quads of plain color, counted from the middle of the place at the height of the feet. Free of the game, so tests can look at the shapes. */
public class SewnMesh {
    @FunctionalInterface public interface Sink { void vertex(double x, double y, double z, int argb); }
    protected final Sink sink; public int quads;
    public SewnMesh(Sink sink) { this.sink = sink; }

    public void quad(double[] a, double[] b, double[] c, double[] d, int ca, int cb, int cc, int cd) { sink.vertex(a[0], a[1], a[2], ca); sink.vertex(b[0], b[1], b[2], cb); sink.vertex(c[0], c[1], c[2], cc); sink.vertex(d[0], d[1], d[2], cd); quads++; }
    public void quad(double[] a, double[] b, double[] c, double[] d, int color) { quad(a, b, c, d, color, color, color, color); }

    public static int mix(int a, int b, double f) { f = SewnScene.clamp(f); int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) Math.round((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return r | 0xFF000000; }
    /** Brighter or darker, keeping the hue. */
    public static int shade(int c, double k) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) Math.min(255, Math.round((c >> s & 255) * k)) << s; return r | 0xFF000000; }
    public static int alpha(int c, double a) { return c & 0xFFFFFF | (int) Math.round(255 * SewnScene.clamp(a)) << 24; }
    /** The same number for everybody: 0..1. */
    public static double dice(int i, int seed) { long h = i * 0x9E3779B97F4A7C15L + seed * 0x632BE59BD9B4E019L; h ^= h >>> 32; h *= 0xD6E8FEB86659FD93L; h ^= h >>> 32; return (h >>> 40) / (double) (1 << 24); }
}
