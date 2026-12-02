package com.bleachmod.common;

import com.bleachmod.common.visual.HumanoidClipResolver;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Offline unit/regression checks for Onda 3C:
 * - 3D Shinigami Yari item model (10-cube true 3D mesh, not flat handheld)
 * - 3D Sternritter Crimson Quincy Bow item models & predicate overrides
 * - All 15 individual Zanpakutō animation clips present in bleach_humanoid_v7.animation.json (84 total)
 * - HumanoidClipResolver per-Zanpakutō routing (Ryūjin, Benihime, Hyōrinmaru, Senbonzakura, Nozarashi)
 */
public final class Onda3cRegression {
    private Onda3cRegression() { }

    public static void assets3dYariAndCrimsonBow() {
        try {
            Path yariPath = Path.of("src/main/resources/assets/bleachmod/models/item/shinigami_yari.json");
            JsonObject yari = JsonParser.parseString(Files.readString(yariPath)).getAsJsonObject();
            check(!yari.has("parent") || !"minecraft:item/handheld".equals(yari.get("parent").getAsString()),
                    "shinigami_yari.json must be a true 3D model, not flat item/handheld");
            JsonArray elements = yari.getAsJsonArray("elements");
            check(elements != null && elements.size() >= 10,
                    "Expected >= 10 3D cube elements in shinigami_yari.json, got " + (elements == null ? 0 : elements.size()));
            check(Files.exists(Path.of("src/main/resources/assets/bleachmod/textures/item/shinigami_yari_3d.png")),
                    "Missing shinigami_yari_3d.png texture");

            Path bowPath = Path.of("src/main/resources/assets/bleachmod/models/item/quincy_bow.json");
            String bowStr = Files.readString(bowPath);
            check(bowStr.contains("bleachmod:crimson") && bowStr.contains("quincy_bow_crimson"),
                    "quincy_bow.json must contain bleachmod:crimson predicate overrides");
            for (String suffix : List.of("", "_pulling_0", "_pulling_1", "_pulling_2")) {
                Path p = Path.of("src/main/resources/assets/bleachmod/models/item/quincy_bow_crimson" + suffix + ".json");
                check(Files.exists(p), "Missing Crimson Quincy bow model: " + p);
            }
            check(Files.exists(Path.of("src/main/resources/assets/bleachmod/textures/item/quincy_bow_crimson.png")),
                    "Missing quincy_bow_crimson.png texture");
        } catch (Exception e) {
            throw new AssertionError("Failed validating Onda 3C 3D weapon assets", e);
        }
    }

    public static void individualZanpakutoAnimationsAndRouting() {
        try {
            Path animPath = Path.of("src/main/resources/assets/bleachmod/animations/bleach_humanoid_v7.animation.json");
            JsonObject anims = JsonParser.parseString(Files.readString(animPath)).getAsJsonObject().getAsJsonObject("animations");
            check(anims != null && anims.size() >= 90,
                    "Expected >= 90 clips in v7 animation json (69 + 20 Zanpakuto + 1 Quincy idle + Onda Final skills), got " + (anims == null ? 0 : anims.size()));
            check(anims.has("animation.humanoid.quincy_bow_idle"), "Missing quincy_bow_idle clip");
            for (String prefix : List.of(
                    "zanpakuto_ryujin", "zanpakuto_benihime", "zanpakuto_hyorinmaru",
                    "zanpakuto_senbonzakura", "zanpakuto_nozarashi")) {
                for (String kind : List.of("_idle", "_slash_1", "_slash_2", "_slash_3")) {
                    String clip = "animation.humanoid." + prefix + kind;
                    check(anims.has(clip), "Missing individual Zanpakuto clip: " + clip);
                    JsonObject bones = anims.getAsJsonObject(clip).getAsJsonObject("bones");
                    check(bones != null && bones.has("socket_weapon_right"),
                            "Zanpakuto clip missing socket_weapon_right blade manipulation: " + clip);
                    if (!kind.equals("_idle")) {
                        check(bones.has("leg_upper_right") && bones.has("leg_upper_left") && bones.has("spine") && bones.has("head"),
                                "Zanpakuto strike must animate full-body kinematic chain (legs+spine+head): " + clip);
                        JsonObject hips = bones.getAsJsonObject("hips");
                        check(hips != null && hips.has("position"),
                                "Zanpakuto strike must include hips weight-shift/lunge position: " + clip);
                        JsonObject armRot = bones.getAsJsonObject("arm_upper_right").getAsJsonObject("rotation");
                        check(armRot != null && armRot.size() >= 20,
                                "Zanpakuto strike must use baked non-linear curve (>=20 keyframes): " + clip);
                    }
                }
            }
            for (String combatClip : List.of(
                    "animation.humanoid.spear_guard_idle",
                    "animation.humanoid.spear_combo_1_thrust",
                    "animation.humanoid.spear_combo_2_sweep_cut",
                    "animation.humanoid.spear_combo_3_rising_cut",
                    "animation.humanoid.spear_combo_4_tornado",
                    "animation.humanoid.spear_combo_5_overhead_slam",
                    "animation.humanoid.humanoid_basic_sword_swing",
                    "animation.humanoid.humanoid_basic_sword_swing_2",
                    "animation.humanoid.katana_combo_3_finisher",
                    "animation.humanoid.katana_guard_idle",
                    "animation.humanoid.dual_wield_slash")) {
                JsonObject bones = anims.getAsJsonObject(combatClip).getAsJsonObject("bones");
                check(bones != null && bones.has("socket_weapon_right"),
                        "Combat clip missing socket_weapon_right manipulation: " + combatClip);
            }
        } catch (Exception e) {
            throw new AssertionError("Failed reading v7 animation json for Onda 3C", e);
        }

        String[][] pairs = {
                {"ryujin_jakka", "zanpakuto_ryujin"},
                {"benihime", "zanpakuto_benihime"},
                {"hyorinmaru", "zanpakuto_hyorinmaru"},
                {"senbonzakura", "zanpakuto_senbonzakura"},
                {"nozarashi", "zanpakuto_nozarashi"}
        };
        for (String[] pair : pairs) {
            String id = pair[0], pref = pair[1];
            var idle = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                    HumanoidClipResolver.WeaponKind.SWORD, id, false, false, false, false, false, false, false,
                    false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
            eq("animation.humanoid." + pref + "_idle", idle.clipName());

            var s1 = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                    HumanoidClipResolver.WeaponKind.SWORD, id, false, false, false, false, false, false, false,
                    true, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
            eq("animation.humanoid." + pref + "_slash_1", s1.clipName());

            var s2 = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                    HumanoidClipResolver.WeaponKind.SWORD, id, false, false, false, false, false, false, false,
                    true, 1, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
            eq("animation.humanoid." + pref + "_slash_2", s2.clipName());

            var s3 = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                    HumanoidClipResolver.WeaponKind.SWORD, id, false, false, false, false, false, false, false,
                    true, 2, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
            eq("animation.humanoid." + pref + "_slash_3", s3.clipName());
        }

        // Quincy Bow idle routes to dedicated athletic archer stance
        var quincyIdle = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.QUINCY_BOW, "", false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.quincy_bow_idle", quincyIdle.clipName());

        // Generic vanilla sword (empty zanpakutoId) keeps basic sword clips
        var vanillaIdle = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, "", false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.humanoid_basic_sword_idle", vanillaIdle.clipName());
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void eq(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected '" + expected + "' but got '" + actual + "'");
        }
    }
}
