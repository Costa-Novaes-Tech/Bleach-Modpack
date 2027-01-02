package com.bleachmod.common.visual;

/**
 * Where the chain with the crescent is on each tick of Crescent Chain, the second art of the Shikai of Hyorinmaru: the one that hangs from his grip, and no other. His free hand takes it, swings it once over his head and lets it go (ep. 104, 90.7 to 92.0 s); it goes around who it meets twice, its points outward (92.6 to 93.4 s); it is straight on the ticks on which the rule pulls, and hangs between them (ep. 104, 95.8 s; ep. 132, 7.3 s); it comes loose in an open loop and comes home (ep. 48, 283.2 s).
 * Pure sums, in blocks and ticks, so that the test runs the same ones as the picture. The rule is in the technique: nothing here decides whom it takes, or when.
 */
public final class CrescentPath {
    /** Ticks of the rule: it takes somebody; the first pull, the last one and how far apart they are; all is over. */
    public static final int CATCH = 8, FIRST = 12, LAST = 40, EVERY = 4, OVER = 60;
    /** Ticks of the picture: it leaves the hand, it is all around, it lets go, and it is back in the hand after so many more. */
    public static final double THROWN = 5, ROUND = 12.5, LOOSE = 45, HOME = 11, REST = 4;
    /** How far it goes, and how many times around. */
    public static final double REACH = 12, TURNS = 1.75;
    /** Places of the line. */
    public static final int NODES = 72;
    /** What is left of the picture after it let go: ice that falls and the ground that thaws. */ public static final double LASTS = 74;

    /** Of this moment: the foot of the grip, his feet, the fist of his free hand, and how much the chain goes through that fist, 0 to 1; where he threw it, of length 1; the chain at rest, from the grip to the ring of the crescent. */
    public final double[] ring = new double[3], feet = new double[3], fist = new double[3]; public double held = 1; public double fx, fz = 1; /** 1 when the free hand is the left one, or -1. */ public double side = 1; public final double[][] rest = new double[CrescentChain.NODES][3];
    /** Whom it goes for, or nobody: feet, size, and how his body is turned, in radians. Without anybody {@link #to} is where it stops. */
    public boolean body; public final double[] at = new double[3], to = new double[3]; public double tall = 1.8, wide = .6, turned;
    /** The tick of the last pull, or not a number; and the tick on which it let go, for whatever reason. */ public double pulled = Double.NaN, loose = LOOSE;
    /** What comes out: the line from the grip to the ring of the crescent, the way the crescent points, the way its flat side looks, how big it is against the one at rest, how far the chain is from being the one at rest, and how much of the line is around the body. */
    public final double[][] line = new double[NODES][3]; public final double[] way = new double[3], flat = new double[3]; public double big, out, wound; /** How much the chain hangs between the hand and the body, in blocks. */ public double sag;
    /** Height of the ground under a place, or not a number. */ public CrescentChain.Ground ground = (x, y, z) -> Double.NaN;

    /** The same throw as another one, to ask where it was a moment ago. */
    public void as(CrescentPath p) { side = p.side; held = p.held; fx = p.fx; fz = p.fz; body = p.body; tall = p.tall; wide = p.wide; turned = p.turned; loose = p.loose; pulled = p.pulled; ground = p.ground; double[][] from = {p.ring, p.feet, p.fist, p.at, p.to}, into = {ring, feet, fist, at, to}; for (int i = 0; i < 5; i++) System.arraycopy(from[i], 0, into[i], 0, 3); for (int i = 0; i < rest.length; i++) System.arraycopy(p.rest[i], 0, rest[i], 0, 3); }

