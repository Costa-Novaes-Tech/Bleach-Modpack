package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.kido.NozarashiArts;
import com.bleachmod.common.data.*;
import com.bleachmod.common.visual.NozarashiSealedChoreography;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector3f;

/**
 * The eyepatch of Zaraki, over the skin of whoever is bound to Nozarashi, sealed and in its Shikai (A-6): on the right eye of everybody, also of who is left handed. It goes to the hand that takes it, and flies away.
 * Black with a golden border (ch. 112); inside, mouths and eyes (113).
 */
public final class EyepatchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation PICTURE = Reference.id("textures/entity/nozarashi_eyepatch.png");
    private final ModelPart face;
    public EyepatchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent); var mesh = new MeshDefinition(); // just over the second layer of the skin; the picture has two dots for each pixel of it
        mesh.getRoot().addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(.56F)), PartPose.ZERO); face = LayerDefinition.create(mesh, 32, 32).bakeRoot().getChild("face");
    }
    /** Bound to it, and it is with him, in the hand or put away; the Bankai wears none (669). */
    public static boolean worn(AbstractClientPlayer p) {
        return !p.isInvisible() && !p.isSpectator() && p.isAlive() && !NozarashiArts.hidden(p.getId()) && PlayerCapability.get(p).map(d -> CharacterData.NOZARASHI.equals(d.getCharacter().getZanpakutoIdentity()) && d.getCharacter().getCarryState() > 0 && !Reference.FORM_BANKAI.equals(d.getCharacter().getActiveForm())).orElse(false);
    }
    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (!worn(p)) return;
        if (NozarashiArts.onFace(p.getId(), partial)) { pose.pushPose(); getParentModel().head.translateAndRotate(pose); face.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PICTURE)), light, OverlayTexture.NO_OVERLAY); pose.popPose(); return; }
        var now = NozarashiSealedVisuals.now(p, partial); if (now == null || !NozarashiSealedChoreography.holding(now.kind(), now.age())) return;
        boolean right = p.getMainArm() == HumanoidArm.LEFT; pose.pushPose(); (right ? getParentModel().rightArm : getParentModel().leftArm).translateAndRotate(pose);
        pose.translate((right ? -1 : 1) * ("slim".equals(p.getModelName()) ? .5F : 1) / 16, 12.6F / 16, -.5F / 16); pose.mulPose(Axis.XP.rotation(1.9F)); loose(pose, buffers, light, 1 / 16F); pose.popPose();
    }

    /** In the hand, seen from inside: between the fingers, with its inner side to the eye. */
    public static void inHand(PoseStack pose, MultiBufferSource buffers, Vector3f hand, Vector3f along, int light) {
        pose.pushPose(); pose.translate(hand.x + along.x * .17F, hand.y + along.y * .17F, hand.z + along.z * .17F + .07F); pose.mulPose(Axis.ZP.rotation(-.45F)); pose.mulPose(Axis.XP.rotation(-.35F)); loose(pose, buffers, light, .05F); pose.popPose();
    }
    /** Thrown away: {@code pose} is the world seen from the camera, moved to where it is. */
    public static void flying(PoseStack pose, MultiBufferSource buffers, float turn, float size, int light) { pose.mulPose(Axis.YP.rotation(turn * .9F)); pose.mulPose(Axis.XP.rotation(turn * .6F)); loose(pose, buffers, light, size / 16F); }

    /** The eyepatch by itself, its middle here and its inner side to +z; {@code unit}: one pixel of the skin. */
    private static void loose(PoseStack pose, MultiBufferSource buffers, int light, float unit) {
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(PICTURE)); pose.pushPose(); pose.scale(unit, unit, unit);
        quad(out, pose, -1.7F, -1.3F, 1.7F, 1.3F, .08F, 0, 36, 12, 45, light, 1); quad(out, pose, -1.7F, -1.3F, 1.7F, 1.3F, -.08F, 16, 36, 28, 45, light, -1);
        for (float[] s : new float[][]{{1.6F, .6F, 4.6F, 1}, {4.3F, .9F, 6.4F, 1.7F}, {-3.6F, .8F, -1.6F, 1.2F}}) quad(out, pose, s[0], s[1], s[2], s[3], 0, 0, 48, 12, 50, light, 1);
        pose.popPose();
    }
    private static void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int light, float side) {
        var at = pose.last().pose(); var n = pose.last().normal();
        for (int k = 0; k < 4; k++) { boolean right = k == 1 || k == 2, top = k > 1; out.vertex(at, right ? x1 : x0, top ? y1 : y0, z).color(255, 255, 255, 255).uv((right ? u1 : u0) / 64, (top ? v0 : v1) / 64).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, side).endVertex(); }
    }
}
