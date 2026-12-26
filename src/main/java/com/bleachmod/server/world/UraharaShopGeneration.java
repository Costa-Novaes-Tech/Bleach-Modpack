package com.bleachmod.server.world;

import com.bleachmod.BleachMod;
import com.bleachmod.Reference;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/**
 * Places Urahara's shop (surface) and the training field under it. New worlds get both right after Ichigo's house;
 * old saves and History Mode get them lazily through {@link #ensureShop}. Never changes the house's placement.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class UraharaShopGeneration {
    public static final int MIN_DISTANCE = 120;
    public static final int MAX_DISTANCE = 220;
    private static final int WIDE_MIN_DISTANCE = 60;
    private static final int WIDE_MAX_DISTANCE = 360;
    /** Blocks between the underground ceiling and the shaft's top (roughly 30 below the shop floor to the field floor). */
    public static final int CEILING_DEPTH = 18;
    /** Ceiling depths tried in order when the first one hits a building or a fluid. */
    private static final int[] CEILING_DEPTHS = {CEILING_DEPTH, 14, 22, 28, 34, 40};
    private static final int HISTORY_PLOTS = 250;
    private static final int FALLBACK_MIN = 45;
    private static final int FALLBACK_MAX = 100;

    private UraharaShopGeneration() {}

    /** The terrain-dependent steps, replaceable in tests. */
    public interface Placer {
        SitePlacer.Result shop(ServerLevel level, BlockPos anchor, long seed);

        /** Buries the field under {@code top} (see {@link SitePlacer#placeUnderground}); null if refused. */
        SitePlacer.Result underground(ServerLevel level, BlockPos top, int depth);

        /** Places the field on the surface, near {@code shopOrigin}; null if no terrain fits. */
        SitePlacer.Result surface(ServerLevel level, BlockPos shopOrigin, long seed);
    }

    public static final Placer DEFAULT = new Placer() {
        @Override public SitePlacer.Result shop(ServerLevel level, BlockPos anchor, long seed) {
            // History Mode: the generator is flat but the real blocks are a built city, so most plots fail and more are read.
            int plots = HistoryWorld.isActive() ? HISTORY_PLOTS : SitePlacer.DEFAULT_PLOTS_TO_INSPECT;
            // ...and only plots whose field also fits underground, since the built map refuses most deep volumes.
            java.util.function.Predicate<BlockPos> accept = HistoryWorld.isActive() ? origin -> undergroundFits(level, origin) : origin -> true;
            var shop = SitePlacer.place(level, StorySite.URAHARA_SHOP, anchor, MIN_DISTANCE, MAX_DISTANCE, seed, plots, accept);
            // Rugged or wooded country (jungle, mangrove): look in a wider ring around the same anchor before giving up.
            return shop != null ? shop
                    : SitePlacer.place(level, StorySite.URAHARA_SHOP, anchor, WIDE_MIN_DISTANCE, WIDE_MAX_DISTANCE, seed + 1, plots, accept);
        }

        @Override public SitePlacer.Result underground(ServerLevel level, BlockPos top, int depth) {
            return SitePlacer.placeUnderground(level, StorySite.URAHARA_UNDERGROUND, top, depth);
        }

        @Override public SitePlacer.Result surface(ServerLevel level, BlockPos shopOrigin, long seed) {
            return SitePlacer.place(level, StorySite.URAHARA_UNDERGROUND, shopOrigin, FALLBACK_MIN, FALLBACK_MAX, seed,
                    HistoryWorld.isActive() ? HISTORY_PLOTS : SitePlacer.DEFAULT_PLOTS_TO_INSPECT);
        }
    };

    /** New world: the house was just registered, so the anchor exists; place the shop around it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void generate(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        var sites = KarakuraSites.get(server);
        if (sites.site(StorySite.ICHIGO_HOUSE).isEmpty() || sites.anchor() == null) return;
        ensureShop(server, null);
    }

    /**
     * Lazy placement for old saves, History Mode and worlds without a house. Returns true when the shop is placed
     * (now or before). Retries a failed terrain search only after {@link KarakuraSites#RETRY_DELAY_TICKS}.
     * {@code player} (nullable) only supplies the anchor when the world has none yet.
     */
    public static boolean ensureShop(MinecraftServer server, ServerPlayer player) {
        return ensure(server, KarakuraSites.get(server), player, DEFAULT, true);
    }

    /** {@link #ensureShop} against an explicit index and placer (tests); {@code sync} broadcasts a change to players. */
    public static boolean ensure(MinecraftServer server, KarakuraSites sites, ServerPlayer player, Placer placer, boolean sync) {
        BlockPos anchor = sites.anchor();
        if (anchor == null) {
            if (player == null) return false;
            anchor = sites.resolveAnchor(server, player.blockPosition());
        }
        ServerLevel level = server.getLevel(sites.anchorDimension());
        if (level == null) level = server.overworld();
        boolean changed = place(level, sites, anchor, placer);
        if (changed && sync) KarakuraSitesSync.broadcast(server);
        return sites.site(StorySite.URAHARA_SHOP).isPresent();
    }

    /**
     * Places whatever is missing (shop, then field), recording it in {@code sites} without syncing.
     * Returns true when something was registered.
     */
    public static boolean place(ServerLevel level, KarakuraSites sites, BlockPos anchor, Placer placer) {
        boolean changed = false;
        long now = level.getGameTime();
        if (sites.site(StorySite.URAHARA_SHOP).isEmpty()) {
            if (!sites.canAttempt(StorySite.URAHARA_SHOP, now)) return false;
            // Each retry looks at other candidates; the same seed would repeat the same refusals every 6000 ticks.
            var shop = placer.shop(level, anchor, level.getSeed() + sites.attempts(StorySite.URAHARA_SHOP));
            if (shop == null) {
                BleachMod.LOGGER.info("No natural terrain for Urahara's shop {}–{} blocks from {}", MIN_DISTANCE, MAX_DISTANCE, anchor);
                sites.markAttemptFailed(StorySite.URAHARA_SHOP, now);
                return false;
            }
            sites.put(StorySite.URAHARA_SHOP, level.dimension(), shop.origin(), shop.markers(), false);
            BleachMod.LOGGER.info("Urahara's shop placed at {}", shop.origin());
            changed = true;
        }
        if (sites.site(StorySite.URAHARA_UNDERGROUND).isEmpty() && sites.canAttempt(StorySite.URAHARA_UNDERGROUND, now)) {
            SiteInfo shop = sites.site(StorySite.URAHARA_SHOP).orElseThrow();
            changed |= placeField(level, sites, shop, placer);
        }
        return changed;
    }

    /** Dry run of {@link #placeField}'s underground branch for a shop that would stand at {@code shopOrigin}. */
    private static boolean undergroundFits(ServerLevel level, BlockPos shopOrigin) {
        var shopTemplate = level.getStructureManager().get(StorySite.URAHARA_SHOP.template()).orElse(null);
        var fieldTemplate = level.getStructureManager().get(StorySite.URAHARA_UNDERGROUND.template()).orElse(null);
        if (shopTemplate == null || fieldTemplate == null) return false;
        BlockPos topOffset = SitePlacer.readMarkers(shopTemplate, BlockPos.ZERO).get("ladder_top");
        BlockPos bottom = SitePlacer.readMarkers(fieldTemplate, BlockPos.ZERO).get("ladder_bottom");
        if (topOffset == null || bottom == null) return false;
        BlockPos ladderTop = shopOrigin.offset(topOffset);
        var size = fieldTemplate.getSize();
        int originX = ladderTop.getX() - (bottom.getX() - 1);
        int originZ = ladderTop.getZ() - bottom.getZ();
        BlockPos top = new BlockPos(originX + size.getX() / 2, ladderTop.getY(), originZ + size.getZ() / 2);
        for (int depth : CEILING_DEPTHS) {
            if (shaftIsNatural(level, ladderTop, ladderTop.getY() - depth)
                    && SitePlacer.undergroundFits(level, StorySite.URAHARA_UNDERGROUND, top, depth)) return true;
        }
        return false;
    }

    private static boolean placeField(ServerLevel level, KarakuraSites sites, SiteInfo shop, Placer placer) {
        long now = level.getGameTime();
        var template = level.getStructureManager().get(StorySite.URAHARA_UNDERGROUND.template()).orElse(null);
        BlockPos ladderTop = shop.marker("ladder_top").orElse(null);
        if (template != null && ladderTop != null) {
            var size = template.getSize();
            var offsets = SitePlacer.readMarkers(template, BlockPos.ZERO);
            BlockPos bottom = offsets.get("ladder_bottom");
            if (bottom != null) {
                // The template's ladder column sits one block west of ladder_bottom; line it up with the shop's shaft.
                int originX = ladderTop.getX() - (bottom.getX() - 1);
                int originZ = ladderTop.getZ() - bottom.getZ();
                BlockPos top = new BlockPos(originX + size.getX() / 2, ladderTop.getY(), originZ + size.getZ() / 2);
                for (int depth : CEILING_DEPTHS) {
                    if (!shaftIsNatural(level, ladderTop, ladderTop.getY() - depth)) {
                        BleachMod.LOGGER.info("Urahara's shaft is not natural down to {} below the shop", depth);
                        continue;
                    }
                    var field = placer.underground(level, top, depth);
                    if (field != null) {
                        digShaft(level, ladderTop, field.origin().getY() + size.getY() - 1);
                        sites.put(StorySite.URAHARA_UNDERGROUND, level.dimension(), field.origin(), field.markers(), false);
                        BleachMod.LOGGER.info("Urahara's field placed underground at {} (ceiling {} below the shop)", field.origin(), depth);
                        return true;
                    }
                }
            }
        }
        // Fallback: the same template on the surface beside the shop, with a doorway cut into the wall facing it.
        var surface = placer.surface(level, shop.origin(), (level.getSeed() ^ 0x55524148L) + sites.attempts(StorySite.URAHARA_UNDERGROUND));
        if (surface == null) {
            BleachMod.LOGGER.info("Urahara's field has no terrain, underground or beside the shop");
            sites.markAttemptFailed(StorySite.URAHARA_UNDERGROUND, now);
            return false;
        }
        cutDoorway(level, surface.origin(), shop.origin(), template == null ? 41 : template.getSize().getZ());
        sites.put(StorySite.URAHARA_UNDERGROUND, level.dimension(), surface.origin(), surface.markers(), true);
        BleachMod.LOGGER.info("Urahara's field placed on the surface at {} (underground refused)", surface.origin());
        return true;
    }

    /** True when the shaft column below the shop (plus its ladder backing) is natural, dry rock or soil. */
    private static boolean shaftIsNatural(ServerLevel level, BlockPos ladderTop, int ceilingY) {
        if (ceilingY >= ladderTop.getY() - 1) return true;
        var box = new BoundingBox(ladderTop.getX() - 1, ceilingY + 1, ladderTop.getZ(),
                ladderTop.getX(), ladderTop.getY() - 1, ladderTop.getZ());
        if (!SitePlacer.onlyNatural(level, box)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!level.getBlockState(pos).getFluidState().isEmpty()) return false;
        }
        return true;
    }

    /** Ladder column from the shop's {@code ladder_top} to the field's ceiling layer, backed by solid blocks to the west. */
    private static void digShaft(ServerLevel level, BlockPos ladderTop, int ceilingLayerY) {
        var ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = ceilingLayerY; y <= ladderTop.getY(); y++) {
            BlockPos pos = ladderTop.atY(y);
            BlockPos backing = pos.west();
            if (!level.getBlockState(backing).isFaceSturdy(level, backing, Direction.EAST)) {
                level.setBlock(backing, Blocks.STONE_BRICKS.defaultBlockState(), 2);
            }
            level.setBlock(pos, ladder, 2);
        }
    }

    /** Opens a 3x3 gap in the field's wall that faces the shop, at ground level. */
    private static void cutDoorway(ServerLevel level, BlockPos fieldOrigin, BlockPos shopOrigin, int depth) {
        boolean north = shopOrigin.getZ() < fieldOrigin.getZ() + depth / 2;
        int z = fieldOrigin.getZ() + (north ? 0 : depth - 1);
        for (int x = 19; x <= 21; x++) {
            for (int y = 1; y <= 3; y++) {
                level.setBlock(new BlockPos(fieldOrigin.getX() + x, fieldOrigin.getY() + y, z),
                        Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    /** Marker positions of a placed site, or an empty map. */
    public static Map<String, BlockPos> markers(KarakuraSites sites, StorySite site) {
        return sites.site(site).map(SiteInfo::markers).orElse(Map.of());
    }

    /** Dimension of the shop (the anchor's), for callers that only hold the server. */
    public static ServerLevel shopLevel(MinecraftServer server, KarakuraSites sites) {
        var level = sites.site(StorySite.URAHARA_SHOP).map(info -> server.getLevel(info.dimensionKey())).orElse(null);
        return level != null ? level : server.overworld();
    }
}