    static double clamp(double t) { return Math.max(0, Math.min(1, t)); }
    static double smooth(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    static double out(double t) { t = 1 - clamp(t); return 1 - t * t * t; }
    private static double mix(double a, double b, double t) { return a + (b - a) * t; }

    /** Ticks after which it is at rest again. */
    public static double over(double loose) { return loose + HOME + REST; }
    /** The same age on the sheet of his body: when it lets go before its time, he takes it back at once. */
    public static double pose(double t, double loose) { return t < loose ? Math.min(t, LOOSE) : LOOSE + (t - loose); }
    /** How much it hangs: 0 on a pull, and again just before the next one; much when nobody pulled when he should have. {@code since}: ticks since the last pull. */
    public static double slack(double t, double pulled) {
        if (Double.isNaN(pulled)) return t < FIRST + .5 ? smooth((t - 9.5) / 1.4) * (1 - smooth((t - 11.1) / .9)) * .8 : smooth((t - FIRST - .5) / 3) * 2.2;
        double x = t - pulled; if (pulled >= LAST) return .12 * smooth((x - .6) / 1.5) * (1 - smooth((x - 2.2) / 1.2)); return x < EVERY + .6 ? smooth((x - .7) / 1.3) * (1 - smooth((x - 3.1) / .9)) : smooth((x - EVERY - .6) / 3) * 2.2;
    }
    /** 1 on the tick of a pull, and it dies in three. */
    public static double tug(double t, double pulled) { double x = t - pulled; return x < 0 || !(x < 4) ? 0 : x < .6 ? smooth(x / .6) : 1 - smooth((x - .6) / 2.8); }
    /** The way of the crescent around his hand, in radians from straight ahead, upward: it hangs, goes back, over his head, and ahead. */
    public static double swing(double t) { double k = clamp((t - 1.3) / (THROWN - 1.3)); return Math.toRadians(-90 - 262 * k * k * (1.6 - .6 * k)); }

    private final double[] moon = new double[3], a = new double[3], b = new double[3], c = new double[3]; private static final double[] UP = {0, 1, 0};
    /** A place of the turns around that body, {@code w} turns after it touched: a round box a little wider than he is, that goes down a little with each turn. */
    private void turn(double w, double from, double[] p) {
        double an = from + side * w * 2 * Math.PI, rx = wide * .5 + (wide < .75 ? .25 : .10), rz = wide * .5 + (wide < .75 ? .02 : .10), c0 = Math.cos(an - turned), s0 = Math.sin(an - turned), r = 1 / Math.pow(Math.pow(Math.abs(c0) / rx, 3) + Math.pow(Math.abs(s0) / rz, 3), 1 / 3.0);
        p[0] = at[0] + Math.cos(an) * r; p[1] = at[1] + tall * (.70 - .085 * w) + .03 * Math.sin(an * 2); p[2] = at[2] + Math.sin(an) * r;
    }
    /** Where the line from the hand touches him: the angle around his middle. */
    private double touch() { double dx = hand[0] - at[0], dz = hand[2] - at[2], d = Math.max(.05, Math.hypot(dx, dz)), r = wide * .5 + .16; return Math.atan2(dz, dx) + side * Math.acos(Math.min(1, r / Math.max(d, r))); }
    private final double[] hand = new double[3];

    /** All of it at this tick. */
    public void step(double t) {
        double back = t - loose, home = clamp(back / HOME), w = smooth((t - .2) / 1.7) * (1 - smooth((back - HOME) / REST)); out = w;
        for (int k = 0; k < 3; k++) hand[k] = mix(ring[k], fist[k], held);
        // ---- where the crescent is ----
        double grown = smooth((t - 1.6) / 3.2) * (1 - smooth((back - HOME + 3) / 4)); big = 1 + .75 * grown; double rope = .46 + .36 * smooth((t - 1.4) / 2.6), an = swing(Math.min(t, THROWN)), lean = .34 * smooth((t - 1.2) / 2);
        throwing(an, rope, lean, moon); double turns = 0, from = 0, wave = 0, low = 0; wound = 0; sag = 0;
        if (t < THROWN) { way(an, lean); low = .05; }
        else {
            double go = clamp((t - THROWN) / (CATCH - THROWN)); go = 1 - Math.pow(1 - go, 1.5); aim(a); double d = dist(hand, a);
            if (back < 0 || !body && t < CATCH + 2) {
                if (body && t >= CATCH) { from = touch(); turns = TURNS * out((t - CATCH) / (ROUND - CATCH)); wound = turns; turn(turns, from, moon); sag = slack(t, pulled) * Math.min(.42, .05 * d + .06); hang(t, turns, from); }
                else { for (int k = 0; k < 3; k++) moon[k] = mix(moon[k], a[k], go); moon[1] += .30 * Math.sin(Math.PI * go) * Math.min(1, d / 6); wave = .40 * Math.pow(1 - go, 1.1) * Math.min(1, d / 4) + .03; fly(go, t); if (!body && t >= CATCH) { double f = t - CATCH; moon[1] -= .10 * f * f; sag = .12 * f; } }
            } else { // it comes loose, runs over the ground in loops, and jumps into the hand
                double un = body ? clamp(back / 2.6) : 1; if (un < 1) { from = touch(); turns = TURNS * (1 - smooth(un)); wound = turns; turn(turns, from, moon); } double q = body ? clamp((back - 1.4) / (HOME - 1.4)) : clamp(back / HOME); q = q * q * (2.2 - 1.2 * q);
                if (body) { turn(0, touch(), b); } else System.arraycopy(a, 0, b, 0, 3); c[0] = hand[0] + fx * .06; c[1] = hand[1] - .42; c[2] = hand[2] + fz * .06; double mx = mix(b[0], c[0], .5) - fz * .5 * side, mz = mix(b[2], c[2], .5) + fx * .5 * side, my = Math.min(b[1], c[1]) - .55, i = 1 - q;
                double x = i * i * b[0] + 2 * i * q * mx + q * q * c[0], y = i * i * b[1] + 2 * i * q * my + q * q * c[1], z = i * i * b[2] + 2 * i * q * mz + q * q * c[2], in = body ? smooth((back - 1.2) / 1.6) : 1; moon[0] = mix(moon[0], x, in); moon[1] = mix(moon[1], y, in); moon[2] = mix(moon[2], z, in);
                wave = .34 * Math.sin(Math.PI * clamp(q * .96 + .04)) * Math.min(1, d / 4); sag = .55 * Math.sin(Math.PI * clamp(q + .08)) * Math.min(1, d / 5); home(q, t);
            }
            double g = ground.under(moon[0], moon[1] + .3, moon[2]); if (moon[1] < g + .06) moon[1] = g + .06;
        }
        draw(t, turns, from, wave, low, w);
    }
    private void throwing(double an, double rope, double lean, double[] p) { double f = Math.cos(an) * rope, u = Math.sin(an) * rope; p[0] = hand[0] + fx * f + fz * side * lean * rope * .6; p[1] = hand[1] + u; p[2] = hand[2] + fz * f - fx * side * lean * rope * .6; }
    private void aim(double[] p) { if (body) { double dx = hand[0] - at[0], dz = hand[2] - at[2], d = Math.max(.05, Math.hypot(dx, dz)), r = wide * .5 + .1; p[0] = at[0] + dx / d * r; p[1] = at[1] + tall * .70; p[2] = at[2] + dz / d * r; } else System.arraycopy(to, 0, p, 0, 3); }
    private static double dist(double[] p, double[] q) { double x = p[0] - q[0], y = p[1] - q[1], z = p[2] - q[2]; return Math.sqrt(x * x + y * y + z * z); }
    // The crescent points away from its chain; its flat side looks to where the curve is best seen.
    private void way(double an, double lean) { set(way, fx * Math.cos(an) + fz * side * lean * .5, Math.sin(an), fz * Math.cos(an) - fx * side * lean * .5); set(flat, fz * side, .25, -fx * side); square(); }
    /** It flies lying down, a little tilted, and turns as it goes (92.0 to 92.8 s). */
    private void fly(double go, double t) { double q = .9 * Math.sin((t - THROWN) * 1.5) * (1 - go); set(way, moon[0] - hand[0], moon[1] - hand[1], moon[2] - hand[2]); double x = way[0], z = way[2]; way[0] = x * Math.cos(q) - z * Math.sin(q); way[2] = x * Math.sin(q) + z * Math.cos(q); set(flat, fz * side * .45, .9, -fx * side * .45); square(); }
    /** Around him it points outward; once it is caught in its own chain it hangs over him. */
    private void hang(double t, double turns, double from) {
        double an = from + side * turns * 2 * Math.PI, ox = Math.cos(an), oz = Math.sin(an), k = smooth((t - ROUND + 1) / 1.8); set(way, (ox * .8 - oz * side * .6) * (1 - k) + ox * .22 * k, -.94 * k, (oz * .8 + ox * side * .6) * (1 - k) + oz * .22 * k); set(flat, ox * k, 1 - k + .2 * k, oz * k); square();
        double off = .05 + .03 * k; moon[0] += ox * off; moon[2] += oz * off;
    }
    private void home(double q, double t) { double x = hand[0] - moon[0], z = hand[2] - moon[2], l = Math.max(.05, Math.hypot(x, z)), down = smooth((q - .72) / .28), s = .5 * Math.sin(t * 1.1) * (1 - q); set(way, -x / l * (1 - down) - z / l * s, -.18 - .82 * down, -z / l * (1 - down) + x / l * s); set(flat, fx * down + .2, 1 - down + .05, fz * down); square(); }
    private static void set(double[] v, double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); if (l < 1e-6) { x = 0; y = -1; z = 0; l = 1; } v[0] = x / l; v[1] = y / l; v[2] = z / l; }
    private void square() { double d = way[0] * flat[0] + way[1] * flat[1] + way[2] * flat[2], x = flat[0] - way[0] * d, y = flat[1] - way[1] * d, z = flat[2] - way[2] * d; if (x * x + y * y + z * z < 1e-4) { x = way[1]; y = way[2]; z = way[0]; d = way[0] * x + way[1] * y + way[2] * z; x -= way[0] * d; y -= way[1] * d; z -= way[2] * d; } set(flat, x, y, z); }

