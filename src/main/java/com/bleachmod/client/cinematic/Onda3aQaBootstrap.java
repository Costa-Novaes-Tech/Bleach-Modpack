package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.gui.CharacterAppearanceScreen;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

/**
 * Dev-only visual audit harness for Onda 3A (Items 12 & 13):
 * Captures 5 real Oculus + Photon screenshots proving:
 *  1) Articulated Humanoid v7 + Shinigami Yari + Skin Layers 3D + 3D accessories in 3rd-person RPG OTS
 *  2) Front close-up of Articulated Humanoid v7 showing 3D skin layers + modular 3D accessories & grounded feet
 *  3) Articulated Humanoid v7 wearing segmented Netherite armor + Elytra + Shinigami Yari
 *  4) CharacterAppearanceScreen (New Game / Appearance Editor) with live 3D Skin Layers & 3D accessories UI
 *  5) Iconic QuestNpcEntity lineup (Kenpachi, Kyoraku, Ulquiorra, Ichigo) with 3D extruded skin layers & 3D accessories
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class Onda3aQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static int stage = 0;
    private static int waitTicks = 0;
    private static boolean initialized = false;
    private static boolean finished = false;
    private static File outDir;
    private static AppearanceData previewLook;

    private Onda3aQaBootstrap() { }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished) return;
        if (FMLEnvironment.production || !Boolean.getBoolean("bleachmod.onda3aQa")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.hasSingleplayerServer()) return;
        if (!BenihimeQaBootstrap.automatedFinished()) return;

        if (!initialized) {
            initialized = true;
            Path repoRoot = findRepoRoot(mc.gameDirectory.toPath());
            outDir = repoRoot.resolve("output").resolve("onda3a_audit").toFile();
            outDir.mkdirs();

            mc.options.pauseOnLostFocus = false;
            mc.options.renderDistance().set(8);
            mc.options.hideGui = false;
            ClientVisualConfig.ARTICULATED_HUMANOID.set(true);
            ClientVisualConfig.RPG_CAMERA_MODE.set(ClientVisualConfig.RpgCameraMode.OTS);

            // Prepare a rich SkinCompositor + 3D Layers + modular 3D accessories look for the player
            previewLook = new AppearanceData();
            previewLook.applyDefaults(AppearanceCatalog.get(), "shinigami");
            previewLook.setUseVanillaSkin(false);
            previewLook.setSkinLayers3d(true);
            previewLook.setAccSpikyHair(true);
            previewLook.setAccEyepatch(true);
            previewLook.setHairColor(0xE67828);
            AppearanceClient.preview(mc.player.getUUID(), previewLook);

            stage = 1;
            waitTicks = 25;
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            case 1 -> {
                // Scene 1: Articulated Humanoid v7 + Shinigami Yari + Skin Layers 3D in 3rd-person RPG OTS
                mc.options.hideGui = false;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(0F, 8F);
                setupPlayer(mc, 0.5, -60.0, 0.5, 0F, 8F, 6000,
                        new ItemStack(ModItems.SHINIGAMI_YARI.get()),
                        ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                stage = 2;
                waitTicks = 25;
            }
            case 2 -> {
                grab(mc, "01_humanoid_v7_yari_ots.png");
                // Scene 2: Front close-up with Horns + Face Bangs + Beard + Eyepatch + Skin Layers 3D
                previewLook.setAccHorns(true);
                previewLook.setAccFaceBangs(true);
                previewLook.setAccSpikyHair(true);
                previewLook.setAccBeard(true);
                previewLook.setAccEyepatch(true);
                previewLook.setHairColor(0x1E222E);
                AppearanceClient.preview(mc.player.getUUID(), previewLook);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                setupPlayer(mc, 0.5, -60.0, 0.5, 0F, 4F, 6000,
                        new ItemStack(ModItems.SHINIGAMI_YARI.get()),
                        ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                stage = 3;
                waitTicks = 25;
            }
            case 3 -> {
                grab(mc, "02_humanoid_v7_front_accessories.png");
                // Scene 3: Segmented Vanilla Armor + Elytra on Articulated Humanoid v7
                previewLook.setAccHorns(false);
                previewLook.setAccBeard(false);
                AppearanceClient.preview(mc.player.getUUID(), previewLook);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                RpgCameraController.steerCameraAngles(18F, 10F);
                setupPlayer(mc, 0.5, -60.0, 0.5, 0F, 8F, 6000,
                        new ItemStack(ModItems.SHINIGAMI_YARI.get()),
                        new ItemStack(Items.NETHERITE_HELMET),
                        new ItemStack(Items.ELYTRA),
                        new ItemStack(Items.NETHERITE_LEGGINGS),
                        new ItemStack(Items.NETHERITE_BOOTS));
                stage = 4;
                waitTicks = 25;
            }
            case 4 -> {
                grab(mc, "03_humanoid_v7_armor_elytra.png");
                // Scene 4: CharacterAppearanceScreen with live 3D Skin Layers & modular 3D accessories toggles!
                setupPlayer(mc, 0.5, -60.0, 0.5, 0F, 4F, 6000,
                        ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                mc.options.hideGui = true;
                mc.getToasts().clear();
                com.bleachmod.common.data.PlayerCapability.get(mc.player).ifPresent(d -> {
                    d.getAppearance().applyDefaults(AppearanceCatalog.get(), "shinigami");
                    d.getAppearance().setUseVanillaSkin(false);
                    d.getAppearance().setSkinLayers3d(true);
                    d.getAppearance().setAccHorns(true);
                    d.getAppearance().setAccSpikyHair(true);
                    d.getAppearance().setAccEyepatch(true);
                    d.getAppearance().setHairColor(0xE67828);
                });
                CharacterAppearanceScreen screen = new CharacterAppearanceScreen("shinigami", false);
                mc.setScreen(screen);
                stage = 5;
                waitTicks = 25;
            }
            case 5 -> {
                grab(mc, "04_character_creator_skin3d.png");
                mc.setScreen(null);
                AppearanceClient.endPreview();
                // Scene 5: Iconic QuestNpcEntity lineup with 3D extruded Skin Layers + signature 3D accessories!
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                setupPlayer(mc, 0.5, -60.0, 0.5, 0F, 6F, 6000,
                        ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
                spawnNpcLineup(mc);
                stage = 6;
                waitTicks = 30;
            }
            case 6 -> {
                grab(mc, "05_npcs_skin3d_showcase.png");
                LOG.info("Onda3aQa: ALL 5 screenshots saved to {}", outDir.getAbsolutePath());
                finished = true;
                mc.stop();
            }
        }
    }

    private static void setupPlayer(Minecraft mc, double x, double y, double z, float yaw, float pitch, long dayTime,
                                    ItemStack mainHand, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(dayTime);
            level.setWeatherParameters(12000, 0, false, false);
            var p = server.getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.setItemSlot(EquipmentSlot.MAINHAND, mainHand.copy());
                p.setItemSlot(EquipmentSlot.HEAD, head.copy());
                p.setItemSlot(EquipmentSlot.CHEST, chest.copy());
                p.setItemSlot(EquipmentSlot.LEGS, legs.copy());
                p.setItemSlot(EquipmentSlot.FEET, feet.copy());
                p.teleportTo(level, x, y, z, yaw, pitch);
                p.setYHeadRot(yaw);
                p.setYBodyRot(yaw);
            }
        });
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yHeadRot = yaw;
        mc.player.yBodyRot = yaw;
    }

    private static void spawnNpcLineup(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            List<String> ids = List.of("kenpachi", "kyoraku", "ulquiorra", "ichigo");
            double[] xs = new double[]{-1.8, -0.6, 0.8, 2.0};
            for (int i = 0; i < ids.size(); i++) {
                RegistryObject<EntityType<QuestNpcEntity>> reg = ModEntities.questNpcs().get(ids.get(i));
                if (reg == null || !reg.isPresent()) continue;
                QuestNpcEntity npc = reg.get().create(level);
                if (npc == null) continue;
                npc.moveTo(xs[i], -60.0, 4.6, 180.0F, 0.0F);
                npc.setYHeadRot(180.0F);
                npc.setYBodyRot(180.0F);
                npc.setNoAi(true);
                level.addFreshEntity(npc);
            }
        });
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(outDir, name, mc.getMainRenderTarget(),
                msg -> LOG.info("Onda3aQa screenshot {} | fps={}", name, mc.getFps()));
    }

    private static Path findRepoRoot(Path gameDir) {
        Path p = gameDir.toAbsolutePath().normalize();
        for (int i = 0; i < 4 && p != null; i++) {
            if (p.resolve("build.gradle").toFile().isFile()) return p;
            p = p.getParent();
        }
        return gameDir;
    }
}
