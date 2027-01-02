package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.SignatureChoreography;
import com.bleachmod.common.visual.RyujinChoreography;
import com.bleachmod.common.visual.SteelChoreography;
import com.bleachmod.init.*;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Cosmetic overlays for accepted existing techniques and vanilla swings; no new attack handling. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class SignatureActionVisuals {
    private record View(String identity,String form,String kind,int duration,long start){ }
    private static final Map<Integer,View> VIEWS=new LinkedHashMap<>();
    private static final Map<Integer,View> MELEE=new LinkedHashMap<>();
    private static final Map<Integer,Integer> COMBOS=new HashMap<>(),LAST_SWING=new HashMap<>();
    private static net.minecraft.client.multiplayer.ClientLevel world;
    private static final ParticleOptions RED=new DustParticleOptions(new org.joml.Vector3f(.85F,.035F,.15F),.85F);
    private static long lastTick=Long.MIN_VALUE;
    /** Ticks a steel art takes to give the body back when it is cut short, or after a blow that interrupted the guard. */
    private static final double EASE_OUT=4;
    /** Of the steel arts, by owner: when it was cut short, until when a swing has the body, and the gesture a swing ended. */
    private static final Map<Integer,Long> CUT_SHORT=new HashMap<>(),SWINGING=new HashMap<>(),DROPPED=new HashMap<>();
    private SignatureActionVisuals(){ }
    public static void init(){PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("signature_action"),3500,Animation::new);}
    public static void clear(){VIEWS.clear();MELEE.clear();COMBOS.clear();LAST_SWING.clear();CUT_SHORT.clear();SWINGING.clear();DROPPED.clear();world=null;lastTick=Long.MIN_VALUE;}
    private static boolean supported(String id){return id.equals("senbonzakura")||id.equals("benihime");}
    public static void accept(int owner,CompoundTag tag){var level=Minecraft.getInstance().level;if(level==null)return;if(world!=level){clear();world=level;}
        String id=tag.getString("identity"),kind=tag.getString("kind"),form=tag.getString("form");int age=tag.getInt("age"),duration=tag.getInt("duration");
        if(!supported(id)||!List.of("sealed","shikai","bankai").contains(form)||SignatureChoreography.duration(kind)==0||duration<1||duration>SignatureChoreography.LONGEST||age<0||age>=duration){
            var old=VIEWS.get(owner);if(old!=null&&steel(old))interrupt(owner);else VIEWS.remove(owner);return;}
        long start=ImpactClock.ticks()-age;var dropped=DROPPED.get(owner);if(dropped!=null&&Math.abs(start-dropped)<=5)return;
        var old=VIEWS.get(owner);if(old==null||!old.kind.equals(kind)||Math.abs(old.start-start)>5){CUT_SHORT.remove(owner);SWINGING.remove(owner);DROPPED.remove(owner);}
        if(VIEWS.size()>=24&&!VIEWS.containsKey(owner))VIEWS.remove(VIEWS.keySet().iterator().next());VIEWS.put(owner,new View(id,form,kind,duration,start));
    }
    private static boolean steel(View v){return v.identity.equals("senbonzakura")&&v.form.equals("sealed")&&SteelChoreography.steel(v.kind);}
    /** A steel art of this owner stops here: the body comes back over a few ticks. */
    public static void interrupt(int owner){var v=VIEWS.get(owner);if(v!=null&&steel(v)&&ImpactClock.ticks()-v.start<v.duration)CUT_SHORT.putIfAbsent(owner,ImpactClock.ticks());}
    /** A swing of this player began, {@code length} ticks long. It ends a Senka or a flat cut that is already free and has the body while it lasts in the guard. */
    public static void attacked(AbstractClientPlayer p,float length){
        ElementalActionVisuals.attacked(p);
        var v=view(p);if(v==null||!steel(v))return;
        if(!v.kind.equals("still_blade")&&SteelChoreography.free(v.kind,age(p,0)+1)){DROPPED.put(p.getId(),v.start);VIEWS.remove(p.getId());}
        else if(v.kind.equals("still_blade"))SWINGING.put(p.getId(),ImpactClock.ticks()+Math.max(8,Mth.ceil(length)));
    }
    /** Whether the gesture on screen holds the swing back. The guard never does, nor the Senka once the server frees its owner, nor the flat cut once the sword is home. */
    public static boolean blocksAttack(AbstractClientPlayer p){
        var v=view(p);return v!=null&&!(steel(v)&&(CUT_SHORT.containsKey(p.getId())||SteelChoreography.free(v.kind,age(p,0))));
    }
    /** The steel art on the body of this player, or null: not while a swing or a release has it. */
    public static String steel(AbstractClientPlayer p){var v=view(p);return v!=null&&steel(v)&&!ZanpakutoReleaseAnimation.active(p)&&steelWeight(p,v,Minecraft.getInstance().getFrameTime())>0?v.kind:null;}
    public static int steelDuration(AbstractClientPlayer p){var v=view(p);return v==null?0:v.duration;}
    public static float steelWeight(AbstractClientPlayer p,float partial){var v=view(p);return v==null?0:steelWeight(p,v,partial);}
    private static float steelWeight(AbstractClientPlayer p,View v,float partial){
        if(!steel(v))return 1;double now=ImpactClock.ticks()+partial,w=1;
        var cut=CUT_SHORT.get(p.getId());if(cut!=null)w*=Mth.clamp(1-(now-cut)/EASE_OUT,0,1);
        var swing=SWINGING.get(p.getId());if(swing!=null)w*=Mth.clamp((now-swing)/EASE_OUT,0,1);
        return (float)w;
    }
    /** Ticks since the standing blade of this player held a blow. */
    public static double sinceTouch(AbstractClientPlayer p,float partial){return com.bleachmod.client.kido.SenkaView.sinceTouch(p.getId(),partial);}
    private static String identity(AbstractClientPlayer p){return p.getMainHandItem().is(ModItems.SENBONZAKURA.get())?"senbonzakura":p.getMainHandItem().is(ModItems.BENIHIME.get())?"benihime":"";}
    private static boolean present(AbstractClientPlayer p){return world==p.level()&&p.isAlive()&&!p.isSpectator()&&!p.isUsingItem()&&!p.isSleeping()&&!p.isFallFlying();}
    private static boolean available(AbstractClientPlayer p){return present(p) && PlayerCapability.get(p).map(d->!d.getGuard().shownActive()&&!d.getGuard().shownBroken()&&!d.getStatus().isDodging()).orElse(false);}
    private static View view(AbstractClientPlayer p){var v=VIEWS.get(p.getId());
        // A steel art cut short by a stun, the guard or a dodge still eases out.
        if(v!=null&&steel(v)&&CUT_SHORT.containsKey(p.getId())){if(!present(p)||ImpactClock.ticks()-CUT_SHORT.get(p.getId())>=EASE_OUT)return null;}
        else if(!available(p))return null;
        if(v==null)v=MELEE.get(p.getId());
        // The last ticks of the Senju are picture only: he is free from the tick of the damage, and any new action cuts the pose.
        if(v!=null&&v.kind.equals("senju_koten_taiho")&&p.swinging&&ImpactClock.ticks()-v.start>=com.bleachmod.common.technique.BenihimePolicy.HADO91_TICKS){VIEWS.remove(p.getId());v=MELEE.get(p.getId());}
        final var chosen=v;return chosen!=null&&chosen.identity.equals(identity(p))&&ImpactClock.ticks()-chosen.start<chosen.duration&&PlayerCapability.get(p).map(d->d.getCharacter().getZanpakutoIdentity().equals(chosen.identity)&&d.getCharacter().getActiveForm().equals(chosen.form)).orElse(false)?chosen:null;
    }
    public static boolean active(AbstractClientPlayer p){return view(p)!=null;}
    /** The sealed art this Benihime is being shown casting, or null. */
    public static String benihime(AbstractClientPlayer p){if(ZanpakutoReleaseAnimation.active(p))return null;var v=view(p);return v!=null&&v.identity.equals("benihime")&&v.form.equals("sealed")&&com.bleachmod.common.visual.BenihimeChoreography.sealed(v.kind)?v.kind:null;}
    /** Ticks into the gesture on screen, held by the hit pause as the pose is. */
    public static float age(AbstractClientPlayer p,float partial){var v=VIEWS.get(p.getId());return v==null?0:(float)(ImpactClock.ticks()-v.start)+partial-ImpactClock.lag(p.getId(),partial);}
    private static RyujinChoreography.Pose pose(AbstractClientPlayer p,View v,float partial){
        float age=(float)(ImpactClock.ticks()-v.start)+partial-ImpactClock.lag(p.getId(),partial),sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        if(v.identity.equals("benihime")){
            if(v.kind.startsWith("melee_"))return com.bleachmod.common.visual.BenihimeChoreography.melee(v.kind.charAt(6)-'0',age,v.duration,sign);
            return com.bleachmod.common.visual.BenihimeChoreography.technique(v.kind,age,v.duration,sign);
        }
        return SignatureChoreography.sample(v.kind,age,v.duration,sign);
    }
    private static final class Animation implements IAnimation {
        final AbstractClientPlayer p;Animation(AbstractClientPlayer p){this.p=p;}
        @Override public boolean isActive(){var v=view(p);return v!=null&&!ZanpakutoReleaseAnimation.active(p)&&steelWeight(p,v,Minecraft.getInstance().getFrameTime())>0;}
        @Override public void setupAnim(float partial){ }
        @Override public FirstPersonMode getFirstPersonMode(float partial){return FirstPersonMode.VANILLA;}
        @Override public Vec3f get3DTransform(String part,TransformType type,float partial,Vec3f value){var v=view(p);if(v==null)return value;
            var art=benihime(p);if(art!=null){float at=age(p,partial);double shake=com.bleachmod.client.comfort.VisualComfort.reducedMotion()?0:com.bleachmod.common.visual.BenihimeChoreography.tremor(art,at);
                return stance(p,com.bleachmod.common.visual.BenihimeChoreography.stance(art,at,v.duration,p.getMainArm()==HumanoidArm.RIGHT?1:-1),(float)shake,part,type,value);}
            if(steel(v))return steelPose(p,v,partial,part,type,value);
            return RyujinActionVisuals.transform(p,pose(p,v,partial),part,type,value);}
    }
    private static Vec3f toward(Vec3f from,double x,double y,double z,float w){return new Vec3f(Mth.lerp(w,from.getX(),(float)x),Mth.lerp(w,from.getY(),(float)y),Mth.lerp(w,from.getZ(),(float)z));}
    /** A sealed art moves the whole body: two legs apart, the head still on the target and the feet still on the ground. */
    private static Vec3f stance(AbstractClientPlayer p,com.bleachmod.common.visual.BenihimeChoreography.Stance s,float shake,String part,TransformType type,Vec3f value){
        boolean right=p.getMainArm()==HumanoidArm.RIGHT;float w=s.weight();
        boolean arm=part.equals(right?"rightArm":"leftArm"),free=part.equals(right?"leftArm":"rightArm"),item=part.equals(right?"rightItem":"leftItem");
        if(free&&!p.getOffhandItem().isEmpty())return value;
        if(type==TransformType.ROTATION){
            if(arm)return toward(value,s.arm().x+shake*.09,s.arm().y+shake*.04,s.arm().z,w);
            if(free)return toward(value,s.support().x,s.support().y,s.support().z,w);
            if(item)return toward(value,s.item().x,s.item().y,s.item().z,w);
            if(part.equals("body"))return toward(value,s.body().x+shake*.032,s.body().y,0,w);
            if(part.equals("head"))return new Vec3f(value.getX()+(float)s.body().x*w,value.getY()+(float)s.body().y*w,value.getZ());
            if(part.equals(right?"rightLeg":"leftLeg"))return toward(value,s.legSword(),0,right?.03:-.03,w);
            if(part.equals(right?"leftLeg":"rightLeg"))return toward(value,s.legFree(),0,right?-.03:.03,w);
        }
        if(type==TransformType.BEND&&(arm||free))return toward(value,0,0,0,w);
        if(type==TransformType.POSITION){
            if(item)return toward(value,0,0,0,w);
            // The shoulder of the pointing arm comes forward and out, so that the arm reads from the side and from behind.
            if(free&&s.reach()>0)return new Vec3f(value.getX()+(float)((right?-1.3:1.3)*s.reach()),value.getY(),value.getZ()-(float)(2.2*s.reach()));
            if(part.equals("body"))return new Vec3f(value.getX(),value.getY()-.72F*(float)(1-Math.cos(Math.max(Math.abs(s.legSword()),Math.abs(s.legFree()))))*w,value.getZ());
        }
        return value;
    }
    /** A steel art: the stance of its sheet, and for the Senka that carried its owner the back turned to whom was crossed. */
    private static Vec3f steelPose(AbstractClientPlayer p,View v,float partial,String part,TransformType type,Vec3f value){
        float at=age(p,partial),sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var s=SteelChoreography.stance(v.kind,at,v.duration,sign,sinceTouch(p,partial));
        float w=s.weight()*steelWeight(p,v,partial);
        s=new com.bleachmod.common.visual.BenihimeChoreography.Stance(s.arm(),s.support(),s.body(),s.legSword(),s.legFree(),s.item(),0,w);
        var image=com.bleachmod.client.kido.SteelGhost.stance(sign);if(image!=null){s=image;w=1;}
        var out=stance(p,s,0,part,type,value);
        double standing=v.kind.equals("senka")?com.bleachmod.client.kido.SenkaView.standing(p.getId(),partial):1;
        boolean leg=part.equals("rightLeg")||part.equals("leftLeg");
        if(leg&&type==TransformType.ROTATION)out=new Vec3f(out.getX(),Mth.lerp(w,value.getY(),(float)SteelChoreography.legTurn(s)),out.getZ());
        if(v.kind.equals("senka")){
            // Walking takes the legs back first of all.
            if(leg&&type==TransformType.ROTATION)out=new Vec3f(Mth.lerp((float)standing,value.getX(),out.getX()),Mth.lerp((float)standing,value.getY(),out.getY()),Mth.lerp((float)standing,value.getZ(),out.getZ()));
            float heading=com.bleachmod.client.kido.SenkaView.heading(p.getId(),v.start);
            double back=SteelChoreography.back(at)*standing*w;
            if(type==TransformType.ROTATION&&back>0&&!Float.isNaN(heading)){
                // Against where the body looks now: the eyes turn to the target, or stay ahead when the camera is left alone.
                float off=Mth.wrapDegrees(heading-Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot));if(off<-90)off+=360;
                if(part.equals("body"))out=new Vec3f(out.getX(),out.getY()-(float)(Math.toRadians(off)*back),out.getZ());
                if(part.equals("head"))out=new Vec3f(out.getX(),(float)(out.getY()*(1-back)),out.getZ());
            }
        }
        return out;
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){var p=Minecraft.getInstance().player;if(p==null||e.getHand()!=InteractionHand.MAIN_HAND||ZanpakutoReleaseAnimation.active(p))return;
        var art=benihime(p);if(art!=null){com.bleachmod.client.kido.KidoHands.hands(e,p,art);return;}
        var steel=steel(p);if(steel!=null){com.bleachmod.client.kido.SteelHands.hands(e,p,steel);return;}
        var v=view(p);if(v!=null&&!steel(v))RyujinActionVisuals.hand(e.getPoseStack(),pose(p,v,e.getPartialTick()));}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null){clear();return;}if(world!=mc.level){clear();world=mc.level;}if(mc.isPaused())return;lastTick=ImpactClock.ticks();
        VIEWS.values().removeIf(v->lastTick-v.start>=v.duration);MELEE.values().removeIf(v->lastTick-v.start>=v.duration);COMBOS.keySet().removeIf(id->mc.level.getEntity(id)==null);LAST_SWING.keySet().removeIf(id->mc.level.getEntity(id)==null);
        int budget=192,scale=mc.options.particles().get()==net.minecraft.client.ParticleStatus.MINIMAL?4:mc.options.particles().get()==net.minecraft.client.ParticleStatus.DECREASED?2:1;
        for(var p:mc.level.players()){
            var held=VIEWS.get(p.getId()); // stunned, guarding or dodging cuts a steel art short
            if(held!=null&&steel(held)&&lastTick-held.start>2&&lastTick-held.start<held.duration&&!available(p))interrupt(p.getId());
            String id=identity(p);if(!supported(id)||mc.player.distanceToSqr(p)>64*64)continue;
            if(LAST_SWING.size()>=24&&!LAST_SWING.containsKey(p.getId()))continue;var previous=LAST_SWING.put(p.getId(),p.swinging?p.swingTime:-1);
            // Vanilla swing replication supplies remote observers too; no BC hitbox/attributes are changed.
            if(!com.bleachmod.common.compat.BetterCombatCompat.pilot(p.getMainHandItem())&&p.swinging&&p.swingTime<=1&&(previous==null||previous<0||p.swingTime<previous)&&available(p)&&!VIEWS.containsKey(p.getId())&&MELEE.size()<24&&COMBOS.size()<24){int combo=COMBOS.merge(p.getId(),1,Integer::sum);String kind=id.equals("senbonzakura")?(combo%2==0?"petal_cut":"petal_stream"):"melee_"+Math.floorMod(combo-1,3);String form=PlayerCapability.get(p).map(d->d.getCharacter().getActiveForm()).orElse("sealed");MELEE.put(p.getId(),new View(id,form,kind,6,lastTick));}
            var v=view(p);if(v==null||ZanpakutoReleaseAnimation.active(p)||budget<=0)continue;
            if(SignatureChoreography.flow(v.kind,v.duration)!=null||SignatureChoreography.ownSwords(v.kind)||v.kind.equals("floral_garden")||v.kind.equals("floral_bloom"))continue; // the flow already has its petals
            if(v.kind.startsWith("melee_")){
                // A small blade-bound red trace; no technique ring or hitbox on a basic attack.
                var gesture=pose(p,v,0);var forward=Vec3.directionFromRotation(0,p.getYRot());
                var right=new Vec3(-forward.z,0,forward.x);float sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
                var local=com.bleachmod.common.visual.RyujinChoreography.bladeHand(gesture,sign);
                var direction=com.bleachmod.common.visual.RyujinChoreography.bladeDirection(gesture);
                var hand=p.position().add(right.scale(local.x)).add(0,local.y,0).add(forward.scale(local.z));
                var blade=right.scale(direction.x).add(0,direction.y,0).add(forward.scale(direction.z));
                for(int i=0;i<6/scale&&budget>0;i++){
                    var at=hand.add(blade.scale(.25+i*.16));mc.level.addParticle(RED,at.x,at.y,at.z,0,.008,0);budget--;
                }
                continue;
            }
            if(id.equals("senbonzakura")&&v.form.equals("sealed"))continue; // the sealed sword has no petals
            if(v.kind.equals("hakuteiken"))continue; // its light and its petals are drawn by HakuteikenLight
            if(id.equals("benihime"))continue; // no dust from the hand: the arts are drawn on their own, and it covered the aim
            boolean petal=id.equals("senbonzakura");int age=(int)(lastTick-v.start);var f=Vec3.directionFromRotation(0,p.getYRot());var side=new Vec3(-f.z,0,f.x);
            for(int i=0;i<12/scale && budget>0;i++){
                double a=i*Math.PI*2/(12/scale)+age*.18;Vec3 at;
                if(v.kind.equals("restructure")||v.kind.equals("reconstruction"))at=p.position().add(Math.cos(a)*.55,.3+(i%5)*.33,Math.sin(a)*.55);
                else at=p.position().add(0,1.1,0).add(f.scale(.4+i*.08)).add(side.scale(Math.sin(a)*.35));
                ParticleOptions particle=petal?ModParticles.SENBON_PETAL.get():v.kind.equals("reconstruction")&&i%4==0?ParticleTypes.END_ROD:RED;
                mc.level.addParticle(particle,at.x,at.y,at.z,petal?side.x*.018:0,.015,petal?side.z*.018:0);budget--;
            }
        }
    }
    /** Additional release motes; existing petal constructs and articulated Queen stay authoritative. */
    static void releaseParticles(AbstractClientPlayer p,String id,float progress,boolean bankai){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.isPaused())return;int count=mc.options.particles().get()==net.minecraft.client.ParticleStatus.MINIMAL?4:16;
        var f=Vec3.directionFromRotation(0,p.getYRot());var side=new Vec3(-f.z,0,f.x);
        if(id.equals("senbonzakura")&&bankai&&progress>.2&&progress<.75)
            com.bleachmod.client.particle.SenbonConstructRenderer.accept(new com.bleachmod.common.network.s2c.SenbonPetalsS2C(com.bleachmod.common.network.s2c.SenbonPetalsS2C.SWORDS,p.position(),f,7,progress,4,0,p.getId()));
        for(int i=0;i<count;i++){double a=i*Math.PI*2/count+progress*7;Vec3 at;ParticleOptions particle;
            if(id.equals("senbonzakura")){double r=progress<.66?(.5+progress*3):(.5+(progress-.66)*10);at=p.position().add(Math.cos(a)*r,.15+(i%5)*.45,Math.sin(a)*r);particle=ModParticles.SENBON_PETAL.get();}
            else if(id.equals("benihime")){double r=.6+Math.sin(progress*Math.PI)*1.1;at=p.position().add(side.scale(Math.cos(a)*r)).add(f.scale(Math.sin(a)*r)).add(0,.15+(i%6)*.35,0);particle=i%5==0?ParticleTypes.END_ROD:RED;}
            else {double length=.2+1.3*(i/(double)count);at=p.position().add(side.scale(.3*(p.getMainArm()==HumanoidArm.RIGHT?1:-1))).add(f.scale(.4)).add(0,.65+length,0);particle=i%4==0?ParticleTypes.END_ROD:new DustParticleOptions(bankai?new org.joml.Vector3f(.8F,.12F,.18F):new org.joml.Vector3f(.25F,.6F,1),.7F);}
            mc.level.addParticle(particle,at.x,at.y,at.z,Math.cos(a)*.018,.025,Math.sin(a)*.018);
        }
    }
}
