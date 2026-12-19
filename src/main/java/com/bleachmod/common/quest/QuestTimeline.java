package com.bleachmod.common.quest;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.technique.FirstZanpakutoChoice;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Pure model of the journal's mission line (M14-05A/C). Client and server safe: it only reads the quest
 * registry and the player's data. Groups come in column order: arcs (by arc order), Zanpakuto chains and
 * finally "Orders", which holds the repeatable quests (and any quest outside a saga) away from the timeline.
 * The Zanpakuto section and Orders are always present: with nothing to show they carry an empty state.
 */
public final class QuestTimeline {
    private QuestTimeline() {}

    /** State of one mission dot. */
    public enum State { LOCKED, AVAILABLE, ACCEPTED, COMPLETED, CLAIMABLE }

    public enum Kind { ARC, ZANPAKUTO, ORDERS }

    /** One dot of the timeline. {@code state} never reads LOCKED for a quest the player already touched. */
    public record Entry(Quest quest, State state) {
        public String key() { return quest.getQuestKey(); }
        public QuestLine line() { return quest.getLine(); }
        /** Filler and Original carry a tag ("anime" / "Bleach Mod") next to the title. */
        public boolean tagged() { return line() == QuestLine.FILLER || line() == QuestLine.ORIGINAL; }
        public String tagKey() { return "bleachmod.quest_line.tag." + line().name().toLowerCase(java.util.Locale.ROOT); }
    }

    /**
     * A left-column entry. A locked arc has no entries: the screen shows "???" and the requirement, which is
     * the previous saga ({@code requirementSaga}, null when there is none).
     */
    public record Group(Kind kind, String id, String nameKey, boolean unlocked, Saga requirementSaga, List<Entry> entries) {
        public boolean hasClaimable() { return entries.stream().anyMatch(e -> e.state() == State.CLAIMABLE); }
        /** True for the always-present Zanpakuto / Orders entries while they hold nothing yet. */
        public boolean isEmptyState() { return kind != Kind.ARC && unlocked && entries.isEmpty(); }
        /** Lang key of the explanation shown when {@link #isEmptyState()} (null otherwise). */
        public String emptyKey() {
            if (!isEmptyState()) return null;
            return kind == Kind.ZANPAKUTO ? "screen.bleachmod.journal.empty.zanpakuto" : "screen.bleachmod.journal.empty.orders";
        }
    }

    public static final String ORDERS_ID = "orders";
    public static final String ZANPAKUTO_EMPTY_ID = "zanpakuto";

    public static List<Group> build(PlayerData data) {
        return build(data, QuestRegistry.allQuests(), QuestRegistry.allSagas());
    }

    public static List<Group> build(PlayerData data, Collection<Quest> quests, Collection<Saga> sagas) {
        List<Group> groups = new ArrayList<>();
        List<Saga> arcs = sagas.stream().filter(s -> s.getSection() == Saga.Section.ARC)
                .sorted(Comparator.comparingInt(Saga::getArcOrder).thenComparing(Saga::getId)).toList();
        List<Saga> chains = sagas.stream().filter(s -> s.getSection() == Saga.Section.ZANPAKUTO)
                .sorted(Comparator.comparingInt(Saga::getArcOrder).thenComparing(Saga::getId)).toList();
        for (Saga saga : arcs) groups.add(sagaGroup(data, saga, Kind.ARC, true));
        boolean chainShown = false;
        for (Saga saga : chains) {
            Group group = sagaGroup(data, saga, Kind.ZANPAKUTO, false);
            if (group != null) { groups.add(group); chainShown = true; }
        }
        if (!chainShown) groups.add(new Group(Kind.ZANPAKUTO, ZANPAKUTO_EMPTY_ID, "screen.bleachmod.journal.zanpakuto_section", true, null, List.of()));
        List<Entry> orders = new ArrayList<>();
        for (Quest quest : QuestTracking.orderedJournal(quests)) {
            if (inSagaTimeline(quest)) continue;
            if (!shown(data, quest)) continue;
            orders.add(new Entry(quest, state(data, quest)));
        }
        groups.add(new Group(Kind.ORDERS, ORDERS_ID, "screen.bleachmod.journal.orders", true, null, List.copyOf(orders)));
        return List.copyOf(groups);
    }

