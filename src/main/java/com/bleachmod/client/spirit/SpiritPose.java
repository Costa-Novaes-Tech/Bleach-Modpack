package com.bleachmod.client.spirit;

import net.minecraft.util.Mth;
import org.joml.*;
import java.lang.Math;

/**
 * What a body does at one moment, as plain numbers, so that any two moments can be mixed.
 * Hands and sword live in the space of the chest: pixels, y down, -z ahead, the right hand on -x. Angles are degrees.
 */
final class SpiritPose {
    static final int TORSO = 0, HIP = 3, HEAD = 5, HAND_R = 8, POLE_R = 11, HAND_L = 14, POLE_L = 17, SWORD = 20, GRIP_R = 24, GRIP_L = 25, LINE = 26, LEG_R = 27, LEG_L = 28, TWIST_R = 29, TWIST_L = 30, SIZE = 31;
    final float[] v = new float[SIZE];

    SpiritPose() { poles(-.35F, .35F, 1, .35F, .35F, 1); grip(1, .25F); v[SWORD + 3] = 1; }
    SpiritPose(SpiritPose from) { set(from); }
    SpiritPose set(SpiritPose o) { System.arraycopy(o.v, 0, v, 0, SIZE); return this; }

    /** Positive pitch bows, positive yaw takes the right shoulder back, positive roll leans to its left. */
    SpiritPose torso(float pitch, float yaw, float roll) { return put(TORSO, pitch, yaw, roll); }
    /** Down and back. */
    SpiritPose hip(float down, float back) { v[HIP] = down; v[HIP + 1] = back; return this; }
    SpiritPose head(float pitch, float yaw, float roll) { return put(HEAD, pitch, yaw, roll); }
    SpiritPose right(float x, float y, float z) { return put(HAND_R, x, y, z); }
    SpiritPose left(float x, float y, float z) { return put(HAND_L, x, y, z); }
    /** Where each elbow points. */
    SpiritPose poles(float rx, float ry, float rz, float lx, float ly, float lz) { put(POLE_R, rx, ry, rz); return put(POLE_L, lx, ly, lz); }
    SpiritPose legs(float right, float left) { v[LEG_R] = right; v[LEG_L] = left; return this; }
    SpiritPose grip(float right, float left) { v[GRIP_R] = right; v[GRIP_L] = left; return this; }
    SpiritPose twist(float right, float left) { v[TWIST_R] = right; v[TWIST_L] = left; return this; }
    /** 1 while the left hand holds the thread, 0 when there is none. */
    SpiritPose line(float held) { v[LINE] = held; return this; }
    /** Where the blade points and where its edge looks. */
    SpiritPose sword(float x, float y, float z, float ex, float ey, float ez) {
        var up = new Vector3f(-x, -y, -z).normalize(); var back = new Vector3f(-ex, -ey, -ez); back.sub(new Vector3f(up).mul(back.dot(up))).normalize();
        var q = basis(up, new Vector3f(up).cross(back), new Quaternionf()); return put(SWORD, q.x, q.y, q.z).last(q.w);
    }
    private SpiritPose last(float w) { v[SWORD + 3] = w; return this; }
    private SpiritPose put(int at, float a, float b, float c) { v[at] = a; v[at + 1] = b; v[at + 2] = c; return this; }

    /** Rotation that takes +y to {@code y}, with +x as near to {@code x} as it can be. */
    static Quaternionf basis(Vector3f y, Vector3f x, Quaternionf out) {
        float d = x.dot(y); x.sub(y.x * d, y.y * d, y.z * d); if (x.lengthSquared() < 1e-6F) x.set(Math.abs(y.x) < .9F ? 1 : 0, 0, Math.abs(y.x) < .9F ? 0 : 1).sub(new Vector3f(y).mul(Math.abs(y.x) < .9F ? y.x : y.z)); x.normalize();
        float zx = x.y * y.z - x.z * y.y, zy = x.z * y.x - x.x * y.z, zz = x.x * y.y - x.y * y.x;
        return out.setFromNormalized(new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, zx, zy, zz)).normalize();
    }

    static SpiritPose mix(SpiritPose a, SpiritPose b, float t, SpiritPose out) {
        float dot = 0; for (int i = SWORD; i < SWORD + 4; i++) dot += a.v[i] * b.v[i]; float sign = dot < 0 ? -1 : 1, len = 0;
        for (int i = 0; i < SIZE; i++) out.v[i] = Mth.lerp(t, a.v[i], i >= SWORD && i < SWORD + 4 ? sign * b.v[i] : b.v[i]);
        for (int i = SWORD; i < SWORD + 4; i++) len += out.v[i] * out.v[i]; len = Mth.sqrt(len); for (int i = SWORD; i < SWORD + 4; i++) out.v[i] /= len;
        return out;
    }

    /** How a pose is reached: SOFT stops on it, IN arrives at full speed, OUT leaves the last one at full speed and settles, EVEN keeps the speed. */
    enum Ease {
        SOFT, IN, OUT, EVEN;
        float of(float t) { return switch (this) { case SOFT -> t * t * (3 - 2 * t); case IN -> t * t; case OUT -> 1 - (1 - t) * (1 - t) * (1 - t); case EVEN -> t; }; }
    }
    record Key(float tick, Ease ease, SpiritPose pose) { }
    /** The moment {@code t} of a short choreography. Before the first key and after the last one it holds. */
    static void play(Key[] keys, float t, SpiritPose out) {
        int i = 0; while (i < keys.length && keys[i].tick <= t) i++;
        if (i == 0) { out.set(keys[0].pose); return; } if (i == keys.length) { out.set(keys[i - 1].pose); return; }
        mix(keys[i - 1].pose, keys[i].pose, keys[i].ease.of((t - keys[i - 1].tick) / (keys[i].tick - keys[i - 1].tick)), out);
    }
}
