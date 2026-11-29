package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.common.visual.BleachWindModel;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Client-only organic directional wind effects:
 *  1) Graceful curved air-stream ribbons sweeping along the active wind direction during gusts & storms.
 *  2) Extended atmospheric rain/snow streaks in the 10..30 block ring around the player so nearby chunks
 *     never look dry when Minecraft's vanilla 10-block weather cylinder ends.
 * Pure client presentation; zero gameplay or server impact.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class BleachWindEffects {
    private static final int MAX_RIBBONS = 16;
    private static final int MAX_DISTANT_DROPS = 90;

    private static final class Types extends RenderType {
        private Types() {
            super("bleach_wind_unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true, () -> {}, () -> {});
        }
        static final RenderType RIBBON = create("bleach_wind_ribbons", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }

    private static final class WindRibbon {
        Vec3 origin;
        Vec3 dir;
        double age;
        double maxAge;
        double speed;
        double curlAmp;
        double curlFreq;
        double curlPhase;
        double verticalDrift;
        float halfWidth;
        int r, g, b;
        float maxAlpha;
    }

    private static final class DistantDrop {
        double x, y, z;
        double vx, vy, vz;
        double age;
        double maxAge;
        float length;
        float width;
        boolean snow;
    }

    private static final List<WindRibbon> RIBBONS = new ArrayList<>(MAX_RIBBONS);
    private static final List<DistantDrop> DROPS = new ArrayList<>(MAX_DISTANT_DROPS);
    private static final Random RNG = new Random();
    private static Level trackedLevel;
    private static long lastTick = Long.MIN_VALUE;

    private BleachWindEffects() { }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() == trackedLevel) {
            RIBBONS.clear();
            DROPS.clear();
            trackedLevel = null;
            lastTick = Long.MIN_VALUE;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (!ClientVisualConfig.ATMOSPHERIC_WIND.get()) {
            RIBBONS.clear();
            DROPS.clear();
            return;
        }
        if (trackedLevel != mc.level) {
            RIBBONS.clear();
            DROPS.clear();
            trackedLevel = mc.level;
            lastTick = Long.MIN_VALUE;
        }
        if (mc.level.dimension() != Level.OVERWORLD) {
            RIBBONS.clear();
            DROPS.clear();
            return;
        }
        long gt = mc.level.getGameTime();
        if (gt == lastTick) return;
        lastTick = gt;

        double timeSec = gt / 20.0;
        float rain = mc.level.getRainLevel(1.0F);
        float thunder = mc.level.getThunderLevel(1.0F);
        BleachWindModel.Sample wind = BleachWindModel.sample(timeSec, rain, thunder);
        Vec3 playerPos = mc.player.position();
        BlockPos playerBlock = mc.player.blockPosition();
        boolean playerOutdoors = mc.level.canSeeSky(playerBlock.above());

        // Advance existing wind ribbons
        for (Iterator<WindRibbon> it = RIBBONS.iterator(); it.hasNext(); ) {
            WindRibbon rb = it.next();
            rb.age += 1.0;
            if (rb.age >= rb.maxAge) {
                it.remove();
            }
        }

        // Advance distant atmospheric rain/snow streaks
        for (Iterator<DistantDrop> it = DROPS.iterator(); it.hasNext(); ) {
            DistantDrop d = it.next();
            d.age += 1.0;
            d.x += d.vx;
            d.y += d.vy;
            d.z += d.vz;
            if (d.age >= d.maxAge || d.y < playerPos.y - 10.0) {
                it.remove();
            }
        }

        // Spawn organic directional wind ribbons during gusts or storms
        if (playerOutdoors && RIBBONS.size() < MAX_RIBBONS) {
            float spawnChance = wind.gustPeak() > 0.30F
                    ? (0.09F + wind.gustPeak() * 0.28F + rain * 0.20F + thunder * 0.25F)
                    : (rain * 0.14F + thunder * 0.20F);
            if (RNG.nextFloat() < spawnChance) {
                spawnRibbon(mc.level, playerPos, wind, rain, thunder);
            }
        }

        // Spawn extended nearby-chunk rain/snow streaks (10..30 blocks out) so adjacent chunks never look dry
        if (rain > 0.06F) {
            int desired = Math.min(MAX_DISTANT_DROPS, (int) (36 + rain * 38 + thunder * 16));
            int spawnsPerTick = Math.min(10, Math.max(0, desired - DROPS.size()));
            for (int i = 0; i < spawnsPerTick; i++) {
                spawnDistantDrop(mc.level, playerPos, wind, rain, thunder);
            }
        }
    }

    private static void spawnRibbon(Level level, Vec3 playerPos, BleachWindModel.Sample wind, float rain, float thunder) {
        Vec3 dir = wind.direction();
        Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
        double back = -10.0 - RNG.nextDouble() * 14.0;
        double side = (RNG.nextDouble() - 0.5) * 34.0;
        double yOff = 1.2 + RNG.nextDouble() * 11.0;
        Vec3 start = playerPos.add(dir.scale(back)).add(perp.scale(side)).add(0.0, yOff, 0.0);
        BlockPos checkPos = BlockPos.containing(start.x, Math.max(level.getMinBuildHeight() + 1, start.y), start.z);
        if (!level.canSeeSky(checkPos)) return;

        Biome biome = level.getBiome(checkPos).value();
        Biome.Precipitation precip = biome.getPrecipitationAt(checkPos);
        boolean cold = precip == Biome.Precipitation.SNOW;
        boolean dry = precip == Biome.Precipitation.NONE;

        WindRibbon rb = new WindRibbon();
        rb.origin = start;
        rb.dir = dir;
        rb.age = 0.0;
        rb.maxAge = 24.0 + RNG.nextDouble() * 20.0;
        rb.speed = 0.55 + wind.strength() * 0.42 + RNG.nextDouble() * 0.22;
        rb.curlAmp = 0.35 + RNG.nextDouble() * 0.65;
        rb.curlFreq = 0.14 + RNG.nextDouble() * 0.12;
        rb.curlPhase = RNG.nextDouble() * Math.PI * 2.0;
        rb.verticalDrift = (RNG.nextDouble() - 0.45) * 0.05;
        rb.halfWidth = (float) (0.028 + RNG.nextDouble() * 0.026);

        if (dry) {
            // Warm sand-dust wind streak in deserts/badlands
            rb.r = 228; rb.g = 196; rb.b = 142;
            rb.maxAlpha = Math.min(0.42F, 0.16F + wind.strength() * 0.12F + rain * 0.12F);
        } else if (cold) {
            // Crisp frost-white blizzard ribbon in snowy biomes
            rb.r = 225; rb.g = 240; rb.b = 255;
            rb.maxAlpha = Math.min(0.45F, 0.18F + wind.strength() * 0.12F + rain * 0.14F);
        } else {
            // Subtle silver-white anime breeze ribbon
            rb.r = 222; rb.g = 234; rb.b = 248;
            rb.maxAlpha = Math.min(0.36F, 0.12F + wind.gustPeak() * 0.12F + rain * 0.10F + thunder * 0.08F);
        }
        RIBBONS.add(rb);
    }

    private static void spawnDistantDrop(Level level, Vec3 playerPos, BleachWindModel.Sample wind, float rain, float thunder) {
        double angle = RNG.nextDouble() * Math.PI * 2.0;
        double radius = 9.5 + RNG.nextDouble() * 22.0;
        double sx = playerPos.x + Math.cos(angle) * radius;
        double sz = playerPos.z + Math.sin(angle) * radius;
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(sx), (int) Math.floor(sz));
        double sy = Math.max(playerPos.y + 8.0, surfaceY + 4.0) + RNG.nextDouble() * 14.0;
        BlockPos pos = BlockPos.containing(sx, sy, sz);
        Biome biome = level.getBiome(pos).value();
        Biome.Precipitation precip = biome.getPrecipitationAt(pos);
        if (precip == Biome.Precipitation.NONE) return;

        boolean snow = precip == Biome.Precipitation.SNOW;
        Vec3 dir = wind.direction();
        double windPush = (snow ? 0.16 : 0.22) * wind.strength();

        DistantDrop d = new DistantDrop();
        d.x = sx;
        d.y = sy;
        d.z = sz;
        d.vx = dir.x * windPush;
        d.vz = dir.z * windPush;
        d.vy = snow ? -(0.14 + RNG.nextDouble() * 0.08) : -(1.15 + rain * 0.35 + thunder * 0.25);
        d.age = 0.0;
        d.maxAge = snow ? (26.0 + RNG.nextDouble() * 16.0) : (10.0 + RNG.nextDouble() * 8.0);
        d.length = snow ? 0.22F : (1.15F + rain * 0.45F);
        d.width = snow ? 0.085F : 0.026F;
        d.snow = snow;
        DROPS.add(d);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (RIBBONS.isEmpty() && DROPS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float pt = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f matrix = event.getPoseStack().last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(Types.RIBBON);
        boolean emitted = false;

        // 1. Render curved directional wind-gust ribbons
        for (WindRibbon rb : RIBBONS) {
            double t = rb.age + pt;
            double life = Math.max(0.0, Math.min(1.0, t / rb.maxAge));
            float env = (float) (Math.sin(life * Math.PI));
            float alpha = rb.maxAlpha * env;
            if (alpha <= 0.015F) continue;

            int segments = 8;
            double trailTicks = 7.5;
            Vec3 perp = new Vec3(-rb.dir.z, 0.0, rb.dir.x);
            Vec3 prev = null;
            for (int i = 0; i <= segments; i++) {
                double frac = (double) i / segments;
                double sampleT = Math.max(0.0, t - (1.0 - frac) * trailTicks);
                double along = sampleT * rb.speed;
                double wave = Math.sin(sampleT * rb.curlFreq + rb.curlPhase) * rb.curlAmp;
                double yCurl = Math.cos(sampleT * rb.curlFreq * 0.8 + rb.curlPhase) * (rb.curlAmp * 0.35) + sampleT * rb.verticalDrift;
                Vec3 worldPt = rb.origin.add(rb.dir.scale(along)).add(perp.scale(wave)).add(0.0, yCurl, 0.0);
                Vec3 rel = worldPt.subtract(cam);
                if (prev != null) {
                    float segFade = (float) Math.sin(frac * Math.PI);
                    int a = Math.max(0, Math.min(255, (int) (alpha * segFade * 255.0F)));
                    if (a > 2) {
                        double hw = rb.halfWidth * (0.35 + 0.65 * segFade);
                        Vec3 segDir = rel.subtract(prev);
                        double len = segDir.length();
                        if (len > 1.0e-4) {
                            Vec3 viewDir = rel.normalize();
                            Vec3 side = segDir.cross(viewDir);
                            double sl = side.length();
                            if (sl > 1.0e-4) {
                                side = side.scale(hw / sl);
                                emitQuad(vc, matrix, prev.add(side), prev.subtract(side), rel.subtract(side), rel.add(side), rb.r, rb.g, rb.b, a);
                                emitted = true;
                            }
                        }
                    }
                }
                prev = rel;
            }
        }

        // 2. Render extended atmospheric rain/snow streaks in the 10..30 block ring
        float rain = mc.level.getRainLevel(pt);
        if (rain > 0.05F && !DROPS.isEmpty()) {
            long dayTime = mc.level.getDayTime() % 24000L;
            boolean night = dayTime >= 13000L && dayTime <= 23000L;
            int rr = night ? 150 : 200;
            int rg = night ? 172 : 216;
            int rbCol = night ? 215 : 238;

            for (DistantDrop d : DROPS) {
                double life = Math.max(0.0, Math.min(1.0, (d.age + pt) / d.maxAge));
                float fade = (float) Math.sin(life * Math.PI) * rain;
                int a = Math.max(0, Math.min(220, (int) ((d.snow ? 165.0F : 125.0F) * fade)));
                if (a <= 4) continue;

                Vec3 head = new Vec3(d.x + d.vx * pt, d.y + d.vy * pt, d.z + d.vz * pt).subtract(cam);
                Vec3 vel = new Vec3(d.vx, d.vy, d.vz);
                double vLen = vel.length();
                if (vLen < 1.0e-4) continue;
                Vec3 tail = head.subtract(vel.scale(d.length / vLen));
                Vec3 view = head.normalize();
                Vec3 side = vel.cross(view);
                double sl = side.length();
                if (sl < 1.0e-4) continue;
                side = side.scale(d.width / sl);

                int cr = d.snow ? 236 : rr;
                int cg = d.snow ? 244 : rg;
                int cb = d.snow ? 255 : rbCol;
                emitQuad(vc, matrix, head.add(side), head.subtract(side), tail.subtract(side), tail.add(side), cr, cg, cb, a);
                emitted = true;
            }
        }

        if (emitted) {
            buffers.endBatch(Types.RIBBON);
        }
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f m, Vec3 v1, Vec3 v2, Vec3 v3, Vec3 v4, int r, int g, int b, int a) {
        vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, a).endVertex();
    }
}
