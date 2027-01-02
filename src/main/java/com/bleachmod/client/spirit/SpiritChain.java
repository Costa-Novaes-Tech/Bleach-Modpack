package com.bleachmod.client.spirit;

import org.joml.*;
import java.lang.Math;

/**
 * Something that hangs and arrives late: hair, sash, sleeve, thread. A few points held at fixed distances, with weight and air,
 * pushed out of whatever {@link Obstacle} says is solid. Points are model pixels; speeds are those of the world.
 */
final class SpiritChain {
    /** Moves a point out of the solid parts of the body. {@code half}: half the thickness of the chain there. */
    interface Obstacle { void push(SpiritChain chain, Vector3f point, float half); }
    /** Which side of the body it has to stay on. */
    enum Side { FRONT, BACK, ANY }

    final int count; final float[] length; final Vector3f[] at, speed; final Side side; float half;
    /** Pull towards {@link #lead} on the first piece: hair keeps for a moment the direction it was combed in. */
    float root, weight = .95F, air = .90F, breeze = 1, top = 14; /** Keeps it on one half of the body: -1 the right one, 1 the left one. */ float lane; /** Half its breadth, for what is broad, like the end of a sleeve. */ float wide; final Vector3f lead = new Vector3f(0, 1, 0);
    /** Where the end is held, or null while it is free. */
    Vector3f end;
    private final Vector3f anchor = new Vector3f(), sample = new Vector3f(), moved = new Vector3f(); private final Vector3f[] before; boolean settled;

    SpiritChain(Side side, float half, float... length) {
        this.side = side; this.half = wide = half; this.length = length; count = length.length; at = fresh(); speed = fresh(); before = fresh();
    }
    private Vector3f[] fresh() { var a = new Vector3f[length.length + 1]; for (int i = 0; i < a.length; i++) a[i] = new Vector3f(); return a; }

    /** Hangs still from its anchor. */
    void drop(Vector3f from) { float y = 0; anchor.set(from); for (int i = 0; i <= count; i++) { at[i].set(from).add(0, y, 0); speed[i].zero(); if (i < count) y += length[i]; } settled = true; }
    /** The body moved: what hangs stays where it was in the world. */
    void carry(Quaternionf turn, Vector3f shift) { for (int i = 0; i <= count; i++) { turn.transform(at[i]).add(shift); turn.transform(speed[i]); } turn.transform(anchor).add(shift); }

    void step(float dt, int steps, Vector3f to, Vector3f wind, Obstacle solid) {
        float h = dt / steps, keep = (float) Math.pow(air, h); var from = moved.set(anchor);
        for (int s = 1; s <= steps; s++) {
            at[0].set(from).lerp(to, (float) s / steps);
            for (int i = 1; i <= count; i++) {
                before[i].set(at[i]); var v = speed[i].mul(keep); v.y += weight * h; v.fma(h * breeze * i / count, wind);
                at[i].fma(h, v);
            }
            if (root > 0) { sample.set(lead).mul(length[0]).add(at[0]); at[1].lerp(sample, 1 - (float) Math.pow(1 - root, h)); }
            for (int turn = 0; turn < 3; turn++) {
                if (end != null) at[count].set(end);
                for (int i = 0; i < count; i++) hold(i);
                for (int i = 0; i < count; i++) for (float k : SAMPLES) {
                    sample.set(at[i]).lerp(at[i + 1], k); float x = sample.x, y = sample.y, z = sample.z; solid.push(this, sample, half); x = sample.x - x; y = sample.y - y; z = sample.z - z;
                    if (x == 0 && y == 0 && z == 0) continue; float w = k * k + (i == 0 ? 0 : (1 - k) * (1 - k)); at[i + 1].add(x * k / w, y * k / w, z * k / w); if (i > 0) at[i].add(x * (1 - k) / w, y * (1 - k) / w, z * (1 - k) / w);
                }
            }
            for (int i = 0; i < count; i++) stretch(i);
            for (int i = 1; i <= count; i++) { speed[i].set(at[i]).sub(before[i]).div(h); float fast = speed[i].length(); if (fast > top) speed[i].mul(top / fast); }
        }
        anchor.set(to);
    }
    private static final float[] SAMPLES = {.4F, .7F, 1F};
    private void hold(int i) {
        var d = sample.set(at[i + 1]).sub(at[i]); float far = d.length(); if (far < 1e-4F) return; float off = (far - length[i]) / far; boolean first = i == 0, last = i + 1 == count && end != null; float share = first || last ? 1 : .5F;
        if (!last) at[i + 1].fma(-off * share, d); if (!first) at[i].fma(off * (last ? 1 : 1 - share), d);
    }
    /** The last word on the distances, from the root down, so that the pieces always touch. */
    private void stretch(int i) { if (end != null) return; var d = sample.set(at[i + 1]).sub(at[i]); float far = d.length(); if (far > 1e-4F) at[i + 1].set(at[i]).fma(length[i] / far, d); }
}
