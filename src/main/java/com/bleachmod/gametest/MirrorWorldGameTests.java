package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.world.mirror.*;
import com.bleachmod.init.ModBlocks;
import com.bleachmod.server.world.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.gametest.*;
import java.util.*;
import java.util.function.*;

/**
 * B4: the avenue of the inner world of Senbonzakura and the scene of the name. Each test runs in a single tick and moves the places by hand. Forge's
 * fake players cannot change dimension nor be told anything, so the teleport is a model; the client, the packets and a real death are not covered.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class MirrorWorldGameTests {
    private static final String BATCH = "inner_mirror_world", SENBON = CharacterData.SENBONZAKURA;
    private static final class Visitor extends FakePlayer {
        Visitor(GameTestHelper h) {
            super(h.getLevel(), new GameProfile(UUID.randomUUID(), "MirrorQA")); var foot = h.absolutePos(new BlockPos(2, 2, 2)); h.getLevel().setBlock(foot.below(), Blocks.STONE.defaultBlockState(), 3); setPos(Vec3.atBottomCenterOf(foot)); setOnGround(true); data().initializeShinigami();
        }
        void go(ServerLevel level) { setLevel(level); }
        PlayerData data() { return PlayerCapability.get(this).orElseThrow(IllegalStateException::new); }
        BlockPos floor = BlockPos.ZERO;
        BlockPos floor() { return floor; }
        /** The place of the visit under way: the player's own, or a borrowed one. */
        void seen() { floor = InnerWorldService.visitCenter(data().getInnerWorld().session()).below(); }
        InnerWorldService.Block enter() { return InnerWorldService.enter(this, data(), SENBON); }
        void turn() { InnerWorldService.tickPlayer(this, data(), server.overworld().getGameTime() + 1); }
    }
    /** Runs with the teleport swapped; {@code before} is called when somebody is about to be moved. */
    private static void moving(Consumer<ServerLevel> before, Runnable body) {
        InnerWorldService.useForTest((player, level, at, yaw) -> { if (level.dimension() == BleachDimensions.INNER_WORLD_SENBONZAKURA) ((Visitor) player).seen(); before.accept(level); ((Visitor) player).go(level); player.setPos(at); player.setYRot(yaw); }); try { body.run(); } finally { InnerWorldService.useForTest(null); }
    }
    private static void moving(Runnable body) { moving(level -> { }, body); }
    private static ServerLevel inner(GameTestHelper h) { return h.getLevel().getServer().getLevel(BleachDimensions.INNER_WORLD_SENBONZAKURA); }
    /** The first block of a pair that is not as told, or null. */
    private static String wrong(GameTestHelper h, BlockPos floor, int pair, Function<MirrorWorld.Part, BlockState> told) { for (var p : MirrorWorld.pair(pair)) { var at = floor.offset(p.at()); if (inner(h).getBlockState(at) != told.apply(p)) return "pair " + pair + " at " + p.at() + ": " + inner(h).getBlockState(at); } return null; }
    private static void trees(GameTestHelper h, BlockPos floor, String when) { for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) { var bad = wrong(h, floor, pair, MirrorWorld.Part::tree); h.assertTrue(bad == null, when + ": " + bad); } }
    private static void ticks(int n) { for (int i = 0; i < n; i++) MirrorWorldPlaces.tick(); }

    @GameTest(batch = BATCH, template = "empty")
    public static void avenueLeavesRoomForTheDuel(GameTestHelper h) {
        int all = 0; for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) { int blocks = 0; for (var p : MirrorWorld.pair(pair)) { int x = p.at().getX(), y = p.at().getY(), z = p.at().getZ(); if (!p.tree().isAir()) blocks++;
            h.assertTrue(y >= 1 && y <= MirrorWorld.HIGH && Math.abs(x) < 48 && Math.abs(z) < 200, "Outside of its place, or in the floor: " + p.at()); if (y < MirrorTree.LOWEST_LEAF) h.assertTrue(Math.abs(x) >= 18, "Something solid inside of the free 34 x 60: " + p.at()); }
            h.assertTrue(blocks > 1000 && blocks < 1700, "Pair " + pair + " has " + blocks + " blocks"); all += blocks; }
        h.assertTrue(all <= 15_000, "The trees have " + all + " blocks"); h.assertTrue(MirrorWorld.SCENE <= 90, "The name takes " + MirrorWorld.SCENE + " ticks"); h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void placeIsWholeBeforeAnybodyArrives(GameTestHelper h) {
        var slow = new Visitor(h); MirrorWorldPlaces.prepare(slow); ticks(1); h.assertTrue(!MirrorWorldPlaces.ready(slow), "Raised in a single tick"); int n = 1; while (!MirrorWorldPlaces.ready(slow) && n < 200) { ticks(1); n++; } h.assertTrue(MirrorWorldPlaces.ready(slow) && n < 40, "Took " + n + " ticks");
        for (var visitor : List.of(slow, new Visitor(h))) { // the second one comes without any preparation
            boolean[] moved = {false}; moving(level -> { if (level == inner(h)) { moved[0] = true; trees(h, visitor.floor(), "On arrival"); } }, () -> h.assertTrue(visitor.enter() == InnerWorldService.Block.OK, "Refused")); h.assertTrue(moved[0] && visitor.level() == inner(h) && visitor.getYRot() == 0, "Not taken there, or not looking at the moon");
            var floor = visitor.floor(); for (int x = -17; x <= 17; x++) for (int z = -30; z <= 30; z++) { var at = floor.offset(x, 0, z); h.assertTrue(inner(h).getBlockState(at).is(ModBlocks.INNER_MIRROR.get()), "No water at " + x + " " + z); for (int y = 1; y < 6; y++) h.assertTrue(inner(h).getBlockState(at.above(y)).isAir(), "Something in the way at " + x + " " + y + " " + z); }
            moving(() -> InnerWorldService.leave(visitor, visitor.data())); }
        h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void nameTurnsOnePairAtATime(GameTestHelper h) {
        var p = new Visitor(h); h.assertTrue(!MirrorWorldPlaces.name(p), "Heard from outside"); moving(() -> { h.assertTrue(p.enter() == InnerWorldService.Block.OK, "Refused");
            h.assertTrue(MirrorWorldPlaces.name(p) && !MirrorWorldPlaces.name(p), "Not heard, or heard twice"); ticks(MirrorWorld.COVER); h.assertTrue(wrong(h, p.floor(), 0, MirrorWorld.Part::blade) == null && wrong(h, p.floor(), 1, MirrorWorld.Part::tree) == null, "The first pair is not alone");
            ticks(4 * MirrorWorld.BEAT); for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) { var bad = wrong(h, p.floor(), pair, pair <= 4 ? MirrorWorld.Part::blade : MirrorWorld.Part::tree); h.assertTrue(bad == null, "Half way: " + bad); }
            ticks(5 * MirrorWorld.BEAT); for (int pair = 0; pair < MirrorWorld.PAIRS; pair++) { var bad = wrong(h, p.floor(), pair, MirrorWorld.Part::blade); h.assertTrue(bad == null, "In the end: " + bad); } h.assertTrue(MirrorWorldPlaces.nameAge(p) <= MirrorWorld.SCENE && !MirrorWorldPlaces.name(p), "Too long, or it can be heard again");
            InnerWorldService.leave(p, p.data()); }); ticks(40); trees(h, p.floor(), "After leaving"); h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void sceneCutShortLeavesThePlaceWhole(GameTestHelper h) {
        var cuts = new LinkedHashMap<String, Consumer<Visitor>>(); cuts.put("leaving", p -> InnerWorldService.leave(p, p.data()));
        cuts.put("dying", p -> { h.assertTrue(MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(p, p.damageSources().genericKill())), "Death was not refused"); p.turn(); });
        cuts.put("losing the connection", p -> { MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p)); p.turn(); }); cuts.put("being taken elsewhere", p -> { p.go(h.getLevel()); p.turn(); });
        cuts.forEach((how, cut) -> { var p = new Visitor(h); moving(() -> { h.assertTrue(p.enter() == InnerWorldService.Block.OK, "Refused"); MirrorWorldPlaces.name(p); ticks(MirrorWorld.COVER + 3 * MirrorWorld.BEAT); h.assertTrue(wrong(h, p.floor(), 3, MirrorWorld.Part::blade) == null, "The scene did not begin");
            cut.accept(p); h.assertTrue(!p.data().getInnerWorld().inside() && p.level() == h.getLevel(), "Still inside after " + how); }); ticks(40); trees(h, p.floor(), "After " + how); h.assertTrue(MirrorWorldPlaces.nameAge(p) < 0, "The name goes on after " + how);
            moving(() -> { h.assertTrue(p.enter() == InnerWorldService.Block.OK && MirrorWorldPlaces.name(p), "Cannot hear it anew after " + how); InnerWorldService.leave(p, p.data()); }); });
        h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void nextVisitMendsWhatACrashLeft(GameTestHelper h) {
        var p = new Visitor(h); moving(() -> { h.assertTrue(p.enter() == InnerWorldService.Block.OK, "Refused"); MirrorWorldPlaces.name(p); ticks(MirrorWorld.COVER + 2 * MirrorWorld.BEAT); InnerWorldService.forget(p); MirrorWorldPlaces.stopped(null); p.turn(); // the server forgot everything
            h.assertTrue(!p.data().getInnerWorld().inside() && wrong(h, p.floor(), 0, MirrorWorld.Part::tree) != null, "Nothing to mend"); h.assertTrue(p.enter() == InnerWorldService.Block.OK, "Refused"); trees(h, p.floor(), "After a crash"); InnerWorldService.leave(p, p.data()); }); h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void borrowedPlaceIsMendedForTheNextOne(GameTestHelper h) {
        var owner = new Visitor(h); var guest = new Visitor(h); var border = inner(h).getWorldBorder(); double size = border.getSize(), x = border.getCenterX(), z = border.getCenterZ();
        try { moving(() -> { h.assertTrue(owner.enter() == InnerWorldService.Block.OK, "Refused"); MirrorWorldPlaces.name(owner); ticks(MirrorWorld.COVER + 4 * MirrorWorld.BEAT); InnerWorldService.leave(owner, owner.data()); // no time to put anything back
            h.assertTrue(wrong(h, owner.floor(), 0, MirrorWorld.Part::tree) != null, "Nothing left behind to mend"); border.setCenter(owner.floor().getX() + .5, owner.floor().getZ() + .5); border.setSize(200); // only this place is inside
            h.assertTrue(guest.enter() == InnerWorldService.Block.OK && guest.floor().equals(owner.floor()), "The place was not lent"); trees(h, guest.floor(), "The borrowed place"); h.assertTrue(MirrorWorldPlaces.nameAge(guest) < 0 && MirrorWorldPlaces.nameAge(owner) < 0, "The name of the other goes on"); ticks(MirrorWorld.SCENE); trees(h, guest.floor(), "Later");
            h.assertTrue(MirrorWorldPlaces.name(guest), "The guest cannot hear the name"); ticks(MirrorWorld.COVER); h.assertTrue(wrong(h, guest.floor(), 0, MirrorWorld.Part::blade) == null, "The name does nothing in a borrowed place"); InnerWorldService.leave(guest, guest.data()); });
        } finally { border.setCenter(x, z); border.setSize(size); }
        ticks(40); trees(h, owner.floor(), "Both gone"); h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void twoPlayersHearTheirOwnName(GameTestHelper h) {
        var a = new Visitor(h); var b = new Visitor(h); moving(() -> { h.assertTrue(a.enter() == InnerWorldService.Block.OK && b.enter() == InnerWorldService.Block.OK, "Refused"); var apart = a.floor().subtract(b.floor()); h.assertTrue(Math.max(Math.abs(apart.getX()), Math.abs(apart.getZ())) >= 512, "Too near");
            MirrorWorldPlaces.name(a); ticks(MirrorWorld.COVER + MirrorWorld.BEAT); trees(h, b.floor(), "The other place"); MirrorWorldPlaces.name(b); ticks(MirrorWorld.COVER); h.assertTrue(wrong(h, b.floor(), 0, MirrorWorld.Part::blade) == null && wrong(h, b.floor(), 1, MirrorWorld.Part::tree) == null, "The second name is not on its own time");
            InnerWorldService.leave(a, a.data()); ticks(MirrorWorld.SCENE); h.assertTrue(wrong(h, b.floor(), MirrorWorld.PAIRS - 1, MirrorWorld.Part::blade) == null, "The scene stopped when somebody else left"); trees(h, a.floor(), "Whoever left"); InnerWorldService.leave(b, b.data()); }); ticks(40); trees(h, b.floor(), "Both gone"); h.succeed();
    }
    @GameTest(batch = BATCH, template = "empty")
    public static void oldStoneFloorBecomesWater(GameTestHelper h) {
        var chunk = inner(h).getChunk(4000, 4000); int y = InnerWorldSlots.FLOOR_Y - 1; var section = chunk.getSection(chunk.getSectionIndex(y)); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) section.setBlockState(x, y & 15, z, Blocks.SMOOTH_STONE.defaultBlockState(), false);
        MirrorWorldPlaces.floor(new ChunkEvent.Load(chunk, false)); int whole = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { var state = section.getBlockState(x, y & 15, z); h.assertTrue(state.is(ModBlocks.INNER_MIRROR.get()) && state.getValue(MirrorBlock.REFLECT), "Still stone"); if (state.getValue(MirrorBlock.TILE) == 1) whole++; }
        h.assertTrue(whole == 64, "Drawn by " + whole + " blocks and not by one in four"); h.succeed();
    }
}
