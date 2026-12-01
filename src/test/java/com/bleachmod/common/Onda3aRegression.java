package com.bleachmod.common;

import com.bleachmod.client.model.NpcSkinLayers3DLayer;
import com.bleachmod.client.model.SkinLayers3DMeshBuilder;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.visual.HumanoidClipResolver;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Offline unit/regression checks for Onda 3A (Items 12 & 13):
 * - Promoted Articulated Humanoid v7 Classic & Slim geos + 53-clip animation asset
 * - HumanoidClipResolver deterministic state machine (base + Shinigami Yari 5-hit combo & guard)
 * - AppearanceData 3D skin layers & modular 3D accessories NBT persistence
 * - QuestNpcEntity signature 3D accessory mapping
 */
public final class Onda3aRegression {
    private Onda3aRegression() { }

    public static void promotedHumanoidV7AssetsIntegrity() {
        try {
            Path classicGeo = Path.of("src/main/resources/assets/bleachmod/geo/bleach_humanoid_v7_classic.geo.json");
            Path slimGeo = Path.of("src/main/resources/assets/bleachmod/geo/bleach_humanoid_v7_slim.geo.json");
            Path animPath = Path.of("src/main/resources/assets/bleachmod/animations/bleach_humanoid_v7.animation.json");
            check(Files.isRegularFile(classicGeo), "bleach_humanoid_v7_classic.geo.json missing");
            check(Files.isRegularFile(slimGeo), "bleach_humanoid_v7_slim.geo.json missing");
            check(Files.isRegularFile(animPath), "bleach_humanoid_v7.animation.json missing");

            for (Path geoPath : List.of(classicGeo, slimGeo)) {
                JsonObject root = JsonParser.parseString(Files.readString(geoPath)).getAsJsonObject();
                JsonArray geos = root.getAsJsonArray("minecraft:geometry");
                check(geos != null && !geos.isEmpty(), "Empty minecraft:geometry in " + geoPath);
                JsonArray bones = geos.get(0).getAsJsonObject().getAsJsonArray("bones");
                check(bones != null && bones.size() == 20, "Expected 20 bones in " + geoPath + ", found " + (bones == null ? 0 : bones.size()));
                Set<String> boneNames = new HashSet<>();
                for (var b : bones) boneNames.add(b.getAsJsonObject().get("name").getAsString());
                for (String req : List.of("root", "hips", "spine", "chest", "head",
                        "arm_upper_right", "arm_lower_right", "socket_weapon_right",
                        "arm_upper_left", "arm_lower_left", "socket_weapon_left",
                        "leg_upper_right", "leg_lower_right", "leg_upper_left", "leg_lower_left")) {
                    check(boneNames.contains(req), "Missing required bone " + req + " in " + geoPath);
                }
                // Verify standard Minecraft 64x64 player skin base-layer UV origins (prevents transparent overlay UVs!)
                for (var b : bones) {
                    JsonObject bo = b.getAsJsonObject();
                    String bn = bo.get("name").getAsString();
                    if (!bo.has("cubes")) continue;
                    JsonObject north = bo.getAsJsonArray("cubes").get(0).getAsJsonObject()
                            .getAsJsonObject("uv").getAsJsonObject("north");
                    JsonArray uv = north.getAsJsonArray("uv");
                    if ("chest".equals(bn)) { eq(20, uv.get(0).getAsInt()); eq(20, uv.get(1).getAsInt()); }
                    if ("arm_upper_right".equals(bn)) { eq(44, uv.get(0).getAsInt()); eq(20, uv.get(1).getAsInt()); }
                    if ("arm_upper_left".equals(bn)) { eq(36, uv.get(0).getAsInt()); eq(52, uv.get(1).getAsInt()); }
                    if ("leg_upper_right".equals(bn)) { eq(4, uv.get(0).getAsInt()); eq(20, uv.get(1).getAsInt()); }
                    if ("leg_upper_left".equals(bn)) { eq(20, uv.get(0).getAsInt()); eq(52, uv.get(1).getAsInt()); }
                }
            }

            JsonObject animRoot = JsonParser.parseString(Files.readString(animPath)).getAsJsonObject();
            JsonObject anims = animRoot.getAsJsonObject("animations");
            check(anims != null && anims.size() >= 69, "Expected >= 69 merged clips (53 + 16 Onda 3B), got " + (anims == null ? 0 : anims.size()));
            for (String clip : List.of(
                    "animation.humanoid.humanoid_idle",
                    "animation.humanoid.humanoid_walk_loop",
                    "animation.humanoid.humanoid_run_loop",
                    "animation.humanoid.humanoid_jump_start",
                    "animation.humanoid.humanoid_fall_loop",
                    "animation.humanoid.humanoid_land",
                    "animation.humanoid.humanoid_crouch_idle",
                    "animation.humanoid.humanoid_crouch_walk",
                    "animation.humanoid.humanoid_swim_loop",
                    "animation.humanoid.humanoid_elytra_glide",
                    "animation.humanoid.humanoid_basic_sword_swing",
                    "animation.humanoid.humanoid_basic_sword_swing_2",
                    "animation.humanoid.spear_walk_loop",
                    "animation.humanoid.spear_run_loop",
                    "animation.humanoid.spear_guard_idle",
                    "animation.humanoid.spear_combo_1_thrust",
                    "animation.humanoid.spear_combo_2_sweep_cut",
                    "animation.humanoid.spear_combo_3_rising_cut",
                    "animation.humanoid.spear_combo_4_tornado",
                    "animation.humanoid.spear_combo_5_overhead_slam")) {
                check(anims.has(clip), "Missing required clip: " + clip);
            }
        } catch (Exception e) {
            throw new AssertionError("Failed reading promoted Humanoid v7 assets", e);
        }
    }

