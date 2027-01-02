package com.bleachmod.common.order;

import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.SiteInfo;
import com.bleachmod.common.world.StorySite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds where an order happens: around the player, on loaded, dry, open ground, away from the story sites.
 * Never loads or forces a chunk, and tries a bounded number of spots.
 */
public final class OrderSitePicker {
    public static final int MIN_DISTANCE = 48;
    public static final int MAX_DISTANCE = 160;
    /** Horizontal clearance kept around a recorded story site. */
    public static final int SITE_MARGIN = 40;
    private static final int POINTS_OF_INTEREST = 6;
    private static final int RANDOM_TRIES = 24;

    private OrderSitePicker() {}

    @Nullable
    public static BlockPos pick(ServerPlayer player, RandomSource random) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) return null;
        BlockPos from = player.blockPosition();
        List<BoundingBox> keepOut = keepOut(level, KarakuraSites.get(level.getServer()));

        // Points of interest first: villages, then the outskirts of the story places.
        List<BlockPos> preferred = new ArrayList<>();
        List<BlockPos> village = new ArrayList<>(level.getPoiManager()
                .getInRange(type -> type.is(PoiTypes.MEETING) || type.is(PoiTypes.HOME), from, MAX_DISTANCE, PoiManager.Occupancy.ANY)
                .map(record -> record.getPos())
                .filter(pos -> horizontalDistanceSqr(pos, from) >= MIN_DISTANCE * MIN_DISTANCE)
                .limit(64).toList());
        for (int i = 0; i < POINTS_OF_INTEREST && !village.isEmpty(); i++) {
            BlockPos pos = village.remove(random.nextInt(village.size()));
            preferred.add(pos.offset(random.nextInt(17) - 8, 0, random.nextInt(17) - 8));
        }
        for (BoundingBox box : keepOut) preferred.add(outskirt(box, random));
        Collections.shuffle(preferred, new java.util.Random(random.nextLong()));
        for (int i = 0; i < Math.min(preferred.size(), POINTS_OF_INTEREST * 2); i++) {
            BlockPos spot = surface(level, preferred.get(i));
            if (spot != null && acceptable(level, spot, from, keepOut)) return spot;
        }

        for (int i = 0; i < RANDOM_TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = MIN_DISTANCE + 1 + random.nextDouble() * (MAX_DISTANCE - MIN_DISTANCE - 2);
            BlockPos spot = surface(level, from.offset((int) Math.round(Math.cos(angle) * distance), 0,
                    (int) Math.round(Math.sin(angle) * distance)));
            if (spot != null && acceptable(level, spot, from, keepOut)) return spot;
        }
        return null;
    }

    /** The feet position on top of a loaded column, or null when its chunk is not loaded. */
    @Nullable
    public static BlockPos surface(ServerLevel level, BlockPos column) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(column.getX() >> 4, column.getZ() >> 4);
        if (chunk == null) return null;
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX() & 15, column.getZ() & 15) + 1;
        return new BlockPos(column.getX(), y, column.getZ());
    }

    /** Every rule of an order center; {@code feet} is the block an actor would stand in. */
    public static boolean acceptable(ServerLevel level, BlockPos feet, BlockPos player, List<BoundingBox> keepOut) {
        if (level.dimension() != Level.OVERWORLD) return false;
        double distance = horizontalDistanceSqr(feet, player);
        if (distance < MIN_DISTANCE * MIN_DISTANCE || distance > MAX_DISTANCE * MAX_DISTANCE) return false;
        for (BoundingBox box : keepOut) {
            if (feet.getX() >= box.minX() && feet.getX() <= box.maxX() && feet.getZ() >= box.minZ() && feet.getZ() <= box.maxZ())
                return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(feet.getX() >> 4, feet.getZ() >> 4);
        if (chunk == null || !level.getWorldBorder().isWithinBounds(feet)) return false;
        BlockPos ground = feet.below();
        return chunk.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                && chunk.getFluidState(ground).isEmpty()
                && chunk.getFluidState(feet).isEmpty() && chunk.getFluidState(feet.above()).isEmpty()
                && chunk.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && chunk.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                // Open sky: nothing solid, fluid or leafy above the feet.
                && chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX() & 15, feet.getZ() & 15) < feet.getY();
    }

    /** The horizontal boxes (margin included) of the story sites recorded in this dimension. */
    public static List<BoundingBox> keepOut(ServerLevel level, KarakuraSites sites) {
        List<BoundingBox> boxes = new ArrayList<>();
        for (SiteInfo site : sites.snapshot()) {
            if (!site.dimension().equals(level.dimension().location())) continue;
            Vec3i size = level.getServer().getStructureManager().get(site.site().template())
                    .map(template -> template.getSize())
                    .orElse(site.site() == StorySite.ICHIGO_HOUSE ? new Vec3i(72, 27, 63) : new Vec3i(32, 16, 32));
            BlockPos origin = site.origin();
            boxes.add(new BoundingBox(origin.getX() - SITE_MARGIN, origin.getY(), origin.getZ() - SITE_MARGIN,
                    origin.getX() + size.getX() + SITE_MARGIN, origin.getY() + size.getY(), origin.getZ() + size.getZ() + SITE_MARGIN));
        }
        return boxes;
    }

    /** A column a little outside one side of a kept-out box. */
    private static BlockPos outskirt(BoundingBox box, RandomSource random) {
        int out = 2 + random.nextInt(16);
        int x = box.minX() + random.nextInt(box.getXSpan()), z = box.minZ() + random.nextInt(box.getZSpan());
        return switch (random.nextInt(4)) {
            case 0 -> new BlockPos(box.minX() - out, box.minY(), z);
            case 1 -> new BlockPos(box.maxX() + out, box.minY(), z);
            case 2 -> new BlockPos(x, box.minY(), box.minZ() - out);
            default -> new BlockPos(x, box.minY(), box.maxZ() + out);
        };
    }

    private static double horizontalDistanceSqr(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }
}
