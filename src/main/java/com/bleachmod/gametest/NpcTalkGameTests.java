package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.order.OrderEligibility;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** What each NPC offers in the talk box, and that the server takes the actions the box sends. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class NpcTalkGameTests {
    private static final String OPENING = RukiaOpeningQuest.KEY;
    private static final String DRILL = "shinigami_soul_society:13";

    @GameTest(template = "empty")
    public static void rukiaOffersTheOpeningAndTheServerAcceptsIt(GameTestHelper helper) {
        var player = player(helper);
        var rukia = npc(helper.getLevel(), helper, "rukia", "karakura_inicio");
        var topic = only(helper, NpcTalk.topics(data(player), rukia, 0));
        helper.assertTrue(topic.kind() == NpcTalk.Kind.MISSION && topic.state() == NpcTalk.State.AVAILABLE && topic.ownLine(),
                "The opening is not offered");
        action(helper, topic, NpcTalk.Command.ACCEPT, true, "screen.bleachmod.npc_talk.accept");
        key(helper, topic.speech(), "bleachmod.story.sub_01.dialogue_0");
        // What QuestActionC2S.START does for a mission without a quest giver.
        helper.assertTrue(QuestRegistry.getQuest(OPENING).getQuestGiver().isBlank(), "The opening gained a quest giver");
        QuestService.startQuest(player, OPENING, null);
        var progress = data(player).getPlayerQuestData().getProgress(OPENING);
        helper.assertTrue(progress != null && progress.getStatus() == QuestStatus.ACCEPTED, "The server refused the acceptance");
        progress.setStoryTargetUuid(rukia.getUUID());
        topic = only(helper, NpcTalk.topics(data(player), rukia, 0));
        helper.assertTrue(topic.state() == NpcTalk.State.ACTIVE && topic.action().closes() && !topic.action().claims(),
                "The accepted opening does not lead to the fight");
        action(helper, topic, NpcTalk.Command.BEGIN, true, "bleachmod.story.sub_01.fight");
        rukia.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rukiaReturnReceivesAndTheRewardIsClaimed(GameTestHelper helper) {
        var player = player(helper);
        var rukia = npc(helper.getLevel(), helper, "rukia", "karakura_inicio");
        player.setPos(rukia.position());
        QuestService.startQuest(player, OPENING, null);
        var progress = data(player).getPlayerQuestData().getProgress(OPENING);
        progress.setStoryTargetUuid(rukia.getUUID());
        progress.setObjectiveProgress(0, 1);
        progress.setObjectiveProgress(1, 1);
        var topic = only(helper, NpcTalk.topics(data(player), rukia, 0));
        action(helper, topic, NpcTalk.Command.BEGIN, true, "bleachmod.story.sub_01.receive");
        helper.assertTrue(topic.action().claims() && !topic.action().closes(), "The return must stay open and claim");
        key(helper, topic.speech(), "bleachmod.story.sub_01.dialogue_2");
        // The two requests the box sends: BEGIN, then the journal's claim once the mission is completed.
        progress.setEncounterStarted(true);
        RukiaOpeningQuest.dialogue(player, rukia, OPENING);
        helper.assertTrue(data(player).getPlayerQuestData().isCompleted(OPENING), "The return did not complete the mission");
        helper.assertTrue(NpcTalk.topics(data(player), rukia, 0).isEmpty(), "A completed mission is still a subject");
        key(helper, NpcTalk.listSpeech("rukia", List.of()), "bleachmod.dialogue.rukia.nothing");
        QuestService.claimReward(player, OPENING, -1);
        helper.assertTrue(data(player).getPlayerQuestData().getProgress(OPENING).isStarterAsauchiGranted(), "No Asauchi");
        rukia.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void yoruichiExplainsWhatShunpoStillAsks(GameTestHelper helper) {
        var player = player(helper);
        var yoruichi = npc(helper.getLevel(), helper, "yoruichi", "");
        var data = data(player);
        data.getResources().addTrainingPoints(500);
        shunpo(helper, data, yoruichi, "dodges_0", false, "screen.bleachmod.npc_talk.dodges_missing");
        data.getStatus().recordValidDodge();
        shunpo(helper, data, yoruichi, "dodges_1", false, "screen.bleachmod.npc_talk.dodges_missing");
        helper.assertTrue(NpcTalk.missingDodges(data) == 2, "1 of 3 leaves 2");
        data.getStatus().recordValidDodge();
        shunpo(helper, data, yoruichi, "dodges_2", false, "screen.bleachmod.npc_talk.dodge_missing");
        data.getStatus().recordValidDodge();
        shunpo(helper, data, yoruichi, "ready", true, null);
        data.getResources().consumeTrainingPoints(data.getResources().getTrainingPoints());
        shunpo(helper, data, yoruichi, "no_sp", false, "screen.bleachmod.npc_talk.sp_have");
        data.getResources().addTrainingPoints(500);
        data.getResources().spendAllStamina();
        shunpo(helper, data, yoruichi, "no_stamina", false, "screen.bleachmod.npc_talk.no_stamina");
        data.getResources().fillStamina();
        data.getCharacter().setRace(Reference.RACE_QUINCY);
        shunpo(helper, data, yoruichi, "not_shinigami", false, "screen.bleachmod.npc_talk.only_shinigami");
        data.getCharacter().setRace(Reference.RACE_SHINIGAMI);
        helper.assertTrue(com.bleachmod.common.ProgressionService.purchaseSkill(data, "shunpo"), "The purchase the box asks for");
        var learned = only(helper, NpcTalk.topics(data, yoruichi, 0));
        helper.assertTrue(learned.state() == NpcTalk.State.LEARNED && learned.action() == null, "Learned has no action");
        key(helper, learned.speech(), "bleachmod.dialogue.yoruichi.shunpo.learned");
        yoruichi.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void yoruichiOfTheSoulSocietyShowsTrainingAndDrill(GameTestHelper helper) {
        // The GameTest server has no Soul Society: a catalog copy, only during this synchronous test, brings the drill here.
        String sagas = QuestRegistry.serializeSagas();
        String quests = QuestRegistry.serializeQuests();
        var copy = JsonParser.parseString(quests).getAsJsonArray();
        for (var entry : copy) {
            var json = entry.getAsJsonObject();
            if (json.has("story") && "MAIN-SS-PREP-01".equals(json.getAsJsonObject("story").get("id").getAsString()))
                json.getAsJsonObject("story").addProperty("dimension", "minecraft:overworld");
        }
        try {
            QuestRegistry.installServer(QuestRegistry.parse(sagas, copy.toString()));
            trainingAndDrill(helper);
        } finally {
            QuestRegistry.installServer(QuestRegistry.parse(sagas, quests));
        }
        helper.succeed();
    }

    private static void trainingAndDrill(GameTestHelper helper) {
        var player = player(helper);
        var data = data(player);
        QuestRegistry.sagaQuestKeys("shinigami_substitute").forEach(data.getPlayerQuestData()::completeQuest);
        QuestRegistry.sagaQuestKeys("shinigami_soul_society").stream()
                .takeWhile(k -> !k.equals(DRILL)).forEach(data.getPlayerQuestData()::completeQuest);
        var yoruichi = npc(helper.getLevel(), helper, "yoruichi", "ss_treino");
        data.getResources().addTrainingPoints(500);
        for (int i = 0; i < 3; i++) data.getStatus().recordValidDodge();

        var topics = NpcTalk.topics(data, yoruichi, 0);
        helper.assertTrue(topics.size() == 2 && topics.get(0).kind() == NpcTalk.Kind.SHUNPO
                && topics.get(1).kind() == NpcTalk.Kind.MISSION && DRILL.equals(topics.get(1).id()), "Training and drill: " + topics);
        var drill = topics.get(1);
        helper.assertTrue(drill.state() == NpcTalk.State.LOCKED && !drill.ownLine(), "A mission in preparation is locked");
        action(helper, drill, NpcTalk.Command.ACCEPT, false, "screen.bleachmod.npc_talk.accept");
        key(helper, drill.action().detail(), "screen.bleachmod.npc_talk.reason.pending");
        key(helper, drill.notice(), "message.bleachmod.story.pending");
        key(helper, NpcTalk.listSpeech("yoruichi", topics), "bleachmod.dialogue.yoruichi.train_or_mission");

        com.bleachmod.common.ProgressionService.purchaseSkill(data, "shunpo");
        var after = only(helper, NpcTalk.topics(data, yoruichi, 0));
        helper.assertTrue(after.kind() == NpcTalk.Kind.MISSION, "A learned training gives way to the mission");
    }

    @GameTest(template = "empty")
    public static void uraharaLureNeedsFragmentsAndComesAfterTheMission(GameTestHelper helper) {
        var player = player(helper);
        var data = data(player);
        var urahara = npc(helper.getLevel(), helper, "urahara", "karakura_loja");
        List.of(OPENING, RukiaOpeningQuest.ORIHIME_KEY, RukiaOpeningQuest.CHAD_KEY)
                .forEach(data.getPlayerQuestData()::completeQuest);
        helper.assertTrue(NpcTalk.topics(data, urahara, 6).stream().noneMatch(t -> t.kind() == NpcTalk.Kind.LURE),
                "The trade showed before it was unlocked");
        data.getPlayerQuestData().completeQuest(OrderEligibility.LURE_UNLOCK_KEY);

        var poor = NpcTalk.topics(data, urahara, 4);
        helper.assertTrue(poor.size() == 2 && poor.get(0).kind() == NpcTalk.Kind.MISSION && poor.get(1).kind() == NpcTalk.Kind.LURE
                && poor.get(1).state() == NpcTalk.State.LOCKED, "Order with 4 fragments: " + poor);
        action(helper, poor.get(1), NpcTalk.Command.TRADE, false, "screen.bleachmod.npc_talk.trade_lure");
        key(helper, poor.get(1).action().detail(), "screen.bleachmod.npc_talk.lure_cost");
        var rich = NpcTalk.topics(data, urahara, 6);
        action(helper, rich.get(1), NpcTalk.Command.TRADE, true, "screen.bleachmod.npc_talk.trade_lure");

        // In progress comes before available.
        data.getPlayerQuestData().acceptQuest(rich.get(0).id(), rich.get(0).quest());
        var accepted = NpcTalk.topics(data, urahara, 6);
        helper.assertTrue(accepted.get(0).state() == NpcTalk.State.ACTIVE && accepted.get(1).kind() == NpcTalk.Kind.LURE,
                "Order with a mission in progress: " + accepted);
        urahara.discard();
        helper.succeed();
    }

    private static void shunpo(GameTestHelper helper, PlayerData data, QuestNpcEntity yoruichi, String line, boolean enabled,
                               String reason) {
        var topic = only(helper, NpcTalk.topics(data, yoruichi, 0));
        helper.assertTrue(topic.kind() == NpcTalk.Kind.SHUNPO
                && topic.state() == (enabled ? NpcTalk.State.AVAILABLE : NpcTalk.State.LOCKED), "State at " + line);
        key(helper, topic.speech(), "bleachmod.dialogue.yoruichi.shunpo." + line);
        action(helper, topic, NpcTalk.Command.LEARN, enabled, "screen.bleachmod.npc_talk.learn_shunpo");
        if (reason != null) key(helper, topic.action().detail(), reason);
    }

    private static NpcTalk.Topic only(GameTestHelper helper, List<NpcTalk.Topic> topics) {
        helper.assertTrue(topics.size() == 1, "Expected one subject: " + topics);
        return topics.get(0);
    }

    private static void action(GameTestHelper helper, NpcTalk.Topic topic, NpcTalk.Command command, boolean enabled, String label) {
        var action = topic.action();
        helper.assertTrue(action != null && action.command() == command && action.enabled() == enabled,
                "Action " + command + " enabled=" + enabled + ": " + action);
        key(helper, action.label(), label);
    }

    private static void key(GameTestHelper helper, Component text, String key) {
        helper.assertTrue(text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals(key),
                "Expected " + key + ": " + text);
    }

    private static FakePlayer player(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "TalkQA"));
        data(player).initializeShinigami();
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        return player;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    /** Not added to the world: the talk only reads its id, context, dimension and position. */
    private static QuestNpcEntity npc(ServerLevel level, GameTestHelper helper, String id, String context) {
        var npc = ModEntities.questNpcs().get(id).get().create(level);
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        npc.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + .5);
        npc.setQuestContext(context);
        // The compass index is saved with the world; a talk test leaves nothing in it.
        QuestNpcLocations.get(level.getServer()).remove(npc.getUUID(), level.dimension().location());
        return npc;
    }
}
