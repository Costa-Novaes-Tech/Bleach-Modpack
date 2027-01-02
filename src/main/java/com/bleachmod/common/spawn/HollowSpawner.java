package com.bleachmod.common.spawn;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.MissionDifficultyService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Shared placement and tagging of mission, order and lure enemies. The placement search is the one the story
 * missions use ({@code StoryQuestService.placeActor}): loaded space only, no blocks placed, no chunks forced.
 * Story and quest services move onto this class in a later step, without changing their behaviour.
 */
public final class HollowSpawner {
    private HollowSpawner() {}

    /** Order instance an enemy belongs to (Denreishinki). */
    public static final String TAG_ORDER_ID = "blc_order_id";
    /** Player who broke the Hollow lure that called this enemy. */
    public static final String TAG_LURE_OWNER = "blc_lure_owner";

    /**
     * Creates, places, tags and adds one mob. {@code tagger} runs after placement and before {@code finalizeSpawn}, so
     * owner tags are there when difficulty and variants are applied. Returns null when the type is not a mob or no
     * spot fits.
     */
    @Nullable
    public static Mob spawn(ServerPlayer player, EntityType<?> type, BlockPos anchor, int minimum, int maximum,
                            List<Mob> prepared, Consumer<Mob> tagger) {
        ServerLevel level = player.serverLevel();
        if (!(type.create(level) instanceof Mob mob)) return null;
        if (!placeActor(player, mob, anchor, minimum, maximum, prepared)) { mob.discard(); return null; }
        tagger.accept(mob);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        if (!level.addFreshEntity(mob)) { mob.discard(); return null; }
        prepared.add(mob);
        return mob;
    }

    /**
     * Tags an order enemy: the owner (for mission difficulty, which reads the owner's current choice when there is no
     * quest key) and the order id.
     */
    public static void tagOrder(Mob mob, ServerPlayer owner, UUID orderId) {
        mob.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, owner.getUUID());
        mob.getPersistentData().putUUID(TAG_ORDER_ID, orderId);
    }

    /** Tags a lure enemy: it only hunts the player who broke the lure. */
    public static void tagLure(Mob mob, ServerPlayer owner) {
        mob.getPersistentData().putUUID(Reference.TAG_QUEST_OWNER, owner.getUUID());
        mob.getPersistentData().putUUID(TAG_LURE_OWNER, owner.getUUID());
    }

    @Nullable
    public static UUID orderId(Mob mob) {
        var tag = mob.getPersistentData();
        return tag.hasUUID(TAG_ORDER_ID) ? tag.getUUID(TAG_ORDER_ID) : null;
    }

    /** Applies the owner's mission difficulty health multiplier (call after tagging). */
    public static void applyDifficulty(Mob mob) {
        MissionDifficultyService.applyHealth(mob);
    }

    /**
     * Search only loaded space near the anchor, without placing blocks or forcing chunks. The first pass keeps to
     * the anchor's own height (dy +2..-3), which is right for arenas and flat ground; on uneven terrain it finds nothing,
     * so an open-air anchor gets a second, wider pass over the sloped columns, reading their ground from the heightmap.
     */
    public static boolean placeActor(ServerPlayer player, Mob mob, BlockPos anchor, int minimum, int maximum, List<Mob> prepared) {
        var level = player.serverLevel();
        for (int radius = minimum; radius <= maximum; radius += 2) {
            for (int angle = 0; angle < 360; angle += 30) {
                BlockPos base = anchor.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * radius), 0,
                        (int) Math.round(Math.sin(Math.toRadians(angle)) * radius));
                for (int dy = 2; dy >= -3; dy--) {
                    if (fits(player, mob, base.offset(0, dy, 0), prepared)) return true;
                }
            }
        }
        if (!level.hasChunkAt(anchor) || level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, anchor).getY() > anchor.getY() + 4) {
            return false; // Under a roof or underground (an arena): the ground above is not where the fight belongs.
        }
        for (int radius = minimum; radius <= maximum + 12; radius += 2) {
            for (int angle = 0; angle < 360; angle += 15) {
                BlockPos column = anchor.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * radius), 0,
                        (int) Math.round(Math.sin(Math.toRadians(angle)) * radius));
                if (!level.hasChunkAt(column)) continue;
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                int dy = ground.getY() - anchor.getY();
                // Columns within the first pass's height band were already tried (flat ground adds nothing here).
                if ((dy > 2 || dy < -3) && Math.abs(dy) <= 24 && fits(player, mob, ground, prepared)) return true;
            }
        }
        return false;
    }

    /** Puts the mob at {@code pos} (feet) if the spot is solid below, free, dry, in the border and clear of the others. */
    public static boolean fits(ServerPlayer player, Mob mob, BlockPos pos, List<Mob> prepared) {
        var level = player.serverLevel();
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, player.getYRot(), 0);
        return level.getWorldBorder().isWithinBounds(mob.getBoundingBox()) && level.noCollision(mob)
                && !level.containsAnyLiquid(mob.getBoundingBox()) && mob.distanceToSqr(player) >= 16
                && prepared.stream().noneMatch(other -> other.getBoundingBox().intersects(mob.getBoundingBox()))
                && (!(mob instanceof com.bleachmod.entity.StoryMenosEntity) || com.bleachmod.entity.StoryMenosEntity.hasHeadroom(level, pos));
    }
}
