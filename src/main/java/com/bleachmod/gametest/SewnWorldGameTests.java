package com.bleachmod.gametest;

import com.bleachmod.common.network.s2c.SewnSceneS2C.Kind;
import com.bleachmod.common.world.sewn.*;
import com.bleachmod.init.ModBlocks;
import com.bleachmod.server.world.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.UUID;

/**
 * B4: the sewn world of Benihime. Fake players cannot change dimension, so they are moved by hand; what a client draws is not covered here.
 * Every test uses places of its own, far from those the other inner world tests are given.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class SewnWorldGameTests {
    private static final class Visitor extends FakePlayer {
        Visitor(ServerLevel level) { super(level, new GameProfile(UUID.randomUUID(), "SewnQA")); }
        void go(ServerLevel level, BlockPos at) { setLevel(level); setPos(Vec3.atBottomCenterOf(at)); }
    }
    private static ServerLevel sewn(GameTestHelper h) { var level = h.getLevel().getServer().getLevel(BleachDimensions.INNER_WORLD_BENIHIME); h.assertTrue(level != null, "The sewn world is missing"); return level; }
    private static BlockPos place(int n) { return InnerWorldSlots.center(700 + n); }
    /** Keeps the middle of a place loaded, or lets it go. */
    private static void hold(ServerLevel level, BlockPos center, boolean on) { for (int x = -1; x <= 0; x++) for (int z = -1; z <= 0; z++) level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, on); if (on) for (int x = -1; x <= 0; x++) for (int z = -1; z <= 0; z++) level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z); }

    /** 80 x 80 of floor without a hole, a step or anything standing on it, with plates, joints and the seam through the middle. */
    @GameTest(template = "empty", batch = "sewn_world") public static void floorIsWholeAndFree(GameTestHelper h) {
        var level = sewn(h); var c = place(0); h.assertTrue(SewnLayout.SPACING == InnerWorldSlots.SPACING && SewnLayout.FLOOR + 1 == InnerWorldSlots.FLOOR_Y, "Places and floor do not agree"); int seam = 0, joints = 0; var at = new BlockPos.MutableBlockPos();
        for (int x = -40; x < 40; x++) for (int z = -40; z < 40; z++) {
            var floor = level.getBlockState(at.set(c.getX() + x, SewnLayout.FLOOR, c.getZ() + z)); h.assertTrue(floor.isCollisionShapeFullBlock(level, at), "Hole in the floor at " + x + " " + z); if (floor.is(ModBlocks.SEWN_SEAM.get())) { seam++; h.assertTrue(Math.abs(x) <= 1, "Seam out of its line at " + x); } else if (floor.getValue(SewnFloorBlock.JOINT) != SewnFloorBlock.Joint.NONE) joints++;
            for (int y = 1; y <= 40; y++) h.assertTrue(level.getBlockState(at.set(c.getX() + x, SewnLayout.FLOOR + y, c.getZ() + z)).isAir(), "Something stands at " + x + " " + y + " " + z);
        }
        h.assertTrue(seam == 240, "Seam of " + seam + " blocks"); h.assertTrue(joints > 700 && joints < 1000, "Joints: " + joints); h.succeed();
    }

    /** A place somebody left dirty, or made before this floor existed, is as new after it is tidied; a clean one is not touched. */
    @GameTest(template = "empty", batch = "sewn_world") public static void dirtyPlaceIsTidied(GameTestHelper h) {
        var level = sewn(h); var c = place(1); for (int i = 0; i < SewnWorldService.CHUNKS; i++) SewnWorldService.tidy(level, c, i); /* the test world may keep a floor of an older version */ for (int x = -20; x < 20; x++) level.setBlock(c.offset(x, -1, 5), Blocks.SMOOTH_BASALT.defaultBlockState(), 2); for (int y = 0; y < 30; y++) level.setBlock(c.offset(-7, y, 9), Blocks.STONE.defaultBlockState(), 2); level.setBlock(c.offset(3, -1, -30), Blocks.AIR.defaultBlockState(), 2);
        int wrong = 0, again = 0; for (int i = 0; i < SewnWorldService.CHUNKS; i++) wrong += SewnWorldService.tidy(level, c, i); for (int i = 0; i < SewnWorldService.CHUNKS; i++) again += SewnWorldService.tidy(level, c, i);
        h.assertTrue(wrong == 71, "Blocks put right: " + wrong); h.assertTrue(again == 0, "A clean place was changed: " + again); h.assertTrue(level.getBlockState(c.offset(-7, 12, 9)).isAir() && level.getBlockState(c.offset(4, -1, 5)) == SewnLayout.floor(c.getX() + 4, c.getZ() + 5) && level.getBlockState(c.offset(3, -1, -30)).is(ModBlocks.SEWN_FLOOR.get()), "Still dirty"); h.succeed();
    }

    /** The only place inside a small border was left dirty by somebody: the visitor who borrows it finds it as new. */
    @GameTest(template = "empty", batch = "sewn_world") public static void borrowedDirtyPlaceIsTidied(GameTestHelper h) {
        var level = sewn(h); var slots = InnerWorldSlots.get(level.getServer()); var c = InnerWorldSlots.center(0); var border = level.getWorldBorder(); double size = border.getSize(), bx = border.getCenterX(), bz = border.getCenterZ(); var p = new Visitor(h.getLevel()); while (slots.slot(p.getUUID()) == 0) p = new Visitor(h.getLevel()); p.setPos(h.absoluteVec(new Vec3(1.5, 2, 1.5)));
        var data = com.bleachmod.common.data.PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); data.initializeShinigami();
        for (int y = 0; y < 9; y++) level.setBlock(c.offset(11, y, -11), Blocks.STONE.defaultBlockState(), 2); level.setBlock(c.offset(-3, -1, 2), Blocks.SMOOTH_BASALT.defaultBlockState(), 2);
        InnerWorldService.useForTest((who, to, at, yaw) -> { ((Visitor) who).go(to, BlockPos.containing(at)); who.setYRot(yaw); });
        try {
            border.setCenter(0, 0); border.setSize(200); h.assertTrue(InnerWorldService.enter(p, data, "benihime") == InnerWorldService.Block.OK && InnerWorldService.visitCenter(data.getInnerWorld().session()).equals(c), "Did not borrow the only place"); h.assertTrue(p.getYRot() == 180, "Not looking at the needle"); h.assertTrue(SewnWorldService.arrive(p), "No arrival in a borrowed place"); for (int i = 0; i < 30; i++) SewnWorldService.tick();
            h.assertTrue(level.getBlockState(c.offset(11, 4, -11)).isAir() && level.getBlockState(c.offset(-3, -1, 2)).is(ModBlocks.SEWN_FLOOR.get()), "The borrowed place is still dirty");
            h.assertTrue(InnerWorldService.leave(p, data) != InnerWorldService.Way.NONE, "Could not leave"); SewnWorldService.tick(); h.assertTrue(SewnWorldService.state(p) == null, "The visit left something");
        } finally { border.setCenter(bx, bz); border.setSize(size); InnerWorldService.useForTest(null); p.discard(); }
        h.succeed();
    }

    /** Outside of the sewn world nothing begins. */
    @GameTest(template = "empty", batch = "sewn_world") public static void scenesNeedTheSewnWorld(GameTestHelper h) { var p = new Visitor(h.getLevel()); h.assertTrue(!SewnWorldService.arrive(p) && !SewnWorldService.name(p) && !SewnWorldService.reset(p) && SewnWorldService.state(p) == null, "A scene began outside"); h.succeed(); }

    /** She is not there before the cloths close, comes out, and stands at her place looking at the middle. */
    @GameTest(template = "empty", batch = "sewn_world", timeoutTicks = 200) public static void sheArrives(GameTestHelper h) {
        var level = sewn(h); var c = place(2); hold(level, c, true); var p = new Visitor(h.getLevel()); p.go(level, c); h.assertTrue(SewnWorldService.arrive(p) && SewnWorldService.spirit(p) == null, "She was there from the start");
        h.runAtTickTime(SewnScene.BORN - 6, () -> h.assertTrue(SewnWorldService.spirit(p) == null, "Seen before the cloths closed"));
        h.runAtTickTime(SewnScene.BORN + 8, () -> { var s = SewnWorldService.spirit(p); h.assertTrue(s != null && Math.abs(s.getX() - c.getX() - .5 - SewnScene.CLOTH_X) < .2 && Math.abs(s.getZ() - c.getZ() - .5 - SewnScene.CLOTH_Z) < SewnScene.CLOTH_DEEP - .4, "Not between the cloths"); });
        h.runAtTickTime(SewnScene.HELD, () -> { var s = SewnWorldService.spirit(p); h.assertTrue(s != null && s.getStance() == com.bleachmod.entity.ZanpakutoSpiritEntity.Stance.REACH && s.getZ() - c.getZ() - .5 < SewnScene.CLOTH_Z + SewnScene.CLOTH_DEEP - .3, "Her hand does not take the cloth before she comes out"); });
        h.runAtTickTime(SewnScene.ARRIVAL + 8, () -> { var s = SewnWorldService.spirit(p); h.assertTrue(s != null && s.position().distanceTo(new Vec3(c.getX() + .5 + SewnScene.SPOT_X, c.getY(), c.getZ() + .5 + SewnScene.SPOT_Z)) < .1, "Not at her place"); h.assertTrue(s.getStance() == com.bleachmod.entity.ZanpakutoSpiritEntity.Stance.GUARD && SewnWorldService.state(p) == Kind.CLOSED, "Stance or state"); var look = Vec3.directionFromRotation(0, s.getYRot()); h.assertTrue(look.dot(new Vec3(-SewnScene.SPOT_X, 0, -SewnScene.SPOT_Z).normalize()) > .99, "Not looking at the middle"); SewnWorldService.reset(p); h.assertTrue(s.isRemoved(), "She stayed"); p.discard(); hold(level, c, false); h.succeed(); });
    }

    /** Two at the same time: one leaves in the middle of the name and finds the place as new; the other sees it to the end and notices nothing. */
    @GameTest(template = "empty", batch = "sewn_world", timeoutTicks = 200) public static void nameInterruptedAndTwoAtOnce(GameTestHelper h) {
        var level = sewn(h); BlockPos ca = place(3), cb = place(4); hold(level, ca, true); hold(level, cb, true); Visitor a = new Visitor(h.getLevel()), b = new Visitor(h.getLevel()); a.go(level, ca); b.go(level, cb);
        h.assertTrue(SewnWorldService.name(a) && SewnWorldService.name(b), "The name did not begin"); var sa = SewnWorldService.spirit(a); var sb = SewnWorldService.spirit(b); h.assertTrue(sa != null && sb != null && sa != sb && sa.distanceTo(sb) > 400, "They share a spirit"); h.assertTrue(!SewnWorldService.name(a), "The name began twice");
        h.runAtTickTime(SewnScene.NAME / 2, () -> { h.assertTrue(SewnWorldService.state(a) == Kind.NAME, "Ended too soon"); a.go(h.getLevel(), h.absolutePos(BlockPos.ZERO)); });
        h.runAtTickTime(SewnScene.NAME / 2 + 4, () -> { h.assertTrue(SewnWorldService.state(a) == null && sa.isRemoved(), "Something of the visit stayed"); h.assertTrue(SewnWorldService.state(b) == Kind.NAME && !sb.isRemoved(), "The other one was disturbed"); a.go(level, ca); h.assertTrue(SewnWorldService.name(a), "The name cannot be begun again"); a.go(h.getLevel(), h.absolutePos(BlockPos.ZERO)); });
        h.runAtTickTime(SewnScene.NAME + 8, () -> { h.assertTrue(SewnWorldService.state(b) == Kind.OPEN && !SewnWorldService.name(b), "The sky is not open"); h.assertTrue(SewnWorldService.reset(b) && SewnWorldService.state(b) == Kind.CLOSED && sb.isRemoved(), "Not closed again"); a.discard(); b.discard(); hold(level, ca, false); hold(level, cb, false); h.succeed(); });
    }
}
