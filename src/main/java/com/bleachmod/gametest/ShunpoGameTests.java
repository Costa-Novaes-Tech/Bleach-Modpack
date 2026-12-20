package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.technique.ShunpoService;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class ShunpoGameTests {

    private static void prepareRunway(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            for (int z = 1; z <= 10; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                h.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
    }

    private static FakePlayer shinigamiNovice(GameTestHelper h) {
        prepareRunway(h);
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "ShunpoNovice"));
        p.setPos(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        p.setYRot(0);
        p.setOnGround(true);
        var data = PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing PlayerData capability"));
        data.initializeShinigami();
        return p;
    }

    private static FakePlayer shinigamiPractitioner(GameTestHelper h) {
        var p = shinigamiNovice(h);
        var data = data(p);
        data.getSkills().registerOrUpdate("shunpo", 1);
        data.getSkills().setSkillLevel("shunpo", 1);
        data.getCharacter().setMastery("hoho", "shunpo", 0.0D);
        return p;
    }

    private static FakePlayer quincyPlayer(GameTestHelper h) {
        prepareRunway(h);
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "QuincyTester"));
        p.setPos(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        p.setYRot(0);
        p.setOnGround(true);
        var data = PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing PlayerData capability"));
        data.initializeQuincy();
        return p;
    }

    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing PlayerData capability"));
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesUnlearnedSkill(GameTestHelper h) {
        var p = shinigamiNovice(h);
        var d = data(p);

        // Pre-condition: Shinigami race, but skill absent/unlearned (level 0)
        h.assertTrue("shinigami".equals(d.getCharacter().getRace()), "Player must be Shinigami");
        h.assertTrue(d.getSkills().getLevel("shunpo") == 0, "Player must not have learned Shunpo (level 0)");
        Vec3 initialPos = p.position();
        float initialPE = d.getResources().getCurrentReiatsu();
        float initialStamina = d.getResources().getStamina();
        int initialCooldown = d.getStatus().getShunpoCooldownTicks();
        double initialMastery = d.getCharacter().getMastery("hoho", "shunpo");

        // Execution refused by real service
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Shunpo must be refused when skill is unlearned");

        // State invariants: position, PE/stamina, cooldown, mastery untouched
        h.assertTrue(p.position().equals(initialPos), "Position must remain unchanged");
        h.assertTrue(d.getResources().getCurrentReiatsu() == initialPE, "PE must remain unchanged");
        h.assertTrue(d.getResources().getStamina() == initialStamina, "Stamina must remain unchanged");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == initialCooldown, "Cooldown must remain unchanged");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == initialMastery, "Mastery must remain unchanged");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesNonShinigamiRace(GameTestHelper h) {
        var p = quincyPlayer(h);
        var d = data(p);

        // Pre-condition: Quincy race
        h.assertTrue(Reference.RACE_QUINCY.equals(d.getCharacter().getRace()), "Player must be Quincy");
        d.getSkills().registerOrUpdate("shunpo", 1);
        d.getSkills().setSkillLevel("shunpo", 1);
        h.assertTrue(d.getSkills().getLevel("shunpo") == 1, "Skill level is 1");

        Vec3 initialPos = p.position();
        float initialPE = d.getResources().getCurrentReiatsu();
        float initialStamina = d.getResources().getStamina();

        // Execution refused by real service due to non-Shinigami race
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Non-Shinigami race must refuse Shunpo");
        h.assertTrue(p.position().equals(initialPos), "Position must remain unchanged");
        h.assertTrue(d.getResources().getCurrentReiatsu() == initialPE, "PE must remain unchanged");
        h.assertTrue(d.getResources().getStamina() == initialStamina, "Stamina must remain unchanged");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoValidExecutionMovesChargesAndAwardsMastery(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Pre-condition: Shinigami with learned skill (level 1), full resources, zero cooldown
        h.assertTrue("shinigami".equals(d.getCharacter().getRace()), "Player is Shinigami");
        h.assertTrue(d.getSkills().getLevel("shunpo") == 1, "Player has learned Shunpo");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "PE is 100");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Stamina is 100");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "Cooldown is 0");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "Initial mastery is 0.0%");

        double startZ = p.getZ();

        // Execution: forward flash step along positive Z
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executed, "Shunpo should execute successfully on flat runway");

        // Post-conditions: displacement within 6.0b, charges 8 PE and 10 Stamina once, consumes 1 of 2 charges
        double displaced = p.getZ() - startZ;
        h.assertTrue(displaced >= 2.0D && displaced <= 6.001D, "Displacement must be between 2.0b and 6.0b");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "Consumed exactly 8 PE (100 -> 92)");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "Consumed exactly 10 Stamina (100 -> 90)");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1, "1 of 2 charges remaining");
        h.assertTrue(d.getStatus().getShunpoRechargeTicks() == ShunpoService.BASE_RECHARGE_TICKS, "Recharge timer started at 80t");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery increased by 0.5% (0.0 -> 0.5)");

        // 2nd rapid charge succeeds (2-charge system); 3rd must be refused with zero additional delta
        for (int x = 1; x <= 4; x++) {
            for (int z = 11; z <= 18; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                h.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        boolean secondExecuted = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(secondExecuted, "Second Shunpo charge must succeed");
        h.assertTrue(d.getStatus().getShunpoCharges() == 0, "0 charges remaining after 2 uses");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() > 0, "Cooldown active when 0 charges remain");

        Vec3 intermediatePos = p.position();
        boolean retryExecuted = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!retryExecuted, "3rd Shunpo within empty charges must be refused");
        h.assertTrue(p.position().equals(intermediatePos), "Position must not change on refused 3rd attempt");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 84.0F, "PE must not be charged on 3rd attempt");
        h.assertTrue(d.getResources().getStamina() == 80.0F, "Stamina must not be charged on 3rd attempt");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 1.0D, "Mastery must not change on refused 3rd attempt");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesWhenStaminaExhausted(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);
        d.getResources().spendAllStamina();
        h.assertTrue(d.getResources().isStaminaExhausted(), "Stamina should be exhausted");

        float peBefore = d.getResources().getCurrentReiatsu();
        Vec3 posBefore = p.position();

        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Exhausted stamina should refuse Shunpo");
        h.assertTrue(p.position().equals(posBefore), "Position must remain unchanged");
        h.assertTrue(d.getResources().getCurrentReiatsu() == peBefore, "PE must remain unchanged");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesWhenReiatsuInsufficient(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);
        d.getResources().setCurrentReiatsu(5.0F); // < 8.0F required

        Vec3 posBefore = p.position();
        float staminaBefore = d.getResources().getStamina();

        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Insufficient PE (< 8.0) must refuse Shunpo");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 5.0F, "PE must not be partially charged");
        h.assertTrue(d.getResources().getStamina() == staminaBefore, "Stamina must remain untouched");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "No cooldown applied");
        h.assertTrue(p.position().equals(posBefore), "Position must remain unchanged");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "No mastery awarded");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesWhenStaminaInsufficient(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);
        d.getResources().spendStamina(95.0F); // Leaves 5.0F (< 10.0F required), but not exhausted

        Vec3 posBefore = p.position();
        float peBefore = d.getResources().getCurrentReiatsu();

        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Insufficient stamina (< 10.0) must refuse Shunpo");
        h.assertTrue(d.getResources().getCurrentReiatsu() == peBefore, "PE must remain untouched");
        h.assertTrue(d.getResources().getStamina() == 5.0F, "Stamina must not be partially charged");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "No cooldown applied");
        h.assertTrue(p.position().equals(posBefore), "Position must remain unchanged");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesWhenGuardActiveOrBroken(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // 1. Active guard
        h.assertTrue(d.getGuard().request(1), "Guard request should succeed");
        h.assertTrue(d.getGuard().active(), "Guard should be active");
        boolean executedActive = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedActive, "Active guard must refuse Shunpo");

        // 2. Broken guard
        d.getGuard().absorb(1000.0F);
        h.assertTrue(d.getGuard().broken(), "Guard should be broken");
        boolean executedBroken = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedBroken, "Broken guard must refuse Shunpo");
        d.getGuard().release();

        // 3. Stance: Dodging
        d.getStatus().beginDodge(Vec3.ZERO, 1);
        h.assertTrue(d.getStatus().isDodging(), "Dodge should be active");
        boolean executedDodging = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedDodging, "Active dodge must refuse Shunpo");

        // 4. Stance: Action charging
        d.getStatus().setActionCharging(true);
        h.assertTrue(d.getStatus().isActionCharging(), "Action charging should be active");
        boolean executedCharging = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedCharging, "Action charging must refuse Shunpo");
        d.getStatus().setActionCharging(false);

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesDeadSpectatorOrPassenger(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // 1. Dead player
        p.setHealth(0.0F);
        h.assertTrue(!p.isAlive(), "Player should be dead");
        Vec3 posDead = p.position();
        boolean executedDead = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedDead, "Dead player must refuse Shunpo");
        h.assertTrue(p.position().equals(posDead), "Dead position untouched");
        p.setHealth(20.0F);

        // 2. Spectator player
        p.setGameMode(GameType.SPECTATOR);
        h.assertTrue(p.isSpectator(), "Player should be spectator");
        boolean executedSpec = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedSpec, "Spectator player must refuse Shunpo");
        p.setGameMode(GameType.SURVIVAL);

        // 3. Passenger in vehicle
        var vehicle = new ArmorStand(h.getLevel(), p.getX(), p.getY(), p.getZ());
        h.getLevel().addFreshEntity(vehicle);
        p.startRiding(vehicle, true);
        h.assertTrue(p.isPassenger(), "Player should be passenger");
        boolean executedPassenger = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executedPassenger, "Passenger must refuse Shunpo");
        p.stopRiding();
        vehicle.discard();

        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "PE untouched");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Stamina untouched");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "Cooldown untouched");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoStopsAtFrontalWallWithoutClippingOrWastingResources(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Frontal stone wall directly in front at local z=3 (player is at local z=2.5)
        for (int x = 1; x <= 4; x++) {
            h.setBlock(new BlockPos(x, 2, 3), Blocks.STONE);
            h.setBlock(new BlockPos(x, 3, 3), Blocks.STONE);
        }

        Vec3 posBefore = p.position();
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Frontal wall must block Shunpo and return false");
        h.assertTrue(p.position().equals(posBefore), "Player must not move through wall");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "Zero PE charged on blocked step");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Zero Stamina charged on blocked step");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "No cooldown on blocked step");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "Zero mastery on blocked step");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoStopsAtMediumDistanceWallAndChargesProportionally(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Place wall across runway at local z=6 (runway stones at y=1, z=1..5)
        for (int x = 1; x <= 4; x++) {
            h.setBlock(new BlockPos(x, 2, 6), Blocks.STONE);
            h.setBlock(new BlockPos(x, 3, 6), Blocks.STONE);
        }

        double startZ = p.getZ();
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executed, "Shunpo should step safely up to the wall");
        double displaced = p.getZ() - startZ;
        h.assertTrue(displaced >= 2.0D && displaced <= 3.5D, "Displacement must stop before wall: got " + displaced);
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "Charged 8 PE");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "Charged 10 Stamina");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "Consumed 1 Shunpo charge and started recharge");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery awarded for displacement >= 2.0b");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesWhenBlockedByLowCeiling(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Low ceiling at y=3 along z=3..10 (runway at y=1, air at y=2 only -> 1 block headroom, player is 1.8b tall)
        for (int x = 1; x <= 4; x++) {
            for (int z = 3; z <= 10; z++) {
                h.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
            }
        }

        Vec3 posBefore = p.position();
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Low ceiling must prevent step and return false");
        h.assertTrue(p.position().equals(posBefore), "Position untouched");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "PE untouched");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Stamina untouched");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "Cooldown untouched");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoStopsAtChasmEdgeAndRefusesSuicideFall(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Remove floor at z=3..10 and downward so it's a chasm (air below)
        for (int x = 1; x <= 4; x++) {
            for (int z = 3; z <= 10; z++) {
                for (int y = -3; y <= 1; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }

        // Place player right at the edge: local z=2.5 (on stone at z=2, facing chasm at z=3)
        p.setPos(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        Vec3 posBefore = p.position();

        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!executed, "Shunpo must refuse to jump off edge into chasm");
        h.assertTrue(p.position().equals(posBefore), "Player position must stay safe at ledge");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "Zero PE charged");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Zero Stamina charged");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "No cooldown applied");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoSubTwoBlockDisplacementAwardsZeroMastery(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Place wall at z=4 (player is at local z=2.5, step reaches z=3.5 -> 1.0b displacement)
        for (int x = 1; x <= 4; x++) {
            h.setBlock(new BlockPos(x, 2, 4), Blocks.STONE);
            h.setBlock(new BlockPos(x, 3, 4), Blocks.STONE);
        }

        double startZ = p.getZ();
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executed, "Short step before wall executes");
        double displaced = p.getZ() - startZ;
        h.assertTrue(displaced >= 0.5D && displaced < 2.0D, "Displacement must be short (< 2.0b): " + displaced);
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "PE charged");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "Stamina charged");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "Consumed 1 Shunpo charge and started recharge");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "Mastery must NOT be awarded for short displacement (< 2.0b)");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoHonorsTransformedStatesWithoutIllicitBenefits(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // 1. Shikai active: costs and charges apply normally
        d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SHIKAI);
        boolean executedShikai = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executedShikai, "Shunpo should execute while Shikai is active");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "8 PE charged under Shikai");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "10 Stamina charged under Shikai");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "1 charge consumed under Shikai");
        h.assertTrue(ShunpoService.execute(p, d, -1, 0), "Second rapid Shunpo charge executes under Shikai");
        h.assertTrue(!ShunpoService.execute(p, d, 1, 0), "Shikai does not bypass charge exhaustion");
        d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);

        // Reset for Bankai test
        d.getStatus().clearCooldowns();
        d.getResources().setCurrentReiatsu(100.0F);
        d.getResources().fillStamina();
        p.setPos(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)));

        // 2. Bankai active: costs and charges apply normally
        d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_BANKAI);
        boolean executedBankai = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executedBankai, "Shunpo should execute while Bankai is active");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "8 PE charged under Bankai");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "10 Stamina charged under Bankai");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "1 charge consumed under Bankai");
        h.assertTrue(ShunpoService.execute(p, d, -1, 0), "Second rapid Shunpo charge executes under Bankai");
        h.assertTrue(!ShunpoService.execute(p, d, 1, 0), "Bankai does not bypass charge exhaustion");
        d.getCharacter().setActiveForm(Reference.GROUP_ZANPAKUTO, Reference.FORM_SEALED);

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoPersistenceAndRelogMaintainsMasteryAndClearsTransientCooldown(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executed, "Shunpo should execute");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "Charge consumed and recharge active");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery gained");

        // Serialize capability to NBT (save)
        CompoundTag tag = d.save();

        // Deserialize onto second player session (load/relog)
        var p2 = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "RelogTester"));
        var d2 = data(p2);
        d2.load(tag);

        h.assertTrue(d2.getSkills().getLevel("shunpo") == 1, "Skill level 1 preserved across relog");
        h.assertTrue(d2.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery 0.5% preserved across relog");
        h.assertTrue(d2.getStatus().getShunpoCooldownTicks() == 0, "Transient cooldown wiped on relog");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoCheatModeDisablesMasteryGain(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Enable Reiatsu cheat
        d.getResources().setCostsDisabled(true);

        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executed, "Shunpo should execute under cheat mode");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "Cheat mode must award zero mastery");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoDirectionalInputSanitizesMalformedInput(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Client sends malformed coordinates (100, -50)
        boolean executed = ShunpoService.execute(p, d, 100, -50);
        h.assertTrue(executed, "Malformed input should be sanitized to valid directional step");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "Charge consumed normally");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoTwoPlayersCoopStrictIsolation(GameTestHelper h) {
        prepareRunway(h);

        // Player A (Alice)
        var playerA = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Alice"));
        playerA.setPos(h.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        playerA.setYRot(0);
        playerA.setOnGround(true);
        var dataA = data(playerA);
        dataA.initializeShinigami();
        dataA.getSkills().registerOrUpdate("shunpo", 1);
        dataA.getSkills().setSkillLevel("shunpo", 1);
        dataA.getCharacter().setMastery("hoho", "shunpo", 0.0D);

        // Player B (Bob) - parallel position at x=1.5
        var playerB = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Bob"));
        playerB.setPos(h.absoluteVec(new Vec3(1.5, 2.0, 2.5)));
        playerB.setYRot(0);
        playerB.setOnGround(true);
        var dataB = data(playerB);
        dataB.initializeShinigami();
        dataB.getSkills().registerOrUpdate("shunpo", 1);
        dataB.getSkills().setSkillLevel("shunpo", 1);
        dataB.getCharacter().setMastery("hoho", "shunpo", 0.0D);

        Vec3 initialPosA = playerA.position();
        Vec3 initialPosB = playerB.position();

        // Step 1: Alice executes Shunpo
        boolean executedA = ShunpoService.execute(playerA, dataA, 1, 0);
        h.assertTrue(executedA, "Alice Shunpo must succeed");
        double displacedA = playerA.getZ() - initialPosA.z;
        h.assertTrue(displacedA >= 2.0D && displacedA <= 6.001D, "Alice displaced");
        h.assertTrue(dataA.getResources().getCurrentReiatsu() == 92.0F, "Alice charged 8 PE");
        h.assertTrue(dataA.getResources().getStamina() == 90.0F, "Alice charged 10 Stamina");
        h.assertTrue(dataA.getStatus().getShunpoCharges() == 1 && dataA.getStatus().getShunpoRechargeTicks() > 0, "Alice charge consumed");
        h.assertTrue(dataA.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Alice mastery +0.5%");

        // Verify Bob is 100% untouched
        h.assertTrue(playerB.position().equals(initialPosB), "Bob position must remain unchanged");
        h.assertTrue(dataB.getResources().getCurrentReiatsu() == 100.0F, "Bob PE untouched");
        h.assertTrue(dataB.getResources().getStamina() == 100.0F, "Bob Stamina untouched");
        h.assertTrue(dataB.getStatus().getShunpoCooldownTicks() == 0, "Bob cooldown untouched");
        h.assertTrue(dataB.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "Bob mastery untouched");

        // Step 2: Bob executes Shunpo
        boolean executedB = ShunpoService.execute(playerB, dataB, 1, 0);
        h.assertTrue(executedB, "Bob Shunpo must succeed");
        double displacedB = playerB.getZ() - initialPosB.z;
        h.assertTrue(displacedB >= 2.0D && displacedB <= 6.001D, "Bob displaced");
        h.assertTrue(dataB.getResources().getCurrentReiatsu() == 92.0F, "Bob charged 8 PE");
        h.assertTrue(dataB.getResources().getStamina() == 90.0F, "Bob charged 10 Stamina");
        h.assertTrue(dataB.getStatus().getShunpoCharges() == 1 && dataB.getStatus().getShunpoRechargeTicks() > 0, "Bob charge consumed");
        h.assertTrue(dataB.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Bob mastery +0.5%");

        // Verify Alice state was not polluted by Bob's execution
        h.assertTrue(dataA.getResources().getCurrentReiatsu() == 92.0F, "Alice PE remains 92");
        h.assertTrue(dataA.getResources().getStamina() == 90.0F, "Alice Stamina remains 90");
        h.assertTrue(dataA.getStatus().getShunpoCharges() == 1 && dataA.getStatus().getShunpoRechargeTicks() > 0, "Alice charge remains 1");
        h.assertTrue(dataA.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Alice mastery remains 0.5%");

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoC2SRepeatedDebounceAndMalformedBurstPrevention(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);
        long tick = h.getLevel().getGameTime();

        // 1. First packet at tick T passes debounce and executes
        h.assertTrue(d.getStatus().allowAction(tick), "First action must pass debounce filter");
        boolean firstExec = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(firstExec, "First Shunpo must succeed");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "8 PE charged");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "10 Stamina charged");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1, "1 charge remaining");

        // 2. Burst/duplicate packet within debounce window (tick + 1)
        boolean debounceAllowed = d.getStatus().allowAction(tick + 1);
        h.assertTrue(!debounceAllowed, "Burst packet at tick+1 must be rejected by 4-tick debounce window");

        // 3. Exhaust remaining charge, then service rejects 3rd attempt even if debounce bypassed
        d.getStatus().consumeShunpoCharge(80);
        Vec3 posAfterExhausted = p.position();
        boolean directBurstExec = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!directBurstExec, "Direct burst execution when out of charges must be rejected");
        h.assertTrue(p.position().equals(posAfterExhausted), "Position must not duplicate");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 92.0F, "PE must not be charged twice");
        h.assertTrue(d.getResources().getStamina() == 90.0F, "Stamina must not be charged twice");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery must not duplicate");

        // 4. Client sending out-of-range direction bytes (e.g. 127, -128)
        d.getStatus().clearCooldowns();
        d.getStatus().allowAction(tick + 10);
        boolean malformedExec = ShunpoService.execute(p, d, 127, -128);
        h.assertTrue(malformedExec, "Malformed coordinates must be safely clamped server-side");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1, "Charge consumed normally");

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRealDiskFilePersistenceAndLegacyMigration(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        // Execute Shunpo to establish non-trivial state
        boolean executed = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(executed, "Shunpo should execute");
        h.assertTrue(d.getStatus().getShunpoCharges() == 1 && d.getStatus().getShunpoRechargeTicks() > 0, "Charge consumed and recharge active");
        h.assertTrue(d.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery gained");

        // 1. Real disk persistence with disposable temporary file
        try {
            java.nio.file.Path tempFile = java.nio.file.Files.createTempFile("bleach_shunpo_test_", ".dat");
            try {
                // Write compressed NBT to disk
                CompoundTag saveTag = d.save();
                net.minecraft.nbt.NbtIo.writeCompressed(saveTag, tempFile.toFile());
                h.assertTrue(java.nio.file.Files.size(tempFile) > 0, "Saved disk file must not be empty");

                // Read back compressed NBT from disk into fresh player capability
                CompoundTag loadedTag = net.minecraft.nbt.NbtIo.readCompressed(tempFile.toFile());
                var p2 = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "DiskLoadedPlayer"));
                var d2 = data(p2);
                d2.load(loadedTag);

                h.assertTrue(d2.getSkills().getLevel("shunpo") == 1, "Skill level 1 loaded from disk");
                h.assertTrue(d2.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Mastery 0.5% loaded from disk");
                h.assertTrue(d2.getStatus().getShunpoCooldownTicks() == 0, "Transient cooldown wiped on disk reload");
            } finally {
                java.nio.file.Files.deleteIfExists(tempFile);
            }
        } catch (java.io.IOException e) {
            h.fail("Disk persistence test failed with IOException: " + e.getMessage());
        }

        // 2. Legacy save migration (Schema 8 / 9 without shunpo tag)
        var pLegacy = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "LegacyPlayer"));
        var dLegacy = data(pLegacy);
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putInt("schemaVersion", 8);
        dLegacy.load(legacyTag);

        h.assertTrue(dLegacy.getSkills().getLevel("shunpo") == 0, "Legacy save initializes with level 0");
        h.assertTrue(dLegacy.getCharacter().getMastery("hoho", "shunpo") == 0.0D, "Legacy save initializes with 0.0% mastery");
        h.assertTrue(dLegacy.getStatus().getShunpoCooldownTicks() == 0, "Legacy save has 0 cooldown");

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoRefusesNullPlayerAndUncreatedCharacterWithoutPartialCost(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);

        h.assertTrue(!ShunpoService.execute(null, d, 1, 0), "Absent/null player must be refused cleanly");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "PE untouched on null player");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Stamina untouched on null player");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "Cooldown untouched on null player");

        h.assertTrue(!ShunpoService.execute(p, null, 1, 0), "Null data must be refused cleanly");

        d.getStatus().setHasCreatedCharacter(false);
        Vec3 posBefore = p.position();
        boolean uncreatedExec = ShunpoService.execute(p, d, 1, 0);
        h.assertTrue(!uncreatedExec, "Uncreated character state must be refused");
        h.assertTrue(p.position().equals(posBefore), "Position untouched on uncreated state");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "PE untouched on uncreated state");
        h.assertTrue(d.getResources().getStamina() == 100.0F, "Stamina untouched on uncreated state");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "Cooldown untouched on uncreated state");
        h.assertTrue(!d.getStatus().isDodging() && !d.getStatus().isActionCharging(), "No stuck transient state on refusal");

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoUpgradesAltDodgeWhenLearnedAndFallsBackToDodgeWhenUnlearned(GameTestHelper h) {
        var p = shinigamiNovice(h);
        Vec3 start = p.position();
        var d = data(p);

        // 1. Without Shunpo learned: Alt (DodgeC2S) runs physical Dodge
        h.assertTrue(com.bleachmod.common.network.c2s.DodgeC2S.dispatch(p, d, 1, 0), "Unlearned Alt dash must fall back to DodgeService");
        h.assertTrue(d.getStatus().isDodging(), "Fallback must start physical dodge");
        h.assertTrue(d.getStatus().getShunpoCooldownTicks() == 0, "Fallback must not set Shunpo cooldown");
        h.assertTrue(d.getResources().getCurrentReiatsu() == 100.0F, "Fallback must not spend Reiatsu");

        // 2. With Shunpo learned: Alt (DodgeC2S) upgrades to ShunpoService
        var p2 = shinigamiPractitioner(h);
        Vec3 start2 = p2.position();
        var d2 = data(p2);

        h.assertTrue(com.bleachmod.common.network.c2s.DodgeC2S.dispatch(p2, d2, 1, 0), "Learned Alt dash must upgrade to ShunpoService");
        h.assertTrue(!d2.getStatus().isDodging(), "Upgraded Shunpo must not activate physical dodge");
        h.assertTrue(d2.getStatus().getShunpoCharges() == 1, "Shunpo charge must be consumed");
        h.assertTrue(Math.abs(p2.position().distanceTo(start2) - 6.0D) < 0.05D, "Upgraded Alt dash must teleport 6 blocks");
        h.assertTrue(Math.abs(d2.getResources().getCurrentReiatsu() - 92.0F) < 0.01F, "Shunpo must spend 8 PE");
        h.assertTrue(Math.abs(d2.getResources().getStamina() - 90.0F) < 0.01F, "Shunpo must spend 10 Stamina");
        h.assertTrue(d2.getCharacter().getMastery("hoho", "shunpo") == 0.5D, "Shunpo must award +0.5% Hoho mastery");

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoStepsUpOneBlockLedgeAndScalesDistanceWithHohoMastery(GameTestHelper h) {
        var p = shinigamiPractitioner(h);
        var d = data(p);
        for (int x = 1; x <= 4; x++) {
            for (int z = 1; z <= 12; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                if (z >= 5) {
                    h.setBlock(new BlockPos(x, 2, z), Blocks.STONE); // 1-block elevated ledge starting at z=5
                    h.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
                    h.setBlock(new BlockPos(x, 4, z), Blocks.AIR);
                }
            }
        }
        d.getCharacter().setMastery("hoho", "shunpo", 100.0D);
        double startY = p.getY();
        double startZ = p.getZ();

        h.assertTrue(ShunpoService.execute(p, d, 1, 0), "Shunpo must step up 1-block ledge cleanly");
        h.assertTrue(p.getY() >= startY + 0.9D, "Player Y must rise onto 1-block ledge");
        h.assertTrue(p.getZ() - startZ >= 7.5D, "100% Hoho mastery must extend range toward 8.0 blocks");
        h.assertTrue(d.getStatus().getShunpoRechargeTicks() == ShunpoService.MIN_RECHARGE_TICKS, "100% mastery must use 40t recharge");

        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoMentorRequiresThreeDodgesAndUnlocksViaYoruichiPost(GameTestHelper h) {
        var p = shinigamiNovice(h);
        var d = data(p);
        d.getResources().addTrainingPoints(100.0F);
        d.getResources().fillStamina();

        var yoruichi = com.bleachmod.registry.ModEntities.questNpcs().get("yoruichi").get().create(h.getLevel());
        h.assertTrue(yoruichi != null, "Yoruichi NPC entity type must exist");
        yoruichi.moveTo(p.getX() + 2.0D, p.getY(), p.getZ());
        h.getLevel().addFreshEntity(yoruichi);

        // Stationary post check
        yoruichi.travel(new Vec3(1.0D, 0.0D, 1.0D));
        h.assertTrue(yoruichi.getDeltaMovement().equals(Vec3.ZERO), "Mentor NPC must remain stationary at post");

        // Blocked before 3 dodges
        h.assertTrue(!com.bleachmod.common.ProgressionService.purchaseSkill(p, d, "shunpo", yoruichi.getId()),
                "Cannot learn Shunpo before 3 practiced dodges");

        // Perform 3 valid ground dodges
        for (int i = 0; i < 3; i++) {
            d.getResources().fillStamina();
            d.getStatus().stopDodge();
            d.getStatus().clearCooldowns();
            p.setOnGround(true);
            h.assertTrue(com.bleachmod.common.DodgeService.request(p, d, 1, 0), "Valid dodge #" + (i + 1) + " must succeed");
        }
        h.assertTrue(d.getStatus().getDodgePracticeCount() == 3, "Dodge practice count must reach 3");

        // Blocked without mentor or with wrong NPC
        h.assertTrue(!com.bleachmod.common.ProgressionService.purchaseSkill(p, d, "shunpo", -1),
                "Cannot purchase Shunpo without mentor NPC");

        // Unlocks via Yoruichi for 100 SP
        h.assertTrue(com.bleachmod.common.ProgressionService.purchaseSkill(p, d, "shunpo", yoruichi.getId()),
                "Yoruichi must teach Shunpo after 3 dodges and 100 SP");
        h.assertTrue(d.getSkills().getLevel("shunpo") == 1, "Shunpo skill must be unlocked");
        h.assertTrue(d.getResources().getTrainingPoints() == 0.0F, "100 SP must be consumed");

        // Immediate Alt-dodge dispatch now executes Shunpo
        d.getStatus().stopDodge();
        d.getResources().fillStamina();
        double startZ = p.getZ();
        h.assertTrue(com.bleachmod.common.network.c2s.DodgeC2S.dispatch(p, d, 1, 0),
                "Alt-dodge must immediately execute Shunpo after mentor purchase");
        h.assertTrue(p.getZ() - startZ >= 5.0D, "Shunpo displacement expected after mentor unlock");

        // A Yoruichi left behind keeps ticking in the persistent test world and blocks later tests' space.
        yoruichi.discard();
        h.succeed();
    }
}
