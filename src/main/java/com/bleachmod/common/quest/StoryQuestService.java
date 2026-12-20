package com.bleachmod.common.quest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.objectives.KillObjective;
import com.bleachmod.common.quest.objectives.StoryObjective;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.entity.HollowBossEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Server-authoritative, explicit encounter start. No replacement bosses or automatic story skips. */
public final class StoryQuestService {
    private StoryQuestService() {}

    public static Component pendingReason(Quest quest) {
        if (!quest.isStory()) return null;
        if (!quest.getStory().pendingContent().isBlank())
            return Component.translatable("message.bleachmod.story.pending", Component.translatable(quest.getStory().pendingContent()));
        for (var objective : quest.getObjectives()) {
            if (objective instanceof KillObjective kill && !ForgeRegistries.ENTITY_TYPES.containsKey(
                    com.bleachmod.common.util.ResourceIds.parse(kill.getEntityId())))
                return Component.translatable("message.bleachmod.story.boss_pending", objective.describe());
        }
        return null;
    }

    public static QuestWaypoint target(ServerPlayer player, Quest quest, QuestProgress progress) {
        var story = quest.getStory();
        var index = QuestNpcLocations.get(player.server);
        var waypoint = index.resolveContext(story.targetNpc(), story.targetContext(),
                story.dimension(), progress.getStoryTargetUuid(), player.getX(), player.getY(), player.getZ());
        if (waypoint == null && progress.getStoryTargetUuid() != null && !progress.isEncounterStarted()
                && (KonSchoolQuest.isStaged(quest) || (CampaignMission.isEncounter(quest) && !CampaignMission.startsAtNpc(quest)))) {
            return index.resolveContext(story.targetNpc(), story.targetContext(), story.dimension(), null,
                    player.getX(), player.getY(), player.getZ());
        }
        return waypoint;
    }

    public static QuestWaypoint encounterWaypoint(ServerPlayer player, Quest quest, QuestProgress progress) {
        if (CampaignMission.manages(quest) && progress.isEncounterStarted() && progress.matchesDefinition(quest)) {
            if (!CampaignMission.isEncounter(quest)) return CampaignActivities.waypoint(player, quest, progress);
            if (quest.getObjectives().get(1) instanceof KillObjective && player.serverLevel() == encounterLevel(player, quest)) {
                var actor = progress.campaignActors().stream().map(player.serverLevel()::getEntity)
                        .filter(entity -> entity != null && entity.isAlive()).min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
                if (actor != null) return new QuestWaypoint(actor.getUUID(), CampaignMission.ENEMY_MARKER,
                        quest.getStory().dimension(), actor.blockPosition(), quest.getStory().targetContext());
            }
            return null;
        }
        String marker;
        if (KonSchoolQuest.isStaged(quest) && KonSchoolQuest.combatActive(quest, progress)) {
            marker = KonSchoolQuest.HOLLOW_WAYPOINT;
        } else if (RukiaOpeningQuest.isChad(quest) && RukiaOpeningQuest.isStaged(quest)
                && progress.matchesDefinition(quest) && progress.isEncounterStarted() && RukiaOpeningQuest.stage(progress) == 1) {
            marker = RukiaOpeningQuest.SHRIEKER_ACTOR;
        } else return null;
        if (progress.getEncounterActor() == null) return null;
        var story = quest.getStory();
        var level = encounterLevel(player, quest);
        if (level == null) return null;
        var actor = level.getEntity(progress.getEncounterActor());
        if (actor != null && actor.isAlive()) progress.trackEncounter(actor);
        return progress.getEncounterPos() == null ? null : new QuestWaypoint(progress.getEncounterActor(),
                marker, story.dimension(), progress.getEncounterPos(), story.targetContext());
    }

    public static boolean visibleObjective(Quest quest, QuestProgress progress, int index) {
        if (KonSchoolQuest.isStaged(quest)) return index == 0 || (progress != null && progress.getObjectiveProgress(0) > 0);
        if (CampaignMission.manages(quest)) return index <= CampaignMission.stage(quest, progress);
        return RukiaOpeningQuest.visibleObjective(quest, progress, index);
    }

    static boolean isEncounterMissing(ServerPlayer player, Quest quest, QuestProgress progress) {
        if (progress.getEncounterActor() == null || progress.getEncounterPos() == null) return false;
        var level = encounterLevel(player, quest);
        if (level == null) return false;
        var actor = level.getEntity(progress.getEncounterActor());
        if (actor != null && actor.isAlive()) {
            progress.trackEncounter(actor);
            return false;
        }
        return level.hasChunkAt(progress.getEncounterPos());
    }

    static ServerLevel encounterLevel(ServerPlayer player, Quest quest) {
        return player.server.getLevel(ResourceKey.create(Registries.DIMENSION, quest.getStory().dimension()));
    }

    public static void begin(ServerPlayer player, String key) {
        Quest quest = QuestRegistry.getQuest(key);
        if (RukiaOpeningQuest.isStaged(quest) || CampaignMission.manages(quest)) return;
        beginEncounter(player, key);
    }

