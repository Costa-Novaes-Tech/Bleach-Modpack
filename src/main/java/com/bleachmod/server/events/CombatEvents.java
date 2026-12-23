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
            float reduction = com.bleachmod.common.technique.IceArmorService.active(armored)
                    ? com.bleachmod.common.technique.IceArmorService.REDUCTION
                    : com.bleachmod.common.technique.ReleasePassives.resistance(armored);
            float ward = com.bleachmod.common.technique.SenbonzakuraTechniqueService.protection(armored, event.getSource());
            if (ward > 0) com.bleachmod.common.technique.FlowService.block(armored, event.getSource().getSourcePosition());
            reduction = Math.max(reduction, ward);
            event.setAmount(event.getAmount() * (1 - reduction));
            com.bleachmod.common.technique.NozarashiTechniqueService.onHurt(armored);
        }
        if(isPlayerMeleeAttack(event.getSource()) && event.getSource().getEntity() instanceof ServerPlayer player) {
            PlayerCapability.get(player).ifPresent(data->{
                if(!data.getStatus().hasCreatedCharacter())return;
                float formBonus=com.bleachmod.common.technique.TechniqueProgression.equipped(player, data)
                        && com.bleachmod.common.evolution.TransformationsHelper.isUnlocked(data, "zanpakuto", data.getCharacter().getActiveForm())
                        ? CombatBalance.formDamageBonus(data.getCharacter().getActiveForm()) : 0;
                formBonus += com.bleachmod.common.technique.SenbonzakuraTechniqueService.offensiveBonus(player);
                formBonus += com.bleachmod.common.technique.BenihimeTechniqueService.damageBonus(player,event.getEntity());
                if (isZanjutsuWeapon(player)) {
                    float ignitionBonus = TechniqueService.isRyujinJakkaEquipped(player)
                            ? TechniqueService.ignitionDamageBonus(data) : 0.0F;
                    ignitionBonus += com.bleachmod.common.technique.NozarashiTechniqueService.damageBonus(player, data);
                    event.setAmount(CombatBalance.outgoingDamage(event.getAmount(),
                        data.getAttributes().level(AttributeData.ZANJUTSU),
                        formBonus + ignitionBonus));
                } else if (bareHanded(player)) { // Hakuda posture or an ordinary empty hand
                    event.setAmount(CombatBalance.outgoingDamage(event.getAmount(),
                        data.getAttributes().level(AttributeData.HAKUDA), formBonus));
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
                        data.getAttributes().level(AttributeData.RESISTANCE)));
            });
        }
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
                if (SheathedWeapon.is(player.getMainHandItem())) { // a punch: no sword effects
                    NetworkHandler.sendToPlayer(new DamageIndicatorS2C(event.getAmount()), player);
                    return;
                }
                com.bleachmod.common.technique.BenihimeTechniqueService.damageApplied(player,event.getEntity());
                com.bleachmod.common.technique.MasteryPracticeService.damage(player, event.getEntity());
                TechniqueService.applyIgnitionHit(player, data, event.getEntity());
                com.bleachmod.common.technique.ReleasePassives.flameHit(player, data, event.getEntity());
                com.bleachmod.common.technique.NozarashiTechniqueService.onDamageDealt(player, event.getAmount());
                com.bleachmod.common.technique.NozarashiTechniqueService.meleeHammer(player, data, event.getEntity());
                NetworkHandler.sendToPlayer(new DamageIndicatorS2C(event.getAmount()), player);
            }
        });
    }

    private static boolean isPlayerMeleeAttack(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == source.getEntity();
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
