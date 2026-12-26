package com.bleachmod.gametest;

import com.bleachmod.common.quincy.QuincyFormation;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.util.JsonUtil;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Dedicated GameTest suite for Quincy Vollständig V11 refinement assets and canonical rig contracts.
 * Verifies the 11 bones, 52 cubes, dual-layer textures (diffuse + emissive glowmask),
 * 6 animation clips, and server-side QuincyFormation alignment.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class QuincyVollstandigV11GameTests {

    @GameTest(template = "empty", batch = "quincy_v11_model_rig")
    public static void quincyVollstandigV11ModelAndRigHierarchy(GameTestHelper helper) {
        try (InputStream modelStream = Objects.requireNonNull(
                QuincyVollstandigV11GameTests.class.getResourceAsStream("/assets/bleachmod/geo/quincy_manifestation.geo.json"),
                "Missing quincy_manifestation.geo.json")) {

            var modelJson = JsonParser.parseReader(new InputStreamReader(modelStream, StandardCharsets.UTF_8)).getAsJsonObject();
            Model geometry = JsonUtil.GEO_GSON.fromJson(modelJson, Model.class);

            helper.assertTrue(geometry.minecraftGeometry() != null && geometry.minecraftGeometry().length > 0,
                    "Geometry descriptor minecraft:geometry must not be empty");

            var bones = geometry.minecraftGeometry()[0].bones();
            helper.assertTrue(bones.length == 11, "Expected exactly 11 canonical bones, found " + bones.length);

            Set<String> boneNames = new HashSet<>();
            int totalCubes = 0;
            int wingCubes = 0;
            int satelliteCubes = 0;

            for (var bone : bones) {
                String name = bone.name();
                boneNames.add(name);
                int cubeCount = bone.cubes() != null ? bone.cubes().length : 0;
                totalCubes += cubeCount;

                if (name.startsWith("wing_")) {
                    wingCubes += cubeCount;
                } else if (name.startsWith("satellite_")) {
                    satelliteCubes += cubeCount;
                }
            }

            // Verify canonical bone hierarchy names
            String[] canonicalBones = {
                    "root",
                    "wing_left_root", "wing_left_mid", "wing_left_tip",
                    "wing_right_root", "wing_right_mid", "wing_right_tip",
                    "satellite_0", "satellite_1", "satellite_2", "satellite_3"
            };
            for (String requiredBone : canonicalBones) {
                helper.assertTrue(boneNames.contains(requiredBone), "Missing canonical bone: " + requiredBone);
            }

            // Assert exact cube budgets: 14 per wing (28 total), 6 per satellite (24 total) -> 52 total cubes
            helper.assertTrue(wingCubes == 28, "Expected 28 wing cubes (14 per wing), found " + wingCubes);
            helper.assertTrue(satelliteCubes == 24, "Expected 24 satellite cubes (6 per star), found " + satelliteCubes);
            helper.assertTrue(totalCubes == 52, "Expected exactly 52 total cubes in V11 model, found " + totalCubes);

        } catch (Exception ex) {
            throw new IllegalStateException("Quincy Vollständig V11 model and rig verification failed", ex);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "quincy_v11_animations_and_textures")
    public static void quincyVollstandigV11AnimationsAndDualLayerTextures(GameTestHelper helper) {
        try (InputStream animStream = Objects.requireNonNull(
                QuincyVollstandigV11GameTests.class.getResourceAsStream("/assets/bleachmod/animations/quincy_manifestation.animation.json"),
                "Missing quincy_manifestation.animation.json");
             InputStream diffuseStream = Objects.requireNonNull(
                QuincyVollstandigV11GameTests.class.getResourceAsStream("/assets/bleachmod/textures/entity/quincy_manifestation.png"),
                "Missing quincy_manifestation.png");
             InputStream glowStream = Objects.requireNonNull(
                QuincyVollstandigV11GameTests.class.getResourceAsStream("/assets/bleachmod/textures/entity/quincy_manifestation_glow.png"),
                "Missing quincy_manifestation_glow.png")) {

            // Validate all 6 required animation clips
            var animJson = JsonParser.parseReader(new InputStreamReader(animStream, StandardCharsets.UTF_8)).getAsJsonObject();
            BakedAnimations clips = JsonUtil.GEO_GSON.fromJson(animJson.getAsJsonObject("animations"), BakedAnimations.class);

            String[] requiredClips = {
                    "animation.quincy_manifestation.emergence",
                    "animation.quincy_manifestation.idle",
                    "animation.quincy_manifestation.arsenal_left",
                    "animation.quincy_manifestation.arsenal_right",
                    "animation.quincy_manifestation.recoil",
                    "animation.quincy_manifestation.settle"
            };
            for (String clipName : requiredClips) {
                helper.assertTrue(clips.getAnimation(clipName) != null, "Missing required animation clip: " + clipName);
            }

            // Validate diffuse and emissive textures
            byte[] diffuseBytes = diffuseStream.readAllBytes();
            byte[] glowBytes = glowStream.readAllBytes();
            helper.assertTrue(diffuseBytes.length > 500, "Diffuse texture quincy_manifestation.png is empty or corrupted");
            helper.assertTrue(glowBytes.length > 500, "Emissive glowmask quincy_manifestation_glow.png is empty or corrupted");

        } catch (Exception ex) {
            throw new IllegalStateException("Quincy Vollständig V11 animations and textures verification failed", ex);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "quincy_v11_formation_alignment")
    public static void quincyVollstandigV11SatelliteAlignmentWithServerFormation(GameTestHelper helper) {
        // QuincyFormation.star produces launch positions:
        // inner stars: lateral ±1.1m (17.6 voxels), dorsal -0.7m (11.2 voxels), height +1.8m (28.8 voxels)
        // outer stars: lateral ±2.0m (32.0 voxels), dorsal -1.0m (16.0 voxels), height +2.6m (41.6 voxels)
        Vec3 origin = Vec3.ZERO;
        float yaw = 0.0F;

        Vec3 star0 = QuincyFormation.star(origin, yaw, 0, 0.0);
        Vec3 star1 = QuincyFormation.star(origin, yaw, 1, 0.0);
        Vec3 star2 = QuincyFormation.star(origin, yaw, 2, 0.0);
        Vec3 star3 = QuincyFormation.star(origin, yaw, 3, 0.0);

        // Lateral magnitudes match ±1.1m (inner) and ±2.0m (outer)
        helper.assertTrue(Math.abs(star0.x) > 1.05 && Math.abs(star0.x) < 1.15, "Star 0 lateral magnitude mismatch: " + star0.x);
        helper.assertTrue(Math.abs(star1.x) > 1.95 && Math.abs(star1.x) < 2.05, "Star 1 lateral magnitude mismatch: " + star1.x);
        helper.assertTrue(Math.abs(star2.x) > 1.05 && Math.abs(star2.x) < 1.15, "Star 2 lateral magnitude mismatch: " + star2.x);
        helper.assertTrue(Math.abs(star3.x) > 1.95 && Math.abs(star3.x) < 2.05, "Star 3 lateral magnitude mismatch: " + star3.x);

        // Symmetric lateral distribution across the sagittal plane
        helper.assertTrue(Math.abs(star0.x + star2.x) < 0.001, "Inner stars symmetry mismatch");
        helper.assertTrue(Math.abs(star1.x + star3.x) < 0.001, "Outer stars symmetry mismatch");

        // All 4 stars positioned dorsally behind the player (Z < -0.5 when facing yaw=0)
        helper.assertTrue(star0.z < -0.6 && star1.z < -0.9, "Left dorsal offset mismatch");
        helper.assertTrue(star2.z < -0.6 && star3.z < -0.9, "Right dorsal offset mismatch");

        // Vertical tiering: outer stars orbit higher than inner stars (+2.6m vs +1.8m)
        helper.assertTrue(star1.y > star0.y + 0.5, "Vertical tiering mismatch");

        helper.succeed();
    }

    @GameTest(template = "empty", batch = "quincy_arrow_trajectory_and_release", timeoutTicks = 240)
    public static void quincyArrowTrajectoryContinuityAndCancellation(GameTestHelper helper) {
        var player = new net.minecraftforge.common.util.FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ArrowQaPlayer"));
        // High up: on the ground the arrow flies thirty-six blocks over the scenes of other tests and may meet the blocks they left.
        Vec3 below = helper.absoluteVec(new Vec3(2.5, 3.0, 2.5));
        player.setPos(below.x, helper.getLevel().getMaxBuildHeight() - 40, below.z);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        GameTestStage.ahead(helper, player.position(), 48); // the arrow flies thirty-six blocks in one go
        var data = com.bleachmod.common.data.PlayerCapability.get(player).resolve().orElseThrow();
        data.initializeQuincy();
        var bow = (com.bleachmod.common.quincy.QuincyBowItem) com.bleachmod.init.ModItems.QUINCY_BOW.get();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(bow));

        // 1. Cancellation test: draw for 3 ticks (< MIN_CHARGE_TICKS 5) and release
        // Must produce 0 arrows and consume 0 PE
        float peBefore = data.getResources().getCurrentReiatsu();
        bow.releaseUsing(player.getMainHandItem(), helper.getLevel(), player, 72000 - 3);
        var cancelledArrows = helper.getLevel().getEntitiesOfClass(com.bleachmod.common.quincy.QuincyArrowEntity.class, player.getBoundingBox().inflate(10));
        helper.assertTrue(cancelledArrows.isEmpty(), "Cancelled draw before MIN_CHARGE_TICKS must spawn 0 arrows");
        float peAfterCancelled = data.getResources().getCurrentReiatsu();
        helper.assertTrue(peAfterCancelled == peBefore, "Cancelled draw must not consume spiritual energy");

        // 2. Full release test in Vollstandig: grant, toggle, fast-forward to committed active form at tick 180
        data.getQuincy().grantVollstandig();
        com.bleachmod.common.quincy.QuincyVollstandigService.toggle(player, data);

        helper.runAtTickTime(180, () -> {
            com.bleachmod.common.quincy.QuincyVollstandigService.tick(player, data);
            helper.assertTrue(com.bleachmod.common.quincy.QuincyVollstandigService.active(player), "Vollstandig must be active at age 180");

            // Release at 12 ticks full charge
            bow.releaseUsing(player.getMainHandItem(), helper.getLevel(), player, 72000 - 12);
            var spawned = helper.getLevel().getEntitiesOfClass(com.bleachmod.common.quincy.QuincyArrowEntity.class, player.getBoundingBox().inflate(10));
            helper.assertTrue(spawned.size() == 5, "Vollstandig release must spawn 5 arrows (1 central + 4 satellites)");

            var central = spawned.stream().filter(com.bleachmod.common.quincy.QuincyArrowEntity::isVollstandigArrow).findFirst().orElseThrow();
            // Assert initial velocity magnitude is 3.6F
            double speed = central.getDeltaMovement().length();
            helper.assertTrue(Math.abs(speed - 3.6) < 0.05, "Central arrow initial velocity must be 3.6F, found: " + speed);

            // Assert 0.0F divergence along look vector
            Vec3 look = player.getLookAngle();
            Vec3 velNorm = central.getDeltaMovement().normalize();
            helper.assertTrue(velNorm.distanceTo(look) < 0.01, "Arrow trajectory must align with look angle with zero divergence");

            // Assert zero gravity flight over 10 ticks
            double initialVy = central.getDeltaMovement().y;
            for (int i = 0; i < 10; i++) {
                central.tick();
            }
            helper.assertTrue(Math.abs(central.getDeltaMovement().y - initialVy) < 0.001, "Arrow must maintain zero gravity flight (vertical velocity unchanged): " + initialVy + " -> " + central.getDeltaMovement().y
                    + ", pitch " + player.getXRot() + ", at " + central.position() + ", removed " + central.isRemoved() + ", wet " + central.isInWater() + ", pierced " + central.piercedEntityCount() + "/" + central.piercedBlockCount());

            spawned.forEach(net.minecraft.world.entity.Entity::discard);
            com.bleachmod.common.quincy.QuincyVollstandigService.stop(player, data);
            helper.succeed();
        });
    }
}
