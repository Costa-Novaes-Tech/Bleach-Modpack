package com.bleachmod.common.quest;

import com.bleachmod.Reference;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.data.StatusData;
import com.bleachmod.common.order.OrderEligibility;
import com.bleachmod.common.order.OrderProgression;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.entity.QuestNpcEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What an NPC has to talk about with one player: the subjects in the order they are offered, and for each the line in
 * the box, the only thing that can be done about it and why it cannot yet. No client classes: the talk screen draws
 * this and the GameTests read it. The server still validates every action on its own.
 */
public final class NpcTalk {
    /** Squared: the server refuses talking actions beyond six blocks. */
    public static final double REACH_SQR = 36.0D;

    public enum Kind { MISSION, SHUNPO, LURE }

    /** Declared in the order the subjects are listed; LEARNED only shows when there is nothing else. */
    public enum State { ACTIVE, AVAILABLE, LOCKED, LEARNED }

    public enum Command { ACCEPT, BEGIN, LEARN, TRADE }

    /**
     * @param detail  second line of the reply: why it is locked, or what it asks for
     * @param cost    text at the right of the reply
     * @param closes  the box closes once it is sent (a fight or a task begins)
     * @param claims  the reward is claimed as soon as the mission arrives completed
     */
    public record Action(Command command, Component label, boolean enabled, Component detail, Component cost,
                         boolean closes, boolean claims) {}

    /**
     * @param quest    only for missions
     * @param speech   what the box says while this subject is open
     * @param ownLine  false when the box shows the mission's description for lack of a line of the NPC
     * @param notice   the whole reason a mission is held back, for the parchment; the reply has a short one
     * @param action   null when there is nothing to do about it here
     */
    public record Topic(Kind kind, State state, Quest quest, Component speech, boolean ownLine, Component notice,
                        Action action) {
        public String id() { return quest == null ? kind.name() : quest.getQuestKey(); }
    }

    private NpcTalk() {}

    /** What the player has on them that changes a talk: mask fragments, the cannon orb and a free slot for it. */
    public record Pockets(int fragments, boolean sphere, boolean room) {}

    public static List<Topic> topics(PlayerData data, QuestNpcEntity npc, int fragments) {
        return topics(data, npc, new Pockets(fragments, false, true));
    }

