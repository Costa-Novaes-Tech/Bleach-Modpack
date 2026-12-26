package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.visual.BossStrike;
import com.bleachmod.entity.StoryRenjiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;
import java.util.function.DoubleFunction;

/** Provisional visual: Renji's NPC skin on a player model, holding the sword set by the entity. In the whip and in the sweep the sword opens into Zabimaru's plates. */
public final class StoryRenjiRenderer extends HumanoidMobRenderer<StoryRenjiEntity, PlayerModel<StoryRenjiEntity>> {
    /** Height of the lash over his feet. */
    private static final double HEIGHT = 1.1, UNDER = .14;
    /** Nanoseconds spent on the plates since the capture last read it. */
    public static long costNs;
    /** Where the sword really was in this frame, from his feet, along the axes of the world. */
    private Vec3 guard, tip; private final Matrix4f feet = new Matrix4f();

    public StoryRenjiRenderer(EntityRendererProvider.Context context) {
        super(context, new Body(context.bakeLayer(ModelLayers.PLAYER)), .5F); addLayer(new Hand(this));
    }
    @Override public ResourceLocation getTextureLocation(StoryRenjiEntity entity) { return Reference.id("textures/entity/renji.png"); }
    @Override protected float getFlipDegrees(StoryRenjiEntity entity) { return 0F; } // Retreats instead of falling over.
    @Override public boolean shouldRender(StoryRenjiEntity boss, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(boss, frustum, x, y, z) || strikes(boss.getAttackId()) && boss.shouldRender(x, y, z) && frustum.isVisible(boss.getBoundingBox().inflate(StoryRenjiEntity.WHIP_REACH, 1, StoryRenjiEntity.WHIP_REACH)); // the blade may be on screen when he is not
    }
    private static boolean strikes(int attack) { return attack == StoryRenjiEntity.WHIP || attack == StoryRenjiEntity.SWEEP; }

