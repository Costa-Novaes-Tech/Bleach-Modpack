package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.SenkeiS2C;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Tells who is near what the swords of a Senkei do: one packet when they form, one when Ikka begins, one more only if its targets change, one when it hits. Window, damage, cost and time stay with the technique. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class SenkeiService {
    private static final double RANGE = 96;
    private static final class Running {
        final ServerPlayer owner; final ServerLevel level; final long opened; long aimed = -1; Vec3 center = Vec3.ZERO; List<Integer> targets = List.of(); boolean unsent = true;
        Running(ServerPlayer owner) { this.owner = owner; level = owner.serverLevel(); opened = level.getGameTime(); }
        SenkeiS2C message() { return aimed < 0 ? new SenkeiS2C(owner.getId(), SenkeiS2C.STAND, age(opened), Vec3.ZERO, List.of()) : new SenkeiS2C(owner.getId(), SenkeiS2C.AIM, age(aimed), center, targets); }
        private int age(long since) { return (int) Math.min(SenkeiS2C.MAX_AGE, level.getGameTime() - since); }
    }
    private static final Map<UUID, Running> ACTIVE = new HashMap<>();
    private SenkeiService() { }

    public static void open(ServerPlayer p) { ACTIVE.put(p.getUUID(), new Running(p)); }
    /** Every tick of the wind-up: who Ikka would hurt if it landed now. */
    public static void aim(ServerPlayer p, Vec3 center, long since, List<LivingEntity> targets) {
        var r = running(p); if (r == null) { open(p); r = running(p); } var ids = ids(targets); if (r.aimed == since && new HashSet<>(ids).equals(new HashSet<>(r.targets))) return; r.aimed = since; r.center = center; r.targets = ids; r.unsent = true;
    }
    /** The damage landed on these. The swords are done. */
    public static void hit(ServerPlayer p, Vec3 center, List<LivingEntity> hurt) {
        var r = running(p); ACTIVE.remove(p.getUUID()); if (r != null) near(r, new SenkeiS2C(p.getId(), SenkeiS2C.HIT, (int) Math.min(com.bleachmod.common.visual.SenkeiFormation.HIT + 20, r.level.getGameTime() - Math.max(r.aimed, 0)), center, ids(hurt)));
    }
    public static void end(ServerPlayer p) { var r = ACTIVE.remove(p.getUUID()); if (r != null) near(r, SenkeiS2C.end(r.owner.getId())); }
    private static List<Integer> ids(List<LivingEntity> targets) { return targets.stream().limit(SenkeiS2C.MAX_TARGETS).map(LivingEntity::getId).toList(); }
    private static Running running(ServerPlayer p) { var r = ACTIVE.get(p.getUUID()); return r != null && r.owner == p && r.level == p.level() ? r : null; }
    /** For tests: whether swords stand or fly for this player, and whom they are after. */
    public static boolean active(ServerPlayer p) { return running(p) != null; }
    public static boolean aiming(ServerPlayer p) { var r = running(p); return r != null && r.aimed >= 0; }
    public static List<Integer> targets(ServerPlayer p) { var r = running(p); return r == null ? List.of() : r.targets; }

    private static void near(Running r, Object message) { for (var viewer : r.level.players()) if (viewer.position().distanceToSqr(r.owner.position()) <= RANGE * RANGE) NetworkHandler.sendToPlayer(message, viewer); }
    /** On the tick, with its age: a key is handled between two ticks, but the damage lands on one. */
    @SubscribeEvent public static void announce(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END) for (var r : ACTIVE.values()) if (r.unsent) { r.unsent = false; near(r, r.message()); } }
    @SubscribeEvent public static void seen(PlayerEvent.StartTracking e) { if (e.getTarget() instanceof ServerPlayer p && e.getEntity() instanceof ServerPlayer viewer) { SenbonzakuraTechniqueService.seen(p, viewer); var r = running(p); if (r != null && !r.unsent) NetworkHandler.sendToPlayer(r.message(), viewer); } }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) end(p); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { ACTIVE.clear(); }
}
