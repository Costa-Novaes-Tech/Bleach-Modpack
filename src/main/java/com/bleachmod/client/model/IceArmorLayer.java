package com.bleachmod.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/**
 * The plates, wings and tail of ice of before. Nothing draws them: in the Shikai there is no ice on his body (client.kido.CrescentBody), and that of the Bankai is client.kido.DaigurenBody.
 * They are kept only because a regression test still bakes them.
 */
public final class IceArmorLayer {
    private IceArmorLayer() { }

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
}
