package com.bleachmod.common.quest;

import com.bleachmod.common.data.PlayerData;

import java.util.List;

public final class QuestAvailabilityChecker {
    private QuestAvailabilityChecker() {
    }

    public static boolean isAvailable(PlayerData data, String questKey) {
        if (!data.getStatus().hasCreatedCharacter()) {
            return false;
        }
        Quest quest = QuestRegistry.getQuest(questKey);
        if (quest == null) {
            return false;
        }
        // First-Zanpakuto stubs start only through the Inner World choice, never from an NPC or the panel.
        if (com.bleachmod.common.technique.FirstZanpakutoChoice.isStubQuest(questKey)) return false;
        var progress = data.getPlayerQuestData().getProgress(questKey);
        if (progress != null && !progress.matchesDefinition(quest)) return false;
        QuestStatus status = data.getPlayerQuestData().getStatus(questKey);
        if (status == QuestStatus.ACCEPTED || (status == QuestStatus.SUCCESS && (progress == null || !progress.canRepeat(quest)))) {
            return false;
        }
        if (status == QuestStatus.FAILED && !quest.isStory()) {
            return true;
        }
        if (quest.getType() == QuestType.SAGA) {
            if (!previousSagaComplete(data, quest.getSagaId())) {
                return false;
            }
            if (!previousSagaQuestComplete(data, quest)) {
                return false;
            }
        }
        return quest.getPrerequisites().evaluate(data);
    }

    public static boolean isVisible(PlayerData data, Quest quest) {
        if (!quest.isStory()) return true;
        if (com.bleachmod.common.technique.FirstZanpakutoChoice.isStubQuest(quest.getQuestKey()))
            return data != null && data.getPlayerQuestData().getStatus(quest.getQuestKey()) != QuestStatus.NOT_STARTED;
        if (data == null || !data.getStatus().hasCreatedCharacter()
                || !"shinigami".equals(data.getCharacter().getRace())) return false;
        if (data.getPlayerQuestData().getStatus(quest.getQuestKey()) != QuestStatus.NOT_STARTED) return true;
        return quest.getPrerequisites().evaluate(data) && previousSagaComplete(data, quest.getSagaId())
                && previousSagaQuestComplete(data, quest);
    }

    public static boolean isOfferedBy(Quest quest, com.bleachmod.entity.QuestNpcEntity npc) {
        String giver = quest.getQuestGiver();
        if (giver.isBlank() && RukiaOpeningQuest.isStaged(quest)) giver = quest.getStory().targetNpc();
        if (!giver.equals(npc.getNpcId()) || !npc.isAlive()) return false;
        // Unscoped legacy/test offers must not leak into a story representation of the character.
        if (!quest.isStory()) return npc.getQuestContext().isEmpty()
                && (!"rukia_npc_test".equals(quest.getQuestKey()) || npc.level().dimension() == net.minecraft.world.level.Level.OVERWORLD);
        return quest.getStory().offerContext().equals(npc.getQuestContext())
                && quest.getStory().dimension().equals(npc.level().dimension().location());
    }

    public static boolean previousSagaComplete(PlayerData data, String sagaId) {
        Saga saga = QuestRegistry.getSaga(sagaId);
        if (saga == null || saga.getPreviousSaga() == null || saga.getPreviousSaga().isBlank()) {
            return true;
        }
        List<String> previous = QuestRegistry.sagaQuestKeys(saga.getPreviousSaga());
        Saga previousSaga = QuestRegistry.getSaga(saga.getPreviousSaga());
        if (previousSaga != null && !previousSaga.getCompletionQuest().isBlank())
            return data.getPlayerQuestData().isCompleted(previousSaga.getCompletionQuest());
        if (previous.isEmpty()) {
            return true;
        }
        return previous.stream().allMatch(data.getPlayerQuestData()::isCompleted);
    }

    public static boolean previousSagaQuestComplete(PlayerData data, Quest quest) {
        List<String> order = QuestRegistry.sagaQuestKeys(quest.getSagaId());
        int index = order.indexOf(quest.getQuestKey());
        if (index <= 0) {
            return true;
        }
        // M14-05C: filler never blocks the other lines; only a filler chains to the quest right before it.
        boolean filler = quest.getLine() == QuestLine.FILLER;
        for (int i = index - 1; i >= 0; i--) {
            Quest previous = QuestRegistry.getQuest(order.get(i));
            if (!filler && previous != null && previous.getLine() == QuestLine.FILLER) continue;
            return data.getPlayerQuestData().isCompleted(order.get(i)) || branches(quest, order, i);
        }
        return true;
    }

    /** A prerequisite on an older quest of the same saga means the author branched: the prerequisites alone decide. */
    private static boolean branches(Quest quest, List<String> order, int previous) {
        for (var c : quest.getPrerequisites().getConditions()) {
            String key = switch (c.type()) { case QUEST -> c.questKey(); case SAGA_QUEST -> c.sagaId() + ":" + c.questId(); default -> null; };
            int index = key == null ? -1 : order.indexOf(key);
            if (index >= 0 && index < previous) return true;
        }
        return false;
    }
}
