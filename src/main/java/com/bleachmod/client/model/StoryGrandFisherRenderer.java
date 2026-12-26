package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.visual.*;
import com.bleachmod.entity.StoryGrandFisherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import java.lang.Math;
import java.util.*;

/** Provisional visual: the Hollow boss model scaled to Grand Fisher's 4.2-block collision height. The rake of his hand leaves four parallel scratches. */
public final class StoryGrandFisherRenderer extends GeoEntityRenderer<StoryGrandFisherEntity> {
    private static final double HIT = StoryGrandFisherEntity.SWEEP_IMPACT_TICK, ARC = StoryGrandFisherEntity.SWEEP_ARC_DEGREES;
    /** Width of one scratch, in blocks. */
    private static final double SCRATCH = .36;
    public StoryGrandFisherRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 1.2F;
        withScale(4.2F / 5.4F);
    }
    @Override protected float getDeathMaxRotation(StoryGrandFisherEntity entity) { return 0F; } // Retreats instead of falling over.
    @Override public void render(StoryGrandFisherEntity boss, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partial, pose, buffers, light); var now = BossClock.of(boss, partial); if (now == null || now.attack != StoryGrandFisherEntity.SWEEP || now.shown < 1) return;
        double step = Math.max(.02, Math.min(3, now.step)); int steps = (int) Math.ceil(step / .1); var at = boss.getPosition(partial); float facing = Mth.rotLerp(partial, boss.yBodyRotO, boss.yBodyRot);
        for (int i = steps - 1; i >= 0; i--) { double back = step * i / steps, t = now.tick - back; if (!BossStrike.cutting(t, HIT)) continue;
            double bearing = Math.toRadians(facing + BossStrike.claw(t, HIT, ARC)), x = -Math.sin(bearing), z = Math.cos(bearing), y = BossStrike.clawHeight(t, HIT); boolean first = !BossStrike.cutting(t - step / steps, HIT);
            for (int claw = 0; claw < BossStrike.CLAWS; claw++) { double r = BossStrike.clawRadius(claw, StoryGrandFisherEntity.SWEEP_REACH), h = y + .1 * claw; BladeTrail.boss(boss.getId(), claw, TrailShape.CLAW, at.add(x * (r - SCRATCH), h, z * (r - SCRATCH)), at.add(x * r, h, z * r), back, first); } }
    }

    private static final class Model extends GeoModel<StoryGrandFisherEntity> {
        /** Reach of the hand from the middle of the body and its height, in model units: raised, and in the rake. */
        private static final double DRAWN = 34, RAISED = 80, RAKE = 40, LOW = 26;
        private record Base(GeoBone bone, float x, float y, float z) { }
        private final List<Base> before = new ArrayList<>();
        /** The model is shared by every Grand Fisher: what the last frame changed goes back before the next pose is evaluated. */
        @Override public void handleAnimations(StoryGrandFisherEntity boss, long id, AnimationState<StoryGrandFisherEntity> state) {
            for (var b : before) { b.bone.setRotX(b.x); b.bone.setRotY(b.y); b.bone.setRotZ(b.z); } before.clear(); super.handleAnimations(boss, id, state);
        }
        /** The melee clip lowers the arm before the damage and barely crosses the body. Here the hand goes around with its claws, and passes in front on the tick that hurts. */
        @Override public void setCustomAnimations(StoryGrandFisherEntity boss, long id, AnimationState<StoryGrandFisherEntity> state) {
            super.setCustomAnimations(boss, id, state); var now = BossClock.of(boss, state.getPartialTick()); if (now == null || now.attack != StoryGrandFisherEntity.SWEEP) return;
            double t = now.tick, down = BossStrike.smooth((t - HIT + 1.7) / 1.7), bearing = Math.toRadians(BossStrike.claw(t, HIT, ARC)); float w = (float) (BossStrike.smooth(t / 7) * BossStrike.smooth((StoryGrandFisherEntity.SWEEP_TOTAL_TICKS - t) / 11) * now.shown); if (w <= 0) return;
            var chest = getBone("chest").orElseThrow(); var upper = getBone("right_arm").orElseThrow(); var lower = getBone("right_arm_lower").orElseThrow(); var hand = getBone("right_hand").orElseThrow();
            float side = Math.signum(upper.getPivotX()); turn(chest, new Vector3f(chest.getRotX() + .10F * (float) down * w, side * (float) (-bearing * .38), chest.getRotZ()), w);
            double far = DRAWN + (RAKE - DRAWN) * down; var target = new Vector3f((float) (side * Math.sin(bearing) * far), (float) (RAISED + (LOW - RAISED) * down), (float) (-Math.cos(bearing) * far));
            // The solver starts from a straight arm; the clip comes back as the weight drops.
            var clipUpper = keep(upper); var clipLower = keep(lower); set(upper, new Vector3f()); set(lower, new Vector3f()); new Matrix4f(HollowBossModel.matrix(upper.getParent())).invert().transformPosition(target);
            var arm = TwoBonePose.solve(HollowBossModel.pivot(upper), HollowBossModel.pivot(lower), HollowBossModel.pivot(hand), target, new Vector3f(side, 0, .6F));
            set(upper, clipUpper.lerp(TwoBonePose.eulerZYX(arm.upper()), w)); set(lower, clipLower.lerp(TwoBonePose.eulerZYX(arm.lower()), w));
            for (int i = 0; i < 4; i++) { int k = i; getBone("right_finger_" + i).ifPresent(f -> turn(f, new Vector3f(-.45F, 0, (k - 1.5F) * .16F), w)); }
        }
        private Vector3f keep(GeoBone b) { before.add(new Base(b, b.getRotX(), b.getRotY(), b.getRotZ())); return new Vector3f(b.getRotX(), b.getRotY(), b.getRotZ()); }
        private void turn(GeoBone b, Vector3f to, float w) { set(b, keep(b).lerp(to, w)); }
        private static void set(GeoBone b, Vector3f r) { b.setRotX(r.x); b.setRotY(r.y); b.setRotZ(r.z); }
        @Override public ResourceLocation getModelResource(StoryGrandFisherEntity entity) { return Reference.id("geo/hollow_boss.geo.json"); }
        @Override public ResourceLocation getTextureResource(StoryGrandFisherEntity entity) { return Reference.id("textures/entity/hollow_boss.png"); }
        @Override public ResourceLocation getAnimationResource(StoryGrandFisherEntity entity) { return Reference.id("animations/hollow_boss.animation.json"); }
    }
}
