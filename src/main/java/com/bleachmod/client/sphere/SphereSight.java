package com.bleachmod.client.sphere;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The barrier from inside, by the angle from the sight: nothing above 30% within 14 degrees of the crosshair. Drawn
 * before the hands, one block ahead of the eyes.
 */
final class SphereSight {
    private static final ResourceLocation WEAK = Reference.id("textures/effect/reishukaku_weak.png");

    private SphereSight() {}

    static void render(SphereClient.Orb orb, float force, float night, float focal, float partial) {
        if (orb.burst > 0) burst(orb, night, partial);
        if (force <= 0) return;
        int state = orb.state(force);
        if (state < 0) weak(night);
        else if (state == 0) band(night, focal);
        else over(night * Math.min(1F, (orb.over + partial) / 6F), focal);
    }

    /** Point of the view at {@code angle} degrees from the sight, {@code around} degrees from the right. */
    private static Vector3f at(float angle, float around) {
        float t = (float) Math.tan(angle * Mth.DEG_TO_RAD), a = around * Mth.DEG_TO_RAD;
        return new Vector3f(Mth.cos(a) * t, Mth.sin(a) * t, -1);
    }

    private interface Alpha {
        float at(float angle, float around);
    }

    private static void band(BufferBuilder buffer, float[] angles, int sides, int color, Alpha alpha) {
        for (int ring = 0; ring + 1 < angles.length; ring++) for (int i = 0; i < sides; i++) {
            float a = 360F * i / sides, b = 360F * (i + 1) / sides, r0 = angles[ring], r1 = angles[ring + 1];
            SphereDraw.vertex(buffer, at(r0, a), color, alpha.at(r0, a));
            SphereDraw.vertex(buffer, at(r1, a), color, alpha.at(r1, a));
            SphereDraw.vertex(buffer, at(r1, b), color, alpha.at(r1, b));
            SphereDraw.vertex(buffer, at(r0, b), color, alpha.at(r0, b));
        }
    }

    private static void circle(BufferBuilder buffer, float angle, float half, float from, float to, int color, float alpha) {
        int steps = Math.max(1, Math.round((to - from) / 5F));
        for (int i = 0; i < steps; i++) {
            float a = Mth.lerp(i / (float) steps, from, to), b = Mth.lerp((i + 1) / (float) steps, from, to);
            SphereDraw.vertex(buffer, at(angle - half, a), color, alpha);
            SphereDraw.vertex(buffer, at(angle + half, a), color, alpha);
            SphereDraw.vertex(buffer, at(angle + half, b), color, alpha);
            SphereDraw.vertex(buffer, at(angle - half, b), color, alpha);
        }
    }

    private static void band(float night, float focal) {
        SphereDraw.state(false, false);
        var buffer = SphereDraw.quads();
        band(buffer, new float[]{0, 14, 22, 27, 32, 37, 42, 55, 70, 80}, 72, 0xBFD9FA,
                (angle, around) -> (.10F + .24F * Mth.clamp((angle - 22) / 20F, 0, 1)) * night);
        circle(buffer, 31.5F, .5F, 0, 360, 0xF6FBFF, .85F * night);
        circle(buffer, 32.6F, .5F, 0, 360, 0x8FB4E6, .6F * night);
        for (float[] shine : new float[][]{{112, 165}, {-66, -20}}) {
            for (int i = 0; i < 12; i++) {
                float a = Mth.lerp(i / 12F, shine[0], shine[1]), b = Mth.lerp((i + 1) / 12F, shine[0], shine[1]);
                float w0 = 1.7F * Mth.sqrt(1 - Math.abs(i / 6F - 1)), w1 = 1.7F * Mth.sqrt(1 - Math.abs((i + 1) / 6F - 1));
                SphereDraw.vertex(buffer, at(28 - w0, a), 0xFFFFFF, .55F * night);
                SphereDraw.vertex(buffer, at(28 + w0, a), 0xFFFFFF, .55F * night);
                SphereDraw.vertex(buffer, at(28 + w1, b), 0xFFFFFF, .55F * night);
                SphereDraw.vertex(buffer, at(28 - w1, b), 0xFFFFFF, .55F * night);
            }
        }
        SphereDraw.end();
        SphereDraw.restore();
    }

    private static float steps(float value) {
        return (float) Math.ceil(value * 4) / 4F;
    }

    private static float wobble(float around) {
        float a = around * Mth.DEG_TO_RAD;
        return 1.5F * Mth.sin(a * 7 + .6F) + .9F * Mth.sin(a * 17);
    }

    /** Flat cells, so the edge of the glare comes out stepped like the rest of the game. */
    private static void cells(BufferBuilder buffer, int color, Alpha alpha) {
        for (float r = 0; r < 70; r += 1.5F) for (int i = 0; i < 120; i++) {
            float a = 3F * i, value = alpha.at(r + .75F, a + 1.5F);
            if (value <= 0) continue;
            SphereDraw.vertex(buffer, at(r, a), color, value);
            SphereDraw.vertex(buffer, at(r + 1.5F, a), color, value);
            SphereDraw.vertex(buffer, at(r + 1.5F, a + 3), color, value);
            SphereDraw.vertex(buffer, at(r, a + 3), color, value);
        }
    }