    public static List<Topic> topics(PlayerData data, QuestNpcEntity npc, Pockets pockets) {
        List<Topic> missions = new ArrayList<>();
        for (Quest quest : offered(data, npc)) {
            QuestProgress progress = data.getPlayerQuestData().getProgress(quest.getQuestKey());
            QuestStatus status = data.getPlayerQuestData().getStatus(quest.getQuestKey());
            // Finished missions stay in the journal; a repeatable one that can be taken again comes back.
            if (status == QuestStatus.SUCCESS && !QuestAvailabilityChecker.isAvailable(data, quest.getQuestKey())) continue;
            missions.add(mission(data, npc, quest, progress, pockets));
        }
        List<Topic> result = new ArrayList<>();
        if ("yoruichi".equals(npc.getNpcId())) {
            boolean learned = data.getSkills().getLevel("shunpo") >= 1;
            if (!learned) result.add(shunpo(data));
            else if (missions.isEmpty()) result.add(learnedShunpo(false));
        }
        result.addAll(missions);
        if ("urahara".equals(npc.getNpcId()) && Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())
                && data.getPlayerQuestData().isCompleted(OrderEligibility.LURE_UNLOCK_KEY)) result.add(lure(pockets.fragments()));
        result.sort(Comparator.comparing(Topic::state));
        return result;
    }

    private static List<Quest> offered(PlayerData data, QuestNpcEntity npc) {
        return QuestRegistry.questsForNpc(npc.getNpcId()).stream()
                .filter(q -> QuestAvailabilityChecker.isOfferedBy(q, npc) && QuestAvailabilityChecker.isVisible(data, q))
                .sorted(Comparator.comparingInt(Quest::getHudPriority)).toList();
    }

    // ---- missions ----

    private static Topic mission(PlayerData data, QuestNpcEntity npc, Quest quest, QuestProgress progress, Pockets pockets) {
        boolean compatible = progress == null || progress.matchesDefinition(quest);
        boolean accepted = progress != null && progress.getStatus() == QuestStatus.ACCEPTED;
        boolean available = compatible && QuestAvailabilityChecker.isAvailable(data, quest.getQuestKey());
        Component pending = StoryQuestService.pendingReason(quest);
        Component notice = !compatible ? Component.translatable("message.bleachmod.quest.changed") : pending;

        State state;
        Action action;
        if (accepted) {
            state = State.ACTIVE;
            action = compatible ? proceed(npc, quest, progress, pending == null ? null : shortReason("pending"), pockets)
                    : begin(Component.translatable("screen.bleachmod.journal.start"), shortReason("changed"), false, false);
        } else {
            state = available && pending == null ? State.AVAILABLE : State.LOCKED;
            Component reason = !compatible ? shortReason("changed") : pending != null ? shortReason("pending")
                    : available ? null : shortReason("locked");
            if (notice == null && !available) notice = Component.translatable("screen.bleachmod.quest_locked");
            action = new Action(Command.ACCEPT, Component.translatable("screen.bleachmod.npc_talk.accept"),
                    reason == null, reason, null, false, false);
        }

        boolean cannon = accepted && compatible && pending == null
                && CampaignMission.Activity.forQuest(quest) == CampaignMission.Activity.CANNON;
        boolean ownLine = RukiaOpeningQuest.isStaged(quest) || cannon;
        Component speech = cannon ? kukaku(quest, progress, pockets) : Component.translatable(ownLine
                ? RukiaOpeningQuest.textPrefix(quest) + "dialogue_" + (accepted ? RukiaOpeningQuest.stage(progress) : 0)
                : quest.getDescription());
        return new Topic(Kind.MISSION, state, quest, speech, ownLine, notice, action);
    }

    /** The next step of an accepted mission that is taken by talking, or null. */
    /** Kukaku's line while the cannon mission runs: handing the orb over, after it was lost, or ready to fire. */
    private static Component kukaku(Quest quest, QuestProgress progress, Pockets pockets) {
        int stage = CampaignMission.stage(quest, progress);
        String line = !pockets.sphere() && (stage > 0 || progress.getSphereGauge() != null) ? "lost" : stage > 0 ? "ready" : "give";
        return Component.translatable("bleachmod.dialogue.kukaku.sphere." + line);
    }

    private static Action proceed(QuestNpcEntity npc, Quest quest, QuestProgress progress, Component pending, Pockets pockets) {
        boolean waiting = !progress.isEncounterStarted();
        if (CampaignMission.manages(quest)) {
            if (!waiting || !quest.isStory() || !CampaignMission.startsAtNpc(quest)
                    || !CampaignMission.isBoundGiver(quest, progress, npc)) return null;
            int stage = CampaignMission.stage(quest, progress);
            if (CampaignMission.Activity.forQuest(quest) == CampaignMission.Activity.CANNON) {
                if (pockets.sphere()) return stage == 0 ? null
                        : begin(Component.translatable("screen.bleachmod.campaign.launch"), pending, true, false);
                String take = stage == 0 && progress.getSphereGauge() == null ? "take_sphere" : "take_sphere_again";
                return begin(Component.translatable("screen.bleachmod.campaign." + take),
                        pending != null ? pending : pockets.room() ? null : shortReason("no_room"), true, false);
            }
            String label = stage != 1 ? "screen.bleachmod.journal.start" : "screen.bleachmod.campaign.duel";
            return begin(Component.translatable(label), pending, true, false);
        }
        if (RukiaOpeningQuest.isStaged(quest)) {
            if (!RukiaOpeningQuest.canTalk(progress, npc, quest.getQuestKey())) return null;
            boolean retry = RukiaOpeningQuest.isRetryPending(progress);
            if (!RukiaOpeningQuest.isChad(quest) && RukiaOpeningQuest.stage(progress) == 2)
                return begin(Component.translatable(RukiaOpeningQuest.textPrefix(quest) + "receive"), null, false, true);
            return begin(Component.translatable(retry ? "bleachmod.story.sub_01.retry" : "bleachmod.story.sub_01.fight"),
                    pending, true, false);
        }
        if (!quest.isStory() || !waiting) return null;
        if (KonSchoolQuest.isStaged(quest))
            return begin(Component.translatable("bleachmod.story.sub_04.go_to_school"),
                    Component.translatable("bleachmod.story.sub_04.school"), false, false);
        return begin(Component.translatable("screen.bleachmod.journal.start"), pending, false, false);
    }

    private static Component shortReason(String reason) {
        return Component.translatable("screen.bleachmod.npc_talk.reason." + reason);
    }

    private static Action begin(Component label, Component reason, boolean closes, boolean claims) {
        return new Action(Command.BEGIN, label, reason == null, reason, null, closes, claims);
    }

    /** The SP a mission pays, for its line in the list; 0 when it pays none. */
    public static int sp(Quest quest) {
        return (int) quest.getRewards().stream().filter(TpsReward.class::isInstance).mapToDouble(r -> ((TpsReward) r).getAmount()).sum();
    }

    // ---- Shunpo ----

    public static int missingDodges(PlayerData data) {
        return Math.max(0, StatusData.SHUNPO_REQUIRED_DODGES - data.getStatus().getDodgePracticeCount());
    }

    public static Component missingDodgesText(int missing) {
        return missing > 1 ? Component.translatable("screen.bleachmod.npc_talk.dodges_missing", missing)
                : Component.translatable(missing == 1 ? "screen.bleachmod.npc_talk.dodge_missing"
                : "screen.bleachmod.npc_talk.dodges_ready");
    }

    /** "100 SP · you have N". */
    public static MutableComponent spText(PlayerData data) {
        return Component.translatable("screen.bleachmod.npc_talk.sp_have", ProgressionService.SHUNPO_COST,
                (int) Math.floor(data.getResources().getTrainingPoints()));
    }

    private static Topic shunpo(PlayerData data) {
        boolean shinigami = Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace());
        int missing = missingDodges(data);
        boolean sp = data.getResources().getTrainingPoints() >= ProgressionService.SHUNPO_COST;
        boolean rested = !data.getResources().isStaminaExhausted();
        String line = !shinigami ? "not_shinigami" : missing > 0 ? "dodges_" + data.getStatus().getDodgePracticeCount()
                : !sp ? "no_sp" : !rested ? "no_stamina" : "ready";
        Component reason = !shinigami ? Component.translatable("screen.bleachmod.npc_talk.only_shinigami")
                : missing > 0 ? missingDodgesText(missing)
                : !sp ? spText(data)
                : !rested ? Component.translatable("screen.bleachmod.npc_talk.no_stamina") : null;
        Action learn = new Action(Command.LEARN, Component.translatable("screen.bleachmod.npc_talk.learn_shunpo"),
                reason == null, reason,
                Component.translatable("screen.bleachmod.npc_talk.sp", ProgressionService.SHUNPO_COST), false, false);
        return new Topic(Kind.SHUNPO, reason == null ? State.AVAILABLE : State.LOCKED, null, yoruichi(line), true, null, learn);
    }

    /** The subject of a Shunpo already learned, also shown right after learning it. */
    public static Topic learnedShunpo(boolean justNow) {
        return new Topic(Kind.SHUNPO, State.LEARNED, null, yoruichi(justNow ? "learned_now" : "learned"), true, null, null);
    }

    private static Component yoruichi(String line) {
        return Component.translatable("bleachmod.dialogue.yoruichi.shunpo." + line);
    }

    // ---- Urahara's lure ----

    private static Topic lure(int fragments) {
        boolean enough = fragments >= OrderProgression.LURE_FRAGMENT_COST;
        Action trade = new Action(Command.TRADE, Component.translatable("screen.bleachmod.npc_talk.trade_lure"), enough,
                Component.translatable("screen.bleachmod.npc_talk.lure_cost", OrderProgression.LURE_FRAGMENT_COST, fragments),
                null, false, false);
        return new Topic(Kind.LURE, enough ? State.AVAILABLE : State.LOCKED, null,
                Component.translatable("bleachmod.dialogue.urahara.lure", OrderProgression.LURE_FRAGMENT_COST), true, null, trade);
    }

    // ---- choosing among several ----

    /** The line while the player chooses among several subjects, or when there is none. */
    public static Component listSpeech(String npcId, List<Topic> topics) {
        if (topics.isEmpty()) return Component.translatable("rukia".equals(npcId)
                ? "bleachmod.dialogue.rukia.nothing" : "screen.bleachmod.npc_quests.empty");
        if ("yoruichi".equals(npcId) && topics.stream().anyMatch(t -> t.kind() == Kind.SHUNPO))
            return Component.translatable("bleachmod.dialogue.yoruichi.train_or_mission");
        if ("rukia".equals(npcId)) return Component.translatable(topics.size() == 2
                ? "bleachmod.dialogue.rukia.two_requests" : "bleachmod.dialogue.rukia.many_requests");
        return Component.translatable("screen.bleachmod.npc_talk.choose");
    }
}
