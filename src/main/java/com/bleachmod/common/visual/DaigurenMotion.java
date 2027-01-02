package com.bleachmod.common.visual;

import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * How what hangs from him in the Bankai of Hyorinmaru moves: the wings open, close and trail behind what the body does, and the tail is a chain that follows its root, never stretches and stays behind the wings. Pure sums, so that the test runs the same ones as the picture.
 * Who fills it each frame: where he stands, the axes and the roots, and what he is doing ({@link Drive}).
 */
public class DaigurenMotion {
    /** A weight on a spring: it comes late and goes a little too far. */
    public static final class Spring { public double at, v; public void go(double to, double stiff, double loss, double dt) { for (double left = dt; left > 1e-6; left -= .25) { double h = Math.min(.25, left); v += ((to - at) * stiff - v * loss) * h; at += v * h; } } }
    /** What he is doing at this moment. */
    public static final class Drive { /** He runs; he is on the ground; he is in the air and neither swims nor flies. */ public boolean runs, ground = true, falls; /** No sway: reduced motion. */ public boolean calm; /** Blocks per tick: over the ground, ahead, and up. */ public double speed, forward, rise; /** Ticks of his release, or less than 0. */ public double scene = -1; /** The technique his body is making, or null, and its ticks. */ public String act; public double acting; /** How much less open the wings are seen. */ public double closed; }

    /** 1, or -1 for who holds the sword in the left hand. */ public int hand = 1;
    public final Spring open = new Spring(), sweep = new Spring(), lift = new Spring();
    /** The axes what hangs from the torso follows: right, ahead, up. */ public final double[] hung = {1, 0, 0, 0, 0, 1, 0, 1, 0}; /** The two shoulder blades and the small of his back. */ public final double[][] root = new double[2][3]; public final double[] hip = new double[3];
    /** His feet, then his right and his front on the ground. */ public final double[] stand = new double[7];
    public final double[][] node = new double[DaigurenShape.NODES][3]; /** Blocks between two of them: the blow pulls it in, and it grows back. */ double link = DaigurenShape.SEGMENT;
    /** When the blade called the tail, and where he looked; when his last blow began, and how long until it lands. */ public double tail = Double.NaN, tailYaw, swung = -1e9, upswing = 6;
    public final DaigurenShape.Wing right = new DaigurenShape.Wing(), left = new DaigurenShape.Wing(); private final double[] was = new double[3], place = new double[3]; private double facing;

    /** Ticks since the blade called the tail, or -1. */
    public double strike(double now) { double t = now - tail; return t >= 0 && t < DaigurenTail.LIFE + 2 ? t : -1; }
    public DaigurenShape.Wing wing(int side) { return side > 0 ? right : left; }

    /** {@code first}: there is no moment before this one to come from. */
    public void step(Drive d, double now, double dt, boolean first) { wings(d, now, dt, first); right.set(this, 1, d.closed); left.set(this, -1, d.closed); chain(d, now, dt, first); }