    private static void over(float strength, float focal) {
        float flash = VisualComfort.flash();
        if (flash <= 0) {
            SphereDraw.state(false, false);
            var outline = SphereDraw.quads();
            circle(outline, 33, .35F, 0, 360, 0x5FE0F7, .9F * strength);
            SphereDraw.end();
            SphereDraw.restore();
            return;
        }
        float cap = flash >= 1 ? 1F : .35F;
        SphereDraw.state(false, false);
        var buffer = SphereDraw.quads();
        cells(buffer, 0xD9F7FF, (r, a) -> Math.min(cap, .26F + .3F * steps(Mth.clamp((r - 14) / 22F, 0, 1))) * strength);
        cells(buffer, 0x66E2F8, (r, a) -> Math.min(cap, .55F * steps(Mth.clamp((r - 28 - wobble(a)) / 7F, 0, 1))) * strength);
        cells(buffer, 0xF7FEFF, (r, a) -> Math.min(cap, .8F * steps(Mth.clamp((r - 33 - wobble(a)) / 6F, 0, 1))) * strength);
        // One screen pixel, one block ahead.
        float pixel = (float) Math.toDegrees(1 / focal);
        for (float crack : new float[]{.35F, 1F, 1.75F, 2.5F, 3.25F, 3.9F, 5.6F}) {
            for (int layer = 0; layer < 2; layer++) {
                Vector3f last = null;
                for (int j = 0; j < 5; j++) {
                    float turn = (float) Math.toDegrees(crack + (j % 2 == 0 ? 1 : -1) * .045F * (j > 0 ? 1 : 0));
                    Vector3f next = at(40 - j * 3.6F, turn);
                    if (last != null) line(buffer, last, next, (layer == 0 ? 2F : .6F) / focal, layer == 0 ? 0x1F6F96 : 0xBFF3FF, strength);
                    last = next;
                }
            }
        }
        float time = VisualComfort.reducedMotion() ? 0 : SphereClient.ticks / 20F;
        for (int i = 0; i < 6; i++) {
            float phase = time + i / 6F;
            var spark = new java.util.Random((long) Math.floor(phase) * 31 + i);
            float a = spark.nextFloat() * 360, r = 24 + spark.nextFloat() * 9 + (phase - (float) Math.floor(phase)) * 3;
            line(buffer, at(r, a), at(r + 15 * pixel, a), 1.5F / focal, 0xFFE066, strength);
        }
        SphereDraw.end();
        SphereDraw.restore();
    }

    private static void line(BufferBuilder buffer, Vector3f a, Vector3f b, float half, int color, float alpha) {
        Vector3f side = new Vector3f(b.y - a.y, a.x - b.x, 0).normalize(half);
        SphereDraw.vertex(buffer, new Vector3f(a).add(side), color, alpha);
        SphereDraw.vertex(buffer, new Vector3f(b).add(side), color, alpha);
        SphereDraw.vertex(buffer, new Vector3f(b).sub(side), color, alpha);
        SphereDraw.vertex(buffer, new Vector3f(a).sub(side), color, alpha);
    }

    /** The hook of chapter 81 seen from inside, the centre left free. */
    private static void weak(float night) {
        SphereDraw.state(false, false);
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, WEAK);
        var buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        int step = 5;
        for (int az = -70; az < 70; az += step) for (int el = -55; el < 55; el += step) {
            for (int corner = 0; corner < 4; corner++) {
                float a = az + (corner == 1 || corner == 2 ? step : 0), e = el + (corner >= 2 ? step : 0);
                float x = (float) Math.tan(a * Mth.DEG_TO_RAD);
                float y = (float) (Math.tan(e * Mth.DEG_TO_RAD) / Math.cos(a * Mth.DEG_TO_RAD));
                buffer.vertex(x, y, -1).color(255, 255, 255, Math.round(255 * .74F * night))
                        .uv(a * 1.42F / 360F + .5F, .5F - e * 1.42F / 180F).endVertex();
            }
        }
        Tesselator.getInstance().end();
        SphereDraw.restore();
    }

    private static void burst(SphereClient.Orb orb, float night, float partial) {
        float age = SphereClient.BURST_TICKS - orb.burst + partial;
        float alpha = Math.max(0, 1 - age / SphereClient.BURST_TICKS) * night;
        float angle = 30 + (VisualComfort.reducedMotion() ? 0 : age * 1.6F);
        SphereDraw.state(false, false);
        var buffer = SphereDraw.quads();
        int color = VisualComfort.flash() <= 0 ? 0x5FE0F7 : 0xE9FCFF;
        for (int i = 0; i < 12; i++) circle(buffer, angle + (i % 2) * 3, .5F, i * 30, i * 30 + 18, color, alpha);
        SphereDraw.end();
        SphereDraw.restore();
    }
}
