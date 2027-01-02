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
    /**
     * Ticks a frame is still drawn after it came. After a hitch the client runs up to ten ticks at once, before it reads new packets: the
     * marionette has to outlive that, or she would leave and be born again. When she really goes, the server says so.
     */
    public static final int EFFECT_LIFE=8,QUEEN_LIFE=24;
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
        String activeClip = BenihimeMarionetteAnimatable.CLIP_IDLE;
        int lastVariant = 0;

        Pose(Vec3 p, float yaw, double t) {
            follow = new com.bleachmod.common.visual.BenihimeFollowMotion.Pose(p, yaw);
            time = t;
            clipStart = t;
            animPhase = 0.0;
            smoothedSpeed = 0.0;
            crawlHoldUntil = 0.0;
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
        FRAMES.put(key,new Frame(m,level.getGameTime()+(m.kind()==QUEEN?QUEEN_LIFE:EFFECT_LIFE)));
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
            pose.follow=com.bleachmod.common.visual.BenihimeFollowMotion.advance(pose.follow,origin,yaw,dt);
            pose.time=now;

            if(dt>1.0e-4){
                double dx=pose.follow.anchor().x-prevAnchor.x;
                double dz=pose.follow.anchor().z-prevAnchor.z;
                double instSpeed=Math.hypot(dx,dz)/dt;
                pose.smoothedSpeed=pose.smoothedSpeed*0.72+instSpeed*0.28;
                if(pose.smoothedSpeed>0.032){
                    pose.crawlHoldUntil=now+6.0;
                }
            }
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
            Vec3 worldAnchor=pose.follow.anchor().add(pose.follow.forward().scale(-BenihimeMarionetteRenderer.COMBAT_BACK_OFFSET));
            int packedLight=LevelRenderer.getLightColor(mc.level,BlockPos.containing(worldAnchor.add(0,3.0,0)));
            marionetteRenderer.renderMarionette(poseStack,pose.animatable,buffers,worldAnchor.subtract(camera),pose.follow.forward(),BenihimeMarionetteRenderer.DEFAULT_SCALE,growth,packedLight);
        }

        for(var d:DISMISSING.values()){
            if(mc.player.distanceToSqr(d.anchor)>80*80)continue;
            double age=Math.min(DISMISS_DURATION_TICKS,Math.max(0.0,now-d.startTick));
            d.animatable.setTick(age);
            Vec3 worldAnchor=d.anchor.add(d.forward.scale(-BenihimeMarionetteRenderer.COMBAT_BACK_OFFSET));
            int packedLight=LevelRenderer.getLightColor(mc.level,BlockPos.containing(worldAnchor.add(0,3.0,0)));
            marionetteRenderer.renderMarionette(poseStack,d.animatable,buffers,worldAnchor.subtract(camera),d.forward,BenihimeMarionetteRenderer.DEFAULT_SCALE,1.0F,packedLight);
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
                Vec3 anchorCam=pose.follow.anchor().subtract(camera);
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
