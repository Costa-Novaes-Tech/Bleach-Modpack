package com.bleachmod.client.sphere;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.quest.CannonSphere;
import com.bleachmod.common.quest.ReishukakuItem;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/** The gauge at the crosshair while the orb is used, the hint before the first use and the flash of the launch. */
public final class SphereHud {
    private static final int GREEN = 0x5FE38A, FAINT = 0x2FBF6A, DARK = 0x0A2A18, WHITE = 0xFFFFFF, ICE = 0x8DF0FF;

    /** GUI points from the crosshair to the gauge in third person. */
    private static final int BESIDE = 92;

    public static final IGuiOverlay OVERLAY = (gui, graphics, partial, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (SphereClient.launch > 0 && VisualComfort.flash() > 0) {
            float alpha = Math.min(1F, (SphereClient.launch - partial) / SphereClient.LAUNCH_TICKS) * (VisualComfort.flash() >= 1 ? 1F : .35F);
            graphics.fill(0, 0, width, height, Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | 0xF4FDFF);
        }
        if (mc.options.hideGui) return;
        if (SphereClient.using(mc.player)) {
            // In third person the crosshair is on the character's face: the gauge stands beside them.
            int cx = width / 2 + (mc.options.getCameraType().isFirstPerson() ? 0 : BESIDE);
            // One batch: the rings are hundreds of points, and an unmanaged fill is a draw call each.
            graphics.drawManaged(() -> gauge(graphics, mc, partial, cx, height / 2));
        }
        else {
            ItemStack stack = mc.player.getMainHandItem();
            if (!CannonSphere.isSphere(stack)) stack = mc.player.getOffhandItem();
            if (mc.screen == null && CannonSphere.isSphere(stack)
                    && (stack.getTag() == null || !stack.getTag().getBoolean(ReishukakuItem.USED))) hint(graphics, mc, width / 2, height / 2);
        }
    };

    private SphereHud() {}

    private static void gauge(GuiGraphics g, Minecraft mc, float partial, int cx, int cy) {
        var orb = SphereClient.ORBS.get(mc.player.getId());
        if (orb == null) return;
        float v = orb.force(partial);
        int state = v <= 0 ? -1 : orb.state(v);
        float radius = state < 0 ? 5 + 6 * v / orb.low : state == 0 ? 12 + 3 * (v - orb.low) / Math.max(1, orb.high - orb.low)
                : 18 + 3 * (v - orb.high) / Math.max(1, 100 - orb.high);
        for (int r = 12; r <= 15; r++) ring(g, cx, cy, r, FAINT, 70, 0, 360, 0, 1);
        ring(g, cx, cy, 11, DARK, 150, 0, 360, 0, 1);
        ring(g, cx, cy, 16, DARK, 150, 0, 360, 0, 1);
        ring(g, cx, cy, 11.5F, GREEN, 230, 0, 360, 14, 1);
        ring(g, cx, cy, 15.5F, GREEN, 230, 0, 360, 14, 1);
        if (orb.ready) {
            for (int r = 12; r <= 15; r++) ring(g, cx, cy, r, GREEN, 255, 0, 360, 0, 1);
        } else if (state == 0) {
            ring(g, cx, cy, 19, 0x07160E, 170, 0, 360, 0, 3);
            float held = Mth.clamp(orb.held / (float) Math.max(1, orb.required), 0, 1);
            if (held > 0) ring(g, cx, cy, 20, GREEN, 255, 0, 360 * held, 0, 1);
            ring(g, cx, cy, radius, WHITE, 255, 0, 360, 0, 1);
        } else if (state < 0) {
            for (int[] arc : new int[][]{{185, 300}, {330, 372}, {60, 110}}) ring(g, cx, cy, radius, WHITE, 255, arc[0], arc[1], 0, 1);
        } else {
            for (int k = 0; k < 24; k++) ring(g, cx, cy, radius + (k % 2 == 1 ? 1.6F : 0), k % 2 == 1 ? ICE : WHITE, 255, k * 15, k * 15 + 15, 0, 1);
        }
        int y = cy + 27;
        if (orb.ready) {
            Component done = Component.translatable("hud.bleachmod.sphere.done");
            int w = mc.font.width(done) + 11;
            check(g, cx - w / 2, y);
            g.drawString(mc.font, done, cx - w / 2 + 11, y, 0xFF000000 | GREEN);
            return;
        }
        Component word = Component.translatable("hud.bleachmod.sphere." + (state < 0 ? "hold" : state > 0 ? "release" : "steady"));
        int color = state < 0 ? 0xFFFFFFFF : state > 0 ? 0xFFFFD75A : 0xFF000000 | GREEN;
        if (state == 0) g.drawCenteredString(mc.font, word, cx, y, color);
        else withButton(g, mc, word, cx, y, color, state < 0);
    }

