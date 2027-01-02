package com.bleachmod.common.quest;

import com.bleachmod.entity.HollowBossEntity;
import com.bleachmod.entity.QuestNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Marks in the Ichigo house template, viewed from the street on its south side. */
public final class RukiaHouseEncounter {
    public static final BlockPos RUKIA_OFFSET = new BlockPos(59, 2, 52);
    private static final BlockPos OLD_RUKIA_OFFSET = new BlockPos(39, 2, 48);
    // The road is south of the curb. The Hollow emerges on the east side of the lamp post.
    private static final BlockPos BOSS_OFFSET = new BlockPos(65, 1, 59);
    private static final BlockPos PLAYER_OFFSET = new BlockPos(60, 1, 62);
    static final float PLAYER_YAW = -150;
    private static final String HOUSE_ORIGIN = "blc_ichigo_house_origin";

    private RukiaHouseEncounter() {}

    public static void placeRukia(QuestNpcEntity rukia, BlockPos origin) {
        BlockPos pos = origin.offset(RUKIA_OFFSET);
        rukia.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        rukia.getPersistentData().putLong(HOUSE_ORIGIN, origin.asLong());
    }

    /** Upgrade the previously generated NPC in place, preserving the quest's bound UUID. */
    public static void relocateLegacyRukia(QuestNpcEntity rukia) {
        if (!RukiaOpeningQuest.isRukia(rukia) || rukia.getPersistentData().contains(HOUSE_ORIGIN)
                || !(rukia.level() instanceof ServerLevel level)) return;
        BlockPos origin = rukia.blockPosition().subtract(OLD_RUKIA_OFFSET);
        BlockPos pole = origin.offset(60, 2, 52);
        BlockPos door = origin.offset(38, 3, 43);
        if (!level.hasChunkAt(pole) || !level.hasChunkAt(door)
                || !level.getBlockState(pole).is(Blocks.ANDESITE_WALL)
                || !level.getBlockState(pole.above(11)).is(Blocks.SEA_LANTERN)
                || !level.getBlockState(door).is(Blocks.BIRCH_DOOR)) return;
        BlockPos pos = origin.offset(RUKIA_OFFSET);
        Vec3 feet = Vec3.atBottomCenterOf(pos);
        var bounds = rukia.getBoundingBox().move(feet.subtract(rukia.position()));
        if (!level.hasChunkAt(pos) || !solidGround(level, pos) || !level.noCollision(rukia, bounds)
                || level.containsAnyLiquid(bounds)) return;
        placeRukia(rukia, origin);
        QuestNpcLocations.get(level.getServer()).update(rukia);
    }

    static BlockPos origin(QuestNpcEntity rukia) {
        var tag = rukia.getPersistentData();
        return tag.contains(HOUSE_ORIGIN) ? BlockPos.of(tag.getLong(HOUSE_ORIGIN)) : null;
    }

    static boolean placeBoss(ServerPlayer player, HollowBossEntity boss, BlockPos origin) {
        var level = player.serverLevel();
        BlockPos landing = origin.offset(BOSS_OFFSET);
        BlockPos mark = origin.offset(PLAYER_OFFSET);
        if (!level.hasChunkAt(landing) || !level.hasChunkAt(mark)
                || !solidGround(level, landing) || !solidGround(level, mark)) return false;
        var playerBounds = player.getDimensions(Pose.STANDING).makeBoundingBox(playerMark(origin));
        Vec3 exitDirection = playerMark(origin).subtract(Vec3.atBottomCenterOf(landing));
        float yaw = (float) Math.toDegrees(Math.atan2(-exitDirection.x, exitDirection.z));
        boss.moveTo(landing.getX() + .5, landing.getY(), landing.getZ() + .5, yaw, 0);
        var bossBounds = boss.getBoundingBox();
        return level.getWorldBorder().isWithinBounds(bossBounds)
                && level.getWorldBorder().isWithinBounds(playerBounds)
                && level.noCollision(boss, bossBounds) && level.noCollision(player, playerBounds)
                && !level.containsAnyLiquid(bossBounds) && !level.containsAnyLiquid(playerBounds)
                && level.getEntitiesOfClass(HollowBossEntity.class, bossBounds).isEmpty();
    }

    static Vec3 playerMark(BlockPos origin) {
        return Vec3.atBottomCenterOf(origin.offset(PLAYER_OFFSET));
    }

    private static boolean solidGround(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
}
