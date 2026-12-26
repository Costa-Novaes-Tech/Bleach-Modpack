package com.bleachmod.common;

import com.bleachmod.Reference;
import com.bleachmod.common.compat.BetterCombatCompat;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.ImpactS2C;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.init.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/**
 * Tells the clients that a basic attack really hurt (RV-1). It only reads the events: damage, reach and attack time stay as they are.
 * Techniques share the player attack damage source, so a hit only counts between the attack entry point and its own damage.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class ImpactService {
    private record Swing(ServerPlayer attacker, LivingEntity target, long tick) { }
    private static Swing open; private static ImpactS2C last;
    private ImpactService() { }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(AttackEntityEvent event) {
        open = !event.isCanceled() && event.getEntity() instanceof ServerPlayer p && event.getTarget() instanceof LivingEntity target && target != p && weapon(p) ? new Swing(p, target, p.level().getGameTime()) : null;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        var swing = open; var source = event.getSource();
        if (swing == null || event.getAmount() <= 0 || event.getEntity() != swing.target || source.getEntity() != swing.attacker || source.getDirectEntity() != swing.attacker || !source.is(DamageTypes.PLAYER_ATTACK) || swing.target.level().getGameTime() != swing.tick) return;
        open = null; Vec3 way = swing.target.position().subtract(swing.attacker.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, swing.attacker.getYRot()) : way.normalize();
        last = new ImpactS2C(swing.attacker.getId(), swing.target.getId(), weight(swing.attacker), way);
        NetworkHandler.sendToTrackingAndSelf(last, swing.attacker);
    }
    /** A swing that did not hurt must not stay open for a technique in the same tick. */
    public static void finish(Player p) { if (open != null && open.attacker == p) open = null; }
    private static boolean weapon(ServerPlayer p) { var stack = p.getMainHandItem(); return BetterCombatCompat.controlled(stack) || stack.is(ModItems.NOZARASHI.get()); }
    private static int weight(ServerPlayer p) { var stack = p.getMainHandItem(); return stack.is(ModItems.NOZARASHI.get()) && !SheathedWeapon.is(stack) ? ImpactS2C.HEAVY : ImpactS2C.LIGHT; }
    /** Last blow announced, for tests. */
    public static ImpactS2C last() { return last; }
    public static void forget() { last = null; open = null; }
}
