package com.bleachmod.common.order.lure;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.order.LureService;
import com.bleachmod.common.order.OrderHooks;
import com.bleachmod.common.spawn.HollowSpawner;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.UUID;

/** Server events of the Hollow lure, including the rule that lure enemies hunt only their user. */
@Mod.EventBusSubscriber(modid = "bleachmod")
public final class LureEvents {
    static {
        OrderHooks.LURE = player -> PlayerCapability.get(player).ifPresent(data -> {
            data.getOrders().lureConfirmed = true;
            SyncHelper.orders(player);
        });
    }

    private LureEvents() {}

    @Nullable
    private static UUID owner(@Nullable Entity entity) {
        if (!(entity instanceof Mob mob)) return null;
        var tag = mob.getPersistentData();
        return tag.hasUUID(HollowSpawner.TAG_LURE_OWNER) ? tag.getUUID(HollowSpawner.TAG_LURE_OWNER) : null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) LureService.tickAll();
    }

    @SubscribeEvent
    public static void changeTarget(LivingChangeTargetEvent event) {
        UUID owner = owner(event.getEntity());
        LivingEntity target = event.getNewTarget();
        if (owner != null && target != null && !owner.equals(target.getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void attack(LivingAttackEvent event) {
        UUID owner = owner(event.getSource().getEntity());
        if (owner != null && !owner.equals(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LureService.abort(player);
            return;
        }
        UUID owner = owner(event.getEntity());
        if (owner == null) return;
        Entity killer = event.getSource().getEntity();
        Mob mob = (Mob) event.getEntity();
        LureEvent running = LureService.find(owner);
        if (running != null) running.onDeath(mob, killer != null && owner.equals(killer.getUUID()));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LureService.abort(player);
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LureService.abort(player);
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        LureService.abortAll();
    }

    /** Lure enemies saved with a chunk (crash, unloaded when the lure ended) never come back. */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk() && owner(event.getEntity()) != null
                && !LureService.tracks((Mob) event.getEntity())) event.setCanceled(true);
    }
}
