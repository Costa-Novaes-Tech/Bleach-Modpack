package com.bleachmod.common.quest;

import java.util.Locale;

/**
 * Narrative line of a quest in the mission timeline (M14-05C). Independent from {@link QuestType}, which keeps
 * meaning saga vs. side quest for keys and progress. Repeatable quests are orders and stay out of the timeline.
 */
public enum QuestLine {
    /** Manga canon; the only line that advances the story. */
    MAIN,
    /** Canon event outside the main thread; optional. */
    SIDE,
    /** Anime-only arc, tagged "anime"; never blocks a MAIN quest. */
    FILLER,
    /** Created by the team, tagged "Bleach Mod"; optional. */
    ORIGINAL;

    public String langKey() { return "bleachmod.quest_line." + name().toLowerCase(Locale.ROOT); }

    /** Returns null for absent or unknown names so the parser can apply the lenient default. */
    public static QuestLine fromName(String name) {
        if (name == null || name.isBlank()) return null;
        try { return valueOf(name.trim().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return null; }
    }

    /** Lenient default for catalogs written before the field existed. */
    public static QuestLine defaultFor(Quest quest) {
        return quest.isStory() || quest.getType() == QuestType.SAGA ? MAIN : SIDE;
    }
}
