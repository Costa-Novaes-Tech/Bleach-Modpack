package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.FlameArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.TaimatsuPath;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The fire of the Shikai of Ryujin Jakka: the rule of the Taimatsu is the one it always had, and the clients are told what they need to draw it. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class FlameGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<FlameArtS2C> told) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Fogo" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2)); p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 50, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var floor = new ArrayList<BlockPos>(); for (int x = -2; x <= 2; x++) for (int z = -12; z <= 12; z++) floor.add(p.blockPosition().offset(x, -1, z)); GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("ryujin_jakka"); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit(); d.getCharacter().unlockForm("shikai"); d.getCharacter().setMastery("zanpakuto", "shikai", 100); d.getCharacter().setActiveForm("zanpakuto", "shikai"); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RYUJIN_JAKKA.get())); FlameArtService.watch(p, told::add); return p;
    }
    private static Husk target(GameTestHelper h, FakePlayer p, double z) { var t = EntityType.HUSK.create(h.getLevel()); t.setPos(p.position().add(0, 0, z)); t.setBaby(false); t.setNoAi(true); t.setNoGravity(true); t.setSilent(true); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000); t.setHealth(2000); h.getLevel().addFreshEntity(t); return t; }
    private static void done(GameTestHelper h, FakePlayer p, List<FlameArtS2C> told, Entity... all) { for (var m : told) h.assertTrue(m.valid(), "The client would drop " + m); RyujinTechniqueService.cancel(p); FlameArtService.watch(p, null); FlameArtService.prepares(false); for (var e : all) e.discard(); h.succeed(); }
    private static List<Integer> ages(List<FlameArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).map(FlameArtS2C::age).toList(); }

    /** From the first tick to the last, twenty blows, and nobody in the clean circle; the clients follow the same count. */
    private static void whole(GameTestHelper h, int ready) {
        var told = new ArrayList<FlameArtS2C>(); var p = player(h, told); FlameArtService.prepares(ready > 0); var in = target(h, p, 6); var clean = target(h, p, -1.5); var far = target(h, p, -11); float[] first = {-1}; long began = h.getLevel().getGameTime();
        TechniqueService.executeSlot(p, data(p), 3); h.assertTrue(data(p).getResources().getCurrentReiatsu() == 60 && data(p).getStatus().getTechniqueSlot3CooldownTicks() == 300, "Cost or cooldown changed"); FlameArtService.prepares(false);
        h.onEachTick(() -> { if (first[0] < 0 && in.getHealth() < 2000) first[0] = h.getLevel().getGameTime() - began; });
        h.runAfterDelay(214, () -> { float lost = 2000 - in.getHealth(); var turning = told.stream().filter(m -> m.task() == FlameArtS2C.TAIMATSU).toList();
            h.assertTrue(clean.getHealth() == 2000 && far.getHealth() == 2000, "It hurt outside of its ring"); h.assertTrue(Math.abs(first[0] - ready) <= 1, "The first blow came on tick " + first[0]); h.assertTrue(lost > 0 && told.stream().filter(m -> m.task() == FlameArtS2C.BURN).count() == 20, "Blows told: " + told.stream().filter(m -> m.task() == FlameArtS2C.BURN).count() + ", lost " + lost);
            h.assertTrue(turning.size() == TaimatsuPath.LASTS + ready && turning.get(0).age() == 0 && turning.stream().allMatch(m -> m.ready() == ready) && ages(told, FlameArtS2C.END).isEmpty(), "Told " + turning.size() + " ticks, from " + turning.get(0) + ", ends " + ages(told, FlameArtS2C.END)); done(h, p, told, in, clean, far); });
    }
    @GameTest(template = "empty", batch = "flame_whole", timeoutTicks = 240) public static void taimatsuKeepsItsRuleAndTellsIt(GameTestHelper h) { whole(h, 0); }
    /** R-1, only for a comparison in the game: the same blows, four ticks later. */
    @GameTest(template = "empty", batch = "flame_ready", timeoutTicks = 240) public static void taimatsuWithPreparationOnlyComesLater(GameTestHelper h) { whole(h, FlameArtService.READY); }

    @GameTest(template = "empty", batch = "flame_cut", timeoutTicks = 60)
    public static void taimatsuEndsForEveryoneWhenTheFormDoes(GameTestHelper h) {
        var told = new ArrayList<FlameArtS2C>(); var p = player(h, told); h.assertTrue(!FlameArtService.prepares(), "The preparation must be off by itself"); TechniqueService.executeSlot(p, data(p), 3);
        h.runAfterDelay(20, () -> data(p).getCharacter().setActiveForm("zanpakuto", "sealed")); h.runAfterDelay(26, () -> { int n = told.size(); h.assertTrue(ages(told, FlameArtS2C.END).size() == 1, "Ends told: " + ages(told, FlameArtS2C.END)); h.runAfterDelay(6, () -> { h.assertTrue(told.size() == n, "It was told after its end"); done(h, p, told); }); });
    }
    /** A common blow of the Shikai burns for as long as it did, and says so; the Bankai does not use this fire. */
    @GameTest(template = "empty", batch = "flame_hit", timeoutTicks = 40)
    public static void blowsOfTheShikaiTellWhoBurns(GameTestHelper h) {
        var told = new ArrayList<FlameArtS2C>(); var p = player(h, told); var t = target(h, p, 2); ReleasePassives.flameHit(p, data(p), t); h.assertTrue(t.getRemainingFireTicks() == 80, "Burns " + t.getRemainingFireTicks());
        h.runAfterDelay(2, () -> { h.assertTrue(told.equals(List.of(new FlameArtS2C(p.getId(), FlameArtS2C.BURN, 80, 0, List.of(t.getId())))), "Told " + told); told.clear(); data(p).getCharacter().setActiveForm("zanpakuto", "bankai"); ReleasePassives.flameHit(p, data(p), t); h.assertTrue(t.getRemainingFireTicks() == 160, "The Bankai burns " + t.getRemainingFireTicks()); h.runAfterDelay(2, () -> { h.assertTrue(told.isEmpty(), "The Bankai told " + told); done(h, p, told, t); }); });
    }
}
