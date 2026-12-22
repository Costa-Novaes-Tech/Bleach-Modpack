package com.bleachmod.common.order.item;

import com.bleachmod.client.order.device.DenreishinkiClient;
import com.bleachmod.init.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/**
 * The Soul Society order device. Holding use opens the lid while held; a quick tap, or use while sneaking, opens
 * the journal on the Orders tab. Orders never depend on carrying it.
 */
public class DenreishinkiItem extends Item implements GeoItem {
    /** Uses shorter than this many ticks count as a tap. */
    public static final int TAP_TICKS = 6;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DenreishinkiItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (level.isClientSide) openJournal();
        } else {
            player.startUsingItem(hand);
            sound(level, player, ModSounds.ORDER_DEVICE_OPEN.get());
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!(entity instanceof Player player)) return;
        sound(level, player, ModSounds.ORDER_DEVICE_CLOSE.get());
        if (level.isClientSide && getUseDuration(stack) - remaining < TAP_TICKS && player.isLocalPlayer()) openJournal();
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    /** Gives every stack its own animation instance. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level instanceof ServerLevel server) GeoItem.getOrAssignId(stack, server);
    }

    private static void sound(Level level, Player player, SoundEvent sound) {
        level.playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    private static void openJournal() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DenreishinkiClient.openOrdersJournal());
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(DenreishinkiClient.extensions());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "device", 0, state -> DenreishinkiClient.animate(state)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
