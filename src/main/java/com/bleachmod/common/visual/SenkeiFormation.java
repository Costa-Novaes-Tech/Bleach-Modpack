package com.bleachmod.common.visual;

/**
 * Where every sword of the Senkei is, and how each one goes to its target in Ikka Senjinka. No client class here: the tests walk the same arithmetic the player sees.
 * A sword is six numbers: its point, then the direction it points to. Standing, the point is down and the hilt up; the four rows are the steps of an arena, as wide as Ikka reaches, with the caster and his enemies inside.
 */
public final class SenkeiFormation {
    public static final int ROWS = 4, PER_ROW = 48, COUNT = ROWS * PER_ROW;
    /** From the pommel to the point, in blocks. */
    public static final double LENGTH = 3.1;
    /** All of them stand before the first tick on which Ikka may be used. */
    public static final int FORMED = 18;
    /** Tick of Ikka on which the damage lands, and every point is where it was going. */
    public static final int HIT = 12;
    /** Ticks a sword takes to fall apart. */
    public static final double FALL = 3;
    /** Swords that go into the body itself; the next ones stand in the ground around it, and the rest break up in the air on their way, all around it: a ball of light, not a wall in front of it. */
    public static final int IN_BODY = 4, IN_GROUND = 16;
    private static final double GROW = 5, TURN = 5.5, LAUNCH = 7, LATE = 1.6, SPIN = .0032;
    private SenkeiFormation() { }

    public static int row(int i) { return i / PER_ROW; }
    /** The lowest row is the widest, a little inside the reach of Ikka. */
    public static double radius(int row) { return 13.6 - 1.1 * row; }
    /** Height of the points of a row. */
    public static double height(int row) { return .5 + 3.75 * row; }
    public static double angle(int i, double turned) { int row = row(i); return 2 * Math.PI * (i % PER_ROW + (row % 2) * .5) / PER_ROW + turned * (row % 2 == 0 ? 1 : -1); }
    /** How far the rows have turned; neighbours turn against each other. They start slowly, once they stand. */
    public static double turned(double t) { double u = Math.max(0, t - FORMED * .5); return SPIN * (u - 12 * (1 - Math.exp(-u / 12))); }
    /** 0..1: the wave runs around each row and climbs from one to the next. */
    public static double grown(int i, double t) { return smooth((t - born(i)) / GROW); }
    public static double born(int i) { return (FORMED - GROW) * (.55 * row(i) / (ROWS - 1) + .45 * (i % PER_ROW) / (PER_ROW - 1.0)); }
    private static final double[] COS = new double[COUNT], SIN = new double[COUNT]; static { for (int i = 0; i < COUNT; i++) { COS[i] = Math.cos(angle(i, 0)); SIN[i] = Math.sin(angle(i, 0)); } }
    private static double spun = Double.NaN, spinC, spinS; // one turn for all of them in a frame
    /** Standing in its row, as an offset from the center. */
    public static void stand(int i, double t, double turned, double[] out) {
        if (turned != spun) { spun = turned; spinC = Math.cos(turned); spinS = Math.sin(turned); }
        int row = row(i); double r = radius(row), s = row % 2 == 0 ? spinS : -spinS; out[0] = (COS[i] * spinC - SIN[i] * s) * r; out[1] = height(row); out[2] = (SIN[i] * spinC + COS[i] * s) * r; out[3] = 0; out[4] = -1; out[5] = 0;
    }

