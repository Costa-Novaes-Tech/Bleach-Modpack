package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.DaigurenS2C;
import com.bleachmod.common.visual.DaigurenTail;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * The tail of the Bankai of Hyorinmaru: the third blow of the plain combo calls it, hit or not, and it runs around him behind the blade ({@link DaigurenTail} has every number). It costs nothing, takes no slot of the bar and no technique; it does not stop his blows either.
 * Also how many petals of the flowers are left, which the others cannot know: they see no bar of his.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class DaigurenTailService {
    private static final class Blow { final long start; final float yaw; final ResourceKey<Level> dimension; final Set<UUID> touched = new HashSet<>(); Blow(ServerPlayer p) { start = p.level().getGameTime(); yaw = p.getYRot(); dimension = p.level().dimension(); } }
    private static final Map<UUID, Blow> BLOWS = new HashMap<>(); private static final Map<UUID, Integer> STEP = new HashMap<>(), PETALS = new HashMap<>();
    /** The form falls by itself below this part of his reiatsu: the last petal goes there. */ private static final float FALLS = (float) Reference.REVERT_REIATSU_RATIO;
    private DaigurenTailService() { }

    private static boolean worn(ServerPlayer p, PlayerData d) { return p.isAlive() && !p.isSpectator() && CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity()) && Reference.FORM_BANKAI.equals(d.getCharacter().getActiveForm()); }
    private static boolean able(ServerPlayer p) { return PlayerCapability.get(p).map(d -> worn(p, d) && HyorinmaruTechniqueService.equipped(p, d) && !d.getGuard().active() && !d.getGuard().broken() && !d.getStatus().isDodging()).orElse(false) && !ReleaseAnimationService.busy(p) && !ElementalTechniqueService.busy(p); }

    /** A blow of the combo is landing now. {@code combo}: which one, counted by who strikes; the server believes the third only after it saw the other two. */
    public static void swung(ServerPlayer p, int combo) {
        if (combo < 0 || !able(p)) { STEP.remove(p.getUUID()); return; } int which = combo % DaigurenTail.COMBO, before = STEP.getOrDefault(p.getUUID(), -1); if (which != 0 && before != which - 1) { STEP.remove(p.getUUID()); return; } STEP.put(p.getUUID(), which);
        if (which == DaigurenTail.BLOW) { STEP.remove(p.getUUID()); begin(p); }
    }
    /** False when one is still running. */
    public static boolean begin(ServerPlayer p) {
        if (active(p)) return false; var b = new Blow(p); BLOWS.put(p.getUUID(), b); NetworkHandler.sendToTrackingAndSelf(new DaigurenS2C(p.getId(), DaigurenS2C.TAIL, 0, b.yaw, List.of()), p); return true;
    }
    public static boolean active(ServerPlayer p) { var b = BLOWS.get(p.getUUID()); return b != null && p.level().getGameTime() - b.start < DaigurenTail.LIFE; }
    public static void cancel(ServerPlayer p) { STEP.remove(p.getUUID()); if (BLOWS.remove(p.getUUID()) != null) NetworkHandler.sendToTrackingAndSelf(new DaigurenS2C(p.getId(), DaigurenS2C.STOP, 0, 0, List.of()), p); }

    public static void tick(ServerPlayer p) {
        petals(p); var b = BLOWS.get(p.getUUID()); if (b == null) return; long age = p.level().getGameTime() - b.start; double over = DaigurenTail.ROUND + DaigurenTail.LATE;
        if (age >= DaigurenTail.LIFE) { BLOWS.remove(p.getUUID()); return; } if (!b.dimension.equals(p.level().dimension()) || age <= over && !able(p)) { cancel(p); return; } if (age < DaigurenTail.GATHER || age > over + 1) return;
        double yaw = Math.toRadians(b.yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw), side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; var feet = p.position(); var hit = new ArrayList<Integer>();
        for (var t : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(DaigurenTail.REACH + 2, 4, DaigurenTail.REACH + 2), t -> TechniqueTargets.allowed(p, t))) {
            if (b.touched.contains(t.getUUID()) || b.touched.size() >= DaigurenS2C.MAX_TARGETS) continue; var box = t.getBoundingBox(); if (box.minY > feet.y + DaigurenTail.HIGH || box.maxY < feet.y + DaigurenTail.LOW) continue;
            double x = t.getX() - feet.x, z = t.getZ() - feet.z, far = Math.sqrt(x * x + z * z); if (far - t.getBbWidth() / 2 > DaigurenTail.REACH) continue; double ahead = x * fx + z * fz, right = (-x * fz + z * fx) * side, angle = far < .2 ? 0 : Math.toDegrees(Math.atan2(right, ahead)), when = DaigurenTail.passes(angle, far);
            if (when < 0 || age < when || age - when >= 1.5 || !p.hasLineOfSight(t)) continue; b.touched.add(t.getUUID()); int rest = t.invulnerableTime; boolean hurt = MasteryPracticeService.hurt(p, t, p.damageSources().playerAttack(p), DaigurenTail.DAMAGE, 0); t.invulnerableTime = hurt ? Math.min(rest, 10) : rest; // it is part of the combo: it does not shield him from the next blow, and whom it did not wound keeps the protection he had
            if (!hurt) continue; hit.add(t.getId()); IceControlService.chill(p, t, DaigurenTail.CHILL, DaigurenTail.CHILL_LEVEL, 0);
            double a = Math.toRadians(angle), sweep = Math.cos(a), turn = -Math.sin(a), dx = (-fz * sweep * side + fx * turn) * DaigurenTail.SWEEP, dz = (fx * sweep * side + fz * turn) * DaigurenTail.SWEEP, in = far < .2 ? 0 : DaigurenTail.PULL / far, firm = 1 - t.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE); if (firm > 0) { t.push((dx - x * in) * firm, DaigurenTail.LIFT * firm, (dz - z * in) * firm); t.hurtMarked = true; }
        }
        if (!hit.isEmpty()) NetworkHandler.sendToTrackingAndSelf(new DaigurenS2C(p.getId(), DaigurenS2C.HIT, (int) age, b.yaw, hit), p);
    }

    // ---- the flowers ----
    /** How many of the twelve petals are left: what his reiatsu still has before the form falls. */
    public static int left(PlayerData d) { float most = d.getResources().getMaxReiatsu(); return most <= 0 ? 0 : Math.max(0, Math.min(12, (int) Math.ceil(12 * (d.getResources().getCurrentReiatsu() / most - FALLS) / (1 - FALLS)))); }
    private static void petals(ServerPlayer p) {
        var d = PlayerCapability.get(p).orElse(null); if (d == null || !worn(p, d)) { PETALS.remove(p.getUUID()); return; } int now = left(d); Integer told = PETALS.put(p.getUUID(), now); if (told == null || told != now) NetworkHandler.sendToTrackingAndSelf(DaigurenS2C.petals(p.getId(), now), p);
    }
    /** For who comes near later. */
    public static void tell(ServerPlayer who, ServerPlayer observer) { var left = PETALS.get(who.getUUID()); if (left != null) NetworkHandler.sendToPlayer(DaigurenS2C.petals(who.getId(), left), observer); }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) { if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) tick(p); }
    private static void forget(UUID id) { BLOWS.remove(id); STEP.remove(id); PETALS.remove(id); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { forget(e.getEntity().getUUID()); }
    @SubscribeEvent public static void stop(ServerStoppingEvent e) { BLOWS.clear(); STEP.clear(); PETALS.clear(); }
}
