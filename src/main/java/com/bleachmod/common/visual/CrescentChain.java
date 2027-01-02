package com.bleachmod.common.visual;

/**
 * The chain that hangs from the grip of the Shikai of Hyorinmaru, with the crescent blade at its end (ch. 132 and 334, ep. 48 and 104): weights on a line that never stretches, follow the hand late, slide along the ground and stay out of his body. Pure sums, so that the test runs the same ones as the picture.
 * It hurts nobody and weighs nothing for the rule.
 */
public final class CrescentChain {
    /** Links in sight, and blocks between the middles of two of them. */
    public static final int LINKS = 8; public static final double PITCH = .078;
    /** Blocks from the ring of the crescent to its far side, and how wide it is from point to point. */
    public static final double DEEP = .42, WIDE = .46;
    /** Places of the line: the grip, one for each link, and the far side of the crescent. */
    public static final int NODES = LINKS + 2;
    /** Blocks per tick squared, and what is left of the speed after a tick. It is lighter than iron: in ch. 334 it floats behind him. */
    public static final double PULL = .046; private static final double KEEP = .90;
    /** The step of the sums, in ticks. */ private static final double STEP = .25; private static final int ROUNDS = 14;
    /** How far his body keeps it, and up to what height over his feet. */ private static final double BODY = .33, HIP = 1.25;
    /** Farther than this between two pictures he was somewhere else. */ private static final double JUMP = 3;

    public final double[][] at = new double[NODES][3]; private final double[][] was = new double[NODES][3]; private final double[] hand = new double[3]; private boolean known;
    /** How many of the links are out, 0 to {@link #LINKS}: they fall from the grip one by one when the sword is released, and go back into it. */ public double out = LINKS; /** All of it against the size it has: smaller through his own eyes, where it hangs right before them. */ public double size = 1;

    /** Blocks from a place of the line to the next one. */
    public double length(int i) { return size * (i == NODES - 2 ? DEEP : PITCH * Math.max(.02, Math.min(1, out - i))); }
    /** Height of the ground under a place, or not a number where there is none near. */
    public interface Ground { double under(double x, double y, double z); }
    public void forget() { known = false; }

    /**
     * {@code x, y, z}: the foot of the grip. {@code bx, by, bz}: his feet. {@code px, pz}: a steady push along the ground, and {@code aside} a breath of air that comes and goes, in blocks per tick squared. {@code dt}: ticks.
     */
    public void step(double x, double y, double z, double bx, double by, double bz, double px, double pz, double aside, double phase, double dt, Ground ground) {
        double far = Math.abs(x - hand[0]) + Math.abs(y - hand[1]) + Math.abs(z - hand[2]); if (!known || !(far < JUMP)) { known = true; double d = 0; for (int i = 0; i < NODES; i++) { at[i][0] = x; at[i][1] = y - d; at[i][2] = z; System.arraycopy(at[i], 0, was[i], 0, 3); if (i < NODES - 1) d += length(i); } hand[0] = x; hand[1] = y; hand[2] = z; dt = Math.max(dt, STEP); }
        int n = (int) Math.ceil(Math.min(4, dt) / STEP); if (n <= 0) return; double h = Math.min(4, dt) / n, keep = Math.pow(size < 1 ? .80 : KEEP, h), pull = PULL * (size < 1 ? 2.4 : 1) /* heavier there: it must not rise over whom he looks at */, ox = hand[0], oy = hand[1], oz = hand[2];
        for (int k = 1; k <= n; k++) {
            double f = k / (double) n, ax = ox + (x - ox) * f, ay = oy + (y - oy) * f, az = oz + (z - oz) * f, wind = aside * Math.sin(phase + k * h * .05);
            for (int i = 1; i < NODES; i++) { double[] p = at[i], q = was[i]; double vx = (p[0] - q[0]) * keep, vy = (p[1] - q[1]) * keep, vz = (p[2] - q[2]) * keep, v = Math.sqrt(vx * vx + vy * vy + vz * vz), most = 1.1 * h; if (v > most) { vx *= most / v; vy *= most / v; vz *= most / v; } System.arraycopy(p, 0, q, 0, 3); p[0] += vx + (px + wind) * h * h; p[1] += vy - pull * h * h; p[2] += vz + (pz + wind * .6) * h * h; }
            for (int r = 0; r < ROUNDS; r++) {
                at[0][0] = ax; at[0][1] = ay; at[0][2] = az;
                for (int i = 0; i < NODES - 1; i++) { double[] a = at[i], b = at[i + 1]; double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.max(1e-7, Math.sqrt(dx * dx + dy * dy + dz * dz)), to = length(i), share = i == 0 ? 1 : i >= NODES - 3 ? .28 : .5 /* the crescent is the heavy end: the links give way to it */, e = (l - to) / l; if (i > 0) { a[0] += dx * e * (1 - share); a[1] += dy * e * (1 - share); a[2] += dz * e * (1 - share); } b[0] -= dx * e * share; b[1] -= dy * e * share; b[2] -= dz * e * share; }
                if (r % 3 == 2 || r == ROUNDS - 1) for (int i = 1; i < NODES; i++) outside(at[i], bx, by, bz);
            }
            // Last of all it is as long as it is: from the grip on, each place at its distance from the one before; what would be under the ground lies down along it.
            for (int i = 1; i < NODES; i++) {
                double[] a = at[i - 1], p = at[i]; double dx = p[0] - a[0], dy = p[1] - a[1], dz = p[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz), to = length(i - 1); if (l < 1e-7) { dx = dz = 0; dy = -1; l = 1; } p[0] = a[0] + dx * to / l; p[1] = a[1] + dy * to / l; p[2] = a[2] + dz * to / l;
                double low = ground.under(p[0], p[1], p[2]) + (i == NODES - 1 ? .045 : .025); if (!(p[1] < low)) continue; double up = Math.max(-to, Math.min(to, low - a[1])), flat = Math.sqrt(Math.max(0, to * to - up * up)), d = Math.sqrt(dx * dx + dz * dz); if (d < 1e-5) { dx = a[0] - bx; dz = a[2] - bz; d = Math.sqrt(dx * dx + dz * dz); if (d < 1e-4) { dx = 1; dz = 0; d = 1; } }
                p[0] = a[0] + dx / d * flat; p[1] = a[1] + up; p[2] = a[2] + dz / d * flat; double[] q = was[i]; q[0] += (p[0] - q[0]) * .35; q[1] = p[1]; q[2] += (p[2] - q[2]) * .35; // and rubs on it
            }
        }
        hand[0] = x; hand[1] = y; hand[2] = z;
    }
    private static void outside(double[] p, double bx, double by, double bz) { if (p[1] < by - .1 || p[1] > by + HIP) return; double dx = p[0] - bx, dz = p[2] - bz, d = Math.sqrt(dx * dx + dz * dz); if (d >= BODY || d < 1e-6) return; p[0] = bx + dx / d * BODY; p[2] = bz + dz / d * BODY; }
}
