package com.bleachmod.client.spirit;

import com.bleachmod.entity.ZanpakutoSpiritEntity.Stance;
import com.bleachmod.client.spirit.SpiritPose.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.*;
import java.lang.Math;

import static com.bleachmod.client.spirit.SpiritPose.Ease.*;

/** The doll: glides without a step, her bare arms are pulled by strings, and head, plaits and the free arm come after the body. */
final class BenihimeMotion extends SpiritMotion {
    static final float SCALE = .98F;
    private static SpiritPose limp() { return new SpiritPose().right(-7.4F, 10.5F, -2.8F).left(7.5F, 10.7F, -2.4F).sword(-.1F, .5F, -.86F, 0, .86F, .5F).poles(-.7F, 0, .8F, .7F, 0, .8F).grip(1, .35F); }
    private static SpiritPose pulling() { return new SpiritPose().right(-5.2F, 9.7F, -5.2F).left(8.3F, -2.0F, -5.9F).sword(-.52F, .3F, -.8F, .1F, .9F, .3F).poles(-1, .2F, .4F, 1, .45F, .1F).torso(1, -5, 1.5F).head(2, 4, -5).grip(1, .8F).twist(0, 20).line(1); }
    private static SpiritPose meeting() { return pulling().right(-4.4F, 9.6F, -5.6F).left(2.0F, 7.9F, -7.0F).poles(-1, .2F, .4F, 1, .6F, -.2F).torso(4, 5, 0).head(5, -4, 3); }
    private static final SpiritPose IDLE = limp(), HOLD = pulling();
    /** The hand goes to the sword, takes the thread out of it and pulls. */
    private static final Key[] GUARD = { new Key(0, SOFT, meeting().line(0)), new Key(7, SOFT, meeting().line(0)), new Key(7.1F, EVEN, meeting()), new Key(12, IN, pulling().left(5.0F, 3.0F, -8.2F).head(3, 0, 0)), new Key(15, OUT, pulling().left(8.5F, -2.9F, -5.6F).torso(-1, -8, 2.5F).head(1, 5, -8)), new Key(20, SOFT, HOLD) };
    /** The body turns first; the arm is thrown after it, then the free arm and the hair, and the head falls last. The edge lands at {@link #CUT}. */
    static final float CUT = 11F;
    private static final Key[] ATTACK = {
        new Key(0, SOFT, pulling().line(0).left(7.4F, 3.0F, -6.0F).grip(1, .3F)),
        new Key(5, SOFT, limp().right(-11.2F, 5.2F, -.7F).left(7.6F, 7.0F, -4.2F).sword(-.62F, .1F, .78F, -.78F, 0, -.62F).poles(-.8F, 1, .2F, .8F, .4F, .5F).torso(3, 26, -3).hip(0, .6F)),
        new Key(8.6F, SOFT, limp().right(-10.2F, 5.0F, -1.2F).left(8.4F, 6.4F, -1.6F).sword(-.92F, .08F, .38F, -.38F, 0, -.92F).poles(-.3F, .7F, .8F, .8F, .4F, .7F).torso(8, -14, 2).hip(.1F, -1.5F)),
        new Key(CUT, IN, limp().right(-4.6F, 5.0F, -9.2F).left(9.8F, 5.8F, -.8F).sword(-.12F, .06F, -.99F, 1, 0, -.12F).poles(-.8F, .8F, .2F, .7F, .5F, .7F).torso(10, -26, 3).hip(.1F, -2.2F)),
        new Key(12.6F, EVEN, limp().right(.8F, 6.4F, -8.6F).left(10.2F, 5.6F, -.6F).sword(.72F, .16F, -.68F, .68F, 0, .72F).poles(-.7F, .9F, .1F, .7F, .5F, .7F).torso(9, -31, 3).hip(.1F, -2.3F)),
        new Key(16, OUT, limp().right(2.4F, 7.4F, -7.9F).left(9.4F, 6.6F, -.8F).sword(.95F, .26F, -.18F, .18F, 0, .95F).poles(-.7F, .8F, -.4F, .7F, .4F, .8F).torso(7, -33, 2).hip(0, -2)),
        new Key(20, SOFT, limp().right(1.0F, 8.0F, -7.6F).left(8.0F, 7.6F, -1.2F).sword(.86F, .36F, -.36F, .3F, .3F, .8F).poles(-.7F, .8F, -.4F, .7F, .3F, .8F).torso(4, -22, 1).hip(0, -1.2F)),
        new Key(28, SOFT, meeting().line(0)) };
    private static final Key[] NAME = {
        new Key(0, SOFT, HOLD), new Key(13, SOFT, pulling().left(8.4F, -2.6F, -5.7F)), new Key(14.5F, OUT, pulling().left(8.7F, -2.8F, -5.7F).grip(1, 0).line(0)),
        new Key(22, SOFT, pulling().left(8.8F, -1.2F, -6.0F).grip(1, 0).line(0).head(4, 2, 0).torso(1, -2, 0)),
        new Key(27, IN, limp().left(8.2F, 6.2F, -5.6F).grip(1, .15F).head(12, 0, 4).torso(4, 0, 0)), new Key(33, OUT, limp().left(8.1F, 7.6F, -4.6F).grip(1, .2F).head(15, 0, 6).torso(5, 0, 0)),
        new Key(38, IN, limp().head(15, 0, 6).torso(4, 0, 0)), new Key(47, SOFT, limp().head(14, 0, 5).torso(3, 0, 0)), new Key(60, SOFT, IDLE) };

