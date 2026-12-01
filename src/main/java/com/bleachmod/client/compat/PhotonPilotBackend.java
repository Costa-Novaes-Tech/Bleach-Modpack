package com.bleachmod.client.compat;

import com.lowdragmc.photon.client.fx.*;
import com.lowdragmc.photon.client.gameobject.emitter.beam.*;
import com.lowdragmc.photon.client.gameobject.emitter.particle.*;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.*;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.*;
import com.lowdragmc.photon.gui.editor.FXProject;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Authored API pilot: finite emitters with strict lifecycle cleanup, no camera, no damage. */
final class PhotonPilotBackend {
    private record Running(FXRuntime runtime,net.minecraft.client.multiplayer.ClientLevel world,long until){ }
    private static final List<Running> ACTIVE=new ArrayList<>();
    private static final Map<String,Running> SCENES=new HashMap<>();
    private static final ResourceLocation PARTICLE_TEX=ResourceLocation.fromNamespaceAndPath("minecraft","textures/particle/generic_0.png");
    private static final ResourceLocation SMOKE_PUFF_TEX=ResourceLocation.fromNamespaceAndPath("minecraft","textures/particle/big_smoke_2.png");
    private static final ResourceLocation GLOW_TEX=ResourceLocation.fromNamespaceAndPath("minecraft","textures/misc/white.png");
    private PhotonPilotBackend(){ }

    private static ParticleEmitter emitter(String name,boolean ash,float width,float height,boolean minimal){
        var emitter=new ParticleEmitter();emitter.setName(name);var c=emitter.config;
        c.setLooping(false);c.setDuration(ash?18:14);c.setStartDelay(NumberFunction.constant(ash?10:0));c.setStartLifetime(NumberFunction.constant(ash?22:12));
        c.setMaxParticles(128);c.setStartSpeed(NumberFunction.constant(ash?1.8:1.2));c.setSimulationSpace(ParticleConfig.Space.World);
        c.setStartSize(new NumberFunction3(ash?.06:.12,ash?.06:.12,ash?.06:.12));c.setStartColor(NumberFunction.color(ash?0xff49423b:0xffffa020));
        c.emission.setEmissionRate(NumberFunction.constant(minimal?1:4));c.shape.setShape(new Box());c.shape.setScale(new NumberFunction3(Math.min(2,width),Math.min(4,height),Math.min(2,width)));
        c.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        c.material.setCull(false);c.renderer.setBloomEffect(false);
        return emitter;
    }

    private static FX definition(float width,float height,boolean minimal){var fx=new FX();fx.getMainFX().objects().add(emitter("higashi_embers",false,width,height,minimal));fx.getMainFX().objects().add(emitter("higashi_ash",true,width,height,minimal));return fx;}

    static boolean start(Vec3 at,float width,float height){var mc=Minecraft.getInstance();tick();if(mc.level==null||mc.player==null||mc.player.distanceToSqr(at)>80*80||ACTIVE.size()>=8)return false;
        var fx=definition(width,height,mc.options.particles().get()==net.minecraft.client.ParticleStatus.MINIMAL);var effect=new FXEffect(fx,mc.level){
            @Override public void start(){runtime=fx.createRuntime();runtime.root.updatePos(new Vector3f((float)at.x,(float)(at.y+height*.5),(float)at.z));runtime.emmit(this);}
        };effect.start();ACTIVE.add(new Running(effect.getRuntime(),mc.level,mc.level.getGameTime()+52));return true;
    }

