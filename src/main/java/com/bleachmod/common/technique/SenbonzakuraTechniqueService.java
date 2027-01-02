package com.bleachmod.common.technique;

import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.Reference;
import net.minecraft.core.BlockPos;
import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.network.*;
import com.bleachmod.common.network.s2c.HakuteikenS2C;
import com.bleachmod.common.network.s2c.SenbonArtS2C;
import com.bleachmod.common.network.s2c.SenbonPetalsS2C;
import com.bleachmod.common.visual.*;
import com.bleachmod.init.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.ForgeMod;
import java.util.*;
import static com.bleachmod.common.network.s2c.SenbonPetalsS2C.*;

/** One bounded runtime per owner: an attack, a fixed field, a ward and a Senkei lease. */
public final class SenbonzakuraTechniqueService {
    private static final Map<UUID, State> ACTIVE=new HashMap<>();
    public static final UUID REACH_ID=UUID.fromString("8c0578b7-29a8-4475-96b9-e53d4b87fd44");
    public static final UUID HAKU_REACH_ID=UUID.fromString("9d1689c8-3ab9-4586-a75a-f64e5c98fe55");
    private enum Kind { CUT, STREAM_ATTACK, CONVERGENCE, IKKA_ATTACK, HAKU }
    private static final class Attack {
        final Kind kind; final int slot; final long start; Vec3 origin, forward;
        final Set<UUID> hits=new HashSet<>(); int cut=-1,pulse=-1;
        /** Of the sealed sword: the art its images follow, and whom the Senka went through when its owner went too. */
        int art; List<LivingEntity> through;
        int dashTicks; boolean told; double travelled, groundY, dashStartY; long movedAt=Long.MIN_VALUE; Vec3 dashOrigin,lastPosition;
        Attack(Kind k,int s,long now,Vec3 o,Vec3 f) { kind=k;slot=s;start=now;origin=o;forward=f;groundY=o.y-1.2;dashStartY=groundY; }
    }
    private static final class Field {
        final Vec3 center; final long start; long bloom=-1; int bloomTicks=SenbonPolicy.BLOOM_WINDUP; boolean opened;
        Field(Vec3 c,long now) { center=c;start=now; }
    }
    private static final class Prison {
        final Vec3 center; final long start; final Set<UUID> targets=new LinkedHashSet<>(); int art;
        Prison(Vec3 center,long start) { this.center=center;this.start=start; }
    }
    private record TargetAnchor(double floorY, double startY) { }
    private static final class GardenPrison {
        final Vec3 center; final long start; final Map<UUID, TargetAnchor> targets=new LinkedHashMap<>();
        GardenPrison(Vec3 center, long start) { this.center=center; this.start=start; }
    }
    private static final class State {
        final ServerPlayer owner; final ServerLevel level; final String form; final long created;
        int warning,still; /** The tick the still blade last held a blow and the last one it stopped whole, how its owner moved then, and how he moved before anything touched him. */ long firmAt=Long.MIN_VALUE,parriedAt=Long.MIN_VALUE; Vec3 firm,calm=Vec3.ZERO; Attack attack; Field field; Prison prison; GardenPrison gardenPrison; long wardUntil,hakuUntil,sceneStart=-1; boolean hakuFlightGranted; int budget; long budgetTick=Long.MIN_VALUE;
        boolean sealed() { return form.equals("sealed"); }
        State(ServerPlayer p,String form) { owner=p;level=p.serverLevel();this.form=form;created=level.getGameTime(); }
        void draw(int type,Vec3 o,Vec3 f,double radius,double progress,int pattern) {
            long now=level.getGameTime(); if (budgetTick!=now) { budgetTick=now;budget=0; }
            int count=SenbonPetalsS2C.particleCount(type,pattern);
            if (budget+count>SenbonPolicy.VISUAL_BUDGET || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(o))) return;
            var packet=new SenbonPetalsS2C(type,o,f,(float)radius,(float)Math.max(0,Math.min(1,progress)),pattern,(int)(now*31+owner.getId()*997+type),owner.getId());
            if (!packet.valid()) return;
            budget+=count;
            for (ServerPlayer receiver:level.players()) if (receiver.position().distanceToSqr(o)<=96*96)
                NetworkHandler.sendToPlayer(packet,receiver);
        }
    }
    private SenbonzakuraTechniqueService() { }
    public static boolean equipped(ServerPlayer p,PlayerData d) {
        return !SheathedWeapon.is(p.getMainHandItem()) && CharacterData.SENBONZAKURA.equals(d.getCharacter().getZanpakutoIdentity()) && p.getMainHandItem().is(ModItems.SENBONZAKURA.get());
    }
    private static boolean released(ServerPlayer p,PlayerData d) {
        String form=d.getCharacter().getActiveForm();
        return p.isAlive() && !p.isSpectator() && d.getStatus().hasCreatedCharacter() && equipped(p,d)
                && Reference.RACE_SHINIGAMI.equals(d.getCharacter().getRace())
                && Reference.GROUP_ZANPAKUTO.equals(d.getCharacter().getActiveFormGroup())
                && (form.equals("sealed") || form.equals("shikai") || form.equals("bankai")) && TransformationsHelper.isUnlocked(d,"zanpakuto",form);
    }
    private static State state(ServerPlayer p,PlayerData d) {
        State s=ACTIVE.get(p.getUUID());
        if (s!=null && (s.owner!=p || s.level!=p.serverLevel() || !s.form.equals(d.getCharacter().getActiveForm()))) { cancel(p);s=null; }
        if (s==null) { s=new State(p,d.getCharacter().getActiveForm());ACTIVE.put(p.getUUID(),s); }
        return s;
    }
    private static State current(ServerPlayer p) {
        State s=ACTIVE.get(p.getUUID()); return s!=null && s.owner==p && s.level==p.serverLevel() ? s : null;
    }
    public static boolean busy(ServerPlayer p) { State s=current(p);return s!=null && s.attack!=null; }
    public static boolean ward(ServerPlayer p) { State s=current(p);return s!=null && s.wardUntil>s.level.getGameTime(); }
    public static boolean hakuteiken(ServerPlayer p) { State s=current(p);return s!=null && s.hakuUntil>s.level.getGameTime(); }
    public static boolean scene(ServerPlayer p) {
        State s=current(p); return s!=null && s.sceneStart>=0 && s.level.getGameTime()-s.sceneStart<TechniqueDefinitions.IKKA.windowTicks();
    }
    public static float offensiveBonus(ServerPlayer p) {
        if (!PlayerCapability.get(p).map(d->released(p,d)).orElse(false)) return 0;
        float bonus=0;
        if (scene(p)) bonus+=SenbonPolicy.SENKEI_BONUS;
        if (hakuteiken(p)) bonus+=SenbonPolicy.HAKU_OFFENSIVE_BONUS;
        return bonus;
    }
    public static boolean allowMelee(ServerPlayer p, net.minecraft.world.entity.Entity target) {
        var reach=p.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (reach!=null && (reach.getModifier(REACH_ID)!=null || reach.getModifier(HAKU_REACH_ID)!=null) && !PlayerCapability.get(p).map(d->released(p,d)
                && d.getCharacter().getActiveForm().equals("bankai")).orElse(false)) {
            cancel(p); return p.canReach(target,0);
        }
        return true;
    }
    public static float protection(ServerPlayer p, DamageSource source) {
        if (!ward(p) || p.isUsingItem() || !PlayerCapability.get(p).map(d->released(p,d)).orElse(false)
                || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD) || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) return 0;
        boolean physical=com.bleachmod.common.GuardService.blockable(source) || source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)
                || current(p).sealed() && source.is(com.bleachmod.common.quest.MissionDifficultyService.MISSION_ATTACK); // the blows of a mission have a source of their own
        Vec3 point=source.getSourcePosition();
        return physical && point!=null && com.bleachmod.common.GuardPolicy.inFront(p.getYRot(),point.subtract(p.position()))
                ? SenbonPolicy.WARD_REDUCTION : 0;
    }
    public static boolean executeSlot(ServerPlayer p,PlayerData d,int slot) {
        if (!TechniqueProgression.authorize(p,d,slot)) return false;
        if (d.getStatus().isActionCharging()) return refuse(p,slot,TechniqueRefusal.Reason.CHARGING);
        if (p.isUsingItem()) return refuse(p,slot,TechniqueRefusal.Reason.BUSY);
        if (!released(p,d)) return refuse(p,slot,TechniqueRefusal.Reason.OTHER);
        State s=state(p,d); long now=s.level.getGameTime();
        if (s.attack!=null) return fail(p,slot,"busy");
        boolean bankai=s.form.equals("bankai");
        if (bankai && slot==2 && s.field!=null) {
            Field field=s.field; long age=now-field.start; var def=TechniqueDefinitions.FLORAL_BLOOM;
            if (field.bloom>=0 || age<def.readyTicks() || age>=def.windowTicks()
                    || !SenbonGeometry.inside(field.center,p.position(),SenbonPolicy.FIELD_RADIUS,4)) return fail(p,slot,"field_wait");
            if (TechniqueCost.refuse(p,slot,0,d.getResources(),def.cost()) || !d.getResources().consumeReiatsu(def.cost())) return false;
            field.bloom=now;
            // Late in the window it is shorter, but never too short to be read: the last one may end up to half a second after the window.
            field.bloomTicks=(int)Math.max(SenbonPolicy.BLOOM_MIN_WINDUP,Math.min(SenbonPolicy.BLOOM_WINDUP,def.windowTicks()-age-1));
            s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.PETAL,com.bleachmod.common.visual.WarningArea.circle(SenbonPolicy.FIELD_RADIUS).between(-SenbonPolicy.FIELD_VERTICAL_REACH,SenbonPolicy.FIELD_VERTICAL_REACH),field.center,1.2F,field.bloomTicks,0);
            SignatureAnimationService.play(p,"floral_bloom",field.bloomTicks);
            FlowService.cast(p,FlowTimeline.PETAL_BLOOM,null,field.center,SenbonPolicy.BLOOM_WINDUP-field.bloomTicks);FlowService.captives(p,bloomTargets(s,field.center));
            sync(p); return true;
        }
        if (bankai && slot==3 && scene(p)) {
            var def=TechniqueDefinitions.IKKA;
            if (now-s.sceneStart<def.readyTicks()) return fail(p,slot,"scene_wait");
            if (TechniqueCost.refuse(p,slot,0,d.getResources(),def.cost()) || !d.getResources().consumeReiatsu(def.cost())) return false;
            s.sceneStart=-1;
            s.attack=new Attack(Kind.IKKA_ATTACK,3,now,p.position().add(0,1,0),SenbonGeometry.forward(p.getYRot()));
            SignatureAnimationService.play(p,"ikka_senjinka");
            // Same area, height and walls as reached(): measured from two blocks over the feet, in sight of the caster.
            s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.PETAL,com.bleachmod.common.visual.WarningArea.circle(SenbonPolicy.IKKA_RANGE).between(-2,4),p.position(),2,SenkeiFormation.HIT,0);
            SenkeiService.aim(p,p.position(),now,reached(s,s.attack.origin,SenbonPolicy.IKKA_RANGE));
            sync(p);return true;
        }
        var definition=TechniqueDefinitions.require(CharacterData.SENBONZAKURA,s.form,slot);
        int cooldown=cooldown(d.getStatus(),slot);
        if (cooldown>0) { TechniqueRefusal.send(p,slot,TechniqueRefusal.Reason.COOLDOWN,(cooldown+19)/20);return false; }
        if ((!bankai && slot==4 && ward(p)) || (bankai && slot==2 && (s.field!=null || s.gardenPrison!=null))) return refuse(p,slot,TechniqueRefusal.Reason.BUSY);
        if(bankai && slot==4 && (p.isPassenger() || p.isSleeping() || p.isFallFlying()))return refuse(p,slot,TechniqueRefusal.Reason.OTHER);
        Vec3 convergence=!bankai && slot==3 ? aim(p,SenbonPolicy.CONVERGENCE_RANGE) : null;
        if (!bankai && slot==3 && convergence==null) return fail(p,slot,"invalid_target");
        if (TechniqueCost.refuse(p,slot,0,d.getResources(),definition.cost()) || !d.getResources().consumeReiatsu(definition.cost())) return false;
        setCooldown(d.getStatus(),slot,definition.cooldownTicks());
        Vec3 f=SenbonGeometry.forward(p.getYRot()),o=p.position().add(0,1.2,0);
        if (slot==1) s.attack=new Attack(Kind.CUT,slot,now,o,f);
        else if (!bankai && slot==2) s.attack=new Attack(Kind.STREAM_ATTACK,slot,now,o,p.getLookAngle().normalize());
        else if (!bankai && slot==3) s.attack=new Attack(Kind.CONVERGENCE,slot,now,convergence,f);
        else if (!bankai) { s.wardUntil=now+SenbonPolicy.WARD_TICKS;d.getGuard().release(); }
        else if (slot==2) { s.field=new Field(p.position(),now);
            s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.PETAL,com.bleachmod.common.visual.WarningArea.circle(SenbonPolicy.FIELD_RADIUS).between(-3,3),s.field.center,1,SenbonPolicy.FIELD_OPEN_TICKS,0); }
        else if (slot==3) { s.sceneStart=now;s.wardUntil=0;SenkeiService.open(p); }
        else { s.sceneStart=-1;s.wardUntil=0;s.attack=new Attack(Kind.HAKU,slot,now,o,f);enableHakuFlight(p,s);
            // The strip follows the look, like the dash does, until it leaves; it stays while the dash runs.
            s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.PETAL,com.bleachmod.common.visual.WarningArea.aim(SenbonPolicy.HAKU_RANGE,SenbonPolicy.HAKU_WIDTH,net.minecraft.util.Mth.wrapDegrees(p.getYRot())).between(SenbonPolicy.HAKU_LOW,SenbonPolicy.HAKU_HIGH),p.position(),1.3F,SenbonPolicy.HAKU_WINDUP,SenbonPolicy.HAKU_DASH_TICKS); }
        if (!s.sealed()) p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,p.getSoundSource(),.6F,bankai?.7F:1.3F);
        SignatureAnimationService.play(p,definition.id());
        if (s.sealed()) unsheathe(s,slot,convergence); else if (!bankai) launch(s,FLOWS[slot-1],convergence); else if (slot==1) launch(s,FlowTimeline.PETAL_FIVE,null); else if (slot==2) FlowService.cast(p,FlowTimeline.PETAL_GARDEN,null,s.field.center);
        sync(p); return true;
    }
    /** The sealed sword has no petals: each slot is one gesture of the blade, on the ticks of the Shikai it stands for. */
    private static void unsheathe(State s,int slot,Vec3 convergence) {
        ServerPlayer p=s.owner;
        switch(slot) {
            case 1 -> s.attack.art=SenbonArtService.open(p,SenbonArtS2C.CUT,p.position(),0);
            case 2 -> { Vec3 eye=p.getEyePosition().add(0,-.2,0);s.attack.art=SenbonArtService.open(p,SenbonArtS2C.SENKA,streamEnd(s,eye,p.getLookAngle().normalize()),0); }
            case 3 -> { s.attack.art=SenbonArtService.open(p,SenbonArtS2C.TENDON,convergence,0);
                s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.STEEL,com.bleachmod.common.visual.WarningArea.circle(SenbonPolicy.CONVERGENCE_RADIUS).between(-3,3),convergence,.3F,FlowTimeline.PETAL_CONVERGENCE.hit(0),0); }
            default -> s.still=SenbonArtService.open(p,SenbonArtS2C.STILL,p.position(),SenbonPolicy.WARD_TICKS);
        }
    }
    /** The guard held a blow that came from there. */
    public static void blocked(ServerPlayer p,Vec3 from) {
        State s=current(p);if(s==null || !s.sealed()) { FlowService.block(p,from);return; }
        s.firmAt=s.level.getGameTime();s.firm=s.calm;
        SenbonArtService.touched(s.still,from);s.level.playSound(null,p.blockPosition(),SoundEvents.SHIELD_BLOCK,p.getSoundSource(),.5F,1.7F);
    }
    /** R-3: from the front, steel, a weapon or a bare hand does not get past the still blade: no wound, no push, and nothing of what such a blow carries. What only travels is held in part, as it was. */
    public static boolean parries(ServerPlayer p,DamageSource source) { State s=current(p);return s!=null && s.sealed() && protection(p,source)>0 && Contact.touches(source); }
    /** Steel on steel. Who attacks learns nothing new: to the game the blow did not hurt. */
    public static void parried(ServerPlayer p,DamageSource source) {
        State s=current(p);if(s==null)return;long now=s.level.getGameTime();boolean again=s.parriedAt>now-4;s.parriedAt=s.firmAt=now;s.firm=s.calm;
        if(source.getEntity() instanceof LivingEntity attacker){com.bleachmod.common.CombatStateService.clashed(p,attacker);MasteryPracticeService.defense(p,attacker,source);}
        if(again)return; // a body that leans on the blade is not a blow on every tick
        SenbonArtService.touched(s.still,source.getSourcePosition());
        s.level.playSound(null,p.blockPosition(),SoundEvents.TRIDENT_HIT_GROUND,p.getSoundSource(),.9F,1.45F);s.level.playSound(null,p.blockPosition(),SoundEvents.ANVIL_LAND,p.getSoundSource(),.22F,1.9F);
    }
    /** This one stopped, on this tick, the blow that was meant to hold him. */
    private static boolean stopped(LivingEntity t) { if(!(t instanceof ServerPlayer p))return false;State s=current(p);return s!=null && s.parriedAt==s.level.getGameTime(); }
    /** R-1: the still blade held the blow of this tick, and whoever holds it is not moved by it. Blows it did not hold push as always. */
    public static boolean standsFirm(ServerPlayer p) { State s=current(p);return s!=null && s.sealed() && s.firm!=null && s.firmAt==s.level.getGameTime(); }
    /** What pushes without asking, such as an arrow with Punch, is taken back before the client hears of it. */
    private static void standFirm(State s) { if (s.firm==null) return;if (s.level.getGameTime()-s.firmAt<=1) { s.owner.setDeltaMovement(s.firm);s.owner.hurtMarked=false; } s.firm=null; }
    private static void rest(State s) { s.calm=s.owner.getDeltaMovement(); }
    /** Of the slots of the Shikai. */
    private static final FlowTimeline[] FLOWS={FlowTimeline.PETAL_CUT,FlowTimeline.PETAL_STREAM,FlowTimeline.PETAL_CONVERGENCE,FlowTimeline.PETAL_GUARD};
    private static boolean fail(ServerPlayer p,int slot,String key) { TechniqueRefusal.send(p,slot,Component.translatable("message.bleachmod.senbonzakura."+key));return false; }
    private static boolean refuse(ServerPlayer p,int slot,TechniqueRefusal.Reason reason) { TechniqueRefusal.send(p,slot,reason,0);return false; }
    private static void sync(ServerPlayer p) { SyncHelper.resources(p); }
    private static Vec3 aim(ServerPlayer p,double range) {
        Vec3 eye=p.getEyePosition(),end=eye.add(p.getLookAngle().scale(range));
        if (!loadedPath(p.serverLevel(),eye,end) || !p.level().getWorldBorder().isWithinBounds(net.minecraft.core.BlockPos.containing(end))) return null;
        var hit=p.level().clip(new ClipContext(eye,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        return hit.getType()==HitResult.Type.MISS ? end : hit.getLocation().add(hit.getDirection().getStepX()*.1,hit.getDirection().getStepY()*.1,hit.getDirection().getStepZ()*.1);
    }
    private static boolean loadedPath(ServerLevel level,Vec3 a,Vec3 b) {
        return level.hasChunksAt(net.minecraft.core.BlockPos.containing(Math.min(a.x,b.x),Math.min(a.y,b.y),Math.min(a.z,b.z)),
                net.minecraft.core.BlockPos.containing(Math.max(a.x,b.x),Math.max(a.y,b.y),Math.max(a.z,b.z)));
    }
    private static int cooldown(StatusData s,int slot) { return switch(slot) { case 1->s.getTechniqueSlot1CooldownTicks();case 2->s.getTechniqueSlot2CooldownTicks();case 3->s.getTechniqueSlot3CooldownTicks();default->s.getTechniqueSlot4CooldownTicks(); }; }
    private static void setCooldown(StatusData s,int slot,int ticks) { switch(slot) { case 1->s.setTechniqueSlot1CooldownTicks(ticks);case 2->s.setTechniqueSlot2CooldownTicks(ticks);case 3->s.setTechniqueSlot3CooldownTicks(ticks);default->s.setTechniqueSlot4CooldownTicks(ticks); } }
    public static void tick(ServerPlayer p,PlayerData d) {
        if (!released(p,d)) { cancel(p);return; }
        State s=state(p,d); long now=s.level.getGameTime();
        standFirm(s);rest(s);
        if (s.hakuUntil>now) {
            if (!d.getResources().areCostsDisabled()) {
                if (d.getResources().getCurrentReiatsu()<SenbonPolicy.HAKU_DRAIN_PER_TICK) {
                    s.hakuUntil=0; disableHakuFlight(p,s); sync(p);
                } else {
                    d.getResources().addReiatsu(-SenbonPolicy.HAKU_DRAIN_PER_TICK);
                    if (p.tickCount%5==0) sync(p);
                }
            }
            if (s.hakuUntil>now) {
                enableHakuFlight(p,s);
                p.fallDistance=0;
            }
        } else if (s.hakuFlightGranted) {
            disableHakuFlight(p,s);
        }
        var reach=p.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (reach!=null) {
            if (s.form.equals("bankai") && reach.getModifier(REACH_ID)==null) reach.addTransientModifier(new AttributeModifier(REACH_ID,"Senbonzakura Bankai reach",SenbonPolicy.REACH_BONUS,AttributeModifier.Operation.ADDITION));
            else if (!s.form.equals("bankai")) reach.removeModifier(REACH_ID);
            if (s.form.equals("bankai") && hakuteiken(p) && reach.getModifier(HAKU_REACH_ID)==null) reach.addTransientModifier(new AttributeModifier(HAKU_REACH_ID,"Senbonzakura Hakuteiken reach",SenbonPolicy.HAKU_REACH_BONUS,AttributeModifier.Operation.ADDITION));
            else if (!s.form.equals("bankai") || !hakuteiken(p)) reach.removeModifier(HAKU_REACH_ID);
        }
        if (s.still!=0 && !ward(p)) { SenbonArtService.over(s.still);s.still=0; }
        if (s.sealed() && d.getGuard().broken()) {
            if (s.attack!=null) { SenbonArtService.end(s.attack.art);if (s.attack.kind==Kind.CONVERGENCE) com.bleachmod.common.AreaWarnings.end(s.warning);SignatureAnimationService.cancel(p,CharacterData.SENBONZAKURA);stopAttack(s); }
        } else if (d.getGuard().broken()) { if (s.attack!=null) switch (s.attack.kind) { case CUT -> FlowService.home(p,s.form.equals("bankai")?FlowTimeline.PETAL_FIVE:FlowTimeline.PETAL_CUT); case STREAM_ATTACK -> FlowService.home(p,FlowTimeline.PETAL_STREAM); case CONVERGENCE -> { FlowService.home(p,FlowTimeline.PETAL_CONVERGENCE);com.bleachmod.common.AreaWarnings.end(s.warning); } case IKKA_ATTACK -> com.bleachmod.common.AreaWarnings.end(s.warning); default -> { } } stopAttack(s); }
        if (s.sceneStart>=0 && !scene(p)) s.sceneStart=-1;
        if (s.attack!=null) tickAttack(s);
        if (s.prison!=null) tickPrison(s);
        if (s.gardenPrison!=null) tickGardenPrison(s);
        if (s.field!=null) tickField(s);
        Vec3 f=SenbonGeometry.forward(p.getYRot());
        if (!scene(p) && (s.attack==null || s.attack.kind!=Kind.IKKA_ATTACK)) SenkeiService.end(p); // the window closed, a stun, or the white blade took its place
        if (!s.form.equals("sealed") && now-s.created<12 && p.tickCount%4==0) s.draw(RADIAL,p.position(),f,3,(now-s.created+1)/12.0,0);
        if (s.form.equals("bankai") && p.tickCount%8==0) s.draw(AURA,p.position(),f,1,(now%80)/80.0,0);
        int blade=(s.attack!=null && s.attack.kind==Kind.HAKU) || hakuteiken(p) ? 2 : scene(p) ? 1 : 0;
        if (d.getCharacter().getSenbonBlade()!=blade) { d.getCharacter().setSenbonBlade(blade);SyncHelper.appearance(p); }
    }
    private static List<LivingEntity> targets(State s,Vec3 center,double radius) {
        return s.level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(radius),
                e->TechniqueTargets.allowed(s.owner,e) && s.owner.hasLineOfSight(e)).stream().limit(SenbonPolicy.MAX_TARGETS).toList();
    }
    private static void hurt(State s,LivingEntity target,float amount,int slot) {
        MasteryPracticeService.hurt(s.owner,target,s.owner.damageSources().playerAttack(s.owner),amount,slot);
    }
    private static void hurt(State s,LivingEntity target,float amount,int slot,FlowTimeline flow,Vec3 way) {
        if (MasteryPracticeService.hurt(s.owner,target,s.owner.damageSources().playerAttack(s.owner),amount,slot)) FlowService.hit(s.owner,target,flow,way);
    }
    /** A blow of the sword itself, told with the art it belongs to. */
    private static void strike(State s,int art,int blow,LivingEntity target,float amount,int slot) {
        if (MasteryPracticeService.hurt(s.owner,target,s.owner.damageSources().playerAttack(s.owner),amount,slot)) SenbonArtService.hurt(art,blow,target);
    }
    /** How many ticks before a hit the petals choose their target. */
    private static final int STREAM_AIM=8;
    private static Vec3 streamEnd(State s,Vec3 from,Vec3 way) {
        return s.level.clip(new ClipContext(from,from.add(way.scale(SenbonPolicy.STREAM_RANGE)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,s.owner)).getLocation();
    }
    /** Everybody the stream crosses, nearest first. */
    private static List<LivingEntity> line(State s,Vec3 from,Vec3 end) {
        if (from.distanceTo(end)<=.1) return List.of();
        return targets(s,from,SenbonPolicy.STREAM_RANGE).stream().filter(t->t.getBoundingBox().inflate(.45).clip(from,end).isPresent()).sorted(Comparator.comparingDouble(t->t.distanceToSqr(s.owner))).toList();
    }
    /** Everybody the prison would close on, nearest to its center first: the petals turn around that one. */
    private static List<LivingEntity> captives(State s,Vec3 center) {
        return targets(s,center,SenbonPolicy.CONVERGENCE_RADIUS+2).stream().filter(t->SenbonGeometry.inside(center,t.position(),SenbonPolicy.CONVERGENCE_RADIUS,3) && clearLine(s,center,t)).sorted(Comparator.comparingDouble(t->t.distanceToSqr(center))).toList();
    }
    /** Who stands closest to where the caster looks, inside the range of a cut. */
    private static LivingEntity ahead(State s) {
        ServerPlayer p=s.owner;Vec3 f=SenbonGeometry.forward(p.getYRot());
        return targets(s,p.position().add(0,1.2,0),SenbonPolicy.CUT_RANGE).stream().max(Comparator.comparingDouble(t->{var way=t.position().subtract(p.position()).multiply(1,0,1).normalize();return way.dot(f);})).filter(t->t.position().subtract(p.position()).multiply(1,0,1).normalize().dot(f)>.7).orElse(null);
    }
    /** One packet with everything the petals will do. */
    private static void launch(State s,FlowTimeline flow,Vec3 convergence) {
        ServerPlayer p=s.owner;Vec3 eye=p.getEyePosition().add(0,-.2,0);
        switch(flow) {
            case PETAL_STREAM -> { Vec3 end=streamEnd(s,eye,p.getLookAngle().normalize());var line=line(s,eye,end);FlowService.cast(p,flow,line.isEmpty()?null:line.get(0),end); }
            case PETAL_CUT, PETAL_FIVE -> FlowService.cast(p,flow,ahead(s),p.position().add(SenbonGeometry.forward(p.getYRot()).scale(5)).add(0,1.1,0));
            case PETAL_CONVERGENCE -> { FlowService.cast(p,flow,null,convergence.add(0,1,0));
                s.warning=com.bleachmod.common.AreaWarnings.technique(p,com.bleachmod.common.network.s2c.AreaWarningS2C.PETAL,com.bleachmod.common.visual.WarningArea.circle(SenbonPolicy.CONVERGENCE_RADIUS).between(-3,3),convergence,.3F,flow.hit(0),0); }
            case PETAL_GUARD -> FlowService.cast(p,flow,null,p.position().add(SenbonGeometry.forward(p.getYRot()).scale(4)).add(0,1.1,0));
        }
    }
    private static boolean intersectsCut(Attack a,LivingEntity target,int pattern,double previous,double progress) {
        AABB box=target.getBoundingBox().inflate(.45);
        for (double radius=1;radius<=SenbonPolicy.CUT_RANGE;radius+=.5) {
            Vec3 from=SenbonGeometry.cut(a.origin,a.forward,pattern,previous,radius),to=SenbonGeometry.cut(a.origin,a.forward,pattern,progress,radius);
            if (box.contains(from) || box.contains(to) || box.clip(from,to).isPresent()) return true;
        }
        return false;
    }
    private static void tickAttack(State s) {
        Attack a=s.attack; int age=(int)(s.level.getGameTime()-a.start); boolean bankai=s.form.equals("bankai");
        switch(a.kind) {
            case CUT -> {
                if (!bankai) { tickPetalCut(s,a,age-FlowTimeline.CUT_SWEEP);return; }
                // The same five sweeps as before, after one wind-up. The petals choose who to go through on their way to each one.
                if (age>STREAM_AIM && FlowTimeline.PETAL_FIVE.hitAt(age+STREAM_AIM)>=0) FlowService.aim(s.owner,FlowTimeline.PETAL_FIVE,ahead(s),s.owner.position().add(SenbonGeometry.forward(s.owner.getYRot()).scale(5)).add(0,1.1,0));
                age-=FlowTimeline.CUT_SWEEP;if (age<0) return;
                int cut=age/SenbonGeometry.CUT_SPACING,step=age%SenbonGeometry.CUT_SPACING;
                if (cut>=5) { s.attack=null;return; }
                if (step>=SenbonGeometry.CUT_TICKS) return;
                if (a.cut!=cut) { a.cut=cut;a.hits.clear();a.origin=s.owner.position().add(0,1.2,0);a.forward=SenbonGeometry.forward(s.owner.getYRot());
                    s.level.playSound(null,s.owner.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,s.owner.getSoundSource(),.8F,1.1F-cut*.08F); }
                double previous=(double)step/SenbonGeometry.CUT_TICKS,progress=(step+1.0)/SenbonGeometry.CUT_TICKS;
                Vec3 way=SenbonGeometry.cut(Vec3.ZERO,a.forward,cut,progress,1).subtract(SenbonGeometry.cut(Vec3.ZERO,a.forward,cut,previous,1));
                for (LivingEntity t:targets(s,a.origin,SenbonPolicy.CUT_RANGE+1))
                    if (!a.hits.contains(t.getUUID()) && intersectsCut(a,t,cut,previous,progress)) {
                        a.hits.add(t.getUUID());hurt(s,t,SenbonPolicy.BANKAI_CUT_DAMAGE,1,FlowTimeline.PETAL_FIVE,way);
                    }
                if (cut==4 && step==SenbonGeometry.CUT_TICKS-1) s.attack=null;
            }
            case STREAM_ATTACK -> {
                if (s.sealed()) { tickSenka(s,a,age);return; }
                if (age>FlowTimeline.PETAL_STREAM.lock) { s.attack=null;return; }
                a.origin=s.owner.getEyePosition().add(0,-.2,0);a.forward=s.owner.getLookAngle().normalize();
                if (!loadedPath(s.level,a.origin,a.origin.add(a.forward.scale(SenbonPolicy.STREAM_RANGE)))) { s.attack=null;FlowService.home(s.owner,FlowTimeline.PETAL_STREAM);return; }
                Vec3 end=streamEnd(s,a.origin,a.forward);
                // The petals need this long to turn: whoever is on the line now is who the next head goes to.
                if (FlowTimeline.PETAL_STREAM.hitAt(age+STREAM_AIM)>=0) { var line=line(s,a.origin,end); if(!line.isEmpty()) FlowService.aim(s.owner,FlowTimeline.PETAL_STREAM,line.get(0),end); }
                // A service tick may come late. The first one after a hit still owes it.
                int pulse=FlowTimeline.PETAL_STREAM.due(age);
                if (a.pulse!=pulse) { a.pulse=pulse;for (LivingEntity t:line(s,a.origin,end)) hurt(s,t,SenbonPolicy.STREAM_DAMAGE,2,FlowTimeline.PETAL_STREAM,a.forward); }
            }
            case CONVERGENCE -> {
                int close=FlowTimeline.PETAL_CONVERGENCE.hit(0);
                if (age==close-STREAM_AIM && !s.sealed()) { var held=captives(s,a.origin); if(!held.isEmpty()) FlowService.aim(s.owner,FlowTimeline.PETAL_CONVERGENCE,held.get(0),a.origin); }
                if (s.sealed() && !a.told && age>=SteelChoreography.AIM && age<close) { a.told=true;SenbonArtService.aim(a.art,captives(s,a.origin)); }
                if (age>=close) {
                    Prison prison=new Prison(a.origin,s.level.getGameTime()); for(var t:captives(s,a.origin)) prison.targets.add(t.getUUID());
                    s.prison=prison;s.attack=null;prison.art=a.art;
                    if (s.sealed()) { SenbonArtService.held(a.art,SenbonPolicy.PRISON_TICKS,captives(s,a.origin));s.level.playSound(null,net.minecraft.core.BlockPos.containing(a.origin),SoundEvents.PLAYER_ATTACK_SWEEP,s.owner.getSoundSource(),.7F,.75F); }
                }
            }
            case IKKA_ATTACK -> {
                var reached=reached(s,a.origin,SenbonPolicy.IKKA_RANGE);
                if (age<SenkeiFormation.HIT) { SenkeiService.aim(s.owner,a.origin.add(0,-1,0),a.start,reached);return; }
                var hurt=new ArrayList<LivingEntity>();for (LivingEntity t:reached) if (MasteryPracticeService.hurt(s.owner,t,s.owner.damageSources().playerAttack(s.owner),SenbonPolicy.IKKA_DAMAGE,3)) hurt.add(t);
                SenkeiService.hit(s.owner,a.origin.add(0,-1,0),hurt);s.attack=null;
            }
            case HAKU -> {
                if(age<SenbonPolicy.HAKU_WINDUP) {
                    ServerPlayer p=s.owner;
                    a.forward=SenbonGeometry.forward(p.getYRot());
                    double targetY;
                    if (age < SenbonPolicy.HAKU_RISE_TICKS) {
                        double risen=Math.sin(((age+1.0)/SenbonPolicy.HAKU_RISE_TICKS)*(Math.PI/2.0));
                        targetY=a.groundY+risen*SenbonPolicy.HAKU_HOVER_HEIGHT;
                    } else {
                        targetY=a.groundY+SenbonPolicy.HAKU_HOVER_HEIGHT;
                    }
                    double dy=targetY-p.getY();
                    if(Math.abs(dy)>1e-4) {
                        AABB sweep=p.getBoundingBox().expandTowards(0,dy,0);
                        if(s.level.noCollision(p,sweep) && s.level.getWorldBorder().isWithinBounds(sweep)) {
                            p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,dy,0));
                        }
                    }
                    p.fallDistance=0;
                    p.setDeltaMovement(0,0,0);
                    p.hurtMarked=true;
                    if(age < SenbonPolicy.HAKU_RISE_TICKS || age == SenbonPolicy.HAKU_WINDUP - 1) { p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),p.getXRot());p.connection.resetPosition(); }
                    a.lastPosition=p.position();
                    a.origin=p.position().add(0,1.2,0);
                    if(!a.told) { a.told=true;light(s,HakuteikenS2C.PREPARE,age,p.position(),0); }
                } else tickHakuDash(s,a);
            }
        }
    }
    /** The same sweep, damage and range as before, after its wind-up. It leaves from where the caster is and looks when it starts. */
    private static void tickPetalCut(State s,Attack a,int step) {
        if (step<0) return;
        if (step>=SenbonGeometry.CUT_TICKS) { SenbonArtService.over(a.art);s.attack=null;return; }
        if (a.cut<0) { SenbonArtService.swing(a.art); a.cut=0;a.forward=SenbonGeometry.forward(s.owner.getYRot());s.level.playSound(null,s.owner.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,s.owner.getSoundSource(),.8F,1.1F); }
        a.origin=s.owner.position().add(0,1.2,0);
        double previous=(double)step/SenbonGeometry.CUT_TICKS,progress=(step+1.0)/SenbonGeometry.CUT_TICKS;
        Vec3 way=SenbonGeometry.cut(Vec3.ZERO,a.forward,0,progress,1).subtract(SenbonGeometry.cut(Vec3.ZERO,a.forward,0,previous,1));
        for (LivingEntity t:targets(s,a.origin,SenbonPolicy.CUT_RANGE+1))
            if (!a.hits.contains(t.getUUID()) && intersectsCut(a,t,0,previous,progress)) { a.hits.add(t.getUUID());if(s.sealed())strike(s,a.art,0,t,SenbonPolicy.SEALED_CUT_DAMAGE,1);else hurt(s,t,SenbonPolicy.CUT_DAMAGE,1,FlowTimeline.PETAL_CUT,way); }
        if (step==SenbonGeometry.CUT_TICKS-1) { SenbonArtService.over(a.art);s.attack=null; }
    }
    /**
     * The Senka, on the ticks and with the damage of the stream. On the first hit its owner goes through whoever is on the line, when there is a way and a place to stand behind; the other two cuts open then on those it went through, wherever its owner looks.
     * When it cannot go only its image does, and each hit is for whoever is on the line at that time.
     */
    private static void tickSenka(State s,Attack a,int age) {
        ServerPlayer p=s.owner;var table=FlowTimeline.PETAL_STREAM;
        if (age>table.lock) { SenbonArtService.over(a.art);s.attack=null;return; }
        if (age==table.hit(0)+2) s.level.playSound(null,p.blockPosition(),com.bleachmod.init.ModSounds.POSTURE_SHEATHE.get(),p.getSoundSource(),.8F,1);
        int pulse=table.due(age);if (a.pulse==pulse) return;
        a.origin=p.getEyePosition().add(0,-.2,0);a.forward=p.getLookAngle().normalize();
        if (a.through==null && !loadedPath(s.level,a.origin,a.origin.add(a.forward.scale(SenbonPolicy.STREAM_RANGE)))) { SenbonArtService.end(a.art);s.attack=null;return; }
        boolean first=a.pulse<0;a.pulse=pulse;
        List<LivingEntity> struck=a.through==null ? line(s,a.origin,streamEnd(s,a.origin,a.forward))
                : a.through.stream().filter(t->TechniqueTargets.allowed(p,t) && t.distanceToSqr(p)<=SenbonPolicy.STREAM_RANGE*SenbonPolicy.STREAM_RANGE && p.hasLineOfSight(t)).toList();
        Vec3 from=p.position(),behind=first ? behind(s,struck) : null;
        for (LivingEntity t:struck) strike(s,a.art,pulse,t,SenbonPolicy.SEALED_STREAM_DAMAGE,2);
        if (!first) { if (!struck.isEmpty()) s.level.playSound(null,struck.get(0).blockPosition(),SoundEvents.PLAYER_ATTACK_STRONG,p.getSoundSource(),.7F,pulse==1?1.5F:1.2F);return; }
        s.level.playSound(null,p.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,p.getSoundSource(),.55F,1.9F);
        if (behind!=null) { a.through=struck;p.teleportTo(behind.x,behind.y,behind.z);p.setPos(behind);p.resetFallDistance();p.hurtMarked=true; }
        SenbonArtService.step(a.art,from,behind!=null ? behind : struck.isEmpty() ? streamEnd(s,a.origin,a.forward) : past(from,struck.get(0)),behind!=null,struck);
    }
    /** A body wider than this is not walked through. */
    private static final double SENKA_WIDEST=2;
    /** Just behind this body, seen from there. */
    private static Vec3 past(Vec3 from,LivingEntity t) {
        Vec3 way=t.position().subtract(from).multiply(1,0,1);return t.position().add((way.lengthSqr()<1e-4 ? SenbonGeometry.forward(t.getYRot()) : way.normalize()).scale(t.getBbWidth()/2+1.7));
    }
    /** Behind the farthest of these it can go through and stand; null when it has to stay. Same way as a Shunpo, which has to be learned: no block in between, ground under the feet. */
    private static Vec3 behind(State s,List<LivingEntity> line) {
        ServerPlayer p=s.owner;
        if (line.isEmpty() || p.isPassenger() || p.isSleeping() || p.isFallFlying() || p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) || p.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)
                || !PlayerCapability.get(p).map(d->d.getSkills().getLevel("shunpo")>=1).orElse(false)) return null;
        Vec3 best=null;
        for (LivingEntity t:line) {
            if (t.getBbWidth()>SENKA_WIDEST) break;
            Vec3 way=past(p.position(),t).subtract(p.position()).multiply(1,0,1);double far=way.length();if (far<.5) continue;
            Vec3 at=ShunpoService.walk(p,way.normalize(),far);
            if (at.subtract(p.position()).multiply(1,0,1).length()<far-ShunpoService.STEP_SIZE || Math.abs(at.y-t.getY())>1.5) continue;
            var feet=s.level.getBlockState(net.minecraft.core.BlockPos.containing(at));
            if (feet.getFluidState().isEmpty() && !feet.is(net.minecraft.tags.BlockTags.FIRE)) best=at;
        }
        return best;
    }
    private static void tickHakuDash(State s,Attack a) {
        ServerPlayer p=s.owner;long now=s.level.getGameTime();
        if(a.movedAt==now)return;
        a.movedAt=now;
        if(p.isPassenger() || p.isSleeping() || p.isFallFlying()
                || (a.lastPosition!=null && p.position().distanceToSqr(a.lastPosition)>9)) { stopAttack(s);return; }
        // The dash belongs to the server: it goes on from where its last step ended. Minecraft puts the body back where the tick began until the client answers, and what the client says must neither shorten the way nor lengthen it.
        if(a.dashOrigin!=null && a.lastPosition!=null)p.setPos(a.lastPosition);
        if(a.dashOrigin==null) {
            a.dashOrigin=new Vec3(p.getX(),a.groundY,p.getZ());
            a.dashStartY=p.getY();
            a.forward=SenbonGeometry.forward(p.getYRot());
            light(s,HakuteikenS2C.DASH,0,p.position(),0);
            s.level.playSound(null,p.blockPosition(),SoundEvents.PLAYER_ATTACK_STRONG,p.getSoundSource(),1,.6F);
        }
        boolean blocked=false;int steps=(int)Math.ceil(SenbonPolicy.HAKU_STEP/SenbonPolicy.HAKU_SUBSTEP);
        double distance=Math.min(SenbonPolicy.HAKU_STEP,SenbonPolicy.HAKU_RANGE-a.travelled);
        for(int i=0;i<steps && distance>1e-6;i++) {
            Vec3 before=p.position();
            double stepHoriz=Math.min(SenbonPolicy.HAKU_SUBSTEP,distance);
            double nextFrac=Math.min(1.0,(a.travelled+stepHoriz)/SenbonPolicy.HAKU_RANGE);
            double targetY=Math.max(a.groundY, a.dashStartY+(a.groundY-a.dashStartY)*nextFrac);
            double dy=targetY-before.y;
            Vec3 motion=new Vec3(a.forward.x*stepHoriz,dy,a.forward.z*stepHoriz);
            Vec3 groundMotion=a.forward.scale(stepHoriz);
            AABB sweep=p.getBoundingBox().expandTowards(motion);
            AABB groundSweep=p.getBoundingBox().move(0,a.groundY-before.y+0.08,0).expandTowards(groundMotion);
            if(!s.level.hasChunksAt(net.minecraft.core.BlockPos.containing(sweep.minX,Math.min(sweep.minY,groundSweep.minY),sweep.minZ),net.minecraft.core.BlockPos.containing(sweep.maxX,Math.max(sweep.maxY,groundSweep.maxY),sweep.maxZ))
                    || !s.level.getWorldBorder().isWithinBounds(sweep) || !s.level.noCollision(p,sweep) || !s.level.noCollision(p,groundSweep)) { blocked=true;break; }
            p.move(net.minecraft.world.entity.MoverType.SELF,motion);
            double movedHoriz=Math.hypot(p.getX()-before.x,p.getZ()-before.z);
            a.travelled+=movedHoriz;distance-=movedHoriz;
            Vec3 groundBefore=new Vec3(before.x,a.groundY+1.0,before.z);
            Vec3 groundAfter=new Vec3(p.getX(),a.groundY+1.0,p.getZ());
            dashHits(s,a,groundBefore,groundAfter);
            dashHits(s,a,before.add(0,1,0),p.position().add(0,1,0));
            if(movedHoriz<stepHoriz-.001) { blocked=true;break; }
        }
        a.lastPosition=p.position();a.dashTicks++;
        p.fallDistance=0;
        p.setSprinting(false);stopHorizontal(p);
        // Vanilla owner correction also updates the connection's accepted position; clients never supply the endpoint.
        p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),p.getXRot());
        p.connection.resetPosition(); // this is where the tick ends, not where it began
        if(blocked || a.dashTicks>=SenbonPolicy.HAKU_DASH_TICKS || a.travelled>=SenbonPolicy.HAKU_RANGE-.001)stopAttack(s);
    }
    private static void dashHits(State s,Attack a,Vec3 from,Vec3 to) {
        if(a.hits.size()>=SenbonPolicy.MAX_TARGETS)return;
        for(var t:s.level.getEntitiesOfClass(LivingEntity.class,new AABB(from,to).inflate(1.6),e->TechniqueTargets.allowed(s.owner,e))) {
            if(a.hits.size()>=SenbonPolicy.MAX_TARGETS)break;
            double projection=t.position().subtract(a.dashOrigin).dot(a.forward);
            if(projection<0 || projection>SenbonPolicy.HAKU_RANGE || a.hits.contains(t.getUUID()) || !s.owner.hasLineOfSight(t) || !clearLine(s,from,t))continue;
            var box=t.getBoundingBox().inflate(SenbonPolicy.HAKU_REACH_ASIDE,.4,SenbonPolicy.HAKU_REACH_ASIDE);
            if(box.contains(from) || box.contains(to) || box.clip(from,to).isPresent()) {
                a.hits.add(t.getUUID());Vec3 stood=t.position();
                if(MasteryPracticeService.hurt(s.owner,t,s.owner.damageSources().playerAttack(s.owner),SenbonPolicy.HAKU_DAMAGE,4))light(s,HakuteikenS2C.HIT,0,stood,t.getId());
            }
        }
    }
    /** One beat of the light of the Hakuteiken, for everybody near. */
    private static void light(State s,int task,int age,Vec3 at,int target) {
        var m=new HakuteikenS2C(s.owner.getId(),task,Math.max(0,Math.min(HakuteikenS2C.MAX_AGE,age)),at,net.minecraft.util.Mth.wrapDegrees(s.owner.getYRot()),(float)s.attack.groundY,target);
        for(ServerPlayer viewer:s.level.players())if(viewer.position().distanceToSqr(s.owner.position())<=96*96)NetworkHandler.sendToPlayer(m,viewer);
    }
    /** Who starts to see somebody halfway through the preparation. The form needs nothing: it goes with the synced blade. */
    public static void seen(ServerPlayer p,ServerPlayer viewer) {
        State s=current(p);if(s==null || s.attack==null || s.attack.kind!=Kind.HAKU || !s.attack.told || s.attack.dashOrigin!=null)return;
        NetworkHandler.sendToPlayer(new HakuteikenS2C(p.getId(),HakuteikenS2C.PREPARE,(int)Math.min(SenbonPolicy.HAKU_WINDUP,s.level.getGameTime()-s.attack.start),p.position(),net.minecraft.util.Mth.wrapDegrees(p.getYRot()),(float)s.attack.groundY,0),viewer);
    }
    private static void stopHorizontal(ServerPlayer p) {
        p.setDeltaMovement(0,p.getDeltaMovement().y,0);p.hurtMarked=true;
    }
    private static void enableHakuFlight(ServerPlayer p,State s) {
        if(!p.getAbilities().mayfly) {
            p.getAbilities().mayfly=true;
            s.hakuFlightGranted=true;
            p.onUpdateAbilities();
        }
    }
    private static void disableHakuFlight(ServerPlayer p,State s) {
        if(s!=null && s.hakuFlightGranted) {
            s.hakuFlightGranted=false;
            if(!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly=false;
                p.getAbilities().flying=false;
                p.onUpdateAbilities();
            }
            p.fallDistance=0;
        }
    }
    private static void stopAttack(State s) {
        if(s.attack!=null && s.attack.kind==Kind.HAKU) {
            ServerPlayer p=s.owner;
            double drop=s.attack.groundY-p.getY();
            if(drop<-1e-3 && s.level.noCollision(p,p.getBoundingBox().expandTowards(0,drop,0))) {
                p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,drop,0));
                p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),p.getXRot());p.connection.resetPosition();
            }
            p.fallDistance=0;
            p.setDeltaMovement(0,0,0);
            p.hurtMarked=true;
            if(s.attack.dashOrigin!=null) {
                stopHorizontal(p);
                Vec3 impact=p.position();
                light(s,HakuteikenS2C.STOP,0,impact,0);
                s.level.playSound(null,p.blockPosition(),SoundEvents.GENERIC_EXPLODE,p.getSoundSource(),.85F,1.15F);
                s.level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_CLUSTER_BREAK,p.getSoundSource(),1.0F,.75F);
                s.hakuUntil=s.level.getGameTime()+SenbonPolicy.HAKU_FORM_TICKS;
                enableHakuFlight(p,s);
            } else light(s,HakuteikenS2C.STOP,0,p.position(),0);
            com.bleachmod.common.AreaWarnings.end(s.warning);
        }
        s.attack=null;
    }
    private static boolean clearLine(State s,Vec3 center,LivingEntity target) {
        Vec3 start=center.add(0,.3,0),end=target.getBoundingBox().getCenter();
        return loadedPath(s.level,start,end) && s.level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,s.owner)).getType()==HitResult.Type.MISS;
    }
    private static void tickPrison(State s) {
        Prison prison=s.prison;int age=(int)(s.level.getGameTime()-prison.start);
        if(age>=SenbonPolicy.PRISON_TICKS) { SenbonArtService.over(prison.art);s.prison=null;return; }
        int drawn=0;LivingEntity first=null;
        for(var id:List.copyOf(prison.targets)) {
            var entity=s.level.getEntity(id);
            if(!(entity instanceof LivingEntity t) || !TechniqueTargets.allowed(s.owner,t) || !s.owner.hasLineOfSight(t)
                    || !SenbonGeometry.inside(prison.center,t.position(),SenbonPolicy.CONVERGENCE_RADIUS+1,6) || !clearLine(s,prison.center,t)) { prison.targets.remove(id);continue; }
            if(first==null) first=t;
            if(s.sealed()) { // cut at the ankle: nobody rises and nobody is dragged, they stay where they were
                Vec3 v=t.getDeltaMovement();
                if(age%SenbonPolicy.PRISON_PULSE==0)strike(s,prison.art,age/SenbonPolicy.PRISON_PULSE,t,SenbonPolicy.SEALED_CONVERGENCE_DAMAGE,3);
                if(stopped(t)) { prison.targets.remove(id);continue; } // the blade never reached his leg
                if(age%4==0) t.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,SenbonPolicy.CONTROL_LEASE,6,false,false,true));
                // After the blow: its knockback must not carry away who is held.
                if(!(t instanceof net.minecraft.world.entity.player.Player))t.setDeltaMovement(0,t.isNoGravity() || t instanceof net.minecraft.world.entity.FlyingMob ? 0 : Math.min(v.y,0),0);
                continue;
            }
            if(age%4==0) {
                t.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION,SenbonPolicy.CONTROL_LEASE,0,false,false,true));
                t.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,SenbonPolicy.CONTROL_LEASE,4,false,false,true));
                Vec3 delta=prison.center.subtract(t.position()).multiply(1,0,1);
                if(delta.lengthSqr()>.36) { Vec3 pull=delta.normalize().scale(.1);t.setDeltaMovement(pull.x,t.getDeltaMovement().y,pull.z);t.hurtMarked=true; }
                if(t!=first && drawn++<3)s.draw(CONVERGE,t.position(),SenbonGeometry.forward(s.owner.getYRot()),1.3,age/(double)SenbonPolicy.PRISON_TICKS,1);
            }
            if(age%SenbonPolicy.PRISON_PULSE==0)hurt(s,t,SenbonPolicy.CONVERGENCE_DAMAGE,3,FlowTimeline.PETAL_CONVERGENCE,prison.center.subtract(t.position()));
        }
        if(s.sealed()) {
            // One sound for the blow, not one for each body; the first is the sweep that closed the area, the last is the lowest.
            if(age>0 && age%SenbonPolicy.PRISON_PULSE==0 && first!=null)
                s.level.playSound(null,net.minecraft.core.BlockPos.containing(prison.center),SoundEvents.PLAYER_ATTACK_STRONG,s.owner.getSoundSource(),.6F,age==SenbonPolicy.PRISON_PULSE?1.45F:1.15F);
            var held=new HashSet<Integer>();for(var id:prison.targets)if(s.level.getEntity(id) instanceof LivingEntity t && t.isAlive())held.add(t.getId());
            SenbonArtService.keep(prison.art,SenbonPolicy.PRISON_TICKS-age,held::contains);
            if(held.isEmpty()) { SenbonArtService.end(prison.art);s.prison=null; }
            return;
        }
        if(prison.targets.isEmpty()) { s.prison=null;FlowService.home(s.owner,FlowTimeline.PETAL_CONVERGENCE); }
        else if(first!=null) FlowService.aim(s.owner,FlowTimeline.PETAL_CONVERGENCE,first,prison.center);
    }
    /** Everybody a pulse from this center would hurt right now: near enough, in sight of the caster and with no wall between. */
    private static List<LivingEntity> reached(State s,Vec3 center,double radius) {
        var out=new ArrayList<LivingEntity>();
        for (LivingEntity t:targets(s,center,radius+2)) {
            if (!SenbonGeometry.inside(center,t.position(),radius,3)) continue;
            Vec3 start=center.add(0,1,0),end=t.getBoundingBox().getCenter();
            if (!loadedPath(s.level,start,end)) continue;
            if (s.level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,s.owner)).getType()==HitResult.Type.MISS) out.add(t);
        }
        return out;
    }
    private static List<LivingEntity> gardenTargets(State s,Vec3 center,double radius) {
        AABB box=new AABB(center.x-radius,center.y-radius,center.z-radius,center.x+radius,center.y+radius,center.z+radius);
        return s.level.getEntitiesOfClass(LivingEntity.class,box,e->TechniqueTargets.allowed(s.owner,e));
    }
    private static boolean clearGardenLine(State s,Vec3 center,LivingEntity target) {
        Vec3 start=center.add(0,1.2,0),end=target.getBoundingBox().getCenter();
        if (!loadedPath(s.level,start,end)) return false;
        return s.level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,s.owner)).getType()==HitResult.Type.MISS;
    }
    private static void tickField(State s) {
        Field field=s.field;long now=s.level.getGameTime();int age=(int)(now-field.start);
        if (field.bloom>=0) {
            int stage=(int)(now-field.bloom);
            if(stage>=field.bloomTicks) { finishField(s);sync(s.owner);return; }
            if (stage%2==0) FlowService.captives(s.owner,bloomTargets(s,field.center)); // the petals already gather around who would be held
            return;
        }
        if (age>=TechniqueDefinitions.FLORAL_BLOOM.windowTicks()) { s.field=null;FlowService.home(s.owner,FlowTimeline.PETAL_GARDEN);sync(s.owner);return; }
        int open=SenbonPolicy.FIELD_OPEN_TICKS;
        if (age>=open && !field.opened) { field.opened=true;for (LivingEntity t:reached(s,field.center,SenbonPolicy.FIELD_RADIUS)) hurt(s,t,SenbonPolicy.FIELD_OPEN_DAMAGE,2,FlowTimeline.PETAL_GARDEN,t.position().subtract(field.center)); }
    }
    private static void tickGardenPrison(State s) {
        GardenPrison prison=s.gardenPrison;
        long now=s.level.getGameTime();
        int age=(int)(now-prison.start);

        var it=prison.targets.entrySet().iterator();
        while(it.hasNext()) {
            var entry=it.next();
            UUID tid=entry.getKey();
            TargetAnchor anchor=entry.getValue();
            var ent=s.level.getEntity(tid);
            if(!(ent instanceof LivingEntity t) || !t.isAlive() || t.isRemoved()) {
                it.remove();
                continue;
            }
            if(!TechniqueTargets.allowed(s.owner,t)) {
                it.remove();
                continue;
            }
            if(Math.abs(t.getY()-anchor.floorY)>SenbonPolicy.FIELD_VERTICAL_REACH
                    || !SenbonGeometry.inside(prison.center,t.position(),SenbonPolicy.FIELD_RADIUS,SenbonPolicy.FIELD_VERTICAL_REACH+2)
                    || !clearGardenLine(s,prison.center,t)) {
                it.remove();
                continue;
            }

            if(age==20 || age==40 || age==60) {
                hurt(s,t,SenbonPolicy.FIELD_PRISON_PULSE_DAMAGE,2,FlowTimeline.PETAL_BLOOM,t.position().subtract(prison.center));
            }

            double maxAllowedY=Math.max(anchor.floorY()+SenbonPolicy.FIELD_PRISON_MAX_RISE, anchor.startY());
            BlockPos aboveHead=BlockPos.containing(t.getX(),t.getEyeY()+.4,t.getZ());
            boolean ceilingBlocked=s.level.getBlockState(aboveHead).isSolid()
                    || !s.level.noCollision(t.getBoundingBox().move(0,.15,0))
                    || !s.level.noCollision(t.getBoundingBox().move(0,Math.max(0.1,t.getDeltaMovement().y),0));

            var existing=t.getEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            boolean hasExternalLevitation=existing!=null && (existing.getAmplifier()>0 || existing.getDuration()>4);
            double targetThresholdY = hasExternalLevitation ? (maxAllowedY - 0.12) : maxAllowedY;

            if(t.getY()<targetThresholdY && !ceilingBlocked) {
                if(!hasExternalLevitation) {
                    t.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.LEVITATION,3,0,false,false,true));
                }
                t.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,4,4,false,false,true));
                if(t.getDeltaMovement().y>0 && t.getY()+t.getDeltaMovement().y>targetThresholdY) {
                    t.setDeltaMovement(t.getDeltaMovement().x,Math.max(0.0,targetThresholdY-t.getY()),t.getDeltaMovement().z);
                    t.hurtMarked=true;
                }
            } else {
                if(t.getDeltaMovement().y>0) {
                    t.setDeltaMovement(t.getDeltaMovement().x,0,t.getDeltaMovement().z);
                    t.hurtMarked=true;
                }
                if(t.getY()>maxAllowedY) {
                    t.setPos(t.getX(),maxAllowedY,t.getZ());
                }
                while(!s.level.noCollision(t.getBoundingBox()) && t.getY()>anchor.floorY()) {
                    t.setPos(t.getX(),t.getY()-0.05,t.getZ());
                }
                t.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,4,4,false,false,true));
                t.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.SLOW_FALLING,4,0,false,false,true));
            }
        }

        if(age>=SenbonPolicy.PRISON_TICKS || prison.targets.isEmpty()) {
            s.gardenPrison=null;prison.targets.clear();FlowService.home(s.owner,FlowTimeline.PETAL_GARDEN);
        }
        tellCaptives(s,prison);
    }
    /** Everybody the bloom would hold now, nearest to its middle first. */
    private static List<LivingEntity> bloomTargets(State s,Vec3 center) {
        List<LivingEntity> candidates=new ArrayList<>();
        for(LivingEntity t:gardenTargets(s,center,SenbonPolicy.FIELD_RADIUS+2)) {
            if(!SenbonGeometry.inside(center,t.position(),SenbonPolicy.FIELD_RADIUS,SenbonPolicy.FIELD_VERTICAL_REACH))continue;
            if(!clearGardenLine(s,center,t))continue;
            candidates.add(t);
        }
        candidates.sort(Comparator.comparingDouble(t->t.distanceToSqr(center)));
        return candidates;
    }
    private static void tellCaptives(State s,GardenPrison prison) {
        FlowService.captives(s.owner,prison.targets.keySet().stream().map(s.level::getEntity).filter(Objects::nonNull).toList());
    }
    private static void finishField(State s) {
        Field field=s.field;if(field==null)return;
        GardenPrison gp=new GardenPrison(field.center,s.level.getGameTime());
        List<LivingEntity> candidates=bloomTargets(s,field.center);
        int count=Math.min(candidates.size(),SenbonPolicy.FIELD_PRISON_MAX_TARGETS);
        for(int i=0;i<count;i++) {
            LivingEntity t=candidates.get(i);
            hurt(s,t,SenbonPolicy.FIELD_BLOOM_BURST_DAMAGE,2,FlowTimeline.PETAL_BLOOM,t.position().subtract(field.center));
            double floorY=t.getY();
            if(loadedPath(s.level,t.position(),t.position().subtract(0,SenbonPolicy.FIELD_VERTICAL_REACH,0))) {
                var hit=s.level.clip(new ClipContext(t.position().add(0,.2,0),t.position().subtract(0,SenbonPolicy.FIELD_VERTICAL_REACH,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,t));
                if(hit.getType()!=HitResult.Type.MISS)floorY=hit.getLocation().y;
            }
            gp.targets.put(t.getUUID(),new TargetAnchor(floorY,t.getY()));
        }
        s.gardenPrison=gp;
        s.field=null;
        tellCaptives(s,gp);
    }
    public static CompoundTag hud(ServerPlayer p) {
        var tag=new CompoundTag();State s=current(p);if(s==null)return tag;long now=s.level.getGameTime();
        if(s.gardenPrison!=null)tag.putInt("gardenPrison",(int)Math.max(0,SenbonPolicy.PRISON_TICKS-(now-s.gardenPrison.start)));
        if(s.prison!=null)tag.putInt("prison",(int)Math.max(0,SenbonPolicy.PRISON_TICKS-(now-s.prison.start)));
        if(s.field!=null) { tag.putInt("fieldReady",(int)Math.max(0,TechniqueDefinitions.FLORAL_BLOOM.readyTicks()-(now-s.field.start)));
            tag.putInt("fieldRemaining",(int)Math.max(0,TechniqueDefinitions.FLORAL_BLOOM.windowTicks()-(now-s.field.start)));tag.putBoolean("bloom",s.field.bloom>=0); }
        if(scene(p)) { tag.putInt("sceneReady",(int)Math.max(0,TechniqueDefinitions.IKKA.readyTicks()-(now-s.sceneStart)));tag.putInt("sceneRemaining",(int)(TechniqueDefinitions.IKKA.windowTicks()-(now-s.sceneStart))); }
        if(s.hakuUntil>now) tag.putInt("hakuteiken",(int)(s.hakuUntil-now));
        tag.putInt("ward",(int)Math.max(0,s.wardUntil-now)); return tag;
    }
    public static void cancel(ServerPlayer p) {
        SignatureAnimationService.cancel(p,CharacterData.SENBONZAKURA);FlowService.cancel(p);SenbonArtService.endAll(p);SenkeiService.end(p);
        State s=ACTIVE.remove(p.getUUID());
        if(s!=null) {
            com.bleachmod.common.AreaWarnings.end(s.warning);
            if(s.attack!=null && s.attack.kind==Kind.HAKU) s.attack.dashOrigin=null;
            stopAttack(s);
            s.hakuUntil=0;
            disableHakuFlight(p,s);
            s.gardenPrison=null;
            s.prison=null;
            s.field=null;
        }
        var reach=p.getAttribute(ForgeMod.ENTITY_REACH.get());
        if(reach!=null) { reach.removeModifier(REACH_ID); reach.removeModifier(HAKU_REACH_ID); }
        PlayerCapability.get(p).ifPresent(d->{ if(d.getCharacter().getSenbonBlade()!=0) { d.getCharacter().setSenbonBlade(0);SyncHelper.appearance(p); } });
    }
    public static void clear() { for(State s:List.copyOf(ACTIVE.values()))cancel(s.owner);ACTIVE.clear(); }
    public static void unload(net.minecraft.world.level.Level level) { for(State s:List.copyOf(ACTIVE.values()))if(s.level==level)cancel(s.owner); }
}
