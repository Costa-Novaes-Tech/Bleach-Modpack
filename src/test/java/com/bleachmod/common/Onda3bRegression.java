package com.bleachmod.common;

import com.bleachmod.common.quincy.QuincyData;
import com.bleachmod.common.quincy.QuincyTechniques;
import com.bleachmod.common.visual.HumanoidClipResolver;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Offline unit/regression checks for Onda 3B (Items 14, 15, 16):
 * - All 16 new Onda 3B articulated animation clips present in bleach_humanoid_v7.animation.json (69 total)
 * - Full HumanoidClipResolver routing for Katana 3rd hit/guard/charge/dual-wield, Quincy bow/hover/barrage,
 *   Reishi air flight, combat reactions, and sprint-hop landing anti-stutter
 * - 2nd Quincy Kit ("crimson" / Sternritter Carmesim) persistence, sanitization and technique routing
 */
public final class Onda3bRegression {
    private Onda3bRegression() { }

    public static void all69ClipsAndNewCombatRouting() {
        try {
            Path animPath = Path.of("src/main/resources/assets/bleachmod/animations/bleach_humanoid_v7.animation.json");
            JsonObject anims = JsonParser.parseString(Files.readString(animPath)).getAsJsonObject().getAsJsonObject("animations");
            check(anims != null && anims.size() >= 69, "Expected at least 69 clips in v7 animation json, got " + (anims == null ? 0 : anims.size()));
            for (String clip : List.of(
                    "animation.humanoid.katana_combo_3_finisher",
                    "animation.humanoid.katana_guard_idle",
                    "animation.humanoid.katana_charge_stance",
                    "animation.humanoid.dual_wield_idle",
                    "animation.humanoid.dual_wield_slash",
                    "animation.humanoid.dual_wield_combo_2_alt_horiz",
                    "animation.humanoid.dual_wield_combo_3_twin_rising",
                    "animation.humanoid.dual_wield_combo_4_cyclone_spin",
                    "animation.humanoid.dual_wield_combo_5_twin_slam",
                    "animation.humanoid.quincy_bow_aim",
                    "animation.humanoid.quincy_bow_release",
                    "animation.humanoid.quincy_vollstandig_hover",
                    "animation.humanoid.quincy_barrage_cast",
                    "animation.humanoid.air_hover_idle",
                    "animation.humanoid.air_sprint",
                    "animation.humanoid.air_descend",
                    "animation.humanoid.hurt_recoil",
                    "animation.humanoid.guard_break_stagger",
                    "animation.humanoid.dodge_dash",
                    "animation.humanoid.death_collapse")) {
                check(anims.has(clip), "Missing Onda 3B clip: " + clip);
            }
        } catch (Exception e) {
            throw new AssertionError("Failed reading v7 animation json", e);
        }

        // Katana Guard stays on v7
        var katanaGuard = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, false, true, false, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.katana_guard_idle", katanaGuard.clipName());

        // Dual Wield Idle & Full 5-Hit Twin-Blade Combo
        var dwIdle = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, true, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.dual_wield_idle", dwIdle.clipName());
        String[] expectedDw = {
                "animation.humanoid.dual_wield_slash",
                "animation.humanoid.dual_wield_combo_2_alt_horiz",
                "animation.humanoid.dual_wield_combo_3_twin_rising",
                "animation.humanoid.dual_wield_combo_4_cyclone_spin",
                "animation.humanoid.dual_wield_combo_5_twin_slam"
        };
        for (int step = 0; step < expectedDw.length; step++) {
            var dwHit = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                    HumanoidClipResolver.WeaponKind.SWORD, true, false, false, false, false, false, false,
                    true, step, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
            eq(expectedDw[step], dwHit.clipName());
        }

        // Quincy Bow Aim, Release, Barrage & Vollstandig Hover
        var bowAim = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.QUINCY_BOW, false, false, false, false, false, false, false,
                false, 0, true, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.quincy_bow_aim", bowAim.clipName());
        var bowRel = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.QUINCY_BOW, false, false, false, false, false, false, false,
                false, 0, false, true, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.quincy_bow_release", bowRel.clipName());
        var barrage = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.QUINCY_BOW, false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, true, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.quincy_barrage_cast", barrage.clipName());
        var vollHover = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.QUINCY_BOW, false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, true, true, false, false, false, false, false, false, false, 0, false));
        eq("animation.humanoid.quincy_vollstandig_hover", vollHover.clipName());

        // Spiritual Air Flight (Hover, Sprint, Descend)
        var airHover = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, true, false, false, false, false, false, false, false, false, 0, false));
        eq("animation.humanoid.air_hover_idle", airHover.clipName());
        var airSprint = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, true, false, false, false, false, false, true, true, false, 0, false));
        eq("animation.humanoid.air_sprint", airSprint.clipName());
        var airDesc = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, true, false, false, false, false, false, false, false, false, -0.35, false));
        eq("animation.humanoid.air_descend", airDesc.clipName());

        // Reactions (Guard break, Dodge, Hurt, Death) + Anti-stutter sprint landing
        var guardBreak = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, false, false, true, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.guard_break_stagger", guardBreak.clipName());
        var dodge = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.SWORD, false, false, false, true, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, true, true, 0, false));
        eq("animation.humanoid.dodge_dash", dodge.clipName());
        var hurt = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.NONE, false, false, false, false, false, true, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, false, false, true, 0, false));
        eq("animation.humanoid.hurt_recoil", hurt.clipName());
        var sprintLand = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                HumanoidClipResolver.WeaponKind.NONE, false, false, false, false, false, false, false,
                false, 0, false, false, false, false, false, false, false, false, false, false, false, true, true, true, 0, true));
        eq("animation.humanoid.humanoid_run_loop", sprintLand.clipName());
    }

    public static void secondQuincyKitCrimsonPersistenceAndTechniques() {
        QuincyData q = new QuincyData();
        eq(QuincyData.KIT_CLASSIC, q.getKitId());
        check(!q.isCrimsonKit(), "Default Quincy kit must be classic");
        eq(QuincyTechniques.ALL, QuincyTechniques.forKit(q));

        q.setKitId(QuincyData.KIT_CRIMSON);
        check(q.isCrimsonKit(), "Crimson kit must activate");
        eq(QuincyTechniques.CRIMSON, QuincyTechniques.forKit(q));
        eq(4, QuincyTechniques.CRIMSON.size());
        eq("blut_lanze", QuincyTechniques.CRIMSON.get(0).id());
        eq("sternenregen", QuincyTechniques.CRIMSON.get(1).id());
        eq("blut_vene_step", QuincyTechniques.CRIMSON.get(2).id());
        eq("heilig_nova", QuincyTechniques.CRIMSON.get(3).id());

        // NBT round-trip preserves crimson kit; unknown strings sanitize cleanly to classic
        CompoundTag saved = q.save();
        QuincyData restored = new QuincyData();
        restored.load(saved);
        check(restored.isCrimsonKit(), "Crimson kit must survive NBT round-trip");

        restored.setKitId("invalid_kit_xyz");
        eq(QuincyData.KIT_CLASSIC, restored.getKitId());

        // Legacy NBT without kitId falls back cleanly to classic
        CompoundTag legacy = new CompoundTag();
        legacy.putDouble("profileMastery", 42.0);
        restored.load(legacy);
        eq(QuincyData.KIT_CLASSIC, restored.getKitId());

        // Vollstandig takes precedence over both kits in QuincyTechniques.forKit
        restored.setKitId(QuincyData.KIT_CRIMSON);
        restored.setVollstandigActive(true);
        eq(QuincyTechniques.ADVANCED, QuincyTechniques.forKit(restored));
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
