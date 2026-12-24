package com.bleachmod.client.spirit;

import com.bleachmod.entity.ZanpakutoSpiritEntity.Stance;
import com.bleachmod.client.spirit.SpiritPose.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.*;
import java.lang.Math;

import static com.bleachmod.client.spirit.SpiritPose.Ease.*;

/** The samurai: a trunk that never gives way, slow steps that plant, and hair, sash and shoulder guards that arrive after him. */
final class SenbonzakuraMotion extends SpiritMotion {
    static final float SCALE = 1.06F;
    private static SpiritPose stand() { return new SpiritPose().right(-7.5F, 10.7F, -3.0F).left(7.7F, 10.9F, -1.2F).sword(-.12F, .42F, -.9F, 0, 1, .4F).poles(-.45F, .1F, 1, .55F, .1F, 1).grip(1, .8F); }
    /** The blade upright before the mask: the way he calls the petals. */
    private static SpiritPose upright() { return new SpiritPose().right(-1.7F, 4.4F, -8.0F).left(4.7F, 8.4F, -4.6F).sword(.03F, -1, -.04F, 0, 0, -1).poles(-.8F, .75F, .2F, .8F, .5F, .5F).torso(-1, 6, 0).legs(5, -6).grip(1, 1); }
    private static final SpiritPose IDLE = stand(), GUARD = upright();
    /** Short and straight: up over the shoulder, down across the body, and home to the guard. The edge lands at {@link #CUT}. */
    static final float CUT = 9.5F;
    private static final Key[] ATTACK = {
        new Key(0, SOFT, GUARD),
        new Key(6, SOFT, upright().right(-6.4F, -2.6F, -3.4F).left(5.6F, 7.0F, -4.8F).sword(-.12F, -.8F, .58F, 0, -.58F, -.8F).poles(-1, .1F, -.1F, .8F, .5F, .5F).torso(-4, 20, -2).hip(.2F, .8F).legs(-7, 9)),
        new Key(7.6F, SOFT, upright().right(-6.3F, -3.0F, -3.0F).left(5.8F, 7.2F, -4.4F).sword(-.14F, -.74F, .66F, 0, -.66F, -.74F).poles(-1, .1F, -.1F, .8F, .5F, .5F).torso(-5, 23, -2).hip(.2F, 1).legs(-9, 10)),
        new Key(8.8F, IN, upright().right(-4.2F, -.6F, -8.6F).left(6.4F, 7.8F, -2.6F).sword(.0F, -.72F, -.7F, 0, .7F, -.72F).poles(-.8F, .6F, .1F, .7F, .4F, .8F).torso(5, 3, 0).hip(.5F, -1).legs(-17, 14)),
        new Key(CUT, EVEN, upright().right(-1.6F, 3.6F, -8.8F).left(6.8F, 8.2F, -1.6F).sword(.2F, .02F, -.98F, .1F, 1, 0).poles(-.7F, .8F, .1F, .7F, .3F, 1).torso(9, -9, 1).hip(.7F, -1.6F).legs(-20, 16)),
        new Key(11.5F, OUT, upright().right(2.0F, 8.8F, -6.9F).left(7.2F, 8.4F, -.4F).sword(.62F, .5F, -.6F, .3F, .75F, .5F).poles(-.5F, .9F, .2F, .7F, .2F, 1).torso(11, -19, 2).hip(.8F, -1.9F).legs(-21, 17)),
        new Key(15, SOFT, upright().right(2.2F, 9.0F, -6.7F).left(7.2F, 8.6F, -.6F).sword(.66F, .5F, -.55F, .3F, .75F, .5F).poles(-.5F, .9F, .2F, .7F, .2F, 1).torso(9, -18, 2).hip(.7F, -1.6F).legs(-18, 15)),
        new Key(20, SOFT, upright().right(-1.2F, 6.4F, -8.0F).left(5.6F, 8.4F, -3.4F).sword(.3F, -.62F, -.72F, .2F, .7F, -.62F).torso(2, -3, 0).hip(.2F, -.5F).legs(-3, 3)),
        new Key(26, SOFT, GUARD) };
    private static final Key[] NAME = {
        new Key(0, SOFT, upright()), new Key(7, SOFT, upright()),
        new Key(16, SOFT, stand().right(-8.4F, 9.6F, -2.6F).sword(-.42F, .5F, -.76F, -.1F, .8F, .5F).left(6.4F, 10.2F, -3.2F)),
        new Key(27, SOFT, stand().right(-8.2F, 9.8F, -2.0F).sword(-.42F, .3F, -.86F, -.1F, .9F, .3F).left(6.2F, 10.4F, -2.8F).torso(25, 0, 0).hip(.4F, 1.9F).head(9, 0, 0).legs(-5, -5)),
        new Key(38, SOFT, stand().right(-8.2F, 9.8F, -2.0F).sword(-.42F, .3F, -.86F, -.1F, .9F, .3F).left(6.2F, 10.4F, -2.8F).torso(26, 0, 0).hip(.4F, 2).head(10, 0, 0).legs(-5, -5)),
        new Key(53, SOFT, stand().torso(-1, 0, 0)), new Key(60, SOFT, IDLE) };

