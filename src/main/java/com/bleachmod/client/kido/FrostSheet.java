package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;
import java.util.*;

/**
 * Frost on the ground when a shader pack is on: the program that tears the sheet along its fibres is not there, and plain colours have no holes. So the same tears, from the same noise and the same sheet, are painted once in a picture, in {@link #LEVELS} steps of melting one under the other, and each face of the ground takes its own step.
 */
final class FrostSheet {
    private static final int WIDE = 224, HIGH = 112, LEVELS = 12; private static final float FIRST = .54F, LAST = 1.02F;
    private record Piece(FrostGround ground, Vec3 from, float torn, ResourceLocation picture) { }
    private static final List<Piece> WAITING = new ArrayList<>(); private static final Map<String, ResourceLocation> MADE = new HashMap<>();
    private FrostSheet() { }

    static void add(FrostGround ground, KidoMesh like, Vec3 from, double torn, double pale) { if (like.quads > 0 && torn < LAST) WAITING.add(new Piece(ground, from, (float) torn, MADE.computeIfAbsent(like.name, n -> paint(like, (float) pale)))); }
    /** With the pose of the world, after everything else of this frame. */
    static void flush(Matrix4f pose, Vec3 cam) {
        if (WAITING.isEmpty()) return; var mc = Minecraft.getInstance(); var buffers = mc.renderBuffers().bufferSource(); var up = new Vector3f(0, 1, 0).mul(new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).transpose()); var p = new Vector3f();
        for (var piece : WAITING) {
            var m = piece.ground.sheet; float[] first = piece.ground.last, uv = piece.ground.spread; if (m.quads == 0) continue; var type = RenderType.entityCutoutNoCull(piece.picture); var out = buffers.getBuffer(type); int light = LightTexture.pack(7, 15); float ox = (float) (piece.from.x - cam.x), oy = (float) (piece.from.y - cam.y), oz = (float) (piece.from.z - cam.z);
            if (mc.level != null) { light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(piece.from.x, piece.from.y + .5, piece.from.z)); light = LightTexture.pack(Math.max(6, LightTexture.block(light)), LightTexture.sky(light)); }
            for (int q = 0; q < m.corners.length; q += 4) {
                float less = 0; for (int i = 0; i < 4; i++) less += first[m.corners[q + i]] - m.last[m.corners[q + i]]; int level = Math.round((piece.torn + less * .135F - FIRST) / (LAST - FIRST) * (LEVELS - 1)); if (level >= LEVELS) continue; level = Math.max(0, level); // where it has not settled yet it is as if it had melted
                for (int i = 0; i < 4; i++) { int v = m.corners[q + i]; p.set(ox + m.at[v * 3], oy + m.at[v * 3 + 1], oz + m.at[v * 3 + 2]).mulPosition(pose); out.vertex(p.x, p.y, p.z, 1, 1, 1, 1, uv[v * 2], (level + Math.max(.004F, Math.min(.996F, uv[v * 2 + 1]))) / LEVELS, OverlayTexture.NO_OVERLAY, light, up.x, up.y, up.z); }
            }
            buffers.endBatch(type);
        }
        WAITING.clear();
    }

    /** Where each point of a sheet is on its picture. */
    static float[] spread(KidoMesh m) {
        float[] low = {1e9F, 1e9F}, high = {-1e9F, -1e9F}, uv = new float[m.vertices * 2]; for (int i = 0; i < uv.length; i++) { float v = m.at[i / 2 * 3 + i % 2 * 2]; low[i % 2] = Math.min(low[i % 2], v); high[i % 2] = Math.max(high[i % 2], v); }
        for (int i = 0; i < uv.length; i++) uv[i] = (m.at[i / 2 * 3 + i % 2 * 2] - low[i % 2]) / Math.max(1e-4F, high[i % 2] - low[i % 2]); return uv;
    }
    private static ResourceLocation paint(KidoMesh m, float pale) {
        float[] uv = spread(m), x = new float[WIDE * HIGH], y = new float[WIDE * HIGH], hold = new float[WIDE * HIGH]; Arrays.fill(hold, -9); int[] c = m.corners;
        for (int q = 0; q < c.length; q += 4) for (int half = 0; half < 2; half++) { // the texture places and the hold of the sheet, for every dot of the picture
            int a = c[q], b = c[q + 1 + half], d = c[q + 2 + half]; float ax = uv[a * 2] * WIDE, ay = uv[a * 2 + 1] * HIGH, bx = uv[b * 2] * WIDE - ax, by = uv[b * 2 + 1] * HIGH - ay, dx = uv[d * 2] * WIDE - ax, dy = uv[d * 2 + 1] * HIGH - ay, area = bx * dy - by * dx; if (Math.abs(area) < 1e-6F) continue;
            for (int j = (int) Math.max(0, ay + Math.min(0, Math.min(by, dy)) - 1); j < Math.min(HIGH, ay + Math.max(0, Math.max(by, dy)) + 1); j++) for (int i = (int) Math.max(0, ax + Math.min(0, Math.min(bx, dx)) - 1); i < Math.min(WIDE, ax + Math.max(0, Math.max(bx, dx)) + 1); i++) {
                float px = i + .5F - ax, py = j + .5F - ay, s = (px * dy - py * dx) / area, t = (bx * py - by * px) / area; if (s < -.001F || t < -.001F || s + t > 1.001F) continue; int k = j * WIDE + i; float r = 1 - s - t; x[k] = m.uv[a * 2] * r + m.uv[b * 2] * s + m.uv[d * 2] * t; y[k] = m.uv[a * 2 + 1] * r + m.uv[b * 2 + 1] * s + m.uv[d * 2 + 1] * t; hold[k] = m.last[a] * r + m.last[b] * s + m.last[d] * t; }
        }
        var image = new NativeImage(WIDE, HIGH * LEVELS, true);
        try (var in = Minecraft.getInstance().getResourceManager().open(Reference.id("textures/kido/kido_noise.png")); var noise = NativeImage.read(in)) {
            for (int k = 0; k < hold.length; k++) { if (hold[k] < -1) continue; float still = look(noise, x[k] * .42F, y[k], 0), brush = look(noise, x[k] * .16F, y[k], 8), left = (still * .3F + brush * .7F) * .46F + hold[k] * .54F, heat = .62F + pale + (brush - .5F) * .34F * .38F;
                for (int level = 0; level < LEVELS; level++) { float over = left - (FIRST + (LAST - FIRST) * level / (LEVELS - 1)); int color = over < 0 ? 0 : over < .012F ? 0x2C4862 : over < .06F ? 0x93B0C6 : heat > .62F ? 0xFBFDFF : 0xD5E6F2; image.setPixelRGBA(k % WIDE, level * HIGH + k / WIDE, over < 0 ? 0 : 0xFF000000 | (color & 0xFF) << 16 | color & 0xFF00 | color >> 16); } }
        } catch (java.io.IOException error) { LogUtils.getLogger().warn("Frost on the ground unavailable", error); }
        var id = Reference.id("dynamic/ground_frost_" + m.name); Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image)); return id;
    }
    private static float look(NativeImage noise, float u, float v, int channel) {
        int n = noise.getWidth(); float x = (u - (float) Math.floor(u)) * n, y = (v - (float) Math.floor(v)) * n; int i = (int) x, j = (int) y; float f = x - i, g = y - j; return (dot(noise, i, j, channel) * (1 - f) + dot(noise, i + 1, j, channel) * f) * (1 - g) + (dot(noise, i, j + 1, channel) * (1 - f) + dot(noise, i + 1, j + 1, channel) * f) * g;
    }
    private static float dot(NativeImage noise, int i, int j, int channel) { return (noise.getPixelRGBA(i % noise.getWidth(), j % noise.getHeight()) >> channel & 255) / 255F; }
}
