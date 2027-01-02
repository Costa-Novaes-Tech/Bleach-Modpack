package com.bleachmod.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;

/**
 * Prepares the chunks where a test creates entities: loads them, waits until they tick entities and lets them go when the
 * test ends, passed or failed. Without it, a server running behind skips the chunk queue and may run the whole test before
 * the chunk is promoted; the entity then stays at tick zero. The wait blocks inside the current tick, so delays and timeouts
 * still count from the start of the scene: waiting in test ticks does not help, because a late server spends them in a burst.
 */
final class GameTestStage {
    /** Loads a chunk up to the entity-ticking level (33 - 2 = 31), like a forced chunk but without saving it in the world. */
    private static final int ENTITY_TICKING = 2;
    private static final long DEADLINE_SECONDS = 60;
    private static final TicketType<Long> TICKET = TicketType.create("bleachmod_gametest_stage", Long::compareTo);
    private static final Map<GameTestInfo, Stage> OPEN = new HashMap<>();
    private static long nextKey;

    private record Stage(long key, Set<ChunkPos> chunks, Map<BlockPos, BlockState> before, List<Object> ears) { }

    private GameTestStage() { }

    /** Every chunk within {@code radius} blocks of the center, in both horizontal axes. */
    static void around(GameTestHelper helper, Vec3 center, int radius) {
        box(helper, center, radius, radius);
    }

    /** The scene of a player who faces +Z: what is beside and behind, and {@code distance} blocks ahead. */
    static void ahead(GameTestHelper helper, Vec3 player, int distance) {
        box(helper, player, 16, distance);
    }

    private static void box(GameTestHelper helper, Vec3 center, int radius, int ahead) {
        var chunks = new LinkedHashSet<ChunkPos>();
        BlockPos at = BlockPos.containing(center);
        for (int x = (at.getX() - radius) >> 4; x <= (at.getX() + radius) >> 4; x++)
            for (int z = (at.getZ() - radius) >> 4; z <= (at.getZ() + ahead) >> 4; z++) chunks.add(new ChunkPos(x, z));
        open(helper, chunks);
    }

    /** Only the chunks that hold these positions. */
    static Stage at(GameTestHelper helper, BlockPos... positions) {
        var chunks = new LinkedHashSet<ChunkPos>();
        for (BlockPos position : positions) chunks.add(new ChunkPos(position));
        return open(helper, chunks);
    }

    /**
     * Puts these blocks, and what was there comes back when the test ends, passed or failed: the test world is kept between runs,
     * and a floor left in the sky stops the line of sight of other tests.
     */
    static void build(GameTestHelper helper, Collection<BlockPos> positions, BlockState state) {
        Stage stage = at(helper, positions.toArray(BlockPos[]::new));
        for (BlockPos position : positions) {
            BlockPos fixed = position.immutable();
            stage.before.putIfAbsent(fixed, helper.getLevel().getBlockState(fixed));
            helper.getLevel().setBlockAndUpdate(fixed, state);
        }
    }

    /** What the server plays within {@code radius} blocks, as "tick:sound" counted from now, until the test ends. */
    static List<String> hear(GameTestHelper helper, Vec3 where, double radius) {
        var heard = new ArrayList<String>();
        ServerLevel level = helper.getLevel();
        long start = level.getGameTime();
        Consumer<PlayLevelSoundEvent.AtPosition> places = e -> note(heard, level, start, e, e.getPosition().distanceTo(where) < radius);
        Consumer<PlayLevelSoundEvent.AtEntity> bodies = e -> note(heard, level, start, e, e.getEntity().position().distanceTo(where) < radius);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtPosition.class, places);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtEntity.class, bodies);
        at(helper, BlockPos.containing(where)).ears.addAll(List.of(places, bodies));
        return heard;
    }

    private static void note(List<String> heard, ServerLevel level, long start, PlayLevelSoundEvent event, boolean near) {
        if (near && event.getLevel() == level && event.getSound() != null)
            heard.add(level.getGameTime() - start + ":" + event.getSound().value().getLocation().getPath());
    }

    private static Stage open(GameTestHelper helper, Set<ChunkPos> chunks) {
        GameTestInfo test = ObfuscationReflectionHelper.getPrivateValue(GameTestHelper.class, helper, "f_127595_");
        if (test == null) throw new IllegalStateException("Test info not found");
        Stage stage = OPEN.get(test);
        if (stage == null) {
            stage = new Stage(nextKey++, new LinkedHashSet<>(), new LinkedHashMap<>(), new ArrayList<>());
            OPEN.put(test, stage);
            test.addListener(new Release());
        }
        var source = helper.getLevel().getChunkSource();
        for (ChunkPos chunk : chunks)
            if (stage.chunks.add(chunk)) source.addRegionTicket(TICKET, chunk, ENTITY_TICKING, stage.key);
        await(helper.getLevel(), chunks);
        return stage;
    }

    /** For tests that already keep their own chunks loaded: only waits. */
    static void await(ServerLevel level, Collection<ChunkPos> chunks) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(DEADLINE_SECONDS);
        for (ChunkPos chunk : chunks) {
            BlockPos corner = chunk.getWorldPosition();
            while (!level.isPositionEntityTicking(corner)) {
                if (System.nanoTime() > deadline)
                    throw new IllegalStateException("The stage chunk " + chunk + " never started ticking entities");
                // Straight from the chunk queue: a server running behind skips it in its own loop.
                if (!level.getChunkSource().pollTask()) LockSupport.parkNanos(100_000L);
            }
        }
    }

    private static final class Release implements GameTestListener {
        @Override public void testStructureLoaded(GameTestInfo test) { }
        @Override public void testPassed(GameTestInfo test) { release(test); }
        @Override public void testFailed(GameTestInfo test) { release(test); }

        private static void release(GameTestInfo test) {
            Stage stage = OPEN.remove(test);
            if (stage == null) return;
            stage.ears.forEach(MinecraftForge.EVENT_BUS::unregister);
            stage.before.forEach(test.getLevel()::setBlockAndUpdate);
            var source = test.getLevel().getChunkSource();
            for (ChunkPos chunk : stage.chunks) source.removeRegionTicket(TICKET, chunk, ENTITY_TICKING, stage.key);
        }
    }
}
