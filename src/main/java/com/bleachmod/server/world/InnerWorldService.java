package com.bleachmod.server.world;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.InnerWorldData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.JinzenStateS2C;
import com.bleachmod.common.order.LureService;
import com.bleachmod.common.quest.CampaignActivities;
import com.bleachmod.common.quincy.QuincyVollstandigService;
import com.bleachmod.common.technique.BenihimeArtService;
import com.bleachmod.common.technique.BenihimeEntranceService;
import com.bleachmod.common.technique.BenihimeTechniqueService;
import com.bleachmod.common.technique.ElementalTechniqueService;
import com.bleachmod.common.technique.HyorinmaruCinematicService;
import com.bleachmod.common.technique.ReleaseAnimationService;
import com.bleachmod.common.technique.RyujinBankaiEntranceService;
import com.bleachmod.common.technique.SenbonzakuraCinematicService;
import com.bleachmod.common.technique.SenbonzakuraTechniqueService;
import com.bleachmod.common.technique.SenkeiService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * B4: going into a Zanpakuto's Inner World and, above all, coming back. The player's save holds the origin and everything
 * the stay could change (written before the player moves); the way out puts it all back. A stay is only valid while this
 * service remembers having started it, so a logout or a restart sends the player back on the next tick.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class InnerWorldService {
    /** Horizontal distance from the middle of the place beyond which the player is brought back to it. */
    public static final int LIMIT = 48;
    /** Ticks the Jinzen key is held inside to leave. */
    public static final int EXIT_HOLD_TICKS = 40;
    /** The exit hold is ignored this long after entering, so the key still held from the entry does not leave at once. */
    public static final int EXIT_GRACE_TICKS = 60;
    /** A mob hunting the player this close counts as combat. */
    private static final double HUNTER_RADIUS = 24;
    private static final int SWEEP_RADIUS = 80;
    /** Places looked at when borrowing one; a small border ends the search much sooner. */
    private static final int BORROW_SEARCH = 1024;

    public enum Block { OK, INSIDE, NOT_SAFE, IN_COMBAT, RELEASED, BUSY, UNAVAILABLE }

    /** Where the way out left the player. NONE: no teleport worked, the stay is kept and tried again. */
    public enum Way { ORIGIN, NEARBY, RESPAWN, NONE }

    private static final class Live {
        final long enteredAt;
        final ResourceKey<Level> world;
        final BlockPos center;
        long exitSince = -1;
        boolean leaving;
        Live(long enteredAt, ResourceKey<Level> world, BlockPos center) {
            this.enteredAt = enteredAt;
            this.world = world;
            this.center = center;
        }
    }

    private static final Map<UUID, Live> LIVE = new ConcurrentHashMap<>();
    private static final DangaiPassageService.Mover REAL_MOVER = (player, level, at, yaw) ->
            player.teleportTo(level, at.x, at.y, at.z, yaw, player.getXRot());
    private static volatile DangaiPassageService.Mover mover = REAL_MOVER;

    private InnerWorldService() {}

    /** GameTests only: replaces the teleport (Forge's fake players cannot change dimension); null restores it. */
    public static void useForTest(@Nullable DangaiPassageService.Mover testMover) {
        mover = testMover == null ? REAL_MOVER : testMover;
    }

    /** GameTests only: what a logout or a server restart does to the memory of this service. */
    public static void forget(ServerPlayer player) { LIVE.remove(player.getUUID()); }

    /** GameTests only: forgets every stay, so places held by other tests' players do not count. */
    public static void forgetAll() { LIVE.clear(); }

    /** Middle of the place of the running visit (the player's own, or a borrowed one). */
    public static BlockPos visitCenter(CompoundTag session) {
        return session.contains("x", Tag.TAG_INT)
                ? new BlockPos(session.getInt("x"), InnerWorldSlots.FLOOR_Y, session.getInt("z"))
                : InnerWorldSlots.center(session.getInt("slot"));
    }

    /** The Inner World of a sword, or null when it has none. */
    @Nullable
    public static ResourceKey<Level> dimensionOf(String identity) {
        if (CharacterData.SENBONZAKURA.equals(identity)) return BleachDimensions.INNER_WORLD_SENBONZAKURA;
        if (CharacterData.BENIHIME.equals(identity)) return BleachDimensions.INNER_WORLD_BENIHIME;
        return null;
    }

    // ---- entering ----

    /** Why the player may not enter right now. Nobody enters in combat or running from it, or with anything attached. */
    public static Block check(ServerPlayer player, PlayerData data, String identity) {
        ResourceKey<Level> key = dimensionOf(identity);
        if (data == null || key == null) return Block.UNAVAILABLE;
        if (data.getInnerWorld().inside() || BleachDimensions.isInnerWorld(player.level().dimension())) return Block.INSIDE;
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isVehicle() || player.isSleeping()
                || player.getRemainingFireTicks() > 0 || player.level().dimension() == BleachDimensions.DANGAI
                || CampaignActivities.isRunning(player)) return Block.NOT_SAFE;
        if (data.getStatus().isInCombat() || LureService.isActive(player)) return Block.IN_COMBAT;
        if (released(player, data)) return Block.RELEASED;
        if (usingTechnique(player, data)) return Block.BUSY;
        AABB around = player.getBoundingBox().inflate(HUNTER_RADIUS);
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, around)) {
            if (mob.getTarget() == player) return Block.IN_COMBAT;
            if (mob.getLeashHolder() == player) return Block.NOT_SAFE;
        }
        ServerLevel level = player.server.getLevel(key);
        if (level == null || place(player, level).isEmpty()) return Block.UNAVAILABLE;
        return Block.OK;
    }

    /** A release does not work inside, and what it has out in the world would be left behind. */
    private static boolean released(ServerPlayer player, PlayerData data) {
        String form = data.getCharacter().getActiveForm();
        return !form.isEmpty() && !Reference.FORM_SEALED.equals(form) || QuincyVollstandigService.active(player);
    }

    /** A technique, release or cinematic still running. Read through the services' own public signals. */
    private static boolean usingTechnique(ServerPlayer player, PlayerData data) {
        return data.getStatus().isActionCharging() || data.getStatus().isDodging() || data.getStatus().getFlameDashTicks() > 0
                || ReleaseAnimationService.busy(player) || ElementalTechniqueService.busy(player) || com.bleachmod.common.technique.NozarashiTechniqueService.winding(player)
                || SenbonzakuraTechniqueService.busy(player) || SenbonzakuraTechniqueService.ward(player)
                || SenbonzakuraTechniqueService.hakuteiken(player) || SenbonzakuraTechniqueService.scene(player)
                || BenihimeTechniqueService.busy(player) || BenihimeTechniqueService.ward(player) || BenihimeArtService.running(player) > 0
                || SenkeiService.active(player) || SenbonzakuraCinematicService.active(player) || BenihimeEntranceService.active(player)
                || HyorinmaruCinematicService.active(player) || RyujinBankaiEntranceService.active(player);
    }

    /**
     * The place of this visit: the player's own when the world border holds it and nobody else is there, otherwise the free
     * place nearest the middle of the border (borrowed for this visit; the player's own place does not change).
     */
    static Optional<BlockPos> place(ServerPlayer player, ServerLevel level) {
        BlockPos own = InnerWorldSlots.center(InnerWorldSlots.get(player.server).slot(player.getUUID()));
        if (fits(level, own) && !occupied(player, level, own)) return Optional.of(own);
        var border = level.getWorldBorder();
        int x = (int) Math.round(border.getCenterX() / InnerWorldSlots.SPACING) * InnerWorldSlots.SPACING;
        int z = (int) Math.round(border.getCenterZ() / InnerWorldSlots.SPACING) * InnerWorldSlots.SPACING;
        for (int i = 0; i < BORROW_SEARCH; i++) {
            BlockPos offset = InnerWorldSlots.center(i);
            if (Math.max(Math.abs(offset.getX()), Math.abs(offset.getZ())) > border.getSize() / 2 + InnerWorldSlots.SPACING) break;
            BlockPos candidate = offset.offset(x, 0, z);
            if (fits(level, candidate) && !occupied(player, level, candidate)) return Optional.of(candidate);
        }
        return Optional.empty();
    }

    private static boolean fits(ServerLevel level, BlockPos center) {
        var border = level.getWorldBorder();
        return border.isWithinBounds(center.offset(-LIMIT, 0, -LIMIT)) && border.isWithinBounds(center.offset(LIMIT, 0, LIMIT));
    }

    /** Somebody else is there: a running stay, a connected player whose save points there, or someone standing in it. */
    private static boolean occupied(ServerPlayer player, ServerLevel level, BlockPos center) {
        UUID own = player.getUUID();
        for (var entry : LIVE.entrySet())
            if (!entry.getKey().equals(own) && entry.getValue().world == level.dimension() && near(entry.getValue().center, center))
                return true;
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other.getUUID().equals(own)) continue;
            var data = PlayerCapability.get(other).orElse(null);
            if (data != null && data.getInnerWorld().inside()
                    && level.dimension().location().toString().equals(data.getInnerWorld().session().getString("world"))
                    && near(visitCenter(data.getInnerWorld().session()), center)) return true;
        }
        for (ServerPlayer other : level.players())
            if (!other.getUUID().equals(own) && near(other.blockPosition(), center)) return true;
        return false;
    }

    private static boolean near(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ())) < InnerWorldSlots.SPACING / 2;
    }

    /** Saves where the player is and how they are, then takes them to their place. Nothing changes when it fails. */
    public static Block enter(ServerPlayer player, PlayerData data, String identity) {
        Block block = check(player, data, identity);
        if (block != Block.OK) return block;
        ServerLevel level = player.server.getLevel(dimensionOf(identity));
        BlockPos center = place(player, level).orElseThrow(); // check() has just found it.
        level.getChunk(center);
        var spot = DangaiPassageService.findSafe(center, 0, 6, 2, 8, pos -> CampaignActivities.safeArrival(player, level, pos));
        if (spot.isEmpty()) return Block.UNAVAILABLE;
        float yaw = SewnWorldService.receive(level, center, MirrorWorldPlaces.receive(player, level, center, player.getYRot())); // The place is whole before anybody is in it.

        // Written before the move: from here on the save always knows the way back.
        data.getInnerWorld().begin(snapshot(player, data, level, center));
        mover.teleport(player, level, Vec3.atBottomCenterOf(spot.get()), yaw);
        if (player.serverLevel() != level) {
            data.getInnerWorld().end();
            return Block.UNAVAILABLE;
        }
        player.setGameMode(GameType.ADVENTURE);
        player.removeAllEffects();
        player.clearFire();
        player.fallDistance = 0;
        LIVE.put(player.getUUID(), new Live(player.server.overworld().getGameTime(), level.dimension(), center));
        say(player, "message.bleachmod.inner_world.entered");
        return Block.OK;
    }

    private static CompoundTag snapshot(ServerPlayer player, PlayerData data, ServerLevel destination, BlockPos center) {
        CompoundTag session = new CompoundTag();
        session.putString("world", destination.dimension().location().toString());
        session.putInt("x", center.getX());
        session.putInt("z", center.getZ());

        CompoundTag origin = new CompoundTag();
        origin.putString("dimension", player.level().dimension().location().toString());
        origin.putDouble("x", player.getX());
        origin.putDouble("y", player.getY());
        origin.putDouble("z", player.getZ());
        origin.putFloat("yaw", player.getYRot());
        origin.putFloat("pitch", player.getXRot());
        session.put("origin", origin);

        session.putString("gamemode", player.gameMode.getGameModeForPlayer().getName());
        session.putFloat("health", player.getHealth());
        session.putFloat("absorption", player.getAbsorptionAmount());
        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        session.put("food", food);
        session.putInt("air", player.getAirSupply());
        session.putInt("frozen", player.getTicksFrozen());
        ListTag effects = new ListTag();
        for (MobEffectInstance effect : player.getActiveEffects()) effects.add(effect.save(new CompoundTag()));
        session.put("effects", effects);
        session.putFloat("reiatsu", data.getResources().getCurrentReiatsu());
        session.putFloat("stamina", data.getResources().getStamina());
        return session;
    }

    // ---- leaving ----

    /** Back to the origin with everything as it was on entry. Safe to call again while it keeps failing. */
    public static Way leave(ServerPlayer player, PlayerData data) {
        InnerWorldData stay = data.getInnerWorld();
        if (!stay.inside() || !player.isAlive()) return Way.NONE;
        CompoundTag session = stay.session();
        reclaimCarried(player, data);
        sweep(player, data);

        Way way = goBack(player, session.getCompound("origin"));
        if (way == Way.NONE) return Way.NONE;

        // Items first: the player is still in adventure mode, where a full inventory never swallows a stack.
        int waiting = giveHeld(player, data);
        restore(player, data, session);
        stay.end();
        LIVE.remove(player.getUUID());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        say(player, way == Way.ORIGIN ? "message.bleachmod.inner_world.left" : "message.bleachmod.inner_world.left_elsewhere");
        if (waiting > 0) player.displayClientMessage(Component.translatable("message.bleachmod.inner_world.held", waiting), false);
        SyncHelper.full(player);
        SyncHelper.resources(player);
        return way;
    }

    private static Way goBack(ServerPlayer player, CompoundTag origin) {
        ResourceLocation id = ResourceLocation.tryParse(origin.getString("dimension"));
        double x = origin.getDouble("x"), y = origin.getDouble("y"), z = origin.getDouble("z");
        boolean valid = id != null && origin.contains("x", Tag.TAG_DOUBLE) && origin.contains("y", Tag.TAG_DOUBLE)
                && origin.contains("z", Tag.TAG_DOUBLE) && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
        ServerLevel level = valid ? player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) : null;
        if (level != null && !BleachDimensions.isInnerWorld(level.dimension())) {
            float yaw = origin.getFloat("yaw");
            BlockPos block = BlockPos.containing(x, y, z);
            level.getChunk(block);
            Vec3 at = new Vec3(x, y, z);
            if (freeAt(player, level, at) && moveTo(player, level, at, yaw, origin.getFloat("pitch"))) return Way.ORIGIN;
            var spot = DangaiPassageService.findSafe(block, 0, 8, 6, 6, pos -> CampaignActivities.safeArrival(player, level, pos));
            if (spot.isPresent() && moveTo(player, level, Vec3.atBottomCenterOf(spot.get()), yaw, origin.getFloat("pitch")))
                return Way.NEARBY;
        }
        return DangaiPassageService.toRespawn(player, mover) ? Way.RESPAWN : Way.NONE;
    }

    /** The exact spot is still usable: nothing inside the player's body, something under the feet, no lava. */
    private static boolean freeAt(ServerPlayer player, ServerLevel level, Vec3 at) {
        if (level.isOutsideBuildHeight(BlockPos.containing(at)) || !level.getWorldBorder().isWithinBounds(at.x, at.z)) return false;
        AABB box = player.getDimensions(player.getPose()).makeBoundingBox(at.x, at.y, at.z);
        if (!level.noCollision(player, box) || level.getBlockStates(box).anyMatch(state -> state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)))
            return false;
        AABB feet = new AABB(box.minX, box.minY - 0.6, box.minZ, box.maxX, box.minY, box.maxZ);
        return !level.noCollision(player, feet) || level.containsAnyLiquid(feet);
    }

    private static boolean moveTo(ServerPlayer player, ServerLevel level, Vec3 at, float yaw, float pitch) {
        player.setXRot(pitch); // The mover keeps the current pitch.
        mover.teleport(player, level, at, yaw);
        return player.serverLevel() == level;
    }

    /** Puts back what the stay could change. A missing or damaged value is left as it is. */
    private static void restore(ServerPlayer player, PlayerData data, CompoundTag session) {
        GameType mode = GameType.byName(session.getString("gamemode"), null);
        if (mode != null) player.setGameMode(mode);
        if (session.contains("effects", Tag.TAG_LIST)) {
            player.removeAllEffects();
            ListTag effects = session.getList("effects", Tag.TAG_COMPOUND);
            for (int i = 0; i < effects.size(); i++) {
                MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(i));
                if (effect != null) player.addEffect(effect);
            }
        }
        float health = session.getFloat("health");
        if (Float.isFinite(health) && health > 0) player.setHealth(health);
        float absorption = session.getFloat("absorption");
        if (session.contains("absorption") && Float.isFinite(absorption) && absorption >= 0) player.setAbsorptionAmount(absorption);
        if (session.contains("food", Tag.TAG_COMPOUND)) player.getFoodData().readAdditionalSaveData(session.getCompound("food"));
        if (session.contains("air")) player.setAirSupply(session.getInt("air"));
        if (session.contains("frozen")) player.setTicksFrozen(session.getInt("frozen"));
        player.clearFire();
        float reiatsu = session.getFloat("reiatsu");
        if (session.contains("reiatsu") && Float.isFinite(reiatsu)) data.getResources().setCurrentReiatsu(reiatsu);
        if (session.contains("stamina")) data.getResources().restoreStamina(session.getFloat("stamina"));
    }

    // ---- items: nothing stays behind ----

    /** Takes the cursor stack and the crafting grid back into the inventory (a disconnect would drop them). */
    public static void reclaimCarried(ServerPlayer player, PlayerData data) {
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        ItemStack carried = player.inventoryMenu.getCarried();
        if (!carried.isEmpty()) {
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
            give(player, data, carried);
        }
        for (int i = 1; i <= 4; i++) {
            Slot slot = player.inventoryMenu.getSlot(i);
            if (slot.hasItem()) give(player, data, slot.remove(slot.getItem().getCount()));
        }
    }

    /** Every item lying in the player's place goes back to them: the Inner World is not a storage. */
    public static void sweep(ServerPlayer player, PlayerData data) {
        if (!BleachDimensions.isInnerWorld(player.level().dimension())) return;
        BlockPos center = visitCenter(data.getInnerWorld().session());
        AABB area = new AABB(center).inflate(SWEEP_RADIUS, 128, SWEEP_RADIUS);
        for (ItemEntity item : player.serverLevel().getEntitiesOfClass(ItemEntity.class, area)) {
            // An item about to expire is the visual copy /give shows, not a real one.
            if (!item.isAlive() || item.getAge() >= item.lifespan - 1) continue;
            ItemStack stack = item.getItem().copy();
            item.discard();
            give(player, data, stack);
        }
    }

    private static void give(ServerPlayer player, PlayerData data, ItemStack stack) {
        player.getInventory().add(stack);
        if (!stack.isEmpty()) data.getInnerWorld().held().add(stack.save(new CompoundTag()));
    }

    /**
     * Hands over what did not fit inside. What still does not fit stays in the player's save until there is room: on the
     * ground it could despawn or be taken by somebody else. Returns how many stacks are still waiting.
     */
    private static int giveHeld(ServerPlayer player, PlayerData data) {
        ListTag held = data.getInnerWorld().held();
        for (int i = 0; i < held.size(); ) {
            ItemStack stack = ItemStack.of(held.getCompound(i));
            // Never offered to a creative inventory without room: it would swallow the stack.
            if (player.getAbilities().instabuild && player.getInventory().getFreeSlot() < 0) break;
            player.getInventory().add(stack);
            if (stack.isEmpty()) held.remove(i);
            else held.set(i++, stack.save(new CompoundTag()));
        }
        return held.size();
    }

    // ---- upkeep ----

    /** The key (or anything else) asked to leave: the hold starts. False when the player is not in a stay. */
    public static boolean beginExit(ServerPlayer player) {
        return beginExit(player, player.server.overworld().getGameTime());
    }

    /** {@code now} is the overworld game time (GameTests pass their own). */
    public static boolean beginExit(ServerPlayer player, long now) {
        Live live = LIVE.get(player.getUUID());
        if (live == null) return false;
        if (live.exitSince < 0 && now - live.enteredAt >= EXIT_GRACE_TICKS) {
            live.exitSince = now;
            NetworkHandler.sendToPlayer(JinzenStateS2C.start(EXIT_HOLD_TICKS, false), player);
        }
        return true;
    }

    public static void cancelExit(ServerPlayer player) {
        Live live = LIVE.get(player.getUUID());
        if (live == null || live.exitSince < 0) return;
        live.exitSince = -1;
        NetworkHandler.sendToPlayer(JinzenStateS2C.end(JinzenStateS2C.CANCELLED), player);
    }

    /** A lethal blow inside was refused: the player leaves on the next tick. */
    static void leaveSoon(ServerPlayer player) {
        Live live = LIVE.get(player.getUUID());
        if (live != null) live.leaving = true;
    }

    /** One tick of one player, inside or not. {@code now} is the overworld game time. */
    public static void tickPlayer(ServerPlayer player, PlayerData data, long now) {
        InnerWorldData stay = data.getInnerWorld();
        ResourceKey<Level> here = player.level().dimension();
        if (!stay.inside()) {
            LIVE.remove(player.getUUID());
            if (BleachDimensions.isInnerWorld(here) && player.isAlive()) {
                if (DangaiPassageService.toRespawn(player, mover)) say(player, "message.bleachmod.inner_world.expelled");
            } else if (!stay.held().isEmpty() && player.isAlive()) {
                giveHeld(player, data);
            }
            return;
        }
        if (!player.isAlive()) return;
        Live live = LIVE.get(player.getUUID());
        // Not started by this server run (logout, restart, crash), or teleported to another dimension.
        if (live == null || live.leaving || !here.location().toString().equals(stay.session().getString("world"))) {
            if (leave(player, data) == Way.NONE && live != null) live.leaving = true;
            return;
        }
        sweep(player, data);
        BlockPos center = visitCenter(stay.session());
        Vec3 middle = Vec3.atBottomCenterOf(center);
        if (Math.abs(player.getX() - middle.x) > LIMIT || Math.abs(player.getZ() - middle.z) > LIMIT
                || player.getY() < InnerWorldSlots.FLOOR_Y - 4) toCenter(player, center);
        if (live.exitSince >= 0 && now - live.exitSince >= EXIT_HOLD_TICKS) {
            NetworkHandler.sendToPlayer(JinzenStateS2C.end(JinzenStateS2C.PASSED), player);
            live.exitSince = -1;
            live.leaving = true;
        }
    }

    private static void toCenter(ServerPlayer player, BlockPos center) {
        ServerLevel level = player.serverLevel();
        level.getChunk(center);
        var spot = DangaiPassageService.findSafe(center, 0, 6, 2, 8, pos -> CampaignActivities.safeArrival(player, level, pos));
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        mover.teleport(player, level, Vec3.atBottomCenterOf(spot.orElse(center)), player.getYRot());
        say(player, "message.bleachmod.inner_world.limit");
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    // ---- events ----

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof net.minecraftforge.common.util.FakePlayer) return;
        PlayerCapability.get(player).ifPresent(data -> tickPlayer(player, data, player.server.overworld().getGameTime()));
    }

    /** Runs before the player is saved: nothing may be left on the cursor or on the ground. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerCapability.get(player).ifPresent(data -> {
            if (!data.getInnerWorld().inside() || !BleachDimensions.isInnerWorld(player.level().dimension())) return;
            reclaimCarried(player, data);
            sweep(player, data);
        });
        LIVE.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) { LIVE.clear(); }
}
