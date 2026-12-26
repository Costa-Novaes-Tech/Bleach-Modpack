package com.bleachmod.client.flow;

import com.bleachmod.common.visual.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Look of one kind of flow, and which choreography it uses. The renderer is the same for all of them. */
public abstract class FlowStyle {
    static final int TONES = 128;
    /** Up to here the body is head: lifted sprites, no shading. */
    public static final float HEAD = .19F;
    final RenderType solid, glow; final float[] profile = new float[TONES + 1], r = new float[TONES + 1], g = new float[TONES + 1], b = new float[TONES + 1]; final float shadeR, shadeG, shadeB, glowG, glowB;

    /**
     * @param solid 256x128 atlas: four 16x16 pieces on row 0 pointing up, the same pieces lifted for the head on row 16, tiling core on row 32 (64 high) and lifted core on row 96
     * @param glow 128x32 additive atlas: soft strip on column 0 (48 wide), cut on 52 (8 wide), round halo on 64 (32 wide)
     * @param stops places along the body, from 0 at the head to 1 at the tail, of each color
     * @param shade color of a piece turned away from the light
     * @param halo tint of the additive light
     */
    protected FlowStyle(ResourceLocation solid, ResourceLocation glow, double[] stops, int[] colors, int shade, int halo) {
        this.solid = RenderType.entityCutoutNoCull(solid); this.glow = RenderType.eyes(glow);
        shadeR = (shade >> 16 & 255) / 255F; shadeG = (shade >> 8 & 255) / 255F; shadeB = (shade & 255) / 255F; glowG = (halo >> 8 & 255) / (float) (halo >> 16 & 255); glowB = (halo & 255) / (float) (halo >> 16 & 255);
        for (int i = 0; i <= TONES; i++) {
            double u = i / (double) TONES; profile[i] = (float) shape(u); int k = 0; while (k < stops.length - 2 && u > stops[k + 1]) k++; double f = (u - stops[k]) / (stops[k + 1] - stops[k]);
            r[i] = mix(colors[k] >> 16, colors[k + 1] >> 16, f); g[i] = mix(colors[k] >> 8, colors[k + 1] >> 8, f); b[i] = mix(colors[k], colors[k + 1], f);
        }
    }
    /** Thickness along the body: pointed head, thick shoulder, full middle, long thin tail. */
    protected double shape(double u) {
        if (u <= 0 || u >= 1) return 0;
        return u < .2 ? Math.pow(Math.sin(u / .2 * Math.PI / 2), 1.25) : u < .42 ? 1 - .14 * smooth((u - .2) / .22) : .86 * Math.pow(1 - (u - .42) / .58, 1.25);
    }
    /** Adds the bodies and their knots. A head has to be on the target at every hit of the timeline. */
    protected abstract void plan(FlowTimeline flow, FlowStage stage);
    /** Which body lands this hit. */
    protected abstract int striker(FlowTimeline flow, int hit);

    private static float mix(int a, int b, double f) { return (float) (((a & 255) * (1 - f) + (b & 255) * f) / 255); }
    protected static double smooth(double t) { t = t < 0 ? 0 : t > 1 ? 1 : t; return t * t * (3 - 2 * t); }
}