    public static void humanoidClipResolverStateRouting() {
        // Idle
        var idle = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.NONE, false, false, 0, false, false, false,
                false, false, false, false, false, false, true, 0.0, false));
        eq("animation.humanoid.humanoid_idle", idle.clipName());
        check(idle.loop(), "idle must loop");

        // Shinigami Yari guard takes precedence over locomotion
        var yariGuard = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.SHINIGAMI_YARI, true, false, 0, false, false, false,
                false, false, false, false, false, true, true, 0.0, false));
        eq("animation.humanoid.spear_guard_idle", yariGuard.clipName());

        // Shinigami Yari 5-hit combo
        String[] yariExpected = {
                "animation.humanoid.spear_combo_1_thrust",
                "animation.humanoid.spear_combo_2_sweep_cut",
                "animation.humanoid.spear_combo_3_rising_cut",
                "animation.humanoid.spear_combo_4_tornado",
                "animation.humanoid.spear_combo_5_overhead_slam"
        };
        for (int i = 0; i < 5; i++) {
            var hit = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                    HumanoidClipResolver.WeaponKind.SHINIGAMI_YARI, false, true, i, false, false, false,
                    false, false, false, false, false, false, true, 0.0, false));
            eq(yariExpected[i], hit.clipName());
            check(!hit.loop(), "spear combo must be non-looping");
        }

        // Sword 3-hit Katana combo
        var sw1 = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.SWORD, false, true, 0, false, false, false,
                false, false, false, false, false, false, true, 0.0, false));
        var sw2 = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.SWORD, false, true, 1, false, false, false,
                false, false, false, false, false, false, true, 0.0, false));
        var sw3 = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.SWORD, false, true, 2, false, false, false,
                false, false, false, false, false, false, true, 0.0, false));
        eq("animation.humanoid.humanoid_basic_sword_swing", sw1.clipName());
        eq("animation.humanoid.humanoid_basic_sword_swing_2", sw2.clipName());
        eq("animation.humanoid.katana_combo_3_finisher", sw3.clipName());

        // Elytra & Swim & Crouch
        var elytra = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.SHINIGAMI_YARI, false, false, 0, false, false, false,
                true, false, false, false, true, true, false, -0.4, false));
        eq("animation.humanoid.humanoid_elytra_glide", elytra.clipName());

        var swim = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.NONE, false, false, 0, false, false, false,
                false, true, true, false, true, true, false, 0.0, false));
        eq("animation.humanoid.humanoid_swim_loop", swim.clipName());

        var crouch = HumanoidClipResolver.resolve(HumanoidClipResolver.State.simple(
                HumanoidClipResolver.WeaponKind.NONE, false, false, 0, false, false, false,
                false, false, false, true, false, true, true, 0.0, false));
        eq("animation.humanoid.humanoid_crouch_walk", crouch.clipName());
    }

    public static void appearanceData3dFieldsAndNpcAccessories() {
        AppearanceData data = new AppearanceData();
        check(data.skinLayers3d(), "skinLayers3d should default to true");
        check(!data.accHorns() && !data.accFaceBangs() && !data.accSpikyHair() && !data.accBeard() && !data.accEyepatch(),
                "3D accessories should default to false");

        data.setSkinLayers3d(false);
        data.setAccHorns(true);
        data.setAccFaceBangs(true);
        data.setAccSpikyHair(true);
        data.setAccBeard(true);
        data.setAccEyepatch(true);
        data.setHairColor(0xE67828);

        CompoundTag saved = data.save();
        AppearanceData restored = new AppearanceData();
        restored.load(saved);
        check(!restored.skinLayers3d(), "skinLayers3d must round-trip false");
        check(restored.accHorns(), "accHorns must round-trip true");
        check(restored.accFaceBangs(), "accFaceBangs must round-trip true");
        check(restored.accSpikyHair(), "accSpikyHair must round-trip true");
        check(restored.accBeard(), "accBeard must round-trip true");
        check(restored.accEyepatch(), "accEyepatch must round-trip true");
        eq(0xE67828, restored.hairColor());

        AppearanceData copy = restored.copy();
        check(copy.accHorns() && copy.accEyepatch() && !copy.skinLayers3d(), "copy() must preserve 3D fields");

        // applyDefaults must reset 3D flags cleanly
        copy.applyDefaults(AppearanceCatalog.get(), "shinigami");
        check(copy.skinLayers3d(), "applyDefaults should restore skinLayers3d=true");
        check(!copy.accHorns() && !copy.accEyepatch(), "applyDefaults should clear optional 3D accessories");

        // Signature NPC 3D accessories
        SkinLayers3DMeshBuilder.HeadAccessoryFlags kenpachi = NpcSkinLayers3DLayer.accessoriesForNpc("kenpachi");
        check(kenpachi.spikyHair() && kenpachi.eyepatch(), "Kenpachi must have 3D spiky hair + eyepatch");
        SkinLayers3DMeshBuilder.HeadAccessoryFlags kyoraku = NpcSkinLayers3DLayer.accessoriesForNpc("kyoraku");
        check(kyoraku.beard() && kyoraku.eyepatch() && kyoraku.faceBangs(), "Kyoraku must have 3D beard + eyepatch + bangs");
        SkinLayers3DMeshBuilder.HeadAccessoryFlags ulquiorra = NpcSkinLayers3DLayer.accessoriesForNpc("ulquiorra");
        check(ulquiorra.horns() && ulquiorra.faceBangs(), "Ulquiorra must have 3D Hollow horns + bangs");
        SkinLayers3DMeshBuilder.HeadAccessoryFlags unknown = NpcSkinLayers3DLayer.accessoriesForNpc("random_villager");
        check(!unknown.any(), "Unknown NPC should have no forced 3D head accessories");
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void eq(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Expected <" + expected + "> but got <" + actual + ">");
        }
    }
}
