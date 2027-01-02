package com.bleachmod.common;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.common.spawn.HollowSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** SP for defeating an enemy that fights ({@link CombatFoes}), paid to every player who damaged it in that fight. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class KillRewards {
    /** Marks a creature a spawner made: it never pays. */
    public static final String TAG_SPAWNER = "blc_from_spawner";
    public static final int DAILY_FULL_KILLS = 40;
    /** A blow older than this belongs to an earlier fight. */
    private static final long FIGHT_TICKS = 2400;
    private static final String DAY_TAG = "bleachmod_kill_day";

    private record Blow(ServerPlayer player, long time) {}
    /** Enemy to the players who hit it; in memory only, dropped when the enemy dies or unloads. */
    private static final Map<Entity, Map<UUID, Blow>> FIGHTS = new HashMap<>();

    private KillRewards() {}

    /** SP one kill is worth at full value. */
    public static int value(double maxHealth) {
        return (int) Math.max(1, Math.round(0.45 * Math.sqrt(maxHealth)));
    }

    public static boolean remembers(Entity enemy) { return FIGHTS.containsKey(enemy); }

    @SubscribeEvent(receiveCanceled = true)
    public static void spawned(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER) event.getEntity().getPersistentData().putBoolean(TAG_SPAWNER, true);
    }

    /** A spawner's zombie that drowns is still the spawner's. */
    @SubscribeEvent
    public static void converted(LivingConversionEvent.Post event) {
        if (event.getEntity().getPersistentData().getBoolean(TAG_SPAWNER))
            event.getOutcome().getPersistentData().putBoolean(TAG_SPAWNER, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damaged(LivingDamageEvent event) {
        LivingEntity enemy = event.getEntity();
        if (enemy.level().isClientSide || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !CombatFoes.fights(enemy)) return;
        FIGHTS.computeIfAbsent(enemy, key -> new HashMap<>()).put(player.getUUID(), new Blow(player, enemy.level().getGameTime()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        LivingEntity enemy = event.getEntity();
        if (enemy.level().isClientSide) return;
        Map<UUID, Blow> blows = FIGHTS.remove(enemy);
        if (blows == null) return;
        var tag = enemy.getPersistentData();
        // Lure enemies keep the lure's own rule.
        if (tag.getBoolean(TAG_SPAWNER) || tag.hasUUID(HollowSpawner.TAG_LURE_OWNER) || !CombatFoes.fights(enemy)) return;
        long now = enemy.level().getGameTime();
        blows.forEach((id, blow) -> {
            if (now - blow.time() > FIGHT_TICKS) return;
            ServerPlayer player = enemy.getServer().getPlayerList().getPlayer(id);
            if (player == null) player = blow.player();
            if (!player.isRemoved()) pay(player, value(enemy.getMaxHealth()), now);
        });
    }

    /** Pays one kill, halved after the day's full kills. Returns the SP given. */
    private static int pay(ServerPlayer player, int full, long now) {
        PlayerData data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter()) return 0;
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag counter = persisted.getCompound(DAY_TAG);
        long day = Math.floorDiv(now, com.bleachmod.common.order.OrderData.DAY_TICKS);
        int kills = counter.getLong("day") == day ? counter.getInt("kills") : 0;
        int sp = kills < DAILY_FULL_KILLS ? full : Math.max(1, full / 2);
        counter.putLong("day", day);
        counter.putInt("kills", Math.min(DAILY_FULL_KILLS, kills + 1));
        persisted.put(DAY_TAG, counter);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        new TpsReward(sp).give(player, data);
        SyncHelper.progression(player);
        SyncHelper.resources(player);
        return sp;
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) FIGHTS.remove(event.getEntity());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { FIGHTS.clear(); }
}
