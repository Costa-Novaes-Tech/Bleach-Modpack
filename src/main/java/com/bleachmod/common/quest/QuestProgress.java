package com.bleachmod.common.quest;

import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class QuestProgress {
    private String definition = "";
    /** Legacy saves bind to the definitions loaded on their first upgraded login. */
    public boolean bindDefinition(Quest quest) {
        boolean unpaidBefore = paidNothing(quest);
        if (unpaidBefore && definition.equals(withoutRewards(quest))) definition = quest.progressDefinition();
        if (!matchesDefinition(quest) && (RukiaOpeningQuest.isStaged(quest) || KonSchoolQuest.isStaged(quest) || CampaignMission.manages(quest))) {
            try {
                var previous = com.google.gson.JsonParser.parseString(definition).getAsJsonObject();
                if ((RukiaOpeningQuest.isOpening(quest) && RukiaOpeningQuest.legacyDefinition(previous))
                        || (RukiaOpeningQuest.isOrihime(quest) && RukiaOpeningQuest.legacyOrihimeDefinition(previous))
                        || StoryQuestDefaults.matchesLegacyStages(previous, quest)) {
                    definition = quest.progressDefinition();
                    objectives.clear(); objectiveRequirements.clear();
                    for (int i = 0; i < quest.getObjectives().size(); i++) {
                        objectiveRequirements.put(i, quest.getObjectives().get(i).getRequired());
                        objectives.put(i, status == QuestStatus.SUCCESS ? quest.getObjectives().get(i).getRequired() : 0);
                    }
                    encounterStarted = false;
                    encounterActor = null;
                    encounterPos = null;
                    campaignActors.clear();
                    attemptId = java.util.UUID.randomUUID();
                }
            } catch (RuntimeException ignored) { return false; }
        }
        if (definition.isEmpty()) definition = quest.progressDefinition();
        // Finished back when the mission paid nothing: it is not paid now.
        if (unpaidBefore && status == QuestStatus.SUCCESS && definition.equals(quest.progressDefinition()))
            for (int i = 0; i < quest.getRewards().size(); i++) claimReward(i);
        return definition.equals(quest.progressDefinition());
    }
    /** True when this progress was bound to a Soul Society mission from before the saga paid SP. */
    private boolean paidNothing(Quest quest) {
        if (definition.isEmpty() || !"shinigami_soul_society".equals(quest.getSagaId()) || quest.getRewards().isEmpty()) return false;
        try {
            var rewards = com.google.gson.JsonParser.parseString(definition).getAsJsonObject().getAsJsonArray("rewards");
            return rewards != null && rewards.isEmpty();
        } catch (RuntimeException malformed) { return false; }
    }
    private static String withoutRewards(Quest quest) {
        var json = com.google.gson.JsonParser.parseString(quest.progressDefinition()).getAsJsonObject();
        json.add("rewards", new com.google.gson.JsonArray());
        return json.toString();
    }
    public boolean matchesDefinition(Quest quest) { return definition.isEmpty() || definition.equals(quest.progressDefinition()); }
    private String questId;
    private QuestStatus status = QuestStatus.NOT_STARTED;
    private final Map<Integer, Integer> objectives = new HashMap<>();
    private final Map<Integer, Integer> objectiveRequirements = new HashMap<>();
    private final Map<Integer, Boolean> rewards = new HashMap<>();
    private int failureCount;
    private java.util.UUID questGiverUuid;
    private java.util.UUID storyTargetUuid;
    private boolean encounterStarted;
    private boolean starterAsauchiGranted;
    public boolean isStarterAsauchiGranted() { return starterAsauchiGranted; }
    public void markStarterAsauchiGranted() { starterAsauchiGranted = true; }
    /** Mission difficulty of the current attempt (M14-05D/F). Null in saves made before schema 13. */
    private MissionDifficulty attemptDifficulty;
    /** Difficulty of this attempt; saves without one keep playing on NORMAL. */
    public MissionDifficulty getAttemptDifficulty() { return attemptDifficulty == null ? MissionDifficulty.NORMAL : attemptDifficulty; }
    public void setAttemptDifficulty(MissionDifficulty value) { attemptDifficulty = value; }
    /** Difficulty seal of a completed quest, or null when it was completed before seals existed. */
    public MissionDifficulty getDifficultySeal() { return status == QuestStatus.SUCCESS ? attemptDifficulty : null; }
    private java.util.UUID encounterActor;
    private net.minecraft.core.BlockPos encounterPos;
    // A directed fight must be restarted after its simulation is lost, including after a server restart.
    private final Set<UUID> campaignActors = new LinkedHashSet<>();
    Set<UUID> campaignActors() { return campaignActors; }
    public void forgetCampaignActor(UUID id) { campaignActors.remove(id); }
    public record SphereGauge(int value, int low, int high, int held, int required) {}
    private SphereGauge sphereGauge;
    public SphereGauge getSphereGauge() { return sphereGauge; }
    void setSphereGauge(SphereGauge value) { sphereGauge = value; }
    public java.util.UUID getEncounterActor() { return encounterActor; }
    public net.minecraft.core.BlockPos getEncounterPos() { return encounterPos; }
    public void trackEncounter(net.minecraft.world.entity.Entity actor) {
        encounterActor = actor.getUUID(); encounterPos = actor.blockPosition();
    }
    private java.util.UUID attemptId;
    public java.util.UUID getAttemptId() { return attemptId; }
    public java.util.UUID getStoryTargetUuid() { return storyTargetUuid; }
    public void setStoryTargetUuid(java.util.UUID value) { storyTargetUuid = value; }
    public boolean isEncounterStarted() { return encounterStarted; }
    public void setEncounterStarted(boolean value) { encounterStarted = value; }

    public java.util.UUID getQuestGiverUuid() { return questGiverUuid; }
    public void setQuestGiverUuid(java.util.UUID value) { questGiverUuid = value; }

    public QuestProgress(String questId) {
        this.questId = questId;
    }

    public String getQuestId() {
        return questId;
    }

    public QuestStatus getStatus() {
        return status;
    }

    public void setStatus(QuestStatus status) {
        this.status = status;
    }

    public int getObjectiveProgress(int index) {
        return objectives.getOrDefault(index, 0);
    }

    public void setObjectiveProgress(int index, int value) {
        objectives.put(index, Math.max(0, value));
    }

    public int getRequired(int index, int fallback) {
        return objectiveRequirements.getOrDefault(index, fallback);
    }

    public void setRequired(int index, int required) {
        objectiveRequirements.put(index, required);
    }

    public boolean canRepeat(Quest quest) {
        if (!quest.isRepeatable() || status != QuestStatus.SUCCESS || !matchesDefinition(quest)) return false;
        for (int i = 0; i < quest.getRewards().size(); i++) if (!isRewardClaimed(i)) return false;
        return true;
    }

    public boolean isRewardClaimed(int index) {
        return rewards.getOrDefault(index, false);
    }

    public void claimReward(int index) {
        rewards.put(index, true);
    }

    public int getFailureCount() {
        return failureCount;
    }

    public void markFailed() {
        failureCount++;
        objectives.clear();
        status = QuestStatus.FAILED;
    }

    /**
     * Fails a quest with saved milestones: objectives up to the highest completed checkpoint are kept,
     * later ones restart. Without a reached checkpoint the quest restarts from its beginning. The status
     * stays ACCEPTED, so the encounter can be restarted by talking to the NPC again.
     */
    public void failToCheckpoint(Quest quest) {
        int keep = -1;
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            var objective = quest.getObjectives().get(i);
            if (objective.isCheckpoint() && getObjectiveProgress(i) >= getRequired(i, objective.getRequired())) keep = i;
        }
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            if (i > keep) objectives.put(i, 0);
            else objectives.putIfAbsent(i, 0);
            objectiveRequirements.putIfAbsent(i, quest.getObjectives().get(i).getRequired());
        }
        status = QuestStatus.ACCEPTED;
        encounterStarted = false;
        storyTargetUuid = null;
        encounterActor = null; encounterPos = null;
        campaignActors.clear();
        sphereGauge = null;
        attemptId = java.util.UUID.randomUUID();
        failureCount++;
    }

    /**
     * Resets only the live encounter (actors, gauge, attempt id). Objective progress and the failure count stay
     * untouched: the attempt was interrupted without being lost.
     */
    public void abandonEncounterAttempt() {
        encounterStarted = false;
        encounterActor = null; encounterPos = null;
        campaignActors.clear();
        sphereGauge = null;
        attemptId = java.util.UUID.randomUUID();
    }

    /** A quest-specific checkpoint policy may restart an objective without erasing earlier work. */
    public void restartObjectiveAttempt(int index) {
        if (status != QuestStatus.ACCEPTED || !objectiveRequirements.containsKey(index))
            throw new IllegalStateException("Cannot restart inactive objective");
        objectives.put(index, 0);
        encounterStarted = false;
        encounterActor = null; encounterPos = null;
        campaignActors.clear();
        sphereGauge = null;
        attemptId = java.util.UUID.randomUUID();
        failureCount++;
    }

    void finishCampaignStage() {
        encounterStarted = false;
        sphereGauge = null;
        attemptId = UUID.randomUUID();
    }

    public void initializeRequirements(Quest quest) {
        if (!bindDefinition(quest)) throw new IllegalArgumentException("Quest definition changed");
        rewards.clear();
        objectives.clear();
        objectiveRequirements.clear();
        questGiverUuid = null;
        storyTargetUuid = null;
        encounterStarted = false;
        encounterActor = null; encounterPos = null;
        campaignActors.clear();
        sphereGauge = null;
        attemptId = java.util.UUID.randomUUID();
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            objectiveRequirements.put(i, quest.getObjectives().get(i).getRequired());
            objectives.put(i, 0);
        }
    }

    public boolean allObjectivesComplete(Quest quest) {
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            int required = getRequired(i, quest.getObjectives().get(i).getRequired());
            if (getObjectiveProgress(i) < required) {
                return false;
            }
        }
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("questId", questId);
        if (encounterActor != null && encounterPos != null) { tag.putUUID("encounterActor", encounterActor); tag.putLong("encounterPos", encounterPos.asLong()); }
        if (questGiverUuid != null) tag.putUUID("questGiverUuid", questGiverUuid);
        if (storyTargetUuid != null) tag.putUUID("storyTargetUuid", storyTargetUuid);
        tag.putBoolean("encounterStarted", encounterStarted);
        tag.putBoolean("starterAsauchiGranted", starterAsauchiGranted);
        if (attemptDifficulty != null) tag.putString("missionDifficulty", attemptDifficulty.serialized());
        if (attemptId != null) tag.putUUID("attemptId", attemptId);
        tag.putString("definition", definition);
        tag.putString("status", status.name());
        tag.putInt("failureCount", failureCount);
        if (sphereGauge != null) tag.putIntArray("sphere", new int[]{sphereGauge.value(), sphereGauge.low(),
                sphereGauge.high(), sphereGauge.held(), sphereGauge.required()});
        tag.put("objectives", intMap(objectives));
        tag.put("objectiveRequirements", intMap(objectiveRequirements));
        CompoundTag rewardTag = new CompoundTag();
        rewards.forEach((k, v) -> rewardTag.putBoolean(String.valueOf(k), v));
        tag.put("rewards", rewardTag);
        return tag;
    }

    public static QuestProgress load(CompoundTag tag) {
        QuestProgress progress = new QuestProgress(tag.getString("questId"));
        if (tag.hasUUID("encounterActor")) { progress.encounterActor = tag.getUUID("encounterActor"); progress.encounterPos = net.minecraft.core.BlockPos.of(tag.getLong("encounterPos")); }
        if (tag.hasUUID("questGiverUuid")) progress.questGiverUuid = tag.getUUID("questGiverUuid");
        if (tag.hasUUID("storyTargetUuid")) progress.storyTargetUuid = tag.getUUID("storyTargetUuid");
        progress.encounterStarted = tag.getBoolean("encounterStarted");
        progress.starterAsauchiGranted = tag.getBoolean("starterAsauchiGranted");
        if (tag.contains("missionDifficulty")) progress.attemptDifficulty = MissionDifficulty.fromName(tag.getString("missionDifficulty"));
        if (tag.hasUUID("attemptId")) progress.attemptId = tag.getUUID("attemptId");
        progress.definition = tag.getString("definition");
        progress.status = QuestStatus.fromName(tag.getString("status"));
        progress.failureCount = tag.getInt("failureCount");
        int[] sphere = tag.getIntArray("sphere");
        if (sphere.length == 5 && sphere[0] >= 0 && sphere[0] <= 100 && sphere[1] > 0 && sphere[1] <= sphere[2]
                && sphere[2] <= 100 && sphere[3] >= 0 && sphere[3] <= sphere[4] && sphere[4] > 0)
            progress.sphereGauge = new SphereGauge(sphere[0], sphere[1], sphere[2], sphere[3], sphere[4]);
        readIntMap(tag.getCompound("objectives"), progress.objectives);
        readIntMap(tag.getCompound("objectiveRequirements"), progress.objectiveRequirements);
        CompoundTag rewardTag = tag.getCompound("rewards");
        for (String key : rewardTag.getAllKeys()) {
            if (key.matches("[0-9]{1,3}")) progress.rewards.put(Integer.parseInt(key), rewardTag.getBoolean(key));
        }
        return progress;
    }

    private static CompoundTag intMap(Map<Integer, Integer> map) {
        CompoundTag tag = new CompoundTag();
        map.forEach((k, v) -> tag.putInt(String.valueOf(k), v));
        return tag;
    }

    private static void readIntMap(CompoundTag tag, Map<Integer, Integer> dest) {
        dest.clear();
        for (String key : tag.getAllKeys()) {
            if (key.matches("[0-9]{1,3}")) dest.put(Integer.parseInt(key), Math.max(0, tag.getInt(key)));
        }
    }
}
