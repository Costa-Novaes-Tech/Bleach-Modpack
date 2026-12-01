package com.bleachmod.client.events;

import com.bleachmod.Reference;
import com.bleachmod.client.gui.ConfirmRaceScreen;
import com.bleachmod.client.gui.JournalScreen;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ExecuteActionC2S;

import com.bleachmod.common.network.c2s.ExecuteTechniqueSlotC2S;
import com.bleachmod.common.network.c2s.SelectFormC2S;
import com.bleachmod.common.network.c2s.UpdateStatC2S;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static boolean lastCharging;
    private static boolean instantHeld;
    private static boolean dodgeHeld;
    private static boolean guardHeld;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean dodgePressed = ModKeybinds.DODGE.isDown() && !dodgeHeld;
        dodgeHeld = ModKeybinds.DODGE.isDown();
        if (mc.player == null) {
            guardHeld = false;
            com.bleachmod.client.model.ZanpakutoMotion.clear();
            com.bleachmod.client.model.ShunpoVisuals.clear();
            com.bleachmod.client.berserk.BerserkSkins.clear();
            com.bleachmod.client.appearance.SkinCompositor.clear();
            lastCharging = false;
            instantHeld = false;
            dodgeHeld = false;
            return;
        }

        PlayerCapability.get(mc.player).ifPresent(data -> {
            if (data.getGuard().shownActive()) mc.player.setSprinting(false);
            if (data.isDataLoaded() && data.getStatus().hasCreatedCharacter()
                    && !mc.player.isCreative() && !mc.player.getAbilities().flying && !mc.player.isPassenger()
                    && data.getResources().isStaminaExhausted()) {
                mc.player.setSprinting(false);
            }
            if (data.isDataLoaded() && !data.getStatus().hasCreatedCharacter() && mc.screen == null) {
                mc.setScreen(new ConfirmRaceScreen());
            }
        });

        boolean guard = mc.screen == null && mc.isWindowActive() && mc.player.isAlive() && ModKeybinds.GUARD.isDown();
        if (guard != guardHeld || (guard && mc.player.tickCount % 5 == 0)) {
            NetworkHandler.sendToServer(new com.bleachmod.common.network.c2s.GuardC2S(guard));
            guardHeld = guard;
        }
        if (mc.screen != null || !mc.isWindowActive()) {
            if (lastCharging) {
                NetworkHandler.sendToServer(new UpdateStatC2S(UpdateStatC2S.StatAction.ACTION_CHARGE, false));
                lastCharging = false;
            }
            return;
        }

        while (ModKeybinds.STATUS.consumeClick()) mc.setScreen(new com.bleachmod.client.gui.StatusScreen());
        while (ModKeybinds.WHEEL.consumeClick()) mc.setScreen(new com.bleachmod.client.gui.FormWheelScreen());
        while (ModKeybinds.GRAPHICS_MENU.consumeClick()) mc.setScreen(new com.bleachmod.client.gui.BleachGraphicsScreen());
        while (ModKeybinds.JOURNAL.consumeClick()) {
            mc.setScreen(new JournalScreen());
        }
        if (mc.screen != null) {
            if (lastCharging) NetworkHandler.sendToServer(new UpdateStatC2S(UpdateStatC2S.StatAction.ACTION_CHARGE, false));
            lastCharging = false;
            instantHeld = false;
            return;
        }
        if (dodgePressed && mc.player.isAlive()) {
            int forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            int left = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            if (com.bleachmod.client.cinematic.CombatFeelClient.isPlayerBrieflyBusy(mc.player)) {
                com.bleachmod.client.cinematic.CombatFeelClient.bufferAction(com.bleachmod.common.CombatInputBuffer.Action.DODGE, forward, left);
            } else {
                NetworkHandler.sendToServer(new com.bleachmod.common.network.c2s.DodgeC2S(forward, left));
            }
        }
        while (ModKeybinds.CYCLE_FORM.consumeClick()) {
            cycleForm(mc);
        }
        while (ModKeybinds.DESCEND.consumeClick()) {
            NetworkHandler.sendToServer(new ExecuteActionC2S(ExecuteActionC2S.ActionType.FORCE_DESCEND));
        }

        while (ModKeybinds.TECHNIQUE_SLOT_1.consumeClick()) {
            if (com.bleachmod.client.cinematic.CombatFeelClient.isPlayerBrieflyBusy(mc.player)) {
                com.bleachmod.client.cinematic.CombatFeelClient.bufferAction(com.bleachmod.common.CombatInputBuffer.Action.TECHNIQUE_1, 0, 0);
            } else {
                NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(1));
            }
        }
        while (ModKeybinds.TECHNIQUE_SLOT_2.consumeClick()) {
            if (com.bleachmod.client.cinematic.CombatFeelClient.isPlayerBrieflyBusy(mc.player)) {
                com.bleachmod.client.cinematic.CombatFeelClient.bufferAction(com.bleachmod.common.CombatInputBuffer.Action.TECHNIQUE_2, 0, 0);
            } else {
                NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(2));
            }
        }
        while (ModKeybinds.TECHNIQUE_SLOT_3.consumeClick()) {
            int forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            int left = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            if (com.bleachmod.client.cinematic.CombatFeelClient.isPlayerBrieflyBusy(mc.player)) {
                com.bleachmod.client.cinematic.CombatFeelClient.bufferAction(com.bleachmod.common.CombatInputBuffer.Action.TECHNIQUE_3, forward, left);
            } else {
                NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(3, forward, left));
            }
        }
        while (ModKeybinds.TECHNIQUE_SLOT_4.consumeClick()) {
            if (com.bleachmod.client.cinematic.CombatFeelClient.isPlayerBrieflyBusy(mc.player)) {
                com.bleachmod.client.cinematic.CombatFeelClient.bufferAction(com.bleachmod.common.CombatInputBuffer.Action.TECHNIQUE_4, 0, 0);
            } else {
                NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(4));
            }
        }

        boolean charging = ModKeybinds.CHARGE.isDown();
        if (charging && mc.player.isShiftKeyDown()) {
            if (lastCharging) NetworkHandler.sendToServer(new UpdateStatC2S(UpdateStatC2S.StatAction.ACTION_CHARGE, false));
            if (!instantHeld) {
                NetworkHandler.sendToServer(new ExecuteActionC2S(ExecuteActionC2S.ActionType.INSTANT_TRANSFORM));
            }
            instantHeld = true;
            lastCharging = false;
            return;
        }
        instantHeld = false;
        if (charging != lastCharging) {
            NetworkHandler.sendToServer(new UpdateStatC2S(UpdateStatC2S.StatAction.ACTION_CHARGE, charging));
            lastCharging = charging;
        }
    }

    @SubscribeEvent
    public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        lastCharging = false;
        instantHeld = false;
        dodgeHeld = false;
        com.bleachmod.client.model.ShunpoVisuals.clear();
        com.bleachmod.client.gui.StoryToastManager.clear();
        com.bleachmod.common.quest.QuestRegistry.clearClient();
        com.bleachmod.common.evolution.FormRegistry.clearClient();
    }

    private static void cycleForm(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        PlayerCapability.get(mc.player).ifPresent(data -> {
            if(com.bleachmod.common.quincy.QuincyTechniqueService.isQuincy(data)){
                NetworkHandler.sendToServer(new ExecuteActionC2S(ExecuteActionC2S.ActionType.QUINCY_VOLLSTANDIG));return;
            }
            String group = data.getCharacter().getSelectedFormGroup().isEmpty()
                    ? Reference.GROUP_ZANPAKUTO : data.getCharacter().getSelectedFormGroup();
            List<String> names = TransformationsHelper.getSelectableFormNames(data, group);
            if (names.isEmpty()) {
                return;
            }
            String current = data.getCharacter().getSelectedForm();
            int index = names.indexOf(current);
            String next = names.get((index + 1) % names.size());
            NetworkHandler.sendToServer(new SelectFormC2S(group, next));
        });
    }
}
