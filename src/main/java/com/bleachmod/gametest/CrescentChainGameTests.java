package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.CrescentPath;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The crescent chain of the Shikai: what the clients are told about it is what the rule does, and nothing of the rule comes from it. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class CrescentChainGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<BladeArtS2C> told) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Chain" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 50, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("hyorinmaru"); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); d.getCharacter().setMastery("zanpakuto", "shikai", 100); d.getCharacter().setActiveForm("zanpakuto", "shikai"); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HYORINMARU.get()));
        BladeArtService.watch(p, told::add); return p;
    }
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z) {
        var t = EntityType.HUSK.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setNoAi(true); t.setNoGravity(true); t.setSilent(true); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80); t.setHealth(80); h.getLevel().addFreshEntity(t); return t;
    }
    private static List<BladeArtS2C> of(List<BladeArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).toList(); }
    private static void done(GameTestHelper h, FakePlayer p, List<BladeArtS2C> told, Entity... targets) { for (var m : told) h.assertTrue(m.valid(), "The client would drop " + m); ElementalTechniqueService.cancel(p); BladeArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed(); }

    @GameTest(template = "empty", batch = "crescent_chain_told", timeoutTicks = 80)
    public static void chainTellsWhomItTookAndEachPull(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var near = target(h, p, 0, 7); var side = target(h, p, 5, 7); TechniqueService.executeSlot(p, data(p), 2);
        h.runAfterDelay(66, () -> {
            var first = told.isEmpty() ? null : told.get(0); h.assertTrue(first != null && first.task() == BladeArtS2C.CHAIN && first.age() == 0 && first.targets().isEmpty(), "Began with: " + first);
            var hits = of(told, BladeArtS2C.HIT); h.assertTrue(hits.size() == 1 && hits.get(0).age() == CrescentPath.CATCH && hits.get(0).targets().equals(List.of(near.getId())), "HIT: " + hits); h.assertTrue(near.getHealth() < 80 && side.getHealth() == 80, "It took another one");
            var held = of(told, BladeArtS2C.CHAIN).stream().filter(m -> m.age() >= CrescentPath.CATCH).toList(); h.assertTrue(!held.isEmpty() && held.stream().allMatch(m -> m.targets().equals(List.of(near.getId())) && m.size() > CrescentPath.CATCH), "Held: " + held);
            var pulls = of(told, BladeArtS2C.PULL).stream().map(BladeArtS2C::age).toList(); h.assertTrue(pulls.equals(List.of(12, 16, 20, 24, 28, 32, 36, 40)), "Pulled on " + pulls);
            h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 0, "END: " + of(told, BladeArtS2C.END)); done(h, p, told, near, side);
        });
    }
    @GameTest(template = "empty", batch = "crescent_chain_nobody", timeoutTicks = 80)
    public static void chainThatMeetsNobodyPullsNobody(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); TechniqueService.executeSlot(p, data(p), 2); h.runAfterDelay(20, () -> { h.assertTrue(of(told, BladeArtS2C.HIT).isEmpty() && of(told, BladeArtS2C.PULL).isEmpty(), "It took air"); var last = of(told, BladeArtS2C.CHAIN); h.assertTrue(last.get(last.size() - 1).to().distanceTo(p.position().add(0, 1, CrescentPath.REACH)) < .5, "It stops at " + last.get(last.size() - 1).to()); ElementalTechniqueService.cancel(p); });
        h.runAfterDelay(23, () -> { h.assertTrue(of(told, BladeArtS2C.END).size() == 1, "Nobody was told that it was cut short"); done(h, p, told); });
    }
    /** The cold of the chain is the same as ever, without the swirls of the potion. What another art had already put on the target keeps them. */
    @GameTest(template = "empty", batch = "crescent_chain_swirls", timeoutTicks = 80)
    public static void chainChillsWithoutSwirls(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var near = target(h, p, 0, 7); TechniqueService.executeSlot(p, data(p), 2);
        h.runAfterDelay(14, () -> {
            var cold = near.getEffect(MobEffects.MOVEMENT_SLOWDOWN); h.assertTrue(cold != null && cold.getAmplifier() == 3 && cold.getDuration() > 40 && cold.getDuration() <= 50 && cold.showIcon() && near.isFullyFrozen(), "The cold changed: " + cold); h.assertFalse(cold.isVisible(), "The swirls are back");
            var other = target(h, p, 3, 3); IceControlService.chill(p, other, 50, 3, 0); h.assertTrue(other.getEffect(MobEffects.MOVEMENT_SLOWDOWN).isVisible(), "Another art lost its swirls");
            IceControlService.chill(p, other, 60, 3, 0, false); h.assertTrue(other.getEffect(MobEffects.MOVEMENT_SLOWDOWN).isVisible() && other.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() == 60, "The chain took the swirls of another art"); done(h, p, told, near, other);
        });
    }
    @GameTest(template = "empty", batch = "crescent_chain_dead", timeoutTicks = 80)
    public static void chainDoesNotPullWhoDied(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var near = target(h, p, 0, 7); TechniqueService.executeSlot(p, data(p), 2); h.runAfterDelay(18, near::discard);
        h.runAfterDelay(46, () -> { var pulls = of(told, BladeArtS2C.PULL).stream().map(BladeArtS2C::age).toList(); h.assertTrue(pulls.size() == 2 && pulls.get(1) == 16, "Pulled on " + pulls); done(h, p, told); });
    }
}
