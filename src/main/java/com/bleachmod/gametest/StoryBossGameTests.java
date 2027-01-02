package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.*;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestEvents;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Timing, shape, ownership and quest-flow coverage for the four story bosses of the Karakura arc. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class StoryBossGameTests {
    private static final String ARENA = "campaign_arena";
    private static final String CHAD = RukiaOpeningQuest.CHAD_KEY, GRAND_FISHER = "shinigami_substitute:5",
            MENOS = "shinigami_substitute:7", RENJI = "shinigami_substitute:8";
    private static final float PLAYER_HEALTH = 20F, CEILING = .45F * PLAYER_HEALTH;
    /** 26/12: the Menos may pass it on purpose (stomp 10, cero 14 after its 2.5 s warning). */
    private static final float MENOS_CEILING = 14F;

    // ---- fixtures ----------------------------------------------------------------------------------------------
    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }
    private static FakePlayer player(GameTestHelper h, int completedThrough) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "BossQA"));
        data(p).initializeShinigami();
        for (int i = 1; i <= completedThrough; i++) data(p).getPlayerQuestData().completeQuest("shinigami_substitute:" + i);
        return p;
    }
    /** A player that can really lose health (FakePlayer is invulnerable by default). */
    private static FakePlayer damageablePlayer(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "BossHurtQA")) {
            @Override public boolean isInvulnerableTo(DamageSource source) {
                return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && isInvulnerable();
            }
        };
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, p, 0, "f_8921_"); // spawn invulnerability
        p.setNoGravity(true);
        data(p).initializeShinigami();
        return p;
    }
    /** A 20 HP, armourless, unscaled stand-in for a player that area attacks can find in the level's entity index. */
    private static net.minecraft.world.entity.npc.Villager playerLike(GameTestHelper h, StoryBossEntity boss, double dz) {
        var villager = EntityType.VILLAGER.create(h.getLevel());
        villager.setNoAi(true);
        villager.setNoGravity(true);
        villager.setPos(boss.getX(), boss.getY(), boss.getZ() + dz);
        h.getLevel().addFreshEntity(villager);
        h.assertTrue(villager.getMaxHealth() == PLAYER_HEALTH && villager.getArmorValue() == 0, "The stand-in is not a plain 20 HP target");
        return villager;
    }
    private static <T extends StoryBossEntity> T boss(GameTestHelper h, EntityType<T> type, int x, int y, int z) {
        T boss = type.create(h.getLevel());
        var pos = h.absolutePos(new BlockPos(x, y, z));
        boss.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        GameTestStage.around(h, boss.position(), 24);
        strip(boss);
        h.getLevel().addFreshEntity(boss);
        return boss;
    }
    private static void strip(StoryBossEntity boss) {
        boss.goalSelector.removeAllGoals(g -> true);
        boss.targetSelector.removeAllGoals(g -> true);
        boss.setNoGravity(true);
    }
    private static Husk victim(GameTestHelper h, StoryBossEntity boss, double dx, double dz) {
        Husk victim = EntityType.HUSK.create(h.getLevel());
        victim.setNoAi(true);
        victim.setNoGravity(true);
        victim.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); // Keeps the test geometry fixed.
        victim.setPos(boss.getX() + dx, boss.getY(), boss.getZ() + dz);
        h.getLevel().addFreshEntity(victim);
        return victim;
    }
    private static StoryRenjiEntity phaseTwoRenji(GameTestHelper h, int x, int y, int z) {
        var renji = ModEntities.STORY_RENJI_KARAKURA.get().create(h.getLevel());
        var tag = renji.saveWithoutId(new CompoundTag());
        tag.putInt("StoryBossPhase", 2);
        renji.load(tag);
        var pos = h.absolutePos(new BlockPos(x, y, z));
        renji.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        GameTestStage.around(h, renji.position(), 24);
        strip(renji);
        h.getLevel().addFreshEntity(renji);
        h.assertTrue(renji.getPhase() == 2, "Saved phase 2 was not restored");
        return renji;
    }

    // ---- shared scenarios --------------------------------------------------------------------------------------
    /** (a) Damage lands on the impact tick only, and the attack cannot be repeated during its cooldown. */
    private static void impactOnlyThenCooldown(GameTestHelper h, StoryBossEntity boss, LivingEntity victim, int attack,
                                               int impact, int total, Runnable cleanup) {
        float before = victim.getHealth();
        h.assertTrue(boss.beginAttack(attack, victim) && boss.isAttacking() && boss.getAttackId() == attack, "Attack did not start");
        h.runAfterDelay(1, () -> h.assertTrue(victim.getHealth() == before, "Damaged right after the start"));
        h.runAfterDelay(impact - 1, () -> h.assertTrue(victim.getHealth() == before, "Damaged before the impact tick"));
        h.runAfterDelay(impact + 1, () -> h.assertTrue(victim.getHealth() < before, "No damage at the impact tick"));
        h.runAfterDelay(total + 1, () -> {
            h.assertTrue(!boss.isAttacking() && boss.getCooldown(attack) > 0, "Attack did not finish into its cooldown");
            h.assertTrue(!boss.beginAttack(attack, victim) && !boss.isAttacking(), "The cooldown allowed a repeat");
            cleanup.run();
            h.succeed();
        });
    }
    /** (b) A target that leaves before the impact tick is untouched, and cancelling restores idle. */
    private static void leavesBeforeImpact(GameTestHelper h, StoryBossEntity boss, LivingEntity victim, int attack, int impact, Runnable cleanup) {
        float before = victim.getHealth();
        h.assertTrue(boss.beginAttack(attack, victim), "Attack did not start");
        victim.setPos(victim.getX() + 10, victim.getY(), victim.getZ()); // Outside every reach, still inside this test's own arena.
        h.runAfterDelay(impact + 2, () -> {
            h.assertTrue(victim.getHealth() == before, "A target out of reach still took damage");
            boss.cancelAttack();
            h.assertTrue(!boss.isAttacking() && boss.getAttackTick() == 0, "Cancel did not restore idle");
            cleanup.run();
            h.succeed();
        });
    }
    private static Runnable discard(net.minecraft.world.entity.Entity... entities) {
        return () -> { for (var e : entities) e.discard(); };
    }

    // ---- Shrieker ----------------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 80)
    public static void shriekerClawHitsOnlyAtImpactAndCannotRepeatDuringCooldown(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_SHRIEKER.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 2);
        impactOnlyThenCooldown(h, boss, victim, StoryShriekerEntity.CLAW, StoryShriekerEntity.CLAW_IMPACT_TICK,
                StoryShriekerEntity.CLAW_TOTAL_TICKS, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void shriekerClawMissesWhenTheTargetLeavesAndCancelRestoresIdle(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_SHRIEKER.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 2);
        leavesBeforeImpact(h, boss, victim, StoryShriekerEntity.CLAW, StoryShriekerEntity.CLAW_IMPACT_TICK, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void shriekerBombsHitOnlyInsideTheRadiusAndOnlyAtDetonation(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_SHRIEKER.get(), 2, 4, 2);
        var inside = victim(h, boss, 0, 6);   // Stands where the first bomb locks.
        var outside = victim(h, boss, 12, 6); // Far beyond every scatter point plus the radius.
        float insideBefore = inside.getHealth(), outsideBefore = outside.getHealth();
        h.assertTrue(boss.beginAttack(StoryShriekerEntity.LEECH_BOMBS, inside), "Bombs did not start");
        h.runAfterDelay(StoryShriekerEntity.BOMB_LOCK_TICK + 4, () -> h.assertTrue(inside.getHealth() == insideBefore, "Locked bombs hurt before detonating"));
        h.runAfterDelay(StoryShriekerEntity.BOMB_DETONATE_TICK - 1, () -> h.assertTrue(inside.getHealth() == insideBefore, "Bombs detonated early"));
        h.runAfterDelay(StoryShriekerEntity.BOMB_DETONATE_TICK + 1, () -> {
            float lost = insideBefore - inside.getHealth();
            h.assertTrue(lost > 0 && lost <= StoryShriekerEntity.BOMB_DAMAGE + .01F, "Overlapping bombs did not hit exactly once, lost " + lost);
            h.assertTrue(outside.getHealth() == outsideBefore, "A bomb hurt someone outside its radius");
        });
        h.runAfterDelay(StoryShriekerEntity.BOMB_TOTAL_TICKS + 1, () -> {
            h.assertTrue(!boss.isAttacking() && !boss.beginAttack(StoryShriekerEntity.LEECH_BOMBS, inside), "Bombs repeated during the cooldown");
            boss.discard(); inside.discard(); outside.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 80)
    public static void shriekerShriekPushesSlowsAndHitsOnlyInsideTheRadius(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_SHRIEKER.get(), 4, 4, 2);
        var near = victim(h, boss, 0, 3);
        var far = victim(h, boss, 0, 8);
        float nearBefore = near.getHealth(), farBefore = far.getHealth();
        h.assertTrue(boss.beginAttack(StoryShriekerEntity.SHRIEK, near), "Shriek did not start");
        h.runAfterDelay(StoryShriekerEntity.SHRIEK_IMPACT_TICK - 1, () -> h.assertTrue(near.getHealth() == nearBefore, "Shriek hurt early"));
        h.runAfterDelay(StoryShriekerEntity.SHRIEK_IMPACT_TICK + 1, () -> {
            h.assertTrue(near.getHealth() < nearBefore && near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Shriek missed a target inside the radius");
            h.assertTrue(far.getHealth() == farBefore, "Shriek hurt a target outside the radius");
            boss.discard(); near.discard(); far.discard(); h.succeed();
        });
    }

    // ---- Grand Fisher ------------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 90)
    public static void grandFisherSweepHitsOnlyAtImpactInsideTheFrontalCone(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 4, 4, 2);
        var front = victim(h, boss, 0, 3);
        var behind = victim(h, boss, 0, -3);
        float behindBefore = behind.getHealth();
        impactOnlyThenCooldown(h, boss, front, StoryGrandFisherEntity.SWEEP, StoryGrandFisherEntity.SWEEP_IMPACT_TICK,
                StoryGrandFisherEntity.SWEEP_TOTAL_TICKS, () -> {
                    h.assertTrue(behind.getHealth() == behindBefore, "The sweep hurt a target behind the boss");
                    boss.discard(); front.discard(); behind.discard();
                });
    }

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void grandFisherSweepMissesWhenTheTargetLeavesAndCancelRestoresIdle(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 3);
        leavesBeforeImpact(h, boss, victim, StoryGrandFisherEntity.SWEEP, StoryGrandFisherEntity.SWEEP_IMPACT_TICK, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void grandFisherChargeHitsTheTargetOnceOnContact(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 4, 4, 0);
        var victim = victim(h, boss, 0, 7);
        float before = victim.getHealth();
        double startZ = boss.getZ();
        h.assertTrue(boss.beginAttack(StoryGrandFisherEntity.CHARGE, victim), "Charge did not start");
        h.runAfterDelay(StoryGrandFisherEntity.CHARGE_WINDUP_TICKS - 1, () -> h.assertTrue(victim.getHealth() == before
                && boss.getZ() < victim.getZ() - 6, "The boss dashed or hit during the wind-up"));
        h.runAfterDelay(StoryGrandFisherEntity.CHARGE_TOTAL_TICKS + 1, () -> {
            float lost = before - victim.getHealth();
            h.assertTrue(lost > 0 && lost <= StoryGrandFisherEntity.CHARGE_DAMAGE + .01F, "Charge did not hit exactly once, lost " + lost);
            h.assertTrue(boss.getZ() > startZ + 3, "The boss never travelled during the dash");
            boss.discard(); victim.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 140)
    public static void grandFisherLureSnapPullsAndDamagesTheOwner(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 8, 4, 0);
        var owner = damageablePlayer(h);
        owner.setPos(boss.getX(), boss.getY(), boss.getZ() + 6);
        boss.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, owner.getUUID());
        boss.setTarget(owner);
        double before = Math.hypot(owner.getX() - boss.getX(), owner.getZ() - boss.getZ());
        h.assertTrue(boss.beginAttack(StoryGrandFisherEntity.LURE, owner), "Lure did not start");
        h.runAfterDelay(StoryGrandFisherEntity.LURE_SPAWN_TICK + 2, () -> {
            var lure = boss.getLure();
            h.assertTrue(lure != null && lure.distanceTo(boss) > 5.5 && lure.distanceTo(boss) < 6.5, "Lure did not appear about six blocks away");
            h.assertTrue(lure.getPersistentData().hasUUID(Reference.TAG_QUEST_OWNER), "Lure did not copy the quest tags");
        });
        h.runAfterDelay(StoryGrandFisherEntity.LURE_SPAWN_TICK + GrandFisherLureEntity.SNAP_AGE - 2, () ->
                h.assertTrue(owner.getHealth() == PLAYER_HEALTH && boss.getLure() != null, "The lure snapped before its age"));
        h.runAfterDelay(StoryGrandFisherEntity.LURE_SPAWN_TICK + GrandFisherLureEntity.SNAP_AGE + 5, () -> {
            double after = Math.hypot(owner.getX() - boss.getX(), owner.getZ() - boss.getZ());
            float lost = PLAYER_HEALTH - owner.getHealth();
            h.assertTrue(lost > 0 && lost <= StoryGrandFisherEntity.LURE_DAMAGE + .01F, "The snap did not damage the owner once, lost " + lost);
            h.assertTrue(before - after >= StoryGrandFisherEntity.LURE_PULL_BLOCKS - .05, "The snap did not pull the owner three blocks, moved " + (before - after));
            h.assertTrue(owner.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && boss.getLure() == null && !boss.isStunned(), "Snap left the wrong state behind");
            boss.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 160)
    public static void grandFisherLureStunsTheBossWhenTheOwnerStrikesItFirst(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 8, 4, 0);
        var owner = damageablePlayer(h);
        var other = damageablePlayer(h);
        owner.setPos(boss.getX(), boss.getY(), boss.getZ() + 6);
        boss.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, owner.getUUID());
        boss.setTarget(owner);
        h.assertTrue(boss.beginAttack(StoryGrandFisherEntity.LURE, owner), "Lure did not start");
        h.runAfterDelay(StoryGrandFisherEntity.LURE_SPAWN_TICK + 3, () -> {
            var lure = boss.getLure();
            h.assertTrue(lure != null, "No lure to strike");
            lure.hurt(h.getLevel().damageSources().playerAttack(other), 5);
            lure.hurt(h.getLevel().damageSources().generic(), 5);
            lure.hurt(h.getLevel().damageSources().explosion(null, null), 5);
            h.assertTrue(!lure.isRemoved() && !boss.isStunned(), "A non-owner or the environment disturbed the lure");
            lure.hurt(h.getLevel().damageSources().playerAttack(owner), 1);
            h.assertTrue(lure.isRemoved() && boss.getLure() == null, "The owner's strike did not remove the lure");
            h.assertTrue(boss.isStunned() && boss.getStunTicks() == StoryGrandFisherEntity.STUN_TICKS && !boss.isAttacking(),
                    "The owner's strike did not stun the boss");
            var husk = victim(h, boss, 0, 2);
            h.assertTrue(!boss.beginAttack(StoryGrandFisherEntity.SWEEP, husk), "A stunned boss attacked");
            husk.discard();
        });
        h.runAfterDelay(StoryGrandFisherEntity.LURE_SPAWN_TICK + 3 + StoryGrandFisherEntity.STUN_TICKS + 3, () -> {
            h.assertTrue(!boss.isStunned(), "The stun never ended");
            boss.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void grandFisherLureVanishesWithItsBossAndOnlyOneExists(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 8, 4, 0);
        var owner = damageablePlayer(h);
        owner.setPos(boss.getX(), boss.getY(), boss.getZ() + 6);
        boss.setTarget(owner);
        h.assertTrue(boss.beginAttack(StoryGrandFisherEntity.LURE, owner), "Lure did not start");
        h.runAfterDelay(StoryGrandFisherEntity.LURE_SPAWN_TICK + 3, () -> {
            var lure = boss.getLure();
            h.assertTrue(lure != null, "No lure appeared");
            boss.cancelAttack();
            h.assertTrue(!boss.beginAttack(StoryGrandFisherEntity.LURE, owner), "A second lure was allowed while one lives");
            boss.hurt(h.getLevel().damageSources().generic(), 100000);
            h.assertTrue(lure.isRemoved(), "The lure outlived its dead boss");
            boss.discard(); h.succeed();
        });
    }

    // ---- Menos Grande ------------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 110)
    public static void menosStompHitsOnlyAtImpactInsideTheStompCircle(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 8, 4, 2);
        var front = victim(h, boss, 0, 3);
        var behind = victim(h, boss, 0, -3);
        float behindBefore = behind.getHealth();
        impactOnlyThenCooldown(h, boss, front, StoryMenosEntity.STOMP, StoryMenosEntity.STOMP_IMPACT_TICK,
                StoryMenosEntity.STOMP_TOTAL_TICKS, () -> {
                    h.assertTrue(behind.getHealth() == behindBefore, "The stomp reached a target outside its circle");
                    boss.discard(); front.discard(); behind.discard();
                });
    }

    @GameTest(template = ARENA, timeoutTicks = 80)
    public static void menosStompMissesWhenTheTargetLeavesAndCancelRestoresIdle(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 3);
        leavesBeforeImpact(h, boss, victim, StoryMenosEntity.STOMP, StoryMenosEntity.STOMP_IMPACT_TICK, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 160)
    public static void menosCeroHitsAStationaryTargetOnlyAtTickFifty(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 8, 4, 0);
        var victim = victim(h, boss, 0, 8);
        impactOnlyThenCooldown(h, boss, victim, StoryMenosEntity.CERO, StoryMenosEntity.CERO_FIRE_TICK,
                StoryMenosEntity.CERO_TOTAL_TICKS, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 160)
    public static void menosCeroTracksUntilTheLockAndThenMissesASidestep(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 8, 4, 0);
        var victim = victim(h, boss, 0, 8);
        float before = victim.getHealth();
        Vec3[] locked = new Vec3[1];
        h.assertTrue(boss.beginAttack(StoryMenosEntity.CERO, victim), "Cero did not start");
        h.runAfterDelay(StoryMenosEntity.CERO_LOCK_TICK + 2, () -> {
            victim.setPos(victim.getX() + 5, victim.getY(), victim.getZ());
            locked[0] = boss.getCeroDirection();
        });
        h.runAfterDelay(StoryMenosEntity.CERO_FIRE_TICK - 1, () -> {
            Vec3 toward = victim.position().add(0, victim.getBbHeight() / 2, 0).subtract(boss.getEyePosition()).normalize();
            h.assertTrue(boss.getCeroDirection().distanceTo(locked[0]) < 1.0E-6 && boss.getCeroDirection().dot(toward) < .97,
                    "The aim kept tracking after the lock");
        });
        h.runAfterDelay(StoryMenosEntity.CERO_FIRE_TICK + 2, () -> {
            h.assertTrue(victim.getHealth() == before, "The beam hit a target that sidestepped after the lock");
            boss.discard(); victim.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 160)
    public static void menosCeroFollowsATargetThatMovesBeforeTheLock(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 8, 4, 0);
        var victim = victim(h, boss, 0, 8);
        float before = victim.getHealth();
        h.assertTrue(boss.beginAttack(StoryMenosEntity.CERO, victim), "Cero did not start");
        h.runAfterDelay(10, () -> victim.setPos(victim.getX() + 5, victim.getY(), victim.getZ()));
        h.runAfterDelay(StoryMenosEntity.CERO_FIRE_TICK + 2, () -> {
            h.assertTrue(victim.getHealth() < before, "The aim did not track a target moving before the lock");
            boss.discard(); victim.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 140)
    public static void menosInhalePullsAndOnlyDamagesNearTargetsOnTheTick(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 8, 4, 0);
        var near = victim(h, boss, 0, 2.6);
        var far = victim(h, boss, 0, 9);
        Husk drifter = EntityType.HUSK.create(h.getLevel()); // Keeps its AI switched on so that motion is simulated; no goals.
        drifter.goalSelector.removeAllGoals(g -> true);
        drifter.targetSelector.removeAllGoals(g -> true);
        drifter.setNoGravity(true);
        drifter.setPos(boss.getX() + 4, boss.getY(), boss.getZ() + 6);
        h.getLevel().addFreshEntity(drifter);
        float nearBefore = near.getHealth(), farBefore = far.getHealth();
        double drifterX = drifter.getX();
        h.assertTrue(boss.beginAttack(StoryMenosEntity.INHALE, near), "Inhale did not start");
        h.runAfterDelay(StoryMenosEntity.INHALE_WINDUP_TICKS - 2, () -> h.assertTrue(drifter.getX() == drifterX, "Inhale pulled during its wind-up"));
        h.runAfterDelay(StoryMenosEntity.INHALE_WINDUP_TICKS + 5, () -> {
            h.assertTrue(near.getHealth() == nearBefore, "Inhale hurt before its first damage tick");
            h.assertTrue(drifter.getX() < drifterX - .3, "Inhale did not pull a living target toward the boss");
        });
        h.runAfterDelay(StoryMenosEntity.INHALE_TOTAL_TICKS + 1, () -> {
            float lost = nearBefore - near.getHealth();
            h.assertTrue(lost > 0 && lost <= 4 * StoryMenosEntity.INHALE_DAMAGE + .01F, "Inhale damage was not 1 per ten ticks, lost " + lost);
            h.assertTrue(far.getHealth() == farBefore, "Inhale hurt a target beyond the damage radius");
            boss.discard(); near.discard(); far.discard(); drifter.discard(); h.succeed();
        });
    }

    // ---- Renji -------------------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 80)
    public static void renjiComboHitsAtBothAuthoredTicks(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 2);
        float before = victim.getHealth();
        float[] first = new float[1];
        h.assertTrue(boss.beginAttack(StoryRenjiEntity.COMBO, victim), "Combo did not start");
        h.runAfterDelay(StoryRenjiEntity.COMBO_FIRST_HIT_TICK - 1, () -> h.assertTrue(victim.getHealth() == before, "Combo hit early"));
        h.runAfterDelay(StoryRenjiEntity.COMBO_FIRST_HIT_TICK + 2, () -> {
            first[0] = before - victim.getHealth();
            h.assertTrue(first[0] > 0 && first[0] <= StoryRenjiEntity.COMBO_DAMAGE + .01F, "First combo hit missing or too strong: " + first[0]);
            h.assertTrue(boss.getCooldown(StoryRenjiEntity.COMBO) >= 0 && !boss.beginAttack(StoryRenjiEntity.COMBO, victim), "A combo restarted mid-attack");
        });
        h.runAfterDelay(StoryRenjiEntity.COMBO_SECOND_HIT_TICK - 1, () -> h.assertTrue(before - victim.getHealth() == first[0], "Second hit landed early"));
        h.runAfterDelay(StoryRenjiEntity.COMBO_SECOND_HIT_TICK + 2, () -> h.assertTrue(before - victim.getHealth() > first[0] + 3, "Second combo hit missing"));
        h.runAfterDelay(StoryRenjiEntity.COMBO_TOTAL_TICKS + 1, () -> {
            h.assertTrue(!boss.isAttacking(), "The combo never ended");
            boss.discard(); victim.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void renjiComboMissesWhenTheTargetLeavesAndCancelRestoresIdle(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 2);
        leavesBeforeImpact(h, boss, victim, StoryRenjiEntity.COMBO, StoryRenjiEntity.COMBO_FIRST_HIT_TICK, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void renjiShunpoTeleportsNextToTheTargetWithoutDamage(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 2, 4, 0);
        var victim = victim(h, boss, 0, 12);
        var close = victim(h, boss, 0, 3);
        float before = victim.getHealth();
        h.assertTrue(!boss.beginAttack(StoryRenjiEntity.SHUNPO, close), "Shunpo started against a close target");
        double startZ = boss.getZ();
        h.assertTrue(boss.beginAttack(StoryRenjiEntity.SHUNPO, victim), "Shunpo did not start");
        h.runAfterDelay(StoryRenjiEntity.SHUNPO_TELEPORT_TICK - 2, () -> h.assertTrue(boss.getZ() == startZ, "Renji moved before the teleport tick"));
        h.runAfterDelay(StoryRenjiEntity.SHUNPO_TELEPORT_TICK + 2, () -> {
            double gap = Math.hypot(victim.getX() - boss.getX(), victim.getZ() - boss.getZ());
            h.assertTrue(Math.abs(gap - StoryRenjiEntity.SHUNPO_ARRIVAL_DISTANCE) < .1, "Shunpo did not arrive two blocks away: " + gap);
            h.assertTrue(victim.getHealth() == before, "Shunpo dealt damage");
        });
        h.runAfterDelay(StoryRenjiEntity.SHUNPO_TOTAL_TICKS + 1, () -> {
            h.assertTrue(!boss.isAttacking() && boss.getCooldown(StoryRenjiEntity.SHUNPO) > 0, "Shunpo did not end into its cooldown");
            boss.discard(); victim.discard(); close.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void renjiReleasesAtSixtyPercentAfterThirtyTicksAndThePhaseSurvivesSaveLoad(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 4, 4, 2);
        var target = damageablePlayer(h);
        target.setPos(boss.getX(), boss.getY(), boss.getZ() + 2);
        boss.setTarget(target);
        h.assertTrue(boss.getPhase() == 1 && boss.getMainHandItem().is(com.bleachmod.init.ModItems.ASAUCHI.get()), "Renji did not start sealed with a sword");
        h.assertTrue(boss.beginAttack(StoryRenjiEntity.COMBO, target), "Combo did not start");
        boss.setHealth(boss.getMaxHealth() * .59F);
        h.runAfterDelay(3, () -> {
            h.assertTrue(boss.isReleasing() && boss.getPhase() == 1 && !boss.isAttacking(), "The release did not cancel the attack");
            h.assertTrue(!boss.beginAttack(StoryRenjiEntity.COMBO, target), "Renji attacked while releasing");
            h.assertTrue(boss.hurt(h.getLevel().damageSources().generic(), 1), "Renji was invulnerable while releasing");
        });
        h.runAfterDelay(StoryRenjiEntity.RELEASE_TICKS - 6, () -> h.assertTrue(boss.getPhase() == 1 && boss.isReleasing(), "Phase 2 began before the release ended"));
        h.runAfterDelay(StoryRenjiEntity.RELEASE_TICKS + 5, () -> {
            h.assertTrue(boss.getPhase() == 2 && !boss.isReleasing(), "Renji did not reach phase 2 after the release");
            var tag = boss.saveWithoutId(new CompoundTag());
            var loaded = ModEntities.STORY_RENJI_KARAKURA.get().create(h.getLevel());
            loaded.load(tag);
            h.assertTrue(loaded.getPhase() == 2 && !loaded.isAttacking() && !loaded.isReleasing(), "Phase 2 did not survive save and load");
            var fresh = ModEntities.STORY_RENJI_KARAKURA.get().create(h.getLevel());
            h.assertTrue(fresh.getPhase() == 1 && fresh.getHealth() == fresh.getMaxHealth(), "A fresh Renji did not start sealed at full health");
            h.assertTrue(!boss.beginAttack(StoryRenjiEntity.COMBO, target) && !boss.beginAttack(StoryRenjiEntity.SHUNPO, target),
                    "A phase 1 attack ran in phase 2");
            boss.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void renjiWhipHitsAlongTheLineOnlyAtImpact(GameTestHelper h) {
        var boss = phaseTwoRenji(h, 4, 4, 2);
        var inLine = victim(h, boss, 0, 6);
        var offLine = victim(h, boss, 3, 6);
        float offBefore = offLine.getHealth();
        impactOnlyThenCooldown(h, boss, inLine, StoryRenjiEntity.WHIP, StoryRenjiEntity.WHIP_IMPACT_TICK,
                StoryRenjiEntity.WHIP_TOTAL_TICKS, () -> {
                    h.assertTrue(offLine.getHealth() == offBefore, "The whip hurt a target outside its width");
                    boss.discard(); inLine.discard(); offLine.discard();
                });
    }

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void renjiWhipMissesWhenTheTargetLeavesAndCancelRestoresIdle(GameTestHelper h) {
        var boss = phaseTwoRenji(h, 4, 4, 2);
        var victim = victim(h, boss, 0, 6);
        leavesBeforeImpact(h, boss, victim, StoryRenjiEntity.WHIP, StoryRenjiEntity.WHIP_IMPACT_TICK, discard(boss, victim));
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void renjiSweepHitsOnlyTheFrontHalfAtImpact(GameTestHelper h) {
        var boss = phaseTwoRenji(h, 4, 4, 2);
        var front = victim(h, boss, 0, 4);
        var behind = victim(h, boss, 0, -4);
        float behindBefore = behind.getHealth();
        impactOnlyThenCooldown(h, boss, front, StoryRenjiEntity.SWEEP, StoryRenjiEntity.SWEEP_IMPACT_TICK,
                StoryRenjiEntity.SWEEP_TOTAL_TICKS, () -> {
                    h.assertTrue(behind.getHealth() == behindBefore, "The sweep hurt a target behind Renji");
                    boss.discard(); front.discard(); behind.discard();
                });
    }

    // ---- shared rules ------------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void everyBossHitStaysUnderFortyFivePercentOfPlayerHealth(GameTestHelper h) {
        h.assertTrue(StoryShriekerEntity.maxSingleHitDamage() <= CEILING && StoryGrandFisherEntity.maxSingleHitDamage() <= CEILING
                && StoryMenosEntity.maxSingleHitDamage() <= MENOS_CEILING && StoryRenjiEntity.maxSingleHitDamage() <= CEILING,
                "A boss damage constant exceeds 45% of the base player health");
        float[] all = {StoryShriekerEntity.CLAW_DAMAGE, StoryShriekerEntity.BOMB_DAMAGE, StoryShriekerEntity.SHRIEK_DAMAGE,
                StoryGrandFisherEntity.SWEEP_DAMAGE, StoryGrandFisherEntity.CHARGE_DAMAGE, StoryGrandFisherEntity.LURE_DAMAGE,
                StoryMenosEntity.INHALE_DAMAGE,
                StoryRenjiEntity.COMBO_DAMAGE, StoryRenjiEntity.WHIP_DAMAGE, StoryRenjiEntity.SWEEP_DAMAGE};
        for (float damage : all) h.assertTrue(damage > 0 && damage <= CEILING, "Damage constant out of range: " + damage);
        h.assertTrue(StoryMenosEntity.STOMP_DAMAGE == 10 && StoryMenosEntity.CERO_DAMAGE == 14, "Menos damage changed");
        h.succeed();
    }

    /**
     * Strongest real hit of each boss on a fresh 20 HP target. Mob damage is only scaled by difficulty inside
     * Player.hurt, so the amount removed here is what a player takes at Normal difficulty (the harness runs on Easy).
     */
    private static void strongestHit(GameTestHelper h, StoryBossEntity boss, LivingEntity target, int attack, int waitTicks) {
        strongestHit(h, boss, target, attack, waitTicks, CEILING);
    }
    private static void strongestHit(GameTestHelper h, StoryBossEntity boss, LivingEntity target, int attack, int waitTicks, float ceiling) {
        boss.setTarget(target);
        h.assertTrue(target.getHealth() == PLAYER_HEALTH && boss.beginAttack(attack, target), "Strongest attack did not start");
        h.runAfterDelay(waitTicks, () -> {
            float lost = PLAYER_HEALTH - target.getHealth();
            h.assertTrue(lost > 0 && lost <= ceiling + .001F, "The strongest hit removed " + lost + " HP");
            boss.discard(); target.discard(); h.succeed();
        });
    }
    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void shriekerClawOnAPlayerStaysUnderTheCeiling(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_SHRIEKER.get(), 4, 4, 2);
        var p = playerLike(h, boss, 2);
        strongestHit(h, boss, p, StoryShriekerEntity.CLAW, StoryShriekerEntity.CLAW_IMPACT_TICK + 2);
    }
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void grandFisherChargeOnAPlayerStaysUnderTheCeiling(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 4, 4, 0);
        var p = playerLike(h, boss, 7);
        strongestHit(h, boss, p, StoryGrandFisherEntity.CHARGE, StoryGrandFisherEntity.CHARGE_TOTAL_TICKS);
    }
    @GameTest(template = ARENA, timeoutTicks = 120)
    public static void menosCeroOnAPlayerStaysUnderTheCeiling(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_MENOS.get(), 8, 4, 0);
        var p = playerLike(h, boss, 8);
        strongestHit(h, boss, p, StoryMenosEntity.CERO, StoryMenosEntity.CERO_FIRE_TICK + 2, MENOS_CEILING);
    }
    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void renjiWhipOnAPlayerStaysUnderTheCeiling(GameTestHelper h) {
        var boss = phaseTwoRenji(h, 4, 4, 2);
        var p = playerLike(h, boss, 6);
        strongestHit(h, boss, p, StoryRenjiEntity.WHIP, StoryRenjiEntity.WHIP_IMPACT_TICK + 2);
    }

    @GameTest(template = ARENA, timeoutTicks = 80)
    public static void retreatingBossesVanishQuicklyAndTheShriekerFallsOver(GameTestHelper h) {
        var shrieker = boss(h, ModEntities.STORY_SHRIEKER.get(), 2, 4, 2);
        var fisher = boss(h, ModEntities.STORY_GRAND_FISHER.get(), 6, 4, 2);
        var menos = boss(h, ModEntities.STORY_MENOS.get(), 10, 4, 2);
        var renji = boss(h, ModEntities.STORY_RENJI_KARAKURA.get(), 14, 4, 2);
        h.assertTrue(!shrieker.retreatsOnDefeat() && fisher.retreatsOnDefeat() && menos.retreatsOnDefeat() && renji.retreatsOnDefeat(),
                "Unexpected retreat flags");
        for (var boss : new StoryBossEntity[]{shrieker, fisher, menos, renji}) boss.hurt(h.getLevel().damageSources().generic(), 100000);
        h.runAfterDelay(StoryBossEntity.RETREAT_TICKS - 4, () -> h.assertTrue(!fisher.isRemoved() && !shrieker.isRemoved(), "Bodies vanished too early"));
        h.runAfterDelay(StoryBossEntity.RETREAT_TICKS + 4, () -> {
            h.assertTrue(fisher.isRemoved() && menos.isRemoved() && renji.isRemoved(), "A retreating boss body stayed behind");
            h.assertTrue(!shrieker.isRemoved(), "The Shrieker should keep its ordinary death");
            shrieker.discard(); h.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void savedStateIsClampedAndLoadsIdle(GameTestHelper h) {
        var boss = boss(h, ModEntities.STORY_SHRIEKER.get(), 4, 4, 2);
        var victim = victim(h, boss, 0, 2);
        boss.beginAttack(StoryShriekerEntity.CLAW, victim);
        var tag = boss.saveWithoutId(new CompoundTag());
        tag.putIntArray("StoryBossCooldowns", new int[]{0, 999999, -50});
        tag.putInt("StoryBossPhase", 77);
        var loaded = ModEntities.STORY_SHRIEKER.get().create(h.getLevel());
        loaded.load(tag);
        h.assertTrue(!loaded.isAttacking() && loaded.getCooldown(StoryShriekerEntity.CLAW) == StoryShriekerEntity.CLAW_COOLDOWN
                && loaded.getCooldown(StoryShriekerEntity.LEECH_BOMBS) == 0 && loaded.getPhase() == 1, "Loaded state was not clamped or idle");
        var renji = ModEntities.STORY_RENJI_KARAKURA.get().create(h.getLevel());
        var renjiTag = renji.saveWithoutId(new CompoundTag());
        renjiTag.putInt("StoryBossPhase", 77);
        renji.load(renjiTag);
        h.assertTrue(renji.getPhase() == 2, "Renji's saved phase was not clamped to the highest phase");
        boss.discard(); victim.discard(); h.succeed();
    }

    // ---- registration, catalog, headroom -----------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void storyBossesAreRegisteredAndNoCatalogMissionIsPending(GameTestHelper h) {
        record Expected(String id, float width, float height, float health) { }
        for (var e : new Expected[]{new Expected("story_shrieker", 1.6F, 3.2F, 200), new Expected("story_grand_fisher", 2.6F, 4.2F, 320),
                new Expected("story_menos", 3.2F, 9F, 420), new Expected("story_renji_karakura", .6F, 1.95F, 380),
                new Expected("story_grand_fisher_lure", .6F, 1.8F, 20)}) {
            var id = Reference.id(e.id());
            h.assertTrue(ForgeRegistries.ENTITY_TYPES.containsKey(id), "Not registered: " + id);
            var type = ForgeRegistries.ENTITY_TYPES.getValue(id);
            h.assertTrue(type.getWidth() == e.width() && type.getHeight() == e.height(), "Wrong size for " + id);
            h.assertTrue(DefaultAttributes.hasSupplier(type)
                    && DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getBaseValue(Attributes.MAX_HEALTH) == e.health(), "Wrong attributes for " + id);
        }
        for (String key : new String[]{CHAD, GRAND_FISHER, MENOS, RENJI})
            h.assertTrue(StoryQuestService.pendingReason(QuestRegistry.getQuest(key)) == null, key + " is still pending");
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void menosHeadroomNeedsNineFreeBlocksAcrossTheFootprint(GameTestHelper h) {
        var feet = h.absolutePos(new BlockPos(8, 3, 4));
        h.assertTrue(StoryMenosEntity.hasHeadroom(h.getLevel(), feet), "Open sky reported as no headroom");
        var ceiling = feet.offset(0, 5, 0);
        h.getLevel().setBlockAndUpdate(ceiling, Blocks.STONE.defaultBlockState());
        h.assertTrue(!StoryMenosEntity.hasHeadroom(h.getLevel(), feet), "A ceiling five blocks up was not detected");
        h.getLevel().setBlockAndUpdate(ceiling, Blocks.AIR.defaultBlockState());
        var edge = feet.offset(1, 8, 1); // Inside the 3.2-wide footprint, at the very top of the 9-block column.
        h.getLevel().setBlockAndUpdate(edge, Blocks.STONE.defaultBlockState());
        h.assertTrue(!StoryMenosEntity.hasHeadroom(h.getLevel(), feet), "A ceiling at the edge of the footprint was missed");
        h.getLevel().setBlockAndUpdate(edge, Blocks.AIR.defaultBlockState());
        h.assertTrue(StoryMenosEntity.hasHeadroom(h.getLevel(), feet), "Headroom did not return once the block was removed");
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void menosWithoutHeadroomNeverStartsAndStartsOnceThereIsClearance(GameTestHelper h) {
        var player = player(h, 6);
        var uryu = npc(h, ModEntities.NPC_URYUU.get(), "karakura_menos", 1);
        player.setPos(uryu.position());
        floor(h);
        Quest quest = QuestRegistry.getQuest(MENOS);
        var plates = ceilingOverEverySpawnCandidate(h, uryu.blockPosition());
        try {
            QuestService.startQuest(player, MENOS);
            var progress = data(player).getPlayerQuestData().getProgress(MENOS);
            CampaignMission.begin(player, quest, -1);
            h.assertTrue(progress != null && progress.getStatus() == QuestStatus.ACCEPTED && !progress.isEncounterStarted()
                    && progress.getObjectiveProgress(0) == 0, "A spawn without headroom started the encounter");
            h.assertTrue(menosOf(h, player) == null, "A Menos was created without nine blocks of headroom");
            plates.forEach(pos -> h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            plates.clear();
            CampaignMission.begin(player, quest, -1);
            var menos = menosOf(h, player);
            h.assertTrue(menos != null && progress.isEncounterStarted() && progress.getObjectiveProgress(0) == 1
                    && StoryMenosEntity.hasHeadroom(h.getLevel(), menos.blockPosition()), "Clearance did not allow the Menos to spawn");
        } finally {
            plates.forEach(pos -> h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            StoryQuestService.cleanup(player, MENOS);
            uryu.discard();
        }
        h.succeed();
    }
    private static StoryMenosEntity menosOf(GameTestHelper h, FakePlayer player) {
        for (var e : h.getLevel().getAllEntities()) if (e instanceof StoryMenosEntity m && m.isAlive()
                && m.getPersistentData().hasUUID(Reference.TAG_QUEST_OWNER)
                && player.getUUID().equals(m.getPersistentData().getUUID(Reference.TAG_QUEST_OWNER))) return m;
        return null;
    }
    /** Mirrors StoryQuestService.placeActor's search (rings of 6..20 around the anchor) with a plate above every candidate. */
    private static Set<BlockPos> ceilingOverEverySpawnCandidate(GameTestHelper h, BlockPos anchor) {
        Set<BlockPos> plates = new HashSet<>();
        for (int radius = 6; radius <= 20; radius += 2) for (int angle = 0; angle < 360; angle += 30) {
            int x = anchor.getX() + (int) Math.round(Math.cos(Math.toRadians(angle)) * radius);
            int z = anchor.getZ() + (int) Math.round(Math.sin(Math.toRadians(angle)) * radius);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                // Candidates stand at anchor.y-3..anchor.y+2, so a block at anchor.y+5 lies inside every nine-block column.
                var pos = new BlockPos(x + dx, anchor.getY() + 5, z + dz);
                if (h.getLevel().getBlockState(pos).isAir() && plates.add(pos)) h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
        }
        return plates;
    }

    // ---- real quest flows --------------------------------------------------------------------------------------
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void realShriekerQuestIsOwnedRetriesAndConcludesWithOneReward(GameTestHelper h) {
        var player = player(h, 2);
        var chad = npc(h, ModEntities.NPC_SADO_YASUTORA.get(), RukiaOpeningQuest.CHAD_CONTEXT, 1);
        player.setPos(chad.position());
        floor(h);
        Runnable start = () -> RukiaOpeningQuest.dialogue(player, chad, CHAD);
        Runnable reaccept = () -> { QuestService.startQuest(player, CHAD, chad); start.run(); }; // Death fails this mission; Chad offers it again.
        Runnable recover = () -> { RukiaOpeningQuest.recoverMissingEncounter(player); start.run(); };
        QuestService.startQuest(player, CHAD, chad);
        flow(h, player, CHAD, "shinigami_substitute:4", StoryShriekerEntity.class, start, reaccept, recover);
        chad.discard();
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void realGrandFisherQuestIsOwnedRetriesAndConcludesWithOneReward(GameTestHelper h) {
        var player = player(h, 4);
        var rukia = npc(h, ModEntities.NPC_RUKIA.get(), "karakura_cemiterio", 1);
        player.setPos(rukia.position());
        floor(h);
        Quest quest = QuestRegistry.getQuest(GRAND_FISHER);
        Runnable start = () -> CampaignMission.begin(player, quest, rukia.getId());
        Runnable recover = () -> {
            CampaignMission.recoverCombat(player, quest, data(player).getPlayerQuestData().getProgress(GRAND_FISHER));
            start.run();
        };
        QuestService.startQuest(player, GRAND_FISHER, rukia);
        flow(h, player, GRAND_FISHER, "shinigami_substitute:6", StoryGrandFisherEntity.class, start, start, recover);
        rukia.discard();
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void realMenosQuestIsOwnedRetriesAndConcludesWithOneReward(GameTestHelper h) {
        var player = player(h, 6);
        var uryu = npc(h, ModEntities.NPC_URYUU.get(), "karakura_menos", 1);
        player.setPos(uryu.position());
        floor(h);
        Quest quest = QuestRegistry.getQuest(MENOS);
        Runnable start = () -> CampaignMission.begin(player, quest, -1);
        Runnable recover = () -> {
            CampaignMission.recoverCombat(player, quest, data(player).getPlayerQuestData().getProgress(MENOS));
            start.run();
        };
        QuestService.startQuest(player, MENOS);
        flow(h, player, MENOS, RENJI, StoryMenosEntity.class, start, start, recover);
        uryu.discard();
        h.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void realRenjiQuestIsOwnedRetriesAndConcludesWithOneReward(GameTestHelper h) {
        var player = player(h, 7);
        var kon = npc(h, ModEntities.NPC_KON.get(), "karakura_prisao", 1);
        player.setPos(kon.position());
        floor(h);
        Quest quest = QuestRegistry.getQuest(RENJI);
        Runnable start = () -> CampaignMission.begin(player, quest, -1);
        Runnable recover = () -> {
            CampaignMission.recoverCombat(player, quest, data(player).getPlayerQuestData().getProgress(RENJI));
            start.run();
        };
        QuestService.startQuest(player, RENJI);
        flow(h, player, RENJI, "shinigami_substitute:9", StoryRenjiEntity.class, start, start, recover);
        kon.discard();
        h.succeed();
    }

    /**
     * start: begins the encounter. afterOwnerDeath: what the mission needs after the owner dies (campaign missions
     * restart by themselves; the Chad mission is failed and offered again). afterEnvironmentDeath: recovery then restart.
     */
    private static <T extends StoryBossEntity> void flow(GameTestHelper h, FakePlayer player, String key, String next, Class<T> type,
                                                         Runnable start, Runnable afterOwnerDeath, Runnable afterEnvironmentDeath) {
        var quests = data(player).getPlayerQuestData();
        start.run();
        var progress = quests.getProgress(key);
        T first = owned(h, player, type, key);
        var stranger = player(h, 0);
        stranger.setPos(first.position());
        h.assertTrue(!first.canTarget(stranger) && !first.beginAttack(1, stranger) && first.canTarget(player), "The boss targeted someone other than its owner");
        h.assertTrue(first.getPhase() == 1, "A new boss did not start in phase 1");
        if (first instanceof StoryRenjiEntity renji) {
            var tag = renji.saveWithoutId(new CompoundTag());
            tag.putInt("StoryBossPhase", 2);
            renji.load(tag);
            h.assertTrue(renji.getPhase() == 2, "Could not move the first Renji to phase 2");
        }
        first.setHealth(first.getMaxHealth() * .5F);
        QuestEvents.onEntityKill(new LivingDeathEvent(player, h.getLevel().damageSources().generic()));
        afterOwnerDeath.run();
        T second = owned(h, player, type, key);
        h.assertTrue(first.isRemoved() && second != first && second.getHealth() == second.getMaxHealth() && second.getPhase() == 1,
                "The retry did not bring a fresh boss at full health in phase 1");
        second.hurt(h.getLevel().damageSources().generic(), 100000);
        h.assertTrue(!quests.isCompleted(key) && progress.getStatus() == QuestStatus.ACCEPTED, "An environmental death completed the mission");
        afterEnvironmentDeath.run();
        T third = owned(h, player, type, key);
        h.assertTrue(third != second && third.getHealth() == third.getMaxHealth(), "Recovery did not bring a fresh boss");
        third.hurt(h.getLevel().damageSources().playerAttack(player), 100000);
        h.assertTrue(quests.isCompleted(key) && third.isRemoved(), "The owner's kill did not conclude the mission or the body stayed");
        float sp = data(player).getResources().getTrainingPoints();
        QuestService.claimReward(player, key, -1);
        float afterFirstClaim = data(player).getResources().getTrainingPoints();
        QuestService.claimReward(player, key, -1);
        h.assertTrue(afterFirstClaim > sp && data(player).getResources().getTrainingPoints() == afterFirstClaim, "The reward was not granted exactly once");
        QuestEvents.onEntityKill(new LivingDeathEvent(third, h.getLevel().damageSources().playerAttack(player)));
        h.assertTrue(quests.isCompleted(key) && data(player).getResources().getTrainingPoints() == afterFirstClaim, "A repeated kill event changed a finished mission");
        h.assertTrue(QuestAvailabilityChecker.isVisible(data(player), QuestRegistry.getQuest(next)), "Finishing the mission did not unlock " + next);
    }

    private static <T extends StoryBossEntity> T owned(GameTestHelper h, FakePlayer player, Class<T> type, String key) {
        for (var e : h.getLevel().getAllEntities()) {
            var tag = e.getPersistentData();
            if (type.isInstance(e) && ((LivingEntity) e).isAlive() && !e.isRemoved() && key.equals(tag.getString(Reference.TAG_QUEST_KEY))
                    && tag.hasUUID(Reference.TAG_QUEST_OWNER) && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) return type.cast(e);
        }
        throw new IllegalStateException("The quest did not spawn a live " + type.getSimpleName());
    }

    private static com.bleachmod.entity.QuestNpcEntity npc(GameTestHelper h, EntityType<com.bleachmod.entity.QuestNpcEntity> type, String context, int x) {
        var npc = type.create(h.getLevel());
        var pos = h.absolutePos(new BlockPos(x, 3, 1));
        npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        npc.setQuestContext(context);
        h.getLevel().addFreshEntity(npc);
        return npc;
    }
    private static void floor(GameTestHelper h) {
        for (int x = -3; x <= 12; x++) for (int z = -3; z <= 5; z++) h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
    }
}
