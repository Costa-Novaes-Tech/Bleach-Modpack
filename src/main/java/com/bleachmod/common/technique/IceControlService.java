package com.bleachmod.common.technique;

import com.bleachmod.Reference;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Keep vanilla freezing synced while a short control lease exists. Vanilla handles frost overlay/damage/thaw. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class IceControlService {
    private record Lease(LivingEntity target, Map<UUID, Long> owners) { }
    private static final Map<UUID, Lease> TARGETS = new HashMap<>();
    private IceControlService() { }
    public static void chill(ServerPlayer owner, LivingEntity target, int duration, int amplifier) {
        chill(owner, target, duration, amplifier, 0);
    }
    /** True when the slowness took. */
    public static boolean chill(ServerPlayer owner, LivingEntity target, int duration, int amplifier, int slot) { return chill(owner, target, duration, amplifier, slot, true); }
    /** {@code swirls}: false leaves out the particles of the slowness, for an art that draws its own cold. One which is already seen on the target stays seen, and the effect itself is the same. */
    public static boolean chill(ServerPlayer owner, LivingEntity target, int duration, int amplifier, int slot, boolean swirls) {
        if (!TechniqueTargets.allowed(owner, target)) return false;
        var before = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        boolean applied = target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, amplifier, false, swirls || before != null && before.isVisible(), true));
        if (applied && slot > 0) MasteryPracticeService.control(owner, target, slot);
        if (!target.canFreeze()) return applied;
        if (TARGETS.values().stream().filter(l -> l.owners.containsKey(owner.getUUID())).count() >= 32
                && !TARGETS.containsKey(target.getUUID())) return applied;
        if (TARGETS.size() >= 512 && !TARGETS.containsKey(target.getUUID())) return applied;
        Lease lease = TARGETS.computeIfAbsent(target.getUUID(), id -> new Lease(target, new HashMap<>()));
        lease.owners.put(owner.getUUID(), target.level().getGameTime() + duration);
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 20));
        return applied;
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        TARGETS.values().removeIf(lease -> {
            lease.owners.values().removeIf(until -> until <= lease.target.level().getGameTime());
            if (lease.owners.isEmpty() || !lease.target.isAlive() || lease.target.isRemoved()) return true;
            lease.target.setTicksFrozen(Math.max(lease.target.getTicksFrozen(), lease.target.getTicksRequiredToFreeze() + 20));
            return false;
        });
    }
    public static void cancel(ServerPlayer owner) { TARGETS.values().forEach(l -> l.owners.remove(owner.getUUID())); TARGETS.values().removeIf(l -> l.owners.isEmpty()); }
    public static void clear() { TARGETS.clear(); }
    public static void unload(net.minecraft.world.level.Level level) { TARGETS.values().removeIf(l -> l.target.level() == level); }
}
