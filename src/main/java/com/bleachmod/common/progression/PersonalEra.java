package com.bleachmod.common.progression;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.PlayerQuestData;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.Saga;
import com.bleachmod.common.quest.StoryQuestDefaults;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Phase 1.4 e: sagas raise the personal era (saga era + 1) when their completion quest is finished. */
public final class PersonalEra {
    private PersonalEra() {}

    /** Called after a quest was completed. Returns whether the personal era rose. */
    public static boolean onQuestCompleted(PlayerData data, String questKey) {
        for (Saga saga : QuestRegistry.allSagas())
            if (saga.getEra() > 0 && questKey.equals(saga.getCompletionQuest()))
                return data.getCharacter().raisePersonalEra(saga.getEra() + 1);
        return false;
    }

    /** Save migration: max over completed sagas of era + 1, minimum 1. */
    public static int fromCompletedSagas(PlayerQuestData quests) {
        int era = 1;
        for (Saga saga : sagas())
            if (saga.getEra() > 0 && !saga.getCompletionQuest().isBlank() && quests.isCompleted(saga.getCompletionQuest()))
                era = Math.max(era, saga.getEra() + 1);
        return era;
    }

    /** The loaded registry, or the bundled catalog when a save is read before the registry exists. */
    private static Collection<Saga> sagas() {
        Collection<Saga> loaded = QuestRegistry.allSagas();
        if (!loaded.isEmpty()) return loaded;
        List<Saga> bundled = new ArrayList<>();
        try { for (var entry : StoryQuestDefaults.bundled().getAsJsonArray("sagas")) bundled.add(Saga.fromJson(entry.getAsJsonObject())); }
        catch (Exception ignored) { /* no catalog: era stays 1 */ }
        return bundled;
    }
}
