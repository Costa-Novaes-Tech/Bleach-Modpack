package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.RyujinBankaiPresentation;
import com.bleachmod.common.visual.RyujinSealFlow;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;

/** Camera-facing cross sections keep each strip's length aligned with its actual path. */
public final class RyujinFlowRenderer {
    private static final ResourceLocation FLOW_TEXTURE=texture("ryujin_seal_flow"), EYE_TEXTURE=texture("ryujin_eye_flame"),
            FIRE_TEXTURE=texture("ryujin_fire_sheet"), EYE_CROWN_TEXTURE=texture("ryujin_eye_crown"),
            FAR_FIRE_TEXTURE=texture("ryujin_far_flame_sheet"), SMOKE_TEXTURE=texture("ryujin_backdrop_smoke");
    private static final class Types extends RenderType {
        private Types(){super("ryujin_flow_types",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,true,()->{},()->{});}
        private static final TransparencyStateShard HEAT_BLEND=new TransparencyStateShard("ryujin_heat_add",()->{
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE,
                    GlStateManager.SourceFactor.ZERO,GlStateManager.DestFactor.ONE);
        },()->{RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();});
        static final RenderType NEAR_FIRE=create("ryujin_near_fire",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,4096,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::flameOverlay))
                        .setTextureState(new TextureStateShard(FIRE_TEXTURE,false,false))
                        .setTransparencyState(HEAT_BLEND).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType FLOW=create("ryujin_seal_flow",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,1536,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::flameOverlay))
                        .setTextureState(new TextureStateShard(FLOW_TEXTURE,false,false))
                        .setTransparencyState(HEAT_BLEND).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType EYE=create("ryujin_eye_flame",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::get))
                        .setTextureState(new TextureStateShard(EYE_TEXTURE,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType FIRE=create("ryujin_authored_fire",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,4096,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::get))
                        .setTextureState(new TextureStateShard(FIRE_TEXTURE,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType EYE_CROWN=flameType("ryujin_eye_crown",256);
        static final RenderType FAR_FIRE=flameType("ryujin_far_flame_sheet",4096);
        static final RenderType SMOKE=create("ryujin_backdrop_smoke",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,512,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getRendertypeEntityTranslucentShader))
                        .setTextureState(new TextureStateShard(SMOKE_TEXTURE,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType THROAT=create("ryujin_smoke_cavity",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1024,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType VEIL=create("ryujin_curved_skull_smoke",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,2048,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::get))
                        .setTextureState(new TextureStateShard(SMOKE_TEXTURE,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private static RenderType flameType(String name,int size){
            return create(name,DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,size,false,true,
                    CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::get))
                            .setTextureState(new TextureStateShard(texture(name),false,false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        }
    }
    private RyujinFlowRenderer(){ }
    private static ResourceLocation texture(String name){return Reference.id("textures/effect/"+name+".png");}
    private static RenderType compatible(RenderType nativeType,ResourceLocation texture,boolean pack){
        return pack?RenderType.entityTranslucentEmissive(texture):nativeType;
    }
    public static RenderType eyeType(){return compatible(Types.EYE,EYE_TEXTURE,RyujinSolarShader.shaderPackActive());}
    public static RenderType eyeTrailType(){return compatible(Types.FLOW,FLOW_TEXTURE,RyujinSolarShader.shaderPackActive());}
    public static RenderType flowType(){return compatible(Types.FLOW,FLOW_TEXTURE,RyujinSolarShader.usePackMaterial());}
    public static RenderType fireType(){return compatible(Types.FIRE,FIRE_TEXTURE,RyujinSolarShader.usePackMaterial());}
    public static RenderType nearFireType(){return Types.NEAR_FIRE;}
    static RenderType nativeEyeCrownType(){return Types.EYE_CROWN;}
    public static RenderType eyeCrownType(){return compatible(Types.EYE_CROWN,EYE_CROWN_TEXTURE,RyujinSolarShader.shaderPackActive());}
    public static RenderType farFireType(){return compatible(Types.FAR_FIRE,FAR_FIRE_TEXTURE,RyujinSolarShader.usePackMaterial());}
    public static RenderType smokeType(){return RyujinSolarShader.usePackMaterial()?RenderType.entityTranslucent(SMOKE_TEXTURE):Types.SMOKE;}
    public static int skullVeil(PoseStack pose,Vec3 camera,Vec3 anchor,Vec3 forward,double tick,int owner){
        var quads=com.bleachmod.common.visual.RyujinSkullVeil.sample(anchor,forward,tick,
                com.bleachmod.client.ClientVisualConfig.RYUJIN_FIRE_DETAIL.get(),owner);
        if(quads.isEmpty())return 0;
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();var out=buffers.getBuffer(Types.VEIL);
        for(var q:quads){
            float u=q.band()/4F,v=Math.floorMod((int)(tick/7)+q.band()*3,8)/8F;
            veilVertex(out,pose,camera,q.a(),u,v+(1-q.from())*.125F,q.alphaFrom());
            veilVertex(out,pose,camera,q.b(),u+.25F,v+(1-q.from())*.125F,q.alphaFrom());
            veilVertex(out,pose,camera,q.c(),u+.25F,v+(1-q.to())*.125F,q.alphaTo());
            veilVertex(out,pose,camera,q.d(),u,v+(1-q.to())*.125F,q.alphaTo());
        }
        buffers.endBatch(Types.VEIL);return quads.size();
    }
    private static void veilVertex(VertexConsumer out,PoseStack pose,Vec3 camera,Vec3 point,float u,float v,int alpha){
        Vec3 p=point.subtract(camera);
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z).color(115,113,119,alpha).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
    }
    /** Soft world-space cavity under the moving smoke, with no opaque rectangle or depth writes. */
    public static int smokeCavity(PoseStack pose,Vec3 camera,Vec3 anchor,Vec3 forward,double tick){
        var skull=com.bleachmod.common.visual.RyujinSkullPresentation.sample(tick);
        double power=skull.opacity()*(.65+.35*skull.jawOpen());if(power<.001)return 0;
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();var type=Types.THROAT;var out=buffers.getBuffer(type);
        Vec3 center=anchor.subtract(forward.scale(25)).add(0,10,0).subtract(camera);
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        for(int ring=0;ring<2;ring++)for(int sector=0;sector<8;sector++){
            double inner=ring*.5,outer=(ring+1)*.5,a=sector*Math.PI/4,b=(sector+1)*Math.PI/4;
            int ai=(int)((ring==0?185:100)*power),ao=ring==0?(int)(100*power):0;
            cavityVertex(out,pose,center,side,a,inner,skull.jawOpen(),ai);
            cavityVertex(out,pose,center,side,b,inner,skull.jawOpen(),ai);
            cavityVertex(out,pose,center,side,b,outer,skull.jawOpen(),ao);
            cavityVertex(out,pose,center,side,a,outer,skull.jawOpen(),ao);
        }
        buffers.endBatch(type);return 16;
    }
    private static void cavityVertex(VertexConsumer out,PoseStack pose,Vec3 center,Vec3 side,double angle,double r,double open,int alpha){
        Vec3 p=center.add(side.scale(Math.cos(angle)*r*20)).add(0,Math.sin(angle)*r*(6+15*open),0);
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z).color(9,8,8,alpha).endVertex();
    }
    public static int smokeRibbons(PoseStack pose,Vec3 camera,Vec3 anchor,Vec3 forward,double tick){
        var ribbons=com.bleachmod.common.visual.RyujinSkullSmoke.sample(anchor,forward,tick,
                com.bleachmod.client.ClientVisualConfig.RYUJIN_FIRE_DETAIL.get());
        if(ribbons.isEmpty())return 0;
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();var type=smokeType();var out=buffers.getBuffer(type);
        ribbons.sort(Comparator.comparingDouble((com.bleachmod.common.visual.RyujinSkullSmoke.Ribbon r)->r.from().lerp(r.to(),.5).distanceToSqr(camera)).reversed());
        for(var r:ribbons){
            Vec3 tangent=r.to().subtract(r.from());
            Vec3 w=width(tangent,camera.subtract(r.from().lerp(r.to(),.5))).scale(r.width()*.5);
            // Overlap neighboring sheets slightly, eliminating hard segment joints.
            Vec3 extension=tangent.normalize().scale(.35),a=r.from().subtract(extension),b=r.to().add(extension);
            float u0=Math.floorMod(r.seed(),4)/4F,u1=u0+.25F;
            float v0=Math.floorMod((int)(tick/5)+r.seed(),8)/8F,v1=v0+.125F;
            smokeVertex(out,pose,camera,a.subtract(w),u0,v1,r.alpha());
            smokeVertex(out,pose,camera,a.add(w),u1,v1,r.alpha());
            smokeVertex(out,pose,camera,b.add(w),u1,v0,r.alpha());
            smokeVertex(out,pose,camera,b.subtract(w),u0,v0,r.alpha());
        }
        buffers.endBatch(type);return ribbons.size();
    }
    private static void smokeVertex(VertexConsumer out,PoseStack pose,Vec3 camera,Vec3 point,float u,float v,int alpha){
        Vec3 p=point.subtract(camera);
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z).color(150,150,150,alpha).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
    }
    public static int render(PoseStack pose,Vec3 camera,Vec3 anchor,Vec3 forward,double phase,double tick,RyujinBankaiPresentation.Blade blade){
        var strips=RyujinSealFlow.sample(anchor,forward,phase,tick,blade);
        if(strips.isEmpty())return 0;
        strips.sort(Comparator.comparingDouble((RyujinSealFlow.Strip s)->s.start().lerp(s.end(),.5).distanceToSqr(camera)).reversed());
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        var type=flowType();
        var out=buffers.getBuffer(type);
        for(var strip:strips){
            Vec3 a=strip.start(),b=strip.end();
            Vec3 wa=width(strip.startTangent(),camera.subtract(a)).scale(strip.startWidth()*.5);
            Vec3 wb=width(strip.endTangent(),camera.subtract(b)).scale(strip.endWidth()*.5);
            vertex(out,pose,camera,a.subtract(wa),0,0,strip);vertex(out,pose,camera,a.add(wa),1,0,strip);
            vertex(out,pose,camera,b.add(wb),1,1,strip);vertex(out,pose,camera,b.subtract(wb),0,1,strip);
        }
        buffers.endBatch(type);
        return strips.size();
    }
    private static Vec3 width(Vec3 tangent,Vec3 view){
        Vec3 width=tangent.cross(view).normalize();
        if(width.lengthSqr()<.01)width=tangent.cross(new Vec3(0,1,0)).normalize();
        return width.lengthSqr()<.01?new Vec3(1,0,0):width;
    }
    private static void vertex(VertexConsumer out,PoseStack pose,Vec3 camera,Vec3 point,float u,float v,RyujinSealFlow.Strip strip){
        Vec3 p=point.subtract(camera);
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z)
                .color(255,(int)(175+65*strip.pulse()),(int)(70+85*strip.pulse()),strip.alpha()).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
    }
}