    /** The hand comes up between the cloths, closes on the edge, pulls it to her side and hangs again. */
    private static SpiritPose waiting() { return limp().right(-7.0F, 10.6F, .8F).sword(-.05F, .95F, .3F, 0, -.3F, .95F).torso(2, 0, 0); }
    private static SpiritPose reaching() { return waiting().left(8.7F, 1.0F, -9.2F).poles(-.7F, 0, .8F, 1, -.2F, .3F).torso(5, 5, 0).head(9, -4, 6); }
    private static final Key[] REACH = { new Key(0, SOFT, waiting()), new Key(13, SOFT, waiting()), new Key(18, OUT, reaching().left(6.6F, .0F, -8.6F).grip(1, .05F)), new Key(20, SOFT, reaching().grip(1, .1F)), new Key(22, IN, reaching().grip(1, .95F)), new Key(25, SOFT, reaching().grip(1, .95F).head(6, -6, 9)), new Key(34, OUT, reaching().left(11.0F, 1.4F, -7.8F).grip(1, .95F).torso(7, -4, 0).head(4, 0, 4)), new Key(37, SOFT, reaching().left(8.6F, 4.2F, -6.4F).grip(1, .3F).torso(5, -3, 0)), new Key(42, SOFT, waiting().torso(4, 0, 0)), new Key(47, SOFT, limp()) };

    private final SpiritChain backHair = new SpiritChain(SpiritChain.Side.BACK, .85F, 7.5F, 7.5F, 6.5F), thread = new SpiritChain(SpiritChain.Side.ANY, .1F, 1, 1, 1, 1, 1, 1); private final SpiritChain[] locks = new SpiritChain[2];
    private final Spring nod = spring(), look = spring(), tilt = spring(), hemBack = spring(), hemSide = spring(), hemTurn = spring(), plaits = spring(), plaitsNod = spring(); private final SpiritPose turned = new SpiritPose();
    /** 1 while the thread is held; then it falls and thins out. */
    private float spool; private boolean held;
    private final SpiritChain.Obstacle ground = (c, p, half) -> { if (p.y > 23.7F) p.y = 23.7F; };

