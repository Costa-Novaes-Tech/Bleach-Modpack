package com.bleachmod.client.gui.mission;

import com.bleachmod.Reference;
import com.bleachmod.client.gui.layout.GuiTextures;
import com.bleachmod.client.gui.layout.LayoutRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Small drawing helpers of the journal's painters. All coordinates are art pixels. */
public final class JournalArt {
    /** Art pixels per font pixel: the body text and the larger text. */
    public static final float BODY = 1.5F, LARGE = 2F;
    private static final ResourceLocation TITLE_FONT = new ResourceLocation(Reference.MOD_ID, "title");

    private JournalArt() {}

    public static ResourceLocation gui(String path) { return new ResourceLocation(Reference.MOD_ID, "textures/gui/" + path); }

    /** A whole texture stretched into the box. */
    public static void image(GuiGraphics g, String path, int x, int y, int w, int h) {
        var tex = GuiTextures.get(gui(path));
        g.blit(tex.location(), x, y, w, h, 0, 0, tex.width(), tex.height(), tex.width(), tex.height());
    }

    /** A region of a texture. */
    public static void region(GuiGraphics g, String path, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        var tex = GuiTextures.get(gui(path));
        g.blit(tex.location(), x, y, w, h, u, v, uw, vh, tex.width(), tex.height());
    }

    public static void slice(GuiGraphics g, String path, int x, int y, int w, int h, int left, int top, int right, int bottom) {
        LayoutRenderer.drawSlice(g, gui(path), x, y, w, h, left, top, right, bottom);
    }

    /** The thin blue box of the menus. */
    public static void border(GuiGraphics g, int x, int y, int w, int h) {
        int edge = 0xFF1E6FB8;
        g.fill(x + 2, y, x + w - 2, y + 1, edge);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, edge);
        g.fill(x, y + 2, x + 1, y + h - 2, edge);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, edge);
    }

    /** {@code y} is the top of the capitals. Returns the width drawn. */
    public static float text(GuiGraphics g, Font font, Component text, float x, float y, float scale, int color, boolean shadow) {
        return text(g, font, text.getVisualOrderText(), x, y, scale, color, shadow);
    }

    public static float text(GuiGraphics g, Font font, FormattedCharSequence text, float x, float y, float scale, int color, boolean shadow) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, 0, 0, color, shadow);
        g.pose().popPose();
        return font.width(text) * scale;
    }

    public static void centred(GuiGraphics g, Font font, Component text, float centre, float y, float scale, int color) {
        text(g, font, text, centre - font.width(text) * scale / 2F, y, scale, color, true);
    }

    public static List<FormattedCharSequence> wrap(Font font, Component text, int width, float scale) {
        return font.split(text, Math.max(1, Math.round(width / scale)));
    }

    /** The bitmap title of the menus, vertically centred on {@code y}. */
    public static void title(GuiGraphics g, Font font, Component text, float x, float y, float maxWidth, float scale,
                             float spacing, boolean centred) {
        LayoutRenderer.drawTitle(g, font, text.copy().setStyle(Style.EMPTY.withFont(TITLE_FONT)), x, y, maxWidth,
                scale, spacing, centred);
    }
}