    private final SpiritChain tail = new SpiritChain(SpiritChain.Side.BACK, 1.6F, 6, 8, 8.5F, 7); private final SpiritChain[] locks = new SpiritChain[2], ribbons = new SpiritChain[2], sashes = new SpiritChain[2];
    private final Spring[] guards = {spring(), spring()}, swings = {spring(), spring()}; private final Spring loops = spring();
    private float phase, step; private final float[] legs = new float[2], lift = new float[2];

    SenbonzakuraMotion(ModelPart pieces, ModelPart head, ModelPart body, ModelPart legR, ModelPart legL) {
        super(pieces, SpiritGeometry.SENBONZAKURA, head, body, legR, legL, SCALE); tail.root = .30F; tail.weight = .8F; tail.air = .9F; chains.add(tail);
        for (int i = 0; i < 2; i++) {
            chains.add(locks[i] = new SpiritChain(SpiritChain.Side.FRONT, .62F, 6, 5.5F, 5)); locks[i].air = .74F; locks[i].breeze = .6F; locks[i].top = 4; locks[i].root = .16F; locks[i].lane = i == 0 ? -1 : 1;
            chains.add(ribbons[i] = new SpiritChain(SpiritChain.Side.BACK, .3F, 7, 6)); ribbons[i].air = .84F; ribbons[i].weight = .6F; ribbons[i].breeze = 1.5F;
            chains.add(sashes[i] = new SpiritChain(SpiritChain.Side.FRONT, .35F, 5.5F, 6.5F)); sashes[i].air = .85F; sashes[i].weight = .75F; sashes[i].breeze = 1.2F; sashes[i].top = 7; sashes[i].root = .12F;
        }
    }
    @Override void sample(Stance pose, float t, double time, SpiritPose out) {
        switch (pose) { case GUARD -> out.set(GUARD); case ATTACK -> SpiritPose.play(ATTACK, t, out); case NAME -> SpiritPose.play(NAME, t, out); default -> out.set(IDLE); }
    }
    @Override float blend(Stance from, Stance to) { return to == Stance.ATTACK ? 3 : to == Stance.GUARD ? from == Stance.ATTACK ? 3 : 11 : to == Stance.NAME ? 9 : 10; }

