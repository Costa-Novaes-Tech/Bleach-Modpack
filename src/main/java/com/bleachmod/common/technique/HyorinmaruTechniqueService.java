package com.bleachmod.common.technique;

import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.init.ModItems;
import com.bleachmod.common.visual.IceTechniqueVisuals;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import java.util.*;

/** Provisional four-slot ice/control kit with bounded, temporary snowy terrain. */
public final class HyorinmaruTechniqueService {
    private record Field(Vec3 origin, Vec3 forward, boolean barrier, boolean bankai, String form,
                         net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, long start, long expires, int warning) { }
    private static final Map<UUID, Field> FIELDS = new HashMap<>();
    private static final Map<UUID, List<com.bleachmod.entity.IceDragonEntity>> DRAGONS = new HashMap<>();
    public static final int SHIKAI_ZONE_RADIUS = 10, BANKAI_ZONE_RADIUS = 30, SHIKAI_ZONE_TICKS = 80, BANKAI_ZONE_TICKS = 120;
    /** Between two wounds of the zone, and from the cast to the first one: counted from the cast, so whoever is inside always has the same time to leave. */
    public static final int ZONE_PULSE = 10;
    /** A whole stay takes eight wounds of the Shikai zone and twelve of the Bankai one. */
    public static final float SHIKAI_ZONE_WOUND = 23 / 8F, BANKAI_ZONE_WOUND = 29 / 12F;
    private HyorinmaruTechniqueService() { }
    public static void cancel(ServerPlayer player) {
        ElementalTechniqueService.cancel(player);
        drop(player.getUUID()); GlacialSnowData.get(player.serverLevel()).release(player.serverLevel(), player.getUUID());
        IceArmorService.cancel(player); IceControlService.cancel(player); BlizzardWeatherData.cancel(player);
        if (!ReleaseAnimationService.committing(player)) HyorinmaruCinematicService.cancel(player);
        var dragon = DRAGONS.remove(player.getUUID()); if (dragon != null) dragon.forEach(net.minecraft.world.entity.Entity::discard);
    }
    /** Ends the zone, and its warning with it. */
    private static void drop(UUID owner) { var f = FIELDS.remove(owner); if (f != null) com.bleachmod.common.AreaWarnings.end(f.warning); }
    public static void clear() { FIELDS.clear(); DRAGONS.values().forEach(list -> list.forEach(net.minecraft.world.entity.Entity::discard)); DRAGONS.clear(); IceArmorService.clear(); IceControlService.clear(); }
    public static void unload(net.minecraft.world.level.Level level) {
        FIELDS.values().removeIf(f -> f.dimension.equals(level.dimension())); IceArmorService.unload(level); IceControlService.unload(level);
        DRAGONS.values().removeIf(dragon -> { dragon.removeIf(e -> { if(e.level()!=level)return false;e.discard();return true; });return dragon.isEmpty(); });
    }
    public static boolean hasBankaiZone(ServerPlayer p) { var f=FIELDS.get(p.getUUID());return f!=null && f.bankai && !f.barrier && p.level().getGameTime()<f.expires; }
    public static boolean isActive(ServerPlayer player) { return FIELDS.containsKey(player.getUUID()); }
    public static boolean equipped(ServerPlayer p, PlayerData d) {
        return !SheathedWeapon.is(p.getMainHandItem()) && CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity()) && p.getMainHandItem().is(ModItems.HYORINMARU.get());
    }
    public static void executeSlot(ServerPlayer player, PlayerData data, int slot) {
        if (!TechniqueProgression.authorize(player, data, slot)) return;
        if (slot < 1 || slot > 4 || !data.getStatus().hasCreatedCharacter() || !player.isAlive() || player.isSpectator()) return;
        if (!equipped(player, data) || !Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())
                || !Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getActiveFormGroup())) {
            if (!equipped(player, data)) TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.NOT_DRAWN, 0);
            else TechniqueRefusal.send(player, slot, Component.translatable("message.bleachmod.technique.requires_hyorinmaru"));
            return;
        }
        String form = data.getCharacter().getActiveForm();
        boolean released = Reference.FORM_SHIKAI.equals(form) || Reference.FORM_BANKAI.equals(form);
        if (!Reference.FORM_SEALED.equals(form) && !released) {
            TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.FORM_LOCKED, 0); return;
        }
        if (released && !TransformationsHelper.isUnlocked(data, Reference.GROUP_ZANPAKUTO, form)) {
            TechniqueRefusal.send(player, slot, Component.translatable("message.bleachmod.hyorinmaru.locked")); return;
        }
        StatusData status = data.getStatus();
        int cooldown = switch (slot) {
            case 1 -> status.getTechniqueSlot1CooldownTicks(); case 2 -> status.getTechniqueSlot2CooldownTicks();
            case 3 -> status.getTechniqueSlot3CooldownTicks(); default -> status.getTechniqueSlot4CooldownTicks();
        };
        boolean bankai = Reference.FORM_BANKAI.equals(form);
        var definition = TechniqueDefinitions.require(CharacterData.HYORINMARU, form, slot);
        float cost = definition.cost();
        if (TechniqueCost.refuse(player, slot, cooldown, data.getResources(), cost) || !data.getResources().consumeReiatsu(cost)) return;
        switch (slot) {
            case 1 -> status.setTechniqueSlot1CooldownTicks(definition.cooldownTicks());
            case 2 -> status.setTechniqueSlot2CooldownTicks(definition.cooldownTicks());
            case 3 -> status.setTechniqueSlot3CooldownTicks(definition.cooldownTicks());
            case 4 -> status.setTechniqueSlot4CooldownTicks(definition.cooldownTicks());
        }
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        if (slot <= 2) strike(player, slot, released, bankai, forward);
        else if (!released && slot == 3) IceArmorService.begin(player, data);
        else if (!released) duelControl(player, forward);
        else {
            drop(player.getUUID()); // One field per owner, including free-cast test mode.
            long now = player.level().getGameTime(); int lasts = slot == 3 ? 60 : bankai ? BANKAI_ZONE_TICKS : SHIKAI_ZONE_TICKS, warning = 0; double radius = bankai ? BANKAI_ZONE_RADIUS : SHIKAI_ZONE_RADIUS;
            // The zone stays where it was cast, but what stops it is a wall between the target and the owner, who may walk: the outline cannot promise a safe corner.
            if (slot == 4) warning = com.bleachmod.common.AreaWarnings.technique(player, com.bleachmod.common.network.s2c.AreaWarningS2C.ICE, com.bleachmod.common.visual.WarningArea.circle(radius + com.bleachmod.common.visual.WarningArea.PLAYER / 2).between(-5.8, 4), player.position(), com.bleachmod.common.network.s2c.AreaWarningS2C.NO_WALLS, ZONE_PULSE, lasts - ZONE_PULSE);
            Field field = new Field(slot == 3 ? player.position().add(forward.scale(3)) : player.position(), forward,
                    slot == 3, bankai, form, player.level().dimension(), now, now + lasts + 1, warning); // the last wound lands on the last tick
            GlacialSnowData.get(player.serverLevel()).release(player.serverLevel(), player.getUUID());
            FIELDS.put(player.getUUID(), field);
            if (slot == 4 && bankai) {
                var old = DRAGONS.remove(player.getUUID());
                if (old != null) old.forEach(net.minecraft.world.entity.Entity::discard);
                var dragon = com.bleachmod.registry.ModEntities.ICE_DRAGON.get().create(player.serverLevel());
                if (dragon != null) {
                    dragon.configureRoar(player, player.position(), player.getYRot(), 120);
                    if (player.serverLevel().addFreshEntity(dragon)) {
                        var group = new java.util.ArrayList<com.bleachmod.entity.IceDragonEntity>();
                        group.add(dragon);
                        DRAGONS.put(player.getUUID(), group);
                    }
                }
            }
        }
        player.serverLevel().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.GLASS_BREAK, player.getSoundSource(), 0.7F, bankai ? 0.7F : 1.2F);
        SyncHelper.resources(player);
    }
    private static void strike(ServerPlayer p, int slot, boolean released, boolean bankai, Vec3 forward) {
        if(released && slot==1) {
            var old=DRAGONS.remove(p.getUUID());if(old!=null)old.forEach(net.minecraft.world.entity.Entity::discard);
            var group=new ArrayList<com.bleachmod.entity.IceDragonEntity>();var hits=new HashSet<UUID>();
            for(double angle:bankai?new double[]{0,-25,25}:new double[]{0}) {
                var dragon=com.bleachmod.registry.ModEntities.ICE_DRAGON.get().create(p.serverLevel());
                if(dragon==null)continue;
                var aim=forward.yRot((float)Math.toRadians(angle));
                dragon.configure(p,aim,bankai,hits);if(!p.serverLevel().addFreshEntity(dragon))continue;group.add(dragon);
                if(!bankai)dragon.art=BladeArtService.open(p,com.bleachmod.common.network.s2c.BladeArtS2C.DRAGON,com.bleachmod.common.visual.IceDragonPath.LIFE-1,0,()->!dragon.isRemoved());
            }
            DRAGONS.put(p.getUUID(),group);return;
        }
        var visual = new IceTechniqueVisuals.Cut(slot, released, bankai);
        double range = visual.range();
        double halfAngle = visual.halfAngle();
        for (LivingEntity target : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> TechniqueTargets.allowed(p, e))) {
            Vec3 delta = target.position().subtract(p.position());
            double forwardDistance = delta.dot(forward);
            double lateral = Math.abs(delta.x * forward.z - delta.z * forward.x);
            if (forwardDistance < 0 || forwardDistance > range || lateral > 0.7 + forwardDistance * Math.tan(halfAngle)
                    || Math.abs(delta.y) > 3 || !p.hasLineOfSight(target)) continue;
            float damage = !released ? 3 : slot == 1 ? (bankai ? 12 : 8) : (bankai ? 6 : 4);
            if (MasteryPracticeService.hurt(p, target, p.damageSources().playerAttack(p), damage, slot)) {
                if (released) IceControlService.chill(p, target, slot == 1 ? 60 : 80, bankai ? 2 : 1, slot);
                else target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            }
        }
        IceTechniqueVisuals.cut(p, visual, forward);
        p.serverLevel().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, p.getSoundSource(), 0.8F, 0.8F);
    }

    private static void duelControl(ServerPlayer p, Vec3 forward) {
        LivingEntity target = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5), e -> {
            Vec3 delta = e.position().subtract(p.position()); double ahead = delta.dot(forward);
            return TechniqueTargets.allowed(p, e) && ahead >= 0 && ahead <= 5 && Math.abs(delta.y) <= 2
                    && Math.abs(delta.x * forward.z - delta.z * forward.x) <= 0.7 + ahead * Math.tan(Math.toRadians(20)) && p.hasLineOfSight(e);
        }).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        if (target == null) return;
        IceControlService.chill(p, target, 60, 3, 4);
        target.push(forward.x * 0.45, 0.1, forward.z * 0.45); target.hurtMarked = true;
        IceTechniqueVisuals.duel(p, target.position());
    }
    public static void tick(ServerPlayer p, PlayerData d) {
        IceArmorService.tick(p);
        // Bankai atmosphere is local; never acquire a dimension-wide weather lease.
        if (CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity()) && equipped(p,d)
                && p.isAlive() && !p.isSpectator() && Reference.FORM_BANKAI.equals(d.getCharacter().getActiveForm())
                && !ReleaseAnimationService.busy(p) && p.tickCount % 8 == 0) {
            IceTechniqueVisuals.blizzardAura(p);
        }
        var dragon = DRAGONS.get(p.getUUID()); if (dragon != null) { dragon.removeIf(net.minecraft.world.entity.Entity::isRemoved); if(dragon.isEmpty())DRAGONS.remove(p.getUUID()); }
        Field f = FIELDS.get(p.getUUID());
        if (f == null) return;
        long time = p.level().getGameTime();
        if (!p.isAlive() || p.isSpectator() || !equipped(p, d) || !d.getStatus().hasCreatedCharacter()
                || !f.dimension.equals(p.level().dimension()) || !f.form.equals(d.getCharacter().getActiveForm()) || time >= f.expires) {
            drop(p.getUUID()); GlacialSnowData.get(p.serverLevel()).release(p.serverLevel(), p.getUUID());
            return; // Field expiration must not cancel independent Bankai weather or armor.
        }
        if (time % 4 == 0) {
            double zoneRadius = f.bankai ? BANKAI_ZONE_RADIUS : SHIKAI_ZONE_RADIUS;
            IceTechniqueVisuals.field(p, f.origin, f.forward, f.barrier, f.bankai, zoneRadius, time);
            if (!f.barrier) snowPatches(p, f, zoneRadius);
        }
        long age = time - f.start; if (age < ZONE_PULSE || age % ZONE_PULSE != 0) return;
        double range = f.barrier ? 4 : f.bankai ? BANKAI_ZONE_RADIUS : SHIKAI_ZONE_RADIUS;
        for (LivingEntity target : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(f.origin, f.origin).inflate(range, 5, range),
                e -> TechniqueTargets.allowed(p, e))) {
            Vec3 delta = target.position().subtract(f.origin);
            if (!p.hasLineOfSight(target)) continue;
            if (f.barrier) {
                double lateral = Math.abs(delta.x * f.forward.z - delta.z * f.forward.x);
                if (Math.abs(delta.dot(f.forward)) > 0.8 || lateral > 3 || Math.abs(delta.y) > 3) continue;
                IceControlService.chill(p, target, 30, f.bankai ? 2 : 1, f.barrier ? 3 : 4);
                target.push(f.forward.x * 0.22, 0.04, f.forward.z * 0.22); target.hurtMarked = true;
            } else if (TechniqueGeometry.intersectsCylinder(f.origin, range, 4, 4, target.getBoundingBox())
                    && MasteryPracticeService.hurt(p, target, p.damageSources().playerAttack(p), f.bankai ? BANKAI_ZONE_WOUND : SHIKAI_ZONE_WOUND, 4)) {
                IceControlService.chill(p, target, 40, f.bankai ? 3 : 1, f.barrier ? 3 : 4);
            }
        }
    }
    private static void snowPatches(ServerPlayer p, Field f, double radius) {
        // Fixed attempt budget, clustered carpets across the disk; never scans all 2,800 Bankai columns.
        var level = p.serverLevel(); var snow = GlacialSnowData.get(level);
        if (snow.ownerCount(p.getUUID()) >= GlacialSnowData.OWNER_LIMIT) return;
        for (int i = 0; i < (f.bankai ? 12 : 6); i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(level.random.nextDouble()) * Math.max(0, radius - 2);
            var center = net.minecraft.core.BlockPos.containing(f.origin.add(Math.cos(angle) * distance, 3, Math.sin(angle) * distance));
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var column = center.offset(dx, 0, dz);
                for (int dy = 0; dy <= 7; dy++) {
                    var pos = column.below(dy); if (!level.hasChunkAt(pos)) break;
                    if (snow.place(level, pos, p.getUUID(), f.expires, f.bankai ? 1 + level.random.nextInt(3) : 1)) break;
                }
            }
        }
    }
}