    /**
     * Spawns a finite Photon 1 emissive "LED" particle burst synced with {@link com.bleachmod.client.particle.BleachVfxRenderer}
     * and {@link com.bleachmod.client.cinematic.QuincyVollstandigVisuals} so impacts and transformations radiate
     * real Photon particles & incandescent sparks that bloom under Oculus shaders.
     */
    static boolean startEnergyBurst(Vec3 at,int coreRgb,int midRgb,float radius,boolean pillar){
        var mc=Minecraft.getInstance();
        tick();
        if(mc.level==null||mc.player==null||mc.player.distanceToSqr(at)>88*88||ACTIVE.size()>=8)return false;
        boolean minimal=mc.options.particles().get()==net.minecraft.client.ParticleStatus.MINIMAL;
        var fx=new FX();
        float clampedR=Math.max(0.6F,Math.min(6.5F,radius));

        // 1. High-luminance incandescent LED core sparks (uses soft particle sprite, never solid white squares!)
        var core=new ParticleEmitter();core.setName("bleach_led_core");
        var cc=core.config;
        cc.setLooping(false);cc.setDuration(10);cc.setStartLifetime(NumberFunction.constant(pillar?26:18));
        cc.setMaxParticles(minimal?16:48);cc.setStartSpeed(NumberFunction.constant(pillar?3.6:2.8));
        cc.setSimulationSpace(ParticleConfig.Space.World);
        cc.setStartSize(new NumberFunction3(0.085,0.085,0.085));
        cc.setStartColor(NumberFunction.color(0xFF000000|(coreRgb&0xFFFFFF)));
        cc.emission.setEmissionRate(NumberFunction.constant(minimal?3:9));
        if(pillar){
            var cone=new Cone();cone.setAngle(18F);cone.setRadius(clampedR*0.32F);
            cc.shape.setShape(cone);
            cc.shape.setRotation(new NumberFunction3(-90,0,0));
        }else{
            var sphere=new Sphere();sphere.setRadius(clampedR*0.28F);sphere.setRadiusThickness(0.45F);
            cc.shape.setShape(sphere);
        }
        cc.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        cc.material.setCull(false);cc.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(core);

        // 2. Saturated neon outer aura motes
        var aura=new ParticleEmitter();aura.setName("bleach_led_aura");
        var ac=aura.config;
        ac.setLooping(false);ac.setDuration(14);ac.setStartLifetime(NumberFunction.constant(pillar?32:22));
        ac.setMaxParticles(minimal?18:56);ac.setStartSpeed(NumberFunction.constant(pillar?2.4:1.9));
        ac.setSimulationSpace(ParticleConfig.Space.World);
        ac.setStartSize(new NumberFunction3(0.11,0.11,0.11));
        ac.setStartColor(NumberFunction.color(0xE8000000|(midRgb&0xFFFFFF)));
        ac.emission.setEmissionRate(NumberFunction.constant(minimal?3:8));
        var ring=new Circle();ring.setRadius(clampedR*0.55F);ring.setRadiusThickness(0.60F);
        ac.shape.setShape(ring);
        ac.shape.setRotation(new NumberFunction3(-90,0,0));
        ac.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        ac.material.setCull(false);ac.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(aura);

        var effect=new FXEffect(fx,mc.level){
            @Override public void start(){
                runtime=fx.createRuntime();
                runtime.root.updatePos(new Vector3f((float)at.x,(float)at.y,(float)at.z));
                runtime.emmit(this);
            }
        };
        effect.start();
        ACTIVE.add(new Running(effect.getRuntime(),mc.level,mc.level.getGameTime()+42));
        return true;
    }

