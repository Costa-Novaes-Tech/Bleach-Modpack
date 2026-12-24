package com.bleachmod.common.quest;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.TechniqueProgression;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.server.world.BleachDimensions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * B4, mission 2: what a "fight" is. Server memory only; only finished, valid fights reach the save (the mission count).
 * <ul>
 * <li><b>Starts</b> when the drawn sealed sword damages a Hollow, or a Hollow takes health from the player.</li>
 * <li>Every Hollow that joins before the end belongs to the same fight.</li>
 * <li><b>Ends</b> when all of them are dead and no other Hollow nearby is after the player. It needs at least one kill by
 * the player. Senbonzakura: no enemy took health from the player meanwhile. Benihime: two different sealed techniques.</li>
 * <li><b>Is abandoned</b> (nothing counted, nothing lost) after 15 s without a blow, on death, logout or change of
 * dimension, on releasing the sword or on striking a Hollow with something else.</li>
 * </ul>
 */
public final class BondFights {
    private BondFights() {}

    public static final int REQUIRED_TECHNIQUES = 2;
    public static final int IDLE_TICKS = 300;
    /** A technique used this shortly before the first blow belongs to the fight it opens. */
    public static final int OPENING_TICKS = 100;
    private static final double HUNTER_RADIUS = 24;

    private static final class Fight {
        final Map<UUID, LivingEntity> standing = new LinkedHashMap<>();
        final Set<Integer> techniques = new HashSet<>();
        final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        int kills;
        boolean hit;
        long last;
        Fight(ServerPlayer player, long now) {
            dimension = player.level().dimension();
            last = now;
        }
    }

    private static final Map<UUID, Fight> FIGHTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<Integer, Long>> CASTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MASTERY_TOLD = new ConcurrentHashMap<>();

    public static boolean fighting(ServerPlayer player) { return FIGHTS.containsKey(player.getUUID()); }

    public static void forget(ServerPlayer player) {
        FIGHTS.remove(player.getUUID());
        CASTS.remove(player.getUUID());
        MASTERY_TOLD.remove(player.getUUID());
    }

    public static void clear() {
        FIGHTS.clear();
        CASTS.clear();
        MASTERY_TOLD.clear();
    }

    /** The sword whose bond mission this player may be fighting for right now, or null. */
    private static String bonding(ServerPlayer player, PlayerData data) {
        CharacterData character = data.getCharacter();
        String identity = character.getZanpakutoIdentity();
        if (!player.isAlive() || player.isSpectator() || player.isCreative() || BleachDimensions.isInnerWorld(player.level().dimension())
                || !data.getPlayerQuestData().isAccepted(ZanpakutoQuestline.bondKey(identity))) return null;
        return identity;
    }

    private static boolean sealed(PlayerData data) {
        String form = data.getCharacter().getActiveForm();
        return form.isEmpty() || "sealed".equals(form);
    }

    private static boolean drawn(ServerPlayer player, String identity) {
        return FirstZanpakutoChoice.option(identity)
                .map(option -> player.getMainHandItem().is(FirstZanpakutoChoice.sword(option))).orElse(false)
                && !SheathedWeapon.is(player.getMainHandItem());
    }

    private static boolean mastered(ServerPlayer player, PlayerData data, long now) {
        if (data.getCharacter().getMastery("zanpakuto", "sealed") >= TechniqueProgression.SHIKAI_MASTERY) return true;
        Long told = MASTERY_TOLD.get(player.getUUID());
        if (told == null || now - told >= 1200) {
            MASTERY_TOLD.put(player.getUUID(), now);
            tell(player, "message.bleachmod.bond.mastery", TechniqueProgression.SHIKAI_MASTERY);
        }
        return false;
    }

    private static Fight open(ServerPlayer player, long now) {
        Fight fight = FIGHTS.computeIfAbsent(player.getUUID(), id -> {
            Fight made = new Fight(player, now);
            CASTS.getOrDefault(id, Map.of()).forEach((slot, at) -> { if (now - at <= OPENING_TICKS) made.techniques.add(slot); });
            return made;
        });
        fight.last = now;
        return fight;
    }

