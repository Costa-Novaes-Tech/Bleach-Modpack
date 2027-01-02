package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * The card of one Zanpakuto, shared by the scene and the carousel: painted world, sword, tinted frame, name, phrase and,
 * while it is not open yet, the "coming soon" seal. Laid out on a 330x486 design card and scaled to any height.
 *
 * @param id     identity, also the texture suffix
 * @param color  frame and light (RGB)
 * @param bright phrase color of an available card (RGB)
 */
public record ZanpakutoCard(String id, int color, int bright) {
    public static final float WIDTH = 330, HEIGHT = 486;

    /** Carousel order: the two that can be chosen, then the ones to come. */
    public static final List<ZanpakutoCard> ALL = List.of(
            new ZanpakutoCard(CharacterData.BENIHIME, 0xF0304E, 0xFF9AA6),
            new ZanpakutoCard(CharacterData.SENBONZAKURA, 0xE0559A, 0xFFB7D6),
            new ZanpakutoCard(CharacterData.HYORINMARU, 0x58C8F0, 0xC8F4FF),
            new ZanpakutoCard("ryujin_jakka", 0xFF6A28, 0xFFC890),
            new ZanpakutoCard(CharacterData.NOZARASHI, 0xD8B060, 0xFFE8B0));

    private static final int NAVY = 0x040818;

    /** Only what the server accepts can be chosen. */
    public boolean available() { return FirstZanpakutoChoice.option(id).isPresent(); }

    public Component phrase() { return Component.translatable("screen.bleachmod.first_zanpakuto.phrase." + id); }

    private static ResourceLocation texture(String name) { return Reference.id("textures/gui/zanpakuto/" + name + ".png"); }

    public ResourceLocation sword() { return texture("sword_" + id); }

    /** Pixel size of the sword art and of the name art, which differ per sword. */
    private int[] swordSize() {
        return switch (id) {
            case CharacterData.BENIHIME -> new int[]{104, 440, 126, 28};
            case CharacterData.SENBONZAKURA -> new int[]{126, 415, 191, 28};
            case CharacterData.HYORINMARU -> new int[]{133, 415, 165, 32};
            case CharacterData.NOZARASHI -> new int[]{71, 440, 137, 28};
            default -> new int[]{109, 415, 180, 32};
        };
    }

    public float swordWidth() { return swordSize()[0]; }

    public float swordHeight() { return swordSize()[1]; }

    /**
     * Draws the card with its top center at (x, y).
     *
     * @param height card height on screen
     * @param dim    0 full color, up to 1 faded into the night
     * @param alpha  overall opacity
     * @param floor  screen y below which the card is hidden (in the water)
     */
    public void draw(GuiGraphics g, float x, float y, float height, float dim, float alpha, float floor) {
        draw(g, x, y, height, dim, alpha, floor, 1);
    }

