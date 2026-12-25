package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Ikkaku, Yumichika and Jirobo (Soul Society 4, 5 and 6) open together after 3 and are all required by 7. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class SocietyBranchGameTests {
    private static final String SS = "shinigami_soul_society:";
    private static final List<int[]> ORDERS = List.of(new int[]{4, 5, 6}, new int[]{4, 6, 5}, new int[]{5, 4, 6},
            new int[]{5, 6, 4}, new int[]{6, 4, 5}, new int[]{6, 5, 4});

    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }
    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "BranchQA"));
        data(p).initializeShinigami();
        var quests = data(p).getPlayerQuestData();
        for (int i = 1; i <= 10; i++) quests.completeQuest("shinigami_substitute:" + i);
        for (int i = 1; i <= 3; i++) quests.completeQuest(SS + i);
        return p;
    }
    private static boolean available(FakePlayer p, int id) { return QuestAvailabilityChecker.isAvailable(data(p), SS + id); }
    private static boolean visible(FakePlayer p, int id) {
        return QuestAvailabilityChecker.isVisible(data(p), QuestRegistry.getQuest(SS + id));
    }
    private static void accept(FakePlayer p, int id) {
        data(p).getPlayerQuestData().acceptQuest(SS + id, QuestRegistry.getQuest(SS + id));
    }

    @GameTest(template = "empty", batch = "society_branch")
    public static void threeQuestsOpenTogetherAfterTheThird(GameTestHelper h) {
        var p = player(h);
        data(p).getPlayerQuestData().getProgress(SS + 3).setStatus(QuestStatus.ACCEPTED);
        h.assertTrue(!available(p, 4) && !available(p, 5) && !available(p, 6), "The branch opened before quest 3");
        data(p).getPlayerQuestData().completeQuest(SS + 3);
        for (int id = 4; id <= 6; id++)
            h.assertTrue(available(p, id) && visible(p, id), "Quest " + id + " did not open with quest 3");
        h.assertTrue(!available(p, 7) && !visible(p, 7) && !available(p, 8), "The rest of the line opened early");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "society_branch")
    public static void everyOrderOpensTheSeventhOnlyAtTheEnd(GameTestHelper h) {
        for (int[] order : ORDERS) {
            var p = player(h);
            for (int id : order) {
                h.assertTrue(!available(p, 7) && !visible(p, 7) && !available(p, 8), "Quest 7 opened before all three");
                h.assertTrue(available(p, id), "Quest " + id + " closed in order " + java.util.Arrays.toString(order));
                data(p).getPlayerQuestData().completeQuest(SS + id);
            }
            h.assertTrue(available(p, 7) && visible(p, 7) && !available(p, 8), "Quest 7 did not open after all three");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "society_branch")
    public static void savesFromTheQueueKeepTheirAccess(GameTestHelper h) {
        var sixAccepted = player(h);
        for (int id = 4; id <= 5; id++) data(sixAccepted).getPlayerQuestData().completeQuest(SS + id);
        accept(sixAccepted, 6);
        var quest6 = QuestRegistry.getQuest(SS + 6);
        var progress = data(sixAccepted).getPlayerQuestData().getProgress(SS + 6);
        h.assertTrue(progress.matchesDefinition(quest6) && quest6.getPrerequisites().evaluate(data(sixAccepted))
                && !available(sixAccepted, 7), "The accepted quest 6 was lost or quest 7 opened early");
        data(sixAccepted).getPlayerQuestData().completeQuest(SS + 6);
        h.assertTrue(available(sixAccepted, 7), "Quest 7 did not open");

        var sevenAccepted = player(h);
        for (int id = 4; id <= 6; id++) data(sevenAccepted).getPlayerQuestData().completeQuest(SS + id);
        accept(sevenAccepted, 7);
        h.assertTrue(QuestRegistry.getQuest(SS + 7).getPrerequisites().evaluate(data(sevenAccepted))
                && visible(sevenAccepted, 7), "The accepted quest 7 was lost");
        data(sevenAccepted).getPlayerQuestData().completeQuest(SS + 7);
        h.assertTrue(visible(sevenAccepted, 7) && available(sevenAccepted, 8), "The finished quest 7 lost its sequel");

        var onlyFourth = player(h);
        data(onlyFourth).getPlayerQuestData().completeQuest(SS + 4);
        h.assertTrue(available(onlyFourth, 5) && available(onlyFourth, 6) && !available(onlyFourth, 7), "5 and 6 should be open");
        h.succeed();
    }

    // ---- three live encounters ---------------------------------------------------------------------------------

    /** The real bosses and arrival NPCs are not registered yet: stand-ins keep the real quest rules under test. */
    private static JsonArray standIns(String quests) {
        var copy = JsonParser.parseString(quests).getAsJsonArray();
        String[][] actors = {{"story_shrieker", "urahara"}, {"story_grand_fisher", "rukia"}, {"story_renji_karakura", "uryuu"}};
        for (var entry : copy) {
            var json = entry.getAsJsonObject();
            if (!"shinigami_soul_society".equals(json.has("sagaId") ? json.get("sagaId").getAsString() : null)) continue;
            int id = json.get("id").getAsInt();
            if (id < 4 || id > 6) continue;
            var story = json.getAsJsonObject("story");
            story.addProperty("target_npc", actors[id - 4][1]);
            story.addProperty("dimension", "minecraft:overworld");
            json.getAsJsonArray("objectives").get(1).getAsJsonObject().addProperty("entity", "bleachmod:" + actors[id - 4][0]);
        }
        return copy;
    }

    private static Mob actor(GameTestHelper h, FakePlayer p, int id) {
        for (var entity : h.getLevel().getAllEntities()) {
            var tag = entity.getPersistentData();
            if (entity instanceof Mob mob && mob.isAlive() && !mob.isRemoved() && (SS + id).equals(tag.getString(Reference.TAG_QUEST_KEY))
                    && tag.hasUUID(Reference.TAG_QUEST_OWNER) && p.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) return mob;
        }
        return null;
    }

    private static void begin(FakePlayer p, int id) { CampaignMission.begin(p, QuestRegistry.getQuest(SS + id), -1); }

    @GameTest(template = "empty", batch = "society_branch_encounters")
    public static void threeEncountersRunTogetherInAnyOrder(GameTestHelper h) {
        var floor = new ArrayList<BlockPos>();
        for (int x = -22; x <= 24; x++) for (int z = -22; z <= 24; z++) floor.add(h.absolutePos(new BlockPos(x, 2, z)));
        GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        String sagas = QuestRegistry.serializeSagas(), quests = QuestRegistry.serializeQuests();
        var npcs = new ArrayList<QuestNpcEntity>();
        var players = new ArrayList<FakePlayer>();
        try {
            QuestRegistry.installServer(QuestRegistry.parse(sagas, standIns(quests).toString()));
            int x = 0;
            for (var npc : List.of(ModEntities.NPC_URAHARA, ModEntities.NPC_RUKIA, ModEntities.NPC_URYUU)) {
                var entity = npc.get().create(h.getLevel());
                var pos = h.absolutePos(new BlockPos(x++, 3, 1));
                entity.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
                entity.setQuestContext(new String[]{"ss_chegada_ikkaku", "ss_chegada_yumichika", "ss_jirobo"}[npcs.size()]);
                h.getLevel().addFreshEntity(entity);
                npcs.add(entity);
            }
            for (int[] order : new int[][]{{4, 5, 6}, {6, 5, 4}, {5, 4, 6}}) {
                var p = player(h);
                players.add(p);
                p.setPos(npcs.get(1).position());
                var data = data(p).getPlayerQuestData();
                for (int id = 4; id <= 6; id++) QuestService.startQuest(p, SS + id);
                h.assertTrue(data.getAcceptedQuestIds().size() == 3, "The three quests were not accepted together");
                for (int id = 4; id <= 6; id++) begin(p, id);
                for (int id = 4; id <= 6; id++)
                    h.assertTrue(data.getProgress(SS + id).isEncounterStarted() && actor(h, p, id) != null, "Encounter " + id + " is not live");
                for (int id = 4; id <= 6; id++)
                    CampaignMission.recoverCombat(p, QuestRegistry.getQuest(SS + id), data.getProgress(SS + id));
                for (int id = 4; id <= 6; id++)
                    h.assertTrue(data.getProgress(SS + id).isEncounterStarted() && actor(h, p, id) != null, "Recovery cancelled encounter " + id);
                // Dying resets every live fight and drops none of the missions.
                QuestEvents.onEntityKill(new LivingDeathEvent(p, h.getLevel().damageSources().generic()));
                for (int id = 4; id <= 6; id++) {
                    h.assertTrue(data.isAccepted(SS + id) && actor(h, p, id) == null, "Death left quest " + id + " inconsistent");
                    begin(p, id);
                }
                for (int i = 0; i < order.length; i++) {
                    h.assertTrue(!available(p, 7), "Quest 7 opened before all three");
                    LivingEntity boss = actor(h, p, order[i]);
                    h.assertTrue(boss != null, "Boss " + order[i] + " vanished");
                    boss.hurt(h.getLevel().damageSources().playerAttack(p), 100000);
                    h.assertTrue(data.isCompleted(SS + order[i]), "Kill did not complete quest " + order[i]);
                    for (int j = i + 1; j < order.length; j++)
                        h.assertTrue(data.isAccepted(SS + order[j]) && actor(h, p, order[j]) != null,
                                "Finishing " + order[i] + " cancelled " + order[j]);
                }
                h.assertTrue(available(p, 7), "Quest 7 did not open after all three");
            }
        } finally {
            players.forEach(p -> { for (int id = 4; id <= 6; id++) StoryQuestService.cleanup(p, SS + id); });
            npcs.forEach(QuestNpcEntity::discard);
            QuestRegistry.installServer(QuestRegistry.parse(sagas, quests));
        }
        h.succeed();
    }

    // ---- world catalog copies ----------------------------------------------------------------------------------

    private static JsonObject bundled(int id) throws IOException {
        for (var entry : StoryQuestDefaults.bundled().getAsJsonArray("quests")) {
            var json = entry.getAsJsonObject().deepCopy();
            if ("shinigami_soul_society".equals(json.remove("sagaId").getAsString()) && json.get("id").getAsInt() == id) return json;
        }
        throw new IllegalStateException("Missing quest " + id);
    }
    private static JsonObject queued(int id) throws IOException {
        var json = bundled(id);
        var conditions = json.getAsJsonObject("prerequisites").getAsJsonArray("conditions");
        while (conditions.size() > 2) conditions.remove(2);
        conditions.get(1).getAsJsonObject().addProperty("questId", id - 1);
        return json;
    }
    private static Path provision(JsonObject... copies) throws IOException {
        Path root = Files.createTempDirectory("bleach-branch");
        Path folder = Files.createDirectories(root.resolve("quests").resolve("shinigami_soul_society"));
        for (var copy : copies) Files.writeString(folder.resolve(String.format("%02d.json", copy.get("id").getAsInt())), copy.toString());
        StoryQuestDefaults.writeIfMissing(root);
        return folder;
    }
    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    @GameTest(template = "empty", batch = "society_branch")
    public static void untouchedWorldCopiesBranchAndEditedOnesKeepTheQueue(GameTestHelper h) throws IOException {
        Path folder = provision(queued(5), queued(6), queued(7));
        for (int id = 5; id <= 7; id++) {
            String name = String.format("%02d.json", id);
            h.assertTrue(read(folder.resolve(name)).equals(bundled(id)), "Untouched copy " + id + " was not branched");
            h.assertTrue(read(folder.resolve(name + ".pre-branch.bak")).equals(queued(id)), "Backup of " + id + " missing");
        }
        StoryQuestDefaults.writeIfMissing(folder.getParent().getParent());
        h.assertTrue(read(folder.resolve("05.json.pre-branch.bak")).equals(queued(5)), "A second load overwrote the backup");

        var title = queued(6);
        title.addProperty("title", "custom.title");
        var own = queued(7);
        own.getAsJsonObject("prerequisites").getAsJsonArray("conditions").remove(0);
        Path edited = provision(title, own);
        h.assertTrue(read(edited.resolve("06.json")).equals(title) && read(edited.resolve("07.json")).equals(own)
                && !Files.exists(edited.resolve("06.json.pre-branch.bak")) && !Files.exists(edited.resolve("07.json.pre-branch.bak")),
                "An edited copy was overwritten");
        h.succeed();
    }

    /** A copy from before stages, SP prizes and checkpoints is old in prerequisites too. */
    @GameTest(template = "empty", batch = "society_branch")
    public static void copiesFromBeforeTheStagesAlsoBranch(GameTestHelper h) throws IOException {
        var copies = new JsonObject[2];
        for (int id = 5; id <= 6; id++) {
            var old = queued(id);
            old.addProperty("version", 1);
            old.getAsJsonArray("objectives").remove(0);
            old.remove("rewards");
            copies[id - 5] = old;
        }
        Path folder = provision(copies);
        for (int id = 5; id <= 6; id++) {
            String name = String.format("%02d.json", id);
            h.assertTrue(read(folder.resolve(name)).equals(bundled(id)), "Legacy copy " + id + " was not migrated");
            h.assertTrue(read(folder.resolve(name + ".pre-stages.bak")).equals(copies[id - 5]), "Backup of " + id + " missing");
        }
        h.succeed();
    }
}