    /** Tick on which this sword arrives: the ones for the body all on the damage, the ones around it within half a tick. */
    public static double arrives(int i, boolean body) { return body ? HIT : HIT - .5 + hash(i, 3); }
    public static double leaves(int i) { return LAUNCH + LATE * hash(i, 1); }
    /** Where the point of the {@code nth} sword of a target ends. {@code x, y, z}: its feet; {@code from}: the side this sword comes from; {@code cx, cz}: the caster, whose view of the target the swords of the ground leave open. */
    public static void goal(int i, int nth, int of, double x, double y, double z, double wide, double tall, double fromX, double fromZ, double cx, double cz, double[] out) {
        double dx = fromX - x, dz = fromZ - z, l = Math.max(.01, Math.hypot(dx, dz)); dx /= l; dz /= l;
        if (nth < IN_BODY) { out[0] = x + dx * wide * .2; out[1] = y + tall * (.42 + .32 * hash(i, 5)); out[2] = z + dz * wide * .2; return; }
        double vx = x - cx, vz = z - cz, v = Math.max(.01, Math.hypot(vx, vz)), c = ASIDE_C[i] / v, q = ASIDE_S[i] / v; dx = vx * c - vz * q; dz = vx * q + vz * c; // measured from the far side, so it slides as the target walks and never swaps sides
        if (nth >= IN_BODY + IN_GROUND) { // in the air, on a shell around the body
            double out3 = 2.4 + 2.6 * hash(i, 6), flat = SHELL_C[i] * out3; out[0] = x + dx * flat; out[1] = y + tall * .5 + SHELL_S[i] * out3; out[2] = z + dz * flat; return; }
        double r = wide * .5 + .9 + Math.min(2.8, .15 * of) * hash(i, 6); out[0] = x + dx * r; out[1] = y + .05; out[2] = z + dz * r;
    }
    /** Nobody inside the area: they come down on the ground ahead, in a loose fan. Offsets from the feet of the caster. */
    public static void nobody(int i, double forwardX, double forwardZ, double[] out) {
        double ahead = 3.5 + 7 * ((i * 7 % COUNT) + .5) / COUNT, side = (hash(i, 8) - .5) * (2.5 + ahead * .75); out[0] = forwardX * ahead + forwardZ * side; out[1] = 0; out[2] = forwardZ * ahead - forwardX * side;
    }
    /**
     * In Ikka: turns its point to the target while it draws back, then dives, always faster. {@code from}: point and direction it had when Ikka began. {@code lift}: how high over the straight line it passes.
     * On its arrival the point is exactly on the goal, wherever the goal has moved to.
     */
    public static void dive(int i, double t, double arrives, double[] from, double[] goal, double[] out) {
        double gx = goal[0] - from[0], gy = goal[1] - from[1], gz = goal[2] - from[2], far = Math.max(.01, Math.sqrt(gx * gx + gy * gy + gz * gz)), leaves = leaves(i);
        double back = .9 * smooth(t / LAUNCH), bx = from[0] - gx / far * back, by = from[1] - gy / far * back + .35 * smooth(t / LAUNCH), bz = from[2] - gz / far * back;
        double u = clamp((t - leaves) / (arrives - leaves)), run = u * u * (1.6 - .6 * u), lift = Math.min(1.6, .09 * far), arch = 4 * run * (1 - run) * lift, slope = 4 * (1 - 2 * run) * lift;
        out[0] = bx + (goal[0] - bx) * run; out[1] = by + (goal[1] - by) * run + arch; out[2] = bz + (goal[2] - bz) * run;
        double vx = goal[0] - bx, vy = goal[1] - by + slope, vz = goal[2] - bz, v = Math.max(.01, Math.sqrt(vx * vx + vy * vy + vz * vz)), k = smooth((t - 1.8 * hash(i, 2)) / (TURN - 1.8 * hash(i, 2)));
        double ax = from[3] * (1 - k) + vx / v * k, ay = from[4] * (1 - k) + vy / v * k, az = from[5] * (1 - k) + vz / v * k, a = Math.sqrt(ax * ax + ay * ay + az * az); if (a < 1e-3) { ax = vx / v; ay = vy / v; az = vz / v; a = 1; }
        out[3] = ax / a; out[4] = ay / a; out[5] = az / a;
    }

    /**
     * Shares the swords out: every target gets one before any gets two more than another, and a sword only changes its mind when its target is gone or somebody has none. Neighbours in a row go to different
     * targets, so each one is attacked from all around. An index into {@code ids}; -1 with nobody.
     */
    public static int[] share(int[] ids, int[] before) {
        int n = Math.min(COUNT, ids.length); int[] out = new int[COUNT], load = new int[Math.max(1, n)]; java.util.Arrays.fill(out, -1); if (n == 0) return out; int most = (COUNT + n - 1) / n;
        if (before != null) for (int i = 0; i < COUNT; i++) for (int k = 0; k < n; k++) if (before[i] == ids[k] && load[k] < most) { out[i] = k; load[k]++; }
        for (int i = 0; i < COUNT; i++) if (out[i] < 0) { int k = least(load, n); out[i] = k; load[k]++; }
        for (int k = least(load, n); load[k] == 0; k = least(load, n)) { int rich = 0; for (int j = 1; j < n; j++) if (load[j] > load[rich]) rich = j; for (int i = COUNT - 1; i >= 0; i--) if (out[i] == rich) { out[i] = k; load[rich]--; load[k]++; break; } }
        return out;
    }
    private static int least(int[] load, int n) { int k = 0; for (int j = 1; j < n; j++) if (load[j] < load[k]) k = j; return k; }

    /** The same numbers for the swords themselves, which ask for them several times per frame. */
    private static final double[] KNOWN = new double[COUNT * 16]; static { for (int i = 0; i < KNOWN.length; i++) KNOWN[i] = random(i / 16, i % 16); }
    public static double hash(int x, int y) { return x < COUNT && y < 16 ? KNOWN[x * 16 + y] : KNOWN[Math.floorMod((int) ((x * 2654435761L ^ y * 320743257L) >>> 7), KNOWN.length)]; }
    private static double random(int x, int y) { long h = x * 374761393L + y * 668265263L + 97; h = (h ^ (h >> 13)) * 1274126177L; return ((h ^ (h >> 16)) & 1023) / 1024.0; }
    /** Fixed angles of each sword around its target: to which side, and how high in the air. */
    private static final double[] ASIDE_C = new double[COUNT], ASIDE_S = new double[COUNT], SHELL_C = new double[COUNT], SHELL_S = new double[COUNT];
    static { for (int i = 0; i < COUNT; i++) { double turn = (hash(i, 9) * 2 - 1) * 2.5, up = .15 + hash(i, 10); ASIDE_C[i] = Math.cos(turn); ASIDE_S[i] = Math.sin(turn); SHELL_C[i] = Math.cos(up); SHELL_S[i] = Math.sin(up); } }
    public static double smooth(double u) { u = clamp(u); return u * u * (3 - 2 * u); }
    private static double clamp(double u) { return Math.max(0, Math.min(1, u)); }
}
