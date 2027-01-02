package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.client.order.OrderAlertQueue;
import com.bleachmod.client.order.OrderClientEvents;
import com.bleachmod.client.order.OrderSignal;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.order.OrderDeviceStage;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Order toast, pill, device icon, Reiatsu band and off-screen pack arrows. */
public final class OrderHud {
    private static final int RED = 0xE8584C;
    private static final int GOLD = 0xE8C547;
    private static final int GREY = 0x9A94A6;
    private static final int TEXT = 0xF2E9C8;
    private static final int MIN_CENTER_WIDTH = 160;
    private static final ResourceLocation DEVICE = Reference.id("textures/item/denreishinki_ringing.png");
    private static final ResourceLocation RUKIA = Reference.id("textures/entity/rukia.png");

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> render(graphics, width, height);

    private OrderHud() {}

    private static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.options.renderDebug) return;
        OrderAlertQueue queue = OrderClientEvents.queue();
        OrderAlertQueue.Alert toast = queue.current();
        if (queue.mode() == OrderAlertQueue.Mode.ICON) deviceIcon(g, width / 2 - 8, height - 84);
        if (mc.screen != null) return;

        // Room left between the status panel (top left) and the quest tracker (top right).
        var status = PlayerCapability.get(mc.player)
                .map(d -> d.isDataLoaded() && d.getStatus().hasCreatedCharacter()).orElse(false)
                ? StatusPanel.layout() : null;
        int statusRight = 0, statusBottom = 0, trackerLeft = width;
        if (status != null) {
            statusRight = StatusPanel.right(width, height);
            statusBottom = StatusPanel.bottom(width, height);
            trackerLeft = width - Math.min(Math.min(224, width / 2 - 12), width - statusRight - 18) - 6;
        }
        int gap = 2 * Math.min(width / 2 - statusRight - 4, trackerLeft - 4 - width / 2);
        // The lure bar and its warning take the strip from y 58 to about 90.
        int top = ClientOrderState.lure.active ? 96 : 8;

        if (toast != null) {
            boolean centred = gap >= MIN_CENTER_WIDTH;
            int w = centred ? Math.min(240, gap) : Math.max(MIN_CENTER_WIDTH, Math.min(240, width / 2 - 20));
            int x = centred ? (width - w) / 2 : 8;
            // Without room in the middle it goes on the left, below the slot of the story toast.
            int y = centred ? top : statusBottom + 62;
            int bottom = toast(mc, g, queue, toast, x, y, w);
            if (centred) top = bottom + 4;
        } else if (OrderClientEvents.openCount() > 0) {
            pill(mc, g, queue.mode() == OrderAlertQueue.Mode.PILL_PULSE,
                    Math.min(height - 70, Math.max(height / 2, statusBottom + 62)));
        }

        var tracked = OrderClientEvents.tracked();
        if (tracked == null || !tracked.sameDimension()) return;
        if (gap >= 100) band(mc, g, tracked, width / 2, top, Math.min(180, gap));
        if (tracked.order().type == OrderType.PACK && tracked.order().arrived) packArrows(mc, g, tracked.order(), width, height);
    }

    /** An "already resolved" order must look like a purification until the player gets there. */
    private static OrderType shownType(OrderAlertQueue.Alert alert, OrderInstance order) {
        if (order != null) return com.bleachmod.common.order.OrderCards.displayType(order);
        return alert.type == OrderType.RESOLVED && alert.kind != OrderAlertS2C.Kind.RESOLVED_BY_OTHER ? OrderType.PURIFICATION : alert.type;
    }

    private static void deviceIcon(GuiGraphics g, int x, int y) {
        long now = System.currentTimeMillis() / 50;
        g.blit(DEVICE, x + ((now & 2) == 0 ? -1 : 1), y, 0, 0, 16, 16, 16, 16);
    }

    private static int toast(Minecraft mc, GuiGraphics g, OrderAlertQueue queue, OrderAlertQueue.Alert alert,
                             int x, int y, int w) {
        OrderInstance order = ClientOrderState.get().find(alert.orderId);
        Component type = order != null ? com.bleachmod.common.order.OrderCards.name(order)
                : Component.translatable("bleachmod.order.type." + shownType(alert, order).id());
        boolean offer = alert.kind == OrderAlertS2C.Kind.OFFER;
        int accent = switch (alert.kind) {
            case COMPLETED -> GOLD;
            case MISSED -> GREY;
            default -> RED;
        };
        boolean rukia = offer && ClientOrderState.stage() == OrderDeviceStage.RUKIA_RELAY;
        int textX = x + 28, textW = w - 34 - (rukia ? 28 : 0);

        java.util.List<Line> lines = new java.util.ArrayList<>();
        if (offer) {
            if (rukia) add(mc, lines, Component.translatable("bleachmod.order.toast.rukia", mc.player.getGameProfile().getName()), GOLD, textW);
            add(mc, lines, Component.translatable("bleachmod.order.toast.title", type), accent, textW);
            if (order != null) {
                if (com.bleachmod.common.order.OrderCards.foe(order) != null)
                    add(mc, lines, Component.translatable("bleachmod.order.toast.danger"), RED, textW);
                add(mc, lines, place(mc, order), TEXT, textW);
                if (order.expiresAt > 0) add(mc, lines, Component.translatable("bleachmod.order.journal.field.window")
                        .append(": " + OrderSignal.countdown(order.expiresAt - mc.level.getGameTime())), TEXT, textW);
            }
            add(mc, lines, Component.translatable("bleachmod.order.toast.keys", ModKeybinds.JOURNAL.getTranslatedKeyMessage(),
                    ModKeybinds.TRACK_ORDER.getTranslatedKeyMessage()), GOLD, textW);
        } else {
            String key = switch (alert.kind) {
                case APPEARED -> "appeared";
                case COMPLETED -> "completed";
                case RESOLVED_BY_OTHER -> "resolved";
                case PLUS_TURNED -> "plus_turned";
                default -> "missed";
            };
            add(mc, lines, Component.translatable("bleachmod.order.toast." + key), accent, textW);
            // The "already resolved" title is the type name itself.
            if (alert.kind != OrderAlertS2C.Kind.RESOLVED_BY_OTHER)
                add(mc, lines, type, alert.kind == OrderAlertS2C.Kind.MISSED ? GREY : TEXT, textW);
        }

        int h = Math.max(30, 12 + lines.size() * 10 + (offer ? 4 : 0));
        g.fill(x, y, x + w, y + h, 0xE6171321);
        g.fill(x, y, x + 3, y + h, 0xFF000000 | accent);
        if (alert.kind == OrderAlertS2C.Kind.MISSED) g.blit(DEVICE, x + 7, y + 7, 0, 0, 16, 16, 16, 16);
        else deviceIcon(g, x + 7, y + 7);
        for (int i = 0; i < lines.size(); i++)
            g.drawString(mc.font, lines.get(i).text(), textX, y + 6 + i * 10, lines.get(i).color(), false);
        if (rukia) {
            // Face and hat layers of her skin.
            g.blit(RUKIA, x + w - 28, y + 6, 24, 24, 8, 8, 8, 8, 64, 64);
            g.blit(RUKIA, x + w - 28, y + 6, 24, 24, 40, 8, 8, 8, 64, 64);
        }
        if (offer) {
            int left = Math.round((w - 6) * Mth.clamp(1F - (float) queue.shownTicks() / alert.duration(), 0, 1));
            g.fill(x + 3, y + h - 2, x + 3 + left, y + h, 0xFF000000 | accent);
        }
        return y + h;
    }

    private record Line(net.minecraft.util.FormattedCharSequence text, int color) { }

    private static void add(Minecraft mc, java.util.List<Line> lines, Component text, int color, int width) {
        var split = mc.font.split(text, width);
        for (int i = 0; i < Math.min(2, split.size()); i++) lines.add(new Line(split.get(i), color));
    }

    /** "area ~40 blocks · 140 m ↗": the distance is to the area, rounded so it never pins the Hollow. */
    private static Component place(Minecraft mc, OrderInstance order) {
        var area = Component.translatable("bleachmod.order.area", order.areaRadius);
        if (!order.dimension.equals(mc.level.dimension().location())) return area;
        double dx = order.center.getX() + .5 - mc.player.getX(), dz = order.center.getZ() + .5 - mc.player.getZ();
        double relative = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
        String arrow = String.valueOf("↑↗→↘↓↙←↖".charAt(Math.floorMod((int) Math.round(relative / 45), 8)));
        return area.append(" · " + Math.round(Math.hypot(dx, dz) / 10) * 10 + " m " + arrow);
    }

    private static void pill(Minecraft mc, GuiGraphics g, boolean pulse, int y) {
        int count = OrderClientEvents.openCount();
        String text = Component.translatable("bleachmod.order.pill").getString() + (count > 1 ? " " + count : "");
        int w = mc.font.width(text) + 12;
        float beat = pulse ? (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0)) : 0;
        g.fill(0, y, w, y + 16, 0xCC171321);
        g.fill(0, y, 2, y + 16, 0xFF000000 | RED);
        if (pulse) g.fill(2, y, w, y + 16, (int) (beat * 90) << 24 | RED);
        g.drawString(mc.font, text, 7, y + 4, TEXT, false);
    }

    /** Direction strip covering 180 degrees ahead: a fan while the signal is weak, a point near or once locked. */
    private static void band(Minecraft mc, GuiGraphics g, OrderClientEvents.Tracked tracked, int cx, int y, int w) {
        int half = w / 2;
        g.fill(cx - half, y, cx + half, y + 12, 0xB3171321);
        float yaw = mc.player.getYRot();
        String[] cardinals = {"s", "w", "n", "e"};
        for (int i = 0; i < 4; i++) {
            float relative = Mth.wrapDegrees(i * 90 - yaw);
            if (Math.abs(relative) > 82) continue;
            g.drawCenteredString(mc.font, Component.translatable("bleachmod.order.compass." + cardinals[i]),
                    cx + Math.round(relative / 90F * half), y + 2, GREY);
        }
        double bearing = tracked.bearing(yaw), fan = tracked.fanHalfAngle();
        int alpha = 110 + (int) (145 * tracked.pulse());
        int centre = cx + (int) Math.round(Mth.clamp(bearing, -90, 90) / 90 * half);
        if (fan > 0) {
            int from = cx + (int) Math.round(Mth.clamp(bearing - fan, -90, 90) / 90 * half);
            int to = cx + (int) Math.round(Mth.clamp(bearing + fan, -90, 90) / 90 * half);
            // Target behind the player: keep a sliver on that edge.
            if (to - from < 3) { from = Mth.clamp(centre - 1, cx - half, cx + half - 3); to = from + 3; }
            g.fill(from, y + 1, to, y + 11, (alpha * 3 / 4) << 24 | RED);
        } else {
            for (int i = -4; i <= 4; i++)
                g.fill(centre + i, y + 2 + Math.abs(i), centre + i + 1, y + 11 - Math.abs(i), alpha << 24 | RED);
        }
        Component label = fan > 0 && tracked.weak()
                ? Component.translatable("bleachmod.order.area", tracked.order().areaRadius)
                : tracked.fleeing() ? Component.translatable("bleachmod.order.fleeing")
                : Component.literal(Math.round(tracked.distance()) + " m");
        g.drawCenteredString(mc.font, label, cx, y + 15, RED);
    }

    private static void packArrows(Minecraft mc, GuiGraphics g, OrderInstance order, int width, int height) {
        for (Entity actor : OrderClientEvents.actors(order)) {
            double relative = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(actor.getX() - mc.player.getX()),
                    actor.getZ() - mc.player.getZ())) - mc.player.getYRot());
            if (Math.abs(relative) < 45) continue;
            double radians = Math.toRadians(relative);
            g.pose().pushPose();
            g.pose().translate(width / 2.0 + Math.sin(radians) * width * 0.3, height / 2.0 - Math.cos(radians) * height * 0.3, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) relative));
            for (int row = 0; row < 7; row++) g.fill(-row, row - 4, row + 1, row - 3, 0xE6000000 | RED);
            g.pose().popPose();
        }
    }
}
