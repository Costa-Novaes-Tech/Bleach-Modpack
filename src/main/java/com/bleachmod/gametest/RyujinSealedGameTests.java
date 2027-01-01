package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.RyujinArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The sealed Ryujin Jakka: two cuts that did not change but for the push of the second, and two blows of bare hands. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class RyujinSealedGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    /** On a stone floor that goes from {@code back} blocks behind him to {@code ahead} blocks in front. */
    private static FakePlayer player(GameTestHelper h, List<RyujinArtS2C> told, int back, int ahead) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Genr" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 50, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var floor = new ArrayList<BlockPos>(); for (int x = -3; x <= 3; x++) for (int z = -back; z <= ahead; z++) floor.add(p.blockPosition().offset(x, -1, z)); GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("ryujin_jakka"); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); d.getCharacter().setMastery("zanpakuto", "shikai", 100); d.getCharacter().setActiveForm("zanpakuto", "sealed"); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
        RyujinArtService.watch(p, told::add); return p;
    }
    /** A body with weight and no will: what moves it is the blow. */
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z, int health) {
        var t = EntityType.HUSK.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setBaby(false); t.goalSelector.removeAllGoals(g -> true); t.targetSelector.removeAllGoals(g -> true); t.setSilent(true); t.setOnGround(true);
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health); t.setHealth(health); h.getLevel().addFreshEntity(t); return t;
    }
    private static void cast(FakePlayer p, int slot) { TechniqueService.executeSlot(p, data(p), slot); }
    private static void done(GameTestHelper h, FakePlayer p, List<RyujinArtS2C> told, Entity... targets) {
        for (var m : told) h.assertTrue(m.valid(), "The client would drop " + m);
        ElementalTechniqueService.cancel(p); RyujinArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed();
    }
    private static List<Integer> ages(List<RyujinArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).map(RyujinArtS2C::age).toList(); }
    private static boolean hurt(LivingEntity t) { return t.getHealth() < t.getMaxHealth(); }
    private static double flat(Vec3 a, Vec3 b) { return a.subtract(b).horizontalDistance(); }

    private static void thrown(GameTestHelper h, int health, double least, double most) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 16); var start = p.position(); var t = target(h, p, 0, 3.2, health); var beside = target(h, p, .9, 3.3, health); var from = t.position(); cast(p, 3);
        h.assertTrue(data(p).getResources().getCurrentReiatsu() == 85 && data(p).getStatus().getTechniqueSlot3CooldownTicks() == 160, "Cost or cooldown");
        h.runAfterDelay(6, () -> h.assertTrue(!hurt(t), "It hurt before the fist arrived"));
        h.runAfterDelay(12, () -> h.assertTrue(hurt(t) && !hurt(beside) && Math.abs(flat(p.position(), from) - 1.3) < .05 && flat(p.position(), start) <= 2.001, "The step stopped at " + p.position().subtract(start) + ", hurt " + t.getHealth() + " " + beside.getHealth()));
        h.runAfterDelay(44, () -> {
            double far = flat(t.position(), from); h.assertTrue(far > least && far < most, "Thrown " + far);
            h.assertTrue(ages(told, RyujinArtS2C.HIT).equals(List.of(8)) && told.stream().anyMatch(m -> m.task() == RyujinArtS2C.FIST && m.age() == 6 && m.targets().equals(List.of(t.getId()))) && ages(told, RyujinArtS2C.END).isEmpty() && RyujinArtService.running(p) == 0, "Told: " + told);
            done(h, p, told, t, beside);
        });
    }
    @GameTest(template = "empty", batch = "ryujin_fist", timeoutTicks = 70)
    public static void ikkotsuThrowsTheOneHeAimsAt(GameTestHelper h) { thrown(h, 80, 5.3, 6.8); }
    @GameTest(template = "empty", batch = "ryujin_fist_heavy", timeoutTicks = 70)
    public static void ikkotsuThrowsABossHalfAsHard(GameTestHelper h) { thrown(h, 100, 1, 3.5); }

    @GameTest(template = "empty", batch = "ryujin_fist_wall", timeoutTicks = 50)
    public static void whoIsThrownStopsAtAWall(GameTestHelper h) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 12); var t = target(h, p, 0, 3, 80); var wall = new ArrayList<BlockPos>(); for (int x = -3; x <= 3; x++) for (int y = 0; y < 5; y++) wall.add(p.blockPosition().offset(x, y, 6)); GameTestStage.build(h, wall, Blocks.STONE.defaultBlockState()); double face = wall.get(0).getZ(); cast(p, 3);
        h.onEachTick(() -> h.assertTrue(t.getBoundingBox().maxZ <= face + 1e-3, "Through the wall: " + t.position()));
        h.runAfterDelay(30, () -> { h.assertTrue(hurt(t) && t.getBoundingBox().maxZ > face - .2, "It never got there: " + t.position()); done(h, p, told, t); });
    }

    @GameTest(template = "empty", batch = "ryujin_fists", timeoutTicks = 70)
    public static void sokotsuHoldsAndThenBreaksWhereItStands(GameTestHelper h) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 12); var t = target(h, p, 0, 2.9, 80); var from = t.position(); cast(p, 4);
        h.assertTrue(data(p).getResources().getCurrentReiatsu() == 75 && data(p).getStatus().getTechniqueSlot4CooldownTicks() == 280, "Cost or cooldown");
        for (int k = 11; k <= 13; k++) h.runAfterDelay(k, () -> { h.assertTrue(!hurt(t) && flat(t.position(), from) < .05, "Not held: " + t.position().subtract(from) + " " + t.getHealth()); t.setDeltaMovement(.4, 0, .4); });
        h.runAfterDelay(44, () -> {
            h.assertTrue(hurt(t) && flat(t.position(), from) < .6, "It was pushed " + t.position().subtract(from) + " " + t.getHealth()); var held = told.stream().filter(m -> m.task() == RyujinArtS2C.FISTS && m.age() >= 10 && m.age() < 14).toList();
            h.assertTrue(ages(told, RyujinArtS2C.HIT).equals(List.of(14)) && held.size() == 4 && held.stream().allMatch(m -> m.targets().equals(List.of(t.getId()))), "Told: " + told); h.assertTrue(ages(told, RyujinArtS2C.END).isEmpty(), "END"); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "ryujin_fists_heavy", timeoutTicks = 50)
    public static void sokotsuDoesNotHoldABossWhoMayStepAway(GameTestHelper h) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 12); var t = target(h, p, 0, 2.5, 100); cast(p, 4);
        h.runAfterDelay(12, () -> t.setPos(t.position().add(0, 0, 4)));
        h.runAfterDelay(20, () -> { h.assertTrue(!hurt(t) && ages(told, RyujinArtS2C.HIT).isEmpty() && told.stream().filter(m -> m.age() > 13).allMatch(m -> m.targets().isEmpty()), "It reached who had left: " + told); done(h, p, told, t); });
    }

    @GameTest(template = "empty", batch = "ryujin_nobody", timeoutTicks = 60)
    public static void withNobodyAheadHeStandsAndStillPays(GameTestHelper h) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 12); var start = p.position(); var far = target(h, p, 0, 4.2, 80); var behind = target(h, p, 0, -2, 80); cast(p, 3);
        h.runAfterDelay(20, () -> { h.assertTrue(p.position().equals(start) && !hurt(far) && !hurt(behind) && data(p).getResources().getCurrentReiatsu() <= 90, "Ikkotsu found somebody"); cast(p, 4); });
        h.runAfterDelay(45, () -> { h.assertTrue(p.position().equals(start) && !hurt(far) && !hurt(behind) && ages(told, RyujinArtS2C.HIT).isEmpty() && data(p).getStatus().getTechniqueSlot4CooldownTicks() > 0, "Sokotsu found somebody"); done(h, p, told, far, behind); });
    }

    @GameTest(template = "empty", batch = "ryujin_edge", timeoutTicks = 40)
    public static void theStepNeverLeavesTheFloor(GameTestHelper h) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 0); var start = p.position(); var t = target(h, p, 0, 3.2, 80); t.setNoGravity(true); cast(p, 3);
        h.runAfterDelay(7, () -> h.assertTrue(p.position().equals(start), "Over the edge: " + p.position().subtract(start)));
        h.runAfterDelay(14, () -> { h.assertTrue(p.position().equals(start) && hurt(t), "Over the edge: " + p.position().subtract(start)); done(h, p, told, t); });
    }
    @GameTest(template = "empty", batch = "ryujin_step_wall", timeoutTicks = 40)
    public static void theStepNeverEntersABlock(GameTestHelper h) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 8); var start = p.position(); var t = target(h, p, 0, 3.2, 80); GameTestStage.build(h, List.of(p.blockPosition().offset(0, 0, 1)), Blocks.STONE_SLAB.defaultBlockState()); cast(p, 3);
        h.runAfterDelay(14, () -> { h.assertTrue(p.position().equals(start) && hurt(t), "Into the block: " + p.position().subtract(start) + " " + t.getHealth()); done(h, p, told, t); });
    }

    /** What ends it before the blow takes the blow away too. */
    private static void interrupted(GameTestHelper h, int slot, int when, java.util.function.Consumer<FakePlayer> how) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 12); var t = target(h, p, 0, 2.6, 80); cast(p, slot); h.runAfterDelay(when, () -> how.accept(p));
        h.runAfterDelay(20, () -> { var ends = ages(told, RyujinArtS2C.END); h.assertTrue(!hurt(t) && ages(told, RyujinArtS2C.HIT).isEmpty() && ends.size() == 1 && ends.get(0) >= when && ends.get(0) <= when + 1 && RyujinArtService.running(p) == 0 && !ElementalTechniqueService.busy(p), "END " + ends + " " + t.getHealth()); done(h, p, told, t); });
    }
    @GameTest(template = "empty", batch = "ryujin_stop_item", timeoutTicks = 40)
    public static void puttingTheSwordAwayStopsTheFist(GameTestHelper h) { interrupted(h, 3, 5, p -> p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY)); }
    @GameTest(template = "empty", batch = "ryujin_stop_form", timeoutTicks = 40)
    public static void changingFormFreesWhoWasHeld(GameTestHelper h) { interrupted(h, 4, 12, p -> data(p).getCharacter().setActiveForm("zanpakuto", "shikai")); }
    @GameTest(template = "empty", batch = "ryujin_stop_stun", timeoutTicks = 40)
    public static void aStunStopsBothFists(GameTestHelper h) { interrupted(h, 4, 6, p -> { var tag = new CompoundTag(); tag.putInt("breakTicks", 20); data(p).getGuard().load(tag); }); }

    /** The second cut pushes further than the first, which only gives the small knock of every wound. */
    private static void pushed(GameTestHelper h, int health, double more) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 16); var a = target(h, p, 0, 3, health); var spot = a.position(); double[] first = new double[1]; cast(p, 1);
        h.runAfterDelay(30, () -> { first[0] = flat(a.position(), spot); h.assertTrue(hurt(a), "The first cut missed"); a.discard(); var b = target(h, p, 0, 3, health); cast(p, 2);
            h.runAfterDelay(30, () -> { double second = flat(b.position(), spot); h.assertTrue(hurt(b) && Math.abs(second - first[0] - more) < .15, "First " + first[0] + ", second " + second); h.assertTrue(ages(told, RyujinArtS2C.HIT).equals(List.of(6, 6)), "Told: " + told); done(h, p, told, b); }); });
    }
    @GameTest(template = "empty", batch = "ryujin_rebuff", timeoutTicks = 90)
    public static void rebuffPushesABlockAndAHalf(GameTestHelper h) { pushed(h, 80, 1.5); }
    @GameTest(template = "empty", batch = "ryujin_rebuff_heavy", timeoutTicks = 90)
    public static void rebuffPushesABossHalfABlock(GameTestHelper h) { pushed(h, 100, .5); }

    /** One sound per strike, and never the one of fire. */
    private static void sounds(GameTestHelper h, int slot, boolean somebody, String... expected) {
        var told = new ArrayList<RyujinArtS2C>(); var p = player(h, told, 3, 12); var t = target(h, p, somebody ? 0 : 20, 2.8, 80); var heard = GameTestStage.hear(h, p.position(), 1); cast(p, slot);
        h.runAfterDelay(26, () -> { h.assertTrue(heard.equals(List.of(expected)), "Heard: " + heard); done(h, p, told, t); });
    }
    @GameTest(template = "empty", batch = "ryujin_sound_cut", timeoutTicks = 40)
    public static void nadegiriSoundsOnce(GameTestHelper h) { sounds(h, 1, true, "5:entity.player.attack.sweep"); }
    @GameTest(template = "empty", batch = "ryujin_sound_rebuff", timeoutTicks = 40)
    public static void rebuffSoundsOfWindAndStone(GameTestHelper h) { sounds(h, 2, true, "4:entity.ender_dragon.flap", "6:block.stone.break"); }
    @GameTest(template = "empty", batch = "ryujin_sound_air", timeoutTicks = 40)
    public static void aFistInTheAirIsLight(GameTestHelper h) { sounds(h, 3, false, "2:posture_sheathe", "8:entity.player.attack.weak"); }
}
