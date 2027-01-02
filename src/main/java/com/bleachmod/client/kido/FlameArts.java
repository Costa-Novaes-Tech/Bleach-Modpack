package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.network.s2c.FlameArtS2C;
import com.bleachmod.common.visual.TaimatsuPath;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * The fire of the released Ryujin Jakka on screen: the Taimatsu of each owner, the blade and the release ({@link FlameBlade}), who burns ({@link FlameBody}), and what all of it does to the air and the ground ({@link FlameAir}).
 * What hurts is the rule on the server; this follows the same count of ticks.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FlameArts {
    private static final int MAX = 8;
    /** The Taimatsu of one owner. {@code start}: when it begins to hurt. */
    static final class Turning {
        final int owner; final double start, ready; double end = TaimatsuPath.LASTS; /** Where its owner was on each of the last ticks, and the height of the ceiling over him. */ final double[][] was = new double[16][3]; int ticks; double roof = 99, asked = 99; final int seed; FlameSound.Roar roar; FlameAir.Mark mark; double[] marked = {1e9, 0, 0}; boolean smoked;
        Turning(int owner, double start, double ready) { this.owner = owner; this.start = start; this.ready = ready; seed = owner * 7 & 63; }
        /** Its middle {@code late} ticks ago. */
        void middle(double late, float partial, double[] out) { double back = Math.max(0, Math.min(Math.min(was.length - 2, ticks - 2), late + 1 - partial)); int i = (int) back; double f = back - i; double[] a = was[Math.floorMod(ticks - 1 - i, was.length)], b = was[Math.floorMod(ticks - 2 - i, was.length)]; for (int k = 0; k < 3; k++) out[k] = a[k] + (b[k] - a[k]) * f; }
        boolean over(double t) { return t > end + TaimatsuPath.GOES; }
    }
    static final Map<Integer, Turning> TURNING = new LinkedHashMap<>(); static ClientLevel world;
    private FlameArts() { }

    public static void accept(FlameArtS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; if (world != mc.level) { clear(); world = mc.level; } double now = ImpactClock.arrival();
        switch (m.task()) {
            case FlameArtS2C.TAIMATSU -> { if (TURNING.size() >= MAX && !TURNING.containsKey(m.owner())) TURNING.remove(TURNING.keySet().iterator().next()); var old = TURNING.put(m.owner(), new Turning(m.owner(), now - m.age() + m.ready(), m.ready())); if (old != null) FlameSound.stop(old); }
            case FlameArtS2C.END -> { var t = TURNING.get(m.owner()); if (t != null) t.end = Math.min(t.end, Math.max(0, now - t.start)); }
            default -> m.targets().forEach(id -> { FlameLance.caught(id, now); FlameBody.burn(id, now + m.age()); });
        }
    }
    /** For the QA capture: nothing of the case before stays on screen. */ public static void reset() { clear(); }
    /** Ticks since this body called its Taimatsu, the preparation included, or -100. */ public static double turning(int owner, double now) { var t = TURNING.get(owner); return t == null ? -100 : now - t.start + t.ready; }
    /** How much of its pose is left when it was ended before its time. */ public static float held(int owner, double now) { var t = TURNING.get(owner); return t == null || t.end >= TaimatsuPath.LASTS ? 1 : (float) Mth.clamp(1 - (now - t.start - t.end) / 5, 0, 1); }
    /** How much this body stands in the middle of its own Taimatsu. */ static double stands(int id, double now) { double f = FlameFan.stands(id, now); if (f > 0) return f; var t = TURNING.get(id); double a = t == null ? -1 : now - t.start; return a < 0 ? 0 : TaimatsuPath.smooth((a - 2) / 8) * (1 - TaimatsuPath.smooth((a - t.end) / 12)); }
    static void clear() { FlameEmbers.clear(); TURNING.values().forEach(FlameSound::stop); TURNING.clear(); FlameAir.clear(); FlameBlade.clear(); FlameBody.clear(); FlameFan.clear(); FlameLance.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.isPaused()) return; if (world != mc.level) { clear(); world = mc.level; } double now = ImpactClock.ticks();
        for (var it = TURNING.values().iterator(); it.hasNext(); ) {
            var t = it.next(); double age = now - t.start; if (t.over(age)) { FlameSound.stop(t); it.remove(); continue; } var who = mc.level.getEntity(t.owner); double[] at = t.was[Math.floorMod(t.ticks, t.was.length)];
            if (who != null && age <= t.end) { at[0] = who.getX(); at[1] = who.getY(); at[2] = who.getZ(); } else if (t.ticks > 0) System.arraycopy(t.was[Math.floorMod(t.ticks - 1, t.was.length)], 0, at, 0, 3); else { it.remove(); continue; }
            if (t.ticks == 0) for (var w : t.was) System.arraycopy(at, 0, w, 0, 3); t.ticks++; if (t.ticks == 1 || t.ticks % 8 == 0) t.asked = roof(mc, at, t.owner); t.roof = t.ticks == 1 ? t.asked : t.roof + Mth.clamp(t.asked - t.roof, -.8, .5); FlameSound.turn(mc, t, age); FlameAir.turn(t, age, now); if (age > t.end + 4 && !t.smoked) { t.smoked = true; if (age > 12) FlameEmbers.smoke(at[0], at[1], at[2], 7.5, Math.min(10, t.roof * .7), 34, now); }
        }
        FlameFan.tick(mc, now); FlameLance.tick(mc, now); FlameBlade.tick(mc, now); FlameBody.tick(now); FlameAir.tick(mc, now); FlameEmbers.tick(now);
    }
    /** How high the lowest ceiling over the fire is, from the feet. */
    private static double roof(Minecraft mc, double[] at, int owner) {
        double low = 99; for (int i = 0; i < 9; i++) { double a = i * .7854, r = i == 8 ? 0 : i % 2 == 0 ? 5 : 7.5; var from = new Vec3(at[0] + Math.cos(a) * r, at[1] + 1.2, at[2] + Math.sin(a) * r); if (!mc.level.getBlockState(net.minecraft.core.BlockPos.containing(from)).isAir()) continue; var hit = mc.level.clip(new ClipContext(from, from.add(0, 12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) low = Math.min(low, hit.getLocation().y - at[1]); }
        return low - .06;
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */ public static long costNs, drawNs, airNs; public static int drawn; /** The camera of the QA capture stands where this body has its eyes, or -1. */ public static int through = -1;
    /** Whose eyes the picture is seen through, or -1. */
    static int eyes(Minecraft mc) { return through >= 0 ? through : mc.getCameraEntity() != null && mc.options.getCameraType().isFirstPerson() ? mc.getCameraEntity().getId() : -1; }
    /** After the blades of this frame are known. */ @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW) public static void render(RenderLevelStageEvent e) { draw(e); if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) FlameAir.render(e); } // the light of our own comes after both
    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) { drawn = 0; costNs = drawNs = airNs = 0; } var mc = Minecraft.getInstance(); if (!KidoStage.ours(e) || mc.level == null || mc.player == null || mc.level != world || TURNING.isEmpty() && !FlameBlade.any() && !FlameBody.any() && !FlameEmbers.any() && !FlameFan.any() && !FlameLance.any()) return;
        KidoStage.draw(e, (pose, late) -> draw(mc, pose, e.getCamera().getPosition(), e.getPartialTick(), late));
    }
    private static void draw(Minecraft mc, PoseStack pose, Vec3 cam, float partial, boolean late) {
        long start = OwnLight.time(); double now = ImpactClock.now(partial); FlameMaterial.begin(cam.x, cam.y, cam.z, now); FlameTaimatsu.begin(mc, cam);
        for (var t : TURNING.values()) { FlameTaimatsu.draw(t, now - t.start, partial); FlameTaimatsu.lamps(t, now - t.start, partial); } FlameFan.draw(mc, now, partial, cam); FlameLance.draw(mc, now, partial, cam); FlameBlade.draw(mc, now, partial, cam); FlameBody.draw(mc, now, partial, cam); FlameShapes.gather(mc, now, partial, cam);
        long built = System.nanoTime(); OwnLight.shineNs = 0; var model = RenderSystem.getModelViewStack(); model.pushPose(); if (late) model.setIdentity(); model.mulPoseMatrix(pose.last().pose()); RenderSystem.applyModelViewMatrix();
        try { FlameMaterial.end(true); if (FlameMaterial.quads == 0) OwnLight.lampsAlone(); drawn = Math.max(1, FlameMaterial.quads); // in first person the blade is in the hand, and its light still falls around
            RenderSystem.setShaderColor(1F, .80F, .60F, 1F); KidoMaterial.begin(cam.x, cam.y, cam.z, late); for (var t : TURNING.values()) FlameTaimatsu.air(t, now - t.start, partial); FlameBlade.air(mc, now, cam); FlameEmbers.air(mc, now); KidoMaterial.end(); drawn += KidoMaterial.quads; } finally { RenderSystem.setShaderColor(1F, 1F, 1F, 1F); model.popPose(); RenderSystem.applyModelViewMatrix(); } drawNs = OwnLight.time() - built; costNs = built - start;
    }
}
