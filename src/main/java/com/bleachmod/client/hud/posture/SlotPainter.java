package com.bleachmod.client.hud.posture;

import com.bleachmod.Reference;
import com.bleachmod.common.posture.SlotStatus;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Pixel drawing of the bar: slot, key plate, medal and background, in GUI pixels. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class SlotPainter {
    private static final ResourceLocation LOCK = Reference.id("textures/gui/forms/lock.png");
    private static final int GOLD = 0xFFFFD65A, RED = 0xFFFF503C;

    /** Null fields: the icon file does not exist. */
    private record Icon(@Nullable ResourceLocation color, @Nullable ResourceLocation gray, @Nullable ResourceLocation blue) { }

    private static final Map<ResourceLocation, Icon> ICONS = new HashMap<>();

    private SlotPainter() { }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            var textures = Minecraft.getInstance().getTextureManager();
            for (Icon icon : ICONS.values()) {
                if (icon.gray() != null) textures.release(icon.gray());
                if (icon.blue() != null) textures.release(icon.blue());
            }
            ICONS.clear();
        });
    }

    private static Icon load(ResourceLocation path) {
        var mc = Minecraft.getInstance();
        var resource = mc.getResourceManager().getResource(path);
        if (resource.isEmpty()) return new Icon(null, null, null);
        try (var stream = resource.get().open(); NativeImage source = NativeImage.read(stream)) {
            return new Icon(path, variant(source, path, false), variant(source, path, true));
        } catch (java.io.IOException e) {
            return new Icon(null, null, null);
        }
    }

    /** A gray copy, or one washed towards blue for "no energy". NativeImage pixels are ABGR. */
    private static ResourceLocation variant(NativeImage source, ResourceLocation path, boolean blue) {
        NativeImage out = new NativeImage(source.getWidth(), source.getHeight(), true);
        for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++) {
            int pixel = source.getPixelRGBA(x, y);
            int a = pixel >>> 24, b = pixel >> 16 & 255, g = pixel >> 8 & 255, r = pixel & 255;
            if (blue) {
                r = (int) (r * .45F + 30 * .55F);
                g = (int) (g * .45F + 60 * .55F);
                b = (int) (b * .45F + 150 * .55F);
            } else {
                r = g = b = (r * 3 + g * 6 + b) / 10;
            }
            out.setPixelRGBA(x, y, a << 24 | b << 16 | g << 8 | r);
        }
        var id = Reference.id((blue ? "posture_blue/" : "posture_gray/") + path.getPath());
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(out));
        return id;
    }

    static int argb(int alpha, int rgb) {
        return alpha << 24 | rgb;
    }

    private static int shade(int rgb, float factor) {
        return argb(255, (int) ((rgb >> 16 & 255) * factor) << 16 | (int) ((rgb >> 8 & 255) * factor) << 8
                | (int) ((rgb & 255) * factor));
    }

    static void octagon(GuiGraphics g, int x, int y, int size, int cut, int color) {
        for (int row = 0; row < size; row++) {
            int inset = Math.max(0, Math.max(cut - row, cut - (size - 1 - row)));
            g.fill(x + inset, y + row, x + size - inset, y + row + 1, color);
        }
    }

    static void centered(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x - font.width(text) / 2, y, color, shadow);
    }

    /**
     * (x, y) is the top left of the 28 px frame.
     * flash: 0..1 glow when a cooldown ends. squash: horizontal width while flipping.
     */
    static void slot(GuiGraphics g, Font font, int x, int y, SlotState slot, int number, Component key,
                     boolean refused, float flash, float squash) {
        var pose = g.pose();
        pose.pushPose();
        if (squash < 1) {
            pose.translate(x + 14, 0, 0);
            pose.scale(squash, 1, 1);
            pose.translate(-(x + 14), 0, 0);
        }
        var state = slot.state();
        var theme = state == SlotStatus.State.LOCKED || state == SlotStatus.State.EMPTY ? SlotState.Theme.GREY : slot.theme();
        boolean window = state == SlotStatus.State.CONTINUATION;
        if (window || state == SlotStatus.State.IN_USE) {
            int halo = window ? 0xFFD65A : theme.light;
            octagon(g, x - 2, y - 2, 32, 6, argb(70, halo));
            octagon(g, x - 1, y - 1, 30, 6, argb(140, halo));
        }
        octagon(g, x, y, 28, 5, 0xFF060A12);
        octagon(g, x + 1, y + 1, 26, 4, refused ? RED : window ? GOLD : argb(255, theme.color));
        octagon(g, x + 3, y + 3, 22, 3, 0xFF0A0E18);
        for (int r = 0; r < 11; r++) g.fill(x + 4, y + 4 + r * 2, x + 24, y + 6 + r * 2, shade(theme.dark, .35F + .065F * r));
        if (state != SlotStatus.State.EMPTY && slot.icon() != null) icon(g, font, x + 5, y + 5, slot, number);
        switch (state) {
            case COOLDOWN -> {
                int h = Math.round(20 * slot.fraction());
                g.fill(x + 4, y + 4, x + 24, y + 4 + h, 0x96040810);
                g.fill(x + 4, y + 4 + h, x + 24, y + 5 + h, argb(255, theme.light));
            }
            case NO_ENERGY -> {
                g.fill(x + 5, y + 21, x + 23, y + 24, 0xFF080E22);
                g.fill(x + 5, y + 21, x + 5 + Math.round(18 * slot.fraction()), y + 24, 0xFF4696FF);
            }
            case LOCKED -> {
                RenderSystem.enableBlend();
                g.blit(LOCK, x + 9, y + 7, 10, 12, 0, 0, 30, 36, 30, 36);
            }
            case BUY -> {
                for (int r = -6; r <= 6; r++) {
                    int half = 6 - Math.abs(r);
                    g.fill(x + 21 - half, y + 7 + r, x + 22 + half, y + 8 + r, 0xFF82E896);
                    if (half > 0) g.fill(x + 22 - half, y + 7 + r, x + 21 + half, y + 8 + r, 0xFF143C1E);
                }
                g.fill(x + 21, y + 4, x + 22, y + 11, 0xFFC8FFD2);
                g.fill(x + 18, y + 7, x + 25, y + 8, 0xFFC8FFD2);
            }
            case EMPTY -> g.fill(x + 10, y + 14, x + 19, y + 15, 0xFF5A626E);
            case BUSY -> {
                for (int i = 0; i < 3; i++) g.fill(x + 8 + i * 5, y + 13, x + 11 + i * 5, y + 16, 0xFFDCE2EC);
            }
            default -> { }
        }
        // Text and overlays sit above the icon.
        pose.translate(0, 0, 10);
        if (state == SlotStatus.State.COOLDOWN && slot.label() != null)
            centered(g, font, slot.label(), x + 14, y + 10, 0xFFFFFFFF, true);
        else if (slot.label() != null && state != SlotStatus.State.EMPTY && state != SlotStatus.State.LOCKED) {
            int w = Math.max(9, font.width(slot.label()) + 2);
            g.fill(x + 27 - w, y + 1, x + 27, y + 11, 0xFF140E08);
            g.drawString(font, slot.label(), x + 28 - w, y + 2, 0xFFFFF0BE, false);
        }
        if (flash > 0) octagon(g, x + 3, y + 3, 22, 3, argb((int) (150 * Math.min(1, flash)), 0xFFFFFF));
        plate(g, font, x + 14, y + 24, key, theme,
                state == SlotStatus.State.LOCKED || state == SlotStatus.State.EMPTY);
        pose.popPose();
    }

    private static void plate(GuiGraphics g, Font font, int cx, int y, Component key, SlotState.Theme theme, boolean dim) {
        String text = font.plainSubstrByWidth(key.getString(), 26);
        int w = Math.max(9, font.width(text) + 4), left = cx - w / 2;
        g.fill(left, y, left + w + 1, y + 11, 0xFF060A12);
        g.fill(left + 1, y + 1, left + w, y + 10, shade(theme.color, .5F));
        centered(g, font, text, cx + 1, y + 2, dim ? 0xFFA0A6B0 : 0xFFFFFFFF, false);
    }

    private static void icon(GuiGraphics g, Font font, int x, int y, SlotState slot, int number) {
        var icon = ICONS.computeIfAbsent(slot.icon(), SlotPainter::load);
        var state = slot.state();
        if (icon.color() == null) {
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + 9, y + 2, 0);
            pose.scale(2, 2, 1);
            boolean dim = state != SlotStatus.State.READY && state != SlotStatus.State.IN_USE
                    && state != SlotStatus.State.CONTINUATION;
            centered(g, font, Integer.toString(number), 0, 0, dim ? 0xFF6A7080 : 0xFFFFFFFF, true);
            pose.popPose();
            return;
        }
        ResourceLocation texture = switch (state) {
            case LOCKED, BUY, COOLDOWN, BUSY -> icon.gray();
            case NO_ENERGY -> icon.blue();
            default -> icon.color();
        };
        float light = state == SlotStatus.State.LOCKED ? .42F
                : state == SlotStatus.State.COOLDOWN || state == SlotStatus.State.BUSY || state == SlotStatus.State.BUY ? .62F : 1;
        RenderSystem.enableBlend();
        float[] base = RenderSystem.getShaderColor().clone();
        g.setColor(light * base[0], light * base[1], light * base[2], base[3]);
        g.blit(texture, x, y, 0, 0, 18, 18, 18, 18);
        g.setColor(base[0], base[1], base[2], base[3]);
    }

    /** Frame 2 of the four-frame strip (active), without the name plate. Returns the drawn width. */
    static int medalWidth(String form, int height) {
        int[] size = medalSize(form);
        return Math.round(size[0] * height / (float) size[1]);
    }

    /** Cropped art {width, height, texture height}. */
    private static int[] medalSize(String form) {
        return switch (form) {
            case "shikai" -> new int[]{176, 127, 172};
            case "bankai" -> new int[]{173, 125, 169};
            default -> new int[]{176, 159, 215};
        };
    }

    static void medal(GuiGraphics g, String form, int x, int y, int height) {
        int[] size = medalSize(form);
        var texture = Reference.id("textures/gui/forms/medal_" + form + ".png");
        var loaded = Minecraft.getInstance().getTextureManager().getTexture(texture);
        RenderSystem.enableBlend();
        // Smooth only for this downscale: the form wheel shares the texture.
        loaded.setFilter(true, false);
        g.blit(texture, x, y, medalWidth(form, height), height, 352, 0, size[0], size[1], 704, size[2]);
        loaded.setFilter(false, false);
    }
}
