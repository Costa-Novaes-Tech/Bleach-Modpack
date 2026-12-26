package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The second half of the first Zanpakuto scene: the fall through the water, the arrival and the cards rising.
 * Laid out on the 1260x792 design: backgrounds cover the screen, the rest keeps its shape in the middle.
 */
final class SceneFrames {
    private SceneFrames() { }

    private static final ResourceLocation WATER = texture("water"),
            SURFACE = texture("surface"), ARRIVAL = texture("arrival"), CARD_WATER = texture("cards_water");
    private static final int DARK_WATER = 0x030716;
    private static final Vector3f LIGHT = new Vector3f(-.15F, 1, .42F);

    private static ResourceLocation texture(String name) { return Reference.id("textures/gui/zanpakuto/" + name + ".png"); }

    /** Ticks 44-92 (t from 0 to 48): seen from the side, on the back, sinking slowly with closed eyes. */
    static void fall(GuiGraphics g, int width, int height, float t, float alpha) {
        float p = FirstZanpakutoTimeline.fall(t + FirstZanpakutoTimeline.SLIT_END);
        float length = FirstZanpakutoTimeline.FALL_END - FirstZanpakutoTimeline.SLIT_END;
        float in = FirstZanpakutoTimeline.clamp(t / 6F);
        float light = FirstZanpakutoTimeline.key(p, 1, .72F, .46F);
        float sink = FirstZanpakutoTimeline.key(p, 0, .2F, .42F);
        float unit = Math.min(width / 1260F, height / 792F);

        int shade = argb(alpha * in, grey(.55F + .45F * light));
        SceneDraw.texture(g, WATER, 0, 0, width, height, 0, sink / 1.42F, 1, (sink + 1) / 1.42F, shade);
        float surface = alpha * in * FirstZanpakutoTimeline.clamp((56 - FirstZanpakutoTimeline.SLIT_END - t) / 8F);
        if (surface > 0) {
            float top = -sink * 270 * height / 792F;
            SceneDraw.texture(g, SURFACE, 0, top, width, top + 72F * height / 792, 0, 0, 1, 1, argb(surface, 0xFFFFFF));
        }

        var pose = new SceneAvatar.Pose(FirstZanpakutoTimeline.key(p, -6, -15, -24), -24,
                FirstZanpakutoTimeline.key(p, -28, -66, -94), -FirstZanpakutoTimeline.key(p, 22, 26, 30),
                FirstZanpakutoTimeline.key(p, -44, -86, -112), FirstZanpakutoTimeline.key(p, 16, 20, 24),
                FirstZanpakutoTimeline.key(p, -10, -31, -46), -FirstZanpakutoTimeline.key(p, 5, 7, 9),
                FirstZanpakutoTimeline.key(p, -3, -19, -31), FirstZanpakutoTimeline.key(p, 4, 5, 6), true);
        // Lay the body on its back, head to the left; the camera sits a little towards the face and above.
        Matrix3f view = new Matrix3f().rotationX(rad(21)).rotateY(rad(-15))
                .rotateX(rad(FirstZanpakutoTimeline.key(p, -3, 3, -2)))
                .rotateZ(rad(-FirstZanpakutoTimeline.key(p, 6, 13, 19)))
                .mul(new Matrix3f(0, 0, -1, -1, 0, 0, 0, 1, 0));
        float hips = height / 2F + (FirstZanpakutoTimeline.key(p, 300, 392, 470) - 396) * unit;
        SceneAvatar body = new SceneAvatar(player(), pose, view, width / 2F, hips, 15 * unit);
        body.glow(g, 16 * unit, 5 * unit, 0x7CE4FF, (.45F + .35F * light) * alpha * in);
        float tint = .62F + .38F * light;
        body.draw(g, LIGHT, new float[]{.93F * tint, 1.05F * tint, 1.13F * tint},
                new float[]{.59F * tint, .67F * tint, .72F * tint}, alpha * in);

        bubbles(g, body, unit, t, alpha * in);
        FirstZanpakutoSceneScreen.vignette(g, width, height, .45F * alpha);
        float out = FirstZanpakutoTimeline.clamp((t - (length - 4)) / 4F);
        if (out > 0) g.fill(0, 0, width, height, argb(out * alpha, DARK_WATER));
    }