    BenihimeMotion(ModelPart pieces) {
        super(pieces, SpiritGeometry.BENIHIME, SCALE); backHair.weight = .85F; backHair.air = .86F; chains.add(backHair); chains.add(thread); thread.weight = .5F; thread.air = .82F;
        for (int i = 0; i < 2; i++) { chains.add(locks[i] = new SpiritChain(SpiritChain.Side.FRONT, .66F, 9.6F, 9.2F, 7.6F)); locks[i].air = .72F; locks[i].breeze = .5F; locks[i].top = 3.6F; locks[i].weight = 1.1F; locks[i].lane = i == 0 ? -1 : 1; }
    }
    @Override void sample(Stance pose, float t, double time, SpiritPose out) {
        switch (pose) { case GUARD -> SpiritPose.play(GUARD, t, out); case ATTACK -> SpiritPose.play(ATTACK, t, out); case NAME -> SpiritPose.play(NAME, t, out); case REACH -> SpiritPose.play(REACH, t, out); default -> out.set(IDLE); }
    }
    @Override float blend(Stance from, Stance to) { return to == Stance.ATTACK || to == Stance.REACH ? 3 : to == Stance.GUARD ? from == Stance.ATTACK ? 2 : 6 : to == Stance.NAME ? from == Stance.GUARD ? 3 : 10 : 12; }

    /** A string that is pulled now and then: it jumps to a new height, trembles and stays. -1..1. */
    private float string(int channel, float t, float span) {
        float at = t / span + channel * .37F; long n = (long) Math.floor(at); float f = (at - n) * span, a = dice(n - 1 + channel * 977L, seed), b = dice(n + channel * 977L, seed);
        return 2 * Mth.lerp(1 - (float) Math.exp(-.75F * f) * Mth.cos(1.25F * f), a, b) - 1;
    }
    @Override void alive(Frame f) {
        var v = now.v; float t = (float) (f.time % 100000), busy = f.pose == Stance.ATTACK || f.pose == Stance.NAME || f.pose == Stance.REACH ? 1 : 0; float glide = smooth(Math.max(Math.abs(ahead), Math.abs(aside)) / .7F) * (1 - busy), pull = reduced ? 0 : glide;
        // Gliding: she leans into it; no step, no bounce. Only the strings of the arms work, one after the other.
        v[0] += 5 * glide; v[SpiritPose.HIP + 1] -= .4F * glide; int r = SpiritPose.HAND_R, l = SpiritPose.HAND_L; float free = f.pose == Stance.GUARD ? .25F : 1;
        // Held up by the elbows, hands dangling under them.
        for (int i = 0; i < 2; i++) { int pole = i == 0 ? SpiritPose.POLE_R : SpiritPose.POLE_L; float hung = glide * free; v[pole] = Mth.lerp(hung, v[pole], i == 0 ? -1 : 1); v[pole + 1] = Mth.lerp(hung, v[pole + 1], -.75F); v[pole + 2] = Mth.lerp(hung, v[pole + 2], .35F); }
        v[r] -= (.9F * glide + .6F * pull * string(8, t, 10)) * free; v[r + 1] -= (2.9F * glide + 2.0F * pull * string(1, t, 10)) * free; v[r + 2] -= (1.1F * glide + 1.7F * pull * string(2, t, 10)) * free;
        v[l] += (1.0F * glide + .7F * pull * string(9, t, 12)) * free; v[l + 1] -= (3.6F * glide + 2.5F * pull * string(3, t, 12)) * free; v[l + 2] -= (1.6F * glide + 2.1F * pull * string(4, t, 12)) * free; v[SpiritPose.GRIP_L] += .25F * pull * string(5, t, 11) * free;
        v[2] += 1.8F * pull * string(6, t, 13);
        if (f.pose == Stance.GUARD && f.poseTime > 24 && !reduced) { float n = (f.poseTime - 24) % 64; if (n < 14) { float tug = (float) Math.exp(-.3F * n) * Mth.sin(.9F * n); v[l + 1] -= 1.6F * tug; v[r + 1] -= .4F * tug; } }
        // The free arm hangs in its joint: a turn of the chest reaches it a little late. Told from the clock of the stance, so that whoever arrives in the middle sees the same.
        if (f.pose == Stance.ATTACK) {
            SpiritPose.play(ATTACK, f.poseTime, turned); float late = turned.v[1]; SpiritPose.play(ATTACK, Math.max(0, f.poseTime - 2.6F), turned); late = Mth.clamp(turned.v[1] - late, -26, 26) * (reduced ? .3F : 1);
            float c = Mth.cos(rad(late)), n = Mth.sin(rad(late)), x = v[l], z = v[l + 2]; v[l] = Math.max(Math.min(x, 6.2F), c * x + n * z); v[l + 2] = c * z - n * x;
        }
        // The head falls to one side, hangs there, and is pulled up again in two goes.
        float wantRoll = v[7], wantPitch = v[5], wantYaw = v[6], stiff = .085F, keep = .80F;
        if (reduced) wantRoll += f.pose == Stance.IDLE ? 7 : 0;
        else if (busy == 0) {
            float span = f.pose == Stance.IDLE ? 118 : 84, at = t + seed * 53 % 118, n = at % span; long k = (long) (at / span); float side = k % 2 == 0 && f.pose != Stance.GUARD ? 1 : -1, deep = f.pose == Stance.GUARD ? 9 : 17 + 7 * dice(k, seed), start = 16 + 14 * dice(k + 501, seed);
            if (n > start && n < start + 46) { wantRoll += side * deep; wantPitch += 5; wantYaw += side * 5; } else if (n >= start + 46 && n < start + 53) { wantRoll += side * deep * .45F; stiff = .3F; keep = .62F; } else if (n >= start + 53) { stiff = .3F; keep = .62F; }
        }
        if (f.pose == Stance.ATTACK) { float after = f.poseTime; wantYaw += after < 13 ? v[1] * -.35F : v[1] * .55F; wantRoll += after > 12 && after < 23 ? -19 : 0; wantPitch += after > 12 && after < 23 ? 6 : -3; stiff = .13F; keep = .78F; }
        wantYaw += Mth.clamp(f.lookYaw, -45, 45) * (1 - busy); wantPitch += f.lookPitch * .7F * (1 - busy); wantRoll += 5 * pull * string(7, t, 19);
        v[5] = nod.step(wantPitch, stiff, keep, dt); v[6] = look.step(wantYaw, stiff, keep, dt); v[7] = Mth.clamp(tilt.step(wantRoll, stiff, keep, dt), -32, 32);
        // The chest answers the weight of the head.
        v[2] += .09F * v[7];
    }

