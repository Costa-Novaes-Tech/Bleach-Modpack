package com.bleachmod.common.technique;

import com.bleachmod.common.data.ResourcesData;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** Cooldown and energy checks shared by the technique executors. */
public final class TechniqueCost {
    private TechniqueCost() { }

    /** Pure: cooldown (seconds left) wins over energy (amount missing). */
    public static Optional<TechniqueRefusal.Refusal> check(int cooldownTicks, ResourcesData resources, float cost) {
        if (cooldownTicks > 0) return Optional.of(new TechniqueRefusal.Refusal(
                TechniqueRefusal.Reason.COOLDOWN, (cooldownTicks + 19) / 20));
        if (!resources.canAffordReiatsu(cost)) return Optional.of(new TechniqueRefusal.Refusal(
                TechniqueRefusal.Reason.ENERGY, cost - resources.getCurrentReiatsu()));
        return Optional.empty();
    }

    /** True (and the owner is told) when the technique cannot be paid for. */
    public static boolean refuse(ServerPlayer player, int slot, int cooldownTicks, ResourcesData resources, float cost) {
        var refusal = check(cooldownTicks, resources, cost);
        refusal.ifPresent(r -> TechniqueRefusal.send(player, slot, r.reason(), r.value()));
        return refusal.isPresent();
    }
}