    private void wings(Drive d, double now, double dt, boolean first) {
        double pace = clamp(d.speed / .28), want = 0, back = .10, high = 0, stiff = .17, loss = .46; if (d.runs && pace > .5) { want = -.92; back = .04; high = -.05; } else { want -= .30 * pace; back += .08 * pace; }
        if (d.falls && Math.abs(d.rise) > .08) { double fall = clamp(-d.rise / .6); want = Math.max(want, .25 + .75 * fall); high = d.rise > 0 ? -.30 : .42 * fall; }
        double since = now - swung; if (since >= 0 && since < 16) { if (since < upswing) { want -= .22 * smooth(since / 3); back += .10; } else { double k = Math.exp(-(since - upswing) / 3.5); want += .55 * k; back -= .20 * k; high += .12 * k; stiff = .34; loss = .62; } }
        double t = strike(now); if (t >= 0) { if (t < 1) { want = -.10; back = .18; stiff = .36; loss = .66; } else if (t < 19.5) { want = 2; back = 0; high = .05; stiff = .46; loss = .80; } else { stiff = .15; loss = .50; } } // they gather, go up and let the tail run under them, and come down after it
        if (d.act != null) { double a = d.acting; stiff = .34; loss = .62; switch (d.act) { case "ryusenka" -> { want = a < 6 ? .35 : -.92; back = a < 6 ? .14 : .02; high = a < 6 ? .15 : -.10; } case "hydra_assault" -> { want = 1; high = .18; } case "ice_eruption" -> { want = .6; back = a < 8 ? .45 : .05; high = a < 8 ? .25 : -.12; } case "glacial_zone" -> { want = .9; high = .30; } default -> { } } }
        if (d.scene >= 0) { double k = 1 - smooth((d.scene - 344) / 34); want = Math.max(want, 1.06 * k); high += .10 * k; stiff = .30; loss = .58; }
        if (first) { open.at = want; sweep.at = back; lift.at = high; open.v = sweep.v = lift.v = 0; } else { open.go(want, stiff, loss, dt); sweep.go(back, stiff, loss, dt); lift.go(high, stiff, loss, dt); }
    }
    private static final int N = DaigurenShape.NODES; private final double[][] want = new double[N][3], hang = new double[N][3]; /** How far it is uncurled: 0 in its ring, 1 straight. */ private double loose;
    private void chain(Drive d, double now, double dt, boolean first) {
        double tx = hung[3], tz = hung[5], tl = Math.max(1e-6, Math.sqrt(tx * tx + tz * tz)); tx /= tl; tz /= tl; double rx = -tz * hand, rz = tx * hand, floor = stand[1] + .10, calm = d.calm ? 0 : 1, strikes = strike(now), freed = Math.max(clamp((d.forward - .05) / .22), strikes < 0 ? 0 : 1 - smooth((strikes - 17) / 2)), k = loose = first ? freed : loose + (freed - loose) * (1 - Math.exp(-dt / (strikes >= 0 && strikes < 17 ? 1.2 : 4))), folds = Math.sin(Math.max(0, sweep.at - .10)), yaw = Math.atan2(-tx, tz), turned = first ? 0 : Math.IEEEremainder(yaw - facing, 2 * Math.PI) * .80, px = stand[0] - was[0], py = stand[1] - was[1], pz = stand[2] - was[2]; facing = yaw; System.arraycopy(stand, 0, was, 0, 3);
        DaigurenShape.hang(k, hang); for (int i = 0; i < N; i++) { // where it would like to be: what stands behind the wing goes back with it
            double u = i / (N - 1.0), sway = calm * u * ((1 - k) * .13 * Math.sin(now * .085 - u * 2.6) + k * .30 * Math.sin(now * .42 - u * 4)), rise = calm * u * .09 * Math.sin(now * .062 - u * 3); double[] a = hang[i];
            double x = a[0] + sway, y = a[1] - a[0] * folds * (1 - k) - Math.abs(sway) * .5 * (1 - k), z = a[2] + rise; want[i][0] = hip[0] + rx * x + tx * y; want[i][1] = hip[1] + z; want[i][2] = hip[2] + rz * x + tz * y; }
        if (first) for (int i = 0; i < N; i++) System.arraycopy(want[i], 0, node[i], 0, 3);
        else { // it is carried by him, more when he turns or goes back than when he leaves it behind
            double c = Math.cos(turned), s = Math.sin(turned), ahead = Math.max(0, px * tx + pz * tz), cx = (px - tx * ahead) * .85 + tx * ahead * .25, cz = (pz - tz * ahead) * .85 + tz * ahead * .25; for (int i = 1; i < N; i++) { double x = node[i][0] + px - stand[0], z = node[i][2] + pz - stand[2]; node[i][0] = stand[0] - px + cx + x * c - z * s; node[i][2] = stand[2] - pz + cz + x * s + z * c; node[i][1] += py * .5; } }
        double t = strikes, w = t < 0 ? 0 : smooth(t / 4) * (1 - smooth((t - 17.5) / 5)); System.arraycopy(hip, 0, node[0], 0, 3); link = first ? DaigurenShape.SEGMENT : link + (DaigurenShape.SEGMENT - link) * (1 - Math.exp(-dt / 9));
        for (int i = 1; i < N; i++) { double u = i / (N - 1.0), a = 1 - Math.exp(-dt * (1.2 - .72 * Math.sqrt(u))); for (int q = 0; q < 3; q++) node[i][q] += (want[i][q] - node[i][q]) * a; tie(i); if (d.ground && node[i][1] < floor) node[i][1] = floor; }
        for (int i = 1; i < N - 1 && dt > 0; i++) for (int q = 0; q < 3; q++) node[i][q] += ((node[i - 1][q] + node[i + 1][q]) / 2 - node[i][q]) * Math.min(.5, .30 * dt); // it bends, it does not fold
        if (w > 0) { double f0 = -Math.sin(tailYaw), f1 = Math.cos(tailYaw), r0 = -f1 * hand, r1 = f0 * hand; // the circle of the blow
            for (int i = 1; i < N; i++) { double u = i / (N - 1.0), g = w * smooth(u * 5 + .1); DaigurenShape.circle(t, u, place); var n = node[i]; n[0] += (stand[0] + r0 * place[0] + f0 * place[1] - n[0]) * g; n[1] += (stand[1] + place[2] - n[1]) * g; n[2] += (stand[2] + r1 * place[0] + f1 * place[1] - n[2]) * g; }
            if (t < 20) { double whole = 0; for (int i = 1; i < N; i++) { double x = node[i][0] - node[i - 1][0], y = node[i][1] - node[i - 1][1], z = node[i][2] - node[i - 1][2]; whole += Math.sqrt(x * x + y * y + z * z); } link = Math.min(DaigurenShape.SEGMENT * 1.1, whole / (N - 1)); } }
        for (int turn = 0; turn < 3; turn++) { for (int i = 2; i < N; i++) ease(i); if (!behind(d.calm ? Double.NaN : now, DaigurenShape.heavy(t), w > 0 ? t : -1)) break; } // going out of a wing may fold it again
    }
    private void tie(int i) { var n = node[i]; var o = node[i - 1]; double x = n[0] - o[0], y = n[1] - o[1], z = n[2] - o[2], s = link / Math.max(1e-5, Math.sqrt(x * x + y * y + z * z)); n[0] = o[0] + x * s; n[1] = o[1] + y * s; n[2] = o[2] + z * s; }

