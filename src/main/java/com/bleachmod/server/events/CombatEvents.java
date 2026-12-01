package com.bleachmod.server.events;
import com.bleachmod.Reference;
import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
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
            reduction = Math.max(reduction, com.bleachmod.common.technique.SenbonzakuraTechniqueService.protection(armored, event.getSource()));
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
                } else if (player.getMainHandItem().isEmpty()) {
                    event.setAmount(CombatBalance.outgoingDamage(event.getAmount(),
                        data.getAttributes().level(AttributeData.HAKUDA), formBonus));
                }
                // Perfect Parry Counter-Attack window: +35% damage on the immediate follow-up strike!
                if (data.getGuard().consumeParryCounter(player.level().getGameTime())) {
                    event.setAmount(event.getAmount() * com.bleachmod.common.GuardPolicy.PARRY_COUNTER_MULTIPLIER);
                    player.serverLevel().playSound(null, event.getEntity().blockPosition(),
                            net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT, player.getSoundSource(), 0.85F, 1.35F);
                    NetworkHandler.sendToPlayer(new com.bleachmod.common.network.s2c.CombatFeedbackS2C(
                            com.bleachmod.common.network.s2c.CombatFeedbackS2C.COUNTER_STRIKE, 3, 1.35F, -3.2F), player);
                    NetworkHandler.sendToTrackingAndSelf(new com.bleachmod.common.network.s2c.VfxBurstS2C(
                            com.bleachmod.common.visual.ReiatsuVfxPalette.Style.MELEE_IMPACT,
                            paletteForWeapon(player),
                            event.getEntity().getBoundingBox().getCenter(), 1.65F, 1.25F), player);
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
        if (event.getAmount() > 0 && event.getEntity() instanceof ServerPlayer armored
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && event.getSource().getEntity() instanceof LivingEntity attacker)
            com.bleachmod.common.technique.MasteryPracticeService.defense(armored, attacker, event.getSource());
        if (!isPlayerMeleeAttack(event.getSource()) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (!isSupportedMeleeWeapon(player)) return;
        PlayerCapability.get(player).ifPresent(data -> {
            if (data.getStatus().hasCreatedCharacter() && event.getAmount() > 0) {
                com.bleachmod.common.technique.BenihimeTechniqueService.damageApplied(player,event.getEntity());
                com.bleachmod.common.technique.MasteryPracticeService.damage(player, event.getEntity());
                TechniqueService.applyIgnitionHit(player, data, event.getEntity());
                com.bleachmod.common.technique.ReleasePassives.flameHit(player, data, event.getEntity());
                com.bleachmod.common.technique.NozarashiTechniqueService.onDamageDealt(player, event.getAmount());
                com.bleachmod.common.technique.NozarashiTechniqueService.meleeHammer(player, data, event.getEntity());
                NetworkHandler.sendToPlayer(new DamageIndicatorS2C(event.getAmount()), player);
                // Heavy strike / finisher micro hitstop & shader-aware slash flash
                if (event.getAmount() >= 8.0F || event.getEntity().getHealth() <= event.getAmount()) {
                    boolean lethal = event.getEntity().getHealth() <= event.getAmount();
                    NetworkHandler.sendToPlayer(new com.bleachmod.common.network.s2c.CombatFeedbackS2C(
                            com.bleachmod.common.network.s2c.CombatFeedbackS2C.HIT_HEAVY,
                            lethal ? 3 : 2, lethal ? 1.15F : 0.72F, lethal ? -2.6F : -1.5F), player);
                    NetworkHandler.sendToTrackingAndSelf(new com.bleachmod.common.network.s2c.VfxBurstS2C(
                            com.bleachmod.common.visual.ReiatsuVfxPalette.Style.MELEE_IMPACT,
                            paletteForWeapon(player),
                            event.getEntity().getBoundingBox().getCenter(), lethal ? 1.55F : 1.10F, 1.0F), player);
                }
            }
        });
    }

    private static com.bleachmod.common.visual.ReiatsuVfxPalette.Palette paletteForWeapon(ServerPlayer player) {
        var stack = player.getMainHandItem();
        if (stack.is(ModItems.RYUJIN_JAKKA.get())) return com.bleachmod.common.visual.ReiatsuVfxPalette.Palette.RYUJIN_SOLAR;
        if (stack.is(ModItems.HYORINMARU.get())) return com.bleachmod.common.visual.ReiatsuVfxPalette.Palette.HYORINMARU_FROST;
        if (stack.is(ModItems.SENBONZAKURA.get())) return com.bleachmod.common.visual.ReiatsuVfxPalette.Palette.SENBONZAKURA_PETAL;
        if (stack.is(ModItems.BENIHIME.get())) return com.bleachmod.common.visual.ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON;
        if (stack.is(ModItems.NOZARASHI.get())) return com.bleachmod.common.visual.ReiatsuVfxPalette.Palette.QUINCY_GOLD;
        return com.bleachmod.common.visual.ReiatsuVfxPalette.Palette.QUINCY_REISHI;
    }

    private static boolean isPlayerMeleeAttack(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == source.getEntity();
    }

    private static boolean isZanjutsuWeapon(ServerPlayer player) {
        return player.getMainHandItem().is(ModItems.ASAUCHI.get())
                || player.getMainHandItem().is(ModItems.RYUJIN_JAKKA.get())
                || player.getMainHandItem().is(ModItems.HYORINMARU.get())
                || player.getMainHandItem().is(ModItems.SENBONZAKURA.get()) || player.getMainHandItem().is(ModItems.BENIHIME.get())
                || player.getMainHandItem().is(ModItems.NOZARASHI.get());
    }

    private static boolean isSupportedMeleeWeapon(ServerPlayer player) {
        return player.getMainHandItem().isEmpty() || isZanjutsuWeapon(player);
    }
}
