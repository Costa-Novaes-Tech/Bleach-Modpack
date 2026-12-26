package com.bleachmod.server.events;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quest.CampaignMission;
import com.bleachmod.common.quest.QuestAvailabilityChecker;
import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StoryLocations;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.entity.StoryMenosEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.world.CemeteryGeneration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Puts the NPC that offers each campaign mission from the Grand Fisher on, so a fresh world never stalls:
 * Rukia at the cemetery (mission 5), Uryu on open ground (06B) and Kon in the street in front of the house (07).
 * Mission 06A's Uryu belongs to {@link RukiaOpeningEvents}. Placement never fails the arc: with no site or no
 * anchor the NPC stands near the player, as the opening NPCs do.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class CampaignNpcEvents {
    public static final String GRAND_FISHER = "shinigami_substitute:5";
    public static final String MENOS = "shinigami_substitute:7";
    public static final String RENJI = "shinigami_substitute:8";
    public static final String RUKIA_CONTEXT = "karakura_cemiterio";
    public static final String MENOS_CONTEXT = "karakura_menos";
    public static final String PRISON_CONTEXT = "karakura_prisao";
    /** An impossible anchor, used to tell "no anchor known" from a real one. */
    private static final BlockPos NO_ANCHOR = new BlockPos(0, Integer.MIN_VALUE / 2, 0);

    private CampaignNpcEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer
                || player.tickCount % 40 != 0 || player.level().dimension() != Level.OVERWORLD) return;
        provision(player, KarakuraSites.get(player.server));
    }

    /** One placement pass for the player's current mission (public for the GameTests, which pass their own index). */
    public static void provision(ServerPlayer player, KarakuraSites sites) {
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter() || !"shinigami".equals(data.getCharacter().getRace())) return;
        if (due(data, GRAND_FISHER)) {
            rukia(player, sites);
        } else if (due(data, MENOS)) {
            anchored(player, sites, ModEntities.NPC_URYUU.get(), "uryuu", MENOS_CONTEXT, StoryLocations.MENOS_OFFSET, true);
        } else if (due(data, RENJI)) {
            anchored(player, sites, ModEntities.NPC_KON.get(), "kon", PRISON_CONTEXT, StoryLocations.PRISON_OFFSET, false);
        }
    }

    /** The mission is visible to the player and not finished yet. */
    private static boolean due(com.bleachmod.common.data.PlayerData data, String key) {
        var quest = QuestRegistry.getQuest(key);
        return quest != null && CampaignMission.isEncounter(quest) && !data.getPlayerQuestData().isCompleted(key)
                && QuestAvailabilityChecker.isVisible(data, quest);
    }

    // ---- Rukia at the cemetery ----

    private static void rukia(ServerPlayer player, KarakuraSites sites) {
        if (indexed(player, "rukia", RUKIA_CONTEXT)) return;
        MinecraftServer server = player.server;
        var site = CemeteryGeneration.ensureCemetery(server, sites, player.blockPosition());
        if (site.isPresent()) {
            ServerLevel level = server.getLevel(site.get().dimensionKey());
            BlockPos at = site.get().marker("npc:rukia").orElse(site.get().origin().offset(11, 1, 11));
            // The marker lies in loaded-or-not terrain far from the player; load it, the NPC is saved with its chunk.
            if (level != null && spawn(player, level, ModEntities.NPC_RUKIA.get(), RUKIA_CONTEXT, at,
                    new Search(0, 6, 3, false, true, false, false))) return;
        }
        nearPlayer(player, ModEntities.NPC_RUKIA.get(), RUKIA_CONTEXT, false);
    }

    // ---- Uryu (06B) and Kon (07), relative to the Karakura anchor ----

    private static void anchored(ServerPlayer player, KarakuraSites sites, EntityType<QuestNpcEntity> type, String npcId,
                                 String context, BlockPos offset, boolean headroom) {
        if (indexed(player, npcId, context)) return;
        BlockPos anchor = knownAnchor(player.server, sites);
        if (anchor != null && sites.anchorDimension() == Level.OVERWORLD) {
            // Anchor y + offset y is only a hint: the ground is read from the heightmap, 24 blocks of slack.
            if (spawn(player, player.server.overworld(), type, context, anchor.offset(offset),
                    new Search(0, 12, 24, true, true, headroom, false))) return;
        }
        nearPlayer(player, type, context, headroom);
    }

    /**
     * The Karakura anchor if the world already knows it (a generated house, an indexed opening Rukia, the History
     * map spawn); never invents one from the player's position, so "no anchor" can fall back to the player.
     */
    private static BlockPos knownAnchor(MinecraftServer server, KarakuraSites sites) {
        if (sites.anchor() != null) return sites.anchor();
        var probe = new KarakuraSites();
        BlockPos found = probe.resolveAnchor(server, NO_ANCHOR);
        if (NO_ANCHOR.equals(found)) return null;
        sites.setAnchor(found, probe.anchorDimension());
        return found;
    }

    // ---- placement ----

    private static boolean indexed(ServerPlayer player, String npcId, String context) {
        return QuestNpcLocations.get(player.server).resolveContext(npcId, context, Level.OVERWORLD.location(), null,
                player.getX(), player.getY(), player.getZ()) != null;
    }

    private static void nearPlayer(ServerPlayer player, EntityType<QuestNpcEntity> type, String context, boolean headroom) {
        // Same rings as RukiaOpeningEvents.provision: 12..24 blocks around the player, already-loaded chunks only.
        spawn(player, player.serverLevel(), type, context, player.blockPosition(), new Search(12, 24, 12, true, false, headroom, true));
    }

    /**
     * Where to stand: rings around the origin (every 45 degrees, radius step 2) from {@code first} to {@code last}.
     * {@code heightmap} reads the ground from the surface, otherwise the origin's own y is scanned (a marker inside a
     * structure). {@code force} loads the chunks; without it unloaded columns are skipped. {@code spaced} skips columns within 4 blocks of another quest NPC. {@code maxDy} is how far
     * the ground may be from the origin's y.
     */
    private record Search(int first, int last, int maxDy, boolean heightmap, boolean force, boolean headroom, boolean spaced) {}

    private static boolean spawn(ServerPlayer player, ServerLevel level, EntityType<QuestNpcEntity> type, String context,
                                 BlockPos origin, Search search) {
        for (int radius = search.first(); radius <= search.last(); radius += 2) {
            for (int angle = 0; angle < 360; angle += radius == 0 ? 360 : 45) {
                BlockPos column = origin.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * radius), 0,
                        (int) Math.round(Math.sin(Math.toRadians(angle)) * radius));
                if (search.force()) level.getChunk(column); else if (!level.hasChunkAt(column)) continue;
                int top = search.heightmap() ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).getY()
                        : origin.getY() + 2;
                int bottom = search.heightmap() ? top : origin.getY() - 3;
                for (int y = top; y >= bottom; y--) {
                    BlockPos pos = column.atY(y);
                    BlockPos below = pos.below();
                    if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                            || Math.abs(y - origin.getY()) > search.maxDy()) continue;
                    if (search.headroom() && !StoryMenosEntity.hasHeadroom(level, pos)) continue;
                    if (search.spaced() && QuestNpcEntity.crowded(level, pos)) continue;
                    var npc = type.create(level);
                    if (npc == null) return false;
                    npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
                    if (!level.getWorldBorder().isWithinBounds(npc.getBoundingBox()) || !level.noCollision(npc)
                            || level.containsAnyLiquid(npc.getBoundingBox())) { npc.discard(); continue; }
                    npc.setQuestContext(context);
                    if (level.addFreshEntity(npc)) { QuestNavigationEvents.refresh(player); return true; }
                    QuestNpcLocations.get(player.server).remove(npc.getUUID(), level.dimension().location());
                    npc.discard();
                }
            }
        }
        return false;
    }
}
