package com.bleachmod.client.order.device;

import com.bleachmod.Reference;
import com.bleachmod.client.gui.JournalScreen;
import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.order.item.DenreishinkiItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Client side of the order device: renderer, lid and ring animations, and the way into the journal. */
public final class DenreishinkiClient {
    private static final RawAnimation OPEN = RawAnimation.begin()
            .then("animation.denreishinki.open", Animation.LoopType.PLAY_ONCE)
            .thenLoop("animation.denreishinki.idle_open");
    private static final RawAnimation CLOSE = RawAnimation.begin().thenPlayAndHold("animation.denreishinki.close");
    private static final RawAnimation RING = RawAnimation.begin().thenLoop("animation.denreishinki.ring");

    private DenreishinkiClient() {}

    public static void openOrdersJournal() {
        JournalScreen.openOnOrders();
    }

    /** True while the local player carries this stack and an offer is still unanswered. */
    public static boolean ringing(ItemStack stack, LivingEntity holder) {
        return holder != null && holder == Minecraft.getInstance().player && !ClientOrderState.get().pending().isEmpty();
    }

    private static boolean inUse(long id) {
        var level = Minecraft.getInstance().level;
        if (level == null) return false;
        for (Player player : level.players()) {
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof DenreishinkiItem
                    && GeoItem.getId(player.getUseItem()) == id) return true;
        }
        return false;
    }

    private static boolean ownRinging(long id) {
        var player = Minecraft.getInstance().player;
        if (player == null || ClientOrderState.get().pending().isEmpty()) return false;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof DenreishinkiItem && GeoItem.getId(stack) == id) return true;
        }
        return false;
    }

    public static PlayState animate(AnimationState<DenreishinkiItem> state) {
        ItemStack stack = state.getData(DataTickets.ITEMSTACK);
        long id = stack == null ? Long.MAX_VALUE : GeoItem.getId(stack);
        AnimationController<DenreishinkiItem> controller = state.getController();
        RawAnimation current = controller.getCurrentRawAnimation();
        if (inUse(id)) return state.setAndContinue(OPEN);
        if (OPEN.equals(current)) return state.setAndContinue(CLOSE);
        if (CLOSE.equals(current) && !controller.hasAnimationFinished()
                && controller.getAnimationState() != AnimationController.State.PAUSED) return PlayState.CONTINUE;
        if (ownRinging(id)) return state.setAndContinue(RING);
        return PlayState.STOP;
    }

    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GeoItemRenderer<>(new Model());
                return renderer;
            }
        };
    }

    private static final class Model extends GeoModel<DenreishinkiItem> {
        @Override
        public ResourceLocation getModelResource(DenreishinkiItem item) {
            return Reference.id("geo/item/denreishinki.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(DenreishinkiItem item) {
            return Reference.id("textures/item/geo/denreishinki.png");
        }

        @Override
        public ResourceLocation getAnimationResource(DenreishinkiItem item) {
            return Reference.id("animations/item/denreishinki.animation.json");
        }

        @Override
        public RenderType getRenderType(DenreishinkiItem item, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture);
        }
    }
}
