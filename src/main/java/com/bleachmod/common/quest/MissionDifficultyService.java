package com.bleachmod.common.quest;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/**
 * Mission difficulty rules (M14-05D/E/F). Mission enemies read the difficulty of their owner's attempt and deal
 * {@link #MISSION_ATTACK} damage, which does not scale with the world difficulty but is still reduced by armor.
 */
public final class MissionDifficultyService {
    public static final ResourceKey<DamageType> MISSION_ATTACK = ResourceKey.create(Registries.DAMAGE_TYPE, Reference.id("mission_attack"));
    private static final UUID HEALTH_MODIFIER = UUID.fromString("5b0f3c7e-14d2-4c8a-9f61-2e7a0d4b8c15");

    public enum ChangeResult { CHANGED, UNCHANGED, LOCKED_LEVEL, MISSION_ACCEPTED }

    private MissionDifficultyService() {
    }

    /**
     * Changes the player's mission difficulty. Reserved levels are refused. A non-repeatable accepted quest blocks
     * later changes, but never the first choice: the running attempt keeps the difficulty it was accepted with.
     */
    public static ChangeResult trySet(ServerPlayer player, MissionDifficulty value) {
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null || value == null) return ChangeResult.UNCHANGED;
        return trySet(data.getPlayerQuestData(), value);
    }

    public static ChangeResult trySet(PlayerQuestData quests, MissionDifficulty value) {
        if (value.isLocked()) return ChangeResult.LOCKED_LEVEL;
        if (quests.isDifficultyChosen() && quests.getMissionDifficulty() == value) return ChangeResult.UNCHANGED;
        if (quests.isDifficultyChosen() && quests.hasDifficultyLockingQuest()) return ChangeResult.MISSION_ACCEPTED;
        quests.setMissionDifficulty(value);
        return ChangeResult.CHANGED;
    }

    public static MissionDifficulty forPlayer(ServerPlayer player) {
        return PlayerCapability.get(player).map(d -> d.getPlayerQuestData().getMissionDifficulty()).orElse(MissionDifficulty.NORMAL);
    }

    /** Difficulty of the owner's attempt at a quest; without progress, the owner's current choice. */
    public static MissionDifficulty forAttempt(ServerPlayer owner, String questKey) {
        PlayerData data = PlayerCapability.get(owner).orElse(null);
        if (data == null) return MissionDifficulty.NORMAL;
        QuestProgress progress = questKey == null || questKey.isBlank() ? null : data.getPlayerQuestData().getProgress(questKey);
        return progress != null ? progress.getAttemptDifficulty() : data.getPlayerQuestData().getMissionDifficulty();
    }

    /** Difficulty a mission enemy plays with: its owner's attempt. Enemies without an online owner use NORMAL. */
    public static MissionDifficulty forEnemy(Entity enemy) {
        ServerPlayer owner = owner(enemy);
        if (owner == null) return MissionDifficulty.NORMAL;
        return forAttempt(owner, enemy.getPersistentData().getString(Reference.TAG_QUEST_KEY));
    }

    public static ServerPlayer owner(Entity enemy) {
        if (enemy == null || !(enemy.level() instanceof ServerLevel server)) return null;
        var tag = enemy.getPersistentData();
        if (!tag.hasUUID(Reference.TAG_QUEST_OWNER)) return null;
        return server.getServer().getPlayerList().getPlayer(tag.getUUID(Reference.TAG_QUEST_OWNER));
    }

    // ---- Peaceful world (M14-05E): combat encounters do not start and running ones pause ---------------------------

    /** Message shown when a combat mission cannot start on a Peaceful world. */
    public static final String PEACEFUL_BLOCKED = "message.bleachmod.mission.peaceful_blocked";
    public static final String PEACEFUL_INTERRUPTED = "message.bleachmod.mission.peaceful_interrupted";

    /**
     * A mission whose encounter fights the player: any kill objective (bosses, mission Hollows, Acidwire, the opening
     * hollow_boss) or a combat training site (PREP-01, Ururu and Urahara). Dialogue and travel missions are not.
     */
    public static boolean isCombatMission(Quest quest) {
        if (quest == null) return false;
        if (quest.hasKillObjective()) return true;
        return QuestRegistry.campaignSite(quest.getQuestKey()) instanceof CampaignSites.Training;
    }

    /** The world difficulty itself is Peaceful (where vanilla removes every Monster). Client-safe. */
    public static boolean isPeaceful(net.minecraft.world.level.Level level) {
        return level != null && level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
    }

    /** True when this combat mission's encounter may not start in the player's world right now. */
    public static boolean blockedByPeaceful(ServerPlayer player, Quest quest) {
        return isPeaceful(player.level()) && isCombatMission(quest);
    }

    /**
     * Pauses every running combat encounter of the player on a Peaceful world: actors are removed and the attempt is
     * abandoned without a failure, a lost try or any checkpoint effect. Returns true when something was interrupted.
     */
    public static boolean interruptIfPeaceful(ServerPlayer player) {
        if (!isPeaceful(player.level())) return false;
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null) return false;
        boolean interrupted = false;
        var quests = data.getPlayerQuestData();
        for (String key : quests.getAcceptedQuestIds()) {
            Quest quest = QuestRegistry.getQuest(key);
            QuestProgress progress = quests.getProgress(key);
            if (progress == null || !progress.isEncounterStarted() || !isCombatMission(quest)) continue;
            CampaignActivities.abandonRun(player, key);
            StoryQuestService.cleanup(player, key);
            progress.abandonEncounterAttempt();
            interrupted = true;
        }
        if (interrupted) {
            com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, net.minecraft.network.chat.Component.translatable(PEACEFUL_INTERRUPTED));
            com.bleachmod.server.events.QuestNavigationEvents.refresh(player);
            com.bleachmod.common.network.SyncHelper.progression(player);
        }
        return interrupted;
    }

    /** Mob-attack style source (attacker is direct and causing entity: knockback and kill credit) that ignores world difficulty. */
    public static DamageSource missionAttack(LivingEntity attacker) {
        return new DamageSource(attacker.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(MISSION_ATTACK), attacker, attacker);
    }

    /** Base damage times the attacker's mission multiplier. NORMAL returns the base exactly. */
    public static float scaleDamage(LivingEntity attacker, float baseAmount) {
        MissionDifficulty difficulty = forEnemy(attacker);
        return difficulty == MissionDifficulty.NORMAL ? baseAmount : baseAmount * difficulty.damage();
    }

    /** One mission hit: scaled amount, mission damage source. */
    public static boolean hurt(LivingEntity attacker, LivingEntity victim, float baseAmount) {
        return victim.hurt(missionAttack(attacker), scaleDamage(attacker, baseAmount));
    }

    public static int scaleWindup(Entity enemy, int baseTicks) {
        return forEnemy(enemy).scaleWindup(baseTicks);
    }

    /**
     * Applies (or refreshes) the health multiplier of the owner's attempt, keeping the current health ratio.
     * Idempotent; call it once the owner tag is set.
     */
    public static void applyHealth(LivingEntity enemy) {
        AttributeInstance maxHealth = enemy.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        float ratio = enemy.getMaxHealth() <= 0 ? 1F : enemy.getHealth() / enemy.getMaxHealth();
        maxHealth.removeModifier(HEALTH_MODIFIER);
        double multiplier = forEnemy(enemy).health();
        if (multiplier != 1.0D) maxHealth.addPermanentModifier(new AttributeModifier(HEALTH_MODIFIER,
                "bleachmod:mission_difficulty_health", multiplier - 1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
        enemy.setHealth(Math.max(1F, ratio * enemy.getMaxHealth()));
    }
}
