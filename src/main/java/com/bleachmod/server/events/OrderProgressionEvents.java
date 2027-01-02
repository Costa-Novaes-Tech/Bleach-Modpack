package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.events.BleachEvents;
import com.bleachmod.common.order.OrderEligibility;
import com.bleachmod.common.order.OrderHooks;
import com.bleachmod.common.order.OrderProgression;
import com.bleachmod.entity.QuestNpcEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Connects the device progression to quest completion, login, Urahara and the trade action. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class OrderProgressionEvents {
    static {
        OrderHooks.TRADE = OrderProgression::tradeLure;
    }

    private OrderProgressionEvents() {}

    /** Lowest priority: the event is cancelable and fires just before the quest is written as completed. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void questCompleted(BleachEvents.QuestCompletedEvent event) {
        if (!OrderEligibility.M4_KEY.equals(event.getQuestKey())) return;
        ServerPlayer player = event.getPlayer();
        PlayerCapability.get(player).ifPresent(data -> OrderProgression.grantDevice(player, data));
    }

    /** Saves that finished M4 before the device existed receive it here; after the capability is normalized. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerCapability.get(player).ifPresent(data -> OrderProgression.unlockIfEarned(player, data));
        }
    }

    @SubscribeEvent
    public static void talk(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player
                && event.getTarget() instanceof QuestNpcEntity npc) {
            OrderProgression.replaceIfLost(player, npc);
        }
    }
}
