package com.bleachmod.common;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.*;
import com.bleachmod.common.visual.WarningArea;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.util.function.Predicate;

/**
 * Tells the players near an attack where it is going to hurt and when (RV-2). It only describes: area, time and damage belong to the attack, which passes the numbers it uses.
 * An attack with less than ten ticks of preparation is refused here and keeps going without a warning (IF-14).
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class AreaWarnings {
    /** Past this distance from the center nobody is told. */
    public static final double RANGE = 48;
    /** What the attack says about itself. {@code start}: game time of the first tick. */
    public record Warning(int id, Entity source, int motif, WarningArea area, Vec3 center, float eye, float body, int fill, int hold, long start, Predicate<ServerPlayer> risk) {
        /** Last tick on which the place can still hurt. */
        public long until() { return start + fill + hold; }
    }
    private static final Map<Integer, Warning> OPEN = new LinkedHashMap<>(); private static final List<Warning> UNSENT = new ArrayList<>(); private static int next;
    private AreaWarnings() { }

    /** Returns the id to end it with, or 0 when it was refused. */
    public static int announce(Entity source, int motif, WarningArea area, Vec3 center, float eye, float body, int fill, int hold, Predicate<ServerPlayer> risk) {
        if (fill < AreaWarningS2C.MIN_FILL || !area.valid() || !(source.level() instanceof ServerLevel)) return 0;
        next = next == Integer.MAX_VALUE ? 1 : next + 1; var w = new Warning(next, source, motif, area, center, eye, body, Math.min(AreaWarningS2C.MAX_FILL, fill), Math.min(AreaWarningS2C.MAX_FILL, hold), source.level().getGameTime(), risk); OPEN.put(next, w); UNSENT.add(w); return next;
    }
    /** The technique of a player. He sees a thin outline, whoever it can hurt sees everything. */
    public static int technique(ServerPlayer owner, int motif, WarningArea area, Vec3 center, float eye, int fill, int hold) {
        return announce(owner, motif, area, center, eye, WarningArea.BODY, fill, hold, p -> com.bleachmod.common.technique.TechniqueTargets.allowed(owner, p));
    }
    /** Interrupted, or over before its time. Harmless when it had already ended. */
    public static void end(int id) {
        var w = OPEN.remove(id); if (w == null) return; if (UNSENT.remove(w) || w.source.level().getGameTime() > w.until()) return;
        var message = new AreaWarningEndS2C(id); for (var p : ((ServerLevel) w.source.level()).players()) NetworkHandler.sendToPlayer(message, p);
    }
    /** For tests: null when it is over. */
    public static Warning open(int id) { return OPEN.get(id); }
    /** The newest one of this attacker. */
    public static Warning of(Entity source) { Warning last = null; for (var w : OPEN.values()) if (w.source == source) last = w; return last; }

    /** Sent on the tick, with its age: a key is handled between two ticks, but the damage lands on one. */
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || OPEN.isEmpty()) return;
        for (var w : UNSENT) {
            var level = (ServerLevel) w.source.level(); int age = (int) Math.min(w.fill, level.getGameTime() - w.start);
            for (var p : level.players()) if (p.position().distanceToSqr(w.center) <= RANGE * RANGE) NetworkHandler.sendToPlayer(new AreaWarningS2C(w.id, w.source.getId(), w.motif, w.area, w.center, w.eye, w.body, w.fill, w.hold, age, w.source != p && w.risk.test(p)), p);
        }
        UNSENT.clear(); OPEN.values().removeIf(w -> w.source.level().getGameTime() > w.until());
    }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { OPEN.clear(); UNSENT.clear(); }
}
