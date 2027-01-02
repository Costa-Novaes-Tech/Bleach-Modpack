package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.technique.TechniqueService;
import com.bleachmod.common.network.s2c.DamageIndicatorS2C;
import com.bleachmod.init.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Reference.MOD_ID)
public final class CombatEvents {
    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer armored
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            boolean iced = com.bleachmod.common.technique.IceArmorService.active(armored);
            float reduction = iced
                    ? com.bleachmod.common.technique.IceArmorService.REDUCTION
                    : com.bleachmod.common.technique.ReleasePassives.resistance(armored);
            float ward = com.bleachmod.common.technique.SenbonzakuraTechniqueService.protection(armored, event.getSource());
            if (ward > 0) com.bleachmod.common.technique.SenbonzakuraTechniqueService.blocked(armored, event.getSource().getSourcePosition());
            reduction = Math.max(reduction, ward);
            event.setAmount(event.getAmount() * (1 - reduction));
            if (iced && ward <= com.bleachmod.common.technique.IceArmorService.REDUCTION && event.getAmount() > 0)
                com.bleachmod.common.technique.IceArmorService.touched(armored, event.getSource().getSourcePosition());
            com.bleachmod.common.technique.NozarashiTechniqueService.onHurt(armored);
        }
        if((isPlayerMeleeAttack(event.getSource()) || isTechniqueMagic(event.getSource())) && event.getSource().getEntity() instanceof ServerPlayer player) {
            PlayerCapability.get(player).ifPresent(data->{
                if(!data.getStatus().hasCreatedCharacter())return;
                String form=releasedForm(player, data);
                float bonus = com.bleachmod.common.technique.SenbonzakuraTechniqueService.offensiveBonus(player)
                        + com.bleachmod.common.technique.BenihimeTechniqueService.damageBonus(player,event.getEntity());
                if (isZanjutsuWeapon(player)) {
                    if (TechniqueService.isRyujinJakkaEquipped(player)) bonus += TechniqueService.ignitionDamageBonus(data);
                    bonus += com.bleachmod.common.technique.NozarashiTechniqueService.damageBonus(player, data);
                    event.setAmount(grown(data, event.getEntity(), event.getAmount(), swordPoints(data), form, bonus));
                } else if (bareHanded(player)) { // Hakuda posture or an ordinary empty hand
                    event.setAmount(grown(data, event.getEntity(), event.getAmount(), data.getAttributes().points(AttributeData.HAKUDA), form, bonus));
                }
            });
        }

        // Resistance is for direct physical blows. Environmental, magic and projectile damage retain their rules.
        if(event.getEntity() instanceof ServerPlayer target
            && event.getSource().getEntity() instanceof LivingEntity attacker
            && attacker != target && event.getSource().getDirectEntity() == attacker) {
            PlayerCapability.get(target).ifPresent(data->{
                if(data.getStatus().hasCreatedCharacter())
                    event.setAmount(CombatBalance.incomingPhysicalDamage(event.getAmount(),
                        data.getAttributes().points(AttributeData.RESISTANCE)));
            });
        }
    }

    /** Steel and hands stop at the still blade (R-3): before the wound, so that nothing of the blow is left, not even what it carries. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW)
    public static void parried(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof ServerPlayer player && com.bleachmod.common.technique.SenbonzakuraTechniqueService.parries(player, event.getSource())) {
            event.setCanceled(true); com.bleachmod.common.technique.SenbonzakuraTechniqueService.parried(player, event.getSource());
        }
    }

    /** A blow the still blade held does not move its owner (R-1). */
    @SubscribeEvent
    public static void knocked(net.minecraftforge.event.entity.living.LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && com.bleachmod.common.technique.SenbonzakuraTechniqueService.standsFirm(player)) event.setCanceled(true);
    }

    /** Sword blows and techniques grow with Zanjutsu; Kido spells with Kido, or half of Zanjutsu when that is more. */
    private static int swordPoints(com.bleachmod.common.data.PlayerData data) {
        int zanjutsu = data.getAttributes().points(AttributeData.ZANJUTSU);
        return com.bleachmod.common.technique.MasteryPracticeService.isSpellDamage()
                ? CombatBalance.spellPoints(data.getAttributes().points(AttributeData.KIDOU), zanjutsu) : zanjutsu;
    }

    /** The released form the hit counts with, or sealed. */
    private static String releasedForm(ServerPlayer player, com.bleachmod.common.data.PlayerData data) {
        return com.bleachmod.common.technique.TechniqueProgression.equipped(player, data)
                && com.bleachmod.common.evolution.TransformationsHelper.isUnlocked(data, "zanpakuto", data.getCharacter().getActiveForm())
                ? data.getCharacter().getActiveForm() : Reference.FORM_SEALED;
    }

    private static float formMultiplier(com.bleachmod.common.data.PlayerData data, String form) {
        var character = data.getCharacter();
        return CombatBalance.formMultiplier(form, character.getMastery(Reference.GROUP_ZANPAKUTO, form), character.getPersonalEra());
    }

    /**
     * What attribute and form multiplied a hit by. Whatever is paid back from damage dealt is divided by it, so that it stays what it was
     * when damage did not grow. Against players damage follows the duel formula and nothing is divided.
     */
    private static float growthOf(ServerPlayer player, com.bleachmod.common.data.PlayerData data, LivingEntity target) {
        if (target instanceof net.minecraft.world.entity.player.Player) return 1;
        int points = isZanjutsuWeapon(player) ? swordPoints(data) : data.getAttributes().points(AttributeData.HAKUDA);
        return CombatBalance.growth(points) * Math.max(1, formMultiplier(data, releasedForm(player, data)));
    }

    /** One plain swing pays once, however many it reaches, and never more often than this. */
    private static final int REFUND_INTERVAL = 5;
    private static final java.util.Map<java.util.UUID, Long> REFUNDED = new java.util.HashMap<>();

    private static void refund(ServerPlayer player, com.bleachmod.common.data.PlayerData data, LivingEntity target) {
        var character = data.getCharacter();
        String form = character.getActiveForm();
        if (com.bleachmod.common.technique.MasteryPracticeService.isTechniqueDamage() || !com.bleachmod.common.CombatFoes.fights(target)
                || !Reference.GROUP_ZANPAKUTO.equals(character.getActiveFormGroup())
                || !(Reference.FORM_SHIKAI.equals(form) || Reference.FORM_BANKAI.equals(form))) return;
        long now = player.level().getGameTime();
        Long last = REFUNDED.get(player.getUUID());
        if (last != null && now >= last && now - last < REFUND_INTERVAL) return;
        REFUNDED.put(player.getUUID(), now);
        data.getResources().addReiatsu(CombatBalance.REIATSU_PER_HIT);
        com.bleachmod.common.network.SyncHelper.resources(player);
    }

    @SubscribeEvent
    public static void stopped(net.minecraftforge.event.server.ServerStoppedEvent event) { REFUNDED.clear(); }

    private static float grown(com.bleachmod.common.data.PlayerData data, LivingEntity target, float amount, int points, String form, float bonus) {
        if (target instanceof net.minecraft.world.entity.player.Player) return CombatBalance.duelDamage(amount, points, form, bonus);
        return CombatBalance.outgoingDamage(amount, points, formMultiplier(data, form), bonus);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void damageApplied(LivingDamageEvent event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof ServerPlayer hurt)
            com.bleachmod.common.technique.JinzenService.onDamage(hurt, hurt.level().getGameTime());
        if (event.getAmount() > 0 && event.getEntity() instanceof ServerPlayer armored
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && event.getSource().getEntity() instanceof LivingEntity attacker)
            com.bleachmod.common.technique.MasteryPracticeService.defense(armored, attacker, event.getSource());
        if (!isPlayerMeleeAttack(event.getSource()) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (!isSupportedMeleeWeapon(player)) return;
        PlayerCapability.get(player).ifPresent(data -> {
            if (data.getStatus().hasCreatedCharacter() && event.getAmount() > 0) {
                refund(player, data, event.getEntity());
                if (SheathedWeapon.is(player.getMainHandItem())) { // a punch: no sword effects
                    NetworkHandler.sendToPlayer(new DamageIndicatorS2C(event.getAmount()), player);
                    return;
                }
                com.bleachmod.common.technique.BenihimeTechniqueService.damageApplied(player,event.getEntity());
                com.bleachmod.common.technique.MasteryPracticeService.damage(player, event.getEntity());
                TechniqueService.applyIgnitionHit(player, data, event.getEntity());
                com.bleachmod.common.technique.ReleasePassives.flameHit(player, data, event.getEntity());
                com.bleachmod.common.technique.NozarashiTechniqueService.onDamageDealt(player, event.getAmount() / growthOf(player, data, event.getEntity()));
                com.bleachmod.common.technique.NozarashiTechniqueService.meleeHammer(player, data, event.getEntity());
                NetworkHandler.sendToPlayer(new DamageIndicatorS2C(event.getAmount()), player);
            }
        });
    }

    private static boolean isPlayerMeleeAttack(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == source.getEntity();
    }

    /** The steam cut goes through armor as indirect magic, but it is still a technique of the sword and grows like one. */
    private static boolean isTechniqueMagic(DamageSource source) {
        return com.bleachmod.common.technique.MasteryPracticeService.isTechniqueDamage()
                && source.is(DamageTypes.INDIRECT_MAGIC) && source.getDirectEntity() == source.getEntity();
    }

    private static boolean bareHanded(ServerPlayer player) {
        return player.getMainHandItem().isEmpty() || SheathedWeapon.is(player.getMainHandItem());
    }

    private static boolean isZanjutsuWeapon(ServerPlayer player) {
        if (SheathedWeapon.is(player.getMainHandItem())) return false;
        return player.getMainHandItem().is(ModItems.ASAUCHI.get())
                || player.getMainHandItem().is(ModItems.RYUJIN_JAKKA.get())
                || player.getMainHandItem().is(ModItems.HYORINMARU.get())
                || player.getMainHandItem().is(ModItems.SENBONZAKURA.get()) || player.getMainHandItem().is(ModItems.BENIHIME.get())
                || player.getMainHandItem().is(ModItems.NOZARASHI.get());
    }

    private static boolean isSupportedMeleeWeapon(ServerPlayer player) {
        return bareHanded(player) || isZanjutsuWeapon(player);
    }
}
