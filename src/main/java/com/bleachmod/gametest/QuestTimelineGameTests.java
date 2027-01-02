package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The journal's mission line model (M14-05A/C): states, orders outside the arcs, locked arcs and filler position. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class QuestTimelineGameTests {
    private static final String ARC_A = "tl_arc_a";
    private static final String ARC_B = "tl_arc_b";
    private static final String CHAIN = "tl_chain";
    private static final String ORDER = "tl_order";

    /** Registers a small catalog (two arcs, a chain, an order) and restores the real one on close. */
    private static final class Fixture implements AutoCloseable {
        private final String sagas = QuestRegistry.serializeSagas();
        private final String quests = QuestRegistry.serializeQuests();

        Fixture() {
            JsonArray sagaList = new JsonArray();
            sagaList.add(saga(ARC_A, "", 1));
            sagaList.add(saga(ARC_B, ARC_A, 2));
            sagaList.add(saga(CHAIN, "", 0));
            JsonArray questList = new JsonArray();
            questList.add(quest(ARC_A, 1, "MAIN"));
            questList.add(quest(ARC_A, 2, "FILLER"));
            questList.add(quest(ARC_A, 3, "MAIN"));
            questList.add(quest(ARC_A, 4, "ORIGINAL"));
            questList.add(quest(ARC_A, 5, "MAIN"));
            questList.add(quest(ARC_B, 1, "MAIN"));
            questList.add(quest(CHAIN, 1, "MAIN"));
            JsonObject order = quest(null, 0, "SIDE");
            order.addProperty("id", ORDER);
            order.addProperty("repeatable", true);
            questList.add(order);
            QuestRegistry.installServer(QuestRegistry.parse(sagaList.toString(), questList.toString()));
        }

        @Override
        public void close() {
            QuestRegistry.installServer(QuestRegistry.parse(sagas, quests));
        }
    }

    private static JsonObject saga(String id, String previous, int era) {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        json.addProperty("name", "bleachmod.saga." + id);
        JsonObject requirements = new JsonObject();
        requirements.addProperty("previousSaga", previous);
        json.add("requirements", requirements);
        json.addProperty("questFolder", id);
        if (era > 0) json.addProperty("era", era);
        return json;
    }

    private static JsonObject quest(String sagaId, int id, String line) {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        if (sagaId != null) json.addProperty("sagaId", sagaId);
        json.addProperty("title", "tl.quest." + sagaId + "." + id);
        json.addProperty("line", line);
        JsonObject objective = new JsonObject();
        objective.addProperty("type", "KILL");
        objective.addProperty("entity", "minecraft:zombie");
        objective.addProperty("count", 1);
        JsonArray objectives = new JsonArray();
        objectives.add(objective);
        json.add("objectives", objectives);
        JsonObject reward = new JsonObject();
        reward.addProperty("type", "TPS");
        reward.addProperty("amount", 1);
        JsonArray rewards = new JsonArray();
        rewards.add(reward);
        json.add("rewards", rewards);
        return json;
    }

    private static PlayerData player() {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        return data;
    }

    private static String key(String saga, int id) { return saga + ":" + id; }

    private static void accept(PlayerData data, String key) {
        data.getPlayerQuestData().acceptQuest(key, QuestRegistry.getQuest(key));
    }

    /** Finishes a quest; {@code claimed} also takes its reward so it reads COMPLETED instead of CLAIMABLE. */
    private static void finish(PlayerData data, String key, boolean claimed) {
        accept(data, key);
        data.getPlayerQuestData().completeQuest(key);
        if (claimed) {
            var progress = data.getPlayerQuestData().getProgress(key);
            for (int i = 0; i < QuestRegistry.getQuest(key).getRewards().size(); i++) progress.claimReward(i);
        }
    }

    private static QuestTimeline.Group group(PlayerData data, String id) {
        return QuestTimeline.build(data).stream().filter(g -> g.id().equals(id)).findFirst().orElse(null);
    }

    private static QuestTimeline.State state(PlayerData data, String saga, String key) {
        return group(data, saga).entries().stream().filter(e -> e.key().equals(key)).findFirst().orElseThrow().state();
    }

    @GameTest(template = "empty")
    public static void everyStateIsReportedForItsMission(GameTestHelper helper) {
        try (var fixture = new Fixture()) {
            PlayerData data = player();
            var q = data.getPlayerQuestData();
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 1)) == QuestTimeline.State.AVAILABLE, "First mission should be available");
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 3)) == QuestTimeline.State.LOCKED, "Second canon mission should wait for the first");
            accept(data, key(ARC_A, 1));
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 1)) == QuestTimeline.State.ACCEPTED, "Accepted mission lost its state");
            q.completeQuest(key(ARC_A, 1));
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 1)) == QuestTimeline.State.CLAIMABLE, "Reward not taken must read CLAIMABLE");
            q.getProgress(key(ARC_A, 1)).claimReward(0);
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 1)) == QuestTimeline.State.COMPLETED, "Claimed mission must read COMPLETED");
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 5)) == QuestTimeline.State.LOCKED, "Later mission opened too early");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ordersStayOutOfTheArcs(GameTestHelper helper) {
        try (var fixture = new Fixture()) {
            PlayerData data = player();
            var groups = QuestTimeline.build(data);
            for (var g : groups) {
                boolean hasOrder = g.entries().stream().anyMatch(e -> e.key().equals(ORDER));
                helper.assertTrue(hasOrder == (g.kind() == QuestTimeline.Kind.ORDERS), "Order found in " + g.id());
            }
            helper.assertTrue(groups.get(groups.size() - 1).kind() == QuestTimeline.Kind.ORDERS, "Orders must close the left column");
            helper.assertTrue(groups.get(0).kind() == QuestTimeline.Kind.ARC && groups.get(1).kind() == QuestTimeline.Kind.ARC
                    && groups.get(2).kind() == QuestTimeline.Kind.ZANPAKUTO, "Column order must be arcs, then Zanpakuto, then orders");
            helper.assertTrue(group(data, ARC_A).entries().stream().noneMatch(e -> e.quest().isOrder()), "An arc holds a repeatable quest");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zanpakutoAndOrdersAreAlwaysPresent(GameTestHelper helper) {
        try (var fixture = new Fixture()) {
            PlayerData data = player();
            // A brand-new player: no arcs, no chains, no orders. Both sections still exist, with an empty state.
            var groups = QuestTimeline.build(data, List.of(), List.of());
            helper.assertTrue(groups.size() == 2, "Empty journal must still list Zanpakuto and Orders: " + groups.size());
            helper.assertTrue(groups.get(0).kind() == QuestTimeline.Kind.ZANPAKUTO && groups.get(0).isEmptyState()
                    && "screen.bleachmod.journal.empty.zanpakuto".equals(groups.get(0).emptyKey()), "Zanpakuto empty state missing");
            helper.assertTrue(groups.get(1).kind() == QuestTimeline.Kind.ORDERS && groups.get(1).isEmptyState()
                    && "screen.bleachmod.journal.empty.orders".equals(groups.get(1).emptyKey()), "Orders empty state missing");
            // With the real registry the section is also there and never doubles up with a real chain.
            var real = QuestTimeline.build(data);
            helper.assertTrue(real.stream().anyMatch(g -> g.kind() == QuestTimeline.Kind.ZANPAKUTO), "Zanpakuto section missing");
            helper.assertTrue(real.get(real.size() - 1).kind() == QuestTimeline.Kind.ORDERS, "Orders section missing");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lockedArcShowsOnlyItsRequirement(GameTestHelper helper) {
        try (var fixture = new Fixture()) {
            PlayerData data = player();
            var locked = group(data, ARC_B);
            helper.assertTrue(!locked.unlocked() && locked.entries().isEmpty(), "A locked arc must not list its missions");
            helper.assertTrue(locked.requirementSaga() != null && ARC_A.equals(locked.requirementSaga().getId()),
                    "A locked arc must name the previous saga as its requirement");
            for (int id : new int[]{1, 2, 3, 4, 5}) finish(data, key(ARC_A, id), true);
            helper.assertTrue(group(data, ARC_B).unlocked(), "Finishing the previous arc must open the next one");
            helper.assertTrue(state(data, ARC_B, key(ARC_B, 1)) == QuestTimeline.State.AVAILABLE, "First mission of the new arc should be available");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fillerSitsInPlaceAndNeverBlocks(GameTestHelper helper) {
        try (var fixture = new Fixture()) {
            PlayerData data = player();
            List<String> keys = group(data, ARC_A).entries().stream().map(QuestTimeline.Entry::key).toList();
            helper.assertTrue(keys.equals(List.of(key(ARC_A, 1), key(ARC_A, 2), key(ARC_A, 3), key(ARC_A, 4), key(ARC_A, 5))),
                    "Filler and original missions must keep their place in the line: " + keys);
            var entries = group(data, ARC_A).entries();
            helper.assertTrue(entries.get(1).line() == QuestLine.FILLER && entries.get(1).tagged()
                    && entries.get(3).line() == QuestLine.ORIGINAL && entries.get(3).tagged() && !entries.get(0).tagged(),
                    "Only filler and original carry a tag");
            finish(data, key(ARC_A, 1), true);
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 2)) == QuestTimeline.State.AVAILABLE, "Filler should open after its predecessor");
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 3)) == QuestTimeline.State.AVAILABLE,
                    "A canon mission must not wait for the filler before it");
            finish(data, key(ARC_A, 3), true);
            helper.assertTrue(state(data, ARC_A, key(ARC_A, 5)) == QuestTimeline.State.AVAILABLE
                    || state(data, ARC_A, key(ARC_A, 4)) == QuestTimeline.State.AVAILABLE, "The line stalled behind an optional mission");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pendingStarterAsauchiCountsAsClaimable(GameTestHelper helper) {
        PlayerData data = player();
        Quest opening = QuestRegistry.getQuest(RukiaOpeningQuest.KEY);
        helper.assertTrue(opening != null, "Opening quest missing from the catalog");
        finish(data, RukiaOpeningQuest.KEY, true);
        var group = QuestTimeline.build(data).stream().filter(g -> g.entries().stream().anyMatch(e -> e.key().equals(RukiaOpeningQuest.KEY)))
                .findFirst().orElseThrow();
        var entry = group.entries().stream().filter(e -> e.key().equals(RukiaOpeningQuest.KEY)).findFirst().orElseThrow();
        helper.assertTrue(entry.state() == QuestTimeline.State.CLAIMABLE, "Every reward claimed but the Asauchi pending must stay CLAIMABLE");
        helper.assertTrue(group.hasClaimable(), "The group must flag its pending reward");
        data.getPlayerQuestData().getProgress(RukiaOpeningQuest.KEY).markStarterAsauchiGranted();
        helper.assertTrue(QuestTimeline.state(data, opening) == QuestTimeline.State.COMPLETED, "Delivered Asauchi must close the mission");
        helper.succeed();
    }

    // ---- QuestTimeline.where: journal "Where" and HUD Track share one decision ----

    private static final BlockPos CEMETERY_RUKIA = new BlockPos(100, 70, 200);
    private static final BlockPos HOUSE_ORIGIN = new BlockPos(10, 64, 10);

    private static KarakuraSites sites(boolean cemetery, boolean house) {
        KarakuraSites sites = new KarakuraSites();
        if (cemetery) sites.put(StorySite.CEMETERY, Level.OVERWORLD, new BlockPos(90, 64, 190),
                Map.of("npc:rukia", CEMETERY_RUKIA), false);
        if (house) sites.put(StorySite.ICHIGO_HOUSE, Level.OVERWORLD, HOUSE_ORIGIN, Map.of(), false);
        return sites;
    }

    private static QuestWaypoint waypoint(String npc, BlockPos pos) {
        return new QuestWaypoint(new UUID(1L, 2L), npc, new ResourceLocation("minecraft", "overworld"), pos);
    }

    private static Quest story(String key) {
        Quest quest = QuestRegistry.getQuest(key);
        if (quest == null || !quest.isStory()) throw new IllegalStateException("Story quest missing: " + key);
        return quest;
    }

    private static final String CEMETERY_QUEST = "shinigami_substitute:5";

    @GameTest(template = "empty")
    public static void whereOfferedWithSiteTalksAtTheMarker(GameTestHelper helper) {
        var where = QuestTimeline.where(story(CEMETERY_QUEST), QuestStatus.NOT_STARTED, null, sites(true, false));
        helper.assertTrue(where.kind() == QuestTimeline.WhereKind.TALK_AT, "Offered mission with a site must be TALK_AT, got " + where.kind());
        helper.assertTrue(where.pos() != null && where.pos().pos().equals(CEMETERY_RUKIA)
                && where.pos().dimension().equals(Level.OVERWORLD), "TALK_AT must point at the site marker");
        helper.assertTrue(where.nameKey().equals("entity.bleachmod.npc_rukia"), "Wrong NPC name key " + where.nameKey());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereAcceptedWaypointBeatsTheSite(GameTestHelper helper) {
        BlockPos at = new BlockPos(-40, 70, 12);
        var where = QuestTimeline.where(story(CEMETERY_QUEST), QuestStatus.ACCEPTED, waypoint("rukia", at), sites(true, false));
        helper.assertTrue(where.kind() == QuestTimeline.WhereKind.TRACK_WAYPOINT, "Waypoint must win, got " + where.kind());
        helper.assertTrue(where.pos() != null && where.pos().pos().equals(at), "Waypoint position expected");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereAcceptedWithoutWaypointUsesTheTargetSite(GameTestHelper helper) {
        var where = QuestTimeline.where(story(CEMETERY_QUEST), QuestStatus.ACCEPTED, null, sites(true, false));
        helper.assertTrue(where.kind() == QuestTimeline.WhereKind.TALK_AT && where.pos() != null
                && where.pos().pos().equals(CEMETERY_RUKIA), "Accepted without waypoint must fall back to the target site");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereWithoutSiteIsUnknownWithTheName(GameTestHelper helper) {
        var where = QuestTimeline.where(story(CEMETERY_QUEST), QuestStatus.NOT_STARTED, null, sites(false, false));
        helper.assertTrue(where.kind() == QuestTimeline.WhereKind.UNKNOWN && where.pos() == null
                && where.nameKey().equals("entity.bleachmod.npc_rukia"), "No site must give UNKNOWN with the name");
        var accepted = QuestTimeline.where(story(CEMETERY_QUEST), QuestStatus.ACCEPTED, null, sites(false, false));
        helper.assertTrue(accepted.kind() == QuestTimeline.WhereKind.UNKNOWN && accepted.pos() == null, "Accepted without site must be UNKNOWN");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereHouseContextResolvesByTheRukiaOffset(GameTestHelper helper) {
        // The opening mission targets karakura_inicio; Rukia stands at the house origin plus RUKIA_OFFSET.
        var where = QuestTimeline.where(story(RukiaOpeningQuest.KEY), QuestStatus.ACCEPTED, null, sites(false, true));
        BlockPos expected = HOUSE_ORIGIN.offset(RukiaHouseEncounter.RUKIA_OFFSET);
        helper.assertTrue(where.kind() == QuestTimeline.WhereKind.TALK_AT && where.pos() != null
                && where.pos().pos().equals(expected) && where.pos().dimension().equals(Level.OVERWORLD),
                "karakura_inicio must resolve to origin + RUKIA_OFFSET, got " + where);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereKonUsesTheSchoolMarkerName(GameTestHelper helper) {
        Quest kon = story(KonSchoolQuest.KEY);
        var plain = QuestTimeline.where(kon, QuestStatus.ACCEPTED, null, sites(true, true));
        helper.assertTrue(plain.kind() == QuestTimeline.WhereKind.SPECIAL_MARKER
                && plain.nameKey().equals("bleachmod.story.sub_04.school_marker"), "Kon without waypoint: school marker, got " + plain);
        BlockPos at = new BlockPos(5, 70, 5);
        var hollow = QuestTimeline.where(kon, QuestStatus.ACCEPTED, waypoint(KonSchoolQuest.HOLLOW_WAYPOINT, at), sites(true, true));
        helper.assertTrue(hollow.kind() == QuestTimeline.WhereKind.SPECIAL_MARKER && hollow.nameKey().equals("entity.bleachmod.hollow")
                && hollow.pos() != null && hollow.pos().pos().equals(at), "Kon hollow waypoint: hollow name at the waypoint");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereShriekerUsesItsOwnName(GameTestHelper helper) {
        BlockPos at = new BlockPos(7, 70, 9);
        var where = QuestTimeline.where(story(RukiaOpeningQuest.CHAD_KEY), QuestStatus.ACCEPTED,
                waypoint(RukiaOpeningQuest.SHRIEKER_ACTOR, at), sites(true, true));
        helper.assertTrue(where.kind() == QuestTimeline.WhereKind.SPECIAL_MARKER
                && where.nameKey().equals("entity.bleachmod.story_shrieker") && where.pos() != null && where.pos().pos().equals(at),
                "Shrieker waypoint must keep its name, got " + where);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereCampaignMarkersKeepTheirNames(GameTestHelper helper) {
        Quest quest = story(CEMETERY_QUEST);
        helper.assertTrue(CampaignMission.manages(quest), "The cemetery mission is expected to be a campaign encounter");
        BlockPos at = new BlockPos(30, 70, 31);
        var checkpoint = QuestTimeline.where(quest, QuestStatus.ACCEPTED, waypoint(CampaignMission.CHECKPOINT_MARKER, at), sites(true, false));
        var finish = QuestTimeline.where(quest, QuestStatus.ACCEPTED, waypoint(CampaignMission.FINISH_MARKER, at), sites(true, false));
        helper.assertTrue(checkpoint.kind() == QuestTimeline.WhereKind.SPECIAL_MARKER
                && checkpoint.nameKey().equals("hud.bleachmod.campaign.checkpoint") && checkpoint.pos().pos().equals(at),
                "Checkpoint marker name/position, got " + checkpoint);
        helper.assertTrue(finish.kind() == QuestTimeline.WhereKind.SPECIAL_MARKER
                && finish.nameKey().equals("hud.bleachmod.campaign.finish"), "Finish marker name, got " + finish);
        helper.succeed();
    }
}
