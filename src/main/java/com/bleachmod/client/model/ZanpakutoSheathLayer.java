package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** One scabbard at the waist for the bound identity, with an empty mouth while held. */
public final class ZanpakutoSheathLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Reference.id("zanpakuto_sheath"), "main");
    private static final ResourceLocation MATERIAL = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private final ModelPart root;
    public ZanpakutoSheathLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ModelPart root) { super(parent); this.root = root; }
    public static LayerDefinition createLayer() {
        var mesh = new MeshDefinition(); var root = mesh.getRoot();
        // Overlapping, tapered segments follow a shallow katana curve instead of a single beam.
        var scabbard = root.addOrReplaceChild("scabbard", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.65F,-.5F,0,1.3F,1,6), PartPose.ZERO);
        var middle = scabbard.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.58F,-.48F,0,1.16F,.96F,5.2F), PartPose.offsetAndRotation(0,0,5.9F,.05236F,0,0));
        middle.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.5F,-.43F,0,1,.86F,4.3F), PartPose.offsetAndRotation(0,0,5.1F,.06981F,0,0));
        var fittings = root.addOrReplaceChild("fittings", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.73F,-.57F,0,1.46F,1.14F,.55F), PartPose.ZERO);
        fittings.addOrReplaceChild("tip_cap", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.54F,-.47F,0,1.08F,.94F,.45F), PartPose.offsetAndRotation(0,-.77F,15.06F,.12217F,0,0));
        root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(0,0).addBox(-.48F,-.48F,-4.6F,.96F,.96F,4.6F), PartPose.ZERO);
        root.addOrReplaceChild("wrap", CubeListBuilder.create().texOffs(0,0).addBox(-.53F,-.53F,-3.9F,1.06F,1.06F,.4F)
                .addBox(-.53F,-.53F,-2.7F,1.06F,1.06F,.4F).addBox(-.53F,-.53F,-1.5F,1.06F,1.06F,.4F), PartPose.ZERO);
        root.addOrReplaceChild("round_guard", CubeListBuilder.create().texOffs(0,0).addBox(-1.25F,-1.25F,-.35F,2.5F,2.5F,.35F), PartPose.ZERO);
        root.addOrReplaceChild("cross_guard", CubeListBuilder.create().texOffs(0,0).addBox(-1.4F,-.35F,-.35F,2.8F,.7F,.35F)
                .addBox(-.35F,-1.4F,-.35F,.7F,2.8F,.35F), PartPose.ZERO);
        root.addOrReplaceChild("square_guard", CubeListBuilder.create().texOffs(0,0)
                .addBox(-1.3F,-1.3F,-.35F,.35F,2.6F,.35F).addBox(.95F,-1.3F,-.35F,.35F,2.6F,.35F)
                .addBox(-.95F,-1.3F,-.35F,1.9F,.35F,.35F).addBox(-.95F,.95F,-.35F,1.9F,.35F,.35F), PartPose.ZERO);
        root.addOrReplaceChild("cane_sheath",CubeListBuilder.create().texOffs(0,0).addBox(-.45F,-.45F,0,.9F,.9F,15),PartPose.ZERO);
        root.addOrReplaceChild("cane_grip",CubeListBuilder.create().texOffs(0,0).addBox(-.4F,-.4F,-4.6F,.8F,.8F,4.6F)
                .addBox(-.4F,-.4F,-5,.7F,.8F,.5F).addBox(.15F,-.4F,-5.4F,.7F,.8F,.5F)
                .addBox(.7F,-.4F,-5.5F,.6F,.8F,.5F).addBox(1.2F,-.4F,-5.2F,.5F,.8F,.6F)
                .addBox(1.5F,-.4F,-4.7F,.5F,.8F,.6F).addBox(1.45F,-.4F,-4.2F,.5F,.8F,.5F),PartPose.ZERO);
        return LayerDefinition.create(mesh,16,16);
    }
    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                 float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive() || com.bleachmod.client.cinematic.SenbonzakuraCinematicClient.hideHeldWeapon(player.getId(), partial)) return;
        com.bleachmod.client.kido.KidoHands.body(pose, buffers, light, player, getParentModel(), partial);
        var motion = ZanpakutoMotion.motion(player); if (motion.previous == 0 || motion.previous < 0) return;
        PlayerCapability.get(player).ifPresent(data -> {
            String id = data.getCharacter().getZanpakutoIdentity();
            if (CharacterData.NOZARASHI.equals(id)) { if (motion.previous == 1) carryBare(pose, buffers, light, player, data); return; }
            boolean ice = CharacterData.HYORINMARU.equals(id), fire = CharacterData.RYUJIN.equals(id);
            boolean sakura = CharacterData.SENBONZAKURA.equals(id);
            boolean benihime=CharacterData.BENIHIME.equals(id);
            pose.pushPose(); getParentModel().body.translateAndRotate(pose);
            // Player-model +X is the character's left: the previous negative sign put it on the right.
            boolean left = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
            pose.translate(left ? .32 : -.32, .68, -.04);
            pose.mulPose(Axis.YP.rotationDegrees(left ? 25 : -25)); pose.mulPose(Axis.XP.rotationDegrees(-26));
            // Increase the approved curved profile by 15%; negative pitch lowers the positive-Z tip.
            pose.scale(.9775F,.9775F,.9775F);
            if(benihime){
                var art=SignatureActionVisuals.benihime(player); // on the blade or in the free hand, the wood is not at the waist
                if(art==null||!com.bleachmod.common.visual.BenihimeChoreography.sheathAway(art,SignatureActionVisuals.age(player,partial)))draw(pose,buffers,light,"cane_sheath",.55F,.38F,.17F);
                if(motion.previous==1)draw(pose,buffers,light,"cane_grip",.78F,.59F,.27F);
                pose.popPose();return;
            }
            draw(pose,buffers,light,"scabbard",sakura ? .353F : ice ? .12F : fire ? .13F : .2F,sakura ? .071F : ice ? .32F : fire ? .08F : .2F,sakura ? .149F : ice ? .38F : fire ? .07F : .22F); // his is dark red, #5A1226
            draw(pose,buffers,light,"fittings",.65F,.53F,.22F);
            var steel = sakura ? SignatureActionVisuals.steel(player) : null; // in the Senka the sword is at the waist while the slot stays drawn
            boolean rests = steel != null && com.bleachmod.common.visual.SteelChoreography.sheathed(steel, SignatureActionVisuals.age(player, partial));
            if (motion.previous == 1 || rests) {
                float p = rests ? 1 : motion.progress(player.tickCount,partial); pose.pushPose(); // Drawn: the grip leaves the mouth with the hand's snap. Sheathed: it seats with a short click.
                pose.translate(0,0,-.18 * com.bleachmod.common.visual.PostureStance.drawOffset(p));
                draw(pose,buffers,light,"grip",sakura ? .55F : ice ? .15F : .18F,sakura ? .36F : ice ? .65F : .16F,sakura ? .66F : ice ? .75F : .16F);
                draw(pose,buffers,light,"wrap",ice ? .88F : .38F,ice ? .94F : .3F,ice ? 1 : .26F);
                draw(pose,buffers,light,sakura ? "square_guard" : ice ? "cross_guard" : "round_guard",.65F,.53F,.22F); pose.popPose();
            }
            pose.popPose();
        });
    }
    /** Zaraki carries no scabbard: the bare katana hangs at the hip, the released cleaver rides on the back. */
    private void carryBare(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerData data) {
        boolean cleaver = !Reference.FORM_SEALED.equals(data.getCharacter().getActiveForm())
                && Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getActiveFormGroup());
        boolean left = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        float side = left ? 1 : -1;
        pose.pushPose(); getParentModel().body.translateAndRotate(pose);
        if (cleaver) {
            // Diagonal across the back, grip above the main-hand shoulder; body space is Y-down and faces -Z.
            pose.translate(0, .5, .2);
            pose.mulPose(Axis.ZP.rotationDegrees(side * 32)); pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(.95F, .95F, .95F);
        } else {
            pose.translate(side * .32, .62, -.04);
            pose.mulPose(Axis.YP.rotationDegrees(side * 25 + 90)); pose.mulPose(Axis.ZP.rotationDegrees(side * 26));
            pose.scale(.7F, .7F, .7F);
        }
        // Undo the model's -45 degree diagonal and hang the blade below the grip.
        pose.mulPose(Axis.ZP.rotationDegrees(45)); pose.translate(0, cleaver ? -.15 : .05, 0);
        var stack = new net.minecraft.world.item.ItemStack(com.bleachmod.init.ModItems.NOZARASHI.get());
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(player, stack,
                net.minecraft.world.item.ItemDisplayContext.NONE, false, pose, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        pose.popPose();
    }
    private void draw(PoseStack pose, MultiBufferSource buffers, int light, String part, float r, float g, float b) {
        root.getChild(part).render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(MATERIAL)),light,OverlayTexture.NO_OVERLAY,r,g,b,1);
    }
}
