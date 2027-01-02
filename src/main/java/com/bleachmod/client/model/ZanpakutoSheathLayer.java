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

/** One scabbard for the bound identity, at the waist or, for Hyorinmaru, on the back; with an empty mouth while held. */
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
        // Of the Senbonzakura: a long white mouth with a ridge, and a plain end of the same wood as the rest.
        root.addOrReplaceChild("white_mouth", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.74F,-.58F,0,1.48F,1.16F,1.5F).addBox(-.80F,-.64F,1.5F,1.6F,1.28F,.35F), PartPose.ZERO);
        root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(0,0).addBox(-.48F,-.48F,-4.6F,.96F,.96F,4.6F), PartPose.ZERO);
        root.addOrReplaceChild("wrap", CubeListBuilder.create().texOffs(0,0).addBox(-.53F,-.53F,-3.9F,1.06F,1.06F,.4F)
                .addBox(-.53F,-.53F,-2.7F,1.06F,1.06F,.4F).addBox(-.53F,-.53F,-1.5F,1.06F,1.06F,.4F), PartPose.ZERO);
        root.addOrReplaceChild("round_guard", CubeListBuilder.create().texOffs(0,0).addBox(-1.25F,-1.25F,-.35F,2.5F,2.5F,.35F), PartPose.ZERO);
        root.addOrReplaceChild("cross_guard", CubeListBuilder.create().texOffs(0,0).addBox(-1.4F,-.35F,-.35F,2.8F,.7F,.35F)
                .addBox(-.35F,-1.4F,-.35F,.7F,2.8F,.35F), PartPose.ZERO);
        // The long frame of the Senbonzakura, with the bar from the blade to each end and a tooth in two of its four windows, as in the hand.
        root.addOrReplaceChild("square_guard", CubeListBuilder.create().texOffs(0,0)
                .addBox(-1F,-1.55F,-.35F,.26F,3.1F,.35F).addBox(.74F,-1.55F,-.35F,.26F,3.1F,.35F).addBox(-.74F,-1.55F,-.35F,1.48F,.26F,.35F).addBox(-.74F,1.29F,-.35F,1.48F,.26F,.35F)
                .addBox(-.5F,-.5F,-.34F,1,1,.33F).addBox(-.12F,-1.29F,-.33F,.24F,.79F,.31F).addBox(-.12F,.5F,-.33F,.24F,.79F,.31F)
                .addBox(-.74F,-.14F,-.33F,.24F,.28F,.31F).addBox(.5F,-.14F,-.33F,.24F,.28F,.31F).addBox(-.74F,-1.02F,-.33F,.36F,.22F,.31F).addBox(.38F,.8F,-.33F,.36F,.22F,.31F), PartPose.ZERO);
        root.addOrReplaceChild("cane_sheath",CubeListBuilder.create().texOffs(0,0).addBox(-.45F,-.45F,0,.9F,.9F,15),PartPose.ZERO);
        root.addOrReplaceChild("cane_grip",CubeListBuilder.create().texOffs(0,0).addBox(-.4F,-.4F,-4.6F,.8F,.8F,4.6F)
                .addBox(-.4F,-.4F,-5,.7F,.8F,.5F).addBox(.15F,-.4F,-5.4F,.7F,.8F,.5F)
                .addBox(.7F,-.4F,-5.5F,.6F,.8F,.5F).addBox(1.2F,-.4F,-5.2F,.5F,.8F,.6F)
                .addBox(1.5F,-.4F,-4.7F,.5F,.8F,.6F).addBox(1.45F,-.4F,-4.2F,.5F,.8F,.5F),PartPose.ZERO);
        back(root); bandaged(root);
        return LayerDefinition.create(mesh,16,16);
    }
    /** Where the mouth of the scabbard of Hyorinmaru is on the back, in pixels of the trunk, and the way to the tip (right handed). */
    private static final float MOUTH_X = -3.9F, MOUTH_Y = -1.2F, MOUTH_Z = 3.5F, TIP_X = .56F, TIP_Y = .83F, TIP_Z = .03F;
    private static void back(PartDefinition root) {
        // Along +Z from the mouth, 23 pixels with a shallow curve; x is the flat seen from behind, y is out of the back.
        var scabbard = root.addOrReplaceChild("back_scabbard", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.77F,-.55F,0,1.54F,1.1F,7).addBox(-.90F,-.55F,7,1.54F,1.1F,6).addBox(-1.13F,-.53F,13,1.5F,1.06F,6).addBox(-1.45F,-.5F,19,1.4F,1,3.4F), PartPose.ZERO);
        scabbard.addOrReplaceChild("end", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("back_fittings", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.88F,-.66F,0,1.76F,1.32F,.7F).addBox(-1.53F,-.58F,22.4F,1.56F,1.16F,.6F), PartPose.ZERO);
        root.addOrReplaceChild("back_grip", CubeListBuilder.create().texOffs(0,0).addBox(-.55F,-.55F,-6.6F,1.1F,1.1F,6.1F), PartPose.ZERO);
        var diamonds = CubeListBuilder.create().texOffs(0,0).addBox(-.66F,-.66F,-7.2F,1.32F,1.32F,.6F);
        for (int i = 0; i < 3; i++) diamonds.addBox(-.2F,-.6F,-5.6F + 1.9F * i,.4F,1.2F,.8F).addBox(-.4F,-.58F,-5.4F + 1.9F * i,.8F,1.16F,.4F);
        root.addOrReplaceChild("back_diamonds", diamonds, PartPose.ZERO);
        // The guard: a star of four sharp rays.
        root.addOrReplaceChild("back_guard", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.9F,-.9F,-.55F,1.8F,1.8F,.55F)
                .addBox(-1.6F,-.45F,-.5F,3.2F,.9F,.45F).addBox(-.45F,-1.6F,-.5F,.9F,3.2F,.45F)
                .addBox(-2.4F,-.18F,-.45F,4.8F,.36F,.35F).addBox(-.18F,-2.4F,-.45F,.36F,4.8F,.35F), PartPose.ZERO);
        // The band: over the right shoulder and across to the left hip, on the chest and on the back, with its flower clasp.
        float lean = (float) -Math.atan2(TIP_X, TIP_Y);
        root.addOrReplaceChild("band_front", CubeListBuilder.create().texOffs(0,0).addBox(-.7F,0,-.12F,1.4F,13,.24F), PartPose.offsetAndRotation(-3.4F,.2F,-2.35F,0,0,lean));
        root.addOrReplaceChild("band_back", CubeListBuilder.create().texOffs(0,0).addBox(-.7F,0,-.12F,1.4F,13,.24F), PartPose.offsetAndRotation(-3.4F,.2F,2.35F,0,0,lean));
        root.addOrReplaceChild("band_top", CubeListBuilder.create().texOffs(0,0).addBox(-4.1F,-.45F,-2.45F,1.4F,.24F,4.9F), PartPose.ZERO);
        root.addOrReplaceChild("clasp", CubeListBuilder.create().texOffs(0,0)
                .addBox(-.35F,-1.0F,-.3F,.7F,2,.3F).addBox(-1.0F,-.35F,-.3F,2,.7F,.3F).addBox(-.6F,-.6F,-.4F,1.2F,1.2F,.3F), PartPose.offset(-1.9F,2.4F,-2.45F));
    }
    /** Hyorinmaru is carried on the back, higher than he is tall. While the draw breaks the scabbard into chips it is not there. */
    private void carryBack(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ZanpakutoMotion.Motion motion, float partial) {
        float side = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
        pose.pushPose(); getParentModel().body.translateAndRotate(pose);
        if (side < 0) pose.scale(-1, 1, 1);
        draw(pose,buffers,light,"band_front",.247F,.478F,.361F); draw(pose,buffers,light,"band_back",.247F,.478F,.361F); draw(pose,buffers,light,"band_top",.247F,.478F,.361F);
        draw(pose,buffers,light,"clasp",.725F,.60F,.353F);
        double drawn = com.bleachmod.client.kido.FrostArts.draw(player.getId(), partial);
        if (!(drawn >= 4.5 && drawn < 30)) {
            // Armour is a pixel thick: the scabbard rides on top of it.
            float out = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty() ? 0 : .8F;
            var tip = new org.joml.Vector3f(TIP_X, TIP_Y, TIP_Z).normalize();
            var back = new org.joml.Vector3f(0, 0, 1).sub(new org.joml.Vector3f(tip).mul(tip.z)).normalize();
            var flat = new org.joml.Vector3f(back).cross(tip);
            pose.translate(MOUTH_X / 16, MOUTH_Y / 16, (MOUTH_Z + out) / 16);
            var basis = new org.joml.Matrix3f(flat, back, tip);
            pose.mulPoseMatrix(new org.joml.Matrix4f(basis)); pose.last().normal().mul(basis);
            draw(pose,buffers,light,"back_scabbard",.184F,.416F,.40F);
            draw(pose,buffers,light,"back_fittings",.725F,.60F,.353F);
            boolean rests = com.bleachmod.client.kido.FrostHands.sheathed(player);
            if (motion.previous == 1 || rests) {
                float p = rests ? 1 : motion.progress(player.tickCount, partial);
                pose.translate(0, 0, -.18 * com.bleachmod.common.visual.PostureStance.drawOffset(p));
                draw(pose,buffers,light,"back_grip",.184F,.42F,.40F);
                draw(pose,buffers,light,"back_diamonds",.725F,.60F,.353F);
                draw(pose,buffers,light,"back_guard",.725F,.60F,.353F);
            }
        }
        pose.popPose();
    }
    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                 float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive() || com.bleachmod.client.cinematic.SenbonzakuraCinematicClient.hideHeldWeapon(player.getId(), partial)) return;
        com.bleachmod.client.kido.KidoHands.body(pose, buffers, light, player, getParentModel(), partial);
        var motion = ZanpakutoMotion.motion(player); if (motion.previous == 0 || motion.previous < 0) return;
        PlayerCapability.get(player).ifPresent(data -> {
            String id = data.getCharacter().getZanpakutoIdentity();
            if (CharacterData.NOZARASHI.equals(id)) { carryBrute(pose, buffers, light, player, data, motion, partial); return; }
            if (CharacterData.HYORINMARU.equals(id)) { carryBack(pose, buffers, light, player, motion, partial); return; }
            boolean fire = CharacterData.RYUJIN.equals(id);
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
            // His are lilac with a white mouth, pale gold and lilac cloth, as in the hand.
            draw(pose,buffers,light,"scabbard",sakura ? .82F : fire ? .486F : .2F,sakura ? .73F : fire ? .259F : .2F,sakura ? .96F : fire ? .192F : .22F);
            if (sakura) draw(pose,buffers,light,"white_mouth",.95F,.95F,.97F);
            else draw(pose,buffers,light,"fittings",fire ? .557F : .65F,fire ? .482F : .53F,fire ? .243F : .22F);
            var steel = sakura ? SignatureActionVisuals.steel(player) : null; // in the Senka the sword is at the waist while the slot stays drawn
            boolean rests = steel != null && com.bleachmod.common.visual.SteelChoreography.sheathed(steel, SignatureActionVisuals.age(player, partial)) || fire && com.bleachmod.client.kido.RyujinHands.sheathed(player);
            if (motion.previous == 1 || rests) {
                float p = rests ? 1 : motion.progress(player.tickCount,partial); pose.pushPose(); // Drawn: the grip leaves the mouth with the hand's snap. Sheathed: it seats with a short click.
                pose.translate(0,0,-.18 * com.bleachmod.common.visual.PostureStance.drawOffset(p));
                draw(pose,buffers,light,"grip",sakura ? .82F : fire ? .263F : .18F,sakura ? .74F : fire ? .161F : .16F,sakura ? .95F : fire ? .42F : .16F);
                draw(pose,buffers,light,"wrap",sakura ? .76F : fire ? .725F : .38F,sakura ? .71F : fire ? .639F : .3F,sakura ? .50F : fire ? .353F : .26F);
                draw(pose,buffers,light,sakura ? "square_guard" : "round_guard",sakura ? .80F : fire ? .557F : .65F,sakura ? .75F : fire ? .482F : .53F,sakura ? .54F : fire ? .243F : .22F); pose.popPose();
            }
            pose.popPose();
        });
    }
    private static final ResourceLocation BANDAGE = Reference.id("textures/entity/nozarashi_scabbard.png");
    /** Where the scabbard of Zaraki is on the left hip, in pixels of the trunk, and the way to its tip (104, 105, 113): nearly flat, far behind him. */
    private static final float HIP_X = 4.9F, HIP_Y = 11.2F, HIP_Z = -1.6F, END_X = .30F, END_Y = .30F, END_Z = .86F;
    private static void bandaged(PartDefinition root) {
        // Along +Z from the mouth; x is the width of the blade. White cloth wound over the wood, and the same cloth on the grip.
        root.addOrReplaceChild("nozarashi_scabbard", CubeListBuilder.create().texOffs(0,0).addBox(-.87F,-.57F,.7F,1.74F,1.14F,4.9F).addBox(-.76F,-.56F,5.5F,1.74F,1.12F,5.5F).addBox(-.56F,-.54F,10.9F,1.74F,1.08F,5.5F).addBox(-.23F,-.5F,16.3F,1.66F,1,4.7F), PartPose.ZERO);
        root.addOrReplaceChild("nozarashi_wood", CubeListBuilder.create().texOffs(0,0).addBox(-.96F,-.66F,0,1.92F,1.32F,.8F).addBox(-.16F,-.44F,20.8F,1.5F,.88F,.5F), PartPose.ZERO);
        root.addOrReplaceChild("nozarashi_grip", CubeListBuilder.create().texOffs(0,0).addBox(-.57F,-.57F,-11,1.14F,1.14F,8).addBox(-.66F,-.66F,-11.5F,1.32F,1.32F,.6F).addBox(-.1F,-.16F,-13,.34F,.32F,1.6F).addBox(.1F,-.15F,-14.6F,.34F,.3F,1.7F), PartPose.ZERO);
        var guard = CubeListBuilder.create().texOffs(0,0); float[][] fuse = {{-3.1F,.55F,.78F},{-2.55F,.65F,1.15F},{-1.9F,.74F,1.43F},{-1.16F,.64F,1.15F},{-.52F,.52F,.78F}}; for (var f : fuse) guard.addBox(-f[2],-f[2]*.8F,f[0],f[2]*2,f[2]*1.6F,f[1]); root.addOrReplaceChild("nozarashi_guard", guard, PartPose.ZERO);
    }
    /** A bandaged scabbard, empty while he fights, also with the Shikai in his hand; the Bankai has none. The released cleaver rides on the back. */
    private void carryBrute(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerData data, ZanpakutoMotion.Motion motion, float partial) {
        boolean zanpakuto = Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getActiveFormGroup()), released = zanpakuto && !Reference.FORM_SEALED.equals(data.getCharacter().getActiveForm());
        if (released && motion.previous == 1) carryBare(pose, buffers, light, player); if (zanpakuto && Reference.FORM_BANKAI.equals(data.getCharacter().getActiveForm())) return;
        pose.pushPose(); getParentModel().body.translateAndRotate(pose); if (player.getMainArm() != net.minecraft.world.entity.HumanoidArm.RIGHT) pose.scale(-1, 1, 1);
        var tip = new org.joml.Vector3f(END_X, END_Y, END_Z).normalize(); var wide = new org.joml.Vector3f(0, 1, -.3F); wide.sub(new org.joml.Vector3f(tip).mul(wide.dot(tip))).normalize(); var flat = new org.joml.Vector3f(tip).cross(wide);
        pose.translate(HIP_X / 16, HIP_Y / 16, HIP_Z / 16); var basis = new org.joml.Matrix3f(wide, flat, tip); pose.mulPoseMatrix(new org.joml.Matrix4f(basis)); pose.last().normal().mul(basis);
        draw(pose,buffers,light,BANDAGE,"nozarashi_scabbard",1,1,1); draw(pose,buffers,light,"nozarashi_wood",.353F,.227F,.141F);
        if (motion.previous == 1 && !released) { pose.translate(0, 0, -.18 * com.bleachmod.common.visual.PostureStance.drawOffset(motion.progress(player.tickCount, partial))); draw(pose,buffers,light,BANDAGE,"nozarashi_grip",1,1,1); draw(pose,buffers,light,"nozarashi_guard",.627F,.541F,.314F); }
        pose.popPose();
    }
    private void carryBare(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        float side = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
        pose.pushPose(); getParentModel().body.translateAndRotate(pose);
        // Diagonal across the back, grip above the main-hand shoulder; body space is Y-down and faces -Z.
        pose.translate(0, .5, .2);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 32)); pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(.95F, .95F, .95F);
        // Undo the model's -45 degree diagonal and hang the blade below the grip.
        pose.mulPose(Axis.ZP.rotationDegrees(45)); pose.translate(0, -.15, 0);
        var stack = new net.minecraft.world.item.ItemStack(com.bleachmod.init.ModItems.NOZARASHI.get());
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(player, stack,
                net.minecraft.world.item.ItemDisplayContext.NONE, false, pose, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        pose.popPose();
    }
    private void draw(PoseStack pose, MultiBufferSource buffers, int light, String part, float r, float g, float b) { draw(pose, buffers, light, MATERIAL, part, r, g, b); }
    private void draw(PoseStack pose, MultiBufferSource buffers, int light, ResourceLocation material, String part, float r, float g, float b) {
        root.getChild(part).render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(material)),light,OverlayTexture.NO_OVERLAY,r,g,b,1);
    }
}
