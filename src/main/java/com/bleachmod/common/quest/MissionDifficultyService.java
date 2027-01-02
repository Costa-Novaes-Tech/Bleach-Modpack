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
     * Missions of era 2 or later first take the story's base health and damage ({@link MissionPower}).
     * Idempotent; call it once the owner tag is set.
     */
    public static void applyHealth(LivingEntity enemy) {
        AttributeInstance maxHealth = enemy.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        float ratio = enemy.getMaxHealth() <= 0 ? 1F : enemy.getHealth() / enemy.getMaxHealth();
        writeStoryPower(enemy);
        restoreStoryPower(enemy);
        maxHealth.removeModifier(HEALTH_MODIFIER);
        double multiplier = forEnemy(enemy).health();
        if (multiplier != 1.0D) maxHealth.addPermanentModifier(new AttributeModifier(HEALTH_MODIFIER,
                "bleachmod:mission_difficulty_health", multiplier - 1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
        enemy.setHealth(Math.max(1F, ratio * enemy.getMaxHealth()));
    }

    // ---- story strength (the mission sets it, never the player) ----------------------------------------------------

    private static final String STORY_HEALTH = "blc_story_health", STORY_DAMAGE = "blc_story_damage";

    /** For spawners whose enemies do not call {@link #applyHealth} themselves: acts only on era 2 or later missions. */
    public static void applyStoryPower(LivingEntity enemy) {
        if (writeStoryPower(enemy)) applyHealth(enemy);
    }

    /**
     * An order enemy takes the arc its owner has reached, never the owner's attributes. The common enemy of that arc is a
     * Brute; the other variants keep their own share of it, so a Swift stays frail and a Flying one stays light.
     * A rare enemy (Gillian) has its own health for the arc and keeps the damage of its own attacks.
     */
    public static void applyOrderPower(LivingEntity enemy, int era) {
        var tag = enemy.getPersistentData();
        boolean boss = isBoss(enemy);
        MissionPower.Strength strength = MissionPower.of(era, "", "", boss);
        if (strength == null || tag.contains(STORY_HEALTH)) return;
        double health = strength.health(), damage = strength.light();
        if (boss) {
            health = MissionPower.rareHealth(era);
            damage = enemy.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        } else if (enemy instanceof com.bleachmod.entity.HollowEntity hollow && hollow.usesVariants()) {
            var brute = com.bleachmod.entity.HollowVariant.BRUTE;
            health *= hollow.getVariant().health / brute.health;
            damage *= hollow.getVariant().damage / brute.damage;
        }
        tag.putDouble(STORY_HEALTH, health);
        tag.putDouble(STORY_DAMAGE, damage);
        applyHealth(enemy);
    }

    private static boolean isBoss(LivingEntity enemy) {
        return enemy instanceof com.bleachmod.entity.StoryBossEntity || enemy instanceof com.bleachmod.entity.HollowBossEntity
                || enemy instanceof com.bleachmod.entity.AcidwireEntity;
    }

    /** Records on the enemy what its mission asks for, once. False when the mission leaves it as it is. */
    private static boolean writeStoryPower(LivingEntity enemy) {
        var tag = enemy.getPersistentData();
        if (tag.contains(STORY_HEALTH)) return true;
        String key = tag.getString(Reference.TAG_QUEST_KEY);
        Quest quest = key.isBlank() ? null : QuestRegistry.getQuest(key);
        Saga saga = quest == null ? null : QuestRegistry.getSaga(quest.getSagaId());
        if (saga == null) return false;
        boolean boss = isBoss(enemy);
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(enemy.getType());
        MissionPower.Strength strength = MissionPower.of(saga.getEra(), key, String.valueOf(id), boss);
        if (strength == null) return false;
        tag.putDouble(STORY_HEALTH, strength.health());
        tag.putDouble(STORY_DAMAGE, strength.light());
        return true;
    }

    /** Puts the recorded base values back, for entities that rewrite their base attributes (Hollow variants). */
    public static void restoreStoryPower(LivingEntity enemy) {
        var tag = enemy.getPersistentData();
        if (!tag.contains(STORY_HEALTH)) return;
        AttributeInstance health = enemy.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(tag.getDouble(STORY_HEALTH));
        AttributeInstance damage = enemy.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) damage.setBaseValue(tag.getDouble(STORY_DAMAGE));
    }
}
