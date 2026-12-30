package com.bleachmod.common.technique;

import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.network.*;
import com.bleachmod.common.network.s2c.*;
import com.bleachmod.common.visual.SenbonGeometry;
import com.bleachmod.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.bleachmod.common.network.s2c.BenihimeFrameS2C.*;

@Mod.EventBusSubscriber(modid=Reference.MOD_ID)
public final class BenihimeTechniqueService {
    private static final Map<UUID,State> ACTIVE=new HashMap<>();
    private record Support(ServerLevel level,long until) { }
    private static final Map<UUID,Support> SUPPORT=new HashMap<>();
    private static final class Action {
        final int slot;final long start;final Vec3 origin,forward;Vec3 end;final Set<UUID> hits=new HashSet<>();UUID recipient;int pulse=-1;Net detonationNet;Way way;double radius=4;int art;
        Action(int slot,long now,Vec3 o,Vec3 f,Vec3 e){this.slot=slot;start=now;origin=o;forward=f;end=e;}
    }
    private static final class Net {
        final Vec3 center;final long start;final int art;final Map<UUID,Vec3> captured=new LinkedHashMap<>();
        Net(Vec3 c,long now,int art){center=c;start=now;this.art=art;}
    }
    /** Where a path goes, corner by corner. Along the floor there may be steps. */
    private record Way(List<Vec3> legs,boolean floor) { }
    private static final class Corridor {
        final List<Vec3> legs;final int art;final Vec3 from,to;final long start;final boolean airborne;final Set<UUID> used=new HashSet<>();
        Corridor(List<Vec3> legs,long n,boolean airborne,int art){this.legs=legs;this.art=art;from=legs.get(0);to=legs.get(legs.size()-1);start=n;this.airborne=airborne;}
        /** One block above the ground, all along it. */
        boolean meets(AABB box){for(int i=1;i<legs.size();i++)if(box.clip(legs.get(i-1).add(0,1,0),legs.get(i).add(0,1,0)).isPresent())return true;return false;}
        AABB around(){var box=new AABB(from,to);for(var leg:legs)box=box.minmax(new AABB(leg,leg));return box;}
    }
    /** Drawing of who is exposed since the same tick. */
    private record Mark(int art,long until) { }
    private static final class State {
        final List<Mark> marks=new ArrayList<>();
        final ServerPlayer owner;final ServerLevel level;final String form;int warning;Action action;Net net;Corridor path;
        LivingEntity bound;int boundArt;long boundUntil,decoyUntil;net.minecraft.world.entity.decoration.ArmorStand decoy;
        float shield;int ward;long shieldUntil,buffUntil,nextSelf,nextAura,frameTick=Long.MIN_VALUE;int charges,frames;final Map<UUID,Long> exposed=new HashMap<>();
        State(ServerPlayer p,String form){owner=p;level=p.serverLevel();this.form=form;nextSelf=level.getGameTime()+20;nextAura=level.getGameTime()+40;}
        void draw(int kind,Vec3 o,Vec3 end,double radius,double progress,int variant){
            long now=level.getGameTime();if(frameTick!=now){frameTick=now;frames=0;}
            if(frames>=4 || !level.hasChunkAt(BlockPos.containing(o)))return;
            var m=new BenihimeFrameS2C(owner.getId(),kind,o,end,SenbonGeometry.forward(owner.getYRot()),(float)radius,(float)Math.max(0,Math.min(1,progress)),variant);
            if(!m.valid())return;frames++;
            for(var observer:level.players())if(observer.position().distanceToSqr(o)<80*80)NetworkHandler.sendToPlayer(m,observer);
        }
    }
    private BenihimeTechniqueService() { }
    public static boolean equipped(ServerPlayer p,PlayerData d){return !SheathedWeapon.is(p.getMainHandItem()) && CharacterData.BENIHIME.equals(d.getCharacter().getZanpakutoIdentity()) && p.getMainHandItem().is(ModItems.BENIHIME.get());}
    private static boolean valid(ServerPlayer p,PlayerData d){String form=d.getCharacter().getActiveForm();return p.isAlive() && !p.isSpectator() && d.getStatus().hasCreatedCharacter()
            && equipped(p,d) && Reference.RACE_SHINIGAMI.equals(d.getCharacter().getRace()) && "zanpakuto".equals(d.getCharacter().getActiveFormGroup())
            && (form.equals("sealed") || form.equals("shikai") || form.equals("bankai")) && TransformationsHelper.isUnlocked(d,"zanpakuto",form);}
    private static State current(ServerPlayer p){var s=ACTIVE.get(p.getUUID());return s!=null && s.owner==p && s.level==p.serverLevel()?s:null;}
    private static State state(ServerPlayer p,PlayerData d){var s=current(p);if(s==null || !s.form.equals(d.getCharacter().getActiveForm())){cancel(p);s=new State(p,d.getCharacter().getActiveForm());ACTIVE.put(p.getUUID(),s);}return s;}
    private static boolean legitimate(State s){return s!=null && PlayerCapability.get(s.owner).map(d->valid(s.owner,d) && s.form.equals(d.getCharacter().getActiveForm())).orElse(false);}
    public static boolean busy(ServerPlayer p){var s=current(p);return legitimate(s) && s.action!=null;}
    public static boolean ward(ServerPlayer p){var s=current(p);return legitimate(s) && s.shield>0 && s.shieldUntil>s.level.getGameTime();}
    public static boolean healable(ServerPlayer owner,LivingEntity target){
        if(!target.isAlive() || target.isSpectator() || target.level()!=owner.level())return false;
        if(target==owner)return true;
        if(target instanceof ServerPlayer)return owner.getTeam()!=null && owner.isAlliedTo(target);
        return target instanceof TamableAnimal pet && pet.isTame() && owner.getUUID().equals(pet.getOwnerUUID());
    }
    public static float damageBonus(ServerPlayer p,LivingEntity target){var s=current(p);if(!legitimate(s))return 0;long now=s.level.getGameTime();
        return (s.exposed.getOrDefault(target.getUUID(),0L)>now?BenihimePolicy.EXPOSURE:0)
                +(!MasteryPracticeService.isTechniqueDamage() && s.charges>0 && s.buffUntil>now?BenihimePolicy.MELEE_BONUS:0);}
    public static void damageApplied(ServerPlayer p,LivingEntity target){var s=current(p);if(legitimate(s) && !MasteryPracticeService.isTechniqueDamage() && s.charges>0 && s.buffUntil>s.level.getGameTime() && TechniqueTargets.allowed(p,target)){s.charges--;
        s.draw(INCISION,target.position(),target.position(),2.5,1,2);
        for(var nearby:enemies(s,target.position(),2.5)){Vec3 push=nearby.position().subtract(p.position()).multiply(1,0,1).normalize().scale(.45);nearby.push(push.x,.12,push.z);nearby.hurtMarked=true;}
        SyncHelper.resources(p);}}
    private static boolean loaded(ServerLevel level,Vec3 a,Vec3 b){return level.hasChunksAt(BlockPos.containing(Math.min(a.x,b.x),Math.min(a.y,b.y),Math.min(a.z,b.z)),BlockPos.containing(Math.max(a.x,b.x),Math.max(a.y,b.y),Math.max(a.z,b.z)));}
    private static boolean line(State s,Vec3 a,Vec3 b){return loaded(s.level,a,b) && s.level.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,s.owner)).getType()==HitResult.Type.MISS;}
    private static Vec3 aim(ServerPlayer p,double range){Vec3 a=p.getEyePosition(),b=a.add(p.getLookAngle().scale(range));if(!loaded(p.serverLevel(),a,b) || !p.level().getWorldBorder().isWithinBounds(BlockPos.containing(b)))return null;
        var hit=p.level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));return hit.getLocation().add(hit.getType()==HitResult.Type.MISS?Vec3.ZERO:Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.15));}
    /** Net origins denote the surface, never a point below the visible floor. */
    private static Vec3 netAim(ServerPlayer p){
        Vec3 point=aim(p,BenihimePolicy.NET_RANGE);if(point==null)return null;
        Vec3 top=point.add(0,2,0),bottom=point.add(0,-4,0);
        if(!loaded(p.serverLevel(),top,bottom))return null;
        var ground=p.level().clip(new ClipContext(top,bottom,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        return ground.getType()==HitResult.Type.MISS?point:ground.getLocation().add(0,.1,0);
    }
    private static double netRadius(Net net,long now){return BenihimePolicy.netRadius(now-net.start);}
    /** Whatever was being drawn of these goes with them. */
    private static void dropNet(State s){if(s.net!=null)BenihimeArtService.end(s.net.art,null);s.net=null;}
    private static void dropPath(State s){if(s.path!=null)BenihimeArtService.end(s.path.art,null);s.path=null;}
    /** They are exposed from now on, by so many cuts; an older drawing of them gives way to this one. */
    private static void mark(State s,List<LivingEntity> opened,int cuts,Vec3 at,long now){
        if(opened.isEmpty())return;var ids=opened.stream().map(LivingEntity::getId).collect(java.util.stream.Collectors.toSet());for(var old:s.marks)BenihimeArtService.keep(old.art,id->!ids.contains(id));
        int art=BenihimeArtService.open(s.owner,BenihimeArtS2C.EXPOSED,at,at,cuts);BenihimeArtService.change(art,BenihimeArtS2C.EXPOSED,cuts,opened);s.marks.add(new Mark(art,now+EXPOSED_TICKS));
    }
    private static final int EXPOSED_TICKS=60;
    private static void dropWard(State s){BenihimeArtService.end(s.ward,null);s.ward=0;}
    private static void dropBound(State s){BenihimeArtService.end(s.boundArt,null);s.boundArt=0;s.bound=null;}
    private static void dropAction(State s){if(s.action!=null)BenihimeArtService.end(s.action.art,s.action.slot==1?s.action.end:null);s.action=null;}
    /** Radial field visibility comes from the field, independently of the caster's direction or position. */
    private static List<LivingEntity> netTargets(State s,Vec3 center,double radius){
        return s.level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(radius+1,4,radius+1),e->TechniqueTargets.allowed(s.owner,e))
                .stream().filter(e->SenbonGeometry.inside(center,e.position(),radius,3))
                .filter(e->line(s,center.add(0,.9,0),e.getBoundingBox().getCenter())).limit(BenihimePolicy.MAX_TARGETS).toList();
    }
    private static List<LivingEntity> enemies(State s,Vec3 center,double radius){return s.level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(radius+1),e->TechniqueTargets.allowed(s.owner,e) && s.owner.hasLineOfSight(e))
            .stream().filter(e->SenbonGeometry.inside(center,e.position(),radius,3)).filter(e->line(s,center.add(0,.3,0),e.getBoundingBox().getCenter())).limit(BenihimePolicy.MAX_TARGETS).toList();}
    private static List<LivingEntity> threadTargets(State s,Action a){
        return s.level.getEntitiesOfClass(LivingEntity.class,new AABB(a.origin,a.end).inflate(a.slot==4?3.2:1.0),e->TechniqueTargets.allowed(s.owner,e))
                .stream().filter(e->e.getBoundingBox().getCenter().subtract(a.origin).dot(a.forward)>=0)
                .filter(e->e.getBoundingBox().inflate(a.slot==4?2.7:.6).contains(a.origin)||e.getBoundingBox().inflate(a.slot==4?2.7:.6).clip(a.origin,a.end).isPresent())
                .filter(e->line(s,a.origin,e.getBoundingBox().getCenter())).limit(BenihimePolicy.MAX_TARGETS).toList();
    }
    private static void hurt(State s,LivingEntity t,float damage,int slot){MasteryPracticeService.hurt(s.owner,t,s.owner.damageSources().playerAttack(s.owner),damage,slot);}
    private static void spell(State s,LivingEntity t,float damage,int slot){MasteryPracticeService.spell(s.owner,t,s.owner.damageSources().playerAttack(s.owner),damage,slot);}
    private static int cooldown(StatusData d,int slot){return switch(slot){case 1->d.getTechniqueSlot1CooldownTicks();case 2->d.getTechniqueSlot2CooldownTicks();case 3->d.getTechniqueSlot3CooldownTicks();default->d.getTechniqueSlot4CooldownTicks();};}
    private static void cooldown(StatusData d,int slot,int ticks){switch(slot){case 1->d.setTechniqueSlot1CooldownTicks(ticks);case 2->d.setTechniqueSlot2CooldownTicks(ticks);case 3->d.setTechniqueSlot3CooldownTicks(ticks);default->d.setTechniqueSlot4CooldownTicks(ticks);}}
    private static boolean fail(ServerPlayer p,int slot,String key){TechniqueRefusal.send(p,slot,Component.translatable("message.bleachmod.benihime."+key));return false;}
    private static boolean refuse(ServerPlayer p,int slot,TechniqueRefusal.Reason reason){TechniqueRefusal.send(p,slot,reason,0);return false;}
    public static boolean executeSlot(ServerPlayer p,PlayerData d,int slot){
        if(!TechniqueProgression.authorize(p,d,slot))return false;
        if(d.getStatus().isActionCharging())return refuse(p,slot,TechniqueRefusal.Reason.CHARGING);
        if(p.isUsingItem())return refuse(p,slot,TechniqueRefusal.Reason.BUSY);
        if(!valid(p,d))return refuse(p,slot,TechniqueRefusal.Reason.OTHER);
        var s=state(p,d);boolean bankai=s.form.equals("bankai"),sealed=s.form.equals("sealed");long now=s.level.getGameTime();
        if(s.action!=null)return fail(p,slot,"busy");
        if(cooldown(d.getStatus(),slot)>0){TechniqueRefusal.send(p,slot,TechniqueRefusal.Reason.COOLDOWN,(cooldown(d.getStatus(),slot)+19)/20);return false;}
        if(s.net!=null && (now-s.net.start>=BenihimePolicy.NET_TICKS || p.position().distanceToSqr(s.net.center)>BenihimePolicy.AREA*BenihimePolicy.AREA))dropNet(s);
        if(!bankai && !sealed && slot==2 && ward(p))return fail(p,slot,"busy");
        if(bankai && slot==3 && d.getStatus().getBenihimePathCharges()==0)return fail(p,slot,"cooldown");
        Vec3 origin=p.position().add(0,1,0),f=p.getLookAngle().normalize(),end=origin;LivingEntity recipient=p;
        if(!bankai && !sealed && slot==3 || bankai && slot==1){var enemy=bankai?aimedEnemy(s,16):null;if(enemy!=null && enemy.distanceToSqr(p)>16*16)enemy=null;end=enemy!=null?enemy.position():bankai?aim(p,16):netAim(p);if(end==null)return fail(p,slot,"target");}
        if(!bankai && !sealed && slot==4)end=s.net==null?aim(p,18):s.net.center;
        if(bankai && slot==2){recipient=healingTarget(s);if(recipient.getHealth()>=recipient.getMaxHealth())return fail(p,slot,"full_health");end=recipient.position().add(0,1,0);}
        Way way=null;if(bankai && slot==3){way=pathWay(p);if(way==null)return fail(p,slot,"path");end=way.legs.get(way.legs.size()-1);}
        if(bankai && slot==4){end=netAim(p);if(end==null)return fail(p,slot,"target");}
        if(sealed){
            if(slot==1||slot==2)end=aim(p,slot==1?4:22);
            if(slot==3){recipient=aimedEnemy(s,18);if(recipient==null)recipient=aimedEnemy(s,18,RODS_SLACK);if(recipient==null){BenihimeArtService.spark(p);return fail(p,slot,"target");}end=recipient.position();}
            if(slot==4){
                var enemy=aimedEnemy(s,BenihimePolicy.HADO91_RANGE);
                end=enemy!=null?enemy.position():aim(p,BenihimePolicy.HADO91_RANGE);
                if(end==null)return fail(p,slot,"target");
            }
        }
        if(end==null)return fail(p,slot,"target");
        var def=TechniqueDefinitions.require(CharacterData.BENIHIME,s.form,slot);
        if(TechniqueCost.refuse(p,slot,0,d.getResources(),def.cost()) || !d.getResources().consumeReiatsu(def.cost()))return false;if(bankai && slot==3){boolean last=d.getStatus().getBenihimePathCharges()==1;d.getStatus().useBenihimePath();dropPath(s);if(last)cooldown(d.getStatus(),slot,def.cooldownTicks());}
        else cooldown(d.getStatus(),slot,def.cooldownTicks());
        if(!bankai && !sealed && slot==2){s.shield=BenihimePolicy.SHIELD_CAPACITY;s.shieldUntil=now+BenihimePolicy.SHIELD_TICKS;d.getGuard().release();dropWard(s);s.ward=BenihimeArtService.open(p,BenihimeArtS2C.SHIELD,p.position(),p.position(),s.shield);}

        else {s.action=new Action(slot,now,origin,f,end);s.action.way=way;if(!sealed && !bankai && slot==3)s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.STITCH,com.bleachmod.common.visual.WarningArea.circle(BenihimePolicy.NET_RADIUS).between(-3,3),end,.9F,20,0);if(bankai && slot==4)s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.STITCH,com.bleachmod.common.visual.WarningArea.circle(BenihimePolicy.FINAL_RADIUS).between(-3,3),end,.9F,12,BenihimePolicy.FINAL_TICKS-12);if(bankai && slot==2||sealed && slot==3)s.action.recipient=recipient.getUUID();if(!bankai && !sealed && slot==4 && s.net!=null){s.action.detonationNet=s.net;s.action.radius=netRadius(s.net,now);s.action.art=s.net.art;BenihimeArtService.change(s.net.art,BenihimeArtS2C.FIRE,s.action.radius,s.net.captured.keySet().stream().map(s.level::getEntity).filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).toList());s.net=null;}
            if(s.form.equals("shikai") && slot==1)s.action.art=BenihimeArtService.open(p,BenihimeArtS2C.NAKE,origin,s.level.clip(new ClipContext(origin,origin.add(f.scale(BenihimePolicy.SHOT_RANGE)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation(),0);
            if(s.form.equals("shikai") && slot==4 && s.action.detonationNet==null)s.action.art=BenihimeArtService.open(p,BenihimeArtS2C.LASH,origin,end,0);
            if(s.form.equals("shikai") && slot==3)s.action.art=BenihimeArtService.open(p,BenihimeArtS2C.NET,p.position(),end,(float)BenihimePolicy.NET_RADIUS);
            if(bankai)s.action.art=switch(slot){
                case 1->BenihimeArtService.open(p,BenihimeArtS2C.CUT,origin,end,4);
                case 2->BenihimeArtService.open(p,BenihimeArtS2C.MEND,origin,end,1);
                case 3->BenihimeArtService.open(p,BenihimeArtS2C.PATH,p.position(),end,!way.floor && Math.abs(f.y)>.2?1:0);
                default->BenihimeArtService.open(p,BenihimeArtS2C.STITCH,origin,end,(float)BenihimePolicy.FINAL_RADIUS);};
            if(sealed){
                s.action.art=switch(slot){
                    case 1->BenihimeArtService.open(p,BenihimeArtS2C.DRAW,origin,end,4);
                    case 2->BenihimeArtService.open(p,BenihimeArtS2C.BEAM,origin,end,0);
                    case 3->BenihimeArtService.open(p,BenihimeArtS2C.RODS,origin,end,0);
                    default->BenihimeArtService.open(p,BenihimeArtS2C.SENJU,p.position(),end,(float)BenihimePolicy.HADO91_RADIUS);};
                if(slot==3)BenihimeArtService.change(s.action.art,BenihimeArtS2C.RODS,0,List.of(recipient));
                if(slot==4)s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.SENJU,com.bleachmod.common.visual.WarningArea.circle(BenihimePolicy.HADO91_RADIUS).between(-3.5,3.5),end,.9F,BenihimePolicy.HADO91_TICKS,0);
            }
            if(bankai && slot==2)BenihimeArtService.change(s.action.art,BenihimeArtS2C.MEND,1,List.of(recipient));}
        s.level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,p.getSoundSource(),.65F,bankai?.65F:1.15F);SignatureAnimationService.play(p,def.id(),!bankai && !sealed && slot==4 && s.action.detonationNet!=null?16:com.bleachmod.common.visual.SignatureChoreography.duration(def.id()));SyncHelper.resources(p);return true;
    }
    private static LivingEntity healingTarget(State s){Vec3 from=s.owner.getEyePosition(),to=from.add(s.owner.getLookAngle().scale(BenihimePolicy.HEAL_RANGE));
        return s.level.getEntitiesOfClass(LivingEntity.class,new AABB(from,to).inflate(1),e->healable(s.owner,e) && e!=s.owner && s.owner.hasLineOfSight(e))
                .stream().filter(e->e.getBoundingBox().inflate(.4).clip(from,to).isPresent()).min(Comparator.comparingDouble(s.owner::distanceToSqr)).orElse(s.owner);}
    /** The six rods forgive an aim this far from the body, once nobody is right under it. */
    private static final double RODS_SLACK=1;
    private static LivingEntity aimedEnemy(State s,double range){return aimedEnemy(s,range,.5);}
    private static LivingEntity aimedEnemy(State s,double range,double slack){
        Vec3 from=s.owner.getEyePosition(),to=aim(s.owner,range);if(to==null)return null;
        return s.level.getEntitiesOfClass(LivingEntity.class,new AABB(from,to).inflate(slack+.1),e->TechniqueTargets.allowed(s.owner,e))
                .stream().filter(e->e.getBoundingBox().inflate(slack).clip(from,to).isPresent()&&s.owner.hasLineOfSight(e))
                .min(Comparator.comparingDouble(s.owner::distanceToSqr)).orElse(null);
    }
    /** The lowest look, as a sine, that still means along the floor for who stands on it: thirty degrees. */
    private static final double PATH_FLOOR=-.5,PATH_STEP=1;
    /** From where he stands to where it ends. Along the floor it goes up and down its steps; any other way is straight. */
    private static Way pathWay(ServerPlayer p){
        Vec3 f=p.getLookAngle().normalize();
        if(f.y<0 && f.y>=PATH_FLOOR && !p.level().noCollision(p,p.getBoundingBox().move(0,-.1,0))){
            var legs=floorLegs(p,new Vec3(f.x,0,f.z).normalize());if(legs!=null)return new Way(legs,true);
        }
        Vec3 end=pathEnd(p,f,BenihimePolicy.PATH_RANGE);return end==null?null:new Way(List.of(p.position(),end),false);
    }
    private static List<Vec3> floorLegs(ServerPlayer p,Vec3 f){
        if(p.isPassenger() || p.isSleeping() || p.isFallFlying())return null;
        var level=p.serverLevel();Vec3 start=p.position(),at=start;var legs=new ArrayList<Vec3>(List.of(start));int kept=1;
        if(!loaded(level,start.add(0,-3,0),start.add(f.scale(BenihimePolicy.PATH_RANGE)).add(0,3,0)))return null;
        for(double done=.5;done<=BenihimePolicy.PATH_RANGE;done+=.5){
            Vec3 on=start.add(f.scale(done)),next=new Vec3(on.x,at.y,on.z);
            if(!swept(p,at,next)){ // a step: up first, then on
                double up=0;for(double h=.25;h<=PATH_STEP && up==0;h+=.25)if(swept(p,at,at.add(0,h,0)) && swept(p,at.add(0,h,0),next.add(0,h,0)))up=h;
                if(up==0)break;legs.add(at=at.add(0,up,0));next=next.add(0,up,0);
            }
            if(next.y<level.getMinBuildHeight() || p.getBoundingBox().move(next.subtract(start)).maxY>level.getMaxBuildHeight() || !level.getWorldBorder().isWithinBounds(p.getBoundingBox().move(next.subtract(start))))break;
            legs.add(at=next);
            var support=level.clip(new ClipContext(at.add(0,.1,0),at.add(0,-2.1,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));if(support.getType()==HitResult.Type.MISS)continue; // over a hole it goes on, but it does not end there
            Vec3 down=support.getLocation().add(0,.02,0);if(down.y<at.y-.03 && swept(p,at,down))legs.add(at=down);
            if(at.y-support.getLocation().y<.1)kept=legs.size();
        }
        if(kept==1 || legs.get(kept-1).subtract(start).multiply(1,0,1).lengthSqr()<.99)return null;
        var way=new ArrayList<Vec3>();for(var leg:legs.subList(0,kept)){int n=way.size();if(n>1 && way.get(n-1).subtract(way.get(n-2)).normalize().dot(leg.subtract(way.get(n-1)).normalize())>.99999)way.remove(n-1);way.add(leg);}
        return List.copyOf(way);
    }
    /** Nothing in the way of his body from one place to the other. */
    private static boolean swept(ServerPlayer p,Vec3 a,Vec3 b){return p.level().noCollision(p,p.getBoundingBox().move(a.subtract(p.position())).expandTowards(b.subtract(a)));}
    private static Vec3 pathEnd(ServerPlayer p,Vec3 direction,double range){
        if(p.isPassenger() || p.isSleeping() || p.isFallFlying())return null;
        Vec3 f=direction;
        for(double distance=range;distance>=1;distance-=.5){Vec3 candidate=p.position().add(f.scale(distance));
            var box=p.getBoundingBox().move(candidate.subtract(p.position()));var sweep=p.getBoundingBox().expandTowards(candidate.subtract(p.position()));
            if(box.minY<p.level().getMinBuildHeight() || box.maxY>p.level().getMaxBuildHeight() || !loaded(p.serverLevel(),p.position(),candidate) || !p.level().getWorldBorder().isWithinBounds(box) || !p.level().noCollision(p,sweep))continue;
            if(Math.abs(f.y)>.2)return candidate;
            var support=p.level().clip(new ClipContext(candidate.add(0,.1,0),candidate.add(0,-2.1,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
            if(support.getType()!=HitResult.Type.MISS){Vec3 dest=support.getLocation().add(0,.02,0);if(p.level().noCollision(p,p.getBoundingBox().move(dest.subtract(p.position()))))return dest;}
        }return null;
    }
    public static void tick(ServerPlayer p,PlayerData d){
        if(!valid(p,d)){cancel(p);return;}var s=state(p,d);long now=s.level.getGameTime();
        s.exposed.values().removeIf(until->until<=now);s.marks.removeIf(m->{if(m.until>now)return false;BenihimeArtService.end(m.art,null);return true;});if(s.buffUntil<=now)s.charges=0;if(s.shieldUntil<=now){s.shield=0;dropWard(s);}
        if(d.getGuard().broken() && s.action!=null){dropAction(s);com.bleachmod.common.AreaWarnings.end(s.warning);SignatureAnimationService.cancel(p,CharacterData.BENIHIME);}
        if(s.action!=null)tickAction(s,now);
        if(s.net!=null)tickNet(s,now);
        if(s.path!=null)tickPath(s,now);
        if(s.bound!=null){
            if(now>=s.boundUntil||!TechniqueTargets.allowed(p,s.bound)||p.distanceToSqr(s.bound)>22*22)dropBound(s);
            else{
                s.bound.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,8,s.bound instanceof ServerPlayer || !s.bound.canChangeDimensions()?1:4,false,false,true));}
        }
        if(s.decoy!=null && (now>=s.decoyUntil||!s.decoy.isAlive()||p.distanceToSqr(s.decoy)>32*32)){s.decoy.discard();s.decoy=null;}
        if(s.charges>0 && now%4==0)s.draw(BUFF,p.position(),p.position(),1,(s.buffUntil-now)/(double)BenihimePolicy.BUFF_TICKS,s.charges);
        if(s.form.equals("bankai")){
            if(now%2==0){var a=s.action;s.draw(QUEEN,p.position(),a==null?p.position():a.end,BenihimePolicy.AREA,a==null?0:(now-a.start)/(double)(a.slot==1?24:a.slot==2?30:a.slot==3?6:60),a==null?0:a.slot);}
            tickRegeneration(s,now);
        }
    }
    private static void tickAction(State s,long now){Action a=s.action;int age=(int)(now-a.start);boolean bankai=s.form.equals("bankai");
        if(s.form.equals("sealed")){
            switch(a.slot){
                case 1->{
                    if(age==6){var cut=threadTargets(s,a);for(var t:cut)hurt(s,t,BenihimePolicy.CANE_DAMAGE,1);BenihimeArtService.hurt(a.art,BenihimeArtS2C.HIT,a.end,cut);}
                    if(age>=16)dropAction(s);}
                case 2->{
                    if(age==8)for(var t:s.level.getEntitiesOfClass(LivingEntity.class,new AABB(a.origin,a.end).inflate(.6),e->TechniqueTargets.allowed(s.owner,e)).stream().sorted(Comparator.comparingDouble(e->e.distanceToSqr(a.origin))).limit(BenihimePolicy.MAX_TARGETS).toList())
                        if((t.getBoundingBox().inflate(.25).contains(a.origin)||t.getBoundingBox().inflate(.25).clip(a.origin,a.end).isPresent())&&line(s,a.origin,t.getBoundingBox().getCenter())){spell(s,t,BenihimePolicy.BYAKURAI_DAMAGE,2);BenihimeArtService.hurt(a.art,BenihimeArtS2C.HIT,t.getBoundingBox().getCenter(),List.of(t));break;}
                    if(age>=18)dropAction(s);}
                case 3->{if(age>=12){var t=s.level.getEntity(a.recipient);
                    if(t instanceof LivingEntity living&&TechniqueTargets.allowed(s.owner,living)&&s.owner.distanceToSqr(living)<=18*18&&s.owner.hasLineOfSight(living)){
                        if(s.bound!=null)dropBound(s);
                        int held=living instanceof ServerPlayer||!living.canChangeDimensions()?24:60;s.bound=living;s.boundUntil=now+held;
                        s.boundArt=a.art;a.art=0;BenihimeArtService.change(s.boundArt,BenihimeArtS2C.HELD,held,List.of(living));MasteryPracticeService.control(s.owner,living,3);}
                    dropAction(s);}}
                case 4->{
                    if(age==BenihimePolicy.HADO91_TICKS){
                        s.level.playSound(null,BlockPos.containing(a.end),SoundEvents.GENERIC_EXPLODE,s.owner.getSoundSource(),.8F,1.35F);
                        var targets=s.level.getEntitiesOfClass(LivingEntity.class,new AABB(a.end,a.end).inflate(BenihimePolicy.HADO91_RADIUS+1),e->TechniqueTargets.allowed(s.owner,e))
                                .stream().filter(e->SenbonGeometry.inside(a.end,e.position(),BenihimePolicy.HADO91_RADIUS,3.5))
                                .filter(e->line(s,a.end.add(0,.3,0),e.getBoundingBox().getCenter()))
                                .limit(BenihimePolicy.HADO91_MAX_TARGETS).toList();
                        for(var t:targets)spell(s,t,BenihimePolicy.HADO91_DAMAGE,4);
                        BenihimeArtService.hurt(a.art,BenihimeArtS2C.BLAST,a.end,targets);
                    }
                    if(age>=BenihimePolicy.HADO91_TICKS)dropAction(s);
                }
            }
            return;
        }
        if(!bankai)switch(a.slot){
            case 1->{
                double distance=Math.min(BenihimePolicy.SHOT_RANGE,(age+1)*BenihimePolicy.SHOT_STEP);Vec3 end=a.origin.add(a.forward.scale(distance));
                if(!loaded(s.level,a.origin,end)){dropAction(s);return;}
                var block=s.level.clip(new ClipContext(a.origin,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,s.owner));end=block.getLocation();
                for(var t:s.level.getEntitiesOfClass(LivingEntity.class,new AABB(a.end,end).inflate(1),e->TechniqueTargets.allowed(s.owner,e)))
                    if(a.hits.size()<BenihimePolicy.MAX_TARGETS && !a.hits.contains(t.getUUID()) && s.owner.hasLineOfSight(t) && (t.getBoundingBox().inflate(.6).contains(end) || t.getBoundingBox().inflate(.6).clip(a.end,end).isPresent())){a.hits.add(t.getUUID());hurt(s,t,BenihimePolicy.SHOT_DAMAGE,1);BenihimeArtService.hurt(a.art,BenihimeArtS2C.HIT,t.position(),List.of(t));}
                a.end=end;if(block.getType()!=HitResult.Type.MISS || distance>=BenihimePolicy.SHOT_RANGE)dropAction(s);
            }
            case 3->{if(age>=20){dropNet(s);s.net=new Net(a.end,now,a.art);var bound=netTargets(s,a.end,BenihimePolicy.NET_RADIUS);BenihimeArtService.change(a.art,BenihimeArtS2C.HELD,BenihimePolicy.NET_RADIUS,bound);for(var t:bound){s.net.captured.put(t.getUUID(),t.position());MasteryPracticeService.control(s.owner,t,3);}s.action=null;}}
            case 4->{
                if(a.detonationNet==null){
                    if(age==8 || age==18 || age==28){var cut=threadTargets(s,a);for(var t:cut){hurt(s,t,BenihimePolicy.LASH_DAMAGE,4);t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,12,1,false,false,true));}BenihimeArtService.hurt(a.art,BenihimeArtS2C.HIT,a.end,cut);}
                    if(age>=28)dropAction(s);return;
                }
                restrainNet(s,a.detonationNet,a.radius,now);
                if(age>=16){var burnt=netTargets(s,a.end,a.radius);for(var t:burnt)hurt(s,t,BenihimePolicy.BLAST_DAMAGE,4);BenihimeArtService.hurt(a.art,BenihimeArtS2C.BLAST,a.end,burnt);s.action=null;}
            }
        } else switch(a.slot){
            case 1->{
                if(s.owner.position().distanceToSqr(a.end)>BenihimePolicy.AREA*BenihimePolicy.AREA){dropAction(s);return;}
                if(age==12 || age==24){var cut=enemies(s,a.end,4);var opened=new ArrayList<LivingEntity>();
                    for(var t:cut){if(s.exposed.size()<32){s.exposed.put(t.getUUID(),now+EXPOSED_TICKS);opened.add(t);}hurt(s,t,BenihimePolicy.INCISION_DAMAGE/2,1);}
                    BenihimeArtService.hurt(a.art,age==12?BenihimeArtS2C.HIT:BenihimeArtS2C.BLAST,a.end,cut);mark(s,opened,age==12?1:2,a.end,now);}
                if(age>=24)s.action=null;
            }
            case 2->{
                LivingEntity t=a.recipient.equals(s.owner.getUUID())?s.owner:s.level.getEntity(a.recipient) instanceof LivingEntity living?living:null;
                if(t==null || !healable(s.owner,t) || s.owner.distanceToSqr(t)>BenihimePolicy.HEAL_RANGE*BenihimePolicy.HEAL_RANGE || !s.owner.hasLineOfSight(t)){dropAction(s);return;}
                if(age>=10 && a.pulse<(age/10)-1 && age<=30){a.pulse=(age/10)-1;float before=t.getHealth();t.heal(BenihimePolicy.HEAL_PULSE);MasteryPracticeService.healing(s.owner,t,2,t.getHealth()-before);BenihimeArtService.hurt(a.art,age>=30?BenihimeArtS2C.BLAST:BenihimeArtS2C.HIT,t.position(),List.of(t));}
                if(age>=30)s.action=null;
            }
            case 3->{if(age>=6){var legs=new ArrayList<Vec3>(a.way.legs);legs.set(0,s.owner.position()); // from where he is by now
                s.path=new Corridor(legs,now,!a.way.floor && Math.abs(a.forward.y)>.2,a.art);BenihimeArtService.move(a.art,BenihimeArtS2C.WAY,s.path.from,s.path.to,s.path.airborne?1:0);s.action=null;tickPath(s,now);}}
            case 4->{
                if(s.owner.position().distanceToSqr(a.end)>24*24){dropAction(s);com.bleachmod.common.AreaWarnings.end(s.warning);return;}
                // Fixed field; damage every twelve ticks respects vanilla hurt immunity.
                if(age>=12 && age<=BenihimePolicy.FINAL_TICKS && age%12==0){
                    s.level.playSound(null,BlockPos.containing(a.end),age==BenihimePolicy.FINAL_TICKS?SoundEvents.AMETHYST_CLUSTER_BREAK:SoundEvents.SHEEP_SHEAR,s.owner.getSoundSource(),.7F,age==60?.7F:1.1F);
                    var caught=netTargets(s,a.end,BenihimePolicy.FINAL_RADIUS);
                    for(var t:caught){
                        hurt(s,t,age==60?BenihimePolicy.STITCH_BLAST_DAMAGE:BenihimePolicy.STITCH_DAMAGE,4);
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,12,t instanceof ServerPlayer?0:1,false,false,true));
                    }
                    BenihimeArtService.hurt(a.art,age>=BenihimePolicy.FINAL_TICKS?BenihimeArtS2C.BLAST:BenihimeArtS2C.HIT,a.end,caught);
                }
                if(age>=BenihimePolicy.FINAL_TICKS){
                    BerserkTerrain.crater(s.owner,a.end,6,1,1.8);
                    s.level.playSound(null,BlockPos.containing(a.end),SoundEvents.GENERIC_EXPLODE,s.owner.getSoundSource(),.85F,.7F);
                    s.action=null;
                }
            }
        }
    }
    private static void tickNet(State s,long now){Net net=s.net;if(now-net.start>=BenihimePolicy.NET_TICKS || s.owner.position().distanceToSqr(net.center)>BenihimePolicy.AREA*BenihimePolicy.AREA){dropNet(s);return;}
        restrainNet(s,net,netRadius(net,now),now);
    }
    private static void restrainNet(State s,Net net,double radius,long now){
        for(var id:List.copyOf(net.captured.keySet())){
            var entity=s.level.getEntity(id);
            if(!(entity instanceof LivingEntity t) || !TechniqueTargets.allowed(s.owner,t) || !SenbonGeometry.inside(net.center,t.position(),14,5)){net.captured.remove(id);continue;}
            if(now%4==0)t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,BenihimePolicy.LEASE,4,false,false,true));
            Vec3 offset=net.captured.get(id).subtract(net.center).multiply(1,0,1);
            Vec3 desired=net.center.add(offset.scale(radius/BenihimePolicy.NET_RADIUS));
            Vec3 delta=desired.subtract(t.position()).multiply(1,0,1);double length=delta.length();
            // A firm tether cancels outward horizontal momentum without advancing the shrink clock.
            t.setDeltaMovement(0,t.getDeltaMovement().y,0);
            if(length>.05){Vec3 pull=delta.scale(Math.min(.55,length*.75)/length);
                // Vanilla collision resolves each short step, including sliding against obstacles.
                int steps=Math.max(1,(int)Math.ceil(pull.length()/.15));Vec3 step=pull.scale(1.0/steps);
                for(int i=0;i<steps;i++)t.move(MoverType.SELF,step);
                t.hurtMarked=true;
                if(t instanceof ServerPlayer captive && now%4==0)captive.connection.teleport(t.getX(),t.getY(),t.getZ(),t.getYRot(),t.getXRot());
            }
        }
    }
    private static boolean ownRegeneration(LivingEntity t){return t instanceof ServerPlayer p && PlayerCapability.get(p).map(d->valid(p,d) && d.getCharacter().getActiveForm().equals("bankai")).orElse(false);}
    private static void tickRegeneration(State s,long now){
        if(now>=s.nextSelf){s.nextSelf=now+20;float before=s.owner.getHealth();s.owner.heal(BenihimePolicy.SELF_REGEN);if(s.owner.getHealth()>before && (s.action==null || s.action.slot!=2))BenihimeArtService.stitch(s.owner,s.owner);}
        if(now<s.nextAura)return;s.nextAura=now+40;SUPPORT.entrySet().removeIf(e->e.getValue().until<=now || e.getValue().level!=s.level && e.getValue().level.getServer()!=s.level.getServer());
        for(var t:s.level.getEntitiesOfClass(LivingEntity.class,s.owner.getBoundingBox().inflate(BenihimePolicy.AURA_RADIUS),e->e!=s.owner && healable(s.owner,e) && !ownRegeneration(e)).stream().limit(BenihimePolicy.MAX_TARGETS).toList()) {
            if(t.distanceToSqr(s.owner)>BenihimePolicy.AURA_RADIUS*BenihimePolicy.AURA_RADIUS || !s.owner.hasLineOfSight(t) || t.getHealth()>=t.getMaxHealth())continue;
            var lease=SUPPORT.get(t.getUUID());if(lease!=null && lease.level==s.level && lease.until>now)continue;
            if(SUPPORT.size()>=1024)break;float before=t.getHealth();t.heal(BenihimePolicy.ALLY_REGEN);
            if(t.getHealth()>before){SUPPORT.put(t.getUUID(),new Support(s.level,now+40));BenihimeArtService.stitch(s.owner,t);}
        }
    }
    private static void tickPath(State s,long now){var path=s.path;if(now-path.start>=BenihimePolicy.PATH_TICKS || s.owner.position().distanceToSqr(path.from)>BenihimePolicy.AREA*BenihimePolicy.AREA || s.owner.position().distanceToSqr(path.to)>BenihimePolicy.AREA*BenihimePolicy.AREA){dropPath(s);return;}
        if(now%4!=0 && now!=path.start)return;
        for(var other:ACTIVE.values())if(other!=s && other.shield>0 && other.level==s.level && TechniqueTargets.allowed(s.owner,other.owner)
                && path.meets(other.owner.getBoundingBox().inflate(1.5))){other.shield=0;BenihimeArtService.touched(other.ward,s.owner.position().add(0,1,0),0);SyncHelper.resources(other.owner);}
        for(var projectile:s.level.getEntitiesOfClass(Projectile.class,path.around().inflate(1.5)))
            if(projectile.getOwner() instanceof LivingEntity attacker && TechniqueTargets.allowed(s.owner,attacker) && path.meets(projectile.getBoundingBox().inflate(.8)))projectile.discard();
        var travellers=new LinkedHashSet<ServerPlayer>(s.level.players());travellers.add(s.owner);
        for(var p:travellers)if(healable(s.owner,p) && p.position().distanceToSqr(path.from)<1.5*1.5 && !p.isPassenger() && !p.isSleeping() && !path.used.contains(p.getUUID()) && path.used.size()<16){
            var box=p.getBoundingBox().move(path.to.subtract(p.position()));
            if(!loaded(s.level,p.position(),path.to))continue;
            var support=s.level.clip(new ClipContext(path.to.add(0,.1,0),path.to.add(0,-.2,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
            if(!s.level.getWorldBorder().isWithinBounds(box) || !open(s,path,p) || (!path.airborne && support.getType()==HitResult.Type.MISS))continue;
            path.used.add(p.getUUID());BenihimeArtService.hurt(path.art,BenihimeArtS2C.PASS,path.to,List.of(p));p.setPos(path.to);p.connection.teleport(path.to.x,path.to.y,path.to.z,p.getYRot(),p.getXRot());p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;p.hurtMarked=true;
        }
    }
    /** Whoever goes finds every leg free now, whatever was built since it was opened. */
    private static boolean open(State s,Corridor path,ServerPlayer p){Vec3 at=p.position();for(int i=1;i<path.legs.size();i++){Vec3 next=path.legs.get(i);if(!swept(p,at,next) || !line(s,path.legs.get(i-1).add(0,1,0),next.add(0,1,0)))return false;at=next;}return true;}
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void shieldHit(LivingHurtEvent event){
        if(event.isCanceled() || !(event.getEntity() instanceof ServerPlayer p) || !ward(p) || p.isUsingItem() || !Float.isFinite(event.getAmount()) || event.getAmount()<=0)return;
        DamageSource source=event.getSource();if(source.is(DamageTypeTags.BYPASSES_SHIELD) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_EXPLOSION)
                || !(com.bleachmod.common.GuardService.blockable(source) || source.is(DamageTypeTags.IS_PROJECTILE)))return;
        Vec3 from=source.getSourcePosition();if(from==null || !com.bleachmod.common.GuardPolicy.inFront(p.getYRot(),from.subtract(p.position())))return;
        State s=current(p);float absorbed=Math.min(s.shield,event.getAmount()*BenihimePolicy.SHIELD_REDUCTION);s.shield-=absorbed;event.setAmount(event.getAmount()-absorbed);
        if(absorbed>0)BenihimeArtService.touched(s.ward,source.getDirectEntity()==null?from:source.getDirectEntity().getBoundingBox().getCenter(),s.shield);
        if(absorbed>0 && source.getEntity() instanceof LivingEntity attacker)MasteryPracticeService.control(p,attacker,2);
        s.level.playSound(null,p.blockPosition(),s.shield<=0?SoundEvents.SHIELD_BREAK:SoundEvents.SHIELD_BLOCK,p.getSoundSource(),.7F,.8F);SyncHelper.resources(p);
    }
    public static CompoundTag hud(ServerPlayer p){var tag=new CompoundTag();var s=current(p);if(s==null)return tag;long now=s.level.getGameTime();
        tag.putInt("pathCharges",PlayerCapability.get(p).map(d->d.getStatus().getBenihimePathCharges()).orElse(3));tag.putInt("shield",(int)Math.ceil(Math.max(0,s.shield)));if(s.net!=null)tag.putInt("net",(int)Math.max(0,BenihimePolicy.NET_TICKS-(now-s.net.start)));
        tag.putInt("charges",s.buffUntil>now?s.charges:0);if(s.path!=null)tag.putInt("path",(int)Math.max(0,BenihimePolicy.PATH_TICKS-(now-s.path.start)));return tag;}
    public static void cancel(ServerPlayer p){SignatureAnimationService.cancel(p,CharacterData.BENIHIME);var s=ACTIVE.remove(p.getUUID());if(s!=null){dropNet(s);dropBound(s);dropAction(s);dropWard(s);dropPath(s);for(var m:s.marks)BenihimeArtService.end(m.art,null);s.marks.clear();com.bleachmod.common.AreaWarnings.end(s.warning);if(s.decoy!=null)s.decoy.discard();s.draw(CLEAR,p.position(),p.position(),0,0,0);}}
    @SubscribeEvent public static void discardSavedGigai(net.minecraftforge.event.entity.EntityJoinLevelEvent event){
        if(event.getLevel() instanceof ServerLevel && event.getEntity().getPersistentData().getBoolean("bleachmod_gigai"))event.setCanceled(true);
    }
    public static void clear(){for(var s:List.copyOf(ACTIVE.values()))cancel(s.owner);ACTIVE.clear();SUPPORT.clear();}
    public static void unload(net.minecraft.world.level.Level level){for(var s:List.copyOf(ACTIVE.values()))if(s.level==level)cancel(s.owner);SUPPORT.values().removeIf(v->v.level==level);}
}