    /** 34 bubbles from the mouth and 26 from the clothes, hollow squares rising straight with a slight zigzag. */
    private static void bubbles(GuiGraphics g, SceneAvatar body, float unit, float t, float alpha) {
        float wide = body.maxX - body.minX, tall = body.maxY - body.minY;
        Matrix4f m = g.pose().last().pose();
        BufferBuilder batch = SceneDraw.beginRects(); // All sixty in one draw.
        for (int q = 0; q < 60; q++) {
            boolean mouth = q < 34;
            float r = noise(q), speed = .018F + .022F * noise(q + 60);
            float rise = (noise(q + 120) + t * speed) % 1;
            float x, y, size, strength;
            if (mouth) {
                x = body.minX + wide * .14F + ((float) Math.sin(rise * 9 + q % 3) * 14 * (1 + 2 * rise)
                        + (r * 19 - 9) * (1 + 2.4F * rise)) * unit;
                y = body.minY + 20 * unit - rise * (body.minY + 10 * unit);
                size = (1 + (int) (noise(q + 180) * (rise < .4F ? 3 : 5))) * 3 * unit;
                strength = .88F;
            } else {
                x = body.minX + wide * (.25F + .7F * r) + (float) Math.sin(rise * 8 + q) * 7 * unit;
                y = body.minY + tall * .45F - rise * (body.minY + tall * .4F);
                size = (1 + (int) (noise(q + 180) * 3)) * 3 * unit;
                strength = .66F;
            }
            int color = argb(alpha * strength, 0xD8F8FF);
            square(batch, m, x, y, size, 2 * unit, color);
            if (size > 9 * unit) {
                float dot = 3 * unit;
                SceneDraw.rect(batch, m, x + dot, y + dot, x + dot * 2, y + dot * 2, color);
            }
        }
        SceneDraw.endRects();
    }

    private static void square(BufferBuilder b, Matrix4f m, float x, float y, float size, float line, int color) {
        SceneDraw.rect(b, m, x, y, x + size + line, y + line, color);
        SceneDraw.rect(b, m, x, y + size, x + size + line, y + size + line, color);
        SceneDraw.rect(b, m, x, y + line, x + line, y + size, color);
        SceneDraw.rect(b, m, x + size, y + line, x + size + line, y + size, color);
    }

    /** {name index in {@link ZanpakutoCard#ALL}, x, base y, scale}, far to near. */
    private static final float[][] STANDING = {
            {2, 1016, 500, 7}, {4, 128, 530, 8.5F}, {3, 1160, 530, 8.5F}, {0, 392, 580, 11.5F}, {1, 868, 580, 11.5F}};

    /** Ticks 92-124 (t from 0 to 32): standing in the water, back to us, the five swords waiting. */
    static void arrival(GuiGraphics g, int width, int height, float t, float alpha) {
        float unit = Math.min(width / 1260F, height / 792F), left = width / 2F - 630 * unit, top = height / 2F - 396 * unit;
        g.fill(0, 0, width, height, argb(alpha, DARK_WATER));
        float in = alpha * FirstZanpakutoTimeline.clamp(t / 6F);
        cover(g, width, height, ARRIVAL, in);
        float swell = 1 + .05F * (float) Math.sin(t * .25F);
        for (float[] place : STANDING) {
            ZanpakutoCard card = ZanpakutoCard.ALL.get((int) place[0]);
            boolean on = card.available();
            float k = place[3] / 17 * unit, w = card.swordWidth() * k;
            // Only the upper part shows: the blade is in the water.
            float shown = Math.min(1, 289 / card.swordHeight()), h = card.swordHeight() * shown * k;
            float x = left + place[1] * unit, y = top + place[2] * unit;
            float x0 = x - w * .55F, y0 = y - h;
            SceneDraw.silhouette(g, card.sword(), x0, y0, x0 + w, y, 0, 0, 1, shown, (on ? 18 : 10) * unit, card.color(),
                    (on ? 1.6F : .9F) * in);
            int color = argb(in, on ? 0xFFFFFF : grey(.62F));
            SceneDraw.texture(g, card.sword(), x0, y0, x0 + w, y, 0, 0, 1, shown, color);
            int water = on ? 0x8595A8 : 0x55657C;
            SceneDraw.texture(g, card.sword(), x0, y, x0 + w, y + h / 2, 0, shown, 1, 0,
                    argb(in * .6F, water), argb(0, water));
            SceneDraw.ripples(g, x + 8 * unit * place[3] / 11.5F, y, (on ? 26 : 16) * unit * swell, 2, 3 * unit, card.color(), in);
        }
        var pose = new SceneAvatar.Pose(0, 0, 4, -7, 4, 7, 0, -1, 0, 1, true);
        Matrix3f view = new Matrix3f().rotationX(rad(6)).rotateY(rad(180));
        float x = left + 630 * unit;
        SceneDraw.ripples(g, x, top + 682 * unit, 64 * unit * swell, 4, 3 * unit, 0xD8F8FF, in);
        SceneAvatar body = new SceneAvatar(player(), pose, view, x, top + (688 - 12 * 8.6F) * unit, 8.6F * unit);
        body.glow(g, 9 * unit, 0, 0xBFEFFF, .8F * in);
        float[] tint = {.82F, .82F, .84F};
        body.draw(g, LIGHT, tint, tint, in);
        FirstZanpakutoSceneScreen.vignette(g, width, height, .4F * alpha);
    }

