package com.bleachmod.common.posture;

import com.bleachmod.Reference;
import com.bleachmod.common.ZanpakutoCarry;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.init.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server rules of the combat posture; raising fists never moves an item. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class PostureService {
    private PostureService() { }

    /** Pure. On the client the raised fists come from the synced posture. */
    public static CombatPosture of(Player player, PlayerData data) {
        if (!player.isAlive() || player.isSpectator() || !data.getStatus().hasCreatedCharacter()) return CombatPosture.NONE;
        String race = data.getCharacter().getRace();
        ItemStack main = player.getMainHandItem();
        if (Reference.RACE_QUINCY.equalsIgnoreCase(race) && main.is(ModItems.QUINCY_BOW.get())) return CombatPosture.QUINCY;
        boolean fists = player.level().isClientSide
                ? data.getStatus().getShownPosture() == CombatPosture.HAKUDA
                : data.getStatus().isFistsRaised();
        if (fists && (main.isEmpty() || SheathedWeapon.is(main))) return CombatPosture.HAKUDA;
        if (Reference.RACE_SHINIGAMI.equalsIgnoreCase(race) && ZanpakutoCarry.state(player, data) == 2)
            return CombatPosture.ZANJUTSU;
        return CombatPosture.NONE;
    }

    /** False when refused. Only Shinigami have fists for now. */
    public static boolean raiseFists(ServerPlayer player) {
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null || !player.isAlive() || player.isSpectator() || !data.getStatus().hasCreatedCharacter()
                || !Reference.RACE_SHINIGAMI.equalsIgnoreCase(data.getCharacter().getRace())) return false;
        Inventory inventory = player.getInventory();
        var sword = ZanpakutoCarry.item(data.getCharacter().getZanpakutoIdentity());
        int slot = -1;
        if (inventory.getSelected().is(sword)) slot = inventory.selected;
        for (int i = 0; slot < 0 && i < Inventory.getSelectionSize(); i++) if (inventory.getItem(i).is(sword)) slot = i;
        boolean sheathe = slot >= 0;
        if (slot < 0 && inventory.getSelected().isEmpty()) slot = inventory.selected;
        for (int i = 0; slot < 0 && i < Inventory.getSelectionSize(); i++) if (inventory.getItem(i).isEmpty()) slot = i;
        if (slot < 0) {
            player.displayClientMessage(Component.translatable("message.bleachmod.posture.no_free_slot"), true);
            return false;
        }
        SheathedWeapon.clearAll(player);
        if (slot != inventory.selected) {
            inventory.selected = slot;
            player.connection.send(new ClientboundSetCarriedItemPacket(slot));
        }
        if (sheathe) SheathedWeapon.mark(inventory.getSelected());
        data.getStatus().setFistsRaised(true);
        return true;
    }

    public static void lowerFists(ServerPlayer player) {
        PlayerCapability.get(player).ifPresent(data -> data.getStatus().setFistsRaised(false));
        SheathedWeapon.clearAll(player);
    }

    /** Returns true when the posture changed since the last tick and the appearance must be resent. */
    public static boolean tick(ServerPlayer player, PlayerData data) {
        if (data.getStatus().isFistsRaised()) {
            ItemStack main = player.getMainHandItem();
            if (!main.isEmpty() && !SheathedWeapon.is(main)) lowerFists(player);
        } else {
            SheathedWeapon.clear(player.getMainHandItem());
            SheathedWeapon.clear(player.getOffhandItem());
        }
        boolean meditation = data.getStatus().updateSyncedMeditating(com.bleachmod.common.technique.JinzenService.active(player));
        return data.getStatus().updateSyncedPosture(of(player, data)) || meditation;
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) lowerFists(player);
    }

    /** Fired before the player file is written. */
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) lowerFists(player);
    }

    /** Before the drops are collected. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) lowerFists(player);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) lowerFists(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) lowerFists(player);
    }

    /** Fists with an empty hand stay up; a sheathed sword in hand draws again on the next tick. */
    @SubscribeEvent
    public static void openContainer(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) SheathedWeapon.clearAll(player);
    }

    @SubscribeEvent
    public static void toss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!SheathedWeapon.is(stack)) return;
        ItemStack clean = stack.copy();
        SheathedWeapon.clear(clean);
        event.getEntity().setItem(clean);
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (holder(event, event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (holder(event, event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    // Server only: cancelling on the client would swallow the packet and the fists would stay up.
    private static boolean holder(PlayerInteractEvent event, Entity target) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(target instanceof ItemFrame || target instanceof ArmorStand)
                || !SheathedWeapon.is(event.getItemStack())) return false;
        lowerFists(player);
        return true;
    }
}
