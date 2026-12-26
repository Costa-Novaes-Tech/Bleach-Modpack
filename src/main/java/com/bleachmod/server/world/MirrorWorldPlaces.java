package com.bleachmod.server.world;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.MirrorWorldS2C;
import com.bleachmod.common.world.mirror.*;
import com.bleachmod.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;
import java.util.*;

/**
 * The avenue of each player in the inner world of Senbonzakura: raised in slices while the player still meditates, turned from trees into blades
 * when the name is heard, and put back as it was when the player leaves. Nothing about it is saved: every visit compares the place
 * with how it has to be, so a scene cut short, even by a crash, is mended before anybody comes in again.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class MirrorWorldPlaces {
    /** Blocks placed and blocks looked at per tick, over all places. */
    public static final int SLICE = 900, LOOK = 6000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final class Place {
        final ServerLevel level; final BlockPos floor; int pair, part; boolean ready; @Nullable ServerPlayer guest; int name = -1;
        Place(ServerLevel level, BlockPos floor) { this.level = level; this.floor = floor; }
    }
    private static final Map<BlockPos, Place> PLACES = new LinkedHashMap<>(); private static final List<List<MirrorWorld.Part>> PAIRS = new ArrayList<>();
    /** The slowest slice and the slowest change of a pair so far, for whoever measures. */
    public static long slowestSliceNs, slowestPairNs;
    private MirrorWorldPlaces() { }

    private static List<MirrorWorld.Part> parts(int pair) { while (PAIRS.size() < MirrorWorld.PAIRS) PAIRS.add(MirrorWorld.pair(PAIRS.size())); return PAIRS.get(pair); }
    private static Place place(ServerLevel level, BlockPos center) { return PLACES.computeIfAbsent(center.below(), floor -> new Place(level, floor)); }

    // ---- raising ----

    /** Begins to raise the place this player would go to now, a slice per tick. Harmless when it already stands or is being raised. */
    public static void prepare(ServerPlayer player) { var level = player.server.getLevel(BleachDimensions.INNER_WORLD_SENBONZAKURA); if (level != null) InnerWorldService.place(player, level).ifPresent(center -> { var place = place(level, center); COMING.put(player.getUUID(), place); }); }
    private static final Map<UUID, Place> COMING = new HashMap<>();
    /** Whether nothing is missing in the place prepared for this player. */
    public static boolean ready(ServerPlayer player) { var place = COMING.get(player.getUUID()); return place != null && place.ready; }
    /** The player is about to arrive: whatever is still missing is placed at once. Returns where to look: at the moon. */
    static float receive(ServerPlayer player, ServerLevel level, BlockPos center, float yaw) {
        if (level.dimension() != BleachDimensions.INNER_WORLD_SENBONZAKURA) return yaw; var place = place(level, center); if (place.name >= 0) restart(place); while (!place.ready) raise(place, Integer.MAX_VALUE, Integer.MAX_VALUE); empty(place); COMING.remove(player.getUUID()); place.guest = player; return 0;
    }
    /** For the dev command: raise the place first, a slice per tick, and only then take the player there, with the spirit waiting ahead. */
    public static void visit(ServerPlayer player) { prepare(player); VISITORS.add(player.getUUID()); }
    private static final Set<UUID> VISITORS = new LinkedHashSet<>();
    private static void visits(net.minecraft.server.MinecraftServer server) {
        for (var it = VISITORS.iterator(); it.hasNext(); ) { var player = server.getPlayerList().getPlayer(it.next()); if (player != null && COMING.containsKey(player.getUUID()) && !ready(player)) continue; it.remove(); if (player == null) continue;
            PlayerCapability.get(player).ifPresent(data -> { var block = InnerWorldService.enter(player, data, com.bleachmod.common.data.CharacterData.SENBONZAKURA); if (block == InnerWorldService.Block.OK) spirit(player.serverLevel(), player.position().add(0, 0, 9)); else player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("command.bleachmod.mirrorworld.refused", block.name())); }); }
    }
    private static void spirit(ServerLevel level, net.minecraft.world.phys.Vec3 at) { var spirit = com.bleachmod.registry.ModEntities.SPIRIT_SENBONZAKURA.get().create(level); if (spirit == null) return; spirit.moveTo(at.x, at.y, at.z, 180, 0); spirit.setYHeadRot(180); spirit.setYBodyRot(180); spirit.yBodyRotO = spirit.yHeadRotO = 180; level.addFreshEntity(spirit); }
    /** Nobody is left waiting in the place of somebody who went away. */
    private static void empty(Place place) { place.level.getEntitiesOfClass(com.bleachmod.entity.ZanpakutoSpiritEntity.class, new net.minecraft.world.phys.AABB(place.floor).inflate(80, 40, 160)).forEach(net.minecraft.world.entity.Entity::discard); }
    private static void release(Place place) { place.guest = null; empty(place); restart(place); }
    private static void restart(Place place) { place.name = -1; place.ready = false; place.pair = place.part = 0; }
    private static int raise(Place place, int slice, int look) {
        int placed = 0;
        while (!place.ready && placed < slice && look-- > 0) {
            var parts = parts(place.pair); if (place.part >= parts.size()) { place.part = 0; if (++place.pair >= MirrorWorld.PAIRS) place.ready = true; continue; }
            var p = parts.get(place.part++); if (put(place, p.at(), p.tree())) placed++;
        }
        return placed;
    }
    private static boolean put(Place place, BlockPos at, BlockState state) { var there = place.floor.offset(at); return place.level.getBlockState(there) != state && place.level.setBlock(there, state, FLAGS); }

    // ---- the name ----

    /** Pair by pair, from the player to the moon, the trees give way to the blades. False when the player is not in a whole place, or has already heard it. */
    public static boolean name(ServerPlayer player) {
        var place = of(player); if (place == null || !place.ready || place.name >= 0) return false; place.name = 0; tell(place, MirrorWorldS2C.NAME); return true;
    }
    /** Ticks since the name began to be heard, or -1. */
    public static int nameAge(ServerPlayer player) { var place = of(player); return place == null ? -1 : place.name; }
    @Nullable private static Place of(ServerPlayer player) { for (var p : PLACES.values()) if (p.guest == player) return p; return null; }
    private static void change(Place place, int pair) { long began = System.nanoTime(); for (var p : parts(pair)) put(place, p.at(), p.blade()); slowestPairNs = Math.max(slowestPairNs, System.nanoTime() - began); }
    /** Trees again, without leaving: to see the scene once more. */
    public static boolean again(ServerPlayer player) { var place = of(player); if (place == null) return false; restart(place); tell(place, MirrorWorldS2C.TREES); return true; }
    private static void tell(Place place, byte kind) { if (place.guest != null && !(place.guest instanceof FakePlayer)) NetworkHandler.sendToPlayer(new MirrorWorldS2C(kind, place.floor), place.guest); }

    // ---- upkeep ----

    /** One tick of every place. Public for GameTests, whose players are in no player list. */
    public static void tick() {
        if (PLACES.isEmpty()) return; long began = System.nanoTime(); int left = SLICE; boolean worked = false;
        for (var it = PLACES.values().iterator(); it.hasNext(); ) { var place = it.next();
            if (place.guest != null && gone(place)) release(place);
            if (!place.ready) { if (left > 0) { left -= raise(place, left, LOOK); worked = true; } }
            else if (place.name >= 0) { int age = ++place.name - MirrorWorld.COVER; if (age >= 0 && age % MirrorWorld.BEAT == 0 && age / MirrorWorld.BEAT < MirrorWorld.PAIRS) change(place, age / MirrorWorld.BEAT); }
            else if (place.guest == null && !waited(place)) { it.remove(); COMING.values().remove(place); } // whole, and nobody is coming
        }
        if (worked) slowestSliceNs = Math.max(slowestSliceNs, System.nanoTime() - began);
    }
    /** A place raised for somebody who still meditates is remembered as whole for a while; forgetting it only means looking at it again. */
    private static final int WAIT = 1200; private static final Map<Place, Integer> WAITING = new WeakHashMap<>();
    private static boolean waited(Place place) { return WAITING.merge(place, 1, Integer::sum) < WAIT; }
    /** Left, died, disconnected or was taken elsewhere. */
    private static boolean gone(Place place) { var p = place.guest; return p.isRemoved() || p.hasDisconnected() || p.level() != place.level || !PlayerCapability.get(p).map(d -> d.getInnerWorld().inside()).orElse(false); }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e) { if (e.phase != TickEvent.Phase.END) return; tick(); if (!VISITORS.isEmpty()) visits(e.getServer()); }
    @SubscribeEvent public static void out(PlayerEvent.PlayerLoggedOutEvent e) { for (var place : PLACES.values()) if (place.guest == e.getEntity()) release(place); COMING.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void arrived(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getTo() == BleachDimensions.INNER_WORLD_SENBONZAKURA && e.getEntity() instanceof ServerPlayer player) { var place = of(player); if (place != null) tell(place, MirrorWorldS2C.ARRIVED); } }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { PLACES.clear(); WAITING.clear(); VISITORS.clear(); COMING.clear(); }
    /**
     * The floor of the dimension is made of single blocks of water; here each stretch learns how to be drawn together. Worlds that knew the
     * dimension before have some of its first floor, of stone, which becomes water too.
     */
    @SubscribeEvent public static void floor(ChunkEvent.Load e) {
        if (!(e.getChunk() instanceof LevelChunk chunk) || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != BleachDimensions.INNER_WORLD_SENBONZAKURA) return;
        int y = InnerWorldSlots.FLOOR_Y - 1; var section = chunk.getSection(chunk.getSectionIndex(y)); var water = ModBlocks.INNER_MIRROR.get().defaultBlockState(); var corner = section.getBlockState(0, y & 15, 0);
        if (!corner.is(Blocks.SMOOTH_STONE) && corner != water) return; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) section.setBlockState(x, y & 15, z, MirrorBlock.endless(water, x, z), false); chunk.setUnsaved(true);
    }
}