    /** {card index, center x, height, dim}, ends first so the middle one stays in front. */
    private static final float[][] RISING = {
            {3, 92, 276, .55F}, {2, 1168, 276, .55F}, {4, 319, 372, .3F}, {1, 941, 372, .3F}, {0, 630, 486, 0}};

    /** Ticks 124-144 (t from 0 to 20): the five cards come up out of the water into the carousel's places. */
    static void cards(GuiGraphics g, int width, int height, float t, float alpha) {
        float unit = Math.min(width / 1260F, height / 792F), left = width / 2F - 630 * unit, top = height / 2F - 396 * unit;
        g.fill(0, 0, width, height, argb(alpha, DARK_WATER));
        float in = FirstZanpakutoTimeline.clamp(t / 4F);
        if (in < 1) cover(g, width, height, ARRIVAL, alpha);
        cover(g, width, height, CARD_WATER, alpha * in);
        float rise = FirstZanpakutoTimeline.cardRise(t + FirstZanpakutoTimeline.ARRIVAL_END);
        for (float[] place : RISING) {
            ZanpakutoCard card = ZanpakutoCard.ALL.get((int) place[0]);
            float h = place[2], w = h * ZanpakutoCard.WIDTH / ZanpakutoCard.HEIGHT, x = left + place[1] * unit;
            float y = 372 - h / 2 + 150 * (1 - rise);
            float water = 640 - (h > 400 ? 0 : h > 300 ? 20 : 40);
            float base = Math.min(water, y + h);
            SceneDraw.ripples(g, x, top + (base + 4) * unit, w * .42F * unit, 2, 3 * unit, card.color(), alpha);
            card.draw(g, x, top + y * unit, h * unit, place[3], alpha, top + base * unit);
            SceneDraw.bar(g, x - w * unit / 2, top + (base - 3) * unit, x + w * unit / 2, top + (base + 2) * unit,
                    12 * unit, card.color(), alpha * (1 - .7F * rise));
        }
    }

    private static AbstractClientPlayer player() { return Minecraft.getInstance().player; }

    /** A 420x264 background covering the screen without losing its shape. */
    private static void cover(GuiGraphics g, int width, int height, ResourceLocation texture, float alpha) {
        float scale = Math.max(width / 420F, height / 264F), w = 420 * scale, h = 264 * scale;
        float x = (width - w) / 2, y = (height - h) / 2;
        SceneDraw.texture(g, texture, x, y, x + w, y + h, 0, 0, 1, 1, argb(alpha, 0xFFFFFF));
    }

    /** Fixed pseudo-random value in 0..1 for bubble {@code i}. */
    private static float noise(int i) {
        float v = (float) Math.sin(i * 12.9898F) * 43758.547F;
        return v - (float) Math.floor(v);
    }

    private static float rad(float degrees) { return (float) Math.toRadians(degrees); }

    private static int grey(float v) { int c = (int) (FirstZanpakutoTimeline.clamp(v) * 255); return c << 16 | c << 8 | c; }

    private static int argb(float alpha, int rgb) { return (int) (FirstZanpakutoTimeline.clamp(alpha) * 255) << 24 | rgb; }
}
