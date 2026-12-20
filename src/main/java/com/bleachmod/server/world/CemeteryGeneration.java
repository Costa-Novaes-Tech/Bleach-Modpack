package com.bleachmod.server.world;

import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Lazy placement of the Karakura cemetery (mission 5). Canon puts it on a hillside outside the town, so the search
 * ring around the Karakura anchor is ordered by terrain height and the highest buildable ground wins.
 * Nothing runs at world creation: {@link #ensureCemetery} is called when mission 5 becomes visible.
 */
public final class CemeteryGeneration {
    public static final int MIN_DISTANCE = 250;
    public static final int MAX_DISTANCE = 400;
    private static final StorySite SITE = StorySite.CEMETERY;
    private static final int CANDIDATE_STEP = 32;
    /** Highest ring spots handed to {@link SitePlacer} (each one is a cheap check before any chunk is loaded). */
    private static final int MAX_CENTERS = 10;
    /** Hard cap on ring spots tried in all (the flattest leftovers after the hills), to bound the cost of a failed search. */
    private static final int MAX_TOTAL_CENTERS = 40;
    /** Slack around a ring spot in which the placer may shift the template to find flat, natural ground. */
    private static final int SEARCH_RADIUS = 24;

    /** A ring spot with its sampled average ground height and relief (highest minus lowest sample). */
    public record Spot(BlockPos center, int height, int relief) {}

    /** Tries to place the site around one ring spot; {@code index} varies the seed. Null when nothing fits there. */
    public interface Probe {
        SitePlacer.Result tryAt(BlockPos center, int index);
    }

    private CemeteryGeneration() {}

    /** The cemetery's record, placing it first if it does not exist and a retry is allowed; empty if it is not there. */
    public static Optional<SiteInfo> ensureCemetery(MinecraftServer server, ServerPlayer player) {
        return ensureCemetery(server, KarakuraSites.get(server), player.blockPosition());
    }

    /**
     * Same as {@link #ensureCemetery(MinecraftServer, ServerPlayer)} on a given index. {@code fallbackAnchor} becomes
     * the Karakura anchor only when the world has no other way to know it (see {@link KarakuraSites#resolveAnchor}).
     */
    public static Optional<SiteInfo> ensureCemetery(MinecraftServer server, KarakuraSites sites, BlockPos fallbackAnchor) {
        var existing = sites.site(SITE);
        if (existing.isPresent()) return existing;
        ServerLevel level = server.getLevel(SITE.dimension());
        if (level == null) return Optional.empty();
        long now = level.getGameTime();
        if (!sites.canAttempt(SITE, now)) return Optional.empty();
        BlockPos anchor = sites.resolveAnchor(server, fallbackAnchor);
        var result = place(level, anchor);
        if (result == null) {
            sites.markAttemptFailed(SITE, now);
            return Optional.empty();
        }
        sites.record(server, SITE, level.dimension(), result.origin(), result.markers(), false);
        return sites.site(SITE);
    }

    /** Tries the highest terrain of the ring around the anchor first, then the flattest of the rest. Returns null when nothing fits. */
    static SitePlacer.Result place(ServerLevel level, BlockPos anchor) {
        long seed = level.getSeed() ^ 0x4345_4D45_5445_5259L ^ anchor.asLong();
        var generator = level.getChunkSource().getGenerator();
        var randomState = level.getChunkSource().randomState();
        var spots = new ArrayList<Spot>();
        for (int dx = -MAX_DISTANCE; dx <= MAX_DISTANCE; dx += CANDIDATE_STEP) {
            for (int dz = -MAX_DISTANCE; dz <= MAX_DISTANCE; dz += CANDIDATE_STEP) {
                long distance = (long) dx * dx + (long) dz * dz;
                if (distance < (long) MIN_DISTANCE * MIN_DISTANCE || distance > (long) MAX_DISTANCE * MAX_DISTANCE) continue;
                BlockPos center = anchor.offset(dx, 0, dz);
                if (!level.getWorldBorder().isWithinBounds(center)) continue;
                int sum = 0;
                int low = Integer.MAX_VALUE;
                int high = Integer.MIN_VALUE;
                int[][] samples = {{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}};
                for (int[] s : samples) {
                    int h = generator.getBaseHeight(center.getX() + s[0], center.getZ() + s[1],
                            Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                    sum += h;
                    low = Math.min(low, h);
                    high = Math.max(high, h);
                }
                int average = sum / samples.length;
                if (average > generator.getSeaLevel() + 1) spots.add(new Spot(center, average, high - low));
            }
        }
        Collections.shuffle(spots, new Random(seed)); // Seeded tie-break; the sort below is stable.
        spots.sort((a, b) -> Integer.compare(b.height(), a.height()));
        return firstFit(order(spots), (center, index) -> SitePlacer.place(level, SITE, center, 0, SEARCH_RADIUS, seed + index));
    }

    /**
     * Search order: the {@value #MAX_CENTERS} highest spots first (a hillside is canon), then the flattest of the rest
     * (hills are usually too rugged), capped at {@value #MAX_TOTAL_CENTERS} spots in all.
     */
    public static List<Spot> order(List<Spot> byHeightDescending) {
        var order = new ArrayList<Spot>(byHeightDescending.subList(0, Math.min(MAX_CENTERS, byHeightDescending.size())));
        var rest = new ArrayList<Spot>(byHeightDescending.subList(order.size(), byHeightDescending.size()));
        rest.sort((a, b) -> Integer.compare(a.relief(), b.relief())); // stable: ties keep the seeded shuffle
        order.addAll(rest.subList(0, Math.min(MAX_TOTAL_CENTERS - order.size(), rest.size())));
        return order;
    }

    /** The first result a probe gives over the ordered spots, or null. */
    public static SitePlacer.Result firstFit(List<Spot> ordered, Probe probe) {
        for (int i = 0; i < ordered.size(); i++) {
            var result = probe.tryAt(ordered.get(i).center(), i);
            if (result != null) return result;
        }
        return null;
    }
}