    /** Ryujin Bankai detail FX: glowing embers rising through the smoke column + incandescent sparks around the skull. */
    private static FX ryujinDetailFX(Vec3 forward,boolean minimal){
        Vec3 behind=new Vec3(-forward.x,0,-forward.z);
        if(behind.lengthSqr()<1e-5)behind=new Vec3(0,0,-1); else behind=behind.normalize();
        var fx=new FX();

        // 1. Molten embers swirling up inside the smoke plume
        var smokeEmbers=new ParticleEmitter();smokeEmbers.setName("ryujin_smoke_embers");
        var sc=smokeEmbers.config;
        sc.setLooping(true);sc.setDuration(80);sc.setStartLifetime(NumberFunction.constant(36));
        sc.setMaxParticles(minimal?40:140);sc.setStartSpeed(NumberFunction.constant(2.6));
        sc.setSimulationSpace(ParticleConfig.Space.World);
        sc.setStartSize(new NumberFunction3(.13,.13,.13));
        sc.setStartColor(NumberFunction.color(0xffff9624));
        sc.emission.setEmissionRate(NumberFunction.constant(minimal?2:6));
        var cone=new Cone();cone.setAngle(24F);cone.setRadius(3.2F);
        sc.shape.setShape(cone);
        sc.shape.setPosition(new NumberFunction3(behind.x*2.2,1.8,behind.z*2.2));
        sc.shape.setRotation(new NumberFunction3(-90,0,0));
        sc.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        sc.material.setCull(false);sc.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(smokeEmbers);

        // 2. Dense living charcoal smoke billowing directly off the v21 skull's cheeks, crown & jaw
        var skullSmoke=new ParticleEmitter();skullSmoke.setName("ryujin_skull_smoke_billow");
        var skc=skullSmoke.config;
        skc.setLooping(true);skc.setDuration(80);skc.setStartLifetime(NumberFunction.constant(44));
        skc.setMaxParticles(minimal?32:120);skc.setStartSpeed(NumberFunction.constant(0.85));
        skc.setSimulationSpace(ParticleConfig.Space.World);
        skc.setStartSize(new NumberFunction3(1.15,1.15,1.15));
        skc.setStartColor(NumberFunction.color(0x7c181618));
        skc.emission.setEmissionRate(NumberFunction.constant(minimal?2:5));
        var smokeRing=new Sphere();smokeRing.setRadius(6.8F);smokeRing.setRadiusThickness(0.45F);
        skc.shape.setShape(smokeRing);
        skc.shape.setPosition(new NumberFunction3(behind.x*18.0,11.5,behind.z*18.0));
        skc.material.setMaterial(new TextureMaterial(SMOKE_PUFF_TEX));
        skc.material.setCull(false);skc.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(skullSmoke);

        // 3. Fine ember sparks drifting around the v21 skull smoke
        var skullSparks=new ParticleEmitter();skullSparks.setName("ryujin_skull_sparks");
        var kc=skullSparks.config;
        kc.setLooping(true);kc.setDuration(80);kc.setStartLifetime(NumberFunction.constant(28));
        kc.setMaxParticles(minimal?28:85);kc.setStartSpeed(NumberFunction.constant(1.2));
        kc.setSimulationSpace(ParticleConfig.Space.World);
        kc.setStartSize(new NumberFunction3(.13,.13,.13));
        kc.setStartColor(NumberFunction.color(0xffff761c));
        kc.emission.setEmissionRate(NumberFunction.constant(minimal?1:4));
        var sphere=new Sphere();sphere.setRadius(5.2F);sphere.setRadiusThickness(0.28F);
        kc.shape.setShape(sphere);
        kc.shape.setPosition(new NumberFunction3(behind.x*11.5,11.5,behind.z*11.5));
        kc.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        kc.material.setCull(false);kc.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(skullSparks);

        // 3. Low warm heat motes dancing on the courtyard floor around the caster
        var floorHeat=new ParticleEmitter();floorHeat.setName("ryujin_floor_heat");
        var fc=floorHeat.config;
        fc.setLooping(true);fc.setDuration(80);fc.setStartLifetime(NumberFunction.constant(24));
        fc.setMaxParticles(minimal?28:90);fc.setStartSpeed(NumberFunction.constant(0.9));
        fc.setSimulationSpace(ParticleConfig.Space.World);
        fc.setStartSize(new NumberFunction3(.09,.09,.09));
        fc.setStartColor(NumberFunction.color(0xffffd264));
        fc.emission.setEmissionRate(NumberFunction.constant(minimal?1:4));
        var ring=new Circle();ring.setRadius(4.4F);ring.setRadiusThickness(0.65F);
        fc.shape.setShape(ring);
        fc.shape.setPosition(new NumberFunction3(0,0.35,0));
        fc.shape.setRotation(new NumberFunction3(-90,0,0));
        fc.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        fc.material.setCull(false);fc.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(floorHeat);
        return fx;
    }

