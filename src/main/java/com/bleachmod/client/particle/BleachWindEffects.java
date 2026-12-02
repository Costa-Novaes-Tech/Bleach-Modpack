package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.cinematic.BenihimeEntranceClient;
import com.bleachmod.client.cinematic.CinematicDirector;
import com.bleachmod.client.cinematic.RyujinBankaiEntranceClient;
import com.bleachmod.common.visual.BleachWindModel;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Client-only organic directional wind & volumetric per-biome storm system:
 *  1) Soft procedural cloud-puff texture for volumetric dust clouds, rolling snow squalls, and
 *     an advancing Desert Dust Wall (Haboob) that builds and envelops the desert when storms hit.
 *  2) Subtle curved directional wind-gust ribbons synced with shaders/lib/bleach_wind.glsl.
 *  3) Soft cool-blue extended rain streaks (matching vanilla rain tint) in nearby chunks (10..31m),
 *     plus driving sideways snow flurries in snowy biomes and fine blowing sand grains in deserts.
 * Pure client presentation; zero gameplay or server impact.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class BleachWindEffects {
    private static final int MAX_RIBBONS = 24;
    private static final int MAX_BILLOWS = 116;
    private static final int MAX_PARTICLES = 240;

    private static final class Types extends RenderType {
        private Types() {
            super("bleach_wind_unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true, () -> {}, () -> {});
        }
        static final RenderType RIBBON = create("bleach_wind_ribbons", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 12288, false, true,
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
        double age, maxAge, speed, curlAmp, curlFreq, curlPhase, verticalDrift;
        float halfWidth, maxAlpha;
        int r, g, b;
    }

    private static final class CloudBillow {
        double x, y, z;
        double vx, vy, vz;
        double age, maxAge;
        float startRadius, endRadius;
        float spin, spinRate;
        int r, g, b;
        float maxAlpha;
    }

    private enum ParticleKind { RAIN, BLIZZARD_SNOW, SAND_GRAIN }

    private static final class StormParticle {
        double x, y, z;
        double vx, vy, vz;
        double age, maxAge;
        float length, width;
        ParticleKind kind;
    }

    private static final List<WindRibbon> RIBBONS = new ArrayList<>(MAX_RIBBONS);
    private static final List<CloudBillow> BILLOWS = new ArrayList<>(MAX_BILLOWS);
    private static final List<StormParticle> PARTICLES = new ArrayList<>(MAX_PARTICLES);
    private static final Random RNG = new Random();
    private static Level trackedLevel;
    private static long lastTick = Long.MIN_VALUE;

    private static ResourceLocation cloudTextureId;
    private static float blizzardIntensity = 0.0F;
    private static float sandstormIntensity = 0.0F;
    private static float sandstormGustWave = 0.5F;
    private static float skyExposure = 1.0F;
    private static BleachWindModel.BiomeClimate currentClimate = BleachWindModel.BiomeClimate.TEMPERATE_RAIN;

    private BleachWindEffects() { }

    public static BleachWindModel.BiomeClimate classifyClimate(Level level, BlockPos pos) {
        Holder<Biome> holder = level.getBiome(pos);
        Biome biome = holder.value();
        Biome.Precipitation precip = biome.getPrecipitationAt(pos);
        if (precip == Biome.Precipitation.SNOW) {
            return BleachWindModel.BiomeClimate.SNOW_BLIZZARD;
        }
        if (precip == Biome.Precipitation.NONE) {
            String id = holder.unwrapKey().map(ResourceKey::location).map(Object::toString).orElse("").toLowerCase(Locale.ROOT);
            if (biome.getBaseTemperature() >= 1.4F || id.contains("desert") || id.contains("badlands") || id.contains("savanna")) {
                return BleachWindModel.BiomeClimate.DESERT_SANDSTORM;
            }
        }
        return BleachWindModel.BiomeClimate.TEMPERATE_RAIN;
    }

    public static float blizzardIntensity() { return blizzardIntensity; }
    public static float sandstormIntensity() { return sandstormIntensity; }
    public static BleachWindModel.BiomeClimate currentClimate() { return currentClimate; }

    /**
     * Lazily generates a 128x128 turbulent 4-octave FBM dust/smoke cloud puff texture with
     * baked directional self-shading (sunlit upper crest, shadowed terracotta underbelly) and
     * organic wispy tattered edges so Haboob walls & snow squalls look truly volumetric, never flat circles!
     */
    private static ResourceLocation ensureCloudTexture() {
        if (cloudTextureId != null) return cloudTextureId;
        int size = 128;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, true);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double nx = (x + 0.5) / size * 2.0 - 1.0;
                double ny = (y + 0.5) / size * 2.0 - 1.0;
                double dist = Math.hypot(nx, ny);
                if (dist >= 1.0) {
                    img.setPixelRGBA(x, y, 0);
                    continue;
                }
                // 4-octave FBM value noise for authentic turbulent billowy sand/smoke texture
                double fbm = cloudFbm(nx * 2.6 + 3.1, ny * 2.6 + 7.4);
                double fbmDetail = cloudFbm(nx * 5.8 - 4.2, ny * 5.8 + 1.9);
                double radial = Math.max(0.0, 1.0 - dist);
                // Erode edges by FBM so silhouette is ragged, billowing, and cloud-like (never circular!)
                double density = radial * (0.45 + 0.95 * fbm) - (1.0 - radial) * 0.22;
                double alphaD = Mth.clamp(Math.pow(Math.max(0.0, density), 1.35) * 1.35, 0.0, 1.0);
                // Directional volumetric self-shading: brighter sunlit top-right ridges (-ny is up in UV),
                // darker dense shadow folds in the lower belly (+ny) & valleys of fbm!
                double topLight = Mth.clamp(0.55 - ny * 0.34 + nx * 0.14, 0.15, 1.0);
                double ridgeShade = 0.46 + 0.38 * fbm + 0.16 * fbmDetail;
                double shade = Mth.clamp(0.42 + 0.58 * topLight * ridgeShade * 1.25, 0.38, 1.0);
                int alpha = Math.max(0, Math.min(255, (int) Math.round(alphaD * 255.0)));
                int lum = Math.max(96, Math.min(255, (int) Math.round(shade * 255.0)));
                // NativeImage ABGR packing
                int abgr = (alpha << 24) | (lum << 16) | (lum << 8) | lum;
                img.setPixelRGBA(x, y, abgr);
            }
        }
        DynamicTexture dyn = new DynamicTexture(img);
        cloudTextureId = Minecraft.getInstance().getTextureManager().register("bleach_storm_puff", dyn);
        return cloudTextureId;
    }

    private static double cloudFbm(double x, double y) {
        double sum = 0.0;
        double amp = 0.52;
        double freq = 1.0;
        for (int o = 0; o < 4; o++) {
            sum += valueNoise2D(x * freq, y * freq) * amp;
            freq *= 2.08;
            amp *= 0.48;
        }
        return Mth.clamp(sum, 0.0, 1.0);
    }

    private static double valueNoise2D(double x, double y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        double fx = x - ix;
        double fy = y - iy;
        double ux = fx * fx * (3.0 - 2.0 * fx);
        double uy = fy * fy * (3.0 - 2.0 * fy);
        double a = hash2D(ix, iy);
        double b = hash2D(ix + 1, iy);
        double c = hash2D(ix, iy + 1);
        double d = hash2D(ix + 1, iy + 1);
        return Mth.lerp(uy, Mth.lerp(ux, a, b), Mth.lerp(ux, c, d));
    }

    private static double hash2D(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() == trackedLevel) {
            RIBBONS.clear();
            BILLOWS.clear();
            PARTICLES.clear();
            trackedLevel = null;
            lastTick = Long.MIN_VALUE;
            blizzardIntensity = 0.0F;
            sandstormIntensity = 0.0F;
            skyExposure = 1.0F;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (!ClientVisualConfig.ATMOSPHERIC_WIND.get()) {
            RIBBONS.clear();
            BILLOWS.clear();
            PARTICLES.clear();
            blizzardIntensity = 0.0F;
            sandstormIntensity = 0.0F;
            return;
        }
        if (trackedLevel != mc.level) {
            RIBBONS.clear();
            BILLOWS.clear();
            PARTICLES.clear();
            trackedLevel = mc.level;
            lastTick = Long.MIN_VALUE;
            blizzardIntensity = 0.0F;
            sandstormIntensity = 0.0F;
        }
        if (mc.level.dimension() != Level.OVERWORLD) {
            RIBBONS.clear();
            BILLOWS.clear();
            PARTICLES.clear();
            blizzardIntensity = 0.0F;
            sandstormIntensity = 0.0F;
            return;
        }
        long gt = mc.level.getGameTime();
        if (gt == lastTick) return;
        lastTick = gt;

        double timeSec = gt / 20.0;
        float rain = mc.level.getRainLevel(1.0F);
        float thunder = mc.level.getThunderLevel(1.0F);
        Vec3 playerPos = mc.player.position();
        BlockPos playerBlock = mc.player.blockPosition();
        boolean playerOutdoors = mc.level.canSeeSky(playerBlock.above());

        // Throttle Voronoi biome lookup to every 6 ticks (or on level change) instead of every tick!
        if ((gt % 6L) == 0L || currentClimate == null) {
            currentClimate = classifyClimate(mc.level, playerBlock);
        }
        BleachWindModel.Sample wind = BleachWindModel.sample(timeSec, rain, thunder, currentClimate);

        float targetExposure = playerOutdoors ? 1.0F : 0.0F;
        skyExposure += (targetExposure - skyExposure) * 0.12F;
        float stormFactor = Mth.clamp(rain * 0.78F + thunder * 0.42F, 0.0F, 1.0F) * skyExposure;
        float targetBlizzard = currentClimate == BleachWindModel.BiomeClimate.SNOW_BLIZZARD ? stormFactor : 0.0F;
        float targetSandstorm = currentClimate == BleachWindModel.BiomeClimate.DESERT_SANDSTORM ? stormFactor : 0.0F;
        blizzardIntensity += (targetBlizzard - blizzardIntensity) * 0.08F;
        sandstormIntensity += (targetSandstorm - sandstormIntensity) * 0.08F;
        // Organic visibility-breathing surge wave: alternates between blinding dust surges (~1.0) and brief clearer lulls (~0.15)
        double surgePrimary = 0.5 + 0.5 * Math.sin(timeSec * 0.44);
        double surgePulse = 0.5 + 0.5 * Math.sin(timeSec * 1.12 + 1.4);
        float targetGustWave = Mth.clamp((float) (0.20 + 0.52 * surgePrimary + 0.22 * surgePulse + wind.gustPeak() * 0.28), 0.12F, 1.0F);
        sandstormGustWave += (targetGustWave - sandstormGustWave) * 0.06F;

        // Tempestade de Areia v2: subtle ambient desert wind-gust whoosh modulated by gust wave & sky exposure
        if (sandstormIntensity > 0.25F && skyExposure > 0.25F && (gt % 32L) == 0L) {
            float vol = Mth.clamp((0.08F + 0.14F * sandstormGustWave) * sandstormIntensity * skyExposure, 0.02F, 0.24F);
            float pitch = 0.46F + 0.18F * sandstormGustWave;
            mc.level.playLocalSound(playerPos.x, playerPos.y + 1.5, playerPos.z,
                    net.minecraft.sounds.SoundEvents.WEATHER_RAIN_ABOVE,
                    net.minecraft.sounds.SoundSource.WEATHER, vol, pitch, false);
        }

        // O(1) swap-remove avoids O(n^2) ArrayList shifting every tick!
        for (int i = RIBBONS.size() - 1; i >= 0; i--) {
            WindRibbon rb = RIBBONS.get(i);
            rb.age += 1.0;
            if (rb.age >= rb.maxAge) {
                int last = RIBBONS.size() - 1;
                if (i != last) RIBBONS.set(i, RIBBONS.get(last));
                RIBBONS.remove(last);
            }
        }
        for (int i = BILLOWS.size() - 1; i >= 0; i--) {
            CloudBillow b = BILLOWS.get(i);
            b.age += 1.0;
            b.x += b.vx;
            b.y += b.vy;
            b.z += b.vz;
            b.spin += b.spinRate;
            if (b.age >= b.maxAge) {
                int last = BILLOWS.size() - 1;
                if (i != last) BILLOWS.set(i, BILLOWS.get(last));
                BILLOWS.remove(last);
            }
        }
        for (int i = PARTICLES.size() - 1; i >= 0; i--) {
            StormParticle p = PARTICLES.get(i);
            p.age += 1.0;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            if (p.age >= p.maxAge || p.y < playerPos.y - 12.0) {
                int last = PARTICLES.size() - 1;
                if (i != last) PARTICLES.set(i, PARTICLES.get(last));
                PARTICLES.remove(last);
            }
        }

        // 1. Subtle directional wind ribbons (clear & rainy gusts)
        if (playerOutdoors && RIBBONS.size() < MAX_RIBBONS) {
            float spawnChance = wind.gustPeak() > 0.34F
                    ? (0.07F + wind.gustPeak() * 0.22F + rain * 0.14F + thunder * 0.18F)
                    : (rain * 0.10F + thunder * 0.14F);
            if (RNG.nextFloat() < spawnChance) {
                spawnRibbon(mc.level, playerPos, wind, rain, thunder);
            }
        }

        // 2. Volumetric rolling dust clouds (Desert Sandstorm) & snow squalls (Blizzard)
        if (playerOutdoors && rain > 0.08F && currentClimate != BleachWindModel.BiomeClimate.TEMPERATE_RAIN) {
            int desiredBillows = currentClimate == BleachWindModel.BiomeClimate.DESERT_SANDSTORM
                    ? Math.min(MAX_BILLOWS, (int) (72 + rain * 28 + thunder * 16))
                    : Math.min(MAX_BILLOWS, (int) (32 + rain * 22 + thunder * 10));
            int toSpawn = Math.min(10, Math.max(0, desiredBillows - BILLOWS.size()));
            for (int i = 0; i < toSpawn; i++) {
                spawnBillow(mc.level, playerPos, wind, rain, thunder);
            }
        }

        // 3. Storm particles (subtle extended rain, sideways blizzard snow, crisp fine blowing sand grains)
        if (rain > 0.06F) {
            int desired = switch (currentClimate) {
                case DESERT_SANDSTORM -> Math.min(MAX_PARTICLES, (int) (165 + rain * 50 + thunder * 25));
                case SNOW_BLIZZARD -> Math.min(MAX_PARTICLES, (int) (78 + rain * 52 + thunder * 20));
                case TEMPERATE_RAIN -> Math.min(MAX_PARTICLES, (int) (34 + rain * 30 + thunder * 14));
            };
            int spawnsPerTick = Math.min(22, Math.max(0, desired - PARTICLES.size()));
            for (int i = 0; i < spawnsPerTick; i++) {
                spawnStormParticle(mc.level, playerPos, wind, rain, thunder);
            }
        }
    }

    private static void spawnBillow(Level level, Vec3 playerPos, BleachWindModel.Sample wind, float rain, float thunder) {
        Vec3 dir = wind.direction();
        Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
        boolean desert = wind.climate() == BleachWindModel.BiomeClimate.DESERT_SANDSTORM;

        // Half of desert plumes spawn right in the player's local envelope (-16..+12m) so dust visibly rushes past & covers the player!
        boolean envelopingClose = desert && RNG.nextFloat() < 0.52F;
        double along = desert
                ? (envelopingClose ? (-16.0 + RNG.nextDouble() * 28.0) : (-26.0 + RNG.nextDouble() * 44.0))
                : (-24.0 + RNG.nextDouble() * 34.0);
        double side = envelopingClose ? ((RNG.nextDouble() - 0.5) * 26.0) : ((RNG.nextDouble() - 0.5) * 46.0);
        double sx = playerPos.x + dir.x * along + perp.x * side;
        double sz = playerPos.z + dir.z * along + perp.z * side;
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(sx), (int) Math.floor(sz));
        boolean lowPlume = desert && (envelopingClose || RNG.nextFloat() < 0.65F);
        double sy = surfaceY + (desert
                ? (lowPlume ? (0.5 + RNG.nextDouble() * 2.8) : (3.0 + RNG.nextDouble() * 7.2))
                : (1.5 + RNG.nextDouble() * 9.5));
        BlockPos pos = BlockPos.containing(sx, sy, sz);
        if (!level.canSeeSky(pos)) return;
        // Skip expensive Voronoi biome lookup for nearby local plumes already inside the player's current storm biome
        if (!envelopingClose && classifyClimate(level, pos) != wind.climate()) return;

        double speed = (desert ? (envelopingClose ? 0.68 : 0.50) : 0.32) + wind.strength() * 0.28 + RNG.nextDouble() * 0.16;
        CloudBillow b = new CloudBillow();
        b.x = sx;
        b.y = sy;
        b.z = sz;
        b.vx = dir.x * speed;
        b.vz = dir.z * speed;
        b.vy = desert ? (lowPlume ? (0.008 + RNG.nextDouble() * 0.024) : (0.022 + RNG.nextDouble() * 0.036)) : (-0.02 + RNG.nextDouble() * 0.025);
        b.age = 0.0;
        b.maxAge = envelopingClose ? (28.0 + RNG.nextDouble() * 20.0) : (38.0 + RNG.nextDouble() * 28.0);
        b.startRadius = (float) (desert ? (envelopingClose ? (2.2 + RNG.nextDouble() * 2.0) : (2.8 + RNG.nextDouble() * 2.6)) : (2.6 + RNG.nextDouble() * 2.4));
        b.endRadius = b.startRadius * (1.40F + RNG.nextFloat() * 0.42F);
        b.spin = RNG.nextFloat() * 6.283F;
        b.spinRate = (RNG.nextFloat() - 0.5F) * 0.055F;
        if (desert) {
            // Rich earthy sienna-to-tan variation so rolling clouds read clearly both up-close and across dunes
            int tone = RNG.nextInt(54);
            b.r = (lowPlume ? 162 : 192) + tone;
            b.g = (lowPlume ? 114 : 144) + (tone * 3) / 4;
            b.b = (lowPlume ? 62 : 82) + tone / 2;
            b.maxAlpha = Math.min(0.54F, (envelopingClose ? 0.32F : 0.24F) + rain * 0.14F + thunder * 0.08F);
        } else {
            b.r = 224;
            b.g = 238;
            b.b = 252;
            b.maxAlpha = Math.min(0.42F, 0.16F + rain * 0.16F + thunder * 0.10F);
        }
        BILLOWS.add(b);
    }

    private static void spawnRibbon(Level level, Vec3 playerPos, BleachWindModel.Sample wind, float rain, float thunder) {
        Vec3 dir = wind.direction();
        Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
        double back = -12.0 - RNG.nextDouble() * 14.0;
        double side = (RNG.nextDouble() - 0.5) * 32.0;
        double yOff = 1.4 + RNG.nextDouble() * 10.0;
        Vec3 start = playerPos.add(dir.scale(back)).add(perp.scale(side)).add(0.0, yOff, 0.0);
        BlockPos checkPos = BlockPos.containing(start.x, Math.max(level.getMinBuildHeight() + 1, start.y), start.z);
        if (!level.canSeeSky(checkPos)) return;

        BleachWindModel.BiomeClimate localClimate = classifyClimate(level, checkPos);

        WindRibbon rb = new WindRibbon();
        rb.origin = start;
        rb.dir = dir;
        rb.age = 0.0;
        rb.maxAge = 28.0 + RNG.nextDouble() * 20.0;
        rb.speed = 0.52 + wind.strength() * 0.36 + RNG.nextDouble() * 0.18;
        rb.curlAmp = 0.40 + RNG.nextDouble() * 0.65;
        rb.curlFreq = 0.13 + RNG.nextDouble() * 0.10;
        rb.curlPhase = RNG.nextDouble() * Math.PI * 2.0;
        rb.verticalDrift = (RNG.nextDouble() - 0.48) * 0.04;
        rb.halfWidth = (float) (0.022 + RNG.nextDouble() * 0.020);

        if (localClimate == BleachWindModel.BiomeClimate.DESERT_SANDSTORM) {
            rb.r = 216; rb.g = 172; rb.b = 108;
            rb.maxAlpha = Math.min(0.28F, 0.10F + wind.strength() * 0.08F + rain * 0.08F);
        } else if (localClimate == BleachWindModel.BiomeClimate.SNOW_BLIZZARD) {
            rb.r = 218; rb.g = 234; rb.b = 250;
            rb.maxAlpha = Math.min(0.28F, 0.10F + wind.strength() * 0.08F + rain * 0.08F);
        } else {
            // Subtle cool-silver air gust ribbon (no harsh bright white strings)
            rb.r = 186; rb.g = 204; rb.b = 224;
            rb.maxAlpha = Math.min(0.20F, 0.08F + wind.gustPeak() * 0.07F + rain * 0.04F);
        }
        RIBBONS.add(rb);
    }

    private static void spawnStormParticle(Level level, Vec3 playerPos, BleachWindModel.Sample wind, float rain, float thunder) {
        double angle = RNG.nextDouble() * Math.PI * 2.0;
        boolean closeBiomeStorm = wind.climate() != BleachWindModel.BiomeClimate.TEMPERATE_RAIN;
        double minR = closeBiomeStorm ? 2.5 : 10.5;
        double maxR = closeBiomeStorm ? 26.0 : 30.0;
        double radius = minR + RNG.nextDouble() * (maxR - minR);
        double sx = playerPos.x + Math.cos(angle) * radius;
        double sz = playerPos.z + Math.sin(angle) * radius;
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(sx), (int) Math.floor(sz));
        BlockPos colPos = BlockPos.containing(sx, surfaceY + 2, sz);
        BleachWindModel.BiomeClimate localClimate = classifyClimate(level, colPos);

        if (localClimate == BleachWindModel.BiomeClimate.TEMPERATE_RAIN && radius < 10.0) return;

        Vec3 dir = wind.direction();
        Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
        StormParticle p = new StormParticle();
        p.x = sx;
        p.z = sz;

        if (localClimate == BleachWindModel.BiomeClimate.DESERT_SANDSTORM) {
            // Fine, crisp wind-whipped sand grains mostly skimming low across the desert surface (zero huge yellow planks!)
            double sy = surfaceY + 0.18 + Math.pow(RNG.nextDouble(), 1.6) * 5.2;
            if (!level.canSeeSky(BlockPos.containing(sx, sy, sz))) return;
            double speed = 0.68 + wind.strength() * 0.42 + RNG.nextDouble() * 0.24;
            p.y = sy;
            p.vx = dir.x * speed + perp.x * ((RNG.nextDouble() - 0.5) * 0.16);
            p.vz = dir.z * speed + perp.z * ((RNG.nextDouble() - 0.5) * 0.16);
            p.vy = -0.025 + (RNG.nextDouble() - 0.46) * 0.07;
            p.maxAge = 16.0 + RNG.nextDouble() * 14.0;
            p.length = 0.24F + rain * 0.14F;
            p.width = 0.013F;
            p.kind = ParticleKind.SAND_GRAIN;
        } else if (localClimate == BleachWindModel.BiomeClimate.SNOW_BLIZZARD) {
            double sy = Math.max(surfaceY + 1.0, playerPos.y + 1.5) + RNG.nextDouble() * 11.0;
            if (!level.canSeeSky(BlockPos.containing(sx, sy, sz))) return;
            double speed = 0.28 + wind.strength() * 0.24 + RNG.nextDouble() * 0.14;
            p.y = sy;
            p.vx = dir.x * speed + perp.x * ((RNG.nextDouble() - 0.5) * 0.10);
            p.vz = dir.z * speed + perp.z * ((RNG.nextDouble() - 0.5) * 0.10);
            p.vy = -(0.16 + rain * 0.08 + RNG.nextDouble() * 0.06);
            p.maxAge = 24.0 + RNG.nextDouble() * 14.0;
            p.length = 0.16F;
            p.width = 0.082F;
            p.kind = ParticleKind.BLIZZARD_SNOW;
        } else {
            // Subtle cool-blue distant rain matching Minecraft rain slant & hue
            double sy = Math.max(playerPos.y + 8.0, surfaceY + 4.0) + RNG.nextDouble() * 12.0;
            double windPush = 0.08 * wind.strength();
            p.y = sy;
            p.vx = dir.x * windPush;
            p.vz = dir.z * windPush;
            p.vy = -(1.25 + rain * 0.30);
            p.maxAge = 10.0 + RNG.nextDouble() * 6.0;
            p.length = 0.95F + rain * 0.25F;
            p.width = 0.018F;
            p.kind = ParticleKind.RAIN;
        }
        p.age = 0.0;
        PARTICLES.add(p);
    }

    private static boolean anyBankaiFogActive() {
        return CinematicDirector.localActive()
                || RyujinBankaiEntranceClient.localEntranceActive()
                || BenihimeEntranceClient.localEntranceActive();
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!ClientVisualConfig.ATMOSPHERIC_WIND.get() || anyBankaiFogActive()) return;
        if (sandstormIntensity > 0.02F) {
            // Enveloping warm ochre-sandstorm haze that deepens during dust surges and opens slightly on lulls
            float k = Mth.clamp(sandstormIntensity * (0.64F + 0.24F * sandstormGustWave), 0.0F, 0.88F);
            event.setRed(Mth.lerp(k, event.getRed(), 0.84F));
            event.setGreen(Mth.lerp(k, event.getGreen(), 0.67F));
            event.setBlue(Mth.lerp(k, event.getBlue(), 0.43F));
        } else if (blizzardIntensity > 0.02F) {
            float k = Mth.clamp(blizzardIntensity * 0.72F, 0.0F, 0.72F);
            event.setRed(Mth.lerp(k, event.getRed(), 0.80F));
            event.setGreen(Mth.lerp(k, event.getGreen(), 0.87F));
            event.setBlue(Mth.lerp(k, event.getBlue(), 0.96F));
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!ClientVisualConfig.ATMOSPHERIC_WIND.get() || anyBankaiFogActive()) return;
        float intensity = Math.max(sandstormIntensity, blizzardIntensity);
        if (intensity <= 0.03F) return;
        float far = event.getFarPlaneDistance();
        // Dynamic gust-modulated desert sandstorm visibility: closes to ~13.5m on blinding surges and opens to ~30m on lulls!
        float desertFar = Mth.lerp(sandstormGustWave, 30.0F, 13.5F);
        float desertNear = Mth.lerp(sandstormGustWave, 3.6F, 0.8F);
        float targetFar = sandstormIntensity >= blizzardIntensity
                ? Mth.lerp(intensity, far, Math.min(far, desertFar))
                : Mth.lerp(intensity, far, Math.min(far, 28.0F));
        float targetNear = Mth.lerp(intensity, event.getNearPlaneDistance(), sandstormIntensity >= blizzardIntensity ? desertNear : 2.4F);
        event.setNearPlaneDistance(targetNear);
        event.setFarPlaneDistance(targetFar);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!ClientVisualConfig.ATMOSPHERIC_WIND.get()) return;

        float pt = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        org.joml.Vector3f look = event.getCamera().getLookVector();
        double lx = look.x(), ly = look.y(), lz = look.z();
        Matrix4f matrix = event.getPoseStack().last().pose();
        Matrix3f normalMat = event.getPoseStack().last().normal();
        var buffers = mc.renderBuffers().bufferSource();

        // Pass 1: Volumetric Textured Dust Wall (Haboob) + Rolling Sand/Snow Clouds (with camera-cone frustum culling!)
        boolean drawDustWall = sandstormIntensity > 0.05F && skyExposure > 0.1F;
        boolean drawBlizzardWall = blizzardIntensity > 0.05F && skyExposure > 0.1F;
        if (!BILLOWS.isEmpty() || drawDustWall || drawBlizzardWall) {
            RenderType cloudRt = RenderType.entityTranslucent(ensureCloudTexture());
            VertexConsumer cv = buffers.getBuffer(cloudRt);
            boolean cloudEmitted = false;
            long dayTime = mc.level.getDayTime() % 24000L;
            boolean night = dayTime >= 13000L && dayTime <= 23000L;
            double timeSec = (mc.level.getGameTime() + pt) / 20.0;
            BleachWindModel.Sample wind = BleachWindModel.sample(timeSec, mc.level.getRainLevel(pt), mc.level.getThunderLevel(pt), currentClimate);

            if (drawDustWall || drawBlizzardWall) {
                boolean desert = drawDustWall;
                float intensity = desert ? sandstormIntensity : blizzardIntensity;
                Vec3 dir = wind.direction();
                Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
                double wallDist = desert ? Mth.lerp(intensity, 36.0, 14.5) : Mth.lerp(intensity, 36.0, 16.0);
                Vec3 playerPos = mc.player.getPosition(pt);
                Vec3 wallCenter = playerPos.subtract(dir.scale(wallDist));

                // 360-degree enveloping desert dust veil (frustum-culled so behind-camera panels pay zero GPU overdraw!)
                if (desert) {
                    int veilCount = 18;
                    float veilGain = 0.80F + 0.55F * sandstormGustWave;
                    for (int k = 0; k < veilCount; k++) {
                        double ang = (k / (double) veilCount) * Math.PI * 2.0 + timeSec * 0.11;
                        double dist = 10.5 + Math.sin(timeSec * 0.6 + k * 1.7) * 3.0;
                        double vy = 0.8 + (k % 3) * 2.3 + Math.cos(timeSec * 0.7 + k) * 0.7;
                        float rad = 6.2F + (k % 3) * 1.4F;
                        double rx = playerPos.x + Math.cos(ang) * dist - cam.x;
                        double ry = playerPos.y + vy - cam.y;
                        double rz = playerPos.z + Math.sin(ang) * dist - cam.z;
                        if (rx * lx + ry * ly + rz * lz < -rad * 1.15) continue;
                        int va = Math.max(0, Math.min(168, (int) (118.0F * intensity * veilGain)));
                        if (va > 6) {
                            int vr = night ? 116 : 186;
                            int vg = night ? 82 : 134;
                            int vb = night ? 44 : 74;
                            emitCloudBillboard(cv, matrix, normalMat, new Vec3(rx, ry, rz), rad,
                                    (float) (timeSec * 0.24 * (k % 2 == 0 ? 1 : -1) + k * 0.9), vr, vg, vb, va);
                            cloudEmitted = true;
                        }
                    }
                }

                // 3-tier sculpted cloud bank (frustum-culled per billboard!)
                for (int i = -6; i <= 6; i++) {
                    double sway = Math.sin(timeSec * 0.75 + i * 1.45) * 2.6;
                    double lateral = i * 6.2 + sway;
                    for (int tier = 0; tier < 3; tier++) {
                        double dome = Math.sin(i * 0.85 + timeSec * 0.35) * 2.2 + Math.cos(i * 1.65 - timeSec * 0.25) * 1.4;
                        double baseH = tier == 0 ? 2.2 : (tier == 1 ? 6.8 + dome * 0.45 : 12.2 + dome);
                        double hOff = baseH + Math.cos(timeSec * 0.65 + i * 0.95 + tier * 1.3) * 1.1;
                        double overhang = tier == 0 ? 2.2 : (tier == 2 ? 1.8 : 0.0);
                        double depthJitter = Math.sin(i * 2.1 + tier * 1.7) * 3.4 + overhang;
                        double rx = wallCenter.x + perp.x * lateral + dir.x * depthJitter - cam.x;
                        double ry = wallCenter.y + hOff - cam.y;
                        double rz = wallCenter.z + perp.z * lateral + dir.z * depthJitter - cam.z;
                        float radius = (tier == 0 ? 5.6F : (tier == 1 ? 7.2F : 6.4F)) * (0.88F + 0.24F * intensity);
                        if (rx * lx + ry * ly + rz * lz < -radius * 1.15) continue;
                        float edgeFade = 1.0F - Math.abs(i) / 7.2F;

                        int cr, cg, cb, a;
                        if (desert) {
                            if (tier == 0) {
                                cr = night ? 92 : 138; cg = night ? 62 : 90; cb = night ? 34 : 48;
                                a = (int) (162.0F * intensity * edgeFade);
                            } else if (tier == 1) {
                                cr = night ? 124 : 182; cg = night ? 86 : 126; cb = night ? 48 : 68;
                                a = (int) (136.0F * intensity * edgeFade);
                            } else {
                                cr = night ? 152 : 228; cg = night ? 114 : 186; cb = night ? 70 : 122;
                                a = (int) (108.0F * intensity * edgeFade);
                            }
                        } else {
                            cr = night ? 182 : 230; cg = night ? 198 : 242; cb = night ? 222 : 255;
                            a = (int) ((tier == 0 ? 125.0F : (tier == 1 ? 105.0F : 75.0F)) * intensity * edgeFade);
                        }
                        a = Math.max(0, Math.min(185, a));
                        if (a > 6) {
                            emitCloudBillboard(cv, matrix, normalMat, new Vec3(rx, ry, rz), radius,
                                    (float) (timeSec * 0.18 * (i % 2 == 0 ? 1 : -1) + i * 1.1 + tier * 1.7), cr, cg, cb, a);
                            cloudEmitted = true;
                        }
                    }
                }
            }

            // Rolling foreground & mid-ground dust/snow clouds (frustum-culled!)
            float gustBoost = currentClimate == BleachWindModel.BiomeClimate.DESERT_SANDSTORM ? (0.78F + 0.42F * sandstormGustWave) : 1.0F;
            for (int i = 0, sz = BILLOWS.size(); i < sz; i++) {
                CloudBillow b = BILLOWS.get(i);
                double life = Mth.clamp((b.age + pt) / b.maxAge, 0.0, 1.0);
                float radius = Mth.lerp((float) life, b.startRadius, b.endRadius);
                double rx = b.x + b.vx * pt - cam.x;
                double ry = b.y + b.vy * pt - cam.y;
                double rz = b.z + b.vz * pt - cam.z;
                if (rx * lx + ry * ly + rz * lz < -radius * 1.15) continue;
                double camDistSqr = rx * rx + ry * ry + rz * rz;
                if (camDistSqr < 4.0) continue;
                double camDist = Math.sqrt(camDistSqr);
                float env = (float) Math.sin(life * Math.PI);
                float nearFade = (float) Mth.clamp((camDist - 2.0) / 2.8, 0.0, 1.0);
                int a = Math.max(0, Math.min(172, (int) (b.maxAlpha * gustBoost * env * nearFade * 255.0F)));
                if (a <= 4) continue;
                float crScale = night ? 0.68F : 1.0F;
                emitCloudBillboard(cv, matrix, normalMat, new Vec3(rx, ry, rz), radius, b.spin + b.spinRate * pt,
                        (int) (b.r * crScale), (int) (b.g * crScale), (int) (b.b * crScale), a);
                cloudEmitted = true;
            }
            if (cloudEmitted) {
                buffers.endBatch(cloudRt);
            }
        }

        // Pass 2: Curved Wind Ribbons + Subtle Distant Rain / Snow / Sand Grains
        if (RIBBONS.isEmpty() && PARTICLES.isEmpty()) return;
        VertexConsumer vc = buffers.getBuffer(Types.RIBBON);
        boolean emitted = false;

        for (WindRibbon rb : RIBBONS) {
            double t = rb.age + pt;
            double life = Math.max(0.0, Math.min(1.0, t / rb.maxAge));
            float env = (float) Math.sin(life * Math.PI);
            float alpha = rb.maxAlpha * env;
            if (alpha <= 0.012F) continue;

            int segments = 8;
            double trailTicks = 8.5;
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

        float rain = mc.level.getRainLevel(pt);
        if (rain > 0.05F && !PARTICLES.isEmpty()) {
            long dayTime = mc.level.getDayTime() % 24000L;
            boolean night = dayTime >= 13000L && dayTime <= 23000L;
            // Cool slate-blue matching vanilla Minecraft rain cleanly (zero harsh white sticks!)
            int rr = night ? 82 : 112;
            int rg = night ? 106 : 142;
            int rbCol = night ? 162 : 206;

            for (StormParticle p : PARTICLES) {
                double life = Math.max(0.0, Math.min(1.0, (p.age + pt) / p.maxAge));
                float fade = (float) Math.sin(life * Math.PI) * rain;
                float baseAlpha = switch (p.kind) {
                    case SAND_GRAIN -> 185.0F;
                    case BLIZZARD_SNOW -> 170.0F;
                    case RAIN -> 72.0F;
                };
                int a = Math.max(0, Math.min(200, (int) (baseAlpha * fade)));
                if (a <= 4) continue;

                Vec3 head = new Vec3(p.x + p.vx * pt, p.y + p.vy * pt, p.z + p.vz * pt).subtract(cam);
                // Never draw giant close-up rectangles right on the camera lens!
                if (p.kind == ParticleKind.SAND_GRAIN && head.lengthSqr() < 2.8 * 2.8) continue;
                Vec3 vel = new Vec3(p.vx, p.vy, p.vz);
                double vLen = vel.length();
                if (vLen < 1.0e-4) continue;
                Vec3 tail = head.subtract(vel.scale(p.length / vLen));
                Vec3 view = head.normalize();
                Vec3 side = vel.cross(view);
                double sl = side.length();
                if (sl < 1.0e-4) continue;
                side = side.scale(p.width / sl);

                int cr, cg, cb;
                if (p.kind == ParticleKind.SAND_GRAIN) {
                    cr = night ? 172 : 244;
                    cg = night ? 136 : 204;
                    cb = night ? 86 : 132;
                } else if (p.kind == ParticleKind.BLIZZARD_SNOW) {
                    cr = night ? 196 : 234;
                    cg = night ? 214 : 244;
                    cb = 255;
                } else {
                    cr = rr; cg = rg; cb = rbCol;
                }
                emitQuad(vc, matrix, head.add(side), head.subtract(side), tail.subtract(side), tail.add(side), cr, cg, cb, a);
                emitted = true;
            }
        }

        if (emitted) {
            buffers.endBatch(Types.RIBBON);
        }
    }

    private static void emitCloudBillboard(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 relCenter,
                                           float radius, float spinRad, int r, int g, int b, int a) {
        double dist = relCenter.length();
        if (dist < 0.2) return;
        Vec3 toCam = relCenter.scale(-1.0 / dist);
        Vec3 upRef = Math.abs(toCam.y) < 0.94 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right0 = upRef.cross(toCam).normalize();
        Vec3 up0 = toCam.cross(right0).normalize();
        float cs = Mth.cos(spinRad);
        float sn = Mth.sin(spinRad);
        Vec3 right = right0.scale(cs).add(up0.scale(sn)).scale(radius);
        Vec3 up = up0.scale(cs).subtract(right0.scale(sn)).scale(radius);

        Vec3 v0 = relCenter.subtract(right).subtract(up);
        Vec3 v1 = relCenter.add(right).subtract(up);
        Vec3 v2 = relCenter.add(right).add(up);
        Vec3 v3 = relCenter.subtract(right).add(up);

        int light = LightTexture.FULL_BRIGHT;
        vc.vertex(m, (float) v0.x, (float) v0.y, (float) v0.z).color(r, g, b, a).uv(0F, 1F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
        vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).uv(1F, 1F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
        vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).uv(1F, 0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
        vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).uv(0F, 0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f m, Vec3 v1, Vec3 v2, Vec3 v3, Vec3 v4, int r, int g, int b, int a) {
        vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, a).endVertex();
    }
}
