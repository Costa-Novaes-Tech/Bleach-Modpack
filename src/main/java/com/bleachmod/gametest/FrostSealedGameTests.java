package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The sealed Hyorinmaru: from where its cuts leave, what each art tells and when, what interrupts them and what is heard. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class FrostSealedGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<BladeArtS2C> told, String identity) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Frost" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 50, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto(identity); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); d.getCharacter().setMastery("zanpakuto", "shikai", 100); d.getCharacter().setActiveForm("zanpakuto", "sealed");
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(identity.equals("hyorinmaru") ? ModItems.HYORINMARU.get() : ModItems.RYUJIN_JAKKA.get()));
        BladeArtService.watch(p, told::add);
        h.onEachTick(() -> HyorinmaruTechniqueService.tick(p, data(p))); return p;
    }
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z) { return target(h, p, x, z, 80); }
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z, int health) {
        var t = EntityType.HUSK.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setNoAi(true); t.setNoGravity(true); t.setSilent(true);
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health); t.setHealth(health); h.getLevel().addFreshEntity(t); return t;
    }
    private static void cast(FakePlayer p, int slot) { TechniqueService.executeSlot(p, data(p), slot); }
    private static void done(GameTestHelper h, FakePlayer p, List<BladeArtS2C> told, Entity... targets) {
        for (var m : told) h.assertTrue(m.valid(), "The client would drop " + m);
        RyujinTechniqueService.cancel(p); BladeArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed();
    }
    private static List<BladeArtS2C> of(List<BladeArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).toList(); }
    private static List<Integer> ages(List<BladeArtS2C> told, int task) { return of(told, task).stream().map(BladeArtS2C::age).toList(); }
    private static boolean hurt(LivingEntity t) { return t.getHealth() < t.getMaxHealth(); }

    /** Who walks and turns during the wind up cuts where he is and looks on the tick of the damage. */
    private static void moved(GameTestHelper h, int slot, int state) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var start = p.position(); var before = target(h, p, 0, 3); var after = target(h, p, -3, 10); cast(p, slot);
        h.runAfterDelay(3, () -> { p.setPos(start.add(0, 0, 10)); p.setYRot(90); });
        h.runAfterDelay(12, () -> {
            var states = of(told, state);
            h.assertTrue(states.stream().anyMatch(m -> m.age() == 0 && m.yaw() == 0 && m.from().equals(start)) && states.stream().anyMatch(m -> m.age() == 6 && m.yaw() == 90 && m.from().equals(start.add(0, 0, 10))), "Not counted again: " + states);
            h.assertTrue(hurt(after) && !hurt(before), "The cut did not follow its owner: " + after.getHealth() + " " + before.getHealth());
            h.assertTrue(of(told, BladeArtS2C.HIT).size() == 1 && of(told, BladeArtS2C.HIT).get(0).targets().equals(List.of(after.getId())), "HIT: " + of(told, BladeArtS2C.HIT)); done(h, p, told, before, after);
        });
    }
    @GameTest(template = "empty", batch = "frost_move_front", timeoutTicks = 40)
    public static void forwardCutLeavesFromWhereTheOwnerIs(GameTestHelper h) { moved(h, 1, BladeArtS2C.DRAW); }
    @GameTest(template = "empty", batch = "frost_move_wide", timeoutTicks = 40)
    public static void wideCutLeavesFromWhereTheOwnerIs(GameTestHelper h) { moved(h, 2, BladeArtS2C.SWEEP); }

    @GameTest(template = "empty", batch = "frost_move_fire", timeoutTicks = 40)
    public static void sealedFireStillCutsFromWhereItWasCast(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "ryujin_jakka"); var start = p.position(); var before = target(h, p, 0, 3); var after = target(h, p, -3, 10); cast(p, 1);
        h.assertTrue(ElementalTechniqueService.busy(p), "Sealed fire did not cast");
        h.runAfterDelay(3, () -> { p.setPos(start.add(0, 0, 10)); p.setYRot(90); });
        h.runAfterDelay(12, () -> { h.assertTrue(hurt(before) && !hurt(after) && told.isEmpty(), "Sealed fire changed: " + before.getHealth() + " " + after.getHealth() + " " + told); done(h, p, told, before, after); });
    }

    /** One blow tells all it reached, and an art that runs to its end says nothing. */
    private static void whole(GameTestHelper h, int slot, int state, int life) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var a = target(h, p, 0, 3); var b = target(h, p, .6, 4); cast(p, slot);
        h.runAfterDelay(life - 2, () -> h.assertTrue(BladeArtService.running(p) == 1, "Over too soon"));
        h.runAfterDelay(life + 2, () -> {
            var hits = of(told, BladeArtS2C.HIT);
            h.assertTrue(told.get(0).task() == state && told.get(0).age() == 0, "Began with: " + told.get(0));
            h.assertTrue(hits.size() == 1 && hits.get(0).age() == 6 && hits.get(0).size() == 0 && new HashSet<>(hits.get(0).targets()).equals(Set.of(a.getId(), b.getId())), "HIT: " + hits);
            h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 0, "END: " + ages(told, BladeArtS2C.END)); done(h, p, told, a, b);
        });
    }
    @GameTest(template = "empty", batch = "frost_whole_front", timeoutTicks = 70)
    public static void forwardCutTellsItsBlowOnce(GameTestHelper h) { whole(h, 1, BladeArtS2C.DRAW, 46); }
    @GameTest(template = "empty", batch = "frost_whole_wide", timeoutTicks = 70)
    public static void wideCutTellsItsBlowOnce(GameTestHelper h) { whole(h, 2, BladeArtS2C.SWEEP, 43); }

    @GameTest(template = "empty", batch = "frost_coat", timeoutTicks = 150)
    public static void coatTellsTheBlowItHeldAndEndsByItself(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var foe = target(h, p, 0, 2); cast(p, 3);
        h.runAfterDelay(10, () -> {
            for (int i = 0; i < 2; i++) { float left = ForgeHooks.onLivingHurt(p, p.damageSources().mobAttack(foe), 10); h.assertTrue(left > 0 && left <= 7.5F, "Not reduced: " + left); }
        });
        h.runAfterDelay(14, () -> {
            var touches = of(told, BladeArtS2C.TOUCH);
            h.assertTrue(touches.size() == 1 && touches.get(0).to().equals(foe.position()), "TOUCH: " + touches);
        });
        h.runAfterDelay(117, () -> h.assertTrue(BladeArtService.running(p) == 1 && IceArmorService.active(p), "Over too soon"));
        h.runAfterDelay(124, () -> {
            h.assertTrue(told.get(0).task() == BladeArtS2C.COAT && told.get(0).size() == 120 && told.get(0).age() == 0, "Began with: " + told.get(0));
            h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 0 && !IceArmorService.active(p), "END: " + ages(told, BladeArtS2C.END)); done(h, p, told, foe);
        });
    }
    @GameTest(template = "empty", batch = "frost_coat_away", timeoutTicks = 60)
    public static void puttingTheSwordAwayEndsTheCoat(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); cast(p, 3);
        h.runAfterDelay(20, () -> p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
        h.runAfterDelay(24, () -> {
            var ends = ages(told, BladeArtS2C.END);
            h.assertTrue(ends.size() == 1 && ends.get(0) >= 20 && ends.get(0) <= 22 && BladeArtService.running(p) == 0, "END: " + ends); done(h, p, told);
        });
    }

    private static void shoveSize(GameTestHelper h, int health, int size) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var near = target(h, p, 0, 3, health); var far = target(h, p, 0, 4, health); cast(p, 4);
        h.runAfterDelay(10, () -> {
            var hits = of(told, BladeArtS2C.HIT);
            h.assertTrue(hits.size() == 1 && hits.get(0).age() == 6 && hits.get(0).size() == size && hits.get(0).targets().equals(List.of(near.getId())), "HIT: " + hits);
            h.assertTrue(told.stream().anyMatch(m -> m.task() == BladeArtS2C.SHOVE && m.size() == size && m.targets().equals(List.of(near.getId()))), "The state does not hold the body: " + told);
        });
        h.runAfterDelay(size - 3, () -> h.assertTrue(BladeArtService.running(p) == 1, "Over too soon"));
        h.runAfterDelay(size + 3, () -> { h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 0, "END: " + ages(told, BladeArtS2C.END)); done(h, p, told, near, far); });
    }
    @GameTest(template = "empty", batch = "frost_shove", timeoutTicks = 90)
    public static void shoveKeepsOneBodyColdWhileItIsSlow(GameTestHelper h) { shoveSize(h, 80, 66); }
    @GameTest(template = "empty", batch = "frost_shove_strong", timeoutTicks = 60)
    public static void shoveHoldsAResistantBodyForLess(GameTestHelper h) { shoveSize(h, 100, 26); }

    @GameTest(template = "empty", batch = "frost_shove_again", timeoutTicks = 60)
    public static void shoveTellsNoFrostOnWhoStillRecovers(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var t = target(h, p, 0, 2); cast(p, 4);
        h.runAfterDelay(20, () -> { t.setPos(p.position().add(0, 0, 2)); data(p).getStatus().clearCooldowns(); told.clear(); cast(p, 4); });
        h.runAfterDelay(30, () -> {
            var hits = of(told, BladeArtS2C.HIT);
            h.assertTrue(hits.size() == 1 && hits.get(0).size() == 0 && hits.get(0).targets().equals(List.of(t.getId())), "HIT: " + hits); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "frost_shove_thaw", timeoutTicks = 40)
    public static void shoveEndsWhenTheSlownessIsTakenAway(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var t = target(h, p, 0, 3); cast(p, 4);
        h.runAfterDelay(15, () -> t.removeEffect(MobEffects.MOVEMENT_SLOWDOWN));
        h.runAfterDelay(19, () -> {
            var ends = ages(told, BladeArtS2C.END);
            h.assertTrue(ends.size() == 1 && ends.get(0) >= 15 && ends.get(0) <= 17 && BladeArtService.running(p) == 0, "END: " + ends); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "frost_shove_form", timeoutTicks = 90)
    public static void shoveOutlivesTheFormOfItsOwner(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var t = target(h, p, 0, 3); cast(p, 4);
        h.runAfterDelay(10, () -> { data(p).getCharacter().setActiveForm("zanpakuto", "shikai"); HyorinmaruTechniqueService.cancel(p); });
        h.runAfterDelay(40, () -> h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 1, "The body lost its frost: " + ages(told, BladeArtS2C.END)));
        h.runAfterDelay(70, () -> { h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 0, "END: " + ages(told, BladeArtS2C.END)); done(h, p, told, t); });
    }

    @GameTest(template = "empty", batch = "frost_form", timeoutTicks = 40)
    public static void changingFormDuringTheDrawEndsIt(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var t = target(h, p, 0, 3); cast(p, 1);
        h.runAfterDelay(3, () -> data(p).getCharacter().setActiveForm("zanpakuto", "shikai"));
        h.runAfterDelay(12, () -> {
            var ends = ages(told, BladeArtS2C.END);
            h.assertTrue(ends.size() == 1 && ends.get(0) >= 3 && ends.get(0) <= 4 && BladeArtService.running(p) == 0, "END: " + ends);
            h.assertTrue(!hurt(t) && of(told, BladeArtS2C.HIT).isEmpty(), "It struck anyway"); done(h, p, told, t);
        });
    }

    /** One sound per strike, never one per body, and no breaking glass on the sealed sword. */
    private static void sounds(GameTestHelper h, int slot, int wait, String... expected) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told, "hyorinmaru"); var a = target(h, p, 0, 3); var b = target(h, p, .6, 4);
        var heard = GameTestStage.hear(h, p.position(), 1); cast(p, slot);
        h.runAfterDelay(wait, () -> { h.assertTrue(heard.equals(List.of(expected)), "Heard: " + heard); done(h, p, told, a, b); });
    }
    @GameTest(template = "empty", batch = "frost_sound_front", timeoutTicks = 40)
    public static void forwardCutSoundsTwice(GameTestHelper h) { sounds(h, 1, 20, "4:block.bamboo_wood.break", "5:entity.player.attack.sweep"); }
    @GameTest(template = "empty", batch = "frost_sound_wide", timeoutTicks = 40)
    public static void wideCutSoundsOnce(GameTestHelper h) { sounds(h, 2, 20, "4:entity.ender_dragon.flap"); }
    @GameTest(template = "empty", batch = "frost_sound_coat", timeoutTicks = 150)
    public static void coatSoundsThroughItsWholeTime(GameTestHelper h) {
        sounds(h, 3, 126, "0:block.powder_snow.place", "4:block.powder_snow.place", "8:block.powder_snow.place", "26:entity.player.breath", "52:entity.player.breath", "78:entity.player.breath", "104:entity.player.breath", "120:block.pointed_dripstone.break");
    }
    @GameTest(template = "empty", batch = "frost_sound_shove", timeoutTicks = 40)
    public static void shoveSoundsTwice(GameTestHelper h) { sounds(h, 4, 20, "4:item.armor.equip_iron", "6:entity.snowball.throw"); }
}
