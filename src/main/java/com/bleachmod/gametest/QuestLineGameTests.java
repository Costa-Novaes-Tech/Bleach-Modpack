package com.bleachmod.gametest;

import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestLine;
import com.bleachmod.common.quest.QuestParser;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.Saga;
import com.bleachmod.common.quest.StoryQuestDefaults;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Quest line / saga section fields (M14-05C): lenient defaults, explicit values, validation. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class QuestLineGameTests {
    private static JsonObject side(String id, String extra) {
        return JsonParser.parseString("{\"id\":\"" + id + "\",\"title\":\"T\",\"objectives\":[{\"type\":\"ITEM\","
                + "\"item\":\"minecraft:stone\",\"count\":1}]" + extra + "}").getAsJsonObject();
    }

    private static boolean rejected(Runnable action) {
        try { action.run(); return false; } catch (IllegalArgumentException expected) { return true; }
    }

    @GameTest(template = "empty")
    public static void oldCatalogLoadsWithLenientLineAndSectionDefaults(GameTestHelper helper) throws Exception {
        JsonObject catalog = StoryQuestDefaults.bundled();
        for (var s : catalog.getAsJsonArray("sagas")) { s.getAsJsonObject().remove("section"); s.getAsJsonObject().remove("arc_order"); }
        for (var q : catalog.getAsJsonArray("quests")) q.getAsJsonObject().remove("line");
        var snapshot = QuestRegistry.parse(catalog.getAsJsonArray("sagas").toString(), catalog.getAsJsonArray("quests").toString());
        for (Quest q : snapshot.quests().values()) {
            helper.assertTrue(q.getExplicitLine() == null, "Old quest got an explicit line: " + q.getQuestKey());
            helper.assertTrue(q.getLine() == QuestLine.MAIN, "Story quest not MAIN by default: " + q.getQuestKey());
        }
        Saga substitute = snapshot.sagas().get("shinigami_substitute");
        helper.assertTrue(substitute.getSection() == Saga.Section.ARC && substitute.getArcOrder() == 1, "Substitute default");
        Saga society = snapshot.sagas().get("shinigami_soul_society");
        helper.assertTrue(society.getSection() == Saga.Section.ARC && society.getArcOrder() == 2, "Soul Society default");
        for (String id : new String[]{"zanpakuto_benihime", "zanpakuto_senbonzakura"})
            helper.assertTrue(snapshot.sagas().get(id).getSection() == Saga.Section.ZANPAKUTO, "Zanpakuto default: " + id);
        helper.assertTrue(QuestParser.parseQuest(side("plain_side", ""), null).getLine() == QuestLine.SIDE, "Sidequest not SIDE by default");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void explicitLineIsReadAndSerialized(GameTestHelper helper) {
        Quest quest = QuestParser.parseQuest(side("filler_one", ",\"line\":\"filler\""), null);
        helper.assertTrue(quest.getExplicitLine() == QuestLine.FILLER && quest.getLine() == QuestLine.FILLER, "Line not read");
        helper.assertTrue("FILLER".equals(quest.toJson().get("line").getAsString()), "Line not serialized");
        Quest again = QuestParser.parseQuest(quest.toJson(), null);
        helper.assertTrue(again.getLine() == QuestLine.FILLER, "Line lost in round trip");
        helper.assertTrue(!QuestParser.parseQuest(side("no_line", ""), null).toJson().has("line"), "Implicit line was serialized");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lineDoesNotChangeProgressDefinition(GameTestHelper helper) {
        Quest plain = QuestParser.parseQuest(side("same_progress", ""), null);
        Quest tagged = QuestParser.parseQuest(side("same_progress", ",\"line\":\"ORIGINAL\""), null);
        helper.assertTrue(plain.progressDefinition().equals(tagged.progressDefinition()), "Line changed the progress identity");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unknownLineAndRepeatableMainAreRejected(GameTestHelper helper) {
        helper.assertTrue(rejected(() -> QuestParser.parseQuest(side("bad_line", ",\"line\":\"nonsense\""), null)), "Unknown line accepted");
        helper.assertTrue(rejected(() -> QuestParser.parseQuest(side("rep_main", ",\"repeatable\":true,\"line\":\"MAIN\""), null)),
                "Repeatable MAIN accepted");
        helper.assertTrue(QuestParser.parseQuest(side("rep_side", ",\"repeatable\":true,\"line\":\"SIDE\""), null).isOrder(), "Repeatable SIDE rejected");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mainQuestRequiringFillerIsRejected(GameTestHelper helper) {
        JsonObject catalog;
        try { catalog = StoryQuestDefaults.bundled(); } catch (Exception e) { throw new IllegalStateException(e); }
        String sagas = catalog.getAsJsonArray("sagas").toString();
        JsonArray quests = catalog.getAsJsonArray("quests").deepCopy();
        quests.add(side("filler_gate", ",\"line\":\"FILLER\""));
        String prereq = ",\"prerequisites\":{\"operator\":\"AND\",\"conditions\":[{\"type\":\"QUEST\",\"questId\":\"filler_gate\"}]}";
        JsonArray bad = quests.deepCopy();
        bad.add(side("main_after_filler", ",\"line\":\"MAIN\"" + prereq));
        helper.assertTrue(rejected(() -> QuestRegistry.parse(sagas, bad.toString())), "MAIN requiring FILLER accepted");
        JsonArray good = quests.deepCopy();
        good.add(side("side_after_filler", ",\"line\":\"SIDE\"" + prereq));
        QuestRegistry.parse(sagas, good.toString());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bundledCatalogDeclaresSectionsAndMainLine(GameTestHelper helper) throws Exception {
        JsonObject catalog = StoryQuestDefaults.bundled();
        var snapshot = QuestRegistry.parse(catalog.getAsJsonArray("sagas").toString(), catalog.getAsJsonArray("quests").toString());
        var sagas = snapshot.sagas();
        helper.assertTrue(sagas.get("shinigami_substitute").getSection() == Saga.Section.ARC
                && sagas.get("shinigami_substitute").getArcOrder() == 1, "substitute section");
        helper.assertTrue(sagas.get("shinigami_soul_society").getSection() == Saga.Section.ARC
                && sagas.get("shinigami_soul_society").getArcOrder() == 2, "soul_society section");
        helper.assertTrue(sagas.get("zanpakuto_benihime").getSection() == Saga.Section.ZANPAKUTO, "benihime section");
        helper.assertTrue(sagas.get("zanpakuto_senbonzakura").getSection() == Saga.Section.ZANPAKUTO, "senbonzakura section");
        for (var q : catalog.getAsJsonArray("quests"))
            helper.assertTrue("MAIN".equals(q.getAsJsonObject().get("line").getAsString()), "Story quest without line MAIN");
        for (Quest q : snapshot.quests().values())
            helper.assertTrue(q.getExplicitLine() == QuestLine.MAIN, "Explicit MAIN missing: " + q.getQuestKey());
        helper.succeed();
    }
}
