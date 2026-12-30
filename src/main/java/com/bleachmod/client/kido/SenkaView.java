package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.model.SignatureActionVisuals;
import com.bleachmod.common.network.s2c.SenbonArtS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * The step of the Senka for bodies and eyes: whoever went is there at once, and looks back at whom they went through.
 * It also keeps what the pose needs to know of an art: which way the back is turned, since when its owner walks and when a blow was held.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SenkaView {
    /** Ticks the eyes take to turn, and to give the pose back once its owner walks. */
    private static final double TURN = 3.5, WALK_AWAY = 6;

    private static final class Step {
        final Vec3 to; final float heading; final long at; double walked = -1;
        Step(Vec3 to, float heading, long at) { this.to = to; this.heading = heading; this.at = at; }
    }
    private static final class Art { int id, task; Step step; double touched = -1e9; }
    private static final Map<Integer, Art> ARTS = new HashMap<>();
    private static float yaw, pitch, turned; private static double turnAt = -1;

    private SenkaView() { }

    public static void accept(SenbonArtS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return;
        var art = ARTS.computeIfAbsent(m.owner(), k -> new Art());
        if (m.state()) {
            if (art.id != m.id()) { art.id = m.id(); art.task = m.task(); art.step = null; art.touched = -1e9; }
            return;
        }
        switch (m.task()) {
            case SenbonArtS2C.STEP -> { if (m.size() == 1) step(mc, art, m); }
            case SenbonArtS2C.TOUCH -> art.touched = now(mc.getFrameTime());
            case SenbonArtS2C.END -> {
                // A tendon cut that found nobody still cut: its gesture plays out.
                if (art.id == m.id() && !(art.task == SenbonArtS2C.TENDON && m.age() >= 11) && mc.level.getEntity(m.owner()) instanceof Player) SignatureActionVisuals.interrupt(m.owner());
            }
            default -> { }
        }
    }

    private static void step(Minecraft mc, Art art, SenbonArtS2C m) {
        var way = m.to().subtract(m.from());
        art.step = new Step(m.to(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), ImpactClock.ticks());
        if (m.owner() != mc.player.getId()) {
            // Seen by others: there at once, not sliding through who was in the way.
            if (mc.level.getEntity(m.owner()) instanceof Player p) { p.lerpTo(m.to().x, m.to().y, m.to().z, p.getYRot(), p.getXRot(), 1, true); p.moveTo(m.to().x, m.to().y, m.to().z); }
            return;
        }
        look(mc, m);
    }

    /** Own eyes: a short turn to the nearest of those crossed; a clean cut with reduced motion; nothing when directed combat cameras are off. */
    private static void look(Minecraft mc, SenbonArtS2C m) {
        if (!ClientVisualConfig.EXECUTION_CAMERA.get() || mc.getCameraEntity() != mc.player) return;
        Entity nearest = null;
        for (int id : m.targets()) {
            var e = mc.level.getEntity(id);
            if (e != null && (nearest == null || e.position().distanceToSqr(m.to()) < nearest.position().distanceToSqr(m.to()))) nearest = e;
        }
        if (nearest == null) return;
        var d = nearest.position().add(0, nearest.getBbHeight() * .65, 0).subtract(m.to().add(0, mc.player.getEyeHeight(), 0));
        yaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-d.x, d.z)) - mc.player.getYRot());
        pitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())), -35, 35) - mc.player.getXRot();
        turned = 0; turnAt = now(mc.getFrameTime());
        if (VisualComfort.reducedMotion()) { turn(mc.player, 1); turnAt = -1; }
    }

    /** Added on top of the mouse, so the look is never taken away. */
    private static void turn(LocalPlayer p, float upTo) {
        float more = upTo - turned; turned = upTo;
        p.turn(yaw * more / .15F, pitch * more / .15F);
    }

    private static double now(float partial) { return ImpactClock.ticks() + partial; }

    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START || turnAt < 0) return;
        var mc = Minecraft.getInstance(); if (mc.player == null) { turnAt = -1; return; }
        double k = Math.min(1, (now(e.renderTickTime) - turnAt) / TURN);
        if (k <= 0) return;
        turn(mc.player, (float) (k * k * (3 - 2 * k)));
        if (k >= 1) turnAt = -1;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance(); if (mc.level == null) { ARTS.clear(); turnAt = -1; return; }
        for (var entry : ARTS.entrySet()) {
            var step = entry.getValue().step;
            // The first ticks are left to the teleport to arrive.
            if (step == null || step.walked >= 0 || ImpactClock.ticks() - step.at < 3 || !(mc.level.getEntity(entry.getKey()) instanceof Player p)) continue;
            if (Math.hypot(p.getX() - step.to.x, p.getZ() - step.to.z) > .35) step.walked = now(0);
        }
    }

    /** World yaw the back of this owner is turned from, or NaN when no step of this gesture took them anywhere. {@code start} is when the gesture began. */
    public static float heading(int owner, long start) {
        var art = ARTS.get(owner);
        return art == null || art.step == null || art.step.at < start - 2 ? Float.NaN : art.step.heading;
    }
    /** How much of the standing pose is left while its owner walks off: 1 to 0. */
    public static double standing(int owner, float partial) {
        var art = ARTS.get(owner);
        return art == null || art.step == null || art.step.walked < 0 ? 1 : Math.max(0, 1 - (now(partial) - art.step.walked) / WALK_AWAY);
    }
    /** Ticks since the standing blade held a blow; large when it did not. */
    public static double sinceTouch(int owner, float partial) {
        var art = ARTS.get(owner); return art == null ? 1e9 : now(partial) - art.touched;
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload e) { if (e.getLevel().isClientSide()) { ARTS.clear(); turnAt = -1; } }
}
