package com.bleachmod.common.visual;

import com.bleachmod.common.technique.*;
import com.bleachmod.entity.*;
import org.objectweb.asm.*;
import java.util.*;

/** The drawn weapon of a boss covers the area that hurts, within a tick of the damage, and none of these blows goes back to Minecraft's white discs. */
public final class BossStrikeRegression {
    private BossStrikeRegression() { }
    private static void yes(boolean value, String what) { if (!value) throw new AssertionError(what); }

    /** First moment the condition holds, in ticks from the damage. */
    private static double when(double hit, java.util.function.DoublePredicate there) { for (double t = 0; t < hit + 8; t += .01) if (there.test(t)) return t - hit; return 99; }
    public static void whipReachesTheEndOnTheHit() {
        double hit = StoryRenjiEntity.WHIP_IMPACT_TICK, reach = StoryRenjiEntity.WHIP_REACH; yes(Math.abs(BossStrike.whip(hit, hit, reach) - reach) < 1e-9, "The lash is not at the end of the strip on the tick of the damage");
        for (double d = 1.5; d <= reach; d += .25) { double at = d; double off = when(hit, t -> BossStrike.whip(t, hit, reach) >= at - 1e-9); yes(off <= 1e-6 && off >= -1.5 && (d < 2.5 || off >= -1), "At " + d + " blocks the blade passes " + off + " ticks from the damage"); }
        for (double t = 0; t <= hit; t += .1) for (double s = 0; s <= 1; s += .05) yes(Math.abs(BossStrike.wave(t, hit, s)) <= StoryRenjiEntity.WHIP_WIDTH / 2, "The lash swings out of its strip");
        for (double t = 0; t < StoryRenjiEntity.WHIP_TOTAL_TICKS; t += .05) if (BossStrike.lashing(t, hit)) yes(BossStrike.whip(t, hit, reach) >= 2.5 && Math.abs(t - hit) <= 1, "The streak starts before the blade has left the raised sword"); yes(BossStrike.lashing(hit, hit), "No streak on the tick of the damage");
        yes(BossStrike.whip(StoryRenjiEntity.WHIP_TOTAL_TICKS - 8, hit, reach) <= BossStrike.CLOSED + .01, "The blade never comes home"); steady(t -> BossStrike.whip(t, hit, reach), 5);
    }
    /** The weapon waits on the first edge, so there the moment that counts is when it leaves. */
    public static void sweepsCoverTheirArcAndNothingBehind() {
        double hit = StoryRenjiEntity.SWEEP_IMPACT_TICK, arc = StoryRenjiEntity.SWEEP_ARC_DEGREES, radius = StoryRenjiEntity.SWEEP_RADIUS;
        for (double s = 0; s <= 1; s += .1) for (double a = -arc / 2; a <= arc / 2; a += 5) { double along = s, bearing = Math.min(a, arc / 2 - 1), off = when(hit, t -> BossStrike.bearing(t, hit, arc, along) <= bearing + 1e-9); yes(Math.abs(off) <= 1.05, "Zabimaru passes " + bearing + " degrees " + off + " ticks from the damage"); }
        for (double t = 0; t < StoryRenjiEntity.SWEEP_TOTAL_TICKS; t += .1) for (double s = 0; s <= 1; s += .1) yes(Math.abs(BossStrike.bearing(t, hit, arc, s)) <= arc / 2 + 1e-9, "The blade goes behind the boss");
        for (double t = hit - 1; t <= hit + 1; t += .1) yes(BossStrike.reach(t, hit, radius) >= radius - 1e-9, "The blade is shorter than the area while it cuts");
        double claw = StoryGrandFisherEntity.SWEEP_IMPACT_TICK, wide = StoryGrandFisherEntity.SWEEP_ARC_DEGREES;
        for (double a = -wide / 2; a <= wide / 2; a += 5) { double bearing = Math.min(a, wide / 2 - 1), off = when(claw, t -> BossStrike.claw(t, claw, wide) <= bearing + 1e-9); yes(Math.abs(off) <= 1, "The claws pass " + bearing + " degrees " + off + " ticks from the damage"); }
        yes(Math.abs(BossStrike.clawRadius(BossStrike.CLAWS - 1, StoryGrandFisherEntity.SWEEP_REACH) - StoryGrandFisherEntity.SWEEP_REACH) < 1e-9, "The last claw is not on the edge of the area");
        for (int i = 1; i < BossStrike.CLAWS; i++) yes(BossStrike.clawRadius(i, 4.5) - BossStrike.clawRadius(i - 1, 4.5) < 1, "A body fits between two claws"); steady(t -> BossStrike.reach(t, hit, radius), 5);
    }
    private static void steady(java.util.function.DoubleUnaryOperator f, double limit) { for (double t = 0; t < 40; t += .05) yes(Math.abs(f.applyAsDouble(t + .05) - f.applyAsDouble(t)) < limit * .05 * 4, "The weapon jumps at " + t); }

