package com.bleachmod.common.visual;

import com.bleachmod.common.technique.BenihimePolicy;
import java.util.*;

/**
 * Shape and time of the crimson arts of Benihime, free of Minecraft types so they can be tested. The net is one fixed graph on a disc of radius one: an irregular mesh of triangles with a round rim.
 * Every place is a function of the time since the cast, so nothing has to be sent while it flies, falls, tightens or burns.
 */
public final class CrimsonNet {
    /** Ticks from the cast to the ground; the same number as the area warning. FIRE_TICKS: from the stab to the blast. */
    public static final int FALL = 20, FIRE_TICKS = 16;
    /** The net leaves the blade; the first bead lights up, after the fire ran along the fuse; the last one. */
    public static final double THROWN = 4, FUSE = 3, FIRST = 5, LAST = 15;
    private static final int[] RINGS = {1, 5, 9, 13, 16}; private static final double[] AT = {0, .27, .53, .78, 1};
    public static final int NODES = 44, RIM = 28;
    public static final double[] X = new double[NODES], Z = new double[NODES], R = new double[NODES];
    /** Pairs of nodes. */
    public static final int[][] EDGES;
    private CrimsonNet() { }

    static {
        int n = 0; int[] first = new int[RINGS.length];
        for (int k = 0; k < RINGS.length; k++) { first[k] = n; for (int i = 0; i < RINGS[k]; i++, n++) {
            double a = (i + k * .37 + (hash(n, 1) - .5) * .5) * 2 * Math.PI / RINGS[k], r = k == 0 || k == RINGS.length - 1 ? AT[k] : AT[k] + (hash(n, 2) - .5) * .09; X[n] = Math.cos(a) * r; Z[n] = Math.sin(a) * r; R[n] = r; } }
        var edges = new ArrayList<int[]>();
        for (int k = 1; k < RINGS.length; k++) for (int i = 0; i < RINGS[k]; i++) {
            int a = first[k] + i; edges.add(new int[]{a, first[k] + (i + 1) % RINGS[k]}); var near = new ArrayList<Integer>(); for (int j = 0; j < RINGS[k - 1]; j++) near.add(first[k - 1] + j);
            near.sort(Comparator.comparingDouble(b -> length(a, b))); for (int j = 0; j < Math.min(2, near.size()); j++) edges.add(new int[]{a, near.get(j)});
        }
        EDGES = edges.toArray(int[][]::new);
    }
    /** Length of an edge on the disc of radius one. */
    public static double length(int a, int b) { return Math.hypot(X[a] - X[b], Z[a] - Z[b]); }

    // ---- Nake ----
    /** Blocks done by the crescent, exactly as the damage goes. */
    public static double flown(double age, double reach) { return Math.max(0, Math.min(reach, (age + 1) * BenihimePolicy.SHOT_STEP)); }

    // ---- the throw ----
    /** 0 on the blade, 1 over the center. */
    public static double carried(double t) { return smooth((t - THROWN) / 8); }
    /** Share of the radius that is already open. */
    public static double spread(double t) { double u = 1 - clamp((t - THROWN - 1) / 10); return .025 + .975 * (1 - u * u); }
    /** 0 at the top, 1 on the ground: the rim goes first, and everything arrives together on the tick the server binds. {@code r}: 0 center, 1 rim. */
    public static double fallen(double t, double r) { double from = 12 - 3 * r; return Math.pow(clamp((t - from) / (FALL - from)), 1.8); }
    /** Where a point of the net is. {@code tip}: of the blade when it was thrown; {@code center}: on the ground; {@code high}: how far over it the net opens; {@code ground}: height of the ground under this point. */
    public static void place(double x, double z, double r, double t, double[] tip, double[] center, double high, double ground, boolean still, double[] out) {
        double go = carried(t), open = BenihimePolicy.NET_RADIUS * spread(t), turn = still ? 0 : 1.1 * (1 - spread(t)), c = Math.cos(turn), s = Math.sin(turn), fall = fallen(t, r), top = tip[1] + (center[1] + high - tip[1]) * smooth((t - THROWN) / 7);
        out[0] = tip[0] + (center[0] - tip[0]) * go + (x * c - z * s) * open; out[2] = tip[2] + (center[2] - tip[2]) * go + (x * s + z * c) * open;
        double bow = high * .42 * r * r * spread(t) * (1 - fall); out[1] = top - bow + (ground - top + bow) * fall;
    }

    // ---- the fire ----
    /** The tick on which each node lights up, one after the other along the cords, from the node the point touched. */
    public static double[] lights(int from) {
        double[] far = new double[NODES]; Arrays.fill(far, 1e9); far[from] = 0;
        for (int round = 0; round < NODES; round++) for (var e : EDGES) { double l = length(e[0], e[1]); far[e[1]] = Math.min(far[e[1]], far[e[0]] + l); far[e[0]] = Math.min(far[e[0]], far[e[1]] + l); }
        double most = 0; for (double f : far) most = Math.max(most, f); for (int i = 0; i < NODES; i++) far[i] = FIRST + (LAST - FIRST) * far[i] / most; return far;
    }
    /** The node of the rim closest to a direction. */
    public static int entry(double x, double z) { int best = RIM; double most = -1e9; for (int i = RIM; i < NODES; i++) { double d = X[i] * x + Z[i] * z; if (d > most) { most = d; best = i; } } return best; }

    public static double clamp(double t) { return Math.max(0, Math.min(1, t)); }
    public static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    public static double hash(int x, int y) { long h = x * 374761393L + y * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1023.0; }
}
