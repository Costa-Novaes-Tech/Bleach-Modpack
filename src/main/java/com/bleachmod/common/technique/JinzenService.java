package com.bleachmod.common.technique;

import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.JinzenStateS2C;
import com.bleachmod.init.ModItems;
import com.bleachmod.server.world.InnerWorldService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phase 1.4 g2: Jinzen, the deliberate "hold to meditate" action (M14-02A, decision H10). The player holds a key with the
 * Asauchi in hand; the server validates the start, keeps one {@link JinzenSession} per player, ticks it and tells the
 * client the progress. The first entry carries a focus test; later entries only open the Inner World choice.
 * Everything that decides is server-side; the client only draws (HUD ring) and forwards key and click.
 */
public final class JinzenService {
    private JinzenService() {}

    public enum StartResult { STARTED, NOT_OPEN, NEUTRAL, NO_ASAUCHI, NOT_GROUNDED, MOVING, RECENT_DAMAGE, ALREADY_RUNNING,
        /** Already inside an Inner World: the key now holds the way out. */
        LEAVING,
        /** B4, a chosen sword with a ready questline: it must be drawn in hand, and the moment must be a calm one. */
        NO_SWORD, IN_COMBAT, NOT_SAFE, RELEASED, TECHNIQUE, UNAVAILABLE }

    /** What a tick or a click did to the meditation of a player. */
    public enum Outcome { NONE, RUNNING, BROKEN, CANCELLED, AWAKENED, OPENED }

    /** {@code innerWorld} is the chosen sword's identity when this meditation leads into its Inner World, else null. */
    private record Active(JinzenSession session, Vec3 origin, int slot, String innerWorld) {}

    private static final Map<UUID, Active> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_DAMAGE = new ConcurrentHashMap<>();
    /** Vanilla sounds of the three noises (warning). */
    private static final List<java.util.function.Supplier<SoundEvent>> NOISE_SOUNDS = List.of(
            () -> SoundEvents.WOODEN_DOOR_CLOSE, () -> SoundEvents.AMETHYST_BLOCK_CHIME, () -> SoundEvents.BELL_BLOCK);

    public static boolean active(ServerPlayer player) { return ACTIVE.containsKey(player.getUUID()); }

    public static JinzenSession session(ServerPlayer player) {
        Active active = ACTIVE.get(player.getUUID());
        return active == null ? null : active.session();
    }

    public static void forget(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
        LAST_DAMAGE.remove(player.getUUID());
    }

    /** The pure rule of the start conditions, in the order the player is told about them. */
    public static StartResult gate(boolean open, boolean chosen, boolean asauchi, boolean grounded, boolean still,
                                   long lastDamageTick, long now) {
        if (!open) return StartResult.NOT_OPEN;
        if (chosen) return StartResult.NEUTRAL;
        if (!asauchi) return StartResult.NO_ASAUCHI;
        if (!grounded) return StartResult.NOT_GROUNDED;
        if (!still) return StartResult.MOVING;
        if (lastDamageTick != Long.MIN_VALUE && now - lastDamageTick < JinzenSession.DAMAGE_GRACE_TICKS) return StartResult.RECENT_DAMAGE;
        return StartResult.STARTED;
    }

