package com.bleachmod.gametest;

import com.bleachmod.common.AreaWarnings;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The sealed Benihime: how much the six rods forgive the aim, what each art tells and when, what interrupts it and what it costs. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class BenihimeSealedGameTests {
    private record Told(int tick, BenihimeArtS2C message) { }
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<Told> told) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Seal" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 90, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("benihime"); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); for (String f : List.of("sealed", "shikai")) d.getCharacter().setMastery("zanpakuto", f, 100); d.getCharacter().setActiveForm("zanpakuto", "sealed");
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.BENIHIME.get()));
        long[] start = {h.getLevel().getGameTime()};
        BenihimeArtService.watch(p, m -> told.add(new Told((int) (h.getLevel().getGameTime() - start[0]), m)));
        h.onEachTick(() -> { p.tickCount++; data(p).getStatus().tickTransientState(); BenihimeTechniqueService.tick(p, data(p)); }); return p;
    }
    private static <T extends LivingEntity> T body(GameTestHelper h, FakePlayer p, EntityType<T> type, double x, double z) {
        var t = type.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); ((Mob) t).setNoAi(true); t.setNoGravity(true);
        t.getAttribute(Attributes.ARMOR).setBaseValue(0); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); t.setHealth(1000); h.getLevel().addFreshEntity(t); return t;
    }
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z) { return body(h, p, EntityType.HUSK, x, z); }
    private static void done(GameTestHelper h, FakePlayer p, List<Told> told, LivingEntity... targets) {
        for (var m : told) h.assertTrue(m.message().valid(), "The client would drop " + m.message());
        BenihimeTechniqueService.cancel(p); BenihimeArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed(); }
    private static List<Told> of(List<Told> told, int task) { return told.stream().filter(m -> m.message().task() == task).toList(); }
    private static List<Integer> ages(List<Told> told, int task) { return of(told, task).stream().map(m -> m.message().age()).toList(); }
    private static boolean slowed(LivingEntity t) { return t.hasEffect(MobEffects.MOVEMENT_SLOWDOWN); }

    /** A husk is .6 wide: at 1.05 from the line of the eyes it is .75 outside, at 1.45 it is 1.15 outside. */
    @GameTest(template = "empty", batch = "sealed_rods_slack", timeoutTicks = 60)
    public static void rodsForgiveAnAimOneBlockOutsideAndNoMore(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var d = data(p); var t = target(h, p, 1.45, 7);
        float energy = d.getResources().getCurrentReiatsu();
        h.assertTrue(!BenihimeTechniqueService.executeSlot(p, d, 3), "More than a block outside the aim was accepted");
        h.assertTrue(d.getResources().getCurrentReiatsu() == energy && d.getStatus().getTechniqueSlot3CooldownTicks() == 0, "A refused cast was charged");
        h.runAfterDelay(3, () -> {
            var spark = of(told, BenihimeArtS2C.RODS);
            h.assertTrue(spark.size() == 1 && spark.get(0).message().targets().isEmpty() && told.size() == 1 && BenihimeArtService.running(p) == 0, "The refusal did not send a lone spark: " + told);
            told.clear(); t.setPos(p.position().add(1.05, 0, 7));
            h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Between half a block and one outside the aim was refused");
        });
        h.runAfterDelay(20, () -> {
            var held = of(told, BenihimeArtS2C.HELD);
            h.assertTrue(!held.isEmpty() && held.get(0).message().targets().equals(List.of(t.getId())) && slowed(t), "The body in the slack was not held");
            done(h, p, told, t);
        });
    }

    @GameTest(template = "empty", batch = "sealed_rods_aim", timeoutTicks = 40)
    public static void rodsPreferWhoIsUnderTheAimToANearerOneInTheSlack(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var beside = target(h, p, 1.05, 5); var aimed = target(h, p, 0, 11);
        h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Rods refused");
        h.runAfterDelay(20, () -> { h.assertTrue(slowed(aimed) && !slowed(beside), "The slack beat the aim"); done(h, p, told, beside, aimed); });
    }

    @GameTest(template = "empty", batch = "sealed_draw", timeoutTicks = 50)
    public static void caneDrawTellsItsCutOnSixAndEndsOnSixteen(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 3); float energy = d.getResources().getCurrentReiatsu();
        h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 1), "Cane draw refused");
        h.assertTrue(energy - d.getResources().getCurrentReiatsu() == 8 && d.getStatus().getTechniqueSlot1CooldownTicks() == 60, "Cane draw changed its cost or cooldown");
        h.runAfterDelay(5, () -> h.assertTrue(t.getHealth() == 1000, "Cut before its tick"));
        h.runAfterDelay(30, () -> {
            h.assertTrue(told.get(0).message().task() == BenihimeArtS2C.DRAW && told.get(0).message().age() == 0, "It did not begin with the draw");
            h.assertTrue(ages(told, BenihimeArtS2C.HIT).equals(List.of(6)) && ages(told, BenihimeArtS2C.END).equals(List.of(16)), "Ticks: " + ages(told, BenihimeArtS2C.HIT) + ages(told, BenihimeArtS2C.END));
            h.assertTrue(told.indexOf(of(told, BenihimeArtS2C.HIT).get(0)) < told.indexOf(of(told, BenihimeArtS2C.END).get(0)) && told.get(told.size() - 1).message().task() == BenihimeArtS2C.END, "Out of order");
            h.assertTrue(1000 - t.getHealth() == BenihimePolicy.CANE_DAMAGE, "Damage: " + (1000 - t.getHealth())); done(h, p, told, t);
        });
    }

    @GameTest(template = "empty", batch = "sealed_beam", timeoutTicks = 50)
    public static void byakuraiTellsItsHitOnEightAndEndsOnEighteen(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 9); float energy = d.getResources().getCurrentReiatsu();
        h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 2), "Byakurai refused");
        h.assertTrue(energy - d.getResources().getCurrentReiatsu() == 12 && d.getStatus().getTechniqueSlot2CooldownTicks() == 100, "Byakurai changed its cost or cooldown");
        h.runAfterDelay(7, () -> h.assertTrue(t.getHealth() == 1000, "Hit before its tick"));
        h.runAfterDelay(30, () -> {
            h.assertTrue(told.get(0).message().task() == BenihimeArtS2C.BEAM && ages(told, BenihimeArtS2C.HIT).equals(List.of(8)) && ages(told, BenihimeArtS2C.END).equals(List.of(18))
                    && told.get(told.size() - 1).message().task() == BenihimeArtS2C.END, "Told: " + ages(told, BenihimeArtS2C.HIT) + ages(told, BenihimeArtS2C.END));
            h.assertTrue(1000 - t.getHealth() == BenihimePolicy.BYAKURAI_DAMAGE, "Damage: " + (1000 - t.getHealth())); done(h, p, told, t);
        });
    }

    private static void rods(GameTestHelper h, EntityType<? extends LivingEntity> type, int held) {
        var told = new ArrayList<Told>(); var p = player(h, told); var d = data(p); @SuppressWarnings("unchecked") var t = body(h, p, (EntityType<LivingEntity>) type, 0, 9); float energy = d.getResources().getCurrentReiatsu();
        h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Six rods refused");
        h.assertTrue(energy - d.getResources().getCurrentReiatsu() == 18 && d.getStatus().getTechniqueSlot3CooldownTicks() == 180, "Six rods changed cost or cooldown");
        h.runAfterDelay(11, () -> h.assertTrue(!slowed(t), "Held before its tick"));
        h.runAfterDelay(14 + held + 6, () -> {
            h.assertTrue(told.get(0).message().task() == BenihimeArtS2C.RODS && ages(told, BenihimeArtS2C.RODS).stream().mapToInt(Integer::intValue).max().orElse(-1) == 11, "Rods before HELD: " + ages(told, BenihimeArtS2C.RODS));
            var on = of(told, BenihimeArtS2C.HELD); h.assertTrue(!on.isEmpty() && on.get(0).message().age() == 0 && on.get(0).message().size() == held && on.get(0).message().targets().equals(List.of(t.getId())), "HELD: " + on);
            h.assertTrue(ages(told, BenihimeArtS2C.END).equals(List.of(held)) && told.get(told.size() - 1).message().task() == BenihimeArtS2C.END && BenihimeArtService.running(p) == 0, "END: " + ages(told, BenihimeArtS2C.END));
            h.assertTrue(t.getHealth() == t.getMaxHealth() && !slowed(t), "The rods hurt, or never let go"); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "sealed_rods", timeoutTicks = 110)
    public static void rodsHoldACommonEnemySixtyTicks(GameTestHelper h) { rods(h, EntityType.HUSK, 60); }
    @GameTest(template = "empty", batch = "sealed_rods_boss", timeoutTicks = 80)
    public static void rodsHoldABossTwentyFourTicks(GameTestHelper h) { rods(h, EntityType.WITHER, 24); }

    @GameTest(template = "empty", batch = "sealed_senju", timeoutTicks = 60)
    public static void senjuTellsItsBlastOnTwentyFour(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 12); float energy = d.getResources().getCurrentReiatsu();
        h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 4), "Senju refused");
        h.assertTrue(energy - d.getResources().getCurrentReiatsu() == 30 && d.getStatus().getTechniqueSlot4CooldownTicks() == 280, "Senju changed its cost or cooldown");
        h.runAfterDelay(23, () -> h.assertTrue(t.getHealth() == 1000, "Blast before its tick"));
        h.runAfterDelay(40, () -> {
            h.assertTrue(told.get(0).message().task() == BenihimeArtS2C.SENJU && ages(told, BenihimeArtS2C.BLAST).equals(List.of(24)) && told.get(told.size() - 1).message().task() == BenihimeArtS2C.BLAST
                    && of(told, BenihimeArtS2C.END).isEmpty() && BenihimeArtService.running(p) == 0, "Told: " + ages(told, BenihimeArtS2C.BLAST));
            h.assertTrue(1000 - t.getHealth() == BenihimePolicy.HADO91_DAMAGE, "Damage: " + (1000 - t.getHealth())); done(h, p, told, t);
        });
    }

    @GameTest(template = "empty", batch = "sealed_interrupt", timeoutTicks = 120)
    public static void anotherFormOrAnEmptyHandEndsThePictureAndThePrison(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 9);
        h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Six rods refused");
        h.runAfterDelay(20, () -> { h.assertTrue(slowed(t) && BenihimeArtService.running(p) == 1, "Not held"); d.getCharacter().setActiveForm("zanpakuto", "shikai"); });
        h.runAfterDelay(32, () -> {
            h.assertTrue(BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 1 && !slowed(t), "Another form kept the prison");
            d.getCharacter().setActiveForm("zanpakuto", "sealed"); d.getResources().setCurrentReiatsu(100);
        });
        h.runAfterDelay(34, () -> h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 4), "Senju refused"));
        h.runAfterDelay(44, () -> p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
        h.runAfterDelay(68, () -> {
            h.assertTrue(BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 2 && of(told, BenihimeArtS2C.BLAST).isEmpty() && AreaWarnings.of(p) == null && t.getHealth() == 1000, "Putting the sword away kept the Senju");
            done(h, p, told, t);
        });
    }
}