    @Override void alive(Frame f) {
        var v = now.v; float t = (float) (f.time % 100000), calm = f.pose == Stance.ATTACK ? 0 : 1;
        // Steps: the foot that carries him goes back with the ground, so it does not slide; the other one comes forward and plants.
        float pace = Math.abs(ahead); step = Math.min(4.7F, pace * 4.6F); if (step > .15F) phase += ahead * dt / (4 * step); float walk = smooth(pace / .7F) * calm;
        for (int i = 0; i < 2; i++) {
            float p = Mth.frac(phase + i * .5F), x; if (p < .5F) { x = -step + 4 * step * p; lift[i] = 0; } else { float s = (p - .5F) * 2; x = step - 2 * step * smooth(s); lift[i] = .9F * Mth.sin(s * Mth.PI) * Math.min(1, step / 3); }
            legs[i] = (float) Math.asin(Mth.clamp(x, -11, 11) / 12);
        }
        float bear = 12 - Mth.sqrt(144 - Mth.square(12 * Mth.sin(legs[Mth.frac(phase) < .5F ? 0 : 1]))), beat = Mth.TWO_PI * phase; v[SpiritPose.HIP] += bear;
        v[0] += walk * (1.2F + .7F * Mth.cos(beat * 2)); v[1] += walk * 2.6F * Mth.cos(beat); v[2] += walk * 1.1F * Mth.sin(beat); v[6] -= walk * 1.6F * Mth.cos(beat);
        v[SpiritPose.HAND_R + 2] += walk * .55F * Mth.cos(beat); v[SpiritPose.HAND_L + 2] -= walk * 1.1F * Mth.cos(beat);
        // Breath, slow and only in the chest.
        float breath = Mth.sin(t * .085F) * calm * (1 - .6F * walk) * (reduced ? .5F : 1); v[0] -= .7F * breath; v[SpiritPose.HAND_R + 1] -= .16F * breath; v[SpiritPose.HAND_L + 1] -= .16F * breath;
        // Impatient: now and then the point of the lowered sword taps the air, and the head turns away for a moment.
        if (f.pose == Stance.IDLE && !reduced) {
            float span = 190, at = t + seed * 37 % 190, n = at % span; long k = (long) (at / span);
            float tap = pulse(n, 60, 5) + .8F * pulse(n, 71, 5); twist(-12 * tap); float away = smooth((n - 112) / 12) * smooth((168 - n) / 14); v[6] += (dice(k, seed) < .5F ? -1 : 1) * 24 * away; v[5] -= 4 * away;
        }
        if (f.pose == Stance.GUARD) v[5] += 3;
        v[5] += f.lookPitch * .7F * calm; v[6] += Mth.clamp(f.lookYaw, -45, 45) * calm;
    }
    private static float pulse(float t, float at, float wide) { float k = (t - at) / wide; return k <= 0 || k >= 1 ? 0 : Mth.sin(k * Mth.PI); }
    /** Lifts the point of the sword without moving the hand. */
    private void twist(float degrees) { int s = SpiritPose.SWORD; var v = now.v; var q = new Quaternionf().rotationX(rad(degrees)).mul(new Quaternionf(v[s], v[s + 1], v[s + 2], v[s + 3])); v[s] = q.x; v[s + 1] = q.y; v[s + 2] = q.z; v[s + 3] = q.w; }