    @Override public void render(StoryRenjiEntity boss, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        long began; guard = null; pose.last().pose().get(feet); super.render(boss, yaw, partial, pose, buffers, light);
        var now = BossClock.of(boss, partial); if (now == null || guard == null || !strikes(now.attack) || boss.isInvisible()) return;
        began = System.nanoTime(); boolean whip = now.attack == StoryRenjiEntity.WHIP; double t = now.tick, hit = whip ? StoryRenjiEntity.WHIP_IMPACT_TICK : StoryRenjiEntity.SWEEP_IMPACT_TICK, total = whip ? StoryRenjiEntity.WHIP_TOTAL_TICKS : StoryRenjiEntity.SWEEP_TOTAL_TICKS;
        double size = BossStrike.smooth(t / 5) * BossStrike.smooth((total - t) / 4) * now.shown; if (size <= .02) return; float facing = Mth.rotLerp(partial, boss.yBodyRotO, boss.yBodyRot);
        double length = length(whip, t) * now.shown + BossStrike.CLOSED * (1 - now.shown); var blade = blade(whip, t, length, facing, guard, tip); var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); var at = boss.getPosition(partial);
        SegmentedBlade.draw(pose, buffers, blade, length, size, camera.subtract(at), light);
        costNs += System.nanoTime() - began; if (now.shown < 1) return; double step = Math.max(.02, Math.min(3, now.step)); int steps = (int) Math.ceil(step / .1); // the edge goes around faster than frames do
        for (int i = steps - 1; i >= 0; i--) { double back = step * i / steps, was = t - back; if (!(whip ? BossStrike.lashing(was, hit) : BossStrike.cutting(was, hit))) continue; var then = blade(whip, was, length(whip, was), facing, guard, tip);
            // The streak of the lash runs just under the plates, so it frames them instead of covering them.
            if (whip) { Vec3 point = at.add(then.apply(1)).add(0, -UNDER, 0), behind = at.add(then.apply(1 - .9 / length(true, was))).add(0, -UNDER, 0); BladeTrail.boss(boss.getId(), 0, TrailShape.SEGMENTS, behind, point, back, !BossStrike.lashing(was - step / steps, hit)); continue; }
            BladeTrail.boss(boss.getId(), 0, TrailShape.SEGMENTS, at.add(then.apply(.80)), at.add(then.apply(1)), back, !BossStrike.cutting(was - step / steps, hit)); }
    }
    private static double length(boolean whip, double t) { return whip ? BossStrike.whip(t, StoryRenjiEntity.WHIP_IMPACT_TICK, StoryRenjiEntity.WHIP_REACH) : BossStrike.reach(t, StoryRenjiEntity.SWEEP_IMPACT_TICK, StoryRenjiEntity.SWEEP_RADIUS); }
    /** Closed it lies on the sword; as it opens it leaves the hand in the direction of the sword and bends into its line. */
    private static DoubleFunction<Vec3> blade(boolean whip, double t, double length, float facing, Vec3 guard, Vec3 tip) {
        Vec3 sword = tip.subtract(guard).normalize(); double open = BossStrike.smooth((length - BossStrike.CLOSED) / 1.6), hit = whip ? StoryRenjiEntity.WHIP_IMPACT_TICK : StoryRenjiEntity.SWEEP_IMPACT_TICK;
        return along -> {
            double yaw = Math.toRadians(facing + (whip ? 0 : BossStrike.bearing(t, hit, StoryRenjiEntity.SWEEP_ARC_DEGREES, along))), far = along * length, bend = open * BossStrike.smooth(far / 1.4), side = whip ? BossStrike.wave(t, hit, along) : 0; Vec3 near = guard.add(sword.scale(far));
            return near.lerp(new Vec3(-Math.sin(yaw) * far + Math.cos(yaw) * side, HEIGHT + (whip ? .12 * Math.sin(Math.PI * along) : .1 * Math.sin(along * 5)), Math.cos(yaw) * far + Math.sin(yaw) * side), bend);
        };
    }

    /** Finds the sword exactly where Minecraft draws it. */
    private final class Hand extends RenderLayer<StoryRenjiEntity, PlayerModel<StoryRenjiEntity>> {
        Hand(RenderLayerParent<StoryRenjiEntity, PlayerModel<StoryRenjiEntity>> parent) { super(parent); }
        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, StoryRenjiEntity boss, float walk, float amount, float partial, float age, float yaw, float pitch) {
            var stack = boss.getMainHandItem(); if (stack.isEmpty()) return; pose.pushPose(); getParentModel().translateToHand(HumanoidArm.RIGHT, pose); pose.mulPose(Axis.XP.rotationDegrees(-90)); pose.mulPose(Axis.YP.rotationDegrees(180)); pose.translate(1 / 16F, .125F, -.625F);
            Minecraft.getInstance().getItemRenderer().getModel(stack, boss.level(), boss, 0).getTransforms().getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).apply(false, pose); pose.translate(-.5F, -.5F, -.5F);
            var m = new Matrix4f(feet).invert().mul(pose.last().pose()); var a = m.transformPosition(new Vector3f(7.6F, 8.4F, 8).div(16)); var b = m.transformPosition(new Vector3f(22.9F, 21.6F, 8).div(16)); guard = new Vec3(a.x, a.y, a.z); tip = new Vec3(b.x, b.y, b.z); pose.popPose();
        }
    }
    /** The arm that throws the blade: drawn back while the ground fills, through on the tick of the damage, home after it. */
    private static final class Body extends PlayerModel<StoryRenjiEntity> {
        Body(ModelPart root) { super(root, false); }
        @Override public void setupAnim(StoryRenjiEntity boss, float walk, float amount, float age, float yaw, float pitch) {
            super.setupAnim(boss, walk, amount, age, yaw, pitch); var now = BossClock.of(boss, Minecraft.getInstance().getFrameTime()); if (now == null || !strikes(now.attack)) return;
            double t = now.tick, x, y, turn; float w;
            if (now.attack == StoryRenjiEntity.WHIP) { double throwing = BossStrike.smooth((t - StoryRenjiEntity.WHIP_IMPACT_TICK + 3.2) / 3), pull = BossStrike.smooth((t - StoryRenjiEntity.WHIP_IMPACT_TICK - 3) / 8); x = -165 + 125 * throwing - 15 * pull; y = 12 - 14 * throwing; turn = 22 - 34 * throwing + 12 * pull; w = weight(t, StoryRenjiEntity.WHIP_TOTAL_TICKS); }
            else { double bearing = BossStrike.bearing(t, StoryRenjiEntity.SWEEP_IMPACT_TICK, StoryRenjiEntity.SWEEP_ARC_DEGREES, 0) / 90; x = -48; y = 20 + 62 * bearing; turn = 26 * bearing; w = weight(t, StoryRenjiEntity.SWEEP_TOTAL_TICKS); }
            w *= (float) now.shown; rightArm.xRot = Mth.lerp(w, rightArm.xRot, (float) Math.toRadians(x)); rightArm.yRot = Mth.lerp(w, rightArm.yRot, (float) Math.toRadians(y)); rightArm.zRot = Mth.lerp(w, rightArm.zRot, 0);
            // The shoulders turn with it, as Minecraft does in its own swing.
            float body = (float) Math.toRadians(turn) * w; this.body.yRot += body; rightArm.z += Mth.sin(body) * 5; rightArm.x = -Mth.cos(body) * 5; leftArm.z -= Mth.sin(body) * 5; leftArm.x = Mth.cos(body) * 5; leftArm.yRot += body; leftArm.xRot -= Math.abs(body);
            jacket.copyFrom(this.body); rightSleeve.copyFrom(rightArm); leftSleeve.copyFrom(leftArm);
        }
        private static float weight(double t, double total) { return (float) (BossStrike.smooth(t / 6) * BossStrike.smooth((total - t) / 8)); }
    }
}
