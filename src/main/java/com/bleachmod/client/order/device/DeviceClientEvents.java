package com.bleachmod.client.order.device;

import com.bleachmod.Reference;
import com.bleachmod.common.order.item.DenreishinkiItem;
import com.bleachmod.init.ModItems;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Registrations of the order device: icon states, belt layer and the third person consult pose. */
public final class DeviceClientEvents {
    private static final ResourceLocation POSE = Reference.id("denreishinki_consult");
    private static final ResourceLocation POSE_LAYER = Reference.id("denreishinki_consult_layer");

    private DeviceClientEvents() {}

    /** Per-player animation layer with its left-arm mirror. */
    private static final class Consult extends ModifierLayer<IAnimation> {
        private final MirrorModifier mirror = new MirrorModifier();

        private Consult() {
            mirror.setEnabled(false);
            addModifier(mirror, 0);
        }
    }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void clientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(ModItems.DENREISHINKI.get(), Reference.id("ringing"),
                        (stack, level, entity, seed) -> DenreishinkiClient.ringing(stack, entity) ? 1.0F : 0.0F);
                ItemProperties.register(ModItems.DENREISHINKI.get(), Reference.id("open"),
                        (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
                PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player, stack) -> {
                    Consult layer = new Consult();
                    stack.addAnimLayer(3100, layer);
                    PlayerAnimationAccess.getPlayerAssociatedData(player).set(POSE_LAYER, layer);
                });
            });
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new DeviceBeltLayer(renderer));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
    public static final class Pose {
        @SubscribeEvent
        public static void clientTick(TickEvent.ClientTickEvent event) {
            var level = Minecraft.getInstance().level;
            if (event.phase != TickEvent.Phase.END || level == null) return;
            for (AbstractClientPlayer player : level.players()) update(player);
        }

        private static void update(AbstractClientPlayer player) {
            if (!(PlayerAnimationAccess.getPlayerAssociatedData(player).get(POSE_LAYER) instanceof Consult layer)) return;
            boolean consulting = player.isUsingItem() && player.getUseItem().getItem() instanceof DenreishinkiItem;
            if (!consulting) {
                if (layer.getAnimation() != null) layer.setAnimation(null);
                return;
            }
            if (layer.getAnimation() != null) return;
            var animation = PlayerAnimationRegistry.getAnimation(POSE);
            if (animation == null) return;
            HumanoidArm arm = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            layer.mirror.setEnabled(arm == HumanoidArm.LEFT);
            layer.setAnimation(new KeyframeAnimationPlayer(animation));
        }
    }
}
