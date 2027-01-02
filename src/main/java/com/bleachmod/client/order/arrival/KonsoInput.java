package com.bleachmod.client.order.arrival;

import com.bleachmod.Reference;
import com.bleachmod.common.item.ZanpakutoItem;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.order.arrival.KonsoService;
import com.bleachmod.entity.order.PlusSoulEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.UUID;

/** Holding use on a Plus soul with a Zanpakuto in hand: progress ring and the two Konso requests. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class KonsoInput {
    /** A couple of ticks past the server minimum, so network jitter does not cut the hold short. */
    private static final int SEND_AT = KonsoService.HOLD_TICKS + 2;
    private static int held;
    @Nullable private static UUID order;
    /** Set after a finish or a refusal: the key has to be released before another try. */
    private static boolean spent;

    private KonsoInput() { }

    @Nullable
    private static PlusSoulEntity target() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !(mc.player.getMainHandItem().getItem() instanceof ZanpakutoItem)
                || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof PlusSoulEntity soul)
                || soul.isAscending() || soul.orderId().isEmpty()
                || hit.getLocation().distanceTo(mc.player.getEyePosition()) > KonsoService.REACH) return null;
        return soul;
    }

    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || target() == null) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyUse.isDown()) {
            if (held > 0 && !spent && mc.player != null) ArrivalClient.pose(mc.player, false);
            reset();
            return;
        }
        PlusSoulEntity soul = target();
        if (soul == null) {
            if (held > 0 && !spent && mc.player != null) ArrivalClient.pose(mc.player, false);
            held = 0;
            return;
        }
        if (spent) return;
        if (held == 0) {
            order = soul.orderId().orElseThrow();
            NetworkHandler.sendToServer(new OrderActionC2S(OrderActionC2S.Action.KONSO_START, order));
        }
        if (++held >= SEND_AT) {
            NetworkHandler.sendToServer(new OrderActionC2S(OrderActionC2S.Action.KONSO_FINISH, order));
            spent = true;
            held = 0;
        }
    }

    static void refused() {
        held = 0;
        spent = true;
    }

    static void reset() {
        held = 0;
        spent = false;
        order = null;
    }

    static void render(GuiGraphics graphics, int width, int height) {
        if (held <= 0) return;
        float progress = Math.min(1F, held / (float) SEND_AT);
        int x = width / 2, y = height / 2;
        int dots = 40;
        for (int i = 0; i < dots; i++) {
            double angle = Math.PI * 2 * i / dots - Math.PI / 2;
            int dx = x + (int) Math.round(Math.cos(angle) * 10), dy = y + (int) Math.round(Math.sin(angle) * 10);
            graphics.fill(dx - 1, dy - 1, dx + 1, dy + 1, i < progress * dots ? 0xFF7FD4FF : 0x60000000);
        }
        graphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("bleachmod.order.konso.hold"),
                x, y + 16, 0xFFFFFF);
    }
}