    /** The word after the button of the use key, whatever the player bound it to. */
    private static void withButton(GuiGraphics g, Minecraft mc, Component word, int cx, int y, int color, boolean lit) {
        var key = mc.options.keyUse.getKey();
        boolean mouse = key.getType() == InputConstants.Type.MOUSE && key.getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT;
        Component name = mouse ? null : Component.literal("[").append(mc.options.keyUse.getTranslatedKeyMessage()).append("]");
        int icon = mouse ? 9 : mc.font.width(name), x = cx - (icon + 4 + mc.font.width(word)) / 2;
        if (mouse) mouse(g, x, y - 2, lit ? 0xFFFF4A5E : 0xFF8893A8);
        else g.drawString(mc.font, name, x, y, lit ? 0xFFFF4A5E : 0xFF8893A8);
        g.drawString(mc.font, word, x + icon + 4, y, color);
    }

    private static void hint(GuiGraphics g, Minecraft mc, int cx, int cy) {
        Component text = Component.translatable("hud.bleachmod.sphere.hint");
        int w = mc.font.width(text) + 13, y = cy + 22;
        g.fill(cx - w / 2 - 5, y - 4, cx + w / 2 + 5, y + 13, 0xBE0A0C1A);
        withButton(g, mc, text, cx, y + 1, 0xFFFFFFFF, true);
    }

    private static final String[] MOUSE = {"..kkkkk..", ".kwkbbbk.", "kwwkbbbbk", "kwwkbbbbk", "kwwkbbbbk", "kkkkkkkkk",
            "kwwwwwwwk", "kwwwwwwwk", "kwwwwwwwk", ".kwwwwwk.", "..kkkkk.."};
    private static final String[] CHECK = {".......kk", "......kgk", "k....kgk.", "gk..kgk..", "kgkkgk...", ".kggk....", "..kk....."};

    private static void mouse(GuiGraphics g, int x, int y, int button) {
        art(g, MOUSE, x, y, button, 0xFFE8EEF8);
    }

    private static void check(GuiGraphics g, int x, int y) {
        art(g, CHECK, x, y, 0, 0);
    }

    private static void art(GuiGraphics g, String[] rows, int x, int y, int button, int body) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            int color = switch (rows[j].charAt(i)) {
                case 'k' -> 0xFF07160E;
                case 'w' -> body;
                case 'b' -> button;
                case 'g' -> 0xFF000000 | GREEN;
                default -> 0;
            };
            if (color != 0) g.fill(x + i, y + j, x + i + 1, y + j + 1, color);
        }
    }

    /** A circle of GUI points; {@code dash} is the angle of each dash and gap, {@code thick} the number of points outwards. */
    private static void ring(GuiGraphics g, int cx, int cy, float radius, int color, int alpha, float from, float to, float dash, int thick) {
        int n = Math.max(8, (int) (radius * 6.4F));
        Set<Long> seen = new HashSet<>();
        for (int k = 0; k <= n; k++) {
            float t = from + (to - from) * k / n;
            if (dash > 0 && t % dash > dash * .55F) continue;
            for (int e = 0; e < thick; e++) {
                int x = Math.round(cx + Mth.sin(t * Mth.DEG_TO_RAD) * (radius + e) - .5F);
                int y = Math.round(cy - Mth.cos(t * Mth.DEG_TO_RAD) * (radius + e) - .5F);
                if (seen.add((long) x << 32 | y & 0xFFFFFFFFL)) g.fill(x, y, x + 1, y + 1, alpha << 24 | color);
            }
        }
    }
}