    /** Saga quests that are not repeatable live in their saga's timeline; everything else is an order. */
    private static boolean inSagaTimeline(Quest quest) {
        return quest.getType() == QuestType.SAGA && !quest.isOrder() && QuestRegistry.getSaga(quest.getSagaId()) != null;
    }

    private static Group sagaGroup(PlayerData data, Saga saga, Kind kind, boolean keepEmpty) {
        boolean unlocked = isUnlocked(data, saga);
        Saga requirement = saga.getPreviousSaga().isBlank() ? null : QuestRegistry.getSaga(saga.getPreviousSaga());
        List<Entry> entries = new ArrayList<>();
        if (unlocked) {
            for (String key : QuestRegistry.sagaQuestKeys(saga.getId())) {
                Quest quest = QuestRegistry.getQuest(key);
                if (quest == null || quest.isOrder() || !shown(data, quest)) continue;
                entries.add(new Entry(quest, state(data, quest)));
            }
        }
        if (!keepEmpty && entries.isEmpty()) return null;
        return new Group(kind, saga.getId(), saga.getName(), unlocked, requirement, List.copyOf(entries));
    }

    /** A saga is open when its predecessor is done, the player was given it, or any of its quests was touched. */
    public static boolean isUnlocked(PlayerData data, Saga saga) {
        if (data.getPlayerQuestData().isSagaUnlocked(saga.getId())) return true;
        if (QuestAvailabilityChecker.previousSagaComplete(data, saga.getId())) return true;
        for (String key : QuestRegistry.sagaQuestKeys(saga.getId())) {
            QuestProgress progress = data.getPlayerQuestData().getProgress(key);
            if (progress != null && progress.getStatus() != QuestStatus.NOT_STARTED) return true;
        }
        return false;
    }

    /**
     * Story quests are for Shinigami characters only; a locked future mission still shows (as a locked dot).
     * Hidden stubs (first Zanpakuto choice) appear only once touched, like the old list.
     */
    private static boolean shown(PlayerData data, Quest quest) {
        if (QuestAvailabilityChecker.isVisible(data, quest)) return true;
        if (!quest.isStory() || FirstZanpakutoChoice.isStubQuest(quest.getQuestKey())) return false;
        return data.getStatus().hasCreatedCharacter() && "shinigami".equals(data.getCharacter().getRace());
    }

    public static State state(PlayerData data, Quest quest) {
        QuestProgress progress = data.getPlayerQuestData().getProgress(quest.getQuestKey());
        QuestStatus status = data.getPlayerQuestData().getStatus(quest.getQuestKey());
        if (status == QuestStatus.SUCCESS) {
            if (hasPendingReward(quest, progress)) return State.CLAIMABLE;
            if (quest.isOrder() && available(data, quest)) return State.AVAILABLE;
            return State.COMPLETED;
        }
        if (status == QuestStatus.ACCEPTED) return State.ACCEPTED;
        return available(data, quest) ? State.AVAILABLE : State.LOCKED;
    }

    /** A finished quest with a reward not yet taken, or the starter Asauchi still waiting (M14-05B). */
    public static boolean hasPendingReward(Quest quest, QuestProgress progress) {
        if (progress == null || progress.getStatus() != QuestStatus.SUCCESS) return false;
        if (RukiaOpeningQuest.hasPendingStarterAsauchi(quest, progress)) return true;
        for (int i = 0; i < quest.getRewards().size(); i++) if (!progress.isRewardClaimed(i)) return true;
        return false;
    }

    /** Availability as the server decides it; the filler rule (M14-05C) lives in QuestAvailabilityChecker. */
    private static boolean available(PlayerData data, Quest quest) {
        return QuestAvailabilityChecker.isAvailable(data, quest.getQuestKey());
    }
}
