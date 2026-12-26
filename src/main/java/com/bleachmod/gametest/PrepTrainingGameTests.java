package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.entity.CampaignTrainingActor;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** MAIN-SUB-PREP-01 training: valid duel hits, lethal interruption, hiding, proportional damage and the pre-start hint. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class PrepTrainingGameTests {
    private static final String PREP = FirstZanpakutoChoice.OPENING_QUEST;
    private static final String DEFAULTS = "{\"" + PREP + "\":{\"arena_radius\":15}}";

    /** One accepted PREP-01 with a bound service Urahara and the temporary campaign_sites.json installed. */
    private static final class Ctx implements AutoCloseable {
        final GameTestHelper helper;
        final AutoCloseable fixture;
        final FakePlayer player;
        final QuestNpcEntity service;
        final Quest quest;
        final PlayerQuestData quests;
        final QuestProgress progress;

        Ctx(GameTestHelper helper, String config) throws IOException {
            this.helper = helper;
            this.fixture = fixtureFor(helper, config);
            this.quest = QuestRegistry.getQuest(PREP);
            this.service = npc(helper);
            floor(helper);
            this.player = player(helper, "shinigami_substitute:8");
            this.quests = data(player).getPlayerQuestData();
            player.setPos(service.position());
            QuestService.startQuest(player, PREP, service);
            this.progress = quests.getProgress(PREP);
        }

        /** Pursuit already credited, the Urahara duel actor live. */
        CampaignTrainingActor startDuel() {
            progress.setObjectiveProgress(0, 1);
            return start();
        }

        CampaignTrainingActor start() {
            CampaignMission.begin(player, quest, service.getId());
            var waypoint = quests.getWaypoint(PREP);
            helper.assertTrue(progress.isEncounterStarted() && waypoint != null
                    && helper.getLevel().getEntity(waypoint.entityId()) instanceof CampaignTrainingActor, "Training actor did not spawn");
            return (CampaignTrainingActor) helper.getLevel().getEntity(waypoint.entityId());
        }

        @Override public void close() throws Exception {
            CampaignActivities.interrupt(player);
            service.discard();
            fixture.close();
        }
    }

    @GameTest(template = "campaign_arena")
    public static void frontalHitOutsideTheOpeningIsParried(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var duel = c.startDuel();
            duel.faceYaw(yawToward(duel, c.player));
            float health = duel.getHealth();
            boolean hurt = duel.hurt(helper.getLevel().damageSources().playerAttack(c.player), 2);
            helper.assertTrue(!hurt && duel.getHealth() == health, "A parried hit still damaged Urahara");
            helper.assertTrue(!c.quests.isCompleted(PREP) && c.progress.getObjectiveProgress(1) == 0 && c.progress.isEncounterStarted(),
                    "A parried frontal hit gave credit");
            helper.assertTrue(duel.isAlive() && duel.getDuelState() == CampaignTrainingActor.DuelState.APPROACH, "Parry changed the duel");
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void hitInTheOpeningCounts(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var duel = c.startDuel();
            duel.faceYaw(yawToward(duel, c.player));
            duel.enterOpeningForTest();
            duel.hurt(helper.getLevel().damageSources().playerAttack(c.player), 2);
            helper.assertTrue(c.quests.isCompleted(PREP), "A hit in the opening did not conclude the duel");
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void hitFromBehindCounts(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var duel = c.startDuel();
            duel.faceYaw(yawToward(duel, c.player) + 180F);
            helper.assertTrue(duel.getDuelState() == CampaignTrainingActor.DuelState.APPROACH && !duel.isInFrontalCone(c.player),
                    "Fixture: the player should be behind Urahara");
            duel.hurt(helper.getLevel().damageSources().playerAttack(c.player), 2);
            helper.assertTrue(c.quests.isCompleted(PREP), "A hit from behind did not conclude the duel");
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void thirdPartyServiceAndIndirectHitsDoNotCount(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var duel = c.startDuel();
            duel.faceYaw(yawToward(duel, c.player) + 180F);
            duel.enterOpeningForTest();
            var sources = helper.getLevel().damageSources();
            duel.hurt(sources.playerAttack(player(helper)), 2);
            helper.assertTrue(!c.quests.isCompleted(PREP), "A third party's hit counted");
            c.service.hurt(sources.playerAttack(c.player), 5);
            helper.assertTrue(!c.quests.isCompleted(PREP) && c.progress.isEncounterStarted() && duel.isAlive(),
                    "A hit on the service NPC counted or disturbed the duel");
            DamageSource indirect = sources.thrown(c.service, c.player);
            duel.hurt(indirect, 2);
            helper.assertTrue(!c.quests.isCompleted(PREP) && duel.isAlive(), "A non-melee hit counted");
            duel.hurt(sources.playerAttack(c.player), 2);
            helper.assertTrue(c.quests.isCompleted(PREP), "The owner's direct hit stopped counting after the rejected ones");
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void lethalUraharaBlowInterruptsTheDuelInsteadOfKillingThePlayer(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var duel = c.startDuel();
            var player = c.player;
            player.setHealth(player.getMaxHealth());
            float full = player.getMaxHealth();
            var blow = duel.damageSources().mobAttack(duel);
            var safe = new LivingDamageEvent(player, blow, full * .70F);
            CampaignActivities.damage(safe);
            helper.assertTrue(safe.getAmount() > 0 && c.progress.isEncounterStarted(), "A blow above the duel floor interrupted the duel");
            int failures = c.progress.getFailureCount();
            var lethal = new LivingDamageEvent(player, blow, full * .85F);
            CampaignActivities.damage(lethal);
            helper.assertTrue(lethal.getAmount() == 0 && player.getHealth() == full && player.isAlive(), "The lethal blow still hurt the player");
            helper.assertTrue(!c.progress.isEncounterStarted() && c.progress.getFailureCount() == failures + 1
                    && c.progress.getStatus() == QuestStatus.ACCEPTED, "The lethal blow did not fail the duel");
            helper.assertTrue(c.progress.getObjectiveProgress(0) == 1 && c.progress.getObjectiveProgress(1) == 0, "Stage A was not kept");
            helper.assertTrue(duel.isRemoved() && !c.quests.isCompleted(PREP), "The duel actor stayed or the quest completed");
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void hidingForTwoHundredTicksRestartsWithoutFailure(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var ururu = c.start();
            helper.assertTrue(ururu.isUruru(), "Ururu did not spawn");
            var attempt = c.progress.getAttemptId();
            int failures = c.progress.getFailureCount();
            // Nothing ticks between these calls, so Ururu has no path and stays out of reach.
            for (int i = 0; i < 199; i++) CampaignActivities.tick(c.player);
            helper.assertTrue(c.progress.isEncounterStarted() && !ururu.isRemoved(), "Hiding was interrupted before 200 ticks");
            c.player.setPos(ururu.getX(), ururu.getY(), ururu.getZ() + 2);
            CampaignActivities.tick(c.player);
            c.player.setPos(c.service.position());
            for (int i = 0; i < 199; i++) CampaignActivities.tick(c.player);
            helper.assertTrue(c.progress.isEncounterStarted() && !ururu.isRemoved(), "Reaching Ururu did not reset the hiding counter");
            CampaignActivities.tick(c.player);
            helper.assertTrue(!c.progress.isEncounterStarted() && ururu.isRemoved(), "Hiding for 200 ticks did not end the attempt");
            helper.assertTrue(c.progress.getFailureCount() == failures && c.progress.getObjectiveProgress(0) == 0
                    && c.progress.getStatus() == QuestStatus.ACCEPTED, "Hiding was counted as a failure");
            helper.assertTrue(!attempt.equals(c.progress.getAttemptId()) && c.progress.getEncounterActor() == null, "Attempt was not renewed");
            // A fresh pursuit can start again.
            helper.assertTrue(c.start().isUruru(), "The pursuit could not restart after hiding");
        }
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void actorDamageIsProportionalToMaxHealth(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var small = c.player;
            var big = player(helper, "shinigami_substitute:8");
            big.getAttribute(Attributes.MAX_HEALTH).setBaseValue(small.getMaxHealth() * 2);
            big.setHealth(big.getMaxHealth());
            big.setPos(c.service.position());
            QuestService.startQuest(big, PREP, c.service);

            double[] ururu = new double[2], urahara = new double[2];
            var players = new FakePlayer[]{small, big};
            for (int i = 0; i < 2; i++) {
                var p = players[i];
                var quests = data(p).getPlayerQuestData();
                var progress = quests.getProgress(PREP);
                progress.setObjectiveProgress(0, 0);
                CampaignMission.begin(p, c.quest, c.service.getId());
                ururu[i] = actorOf(helper, quests).getAttributeValue(Attributes.ATTACK_DAMAGE) / p.getMaxHealth();
                CampaignActivities.interrupt(p);
                progress.setObjectiveProgress(0, 1);
                CampaignMission.begin(p, c.quest, c.service.getId());
                var duel = actorOf(helper, quests);
                helper.assertTrue(!duel.isUruru(), "Duel actor expected");
                urahara[i] = duel.getAttributeValue(Attributes.ATTACK_DAMAGE) / p.getMaxHealth();
                CampaignActivities.interrupt(p);
            }
            helper.assertTrue(Math.abs(ururu[0] - ururu[1]) < 1.0E-6 && Math.abs(ururu[0] - PrepTrainingBalance.URURU_DAMAGE_PCT / 100.0) < 1.0E-6,
                    "Ururu damage is not a fixed fraction of max Health: " + ururu[0] + " vs " + ururu[1]);
            helper.assertTrue(Math.abs(urahara[0] - urahara[1]) < 1.0E-6 && Math.abs(urahara[0] - PrepTrainingBalance.URAHARA_DAMAGE_PCT / 100.0) < 1.0E-6,
                    "Urahara damage is not a fixed fraction of max Health: " + urahara[0] + " vs " + urahara[1]);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void campaignSiteDamageFieldsLoadWithPrecedence(GameTestHelper helper) throws Exception {
        var pct = training("{\"arena_radius\":15,\"ururu_damage_pct\":10,\"urahara_damage_pct\":25}");
        helper.assertTrue(pct.ururu().percent() && pct.ururu().value() == 10 && pct.urahara().percent() && pct.urahara().value() == 25,
                "Percent fields did not load");
        helper.assertTrue(Math.abs(pct.actorDamage(1, 40) - 10) < 1.0E-9 && Math.abs(pct.actorDamage(0, 20) - 2) < 1.0E-9,
                "Percent damage did not scale with the reference max Health");
        var legacy = training("{\"arena_radius\":15,\"ururu_damage\":2,\"urahara_damage\":3}");
        helper.assertTrue(!legacy.ururu().percent() && legacy.ururu().value() == 2 && !legacy.urahara().percent() && legacy.urahara().value() == 3,
                "Legacy HP fields did not load as fixed HP");
        helper.assertTrue(legacy.actorDamage(0, 20) == 2 && legacy.actorDamage(0, 400) == 2 && legacy.actorDamage(1, 20) == 3,
                "Legacy damage changed with max Health");
        var both = training("{\"arena_radius\":15,\"ururu_damage\":2,\"ururu_damage_pct\":15,\"urahara_damage\":3}");
        helper.assertTrue(both.ururu().percent() && both.ururu().value() == 15 && !both.urahara().percent(), "Percent did not win over legacy HP");
        var none = training("{\"arena_radius\":15}");
        helper.assertTrue(none.ururu().percent() && none.ururu().value() == PrepTrainingBalance.URURU_DAMAGE_PCT
                && none.urahara().percent() && none.urahara().value() == PrepTrainingBalance.URAHARA_DAMAGE_PCT, "Defaults were not applied");
        for (String bad : new String[]{"\"ururu_damage_pct\":0", "\"ururu_damage_pct\":101", "\"urahara_damage_pct\":-3",
                "\"ururu_damage_pct\":\"ten\"", "\"ururu_damage\":41", "\"urahara_damage\":0", "\"ururu_damage\":2,\"ururu_damage_pct\":0"}) {
            boolean rejected = false;
            try { training("{\"arena_radius\":15," + bad + "}"); } catch (IOException invalid) { rejected = true; }
            helper.assertTrue(rejected, "Invalid damage was accepted: " + bad);
        }
        boolean noRadius = false;
        try { training("{\"ururu_damage_pct\":10}"); } catch (IOException invalid) { noRadius = true; }
        helper.assertTrue(noRadius, "arena_radius stopped being required");
        helper.succeed();
    }

    @GameTest(template = "campaign_arena")
    public static void preStartHintShowsTheLimitsNearTheBoundUrahara(GameTestHelper helper) throws Exception {
        try (var c = new Ctx(helper, DEFAULTS)) {
            var hint = CampaignActivities.preStartHint(c.player);
            helper.assertTrue(hint != null && hint.getContents() instanceof TranslatableContents, "No pre-start hint near Urahara");
            var contents = (TranslatableContents) hint.getContents();
            helper.assertTrue("hud.bleachmod.campaign.ururu_preview".equals(contents.getKey()), "Wrong hint key");
            var args = contents.getArgs();
            helper.assertTrue(args.length == 3 && ((Number) args[0]).intValue() == 60 && ((Number) args[2]).intValue() == 30
                    && Math.abs(((Number) args[1]).doubleValue() - c.player.getMaxHealth() * .30) < .11, "Hint values are wrong");
            var far = c.service.position().add(PrepTrainingBalance.PREVIEW_RADIUS + 4, 0, 0);
            c.player.setPos(far);
            helper.assertTrue(CampaignActivities.preStartHint(c.player) == null, "Hint shown far from Urahara");
            c.player.setPos(c.service.position());
            helper.assertTrue(CampaignActivities.preStartHint(c.player) != null, "Hint missing after returning");
            c.progress.setObjectiveProgress(0, 1);
            helper.assertTrue(CampaignActivities.preStartHint(c.player) == null, "Hint shown during the duel stage");
            c.progress.setObjectiveProgress(0, 0);
            c.start();
            helper.assertTrue(CampaignActivities.preStartHint(c.player) == null, "Hint shown during an active run");
        }
        helper.succeed();
    }

    private static float yawToward(CampaignTrainingActor from, FakePlayer to) {
        return (float) (Mth.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()) * (180D / Math.PI)) - 90F;
    }

    private static CampaignTrainingActor actorOf(GameTestHelper helper, PlayerQuestData quests) {
        var waypoint = quests.getWaypoint(PREP);
        return waypoint != null && helper.getLevel().getEntity(waypoint.entityId()) instanceof CampaignTrainingActor a ? a : null;
    }

    /** Parses a PREP-01 entry through the real loader. */
    private static CampaignSites.Training training(String entry) throws IOException {
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        Files.writeString(root.resolve("campaign_sites.json"), "{\"" + PREP + "\":" + entry + "}");
        return (CampaignSites.Training) QuestRegistry.prepare(root).sites().get(PREP);
    }

    private static FakePlayer player(GameTestHelper helper, String... completed) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "PrepTrainingQA"));
        var data = data(player);
        data.initializeShinigami();
        for (String key : completed) data.getPlayerQuestData().completeQuest(key);
        return player;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    private static QuestNpcEntity npc(GameTestHelper helper) {
        var npc = ModEntities.NPC_URAHARA.get().create(helper.getLevel());
        var pos = helper.absolutePos(new BlockPos(1, 3, 1));
        npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        npc.setQuestContext("karakura_campo");
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static void floor(GameTestHelper helper) {
        for (int x = -3; x <= 12; x++) for (int z = -3; z <= 5; z++) helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
    }

    private static AutoCloseable fixtureFor(GameTestHelper helper, String config) throws IOException {
        var restore = QuestRegistry.prepare(helper.getLevel().getServer());
        Path root = Path.of("qa-campaign-sites", UUID.randomUUID().toString());
        Files.createDirectories(root);
        StoryQuestDefaults.writeIfMissing(root);
        Files.writeString(root.resolve("campaign_sites.json"), config);
        QuestRegistry.installServer(QuestRegistry.prepare(root));
        return () -> QuestRegistry.installServer(restore);
    }
}
