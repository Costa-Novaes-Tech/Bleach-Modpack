package com.bleachmod.gametest;

import com.bleachmod.common.AreaWarnings;
import com.bleachmod.common.data.*;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.WarningArea;
import com.bleachmod.entity.*;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The outline of a warning is where the attack hurts, and its front reaches the edge on the tick of the damage (RV-2). */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class AreaWarningGameTests {
    private static final String EMPTY = "empty";
    /** High over the test, so no wall or floor of another scene gets in the way. */
    private static <T extends StoryBossEntity> T boss(GameTestHelper h, EntityType<T> type, int phase) {
        T boss = type.create(h.getLevel()); if (phase > 1) { var tag = boss.saveWithoutId(new CompoundTag()); tag.putInt("StoryBossPhase", phase); boss.load(tag); }
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5)); boss.setPos(at.x, h.getLevel().getMaxBuildHeight() - 40, at.z); GameTestStage.around(h, boss.position(), 32);
        boss.goalSelector.removeAllGoals(g -> true); boss.targetSelector.removeAllGoals(g -> true); boss.setNoGravity(true); h.getLevel().addFreshEntity(boss); return boss;
    }
    /** As wide as a player, so what hurts it hurts a player. */
    private static Husk dummy(GameTestHelper h, Entity from, double dx, double dz) {
        Husk v = EntityType.HUSK.create(h.getLevel()); v.setNoAi(true); v.setNoGravity(true); v.setSilent(true); v.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500); v.setHealth(500);
        v.setPos(from.getX() + dx, from.getY(), from.getZ() + dz); h.getLevel().addFreshEntity(v); return v;
    }
    /**
     * Fills the place with dummies, starts the attack at one of them and compares who was hurt with the area announced. Only a hand's width around the outline is left out.
     * {@code announce}: ticks until the warning exists; {@code after}: when to look, counted from the last tick that hurts.
     */
    private static void areaIsWhereItHurts(GameTestHelper h, StoryBossEntity boss, int attack, double dx, double dz, int announce, int radius) {
        var main = dummy(h, boss, dx, dz); var all = new ArrayList<Husk>(List.of(main));
        for (int i = -radius; i <= radius; i++) for (int j = -radius; j <= radius; j++) if (Math.hypot(i * .8 - dx, j * .8 - dz) > .3) all.add(dummy(h, boss, i * .8, j * .8));
        h.assertTrue(boss.beginAttack(attack, main), "Attack " + attack + " refused"); long begun = h.getLevel().getGameTime(); var hurtAt = new long[]{-1};
        h.onEachTick(() -> { if (hurtAt[0] < 0 && all.stream().anyMatch(v -> v.getHealth() < 500)) hurtAt[0] = h.getLevel().getGameTime(); });
        h.runAfterDelay(announce, () -> {
            var w = AreaWarnings.of(boss); h.assertTrue(w != null, "Attack " + attack + " gave no warning"); int end = (int) (w.until() - h.getLevel().getGameTime());
            h.runAfterDelay(end + 2, () -> {
                int inside = 0; var wrong = new ArrayList<String>();
                for (var v : all) {
                    double x = v.getX() - w.center().x, z = v.getZ() - w.center().z; boolean in = w.area().contains(x, z); if (w.area().rim(x, 0, z, .07) == in && in || !in && (w.area().contains(x + .07, z) || w.area().contains(x - .07, z) || w.area().contains(x, z + .07) || w.area().contains(x, z - .07))) continue;
                    if (in) inside++; if (in != v.getHealth() < 500) wrong.add(String.format(Locale.ROOT, "%.1f %.1f %s", x, z, in ? "safe inside" : "hurt outside"));
                }
                int count = inside; all.forEach(Entity::discard); boss.discard(); h.assertTrue(wrong.isEmpty(), "Attack " + attack + ": " + wrong); h.assertTrue(count > 0, "Nobody was inside");
                long due = w.start() + w.fill(); h.assertTrue(hurtAt[0] >= due && hurtAt[0] <= due + 1, "Hurt on tick " + (hurtAt[0] - begun) + " and the front arrived on " + (due - begun)); h.succeed();
            });
        });
    }
    @GameTest(template = EMPTY, batch = "warning_stomp", timeoutTicks = 100)
    public static void stompHurtsInsideItsOutline(GameTestHelper h) { areaIsWhereItHurts(h, boss(h, ModEntities.STORY_MENOS.get(), 1), StoryMenosEntity.STOMP, 1, 4, 1, 11); }
    @GameTest(template = EMPTY, batch = "warning_cero", timeoutTicks = 120)
    public static void ceroHurtsOnlyWhereTheBeamMeetsTheGround(GameTestHelper h) { areaIsWhereItHurts(h, boss(h, ModEntities.STORY_MENOS.get(), 1), StoryMenosEntity.CERO, 3.1, 9.3, StoryMenosEntity.CERO_LOCK_TICK + 2, 16); }
    @GameTest(template = EMPTY, batch = "warning_fisher_sweep", timeoutTicks = 100)
    public static void fisherSweepHurtsInsideItsArc(GameTestHelper h) { areaIsWhereItHurts(h, boss(h, ModEntities.STORY_GRAND_FISHER.get(), 1), StoryGrandFisherEntity.SWEEP, 1.5, 3, 1, 8); }
    @GameTest(template = EMPTY, batch = "warning_whip", timeoutTicks = 100)
    public static void whipHurtsAlongItsLine(GameTestHelper h) { areaIsWhereItHurts(h, boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 2), StoryRenjiEntity.WHIP, 4, 5, 1, 14); }
    @GameTest(template = EMPTY, batch = "warning_renji_sweep", timeoutTicks = 100)
    public static void renjiSweepHurtsTheHalfAhead(GameTestHelper h) { areaIsWhereItHurts(h, boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 2), StoryRenjiEntity.SWEEP, 2, 3, 1, 9); }
    @GameTest(template = EMPTY, batch = "warning_charge", timeoutTicks = 100)
    public static void chargeHurtsAlongItsWholeRun(GameTestHelper h) { areaIsWhereItHurts(h, boss(h, ModEntities.STORY_GRAND_FISHER.get(), 1), StoryGrandFisherEntity.CHARGE, 4, 6, 1, 17); }

    @GameTest(template = EMPTY, batch = "warning_stop", timeoutTicks = 60)
    public static void interruptingOrKillingTheBossEndsTheWarning(GameTestHelper h) {
        var asleep = boss(h, ModEntities.STORY_MENOS.get(), 1); var one = dummy(h, asleep, 0, 4); h.assertTrue(asleep.beginAttack(StoryMenosEntity.STOMP, one), "Stomp refused"); int a = AreaWarnings.of(asleep).id();
        asleep.setNoAi(true); boolean first = AreaWarnings.open(a) == null; asleep.discard();
        var dead = boss(h, ModEntities.STORY_MENOS.get(), 1); h.assertTrue(dead.beginAttack(StoryMenosEntity.STOMP, one), "Stomp refused"); int b = AreaWarnings.of(dead).id(); dead.kill(); boolean second = AreaWarnings.open(b) == null; dead.discard();
        var gone = boss(h, ModEntities.STORY_MENOS.get(), 1); h.assertTrue(gone.beginAttack(StoryMenosEntity.STOMP, one), "Stomp refused"); int c = AreaWarnings.of(gone).id(); gone.discard(); boolean third = AreaWarnings.open(c) == null; one.discard();
        h.assertTrue(first, "Interrupted, but the warning stayed"); h.assertTrue(second, "Dead, but the warning stayed"); h.assertTrue(third, "Gone, but the warning stayed"); h.succeed();
    }
    @GameTest(template = EMPTY, batch = "warning_time", timeoutTicks = 40)
    public static void attacksTooFastToReadGiveNoWarning(GameTestHelper h) {
        var renji = boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 1); var t = dummy(h, renji, 0, 2); h.assertTrue(renji.beginAttack(StoryRenjiEntity.COMBO, t), "Combo refused"); boolean quiet = AreaWarnings.of(renji) == null;
        int refused = AreaWarnings.announce(renji, 0, WarningArea.circle(3), renji.position(), -1, 0, 9, 0, p -> true); renji.discard(); t.discard(); h.assertTrue(quiet, "The combo announced itself"); h.assertTrue(refused == 0, "Nine ticks are not enough to read a warning"); h.succeed();
    }

    private static FakePlayer caster(GameTestHelper h, String identity, net.minecraft.world.item.Item sword, String form) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "WarningQA")); Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5)); p.setPos(at.x, h.getLevel().getMaxBuildHeight() - 40, at.z); p.setYRot(0); p.setXRot(0); p.setOnGround(true); GameTestStage.around(h, p.position(), 24);
        var d = PlayerCapability.get(p).orElseThrow(IllegalStateException::new); d.initializeShinigami(); d.getCharacter().bindZanpakuto(identity); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit(); d.getCharacter().unlockForm("shikai"); d.getCharacter().unlockForm("bankai");
        for (String f : new String[]{"sealed", "shikai", "bankai"}) d.getCharacter().setMastery("zanpakuto", f, 100); d.getCharacter().setActiveForm("zanpakuto", form); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(sword)); return p;
    }
    @GameTest(template = EMPTY, batch = "warning_petals", timeoutTicks = 40)
    public static void thePrisonOfPetalsAnnouncesItselfUntilItIsCancelled(GameTestHelper h) {
        var p = caster(h, CharacterData.SENBONZAKURA, ModItems.SENBONZAKURA.get(), "shikai"); var d = PlayerCapability.get(p).orElseThrow(IllegalStateException::new);
        h.assertTrue(SenbonzakuraTechniqueService.executeSlot(p, d, 3), "Convergence refused"); var w = AreaWarnings.of(p); h.assertTrue(w != null && w.fill() == 12 && w.area().reach() == (float) SenbonPolicy.CONVERGENCE_RADIUS, "Not the area or the time of the prison: " + w);
        SenbonzakuraTechniqueService.cancel(p); h.assertTrue(AreaWarnings.open(w.id()) == null, "Cancelled, but the warning stayed");
        d.getStatus().clearCooldowns(); h.assertTrue(SenbonzakuraTechniqueService.executeSlot(p, d, 1), "Cut refused"); boolean quiet = AreaWarnings.of(p) == null; SenbonzakuraTechniqueService.cancel(p); h.assertTrue(quiet, "A frontal cut needs no warning"); h.succeed();
    }

    /** The line in the air is the axis of the beam: from the mouth, through the middle of who was locked, and nothing stays when the boss is stopped or dies. */
    @GameTest(template = EMPTY, batch = "warning_cero_line", timeoutTicks = 120)
    public static void ceroLineIsTheAxisOfTheBeamAndLeavesWithTheBoss(GameTestHelper h) {
        var menos = boss(h, ModEntities.STORY_MENOS.get(), 1); var t = dummy(h, menos, 5, 11); h.assertTrue(menos.beginAttack(StoryMenosEntity.CERO, t), "Cero refused"); var middle = t.position().add(0, t.getBbHeight() / 2, 0); 
        h.runAfterDelay(StoryMenosEntity.CERO_LOCK_TICK + 2, () -> {
            var w = AreaWarnings.of(menos); h.assertTrue(w != null && w.area().shape() == WarningArea.BEAM, "No warning after the lock"); double off = 0; var mouth = menos.getEyePosition();
            for (double s = 0; s <= StoryMenosEntity.CERO_LENGTH; s += 2) { double[] p = w.area().axis(s); off = Math.max(off, w.center().add(p[0], p[1], p[2]).distanceTo(mouth.add(menos.getCeroDirection().scale(s)))); }
            h.assertTrue(off < .02, "The line is " + off + " blocks away from the beam"); double reach = mouth.distanceTo(middle); double[] p = w.area().axis(reach); h.assertTrue(w.center().add(p[0], p[1], p[2]).distanceTo(middle) < .05, "The line misses who was locked");
            h.assertTrue(Math.abs(w.area().beam() - StoryMenosEntity.CERO_WIDTH) < 1e-6, "The line is wider than the beam"); menos.cancelAttack(); h.assertTrue(AreaWarnings.open(w.id()) == null, "Interrupted, but the line stayed"); menos.discard();
            var other = boss(h, ModEntities.STORY_MENOS.get(), 1); h.assertTrue(other.beginAttack(StoryMenosEntity.CERO, t), "Second Cero refused");
            h.runAfterDelay(StoryMenosEntity.CERO_LOCK_TICK + 2, () -> { var v = AreaWarnings.of(other); h.assertTrue(v != null, "No second warning"); other.kill(); boolean over = AreaWarnings.open(v.id()) == null; other.discard(); t.discard(); h.assertTrue(over, "Dead, but the line stayed"); h.succeed(); });
        });
    }

    /** The ticks, counted from {@code cast}, on which somebody lost health. It runs {@code power} and looks right after, because the tasks of one tick have no fixed order. Call it while the test is being set up: a task for every tick cannot be added from inside another task. */
    private static List<Integer> wounds(GameTestHelper h, LivingEntity v, long[] cast, Runnable power) {
        var found = new ArrayList<Integer>(); var last = new float[]{v.getHealth()};
        h.onEachTick(() -> { power.run(); if (v.getHealth() < last[0]) found.add((int) (h.getLevel().getGameTime() - cast[0])); last[0] = v.getHealth(); }); return found;
    }
    @GameTest(template = EMPTY, batch = "warning_garden", timeoutTicks = 60)
    public static void theOpeningOfTheGardenGivesHalfASecond(GameTestHelper h) {
        var p = caster(h, CharacterData.SENBONZAKURA, ModItems.SENBONZAKURA.get(), "bankai"); var d = PlayerCapability.get(p).orElseThrow(IllegalStateException::new); var in = dummy(h, p, 0, 8); var out = dummy(h, p, 0, 36);
        h.assertTrue(SenbonzakuraTechniqueService.executeSlot(p, d, 2), "Garden refused"); var hurt = wounds(h, in, new long[]{h.getLevel().getGameTime()}, () -> SenbonzakuraTechniqueService.tick(p, d)); var w = AreaWarnings.of(p);
        h.assertTrue(w != null && w.fill() == 10 && w.area().reach() == (float) SenbonPolicy.FIELD_RADIUS && w.area().contains(0, 8) && !w.area().contains(0, 36), "Not the area or the time of the opening: " + w);
        h.runAfterDelay(30, () -> { boolean safe = out.getHealth() == 500; SenbonzakuraTechniqueService.cancel(p); in.discard(); out.discard(); h.assertTrue(hurt.equals(List.of(10)), "Hurt on ticks " + hurt); h.assertTrue(safe, "Hurt outside the outline"); h.succeed(); });
    }
    /** The clock of the world must not matter: the zone is cast on different ticks of its cycle of ten. */
    private static void zone(GameTestHelper h, String form, int radius, int count, int offset) {
        var p = caster(h, CharacterData.HYORINMARU, ModItems.HYORINMARU.get(), form); var d = PlayerCapability.get(p).orElseThrow(IllegalStateException::new); var in = dummy(h, p, 0, radius - 2); var out = dummy(h, p, 0, radius + 1);
        var cast = new long[1]; var hurt = wounds(h, in, cast, () -> HyorinmaruTechniqueService.tick(p, d)); int wait = (int) Math.floorMod(offset - h.getLevel().getGameTime(), 10L) + 1;
        h.runAfterDelay(wait, () -> {
            cast[0] = h.getLevel().getGameTime(); HyorinmaruTechniqueService.executeSlot(p, d, 4); var w = AreaWarnings.of(p); int last = count * HyorinmaruTechniqueService.ZONE_PULSE;
            h.assertTrue(w != null && w.fill() == 10 && w.fill() + w.hold() == last && w.area().contains(0, radius - 2) && !w.area().contains(0, radius + 1), "Not the area or the time of the zone: " + w);
            h.runAfterDelay(last + 3, () -> {
                boolean safe = out.getHealth() == 500, over = !HyorinmaruTechniqueService.isActive(p); HyorinmaruTechniqueService.cancel(p); in.discard(); out.discard(); var due = new ArrayList<Integer>(); for (int i = 1; i <= count; i++) due.add(i * 10);
                h.assertTrue(hurt.equals(due), "Hurt on ticks " + hurt); h.assertTrue(safe, "Hurt outside the outline"); h.assertTrue(over, "The zone stayed"); h.succeed();
            });
        });
    }
    @GameTest(template = EMPTY, batch = "warning_zone_0", timeoutTicks = 130)
    public static void theGlacialZoneHurtsHalfASecondAfterTheCast(GameTestHelper h) { zone(h, "shikai", HyorinmaruTechniqueService.SHIKAI_ZONE_RADIUS, 8, 0); }
    @GameTest(template = EMPTY, batch = "warning_zone_3", timeoutTicks = 130)
    public static void theGlacialZoneIgnoresTheClockOfTheWorld(GameTestHelper h) { zone(h, "shikai", HyorinmaruTechniqueService.SHIKAI_ZONE_RADIUS, 8, 3); }
    @GameTest(template = EMPTY, batch = "warning_zone_9", timeoutTicks = 170)
    public static void theGlacialZoneOfTheBankaiHasTheSameWoundsAsBefore(GameTestHelper h) { zone(h, "bankai", HyorinmaruTechniqueService.BANKAI_ZONE_RADIUS, 12, 9); }
    @GameTest(template = EMPTY, batch = "warning_zone_stop", timeoutTicks = 40)
    public static void cancellingTheGlacialZoneEndsItsWarning(GameTestHelper h) {
        var p = caster(h, CharacterData.HYORINMARU, ModItems.HYORINMARU.get(), "shikai"); var d = PlayerCapability.get(p).orElseThrow(IllegalStateException::new); HyorinmaruTechniqueService.executeSlot(p, d, 4); var w = AreaWarnings.of(p); h.assertTrue(w != null, "No warning");
        HyorinmaruTechniqueService.cancel(p); h.assertTrue(AreaWarnings.open(w.id()) == null, "Cancelled, but the warning stayed"); h.succeed();
    }
}