    /** Whole ticks that arrive early, late or two at a time, and the slower clock of an easy mission: the drawing never goes back, never jumps, and is on time for the damage. */
    public static void bossClockIsSmooth() {
        for (double rate : new double[]{1, .8, 1.25}) for (int fps : new int[]{20, 30, 60, 144}) for (int late = 0; late <= 1; late++) {
            double t = 0, seen = 0; int synced = 0; var random = new Random(7);
            for (double now = 0; now < 24; now += 20.0 / fps) {
                int value = (int) (Math.floor(Math.max(0, now - late * .4 * random.nextDouble())) * rate); if (value > synced) { synced = value; seen = now; } double next = BossStrike.follow(t, 20.0 / fps, synced, now - seen);
                yes(next >= t, "The clock went back"); yes(next - t <= 20.0 / fps * 1.75 + 1e-9, "The clock jumped"); t = next; if (now > 4) yes(Math.abs(t - now * rate) < 1.3, "The clock is " + (t - now * rate) + " ticks away at " + now + ", rate " + rate);
            }
        }
        yes(BossStrike.follow(2, .5, 12, 0) == 12, "Far away it has to catch up at once");
    }
    public static void crackLightRunsWithTheDamage() {
        double half = 2.5; for (double a = 0; a < 24; a += .01) yes(Math.abs(CrackLine.middle(a + .01, half) - CrackLine.middle(a, half)) < .02 && Math.abs(CrackLine.middle(a, half)) <= half, "The crack is torn at " + a);
        for (int k = 0; k < 6; k++) yes(Math.abs(CrackLine.branch(k * CrackLine.STRETCH, half) - CrackLine.middle(k * CrackLine.STRETCH, half)) < 1e-9, "A branch does not leave from the crack");
        double before = -9; for (double s = 0; s <= 1; s += .05) { double at = CrackLine.passes(s); yes(Math.abs(at) <= 1 && at > before, "The light passes " + at + " ticks from the damage"); before = at; yes(CrackLine.glow(at - .01, s) == 0 && CrackLine.glow(at + 1, s) == 1 && CrackLine.glow(CrackLine.LIFE, s) < .001, "Light at " + s); }
        yes(CrackLine.glow(6, .1) < CrackLine.glow(6, .9), "The light has to drain in the direction it ran");
    }
    public static void noWhiteDiscs() {
        for (var type : List.of(BerserkVisuals.class, NozarashiTechniqueService.class, StoryRenjiEntity.class, StoryGrandFisherEntity.class)) for (String disc : List.of("EXPLOSION", "EXPLOSION_EMITTER", "SWEEP_ATTACK")) yes(!uses(type, disc), type.getSimpleName() + " draws " + disc);
        yes(!uses(BenihimeTechniqueService.class, "EXPLOSION"), "The last stitch draws an explosion"); yes(uses(VanillaAssetBench.class, "SWEEP_ATTACK"), "This search finds nothing any more");
    }
    private static boolean uses(Class<?> type, String particle) {
        var found = new boolean[1]; try (var in = type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
            new ClassReader(in.readAllBytes()).accept(new ClassVisitor(Opcodes.ASM9) { @Override public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] errors) { return new MethodVisitor(Opcodes.ASM9) { @Override public void visitFieldInsn(int op, String owner, String field, String kind) { if (owner.equals("net/minecraft/core/particles/ParticleTypes") && field.equals(particle)) found[0] = true; } }; } }, 0);
        } catch (java.io.IOException e) { throw new AssertionError(e); } return found[0];
    }
}
