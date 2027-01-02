package com.bleachmod.common.order.arrival;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.item.ZanpakutoItem;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.network.s2c.OrderCueS2C;
import com.bleachmod.common.order.OrderHooks;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderState;
import com.bleachmod.common.order.OrderType;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.entity.order.PlusSoulEntity;
import com.bleachmod.init.ModParticles;
import com.bleachmod.init.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** The held Konso: the client only reports the hold; every rule is checked here. */
public final class KonsoService {
    public static final int HOLD_TICKS = 30;
    public static final int TOLERANCE_TICKS = 4;
    public static final double REACH = 3;
    private static final double REACH_SLACK = .5;
    private static final double MOVE_SLACK = 1;
    private static final double GUARD_RANGE = 32;

    public enum Result { OK, NO_ORDER, NO_BLADE, TOO_FAR, NOT_LOOKING, HOLLOW_ALIVE, NOT_STARTED, TOO_SHORT }

    private KonsoService() { }

    static void install() {
        OrderHooks.KONSO = new OrderHooks.KonsoHandler() {
            @Override public void start(ServerPlayer p, UUID id) { KonsoService.start(p, id); }
            @Override public void finish(ServerPlayer p, UUID id) { KonsoService.finish(p, id); }
        };
    }

    public static Result start(ServerPlayer p, UUID id) {
        OrderInstance o = own(p, id);
        Stage s = o == null ? null : OrderArrivalDirector.stage(id);
        Result result = check(p, o, s);
        if (result != Result.OK) {
            refuse(p, result);
            return result;
        }
        s.konso = new Stage.Konso(p.getUUID(), s.age, p.position());
        pose(p, HOLD_TICKS + 2);
        return result;
    }

    public static Result finish(ServerPlayer p, UUID id) {
        OrderInstance o = own(p, id);
        Stage s = o == null ? null : OrderArrivalDirector.stage(id);
        Result result = check(p, o, s);
        if (result == Result.OK) {
            var session = s.konso;
            if (session == null || !session.player().equals(p.getUUID())) result = Result.NOT_STARTED;
            else if (p.position().distanceTo(session.origin()) > MOVE_SLACK) result = Result.TOO_FAR;
            else if (s.age - session.startAge() < HOLD_TICKS - TOLERANCE_TICKS) result = Result.TOO_SHORT;
        }
        if (result != Result.OK) {
            if (s != null) s.konso = null;
            refuse(p, result);
            return result;
        }
        s.konso = null;
        s.done = true;
        PlusSoulEntity plus = s.plus;
        var level = p.serverLevel();
        OrderArrivalDirector.sound(level, plus.blockPosition(), ModSounds.ORDER_KONSO_SEAL.get(), 1.5F, 1F);
        OrderArrivalDirector.sound(level, plus.blockPosition(), ModSounds.ORDER_SOUL_ASCEND.get(), 1.5F, 1F);
        OrderArrivalDirector.particles(level, ModParticles.SOUL_LIGHT.get(), plus.position().add(0, 1.6, 0), 12, .15, .1, .15, 0);
        OrderArrivalDirector.particles(level, ModParticles.SOUL_LIGHT.get(), plus.position().add(0, .9, 0), 30, .3, .7, .3, .02);
        // Marked before resolving: the service may end the scene at once and the soul still has to rise.
        plus.ascend();
        OrderArrivalDirector.resolve.accept(p, o);
        return result;
    }

    @Nullable
    private static OrderInstance own(ServerPlayer p, UUID id) {
        return PlayerCapability.get(p).resolve().map(data -> data.getOrders().find(id)).orElse(null);
    }

    private static Result check(ServerPlayer p, @Nullable OrderInstance o, @Nullable Stage s) {
        if (o == null || s == null || s.done || o.type != OrderType.PLUS_RESCUE || o.state != OrderState.ACTIVE
                || o.plusTurned || s.plus == null || !s.plus.isAlive() || s.plus.level() != p.level() || p.isSpectator()) {
            return Result.NO_ORDER;
        }
        if (!(p.getMainHandItem().getItem() instanceof ZanpakutoItem)) return Result.NO_BLADE;
        Vec3 eye = p.getEyePosition();
        AABB box = s.plus.getBoundingBox();
        Vec3 closest = new Vec3(net.minecraft.util.Mth.clamp(eye.x, box.minX, box.maxX),
                net.minecraft.util.Mth.clamp(eye.y, box.minY, box.maxY), net.minecraft.util.Mth.clamp(eye.z, box.minZ, box.maxZ));
        if (eye.distanceTo(closest) > REACH + REACH_SLACK) return Result.TOO_FAR;
        AABB wide = box.inflate(.4);
        if (!wide.contains(eye) && wide.clip(eye, eye.add(p.getLookAngle().scale(REACH + 2))).isEmpty()) {
            return Result.NOT_LOOKING;
        }
        if (!MissionDifficultyService.isPeaceful(p.level())) {
            for (Stage.Slot slot : s.slots) {
                if (slot.dead) continue;
                // Not out of the rift yet counts too: the soul is still hunted.
                if (slot.mob == null) return Result.HOLLOW_ALIVE;
                if (slot.mob.isAlive() && slot.mob.distanceToSqr(s.plus) <= GUARD_RANGE * GUARD_RANGE) return Result.HOLLOW_ALIVE;
            }
        }
        return Result.OK;
    }

    private static void refuse(ServerPlayer p, Result result) {
        if (result == Result.HOLLOW_ALIVE) {
            ActionFeedbackS2C.refuse(p, Component.translatable("bleachmod.order.konso.hollow_alive"));
        }
        pose(p, 0);
    }

    static void interrupt(ServerPlayer p, Stage s) {
        s.konso = null;
        ActionFeedbackS2C.refuse(p, Component.translatable("bleachmod.order.konso.interrupted"));
        pose(p, 0);
    }

    static void cancel(ServerPlayer p, Stage s) {
        if (s.konso == null) return;
        s.konso = null;
        pose(p, 0);
    }

    /** Konso pose of this player, seen by everyone around. */
    private static void pose(ServerPlayer p, int ticks) {
        NetworkHandler.sendToTrackingAndSelf(new OrderCueS2C(OrderCueS2C.Cue.KONSO, p.getId(), ticks), p);
    }
}
