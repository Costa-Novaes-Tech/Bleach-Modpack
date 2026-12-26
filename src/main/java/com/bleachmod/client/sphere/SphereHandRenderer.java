package com.bleachmod.client.sphere;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.quest.CannonSphere;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** First person: the arms and the orb, placed as drawn (view space, blocks). */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SphereHandRenderer {
    /** One skin unit of the drawn arm, in blocks. */
    private static final float UNIT = .055F;

    private SphereHandRenderer() {}

    /** The drawing was composed 16 pixels above the screen centre; this moves a point back to the same pixels. */
    private static Vector3f at(float x, float y, float z) {
        return new Vector3f(x, y + .028F * z, z);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return;
        boolean using = SphereClient.using(player);
        if (using) {
            event.setCanceled(true);
            if (event.getHand() == player.getUsedItemHand()) held(event, player, player.getUseItem());
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!CannonSphere.isSphere(stack)) return;
        event.setCanceled(true);
        boolean right = (event.getHand() == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        float side = right ? 1 : -1;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, -.6F * event.getEquipProgress(), 0);
        Vector3f orb = at(.46F * side, -.36F, -.95F);
        arm(event, player, at(.8F * side, -1.0F, -.42F), new Vector3f(orb).add(.035F * side, -.19F, .05F), right);
        orb(event, stack, orb, -.42F * side, -.42F, .046F, event.getPackedLight());
        pose.popPose();
    }

    /** Both arms, the orb between them, and its own glow. */
    private static void held(RenderHandEvent event, AbstractClientPlayer player, ItemStack stack) {
        var orbState = SphereClient.ORBS.get(player.getId());
        float force = orbState == null ? 0 : orbState.force(event.getPartialTick());
        int state = force <= 0 ? -1 : orbState.state(force);
        Vector3f orb = at(0, -.40F, -.98F);
        if (state > 0 && !VisualComfort.reducedMotion()) {
            float shake = (SphereClient.ticks & 1) == 0 ? 1 : -1;
            orb.add(.006F * shake, .004F * shake, 0);
        }
        var buffers = (MultiBufferSource.BufferSource) event.getMultiBufferSource();
        float flash = VisualComfort.flash() >= 1 ? 1F : .6F;
        if (force > 0 && state >= 0) SphereDraw.glow(event.getPoseStack(), orb, .57F, (state == 0 ? .5F : .75F) * flash, false);
        arm(event, player, at(.60F, -1.02F, -.5F), at(.215F, -.44F, -.93F), true);
        arm(event, player, at(-.60F, -1.02F, -.5F), at(-.215F, -.44F, -.93F), false);
        orb(event, stack, orb, 0, -.5F, .05F, LightTexture.FULL_BRIGHT);
        buffers.endBatch();
        if (force > 0) SphereDraw.glow(event.getPoseStack(), orb, .29F, (state < 0 ? .12F : state == 0 ? .35F : .7F) * flash, false);
    }

    private static void orb(RenderHandEvent event, ItemStack stack, Vector3f at, float yaw, float pitch, float unit, int light) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.mulPose(Axis.XP.rotation(pitch));
        float scale = unit * 16;
        pose.scale(scale, scale, scale);
        var mc = Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose,
                event.getMultiBufferSource(), mc.level, 0);
        pose.popPose();
    }

    /** The player's own skin arm, from the shoulder to the hand. */
    private static void arm(RenderHandEvent event, AbstractClientPlayer player, Vector3f shoulder, Vector3f hand, boolean right) {
        var renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(player);
        var model = renderer.getModel();
        Vector3f y = new Vector3f(shoulder).sub(hand).normalize();
        Vector3f x = new Vector3f(y).cross(0, 0, 1).normalize();
        Vector3f z = new Vector3f(x).cross(y);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        Matrix3f basis = new Matrix3f(x, y, z);
        pose.mulPoseMatrix(new org.joml.Matrix4f(basis));
        pose.last().normal().mul(basis);
        pose.scale(-UNIT * 16, -UNIT * 16, UNIT * 16);
        // The box of a skin arm runs from -2 to 10 downwards, one unit off its pivot.
        pose.translate((right ? 1F : -1F) / 16, -8.5F / 16, 0);
        var buffer = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        part(right ? model.rightArm : model.leftArm, pose, buffer, event.getPackedLight());
        part(right ? model.rightSleeve : model.leftSleeve, pose, buffer, event.getPackedLight());
        pose.popPose();
    }

    private static void part(ModelPart part, PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light) {
        float x = part.x, y = part.y, z = part.z, rx = part.xRot, ry = part.yRot, rz = part.zRot;
        boolean visible = part.visible;
        part.setPos(0, 0, 0);
        part.setRotation(0, 0, 0);
        part.visible = true;
        part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        part.setPos(x, y, z);
        part.setRotation(rx, ry, rz);
        part.visible = visible;
    }
}