    /** The player's blow took health from a Hollow. */
    public static void struck(ServerPlayer player, PlayerData data, HollowEntity hollow, long now) {
        String identity = bonding(player, data);
        if (identity == null) return;
        if (!sealed(data) || !drawn(player, identity)) {
            abandon(player, true);
            return;
        }
        if (!mastered(player, data, now)) return;
        open(player, now).standing.put(hollow.getUUID(), hollow);
    }

    /** Something took health from the player. Only an enemy's blow counts: not poison, fire or a fall. */
    public static void hurt(ServerPlayer player, PlayerData data, Entity attacker, long now) {
        if (!(attacker instanceof LivingEntity enemy) || attacker == player
                || !(attacker instanceof Enemy || attacker instanceof Player)) return;
        String identity = bonding(player, data);
        if (identity == null || !sealed(data)) return;
        Fight fight = FIGHTS.get(player.getUUID());
        if (fight == null) {
            if (!(enemy instanceof HollowEntity) || !mastered(player, data, now)) return;
            fight = open(player, now);
        }
        fight.last = now;
        if (enemy instanceof HollowEntity) fight.standing.put(enemy.getUUID(), enemy);
        if (!fight.hit && CharacterData.SENBONZAKURA.equals(identity)) tell(player, "message.bleachmod.bond.hit");
        fight.hit = true;
    }

    /** A sealed technique went off. */
    public static void used(ServerPlayer player, PlayerData data, int slot, long now) {
        if (bonding(player, data) == null || !sealed(data)) return;
        CASTS.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(slot, now);
        Fight fight = FIGHTS.get(player.getUUID());
        if (fight != null) {
            fight.techniques.add(slot);
            fight.last = now;
        }
    }

    /** A Hollow of this player's fight died; {@code killer} is whoever the damage came from. */
    public static void died(ServerPlayer player, PlayerData data, LivingEntity hollow, Entity killer, long now) {
        Fight fight = FIGHTS.get(player.getUUID());
        if (fight == null || fight.standing.remove(hollow.getUUID()) == null) return;
        if (killer == player) fight.kills++;
        fight.last = now;
        resolve(player, data, fight);
    }

    /** Upkeep: abandons what stopped being a fight and closes one that was waiting for a hunter to give up. */
    public static void tick(ServerPlayer player, PlayerData data, long now) {
        Fight fight = FIGHTS.get(player.getUUID());
        if (fight == null) return;
        if (bonding(player, data) == null || fight.dimension != player.level().dimension()) {
            FIGHTS.remove(player.getUUID());
            return;
        }
        if (!sealed(data) || now - fight.last >= IDLE_TICKS) {
            abandon(player, true);
            return;
        }
        fight.standing.values().removeIf(hollow -> hollow.isRemoved() || !hollow.isAlive());
        if (fight.standing.isEmpty()) resolve(player, data, fight);
    }

    public static void abandon(ServerPlayer player, boolean tell) {
        if (FIGHTS.remove(player.getUUID()) != null && tell) tell(player, "message.bleachmod.bond.interrupted");
    }

    private static void resolve(ServerPlayer player, PlayerData data, Fight fight) {
        if (!fight.standing.isEmpty() || !player.serverLevel().getEntitiesOfClass(HollowEntity.class,
                player.getBoundingBox().inflate(HUNTER_RADIUS), h -> h.isAlive() && h.getTarget() == player).isEmpty()) return;
        FIGHTS.remove(player.getUUID());
        CASTS.remove(player.getUUID());
        String identity = bonding(player, data);
        if (identity == null || fight.kills == 0) return;
        if (CharacterData.SENBONZAKURA.equals(identity) && fight.hit) {
            tell(player, "message.bleachmod.bond.hit_lost");
        } else if (CharacterData.BENIHIME.equals(identity) && fight.techniques.size() < REQUIRED_TECHNIQUES) {
            tell(player, "message.bleachmod.bond.few_techniques");
        } else {
            String key = ZanpakutoQuestline.bondKey(identity);
            if (ZanpakutoQuestline.advance(player, data, key))
                tell(player, "message.bleachmod.bond.won",
                        data.getPlayerQuestData().getProgress(key).getObjectiveProgress(0), ZanpakutoQuestline.FIGHTS);
        }
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), false);
    }
}
