package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.*;

/**
 * The lumps of dust of the sealed Ryujin Jakka: clouds cut out of paper, light above and dark below, with a border of ink, that go away in pieces. They are painted once in a picture, in {@link #LEVELS} steps of going away from left to right and {@link #KINDS} shapes one under the other;
 * each one on screen is a single face turned to who looks, so it is the same with a shader pack and without.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PaperDust {
    private static final int SIZE = 96, LEVELS = 12, KINDS = 4; private static final float FIRST = .20F, LAST = 1.02F, WIDE = 1.22F;
    private record Lump(double x, double y, double z, double size, double roll, int kind, int level, int ground) { }
    private static final List<Lump> WAITING = new ArrayList<>(); private static ResourceLocation picture;
    private PaperDust() { }
    /** Painted while the world opens: it takes longer than a frame, and the first cut must not stop for it. */
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggingIn e) { if (picture == null) picture = paint(); }

    static void add(int kind, double x, double y, double z, double size, double roll, double torn, int ground) { int level = (int) Math.round((torn - FIRST) / (LAST - FIRST) * (LEVELS - 1)); if (level < LEVELS) WAITING.add(new Lump(x, y, z, size, roll, kind % KINDS, Math.max(0, level), ground)); }
    /** With the pose of the world, after everything else of this frame. */
    static int flush(Matrix4f pose, Vec3 cam) {
        if (WAITING.isEmpty()) return 0; var mc = Minecraft.getInstance(); if (picture == null) picture = paint(); var type = RenderType.entityCutoutNoCull(picture); var buffers = mc.renderBuffers().bufferSource(); var out = buffers.getBuffer(type); var p = new Vector3f(); var up = new Vector3f(0, 1, 0).mul(new Matrix3f(com.mojang.blaze3d.systems.RenderSystem.getInverseViewRotationMatrix()).transpose());
        for (var l : WAITING) {
            double vx = cam.x - l.x, vy = cam.y - l.y, vz = cam.z - l.z, d = Math.max(.05, Math.sqrt(vx * vx + vy * vy + vz * vz)), h = Math.max(1e-4, Math.sqrt(vx * vx + vz * vz)), rx = vz / h, rz = -vx / h, ux = -vy * vx / (h * d), uy = h / d, uz = -vy * vz / (h * d), c = Math.cos(l.roll), s = Math.sin(l.roll);
            int light = mc.level == null ? LightTexture.pack(7, 15) : LevelRenderer.getLightColor(mc.level, BlockPos.containing(l.x, l.y + .4, l.z)); light = LightTexture.pack(Math.max(4, LightTexture.block(light)), LightTexture.sky(light));
            for (int k = 0; k < 4; k++) { double a = k == 0 || k == 3 ? -WIDE : WIDE, b = k < 2 ? -WIDE : WIDE, x = (a * c - b * s) * l.size, y = (a * s + b * c) * l.size; p.set((float) (-vx + rx * x + ux * y), (float) (-vy + uy * y), (float) (-vz + rz * x + uz * y)).mulPosition(pose); out.vertex(p.x, p.y, p.z, tint(l.ground >> 16), tint(l.ground >> 8), tint(l.ground), 1, (l.level + (k == 0 || k == 3 ? .005F : .995F)) / LEVELS, (l.kind + (k < 2 ? .995F : .005F)) / KINDS, OverlayTexture.NO_OVERLAY, light, up.x, up.y, up.z); }
        }
        buffers.endBatch(type); int drawn = WAITING.size(); WAITING.clear(); return drawn;
    }
    /** A third of its colour is that of the ground it comes from; the picture was painted over grey stone. */
    private static float tint(int channel) { return Math.min(1, .65F + .35F * (channel & 255) / 138F); }
    /** What is left of the lump is right next to this dot: here goes the ink. */
    private static boolean beside(float[] hold, int i, int j, float cut) { for (int y = Math.max(0, j - 1); y <= Math.min(SIZE - 1, j + 1); y++) for (int x = Math.max(0, i - 1); x <= Math.min(SIZE - 1, i + 1); x++) if (hold[y * SIZE + x] >= cut) return true; return false; }
    private static ResourceLocation paint() {
        var image = new NativeImage(SIZE * LEVELS, SIZE * KINDS, true);
        try (var in = Minecraft.getInstance().getResourceManager().open(Reference.id("textures/kido/kido_noise.png")); var noise = NativeImage.read(in)) {
            var hold = new float[SIZE * SIZE]; var tone = new int[SIZE * SIZE];
            for (int kind = 0; kind < KINDS; kind++) {
                for (int q = 0; q < hold.length; q++) {
                    float x = ((q % SIZE + .5F) / SIZE * 2 - 1) * WIDE, y = (1 - (q / SIZE + .5F) / SIZE * 2) * WIDE; double a = Math.atan2(y / .86, x), k = Math.sqrt(x * x + y * y / .7396) / (.90 + .15 * Math.abs(Math.sin(a * 3.5 + kind * 1.3)) + .05 * Math.sin(a * 2 + kind));
                    hold[q] = k >= 1 ? -9 : FrostSheet.look(noise, x * .42F + kind * .37F, y * .42F + kind * .21F, 0) * .46F + (float) (k < .55 ? 1 - .20 * k / .55 : .80 - .64 * (k - .55) / .45) * .54F;
                    float heat = .58F + .50F * y + (FrostSheet.look(noise, x * .50F + kind * .3F, y * .42F, 0) - .5F) * .75F; tone[q] = heat > .62F ? 0xCDC6BC : heat > .36F ? 0xA9A096 : 0x746D64;
                }
                for (int level = 0; level < LEVELS; level++) for (int q = 0; q < hold.length; q++) { float cut = FIRST + (LAST - FIRST) * level / (LEVELS - 1); int i = q % SIZE, j = q / SIZE, color = hold[q] >= cut ? tone[q] : beside(hold, i, j, cut) ? 0x171310 : 0; if (color != 0) image.setPixelRGBA(level * SIZE + i, kind * SIZE + j, 0xFF000000 | (color & 255) << 16 | color & 0xFF00 | color >> 16); }
            }
        } catch (java.io.IOException error) { LogUtils.getLogger().warn("Paper dust unavailable", error); }
        var id = Reference.id("dynamic/paper_dust"); Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image)); return id;
    }
}
