package com.bleachmod.common.quest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.objectives.KillObjective;
import com.bleachmod.common.quest.objectives.StoryObjective;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.server.events.QuestNavigationEvents;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

import static com.bleachmod.common.quest.objectives.StoryObjective.Action.*;

/** Stages for the authored campaign after Kon. Start, objective and result all belong to one personal attempt. */
public final class CampaignMission {
    public static final String ENEMY_MARKER = "campaign_enemy";
    public static final String CHECKPOINT_MARKER = "campaign_checkpoint";
    public static final String FINISH_MARKER = "campaign_finish";

    public enum Activity {
        PREPARATION("shinigami_substitute:9", "MAIN-SUB-PREP-01", "pursuit", PURSUIT, HIT),
        EXPEDITION("shinigami_substitute:10", "MAIN-SUB-08", "expedition", StoryObjective.Action.EXPEDITION),
        CANNON("shinigami_soul_society:3", "MAIN-SS-02", "sphere_and_launch", STABILIZE, LAUNCH),
        GALLERIES("shinigami_soul_society:7", "MAIN-SS-05", "route", ROUTE),
        RESCUE_DRILL("shinigami_soul_society:13", "MAIN-SS-PREP-01", "circuit", CIRCUIT);

        private final String key;
        private final String id;
        private final String pending;
        private final List<StoryObjective.Action> actions;

        Activity(String key, String id, String pending, StoryObjective.Action... actions) {
            this.key = key;
            this.id = id;
            this.pending = "message.bleachmod.story.pending_" + pending;
            this.actions = List.of(actions);
        }

        public String key() { return key; }
        String pending() { return pending; }

        public static Activity forQuest(Quest quest) {
            if (quest == null || !quest.isStory() || quest.isParallelObjectives()
                    || quest.getStory().startMode() != StoryQuestInfo.StartMode.NPC) return null;
            for (var activity : values()) {
                if (activity.key.equals(quest.getQuestKey()) && activity.id.equals(quest.getStory().id()) && activity.actions.size() == quest.getObjectives().size()
                        && quest.getObjectives().stream().allMatch(StoryObjective.class::isInstance)
                        && activity.actions.equals(quest.getObjectives().stream().map(o -> ((StoryObjective) o).action()).toList())) return activity;
            }
            return null;
        }
    }

    private CampaignMission() {}

    public static boolean isEncounter(Quest quest) {
        if (quest == null || !quest.isStory() || quest.isParallelObjectives() || KonSchoolQuest.isStaged(quest)
                || quest.getObjectives().size() != 2 || !(quest.getObjectives().get(0) instanceof StoryObjective first)) return false;
        var start = quest.getStory().startMode() == StoryQuestInfo.StartMode.NPC ? NPC_START : PANEL_START;
        var objective = quest.getObjectives().get(1);
        return first.action() == start && (objective instanceof KillObjective kill && kill.getSpawnMode() == KillObjective.SpawnMode.QUEST
                || objective instanceof StoryObjective interact && interact.action() == INTERACT);
    }

    public static boolean manages(Quest quest) { return isEncounter(quest) || Activity.forQuest(quest) != null; }

    public static boolean startsAtNpc(Quest quest) {
        return manages(quest) && quest.getStory().startMode() == StoryQuestInfo.StartMode.NPC;
    }

    public static int stage(Quest quest, QuestProgress progress) {
        if (progress == null) return 0;
        int index = 0;
        while (index < quest.getObjectives().size()
                && progress.getObjectiveProgress(index) >= quest.getObjectives().get(index).getRequired()) index++;
        return index;
    }

    public static boolean isBoundGiver(Quest quest, QuestProgress progress, QuestNpcEntity npc) {
        return progress != null && QuestAvailabilityChecker.isOfferedBy(quest, npc)
                && npc.getUUID().equals(progress.getQuestGiverUuid());
    }

    public static void begin(ServerPlayer player, Quest quest, int npcEntityId) {
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter() || !"shinigami".equals(data.getCharacter().getRace())
                || !quest.getPrerequisites().evaluate(data) || player.isSpectator()) return;
        var progress = data.getPlayerQuestData().getProgress(quest.getQuestKey());
        if (progress == null || progress.getStatus() != QuestStatus.ACCEPTED || !progress.matchesDefinition(quest)
                || progress.isEncounterStarted()) return;
        if (startsAtNpc(quest)) {
            if (!(player.level().getEntity(npcEntityId) instanceof QuestNpcEntity npc) || player.distanceToSqr(npc) > 36
                    || !isBoundGiver(quest, progress, npc)) return;
        } else if (npcEntityId != -1) return;

        var activity = Activity.forQuest(quest);
        if (activity == null) StoryQuestService.beginEncounter(player, quest.getQuestKey());
        else CampaignActivities.begin(player, data, quest, progress, activity);
    }

    public static void recoverCombat(ServerPlayer player, Quest quest, QuestProgress progress) {
        if (!progress.isEncounterStarted() || !(quest.getObjectives().get(1) instanceof KillObjective)) return;
        var level = StoryQuestService.encounterLevel(player, quest);
        if (player.serverLevel() != level || progress.campaignActors().isEmpty()
                || progress.campaignActors().stream().anyMatch(id -> {
                    var actor = level.getEntity(id);
                    return actor == null || !actor.isAlive() || !level.isPositionEntityTicking(actor.blockPosition());
                })) retry(player, quest, progress);
    }

    public static void retry(ServerPlayer player, Quest quest, QuestProgress progress) {
        if (!progress.isEncounterStarted() || progress.getStatus() != QuestStatus.ACCEPTED || !progress.matchesDefinition(quest)) return;
        StoryQuestService.cleanup(player, quest.getQuestKey());
        if (!isEncounter(quest) && quest.hasCheckpoints()) {
            // Single retention rule (M13-09B): the catalog checkpoint decides which finished stages survive a retry.
            progress.failToCheckpoint(quest);
            QuestNavigationEvents.refresh(player);
            SyncHelper.progression(player);
            return;
        }
        int index = isEncounter(quest) ? 0 : Math.min(stage(quest, progress), quest.getObjectives().size() - 1);
        progress.restartObjectiveAttempt(index);
        if (isEncounter(quest)) progress.setObjectiveProgress(1, 0);
        QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }
}
