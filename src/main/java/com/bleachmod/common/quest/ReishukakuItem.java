package com.bleachmod.common.quest;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/**
 * Kukaku's practice orb. Holding use is the whole gesture: the server reads it in {@link CannonSphere}, no packet
 * raises the force. It never leaves the player's inventory (see {@link CannonSphereGuards}).
 */
public class ReishukakuItem extends Item implements GeoItem {
    /** Stack tag written on the first use; the hint in the hand disappears with it. */
    public static final String USED = "Used";

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ReishukakuItem() {
        super(new Item.Properties().stacksTo(1).fireResistant());
    }

    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer && !stack.getOrCreateTag().getBoolean(USED)) stack.getOrCreateTag().putBoolean(USED, true);
        return InteractionResultHolder.consume(stack);
    }

    @Override public boolean canFitInsideContainerItems() { return false; }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        // The client already predicted the drop: send the inventory back.
        if (player instanceof ServerPlayer server && server.connection != null) server.containerMenu.sendAllDataToRemote();
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.bleachmod.client.sphere.SphereClient.itemExtensions());
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
