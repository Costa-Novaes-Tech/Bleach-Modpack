package com.bleachmod.common.world.mirror;

import com.bleachmod.Reference;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * The avenue built in the open sky for a look and for measuring, by the dev command only. It is raised a slice per tick, only where there is
 * air, and taken away again with everything it placed. No dimension, no quest and nothing kept in the save about it.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class MirrorStage {
    /** Blocks placed or removed per tick: the whole avenue takes under half a second. */
    public static final int SLICE = 900;
    /** Whatever the mirror is seen from, no block of the world may be this near. */
    private static final int MARGIN = 2;
    public record Return(ResourceKey<Level> level, Vec3 at, float yaw, float pitch) { }
    private static final class Job { final ServerLevel level; final BlockPos middle; final List<MirrorAvenue.Part> parts; final boolean raise; int next; Job(ServerLevel level, BlockPos middle, List<MirrorAvenue.Part> parts, boolean raise) { this.level = level; this.middle = middle; this.parts = parts; this.raise = raise; } }
    private static final Map<UUID, Job> OPEN = new HashMap<>(); private static final Map<UUID, Return> HOME = new HashMap<>(); private static final Deque<Job> WORK = new ArrayDeque<>();
    /** The slowest slice so far, for whoever measures. */
    public static long slowestNs;
    private MirrorStage() { }

    /** Only air all around, inside the height of the world. */
    public static boolean fits(ServerLevel level, BlockPos middle) {
        if (middle.getY() - MirrorAvenue.DEEP - MARGIN < level.getMinBuildHeight() || middle.getY() + MirrorAvenue.TOP + MARGIN >= level.getMaxBuildHeight()) return false;
        var p = new BlockPos.MutableBlockPos(); for (int x = -MirrorAvenue.HALF - MARGIN; x <= MirrorAvenue.HALF + MARGIN; x++) for (int z = MirrorAvenue.BACK - MARGIN; z <= MirrorAvenue.FRONT + MARGIN; z++) for (int y = -MirrorAvenue.DEEP - MARGIN; y <= MirrorAvenue.TOP + MARGIN; y++)
            if (!level.getBlockState(p.setWithOffset(middle, x, y, z)).isAir()) return false;
        return true;
    }
    public static boolean open(ServerPlayer player, BlockPos middle, boolean reflection) {
        if (OPEN.containsKey(player.getUUID()) || !fits(player.serverLevel(), middle)) return false; var job = new Job(player.serverLevel(), middle, MirrorAvenue.build(reflection), true); OPEN.put(player.getUUID(), job); if (work(job)) WORK.add(job);
        HOME.put(player.getUUID(), new Return(player.level().dimension(), player.position(), player.getYRot(), player.getXRot())); return true;
    }
    /** False when this player has none open. The player goes back to where the avenue was called from. */
    public static boolean close(ServerPlayer player) {
        var job = OPEN.remove(player.getUUID()); if (job == null) return false; WORK.remove(job); WORK.add(new Job(job.level, job.middle, job.parts.subList(0, job.next), false));
        var home = HOME.remove(player.getUUID()); var level = home == null ? null : player.getServer().getLevel(home.level); if (level != null) { player.teleportTo(level, home.at.x, home.at.y, home.at.z, home.yaw, home.pitch); player.fallDistance = 0; } return true;
    }
    /** All of it at once, for tests and captures. */
    public static void now(ServerLevel level, BlockPos middle, boolean reflection, boolean raise) { var job = new Job(level, middle, MirrorAvenue.build(reflection), raise); while (work(job)) { } }

    private static boolean work(Job job) {
        for (int i = 0; i < SLICE && job.next < job.parts.size(); i++, job.next++) {
            var part = job.parts.get(job.next); var at = job.middle.offset(part.at());
            if (job.raise) job.level.setBlock(at, part.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); else if (job.level.getBlockState(at).is(part.state().getBlock())) job.level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return job.next < job.parts.size();
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || WORK.isEmpty()) return; long began = System.nanoTime(); if (!work(WORK.peek())) WORK.poll(); slowestNs = Math.max(slowestNs, System.nanoTime() - began);
    }
    /** Nobody is saved up there: whoever leaves goes home first. */
    @SubscribeEvent public static void left(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer player) close(player); }
    /** What is still standing when the server closes is taken away, so that it does not stay in the world. */
    @SubscribeEvent public static void stop(ServerStoppingEvent e) {
        WORK.stream().filter(j -> !j.raise).toList().forEach(j -> { while (work(j)) { } }); OPEN.values().forEach(j -> { var down = new Job(j.level, j.middle, j.parts.subList(0, j.next), false); while (work(down)) { } }); WORK.clear(); OPEN.clear(); HOME.clear();
    }
}
