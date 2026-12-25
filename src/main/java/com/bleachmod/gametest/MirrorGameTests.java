package com.bleachmod.gametest;

import com.bleachmod.common.world.mirror.*;
import com.bleachmod.init.ModBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** B4, step 2: the mirror and the avenue it hangs under. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class MirrorGameTests {
    @GameTest(batch = "inner_mirror", template = "empty")
    public static void mirrorIsAFloorThatLetsLightThrough(GameTestHelper h) {
        var mirror = ModBlocks.INNER_MIRROR.get().defaultBlockState(); var pos = h.absolutePos(new BlockPos(1, 2, 1)); h.setBlock(new BlockPos(1, 2, 1), mirror); var level = h.getLevel();
        h.assertTrue(Block.isShapeFullBlock(mirror.getCollisionShape(level, pos)), "Nobody could stand on it"); h.assertTrue(mirror.propagatesSkylightDown(level, pos) && mirror.getLightBlock(level, pos) == 0, "It keeps the light from what hangs below");
        h.assertTrue(mirror.skipRendering(mirror, Direction.EAST) && !mirror.skipRendering(Blocks.STONE.defaultBlockState(), Direction.EAST), "Sides between two mirrors are drawn");
        h.assertTrue(mirror.getDestroySpeed(level, pos) < 0 && mirror.getBlock().asItem() == net.minecraft.world.item.Items.AIR, "It can be dug or carried away"); h.setBlock(new BlockPos(1, 2, 1), Blocks.AIR); h.succeed();
    }
    @GameTest(batch = "inner_mirror", template = "empty")
    public static void avenueKeepsItsSizeAndItsRoomToFight(GameTestHelper h) {
        var parts = MirrorAvenue.build(true); var plain = MirrorAvenue.build(false); int up = 0, down = 0;
        for (var p : parts) {
            int x = p.at().getX(), y = p.at().getY(), z = p.at().getZ(); if (y > 0) up++; if (y < 0) down++;
            h.assertTrue(y <= MirrorAvenue.TOP && y >= -MirrorAvenue.DEEP && Math.abs(x) <= MirrorAvenue.HALF, "Outside of its place: " + p.at());
            if (p.state().is(Blocks.CHERRY_LEAVES) || p.state().is(ModBlocks.INNER_BLOSSOM.get())) h.assertTrue(y >= MirrorAvenue.LOWEST_LEAF, "Leaf in the way of a fighter"); if (y > 0 && y < MirrorAvenue.LOWEST_LEAF) h.assertTrue(Math.abs(x) >= 17, "Something solid inside of the 34 free blocks");
        }
        int trees = MirrorAvenue.PAIRS * 2; h.assertTrue(up / trees > 500 && up / trees < 850, "A tree has " + up / trees + " blocks"); h.assertTrue(down / trees >= 40 && down / trees <= 48, "A blade has " + down / trees + " blocks");
        h.assertTrue(plain.stream().noneMatch(p -> p.at().getY() < 0) && plain.size() == parts.size() - down, "The floor without reflection is not the same avenue"); h.succeed();
    }
    @GameTest(batch = "inner_mirror_stage", template = "empty", timeoutTicks = 100)
    public static void stageRisesOnlyInTheAirAndLeavesNothing(GameTestHelper h) {
        var level = h.getLevel(); var foot = h.absolutePos(new BlockPos(1, 2, 1)); var middle = new BlockPos(foot.getX() + 3000, level.getMaxBuildHeight() - MirrorAvenue.TOP - 6, foot.getZ()); var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "MirrorDev")); player.setPos(Vec3.atCenterOf(foot));
        var rock = middle.offset(5, -9, 5); level.setBlock(rock, Blocks.STONE.defaultBlockState(), 3); h.assertTrue(!MirrorStage.open(player, middle, true) && level.getBlockState(middle).isAir(), "It rose through a rock"); level.setBlock(rock, Blocks.AIR.defaultBlockState(), 3);
        h.assertTrue(MirrorStage.open(player, middle, true) && !MirrorStage.open(player, middle, true), "Open sky was refused, or two were opened"); h.assertTrue(level.getBlockState(middle).is(ModBlocks.INNER_MIRROR.get()), "No floor under the player at once"); var parts = MirrorAvenue.build(true);
        h.runAfterDelay(20, () -> { for (var p : parts) h.assertTrue(level.getBlockState(middle.offset(p.at())).is(p.state().getBlock()), "Missing " + p); h.assertTrue(MirrorStage.close(player) && !MirrorStage.close(player), "Did not close once"); });
        h.runAfterDelay(45, () -> { for (var p : parts) h.assertTrue(level.getBlockState(middle.offset(p.at())).isAir(), "Left behind " + p); h.succeed(); });
    }
}
