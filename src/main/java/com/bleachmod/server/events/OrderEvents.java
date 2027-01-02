package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.events.BleachEvents;
import com.bleachmod.common.order.OrderHooks;
import com.bleachmod.common.order.OrderRewards;
import com.bleachmod.common.order.OrderService;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.spawn.HollowSpawner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Game events that drive the Denreishinki order service. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class OrderEvents {
    static {
        OrderHooks.ORDERS = OrderService::handle;
    }

    private OrderEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) OrderService.tick(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            OrderService.suspend(player);
        } else if (event.getEntity() instanceof Mob mob && HollowSpawner.orderId(mob) != null) {
            ServerPlayer owner = MissionDifficultyService.owner(mob);
            if (owner != null) OrderService.onOrderMobDeath(owner, mob);
        }
    }

    /** Order and lure Hollows hit with their owner's mission difficulty. */
    @SubscribeEvent
    public static void scaleDamage(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof Mob mob
                && (HollowSpawner.orderId(mob) != null || mob.getPersistentData().hasUUID(HollowSpawner.TAG_LURE_OWNER))
                && !event.getSource().is(MissionDifficultyService.MISSION_ATTACK)) {
            event.setAmount(MissionDifficultyService.scaleDamage(mob, event.getAmount()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getSource().getEntity() instanceof ServerPlayer player) {
            OrderService.recordDamage(player, mob, event.getAmount());
        }
    }

    /**
     * New order Hollows get their owner's health multiplier; ones saved with a chunk whose staging is over (or whose
     * owner is away, which restages the order) are dropped.
     */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var tag = event.getEntity().getPersistentData();
        if (!tag.hasUUID(HollowSpawner.TAG_ORDER_ID)) return;
        if (event.loadedFromDisk()) {
            ServerPlayer owner = tag.hasUUID(Reference.TAG_QUEST_OWNER)
                    ? level.getServer().getPlayerList().getPlayer(tag.getUUID(Reference.TAG_QUEST_OWNER)) : null;
            UUID id = tag.getUUID(HollowSpawner.TAG_ORDER_ID);
            if (owner == null || OrderService.isOrphan(owner, event.getEntity(), id)) {
                event.setCanceled(true);
                return;
            }
        }
        if (event.getEntity() instanceof Mob mob && mob instanceof Enemy) HollowSpawner.applyDifficulty(mob);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        // Covers a save written without a logout (crash).
        if (event.getEntity() instanceof ServerPlayer player) OrderService.suspend(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) OrderService.suspend(player);
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) OrderService.suspend(player);
    }

    /** A completed campaign mission resets the repetition penalty. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void campaignCompleted(BleachEvents.QuestCompletedEvent event) {
        if (event.getQuest().isStory()) {
            PlayerCapability.get(event.getPlayer()).ifPresent(data -> OrderRewards.resetStreak(data.getOrders()));
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        OrderService.reset();
    }
}
