package com.bleachmod.common.technique;

import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.bleachmod.common.events.BleachEvents;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.NozarashiArtS2C;
import com.bleachmod.common.visual.BerserkVisuals;
import com.bleachmod.init.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * Zaraki Kenpachi kit. Sealed: brute swordsmanship and the eyepatch limiter. Shikai: the Nozarashi cleaver.
 * Bankai (Berserk Mode): charges, combos and a world-splitting cut that wounds its wielder.
 * Runtime state is transient and cleared on form change, death, logout, dimension change and server stop.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class NozarashiTechniqueService {
    public static final float EYEPATCH_BONUS = .30F, THIRST_STACK = .05F, THIRST_MAX = .40F, THIRST_LIFESTEAL = .15F;
    public static final int THIRST_TICKS = 200, CHARGE_TICKS = 10, KENDO_DAMAGE = 17, FURY_STRIKE = 12, FURY_LAST = 18, CLEAVER_WINDUP = 20, LEAP_TIMEOUT = 50;
    public static final double CHARGE_SPEED = 1.4, CLEAVER_RANGE = 30;
    public static final float CLEAVER_DAMAGE = 88, CLEAVER_RECOIL = .15F;

    private static final class Runtime {
        boolean eyepatch;
        long thirstUntil; float thirst;
        int leapTicks = -1, warning;
        int chargeTicks; Vec3 chargeDirection = Vec3.ZERO; final Set<UUID> chargeHits = new HashSet<>();
        int furyHits, furyDelay;
        int cleaverTicks = -1; Vec3 cleaverDirection = Vec3.ZERO;
        Windup windup; /** Game time on which the strap of the eyepatch gives; 0 when nothing is being pulled. */ long rip; /** The art of the eyepatch that came off last. */ int bared; /** How much of his reiatsu the others see: 3, 2, 1, or 0 with the eyepatch on. */ int level;
        boolean idle() { return windup == null && rip == 0 && !eyepatch && thirst == 0 && thirstUntil == 0 && leapTicks < 0 && chargeTicks <= 0 && furyHits <= 0 && cleaverTicks < 0; }
    }
    /**
     * A blow that is still on its way: from the key to the tick it lands its owner walks, and does nothing else. {@code lands} runs on that tick, with the look and the place of that moment; {@code lost} when it never gets there, and its cost stays spent.
     * Any form may use it: see {@link #windUp} and {@link #winding}.
     */
    private record Windup(long due, Runnable lands, Runnable lost) { }
    private static final Map<UUID, Runtime> ACTIVE = new HashMap<>();
    /** Who asked not to be drawn with the eyepatch. */
    private static final Set<UUID> BAREFACED = new HashSet<>();
    /** Landing grace after Crushing Leap, kept apart from the runtime so the slam can end it. */
    private static final Map<UUID, Long> FALL_GRACE = new HashMap<>();
    private NozarashiTechniqueService() { }
    private static Runtime runtime(ServerPlayer player) { return ACTIVE.computeIfAbsent(player.getUUID(), id -> new Runtime()); }

    public static boolean equipped(ServerPlayer p, PlayerData d) {
        return !SheathedWeapon.is(p.getMainHandItem()) && CharacterData.NOZARASHI.equals(d.getCharacter().getZanpakutoIdentity()) && p.getMainHandItem().is(ModItems.NOZARASHI.get());
    }
    public static boolean eyepatchActive(ServerPlayer player) { var r = ACTIVE.get(player.getUUID()); return r != null && r.eyepatch; }
    /** Slots still running, for the owner's bar: bit n-1 is slot n. */
    public static int inUse(ServerPlayer player, PlayerData data) {
        var r = ACTIVE.get(player.getUUID());
        if (r == null) return 0;
        String form = data.getCharacter().getActiveForm();
        return r.eyepatch && "sealed".equals(form) || "shikai".equals(form) && player.level().getGameTime() < r.thirstUntil ? 1 << 2 : 0;
    }
    public static boolean charging(ServerPlayer player) { var r = ACTIVE.get(player.getUUID()); return r != null && (r.chargeTicks > 0 || r.cleaverTicks >= 0); }
    /** True from the key to the damage of a blow that lands later: no other technique, plain blow, dodge, guard or Shunpo until then. Walking is free. */
    public static boolean winding(ServerPlayer player) { var r = ACTIVE.get(player.getUUID()); return r != null && r.windup != null; }
    private static void windUp(ServerPlayer player, Runtime r, int ticks, Runnable lands, Runnable lost) { r.windup = new Windup(player.level().getGameTime() + ticks, lands, lost); }
    private static void lose(Runtime r) { var w = r.windup; r.windup = null; if (w != null) w.lost.run(); }

    /** The eyepatch for everybody else, with the looks of the player, so that who comes later sees it right: 0 on his face; 1 to 3 when it is off, by how much reiatsu is left; 4 more when he does not want it drawn. */
    public static int eyepatchView(ServerPlayer player) { var r = ACTIVE.get(player.getUUID()); return (r != null && r.eyepatch ? Math.max(1, r.level) : 0) + (BAREFACED.contains(player.getUUID()) ? 4 : 0); }
    public static void showEyepatch(ServerPlayer player, boolean shown) { if (shown ? BAREFACED.remove(player.getUUID()) : BAREFACED.add(player.getUUID())) SyncHelper.appearance(player); }
    /** Three steps, each a third of the bar; a little slack on the way up, so that it does not blink on the border. */
    private static int level(Runtime r, PlayerData data) {
        float left = data.getResources().getCurrentReiatsu() / Math.max(1, data.getResources().getMaxReiatsu()); int now = left > 2 / 3F ? 3 : left > 1 / 3F ? 2 : 1;
        return now > r.level && r.level > 0 && left < r.level / 3F + .04F ? r.level : now;
    }

    /** Extra zanjutsu multiplier from the eyepatch limiter and Battle Thirst stacks. */
    public static float damageBonus(ServerPlayer player, PlayerData data) {
        var r = ACTIVE.get(player.getUUID());
        if (r == null || !equipped(player, data)) return 0;
        return (r.eyepatch ? EYEPATCH_BONUS : 0) + (player.level().getGameTime() < r.thirstUntil ? r.thirst : 0);
    }

    public static void executeSlot(ServerPlayer player, PlayerData data, int slot) {
        if (NozarashiReleaseEffects.inCinematic(player)) {
            TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.BUSY, 0); return;
        }
        if (!equipped(player, data) || !Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getActiveFormGroup())) {
            if (!equipped(player, data)) TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.NOT_DRAWN, 0);
            else TechniqueRefusal.send(player, slot, Component.translatable("message.bleachmod.technique.requires_nozarashi"));
            return;
        }
        String form = data.getCharacter().getActiveForm();
        var definition = TechniqueDefinitions.require(CharacterData.NOZARASHI, form, slot);
        boolean sealed = Reference.FORM_SEALED.equals(form), bankai = Reference.FORM_BANKAI.equals(form);
        Runtime r = runtime(player);
        if (winding(player)) { TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.BUSY, 0); return; }
        // The eyepatch is a toggle: removing it costs nothing up front, putting it back is always allowed.
        if (sealed && slot == 3 && r.eyepatch) { setEyepatch(player, data, r, false, false); return; }
        if (charging(player)) { TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.BUSY, 0); return; }
        StatusData status = data.getStatus();
        int cooldown = switch (slot) {
            case 1 -> status.getTechniqueSlot1CooldownTicks(); case 2 -> status.getTechniqueSlot2CooldownTicks();
            case 3 -> status.getTechniqueSlot3CooldownTicks(); default -> status.getTechniqueSlot4CooldownTicks();
        };
        if (cooldown > 0) {
            TechniqueRefusal.send(player, slot, TechniqueRefusal.Reason.COOLDOWN, (cooldown + 19) / 20); return;
        }
        if (sealed && slot == 4 && data.getResources().isStaminaExhausted()) {
            TechniqueRefusal.send(player, slot, Component.translatable("message.bleachmod.nozarashi.kendo_exhausted")); return;
        }
        if (TechniqueCost.refuse(player, slot, 0, data.getResources(), definition.cost())
                || !data.getResources().consumeReiatsu(definition.cost())) return;
        switch (slot) {
            case 1 -> status.setTechniqueSlot1CooldownTicks(definition.cooldownTicks());
            case 2 -> status.setTechniqueSlot2CooldownTicks(definition.cooldownTicks());
            case 3 -> status.setTechniqueSlot3CooldownTicks(definition.cooldownTicks());
            default -> status.setTechniqueSlot4CooldownTicks(definition.cooldownTicks());
        }
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        if (sealed) switch (slot) {
            case 1 -> brutalCut(player, r);
            case 2 -> spiritualPressure(player, 6, NozarashiArtS2C.PRESSURE_LASTS, 1, false);
            case 3 -> setEyepatch(player, data, r, true, false);
            default -> kendo(player, data, r);
        } else if (!bankai) switch (slot) {
            case 1 -> nozarashiCut(player, forward);
            case 2 -> crushingLeap(player, r, forward);
            case 3 -> battleThirst(player, r);
            default -> drinkNozarashi(player, forward);
        } else switch (slot) {
            case 1 -> { r.chargeTicks = CHARGE_TICKS; r.chargeDirection = forward; r.chargeHits.clear(); BerserkVisuals.trail(player);
                NozarashiReleaseEffects.roar(player, 1.2F); NozarashiReleaseEffects.shake(player, 3); }
            case 2 -> { r.furyHits = 3; r.furyDelay = 0; }
            case 3 -> spiritualPressure(player, 10, 100, 2, true);
            default -> { r.cleaverTicks = CLEAVER_WINDUP; r.cleaverDirection = forward;
                r.warning = com.bleachmod.common.AreaWarnings.technique(player, com.bleachmod.common.network.s2c.AreaWarningS2C.CRACK, com.bleachmod.common.visual.WarningArea.line(CLEAVER_RANGE + .5, 5, player.getYRot()).between(-3.5, 3.5), player.position().subtract(forward.scale(.5)), player.getEyeHeight(), CLEAVER_WINDUP + 1, 0);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, player.getSoundSource(), 1.2F, .7F); }
        }
        SyncHelper.resources(player);
    }

    private static boolean inCone(ServerPlayer p, LivingEntity target, Vec3 origin, Vec3 forward, double range, double halfWidth, double widen) {
        Vec3 delta = target.position().subtract(origin);
        double ahead = delta.dot(forward), lateral = Math.abs(delta.x * forward.z - delta.z * forward.x);
        return ahead >= -.5 && ahead <= range && lateral <= halfWidth + Math.max(0, ahead) * widen
                && Math.abs(delta.y) <= 3.5 && p.hasLineOfSight(target);
    }
    private static List<LivingEntity> targets(ServerPlayer p, Vec3 center, double radius) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().move(center.subtract(p.position())).inflate(radius),
                e -> TechniqueTargets.allowed(p, e));
    }
    /** Set while a technique deals damage, so melee hammer impacts do not repeat on technique hits. */
    private static final ThreadLocal<Boolean> IN_TECHNIQUE = ThreadLocal.withInitial(() -> false);
    private static boolean hit(ServerPlayer p, LivingEntity target, float damage, int slot, Vec3 push, double lift) {
        IN_TECHNIQUE.set(true);
        try {
            boolean hurt = MasteryPracticeService.hurt(p, target, p.damageSources().playerAttack(p), damage, slot);
            if (hurt) { target.push(push.x, lift, push.z); target.hurtMarked = true; }
            return hurt;
        } finally { IN_TECHNIQUE.set(false); }
    }
    /** As {@link #hit}, but who is struck stays where he stands: neither the technique nor the plain blow of the game under it throws him (RN-1, ch. 311 and ep. 202). How fast he was falling is kept. */
    private static boolean cut(ServerPlayer p, LivingEntity target, float damage, int slot) {
        Vec3 before = target.getDeltaMovement(); IN_TECHNIQUE.set(true);
        try {
            boolean hurt = MasteryPracticeService.hurt(p, target, p.damageSources().playerAttack(p), damage, slot);
            if (hurt) { target.setDeltaMovement(0, Math.min(0, before.y), 0); target.hasImpulse = true; target.hurtMarked = true; }
            return hurt;
        } finally { IN_TECHNIQUE.set(false); }
    }
    /** The damage lands on the click, but the blade only reaches the body about three ticks later; the blood, the crash and the crater of the blow wait for it. The crater opens where the target stood when it was hurt, with the size of that moment. */
    public static final int HAMMER_FALL = 3;
    private record Hammer(ServerPlayer owner, net.minecraft.server.level.ServerLevel level, LivingEntity target, Vec3 at, String form, float strength, long due) { }
    private static final List<Hammer> HAMMERS = new java.util.ArrayList<>();
    public static int fallingHammers(ServerPlayer p) { return (int) HAMMERS.stream().filter(h -> h.owner == p).count(); }
    private static void landHammers(ServerPlayer p) {
        if (HAMMERS.isEmpty()) return; long time = p.level().getGameTime();
        for (var it = HAMMERS.iterator(); it.hasNext(); ) { var h = it.next(); if (h.owner.isRemoved()) { it.remove(); continue; } if (h.owner != p || time < h.due) continue; it.remove(); if (h.level == p.level()) land(p, h); }
    }
    private static void land(ServerPlayer p, Hammer h) {
        BerserkVisuals.hammer(p, h.target.isAlive() && h.target.level() == h.level ? h.target.position() : h.at, h.strength); var at = net.minecraft.core.BlockPos.containing(h.at);
        BerserkTerrain.crater(p, h.at, BerserkTerrain.hammerRadius(h.form), BerserkTerrain.hammerDepth(h.form));
        h.level.playSound(null, at, SoundEvents.ANVIL_LAND, p.getSoundSource(), .5F + h.strength * .25F, .5F);
        if (h.strength > 2) { h.level.playSound(null, at, SoundEvents.GENERIC_EXPLODE, p.getSoundSource(), .6F, .8F); NozarashiReleaseEffects.shake(p, 2); }
    }
    /** Every plain blow with Nozarashi lands like a hammer: crater, rubble and a dull metallic crash. */
    public static void meleeHammer(ServerPlayer p, PlayerData d, LivingEntity target) {
        if (IN_TECHNIQUE.get() || !equipped(p, d) || !Reference.GROUP_ZANPAKUTO.equals(d.getCharacter().getActiveFormGroup())) return;
        String form = d.getCharacter().getActiveForm();
        float strength = Reference.FORM_BANKAI.equals(form) ? 2.2F : Reference.FORM_SHIKAI.equals(form) ? 1.6F : 1F;
        HAMMERS.add(new Hammer(p, p.serverLevel(), target, target.position(), form, strength, p.level().getGameTime() + HAMMER_FALL));
    }

    // ---- Sealed ----
    private static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) { p.serverLevel().playSound(null, p.blockPosition(), sound, p.getSoundSource(), volume, pitch); }
    /** How long each picture lasts on the screens, past the gesture of its owner. */
    private static final int CUT_SEEN = 46, PRESSURE_SEEN = 68, BARE_SEEN = 52, COVERED_SEEN = 12, KENDO_SEEN = 72;
    private static void brutalCut(ServerPlayer p, Runtime r) {
        int art = NozarashiArtService.open(p, NozarashiArtS2C.CUT, CUT_SEEN, 1, r.eyepatch);
        windUp(p, r, NozarashiArtS2C.CUT_LANDS, () -> {
            Vec3 forward = Vec3.directionFromRotation(0, p.getYRot()); NozarashiArtService.landed(art, r.eyepatch);
            for (LivingEntity t : targets(p, p.position(), 5)) if (inCone(p, t, p.position(), forward, 4.5, .8, Math.tan(Math.toRadians(45))) && hit(p, t, 8, 1, forward.scale(.6), .2)) NozarashiArtService.hurt(art, t);
            BerserkTerrain.crater(p, p.position().add(forward.scale(3)), 1.5, 1);
            sound(p, SoundEvents.ANVIL_LAND, 1, .55F); sound(p, SoundEvents.STONE_BREAK, 1, .6F); NozarashiReleaseEffects.shake(p, 1);
        }, () -> NozarashiArtService.end(art));
    }
    private static void spiritualPressure(ServerPlayer p, double radius, int ticks, int amplifier, boolean roar) {
        int art = roar ? 0 : NozarashiArtService.open(p, NozarashiArtS2C.PRESSURE, PRESSURE_SEEN, 1, eyepatchActive(p));
        for (LivingEntity t : targets(p, p.position(), radius)) {
            if (t.distanceToSqr(p) > radius * radius) continue;
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier), p);
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, amplifier - 1), p);
            Vec3 away = t.position().subtract(p.position()).normalize();
            if (roar) hit(p, t, 19, 3, away.scale(1.1), .35);
            else { t.push(away.x * .5, .1, away.z * .5); t.hurtMarked = true; MasteryPracticeService.control(p, t, 2); NozarashiArtService.hurt(art, t); }
        }
        if (roar) { for (int wave = 1; wave <= 4; wave++) BerserkVisuals.ring(p, p.position(), radius * wave / 4, 64, true); NozarashiReleaseEffects.roar(p, 2.5F); NozarashiReleaseEffects.shake(p, 7); BerserkVisuals.pillar(p, Vec3.directionFromRotation(0, p.getYRot()), 4); }
        else { p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, p.getSoundSource(), 2, .7F); NozarashiReleaseEffects.shake(p, 2); }
    }
    /** From the key to the moment the strap gives. */
    private static final int RIP = 4;
    /** notify is for changes the player did not ask for. */
    private static void setEyepatch(ServerPlayer p, PlayerData d, Runtime r, boolean active, boolean notify) {
        r.eyepatch = active; r.level = active ? level(r, d) : 0; r.rip = active ? p.level().getGameTime() + RIP : 0;
        NozarashiArtService.end(r.bared); // whoever puts it back at once sees no column
        if (active) r.bared = NozarashiArtService.open(p, NozarashiArtS2C.BARE, BARE_SEEN, 1, true);
        else if (equipped(p, d)) NozarashiArtService.open(p, NozarashiArtS2C.COVERED, COVERED_SEEN, 1, true);
        SyncHelper.appearance(p);
        if (notify) p.displayClientMessage(Component.translatable("message.bleachmod.nozarashi.eyepatch." + (active ? "off" : "on")), true);
    }
    private static void kendo(ServerPlayer p, PlayerData d, Runtime r) {
        float spent = d.getResources().spendAllStamina(), share = Math.min(1, spent / d.getResources().getMaxStamina());
        // A full bar lands the whole blow, whatever its size; an empty one a third of it.
        float damage = KENDO_DAMAGE * (6 + 12 * share) / 18;
        int art = NozarashiArtService.open(p, NozarashiArtS2C.KENDO, KENDO_SEEN, share, r.eyepatch);
        // It points, and turns with his look until the blow lands: one body is struck, not a place.
        int warning = com.bleachmod.common.AreaWarnings.technique(p, com.bleachmod.common.network.s2c.AreaWarningS2C.CRACK, com.bleachmod.common.visual.WarningArea.aim(4.5, 1.2, p.getYRot()).between(-3.5, 3.5), p.position(), p.getEyeHeight(), NozarashiArtS2C.KENDO_LANDS, 0);
        r.warning = warning;
        windUp(p, r, NozarashiArtS2C.KENDO_LANDS, () -> {
            Vec3 forward = Vec3.directionFromRotation(0, p.getYRot()); NozarashiArtService.landed(art, r.eyepatch);
            LivingEntity target = targets(p, p.position(), 5).stream().filter(t -> inCone(p, t, p.position(), forward, 4.5, .6, Math.tan(Math.toRadians(20))))
                    .min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
            if (target != null && cut(p, target, damage, 4)) NozarashiArtService.hurt(art, target);
            BerserkTerrain.quietCrater(p, p.position().add(forward.scale(3)), 1.5 + spent / 100, 2);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .5F); sound(p, SoundEvents.DEEPSLATE_BREAK, 1.2F, .5F); sound(p, SoundEvents.ANVIL_LAND, .7F, .45F);
            NozarashiReleaseEffects.shake(p, 4);
            p.setSprinting(false);
        }, () -> { NozarashiArtService.end(art); com.bleachmod.common.AreaWarnings.end(warning); });
    }

    // ---- Shikai: Nozarashi ----
    private static void nozarashiCut(ServerPlayer p, Vec3 forward) {
        for (LivingEntity t : targets(p, p.position().add(forward.scale(6)), 7)) if (inCone(p, t, p.position(), forward, 12, 1.2, 0))
            hit(p, t, 19, 1, forward.scale(.3), .45);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        BerserkVisuals.crescent(p, forward, 2.5, 5, true);
        BerserkVisuals.fissure(p, p.position(), forward, 12, false);
        BerserkVisuals.impact(p, p.position().add(forward.scale(2.5)), 1.8F);
        BerserkTerrain.trench(p, p.position().add(forward), forward, 12, .9, 2);
        BerserkTerrain.crater(p, p.position().add(forward.scale(2.5)), 2, 2);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, p.getSoundSource(), 1.2F, .6F);
        NozarashiReleaseEffects.shake(p, 5);
    }
    private static void crushingLeap(ServerPlayer p, Runtime r, Vec3 forward) {
        p.setDeltaMovement(forward.x * 1.1, 1.05, forward.z * 1.1); p.hurtMarked = true;
        r.leapTicks = 0;
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.RAVAGER_STEP, p.getSoundSource(), 1.5F, .6F);
    }
    private static void slam(ServerPlayer p, boolean bankai) {
        double radius = bankai ? 6 : 4.5;
        for (LivingEntity t : targets(p, p.position(), radius)) {
            if (t.distanceToSqr(p) > radius * radius) continue;
            hit(p, t, bankai ? 12 : 18, 2, t.position().subtract(p.position()).normalize().scale(.6), .6);
        }
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        BerserkVisuals.impact(p, p.position(), 2.5F);
        BerserkTerrain.crater(p, p.position(), radius * .7, 2);
        BerserkVisuals.ring(p, p.position(), radius * .5, 40, true);
        BerserkVisuals.ring(p, p.position(), radius, 56, true);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, p.getSoundSource(), 1.6F, .5F);
        NozarashiReleaseEffects.shake(p, 6);
    }
    private static void battleThirst(ServerPlayer p, Runtime r) {
        r.thirstUntil = p.level().getGameTime() + THIRST_TICKS; r.thirst = 0;
        BerserkVisuals.ring(p, p.position(), 2, 40, true);
        NozarashiReleaseEffects.roar(p, 1.2F);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, p.getSoundSource(), 2, 1);
    }
    private static void drinkNozarashi(ServerPlayer p, Vec3 forward) {
        for (LivingEntity t : targets(p, p.position().add(forward.scale(5)), 6)) if (inCone(p, t, p.position(), forward, 10, 1.4, Math.tan(Math.toRadians(8))))
            hit(p, t, 40, 4, forward.scale(.8), .7);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        BerserkVisuals.crescent(p, forward, 6, 7, true);
        BerserkVisuals.fissure(p, p.position(), forward, 14, true);
        BerserkVisuals.impact(p, p.position().add(forward.scale(4)), 2.5F);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, p.getSoundSource(), 1.6F, .7F);
        BerserkTerrain.trench(p, p.position().add(forward.scale(1.5)), forward, 14, 1.3, 3);
        BerserkTerrain.crater(p, p.position().add(forward.scale(4)), 2.5, 3);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, p.getSoundSource(), 1.4F, .55F);
        NozarashiReleaseEffects.shake(p, 7);
    }

    // ---- Bankai: Berserk Mode ----
    private static void furyStrike(ServerPlayer p, int index) {
        Vec3 forward = Vec3.directionFromRotation(0, p.getYRot());
        for (LivingEntity t : targets(p, p.position(), 6)) if (inCone(p, t, p.position(), forward, 5, .8, Math.tan(Math.toRadians(30))))
            hit(p, t, index == 3 ? FURY_LAST : FURY_STRIKE, 2, forward.scale(index == 3 ? 1 : .25), index == 3 ? .5 : .1);
        BerserkVisuals.crescent(p, forward, 4, index == 3 ? 5 : 3.5, index == 3);
        BerserkVisuals.impact(p, p.position().add(forward.scale(3.5)), index == 3 ? 2.5F : 1.4F);
        BerserkTerrain.crater(p, p.position().add(forward.scale(3.5)), index == 3 ? 2.5 : 1.5, index == 3 ? 2 : 1);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, p.getSoundSource(), 1.2F, .4F + index * .1F);
        if (index == 3) { p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, p.getSoundSource(), 1.3F, .6F); NozarashiReleaseEffects.roar(p, 1); }
        NozarashiReleaseEffects.shake(p, index == 3 ? 6 : 3);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
    }
    private static void worldCleaver(ServerPlayer p, Vec3 forward) {
        for (LivingEntity t : targets(p, p.position().add(forward.scale(CLEAVER_RANGE / 2)), CLEAVER_RANGE / 2 + 2))
            if (inCone(p, t, p.position(), forward, CLEAVER_RANGE, 2.5, 0)) hit(p, t, CLEAVER_DAMAGE, 4, forward.scale(1.2), .9);
        BerserkVisuals.crescent(p, forward, 8, 8, true);
        BerserkVisuals.fissure(p, p.position(), forward, CLEAVER_RANGE, true);
        BerserkVisuals.impact(p, p.position().add(forward.scale(4)), 2.5F);
        BerserkVisuals.ring(p, p.position(), 3, 48, true);
        BerserkTerrain.trench(p, p.position().add(forward.scale(1.5)), forward, CLEAVER_RANGE, 1.6, 4);
        BerserkTerrain.crater(p, p.position().add(forward.scale(4)), 3.5, 3);
        BerserkVisuals.ring(p, p.position(), 7, 64, true);
        NozarashiReleaseEffects.roar(p, 3);
        NozarashiReleaseEffects.shake(p, 10);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, p.getSoundSource(), 2, .5F);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, p.getSoundSource(), 1.5F, .5F);
        // Canon cost: the wielder's arm breaks under the strain. Never lethal on its own.
        float recoil = Math.min(p.getMaxHealth() * CLEAVER_RECOIL, Math.max(0, p.getHealth() - 1));
        if (recoil > 0) p.hurt(p.damageSources().magic(), recoil);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1));
        p.displayClientMessage(Component.translatable("message.bleachmod.nozarashi.recoil"), true);
    }

    public static void tick(ServerPlayer p, PlayerData d) {
        landHammers(p);
        Runtime r = ACTIVE.get(p.getUUID());
        if (r == null) return;
        if (!p.isAlive() || p.isSpectator() || !equipped(p, d)) {
            com.bleachmod.common.AreaWarnings.end(r.warning); lose(r); NozarashiArtService.endAll(p);
            if (r.eyepatch) setEyepatch(p, d, r, false, true);
            ACTIVE.remove(p.getUUID()); return;
        }
        if (r.windup != null && d.getGuard().broken()) lose(r); // who is stunned does not finish it
        long time = p.level().getGameTime();
        if (r.eyepatch) {
            if (!d.getResources().consumeReiatsu(TechniqueDefinitions.require(CharacterData.NOZARASHI, Reference.FORM_SEALED, 3).drainPerTick())) setEyepatch(p, d, r, false, true);
            else { int level = level(r, d); if (level != r.level) { r.level = level; SyncHelper.appearance(p); } }
        }
        if (r.rip != 0 && time >= r.rip) { // the strap gives, and what it held comes out one tick later
            if (time == r.rip) sound(p, SoundEvents.LEASH_KNOT_BREAK, 1.2F, .7F); else { r.rip = 0; sound(p, SoundEvents.TRIDENT_RIPTIDE_3, 1, .55F); sound(p, SoundEvents.WARDEN_HEARTBEAT, 2, .6F); NozarashiReleaseEffects.shake(p, 3); }
        }
        if (r.windup != null && time >= r.windup.due) { var blow = r.windup; r.windup = null; blow.lands.run(); }
        if (r.thirstUntil != 0 && time >= r.thirstUntil) { r.thirstUntil = 0; r.thirst = 0; }
        if (r.leapTicks >= 0) {
            r.leapTicks++;
            if (r.leapTicks > 3 && p.onGround()) { r.leapTicks = -1; FALL_GRACE.put(p.getUUID(), time + 10); slam(p, false); }
            else if (r.leapTicks > LEAP_TIMEOUT) r.leapTicks = -1;
        }
        if (r.chargeTicks > 0) {
            r.chargeTicks--;
            BerserkTerrain.bulldoze(p, r.chargeDirection);
            p.setDeltaMovement(r.chargeDirection.x * CHARGE_SPEED, Math.min(p.getDeltaMovement().y, .1), r.chargeDirection.z * CHARGE_SPEED);
            p.hurtMarked = true;
            for (LivingEntity t : targets(p, p.position(), 1.6)) if (r.chargeHits.add(t.getUUID()))
                hit(p, t, 24, 1, r.chargeDirection.scale(1.3), .5);
            if (p.tickCount % 2 == 0) BerserkVisuals.trail(p);
            if (r.chargeTicks == 0) p.setDeltaMovement(p.getDeltaMovement().multiply(.2, 1, .2));
        }
        if (r.furyHits > 0 && --r.furyDelay <= 0) { furyStrike(p, 4 - r.furyHits); r.furyHits--; r.furyDelay = 6; }
        if (r.cleaverTicks >= 0) {
            p.setDeltaMovement(0, Math.min(p.getDeltaMovement().y, 0), 0); p.hurtMarked = true;
            if (r.cleaverTicks % 2 == 0) BerserkVisuals.ring(p, p.position(), .8 + r.cleaverTicks * .2, 32, true);
            if (r.cleaverTicks % 5 == 0) BerserkVisuals.aura(p, 3);
            if (r.cleaverTicks == HAMMER_FALL) p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); // only the arm: the blade takes these ticks to come down, and has to be on the ground when the damage lands
            if (r.cleaverTicks-- == 0) { r.cleaverTicks = -1; worldCleaver(p, r.cleaverDirection); }
        }
        if (r.idle()) ACTIVE.remove(p.getUUID());
    }

    /** Battle Thirst: every blow received sharpens the next ones. */
    public static void onHurt(ServerPlayer p) {
        Runtime r = ACTIVE.get(p.getUUID());
        if (r != null && p.level().getGameTime() < r.thirstUntil) r.thirst = Math.min(THIRST_MAX, r.thirst + THIRST_STACK);
    }
    public static void onDamageDealt(ServerPlayer p, float amount) {
        Runtime r = ACTIVE.get(p.getUUID());
        if (r != null && p.level().getGameTime() < r.thirstUntil && amount > 0) p.heal(amount * THIRST_LIFESTEAL);
    }

    public static void cancel(ServerPlayer player) {
        var r = ACTIVE.remove(player.getUUID()); FALL_GRACE.remove(player.getUUID()); if (r == null) return;
        com.bleachmod.common.AreaWarnings.end(r.warning); lose(r); NozarashiArtService.endAll(player); if (r.eyepatch) SyncHelper.appearance(player);
    }
    @SubscribeEvent public static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var r = ACTIVE.get(p.getUUID()); Long grace = FALL_GRACE.remove(p.getUUID());
        if ((r != null && r.leapTicks >= 0) || (grace != null && p.level().getGameTime() <= grace)) event.setDamageMultiplier(0);
    }
    @SubscribeEvent public static void form(BleachEvents.FormChangeEvent event) { cancel(event.getPlayer()); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer p) { cancel(p); BAREFACED.remove(p.getUUID()); } }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { if (event.getEntity() instanceof ServerPlayer p) cancel(p); }
    @SubscribeEvent public static void death(LivingDeathEvent event) { if (event.getEntity() instanceof ServerPlayer p) cancel(p); }
    @SubscribeEvent public static void stopping(ServerStoppingEvent event) { ACTIVE.clear(); FALL_GRACE.clear(); BAREFACED.clear(); }
}
