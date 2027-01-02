package com.bleachmod.server.world;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.SewnSceneS2C;
import com.bleachmod.common.network.s2c.SewnSceneS2C.Kind;
import com.bleachmod.common.world.sewn.*;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;
import java.util.*;

/**
 * What happens in the sewn world of Benihime: her arrival and the scene of the name, one place per visitor. The quests and the dev command call
 * it; it gives nothing and remembers nothing after the visit. Whoever leaves in the middle of a scene finds the place as new the next time.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class SewnWorldService {
    private static final class Stage {
        final ServerPlayer player; final ServerLevel level; final BlockPos center; Kind kind = Kind.CLOSED; long since; @Nullable ZanpakutoSpiritEntity spirit; /** Chunks of the ground already looked at. */ int seen;
        Stage(ServerPlayer player, BlockPos center) { this.player = player; this.level = player.serverLevel(); this.center = center; }
        boolean valid() { return !player.isRemoved() && player.serverLevel() == level && inside(player, center); }
        Vec3 at(double x, double z) { return new Vec3(center.getX() + .5 + x, center.getY(), center.getZ() + .5 + z); }
        void send() { NetworkHandler.sendToPlayer(new SewnSceneS2C(kind, center, (int) (level.getGameTime() - since), spirit == null ? -1 : spirit.getId()), player); }
        void to(Kind next) { kind = next; since = level.getGameTime(); send(); }
        void dismiss() { if (spirit != null) spirit.discard(); spirit = null; }
    }
    private static final Map<UUID, Stage> STAGES = new HashMap<>();
    private SewnWorldService() { }

    private static boolean inside(ServerPlayer player, BlockPos center) { return Math.max(Math.abs(player.getX() - center.getX()), Math.abs(player.getZ() - center.getZ())) < InnerWorldSlots.SPACING / 2.0; }
    /** The stage of whoever stands in the sewn world, or null anywhere else. */
    @Nullable private static Stage stage(ServerPlayer player) {
        if (player.level().dimension() != BleachDimensions.INNER_WORLD_BENIHIME) return null; var s = STAGES.get(player.getUUID()); if (s != null && s.player == player && s.valid()) return s;
        if (s != null) s.dismiss(); s = new Stage(player, new BlockPos(SewnLayout.middle(Mth.floor(player.getX())), InnerWorldSlots.FLOOR_Y, SewnLayout.middle(Mth.floor(player.getZ())))); STAGES.put(player.getUUID(), s); return s;
    }

    /** Two cloths rise and she comes out of them. Starts again from nothing when she is already there. False outside of the sewn world. */
    public static boolean arrive(ServerPlayer player) { var s = stage(player); if (s == null) return false; s.dismiss(); s.to(Kind.ARRIVAL); return true; }
    /** The needle leaves and the sky opens. False outside of the sewn world, and while the sky is opening or open. */
    public static boolean name(ServerPlayer player) {
        var s = stage(player); if (s == null || s.kind == Kind.NAME || s.kind == Kind.OPEN) return false; if (s.spirit == null) s.spirit = call(s, SewnScene.THERE); else settle(s, SewnScene.THERE); s.spirit.setStance(ZanpakutoSpiritEntity.Stance.NAME); s.to(Kind.NAME); return true;
    }
    /** Closed again, nobody there. */
    public static boolean reset(ServerPlayer player) { var s = stage(player); if (s == null) return false; s.dismiss(); s.to(Kind.CLOSED); return true; }
    /** How the place of this player stands; null when nothing ever happened in it. */
    @Nullable public static Kind state(ServerPlayer player) { var s = STAGES.get(player.getUUID()); return s == null ? null : s.kind; }
    @Nullable public static ZanpakutoSpiritEntity spirit(ServerPlayer player) { var s = STAGES.get(player.getUUID()); return s == null ? null : s.spirit; }

    private static ZanpakutoSpiritEntity call(Stage s, double t) {
        var spirit = Objects.requireNonNull(ModEntities.SPIRIT_BENIHIME.get().create(s.level)); s.spirit = spirit; settle(s, t); spirit.yBodyRotO = spirit.yHeadRotO = spirit.getYRot(); spirit.setStance(t >= SewnScene.THERE ? ZanpakutoSpiritEntity.Stance.GUARD : ZanpakutoSpiritEntity.Stance.REACH); s.level.addFreshEntity(spirit); return spirit;
    }
    /** Between the cloths and her place, looking at the middle. */
    private static void settle(Stage s, double t) {
        double x = SewnScene.x(t), z = SewnScene.z(t); var at = s.at(x, z); float yaw = (float) Math.toDegrees(Math.atan2(x, -z)); s.spirit.moveTo(at.x, at.y, at.z, yaw, 0); s.spirit.setYBodyRot(yaw); s.spirit.setYHeadRot(yaw); s.spirit.setDeltaMovement(Vec3.ZERO);
    }

    @SubscribeEvent public static void onServerTick(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END) tick(); }
    /** Public for GameTests. */
    public static void tick() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer(); var world = server == null ? null : server.getLevel(BleachDimensions.INNER_WORLD_BENIHIME); if (world != null) for (var p : world.players()) stage(p); // whoever comes in finds the ground tidied, scene or not
        for (var it = STAGES.values().iterator(); it.hasNext(); ) {
            var s = it.next(); if (!s.valid()) { s.dismiss(); it.remove(); continue; } for (int i = 0; i < SLICE && s.seen < CHUNKS; i++) tidy(s.level, s.center, ORDER[s.seen++]); if (s.spirit != null && s.spirit.isRemoved()) s.spirit = null; long t = s.level.getGameTime() - s.since;
            if (s.kind == Kind.ARRIVAL) {
                if (s.spirit == null && t >= SewnScene.BORN && t < SewnScene.ARRIVAL) { call(s, t); s.send(); }
                if (s.spirit != null && t <= SewnScene.THERE) { settle(s, t); } if (s.spirit != null && t == SewnScene.THERE - 4) s.spirit.setStance(ZanpakutoSpiritEntity.Stance.GUARD);
                if (t >= SewnScene.ARRIVAL) s.to(Kind.CLOSED);
            } else if (s.kind == Kind.NAME && t >= SewnScene.NAME) s.to(Kind.OPEN);
        }
    }
    @SubscribeEvent public static void onServerStopped(ServerStoppedEvent e) { STAGES.clear(); }

    // ---- the ground ----
    /** Somebody is about to arrive: what is near the middle is tidied now, the rest while they look around. Returns where to look: at the needle. */
    static float receive(ServerLevel level, BlockPos center, float yaw) { if (level.dimension() != BleachDimensions.INNER_WORLD_BENIHIME) return yaw; for (int i = 0; i < 25; i++) tidy(level, center, ORDER[i]); return 180; }
    /** Chunks on each side of the one in the middle: the whole room. */
    private static final int REACH = 6;
    public static final int CHUNKS = (2 * REACH + 1) * (2 * REACH + 1);
    /** Chunks looked at in one tick. */
    private static final int SLICE = 6;
    /** From the middle outwards. */
    private static final int[] ORDER = java.util.stream.IntStream.range(0, CHUNKS).boxed().sorted(Comparator.comparingDouble(i -> Math.hypot(i % (2 * REACH + 1) - REACH + .5, i / (2 * REACH + 1) - REACH + .5))).mapToInt(i -> i).toArray();
    /**
     * Makes one chunk of a place as it should be: floor where it belongs and nothing above it. The world is made that way, so this only finds work where a
     * chunk is older than this floor or something was left behind. {@code index}: 0 to {@link #CHUNKS}, from any corner. Returns how many blocks were wrong.
     */
    public static int tidy(ServerLevel level, BlockPos center, int index) {
        int cx = (center.getX() >> 4) + index % (2 * REACH + 1) - REACH, cz = (center.getZ() >> 4) + index / (2 * REACH + 1) - REACH, wrong = 0; var chunk = level.getChunk(cx, cz); var at = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { at.set((cx << 4) + x, SewnLayout.FLOOR, (cz << 4) + z); var want = SewnLayout.floor(at.getX(), at.getZ()); if (chunk.getBlockState(at) != want) { level.setBlock(at, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); wrong++; } }
        for (int n = 0; n < chunk.getSectionsCount(); n++) { var section = chunk.getSection(n); if (section.hasOnlyAir()) continue; int bottom = chunk.getSectionYFromSectionIndex(n) << 4; for (int y = 0; y < 16; y++) { if (bottom + y <= SewnLayout.FLOOR) continue; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) if (!section.getBlockState(x, y, z).isAir()) { level.setBlock(at.set((cx << 4) + x, bottom + y, (cz << 4) + z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); wrong++; } } }
        return wrong;
    }
}
