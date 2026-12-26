package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.MissionDifficulty;
import com.bleachmod.entity.StoryBossEntity;
import com.bleachmod.entity.StoryMenosEntity;
import com.bleachmod.entity.StoryShriekerEntity;
import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;

/**
 * M14-05E: story bosses ignore the world difficulty and follow the mission difficulty of their owner
 * (damage x0.6 / x1.4, boss health x1.3 on Hard, wind-up +30% / -15%). Normal must stay the exact pre-existing timing.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class MissionEnemyDifficultyGameTests {
    private static final String ARENA = "campaign_arena";
    private static final float PLAYER_HEALTH = 20F;

    // ---- fixtures ----------------------------------------------------------------------------------------------
    /** One boss and its (online, damageable) owner, with the observed first-damage tick. */
    private static final class Trial {
        FakePlayer owner;
        StoryBossEntity boss;
        Runnable unregister = () -> { };
        float baseMaxHealth;
        int hitTick = -1;

        float lost() { return PLAYER_HEALTH - owner.getHealth(); }
        void finish() { unregister.run(); boss.discard(); owner.discard(); }
    }

    /** A 20 HP player that can lose health, with no armor (FakePlayer is invulnerable by default). */
    private static FakePlayer damageablePlayer(GameTestHelper h, MissionDifficulty mission) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "MissionQA")) {
            @Override public boolean isInvulnerableTo(DamageSource source) {
                return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && isInvulnerable();
            }
        };
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, p, 0, "f_8921_"); // spawn invulnerability
        p.setNoGravity(true);
        PlayerData data = PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
        data.initializeShinigami();
        data.getPlayerQuestData().setMissionDifficulty(mission); // No progress: the attempt falls back to this choice.
        return p;
    }

    /** Makes {@code getPlayerList().getPlayer(uuid)} find the fake owner, as it would a connected player. */
    private static Runnable putOnline(GameTestHelper h, ServerPlayer player) {
        Map<UUID, ServerPlayer> byUuid = ObfuscationReflectionHelper.getPrivateValue(
                net.minecraft.server.players.PlayerList.class, h.getLevel().getServer().getPlayerList(), "f_11197_");
        if (byUuid == null) throw new IllegalStateException("Player index not found");
        byUuid.put(player.getUUID(), player);
        return () -> byUuid.remove(player.getUUID());
    }

    /** A boss bound to a fresh owner standing {@code ownerDz} blocks in front of it, ready to attack. */
    private static <T extends StoryBossEntity> Trial trial(GameTestHelper h, EntityType<T> type, MissionDifficulty mission, int x, int z, double ownerDz) {
        var t = new Trial();
        t.owner = damageablePlayer(h, mission);
        t.unregister = putOnline(h, t.owner);
        T boss = type.create(h.getLevel());
        var pos = h.absolutePos(new BlockPos(x, 4, z));
        boss.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        GameTestStage.around(h, boss.position(), 24);
        boss.goalSelector.removeAllGoals(g -> true);
        boss.targetSelector.removeAllGoals(g -> true);
        boss.setNoGravity(true);
        boss.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, t.owner.getUUID());
        t.baseMaxHealth = boss.getMaxHealth();
        h.getLevel().addFreshEntity(boss);
        t.boss = boss;
        t.owner.setPos(boss.getX(), boss.getY(), boss.getZ() + ownerDz);
        h.getLevel().addFreshEntity(t.owner); // Area attacks (Menos stomp) query the level's entities; a bare FakePlayer is not in it.
        boss.setTarget(t.owner);
        return t;
    }

    /** Starts the attack and records the first delay (in ticks) at which the owner has lost health. */
    private static void watchHit(GameTestHelper h, Trial t, int attack, int ticks) {
        float before = t.owner.getHealth();
        h.assertTrue(t.boss.beginAttack(attack, t.owner), "Attack did not start");
        for (int i = 1; i <= ticks; i++) {
            int tick = i;
            h.runAfterDelay(i, () -> { if (t.hitTick < 0 && t.owner.getHealth() < before) t.hitTick = tick; });
        }
    }

    private static int expectedImpact(MissionDifficulty d, int impact) { return d.scaleWindup(impact); }

    private static void assertLoss(GameTestHelper h, Trial t, float expected) {
        h.assertTrue(Math.abs(t.lost() - expected) < .01F, "Expected to lose " + expected + " HP but lost " + t.lost());
    }

    // ---- world difficulty is irrelevant ------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 100, batch = "mission_enemy_difficulty")
    public static void theSameClawHurtsEquallyOnEasyAndHardWorlds(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Difficulty original = h.getLevel().getDifficulty();
        float[] lost = new float[2];
        Trial[] current = new Trial[1];
        var sequence = h.startSequence();
        for (int round = 0; round < 2; round++) {
            int index = round;
            Difficulty world = round == 0 ? Difficulty.EASY : Difficulty.HARD;
            sequence.thenExecute(() -> {
                server.setDifficulty(world, true);
                current[0] = trial(h, ModEntities.STORY_SHRIEKER.get(), MissionDifficulty.NORMAL, 4, 2, 2);
                h.assertTrue(current[0].boss.beginAttack(StoryShriekerEntity.CLAW, current[0].owner), "Claw did not start");
            }).thenIdle(StoryShriekerEntity.CLAW_IMPACT_TICK + 3).thenExecute(() -> {
                lost[index] = current[0].lost();
                current[0].finish();
                server.setDifficulty(original, true);
            });
        }
        sequence.thenExecute(() -> {
            server.setDifficulty(original, true);
            h.assertTrue(lost[0] > 0, "The claw did not hurt on an Easy world");
            h.assertTrue(lost[0] == lost[1], "World difficulty changed the mission hit: easy " + lost[0] + ", hard " + lost[1]);
            h.assertTrue(Math.abs(lost[0] - StoryShriekerEntity.CLAW_DAMAGE) < .01F, "Normal mission damage drifted from the base: " + lost[0]);
        }).thenSucceed();
    }

    // ---- mission difficulty of the owner -----------------------------------------------------------------------
    private static void mission(GameTestHelper h, MissionDifficulty d) {
        var t = trial(h, ModEntities.STORY_MENOS.get(), d, 8, 2, 3);
        int impact = StoryMenosEntity.STOMP_IMPACT_TICK;
        watchHit(h, t, StoryMenosEntity.STOMP, impact + 14);
        var warning = com.bleachmod.common.AreaWarnings.of(t.boss);
        h.assertTrue(warning != null && warning.fill() == expectedImpact(d, impact), "The warning does not end with the wind-up: " + warning);
        h.runAfterDelay(3, () -> {
            float expectedMax = (float) (t.baseMaxHealth * d.health());
            h.assertTrue(Math.abs(t.boss.getMaxHealth() - expectedMax) < .01F, "Boss max health " + t.boss.getMaxHealth() + " != " + expectedMax);
            h.assertTrue(t.boss.getHealth() == t.boss.getMaxHealth(), "Applying the health multiplier broke the health ratio");
        });
        h.runAfterDelay(impact + 16, () -> {
            int expected = expectedImpact(d, impact);
            h.assertTrue(t.hitTick >= expected && t.hitTick <= expected + 1,
                    d + " impact observed at " + t.hitTick + ", expected " + expected + " (+1)");
            assertLoss(h, t, StoryMenosEntity.STOMP_DAMAGE * d.damage());
            if (d == MissionDifficulty.NORMAL) h.assertTrue(expected == impact, "Normal must keep the original impact tick");
            t.finish();
            h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 120, batch = "mission_enemy_difficulty")
    public static void normalMissionKeepsTheOriginalImpactTickDamageAndHealth(GameTestHelper h) { mission(h, MissionDifficulty.NORMAL); }

    @GameTest(template = ARENA, timeoutTicks = 120, batch = "mission_enemy_difficulty")
    public static void easyMissionCutsDamageAndGivesMoreTimeToReadTheHit(GameTestHelper h) {
        h.assertTrue(expectedImpact(MissionDifficulty.EASY, StoryMenosEntity.STOMP_IMPACT_TICK) > StoryMenosEntity.STOMP_IMPACT_TICK, "Easy must be slower");
        mission(h, MissionDifficulty.EASY);
    }

    @GameTest(template = ARENA, timeoutTicks = 120, batch = "mission_enemy_difficulty")
    public static void hardMissionRaisesDamageAndBossHealthAndShortensTheWindup(GameTestHelper h) {
        h.assertTrue(expectedImpact(MissionDifficulty.HARD, StoryMenosEntity.STOMP_IMPACT_TICK) < StoryMenosEntity.STOMP_IMPACT_TICK, "Hard must be faster");
        mission(h, MissionDifficulty.HARD);
    }

    // ---- armor still counts ------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 60, batch = "mission_enemy_difficulty")
    public static void armorStillReducesTheMissionHit(GameTestHelper h) {
        var t = trial(h, ModEntities.STORY_SHRIEKER.get(), MissionDifficulty.NORMAL, 4, 2, 2);
        t.owner.getAttribute(Attributes.ARMOR).setBaseValue(10);
        h.assertTrue(t.owner.getArmorValue() >= 10, "Test armor was not applied");
        watchHit(h, t, StoryShriekerEntity.CLAW, StoryShriekerEntity.CLAW_IMPACT_TICK + 3);
        h.runAfterDelay(StoryShriekerEntity.CLAW_IMPACT_TICK + 4, () -> {
            float lost = t.lost();
            t.finish();
            h.assertTrue(lost > 0, "The armored owner took no damage at all");
            h.assertTrue(lost < StoryShriekerEntity.CLAW_DAMAGE - .5F, "Armor did not reduce the mission hit, lost " + lost);
            h.succeed();
        });
    }
}
