package com.bleachmod.common;

import com.bleachmod.common.visual.HumanoidClipResolver;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Regression suite for Onda Final de Polimento Completo:
 *  - 108 clips in bleach_humanoid_v7.animation.json (including all 18 new Skill & Bankai IK clips)
 *  - Deterministic HumanoidClipResolver skill & Bankai routing across all 5 Zanpakutōs + 2 Quincy kits
 *  - Benihime v8 5-segment front hair subdivision (root -> upper -> mid -> lower -> tip) on both locks
 */
public final class OndaFinalPolishRegression {
    private OndaFinalPolishRegression() {}

    public static void runAll() throws Exception {
        verifyAll108ClipsAndSkillRouting();
        verifyBenihime5SegmentFrontHairChain();
    }

    private static void verifyAll108ClipsAndSkillRouting() throws Exception {
        Path animPath = Path.of("src/main/resources/assets/bleachmod/animations/bleach_humanoid_v7.animation.json");
        JsonObject root = JsonParser.parseString(Files.readString(animPath)).getAsJsonObject();
        JsonObject anims = root.getAsJsonObject("animations");
        int count = anims.size();
        if (count < 108) {
            throw new AssertionError("Expected >= 108 clips in bleach_humanoid_v7.animation.json, got " + count);
        }

        List<String> expectedSkills = List.of(
                "sealed_cut", "flame_barrage", "flame_tornado", "higashi",
                "nake", "reconstruction", "ryusenka", "glacial_zone",
                "petal_cut", "hakuteiken", "heilig_nova", "seele_schneider",
                "bankai_ryujin", "bankai_benihime", "bankai_hyorinmaru",
                "bankai_senbonzakura", "bankai_quincy", "shikai_release"
        );
        for (String kind : expectedSkills) {
            String clip = HumanoidClipResolver.resolveSkillClip(kind);
            if (clip.isEmpty() || !anims.has(clip)) {
                throw new AssertionError("Missing or unmapped v7 skill clip for '" + kind + "' -> '" + clip + "'");
            }
            var state = new HumanoidClipResolver.State(
                    HumanoidClipResolver.WeaponKind.SWORD, "ryujin_jakka", kind,
                    false, false, false, false, false, false, false, false, 0,
                    false, false, false, false, false, false, false, false,
                    false, false, false, false, false, true, 0.0, false);
            var sel = HumanoidClipResolver.resolve(state);
            if (!clip.equals(sel.clipName()) || sel.loop()) {
                throw new AssertionError("Resolver failed for skill '" + kind + "': got " + sel);
            }
        }
    }

    private static void verifyBenihime5SegmentFrontHairChain() throws Exception {
        Path geoPath = Path.of("src/main/resources/assets/bleachmod/geo/benihime_marionete.geo.json");
        JsonObject root = JsonParser.parseString(Files.readString(geoPath)).getAsJsonObject();
        var bones = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
        Map<String, String> parentOf = new HashMap<>();
        for (JsonElement el : bones) {
            JsonObject b = el.getAsJsonObject();
            parentOf.put(b.get("name").getAsString(), b.has("parent") ? b.get("parent").getAsString() : "");
        }
        for (String side : List.of("left", "right")) {
            String base = "hair_lock_front_" + side;
            assertParent(parentOf, base, "hair_crown");
            assertParent(parentOf, base + "_upper", base);
            assertParent(parentOf, base + "_mid", base + "_upper");
            assertParent(parentOf, base + "_lower", base + "_mid");
            assertParent(parentOf, base + "_tip", base + "_lower");
        }
    }

    private static void assertParent(Map<String, String> parentOf, String bone, String expectedParent) {
        String actual = parentOf.get(bone);
        if (!expectedParent.equals(actual)) {
            throw new AssertionError("Benihime hair bone '" + bone + "' expected parent '" + expectedParent + "' but got '" + actual + "'");
        }
    }
}
