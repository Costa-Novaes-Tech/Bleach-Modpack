package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.MissionDifficulty;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.quest.MissionPower;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Mission enemies take their strength from the story's height. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class MissionPowerGameTests {
    @GameTest(template = "empty")
    public static void theTableFollowsTheEraAndTheSoulSocietyBosses(GameTestHelper h) {
        h.assertTrue(MissionPower.of(1, "shinigami_substitute:4", "bleachmod:hollow", false) == null, "Era 1 must stay as it is");
        var common = MissionPower.of(2, "shinigami_soul_society:99", "bleachmod:hollow", false);
        h.assertTrue(common.health() == 73 && common.light() == 7 && common.heavy() == 12 && common.special() == 18, "Era 2 common");
        h.assertTrue(MissionPower.of(2, "x:1", "bleachmod:x", true).health() == 2200, "Era 2 chapter boss");
        var last = MissionPower.of(10, "x:1", "bleachmod:x", true);
        h.assertTrue(last.health() == 100_000 && last.light() == 33 && last.special() == 93, "Era 10");
        h.assertTrue(MissionPower.of(2, "shinigami_soul_society:1", "bleachmod:story_jidanbo", true).health() == 550
                && MissionPower.of(2, "shinigami_soul_society:18", "bleachmod:story_byakuya", true).health() == 2800
                && MissionPower.of(2, "shinigami_soul_society:1", "bleachmod:hollow", false).health() == 73, "Soul Society bosses");
        h.succeed();
    }

    private static HollowEntity accept(GameTestHelper h, FakePlayer player, String saga) {
        String key = saga + ":99";
        QuestService.startQuest(player, key);
        for (var entity : h.getLevel().getAllEntities())
            if (entity instanceof HollowEntity hollow && !hollow.isRemoved() && key.equals(hollow.getPersistentData().getString(Reference.TAG_QUEST_KEY))
                    && player.getUUID().equals(hollow.getPersistentData().getUUID(Reference.TAG_QUEST_OWNER))) return hollow;
        return null;
    }

    private static FakePlayer player(GameTestHelper h, MissionDifficulty difficulty) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "power_test"));
        PlayerData data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("no player data"));
        data.initializeShinigami();
        data.getPlayerQuestData().setMissionDifficulty(difficulty);
        // The test missions sit at the end of each saga, so the ones before them are done.
        data.getPlayerQuestData().completeQuest("shinigami_substitute:10");
        data.getPlayerQuestData().completeQuest("shinigami_soul_society:18");
        BlockPos at = h.absolutePos(new BlockPos(4, 2, 4));
        player.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        return player;
    }

    private static boolean near(double value, double expected) { return Math.abs(value - expected) < .01; }

    @GameTest(template = "empty", batch = "mission_power")
    public static void missionSpawnsOfEraTwoUseTheTableAndEraOneDoesNot(GameTestHelper h) {
        String sagas = QuestRegistry.serializeSagas(), quests = QuestRegistry.serializeQuests();
        var list = JsonParser.parseString(quests).getAsJsonArray();
        for (String saga : new String[]{"shinigami_soul_society", "shinigami_substitute"}) list.add(JsonParser.parseString(
                "{\"id\":99,\"sagaId\":\"" + saga + "\",\"title\":\"t\",\"description\":\"d\",\"objectives\":[{\"type\":\"KILL\","
                        + "\"entity\":\"bleachmod:hollow\",\"count\":1,\"spawn\":\"QUEST\",\"count_mode\":\"QUEST_SPAWNED_ONLY\"}],"
                        + "\"rewards\":[]}"));
        FakePlayer player = player(h, MissionDifficulty.HARD);
        // A mission enemy finds its owner's difficulty through the online index.
        java.util.Map<UUID, net.minecraft.server.level.ServerPlayer> online = net.minecraftforge.fml.util.ObfuscationReflectionHelper
                .getPrivateValue(net.minecraft.server.players.PlayerList.class, h.getLevel().getServer().getPlayerList(), "f_11197_");
        online.put(player.getUUID(), player);
        try {
            QuestRegistry.installServer(QuestRegistry.parse(sagas, list.toString()));
            HollowEntity later = accept(h, player, "shinigami_soul_society");
            h.assertTrue(later != null, "The era 2 mission enemy did not spawn");
            double expected = 73 * MissionDifficulty.HARD.health();
            h.assertTrue(near(later.getMaxHealth(), expected) && near(later.getHealth(), expected), "Era 2 health " + later.getMaxHealth());
            h.assertTrue(near(later.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 7), "Era 2 damage");
            MissionDifficultyService.applyHealth(later);
            h.assertTrue(near(later.getMaxHealth(), expected), "Applying twice stacked");
            later.setHealth(50);
            CompoundTag saved = new CompoundTag();
            later.saveWithoutId(saved);
            HollowEntity loaded = ModEntities.HOLLOW.get().create(h.getLevel());
            loaded.load(saved);
            h.assertTrue(near(loaded.getMaxHealth(), expected) && near(loaded.getHealth(), 50)
                    && near(loaded.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 7), "Save/load lost the story strength: "
                    + loaded.getMaxHealth() + " " + loaded.getHealth());
            later.discard();

            // The last arc asks for more health than vanilla allows; the raised ceiling must hold it, saved copy included.
            var late = JsonParser.parseString(sagas).getAsJsonArray();
            for (var saga : late) if (saga.getAsJsonObject().get("id").getAsString().equals("shinigami_soul_society")) saga.getAsJsonObject().addProperty("era", 10);
            QuestRegistry.installServer(QuestRegistry.parse(late.toString(), list.toString()));
            HollowEntity last = ModEntities.HOLLOW.get().create(h.getLevel());
            last.getPersistentData().putString(Reference.TAG_QUEST_KEY, "shinigami_soul_society:99");
            MissionDifficultyService.applyStoryPower(last);
            h.assertTrue(near(last.getMaxHealth(), 2400) && near(last.getHealth(), 2400), "Era 10 health " + last.getMaxHealth() + " " + last.getHealth());
            CompoundTag lastSave = new CompoundTag();
            last.saveWithoutId(lastSave);
            HollowEntity back = ModEntities.HOLLOW.get().create(h.getLevel());
            back.load(lastSave);
            h.assertTrue(near(back.getMaxHealth(), 2400) && near(back.getHealth(), 2400), "Era 10 save/load " + back.getMaxHealth() + " " + back.getHealth());
            QuestRegistry.installServer(QuestRegistry.parse(sagas, list.toString()));

            HollowEntity first = accept(h, player, "shinigami_substitute");
            h.assertTrue(first != null && near(first.getMaxHealth(), first.getVariant().health)
                    && near(first.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), first.getVariant().damage), "Era 1 mission changed");
            first.discard();
        } finally {
            online.remove(player.getUUID());
            QuestRegistry.installServer(QuestRegistry.parse(sagas, quests));
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void openWorldCreaturesDoNotFollowTheStory(GameTestHelper h) {
        HollowEntity wild = ModEntities.HOLLOW.get().create(h.getLevel());
        wild.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO)), MobSpawnType.NATURAL, null, null);
        MissionDifficultyService.applyStoryPower(wild);
        h.assertTrue(near(wild.getMaxHealth(), wild.getVariant().health)
                && near(wild.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), wild.getVariant().damage), "Open world creature changed");
        h.assertTrue(com.bleachmod.entity.HollowVariant.BRUTE.damage == 7 && com.bleachmod.entity.HollowVariant.SWIFT.damage == 4
                && com.bleachmod.entity.HollowVariant.FLYING.damage == 5 && com.bleachmod.entity.StoryRenjiEntity.WHIP_DAMAGE == 9
                && com.bleachmod.entity.StoryMenosEntity.STOMP_DAMAGE == 10 && com.bleachmod.entity.StoryMenosEntity.CERO_DAMAGE == 14,
                "First arc damage");
        h.succeed();
    }
}
