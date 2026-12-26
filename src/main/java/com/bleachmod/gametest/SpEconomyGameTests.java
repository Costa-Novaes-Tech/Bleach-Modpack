package com.bleachmod.gametest;

import com.bleachmod.common.CombatFoes;
import com.bleachmod.common.KillRewards;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.order.OrderCards;
import com.bleachmod.common.order.OrderData;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderRewards;
import com.bleachmod.common.order.OrderService;
import com.bleachmod.common.order.OrderTemplateRegistry;
import com.bleachmod.common.order.OrderType;
import com.bleachmod.common.quest.PlayerQuestData;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.common.quest.StoryQuestDefaults;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.common.spawn.HollowSpawner;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Where SP comes from: Soul Society missions, defeated enemies and orders at the player's own price. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class SpEconomyGameTests {
    private static final long NOW = OrderData.DAY_TICKS * 2000;

    private static FakePlayer stranger(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "sp_test"));
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        return player;
    }

    private static FakePlayer player(GameTestHelper h) {
        FakePlayer player = stranger(h);
        data(player).initializeShinigami();
        return player;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("no player data"));
    }

    private static float sp(FakePlayer player) { return data(player).getResources().getTrainingPoints(); }

    private static <T extends Mob> T enemy(GameTestHelper h, EntityType<T> type, double health) {
        T mob = type.create(h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth(mob.getMaxHealth());
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static void hit(Mob mob, FakePlayer player, float amount) {
        mob.invulnerableTime = 0;
        mob.hurt(mob.damageSources().playerAttack(player), amount);
    }

    private static void defeat(Mob mob, FakePlayer player) { hit(mob, player, 100_000); }

    @GameTest(template = "empty")
    public static void killSpFollowsTheSquareRootOfHealth(GameTestHelper h) {
        h.assertTrue(KillRewards.value(1) == 1 && KillRewards.value(20) == 2 && KillRewards.value(420) == 9
                && KillRewards.value(2200) == 21 && KillRewards.value(52_000) == 103, "Wrong kill values");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyParticipantWithACharacterIsPaidOnce(GameTestHelper h) {
        FakePlayer first = player(h), second = player(h), noCharacter = stranger(h);
        Mob mob = enemy(h, EntityType.ZOMBIE, 400);
        hit(mob, first, 5);
        hit(mob, noCharacter, 5);
        defeat(mob, second);
        h.assertTrue(sp(first) == 9 && sp(second) == 9 && sp(noCharacter) == 0,
                "Participants paid wrong: " + sp(first) + " " + sp(second) + " " + sp(noCharacter));
        mob.die(mob.damageSources().playerAttack(first));
        h.assertTrue(sp(first) == 9 && !KillRewards.remembers(mob), "Paid twice or still remembered");
        // Damage from the world finishes the fight: whoever took part is still paid.
        Mob burnt = enemy(h, EntityType.ZOMBIE, 400);
        hit(burnt, first, 5);
        burnt.invulnerableTime = 0;
        burnt.hurt(burnt.damageSources().genericKill(), 100_000);
        h.assertTrue(sp(first) == 18, "Environment finish did not pay the participant");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void spawnerCreaturesAnimalsAndSummonsPayNothing(GameTestHelper h) {
        FakePlayer player = player(h);
        Mob spawned = enemy(h, EntityType.ZOMBIE, 400);
        ForgeEventFactory.onFinalizeSpawn(spawned, h.getLevel(), h.getLevel().getCurrentDifficultyAt(spawned.blockPosition()),
                MobSpawnType.SPAWNER, null, null);
        defeat(spawned, player);
        h.assertTrue(sp(player) == 0, "Spawner creature paid");
        Mob cow = enemy(h, EntityType.COW, 400);
        defeat(cow, player);
        h.assertTrue(sp(player) == 0 && !CombatFoes.fights(cow), "Animal paid");
        Mob soldier = enemy(h, EntityType.ZOMBIE, 400);
        soldier.getPersistentData().putBoolean("bleachmod_ash_soldier", true);
        var dragon = ModEntities.ICE_DRAGON.get().create(h.getLevel());
        var stand = EntityType.ARMOR_STAND.create(h.getLevel());
        h.assertTrue(!CombatFoes.fights(soldier) && !CombatFoes.fights(dragon) && !CombatFoes.fights(stand)
                && !CombatFoes.fights(player), "A summon, stand or player counts as a foe");
        soldier.discard();
        Mob egg = enemy(h, EntityType.ZOMBIE, 400);
        ForgeEventFactory.onFinalizeSpawn(egg, h.getLevel(), h.getLevel().getCurrentDifficultyAt(egg.blockPosition()),
                MobSpawnType.SPAWN_EGG, null, null);
        egg.setBaby(false);
        egg.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        egg.getAttribute(Attributes.MAX_HEALTH).removeModifiers();
        egg.setHealth(egg.getMaxHealth());
        defeat(egg, player);
        h.assertTrue(sp(player) == 9, "Egg creature not paid: " + sp(player));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void afterFortyKillsInADayEachPaysHalf(GameTestHelper h) {
        FakePlayer player = player(h);
        for (int i = 0; i < KillRewards.DAILY_FULL_KILLS; i++) defeat(enemy(h, EntityType.ZOMBIE, 400), player);
        h.assertTrue(sp(player) == 40 * 9, "First forty paid " + sp(player));
        defeat(enemy(h, EntityType.ZOMBIE, 400), player);
        h.assertTrue(sp(player) == 40 * 9 + 4, "The 41st was not halved: " + sp(player));
        defeat(enemy(h, EntityType.ZOMBIE, 1), player);
        h.assertTrue(sp(player) == 40 * 9 + 5, "A halved kill pays at least 1");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lureEnemiesKeepTheirOwnRuleAndMissionEnemiesPay(GameTestHelper h) {
        FakePlayer player = player(h);
        var lured = ModEntities.HOLLOW.get().create(h.getLevel());
        lured.moveTo(player.getX() + 2, player.getY(), player.getZ());
        HollowSpawner.tagLure(lured, player);
        lured.setNoAi(true);
        h.getLevel().addFreshEntity(lured);
        defeat(lured, player);
        h.assertTrue(sp(player) == 0, "A lure enemy paid the kill SP on top of the lure rule: " + sp(player));
        var mission = ModEntities.HOLLOW.get().create(h.getLevel());
        mission.moveTo(player.getX() + 2, player.getY(), player.getZ());
        mission.getPersistentData().putString(com.bleachmod.Reference.TAG_QUEST_KEY, "shinigami_substitute:4");
        mission.getPersistentData().putUUID(com.bleachmod.Reference.TAG_QUEST_OWNER, player.getUUID());
        mission.setNoAi(true);
        h.getLevel().addFreshEntity(mission);
        float expected = KillRewards.value(mission.getMaxHealth());
        defeat(mission, player);
        h.assertTrue(sp(player) == expected, "Mission enemy paid " + sp(player));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fightMemoryEndsWithTheEnemy(GameTestHelper h) {
        FakePlayer player = player(h);
        Mob mob = enemy(h, EntityType.ZOMBIE, 400);
        hit(mob, player, 5);
        h.assertTrue(KillRewards.remembers(mob), "The blow was not recorded");
        mob.discard();
        h.assertTrue(!KillRewards.remembers(mob), "An unloaded enemy is still remembered");
        h.succeed();
    }

    // ---- orders ------------------------------------------------------------------------------------------------

    private static void train(FakePlayer player, int each) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("points", true);
        AttributeData.IDS.forEach(id -> tag.putInt(id, each));
        data(player).getAttributes().load(tag);
    }

    private static int[] card(FakePlayer player, OrderInstance order) {
        return OrderCards.reward(order, OrderTemplateRegistry::get, OrderTemplateRegistry::byType,
                data(player).getAttributes().typicalCost());
    }

    @GameTest(template = "empty")
    public static void orderPayFollowsThePointPriceAndMatchesTheCard(GameTestHelper h) {
        h.assertTrue(OrderRewards.scaledBase(40, 5) == 40 && OrderRewards.scaledBase(40, 25) == 40
                && OrderRewards.scaledBase(40, 175) == 280, "Wrong scaled base");
        for (int points : new int[]{0, 170}) {
            FakePlayer player = player(h);
            data(player).getOrders().ownDevice = true;
            train(player, points);
            OrderInstance order = OrderService.offer(player, OrderType.PURIFICATION, NOW, () -> player.blockPosition().offset(100, 0, 0));
            int shown = card(player, order)[0];
            int template = OrderTemplateRegistry.get(order.templateId).sp();
            OrderService.accept(player, order);
            OrderService.resolve(player, order, NOW);
            h.assertTrue(order.spAward == shown && shown == OrderRewards.scaledBase(template, data(player).getAttributes().typicalCost()),
                    "Card " + shown + " and pay " + order.spAward + " differ");
            h.assertTrue(points == 0 ? shown == template : shown == template * 7, "Price not followed: " + shown);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aStrongOwnerDoesNotInflateTheHelpersShare(GameTestHelper h) {
        FakePlayer owner = player(h), helper = player(h);
        data(owner).getOrders().ownDevice = true;
        train(owner, 170);
        OrderInstance order = OrderService.offer(owner, OrderType.PURIFICATION, NOW, () -> owner.blockPosition().offset(100, 0, 0));
        int template = OrderTemplateRegistry.get(order.templateId).sp();
        OrderService.accept(owner, order);
        var hollow = ModEntities.HOLLOW.get().create(h.getLevel());
        HollowSpawner.tagOrder(hollow, owner, order.id);
        OrderService.recordDamage(helper, hollow, hollow.getMaxHealth());
        OrderService.resolve(owner, order, NOW);
        h.assertTrue(sp(helper) == template, "Helper got " + sp(helper) + " instead of " + template);
        h.succeed();
    }

    // ---- Soul Society ------------------------------------------------------------------------------------------

    @GameTest(template = "empty")
    public static void soulSocietyPays5800(GameTestHelper h) {
        float total = 0;
        for (int id = 1; id <= 18; id++) {
            Quest quest = QuestRegistry.getQuest("shinigami_soul_society:" + id);
            h.assertTrue(quest != null && quest.getRewards().size() == 1 && quest.getRewards().get(0) instanceof TpsReward,
                    "Quest " + id + " does not pay SP");
            total += ((TpsReward) quest.getRewards().get(0)).getAmount();
        }
        h.assertTrue(total == 5800, "Soul Society pays " + total);
        h.succeed();
    }

    private static JsonObject bundled(int id) throws IOException {
        for (var entry : StoryQuestDefaults.bundled().getAsJsonArray("quests")) {
            var json = entry.getAsJsonObject().deepCopy();
            if ("shinigami_soul_society".equals(json.remove("sagaId").getAsString()) && json.get("id").getAsInt() == id) return json;
        }
        throw new IllegalStateException("Missing quest " + id);
    }

    @GameTest(template = "empty")
    public static void oldWorldCopiesReceiveTheSpAndEditedOnesAreKept(GameTestHelper h) throws IOException {
        Path root = Files.createTempDirectory("bleach-sp");
        Path folder = Files.createDirectories(root.resolve("quests").resolve("shinigami_soul_society"));
        for (int id = 1; id <= 18; id++) {
            JsonObject old = bundled(id);
            old.add("rewards", new JsonArray());
            if (id == 8) old.addProperty("title", "custom.title");
            Files.writeString(folder.resolve(String.format("%02d.json", id)), old.toString());
        }
        StoryQuestDefaults.writeIfMissing(root);
        for (int id = 1; id <= 18; id++) {
            JsonObject now = JsonParser.parseString(Files.readString(folder.resolve(String.format("%02d.json", id)))).getAsJsonObject();
            if (id == 8) h.assertTrue(now.getAsJsonArray("rewards").isEmpty(), "Edited copy was overwritten");
            else h.assertTrue(now.equals(bundled(id)), "Old copy " + id + " did not receive the SP");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void missionsFinishedBeforeTheRewardAreNotPaidAgain(GameTestHelper h) {
        FakePlayer player = player(h);
        String done = "shinigami_soul_society:1", running = "shinigami_soul_society:2";
        PlayerQuestData old = new PlayerQuestData();
        for (String key : new String[]{done, running}) {
            Quest quest = QuestRegistry.getQuest(key);
            var rewards = new java.util.ArrayList<>(quest.getRewards());
            try {
                quest.getRewards().clear();
                old.acceptQuest(key, quest);
                if (key.equals(done)) old.completeQuest(key);
            } finally { quest.getRewards().addAll(rewards); }
        }
        PlayerQuestData quests = data(player).getPlayerQuestData();
        quests.load(old.save());
        quests.bindDefinitions();
        QuestProgress finished = quests.getProgress(done), live = quests.getProgress(running);
        h.assertTrue(finished.matchesDefinition(QuestRegistry.getQuest(done))
                && live.matchesDefinition(QuestRegistry.getQuest(running)), "Old progress no longer matches its mission");
        QuestService.claimReward(player, done, -1);
        h.assertTrue(sp(player) == 0 && finished.isRewardClaimed(0), "A mission finished before was paid: " + sp(player));
        h.assertTrue(!live.isRewardClaimed(0), "A running mission lost its pay");
        quests.completeQuest(running);
        QuestService.claimReward(player, running, -1);
        h.assertTrue(sp(player) == 250, "A running mission was not paid: " + sp(player));
        h.succeed();
    }
}