    private static BeamEmitter spotlightBeam(String name,Vec3 fromLocal,Vec3 toLocal,float width,int argb){
        var beam=new BeamEmitter();beam.setName(name);
        beam.transform().position(new Vector3f((float)fromLocal.x,(float)fromLocal.y,(float)fromLocal.z));
        var c=beam.getConfig();
        c.setLooping(true);c.setDuration(120);
        c.getEnd().set((float)(toLocal.x-fromLocal.x),(float)(toLocal.y-fromLocal.y),(float)(toLocal.z-fromLocal.z));
        c.setWidth(NumberFunction.constant(width));
        c.setEmitRate(NumberFunction.constant(0.15));
        c.setColor(NumberFunction.color(argb));
        c.material.setMaterial(new TextureMaterial(GLOW_TEX));
        c.material.setCull(false);
        c.renderer.setBloomEffect(false);
        return beam;
    }

    /** Benihime theater FX: 3 Photon spotlight beams converging onto the player + illuminated dust + outer penumbra mist. */
    private static FX benihimeTheaterFX(Vec3 forward,boolean minimal){
        Vec3 f=new Vec3(forward.x,0,forward.z);
        if(f.lengthSqr()<1e-5)f=new Vec3(0,0,1); else f=f.normalize();
        Vec3 left=new Vec3(-f.z,0,f.x),behind=f.scale(-1.0);
        Vec3 playerCenter=new Vec3(0,0.85,0);
        var fx=new FX();

        // 1..2 Two full-height converging theatrical spotlight beams from above the camera frame onto the player's center
        Vec3 leftRig=left.scale(4.6).add(0,10.5,0).add(behind.scale(-1.4));
        Vec3 rightRig=left.scale(-4.6).add(0,10.5,0).add(behind.scale(-1.4));
        fx.getMainFX().objects().add(spotlightBeam("benihime_spot_left",leftRig,playerCenter,0.48F,0x2CFFF2D6));
        fx.getMainFX().objects().add(spotlightBeam("benihime_spot_right",rightRig,playerCenter,0.48F,0x2CFFF2D6));

        // 4. Illuminated golden-ivory dust motes suspended inside the central spotlight cone
        var motes=new ParticleEmitter();motes.setName("benihime_spot_motes");
        var mc=motes.config;
        mc.setLooping(true);mc.setDuration(100);mc.setStartLifetime(NumberFunction.constant(42));
        mc.setMaxParticles(minimal?24:84);mc.setStartSpeed(NumberFunction.constant(0.28));
        mc.setSimulationSpace(ParticleConfig.Space.World);
        mc.setStartSize(new NumberFunction3(.07,.07,.07));
        mc.setStartColor(NumberFunction.color(0xCCFFEECA));
        mc.emission.setEmissionRate(NumberFunction.constant(minimal?1:3));
        var spotCone=new Cone();spotCone.setAngle(16F);spotCone.setRadius(1.4F);
        mc.shape.setShape(spotCone);
        mc.shape.setPosition(new NumberFunction3(0,4.8,0));
        mc.shape.setRotation(new NumberFunction3(90,0,0));
        mc.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
        mc.material.setCull(false);mc.renderer.setBloomEffect(false);
        fx.getMainFX().objects().add(motes);

        // 5..6 Dark crimson-velvet penumbra haze flanking the curtains & stage perimeter
        for(int side=-1;side<=1;side+=2){
            var pen=new ParticleEmitter();pen.setName(side<0?"benihime_penumbra_r":"benihime_penumbra_l");
            var pc=pen.config;
            pc.setLooping(true);pc.setDuration(100);pc.setStartLifetime(NumberFunction.constant(48));
            pc.setMaxParticles(minimal?16:52);pc.setStartSpeed(NumberFunction.constant(0.22));
            pc.setSimulationSpace(ParticleConfig.Space.World);
            pc.setStartSize(new NumberFunction3(.42,.42,.42));
            pc.setStartColor(NumberFunction.color(0x883A0816));
            pc.emission.setEmissionRate(NumberFunction.constant(minimal?1:2));
            pc.shape.setShape(new Box());
            pc.shape.setScale(new NumberFunction3(2.8,3.6,6.0));
            Vec3 pos=left.scale(side*5.8).add(0,2.2,0).add(behind.scale(4.2));
            pc.shape.setPosition(new NumberFunction3(pos.x,pos.y,pos.z));
            pc.material.setMaterial(new TextureMaterial(PARTICLE_TEX));
            pc.material.setCull(false);pc.renderer.setBloomEffect(false);
            fx.getMainFX().objects().add(pen);
        }
        return fx;
    }

