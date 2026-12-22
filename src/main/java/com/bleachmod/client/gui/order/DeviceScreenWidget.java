package com.bleachmod.client.gui.order;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * What the Denreishinki screen shows, drawn over {@code textures/gui/order/device_frame.png}: the header line and a
 * radar with the player in the middle facing up, the signal fan towards the area and a sweep. Coordinates are the
 * art pixels of the frame image as placed by the layout (the 120x90 texture drawn at {@code w} x {@code h}).
 */
public final class DeviceScreenWidget {
    /** Distance that reaches the outer ring. */
    private static final double RANGE = 160;
    private static final int RING = 0xFF2E6E8C, SWEEP = 0x0057D4FF, FAN = 0x90C0303A, TARGET = 0xFFFF4A4A;

    /**
     * @param bearing degrees from the player's facing to the target (0 = up), ignored without a target
     * @param north   the same for world north
     * @param fixed   true once the signal is a point instead of an area
     */
    public record Radar(boolean target, float bearing, double distance, int areaRadius, boolean fixed, float north) {}

    private DeviceScreenWidget() {}

    public static void render(GuiGraphics g, Font font, int x, int y, int w, int h, Component header, Component footer,
                              Radar radar, long millis) {
        float tx = w / 120F, ty = h / 90F;
        int left = x + Math.round(10 * tx), right = x + Math.round(110 * tx);
        int top = y + Math.round(19 * ty), bottom = y + Math.round(77 * ty);
        text(g, font, header, left, y + Math.round(13.5F * ty), 1.1F, Math.round(84 * tx), 0xFFF0E2D0);
        int cx = x + w / 2, cy = (top + bottom) / 2;
        int radius = (bottom - top) / 2 - 3;
        g.drawManaged(() -> {
            if (radar.target()) fan(g, cx, cy, radius, radar);
            for (int i = 1; i <= 3; i++) circle(g, cx, cy, radius * i / 3, RING);
            g.fill(cx - radius, cy, cx + radius, cy + 1, 0x602E6E8C);
            g.fill(cx, cy - radius, cx + 1, cy + radius, 0x602E6E8C);
            float angle = (millis % 2400L) / 2400F * 360F;
            for (int i = 0; i < 10; i++) line(g, cx, cy, angle - i * 4F, radius, (0xB0 - i * 0x10) << 24 | SWEEP);
            if (radar.target() && radar.fixed()) {
                int[] p = point(cx, cy, radar.bearing(), reach(radar, radius));
                int size = millis / 400 % 2 == 0 ? 4 : 3;
                g.fill(p[0] - size, p[1] - size, p[0] + size, p[1] + size, TARGET);
            }
            // The player: a small arrow facing up.
            for (int row = 0; row < 7; row++) g.fill(cx - row / 2 - 1, cy - 4 + row, cx + row / 2 + 2, cy - 3 + row, 0xFFFFFFFF);
        });
        int[] n = point(cx, cy, radar.north(), radius - 5);
        g.fill(n[0] - 4, n[1] - 5, n[0] + 5, n[1] + 5, 0xFF0C1E28);
        text(g, font, Component.literal("N"), n[0] - 2, n[1], 1F, 8, 0xFF7FD8FF);
        text(g, font, footer, left, bottom - 4, 1F, right - left, 0xFFFFC9BE);
    }

    private static double reach(Radar radar, int radius) {
        return Math.max(9, Math.min(1, radar.distance() / RANGE) * (radius - 4));
    }

    /** The area the signal comes from: wider the closer the player is, the whole circle inside it. */
    private static void fan(GuiGraphics g, int cx, int cy, int radius, Radar radar) {
        if (radar.fixed()) return;
        double half = radar.distance() <= radar.areaRadius() ? 180
                : Math.max(8, Math.toDegrees(Math.asin(radar.areaRadius() / radar.distance())));
        for (int dy = -radius; dy < radius; dy += 2) {
            int start = Integer.MIN_VALUE;
            for (int dx = -radius; dx <= radius + 2; dx += 2) {
                double px = dx + 1, py = dy + 1;
                double off = Math.toDegrees(Math.atan2(px, -py)) - radar.bearing();
                off = ((off % 360) + 540) % 360 - 180;
                boolean inside = dx < radius && px * px + py * py <= (double) radius * radius && Math.abs(off) <= half;
                if (inside && start == Integer.MIN_VALUE) start = dx;
                else if (!inside && start != Integer.MIN_VALUE) {
                    g.fill(cx + start, cy + dy, cx + dx, cy + dy + 2, FAN);
                    start = Integer.MIN_VALUE;
                }
            }
        }
    }

    private static int[] point(int cx, int cy, float degrees, double distance) {
        double a = Math.toRadians(degrees);
        return new int[]{cx + (int) Math.round(Math.sin(a) * distance), cy - (int) Math.round(Math.cos(a) * distance)};
    }

    private static void circle(GuiGraphics g, int cx, int cy, int radius, int color) {
        int steps = Math.max(12, radius * 4);
        for (int i = 0; i < steps; i++) {
            int[] p = point(cx, cy, i * 360F / steps, radius);
            g.fill(p[0], p[1], p[0] + 2, p[1] + 2, color);
        }
    }

    private static void line(GuiGraphics g, int cx, int cy, float degrees, int length, int color) {
        for (int d = 4; d < length; d += 2) {
            int[] p = point(cx, cy, degrees, d);
            g.fill(p[0], p[1], p[0] + 2, p[1] + 2, color);
        }
    }

    /** Left aligned, vertically centred on {@code y}, shrunk to fit {@code maxWidth}. */
    private static void text(GuiGraphics g, Font font, Component text, int x, int y, float scale, int maxWidth, int color) {
        scale = Math.min(scale, maxWidth / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y - 4 * scale, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }
}
