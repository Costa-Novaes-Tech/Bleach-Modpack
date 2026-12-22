package com.bleachmod.common.order.item;

import com.bleachmod.client.order.lure.LureClient;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.order.LureService;
import com.bleachmod.init.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** Hollow lure: hold use to crush it. The server owns every rule; a refused use never consumes the item. */
public class HollowLureItem extends Item implements GeoItem {
    /** 1.5 s of holding use. */
    public static final int CRUSH_TICKS = 30;
    private static final RawAnimation PULSE = RawAnimation.begin().thenLoop("animation.hollow_lure.pulse");
    private static final RawAnimation CRUSH = RawAnimation.begin().thenPlayAndHold("animation.hollow_lure.crush");
    /** Set by the client: true while the local player is crushing that stack. */
    public static volatile Predicate<ItemStack> crushing = stack -> false;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public HollowLureItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override public int getUseDuration(ItemStack stack) { return CRUSH_TICKS; }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            boolean start = Boolean.TRUE.equals(DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> LureClient.mayCrush(player)));
            if (!start) return InteractionResultHolder.fail(stack);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.fail(stack);
        Component refusal = LureService.refusal(server, true);
        if (refusal != null) {
            server.displayClientMessage(refusal, true);
            return InteractionResultHolder.fail(stack);
        }
        // Not confirmed yet: the client is showing the confirmation screen.
        if (!confirmed(server)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || !confirmed(player)) return stack;
        Component refusal = LureService.refusal(player, true); // Things may have changed during the hold.
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return stack;
        }
        if (!LureService.start(player)) return stack;
        level.playSound(null, player.blockPosition(), ModSounds.ORDER_LURE_CRUSH.get(), SoundSource.PLAYERS, 1F, 1F);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return stack;
    }

    private static boolean confirmed(ServerPlayer player) {
        return PlayerCapability.get(player).map(PlayerData::getOrders).map(orders -> orders.lureConfirmed).orElse(false);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(LureClient.itemExtensions());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "lure", 0, state -> {
            ItemStack stack = state.getData(DataTickets.ITEMSTACK);
            return state.setAndContinue(stack != null && crushing.test(stack) ? CRUSH : PULSE);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