    /** As above; {@code glow} 0 to 1 scales the light around the frame (the carousel lights only its center card). */
    public void draw(GuiGraphics g, float x, float y, float height, float dim, float alpha, float floor, float glow) {
        if (alpha <= 0 || y >= floor) return;
        float k = height / HEIGHT, left = x - WIDTH * k / 2;
        boolean on = available();
        int a = (int) (alpha * 255);
        float keep = 1 - dim;
        int tint = a << 24 | grey(keep + dim * .03F, keep + dim * .06F, keep + dim * .16F);
        g.flush();
        g.enableScissor(0, 0, g.guiWidth(), (int) Math.min(g.guiHeight(), floor));
        SceneDraw.silhouette(g, texture("frame_on"), left, y, left + WIDTH * k, y + height, 0, 0, 1, 1,
                20 * k, color, .8F * alpha * keep * glow);

        // The world, cut to the frame's chamfered corners.
        float[] corners = {36, 6, 294, 6, 324, 36, 324, 450, 294, 480, 36, 480, 6, 450, 6, 36};
        ResourceLocation world;
        float u0, v0, du, dv; // texture = u0 + designX * du
        if (on) {
            world = Reference.id("textures/gui/missions/" + id + "/background.png");
            int[] size = CharacterData.BENIHIME.equals(id) ? new int[]{404} : new int[]{396};
            float window = BACKGROUND_HEIGHT * WIDTH / HEIGHT;
            u0 = (size[0] - window / 2) / BACKGROUND_WIDTH; du = window / BACKGROUND_WIDTH / WIDTH; v0 = 0; dv = 1 / HEIGHT;
        } else {
            world = texture("world_" + id);
            u0 = 71F / 473; du = 1F / 473; v0 = 0; dv = 1F / 360;
        }
        solid(g, left, y, k, a << 24 | grey(.016F, .031F, .094F));
        float bottom = on ? 480 : 360;
        float[] xy = new float[16], uv = new float[16];
        for (int i = 0; i < 16; i += 2) {
            float cx = corners[i], cy = Math.min(bottom, corners[i + 1]);
            xy[i] = left + cx * k; xy[i + 1] = y + cy * k;
            uv[i] = u0 + cx * du; uv[i + 1] = v0 + cy * dv;
        }
        SceneDraw.polygon(g, world, xy, uv, tint);

        // The sword, rimmed in the dark, with its own light behind.
        float sw = swordWidth(), sh = swordHeight();
        float sx = 165 - (int) (sw / 2) + (CharacterData.BENIHIME.equals(id) ? 6 : 0);
        float sy = CharacterData.NOZARASHI.equals(id) ? 14 : 26;
        float x0 = left + sx * k, y0 = y + sy * k, x1 = x0 + sw * k, y1 = y0 + sh * k;
        float inside = Math.min(1, (476 - sy) / sh);
        y1 = y0 + (y1 - y0) * inside;
        SceneDraw.silhouette(g, sword(), x0, y0, x1, y1, 0, 0, 1, inside, 22 * k, on ? color : mix(color, 0x0A1638, .7F),
                (on ? .9F : .6F) * alpha * keep);
        SceneDraw.silhouette(g, sword(), x0, y0, x1, y1, 0, 0, 1, inside, 4 * k, on ? 0x040612 : scaled(color, keep), 3 * alpha * alpha);
        float fade = on ? 1 : .88F;
        SceneDraw.texture(g, sword(), x0, y0, x1, y1, 0, 0, 1, inside, a << 24 | grey(keep * fade, keep * fade, keep * fade));

        // Night at the top and the dark foot where the name sits, cut to the same corners as the world.
        int dusk = (int) (alpha * 150) << 24 | NAVY;
        band(g, left, y, k, 6, 36, dusk, (int) (alpha * 100) << 24 | NAVY);
        band(g, left, y, k, 36, 78, (int) (alpha * 100) << 24 | NAVY, NAVY);
        band(g, left, y, k, 300, 368, NAVY, (int) (alpha * 242) << 24 | NAVY);
        band(g, left, y, k, 368, 450, (int) (alpha * 242) << 24 | NAVY, (int) (alpha * 242) << 24 | NAVY);
        band(g, left, y, k, 450, 480, (int) (alpha * 242) << 24 | NAVY, (int) (alpha * 242) << 24 | NAVY);

        int[] size = swordSize();
        float scale = Math.min(34F / size[3], 276F / size[2]);
        float nw = size[2] * scale * k, nh = size[3] * scale * k;
        SceneDraw.texture(g, texture("name_" + id), x - nw / 2, y + 392 * k - nh / 2, x + nw / 2, y + 392 * k + nh / 2,
                0, 0, 1, 1, a << 24 | grey(keep, keep, keep));
        if (a > 8 && k > .12F) text(g, phrase(), x, y + 433 * k, 2 * k, 284 * k, a << 24 | scaled(on ? bright : 0xA9B8CC, keep));
        if (!on) {
            SceneDraw.texture(g, texture("seal"), left, y + 300 * k, left + WIDTH * k, y + 366 * k, 0, 0, 1, 1,
                    a << 24 | scaled(color, keep));
            if (a > 8 && k > .12F) text(g, Component.translatable("screen.bleachmod.first_zanpakuto.soon"), x, y + 333 * k,
                    2.6F * k, 200 * k, a << 24 | scaled(0xF6FFFF, keep));
        }

        // Tinted frame and its red cuts.
        String state = on ? "on" : "off";
        SceneDraw.texture(g, texture("frame_" + state), left, y, left + WIDTH * k, y + height, 0, 0, 1, 1, a << 24 | scaled(color, keep));
        SceneDraw.texture(g, texture("cuts_" + state), left, y, left + WIDTH * k, y + height, 0, 0, 1, 1, a << 24 | grey(keep, keep, keep));
        g.flush();
        g.disableScissor();
        forgetDepth();
    }

    /** Game text writes depth in front of the screen; without this it would show through whatever is drawn over it. */
    static void forgetDepth() {
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    /** Size of the mission paintings used by the available cards. */
    private static final float BACKGROUND_WIDTH = 900, BACKGROUND_HEIGHT = 436;

    private static void solid(GuiGraphics g, float left, float y, float k, int argb) {
        band(g, left, y, k, 6, 36, argb, argb);
        band(g, left, y, k, 36, 450, argb, argb);
        band(g, left, y, k, 450, 480, argb, argb);
    }

    /** A horizontal slice of the inside of the frame, between two design rows, its ends following the chamfers. */
    private static void band(GuiGraphics g, float left, float y, float k, float from, float to, int top, int bottom) {
        float a = inset(from), b = inset(to);
        SceneDraw.trapezoid(g, left + a * k, left + (330 - a) * k, y + from * k,
                left + b * k, left + (330 - b) * k, y + to * k, top, bottom);
    }

    private static float inset(float row) { return 6 + Math.max(0, Math.max(36 - row, row - 450)); }

    /** Centered game text of a given size (screen units per font pixel), shrunk to fit. */
    private static void text(GuiGraphics g, Component text, float x, float y, float size, float maxWidth, int argb) {
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        float s = Math.min(size, maxWidth / Math.max(1, width));
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x - width * s / 2, y - 4 * s, 0);
        pose.scale(s, s, 1);
        g.drawString(font, text, 0, 0, argb, true);
        pose.popPose();
        g.flush();
    }

    private static int grey(float r, float g, float b) { return (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255); }

    private static int scaled(int rgb, float k) {
        return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }

    private static int mix(int a, int b, float t) {
        return scaled(a, 1 - t) + scaled(b, t);
    }
}