    /** The client asked to start meditating. Validates, then opens the session and tells the client. */
    public static StartResult start(ServerPlayer player, PlayerData data, long now, Random random) {
        if (InnerWorldService.beginExit(player)) return StartResult.LEAVING;
        if (active(player)) return StartResult.ALREADY_RUNNING;
        if (leadsInside(data)) return startInnerWorld(player, data, now, random);
        boolean open = FirstZanpakutoChoice.isOpen(data) && player.isAlive() && !player.isSpectator();
        CharacterData character = data == null ? null : data.getCharacter();
        boolean still = still(player);
        StartResult result = gate(open, character != null && character.isFirstZanpakutoChosen(),
                player.getMainHandItem().is(ModItems.ASAUCHI.get()) && !SheathedWeapon.is(player.getMainHandItem()), player.onGround(), still,
                LAST_DAMAGE.getOrDefault(player.getUUID(), Long.MIN_VALUE), now);
        if (result == StartResult.STARTED) {
            JinzenSession session = new JinzenSession(!character.isInnerWorldAwakened(), now, random);
            ACTIVE.put(player.getUUID(), new Active(session, player.position(), player.getInventory().selected, null));
            NetworkHandler.sendToPlayer(JinzenStateS2C.firstChoice(session.duration(), session.focusTest()), player);
        } else if (result != StartResult.NOT_OPEN) {
            player.displayClientMessage(Component.translatable("message.bleachmod.jinzen." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
        }
        return result;
    }

    private static boolean still(ServerPlayer player) {
        double dx = player.getX() - player.xo, dz = player.getZ() - player.zo;
        Vec3 motion = player.getDeltaMovement();
        return dx * dx + dz * dz <= JinzenSession.START_SPEED_SQ
                && motion.x * motion.x + motion.z * motion.z <= JinzenSession.START_SPEED_SQ;
    }

    /** B4: a Shinigami whose chosen first Zanpakuto has a ready questline. Nobody else's meditation changes. */
    private static boolean leadsInside(PlayerData data) {
        return data != null && data.getStatus().hasCreatedCharacter()
                && com.bleachmod.Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())
                && data.getCharacter().isFirstZanpakutoChosen()
                && ShikaiTrial.required(data.getCharacter().getZanpakutoIdentity());
    }

    /** The chosen sword, drawn, in the main hand. */
    private static boolean holds(ServerPlayer player, String identity) {
        return FirstZanpakutoChoice.option(identity)
                .map(option -> player.getMainHandItem().is(FirstZanpakutoChoice.sword(option))).orElse(false)
                && !SheathedWeapon.is(player.getMainHandItem());
    }

    /** Same protections as the first meditation (ground, still, no recent damage, sword in hand), and never around combat. */
    private static StartResult startInnerWorld(ServerPlayer player, PlayerData data, long now, Random random) {
        if (!player.isAlive() || player.isSpectator()) return StartResult.NOT_OPEN;
        String identity = data.getCharacter().getZanpakutoIdentity();
        StartResult result = gate(true, false, true, player.onGround(), still(player),
                LAST_DAMAGE.getOrDefault(player.getUUID(), Long.MIN_VALUE), now);
        if (!holds(player, identity)) result = StartResult.NO_SWORD;
        if (result == StartResult.STARTED) result = refusal(InnerWorldService.check(player, data, identity));
        if (result == StartResult.STARTED) {
            JinzenSession session = new JinzenSession(false, now, random);
            ACTIVE.put(player.getUUID(), new Active(session, player.position(), player.getInventory().selected, identity));
            NetworkHandler.sendToPlayer(JinzenStateS2C.start(session.duration(), false), player);
            if (com.bleachmod.common.data.CharacterData.SENBONZAKURA.equals(identity)) com.bleachmod.server.world.MirrorWorldPlaces.prepare(player); // raised a little per tick while they meditate
        } else {
            player.displayClientMessage(Component.translatable("message.bleachmod.jinzen." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
        }
        return result;
    }

    private static StartResult refusal(InnerWorldService.Block block) {
        return switch (block) {
            case OK -> StartResult.STARTED;
            case IN_COMBAT -> StartResult.IN_COMBAT;
            case NOT_SAFE, INSIDE -> StartResult.NOT_SAFE;
            case RELEASED -> StartResult.RELEASED;
            case BUSY -> StartResult.TECHNIQUE;
            case UNAVAILABLE -> StartResult.UNAVAILABLE;
        };
    }

    /** Per-tick upkeep: cancel conditions first, then the timing. */
    public static Outcome tick(ServerPlayer player, PlayerData data, long now) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) return Outcome.NONE;
        JinzenSession session = active.session();
        if (!player.isAlive() || player.isSpectator() || player.getInventory().selected != active.slot()
                || !(active.innerWorld() == null ? player.getMainHandItem().is(ModItems.ASAUCHI.get()) && !SheathedWeapon.is(player.getMainHandItem())
                        : holds(player, active.innerWorld()) && !data.getStatus().isInCombat()) || !player.onGround()
                || horizontalSq(player.position(), active.origin()) > JinzenSession.MOVE_LIMIT_SQ) return cancel(player);
        int noise = session.noiseStartingAt(now);
        if (noise >= 0 && session.running()) warn(player, noise, now);
        JinzenSession.State state = session.tick(now);
        return conclude(player, data, active, state);
    }

    /** The player clicked (left button) while meditating. */
    public static Outcome respond(ServerPlayer player, PlayerData data, long now) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) return Outcome.NONE;
        return conclude(player, data, active, active.session().respond(now));
    }

    /** The key was released: the attempt is cancelled with no penalty. */
    public static Outcome stop(ServerPlayer player) {
        InnerWorldService.cancelExit(player);
        return active(player) ? cancel(player) : Outcome.NONE;
    }

    /** Any damage cancels the meditation and blocks a new one for the grace period. */
    public static void onDamage(ServerPlayer player, long now) {
        LAST_DAMAGE.put(player.getUUID(), now);
        if (active(player)) cancel(player);
    }

    private static Outcome cancel(ServerPlayer player) {
        Active active = ACTIVE.remove(player.getUUID());
        if (active == null) return Outcome.NONE;
        active.session().cancel();
        NetworkHandler.sendToPlayer(JinzenStateS2C.end(JinzenStateS2C.CANCELLED), player);
        return Outcome.CANCELLED;
    }

    private static Outcome conclude(ServerPlayer player, PlayerData data, Active active, JinzenSession.State state) {
        if (state == JinzenSession.State.RUNNING) return Outcome.RUNNING;
        ACTIVE.remove(player.getUUID());
        if (state == JinzenSession.State.BROKEN) {
            NetworkHandler.sendToPlayer(JinzenStateS2C.end(JinzenStateS2C.BROKEN), player);
            player.displayClientMessage(Component.translatable("message.bleachmod.jinzen.broken"), true);
            return Outcome.BROKEN;
        }
        if (state == JinzenSession.State.CANCELLED) return Outcome.CANCELLED;
        NetworkHandler.sendToPlayer(JinzenStateS2C.end(JinzenStateS2C.PASSED), player);
        if (active.innerWorld() != null) {
            InnerWorldService.Block block = InnerWorldService.enter(player, data, active.innerWorld());
            if (block != InnerWorldService.Block.OK) {
                player.displayClientMessage(Component.translatable("message.bleachmod.jinzen."
                        + refusal(block).name().toLowerCase(java.util.Locale.ROOT)), true);
                return Outcome.CANCELLED;
            }
            return Outcome.OPENED;
        }
        if (active.session().focusTest()) {
            data.getCharacter().setInnerWorldAwakened(true);
            player.displayClientMessage(Component.translatable("message.bleachmod.jinzen.awakened"), false);
            SyncHelper.full(player);
            FirstZanpakutoChoice.openInnerWorld(player);
            return Outcome.AWAKENED;
        }
        FirstZanpakutoChoice.openInnerWorld(player);
        return Outcome.OPENED;
    }

    private static void warn(ServerPlayer player, int noise, long now) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                NOISE_SOUNDS.get(noise % NOISE_SOUNDS.size()).get(), SoundSource.AMBIENT, 1.0F, 0.8F);
        NetworkHandler.sendToPlayer(JinzenStateS2C.noise(noise, JinzenSession.WINDOW_TICKS), player);
    }

    private static double horizontalSq(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    /** Capability lookup used by the network handlers. */
    public static PlayerData data(ServerPlayer player) { return PlayerCapability.get(player).orElse(null); }
}
