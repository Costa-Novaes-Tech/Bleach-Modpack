package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.compat.PhotonPilotBridge;
import com.bleachmod.client.model.RyujinSmokeV21Material;
import com.bleachmod.client.model.RyujinSolarShader;
import com.bleachmod.common.visual.RyujinSealFlow;
import com.bleachmod.init.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dev-only Step 3 visual audit & FPS benchmark harness: pastes both MineMap.AI dioramas (Soul Society + Hueco Mundo),
 * captures all 5 environment shots, ALL 6 canonical beats of the complete Ryujin Bankai (eye flames,
 * fire wall + v16 sun + living smoke, v21 skull formation, skull devouring sun at sunset & night,
 * sealed charred blade), and 3 Benihime v8 beats (crawl, final day, final night), writes benchmark.json, then exits cleanly.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ShaderDioramaQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static int stage = 0;
    private static int waitTicks = 0;
    private static boolean pasted = false;
    private static boolean finished = false;
    private static File outDir;
    private static long lastRenderNanos = 0L;
    private static final List<Double> frameMsSamples = new ArrayList<>(512);
    private static final List<String> benchEntries = new ArrayList<>(16);
    private static final List<Double> allAvgFps = new ArrayList<>(16);

    private ShaderDioramaQaBootstrap() { }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pasted || finished) return;
        if (FMLEnvironment.production || !Boolean.getBoolean("bleachmod.shaderDioramaQa")) return;
        long now = System.nanoTime();
        if (lastRenderNanos != 0L) {
            double dtMs = (now - lastRenderNanos) / 1_000_000.0;
            // Filter one-off teleport / screenshot disk stalls (>400ms) to measure steady-state rendering
            if (dtMs > 0.5 && dtMs < 400.0) {
                frameMsSamples.add(dtMs);
            }
        }
        lastRenderNanos = now;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished) return;
        if (FMLEnvironment.production || !Boolean.getBoolean("bleachmod.shaderDioramaQa")) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!pasted) {
            pasted = true;
            String label = System.getProperty("bleachmod.shaderDioramaLabel", "base");
            Path repoRoot = findRepoRoot(mc.gameDirectory.toPath());
            outDir = repoRoot.resolve("output").resolve("step3_shader_qa").resolve(label).toFile();
            outDir.mkdirs();

            mc.options.pauseOnLostFocus = false;
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.options.renderDistance().set(8);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            if (PhotonPilotBridge.available()) {
                ClientVisualConfig.PHOTON_PILOT.set(true);
            }
            boolean hasV16Atlas = mc.getResourceManager().getResource(Reference.id("ryujin_solar_atlas_v16.json")).isPresent();
            boolean hasV15Audio = mc.getResourceManager().getResource(Reference.id("ryujin_audio_15s.json")).isPresent();
            LOG.info("ShaderDioramaQa: profile='{}' photonAvail={} photonOn={} lightBackend={} ryujinV14={} v21Active={} v16Atlas={} v15Audio={} solarShader={}",
                    label, PhotonPilotBridge.available(), ClientVisualConfig.PHOTON_PILOT.get(), RyujinSolarLight.backend(),
                    RyujinSealFlow.enabled(), RyujinSmokeV21Material.active(), hasV16Atlas, hasV15Audio, RyujinSolarShader.status());

            Path schemDir = repoRoot.resolve("tools").resolve("antigravity").resolve("minemap_dioramas");
            Path ssSchem = schemDir.resolve("testes-de-shaders-soul-society-diorama.schem");
            Path hmSchem = schemDir.resolve("testes-de-shaders-hueco-mundo-diorama.schem");
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                ServerLevel level = server.overworld();
                int ssCount = pasteSpongeSchem(level, ssSchem, new BlockPos(0, -63, 0));
                int hmCount = pasteSpongeSchem(level, hmSchem, new BlockPos(112, -63, 0));
                int[][] lanternPosts = {
                        {20, -57, 28}, {27, -57, 28}, {20, -57, 36}, {27, -57, 36},
                        {5, -57, 28}, {12, -57, 28}, {35, -57, 28}, {42, -57, 28},
                        {5, -57, 36}, {12, -57, 36}, {35, -57, 36}, {42, -57, 36},
                        {8, -57, 44}, {18, -57, 44}, {29, -57, 44}, {39, -57, 44}
                };
                for (int[] p : lanternPosts) {
                    level.setBlock(new BlockPos(p[0], p[1], p[2]), Blocks.LANTERN.defaultBlockState(), 2);
                }
                LOG.info("ShaderDioramaQa: pasted Soul Society ({} blocks + {} lanterns) and Hueco Mundo ({} blocks)",
                        ssCount, lanternPosts.length, hmCount);
            });
            stage = 1;
            waitTicks = 60;
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            // --- Environment Dioramas (01..05) ---
            case 1 -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setupEnv(mc, 23.5, -56.6, 42.5, 180F, 6F, 6000, false, true, ItemStack.EMPTY);
                stage = 2;
                waitTicks = 40;
            }
            case 2 -> {
                grab(mc, "01_soul_society_day.png");
                setupEnv(mc, 23.5, -56.6, 42.5, 180F, 6F, 12540, false, true, ItemStack.EMPTY);
                stage = 3;
                waitTicks = 30;
            }
            case 3 -> {
                grab(mc, "02_soul_society_sunset.png");
                setupEnv(mc, 23.5, -56.6, 42.5, 180F, 6F, 18000, false, true, ItemStack.EMPTY);
                stage = 4;
                waitTicks = 30;
            }
            case 4 -> {
                grab(mc, "03_soul_society_night.png");
                setupEnv(mc, 23.5, -56.6, 42.5, 180F, 6F, 18000, true, true, ItemStack.EMPTY);
                stage = 5;
                waitTicks = 40;
            }
            case 5 -> {
                grab(mc, "04_soul_society_rain.png");
                setupEnv(mc, 136.0, -56.8, 42.5, 180F, -4F, 18000, false, true, ItemStack.EMPTY);
                stage = 6;
                waitTicks = 45;
            }
            case 6 -> {
                grab(mc, "05_hueco_mundo_night.png");
                // --- Complete Ryujin Bankai Sunset Sequence (unobstructed arena at X=-40, Z=0 so v21 skull is 100% clear) ---
                mc.options.hideGui = false;
                setupEnv(mc, -40.0, -60.0, 0.0, 0F, 0F, 12540, false, false, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                stage = 7;
                waitTicks = 30;
            }
            case 7 -> {
                startRyujin(mc, -40.0, -60.0, 0.0, 0F);
                stage = 8;
            }
            case 8 -> {
                if (RyujinBankaiEntranceClient.localPlaybackTick() >= 28) {
                    grab(mc, "R01_ryujin_eye_t028.png");
                    stage = 9;
                }
            }
            case 9 -> {
                if (RyujinBankaiEntranceClient.localPlaybackTick() >= 125) {
                    grab(mc, "R02_ryujin_sun_wall_t125.png");
                    stage = 10;
                }
            }
            case 10 -> {
                if (RyujinBankaiEntranceClient.localPlaybackTick() >= 180) {
                    grab(mc, "R03_ryujin_skull_form_t180.png");
                    stage = 11;
                }
            }
            case 11 -> {
                if (RyujinBankaiEntranceClient.localPlaybackTick() >= 199) {
                    grab(mc, "R04_ryujin_skull_bite_t199.png");
                    stage = 12;
                }
            }
            case 12 -> {
                if (RyujinBankaiEntranceClient.localPlaybackTick() >= 235) {
                    grab(mc, "R05_ryujin_seal_blade_t235.png");
                    RyujinBankaiEntranceClient.clear();
                    // --- Ryujin Bankai Night Bite Check ---
                    setupEnv(mc, -40.0, -60.0, 0.0, 0F, 0F, 18000, false, false, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
                    stage = 13;
                    waitTicks = 30;
                }
            }
            case 13 -> {
                startRyujin(mc, -40.0, -60.0, 0.0, 0F);
                stage = 14;
            }
            case 14 -> {
                if (RyujinBankaiEntranceClient.localPlaybackTick() >= 199) {
                    grab(mc, "R06_ryujin_night_bite_t199.png");
                    RyujinBankaiEntranceClient.clear();
                    // --- Benihime v8 Day (crawl + final) in Soul Society Courtyard ---
                    setupEnv(mc, 24.0, -60.0, 21.0, 0F, 0F, 6000, false, false, new ItemStack(ModItems.BENIHIME.get()));
                    stage = 15;
                    waitTicks = 30;
                }
            }
            case 15 -> {
                startBenihime(mc, 24.0, -60.0, 21.0, 0F);
                stage = 16;
                waitTicks = 300;
            }
            case 16 -> {
                grab(mc, "B01_benihime_crawl_t300.png");
                stage = 17;
                waitTicks = 180;
            }
            case 17 -> {
                grab(mc, "B02_benihime_final_day_t480.png");
                endBenihime(mc);
                // --- Benihime v8 Night in Soul Society Courtyard ---
                setupEnv(mc, 24.0, -60.0, 21.0, 0F, 0F, 18000, false, false, new ItemStack(ModItems.BENIHIME.get()));
                stage = 18;
                waitTicks = 30;
            }
            case 18 -> {
                startBenihime(mc, 24.0, -60.0, 21.0, 0F);
                stage = 19;
                waitTicks = 480;
            }
            case 19 -> {
                grab(mc, "B03_benihime_final_night_t480.png");
                endBenihime(mc);
                PhotonPilotBridge.clear();
                stage = 20;
                waitTicks = 25;
            }
            case 20 -> {
                finished = true;
                mc.options.hideGui = false;
                writeBenchmarkSummary(mc);
                LOG.info("ShaderDioramaQaBootstrap: ALL 14 CAPTURES COMPLETE -> {}", outDir);
                mc.stop();
            }
        }
    }

    private static void setupEnv(Minecraft mc, double x, double y, double z, float yaw, float pitch, long dayTime, boolean rain, boolean flying, ItemStack mainHand) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(dayTime);
            if (rain) {
                level.setWeatherParameters(0, 6000, true, true);
            } else {
                level.setWeatherParameters(6000, 0, false, false);
            }
            var sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                sp.getAbilities().flying = flying;
                sp.onUpdateAbilities();
                sp.setItemSlot(EquipmentSlot.MAINHAND, mainHand);
                sp.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                sp.teleportTo(level, x, y, z, yaw, pitch);
                sp.yBodyRot = yaw;
                sp.yRotO = yaw;
            }
        });
    }

    private static void startRyujin(Minecraft mc, double x, double y, double z, float yaw) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("duration", 320);
        tag.putInt("elapsed", 0);
        tag.putDouble("x", x);
        tag.putDouble("y", y);
        tag.putDouble("z", z);
        tag.putFloat("yaw", yaw);
        RyujinBankaiEntranceClient.accept(mc.player.getId(), tag);
    }

    private static void startBenihime(Minecraft mc, double x, double y, double z, float yaw) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("duration", 560);
        tag.putInt("elapsed", 0);
        tag.putDouble("x", x);
        tag.putDouble("y", y);
        tag.putDouble("z", z);
        tag.putFloat("yaw", yaw);
        tag.putFloat("stageYaw", yaw);
        BenihimeEntranceClient.accept(mc.player.getId(), tag);
    }

    private static void endBenihime(Minecraft mc) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("duration", 0);
        tag.putInt("elapsed", 560);
        BenihimeEntranceClient.accept(mc.player.getId(), tag);
    }

    private static void grab(Minecraft mc, String filename) {
        recordSceneBench(mc, filename);
        Screenshot.grab(outDir, filename, mc.getMainRenderTarget(),
                msg -> LOG.info("ShaderDioramaQa screenshot {}: {}", filename, msg.getString()));
        frameMsSamples.clear();
        lastRenderNanos = 0L;
    }

    private static void recordSceneBench(Minecraft mc, String sceneName) {
        int n = frameMsSamples.size();
        double avgMs = 0.0;
        double p95Ms = 0.0;
        double avgFps = mc.getFps();
        if (n >= 4) {
            // Skip initial 2 warm-up frames right after teleport/weather switch
            int start = Math.min(2, n / 4);
            List<Double> trimmed = new ArrayList<>(frameMsSamples.subList(start, n));
            double sum = 0.0;
            for (double v : trimmed) sum += v;
            avgMs = sum / trimmed.size();
            Collections.sort(trimmed);
            p95Ms = trimmed.get(Math.min(trimmed.size() - 1, (int) Math.floor(trimmed.size() * 0.95)));
            avgFps = avgMs > 0.01 ? (1000.0 / avgMs) : mc.getFps();
        }
        allAvgFps.add(avgFps);
        String json = String.format(Locale.ROOT,
                "  {\"scene\":\"%s\",\"avgFps\":%.1f,\"avgMs\":%.2f,\"p95Ms\":%.2f,\"mcFps\":%d,\"samples\":%d}",
                sceneName, avgFps, avgMs, p95Ms, mc.getFps(), n);
        benchEntries.add(json);
        LOG.info("ShaderDioramaBench {}: avgFps={} avgMs={} p95Ms={} mcFps={} samples={}",
                sceneName, String.format(Locale.ROOT, "%.1f", avgFps),
                String.format(Locale.ROOT, "%.2f", avgMs),
                String.format(Locale.ROOT, "%.2f", p95Ms), mc.getFps(), n);
    }

    private static void writeBenchmarkSummary(Minecraft mc) {
        double meanFps = 0.0;
        for (double f : allAvgFps) meanFps += f;
        if (!allAvgFps.isEmpty()) meanFps /= allAvgFps.size();
        String label = System.getProperty("bleachmod.shaderDioramaLabel", "base");
        String body = "{\n"
                + "  \"label\": \"" + label + "\",\n"
                + "  \"width\": " + mc.getWindow().getWidth() + ",\n"
                + "  \"height\": " + mc.getWindow().getHeight() + ",\n"
                + "  \"renderDistance\": " + mc.options.renderDistance().get() + ",\n"
                + String.format(Locale.ROOT, "  \"overallMeanFps\": %.1f,\n", meanFps)
                + "  \"scenes\": [\n" + String.join(",\n", benchEntries) + "\n  ]\n"
                + "}\n";
        try {
            Files.writeString(outDir.toPath().resolve("benchmark.json"), body);
            LOG.info("ShaderDioramaBench OVERALL ({}): meanFps={}", label, String.format(Locale.ROOT, "%.1f", meanFps));
        } catch (Exception e) {
            LOG.warn("Could not write benchmark.json", e);
        }
    }

    private static Path findRepoRoot(Path start) {
        Path cur = start.toAbsolutePath();
        for (int i = 0; i < 6 && cur != null; i++) {
            if (Files.isDirectory(cur.resolve("tools").resolve("antigravity").resolve("minemap_dioramas"))) {
                return cur;
            }
            cur = cur.getParent();
        }
        return start.toAbsolutePath();
    }

    /** Minimal Sponge Schematic v2 (.schem) block paster for dev QA worlds (no WorldEdit needed). */
    private static int pasteSpongeSchem(ServerLevel level, Path schemPath, BlockPos origin) {
        if (!Files.isRegularFile(schemPath)) {
            LOG.warn("ShaderDioramaQa: schematic not found: {}", schemPath);
            return 0;
        }
        try (InputStream in = Files.newInputStream(schemPath)) {
            CompoundTag root = NbtIo.readCompressed(in);
            int width = root.getShort("Width") & 0xFFFF;
            int height = root.getShort("Height") & 0xFFFF;
            int length = root.getShort("Length") & 0xFFFF;
            CompoundTag paletteTag = root.getCompound("Palette");
            Map<Integer, BlockState> palette = new HashMap<>();
            var lookup = level.holderLookup(Registries.BLOCK);
            for (String key : paletteTag.getAllKeys()) {
                int id = paletteTag.getInt(key);
                try {
                    palette.put(id, BlockStateParser.parseForBlock(lookup, key, false).blockState());
                } catch (Exception ex) {
                    palette.put(id, Blocks.AIR.defaultBlockState());
                }
            }
            byte[] data = root.getByteArray("BlockData");
            int placed = 0;
            int idx = 0;
            int total = width * height * length;
            for (int blockIndex = 0; blockIndex < total && idx < data.length; blockIndex++) {
                int value = 0;
                int shift = 0;
                while (idx < data.length) {
                    int b = data[idx++] & 0xFF;
                    value |= (b & 0x7F) << shift;
                    if ((b & 0x80) == 0) break;
                    shift += 7;
                }
                int y = blockIndex / (width * length);
                int rem = blockIndex % (width * length);
                int z = rem / width;
                int x = rem % width;
                BlockState state = palette.getOrDefault(value, Blocks.AIR.defaultBlockState());
                if (!state.isAir()) {
                    level.setBlock(origin.offset(x, y, z), state, 2);
                    placed++;
                }
            }
            return placed;
        } catch (Exception ex) {
            LOG.error("ShaderDioramaQa: failed to paste {}", schemPath, ex);
            return 0;
        }
    }
}
