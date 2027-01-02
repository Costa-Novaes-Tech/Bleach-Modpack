package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.world.UraharaShopGeneration;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Staffs Urahara's shop and field as the Substituto missions that use them become visible: the shop for the Kon
 * mission (04), the field for PREP-01. Placement of the sites themselves is {@link UraharaShopGeneration}.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class UraharaShopEvents {
    /** Ambient NPCs of the shop; no mission uses this context. */
    public static final String SHOP_AMBIENT = "karakura_loja_ambiente";
    /** Ururu in the field; no mission uses this context. */
    public static final String FIELD_AMBIENT = "karakura_campo_ambiente";
    public static final String PREP_KEY = CampaignMission.Activity.PREPARATION.key();
    private static final int CHECK_INTERVAL = 40;

    private UraharaShopEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer
                || player.tickCount % CHECK_INTERVAL != 0) return;
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter() || !"shinigami".equals(data.getCharacter().getRace())) return;
        serve(player, data, KarakuraSites.get(player.server), UraharaShopGeneration.DEFAULT, true);
    }

    /** One check for one player: place what a visible mission needs, then staff it. Exposed for tests. */
    public static void serve(ServerPlayer player, com.bleachmod.common.data.PlayerData data, KarakuraSites sites,
                             UraharaShopGeneration.Placer placer, boolean sync) {
        var progress = data.getPlayerQuestData();
        boolean shopWanted = wanted(data, progress, KonSchoolQuest.KEY);
        boolean fieldWanted = wanted(data, progress, PREP_KEY);
        if (!shopWanted && !fieldWanted) return;
        var server = player.server;
        if (!UraharaShopGeneration.ensure(server, sites, player, placer, sync)) return;
        // The shop is placed in the anchor's dimension; only staff it while the player is there.
        if (player.level().dimension() != UraharaShopGeneration.shopLevel(server, sites).dimension()) return;
        if (shopWanted) staffShop(server, sites);
        if (fieldWanted) {
            staffField(server, sites);
            ensurePrepSite(server, sites);
        }
    }

    private static boolean wanted(com.bleachmod.common.data.PlayerData data, PlayerQuestData progress, String key) {
        if (progress.isCompleted(key)) return false;
        var quest = QuestRegistry.getQuest(key);
        return quest != null && (progress.isAccepted(key) || QuestAvailabilityChecker.isVisible(data, quest));
    }

    /** Urahara at the counter plus Tessai, Ururu and Jinta as scenery. Returns true if the shop exists. */
    public static boolean staffShop(MinecraftServer server, KarakuraSites sites) {
        SiteInfo shop = sites.site(StorySite.URAHARA_SHOP).orElse(null);
        if (shop == null) return false;
        ServerLevel level = server.getLevel(shop.dimensionKey());
        if (level == null) return false;
        placeAtMarker(level, ModEntities.NPC_URAHARA.get(), KonSchoolQuest.GIVER, KonSchoolQuest.SHOP, shop.marker("npc:urahara").orElse(null));
        placeAtMarker(level, ModEntities.NPC_TESSAI.get(), "tessai", SHOP_AMBIENT, shop.marker("npc:tessai").orElse(null));
        placeAtMarker(level, ModEntities.NPC_URURU.get(), "ururu", SHOP_AMBIENT, shop.marker("npc:ururu").orElse(null));
        placeAtMarker(level, ModEntities.NPC_JINTA.get(), "jinta", SHOP_AMBIENT, shop.marker("npc:jinta").orElse(null));
        return true;
    }

    /** Urahara (the PREP-01 giver) and an ambient Ururu in the training field. */
    public static boolean staffField(MinecraftServer server, KarakuraSites sites) {
        SiteInfo field = sites.site(StorySite.URAHARA_UNDERGROUND).orElse(null);
        if (field == null) return false;
        ServerLevel level = server.getLevel(field.dimensionKey());
        if (level == null) return false;
        placeAtMarker(level, ModEntities.NPC_URAHARA.get(), "urahara", "karakura_campo", field.marker("npc:urahara").orElse(null));
        placeAtMarker(level, ModEntities.NPC_URURU.get(), "ururu", FIELD_AMBIENT, field.marker("npc:ururu").orElse(null));
        return true;
    }

    /** With the field in place, gives PREP-01 its arena unless the save's campaign_sites.json already has an entry. */
    public static void ensurePrepSite(MinecraftServer server, KarakuraSites sites) {
        if (sites.site(StorySite.URAHARA_UNDERGROUND).isEmpty()) return;
        var quest = QuestRegistry.getQuest(PREP_KEY);
        // Only a quest still waiting for its site needs the file touched (skips disk reads on every check).
        if (quest == null || !quest.isStory() || quest.getStory().pendingContent().isBlank()) return;
        var entry = new JsonObject();
        entry.addProperty("arena_radius", 20);
        CampaignSitesFile.ensureEntry(server, PREP_KEY, entry);
    }

    /**
     * Puts an NPC at a marker unless that NPC is already indexed in the context or standing there. Returns the new
     * entity, or null when nothing was placed (missing marker, unloaded chunk, duplicate).
     */
    public static QuestNpcEntity placeAtMarker(ServerLevel level, EntityType<QuestNpcEntity> type, String npcId,
                                               String context, BlockPos marker) {
        if (marker == null || !level.hasChunkAt(marker)) return null;
        var server = level.getServer();
        var index = QuestNpcLocations.get(server);
        if (index.resolveContext(npcId, context, level.dimension().location(), null,
                marker.getX(), marker.getY(), marker.getZ()) != null) return null;
        // An entity whose chunk just loaded may not be indexed yet: look at the marker too.
        boolean present = !level.getEntitiesOfClass(QuestNpcEntity.class, new AABB(marker).inflate(6),
                npc -> npcId.equals(npc.getNpcId()) && (npc.getQuestContext().isEmpty() || context.equals(npc.getQuestContext()))).isEmpty();
        if (present) return null;
        var npc = type.create(level);
        if (npc == null) return null;
        npc.moveTo(marker.getX() + .5, marker.getY(), marker.getZ() + .5);
        npc.setQuestContext(context);
        if (!level.addFreshEntity(npc)) {
            index.remove(npc.getUUID(), level.dimension().location());
            npc.discard();
            return null;
        }
        return npc;
    }
}
