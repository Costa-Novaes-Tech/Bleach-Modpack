package com.bleachmod.client.comfort;

import com.bleachmod.client.hud.posture.CombatBarHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * Attack name shown to the caster when reduced motion turns the directed camera off. The HUD stays on screen
 * then, so the line sits above everything that owns the bottom centre.
 */
public final class ReducedCaption {
    /** Refusal messages, the order device icon and the item name stay below this height from the bottom. */
    private static final int HUD_TOP = 86;
    /** The posture bar's technique names and title reach this far above the reserved vanilla height. */
    private static final int BAR_NAMES = 40;
    /** Vanilla action bar messages end this far above the reserved vanilla height. */
    private static final int MESSAGE = 4;
    private static final int LINE = 9, PAD = 3, GAP = 2;

    private ReducedCaption() { }

    /**
     * Top of the text in GUI units. {@code reserved} is the larger of the HUD's left and right column heights.
     * A screen too short to fit the line between the HUD and the crosshair gets it above the crosshair.
     */
    public static int textY(int screenHeight, int reserved, boolean combatBar) {
        int occupied = Math.max(HUD_TOP, reserved + (combatBar ? BAR_NAMES : MESSAGE));
        int y = screenHeight - occupied - GAP - PAD - LINE;
        // Crosshair and attack indicator reach 13 units below the centre.
        return y - PAD >= screenHeight / 2 + 13 ? y : screenHeight / 2 - 8 - GAP - PAD - LINE;
    }

    /** Draws the line on a dark plate; {@code rgb} has no alpha channel. */
    public static void draw(GuiGraphics g, String text, float alpha, int rgb) {
        int a = (int) (Math.min(1F, alpha) * 255);
        // The font renders an alpha below 4 as fully opaque.
        if (a < 4) return;
        var mc = Minecraft.getInstance();
        int reserved = mc.gui instanceof ForgeGui gui ? Math.max(gui.leftHeight, gui.rightHeight) : 0;
        int y = textY(g.guiHeight(), reserved + (CombatBarHud.visible() ? CombatBarHud.messageLift() : 0), CombatBarHud.visible());
        int half = mc.font.width(text) / 2 + 6, x = g.guiWidth() / 2;
        g.fill(x - half, y - PAD, x + half, y + LINE + PAD, (a * 155 / 255) << 24 | 0x0A0B12);
        g.drawCenteredString(mc.font, text, x, y, a << 24 | rgb);
    }
}
