package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.DaigurenTail;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.bettercombat.logic.PlayerAttackProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The tail of the Bankai of Hyorinmaru: who calls it, whom it reaches and when, and what it leaves alone. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class DaigurenTailGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Capability missing")); }
    private static FakePlayer player(GameTestHelper h, String form) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "TailTest")); var d = data(p); d.initializeShinigami(); d.getStatus().setHasCreatedCharacter(true); d.getCharacter().bindZanpakuto("hyorinmaru"); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit(); d.getCharacter().unlockForm("shikai"); d.getCharacter().unlockForm("bankai"); d.getCharacter().setActiveForm("zanpakuto", form);
        BlockPos pos = h.absolutePos(new BlockPos(1, 3, 1)); p.setPos(pos.getX() + .5, h.getLevel().getMaxBuildHeight() - 48, pos.getZ() + .5); p.setYRot(0); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HYORINMARU.get())); GameTestStage.ahead(h, p.position(), 12); return p;
    }
    /** {@code right} and {@code ahead} of a player that looks south. */
    private static Zombie zombie(GameTestHelper h, FakePlayer p, double right, double ahead) {
        var z = EntityType.ZOMBIE.create(h.getLevel()); z.setNoAi(true); z.setNoGravity(true); z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); z.setHealth(1000); z.setPos(p.getX() - right, p.getY(), p.getZ() + ahead); GameTestStage.at(h, z.blockPosition()); h.getLevel().addFreshEntity(z); return z;
    }
    private static void blow(FakePlayer p, int combo) { ((PlayerAttackProperties) p).setComboCount(combo); ((PlayerAttackProperties) p).setComboCount(-1); }

    @GameTest(template = "empty")
    public static void onlyTheThirdBlowInOrderCallsTheTail(GameTestHelper h) {
        var p = player(h, "bankai"); var d = data(p); float reiatsu = d.getResources().getCurrentReiatsu();
        blow(p, 2); h.assertTrue(!DaigurenTailService.active(p), "A third blow without the other two called the tail"); blow(p, 0); blow(p, 2); h.assertTrue(!DaigurenTailService.active(p), "A combo with a hole called the tail"); blow(p, 0); blow(p, 1); h.assertTrue(!DaigurenTailService.active(p), "The second blow called the tail"); blow(p, 2); h.assertTrue(DaigurenTailService.active(p), "The third blow did not call the tail");
        h.assertTrue(!DaigurenTailService.begin(p), "Two tails at once"); h.assertTrue(d.getResources().getCurrentReiatsu() == reiatsu, "The tail cost reiatsu"); h.assertTrue(d.getStatus().getTechniqueSlot1CooldownTicks() == 0 && d.getStatus().getTechniqueSlot2CooldownTicks() == 0 && d.getStatus().getTechniqueSlot3CooldownTicks() == 0 && d.getStatus().getTechniqueSlot4CooldownTicks() == 0, "The tail used a slot of the bar");
        DaigurenTailService.cancel(p); blow(p, 3); blow(p, 4); blow(p, 5); h.assertTrue(DaigurenTailService.active(p), "The sixth blow is the third of the next combo"); DaigurenTailService.cancel(p); h.succeed();
    }
    @GameTest(template = "empty")
    public static void theTailBelongsToTheBankaiWithItsSwordInHand(GameTestHelper h) {
        for (String form : List.of("sealed", "shikai")) { var p = player(h, form); for (int i = 0; i < 3; i++) blow(p, i); h.assertTrue(!DaigurenTailService.active(p), "Tail in " + form); }
        var bare = player(h, "bankai"); bare.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RYUJIN_JAKKA.get())); for (int i = 0; i < 3; i++) blow(bare, i); h.assertTrue(!DaigurenTailService.active(bare), "Tail with another sword"); var broken = player(h, "bankai"); blow(broken, 0); blow(broken, 1); var g = data(broken).getGuard(); g.reset(); g.request(h.getLevel().getGameTime()); g.absorb(1e6F); blow(broken, 2); h.assertTrue(!DaigurenTailService.active(broken), "Tail of who is stunned"); h.succeed();
    }
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void theTailWoundsOnceEachBodyAsItPassesAndNobodyBehind(GameTestHelper h) {
        var p = player(h, "bankai"); var left = zombie(h, p, -2.6, .6); var front = zombie(h, p, 0, 2.4); var right = zombie(h, p, 2.4, .9); var far = zombie(h, p, 0, DaigurenTail.REACH + 1.2); var back = zombie(h, p, 0, -2.4); var high = zombie(h, p, 1.2, 3.2); high.setPos(high.getX(), p.getY() + DaigurenTail.HIGH + .6, high.getZ());
        var when = new HashMap<Zombie, Long>(); var wounds = new HashMap<Zombie, Integer>(); var last = new HashMap<Zombie, Float>(); var all = List.of(left, front, right, far, back, high); all.forEach(z -> last.put(z, z.getHealth())); long start = h.getLevel().getGameTime(); for (int i = 0; i < 3; i++) blow(p, i);
        h.onEachTick(() -> { DaigurenTailService.tick(p); for (var z : all) if (z.getHealth() < last.get(z)) { last.put(z, z.getHealth()); wounds.merge(z, 1, Integer::sum); when.putIfAbsent(z, h.getLevel().getGameTime() - start); } });
        h.runAfterDelay(30, () -> {
            for (var z : List.of(left, front, right)) h.assertTrue(wounds.getOrDefault(z, 0) == 1, "Wounds of one it passed by: " + wounds.getOrDefault(z, 0)); h.assertTrue(far.getHealth() == 1000, "It reached too far"); h.assertTrue(back.getHealth() == 1000, "It wounded behind him"); h.assertTrue(high.getHealth() == 1000, "It wounded over its height");
            h.assertTrue(when.get(left) < when.get(front) && when.get(front) < when.get(right), "It runs from his left to his right: " + when.get(left) + " " + when.get(front) + " " + when.get(right)); double due = DaigurenTail.passes(0, 2.4); h.assertTrue(Math.abs(when.get(front) - due) < 2, "The one ahead is touched when it passes: " + when.get(front) + " for " + due); h.assertTrue(when.get(left) > 10, "The blade comes first: " + when.get(left));
            h.assertTrue(front.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "It leaves cold"); h.assertTrue(!DaigurenTailService.active(p), "It never ended"); all.forEach(Entity::discard); h.succeed(); });
    }
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void theTailIsMirroredForTheLeftHand(GameTestHelper h) {
        var p = player(h, "bankai"); p.setMainArm(HumanoidArm.LEFT); var left = zombie(h, p, -2.4, .9); var right = zombie(h, p, 2.4, .9); long[] when = new long[2]; DaigurenTailService.begin(p);
        h.onEachTick(() -> { DaigurenTailService.tick(p); if (when[0] == 0 && left.getHealth() < 1000) when[0] = h.getTick(); if (when[1] == 0 && right.getHealth() < 1000) when[1] = h.getTick(); });
        h.runAfterDelay(30, () -> { h.assertTrue(when[0] > 0 && when[1] > 0 && when[1] < when[0], "For the left hand it runs from his right: " + when[1] + " then " + when[0]); left.discard(); right.discard(); h.succeed(); });
    }
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void theTailStopsWithTheFormAndSparesAllies(GameTestHelper h) {
        var p = player(h, "bankai"); var front = zombie(h, p, 0, 2.4); DaigurenTailService.begin(p); h.onEachTick(() -> DaigurenTailService.tick(p)); h.runAfterDelay(6, () -> data(p).getCharacter().setActiveForm("zanpakuto", "sealed"));
        var q = player(h, "bankai"); q.setPos(q.getX() + 24, q.getY(), q.getZ()); GameTestStage.ahead(h, q.position(), 12); var friend = zombie(h, q, 0, 2.4); var board = h.getLevel().getScoreboard(); String name = "tail" + q.getId(); var team = board.addPlayerTeam(name); board.addPlayerToTeam(q.getScoreboardName(), team); board.addPlayerToTeam(friend.getScoreboardName(), team); DaigurenTailService.begin(q); h.onEachTick(() -> DaigurenTailService.tick(q));
        h.runAfterDelay(30, () -> { h.assertTrue(front.getHealth() == 1000, "It went on without the form"); h.assertTrue(friend.getHealth() == 1000, "It wounded an ally"); board.removePlayerTeam(team); front.discard(); friend.discard(); h.succeed(); });
    }
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void theTailDoesNotShieldFromTheNextBlow(GameTestHelper h) {
        var p = player(h, "bankai"); var front = zombie(h, p, 0, 2.4); DaigurenTailService.begin(p); boolean[] seen = {false}; h.onEachTick(() -> { float before = front.getHealth(); DaigurenTailService.tick(p); if (front.getHealth() < before) { seen[0] = true; h.assertTrue(front.invulnerableTime <= 10, "The next blow would be lost"); } });
        h.runAfterDelay(30, () -> { h.assertTrue(seen[0], "It never touched him"); front.discard(); h.succeed(); });
    }
    /** Two at the same place on its way: one that another blow has just wounded harder, and is still protected by it, and one that is free. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void whoTheTailDoesNotWoundKeepsHisProtection(GameTestHelper h) {
        var p = player(h, "bankai"); var shielded = zombie(h, p, -.5, 2.4); var free = zombie(h, p, .5, 2.4); DaigurenTailService.begin(p); int[] protectedTicks = {0}; boolean[] passed = {false};
        h.onEachTick(() -> {
            if (!DaigurenTailService.active(p)) return; shielded.invulnerableTime = 0; shielded.hurt(h.getLevel().damageSources().generic(), 400); shielded.setHealth(1000); shielded.removeAllEffects(); int given = 17; shielded.invulnerableTime = given; free.invulnerableTime = 4; float whole = free.getHealth(); DaigurenTailService.tick(p);
            h.assertTrue(shielded.getHealth() == 1000, "The blow before was stronger: this one should not wound"); h.assertTrue(shielded.invulnerableTime == given, "Not wounded, and his protection went from " + given + " to " + shielded.invulnerableTime); h.assertTrue(!shielded.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Cold on who was not wounded"); protectedTicks[0]++;
            if (free.getHealth() < whole) { passed[0] = true; h.assertTrue(free.invulnerableTime == 4, "Wounded, and left with the protection of a whole blow: " + free.invulnerableTime); } });
        h.runAfterDelay(30, () -> { h.assertTrue(passed[0] && protectedTicks[0] > DaigurenTail.ROUND, "It never passed by them"); shielded.discard(); free.discard(); h.succeed(); });
    }
    @GameTest(template = "empty")
    public static void thePetalsCountWhatTheFormHasLeft(GameTestHelper h) {
        var d = data(player(h, "bankai")); var r = d.getResources(); float most = r.getMaxReiatsu(); int before = 12; r.setCurrentReiatsu(most); h.assertTrue(DaigurenTailService.left(d) == 12, "Whole flowers");
        for (int i = 100; i >= 0; i--) { r.setCurrentReiatsu(most * i / 100F); int left = DaigurenTailService.left(d); h.assertTrue(left <= before && before - left <= 1, "They fall one by one: " + before + " to " + left); before = left; } r.setCurrentReiatsu(most * com.bleachmod.Reference.REVERT_REIATSU_RATIO); h.assertTrue(DaigurenTailService.left(d) == 0, "None is left when the form falls"); h.succeed();
    }
}
