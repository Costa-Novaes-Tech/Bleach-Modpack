package com.bleachmod.client.spirit;

import com.bleachmod.entity.ZanpakutoSpiritEntity.Stance;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.*;
import java.lang.Math;
import java.util.*;

/**
 * The body of one spirit through time: mixes the poses, bends the arms, walks, and lets hair and cloth arrive after it.
 * Knows nothing about the world or the game: the renderer (and the tests) tell it the time, the place and the pose.
 */
abstract class SpiritMotion implements SpiritChain.Obstacle {
    static final float UPPER = 4.2F, LOWER = 5.7F;
    /** What the renderer knows about this frame. {@code time} runs in ticks and {@code poseTime} counts from the start of the pose. */
    static final class Frame { double time, x, y, z; float yaw, poseTime, lookYaw, lookPitch; Stance pose = Stance.IDLE; boolean reduced; int seed; /** 0 close, 1 without cloth physics. */ int detail; }

    final Map<String, ModelPart> parts = new HashMap<>(); final ModelPart head, body, legR, legL; final float scale;
    final SpiritPose now = new SpiritPose(), aim = new SpiritPose(), from = new SpiritPose();
    final List<SpiritChain> chains = new ArrayList<>(); private final List<Spring> springs = new ArrayList<>(); final Vector3f wind = new Vector3f();
    private double last = Double.NaN, blendAt = -1e9, px, py, pz; private float lastYaw, blendTicks; private Stance pose;
    /** Smoothed speed ahead and sideways in pixels per tick, and of the turn in degrees per tick. */
    float ahead, aside, turning, dt; boolean reduced; int seed;
    final Quaternionf torso = new Quaternionf(), headTurn = new Quaternionf(), hips = new Quaternionf(), headBack = new Quaternionf(), torsoBack = new Quaternionf();
    final Vector3f hip = new Vector3f(), neck = new Vector3f(), t0 = new Vector3f(), t1 = new Vector3f(), t2 = new Vector3f();
    /** Per side, right first: shoulder, elbow, hand, and both turns. */
    final Vector3f[] shoulder = {new Vector3f(), new Vector3f()}, elbow = {new Vector3f(), new Vector3f()}, hand = {new Vector3f(), new Vector3f()};
    final Quaternionf[] upper = {new Quaternionf(), new Quaternionf()}, fore = {new Quaternionf(), new Quaternionf()}; final Quaternionf sword = new Quaternionf();

    SpiritMotion(ModelPart pieces, String[] bones, ModelPart head, ModelPart body, ModelPart legR, ModelPart legL, float scale) {
        this.head = head; this.body = body; this.legR = legR; this.legL = legL; this.scale = scale;
        parts.put("", pieces); for (String bone : bones) { int cut = bone.indexOf('/'); String name = bone.substring(cut + 1); parts.put(name, part(bone.substring(0, cut)).getChild(name)); }
    }
    ModelPart part(String name) { var p = parts.get(name); if (p == null) throw new NoSuchElementException(name); return p; }

    /** The pose at this moment, before anything that comes from moving. */
    abstract void sample(Stance pose, float t, double time, SpiritPose out);
    /** Ticks the body takes to join a new pose. */
    abstract float blend(Stance from, Stance to);
    /** Walking, breathing and accidents, on top of the pose. */
    abstract void alive(Frame f);
    /** Every bone that is not hanging. */
    abstract void dress(Frame f);
    /** Tells each chain where it starts. */
    abstract void hang(Frame f, float dt, int steps);
    /** Puts the pieces on the chains. */
    abstract void drape(Frame f);