    static boolean startOrRefreshScene(String key,Vec3 anchor,Vec3 forward,boolean benihime,int ttlTicks){
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.player.distanceToSqr(anchor)>96*96)return false;
        long now=mc.level.getGameTime();
        var existing=SCENES.get(key);
        if(existing!=null&&existing.world==mc.level){
            SCENES.put(key,new Running(existing.runtime,mc.level,now+ttlTicks));
            return true;
        }
        stopScene(key);
        if(SCENES.size()>=6)return false;
        boolean minimal=mc.options.particles().get()==net.minecraft.client.ParticleStatus.MINIMAL;
        var fx=benihime?benihimeTheaterFX(forward,minimal):ryujinDetailFX(forward,minimal);
        var effect=new FXEffect(fx,mc.level){
            @Override public void start(){
                runtime=fx.createRuntime();
                runtime.root.updatePos(new Vector3f((float)anchor.x,(float)anchor.y,(float)anchor.z));
                runtime.emmit(this);
            }
        };
        effect.start();
        SCENES.put(key,new Running(effect.getRuntime(),mc.level,now+ttlTicks));
        return true;
    }

    static void stopScene(String key){
        var old=SCENES.remove(key);
        if(old!=null)old.runtime.destroy(true);
    }

    static void retainScenes(Set<String> keepKeys){
        for(String k:List.copyOf(SCENES.keySet())){
            if(!keepKeys.contains(k))stopScene(k);
        }
    }

    static void tick(){
        var mc=Minecraft.getInstance();
        boolean enabled=com.bleachmod.client.ClientVisualConfig.PHOTON_PILOT.get();
        var it=ACTIVE.iterator();
        while(it.hasNext()){var e=it.next();if(mc.level!=e.world||mc.level.getGameTime()>=e.until){e.runtime.destroy(true);it.remove();}}
        var sit=SCENES.entrySet().iterator();
        while(sit.hasNext()){var e=sit.next().getValue();if(mc.level!=e.world||mc.level.getGameTime()>=e.until||!enabled){e.runtime.destroy(true);sit.remove();}}
    }

    static void clear(){
        ACTIVE.forEach(e->e.runtime.destroy(true));ACTIVE.clear();
        SCENES.values().forEach(e->e.runtime.destroy(true));SCENES.clear();
    }

    static int activeSceneCount(){return SCENES.size();}

    static Path export() throws IOException {
        var folder=Minecraft.getInstance().gameDirectory.toPath().resolve("photon-pilot");Files.createDirectories(folder);var fx=definition(.7F,1.8F,false);var tag=new CompoundTag();tag.putInt("_version",1);tag.put("fx",fx.serializeNBT());
        try(var out=Files.newOutputStream(folder.resolve("higashi-incineration.fx"))){NbtIo.writeCompressed(tag,out);}
        var project=new FXProject().newEmptyProject();project.getFx().deserializeNBT(fx.serializeNBT());NbtIo.write(project.serializeNBT(),folder.resolve("higashi-incineration.fxproj").toFile());return folder.toAbsolutePath();
    }
}
