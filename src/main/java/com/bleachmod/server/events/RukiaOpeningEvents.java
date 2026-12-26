package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Supplies persistent Karakura story anchors when a map has not authored them yet. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class RukiaOpeningEvents {
    /** Kon stands this far from the shop door: inside {@link KonSchoolQuest#START_RADIUS}, clear of the entrance. */
    private static final int SHOP_KON_RADIUS = 5;

    private RukiaOpeningEvents() {}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer
                || player.tickCount % 40 != 0 || player.level().dimension() != Level.OVERWORLD) return;
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter() || !"shinigami".equals(data.getCharacter().getRace())) return;
        var progress = data.getPlayerQuestData();
        if (!progress.isCompleted(RukiaOpeningQuest.KEY)) {
            provision(player, ModEntities.NPC_RUKIA.get(), "rukia", "karakura_inicio", true);
        } else if (progress.isCompleted(RukiaOpeningQuest.ORIHIME_KEY) && !progress.isCompleted(RukiaOpeningQuest.CHAD_KEY)) {
            provision(player, ModEntities.NPC_SADO_YASUTORA.get(), RukiaOpeningQuest.CHAD_NPC, RukiaOpeningQuest.CHAD_CONTEXT, false);
        } else if (progress.isCompleted(RukiaOpeningQuest.CHAD_KEY) && !progress.isCompleted(KonSchoolQuest.KEY)) {
            var quest = QuestRegistry.getQuest(KonSchoolQuest.KEY);
            if (KonSchoolQuest.isStaged(quest) && QuestAvailabilityChecker.isVisible(data, quest)) provisionKonRoute(player);
        } else if (progress.isCompleted("shinigami_substitute:5") && !progress.isCompleted("shinigami_substitute:6")) {
            var quest = QuestRegistry.getQuest("shinigami_substitute:6");
            if (CampaignMission.isEncounter(quest) && QuestAvailabilityChecker.isVisible(data, quest))
                provision(player, ModEntities.NPC_URYUU.get(), "uryuu", "karakura_isca", false);
        }
    }

    private static void provisionKonRoute(ServerPlayer player) {
        provisionKonRoute(player, com.bleachmod.common.world.KarakuraSites.get(player.server),
                com.bleachmod.server.world.UraharaShopGeneration.DEFAULT, true);
    }

    /** Kon route against an explicit site index and placer (tests); without a shop it keeps the original behavior. */
    public static void provisionKonRoute(ServerPlayer player, com.bleachmod.common.world.KarakuraSites sites,
                                         com.bleachmod.server.world.UraharaShopGeneration.Placer placer, boolean sync) {
        // With Urahara's shop in the world, Urahara stands at his marker and Kon waits by the shop door.
        com.bleachmod.server.world.UraharaShopGeneration.ensure(player.server, sites, player, placer, sync);
        var shop = sites.site(com.bleachmod.common.world.StorySite.URAHARA_SHOP).orElse(null);
        if (shop != null && player.level().dimension() == shop.dimensionKey()) {
            UraharaShopEvents.staffShop(player.server, sites);
            var door = shop.marker("door").orElse(null);
            if (door != null) provision(player, ModEntities.NPC_KON.get(), KonSchoolQuest.TARGET, KonSchoolQuest.SCHOOL,
                    false, door, SHOP_KON_RADIUS);
            return;
        }
        if (shop != null) return;
        provision(player, ModEntities.NPC_URAHARA.get(), KonSchoolQuest.GIVER, KonSchoolQuest.SHOP, false);
        var legacyShop = QuestNpcLocations.get(player.server).resolveContext(KonSchoolQuest.GIVER, KonSchoolQuest.SHOP,
                Level.OVERWORLD.location(), null, player.getX(), player.getY(), player.getZ());
        if (legacyShop != null) provision(player, ModEntities.NPC_KON.get(), KonSchoolQuest.TARGET, KonSchoolQuest.SCHOOL,
                false, legacyShop.pos(), KonSchoolQuest.START_RADIUS + 12);
    }

    private static void provision(ServerPlayer player, EntityType<QuestNpcEntity> type, String npcId, String context, boolean reuseUnscoped) {
        provision(player, type, npcId, context, reuseUnscoped, player.blockPosition(), 12);
    }

    private static void provision(ServerPlayer player, EntityType<QuestNpcEntity> type, String npcId, String context,
                                  boolean reuseUnscoped, BlockPos origin, int firstRadius) {
        var index = QuestNpcLocations.get(player.server);
        if (index.resolveContext(npcId, context, Level.OVERWORLD.location(), null, player.getX(), player.getY(), player.getZ()) != null) return;
        var level = player.serverLevel();
        if (reuseUnscoped) {
            var existing = level.getEntitiesOfClass(QuestNpcEntity.class, player.getBoundingBox().inflate(96),
                    npc -> npcId.equals(npc.getNpcId()) && npc.getQuestContext().isEmpty()).stream()
                    .min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
            if (existing != null) { existing.setQuestContext(context); QuestNavigationEvents.refresh(player); return; }
        }
        for (int radius = firstRadius; radius <= firstRadius + 12; radius += 4) for (int angle = 0; angle < 360; angle += 45) {
            BlockPos horizontal = origin.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * radius), 0,
                    (int) Math.round(Math.sin(Math.toRadians(angle)) * radius));
            if (!level.hasChunkAt(horizontal)) continue;
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, horizontal);
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                    || Math.abs(pos.getY() - origin.getY()) > 12
                    || QuestNpcEntity.crowded(level, pos)) continue;
            var npc = type.create(level);
            if (npc == null) return;
            npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            if (!level.getWorldBorder().isWithinBounds(npc.getBoundingBox()) || !level.noCollision(npc)
                    || level.containsAnyLiquid(npc.getBoundingBox())) { npc.discard(); continue; }
            npc.setQuestContext(context);
            if (level.addFreshEntity(npc)) { QuestNavigationEvents.refresh(player); return; }
            index.remove(npc.getUUID(), level.dimension().location());
            npc.discard();
        }
    }
}