    final void update(Frame f) {
        dt = (float) (f.time - last); boolean fresh = Double.isNaN(last) || dt < 0 || dt > 12 || Math.abs(f.x - px) + Math.abs(f.y - py) + Math.abs(f.z - pz) > 1.2 * Math.max(1, dt) + 1; if (fresh) { dt = 0; pose = null; springs.forEach(Spring::still); }
        reduced = f.reduced; seed = f.seed;
        if (pose != f.pose) { if (pose != null) { from.set(now); blendAt = f.time - Math.min(f.poseTime, 1); blendTicks = blend(pose, f.pose) * (reduced ? 1.6F : 1); } else blendAt = -1e9; pose = f.pose; }
        sample(f.pose, f.poseTime, f.time, aim); float k = (float) Mth.clamp((f.time - blendAt) / Math.max(.01, blendTicks), 0, 1); if (k < 1) SpiritPose.mix(from, aim, k * k * (3 - 2 * k), now); else now.set(aim);
        // Where the body went, seen from the body.
        var turn = new Quaternionf(); var shift = new Vector3f(); if (!fresh && dt > 0) {
            var was = facing(lastYaw); var is = facing(f.yaw).conjugate(); is.mul(was, turn); shift.set((float) (px - f.x), (float) (py - f.y), (float) (pz - f.z)).mul(16 / scale); is.transform(shift);
            float ease = 1 - (float) Math.exp(-dt * .45), way = shift.z / dt, side = -shift.x / dt; ahead += (way - ahead) * ease; aside += (side - aside) * ease; turning += (Mth.wrapDegrees(f.yaw - lastYaw) / dt - turning) * ease;
        } else if (fresh) { ahead = aside = turning = 0; }
        last = f.time; lastYaw = f.yaw; px = f.x; py = f.y; pz = f.z;
        alive(f); solve(); dress(f);
        if (f.detail == 0 || fresh) {
            float t = (float) (f.time % 100000); float g = reduced ? 0 : 1; wind.set(g * (.035F * Mth.sin(t * .043F + seed) + .02F * Mth.sin(t * .117F)), 0, g * (.03F * Mth.sin(t * .031F + 2 + seed) + .02F));
            for (var c : chains) if (c.settled) c.carry(turn, shift);
            if (fresh) { for (var c : chains) c.settled = false; hang(f, 30, 60); } else if (dt > 0) hang(f, dt, Math.min(12, (int) Math.ceil(dt / .34F)));
            for (var c : chains) c.settled = true;
        } else for (var c : chains) { c.settled = false; hang(f, 0, 0); }
        drape(f);
    }
    /** From model axes to the axes of the world, as the entity renderer turns them. */
    private static Quaternionf facing(float yaw) { return new Quaternionf().rotationY((float) Math.toRadians(180 - yaw)).rotateZ((float) Math.PI); }

    static float rad(float degrees) { return degrees * Mth.DEG_TO_RAD; }
    static Quaternionf turn(float pitch, float yaw, float roll, Quaternionf out) { return out.rotationYXZ(rad(yaw), rad(pitch), rad(roll)); }
    /** A point of the chest, in model space. */
    Vector3f chest(float x, float y, float z, Vector3f out) { return torso.transform(out.set(x, y - 12, z)).add(hip); }
    Vector3f skull(float x, float y, float z, Vector3f out) { return headTurn.transform(out.set(x, y, z)).add(neck); }

    /** The angles are worked out here because getEulerAnglesZYX of the JOML that ships with this Minecraft is wrong for some turns. */
    static void place(ModelPart part, Vector3f at, Quaternionf q) {
        part.setPos(at.x, at.y, at.z); float x = q.x, y = q.y, z = q.z, w = q.w;
        part.setRotation((float) Mth.atan2(2 * (y * z + w * x), 1 - 2 * (x * x + y * y)), (float) Math.asin(Mth.clamp(2 * (w * y - x * z), -1, 1)), (float) Mth.atan2(2 * (x * y + w * z), 1 - 2 * (y * y + z * z)));
    }

