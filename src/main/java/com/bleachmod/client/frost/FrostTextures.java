package com.bleachmod.client.frost;

import com.bleachmod.Reference;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Our own frost, as in the approved drawing: each texel has a place in the order in which it turns white, folds, upper edges and
 * hems first, in patches. The {@link #LEVELS} amounts stand one under the other in one picture, so each face of a body can have its
 * own amount in a single draw, with a plain entity render type that any shader pack knows.
 */
final class FrostTextures {
    static final int LEVELS = 16, WIDE = 0, SLIM = 1, ANY = 2, /** The arm seen from inside. */ SLEEVE_WIDE = 3, SLEEVE_SLIM = 4, SIZE = 64;
    /** The amount of the last level: the share of a face that is white, about. */
    static final float MOST = .72F;
    private static final int PALE = 0xFBFDFF, BODY = 0xD5E6F2, SHADE = 0x93B0C6;
    /** How deep the darker border of a patch goes into it. */
    private static final float RIM = .05F;
    private static final ResourceLocation[] MADE = new ResourceLocation[5];

    private FrostTextures() { }

    static int level(float amount) { return Math.max(0, Math.min(LEVELS, Math.round(amount / MOST * LEVELS))); }

    static ResourceLocation get(int kind) {
        if (MADE[kind] != null) return MADE[kind];
        float[] order = kind == ANY ? tile() : kind >= SLEEVE_WIDE ? sleeve(kind == SLEEVE_SLIM ? 3 : 4) : skin(kind == SLIM ? 3 : 4);
        var image = new NativeImage(SIZE, SIZE * LEVELS, true);
        for (int level = 1; level <= LEVELS; level++) for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            float cut = MOST * level / LEVELS, at = order[y * SIZE + x];
            int color = at > cut - RIM ? SHADE : at > cut - RIM * 2.4F || noise(x, y, 3, 77) > .68F ? BODY : PALE;
            image.setPixelRGBA(x, (level - 1) * SIZE + y, at > cut ? 0 : 0xFF000000 | (color & 0xFF) << 16 | color & 0xFF00 | color >> 16); // ABGR
        }
        var id = Reference.id("dynamic/frost_" + kind);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        return MADE[kind] = id;
    }

    /** When the texel {@code x, y} of a face {@code w} by {@code h} turns white, 0 to 1; y goes down. */
    private static float side(int x, int y, int w, int h, int seed) {
        float top = Math.min(1, y / (h * .55F)), hem = Math.min(1, (h - 1 - y) / (h * .22F)), edge = Math.min(1, Math.min(x, w - 1 - x) / (w * .22F));
        return Math.min(1, patches(x, y, seed) * .72F + .3F * top * (.45F + .55F * hem) + .07F * edge);
    }
    private static float patches(int x, int y, int seed) { return .52F * noise(x, y, 5, seed) + .26F * noise(x, y, 2.3F, seed + 3) + .1F * random(x, y, seed); }

    /** The first layer of a 64x64 skin. The second one is drawn over nothing on many skins, so it gets no frost of its own. */
    private static float[] skin(int arm) {
        float[] s = new float[SIZE * SIZE];
        java.util.Arrays.fill(s, 9);
        int[][] boxes = {{0, 0, 8, 8, 8}, {16, 16, 8, 12, 4}, {40, 16, arm, 12, 4}, {32, 48, arm, 12, 4}, {0, 16, 4, 12, 4}, {16, 48, 4, 12, 4}}; // u, v, width, height, depth
        for (int b = 0; b < boxes.length; b++) {
            int u = boxes[b][0], v = boxes[b][1], w = boxes[b][2], h = boxes[b][3], d = boxes[b][4], from = u;
            for (int j = 0; j < d; j++) for (int i = 0; i < w; i++) {
                s[(v + j) * SIZE + u + d + i] = patches(i, j, b * 7 + 4) * .55F;
                s[(v + j) * SIZE + u + d + w + i] = .75F + patches(i, j, b * 7 + 5) * .3F;
            }
            for (int f = 0; f < 4; f++) {
                int wide = f % 2 == 0 ? d : w;
                for (int j = 0; j < h; j++) for (int i = 0; i < wide; i++)
                    s[(v + d + j) * SIZE + from + i] = side(i, j, wide, h, b * 7 + f) + (b == 2 || b == 3 ? Math.max(0, j - 8) * .12F : 0); // the hand stays bare
                from += wide;
            }
        }
        return s;
    }

    /** The two arms of a skin, from the hand up: it goes back to the hand as the time goes. */
    private static float[] sleeve(int arm) {
        float[] s = new float[SIZE * SIZE];
        java.util.Arrays.fill(s, 9);
        for (int side = 0; side < 2; side++) {
            int u = side == 0 ? 40 : 32, v = side == 0 ? 16 : 48;
            for (int j = 0; j < 16; j++) for (int i = 0; i < 8 + 2 * arm; i++) if (j >= 4 || i >= 4 && i < 4 + 2 * arm)
                s[(v + j) * SIZE + u + i] = j < 4 ? i < 4 + arm ? .8F : patches(i, j, 21) * .2F : patches(i, j - 4, 22 + side) * .34F + .50F * Math.max(0, 10.5F - (j - 4)) / 7;
        }
        return s;
    }

    /** For any other creature: u goes round and repeats, v is how far below the upper edge of the face. */
    private static float[] tile() {
        float[] s = new float[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            float n = .52F * lattice(x / 5.333F, y / 5.333F, 1, 12) + .26F * lattice(x / 2.286F, y / 2.286F, 2, 28) + .1F * random(x, y, 3);
            s[y * SIZE + x] = Math.min(1, n * .72F + .3F * Math.min(1, y / 7F));
        }
        return s;
    }

    private static float noise(float x, float y, float cell, int seed) { return lattice(x / cell, y / cell, seed, 0); }
    /** Value noise; with {@code period} above 0 it repeats along x. */
    private static float lattice(float x, float y, int seed, int period) {
        int i = (int) x, j = (int) y, next = period > 0 ? (i + 1) % period : i + 1;
        float u = smooth(x - i), v = smooth(y - j);
        return (random(i, j, seed) * (1 - u) + random(next, j, seed) * u) * (1 - v) + (random(i, j + 1, seed) * (1 - u) + random(next, j + 1, seed) * u) * v;
    }
    private static float random(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }
    private static float smooth(float t) { return t * t * (3 - 2 * t); }
}
