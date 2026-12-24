package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The Bankai of Benihime: where it opens (BN-1), how it walks the floor (BN-2), and what the clients are told of it. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class BenihimeBankaiGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<BenihimeArtS2C> told) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Sew" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2)); p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 60, at.getZ() + .5); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("benihime"); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit(); for (String f : List.of("sealed", "shikai", "bankai")) { d.getCharacter().unlockForm(f); d.getCharacter().setMastery("zanpakuto", f, 100); } d.getCharacter().setActiveForm("zanpakuto", "bankai");
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.BENIHIME.get())); BenihimeArtService.watch(p, told::add); h.onEachTick(() -> { p.tickCount++; data(p).getStatus().tickTransientState(); BenihimeTechniqueService.tick(p, data(p)); }); return p;
    }
    private static Zombie target(GameTestHelper h, FakePlayer p, double x, double z) { var t = EntityType.ZOMBIE.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setNoAi(true); t.setNoGravity(true); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); t.setHealth(1000); t.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); h.getLevel().addFreshEntity(t); return t; }
    private static void done(GameTestHelper h, FakePlayer p, LivingEntity... targets) { BenihimeTechniqueService.cancel(p); BenihimeArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed(); }
    /** Stone under the feet of the player, {@code up} blocks higher from {@code step} on. Gone by itself when the test ends. */
    private static void floor(GameTestHelper h, FakePlayer p, int step, int up) { var at = p.blockPosition(); var blocks = new ArrayList<BlockPos>(); for (int x = -1; x <= 1; x++) for (int z = -1; z <= 15; z++) blocks.add(at.offset(x, z >= step ? up - 1 : -1, z)); GameTestStage.build(h, blocks, Blocks.STONE.defaultBlockState()); }

    // ---- BN-1 ----
    @GameTest(template = "empty", batch = "bn1_aimed", timeoutTicks = 60)
    public static void dissectionOpensOnTheEnemyUnderTheAim(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); var t = target(h, p, 0, 9); var beside = target(h, p, 3, 9); var outside = target(h, p, 5, 9); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 1), "Dissection refused");
        h.runAfterDelay(8, () -> h.assertTrue(t.getHealth() == 1000, "Dissection skipped its warning"));
        h.runAfterDelay(30, () -> { h.assertTrue(t.getHealth() < 1000 && beside.getHealth() < 1000, "The enemy under the aim was not opened"); h.assertTrue(outside.getHealth() == 1000, "The radius grew"); h.assertTrue(Math.abs(t.getHealth() - beside.getHealth()) < .01, "Damage changed"); done(h, p, t, beside, outside); });
    }
    @GameTest(template = "empty", batch = "bn1_empty", timeoutTicks = 60)
    public static void dissectionWithNobodyUnderTheAimOpensAtItsReach(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); var t = target(h, p, 3, 16); var near = target(h, p, 3, 9); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 1), "Dissection refused");
        h.runAfterDelay(30, () -> { h.assertTrue(t.getHealth() < 1000 && near.getHealth() == 1000, "Without anybody under the aim it is no longer at sixteen blocks"); done(h, p, t, near); });
    }
    @GameTest(template = "empty", batch = "bn1_far", timeoutTicks = 60)
    public static void dissectionDoesNotReachFartherForAnEnemy(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); var t = target(h, p, 0, 21); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 1), "Dissection refused");
        h.runAfterDelay(30, () -> { h.assertTrue(t.getHealth() == 1000, "The reach grew"); done(h, p, t); });
    }

    // ---- BN-2 ----
    @GameTest(template = "empty", batch = "bn2_floor", timeoutTicks = 40)
    public static void pathOpensOnTheFloorLookingALittleDown(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); floor(h, p, 99, 0); var start = p.position(); p.setXRot(4); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Path refused four degrees down");
        h.runAfterDelay(12, () -> { h.assertTrue(p.getZ() - start.z > 11.4 && p.getZ() - start.z <= 12.01 && Math.abs(p.getY() - start.y) < .1, "It went " + p.position().subtract(start)); p.setPos(start); p.setXRot(20); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Path refused twenty degrees down"); });
        h.runAfterDelay(24, () -> { h.assertTrue(p.getZ() - start.z > 11.4 && p.getZ() - start.z <= 12.01 && Math.abs(p.getY() - start.y) < .1, "It went " + p.position().subtract(start)); done(h, p); });
    }
    @GameTest(template = "empty", batch = "bn2_step", timeoutTicks = 40)
    public static void pathFollowsTheFloorUpAStep(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); floor(h, p, 6, 1); var start = p.position(); p.setXRot(6); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Path refused on a step");
        h.runAfterDelay(12, () -> { h.assertTrue(p.getZ() - start.z > 11.4 && Math.abs(p.getY() - start.y - 1) < .1, "It went " + p.position().subtract(start)); done(h, p); });
    }
    @GameTest(template = "empty", batch = "bn2_down", timeoutTicks = 40)
    public static void pathFollowsTheFloorDownAStep(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); floor(h, p, 6, -1); var start = p.position(); p.setXRot(6); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Path refused on a step");
        h.runAfterDelay(12, () -> { h.assertTrue(p.getZ() - start.z > 11.4 && Math.abs(p.getY() - start.y + 1) < .1, "It went " + p.position().subtract(start)); done(h, p); });
    }
    @GameTest(template = "empty", batch = "bn2_wall", timeoutTicks = 60)
    public static void pathOnTheFloorStillStopsAtAWall(GameTestHelper h) {
        var p = player(h, new ArrayList<>()); floor(h, p, 99, 0); var at = p.blockPosition(); var wall = new ArrayList<BlockPos>(); for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) wall.add(at.offset(x, y, 6)); GameTestStage.build(h, wall, Blocks.STONE.defaultBlockState());
        var start = p.position(); p.setXRot(6); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Path refused before a wall");
        h.runAfterDelay(12, () -> { h.assertTrue(p.getZ() - start.z > 4 && p.getZ() < at.getZ() + 6, "It went " + p.position().subtract(start)); p.setPos(start); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Second path refused"); });
        h.runAfterDelay(14, () -> { var late = new ArrayList<BlockPos>(); for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) late.add(at.offset(x, y, 3)); GameTestStage.build(h, late, Blocks.STONE.defaultBlockState()); });
        h.runAfterDelay(26, () -> { h.assertTrue(p.position().distanceToSqr(start) < .1, "It went through a wall that came later: " + p.position().subtract(start)); done(h, p); });
    }

    // ---- what the clients are told ----
    private static List<BenihimeArtS2C> of(List<BenihimeArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).toList(); }
    private static String ages(List<BenihimeArtS2C> m) { return m.stream().map(x -> "" + x.age()).toList().toString(); }

    @GameTest(template = "empty", batch = "seam_cut", timeoutTicks = 120)
    public static void cutsAndWhoStaysExposedAreTold(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var t = target(h, p, 0, 9); var leaves = target(h, p, 2, 9); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 1), "Dissection refused"); h.runAfterDelay(17, () -> leaves.setPos(p.position().add(12, 0, 0)));
        h.runAfterDelay(30, () -> {
            var first = of(told, BenihimeArtS2C.HIT); var second = of(told, BenihimeArtS2C.BLAST); h.assertTrue(first.size() == 1 && first.get(0).age() == 12 && first.get(0).targets().size() == 2 && second.size() == 1 && second.get(0).age() == 24 && second.get(0).targets().equals(List.of(t.getId())), "Cuts told: " + first + second);
            var now = of(told, BenihimeArtS2C.EXPOSED); h.assertTrue(BenihimeArtService.running(p) == 2, "Who left keeps the first cut, who stayed has both: " + BenihimeArtService.running(p));
            var last = now.get(now.size() - 1); h.assertTrue(last.size() == 2 && last.targets().equals(List.of(t.getId())), "Two cuts: " + last); h.assertTrue(BenihimeTechniqueService.damageBonus(p, t) > .19 && BenihimeTechniqueService.damageBonus(p, leaves) > .19, "Exposure changed");
        });
        h.runAfterDelay(76, () -> h.assertTrue(BenihimeTechniqueService.damageBonus(p, leaves) == 0 && BenihimeTechniqueService.damageBonus(p, t) > .19 && BenihimeArtService.running(p) == 1, "The drawing and the exposure disagree in the middle"));
        h.runAfterDelay(90, () -> { h.assertTrue(BenihimeTechniqueService.damageBonus(p, t) == 0 && BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 2, "The seam outlived the exposure"); done(h, p, t, leaves); });
    }
    @GameTest(template = "empty", batch = "seam_mend", timeoutTicks = 60)
    public static void eachPulseOfTheCureIsTold(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); p.setHealth(5); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 2), "Reconstruction refused");
        h.runAfterDelay(36, () -> { h.assertTrue(ages(of(told, BenihimeArtS2C.HIT)).equals("[10, 20]") && ages(of(told, BenihimeArtS2C.BLAST)).equals("[30]"), "Pulses told: " + ages(of(told, BenihimeArtS2C.HIT))); h.assertTrue(of(told, BenihimeArtS2C.MEND).get(0).targets().equals(List.of(p.getId())) && BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).isEmpty(), "Who is sewn, or its end"); done(h, p); });
    }
    @GameTest(template = "empty", batch = "seam_way", timeoutTicks = 100)
    public static void theWayAndWhoGoesThroughAreTold(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); floor(h, p, 99, 0); p.setXRot(5); var start = p.position(); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Path refused");
        h.runAfterDelay(14, () -> { var way = of(told, BenihimeArtS2C.WAY); var pass = of(told, BenihimeArtS2C.PASS); h.assertTrue(!way.isEmpty() && way.get(0).age() == 0 && way.get(0).from().distanceTo(start) < .05 && way.get(0).to().distanceTo(p.position()) < .05 && way.get(0).id() == of(told, BenihimeArtS2C.PATH).get(0).id(), "The way is not where it is"); h.assertTrue(pass.size() == 1 && pass.get(0).targets().equals(List.of(p.getId())), "Nobody went through: " + pass); });
        h.runAfterDelay(80, () -> { h.assertTrue(of(told, BenihimeArtS2C.END).size() == 1 && BenihimeArtService.running(p) == 0, "The way was not closed"); done(h, p); });
    }
    @GameTest(template = "empty", batch = "seam_last", timeoutTicks = 90)
    public static void theLastStitchIsToldOnEveryPulse(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var t = target(h, p, 0, 12); var edge = target(h, p, 11, 12); var outside = target(h, p, 13, 12); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 4), "Last stitch refused");
        h.runAfterDelay(70, () -> {
            var hits = of(told, BenihimeArtS2C.HIT); var last = of(told, BenihimeArtS2C.BLAST); h.assertTrue(ages(hits).equals("[12, 24, 36, 48]") && ages(last).equals("[60]"), "Pulses: " + ages(hits) + ages(last)); for (var m : hits) h.assertTrue(m.targets().contains(t.getId()) && m.targets().contains(edge.getId()) && !m.targets().contains(outside.getId()), "Reached: " + m);
            h.assertTrue(t.getHealth() < 1000 && outside.getHealth() == 1000 && BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).isEmpty(), "Damage or end changed"); done(h, p, t, edge, outside);
        });
    }
    @GameTest(template = "empty", batch = "seam_interrupted", timeoutTicks = 140)
    public static void whateverInterruptsTheBankaiEndsItsSeams(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 9); d.getResources().setCostsDisabled(true); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 4), "Last stitch refused");
        h.runAfterDelay(20, () -> { var g = d.getGuard(); g.reset(); g.request(p.level().getGameTime()); g.absorb(1e6F); });
        h.runAfterDelay(24, () -> { h.assertTrue(BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 1, "A stun left the seam open"); d.getGuard().reset(); d.getStatus().clearCooldowns(); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 1), "Dissection refused"); });
        h.runAfterDelay(54, () -> { h.assertTrue(BenihimeArtService.running(p) == 1, "Nobody is exposed"); d.getCharacter().setActiveForm("zanpakuto", "shikai"); });
        h.runAfterDelay(58, () -> { h.assertTrue(BenihimeArtService.running(p) == 0 && BenihimeTechniqueService.damageBonus(p, t) == 0, "Another form kept the seams of the exposed"); d.getCharacter().setActiveForm("zanpakuto", "bankai"); floor(h, p, 99, 0); d.getStatus().clearCooldowns(); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Path refused"); });
        h.runAfterDelay(70, () -> { h.assertTrue(BenihimeArtService.running(p) == 1, "The way is not there"); p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); });
        h.runAfterDelay(74, () -> { h.assertTrue(BenihimeArtService.running(p) == 0, "Putting the sword away kept the way"); done(h, p, t); });
    }
}
