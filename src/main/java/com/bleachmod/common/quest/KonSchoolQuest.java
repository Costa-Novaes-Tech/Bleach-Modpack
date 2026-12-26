package com.bleachmod.common.quest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.objectives.KillObjective;
import com.bleachmod.common.quest.objectives.StoryObjective;
import com.bleachmod.server.events.QuestNavigationEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Urahara offers the quest, and Kon marks a separate location for the panel encounter. */
public final class KonSchoolQuest {
    public static final String KEY = "shinigami_substitute:4";
    public static final String GIVER = "urahara";
    public static final String SHOP = "karakura_loja";
    public static final String TARGET = "kon";
    public static final String SCHOOL = "karakura_escola";
    public static final String HOLLOW_WAYPOINT = "school_hollow";
    public static final int START_RADIUS = 48;

    private KonSchoolQuest() {}

    public static boolean isStaged(Quest quest) {
        return quest != null && quest.isStory() && "MAIN-SUB-04".equals(quest.getStory().id())
                && quest.getStory().startMode() == StoryQuestInfo.StartMode.PANEL && !quest.isParallelObjectives()
                && quest.getObjectives().size() == 2
                && quest.getObjectives().get(0) instanceof StoryObjective start
                && start.action() == StoryObjective.Action.PANEL_START
                && quest.getObjectives().get(1) instanceof KillObjective kill
                && kill.getRequired() == 1 && kill.getSpawnMode() == KillObjective.SpawnMode.QUEST;
    }

    public static boolean isNearDestination(Player player, Quest quest, QuestWaypoint waypoint) {
        return waypoint != null && waypoint.npcId().equals(quest.getStory().targetNpc())
                && waypoint.context().equals(quest.getStory().targetContext())
                && waypoint.dimension().equals(player.level().dimension().location())
                && waypoint.pos().distToCenterSqr(player.position()) <= START_RADIUS * START_RADIUS;
    }

    public static void recoverMissingEncounter(ServerPlayer player) {
        var quest = QuestRegistry.getQuest(KEY);
        var data = PlayerCapability.get(player).orElse(null);
        if (!isStaged(quest) || data == null) return;
        var progress = data.getPlayerQuestData().getProgress(KEY);
        if (combatActive(quest, progress) && StoryQuestService.isEncounterMissing(player, quest, progress))
            resetAttempt(player, quest, progress);
    }

    static boolean combatActive(Quest quest, QuestProgress progress) {
        return progress != null && progress.matchesDefinition(quest) && progress.getStatus() == QuestStatus.ACCEPTED
                && progress.isEncounterStarted() && progress.getObjectiveProgress(1) == 0;
    }

    public static void resetAttempt(ServerPlayer player, Quest quest, QuestProgress progress) {
        if (!progress.matchesDefinition(quest) || !progress.isEncounterStarted()) return;
        StoryQuestService.cleanup(player, KEY);
        progress.restartObjectiveAttempt(0);
        progress.setObjectiveProgress(1, 0);
        QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }
}