    private void solve() {
        var v = now.v; turn(v[0], v[1], v[2], torso); hip.set(0, 12 + v[SpiritPose.HIP], v[SpiritPose.HIP + 1]); hips.identity().slerp(torso, .3F); chest(0, 0, 0, neck);
        headTurn.identity().slerp(torso, .35F).mul(turn(v[5], v[6], v[7], new Quaternionf())); headTurn.conjugate(headBack); torso.conjugate(torsoBack);
        place(body, neck, torso); place(head, neck, headTurn); part("body").copyFrom(body); part("head").copyFrom(head);
        arm(0, SpiritPose.HAND_R, SpiritPose.POLE_R, v[SpiritPose.TWIST_R]); arm(1, SpiritPose.HAND_L, SpiritPose.POLE_L, v[SpiritPose.TWIST_L]);
        torso.mul(sword.set(v[SpiritPose.SWORD], v[SpiritPose.SWORD + 1], v[SpiritPose.SWORD + 2], v[SpiritPose.SWORD + 3]), sword); place(part("sword"), hand[0], sword);
        for (int i = 0; i < 2; i++) { place(part(i == 0 ? "arm_r" : "arm_l"), shoulder[i], upper[i]); place(part(i == 0 ? "fore_r" : "fore_l"), elbow[i], fore[i]); }
    }
    /** Two bones from the shoulder to where the hand should be; the elbow goes to the side of its pole. */
    private void arm(int i, int target, int pole, float twist) {
        var v = now.v; var s = t0.set(i == 0 ? -6 : 6, 2, 0); var n = t1.set(v[target], v[target + 1], v[target + 2]).sub(s); float far = Mth.clamp(n.length(), 3.2F, UPPER + LOWER - .06F); n.normalize();
        var p = t2.set(v[pole], v[pole + 1], v[pole + 2]); p.fma(-p.dot(n), n).normalize(); float a = (UPPER * UPPER - LOWER * LOWER + far * far) / (2 * far), h = Mth.sqrt(Math.max(0, UPPER * UPPER - a * a));
        var hinge = new Vector3f(n).cross(p); var e = new Vector3f(n).mul(a).fma(h, p); var w = new Vector3f(n).mul(far).sub(e).normalize(); var u = new Vector3f(e).normalize();
        SpiritPose.basis(u, new Vector3f(hinge), upper[i]); torso.mul(upper[i], upper[i]); SpiritPose.basis(w, hinge, fore[i]).rotateY(rad(twist)); torso.mul(fore[i], fore[i]);
        chest(s.x, s.y, s.z, shoulder[i]); elbow[i].set(0, UPPER, 0); upper[i].transform(elbow[i]).add(shoulder[i]); hand[i].set(0, LOWER, 0); fore[i].transform(hand[i]).add(elbow[i]);
    }

    private final Quaternionf q = new Quaternionf(); private final Vector3f down = new Vector3f(), across = new Vector3f();
    /** One piece per link. {@code facing}: what its wide side keeps looking along. */
    void drape(SpiritChain c, String name, Quaternionf facing) {
        for (int i = 0; i < c.count; i++) { down.set(c.at[i + 1]).sub(c.at[i]); if (down.lengthSquared() < 1e-6F) down.set(0, 1, 0); down.normalize(); facing.transform(across.set(1, 0, 0)); place(part(name + i), c.at[i], SpiritPose.basis(down, across, q)); }
    }

    private int plain;
    /** What nobody could see from there is not drawn: 0 everything, 1 without the first group of trifles, 2 without both. */
    final void plain(int far) { if (far == plain) return; plain = far; var all = trifles(); for (int i = 0; i < 2; i++) for (String name : all[i]) part(name).visible = far <= i; }
    abstract String[][] trifles();