    private final Vector3f at = new Vector3f(), to = new Vector3f(); private final Quaternionf q = new Quaternionf();
    @Override void dress(Frame f) {
        var v = now.v; float soft = reduced ? .5F : 1, away = hemBack.step(ahead * 4.2F * soft - v[SpiritPose.HIP + 1] * 1.5F, .10F, .80F, dt), side = hemSide.step(aside * 4.2F * soft + v[2] * .4F, .10F, .80F, dt), spin = hemTurn.step(Mth.clamp(-turning * 1.6F * soft, -10, 10), .10F, .82F, dt); away = Mth.clamp(away, -9, 9); side = Mth.clamp(side, -8, 8);
        at.set(0, -1.6F, 0); hips.transform(at).add(hip); place(part("skirt_0"), at, q.set(hips).rotateY(rad(spin * .4F))); // the hem keeps level: what the hips lean, the lower pieces give back
        var low = part("skirt_1"); low.setRotation(rad(away * .5F) - rad(v[0] * .18F), rad(spin * .5F), rad(side * .5F) - rad(v[2] * .15F)); low = part("skirt_2"); low.setRotation(rad(away * .7F) - rad(v[0] * .12F), rad(spin * .6F), rad(side * .7F) - rad(v[2] * .15F));
        for (int i = 0; i < 2; i++) { String s = i == 0 ? "r" : "l"; float curl = Mth.clamp(v[SpiritPose.GRIP_R + i], 0, 1), way = i == 0 ? -1 : 1; part("fingers_" + s).zRot = way * rad(8 + 74 * curl); part("tips_" + s).zRot = way * rad(8 + 78 * curl); }
        float sway = plaits.step(v[7] + turning * 1.5F, .22F, .84F, dt) - v[7] - turning * 1.5F, bob = plaitsNod.step(v[5], .22F, .84F, dt) - v[5]; sway = Mth.clamp(sway, -16, 16); bob = Mth.clamp(bob, -14, 14);
        for (int i = 0; i < 2; i++) { String s = i == 0 ? "r" : "l"; part("loop_" + s).setRotation(rad(bob * .8F), 0, rad(sway * .55F)); part("ear_" + s).setRotation(rad(bob), 0, rad(Mth.clamp(sway, i == 0 ? -4 : -16, i == 0 ? 16 : 4) - v[7] * .3F)); }
    }
    @Override void hang(Frame f, float dt, int steps) {
        feed(backHair, skull(0, -6.7F, 5.4F, at), dt, steps, this);
        for (int i = 0; i < 2; i++) {
            feed(locks[i], skull((i == 0 ? -1 : 1) * 3.95F, -7.6F, -5.1F, at), dt, steps, this);
        }
        // Thread: from the pommel to the fingers; once it is let go the free end falls.
        sword.transform(at.set(0, 3.0F, 0)).add(hand[0]); fore[1].transform(to.set(.5F, 7.9F, -.9F)).add(elbow[1]); boolean hold = now.v[SpiritPose.LINE] >= .5F;
        if (hold) { if (!held) thread.drop(at); float each = at.distance(to) * 1.006F / thread.count; java.util.Arrays.fill(thread.length, each); thread.end = to; spool = Math.min(1, spool + Math.max(dt, .01F) * .5F); } else { thread.end = null; spool = Math.max(0, spool - dt / 24); }
        held = hold; if (hold || spool > 0) feed(thread, at, dt, steps, ground);
    }
    private static void feed(SpiritChain c, Vector3f at, float dt, int steps, SpiritChain.Obstacle solid, Vector3f wind) { if (!c.settled) c.drop(at); if (steps > 0) c.step(dt, steps, at, wind, solid); }
    private void feed(SpiritChain c, Vector3f at, float dt, int steps, SpiritChain.Obstacle solid) { feed(c, at, dt, steps, solid, wind); }
    @Override void drape(Frame f) {
        drape(backHair, "back_", headTurn); for (int i = 0; i < 2; i++) { String s = i == 0 ? "r" : "l"; drape(locks[i], "lock_" + s + "_", headTurn); }
        for (int i = 0; i < thread.count; i++) { var p = part("thread_" + i); p.visible = spool > .02F && f.detail == 0; if (!p.visible) continue; var d = to.set(thread.at[i + 1]).sub(thread.at[i]); float far = d.length(); if (far < .01F) { p.visible = false; continue; } p.xScale = p.zScale = .30F * smooth(spool); p.yScale = far + .08F; place(p, thread.at[i], SpiritPose.basis(d.div(far), at.set(1, 0, 0), q)); }
    }

    @Override float depth(float y, boolean front) {
        float robe = y < 5.8F ? front ? 2.35F : 2.9F : y < 10.8F ? front ? 3.35F : 4.7F : 2.95F + (y - 10.8F) * .075F + (front ? 0 : y < 16.5F ? 1.2F : 0), lag = y < 12 ? 0 : (hemBack.x * (y - 14) * .015F); return robe + (front ? Math.max(0, -lag) : Math.max(0, lag));
    }
    @Override float width(float y) { return y < 10.4F ? 4.5F : 4.6F + (y - 10.4F) * .07F; }
    @Override float skullDepth(boolean front) { return front ? 4.55F : 4.65F; }
    @Override float sleeve() { return 1.75F; }
    @Override float joint() { return 5.4F; }
}
