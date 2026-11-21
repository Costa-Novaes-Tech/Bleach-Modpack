package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.model.ShunpoVisuals;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.c2s.DodgeC2S;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/**
 * Automated real-client QA runner for Shunpo: switches to 3rd person, runs /bleachdev progress shunpo,
 * triggers DodgeC2S (Alt dash upgrade), and captures per-tick screenshots + telemetry.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ShunpoQaSequence {
    private static int phase = 0; // 0: init, 1: wait setup, 2: trigger, 3..15: capture ticks 0..12, 16: done
    private static int wait = 0;
    private static volatile boolean setupDone = false;
    private static volatile String failure;
    private static Path out;
    private static double startX, startY, startZ;

    private ShunpoQaSequence() { }

    private static boolean enabled() {
        var mc = Minecraft.getInstance();
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.shunpoQa")
                && Boolean.getBoolean("bleachmod.benihimeQa")
                && mc.hasSingleplayerServer()
                && mc.player != null
                && mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("Benihime-QA-68-");
    }

    private static boolean raceConfirmed;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || net.minecraftforge.fml.loading.FMLEnvironment.production
                || !Boolean.getBoolean("bleachmod.shunpoQa")) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
            mc.options.onboardAccessibility = false;
            mc.options.save();
            mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
            return;
        }
        if (!enabled()) {
            return;
        }
        if (!raceConfirmed && mc.screen instanceof com.bleachmod.client.gui.ConfirmRaceScreen) {
            raceConfirmed = true;
            com.bleachmod.common.network.NetworkHandler.sendToServer(
                    new com.bleachmod.common.network.c2s.ConfirmCharacterC2S("shinigami", new net.minecraft.nbt.CompoundTag()));
            mc.setScreen(null);
            return;
        }
        if (!BenihimeQaBootstrap.automatedFinished() || phase >= 23) {
            return;
        }
        if (out == null) {
            out = mc.gameDirectory.toPath().resolve("shunpo-qa/" + System.currentTimeMillis());
            try {
                Files.createDirectories(out);
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
            com.mojang.logging.LogUtils.getLogger().info("SHUNPO_QA output={}", out.toAbsolutePath());
        }

        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (phase == 0) {
            mc.options.broadcastOptions();
            var server = mc.getSingleplayerServer();
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                try {
                    var p = server.getPlayerList().getPlayer(uuid);
                    if (p == null) throw new IllegalStateException("Player missing");
                    var source = p.createCommandSourceStack().withPermission(2);
                    var dispatcher = server.getCommands().getDispatcher();
                    dispatcher.execute("bleachdev kit shinigami asauchi", source);
                    dispatcher.execute("bleachdev cheats off", source);
                    dispatcher.execute("bleachdev progress shunpo", source);
                    var d = SyncHelper.require(p);
                    d.getCharacter().setMastery("hoho", "shunpo", 80.0D);
                    d.getResources().fillReiatsu();
                    d.getStatus().clearCooldowns();
                    p.setYRot(0.0F);
                    p.setXRot(0.0F);
                    SyncHelper.full(p);
                } catch (Exception ex) {
                    failure = ex.toString();
                } finally {
                    setupDone = true;
                }
            });
            phase = 1;
            wait = 0;
            return;
        }

        if (phase == 1) {
            wait++;
            if (!setupDone || wait < 60) return;
            mc.gui.getChat().clearMessages(false);
            mc.player.setYRot(0.0F);
            mc.player.setXRot(18.0F);
            mc.player.yBodyRot = 0.0F;
            mc.player.yHeadRot = 0.0F;
            startX = mc.player.getX();
            startY = mc.player.getY();
            startZ = mc.player.getZ();
            recordFrame("frame_00_before", -1, mc);
            phase = 2;
            return;
        }

        if (phase == 2) {
            // Trigger exact same packet as pressing Left Alt
            NetworkHandler.sendToServer(new DodgeC2S(1, 0));
            phase = 3;
            wait = 0;
            return;
        }

        if (phase >= 3 && phase <= 22) {
            int t = phase - 3; // 0..19
            String name = String.format(Locale.ROOT, "frame_%02d_tick%02d", t + 1, t);
            recordFrame(name, t, mc);
            phase++;
            if (phase == 23) {
                if (Boolean.getBoolean("bleachmod.qaAutoExit")) {
                    mc.stop();
                }
            }
        }
    }

    private static void recordFrame(String name, int t, Minecraft mc) {
        var player = mc.player;
        var data = PlayerCapability.get(player).orElse(null);
        var view = ShunpoVisuals.activeView(player, 0.0F);
        boolean vanished = view != null && ShunpoVisuals.isVanishedAt(
                (float) (player.level().getGameTime() - view.startTick()), view.duration());
        double dist = Math.sqrt(
                Math.pow(player.getX() - startX, 2)
                        + Math.pow(player.getY() - startY, 2)
                        + Math.pow(player.getZ() - startZ, 2));
        String line = String.format(Locale.ROOT,
                "%s tick=%d pos=(%.2f,%.2f,%.2f) dist=%.2f race=%s skill=%d pe=%.1f stam=%.1f cd=%d hoho=%.1f viewActive=%s vanished=%s failure=%s\n",
                name, t,
                player.getX(), player.getY(), player.getZ(), dist,
                data != null ? data.getCharacter().getRace() : "null",
                data != null ? data.getSkills().getLevel("shunpo") : -1,
                data != null ? data.getResources().getCurrentReiatsu() : -1.0F,
                data != null ? data.getResources().getStamina() : -1.0F,
                data != null ? data.getStatus().getShunpoCooldownTicks() : -1,
                data != null ? data.getCharacter().getMastery("hoho", "shunpo") : -1.0D,
                view != null, vanished, failure);
        try {
            Files.writeString(out.resolve("results.txt"), line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        Screenshot.grab(out.toFile(), name + ".png", mc.getMainRenderTarget(), ignored -> { });
        com.mojang.logging.LogUtils.getLogger().info("SHUNPO_QA {}", line.trim());
    }
}
