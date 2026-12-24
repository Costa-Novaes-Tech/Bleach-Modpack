package com.bleachmod.server.world;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * B4: an Inner World is not a hideout or a storage. Nothing is built, broken, used, brought in or left there, and dying
 * there is not dying. The Zanpakuto spirits are the only other beings allowed, for the conversations and duels to come.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class InnerWorldRules {
    private InnerWorldRules() {}

    private static boolean inside(Level level) { return BleachDimensions.isInnerWorld(level.dimension()); }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide || !inside(event.getLevel()) || entity instanceof Player
                || entity instanceof ZanpakutoSpiritEntity || entity instanceof ItemEntity) return; // Items are handed back by the sweep.
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void mount(EntityMountEvent event) {
        if (event.isMounting() && inside(event.getLevel())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && inside(level)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void placeBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && inside(level)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void explosion(ExplosionEvent.Detonate event) {
        if (inside(event.getLevel())) event.getAffectedBlocks().clear();
    }

    @SubscribeEvent
    public static void useBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!inside(event.getLevel())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void useItem(PlayerInteractEvent.RightClickItem event) {
        if (!inside(event.getLevel())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void useEntity(PlayerInteractEvent.EntityInteract event) {
        if (!inside(event.getLevel()) || event.getTarget() instanceof ZanpakutoSpiritEntity) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void useEntityAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!inside(event.getLevel()) || event.getTarget() instanceof ZanpakutoSpiritEntity) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void hitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (inside(event.getLevel())) event.setCanceled(true);
    }

    /** Food, potions, bows and everything else that takes time: a consumed item would be lost on the way out. */
    @SubscribeEvent
    public static void startUsing(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player && inside(event.getEntity().level())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void bucket(FillBucketEvent event) {
        if (inside(event.getLevel())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void pearl(EntityTeleportEvent.EnderPearl event) {
        if (inside(event.getPlayer().level())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void chorus(EntityTeleportEvent.ChorusFruit event) {
        if (inside(event.getEntityLiving().level())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void setSpawn(PlayerSetSpawnEvent event) {
        if (event.getNewSpawn() != null && BleachDimensions.isInnerWorld(event.getSpawnLevel())) event.setCanceled(true);
    }

    /** No wear and no wounds from the world; /kill and the like still work, and so will the spirit's blows. */
    @SubscribeEvent
    public static void attack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player && inside(event.getEntity().level())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !(event.getSource().getEntity() instanceof ZanpakutoSpiritEntity)) event.setCanceled(true);
    }

    /** A totem would be spent before the death is refused. */
    @SubscribeEvent
    public static void totem(LivingUseTotemEvent event) {
        if (event.getEntity() instanceof Player && inside(event.getEntity().level())) event.setCanceled(true);
    }

    /** Refused before statistics, scoreboard, drops and experience: waking up is not dying. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (inside(player.level())) {
            event.setCanceled(true);
            player.setHealth(1);
            InnerWorldService.leaveSoon(player);
            return;
        }
        // Died outside while a stay was still open (teleported out in the same tick): end it, the death is a real one.
        PlayerCapability.get(player).ifPresent(data -> {
            if (!data.getInnerWorld().inside()) return;
            GameType mode = GameType.byName(data.getInnerWorld().session().getString("gamemode"), null);
            if (mode != null) player.setGameMode(mode);
            data.getInnerWorld().end();
        });
    }
}
