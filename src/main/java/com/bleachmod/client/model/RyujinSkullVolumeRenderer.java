package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.RyujinSkullMesh;
import com.bleachmod.common.visual.RyujinSkullPresentation;
import com.bleachmod.common.visual.RyujinSkullFlow;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Native Blockbench free mesh, independent of GeckoLib's cube-only baked model.
 * The existing scene clock still owns the motion; no entity/gameplay is moved. */
public final class RyujinSkullVolumeRenderer {
    private static final ResourceLocation OBJ=Reference.id("models/effect/ryujin_skull_volume.obj");
    private static final ResourceLocation TEX=Reference.id("textures/entity/ryujin_bankai_skull.png");
    private static RyujinSkullMesh mesh;
    private static boolean attempted;
    private static int renderedTriangles;
    private static final class Types extends RenderType {
        private Types(){super("ryujin_volume_types",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.TRIANGLES,256,false,true,()->{},()->{});}
        static final RenderType FACE=create("ryujin_skull_volume",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.TRIANGLES,262144,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSkullMaterial::get))
                        .setTextureState(new TextureStateShard(TEX,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                        .setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType REAR=create("ryujin_skull_faint_rear",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.TRIANGLES,131072,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::get))
                        .setTextureState(new TextureStateShard(TEX,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType CAVITY=create("ryujin_skull_concave_throat",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.TRIANGLES,32768,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
    private RyujinSkullVolumeRenderer(){ }
    public static void beginFrame(){renderedTriangles=0;}
    public static int triangleCount(){return renderedTriangles;}
    public static void clear(){mesh=null;attempted=false;}
    public static boolean available(){
        if(Boolean.getBoolean("bleachmod.ryujinLegacySkull"))return false;
        if(!attempted){
            attempted=true;
            try(var input=Minecraft.getInstance().getResourceManager().getResourceOrThrow(OBJ).open()){
                mesh=RyujinSkullMesh.read(new InputStreamReader(input,StandardCharsets.UTF_8));
                LogUtils.getLogger().info("Ryujin native skull mesh ready: {} triangles",mesh.triangles().size());
            }catch(IOException|RuntimeException failure){LogUtils.getLogger().warn("Ryujin volume unavailable; retaining v18 smoke rig",failure);}
        }
        return mesh!=null;
    }
    public static boolean render(PoseStack pose,Vec3 camera,Vec3 anchor,Vec3 forward,int owner,double tick){
        if(!available())return false;
        var current=mesh;if(current==null)return false;
        var frame=RyujinSkullPresentation.sample(tick);
        if(frame.opacity()<.001||anchor.distanceToSqr(camera)>128*128)return true;
        renderedTriangles+=current.triangles().size();
        double open=frame.jawOpen(),lift=current.jawLift(open);
        var flow=RyujinSkullFlow.sample(tick,owner,RyujinSkullFlow.enabled()&&RyujinSkullMaterial.ready());
        Vec3 at=anchor.subtract(forward.scale(26)).add(0,-2,0).subtract(camera);
        pose.pushPose();pose.translate(at.x,at.y,at.z);
        float yaw=(float)Math.toDegrees(Math.atan2(-forward.x,forward.z));
        pose.mulPose(Axis.YP.rotationDegrees(180-yaw));pose.scale(1.25F,.625F,1);
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        var cavity=buffers.getBuffer(Types.CAVITY);
        for(var t:current.triangles())if(t.part().equals("throat"))
            for(var v:new RyujinSkullMesh.Vertex[]{t.a(),t.b(),t.c()}){
                Vec3 p=RyujinSkullMesh.pose(t.part(),v.at(),open,lift);
                double depth=Math.max(0,Math.min(1,v.at().z/24));
                // A transparent outer lip yields to the irregular face silhouette.
                // The near-black end cap remains dense, with actual recessed depth.
                double density=com.bleachmod.common.visual.RyujinBankaiTimeline.smooth((depth-.15)/.75);
                int alpha=(int)(frame.opacity()*250*density);
                cavity.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z).color(7,6,7,alpha).endVertex();
            }
        buffers.endBatch(Types.CAVITY);
        // Rear first; the solid textured face writes depth only on surviving alpha.
        // Every camera sees the same shell, mouth pose and absorption of the disk.
        for(int pass=0;pass<2;pass++){
          var type=pass==0?Types.REAR:Types.FACE;var out=buffers.getBuffer(type);
          for(var t:current.triangles()){
            if(t.part().equals("throat"))continue;
            boolean back=t.part().equals("cranium_rear")||t.part().equals("lower_jaw_depth");
            if(back!=(pass==0))continue;
            vertex(out,pose,t.part(),t.a(),frame,tick,open,lift,back,flow);
            vertex(out,pose,t.part(),t.b(),frame,tick,open,lift,back,flow);
            vertex(out,pose,t.part(),t.c(),frame,tick,open,lift,back,flow);
          }
          if(pass==1)RyujinSkullMaterial.configure(tick,owner,flow.strength());
          buffers.endBatch(type);
        }
        pose.popPose();return true;
    }
    private static void vertex(VertexConsumer out,PoseStack pose,String part,RyujinSkullMesh.Vertex v,
                               RyujinSkullPresentation.Frame frame,double tick,double open,double lift,boolean back,RyujinSkullFlow.Frame flow){
        Vec3 source=back?v.at():RyujinSkullFlow.deform(v.at(),v.u(),v.v(),v.smokeMask(),flow);
        Vec3 p=RyujinSkullMesh.pose(part,source,open,lift);
        float density=RyujinSkullPresentation.reveal(tick,p.y*.625-2,-p.x*1.25);
        // Small deterministic relief response, with a night floor. This is material
        // shading, not a claim of physical shadow casting or extra Shimmer lights.
        double facing=Math.abs(v.normal().z),tint=back?.30:.58+.16*facing;
        double rim=back?0:.08*Math.max(0,1-Math.abs(p.y-17)/15)*Math.max(0,-v.normal().z);
        int r=(int)(255*Math.min(1,tint+rim)),g=(int)(255*tint),b=(int)(255*(tint-rim*.3));
        double fade=1;
        if(back){
            double y=part.equals("cranium_rear")?(v.at().y-26)/16:(v.at().y-3)/7;
            fade=Math.max(0,1-y*y)*Math.max(.08,1-Math.abs(v.at().x)/29);
        }
        float alpha=(float)(frame.opacity()*density*(back?.28F:1)*fade);
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z).color(r,g,b,(int)(255*alpha))
                .uv(v.u(),v.v()).overlayCoords(back?0:Math.round(v.smokeMask()*255),0).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(),(float)v.normal().x,(float)v.normal().y,(float)v.normal().z).endVertex();
    }
}
