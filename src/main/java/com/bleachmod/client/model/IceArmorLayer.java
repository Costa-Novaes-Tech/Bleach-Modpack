package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The plates of ice the Shikai of Hyorinmaru leaves on the body, the arms and the legs.
 * The wings, the tail and the flower baked here are the ones the Bankai had before {@code client.kido.DaigurenBody}: nothing draws them any more.
 */
public final class IceArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Reference.id("ice_armor"), "main");
    private static final ResourceLocation TEXTURE = Reference.id("textures/entity/ice_hydra.png");

    private final ModelPart root;

    public IceArmorLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) {
        super(parent);
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Body crystal crest
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-4.6F, 1, -2.7F, 3, 5, 1.2F)
                .addBox(1.5F, 7, -2.8F, 3, 4, 1.3F)
                .addBox(-4, 0, -2.8F, 8, 1.2F, 5.6F), PartPose.ZERO);

        // Arm crystal gauntlet
        root.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(0, 64)
                .addBox(-2.6F, -2.5F, -2.6F, 5.2F, 4, 5.2F)
                .addBox(-2.5F, 5, -2.5F, 5, 3, 5), PartPose.ZERO);

        // Leg greaves
        root.addOrReplaceChild("leg", CubeListBuilder.create().texOffs(0, 84)
                .addBox(-2.4F, 5, -2.7F, 4.8F, 6, 1.2F), PartPose.ZERO);

        // Articulated wing with separate crystal feathers, rather than a solid rectangular sheet.
        var wing=root.addOrReplaceChild("wing",CubeListBuilder.create().texOffs(64,0)
                .addBox(0,-1,0,12,2,2),PartPose.offset(2,0,3));
        var tip=wing.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(64,0)
                .addBox(0,-1,0,14,2,2),PartPose.offsetAndRotation(11,0,0,0,0,-.3F));
        for(int i=0;i<7;i++){
            float length=20-i*1.8F;
            tip.addOrReplaceChild("feather_"+i,CubeListBuilder.create().texOffs(64,32)
                    .addBox(-1,0,-.6F,2,length,1.2F)
                    .texOffs(16,0).addBox(-.5F,length,-.4F,1,3, .8F),
                    PartPose.offsetAndRotation(i*1.9F,0,0,0,0,-.35F-i*.12F));
        }
        var tail=root.addOrReplaceChild("tail",CubeListBuilder.create(),PartPose.offset(0,10,3));
        var joint=tail;
        for(int i=0;i<7;i++){
            float size=3.6F-i*.4F;
            joint=joint.addOrReplaceChild("joint_"+i,CubeListBuilder.create().texOffs(64,32)
                    .addBox(-size/2,0,0,size,size,5)
                    .texOffs(16,0).addBox(-.35F,-2,1,.7F,3,2),PartPose.offset(0,i==0?0:.2F,i==0?0:4));
        }

        // 4-petal floating crystal ice flower
        root.addOrReplaceChild("flower", CubeListBuilder.create().texOffs(16, 0)
                .addBox(-1, -4, 0, 2, 3, 0.8F)
                .addBox(-1, 1, 0, 2, 3, 0.8F)
                .addBox(-4, -1, 0, 3, 2, 0.8F)
                .addBox(1, -1, 0, 3, 2, 0.8F)
                .addBox(-1, -1, -0.4F, 2, 2, 1.6F), PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator()) return;

        PlayerCapability.get(player).ifPresent(d -> {
            if (!CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity())) return;
            String form = d.getCharacter().getActiveForm();
            if (!"shikai".equals(form)) return; // the sealed sword has frost, not plates, and the body of the Bankai is drawn by client.kido.DaigurenBody

            draw(pose, buffers, light, getParentModel().body, root.getChild("body"), 1);
            draw(pose, buffers, light, getParentModel().leftArm, root.getChild("arm"), 1);

            draw(pose, buffers, light, getParentModel().rightArm, root.getChild("arm"), 1);
            draw(pose, buffers, light, getParentModel().leftLeg, root.getChild("leg"), 1);
            draw(pose, buffers, light, getParentModel().rightLeg, root.getChild("leg"), 1);
        });
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, ModelPart anchor, ModelPart part, float mirror) {
        pose.pushPose();
        anchor.translateAndRotate(pose);
        pose.scale(mirror, 1, 1);
        part.render(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 0.8F, 0.95F, 1.0F, 0.9F);
        pose.popPose();
    }
}
