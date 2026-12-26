package com.bleachmod.gametest;

import com.bleachmod.common.quest.RukiaHouseEncounter;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StoryLocations;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.server.world.BleachDimensions;
import com.bleachmod.server.world.SitePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

/** Base of the Substituto arc: story-site templates, terrain safety, the site index and the Dangai dimension. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class StorySiteGameTests {
    @GameTest(template = "empty")
    public static void everyTemplateLoadsWithItsMarkers(GameTestHelper helper) {
        for (StorySite site : StorySite.values()) {
            var template = helper.getLevel().getStructureManager().get(site.template()).orElse(null);
            helper.assertTrue(template != null, "Template missing: " + site.template());
            var markers = SitePlacer.readMarkers(template, BlockPos.ZERO);
            for (String name : site.requiredMarkers()) {
                helper.assertTrue(markers.containsKey(name), site.id() + " lacks marker " + name);
                var pos = markers.get(name);
                var size = template.getSize();
                helper.assertTrue(pos.getX() >= 0 && pos.getY() >= 0 && pos.getZ() >= 0
                        && pos.getX() < size.getX() && pos.getY() < size.getY() && pos.getZ() < size.getZ(),
                        site.id() + " marker " + name + " lies outside the template");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyNaturalRefusesBuiltBlocks(GameTestHelper helper) {
        BlockPos min = helper.absolutePos(new BlockPos(0, 0, 0));
        BlockPos max = helper.absolutePos(new BlockPos(2, 2, 2));
        var box = BoundingBox.fromCorners(min, max);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            helper.getLevel().setBlockAndUpdate(pos, (pos.getY() == min.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
        helper.getLevel().setBlockAndUpdate(min.offset(1, 1, 1), Blocks.OAK_LEAVES.defaultBlockState());
        helper.assertTrue(SitePlacer.onlyNatural(helper.getLevel(), box), "Stone, air and leaves are natural");
        helper.getLevel().setBlockAndUpdate(min.offset(1, 1, 1), Blocks.OAK_PLANKS.defaultBlockState());
        helper.assertFalse(SitePlacer.onlyNatural(helper.getLevel(), box), "A plank must refuse the volume");
        helper.getLevel().setBlockAndUpdate(min.offset(1, 1, 1), Blocks.CHEST.defaultBlockState());
        helper.assertFalse(SitePlacer.onlyNatural(helper.getLevel(), box), "A chest must refuse the volume");
        helper.getLevel().setBlockAndUpdate(min.offset(1, 1, 1), Blocks.AIR.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(min.offset(2, 2, 2), Blocks.WHITE_BED.defaultBlockState());
        helper.assertFalse(SitePlacer.onlyNatural(helper.getLevel(), box), "A bed must refuse the volume");
        helper.getLevel().setBlockAndUpdate(min.offset(2, 2, 2), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void siteIndexSavesAndLoadsLeniently(GameTestHelper helper) {
        var sites = new KarakuraSites();
        BlockPos origin = new BlockPos(100, 64, -200);
        sites.setAnchor(origin);
        sites.put(StorySite.URAHARA_SHOP, Level.OVERWORLD, origin,
                Map.of("door", origin.offset(7, 1, 12), "npc:urahara", origin.offset(7, 2, 4)), false);
        sites.put(StorySite.URAHARA_UNDERGROUND, Level.OVERWORLD, origin.below(40), Map.of(), true);
        sites.markAttemptFailed(StorySite.CEMETERY, 1000L);

        var loaded = KarakuraSites.load(sites.save(new CompoundTag()));
        helper.assertTrue(origin.equals(loaded.anchor()), "Anchor lost");
        var shop = loaded.site(StorySite.URAHARA_SHOP).orElse(null);
        helper.assertTrue(shop != null && origin.equals(shop.origin()) && !shop.fallback(), "Shop record lost");
        helper.assertTrue(origin.offset(7, 1, 12).equals(shop.marker("door").orElse(null)), "Marker lost");
        helper.assertTrue(loaded.site(StorySite.URAHARA_UNDERGROUND).map(s -> s.fallback()).orElse(false), "Fallback flag lost");
        helper.assertTrue(loaded.site(StorySite.CEMETERY).isEmpty(), "A failed attempt is not a placed site");
        helper.assertTrue(loaded.attempts(StorySite.CEMETERY) == 1, "Attempt counter lost");
        helper.assertFalse(loaded.canAttempt(StorySite.CEMETERY, 1000L + KarakuraSites.RETRY_DELAY_TICKS - 1), "Retry came too early");
        helper.assertTrue(loaded.canAttempt(StorySite.CEMETERY, 1000L + KarakuraSites.RETRY_DELAY_TICKS), "Retry never opens");

        var empty = KarakuraSites.load(new CompoundTag());
        helper.assertTrue(empty.anchor() == null && empty.snapshot().isEmpty(), "An empty tag must load as an empty index");
        helper.assertTrue(empty.canAttempt(StorySite.DANGAI, 0L), "Unknown site must be attemptable");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dangaiDimensionExists(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().getServer().getLevel(BleachDimensions.DANGAI) != null,
                "bleachmod:dangai must be loaded in every world");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void storyLocationsResolveFromTheIndex(GameTestHelper helper) {
        var sites = new KarakuraSites();
        BlockPos house = new BlockPos(500, 70, 500);
        BlockPos shop = new BlockPos(540, 70, 480);
        BlockPos field = new BlockPos(560, 30, 480);
        BlockPos cemetery = new BlockPos(600, 70, 520);
        helper.assertTrue(StoryLocations.locate("karakura_inicio", sites).isEmpty(), "Nothing is placed yet");
        sites.put(StorySite.ICHIGO_HOUSE, Level.OVERWORLD, house, Map.of(), false);
        sites.put(StorySite.URAHARA_SHOP, Level.OVERWORLD, shop,
                Map.of("npc:urahara", shop.offset(7, 2, 4), "door", shop.offset(7, 1, 12)), false);
        sites.put(StorySite.URAHARA_UNDERGROUND, Level.OVERWORLD, field,
                Map.of("npc:urahara", field.offset(20, 1, 8), "senkaimon", field.offset(38, 1, 20)), false);
        sites.put(StorySite.CEMETERY, Level.OVERWORLD, cemetery, Map.of("npc:rukia", cemetery.offset(13, 1, 8)), false);

        expect(helper, "karakura_inicio", sites, house.offset(RukiaHouseEncounter.RUKIA_OFFSET));
        expect(helper, "karakura_loja", sites, shop.offset(7, 2, 4));
        expect(helper, "karakura_escola", sites, shop.offset(7, 1, 12));
        expect(helper, "karakura_campo", sites, field.offset(20, 1, 8));
        expect(helper, "karakura_passagem", sites, field.offset(38, 1, 20));
        expect(helper, "karakura_cemiterio", sites, cemetery.offset(13, 1, 8));
        helper.assertTrue(StoryLocations.locate("sem_contexto", sites).isEmpty(), "Unknown context must not resolve");
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, String context, KarakuraSites sites, BlockPos expected) {
        var found = StoryLocations.locate(context, sites).orElse(null);
        helper.assertTrue(found != null && found.equals(GlobalPos.of(Level.OVERWORLD, expected)),
                context + " resolved to " + found + ", expected " + expected);
    }
}
