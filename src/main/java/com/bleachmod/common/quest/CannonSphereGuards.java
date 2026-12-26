package com.bleachmod.common.quest;

import com.bleachmod.Reference;
import com.bleachmod.entity.QuestNpcEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Keeps the cannon orb with its player: never on the ground, in a container or in another entity. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class CannonSphereGuards {
    private CannonSphereGuards() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void toss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!CannonSphere.isSphere(stack)) return;
        event.setCanceled(true); // The entity never exists; the stack goes back to a living player.
        if (event.getPlayer() instanceof ServerPlayer player && player.isAlive() && !CannonSphere.carries(player.getInventory())) {
            ItemStack back = stack.copy();
            if (!player.getInventory().add(back)) player.containerMenu.setCarried(back);
            if (player.connection != null) player.containerMenu.sendAllDataToRemote();
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        event.getDrops().removeIf(item -> CannonSphere.isSphere(item.getItem()));
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ItemEntity item && CannonSphere.isSphere(item.getItem()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (takesItems(event, event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (takesItems(event, event.getTarget())) event.setCanceled(true);
    }

    private static boolean takesItems(PlayerInteractEvent event, net.minecraft.world.entity.Entity target) {
        return CannonSphere.isSphere(event.getItemStack()) && !(target instanceof QuestNpcEntity)
                && (target instanceof ItemFrame || target instanceof ArmorStand || target instanceof Allay);
    }

    // ---- container clicks (see SphereContainerMixin) ----

    /** What the menu held before a click, only when the clicking player has the orb. */
    public record Snapshot(List<ItemStack> slots, ItemStack carried) {}

    public static Snapshot beforeClick(AbstractContainerMenu menu, Player player) {
        if (player.level().isClientSide || !(player instanceof ServerPlayer server)) return null;
        if (!CannonSphere.carries(server.getInventory()) && !CannonSphere.isSphere(menu.getCarried())) return null;
        List<ItemStack> slots = new ArrayList<>(menu.slots.size());
        for (var slot : menu.slots) slots.add(slot.getItem().copy());
        return new Snapshot(slots, menu.getCarried().copy());
    }

    /** Undoes the whole click when it put the orb in a slot that is not the player's inventory. */
    public static void afterClick(AbstractContainerMenu menu, Player player, Snapshot before) {
        if (before == null) return;
        boolean escaped = false;
        for (int i = 0; i < menu.slots.size() && i < before.slots().size(); i++) {
            var slot = menu.slots.get(i);
            escaped |= slot.container != player.getInventory() && CannonSphere.isSphere(slot.getItem())
                    && !CannonSphere.isSphere(before.slots().get(i));
        }
        if (!escaped) return;
        for (int i = 0; i < menu.slots.size() && i < before.slots().size(); i++) {
            var slot = menu.slots.get(i);
            if (!ItemStack.matches(slot.getItem(), before.slots().get(i))) slot.set(before.slots().get(i).copy());
        }
        menu.setCarried(before.carried().copy());
        if (((ServerPlayer) player).connection != null) menu.sendAllDataToRemote();
    }
}
