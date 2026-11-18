package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.RyujinSkullPresentation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.HashMap;
import java.util.Map;

/** One world-space smoke rig per caster. No camera-facing overlay or luminous eyes. */
public final class RyujinBankaiSkullModel {
    private static final ResourceLocation GEO=Reference.id("geo/ryujin_bankai_skull.geo.json");
    private static final ResourceLocation TEX=Reference.id("textures/entity/ryujin_bankai_skull.png");
    private static final ResourceLocation ANIM=Reference.id("animations/ryujin_bankai_skull.animation.json");
    private static final Map<Integer,Skull> SCENES=new HashMap<>();
    private static final GeoObjectRenderer<Skull> RENDERER=new GeoObjectRenderer<>(new Model());
    private static final class SkullTypes extends RenderType {
        private SkullTypes(){super("ryujin_skull_types",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,true,()->{},()->{});}
        // A smoke-face mask needs depth only on its non-discarded textured fragments.
        // Unlike near flame overlays, this geometry deliberately hides the sun inside.
        static final RenderType FACE=create("ryujin_skull_mask",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,4096,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(RyujinSolarShader::get))
                        .setTextureState(new TextureStateShard(TEX,false,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    }
    private RyujinBankaiSkullModel(){ }
    public static void remove(int id){SCENES.remove(id);}
    public static void clear(){SCENES.clear();RyujinSkullVolumeRenderer.clear();RyujinSmokeV21Renderer.clear();}

    public static void render(PoseStack pose,Vec3 camera,Vec3 anchor,Vec3 forward,int owner,double tick){
        if(RyujinSmokeV21Renderer.renderBankai(pose,camera,anchor,forward,tick,owner))return;
        if(RyujinSkullVolumeRenderer.render(pose,camera,anchor,forward,owner,tick))return;
        var frame=RyujinSkullPresentation.sample(tick);
        if(frame.opacity()<.001F || anchor.distanceToSqr(camera)>128*128)return;
        var skull=SCENES.computeIfAbsent(owner,id->new Skull());skull.tick=tick;
        // The nearest surface is behind both the solar center (8m) and wall (12..17m).
        Vec3 at=anchor.subtract(forward.scale(26)).add(0,-2,0).subtract(camera);
        var view=new org.joml.Matrix4f(pose.last().pose());
        Vec3 base=anchor.subtract(camera);
        var origin=view.transformPosition(new org.joml.Vector3f((float)base.x,(float)base.y,(float)base.z));
        var up=view.transformDirection(new org.joml.Vector3f(0,1,0)).normalize();
        var side=view.transformDirection(new org.joml.Vector3f((float)forward.z,0,(float)-forward.x)).normalize();
        pose.pushPose();
        pose.translate(at.x,at.y,at.z);
        float yaw=(float)Math.toDegrees(Math.atan2(-forward.x,forward.z));
        pose.mulPose(Axis.YP.rotationDegrees(180-yaw));
        // Perspective compensation: a 24m rig behind the wall was fully hidden by
        // the nearer disk. Widen/deepen the smoke silhouette, preserving its height.
        pose.scale(20,10,16); // Wide smoke silhouette; front is 18m behind the caster.
        pose.translate(-.5,-.51,-.5);
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        // Unlit graphite keeps the smoke readable at night. Black sockets stay black;
        // this material does not add a light or an emissive eye texture.
        RenderType type=SkullTypes.FACE;
        com.mojang.blaze3d.vertex.VertexConsumer out=new AlphaTintVertexConsumer(buffers.getBuffer(type),frame.opacity(),.72F);
        if(tick<com.bleachmod.common.visual.RyujinBankaiTimeline.SKULL_FULL_TICK)
            out=new RyujinSmokeGrowthBuffer(out,origin,up,side,tick);
        RENDERER.render(pose,skull,buffers,type,out,LightTexture.FULL_BRIGHT);
        buffers.endBatch(type);
        pose.popPose();
    }

    private static final class Model extends GeoModel<Skull> {
        @Override public ResourceLocation getModelResource(Skull skull){return GEO;}
        @Override public ResourceLocation getTextureResource(Skull skull){return TEX;}
        @Override public ResourceLocation getAnimationResource(Skull skull){return ANIM;}
        @Override public RenderType getRenderType(Skull skull,ResourceLocation texture){return SkullTypes.FACE;}
        @Override public void setCustomAnimations(Skull skull,long id,AnimationState<Skull> state){
            super.setCustomAnimations(skull,id,state);
            // Same absolute scene clock for reloads, late observers and the solar mask.
            var root=getAnimationProcessor().getBone("skull_root");
            if(root!=null){root.setScaleX(1);root.setScaleY(1);root.setScaleZ(1);}
            var jaw=getAnimationProcessor().getBone("lower_jaw");
            float open=RyujinSkullPresentation.sample(skull.tick).jawOpen();
            var head=getAnimationProcessor().getBone("cranium");
            if(head!=null)head.setPosY(8+24*open);
            if(jaw!=null){
                jaw.setRotX((float)Math.toRadians(-20)*open);
                jaw.setPosY(8-24*open);
            }
        }
    }
    private static final class Skull implements GeoAnimatable {
        private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
        private double tick;
        @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
            controllers.add(new AnimationController<Skull>(this,"skull_bite",0,
                    state->state.setAndContinue(RawAnimation.begin().thenPlay("animation.ryujin.skull_bite"))){
                @Override protected double adjustTick(double requested){super.adjustTick(requested);return Skull.this.tick;}
            });
        }
        @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
        @Override public double getTick(Object object){return tick;}
    }
}
