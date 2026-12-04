package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.model.BenihimeMarionetteAnimatable;
import com.bleachmod.client.model.BenihimeMarionetteRenderer;
import com.bleachmod.common.network.s2c.BenihimeFrameS2C;
import com.bleachmod.common.visual.BenihimeGeometry;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.bleachmod.common.network.s2c.BenihimeFrameS2C.*;

@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class BenihimeRenderer {
    private static final double DISMISS_DURATION_TICKS = 50.0; // 2.5s matching animation.benihime.dismiss

    private static final class Types extends RenderType {
        private Types(){super("benihime_unused",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,8192,false,true,()->{},()->{});}
        static final RenderType THREAD=create("benihime_threads",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,4096,false,true,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setOutputState(PARTICLES_TARGET).createCompositeState(false));
    }
    private record Key(int owner,int kind){ }
    private record Frame(BenihimeFrameS2C packet,long until){ }
    private static final class Pose {
        com.bleachmod.common.visual.BenihimeFollowMotion.Pose follow;
        final BenihimeMarionetteAnimatable animatable = new BenihimeMarionetteAnimatable();
        double time;
        double clipStart;
        double animPhase;
        double smoothedSpeed;
        double crawlHoldUntil;
        double smoothCamBack;
        double smoothCamSide;
        Vec3 lastRenderedAnchor;
        String activeClip = BenihimeMarionetteAnimatable.CLIP_IDLE;
        int lastVariant = 0;

        Pose(Vec3 p, float yaw, double t) {
            follow = new com.bleachmod.common.visual.BenihimeFollowMotion.Pose(p, yaw);
            time = t;
            clipStart = t;
            animPhase = 0.0;
            smoothedSpeed = 0.0;
            crawlHoldUntil = 0.0;
            smoothCamBack = 0.0;
            smoothCamSide = 0.0;
            lastRenderedAnchor = p;
            animatable.setClip(BenihimeMarionetteAnimatable.CLIP_IDLE);
        }
    }
    private static final class Dismissing {
        final Vec3 anchor;
        final Vec3 forward;
        final double startTick;
        final BenihimeMarionetteAnimatable animatable;

        Dismissing(Vec3 anchor, Vec3 forward, double startTick, BenihimeMarionetteAnimatable animatable) {
            this.anchor = anchor;
            this.forward = forward;
            this.startTick = startTick;
            this.animatable = animatable;
            this.animatable.triggerClip(BenihimeMarionetteAnimatable.CLIP_DISMISS);
        }
    }

    private static final Map<Integer,Pose> POSES=new HashMap<>();
    private static final Map<Integer,Dismissing> DISMISSING=new HashMap<>();
    private static final Map<Key,Frame> FRAMES=new LinkedHashMap<>();

    private BenihimeRenderer(){ }

    public static void clearImmediate() {
        FRAMES.clear();
        POSES.clear();
        DISMISSING.clear();
    }

    public static void beginFollowing(int owner, Vec3 anchor, Vec3 forward){
        var level=Minecraft.getInstance().level;if(level==null)return;
        float yaw=(float)Math.toDegrees(Math.atan2(-forward.x,forward.z));
        DISMISSING.remove(owner);
        POSES.put(owner,new Pose(anchor,yaw,level.getGameTime()));
    }

    public static void accept(BenihimeFrameS2C m){
        var level=Minecraft.getInstance().level;if(level==null || !m.valid())return;
        if(m.kind()==CLEAR){
            FRAMES.keySet().removeIf(k->k.owner==m.owner());
            var pose=POSES.remove(m.owner());
            if(pose!=null){
                DISMISSING.put(m.owner(),new Dismissing(pose.follow.anchor(),pose.follow.forward(),level.getGameTime(),pose.animatable));
            }
            return;
        }
        var key=new Key(m.owner(),m.kind());
        if(!FRAMES.containsKey(key) && FRAMES.size()>=32)FRAMES.remove(FRAMES.keySet().iterator().next());
        if(m.kind()==QUEEN){
            DISMISSING.remove(m.owner());
            if(!FRAMES.containsKey(key) && FRAMES.keySet().stream().filter(k->k.kind==QUEEN).count()>=8)return;
        }
        FRAMES.put(key,new Frame(m,level.getGameTime()+8));
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null){FRAMES.clear();POSES.clear();DISMISSING.clear();return;}
        long gameTime=mc.level.getGameTime();
        double now=gameTime+event.getPartialTick();

        FRAMES.values().removeIf(f->f.until<gameTime);
        for(var ownerId:List.copyOf(POSES.keySet())){
            if(!FRAMES.containsKey(new Key(ownerId,QUEEN))){
                var expired=POSES.remove(ownerId);
                if(expired!=null && !com.bleachmod.client.cinematic.BenihimeEntranceClient.active(ownerId)){
                    DISMISSING.put(ownerId,new Dismissing(expired.follow.anchor(),expired.follow.forward(),now,expired.animatable));
                }
            }
        }
        DISMISSING.values().removeIf(d->now-d.startTick>=DISMISS_DURATION_TICKS);
        if(FRAMES.isEmpty() && DISMISSING.isEmpty())return;

        var camera=event.getCamera().getPosition();
        var poseStack=event.getPoseStack();
        var matrix=poseStack.last().pose();
        var buffers=mc.renderBuffers().bufferSource();
        var marionetteRenderer=BenihimeMarionetteRenderer.shared();

        // Pass 0: Articulated 3D GeckoLib Marionette (active Bankai QUEEN frames + graceful dismiss)
        for(var frame:FRAMES.values()){
            var m=frame.packet;
            if(m.kind()!=QUEEN || mc.player.distanceToSqr(m.origin())>80*80)continue;
            if(com.bleachmod.client.cinematic.BenihimeEntranceClient.active(m.owner())){POSES.remove(m.owner());continue;}
            var origin=m.origin();
            var forward=m.forward();
            var entity=mc.level.getEntity(m.owner());
            if(entity!=null){
                origin=entity.getPosition(event.getPartialTick());
                forward=com.bleachmod.common.visual.SenbonGeometry.forward(entity.getYRot());
            }
            float yaw=entity!=null?entity.getYRot():(float)Math.toDegrees(Math.atan2(-forward.x,forward.z));
            var pose=POSES.get(m.owner());
            if(pose==null){pose=new Pose(origin,yaw,now);POSES.put(m.owner(),pose);}
            double dt=Math.max(0.0,Math.min(4.0,now-pose.time));
            Vec3 prevAnchor=pose.follow.anchor();
            float prevFollowYaw=pose.follow.yaw();
            pose.follow=com.bleachmod.common.visual.BenihimeFollowMotion.advance(pose.follow,origin,yaw,dt);
            pose.time=now;

            float yawRate=0.0F;
            if(dt>1.0e-4){
                double dx=pose.follow.anchor().x-prevAnchor.x;
                double dz=pose.follow.anchor().z-prevAnchor.z;
                double instSpeed=Math.hypot(dx,dz)/dt;
                pose.smoothedSpeed=pose.smoothedSpeed*0.72+instSpeed*0.28;
                yawRate=(float)(net.minecraft.util.Mth.wrapDegrees(pose.follow.yaw()-prevFollowYaw)/dt);
                if(pose.smoothedSpeed>0.032){
                    pose.crawlHoldUntil=now+6.0;
                }
            }
            pose.animatable.setMotionState((float)pose.smoothedSpeed,yawRate);
            boolean crawling=m.variant()==0 && now<pose.crawlHoldUntil;
            String desiredClip=m.variant()!=0
                    ?BenihimeMarionetteAnimatable.clipForBankaiVariant(m.variant())
                    :(crawling?BenihimeMarionetteAnimatable.CLIP_CRAWL:BenihimeMarionetteAnimatable.CLIP_IDLE);

            if(!desiredClip.equals(pose.activeClip) || (m.variant()!=0 && m.variant()!=pose.lastVariant)){
                pose.activeClip=desiredClip;
                pose.clipStart=now;
                pose.animPhase=0.0;
                if(m.variant()!=0){
                    pose.animatable.triggerClip(desiredClip);
                }else{
                    pose.animatable.setClip(desiredClip);
                }
            }
            pose.lastVariant=m.variant();
            if(BenihimeMarionetteAnimatable.CLIP_CRAWL.equals(pose.activeClip)){
                double speedRate=Math.max(0.85,Math.min(1.55,pose.smoothedSpeed*6.5));
                pose.animPhase+=dt*speedRate;
                pose.animatable.setTick(pose.animPhase);
            }else{
                pose.animatable.setTick(Math.max(0.0,now-pose.clipStart));
            }

            float growth=entity instanceof net.minecraft.client.player.AbstractClientPlayer player
                    ?com.bleachmod.client.model.ZanpakutoReleaseAnimation.manifestationGrowth(player,event.getPartialTick())
                    :1.0F;
            Vec3 followForward=pose.follow.forward();
            Vec3 followLeft=com.bleachmod.common.visual.SenbonGeometry.left(followForward);
            double targetBack=0.0;
            double targetSide=0.0;
            boolean isOwnerLocal=m.owner()==mc.player.getId();
            if(isOwnerLocal && !mc.options.getCameraType().isFirstPerson()){
                Vec3 camFromOwner=camera.subtract(pose.follow.anchor());
                Vec3 camFlat=new Vec3(camFromOwner.x,0.0,camFromOwner.z);
                double camFlatLen=camFlat.length();
                if(camFlatLen>0.35){
                    Vec3 camDir=camFlat.scale(1.0/camFlatLen);
                    double behindDot=camDir.dot(followForward.scale(-1.0));
                    if(behindDot>0.05){
                        double clearance=Math.min(1.0,(behindDot-0.05)/0.55);
                        targetBack=2.8*clearance;
                        double sideSign=camDir.dot(followLeft)>=0.0?-1.0:1.0;
                        targetSide=3.8*clearance*sideSign;
                    }
                }
            }
            double blend=1.0-Math.exp(-Math.max(0.05,dt)*0.36);
            pose.smoothCamBack+= (targetBack-pose.smoothCamBack)*blend;
            pose.smoothCamSide+= (targetSide-pose.smoothCamSide)*blend;

            Vec3 worldAnchor=pose.follow.anchor()
                    .add(followForward.scale(-(BenihimeMarionetteRenderer.COMBAT_BACK_OFFSET+pose.smoothCamBack)))
                    .add(followLeft.scale(pose.smoothCamSide));
            pose.lastRenderedAnchor=worldAnchor;

            // Measure distance from camera to the marionette's true forward-leaning 3D bounding volume (torso/sleeves/hair)
            Vec3 bodyCenter=worldAnchor.add(followForward.scale(1.8));
            double dxBox=Math.max(0.0,Math.abs(camera.x-bodyCenter.x)-3.0);
            double dyBox=camera.y<worldAnchor.y?(worldAnchor.y-camera.y):(camera.y>worldAnchor.y+7.6?(camera.y-(worldAnchor.y+7.6)):0.0);
            double dzBox=Math.max(0.0,Math.abs(camera.z-bodyCenter.z)-3.0);
            double boxDist=Math.sqrt(dxBox*dxBox+dyBox*dyBox+dzBox*dzBox);
            float camAlpha;
            if(boxDist<=1.45){
                camAlpha=0.0F;
            }else if(boxDist<3.65){
                float tFade=(float)((boxDist-1.45)/(3.65-1.45));
                camAlpha=tFade*tFade*(3.0F-2.0F*tFade);
            }else{
                camAlpha=1.0F;
            }

            int packedLight=LevelRenderer.getLightColor(mc.level,BlockPos.containing(worldAnchor.add(0,3.0,0)));
            marionetteRenderer.renderMarionette(poseStack,pose.animatable,buffers,worldAnchor.subtract(camera),followForward,BenihimeMarionetteRenderer.DEFAULT_SCALE,growth,packedLight,camAlpha);
        }

        for(var d:DISMISSING.values()){
            if(mc.player.distanceToSqr(d.anchor)>80*80)continue;
            double age=Math.min(DISMISS_DURATION_TICKS,Math.max(0.0,now-d.startTick));
            d.animatable.setTick(age);
            Vec3 worldAnchor=d.anchor.add(d.forward.scale(-BenihimeMarionetteRenderer.COMBAT_BACK_OFFSET));
            double camBodyDist=camera.distanceTo(worldAnchor.add(0.0,2.8,0.0));
            float camAlpha=camBodyDist<=1.65?0.0F:(camBodyDist<4.45?(float)(0.14+0.86*((camBodyDist-1.65)/(4.45-1.65))):1.0F);
            // Smooth silk-mist alpha dissolve during dismiss so the giant marionette never lingers as a solid wall over the camera!
            float dismissFade=(float)Math.pow(Math.max(0.0,1.0-(age/DISMISS_DURATION_TICKS)),1.45);
            camAlpha*=dismissFade;
            if(camAlpha<=0.02F)continue;
            int packedLight=LevelRenderer.getLightColor(mc.level,BlockPos.containing(worldAnchor.add(0,3.0,0)));
            marionetteRenderer.renderMarionette(poseStack,d.animatable,buffers,worldAnchor.subtract(camera),d.forward,BenihimeMarionetteRenderer.DEFAULT_SCALE,1.0F,packedLight,camAlpha);
        }

        // Pass 1: Continuous crimson Bankai tether threads (Benihime hands <-> owner player) + attack VFX
        var vertices=buffers.getBuffer(Types.THREAD);
        boolean emitted=false;
        for(var frame:FRAMES.values()){
            var m=frame.packet;
            if(mc.player.distanceToSqr(m.origin())>80*80)continue;
            if(m.kind()==QUEEN){
                if(com.bleachmod.client.cinematic.BenihimeEntranceClient.active(m.owner()))continue;
                var pose=POSES.get(m.owner());
                if(pose==null)continue;
                var entity=mc.level.getEntity(m.owner());
                Vec3 ownerPos=entity!=null?entity.getPosition(event.getPartialTick()):m.origin();
                Vec3 forward=pose.follow.forward();
                Vec3 left=com.bleachmod.common.visual.SenbonGeometry.left(forward);
                Vec3 behind=forward.scale(-1.0);

                // Hand world anchors matching Pass 7 grounded/skill hand coordinates
                boolean casting=m.variant()!=0;
                double handY=casting?1.55:0.28;
                double handBack=casting?1.65:2.35;
                double handSpread=casting?1.15:1.52;
                double pulse=Math.sin(now*0.22)*0.06;
                Vec3 anchorCam=pose.follow.anchor().add(behind.scale(pose.smoothCamBack)).add(left.scale(pose.smoothCamSide)).subtract(camera);
                Vec3 handL=anchorCam.add(left.scale(handSpread)).add(0,handY+pulse,0).add(behind.scale(handBack));
                Vec3 handR=anchorCam.add(left.scale(-handSpread)).add(0,handY-pulse,0).add(behind.scale(handBack));

                Vec3 pCam=ownerPos.subtract(camera);
                Vec3 pShoulderL=pCam.add(left.scale(0.32)).add(0,1.34,0);
                Vec3 pShoulderR=pCam.add(left.scale(-0.32)).add(0,1.34,0);
                Vec3 pWristL=pCam.add(left.scale(0.42)).add(0,0.96,0);
                Vec3 pWristR=pCam.add(left.scale(-0.42)).add(0,0.96,0);

                int mainColor=casting?0xFF2E58D8:0xD92045AA;
                int fineColor=casting?0xFF5C7EB8:0xE6406584;
                double sag=casting?0.10:0.22;
                BenihimeMarionetteRenderer.emitSurgicalThread(vertices,matrix,handL,pShoulderL,0.014,mainColor,sag,6);
                BenihimeMarionetteRenderer.emitSurgicalThread(vertices,matrix,handR,pShoulderR,0.014,mainColor,sag,6);
                BenihimeMarionetteRenderer.emitSurgicalThread(vertices,matrix,handL,pWristL,0.011,fineColor,sag+0.06,5);
                BenihimeMarionetteRenderer.emitSurgicalThread(vertices,matrix,handR,pWristR,0.011,fineColor,sag+0.06,5);
                emitted=true;
                continue;
            }
            var origin=m.origin();
            var end=m.end();
            var forward=m.forward();
            var entity=mc.level.getEntity(m.owner());
            if(entity!=null && (m.kind()==SHIELD || m.kind()==BUFF)){
                origin=entity.getPosition(event.getPartialTick());
                end=origin;
                forward=com.bleachmod.common.visual.SenbonGeometry.forward(entity.getYRot());
            }
            var local=new BenihimeFrameS2C(m.owner(),m.kind(),origin.subtract(camera),end.subtract(camera),forward,m.radius(),m.progress(),m.variant());
            for(var q:BenihimeGeometry.build(local))for(var v:List.of(q.a(),q.b(),q.c(),q.d())){
                int c=q.color();
                vertices.vertex(matrix,(float)v.x,(float)v.y,(float)v.z).color(c>>>24,(c>>>16)&255,(c>>>8)&255,c&255).endVertex();
                emitted=true;
            }
        }
        if(emitted)buffers.endBatch(Types.THREAD);
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){FRAMES.clear();POSES.clear();DISMISSING.clear();}
    @SubscribeEvent public static void unload(LevelEvent.Unload event){if(event.getLevel().isClientSide()){FRAMES.clear();POSES.clear();DISMISSING.clear();}}
}
