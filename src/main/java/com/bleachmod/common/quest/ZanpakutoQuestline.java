package com.bleachmod.common.quest;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import net.minecraft.server.level.ServerPlayer;

/**
 * B4: the missions of the two first Zanpakuto. Mission 1 (the voice) is the quest that the first choice already accepts;
 * mission 2 (the bond) is accepted here once the voice was heard. Neither is offered by an NPC or the journal, neither
 * pays anything, and whoever already has the Shikai plays them the same way.
 */
public final class ZanpakutoQuestline {
    private ZanpakutoQuestline() {}

    /** Mission 2: fights won with the sealed sword. */
    public static final int FIGHTS = 3;

    public static String voiceKey(String identity) { return "zanpakuto_" + identity + ":1"; }
    public static String bondKey(String identity) { return "zanpakuto_" + identity + ":2"; }

    /** The sword a mission key belongs to, or null for any other quest. */
    public static String identity(String questKey) {
        for (String identity : new String[] {CharacterData.SENBONZAKURA, CharacterData.BENIHIME})
            if (voiceKey(identity).equals(questKey) || bondKey(identity).equals(questKey)) return identity;
        return null;
    }

    public static boolean isBond(String questKey) {
        return identity(questKey) != null && questKey.endsWith(":2");
    }

    /**
     * Keeps the questline of the bound, chosen sword going: accepts the voice mission of a save that has none, and the
     * bond mission once the voice was heard. Returns the key accepted now, or null.
     */
    public static String ensure(PlayerData data) {
        var character = data.getCharacter();
        String identity = character.getZanpakutoIdentity();
        if (!character.isFirstZanpakutoChosen() || !"shinigami".equals(character.getRace()) || identity(voiceKey(identity)) == null)
            return null;
        var quests = data.getPlayerQuestData();
        String next = quests.getStatus(voiceKey(identity)) == QuestStatus.NOT_STARTED ? voiceKey(identity)
                : quests.isCompleted(voiceKey(identity)) && quests.getStatus(bondKey(identity)) == QuestStatus.NOT_STARTED
                ? bondKey(identity) : null;
        Quest quest = next == null ? null : QuestRegistry.getQuest(next);
        if (quest == null) return null;
        quests.acceptQuest(next, quest);
        return next;
    }

    /** Counts one step of an accepted mission; completes it at its last one. */
    public static boolean advance(ServerPlayer player, PlayerData data, String questKey) {
        Quest quest = QuestRegistry.getQuest(questKey);
        var progress = data.getPlayerQuestData().getProgress(questKey);
        if (quest == null || progress == null || progress.getStatus() != QuestStatus.ACCEPTED) return false;
        if (!progress.bindDefinition(quest)) return false;
        progress.setEncounterStarted(true); // Story missions only complete once started; this one needs no NPC.
        int before = progress.getObjectiveProgress(0);
        QuestService.incrementObjective(player, data, questKey, quest, 0, 1);
        return progress.getObjectiveProgress(0) > before;
    }
}
