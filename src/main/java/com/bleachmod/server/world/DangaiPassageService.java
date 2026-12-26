package com.bleachmod.server.world;

import com.bleachmod.BleachMod;
import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.quest.CampaignActivities;
import com.bleachmod.common.quest.CampaignMission;
import com.bleachmod.common.quest.CampaignSites;
import com.bleachmod.common.quest.CampaignSitesFile;
import com.bleachmod.common.quest.QuestAvailabilityChecker;
import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.registry.ModEntities;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * MAIN-SUB-08 (minimal version): the generated Dangai corridor. Activates the mission once the Urahara shop
 * underground exists, runs the player through the corridor and always gives them a way out.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class DangaiPassageService {
    /** Fixed spot of the corridor template in {@code bleachmod:dangai} (the dimension is empty, nothing to dig). */
    public static final BlockPos CORRIDOR_ORIGIN = new BlockPos(0, 64, 0);
    public static final String URAHARA_CONTEXT = "karakura_passagem";
    public static final int CHECKPOINT_RADIUS = 4;
    /** The gate marker counts as "inside the frame" within this distance. */
    private static final double RETURN_GATE_RADIUS = 1.6;
    /** The platform spans a few blocks around {@code arrival_provisional}; farther away in the Dangai is the corridor. */
    private static final double PLATFORM_RADIUS = 9;

    /** What the run needs from the placed corridor. */
    public record Route(BlockPos entry, List<CampaignSites.Point> points, BlockPos arrival, BlockPos returnGate) {}

    public enum Exit { UNDERGROUND, RESPAWN, NONE }

    public enum Arrival { SOUL_SOCIETY, PLATFORM, NONE }

    /** Moves a player without any check; GameTests swap it because Forge's fake players cannot change dimension. */
    @FunctionalInterface
    public interface Mover {
        void teleport(ServerPlayer player, ServerLevel level, Vec3 at, float yaw);
    }

    private static final Mover REAL_MOVER = (player, level, at, yaw) -> player.teleportTo(level, at.x, at.y, at.z, yaw, player.getXRot());
    private static volatile Mover mover = REAL_MOVER;
    private static volatile KarakuraSites sitesOverride;
    private static volatile long lastActivationTry;

    private DangaiPassageService() {}

    // ---- test seams ----

    /** GameTests only: replaces the teleport and the site index; pass nulls to restore. */
    public static void useForTest(@Nullable Mover testMover, @Nullable KarakuraSites testSites) {
        mover = testMover == null ? REAL_MOVER : testMover;
        sitesOverride = testSites;
    }

    private static KarakuraSites sites(MinecraftServer server) {
        KarakuraSites override = sitesOverride;
        return override != null ? override : KarakuraSites.get(server);
    }

    // ---- route ----

    /** The corridor's route when its site is placed with every marker the flow needs. */
    public static Optional<Route> route(KarakuraSites sites) {
        var info = sites.site(StorySite.DANGAI);
        if (info.isEmpty() || !info.get().markers().keySet().containsAll(StorySite.DANGAI.requiredMarkers())) return Optional.empty();
        var markers = info.get().markers();
        var points = new ArrayList<CampaignSites.Point>();
        for (String name : List.of("cp1", "cp2", "cp3", "exit_gate")) points.add(new CampaignSites.Point(markers.get(name), CHECKPOINT_RADIUS));
        return Optional.of(new Route(markers.get("entry"), List.copyOf(points), markers.get("arrival_provisional"), markers.get("return_gate")));
    }

    public static Optional<Route> route(MinecraftServer server) {
        return route(sites(server));
    }

    // ---- activation ----

    /**
     * Makes the mission playable: Urahara near the underground's Senkaimon, the corridor in the Dangai and the
     * {@code {"mode":"dangai"}} entry in campaign_sites.json. The entry is written last, only when the rest exists,
     * because it is what removes the mission's pending state. Returns true when everything is in place.
     */
    public static boolean activate(MinecraftServer server, KarakuraSites sites, BlockPos corridorOrigin,
                                   BiPredicate<String, JsonObject> writeEntry) {
        var underground = sites.site(StorySite.URAHARA_UNDERGROUND);
        if (underground.isEmpty() || underground.get().marker("senkaimon").isEmpty()) return false;
        if (!ensureUrahara(server, underground.get())) return false;
        if (!ensureCorridor(server, sites, corridorOrigin)) return false;
        var entry = new JsonObject();
        entry.addProperty("mode", CampaignSites.DangaiPassage.MODE);
        return writeEntry.test(CampaignMission.Activity.EXPEDITION.key(), entry);
    }

    /** Places the corridor once (again over itself if the saved record lacks a marker of the current template). */
    public static boolean ensureCorridor(MinecraftServer server, KarakuraSites sites, BlockPos origin) {
        if (route(sites).isPresent()) return true;
        var existing = sites.site(StorySite.DANGAI);
        if (existing.isEmpty() && !sites.canAttempt(StorySite.DANGAI, server.overworld().getGameTime())) return false;
        ServerLevel dangai = server.getLevel(BleachDimensions.DANGAI);
        var placed = dangai == null ? null : SitePlacer.placeFixed(dangai, StorySite.DANGAI, existing.map(SiteInfo::origin).orElse(origin));
        if (placed == null) {
            sites.markAttemptFailed(StorySite.DANGAI, server.overworld().getGameTime());
            BleachMod.LOGGER.warn("The Dangai corridor could not be placed");
            return false;
        }
        sites.record(server, StorySite.DANGAI, BleachDimensions.DANGAI, placed.origin(), placed.markers(), false);
        return route(sites).isPresent();
    }

    /** Spawns the Urahara of {@code karakura_passagem} beside the Senkaimon unless one is already indexed. */
    public static boolean ensureUrahara(MinecraftServer server, SiteInfo underground) {
        BlockPos gate = underground.marker("senkaimon").orElse(null);
        ServerLevel level = server.getLevel(underground.dimensionKey());
        if (gate == null || level == null) return false;
        if (QuestNpcLocations.get(server).resolveContext("urahara", URAHARA_CONTEXT, underground.dimension(), null,
                gate.getX(), gate.getY(), gate.getZ()) != null) return true;
        level.getChunk(gate);
        var npc = ModEntities.NPC_URAHARA.get().create(level);
        if (npc == null) return false;
        var spot = findSafe(gate, 2, 5, 1, 2, pos -> {
            npc.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                    && level.noCollision(npc) && !level.containsAnyLiquid(npc.getBoundingBox());
        });
        if (spot.isEmpty()) { npc.discard(); return false; }
        npc.moveTo(spot.get().getX() + .5, spot.get().getY(), spot.get().getZ() + .5);
        npc.setQuestContext(URAHARA_CONTEXT);
        if (level.addFreshEntity(npc)) return true;
        QuestNpcLocations.get(server).remove(npc.getUUID(), level.dimension().location());
        npc.discard();
        return false;
    }

    // ---- entering and arriving ----

    /** Teleports the player to the corridor's entry. */
    public static boolean enter(ServerPlayer player, Route route) {
        ServerLevel dangai = player.server.getLevel(BleachDimensions.DANGAI);
        return dangai != null && moveSafely(player, dangai, route.entry(), 0F);
    }

    /**
     * Where the run ends: the Soul Society map's spawn in History Mode (searching nearby ground when the exact spot is
     * blocked), otherwise, or when that fails, the provisional platform at the end of the corridor.
     */
    public static Arrival arrive(ServerPlayer player, Route route) {
        var soul = HistoryWorld.destination(HistoryWorld.SOUL_SOCIETY);
        if (soul.isPresent()) {
            var destination = soul.get();
            ServerLevel level = player.server.getLevel(destination.dimension());
            if (level != null) {
                var spot = findSafe(BlockPos.containing(destination.x(), destination.y(), destination.z()), 0, 6, 3, 6,
                        pos -> CampaignActivities.safeArrival(player, level, pos));
                if (spot.isPresent()) {
                    mover.teleport(player, level, Vec3.atBottomCenterOf(spot.get()), destination.yaw());
                    if (player.serverLevel() == level) return Arrival.SOUL_SOCIETY;
                }
            }
        }
        ServerLevel dangai = player.server.getLevel(BleachDimensions.DANGAI);
        return dangai != null && moveSafely(player, dangai, route.arrival(), 0F) ? Arrival.PLATFORM : Arrival.NONE;
    }

    /**
     * Nearest standable position to {@code base} (within [minRadius, maxRadius] horizontally, {@code below}/{@code above}
     * vertically), ring by ring and nearest height first. Pure: the world check is the predicate.
     */
    public static Optional<BlockPos> findSafe(BlockPos base, int minRadius, int maxRadius, int below, int above, Predicate<BlockPos> safe) {
        for (int r = minRadius; r <= maxRadius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int k = 0; k <= Math.max(below, above); k++) {
                        if (k <= above && safe.test(base.offset(dx, k, dz))) return Optional.of(base.offset(dx, k, dz));
                        if (k > 0 && k <= below && safe.test(base.offset(dx, -k, dz))) return Optional.of(base.offset(dx, -k, dz));
                    }
                }
            }
        }
        return Optional.empty();
    }

    // ---- the way out ----

    /** The player leaves the Dangai: the underground's Senkaimon when it exists, otherwise their respawn. */
    public static Exit returnToSafety(ServerPlayer player) {
        MinecraftServer server = player.server;
        var underground = sites(server).site(StorySite.URAHARA_UNDERGROUND);
        if (underground.isPresent()) {
            BlockPos mark = underground.get().marker("senkaimon").or(() -> underground.get().marker("ladder_bottom")).orElse(null);
            ServerLevel level = server.getLevel(underground.get().dimensionKey());
            if (mark != null && level != null) {
                level.getChunk(mark);
                var spot = findSafe(mark, 0, 3, 2, 3, pos -> CampaignActivities.safeArrival(player, level, pos));
                if (spot.isPresent()) {
                    mover.teleport(player, level, Vec3.atBottomCenterOf(spot.get()), player.getYRot());
                    if (player.serverLevel() == level) { say(player, "message.bleachmod.story.dangai_back_shop"); return Exit.UNDERGROUND; }
                }
            }
        }
        if (toRespawn(player)) { say(player, "message.bleachmod.story.dangai_back_spawn"); return Exit.RESPAWN; }
        return Exit.NONE;
    }

    private static boolean toRespawn(ServerPlayer player) {
        return toRespawn(player, mover);
    }

    /** The bed or anchor when usable, else the world spawn. Shared with the Inner Worlds, which pass their own mover. */
    static boolean toRespawn(ServerPlayer player, Mover mover) {
        MinecraftServer server = player.server;
        BlockPos bed = player.getRespawnPosition();
        // An Inner World is never a respawn point: the way out of one must not lead back into it.
        ServerLevel level = bed == null || BleachDimensions.isInnerWorld(player.getRespawnDimension()) ? null
                : server.getLevel(player.getRespawnDimension());
        if (level != null) {
            var spot = findSafe(bed, 0, 2, 2, 2, pos -> CampaignActivities.safeArrival(player, level, pos));
            if (spot.isPresent()) {
                mover.teleport(player, level, Vec3.atBottomCenterOf(spot.get()), player.getYRot());
                if (player.serverLevel() == level) return true;
            }
        }
        // World spawn is the floor of the guarantee: this one is not checked, so the player is never left in the Dangai.
        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        overworld.getChunk(spawn);
        BlockPos ground = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
        mover.teleport(player, overworld, Vec3.atBottomCenterOf(ground), player.getYRot());
        return player.serverLevel() == overworld;
    }

    /** Right click on a block of the return Senkaimon. Returns true when the click was used. */
    public static boolean useBlock(ServerPlayer player, BlockPos pos) {
        if (player.level().dimension() != BleachDimensions.DANGAI || CampaignActivities.isRunning(player)) return false;
        var route = route(player.server);
        if (route.isEmpty() || route.get().returnGate().distSqr(pos) > 9) return false;
        returnToSafety(player);
        return true;
    }

    /** Per-player upkeep in the Dangai: the return gate, and the way out for anyone stranded in the corridor. */
    public static void tickPlayer(ServerPlayer player) {
        if (player.level().dimension() != BleachDimensions.DANGAI || !player.isAlive() || player.isCreative() || player.isSpectator()
                || CampaignActivities.isRunning(player)) return;
        var route = route(player.server);
        if (route.isPresent()) {
            Vec3 gate = Vec3.atBottomCenterOf(route.get().returnGate());
            if (player.position().distanceToSqr(gate) <= RETURN_GATE_RADIUS * RETURN_GATE_RADIUS) { returnToSafety(player); return; }
            Vec3 platform = Vec3.atBottomCenterOf(route.get().arrival());
            if (player.position().distanceToSqr(platform) <= PLATFORM_RADIUS * PLATFORM_RADIUS) return;
        }
        returnToSafety(player);
    }

    private static boolean moveSafely(ServerPlayer player, ServerLevel level, BlockPos pos, float yaw) {
        if (!CampaignActivities.safeArrival(player, level, pos)) return false;
        mover.teleport(player, level, Vec3.atBottomCenterOf(pos), yaw);
        return player.serverLevel() == level;
    }

    private static void say(ServerPlayer player, String key) {
        ActionFeedbackS2C.refuse(player, Component.translatable(key));
    }

    // ---- events ----

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer) return;
        if (player.tickCount % 5 == 0) tickPlayer(player);
        if (player.tickCount % 40 == 11) activateIfNeeded(player);
    }

    /** Entering the dangai (or loading into it) without a run: out, never stuck. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == BleachDimensions.DANGAI
                && !CampaignActivities.isRunning(player) && !player.isCreative() && !player.isSpectator()) returnToSafety(player);
    }

    /** Called when the mission is visible to a player and not configured yet (old saves with the 08 pending included). */
    public static void activateIfNeeded(ServerPlayer player) {
        String key = CampaignMission.Activity.EXPEDITION.key();
        var quest = QuestRegistry.getQuest(key);
        var data = PlayerCapability.get(player).orElse(null);
        // Pending content is only present while campaign_sites.json has no entry for the mission.
        if (quest == null || quest.getStory().pendingContent().isBlank() || data == null || data.getPlayerQuestData().isCompleted(key)
                || !QuestAvailabilityChecker.isVisible(data, quest)) return;
        // A failing step (malformed file, missing template) is retried about once a minute, not every check.
        long now = player.server.getTickCount();
        if (now - lastActivationTry < 1200 && lastActivationTry != 0) return;
        lastActivationTry = now;
        activate(player.server, sites(player.server), CORRIDOR_ORIGIN, (entryKey, entry) -> CampaignSitesFile.ensureEntry(player.server, entryKey, entry));
    }
}
