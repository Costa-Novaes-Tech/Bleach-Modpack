package com.bleachmod.client.appearance;

import com.bleachmod.BleachMod;
import com.bleachmod.Reference;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bakes a look into one 128x128 player texture: body base, outfit, eyes, mouth and hair, with the
 * tintable layers multiplied by the chosen colors. Built once per distinct look, so drawing the player
 * costs the same as a vanilla skin. Runs on the render thread only.
 */
public final class SkinCompositor {
    public static final int SIZE = 128;
    /** Draw order, bottom to top; hair last so the fringe covers the forehead. */
    private static final String[] ORDER = {"base", "outfit", "eyes", "mouth", "hair"};
    private static final int MAX_TEXTURES = 64;
    private static final Map<String, ResourceLocation> TEXTURES = new LinkedHashMap<>(16, .75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
            if (size() <= MAX_TEXTURES) return false;
            Minecraft.getInstance().getTextureManager().release(eldest.getValue());
            return true;
        }
    };
    /** Decoded layer images; null marks a missing texture so it is not retried every frame. */
    private static final Map<String, NativeImage> LAYERS = new HashMap<>();
    private static int nextId;

    private SkinCompositor() { }

    public static ResourceLocation texture(AppearanceData look) {
        String key = look.textureKey();
        ResourceLocation id = TEXTURES.get(key);
        if (id != null) return id;
        NativeImage image = compose(look);
        id = Reference.id("appearance_skin/" + Integer.toHexString(nextId++));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        TEXTURES.put(key, id);
        return id;
    }

    private static NativeImage compose(AppearanceData look) {
        NativeImage out = new NativeImage(SIZE, SIZE, true);
        AppearanceCatalog catalog = AppearanceCatalog.get();
        for (String category : ORDER) {
            catalog.piece(look.piece(category)).ifPresent(piece -> {
                boolean recolorBakedHair = "hair".equals(category) && look.hairColor() >= 0;
                for (AppearanceCatalog.Layer layer : piece.layers()) {
                    NativeImage src = layer(layer.texture());
                    if (src == null) continue;
                    int t = tint(layer.tint(), look, piece.defaultColor());
                    if (t < 0 && recolorBakedHair && "none".equals(layer.tint())) {
                        drawRecoloredHair(out, src, piece.defaultColor(), look.hairColor());
                    } else {
                        draw(out, src, t);
                    }
                }
            });
        }
        return out;
    }

    /** 0xRRGGBB multiplier for a layer, or -1 when the layer keeps its own colors. */
    public static int tint(String channel, AppearanceData look, int pieceDefault) {
        return switch (channel) {
            case "skin" -> look.skinColor();
            case "hair" -> look.hairColor() < 0 ? pieceDefault : look.hairColor();
            case "eye" -> look.eyeColor() < 0 ? pieceDefault : look.eyeColor();
            default -> -1;
        };
    }

    private static void draw(NativeImage out, NativeImage src, int tint) {
        int w = src.getWidth(), h = src.getHeight();
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int abgr = src.getPixelRGBA(x * w / SIZE, y * h / SIZE);
            if ((abgr >>> 24) == 0) continue;
            out.setPixelRGBA(x, y, blend(out.getPixelRGBA(x, y), abgr, tint));
        }
    }

    /**
     * Recolors baked hair pixels in "tint=none" layers of hair pieces (e.g. Ichigo's secondary orange hair
     * highlights) when the player explicitly chooses a custom hair color, while preserving non-hair headwear
     * (like Urahara's green-and-white hat) whose hue differs strongly from the piece's default hair color.
     */
    private static void drawRecoloredHair(NativeImage out, NativeImage src, int pieceDefaultRgb, int customHairRgb) {
        int w = src.getWidth(), h = src.getHeight();
        float dr = (pieceDefaultRgb >> 16 & 255) / 255.0F;
        float dg = (pieceDefaultRgb >> 8 & 255) / 255.0F;
        float db = (pieceDefaultRgb & 255) / 255.0F;
        float dLen = (float) Math.sqrt(dr * dr + dg * dg + db * db);
        boolean hasRefColor = pieceDefaultRgb != 0xFFFFFF && dLen > 0.12F;
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int abgr = src.getPixelRGBA(x * w / SIZE, y * h / SIZE);
            int sa = abgr >>> 24;
            if (sa == 0) continue;
            int sr = abgr & 255, sg = abgr >> 8 & 255, sb = abgr >> 16 & 255;
            if (matchesHairPalette(sr, sg, sb, dr, dg, db, dLen, hasRefColor)) {
                // Convert matching baked hair shade to luminance grayscale so tinting produces clean shading
                int lum = Math.min(255, (int) (sr * 0.30F + sg * 0.59F + sb * 0.11F + 48.0F));
                int grayAbgr = (sa << 24) | (lum << 16) | (lum << 8) | lum;
                out.setPixelRGBA(x, y, blend(out.getPixelRGBA(x, y), grayAbgr, customHairRgb));
            } else {
                out.setPixelRGBA(x, y, blend(out.getPixelRGBA(x, y), abgr, -1));
            }
        }
    }

    private static boolean matchesHairPalette(int r, int g, int b, float dr, float dg, float db, float dLen, boolean hasRef) {
        if (!hasRef) return true;
        float fr = r / 255.0F, fg = g / 255.0F, fb = b / 255.0F;
        float len = (float) Math.sqrt(fr * fr + fg * fg + fb * fb);
        if (len < 0.08F) return true; // Dark shading creases inside hair
        float cosSim = (fr * dr + fg * dg + fb * db) / (len * dLen);
        return cosSim >= 0.87F;
    }

    /** Source-over of a (tinted) ABGR pixel onto an ABGR pixel. */
    public static int blend(int dst, int src, int tint) {
        int sa = src >>> 24, sb = src >> 16 & 255, sg = src >> 8 & 255, sr = src & 255;
        if (tint >= 0) { sr = sr * (tint >> 16 & 255) / 255; sg = sg * (tint >> 8 & 255) / 255; sb = sb * (tint & 255) / 255; }
        if (sa == 255) return 0xFF000000 | sb << 16 | sg << 8 | sr;
        int da = dst >>> 24, db = dst >> 16 & 255, dg = dst >> 8 & 255, dr = dst & 255;
        int oa = sa + da * (255 - sa) / 255;
        if (oa == 0) return 0;
        int r = (sr * sa + dr * da * (255 - sa) / 255) / oa, g = (sg * sa + dg * da * (255 - sa) / 255) / oa, b = (sb * sa + db * da * (255 - sa) / 255) / oa;
        return oa << 24 | b << 16 | g << 8 | r;
    }

    private static NativeImage layer(String texture) {
        if (LAYERS.containsKey(texture)) return LAYERS.get(texture);
        NativeImage image = null;
        try {
            var resource = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(texture));
            if (resource.isPresent()) try (InputStream in = resource.get().open()) { image = NativeImage.read(in); }
            else BleachMod.LOGGER.warn("Missing appearance layer {}", texture);
        } catch (Exception e) {
            BleachMod.LOGGER.warn("Unreadable appearance layer {}", texture, e);
        }
        LAYERS.put(texture, image);
        return image;
    }

    /** Releases every baked texture and decoded layer; called on world leave and resource reload. */
    public static void clear() {
        TEXTURES.values().forEach(id -> Minecraft.getInstance().getTextureManager().release(id));
        TEXTURES.clear();
        LAYERS.values().forEach(image -> { if (image != null) image.close(); });
        LAYERS.clear();
    }
}