    /** The most it turns from one link to the next: a tail of ice bends, it does not fold. */ private static final double MOST = Math.cos(Math.toRadians(48)), LEAST = Math.sin(Math.toRadians(48));
    private void ease(int i) {
        var a = node[i - 2]; var b = node[i - 1]; var c = node[i]; double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2], l = Math.max(1e-6, Math.sqrt(x * x + y * y + z * z)), u = c[0] - b[0], v = c[1] - b[1], w = c[2] - b[2], m = Math.max(1e-6, Math.sqrt(u * u + v * v + w * w)); x /= l; y /= l; z /= l; double dot = (x * u + y * v + z * w) / m; if (dot >= MOST) return;
        u = u / m - x * dot; v = v / m - y * dot; w = w / m - z * dot; l = Math.sqrt(u * u + v * v + w * w); if (l < 1e-4) { u = z; v = 0; w = -x; l = Math.max(1e-4, Math.sqrt(u * u + w * w)); } double s = LEAST / l * m; c[0] = b[0] + x * MOST * m + u * s; c[1] = b[1] + y * MOST * m + v * s; c[2] = b[2] + z * MOST * m + w * s;
    }

    /** What the leaves and the crest add to how thick the tail is, and some air. */ private static final double ROOM = .24; /** How far the spear goes on after the last place. */ private static final double SPEAR = .72;
    private final double[] push = new double[N * 3], end = new double[3]; private final DaigurenShape.Feather[] blades = new DaigurenShape.Feather[64]; { for (int i = 0; i < blades.length; i++) blades[i] = new DaigurenShape.Feather(); }
    /** The last word: whatever the sums above wanted, no part of the tail stays in a wing. It leaves by its back, where it lives. {@code strike}: tick of the blow, or -1; what of it has come out from behind them then runs under them. True when something had to move. */
    private boolean behind(double now, double heavy, double strike) {
        int n = 0, half = 0; for (int side = 1; side > -2; side -= 2) { for (int r = 0; r < DaigurenShape.ROWS.length; r++) for (int j = 0, many = DaigurenShape.Wing.many(r, false); j < many && n < blades.length; j++) if (wing(side).feather(this, r, j, false, 1e3, now, blades[n])) n++; if (side > 0) half = n; }
        for (int turn = 0; turn < 5; turn++) { boolean any = false; java.util.Arrays.fill(push, 0); var z = node[N - 1]; var o = node[N - 2]; double l = Math.max(1e-5, Math.sqrt((z[0] - o[0]) * (z[0] - o[0]) + (z[1] - o[1]) * (z[1] - o[1]) + (z[2] - o[2]) * (z[2] - o[2]))); for (int q = 0; q < 3; q++) end[q] = z[q] + (z[q] - o[q]) * SPEAR / l;
            for (int k = 0; k < n; k++) { var wing = k < half ? right : left; for (int e = 1; e <= N; e++) { int i = Math.min(e, N - 1); var at = e < N ? node[i] : end; double r = DaigurenShape.radius(i / (N - 1.0), heavy) * (e < N ? 1 : 1.6) + ROOM, a = strike < 0 ? 999 : DaigurenTail.angle(strike, i / (N - 1.0));
                if (a > -165 && a < 118) { double in = Math.min(wing.deep(blades[k], at[0], at[1], at[2], r - .06), node[i][1] - stand[1] - .25); if (in > -push[i * 3 + 1]) { push[i * 3 + 1] = -in; any = true; } continue; } // it runs under them: what touches one goes lower
                double in = wing.into(blades[k], at[0], at[1], at[2], r); if (in <= 0 || in > 2.4) continue; double had = -(push[i * 3] * wing.ahead[0] + push[i * 3 + 1] * wing.ahead[1] + push[i * 3 + 2] * wing.ahead[2]); if (in > had) { any = true; for (int q = 0; q < 3; q++) push[i * 3 + q] -= wing.ahead[q] * (in - Math.max(0, had)); } } }
            if (!any) return turn > 0; for (int i = 2; i < N; i++) lend(i - 1, i); for (int i = N - 2; i > 0; i--) lend(i + 1, i); for (int i = 1; i < N; i++) for (int q = 0; q < 3; q++) node[i][q] += push[i * 3 + q]; }
        return true;
    }
    /** Who is beside one that is pushed goes most of the way with it: the tail bends there, it does not break. */
    private void lend(int from, int to) { double a = 0, b = 0; for (int q = 0; q < 3; q++) { a += push[from * 3 + q] * push[from * 3 + q]; b += push[to * 3 + q] * push[to * 3 + q]; } if (a * .62 > b) for (int q = 0; q < 3; q++) push[to * 3 + q] = push[from * 3 + q] * .79; }
}