    private final Vector3f at = new Vector3f(), to = new Vector3f(); private final Quaternionf q = new Quaternionf();
    @Override void dress(Frame f) {
        var v = now.v; at.set(0, -12, 0); hips.transform(at).add(hip); place(part("hips"), at, hips);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, angle = legs[i] + rad(v[SpiritPose.LEG_R + i]); var leg = i == 0 ? legR : legL; float out = Math.abs(v[SpiritPose.LEG_R + i]) * .12F;
            leg.setPos(side * 1.9F, 12 + v[SpiritPose.HIP] * .5F - lift[i], v[SpiritPose.HIP + 1] * .5F); leg.setRotation(angle, side * -.05F, -side * rad(out)); part(i == 0 ? "leg_r" : "leg_l").copyFrom(leg);
            // Shoulder guard: hinged on the shoulder, always outside of the arm, and a little late. With the arm up it comes in over the shoulder.
            var arm = torsoBack.transform(at.set(elbow[i]).sub(shoulder[i])).div(UPPER); var cuff = torsoBack.transform(to.set(hand[i]).sub(elbow[i])).mul(.35F).add(arm.x * UPPER, arm.y * UPPER, arm.z * UPPER); float clear = (float) Math.toDegrees(Math.atan2(Math.max(arm.x * UPPER, cuff.x) * side + 1.5F, Math.max(1.6F, Math.max(arm.y * UPPER, cuff.y) + 1.9F))) + 14 * smooth(.8F - arm.y), open = Math.min(74, Math.max(guards[i].step(Math.max(13, clear + 3), .22F, .72F, dt), clear)), fore = swings[i].step((float) Math.toDegrees(Math.asin(Mth.clamp(arm.z, -1, 1))) * .42F, .2F, .74F, dt);
            float lifted = smooth(.8F - arm.y); chest(side * (8.8F - 1.0F * lifted), .1F - 2.6F * lifted, 0, at); torso.mul(q.rotationZYX(-side * rad(open), 0, rad(fore)), q); place(part(i == 0 ? "sode_r" : "sode_l"), at, q);
            float late = loops.step(turning * 1.4F + ahead * 1.5F, .3F, .8F, dt * .5F); var loop = part(i == 0 ? "loop_r" : "loop_l"); var rest = loop.getInitialPose(); loop.zRot = rest.zRot - rad(late * 1.6F); loop.xRot = rest.xRot + rad(Math.abs(late) * 2);
        }
    }
    @Override void hang(Frame f, float dt, int steps) {
        skull(0, -11.5F, 4.4F, at); headTurn.transform(tail.lead.set(0, .05F, 1).normalize()); feed(tail, dt, steps);
        for (int i = 0; i < 2; i++) { float side = i == 0 ? -1 : 1;
            skull(side * 4.15F, -6.5F, -4.9F, at); headTurn.transform(locks[i].lead.set(side * .05F, 1, .02F)); feed(locks[i], dt, steps); skull(side * 3.5F, -8.7F, 4.6F, at); feed(ribbons[i], dt, steps);
            chest(side * .95F, 10.6F, -3.85F - .12F * i, at); hips.transform(sashes[i].lead.set(side * .24F, 1, -.04F).normalize()); feed(sashes[i], dt, steps); }
    }
    private void feed(SpiritChain c, float dt, int steps) { if (!c.settled) c.drop(at); if (steps > 0) c.step(dt, steps, at, wind, this); }
    @Override void drape(Frame f) { drape(tail, "tail_", headTurn); for (int i = 0; i < 2; i++) { String s = i == 0 ? "r_" : "l_"; drape(locks[i], "lock_" + s, headTurn); drape(ribbons[i], "ribbon_" + s, headTurn); drape(sashes[i], "sash_" + s, hips); } }

    @Override float depth(float y, boolean front) {
        if (y < 12.8F) return y < 1 ? 2.5F : y < 6.4F ? front ? 3.3F : 2.85F : y < 9 ? 2.8F : front ? 3.4F : 2.75F;
        float swing = 0; for (int i = 0; i < 2; i++) { float a = Mth.sin(legs[i] + rad(now.v[SpiritPose.LEG_R + i])) * (y - 12); swing = Math.max(swing, front ? -a : a); } return 3.5F + swing + (front ? .5F : -.5F) * now.v[SpiritPose.HIP + 1];
    }
    private static final String[][] TRIFLES = {{"cheek_r", "cheek_l", "star_top"}, {"star", "loop_end_r", "loop_end_l", "ribbon_r_0", "ribbon_r_1", "ribbon_l_0", "ribbon_l_1"}};
    @Override String[][] trifles() { return TRIFLES; }
    @Override float width(float y) { return 4.7F; }
    @Override float skullDepth(boolean front) { return front ? 4.55F : 4.45F; }
    @Override float sleeve() { return 2.75F; }
}
