package com.bleachmod.gametest;

import com.bleachmod.common.AreaWarnings;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.CrimsonNet;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** What the clients are told about the crimson arts: the same moments as the rules, and always an end. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class BenihimeArtGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<BenihimeArtS2C> told) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Art" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2)); p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 60, at.getZ() + .5); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("benihime"); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit(); for (String f : List.of("sealed", "shikai", "bankai")) { d.getCharacter().unlockForm(f); d.getCharacter().setMastery("zanpakuto", f, 100); } d.getCharacter().setActiveForm("zanpakuto", "shikai");
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.BENIHIME.get())); BenihimeArtService.watch(p, told::add); h.onEachTick(() -> { p.tickCount++; data(p).getStatus().tickTransientState(); BenihimeTechniqueService.tick(p, data(p)); }); return p;
    }
    private static Zombie target(GameTestHelper h, FakePlayer p, double x, double z) { var t = EntityType.ZOMBIE.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setNoAi(true); t.setNoGravity(true); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); t.setHealth(1000); t.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); h.getLevel().addFreshEntity(t); return t; }
    private static void done(GameTestHelper h, FakePlayer p, LivingEntity... targets) { BenihimeTechniqueService.cancel(p); BenihimeArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed(); }
    private static List<BenihimeArtS2C> of(List<BenihimeArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).toList(); }

    @GameTest(template = "empty", batch = "art_nake", timeoutTicks = 40)
    public static void crescentIsOnEachBodyWhenItHurts(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var near = target(h, p, 0, 3); var far = target(h, p, 0, 10); var beside = target(h, p, 3, 6); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 1), "Nake refused");
        h.runAfterDelay(20, () -> {
            var flight = of(told, BenihimeArtS2C.NAKE); var hits = of(told, BenihimeArtS2C.HIT); h.assertTrue(!flight.isEmpty() && Math.abs(flight.get(0).to().distanceTo(flight.get(0).from()) - 14) < .01, "The crescent was not told with its whole way");
            h.assertTrue(hits.size() == 2 && hits.get(0).targets().equals(List.of(near.getId())) && hits.get(1).targets().equals(List.of(far.getId())), "Hits told: " + hits); h.assertTrue(near.getHealth() < 1000 && far.getHealth() < 1000 && beside.getHealth() == 1000, "Damage changed");
            h.assertTrue(hits.get(0).age() <= 2 && hits.get(1).age() == 7, "Damage on other ticks: " + hits.get(0).age() + " and " + hits.get(1).age()); double off = CrimsonNet.flown(7, 14) - 10; h.assertTrue(Math.abs(off) <= 1.2, "The crescent is " + off + " blocks from the body");
            h.assertTrue(of(told, BenihimeArtS2C.END).size() == 1 && told.get(told.size() - 1).task() == BenihimeArtS2C.END && BenihimeArtService.running(p) == 0, "The crescent never ended"); done(h, p, near, far, beside);
        });
    }
    @GameTest(template = "empty", batch = "art_nake_wall", timeoutTicks = 40)
    public static void crescentStopsWhereAWallStopsIt(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var wall = p.blockPosition().offset(0, 1, 5); h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState()); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 1), "Nake refused");
        h.runAfterDelay(12, () -> { try { var end = of(told, BenihimeArtS2C.END); h.assertTrue(end.size() == 1 && Math.abs(end.get(0).to().z - wall.getZ()) < .01 && Math.abs(of(told, BenihimeArtS2C.NAKE).get(0).to().z - wall.getZ()) < .01, "The crescent and the wall disagree"); } finally { h.getLevel().removeBlock(wall, false); } done(h, p); });
    }
    @GameTest(template = "empty", batch = "art_net", timeoutTicks = 80)
    public static void netFireAndBlastAreToldOnTheTicksOfTheRules(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var held = target(h, p, 0, 12); var outside = target(h, p, 11, 12); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Shibari refused");
        h.runAfterDelay(30, () -> {
            h.assertTrue(of(told, BenihimeArtS2C.NET).stream().mapToInt(BenihimeArtS2C::age).max().orElse(0) == CrimsonNet.FALL - 1, "The net did not bind on tick twenty"); var on = of(told, BenihimeArtS2C.HELD); h.assertTrue(on.get(0).age() == 0 && on.get(0).targets().equals(List.of(held.getId())), "Held: " + on.get(0));
            h.assertTrue(on.get(on.size() - 1).age() == on.size() - 1 && on.stream().map(BenihimeArtS2C::id).distinct().count() == 1, "Who arrives late is not told how old it is"); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 4), "Hiasobi refused");
        });
        h.runAfterDelay(55, () -> {
            var fire = of(told, BenihimeArtS2C.FIRE); var blast = of(told, BenihimeArtS2C.BLAST); h.assertTrue(!fire.isEmpty() && fire.get(0).size() > 8 && fire.get(0).size() < 10 && fire.get(0).id() == of(told, BenihimeArtS2C.HELD).get(0).id(), "The fire is not on that net"); h.assertTrue(blast.size() == 1 && blast.get(0).age() == CrimsonNet.FIRE_TICKS && blast.get(0).targets().equals(List.of(held.getId())), "Blast: " + blast);
            h.assertTrue(held.getHealth() < 1000 && outside.getHealth() == 1000 && BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).isEmpty(), "Wrong damage, or the net stayed"); done(h, p, held, outside);
        });
    }
    @GameTest(template = "empty", batch = "art_net_expires", timeoutTicks = 150)
    public static void netThatRunsOutIsToldToEnd(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 3), "Shibari refused");
        h.runAfterDelay(130, () -> { h.assertTrue(of(told, BenihimeArtS2C.HELD).stream().mapToInt(BenihimeArtS2C::age).max().orElse(0) == BenihimePolicy.NET_TICKS && of(told, BenihimeArtS2C.END).size() == 1 && BenihimeArtService.running(p) == 0, "The net was not taken away"); done(h, p); });
    }
    @GameTest(template = "empty", batch = "art_interrupted", timeoutTicks = 90)
    public static void whateverInterruptsAnArtEndsItsPicture(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 12); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Shibari refused"); h.assertTrue(AreaWarnings.of(p) != null, "No warning on the ground");
        h.runAfterDelay(8, () -> { var g = d.getGuard(); g.reset(); g.request(p.level().getGameTime()); g.absorb(1e6F); }); // stunned in the middle of the throw
        h.runAfterDelay(12, () -> { h.assertTrue(BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 1 && AreaWarnings.of(p) == null, "A stun left the net or its warning behind"); d.getGuard().reset(); d.getStatus().clearCooldowns(); d.getResources().setCurrentReiatsu(100); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Second Shibari refused"); });
        h.runAfterDelay(40, () -> { h.assertTrue(BenihimeArtService.running(p) == 1, "The net is not there"); d.getCharacter().setActiveForm("zanpakuto", "sealed"); });
        h.runAfterDelay(44, () -> { h.assertTrue(BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 2, "Another form kept the net"); d.getCharacter().setActiveForm("zanpakuto", "shikai"); d.getStatus().clearCooldowns(); d.getResources().setCurrentReiatsu(100); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Third Shibari refused"); });
        h.runAfterDelay(70, () -> h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 4), "Hiasobi refused"));
        h.runAfterDelay(76, () -> p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
        h.runAfterDelay(80, () -> { h.assertTrue(BenihimeArtService.running(p) == 0 && of(told, BenihimeArtS2C.END).size() == 3 && of(told, BenihimeArtS2C.BLAST).isEmpty() && t.getHealth() == 1000, "Putting the sword away kept the fire"); done(h, p, t); });
    }
    private static float hit(FakePlayer p, LivingEntity by, float amount) { var e = new net.minecraftforge.event.entity.living.LivingHurtEvent(p, p.damageSources().mobAttack(by), amount); net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e); return e.getAmount(); }
    @GameTest(template = "empty", batch = "art_shield", timeoutTicks = 120)
    public static void shieldTellsEveryBlowWhatIsLeftAndHowItEnded(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var d = data(p); var t = target(h, p, 0, 3); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 2), "Shield refused");
        h.runAfterDelay(6, () -> { h.assertTrue(Math.abs(hit(p, t, 10) - 1.5) < .001, "The rule of the shield changed"); t.setPos(p.position().add(0, 0, -3)); h.assertTrue(hit(p, t, 10) == 10, "It stopped a blow from behind"); });
        h.runAfterDelay(10, () -> {
            var touch = of(told, BenihimeArtS2C.TOUCH); h.assertTrue(touch.size() == 1 && Math.abs(touch.get(0).size() - 15.5) < .001 && touch.get(0).to().z > p.getZ() + 2, "Touches told: " + touch); var state = of(told, BenihimeArtS2C.SHIELD); h.assertTrue(state.get(0).size() == 24 && Math.abs(state.get(state.size() - 1).size() - 15.5) < .001, "Who arrives late is not told how worn it is");
            t.setPos(p.position().add(0, 0, 3)); hit(p, t, 10); hit(p, t, 10); h.assertTrue(!BenihimeTechniqueService.ward(p), "It should have broken");
        });
        h.runAfterDelay(14, () -> { var gone = of(told, BenihimeArtS2C.BREAK); h.assertTrue(gone.size() == 1 && gone.get(0).size() == 0 && of(told, BenihimeArtS2C.END).isEmpty() && BenihimeArtService.running(p) == 0, "It broke, but was told otherwise"); d.getStatus().clearCooldowns(); d.getResources().setCurrentReiatsu(100); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 2), "Second shield refused"); });
        h.runAfterDelay(100, () -> { h.assertTrue(of(told, BenihimeArtS2C.BREAK).size() == 1 && of(told, BenihimeArtS2C.END).size() == 1 && of(told, BenihimeArtS2C.END).get(0).age() == BenihimePolicy.SHIELD_TICKS && BenihimeArtService.running(p) == 0, "Its time was over, but was told otherwise"); done(h, p, t); });
    }
    @GameTest(template = "empty", batch = "art_shield_together", timeoutTicks = 80)
    public static void shieldStaysWhileOtherArtsRunAndGoesWithTheForm(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var other = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var q = player(h, other); q.setPos(p.position().add(3, 0, 0)); var d = data(p); var t = target(h, p, 0, 9); h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 2) && BenihimeTechniqueService.executeSlot(q, data(q), 2) && BenihimeTechniqueService.executeSlot(p, d, 1), "Arts refused");
        h.runAfterDelay(16, () -> { h.assertTrue(BenihimeTechniqueService.executeSlot(p, d, 3), "Shibari refused behind the shield"); hit(p, t, 4); });
        h.runAfterDelay(40, () -> { h.assertTrue(BenihimeTechniqueService.ward(p) && BenihimeArtService.running(p) == 2 && BenihimeArtService.running(q) == 1 && of(told, BenihimeArtS2C.TOUCH).size() == 1 && of(other, BenihimeArtS2C.TOUCH).isEmpty() && !of(told, BenihimeArtS2C.HELD).isEmpty(), "Shield and net, or both players, got mixed"); d.getCharacter().setActiveForm("zanpakuto", "sealed"); });
        h.runAfterDelay(44, () -> { h.assertTrue(BenihimeArtService.running(p) == 0 && BenihimeArtService.running(q) == 1 && of(told, BenihimeArtS2C.BREAK).isEmpty(), "Another form kept its arts, or took those of someone else"); BenihimeTechniqueService.cancel(q); BenihimeArtService.watch(q, null); done(h, p, t); });
    }
    @GameTest(template = "empty", batch = "art_lash", timeoutTicks = 60)
    public static void eachBeadOfTheThreadIsToldWithItsBlow(GameTestHelper h) {
        var told = new ArrayList<BenihimeArtS2C>(); var p = player(h, told); var near = target(h, p, 0, 3); var far = target(h, p, 1, 12); var back = target(h, p, 0, -3); h.assertTrue(BenihimeTechniqueService.executeSlot(p, data(p), 4), "Hiasobi refused");
        h.runAfterDelay(35, () -> { var hits = of(told, BenihimeArtS2C.HIT); h.assertTrue(hits.stream().map(BenihimeArtS2C::age).toList().equals(List.of(8, 18, 28)), "Blows on other ticks: " + hits); for (var hit : hits) h.assertTrue(new HashSet<>(hit.targets()).equals(Set.of(near.getId(), far.getId())), "Wrong bodies: " + hit); h.assertTrue(of(told, BenihimeArtS2C.END).size() == 1 && BenihimeArtService.running(p) == 0 && back.getHealth() == 1000, "The thread stayed"); done(h, p, near, far, back); });
    }
}