    private void draw(double t, double turns, double from, double wave, double low, double w) {
        // How long each part is, so that the places are shared out evenly along it.
        double[] e = b; if (turns > 0) turn(0, from, e); else System.arraycopy(moon, 0, e, 0, 3); double first = dist(ring, hand) * 1.1 * held + .001, straight = dist(hand, e) + sag * .5 + wave * .6 + .001, around = turns * 2 * Math.PI * (wide * .5 + .14), all = first + straight + around; double dx = e[0] - hand[0], dz = e[2] - hand[2], l = Math.max(.05, Math.hypot(dx, dz)), nx = -dz / l, nz = dx / l;
        for (int i = 0; i < NODES; i++) {
            double s = all * i / (NODES - 1); double[] p = line[i];
            if (s < first) { double k = s / first, h = Math.sin(Math.PI * k) * .16 * held; p[0] = mix(ring[0], hand[0], k); p[1] = mix(ring[1], hand[1], k) - h; p[2] = mix(ring[2], hand[2], k); }
            else if (s < first + straight) { double k = (s - first) / straight, q = Math.sin(Math.PI * k), side = wave * q * Math.sin(k * 13 - t * 1.7), up = wave * .55 * q * Math.cos(k * 11 - t * 1.5) - (sag + low) * 4 * k * (1 - k); p[0] = mix(hand[0], e[0], k) + nx * side; p[1] = mix(hand[1], e[1], k) + up; p[2] = mix(hand[2], e[2], k) + nz * side; }
            else turn(turns * clamp((s - first - straight) / Math.max(1e-6, around)), from, p);
            if (i == NODES - 1) System.arraycopy(moon, 0, p, 0, 3); if (s >= first) { double g = ground.under(p[0], p[1] + .3, p[2]); if (p[1] < g + .035) p[1] = g + .035; }
            // At both ends of the art it is the chain that hangs from the grip.
            if (w < 1) { double r = (double) i / (NODES - 1) * (CrescentChain.NODES - 2); int j = Math.min(CrescentChain.NODES - 3, (int) r); double f = r - j; for (int k = 0; k < 3; k++) p[k] = mix(mix(rest[j][k], rest[j + 1][k], f), p[k], w); }
        }
        if (w < 1) { int n = CrescentChain.NODES; double[] p = rest[n - 2], q = rest[n - 1]; double d = Math.max(1e-6, dist(p, q)); set(way, mix((q[0] - p[0]) / d, way[0], w), mix((q[1] - p[1]) / d, way[1], w), mix((q[2] - p[2]) / d, way[2], w)); square(); }
    }
    /** A place on the turns as they are now, {@code u} from 0 to 1 along them, and the way out from his middle there. */
    public void around(double u, double[] p, double[] way) { double from = touch(); turn(TURNS * u, from, p); double an = from + side * TURNS * u * 2 * Math.PI; way[0] = Math.cos(an); way[1] = 0; way[2] = Math.sin(an); }
    /** Blocks along the line. */
    public double length() { double l = 0; for (int i = 1; i < NODES; i++) l += dist(line[i - 1], line[i]); return l; }
}
