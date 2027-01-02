package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.kido.FrostArts;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.FrostChoreography;
import com.bleachmod.common.visual.RyujinSealedChoreography;
import com.bleachmod.init.ModItems;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.*;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Server-driven gestures; fire uses native particles, ice keeps its existing constructs. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class ElementalActionVisuals {
    public record View(String kind,Vec3 origin,Vec3 forward,double radius,int duration,int gesture,long start,boolean ice,List<Integer> soldiers,List<Integer> targets,List<Vec3> crystals){ }
    static final Map<Integer,List<View>> VIEWS=new LinkedHashMap<>();
    static net.minecraft.client.multiplayer.ClientLevel world;
    /** The pose of an art of the sealed Hyorinmaru on one player: it runs past the gesture of the rule and any action takes the body back. */
    private static final class FrostPose{final String kind;final int gesture;final long start;double cut=Double.NaN;FrostPose(String kind,int gesture,long start){this.kind=kind;this.gesture=gesture;this.start=start;}}
    /** What the body and the hands show right now: the art, its age and how much of it is left, 0 to 1. */
    public record Frost(String kind,float age,float weight){ }
    private static final Map<Integer,FrostPose> FROST=new HashMap<>();
    /** Ticks a pose takes to give the body back when it is cut short. */
    private static final double EASE_OUT=4;
    private ElementalActionVisuals(){ }
    public static void init(){PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("elemental_action"),3500,Animation::new);}
    public static void clear(){VIEWS.clear();FROST.clear();world=null;RyujinActionVisuals.clear();RyujinSealedVisuals.clear();NozarashiSealedVisuals.clear();}
    public static void accept(int owner,CompoundTag tag){var level=Minecraft.getInstance().level;if(level==null)return;if(world!=level){clear();world=level;}
        var result=new ArrayList<View>();var entries=tag.getList("casts",Tag.TAG_COMPOUND);
        for(int i=0;i<Math.min(4,entries.size());i++){var t=entries.getCompound(i);String kind=t.getString("kind");int duration=t.getInt("duration"),gesture=t.getInt("gesture"),age=t.getInt("age");
            var origin=new Vec3(t.getDouble("x"),t.getDouble("y"),t.getDouble("z"));var forward=new Vec3(t.getDouble("dx"),0,t.getDouble("dz"));double radius=t.getDouble("radius");
            if(!List.of("front_cut","wide_cut","sealed_cut","sealed_sweep","higashi","flame_barrage","flame_fan","flame_tornado","jokaku","minami","steam_cut","crescent_chain","ryusenka","sennen","duel_control","glacial_zone","ice_dragon","flame_dash","hydra_assault","ice_eruption","frost_armor","ikkotsu","sokotsu").contains(kind)
                    || duration<1 || duration>200 || age<0 || age>=duration || gesture<0 || gesture>duration || !Double.isFinite(radius) || radius<0 || radius>100
                    || !Double.isFinite(origin.x+origin.y+origin.z) || !Double.isFinite(forward.x+forward.z) || Math.abs(origin.x)>3e7 || Math.abs(origin.z)>3e7 || Math.abs(origin.y)>4096 || forward.lengthSqr()<.9 || forward.lengthSqr()>1.1)continue;
            var crystals=new ArrayList<Vec3>();var points=t.getList("crystals",Tag.TAG_COMPOUND);
            for(int j=0;j<Math.min(40,points.size());j++){var q=points.getCompound(j);var at=new Vec3(q.getDouble("x"),q.getDouble("y"),q.getDouble("z"));if(Double.isFinite(at.lengthSqr()) && at.distanceToSqr(origin)<40*40)crystals.add(at);}
            result.add(new View(kind,origin,forward.normalize(),radius,duration,gesture,level.getGameTime()-age,t.getBoolean("ice"),Arrays.stream(t.getIntArray("soldiers")).limit(10).filter(id->id>0).distinct().boxed().toList(),Arrays.stream(t.getIntArray("targets")).limit(16).filter(id->id>0).distinct().boxed().toList(),crystals));
        }
        frostCast(owner,result,level.getGameTime());
        if(result.isEmpty())VIEWS.remove(owner);else{if(VIEWS.size()>=24 && !VIEWS.containsKey(owner))VIEWS.remove(VIEWS.keySet().iterator().next());VIEWS.put(owner,result);}
    }
    static float age(View v,float partial){return world==null?999:world.getGameTime()-v.start+partial;}
    public static View gesture(AbstractClientPlayer p){if(world!=p.level() || !p.isAlive() || HigashiExecutionVisuals.isPerformingExecution(p.getId()))return null;for(var v:VIEWS.getOrDefault(p.getId(),List.of()))if(age(v,0)<v.gesture)return v;return null;}
    public static boolean busy(AbstractClientPlayer p){return gesture(p)!=null;}
    /** The newest art of the frost takes the body; one that leaves the list before its end was cancelled. */
    private static void frostCast(int owner,List<View> casts,long now){
        var old=FROST.get(owner);View newest=null;boolean kept=false;
        for(var v:casts){if(!v.ice||!FrostChoreography.frost(v.kind))continue;if(newest==null||v.start>newest.start)newest=v;
            if(old!=null&&old.kind.equals(v.kind)&&Math.abs(ImpactClock.ticks()-(now-v.start)-old.start)<=5)kept=true;}
        if(newest!=null){long start=ImpactClock.ticks()-(now-newest.start);
            if((old==null||start>old.start+5||start>=old.start&&!old.kind.equals(newest.kind))&&ImpactClock.ticks()-start<FrostChoreography.length(newest.kind)){
                if(FROST.size()>=24&&!FROST.containsKey(owner))FROST.remove(FROST.keySet().iterator().next());FROST.put(owner,new FrostPose(newest.kind,newest.gesture,start));return;}}
        if(old!=null&&!kept)cut(old);
    }
    private static void cut(FrostPose pose){if(Double.isNaN(pose.cut))pose.cut=ImpactClock.now(Minecraft.getInstance().getFrameTime());}
    /** The sealed Hyorinmaru in the hand of its owner. */
    private static boolean sealedIce(AbstractClientPlayer p){return PlayerCapability.get(p).map(d->CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity())&&Reference.FORM_SEALED.equals(d.getCharacter().getActiveForm())).orElse(false);}
    /** The sword is in the form this art belongs to. */
    private static boolean holds(AbstractClientPlayer p,String kind){
        return !kind.equals(FrostChoreography.DRAGON)&&!kind.equals(FrostChoreography.CHAIN)?sealedIce(p):PlayerCapability.get(p).map(d->CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity())&&Reference.FORM_SHIKAI.equals(d.getCharacter().getActiveForm())).orElse(false);}
    public static Frost frost(AbstractClientPlayer p,float partial){
        var pose=FROST.get(p.getId());
        if(pose==null||world!=p.level()||!p.isAlive()||p.isSpectator()||p.isSleeping()||!p.getMainHandItem().is(ModItems.HYORINMARU.get())||ZanpakutoReleaseAnimation.active(p))return null;
        float age=(float)(ImpactClock.ticks()-pose.start)+partial;
        // The draw shares its clock with the scabbard and its chips.
        if(pose.kind.equals("front_cut")){double drawn=FrostArts.draw(p.getId(),partial);if(Math.abs(drawn-age)<2)age=(float)drawn;}
        if(pose.kind.equals(FrostChoreography.CHAIN))age=com.bleachmod.client.kido.CrescentThrow.age(p.getId(),age,partial); // the body goes with the chain, which may come loose before its time
        if(age>=FrostChoreography.length(pose.kind))return null;
        float weight=Double.isNaN(pose.cut)?1:(float)Mth.clamp(1-(ImpactClock.now(partial)-pose.cut)/EASE_OUT,0,1);
        if(weight<=0||Double.isNaN(pose.cut)&&!holds(p,pose.kind))return null;
        return new Frost(pose.kind,Math.max(0,age),weight);
    }
    public static boolean posing(AbstractClientPlayer p){return RyujinSealedVisuals.posing(p)||NozarashiSealedVisuals.posing(p)||frost(p,Minecraft.getInstance().getFrameTime())!=null;}
    /** A swing of this player began. */
    public static void attacked(AbstractClientPlayer p){RyujinSealedVisuals.attacked(p);var pose=FROST.get(p.getId());if(pose!=null)cut(pose);}
    /** Guarding, dodging or being stunned takes the body back at once; after the gesture of the rule, so does anything else. */
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        var mc=Minecraft.getInstance();if(e.phase!=TickEvent.Phase.END||mc.level==null||world!=mc.level||mc.isPaused())return;
        for(var it=FROST.entrySet().iterator();it.hasNext();){var entry=it.next();var pose=entry.getValue();long age=ImpactClock.ticks()-pose.start;
            if(!(mc.level.getEntity(entry.getKey())instanceof AbstractClientPlayer p)||age>=FrostChoreography.length(pose.kind)||!Double.isNaN(pose.cut)&&ImpactClock.ticks()-pose.cut>=EASE_OUT){it.remove();continue;}
            if(p.isUsingItem()||p.isFallFlying()||!holds(p,pose.kind)||!p.getMainHandItem().is(ModItems.HYORINMARU.get())
                    ||PlayerCapability.get(p).map(d->d.getGuard().shownActive()||d.getGuard().shownBroken()||d.getStatus().isDodging()).orElse(true)
                    ||age>=pose.gesture&&(p.swinging||p.walkAnimation.speed()>.12F||!p.onGround()))cut(pose);
        }
    }
    private static float flinch(AbstractClientPlayer p,float partial){return sealedIce(p)?(float)FrostChoreography.flinch(FrostArts.sinceTouch(p.getId(),partial)):0;}
    private static Vec3f toward(Vec3f from,double x,double y,double z,float w){return new Vec3f(Mth.lerp(w,from.getX(),(float)x),Mth.lerp(w,from.getY(),(float)y),Mth.lerp(w,from.getZ(),(float)z));}
    /** The whole body: two legs apart, the head still on the target and the feet still on the ground. */
    /** A body written as a sheet, on the bones of this player. {@code left}: how much of it is left, 0 to 1. */
    public static Vec3f stance(AbstractClientPlayer p,FrostChoreography.Stance s,float left,String part,TransformType type,Vec3f value){return stance(p,s,left,part,type,value,!p.getOffhandItem().isEmpty());}
    /** {@code held}: the other arm is busy with what it holds, and stays as it is. */
    static Vec3f stance(AbstractClientPlayer p,FrostChoreography.Stance s,float left,String part,TransformType type,Vec3f value,boolean held){
        boolean right=p.getMainArm()==HumanoidArm.RIGHT;float w=s.weight()*left;
        boolean arm=part.equals(right?"rightArm":"leftArm"),free=part.equals(right?"leftArm":"rightArm"),item=part.equals(right?"rightItem":"leftItem");
        boolean sword=part.equals(right?"rightLeg":"leftLeg"),off=part.equals(right?"leftLeg":"rightLeg");
        if(free&&held)return value;
        if(type==TransformType.ROTATION){
            if(arm)return toward(value,s.arm().x,s.arm().y,s.arm().z,w);
            if(free)return toward(value,s.free().x,s.free().y,s.free().z,w);
            if(item)return toward(value,s.item().x,s.item().y,s.item().z,w);
            if(part.equals("body"))return toward(value,s.body().x,s.body().y,0,w);
            if(part.equals("head"))return new Vec3f(value.getX()+(float)(s.body().x+s.head())*w,value.getY()+(float)s.body().y*w,value.getZ());
            // Walking takes the legs back.
            float legs=w*Mth.clamp(1-p.walkAnimation.speed()*3,0,1);
            if(sword)return toward(value,s.legSword(),s.body().y,s.splaySword(),legs);
            if(off)return toward(value,s.legFree(),s.body().y,s.splayFree(),legs);
        }
        if(type==TransformType.BEND&&(arm||free))return toward(value,0,0,0,w);
        if(type==TransformType.POSITION){
            if(item)return toward(value,0,0,0,w);
            if(part.equals("body"))return new Vec3f(value.getX(),value.getY()-(float)s.down()*w,value.getZ());
        }
        return value;
    }
    /** The trunk gives a hand to a blow the frost held, at any moment of the protection. */
    private static Vec3f give(AbstractClientPlayer p,float partial,String part,TransformType type,Vec3f value){
        float j=type==TransformType.ROTATION?flinch(p,partial):0;if(j==0)return value;float sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        if(part.equals("body"))return new Vec3f(value.getX()+j,value.getY()+j*sign,value.getZ());
        if(part.equals("rightLeg")||part.equals("leftLeg"))return new Vec3f(value.getX()+j,value.getY()+j*sign,value.getZ());
        if(part.equals("head"))return new Vec3f(value.getX()+j,value.getY()+j*sign,value.getZ());
        return value;
    }
    private static Vec3f mix(Vec3f a,float x,float y,float z,float w){return new Vec3f(Mth.lerp(w,a.getX(),x),Mth.lerp(w,a.getY(),y),Mth.lerp(w,a.getZ(),z));}
    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer p;Animation(AbstractClientPlayer p){this.p=p;}
        @Override public boolean isActive(){return busy(p)||posing(p)||flinch(p,0)>0;}
        @Override public void setupAnim(float partial){ }
        @Override public FirstPersonMode getFirstPersonMode(float partial){return FirstPersonMode.VANILLA;}
        @Override public Vec3f get3DTransform(String part,TransformType type,float partial,Vec3f value){
            float side=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
            var old=RyujinSealedVisuals.now(p,partial);if(old!=null)return stance(p,RyujinSealedChoreography.stance(old.kind(),old.age(),side),old.weight(),part,type,value);
            var brute=NozarashiSealedVisuals.now(p,partial);if(brute!=null)return NozarashiSealedVisuals.shrug(p,brute,part,type,stance(p,com.bleachmod.common.visual.NozarashiSealedChoreography.stance(brute.kind(),brute.age(),side),brute.weight(),part,type,value,false));
            var f=frost(p,partial);if(f!=null)return give(p,partial,part,type,stance(p,f.kind.equals(FrostChoreography.CHAIN)?FrostChoreography.chain(f.age,com.bleachmod.client.kido.CrescentThrow.tug(p.getId(),partial),side):FrostChoreography.stance(f.kind,f.age,side),f.weight,part,type,value));
            var v=gesture(p);if(v==null||v.ice&&FrostChoreography.frost(v.kind)&&holds(p,v.kind)||RyujinSealedChoreography.sealed(v.kind))return give(p,partial,part,type,value);
            if(!v.ice && v.kind.equals("higashi") && HigashiBetterCombatMotion.available())return HigashiBetterCombatMotion.transform(p,age(v,partial),false,v.gesture,part,type,value);
            if(!v.ice && v.kind.equals("steam_cut"))return RyujinActionVisuals.steamTransform(p,com.bleachmod.common.visual.RyujinChoreography.attack(v.kind,age(v,partial),p.getMainArm()==HumanoidArm.RIGHT?1:-1),part,type,value);
            if(!v.ice)return RyujinActionVisuals.transform(p,com.bleachmod.common.visual.RyujinChoreography.attack(v.kind,age(v,partial),p.getMainArm()==HumanoidArm.RIGHT?1:-1),part,type,value);
            float age = age(v, partial);
            float t=Mth.clamp(age/v.gesture,0,1),w=Math.min(1,t*6)*Math.min(1,(1-t)*6),sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
            boolean sword=part.equals(sign>0?"rightArm":"leftArm");boolean support=part.equals(sign>0?"leftArm":"rightArm");

            if (v.kind.equals("ryusenka")) {
                // Dedicated full-body Ryusenka animation: attack stance with left knee flexed forward,
                // two-handed katana grip aiming at target, followed by explosive dash thrust.
                float wR = age < 2.0F ? age / 2.0F : age <= 20.0F ? 1.0F : 1.0F - Mth.clamp((age - 20.0F) / 4.0F, 0, 1);

                if (age < 6.0F) {
                    // Windup / Stance Phase: Low combat stance, left knee bent forward, 2-handed grip
                    if (type == TransformType.ROTATION) {
                        if (part.equals("leftLeg")) return mix(value, -0.68F, 0.04F, -0.06F, wR);
                        if (part.equals("rightLeg")) return mix(value, 0.48F, -0.08F, 0.05F, wR);
                        if (part.equals("body")) return mix(value, 0.32F, -0.15F * sign, 0.0F, wR);
                        if (part.equals("head")) return mix(value, -0.32F, 0.0F, 0.0F, wR);
                        if (sword) return mix(value, -1.48F, -0.18F * sign, 0.10F * sign, wR);
                        if (support && p.getOffhandItem().isEmpty()) return mix(value, -1.42F, 0.48F * sign, -0.22F * sign, wR);
                        if (part.equals("rightItem")) return mix(value, -1.42F, 0.0F, 0.0F, wR);
                        if (part.equals("leftItem")) return mix(value, 0.0F, 0.0F, 0.0F, wR);
                    }
                    if (type == TransformType.BEND) {
                        if (part.equals("leftLeg")) return mix(value, 0.95F, 0.0F, 0.0F, wR);
                        if (part.equals("rightLeg")) return mix(value, 0.15F, 0.0F, 0.0F, wR);
                        if (sword || support) return mix(value, 0.30F, 0.0F, 0.0F, wR);
                    }
                    if (type == TransformType.POSITION) {
                        if (part.equals("body")) return mix(value, 0.0F, -4.2F / 16, 2.0F / 16, wR); // the whole body moves in blocks, its parts in pixels
                        if (part.equals("leftLeg")) return mix(value, -0.5F, -1.0F, 2.4F, wR);
                        if (part.equals("rightLeg")) return mix(value, 0.5F, 0.0F, -2.2F, wR);
                        if (part.equals("rightItem") || part.equals("leftItem")) return mix(value, 0.0F, 0.0F, 0.0F, wR);
                    }
                } else if (age <= 22.0F) {
                    // Thrust Phase: Explosive forward lunge, blade locked straight, support arm swept back
                    float thrust = Mth.clamp((age - 6.0F) / 2.5F, 0, 1);
                    if (type == TransformType.ROTATION) {
                        if (part.equals("leftLeg")) return mix(value, -0.75F, 0.0F, 0.0F, wR);
                        if (part.equals("rightLeg")) return mix(value, 0.60F, 0.0F, 0.0F, wR);
                        if (part.equals("body")) return mix(value, 0.52F, 0.0F, 0.0F, wR);
                        if (part.equals("head")) return mix(value, -0.50F, 0.0F, 0.0F, wR);
                        if (sword) return mix(value, -1.68F, -0.05F * sign, 0.0F, wR);
                        if (support && p.getOffhandItem().isEmpty()) return mix(value, 0.55F, 0.25F * sign, 0.40F * sign, wR);
                        if (part.equals("rightItem")) return mix(value, -1.48F, 0.0F, 0.0F, wR);
                        if (part.equals("leftItem")) return mix(value, 0.0F, 0.0F, 0.0F, wR);
                    }
                    if (type == TransformType.BEND) {
                        if (part.equals("leftLeg")) return mix(value, 0.65F, 0.0F, 0.0F, wR);
                        if (part.equals("rightLeg")) return mix(value, 0.05F, 0.0F, 0.0F, wR);
                        if (sword || support) return mix(value, 0.10F, 0.0F, 0.0F, wR);
                    }
                    if (type == TransformType.POSITION) {
                        if (part.equals("body")) return mix(value, 0.0F, -2.8F / 16, 5.0F / 16 * thrust, wR);
                        if (part.equals("leftLeg")) return mix(value, -0.5F, -0.5F, 3.2F, wR);
                        if (part.equals("rightLeg")) return mix(value, 0.5F, 0.0F, -3.0F, wR);
                        if (part.equals("rightItem") || part.equals("leftItem")) return mix(value, 0.0F, 0.0F, 0.0F, wR);
                    }
                }
                return value;
            }

            if(type==TransformType.ROTATION){
                if(sword){
                    if(v.kind.equals("flame_fan") || v.kind.endsWith("sweep") || v.kind.equals("wide_cut"))return mix(value,-1.2F,(.9F-1.8F*t)*sign,-.15F*sign,w);
                    if(v.kind.equals("flame_barrage") || v.kind.equals("higashi") || v.kind.equals("steam_cut"))return mix(value,-2.6F+2.3F*t,-.25F*sign,-.2F*sign,w);
                    if(List.of("minami","sennen","jokaku","glacial_zone","ice_eruption","hydra_assault").contains(v.kind))return mix(value,-1.7F+1.4F*t,-.2F*sign,.15F*sign,w);
                    return mix(value,-1.55F+.5F*t,-.2F*sign,-.15F*sign,w);
                }
                if(support && p.getOffhandItem().isEmpty())return mix(value,-1.1F,.25F*sign,.2F*sign,w);
                if(part.equals("rightItem") || part.equals("leftItem"))return mix(value,0,0,0,w);
            }
            if(type==TransformType.BEND && (sword||support) || type==TransformType.POSITION && (part.equals("rightItem")||part.equals("leftItem")))return mix(value,0,0,0,w);
            return value;
        }
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){var p=Minecraft.getInstance().player;if(p==null)return;
        if(e.getHand()!=InteractionHand.MAIN_HAND){com.bleachmod.client.kido.NozarashiHands.other(e,p);return;}
        if(com.bleachmod.client.kido.NozarashiHands.hands(e,p)||com.bleachmod.client.kido.RyujinHands.hands(e,p)||com.bleachmod.client.kido.FrostHands.hands(e,p))return;
        var v=gesture(p);if(v==null||v.ice&&FrostChoreography.frost(v.kind)&&holds(p,v.kind)||RyujinSealedChoreography.sealed(v.kind))return;
        if(!v.ice){RyujinActionVisuals.hand(e.getPoseStack(),com.bleachmod.common.visual.RyujinChoreography.attack(v.kind,age(v,e.getPartialTick()),p.getMainArm()==HumanoidArm.RIGHT?1:-1));return;}
        float t=Mth.clamp(age(v,e.getPartialTick())/v.gesture,0,1),w=(float)Math.sin(t*Math.PI),sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        e.getPoseStack().translate(-sign*.18*w,.12*w,-.16*w);e.getPoseStack().mulPose(Axis.ZP.rotationDegrees(sign*(v.kind.equals("flame_fan")?70:-30)*w));
    }
    private static final class Types extends RenderType {
        private Types(){super("elemental_unused",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,4096,false,true,()->{},()->{});}
        static final RenderType MAGIC=create("elemental_construct",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,4096,false,true,CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setOutputState(PARTICLES_TARGET).createCompositeState(false));
    }
    private static void quad(VertexConsumer b,org.joml.Matrix4f m,Vec3 a,Vec3 c,Vec3 d,Vec3 e,int color){for(var p:List.of(a,c,d,e))b.vertex(m,(float)p.x,(float)p.y,(float)p.z).color((color>>16)&255,(color>>8)&255,color&255,color>>>24).endVertex();}
    private static void column(VertexConsumer b,org.joml.Matrix4f m,Vec3 p,double width,double height,int color){
        double x=p.x,z=p.z,y=p.y,w=width/2;
        quad(b,m,new Vec3(x-w,y,z-w),new Vec3(x+w,y,z-w),new Vec3(x+w,y+height,z-w),new Vec3(x-w,y+height,z-w),color);
        quad(b,m,new Vec3(x+w,y,z+w),new Vec3(x-w,y,z+w),new Vec3(x-w,y+height,z+w),new Vec3(x+w,y+height,z+w),color);
        quad(b,m,new Vec3(x-w,y,z+w),new Vec3(x-w,y,z-w),new Vec3(x-w,y+height,z-w),new Vec3(x-w,y+height,z+w),color);
        quad(b,m,new Vec3(x+w,y,z-w),new Vec3(x+w,y,z+w),new Vec3(x+w,y+height,z+w),new Vec3(x+w,y+height,z-w),color);
        quad(b,m,new Vec3(x-w,y+height,z-w),new Vec3(x+w,y+height,z-w),new Vec3(x+w,y+height,z+w),new Vec3(x-w,y+height,z+w),color);
    }
    private static void spike(VertexConsumer b,org.joml.Matrix4f m,Vec3 base,Vec3 direction,double width,double height,double alpha){
        if(height<.01 || alpha<.01)return;
        // The base is relative to the camera: who stands inside the ice still has to see out of it.
        alpha*=.14+.86*Mth.clamp((Math.sqrt(base.x*base.x+base.z*base.z)-width-1)/4,0,1);
        Vec3 tip=base.add(direction.scale(height*.15)).add(0,height,0);
        Vec3[] ring={base.add(-width,0,-width),base.add(width,0,-width),base.add(width,0,width),base.add(-width,0,width)};
        int[] colors={0x5EBFE9,0xBDEFFF,0x83D2F3,0xDDF9FF};
        for(int i=0;i<4;i++)quad(b,m,ring[i],ring[(i+1)%4],tip,tip,((int)(220*alpha)<<24)|colors[i]);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;var mc=Minecraft.getInstance();if(mc.level==null || mc.player==null){clear();return;}
        if(world!=mc.level){clear();return;}VIEWS.values().forEach(list->list.removeIf(v->age(v,0)>=v.duration));VIEWS.values().removeIf(List::isEmpty);
        if(VIEWS.isEmpty())return;var buffers=mc.renderBuffers().bufferSource();var b=buffers.getBuffer(Types.MAGIC);var matrix=e.getPoseStack().last().pose();var camera=e.getCamera().getPosition();
        for(var list:VIEWS.values())for(var v:list){if(!v.ice || mc.player.distanceToSqr(v.origin)>72*72)continue;float age=age(v,e.getPartialTick());var origin=v.origin.subtract(camera);
            if(v.kind.equals("sennen")){
                double grow=Mth.clamp(age/35,0,1),r=v.radius-(v.radius*.25)*Mth.clamp((age-35)/25,0,1);
                for(int i=0;i<18;i++){double a=i*Math.PI/9;var p=origin.add(Math.cos(a)*r,0,Math.sin(a)*r);spike(b,matrix,p,new Vec3(-Math.cos(a),0,-Math.sin(a)),1.2,grow*(12+(i%3)),1);}
            }else if(v.kind.equals("ice_eruption")){
                int index=0;for(var point:v.crystals){double distance=point.subtract(v.origin).dot(v.forward);double grow=com.bleachmod.common.visual.HydraMotion.stake(age-12-distance*30/32),fade=1-Mth.clamp((age-65)/25,0,1);
                    spike(b,matrix,point.subtract(camera),v.forward,1.1+distance*.035,(8+(index++%4)*2)*grow,fade);}
            }else if(v.kind.equals("ryusenka") && age>=18 && age<64){
                for(int id:v.targets){var target=mc.level.getEntity(id);if(target==null)continue;var center=target.position().subtract(camera);
                    double dissolve=1;
                    spike(b,matrix,center,new Vec3(0,0,1),1.0,3.5,dissolve);
                    for(int i=0;i<4;i++){double a=i*Math.PI/2;spike(b,matrix,center.add(Math.cos(a)*.9,0,Math.sin(a)*.9),new Vec3(-Math.cos(a),0,-Math.sin(a)),.35,2,dissolve);}
                }
}
        }
        buffers.endBatch(Types.MAGIC);
    }
}
