package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Custom player gesture and converging fire/condensing ice, driven by server snapshots. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class ZanpakutoReleaseAnimation {
    private record View(String identity, boolean bankai, int duration, long start) { }
    private static final Map<Integer,View> VIEWS=new HashMap<>();
    private static net.minecraft.client.multiplayer.ClientLevel world;
    private ZanpakutoReleaseAnimation() { }
    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("release"),4000,Animation::new);
        RyujinShikaiPose.init();
    }
    public static void clear() {VIEWS.clear();world=null;}
    public static void accept(int id,CompoundTag tag) {
        var level=Minecraft.getInstance().level;if(level==null)return;
        if(world!=level){clear();world=level;}
        String identity=tag.getString("identity"),form=tag.getString("form");
        int duration=tag.getInt("duration"),elapsed=tag.getInt("elapsed");
        if(!List.of("ryujin_jakka","hyorinmaru","senbonzakura","benihime","asauchi").contains(identity) || !List.of("shikai","bankai").contains(form)
                || duration!=(form.equals("bankai")?(identity.equals("hyorinmaru")?com.bleachmod.common.technique.HyorinmaruCinematicService.DURATION:60):24) || elapsed<0 || elapsed>=duration){VIEWS.remove(id);return;}
        VIEWS.put(id,new View(identity,form.equals("bankai"),duration,level.getGameTime()-elapsed));
    }
    private static View view(AbstractClientPlayer p) {
        var v=VIEWS.get(p.getId());
        if(v==null || !p.isAlive() || p.isSpectator() || world!=p.level() || p.level().getGameTime()-v.start>=v.duration
                || !PlayerCapability.get(p).map(d->d.getCharacter().getZanpakutoIdentity().equals(v.identity)).orElse(false))return null;
        return v;
    }
    public static float manifestationGrowth(AbstractClientPlayer p,float partial){var v=view(p);return v==null?1:Mth.clamp((progress(p,v,partial)-.66F)/.3F,0,1);}
    public static boolean active(AbstractClientPlayer p){return view(p)!=null;}
    public static float iceGrowth(AbstractClientPlayer p,float partial){var v=view(p);return v==null?1:Mth.clamp((progress(p,v,partial)*v.duration-com.bleachmod.common.visual.HyorinmaruTimeline.COMMIT)/92F,0,1);}
    /** Ticks since the Shikai of Ryujin Jakka began to open in this hand, or -1. */
    public static double flame(AbstractClientPlayer p,float partial){var v=view(p);return v==null||v.bankai||!v.identity.equals("ryujin_jakka")?-1:progress(p,v,partial)*v.duration;}
    /** Ticks since the Shikai of Hyorinmaru began to be released in this hand, or -1. */
    public static double frost(AbstractClientPlayer p,float partial){var v=view(p);return v==null||v.bankai||!v.identity.equals("hyorinmaru")?-1:progress(p,v,partial)*v.duration;}
    private static float progress(AbstractClientPlayer p,View v,float partial){return Mth.clamp((p.level().getGameTime()-v.start+partial)/v.duration,0,1);}
    private static float weight(float t){return Math.min(1,t*8)*Math.min(1,(1-t)*6);}
    private static Vec3f mix(Vec3f a,float x,float y,float z,float w){return new Vec3f(Mth.lerp(w,a.getX(),x),Mth.lerp(w,a.getY(),y),Mth.lerp(w,a.getZ(),z));}
    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer player;
        Animation(AbstractClientPlayer p){player=p;}
        @Override public boolean isActive(){return active(player);}
        @Override public void setupAnim(float partial){ }
        @Override public FirstPersonMode getFirstPersonMode(float partial){return FirstPersonMode.VANILLA;}
        @Override public Vec3f get3DTransform(String part,TransformType type,float partial,Vec3f value){
            var v=view(player);if(v==null)return value;
            float t=progress(player,v,partial),w=weight(t),sign=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
            if(List.of("senbonzakura","benihime","asauchi").contains(v.identity)){
                if(v.bankai && (v.identity.equals("senbonzakura") || v.identity.equals("benihime"))) return value;
                return RyujinActionVisuals.transform(player,com.bleachmod.common.visual.SignatureChoreography.release(v.identity,t*v.duration,v.duration,sign),part,type,value);
            }
            if(v.bankai && v.identity.equals("ryujin_jakka")) return value;
            if(v.identity.equals("ryujin_jakka"))return value; // RyujinShikaiPose has the body
            if(!v.bankai && v.identity.equals("hyorinmaru"))return value; // client.kido.CrescentBody has the body
            boolean sword=part.equals(sign>0?"rightArm":"leftArm"),seal=part.equals(sign>0?"leftArm":"rightArm");
            if(v.bankai && v.identity.equals("hyorinmaru")){
                // The rings open and throw his arms apart: from there on he stands as the Bankai stands (ch. 170).
                float age = t * v.duration, opened = com.bleachmod.common.visual.DaigurenPose.open(age);
                var held = opened < 1 ? grip(part, type, value, age, v.duration, sword, seal) : value;
                return opened <= 0 ? held : ElementalActionVisuals.stance(player, com.bleachmod.common.visual.DaigurenPose.release(age, sign), 1, part, type, held);
            }
            if(type==TransformType.ROTATION){
                if(sword){
                    return mix(value,-1.35F,-.25F*sign,-.2F*sign,w);
                }
                if(seal && player.getOffhandItem().isEmpty())return mix(value,-1.05F,.4F*sign,.35F*sign,w);
                if(part.equals("body"))return mix(value,0,-.12F*sign,0,w);
                if(part.equals("rightItem") || part.equals("leftItem"))return mix(value,0,0,0,w);
            }
            if((type==TransformType.POSITION && (part.equals("rightItem") || part.equals("leftItem")))
                    || type==TransformType.BEND && (sword||seal))return mix(value,0,0,0,w);
            return value;
        }
        /** Both hands on the sword and its point down, while the dragon is not his yet. */
        private Vec3f grip(String part,TransformType type,Vec3f value,float age,float duration,boolean sword,boolean seal){
            float poseW = com.bleachmod.common.visual.HyorinmaruPlayerPose.weight(age, duration);
            if(poseW <= 0.0F) return value;
            boolean leftMain = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
            boolean item = part.equals(leftMain ? "leftItem" : "rightItem");
            if(seal && !player.getOffhandItem().isEmpty()) return value;

            if(type == TransformType.POSITION){
                if(item){
                    var target = com.bleachmod.common.visual.HyorinmaruPlayerPose.itemPosition(leftMain);
                    return mix(value, (float)target.x, (float)target.y, (float)target.z, poseW);
                }
                if(part.equals("body")) return mix(value, 0, 0, 0, poseW);
            }
            if(type == TransformType.BEND){
                if(sword || seal || part.equals("rightLeg") || part.equals("leftLeg")) return mix(value, 0, 0, 0, poseW);
            }
            if(type == TransformType.ROTATION){
                if(sword){
                    var rot = com.bleachmod.common.visual.HyorinmaruPlayerPose.mainArm(leftMain, age).rotation();
                    return mix(value, (float)rot.x, (float)rot.y, (float)rot.z, poseW);
                }
                if(seal){
                    var rot = com.bleachmod.common.visual.HyorinmaruPlayerPose.supportArm(leftMain, age).rotation();
                    return mix(value, (float)rot.x, (float)rot.y, (float)rot.z, poseW);
                }
                if(item){
                    var rot = com.bleachmod.common.visual.HyorinmaruPlayerPose.itemRotation(leftMain);
                    return mix(value, (float)rot.x, (float)rot.y, (float)rot.z, poseW);
                }
                if(part.equals("body")){
                    var rot = com.bleachmod.common.visual.HyorinmaruPlayerPose.body(leftMain, age);
                    return mix(value, (float)rot.x, (float)rot.y, (float)rot.z, poseW);
                }
                if(part.equals("head")){
                    var rot = com.bleachmod.common.visual.HyorinmaruPlayerPose.head(leftMain, age);
                    return mix(value, (float)rot.x, (float)rot.y, (float)rot.z, poseW);
                }
                if(part.equals("rightLeg") || part.equals("leftLeg")){
                    return mix(value, 0, 0, 0, poseW);
                }
            }
            return value;
        }
    }
    @SubscribeEvent public static void fov(net.minecraftforge.client.event.ComputeFovModifierEvent e){
        if(!com.bleachmod.client.ClientVisualConfig.CINEMATIC_FOV.get() || !(e.getPlayer() instanceof AbstractClientPlayer p))return;
        var v=view(p);if(v==null || !v.bankai)return;
        float t=progress(p,v,Minecraft.getInstance().getFrameTime());
        e.setNewFovModifier(e.getNewFovModifier()*(1-.08F*(float)Math.sin(t*Math.PI)));
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){
        var p=Minecraft.getInstance().player;if(p==null || e.getHand()!=InteractionHand.MAIN_HAND)return;
        var v=view(p);if(v==null)return;
        if(List.of("senbonzakura","benihime","asauchi").contains(v.identity)){
            if(v.bankai && (v.identity.equals("senbonzakura") || v.identity.equals("benihime"))) return;
            RyujinActionVisuals.hand(e.getPoseStack(),com.bleachmod.common.visual.SignatureChoreography.release(v.identity,progress(p,v,e.getPartialTick())*v.duration,v.duration,p.getMainArm()==HumanoidArm.RIGHT?1:-1));
            return;
        }
        if(v.bankai && v.identity.equals("ryujin_jakka")){RyujinActionVisuals.hand(e.getPoseStack(),com.bleachmod.common.visual.RyujinChoreography.release(progress(p,v,e.getPartialTick())*v.duration,p.getMainArm()==HumanoidArm.RIGHT?1:-1));return;}
        if(v.bankai && v.identity.equals("hyorinmaru")){
            float age = progress(p, v, e.getPartialTick()) * v.duration;
            float poseW = com.bleachmod.common.visual.HyorinmaruPlayerPose.weight(age, v.duration) * (1 - com.bleachmod.common.visual.DaigurenPose.open(age));
            if(poseW > 0.0F){
                float sign = p.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                var pose = e.getPoseStack();
                pose.translate(-sign * 0.18F * poseW, -0.16F * poseW, -0.22F * poseW);
                pose.mulPose(Axis.XP.rotationDegrees(-32.0F * poseW));
                pose.mulPose(Axis.YP.rotationDegrees(sign * 18.0F * poseW));
                pose.mulPose(Axis.ZP.rotationDegrees(sign * 12.0F * poseW));
                return;
            }
        }
        if(v.identity.equals("ryujin_jakka"))return; // and the hand
        if(!v.bankai && v.identity.equals("hyorinmaru"))return; // and the hand
        float w=weight(progress(p,v,e.getPartialTick())),sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var pose=e.getPoseStack();
        pose.translate(-sign*.2*w,-.05*w,-.1*w);
        pose.mulPose(Axis.ZP.rotationDegrees(sign*(v.bankai && v.identity.equals("ryujin_jakka")?75:20)*w));
        pose.mulPose(Axis.XP.rotationDegrees(-15*w));
    }
}