    /** Half the depth and half the width of the clothes at that height, below and above the hips. */
    abstract float depth(float y, boolean front);
    abstract float width(float y);
    /** Half the depth of the head with what it wears. */
    abstract float skullDepth(boolean front);
    private static final Quaternionf LEVEL = new Quaternionf(); private static final float LANE = 2.1F, BROW = 3.5F; private final Vector3f in = new Vector3f(), near = new Vector3f();
    @Override public void push(SpiritChain c, Vector3f p, float half) {
        // Arms first and the trunk last: what is caught between them stays outside of the trunk.
        if (c.side != SpiritChain.Side.ANY && p.y > -4) for (int i = 0; i < 2; i++) { limb(c, p, shoulder[i], elbow[i], sleeve() + half); limb(c, p, elbow[i], hand[i], sleeve() + half); }
        // Head: only its own height, and only for what hangs in front of it or behind it.
        headBack.transform(in.set(p).sub(neck)); if (in.y > -9.5F && in.y < .6F && Math.abs(in.x) < 5 && c.side != SpiritChain.Side.ANY) { float d = skullDepth(c.side == SpiritChain.Side.FRONT) + half; if (c.lane != 0 && in.x * c.lane < BROW) { in.x = c.lane * BROW; p.set(headTurn.transform(near.set(in))).add(neck); } if (c.side == SpiritChain.Side.FRONT ? in.z > -d : in.z < d) { in.z = c.side == SpiritChain.Side.FRONT ? -d : d; p.set(headTurn.transform(in)).add(neck); } }
        // Chest and robe.
        var way = p.y > hip.y + .8F ? LEVEL : p.y > hip.y - 1 ? hips : torso; in.set(p).sub(hip); way.transformInverse(in); float y = in.y + 12; if (c.lane != 0 && in.x * c.lane < LANE) { in.x = c.lane * LANE; p.set(way.transform(in)).add(hip); } if (y > -.8F) {
            switch (c.side) {
                case FRONT -> { float d = depth(y, true) + half; if (in.z > -d) { in.z = -d; p.set(way.transform(in)).add(hip); } }
                case BACK -> { float d = depth(y, false) + half; if (in.z < d) { in.z = d; p.set(way.transform(in)).add(hip); } }
                case ANY -> { float w = width(y) + half - Math.abs(in.x), f = depth(y, true) + c.wide + in.z, b = depth(y, false) + c.wide - in.z; if (w > 0 && f > 0 && b > 0) { if (w <= f && w <= b) in.x += in.x < 0 ? -w : w; else if (f <= b) in.z -= f; else in.z += b; p.set(way.transform(in)).add(hip); } }
            }
        }
    }
    /** Radius of a sleeve. */
    abstract float sleeve();
    /** Hair in front of the body goes over the arm, never around its outer side. */
    private void limb(SpiritChain c, Vector3f p, Vector3f a, Vector3f b, float r) {
        if (Math.max(Math.min(a.y, b.y) - p.y, p.y - Math.max(a.y, b.y)) > r || Math.max(Math.min(a.x, b.x) - p.x, p.x - Math.max(a.x, b.x)) > r || Math.max(Math.min(a.z, b.z) - p.z, p.z - Math.max(a.z, b.z)) > r) return; var ab = t0.set(b).sub(a); float k = Mth.clamp(t1.set(p).sub(a).dot(ab) / ab.lengthSquared(), 0, 1); near.set(a).fma(k, ab); var d = t2.set(p).sub(near); float far = d.length(); if (far >= r || far < 1e-4F) return; if (c.lane != 0) { d.add(-c.lane * r * .4F, 0, -r * .5F); float now = d.length(); p.fma((r - far) / now, d); } else p.fma((r - far) / far, d);
    }

    final Spring spring() { var s = new Spring(); springs.add(s); return s; }
    /** Something light on a spring. */
    static final class Spring {
        float x, v; private boolean set;
        /** Starts still on its place the next time it is asked. */
        void still() { set = false; }
        float step(float to, float pull, float keep, float dt) { if (!set) { set = true; x = to; v = 0; return x; } int n = Math.max(1, (int) Math.ceil(dt / .5F)); float h = dt / n; for (int i = 0; i < n; i++) { v += (to - x) * pull * h; v *= (float) Math.pow(keep, h); x += v * h; } return x; }
    }
    /** The same number for everyone: 0..1 from a step count and the spirit. */
    static float dice(long n, int seed) { long h = n * 0x9E3779B97F4A7C15L + seed * 0x632BE59BD9B4E019L; h ^= h >>> 32; h *= 0xD6E8FEB86659FD93L; h ^= h >>> 32; return (h >>> 40) / (float) (1 << 24); }
    static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
