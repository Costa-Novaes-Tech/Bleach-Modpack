package com.bleachmod.common.quest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.events.BleachEvents;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.network.s2c.StoryToastS2C;
import com.bleachmod.common.quest.objectives.KillObjective;
import com.bleachmod.common.quest.objectives.QuestObjective;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;

public final class QuestService {
    private QuestService() {
    }

    public static void startQuest(ServerPlayer player, String questKey) {
        startQuest(player, questKey, null);
    }

    public static void startQuest(ServerPlayer player, String questKey, com.bleachmod.entity.QuestNpcEntity giver) {
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        Quest quest = QuestRegistry.getQuest(questKey);
        if (quest == null) {
            NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(Component.translatable("message.bleachmod.quest.unknown")), player);
            return;
        }
        QuestProgress existing = data.getPlayerQuestData().getProgress(questKey);
        if (existing != null && !existing.bindDefinition(quest)) {
            ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.quest.changed"));
            return;
        }
        QuestStatus status = data.getPlayerQuestData().getStatus(questKey);
        if (status == QuestStatus.ACCEPTED || (status == QuestStatus.SUCCESS && (existing == null || !existing.canRepeat(quest)))) {
            NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(Component.translatable("message.bleachmod.quest.already_active")), player);
            return;
        }
        if ((status != QuestStatus.FAILED || quest.isStory()) && !QuestAvailabilityChecker.isAvailable(data, questKey)) {
            NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(Component.translatable("message.bleachmod.quest.unavailable")), player);
            return;
        }
        if (quest.isStory() && !quest.getQuestGiver().isBlank() && (giver == null
                || !giver.isAlive() || player.level() != giver.level()
                || !QuestAvailabilityChecker.isOfferedBy(quest, giver) || player.distanceToSqr(giver) > 36)) {
            ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.quest.npc_required")); return;
        }
        if (!quest.isStory() && spawnsOnAccept(quest) && MissionDifficultyService.blockedByPeaceful(player, quest)) {
            // Their acceptance spawns the fight, so on a Peaceful world it is refused instead of leaving no enemies.
            ActionFeedbackS2C.refuse(player, Component.translatable(MissionDifficultyService.PEACEFUL_BLOCKED)); return;
        }
        if (MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestStartEvent(player, questKey, quest))) {
            return;
        }
        data.getPlayerQuestData().acceptQuest(questKey, quest);
        if (giver != null && quest.getQuestGiver().equals(giver.getNpcId())) {
            QuestNpcLocations.get(player.server).update(giver);
            data.getPlayerQuestData().getProgress(questKey).setQuestGiverUuid(giver.getUUID());
            if (quest.isStory() && quest.getStory().targetNpc().equals(giver.getNpcId())
                    && quest.getStory().targetContext().equals(giver.getQuestContext()))
                data.getPlayerQuestData().getProgress(questKey).setStoryTargetUuid(giver.getUUID());
        }
        com.bleachmod.server.events.QuestNavigationEvents.refresh(player);
        if (quest.isStory()) {
            if (quest.getStory().startMode() == StoryQuestInfo.StartMode.NPC || quest.getQuestGiver().isBlank())
                StoryQuestService.begin(player, questKey);
        } else spawnQuestMobs(player, questKey, quest);
        NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.START, questKey, -1, 0, 0), player);
        SyncHelper.progression(player);
    }

    public static void incrementObjective(ServerPlayer player, PlayerData data, String questKey, Quest quest, int index, int amount) {
        QuestProgress progress = data.getPlayerQuestData().getProgress(questKey);
        if (progress == null || !progress.bindDefinition(quest) || progress.getStatus() != QuestStatus.ACCEPTED) {
            return;
        }
        if (!isObjectiveActive(quest, progress, index)) {
            return;
        }
        int required = progress.getRequired(index, quest.getObjectives().get(index).getRequired());
        int current = progress.getObjectiveProgress(index);
        if (current >= required) {
            return;
        }
        int next = Math.min(required, current + amount);
        if (MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestObjectiveProgressEvent(player, questKey, index, next, required))) {
            return;
        }
        progress.setObjectiveProgress(index, next);
        if (next >= required) {
            NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.OBJECTIVE, questKey, index, next, required), player);
        }
        checkAndComplete(player, data, questKey, quest);
        SyncHelper.progression(player);
    }

    public static void setObjectiveProgress(ServerPlayer player, PlayerData data, String questKey, Quest quest, int index, int value) {
        QuestProgress progress = data.getPlayerQuestData().getProgress(questKey);
        if (progress == null || !progress.bindDefinition(quest) || progress.getStatus() != QuestStatus.ACCEPTED) {
            return;
        }
        if (!isObjectiveActive(quest, progress, index)) {
            return;
        }
        int required = progress.getRequired(index, quest.getObjectives().get(index).getRequired());
        int clamped = Math.min(required, Math.max(0, value));
        if (clamped == progress.getObjectiveProgress(index)) {
            return;
        }
        if (MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestObjectiveProgressEvent(player, questKey, index, clamped, required))) {
            return;
        }
        boolean newlyComplete = progress.getObjectiveProgress(index) < required && clamped >= required;
        progress.setObjectiveProgress(index, clamped);
        if (newlyComplete) {
            NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.OBJECTIVE, questKey, index, clamped, required), player);
        }
        checkAndComplete(player, data, questKey, quest);
        SyncHelper.progression(player);
    }

    public static void checkAndComplete(ServerPlayer player, PlayerData data, String questKey, Quest quest) {
        QuestProgress progress = data.getPlayerQuestData().getProgress(questKey);
        if (progress == null || !progress.bindDefinition(quest) || progress.getStatus() != QuestStatus.ACCEPTED) {
            return;
        }
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            if (quest.getObjectives().get(i) instanceof com.bleachmod.common.quest.objectives.ItemObjective item)
                progress.setObjectiveProgress(i, Math.min(progress.getRequired(i, item.getRequired()), item.countInInventory(player)));
        }
        if ((quest.isStory() && !progress.isEncounterStarted()) || !progress.allObjectivesComplete(quest)) {
            return;
        }
        if (MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestCompletedEvent(player, questKey, quest))) {
            return;
        }
        data.getPlayerQuestData().completeQuest(questKey);
        if (com.bleachmod.common.progression.PersonalEra.onQuestCompleted(data, questKey)) SyncHelper.full(player);
        com.bleachmod.common.technique.FirstZanpakutoChoice.onQuestCompleted(player, data, questKey);
        if (quest.isStory()) {
            StoryQuestService.cleanup(player, questKey);
            if (!quest.getStory().epilogue().isBlank()) player.displayClientMessage(Component.translatable(quest.getStory().epilogue()), false);
        }
        NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.COMPLETE, questKey, -1, 0, 0), player);
        SyncHelper.progression(player);
    }

    public static void failQuest(ServerPlayer player, PlayerData data, String questKey) {
        if (!data.getPlayerQuestData().isAccepted(questKey)) {
            return;
        }
        if (MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestFailEvent(player, questKey))) {
            return;
        }
        Quest failed = QuestRegistry.getQuest(questKey);
        boolean toCheckpoint = failed != null && failed.hasCheckpoints();
        // Checkpoint quests return to their last saved milestone and stay ACCEPTED instead of FAILED.
        if (toCheckpoint) data.getPlayerQuestData().failQuestToCheckpoint(questKey, failed);
        else data.getPlayerQuestData().failQuest(questKey);
        if (failed != null && failed.isStory()) StoryQuestService.cleanup(player, questKey);
        if (toCheckpoint) player.displayClientMessage(Component.translatable("message.bleachmod.quest.checkpoint_returned"), false);
        // A return to a milestone is not a failed quest: the chat message replaces the FAIL toast.
        if (toCheckpoint) com.bleachmod.server.events.QuestNavigationEvents.refresh(player);
        else NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.FAIL, questKey, -1, 0, 0), player);
        SyncHelper.progression(player);
    }

    /** Index -1 claims all remaining rewards with a single final synchronization. */
    public static void claimReward(ServerPlayer player, String questKey, int rewardIndex) {
        claimReward(player, questKey, rewardIndex, true);
    }

    private enum ClaimResult { CLAIMED, SKIPPED, FULL }

    private static void claimReward(ServerPlayer player, String questKey, int rewardIndex, boolean synchronize) {
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        Quest quest = QuestRegistry.getQuest(questKey);
        if (quest == null || !data.getPlayerQuestData().isCompleted(questKey)) {
            NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(Component.translatable("message.bleachmod.quest.cannot_claim")), player);
            return;
        }
        if (rewardIndex == -1) {
            QuestProgress current = data.getPlayerQuestData().getProgress(questKey);
            if (current == null || !current.bindDefinition(quest)) {
                ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.quest.changed"));
                return;
            }
            boolean full = false;
            for (int i = 0; i < quest.getRewards().size(); i++) {
                if (!current.isRewardClaimed(i) && claimOne(player, data, questKey, quest, i) == ClaimResult.FULL) full = true;
            }
            if (RukiaOpeningQuest.hasPendingStarterAsauchi(quest, current) && !deliverStarterAsauchi(player, current)) full = true;
            // Once per click, however many rewards did not fit.
            if (full) ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.quest.inventory_full"));
            if (synchronize) SyncHelper.full(player);
            return;
        }
        if (rewardIndex < 0 || rewardIndex >= quest.getRewards().size()) {
            return;
        }
        QuestProgress progress = data.getPlayerQuestData().getOrCreateProgress(questKey);
        if (!progress.bindDefinition(quest)) {
            ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.quest.changed"));
            return;
        }
        if (progress.isRewardClaimed(rewardIndex)) {
            NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(Component.translatable("message.bleachmod.quest.already_claimed")), player);
            return;
        }
        if (claimOne(player, data, questKey, quest, rewardIndex) == ClaimResult.FULL) {
            ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.quest.inventory_full"));
        }
        if (synchronize) SyncHelper.full(player);
    }

    private static ClaimResult claimOne(ServerPlayer player, PlayerData data, String questKey, Quest quest, int rewardIndex) {
        QuestProgress progress = data.getPlayerQuestData().getOrCreateProgress(questKey);
        if (progress.isRewardClaimed(rewardIndex)) return ClaimResult.SKIPPED;
        if (MinecraftForge.EVENT_BUS.post(new BleachEvents.QuestRewardClaimEvent(player, questKey, rewardIndex))) {
            return ClaimResult.SKIPPED;
        }
        var reward = quest.getRewards().get(rewardIndex);
        try {
            if (!reward.canGive(player)) return ClaimResult.FULL;
            reward.give(player, data);
        } catch (IllegalArgumentException e) { ActionFeedbackS2C.refuse(player, Component.literal(e.getMessage())); return ClaimResult.SKIPPED; }
        progress.claimReward(rewardIndex);
        NetworkHandler.sendToPlayer(new StoryToastS2C(StoryToastS2C.ToastType.CLAIM, questKey, rewardIndex, 0, 0), player);
        return ClaimResult.CLAIMED;
    }

    /** Delivers the synthetic opening reward; false means it stays pending because the inventory is full. */
    private static boolean deliverStarterAsauchi(ServerPlayer player, QuestProgress progress) {
        var asauchi = com.bleachmod.init.ModItems.ASAUCHI.get();
        if (player.getInventory().countItem(asauchi) == 0 && !player.getOffhandItem().is(asauchi)) {
            var stack = new net.minecraft.world.item.ItemStack(asauchi);
            if (!com.bleachmod.common.quest.rewards.ItemReward.fits(player, stack)) return false;
            player.getInventory().add(stack);
        }
        progress.markStarterAsauchiGranted();
        return true;
    }

    public static boolean isObjectiveActive(Quest quest, QuestProgress progress, int index) {
        if (quest.isStory() && !progress.isEncounterStarted()
                && !(index == 0 && RukiaOpeningQuest.isStaged(quest) && !RukiaOpeningQuest.isOpening(quest))) return false;
        if (quest.isParallelObjectives()) {
            return true;
        }
        for (int i = 0; i < index; i++) {
            int required = progress.getRequired(i, quest.getObjectives().get(i).getRequired());
            if (progress.getObjectiveProgress(i) < required) {
                return false;
            }
        }
        return true;
    }

    private static boolean spawnsOnAccept(Quest quest) {
        return quest.getObjectives().stream().anyMatch(o -> o instanceof KillObjective kill && kill.getSpawnMode() == KillObjective.SpawnMode.QUEST);
    }

    private static void spawnQuestMobs(ServerPlayer player, String questKey, Quest quest) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            QuestObjective objective = quest.getObjectives().get(i);
            if (!(objective instanceof KillObjective kill) || kill.getSpawnMode() != KillObjective.SpawnMode.QUEST) {
                continue;
            }
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(com.bleachmod.common.util.ResourceIds.parse(kill.getEntityId()));
            if (type == null) {
                continue;
            }
            for (int n = 0; n < kill.getRequired(); n++) {
                BlockPos pos = player.blockPosition().offset(player.getRandom().nextInt(7) - 3, 0, player.getRandom().nextInt(7) - 3);
                var entity = type.create(level);
                if (!(entity instanceof Mob mob)) {
                    if (entity != null) {
                        entity.discard();
                    }
                    continue;
                }
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0);
                mob.getPersistentData().putString(Reference.TAG_QUEST_KEY, questKey);
                mob.getPersistentData().putInt(Reference.TAG_QUEST_OBJECTIVE_INDEX, i);
                mob.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, player.getUUID());
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
                MissionDifficultyService.applyStoryPower(mob);
                level.addFreshEntity(mob);
            }
        }
    }

}
