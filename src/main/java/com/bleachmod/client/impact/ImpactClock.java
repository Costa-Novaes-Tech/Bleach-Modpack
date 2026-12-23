package com.bleachmod.client.impact;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.common.network.s2c.ImpactS2C;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.visual.*;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What a confirmed blow looks like: the pause, the lean of who was hit and the mark on the ground.
 * The pause is seen only by who hit and by who was hit (IF-6). It holds poses and the trail; camera, movement, input, sound and server never wait.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ImpactClock {
    /** Nozarashi has no wind-up: its damage lands on the click, and the blade only gets down this many ticks later. What the blow shows waits for the blade. */
    private static final double HAMMER = 4.4, HAMMER_FIRST_PERSON = 2.5; private static final int MAX = 32;
    private record Lean(double start, double x, double z, float degrees) { }
    private static final Map<Integer, Lean> LEANS = new LinkedHashMap<>();
    private static int attacker = -1, target = -1; private static double start = -1e9, hold;
    private ImpactClock() { }

    private static double now(float partial) { var level = Minecraft.getInstance().level; return level == null ? 0 : level.getGameTime() + partial; }

    /** Time of the last frame on screen. A pause starts there: packets arrive between frames, when the partial tick is already the next one, and the picture must never go back. */
    private static double shown = -1e9;
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e) { if (e.phase == TickEvent.Phase.END) shown = now(e.renderTickTime); }

    public static void accept(ImpactS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; double now = now(mc.getFrameTime()); if (Math.abs(now - shown) < 2) now = shown; boolean heavy = m.weight() == ImpactS2C.HEAVY;
        var who = mc.level.getEntity(m.attacker()); var hurt = mc.level.getEntity(m.target()); boolean hammer = who instanceof LivingEntity l && l.getMainHandItem().is(ModItems.NOZARASHI.get()) && !SheathedWeapon.is(l.getMainHandItem());
        if (hammer) now += who == mc.player && mc.options.getCameraType().isFirstPerson() ? HAMMER_FIRST_PERSON : HAMMER;
        int self = mc.player.getId();
        if (VisualComfort.hitPause() && (self == m.attacker() || self == m.target()) && now - start >= HitPause.MIN_GAP) { attacker = m.attacker(); target = m.target(); start = now; hold = heavy ? HitPause.HEAVY : HitPause.LIGHT; }
        if (!(hurt instanceof LivingEntity body)) return;
        // Away from the attacker, and with the sweep of the blade when its trail is running.
        Vec3 way = m.direction(), sweep = BladeTrail.sweep(m.attacker()); way = way.add(sweep.x * .9, 0, sweep.z * .9).multiply(1, 0, 1); way = way.lengthSqr() < 1e-3 ? m.direction() : way.normalize();
        if (LEANS.size() >= MAX && !LEANS.containsKey(m.target())) LEANS.remove(LEANS.keySet().iterator().next());
        LEANS.put(m.target(), new Lean(now, way.x, way.z, HitReaction.degrees(heavy, body.getBbHeight())));
        var weapon = who instanceof LivingEntity l ? BladeTrail.shape(l) : null; if (weapon == null) return; // fists leave no mark
        var ground = mc.level.clip(new ClipContext(body.position().add(0, .3, 0), body.position().add(0, -1.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)); if (ground.getType() == HitResult.Type.MISS || ground.getDirection() != net.minecraft.core.Direction.UP) return;
        GroundGlyph.mark(weapon.mark, ground.getLocation(), weapon.markSize, Math.atan2(way.z, way.x), Math.max(0, now - now(mc.getFrameTime())), m.attacker() * 31 + (int) mc.level.getGameTime());
    }

    /** Ticks the presentation of this entity is behind real time: subtract from its animation age. 0 when it is not paused. */
    public static float lag(int entity, float partial) {
        if (entity != attacker && entity != target) return 0; double since = now(partial) - start; return (float) (since - HitPause.warp(since, hold));
    }
    /** Lean of a body right now: degrees, and the axis to turn around in the world; null when it stands. */
    public static float[] lean(int entity, float partial) {
        var l = LEANS.get(entity); if (l == null) return null; double real = now(partial) - l.start, k = HitReaction.lean(real, real - lag(entity, partial));
        if (real > HitReaction.SETTLE + HitPause.HEAVY + HitPause.CATCH_UP) LEANS.remove(entity); return k <= 0 ? null : new float[]{(float) (l.degrees * k), (float) l.z, 0, (float) -l.x};
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { attacker = target = -1; start = -1e9; LEANS.clear(); BladeTrail.clear(); }
}
