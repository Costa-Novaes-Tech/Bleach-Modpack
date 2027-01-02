package com.bleachmod.gametest;

import com.bleachmod.common.AreaWarnings;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.network.s2c.SenbonArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.FlowTimeline;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The sealed Senbonzakura: what each art tells and when, when the Senka takes its owner along, whom the low cut holds, what interrupts them and what they cost. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class SenbonSealedGameTests {
    private record Told(int tick, SenbonArtS2C message) { }
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<Told> told) { var id = UUID.randomUUID(); return player(h, told, new FakePlayer(h.getLevel(), new GameProfile(id, "Steel" + id.toString().substring(0, 8)))); }
    /** Forge makes its fake player invulnerable, and no blow would ever ask the guard: this one is struck as any player is, and says whether the blow got in. */
    private static FakePlayer struck(GameTestHelper h, List<Told> told) {
        var id = UUID.randomUUID(); return player(h, told, new FakePlayer(h.getLevel(), new GameProfile(id, "Steel" + id.toString().substring(0, 8))) { @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource by, float amount) { return ForgeHooks.onPlayerAttack(this, by, amount); } });
    }
    private static FakePlayer player(GameTestHelper h, List<Told> told, FakePlayer p) {
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 90, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("senbonzakura"); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); for (String f : List.of("sealed", "shikai")) d.getCharacter().setMastery("zanpakuto", f, 100); d.getCharacter().setActiveForm("zanpakuto", "sealed");
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SENBONZAKURA.get()));
        long[] start = {h.getLevel().getGameTime()};
        SenbonArtService.watch(p, m -> told.add(new Told((int) (h.getLevel().getGameTime() - start[0]), m)));
        h.onEachTick(() -> { p.tickCount++; data(p).getStatus().tickTransientState(); SenbonzakuraTechniqueService.tick(p, data(p)); }); return p;
    }
    private static void learnShunpo(FakePlayer p) { data(p).getSkills().registerOrUpdate("shunpo", 1); data(p).getSkills().setSkillLevel("shunpo", 1); }
    private static <T extends LivingEntity> T body(GameTestHelper h, FakePlayer p, EntityType<T> type, double x, double z) {
        var t = type.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); ((Mob) t).setNoAi(true); t.setNoGravity(true);
        t.getAttribute(Attributes.ARMOR).setBaseValue(0); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); t.setHealth(1000); h.getLevel().addFreshEntity(t); return t;
    }
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z) { return body(h, p, EntityType.HUSK, x, z); }
    /** Blocks by offset from the cell of the feet of the player; what was there comes back when the test ends. */
    private static List<BlockPos> blocks(FakePlayer p, int x0, int x1, int y0, int y1, int z0, int z1) {
        var feet = p.blockPosition(); var out = new ArrayList<BlockPos>();
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) out.add(feet.offset(x, y, z)); return out;
    }
    private static void floor(GameTestHelper h, FakePlayer p, int far) { GameTestStage.build(h, blocks(p, -3, 3, -1, -1, -2, far), Blocks.STONE.defaultBlockState()); }
    private static void done(GameTestHelper h, FakePlayer p, List<Told> told, Entity... targets) {
        for (var m : told) h.assertTrue(m.message().valid(), "The client would drop " + m.message());
        SenbonzakuraTechniqueService.cancel(p); SenbonArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed(); }
    private static List<Told> of(List<Told> told, int task) { return told.stream().filter(m -> m.message().task() == task).toList(); }
    private static List<Integer> ages(List<Told> told, int task) { return of(told, task).stream().map(m -> m.message().age()).toList(); }
    private static float wound(LivingEntity t) { return 1000 - t.getHealth(); }
    private static boolean near(double a, double b) { return Math.abs(a - b) < .05; }
    private static void cast(GameTestHelper h, FakePlayer p, int slot) { h.assertTrue(SenbonzakuraTechniqueService.executeSlot(p, data(p), slot), "Slot " + slot + " refused"); }
    private static void stun(GameTestHelper h, FakePlayer p) { var g = data(p).getGuard(); g.reset(); g.request(h.getLevel().getGameTime()); g.absorb(1e6F); h.assertTrue(g.broken(), "Not stunned"); }
    private static boolean flows(FakePlayer p) { return Arrays.stream(FlowTimeline.values()).anyMatch(f -> FlowService.active(p, f)); }

    private static void price(GameTestHelper h, int slot, float cost, int cooldown, int state) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 14); var d = data(p); var t = target(h, p, 0, 5); if (slot == 3) p.setXRot(17);
        float energy = d.getResources().getCurrentReiatsu(); cast(h, p, slot);
        int left = switch (slot) { case 1 -> d.getStatus().getTechniqueSlot1CooldownTicks(); case 2 -> d.getStatus().getTechniqueSlot2CooldownTicks(); case 3 -> d.getStatus().getTechniqueSlot3CooldownTicks(); default -> d.getStatus().getTechniqueSlot4CooldownTicks(); };
        h.assertTrue(energy - d.getResources().getCurrentReiatsu() == cost && left == cooldown, "Cost or cooldown changed: " + (energy - d.getResources().getCurrentReiatsu()) + " " + left);
        h.assertTrue(!flows(p), "Petals left a sealed sword");
        h.onEachTick(() -> h.assertTrue(!flows(p), "Petals left a sealed sword"));
        h.runAfterDelay(80, () -> {
            h.assertTrue(!told.isEmpty() && told.get(0).message().task() == state && told.get(0).message().age() == 0, "It did not begin with its own art: " + told.stream().limit(2).toList());
            done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "steel_price_cut", timeoutTicks = 100)
    public static void singleCutCostsWhatTheSlotCostAndCallsNoPetals(GameTestHelper h) { price(h, 1, 10, 60, SenbonArtS2C.CUT); }
    @GameTest(template = "empty", batch = "steel_price_senka", timeoutTicks = 100)
    public static void senkaCostsWhatTheSlotCostAndCallsNoPetals(GameTestHelper h) { price(h, 2, 15, 100, SenbonArtS2C.SENKA); }
    @GameTest(template = "empty", batch = "steel_price_tendon", timeoutTicks = 100)
    public static void tendonCutCostsWhatTheSlotCostAndCallsNoPetals(GameTestHelper h) { price(h, 3, 20, 140, SenbonArtS2C.TENDON); }
    @GameTest(template = "empty", batch = "steel_price_still", timeoutTicks = 100)
    public static void stillBladeCostsWhatTheSlotCostAndCallsNoPetals(GameTestHelper h) { price(h, 4, 18, 180, SenbonArtS2C.STILL); }

    @GameTest(template = "empty", batch = "steel_cut", timeoutTicks = 40)
    public static void singleCutHurtsEightOnTenWhoStandsAhead(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var t = target(h, p, 0, 3); cast(h, p, 1);
        h.runAfterDelay(9, () -> h.assertTrue(wound(t) == 0, "Cut before its tick"));
        h.runAfterDelay(25, () -> {
            h.assertTrue(ages(told, SenbonArtS2C.HIT).equals(List.of(10)) && of(told, SenbonArtS2C.END).isEmpty() && SenbonArtService.running(p) == 0, "Told: " + ages(told, SenbonArtS2C.HIT));
            h.assertTrue(wound(t) == SenbonPolicy.SEALED_CUT_DAMAGE && wound(t) == 8 && !SenbonzakuraTechniqueService.busy(p), "Damage: " + wound(t)); done(h, p, told, t);
        });
    }

    @GameTest(template = "empty", batch = "steel_cut_turn", timeoutTicks = 40)
    public static void turningDuringTheWindUpTurnsTheCut(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var before = target(h, p, 0, 3); var after = target(h, p, -3, 0); cast(h, p, 1);
        h.runAfterDelay(4, () -> p.setYRot(90));
        h.runAfterDelay(25, () -> {
            var cuts = of(told, SenbonArtS2C.CUT);
            h.assertTrue(cuts.stream().anyMatch(m -> m.message().age() < 8 && m.message().yaw() == 0) && cuts.stream().anyMatch(m -> m.message().age() == 8 && m.message().yaw() == 90), "The new way was not told when the blade left: " + cuts.stream().map(m -> m.message().age() + ":" + m.message().yaw()).toList());
            h.assertTrue(wound(after) == 8 && wound(before) == 0, "The cut did not follow the look: " + wound(after) + " " + wound(before)); done(h, p, told, before, after);
        });
    }

    /** The owner ends behind the farthest of the line and everybody on it takes the three blows, whatever the owner looks at afterwards. */
    private static void crosses(GameTestHelper h, double... at) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 16); learnShunpo(p); var d = data(p); var start = p.position();
        var line = Arrays.stream(at).mapToObj(z -> target(h, p, 0, z)).toList(); var far = line.get(line.size() - 1);
        int charges = d.getStatus().getShunpoCharges(); float energy = d.getResources().getCurrentReiatsu(), stamina = d.getResources().getStamina(); cast(h, p, 2);
        h.runAfterDelay(13, () -> h.assertTrue(line.stream().allMatch(t -> wound(t) == 0) && p.position().equals(start), "It went before its tick"));
        h.runAfterDelay(16, () -> {
            double behind = p.getZ() - far.getZ(), wanted = far.getBbWidth() / 2 + 1.7;
            h.assertTrue(Math.abs(behind - wanted) <= .5 && Math.abs(p.getX() - far.getX()) < .2 && Math.abs(p.getY() - start.y) < .01, "Not behind the body: " + behind + " of " + wanted);
            p.setYRot(90);
        });
        h.runAfterDelay(50, () -> {
            var steps = of(told, SenbonArtS2C.STEP);
            h.assertTrue(steps.size() == 1 && steps.get(0).message().age() == 14 && steps.get(0).message().size() == 1 && steps.get(0).message().from().equals(start)
                    && steps.get(0).message().to().distanceTo(p.position()) < .01 && steps.get(0).message().targets().equals(line.stream().map(Entity::getId).toList()), "STEP: " + steps);
            h.assertTrue(ages(told, SenbonArtS2C.HIT).equals(List.of(14, 25, 36)) && of(told, SenbonArtS2C.END).isEmpty() && SenbonArtService.running(p) == 0, "HIT: " + ages(told, SenbonArtS2C.HIT));
            for (var t : line) h.assertTrue(near(wound(t), 11), "Damage: " + wound(t));
            h.assertTrue(d.getStatus().getShunpoCharges() == charges && d.getResources().getStamina() == stamina && energy - d.getResources().getCurrentReiatsu() == 15, "The step was charged apart");
            h.assertTrue(!SenbonzakuraTechniqueService.busy(p), "Never let go"); done(h, p, told, line.toArray(Entity[]::new));
        });
    }
    @GameTest(template = "empty", batch = "steel_senka", timeoutTicks = 70)
    public static void senkaWithShunpoEndsBehindAndOpensItsCutsThere(GameTestHelper h) { crosses(h, 5); }
    @GameTest(template = "empty", batch = "steel_senka_row", timeoutTicks = 70)
    public static void senkaGoesThroughARowAndHurtsAllOfIt(GameTestHelper h) { crosses(h, 3, 6, 8); }

    /** After the step the later blows are only for who is still near enough and in sight. */
    private static void lost(GameTestHelper h, boolean wall) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 16); learnShunpo(p); var t = target(h, p, 0, 5); cast(h, p, 2);
        h.runAfterDelay(18, () -> {
            h.assertTrue(p.getZ() > t.getZ() + 1 && near(wound(t), 11 / 3F), "Not crossed: " + wound(t));
            if (wall) GameTestStage.build(h, blocks(p, -2, 2, 0, 2, -1, -1), Blocks.STONE.defaultBlockState()); else t.setPos(p.position().add(0, 0, 15));
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(near(wound(t), 11 / 3F) && ages(told, SenbonArtS2C.HIT).equals(List.of(14)), (wall ? "Cut through a wall: " : "Cut beyond its range: ") + wound(t)); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "steel_senka_far", timeoutTicks = 70)
    public static void senkaForgetsWhoWentBeyondItsRange(GameTestHelper h) { lost(h, false); }
    @GameTest(template = "empty", batch = "steel_senka_hidden", timeoutTicks = 70)
    public static void senkaForgetsWhoHidBehindAWall(GameTestHelper h) { lost(h, true); }

    private enum Stay { NO_SHUNPO, WALL, NO_GROUND, WATER, LAVA, LOW_CEILING, WIDE, SLOWED, RIDING }
    /** Only the image goes: the owner does not move and the damage is the one of the line, as before. */
    private static void stays(GameTestHelper h, Stay why) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, why == Stay.NO_GROUND ? 5 : 16); if (why != Stay.NO_SHUNPO) learnShunpo(p); var d = data(p);
        LivingEntity t = why == Stay.WIDE ? body(h, p, EntityType.GHAST, 0, 7) : target(h, p, 0, 5);
        var boat = why == Stay.RIDING ? EntityType.BOAT.create(h.getLevel()) : null;
        if (why == Stay.WIDE) h.assertTrue(t.getBbWidth() > 2, "Not a wide body");
        if (why == Stay.WALL) GameTestStage.build(h, blocks(p, -2, 2, 0, 2, 6, 6), Blocks.STONE.defaultBlockState());
        if (why == Stay.LOW_CEILING) GameTestStage.build(h, blocks(p, -2, 2, 1, 1, 6, 10), Blocks.STONE.defaultBlockState());
        if (why == Stay.SLOWED) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
        if (boat != null) { boat.setPos(p.position()); boat.setNoGravity(true); h.getLevel().addFreshEntity(boat); h.assertTrue(p.startRiding(boat, true), "Did not mount"); }
        var start = p.position(); float stamina = d.getResources().getStamina(); cast(h, p, 2);
        if (why == Stay.WATER || why == Stay.LAVA) {
            // Poured just before the step and taken away before it can flow.
            var cells = blocks(p, 0, 0, 0, 0, 6, 8);
            h.runAfterDelay(12, () -> GameTestStage.build(h, cells, (why == Stay.WATER ? Blocks.WATER : Blocks.LAVA).defaultBlockState()));
            h.runAfterDelay(16, () -> cells.forEach(c -> h.getLevel().setBlockAndUpdate(c, Blocks.AIR.defaultBlockState())));
        }
        h.runAfterDelay(50, () -> {
            var steps = of(told, SenbonArtS2C.STEP);
            h.assertTrue(steps.size() == 1 && steps.get(0).message().size() == 0 && steps.get(0).message().targets().equals(List.of(t.getId())), "STEP: " + steps);
            h.assertTrue(p.position().distanceTo(start) < .01 && d.getResources().getStamina() == stamina, "It took its owner: " + p.position().subtract(start));
            h.assertTrue(ages(told, SenbonArtS2C.HIT).equals(List.of(14, 25, 36)) && near(wound(t), 11), "Damage: " + wound(t) + " " + ages(told, SenbonArtS2C.HIT));
            if (boat == null) done(h, p, told, t); else { p.stopRiding(); done(h, p, told, t, boat); }
        });
    }
    @GameTest(template = "empty", batch = "steel_stay_shunpo", timeoutTicks = 70)
    public static void senkaStaysWithoutShunpo(GameTestHelper h) { stays(h, Stay.NO_SHUNPO); }
    @GameTest(template = "empty", batch = "steel_stay_wall", timeoutTicks = 70)
    public static void senkaStaysWithAWallBehindTheBody(GameTestHelper h) { stays(h, Stay.WALL); }
    @GameTest(template = "empty", batch = "steel_stay_hole", timeoutTicks = 70)
    public static void senkaStaysWhenThereIsNoGroundBehind(GameTestHelper h) { stays(h, Stay.NO_GROUND); }
    @GameTest(template = "empty", batch = "steel_stay_water", timeoutTicks = 70)
    public static void senkaDoesNotEndInWater(GameTestHelper h) { stays(h, Stay.WATER); }
    @GameTest(template = "empty", batch = "steel_stay_lava", timeoutTicks = 70)
    public static void senkaDoesNotEndInLava(GameTestHelper h) { stays(h, Stay.LAVA); }
    @GameTest(template = "empty", batch = "steel_stay_ceiling", timeoutTicks = 70)
    public static void senkaStaysUnderACeilingTooLowToStand(GameTestHelper h) { stays(h, Stay.LOW_CEILING); }
    @GameTest(template = "empty", batch = "steel_stay_wide", timeoutTicks = 70)
    public static void senkaDoesNotWalkThroughAWideBody(GameTestHelper h) { stays(h, Stay.WIDE); }
    @GameTest(template = "empty", batch = "steel_stay_slow", timeoutTicks = 70)
    public static void senkaStaysWhenItsOwnerIsSlowed(GameTestHelper h) { stays(h, Stay.SLOWED); }
    @GameTest(template = "empty", batch = "steel_stay_mount", timeoutTicks = 70)
    public static void senkaStaysWhenItsOwnerRides(GameTestHelper h) { stays(h, Stay.RIDING); }

    @GameTest(template = "empty", batch = "steel_stay_empty", timeoutTicks = 70)
    public static void senkaWithNobodyOnTheLineMovesNobody(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 16); learnShunpo(p); var t = target(h, p, 4, 5); var start = p.position(); cast(h, p, 2);
        h.runAfterDelay(50, () -> {
            var steps = of(told, SenbonArtS2C.STEP);
            h.assertTrue(steps.size() == 1 && steps.get(0).message().size() == 0 && steps.get(0).message().targets().isEmpty() && p.position().equals(start) && wound(t) == 0 && of(told, SenbonArtS2C.HIT).isEmpty(), "STEP: " + steps);
            done(h, p, told, t);
        });
    }

    /** The low cut with these bodies ahead, aimed at the floor between them. */
    private static void tendon(GameTestHelper h, FakePlayer p) { p.setXRot(15); cast(h, p, 3); }

    @GameTest(template = "empty", batch = "steel_tendon", timeoutTicks = 120)
    public static void tendonCutHoldsOnTheGroundAndCutsThreeTimes(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 14);
        var free = target(h, p, 0, 5); free.setNoAi(false); free.setNoGravity(false); var still = target(h, p, 2, 6); var outside = target(h, p, 0, 13);
        var spot = new Vec3[2]; var worst = new double[2];
        h.runAfterDelay(10, () -> tendon(h, p));
        h.runAfterDelay(9 + 12, () -> h.assertTrue(wound(free) == 0 && !free.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Held before its tick"));
        h.runAfterDelay(10 + 13, () -> { spot[0] = free.position(); spot[1] = still.position(); });
        h.onEachTick(() -> {
            h.assertTrue(!free.hasEffect(MobEffects.LEVITATION) && !still.hasEffect(MobEffects.LEVITATION), "Somebody floats");
            if (spot[0] == null || h.getTick() > 10 + 72) return;
            worst[0] = Math.max(worst[0], free.position().distanceTo(spot[0])); worst[1] = Math.max(worst[1], still.position().distanceTo(spot[1]));
        });
        h.runAfterDelay(10 + 90, () -> {
            var held = of(told, SenbonArtS2C.TENDON).stream().filter(m -> m.message().size() > 0).toList();
            h.assertTrue(!held.isEmpty() && held.get(0).message().age() == 12 && held.get(0).message().size() == 60 && new HashSet<>(held.get(0).message().targets()).equals(Set.of(free.getId(), still.getId())), "HELD: " + (held.isEmpty() ? held : held.get(0)));
            h.assertTrue(ages(told, SenbonArtS2C.HIT).equals(List.of(12, 32, 52)) && of(told, SenbonArtS2C.END).isEmpty() && SenbonArtService.running(p) == 0, "HIT: " + ages(told, SenbonArtS2C.HIT) + " END: " + ages(told, SenbonArtS2C.END));
            h.assertTrue(near(wound(free), 7) && near(wound(still), 7) && wound(outside) == 0, "Damage: " + wound(free) + " " + wound(still) + " " + wound(outside));
            h.assertTrue(worst[0] < .5 && worst[1] < .5, "They left their place: " + worst[0] + " " + worst[1]);
            h.assertTrue(!free.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !still.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Never let go"); done(h, p, told, free, still, outside);
        });
    }

    @GameTest(template = "empty", batch = "steel_tendon_run", timeoutTicks = 50)
    public static void tendonCutTellsWhomHeRunsThroughBeforeItHurtsAndHeNeverMoves(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 14); var near = target(h, p, 0, 5); var side = target(h, p, 2, 6); var outside = target(h, p, 0, 13); tendon(h, p); var from = p.position();
        h.onEachTick(() -> h.assertTrue(p.position().equals(from) && !p.isInvulnerable() && !p.isInvisible(), "Only his image may go"));
        h.runAfterDelay(11, () -> h.assertTrue(wound(near) == 0 && wound(side) == 0, "Hurt before its tick"));
        h.runAfterDelay(16, () -> {
            var aimed = of(told, SenbonArtS2C.TENDON).stream().filter(m -> m.message().size() == 0 && !m.message().targets().isEmpty()).toList();
            h.assertTrue(!aimed.isEmpty() && aimed.get(0).message().age() == 4 && new HashSet<>(aimed.get(0).message().targets()).equals(Set.of(near.getId(), side.getId())), "AIMED: " + aimed);
            h.assertTrue(near(wound(near), 7 / 3F) && near(wound(side), 7 / 3F) && wound(outside) == 0, "Damage: " + wound(near) + " " + wound(side) + " " + wound(outside)); done(h, p, told, near, side, outside);
        });
    }
    @GameTest(template = "empty", batch = "steel_tendon_sound", timeoutTicks = 120)
    public static void eachBlowOfTheTendonCutIsHeardOnce(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 12); p.setXRot(17); var a = target(h, p, 0, 5); var b = target(h, p, 1.5, 5); a.setSilent(true); b.setSilent(true); var heard = GameTestStage.hear(h, p.position(), 16); cast(h, p, 3);
        h.runAfterDelay(80, () -> {
            var blows = heard.stream().filter(s -> s.contains("player.attack")).toList();
            h.assertTrue(blows.equals(List.of("12:entity.player.attack.sweep", "32:entity.player.attack.strong", "52:entity.player.attack.strong")), "Heard: " + heard); done(h, p, told, a, b);
        });
    }

    @GameTest(template = "empty", batch = "steel_tendon_nobody", timeoutTicks = 50)
    public static void tendonCutWithNobodyInsideEndsAtOnce(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 14); var t = target(h, p, 0, -8); tendon(h, p);
        h.runAfterDelay(25, () -> {
            h.assertTrue(ages(told, SenbonArtS2C.END).equals(List.of(12)) && SenbonArtService.running(p) == 0 && wound(t) == 0, "END: " + ages(told, SenbonArtS2C.END)); done(h, p, told, t);
        });
    }

    @GameTest(template = "empty", batch = "steel_tendon_leave", timeoutTicks = 90)
    public static void whoDiesOrVanishesLeavesTheTendonList(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 14); var dies = target(h, p, -1, 6); var gone = target(h, p, 1, 6); tendon(h, p);
        h.runAfterDelay(20, () -> dies.kill());
        h.runAfterDelay(23, () -> {
            var last = of(told, SenbonArtS2C.TENDON); h.assertTrue(last.get(last.size() - 1).message().targets().equals(List.of(gone.getId())), "The dead stayed on the list: " + last.get(last.size() - 1));
            gone.discard();
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(of(told, SenbonArtS2C.END).size() == 1 && SenbonArtService.running(p) == 0 && ages(told, SenbonArtS2C.HIT).equals(List.of(12)), "END: " + ages(told, SenbonArtS2C.END)); done(h, p, told, dies, gone);
        });
    }

    @GameTest(template = "empty", batch = "steel_still", timeoutTicks = 100)
    public static void stillBladeGuardsTheFrontForSixtyTicksAndLetsTheOwnerAttack(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var front = target(h, p, 0, 2); var back = target(h, p, 0, -2); cast(h, p, 4);
        Runnable guarded = () -> h.assertTrue(SenbonzakuraTechniqueService.protection(p, p.damageSources().mobAttack(front)) == .45F && SenbonzakuraTechniqueService.protection(p, p.damageSources().mobAttack(back)) == 0, "Wrong side or wrong part");
        guarded.run();
        h.runAfterDelay(20, () -> {
            var behind = new LivingHurtEvent(p, p.damageSources().mobAttack(back), 10); MinecraftForge.EVENT_BUS.post(behind);
            var ahead = new LivingHurtEvent(p, p.damageSources().mobAttack(front), 10); MinecraftForge.EVENT_BUS.post(ahead);
            h.assertTrue(near(behind.getAmount(), 10) && near(ahead.getAmount(), 5.5F), "Damage taken: " + behind.getAmount() + " " + ahead.getAmount());
            h.assertTrue(!SenbonzakuraTechniqueService.busy(p) && ForgeHooks.onPlayerAttackTarget(p, front), "The guard stopped an attack");
        });
        h.runAfterDelay(23, () -> {
            var touch = of(told, SenbonArtS2C.TOUCH); h.assertTrue(touch.size() == 1 && touch.get(0).message().to().distanceTo(front.position()) < .01 && touch.get(0).message().from().equals(p.position()), "TOUCH: " + touch);
        });
        h.runAfterDelay(58, guarded);
        h.runAfterDelay(65, () -> {
            h.assertTrue(SenbonzakuraTechniqueService.protection(p, p.damageSources().mobAttack(front)) == 0 && !SenbonzakuraTechniqueService.ward(p) && SenbonArtService.running(p) == 0 && of(told, SenbonArtS2C.END).isEmpty(), "The guard outlived its ticks");
            h.assertTrue(of(told, SenbonArtS2C.STILL).get(0).message().size() == 60, "STILL does not last sixty"); done(h, p, told, front, back);
        });
    }

    /** One blow as the game gives it: the hurt first, and the push after it on the same tick. */
    private static Vec3 pushed(FakePlayer p, LivingEntity by) {
        p.setDeltaMovement(Vec3.ZERO); ForgeHooks.onLivingHurt(p, p.damageSources().mobAttack(by), 10); p.knockback(.4, by.getX() - p.getX(), by.getZ() - p.getZ()); return p.getDeltaMovement();
    }
    @GameTest(template = "empty", batch = "steel_still_firm", timeoutTicks = 100)
    public static void stillBladeIsNotPushedNorLiftedByABlowItHeld(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var front = target(h, p, 0, 3); var back = target(h, p, 0, -3);
        h.assertTrue(pushed(p, front).length() > .1, "The blow of this test pushes nobody"); cast(h, p, 4);
        h.runAfterDelay(10, () -> h.assertTrue(pushed(p, front).equals(Vec3.ZERO), "A held blow moved its owner: " + p.getDeltaMovement()));
        h.runAfterDelay(20, () -> h.assertTrue(pushed(p, back).length() > .1, "A blow from behind must still push"));
        h.runAfterDelay(30, () -> { // an arrow with Punch pushes without asking
            p.setDeltaMovement(.02, 0, .01); SenbonzakuraTechniqueService.tick(p, data(p)); ForgeHooks.onLivingHurt(p, p.damageSources().mobAttack(front), 10); p.push(0, .1, -1.2); p.hurtMarked = true; SenbonzakuraTechniqueService.tick(p, data(p));
            h.assertTrue(p.getDeltaMovement().distanceTo(new Vec3(.02, 0, .01)) < 1e-9 && !p.hurtMarked, "A held arrow moved its owner: " + p.getDeltaMovement());
        });
        h.runAfterDelay(70, () -> { h.assertTrue(!SenbonzakuraTechniqueService.ward(p) && pushed(p, front).length() > .1, "It stands firm after the guard"); done(h, p, told, front, back); });
    }

    /** Whether the blow was stopped whole before it became a wound. */
    private static boolean stopped(FakePlayer p, net.minecraft.world.damagesource.DamageSource by) { return MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingAttackEvent(p, by, 10)); }
    private static float taken(FakePlayer p, net.minecraft.world.damagesource.DamageSource by) { var e = new LivingHurtEvent(p, by, 10); MinecraftForge.EVENT_BUS.post(e); return e.getAmount(); }
    /** Somebody else with a sword of his own, who looks at the guard from there. */
    private static FakePlayer rival(GameTestHelper h, FakePlayer p, String identity, String form, double z) {
        var id = UUID.randomUUID(); var q = new FakePlayer(h.getLevel(), new GameProfile(id, "Rival" + id.toString().substring(0, 8))); q.setPos(p.getX(), p.getY(), p.getZ() + z); q.setYRot(z > 0 ? 180 : 0); q.setNoGravity(true); q.setOnGround(true);
        var d = data(q); d.initializeShinigami(); d.getCharacter().bindZanpakuto(identity); d.getCharacter().unlockForm(form); d.getCharacter().setActiveForm("zanpakuto", form); return q;
    }
    /** The same damage source, dealt by that technique. */
    private static boolean technique(FakePlayer p, FakePlayer by, int slot) { Boolean[] stopped = {null}; java.util.function.Consumer<net.minecraftforge.event.entity.living.LivingAttackEvent> seen = e -> { if (e.getEntity() == p) stopped[0] = e.isCanceled(); };
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, net.minecraftforge.event.entity.living.LivingAttackEvent.class, seen); try { MasteryPracticeService.hurt(by, p, by.damageSources().playerAttack(by), 10, slot); } finally { MinecraftForge.EVENT_BUS.unregister(seen); } if (stopped[0] == null) throw new GameTestAssertException("The blow never reached the guard"); return stopped[0]; }
    @GameTest(template = "empty", batch = "steel_still_whole", timeoutTicks = 100)
    public static void stillBladeStopsSteelAndHandsWholeAndHoldsAPartOfTheRest(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = struck(h, told); var front = target(h, p, 0, 2); var back = target(h, p, 0, -2);
        var blade = rival(h, p, "ryujin_jakka", "sealed", 2); var fire = rival(h, p, "ryujin_jakka", "shikai", 2); var behind = rival(h, p, "ryujin_jakka", "sealed", -2); cast(h, p, 4);
        h.runAfterDelay(10, () -> {
            p.setDeltaMovement(Vec3.ZERO); SenbonzakuraTechniqueService.tick(p, data(p));
            h.assertTrue(stopped(p, p.damageSources().mobAttack(front)), "A bare hand went through"); front.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); h.assertTrue(stopped(p, p.damageSources().mobAttack(front)), "A sword went through");
            p.knockback(.4, 0, 2); h.assertTrue(p.getDeltaMovement().equals(Vec3.ZERO), "A stopped blow pushed: " + p.getDeltaMovement());
            h.assertTrue(stopped(p, com.bleachmod.common.quest.MissionDifficultyService.missionAttack(front)) && stopped(p, blade.damageSources().playerAttack(blade)), "A blow of a mission or of a player went through");
            h.assertTrue(technique(p, blade, 1) && technique(p, blade, 3) && !technique(p, fire, 1) && !technique(p, fire, 2), "Steel and a fist stop, fire does not: " + technique(p, blade, 1) + technique(p, blade, 3) + technique(p, fire, 1) + technique(p, fire, 2));
            h.assertTrue(!front.doHurtTarget(p) && p.getActiveEffects().isEmpty() && !p.isOnFire(), "Something of the blow came through");
        });
        h.runAfterDelay(20, () -> { // what only travels: as it always was
            var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), front); var shot = p.damageSources().arrow(arrow, front); h.assertTrue(!stopped(p, shot) && near(taken(p, shot), 5.5F), "Arrow: " + taken(p, shot));
            boolean[] through = {false}; com.bleachmod.common.technique.Contact.power(() -> through[0] = !stopped(p, com.bleachmod.common.quest.MissionDifficultyService.missionAttack(front))); h.assertTrue(through[0] && near(taken(p, com.bleachmod.common.quest.MissionDifficultyService.missionAttack(front)), 5.5F), "A beam of a creature must be held in part");
            h.assertTrue(near(taken(p, fire.damageSources().playerAttack(fire)), 5.5F), "Fire must be held in part");
        });
        h.runAfterDelay(30, () -> h.assertTrue(!stopped(p, p.damageSources().mobAttack(back)) && near(taken(p, p.damageSources().mobAttack(back)), 10) && !technique(p, behind, 1) && !stopped(p, p.damageSources().explosion(front, front)) && near(taken(p, p.damageSources().explosion(front, front)), 10), "From behind, or an explosion, nothing is held"));
        h.runAfterDelay(70, () -> { h.assertTrue(!stopped(p, p.damageSources().mobAttack(front)) && near(taken(p, p.damageSources().mobAttack(front)), 10) && !technique(p, blade, 1), "It guards after its three seconds"); done(h, p, told, front, back); });
    }
    @GameTest(template = "empty", batch = "steel_still_told", timeoutTicks = 60)
    public static void aStoppedBlowIsSeenOnceAndThePetalGuardStaysAsItWas(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var front = target(h, p, 0, 2); cast(h, p, 4);
        h.runAfterDelay(10, () -> { stopped(p, p.damageSources().mobAttack(front)); stopped(p, p.damageSources().mobAttack(front)); });
        h.runAfterDelay(14, () -> h.assertTrue(of(told, SenbonArtS2C.TOUCH).size() == 1, "TOUCH: " + of(told, SenbonArtS2C.TOUCH)));
        h.runAfterDelay(20, () -> { SenbonzakuraTechniqueService.cancel(p); data(p).getCharacter().setActiveForm("zanpakuto", "shikai"); data(p).getStatus().clearCooldowns(); data(p).getResources().setCurrentReiatsu(data(p).getResources().getMaxReiatsu()); cast(h, p, 4); });
        h.runAfterDelay(25, () -> { h.assertTrue(SenbonzakuraTechniqueService.ward(p) && !stopped(p, p.damageSources().mobAttack(front)) && near(taken(p, p.damageSources().mobAttack(front)), 5.5F), "The petals changed: " + taken(p, p.damageSources().mobAttack(front))); done(h, p, told, front); });
    }
    @GameTest(template = "empty", batch = "steel_contact_list", timeoutTicks = 20)
    public static void everyTechniqueIsJudgedAsTouchOrPower(GameTestHelper h) {
        for (var t : TechniqueDefinitions.all()) { int lists = (Contact.TOUCH.contains(t.id()) ? 1 : 0) + (Contact.POWER.contains(t.id()) ? 1 : 0) + (Contact.HARMLESS.contains(t.id()) ? 1 : 0); h.assertTrue(t.id().equals("unavailable") || lists == 1, t.id() + " is in " + lists + " lists"); } h.succeed();
    }

    private enum Cut { STUN, FORM, SWORD }
    /** Interrupted at {@code when}: one END, and nobody is hurt after it. */
    private static void interrupted(GameTestHelper h, int slot, int when, Cut how, float hurtBefore) {
        var told = new ArrayList<Told>(); var p = player(h, told); floor(h, p, 16); learnShunpo(p); var d = data(p); var t = target(h, p, 0, 5); if (slot == 3) p.setXRot(15);
        cast(h, p, slot);
        h.runAfterDelay(when, () -> {
            if (how == Cut.STUN) stun(h, p); else if (how == Cut.FORM) d.getCharacter().setActiveForm("zanpakuto", "shikai"); else p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(of(told, SenbonArtS2C.END).size() == 1 && told.get(told.size() - 1).message().task() == SenbonArtS2C.END && SenbonArtService.running(p) == 0 && !SenbonzakuraTechniqueService.busy(p), "END: " + ages(told, SenbonArtS2C.END));
            h.assertTrue(near(wound(t), hurtBefore) && !t.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Hurt after it was cut short: " + wound(t));
            h.assertTrue(slot != 3 || AreaWarnings.of(p) == null, "The warning stayed"); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "steel_stun_cut", timeoutTicks = 110)
    public static void aStunStopsTheSingleCut(GameTestHelper h) { interrupted(h, 1, 5, Cut.STUN, 0); }
    @GameTest(template = "empty", batch = "steel_stun_senka", timeoutTicks = 110)
    public static void aStunAfterTheStepStopsTheLaterCuts(GameTestHelper h) { interrupted(h, 2, 18, Cut.STUN, 11 / 3F); }
    @GameTest(template = "empty", batch = "steel_stun_tendon", timeoutTicks = 110)
    public static void aStunBeforeItClosesStopsTheTendonCut(GameTestHelper h) { interrupted(h, 3, 6, Cut.STUN, 0); }
    @GameTest(template = "empty", batch = "steel_form_senka", timeoutTicks = 110)
    public static void anotherFormStopsTheSenka(GameTestHelper h) { interrupted(h, 2, 18, Cut.FORM, 11 / 3F); }
    @GameTest(template = "empty", batch = "steel_form_tendon", timeoutTicks = 110)
    public static void anotherFormFreesTheTendon(GameTestHelper h) { interrupted(h, 3, 24, Cut.FORM, 7 / 3F); }
    @GameTest(template = "empty", batch = "steel_form_still", timeoutTicks = 110)
    public static void anotherFormDropsTheStillBlade(GameTestHelper h) { interrupted(h, 4, 10, Cut.FORM, 0); }
    @GameTest(template = "empty", batch = "steel_sword_tendon", timeoutTicks = 110)
    public static void puttingTheSwordAwayFreesTheTendon(GameTestHelper h) { interrupted(h, 3, 24, Cut.SWORD, 7 / 3F); }

    @GameTest(template = "empty", batch = "steel_shikai", timeoutTicks = 60)
    public static void theShikaiKeepsItsPetals(GameTestHelper h) {
        var told = new ArrayList<Told>(); var p = player(h, told); var t = target(h, p, 0, 5); data(p).getCharacter().setActiveForm("zanpakuto", "shikai"); cast(h, p, 1);
        h.assertTrue(FlowService.active(p, FlowTimeline.PETAL_CUT) && SenbonArtService.running(p) == 0, "The Shikai lost its petals");
        h.runAfterDelay(25, () -> { h.assertTrue(told.isEmpty() && wound(t) >= SenbonPolicy.CUT_DAMAGE, "Shikai cut: " + wound(t)); done(h, p, told, t); });
    }

    /** A purchase is kept by the number of the slot, so who bought the Torrent owns the Senka. */
    @GameTest(template = "empty", batch = "steel_save", timeoutTicks = 60)
    public static void anOldPurchaseOfSlotTwoStillCastsTheSenka(GameTestHelper h) {
        var old = new PlayerData(); old.initializeShinigami(); old.getCharacter().bindZanpakuto("senbonzakura"); old.getSkills().get("zanpakuto").setLevel(2);
        old.getCharacter().setMastery("zanpakuto", "sealed", 100); old.getCharacter().purchaseTechnique("sealed", 2);
        var told = new ArrayList<Told>(); var p = player(h, told); data(p).load(old.save()); var d = data(p);
        h.assertTrue(d.getCharacter().isTechniquePurchased("sealed", 2) && !d.getCharacter().isTechniquePurchased("sealed", 1), "The purchase did not load as it was");
        h.assertTrue(TechniqueDefinitions.require(CharacterData.SENBONZAKURA, "sealed", 2).id().equals("senka"), "Slot 2 is not the Senka");
        d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
        h.assertTrue(!SenbonzakuraTechniqueService.executeSlot(p, d, 1), "A slot never bought was accepted");
        cast(h, p, 2);
        h.runAfterDelay(30, () -> { h.assertTrue(!of(told, SenbonArtS2C.SENKA).isEmpty(), "No Senka"); done(h, p, told); });
    }
}
