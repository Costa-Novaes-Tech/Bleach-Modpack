package com.bleachmod.client.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic verification for Kannonbiraki Benihime Aratame GeckoLib assets (Pass 7)
 * and runtime clip routing.
 */
public final class BenihimeMarionetteRegression {
    private static final Path GEO_PATH = Path.of("src/main/resources/assets/bleachmod/geo/benihime_marionete.geo.json");
    private static final Path ANIM_PATH = Path.of("src/main/resources/assets/bleachmod/animations/benihime_marionete.animation.json");
    private static final Path TEX_PATH = Path.of("src/main/resources/assets/bleachmod/textures/entity/benihime_marionete.png");

    private BenihimeMarionetteRegression() { }

    /** In the work her robe has no sleeves: everything from the shoulder down uses the porcelain, joint and nail patches of the atlas. */
    private static void verifyBareArms(JsonObject geom) {
        int seen = 0;
        for (JsonElement elem : geom.getAsJsonArray("bones")) {
            JsonObject bone = elem.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!name.matches("(clavicle|shoulder|elbow|wrist|hand|thumb|index|middle|ring|pinky)_.*") || !bone.has("cubes")) continue;
            for (JsonElement cube : bone.getAsJsonArray("cubes")) {
                for (Map.Entry<String, JsonElement> face : cube.getAsJsonObject().getAsJsonObject("uv").entrySet()) {
                    var uv = face.getValue().getAsJsonObject().getAsJsonArray("uv");
                    var size = face.getValue().getAsJsonObject().getAsJsonArray("uv_size");
                    double u = uv.get(0).getAsDouble() + size.get(0).getAsDouble() / 2, v = uv.get(1).getAsDouble() + size.get(1).getAsDouble() / 2;
                    check(u > 192 && u < 384 && v < (u < 320 ? 256 : 128), "Cloth on the bare arm: " + name + " " + face.getKey());
                    seen++;
                }
            }
        }
        check(seen > 200, "Arms of the marionette not found");
    }

    /** Only the entrance and the farewell show the curtain; every other clip keeps it at no size, so hiding it takes nothing away. */
    public static void curtainOnlyInEntranceAndFarewell() {
        JsonObject clips;
        try { clips = JsonParser.parseString(Files.readString(ANIM_PATH)).getAsJsonObject().getAsJsonObject("animations"); } catch (IOException e) { throw new AssertionError(e); }
        int hidden = 0;
        for (String id : clips.keySet()) {
            String clip = id.substring("animation.benihime.".length());
            var doll = new BenihimeMarionetteAnimatable(); doll.setClip(clip); doll.setTick(20);
            boolean staged = clip.equals(BenihimeMarionetteAnimatable.CLIP_ENTRANCE) || clip.equals(BenihimeMarionetteAnimatable.CLIP_DISMISS);
            check(doll.getClip().equals(clip) && doll.curtainShown() == staged, "Curtain of " + clip);
            if (staged) continue;
            hidden++;
            for (var key : clips.getAsJsonObject(id).getAsJsonObject("bones").getAsJsonObject("curtain_stage").getAsJsonObject("scale").entrySet())
                for (JsonElement axis : key.getValue().getAsJsonObject().getAsJsonArray("vector")) check(axis.getAsDouble() == 0, "The curtain is used in " + clip);
        }
        check(hidden == 6, "Clips without curtain: " + hidden);
        var leaving = new BenihimeMarionetteAnimatable(); leaving.triggerClip(BenihimeMarionetteAnimatable.CLIP_DISMISS);
        leaving.setTick(0); check(!leaving.curtainShown(), "Shut curtain as the farewell begins");
        leaving.setTick(3); check(leaving.curtainShown(), "No curtain in the farewell");
        check(com.bleachmod.client.particle.BenihimeRenderer.QUEEN_LIFE > 10 + 2, "A hitch would send her away");
    }

    public static void verifyAssetsAndPostureRouting() {
        try {
            check(Files.isRegularFile(GEO_PATH), "Missing " + GEO_PATH);
            check(Files.isRegularFile(ANIM_PATH), "Missing " + ANIM_PATH);
            check(Files.isRegularFile(TEX_PATH), "Missing " + TEX_PATH);

            // 1. Verify Bedrock 1.12.0 geometry structure & anti-clipping hair hierarchy
            JsonObject geoRoot = JsonParser.parseString(Files.readString(GEO_PATH)).getAsJsonObject();
            check("1.12.0".equals(geoRoot.get("format_version").getAsString()), "Expected geo format_version 1.12.0");
            JsonObject geom = geoRoot.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            JsonObject desc = geom.getAsJsonObject("description");
            check("geometry.benihime_marionete".equals(desc.get("identifier").getAsString()), "Expected geometry.benihime_marionete identifier");
            check(desc.get("texture_width").getAsInt() == 512 && desc.get("texture_height").getAsInt() == 512, "Expected 512x512 atlas dimensions");

            Set<String> boneNames = new HashSet<>();
            Map<String, String> parents = new HashMap<>();
            int cubeCount = 0;
            for (JsonElement elem : geom.getAsJsonArray("bones")) {
                JsonObject bone = elem.getAsJsonObject();
                String name = bone.get("name").getAsString();
                boneNames.add(name);
                if (bone.has("parent")) {
                    parents.put(name, bone.get("parent").getAsString());
                }
                if (bone.has("cubes")) {
                    cubeCount += bone.getAsJsonArray("cubes").size();
                }
            }
            check(boneNames.size() == 69, "Expected 69 bones, got " + boneNames.size());
            check(cubeCount == 216, "Expected 216 cubes, got " + cubeCount);
            verifyBareArms(geom);
            check("torso_upper".equals(parents.get("hair_back_flow")),
                    "hair_back_flow must be parented to torso_upper to prevent chest clipping, got " + parents.get("hair_back_flow"));
            for (String required : List.of(
                    "root", "pelvis", "torso_lower", "torso_upper", "neck", "head", "hair_crown", "hair_back_flow",
                    "clavicle_left", "shoulder_left", "elbow_left", "wrist_left", "hand_left",
                    "clavicle_right", "shoulder_right", "elbow_right", "wrist_right", "hand_right",
                    "index_left_3", "thumb_left_2", "index_right_3", "thumb_right_2",
                    "curtain_left_panel", "curtain_left_hem", "suture_thread_rig"
            )) {
                check(boneNames.contains(required), "Missing required bone: " + required);
            }

            // 2. Verify Bedrock 1.8.0 animation library (all 8 authored clips) and bone integrity
            JsonObject animRoot = JsonParser.parseString(Files.readString(ANIM_PATH)).getAsJsonObject();
            check("1.8.0".equals(animRoot.get("format_version").getAsString()), "Expected animation format_version 1.8.0");
            JsonObject anims = animRoot.getAsJsonObject("animations");
            verifyAnim(anims, "animation.benihime.entrance_560t", 28.0, false, boneNames);
            verifyAnim(anims, "animation.benihime.idle_living", 4.0, true, boneNames);
            verifyAnim(anims, "animation.benihime.crawl_walk", 1.6, true, boneNames);
            verifyAnim(anims, "animation.benihime.skill_dissection", 1.5, false, boneNames);
            verifyAnim(anims, "animation.benihime.skill_suture_heal", 2.0, false, boneNames);
            verifyAnim(anims, "animation.benihime.skill_open_path", 1.2, false, boneNames);
            verifyAnim(anims, "animation.benihime.skill_final_stitch", 3.0, false, boneNames);
            verifyAnim(anims, "animation.benihime.dismiss", 2.5, false, boneNames);

            // 3. Verify 512x512 PNG atlas
            BufferedImage atlas = ImageIO.read(TEX_PATH.toFile());
            check(atlas != null && atlas.getWidth() == 512 && atlas.getHeight() == 512, "Expected valid 512x512 PNG atlas");

            // 4. Verify all 4 unique Bankai attack clip mappings + idle/crawl defaults
            check(BenihimeMarionetteAnimatable.CLIP_IDLE.equals(BenihimeMarionetteAnimatable.clipForBankaiVariant(0)), "Variant 0 -> idle_living");
            check(BenihimeMarionetteAnimatable.CLIP_SKILL_DISSECTION.equals(BenihimeMarionetteAnimatable.clipForBankaiVariant(1)), "Variant 1 -> skill_dissection");
            check(BenihimeMarionetteAnimatable.CLIP_SKILL_SUTURE_HEAL.equals(BenihimeMarionetteAnimatable.clipForBankaiVariant(2)), "Variant 2 -> skill_suture_heal");
            check(BenihimeMarionetteAnimatable.CLIP_SKILL_OPEN_PATH.equals(BenihimeMarionetteAnimatable.clipForBankaiVariant(3)), "Variant 3 -> skill_open_path");
            check(BenihimeMarionetteAnimatable.CLIP_SKILL_FINAL_STITCH.equals(BenihimeMarionetteAnimatable.clipForBankaiVariant(4)), "Variant 4 -> skill_final_stitch");
        } catch (IOException error) {
            throw new AssertionError("Failed to read Benihime marionette assets", error);
        }
    }

    private static void verifyAnim(JsonObject anims, String name, double expectedLength, boolean expectedLoop, Set<String> boneNames) {
        check(anims.has(name), "Missing animation: " + name);
        JsonObject anim = anims.getAsJsonObject(name);
        double len = anim.get("animation_length").getAsDouble();
        check(Math.abs(len - expectedLength) < 1e-3, name + " length mismatch: " + len);
        boolean isLoop = anim.has("loop") && anim.get("loop").isJsonPrimitive() && anim.get("loop").getAsBoolean();
        check(isLoop == expectedLoop, name + " loop flag mismatch");
        JsonObject bones = anim.getAsJsonObject("bones");
        check(bones != null && bones.size() >= 50, name + " expected >=50 animated bones, got " + (bones == null ? 0 : bones.size()));
        for (String bone : bones.keySet()) {
            check(boneNames.contains(bone), name + " references unknown bone: " + bone);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Benihime marionette regression: " + message);
        }
    }
}