    static void beginOpening(ServerPlayer player, String key) { cleanup(player, key); beginEncounter(player, key); }

    static void beginEncounter(ServerPlayer player, String key) {
        var data = PlayerCapability.get(player).orElse(null);
        Quest quest = QuestRegistry.getQuest(key);
        if (data == null || quest == null || !quest.isStory() || !"shinigami".equals(data.getCharacter().getRace())) return;
        QuestProgress progress = data.getPlayerQuestData().getProgress(key);
        if (progress == null || progress.getStatus() != QuestStatus.ACCEPTED || !progress.matchesDefinition(quest)
                || progress.isEncounterStarted() || !quest.getPrerequisites().evaluate(data)) return;
        Component pending = pendingReason(quest);
        if (pending != null) { com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, pending); return; }
        if (MissionDifficultyService.blockedByPeaceful(player, quest)) {
            com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, Component.translatable(MissionDifficultyService.PEACEFUL_BLOCKED)); return;
        }
        boolean school = KonSchoolQuest.isStaged(quest);
        boolean campaign = CampaignMission.isEncounter(quest);
        QuestWaypoint target = target(player, quest, progress);
        if (target == null || !target.dimension().equals(player.level().dimension().location())
                || !(player.serverLevel().getEntity(target.entityId()) instanceof QuestNpcEntity npc)
                || (school ? npc.blockPosition() : target.pos()).distToCenterSqr(player.position()) > KonSchoolQuest.START_RADIUS * KonSchoolQuest.START_RADIUS
                || !npc.isAlive() || !npc.getNpcId().equals(quest.getStory().targetNpc()) || !npc.getQuestContext().equals(target.context())) {
            com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.story.location_required")); return;
        }
        if (school || campaign) cleanup(player, key); // Also removes loaded actors from the previous saved definition.
        BlockPos houseOrigin = null;
        if (RukiaOpeningQuest.isOpening(quest)) {
            RukiaHouseEncounter.relocateLegacyRukia(npc);
            houseOrigin = RukiaHouseEncounter.origin(npc);
        }
        var anchor = new QuestWaypoint(npc.getUUID(), npc.getNpcId(), target.dimension(), npc.blockPosition(), npc.getQuestContext());
        if (!spawnEncounter(player, quest, progress, anchor, houseOrigin)) {
            com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, Component.translatable("message.bleachmod.story.no_space")); return;
        }
        progress.setStoryTargetUuid(target.entityId());
        progress.setEncounterStarted(true);
        if (school || campaign || RukiaOpeningQuest.isOpening(quest)) QuestService.incrementObjective(player, data, key, quest, 0, 1);
        if (school && progress.getObjectiveProgress(0) == 0) {
            KonSchoolQuest.resetAttempt(player, quest, progress);
            return;
        }
        if (campaign && progress.getObjectiveProgress(0) == 0) {
            CampaignMission.retry(player, quest, progress);
            return;
        }
        com.bleachmod.server.events.QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }

    private static boolean spawnEncounter(ServerPlayer player, Quest quest, QuestProgress progress,
                                          QuestWaypoint target, BlockPos houseOrigin) {
        var level = player.serverLevel();
        List<Mob> prepared = new ArrayList<>();
        HollowBossEntity openingBoss = null;
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            if (!(quest.getObjectives().get(i) instanceof KillObjective kill)) continue;
            var id = com.bleachmod.common.util.ResourceIds.parse(kill.getEntityId());
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) return false;
            var type = ForgeRegistries.ENTITY_TYPES.getValue(id);
            if (type == null || kill.getSpawnMode() != KillObjective.SpawnMode.QUEST) return false;
            for (int n = 0; n < kill.getRequired(); n++) {
                if (!(type.create(level) instanceof Mob mob)) return false;
                boolean placed;
                if (houseOrigin != null && openingBoss == null && mob instanceof HollowBossEntity boss) {
                    placed = RukiaHouseEncounter.placeBoss(player, boss, houseOrigin);
                    openingBoss = boss;
                } else {
                    placed = placeActor(player, mob, target.pos(), 6, 20, prepared);
                }
                if (!placed) { mob.discard(); prepared.forEach(Mob::discard); return false; }
                tagActor(player, quest, progress, i, mob);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
                mob.setPersistenceRequired();
                prepared.add(mob);
            }
        }
        for (Mob mob : prepared) {
            if (!level.addFreshEntity(mob)) { prepared.forEach(Mob::discard); return false; }
            if (RukiaOpeningQuest.isStaged(quest) || KonSchoolQuest.isStaged(quest)) progress.trackEncounter(mob);
        }
        if (openingBoss != null) {
            openingBoss.stageOpeningViewer(player, RukiaHouseEncounter.playerMark(houseOrigin), RukiaHouseEncounter.PLAYER_YAW);
        }
        if (CampaignMission.isEncounter(quest)) prepared.forEach(mob -> progress.campaignActors().add(mob.getUUID()));
        return true;
    }

    static void tagActor(ServerPlayer player, Quest quest, QuestProgress progress, int index, Mob actor) {
        var tag = actor.getPersistentData();
        tag.putString(Reference.TAG_QUEST_KEY, quest.getQuestKey());
        tag.putInt(Reference.TAG_QUEST_OBJECTIVE_INDEX, index);
        tag.putUUID(Reference.TAG_QUEST_OWNER, player.getUUID());
        tag.putUUID("blc_quest_attempt", progress.getAttemptId());
    }

    /**
     * Search only loaded space near the authored anchor, without placing blocks or forcing chunks. The first pass keeps to
     * the anchor's own height (dy +2..-3), which is right for arenas and flat ground; on uneven terrain it finds nothing,
     * so an open-air anchor gets a second, wider pass over the sloped columns, reading their ground from the heightmap.
     */
    static boolean placeActor(ServerPlayer player, Mob mob, BlockPos anchor, int minimum, int maximum, List<Mob> prepared) {
        var level = player.serverLevel();
        for (int radius = minimum; radius <= maximum; radius += 2) {
            for (int angle = 0; angle < 360; angle += 30) {
                BlockPos base = anchor.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * radius), 0,
                        (int) Math.round(Math.sin(Math.toRadians(angle)) * radius));
                for (int dy = 2; dy >= -3; dy--) {
                    if (fits(player, mob, base.offset(0, dy, 0), prepared)) return true;
                }
            }
        }
        if (!level.hasChunkAt(anchor) || level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, anchor).getY() > anchor.getY() + 4) {
            return false; // Under a roof or underground (an arena): the ground above is not where the fight belongs.
        }
        for (int radius = minimum; radius <= maximum + 12; radius += 2) {
            for (int angle = 0; angle < 360; angle += 15) {
                BlockPos column = anchor.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * radius), 0,
                        (int) Math.round(Math.sin(Math.toRadians(angle)) * radius));
                if (!level.hasChunkAt(column)) continue;
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                int dy = ground.getY() - anchor.getY();
                // Columns within the first pass's height band were already tried (flat ground adds nothing here).
                if ((dy > 2 || dy < -3) && Math.abs(dy) <= 24 && fits(player, mob, ground, prepared)) return true;
            }
        }
        return false;
    }

    /** Puts the mob at {@code pos} (feet) if the spot is solid below, free, dry, in the border and clear of the others. */
    private static boolean fits(ServerPlayer player, Mob mob, BlockPos pos, List<Mob> prepared) {
        var level = player.serverLevel();
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) return false;
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, player.getYRot(), 0);
        return level.getWorldBorder().isWithinBounds(mob.getBoundingBox()) && level.noCollision(mob)
                && !level.containsAnyLiquid(mob.getBoundingBox()) && mob.distanceToSqr(player) >= 16
                && prepared.stream().noneMatch(other -> other.getBoundingBox().intersects(mob.getBoundingBox()))
                && (!(mob instanceof com.bleachmod.entity.StoryMenosEntity) || com.bleachmod.entity.StoryMenosEntity.hasHeadroom(level, pos));
    }

    public static boolean interact(ServerPlayer player, QuestNpcEntity npc) {
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter() || !"shinigami".equals(data.getCharacter().getRace())
                || player.level() != npc.level() || player.distanceToSqr(npc) > 36) return false;
        for (String key : data.getPlayerQuestData().getAcceptedQuestIds()) {
            Quest quest = QuestRegistry.getQuest(key);
            if (quest == null || !quest.isStory()) continue;
            QuestProgress progress = data.getPlayerQuestData().getProgress(key);
            if (RukiaOpeningQuest.isStaged(quest)) continue; // Dialogue advances only on explicit UI confirmation.
            if (!progress.isEncounterStarted() || !npc.getUUID().equals(progress.getStoryTargetUuid())
                    || !npc.getNpcId().equals(quest.getStory().targetNpc())
                    || !npc.getQuestContext().equals(quest.getStory().targetContext())
                    || !quest.getStory().dimension().equals(npc.level().dimension().location())) continue;
            for (int i = 0; i < quest.getObjectives().size(); i++) {
                if (quest.getObjectives().get(i) instanceof StoryObjective objective
                        && objective.action() == StoryObjective.Action.INTERACT && QuestService.isObjectiveActive(quest, progress, i)) {
                    QuestService.incrementObjective(player, data, key, quest, i, 1);
                    return true;
                }
            }
        }
        return false;
    }

    public static void cleanup(ServerPlayer player, String key) {
        // Discard mutates the level lookup. Snapshot it before removing any actors.
        var actors = new ArrayList<net.minecraft.world.entity.Entity>();
        for (var level : player.server.getAllLevels()) for (var entity : level.getAllEntities()) {
            if (entity == null) continue;
            var tag = entity.getPersistentData();
            if (key.equals(tag.getString(Reference.TAG_QUEST_KEY)) && tag.hasUUID(Reference.TAG_QUEST_OWNER)
                    && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) actors.add(entity);
        }
        actors.forEach(net.minecraft.world.entity.Entity::discard);
    }
}
