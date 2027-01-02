package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.evolution.FormData;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.technique.TechniqueService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public class TickHandler {
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        PlayerCapability.get(player).ifPresent(data -> {
            boolean posture = com.bleachmod.common.posture.PostureService.tick(player, data);
            if (com.bleachmod.common.ZanpakutoCarry.update(player, data) || posture) SyncHelper.appearance(player);
            if (!data.getStatus().hasCreatedCharacter()) {
                com.bleachmod.common.technique.SenbonzakuraTechniqueService.cancel(player); com.bleachmod.common.technique.BenihimeTechniqueService.cancel(player);
                return;
            }
            if (!player.isAlive() || player.isSpectator()) {
                com.bleachmod.common.technique.SenbonzakuraTechniqueService.cancel(player); com.bleachmod.common.technique.BenihimeTechniqueService.cancel(player);
                com.bleachmod.common.quincy.QuincyVollstandigService.stop(player,data);
                com.bleachmod.common.technique.JinzenService.stop(player);
                data.resetTransientState();
                com.bleachmod.common.GuardService.publish(player, data);
                return;
            }

            data.getStatus().tickTransientState();
            com.bleachmod.common.GuardService.tick(player, data);
            com.bleachmod.common.StaminaService.tick(player, data);
            com.bleachmod.common.DodgeService.tick(player, data);
            com.bleachmod.common.technique.TechniqueInput.tick(player, data);
            com.bleachmod.common.technique.JinzenService.tick(player, data, player.level().getGameTime());

            float previousEnergy = data.getResources().getCurrentReiatsu();
            int previousCharge = data.getResources().getActionCharge();
            TechniqueService.tickIgnition(player, data);
            com.bleachmod.common.technique.FlameWaveService.tick(player, data);
            com.bleachmod.common.technique.HyorinmaruTechniqueService.tick(player, data);
            com.bleachmod.common.technique.NozarashiTechniqueService.tick(player, data);
            TechniqueService.tickFlameFanGround(player, data);
            TechniqueService.tickFlameBarrageGround(player, data);
            TechniqueService.tickFlameDash(player, data);
            com.bleachmod.common.technique.SenbonzakuraTechniqueService.tick(player, data); com.bleachmod.common.technique.BenihimeTechniqueService.tick(player,data);
            com.bleachmod.common.quincy.QuincyTechniqueService.tickServer(player, data);
            com.bleachmod.common.quincy.QuincyVollstandigService.tick(player,data);
            FormData active = TransformationsHelper.getActiveFormData(data);
            float drain = active == null ? 0.0F : CombatBalance.formDrain((float) active.getEnergyDrain(),
                    data.getAttributes().points(AttributeData.CONTROL));
            if(com.bleachmod.common.quincy.QuincyVollstandigService.active(player)) {
                // Quincy maintenance is owned by its form service, without base regeneration.
            } else if (drain > 0.0F) {
                data.getResources().addReiatsu(-drain);
                if (!data.getResources().areCostsDisabled()
                        && data.getResources().getCurrentReiatsu() <= data.getResources().getMaxReiatsu() * Reference.REVERT_REIATSU_RATIO) {
                    FormModeHandler.revertToSealed(player, data, Component.translatable("message.bleachmod.form.drained_reiatsu"));
                }
            } else if (!com.bleachmod.common.technique.NozarashiTechniqueService.eyepatchActive(player)) { // without the eyepatch it pours out, and none comes back
                data.getResources().addReiatsu(Reference.REIATSU_REGEN_PER_TICK);
            }

            if (data.getStatus().isActionCharging()) {
                data.getResources().addActionCharge(FormModeHandler.chargeRate(data));
                if (data.getResources().getActionCharge() >= 100) {
                    FormModeHandler.attemptTransform(player, data);
                }
            }

            if (player.tickCount % 4 == 0 || (previousEnergy != data.getResources().getCurrentReiatsu()
                    && (data.getResources().getCurrentReiatsu() == data.getResources().getMaxReiatsu()
                    || data.getResources().getCurrentReiatsu() == 0))) {
                SyncHelper.resources(player); // Owner HUD receives cooldown snapshots even at full reiatsu.
            }
        });
    }

    @SubscribeEvent
    public static void onLoginResetCharge(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerCapability.get(player).ifPresent(data -> {
            data.getStatus().setCooldownsDisabled(false);
            data.getResources().setCostsDisabled(false);
            data.resetTransientState();
        });
    }
}
