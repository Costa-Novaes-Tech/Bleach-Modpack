package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What the sealed Benihime draws: the cut out of the cane, the red Byakurai, the six rods and the Senju Koten Taiho. Here is what the server said and where everything stands; how each one looks is in {@link SealedShow}.
 * Every place is a function of the time, so what ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SealedArts {
    static final int DRAW = BenihimeArtS2C.DRAW, BEAM = BenihimeArtS2C.BEAM, RODS = BenihimeArtS2C.RODS, SENJU = BenihimeArtS2C.SENJU; private static final int MAX = 16; private static final double CUT_OFF = 4;
    /** One use of one of them. Times are ticks since it began; no number: it did not happen. */
    static final class Art {
        final int id, owner, task; double start; Vec3 from, to; double hit = Double.NaN, held = Double.NaN, holds, end = Double.NaN; int target = -1; int[] hurt = {}; double[][] bodies = {}; final double seed; /** For the budget of flashes: one each. */ final Object flash = new Object();
        /** The way it goes on the ground, to the right of who uses it, and the hand of the sword. */ double fx, fz = 1, rx = -1, rz; int hand = 1;
        final double[] finger = new double[3], cane = new double[3]; boolean fingerSeen, caneSeen; /** Of the target: feet, height, width. */ final double[] body = {Double.NaN, 0, 0, 1.8, .6}; boolean lost, looked;
        double[] seats; /** How much of its height the star has under a ceiling. */ double roof = 1; double facing = Double.NaN; double[] ground; BlockState[] stone; /** From the target to who bound it. */ double tx = Double.NaN, tz;
        Art(BenihimeArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task() == BenihimeArtS2C.HELD ? RODS : m.task(); this.start = start; from = m.from(); to = m.to(); seed = id * 7.31 % 50; }
        /** 0 while it runs, 1 when it was cut short and is gone. */
        double gone(double t) { return Double.isNaN(end) ? 0 : SealedShow.smooth((t - end) / CUT_OFF); }
    }
    private static final Map<Integer, Art> ARTS = new LinkedHashMap<>();
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */
    public static long costNs, drawNs; public static int drawn;
    private SealedArts() { }

    /** True when the message was for one of these. */
    public static boolean accept(Minecraft mc, BenihimeArtS2C m, double now) {
        int task = m.task(); var a = ARTS.get(m.id()); boolean late = a == null && task == BenihimeArtS2C.HELD && m.size() > 10.5F; // whoever arrives while someone is bound; no net is that wide
        if (task < DRAW && a == null && !late) return false; double t = a == null ? 0 : now - a.start;
        if (task >= DRAW || late) {
            if (a == null) { if (ARTS.size() >= MAX) ARTS.remove(ARTS.keySet().iterator().next()); ARTS.put(m.id(), a = new Art(m, now - m.age())); stand(mc, a); }
            if (!m.targets().isEmpty()) a.target = m.targets().get(0); if (!late) return true; a.start = now - m.age() - 12; t = now - a.start;
        }
        switch (task) {
            case BenihimeArtS2C.HIT, BenihimeArtS2C.BLAST -> { if (!Double.isNaN(a.hit)) return true; double due = a.task == DRAW ? 6 : a.task == BEAM ? 8 : 24; if (t < due) { a.start -= due - t; t = due; } // never behind the damage it is doing
                a.hit = t; a.hurt = m.targets().stream().mapToInt(Integer::intValue).toArray(); a.bodies = new double[a.hurt.length][]; if (a.hurt.length > 0 && a.task == BEAM) a.target = a.hurt[0]; if (a.task == SENJU) a.to = m.to();
                for (int k = 0; k < a.hurt.length; k++) if (mc.level.getEntity(a.hurt[k]) instanceof LivingEntity b) { a.bodies[k] = new double[]{b.getX(), b.getY(), b.getZ(), b.getBbHeight(), b.getBbWidth()}; var way = a.task == SENJU ? b.position().subtract(a.to).multiply(1, 0, 1) : new Vec3(a.fx, 0, a.fz); ImpactClock.struck(b, way.lengthSqr() < 1e-3 ? new Vec3(a.fx, 0, a.fz) : way.normalize()); } }
            case BenihimeArtS2C.HELD -> { if (!Double.isNaN(a.held)) return true; if (t < 12) { a.start -= 12 - t; t = 12; } a.held = t; a.holds = m.size(); if (!m.targets().isEmpty()) a.target = m.targets().get(0); }
            case BenihimeArtS2C.END -> { if (!Double.isNaN(a.held)) a.holds = Math.min(a.holds, t - a.held); else if (Double.isNaN(a.hit) && t < SealedShow.length(a)) a.end = Math.min(t, Double.isNaN(a.end) ? t : a.end); }
            default -> { }
        }
        return true;
    }
    public static void clear() { ARTS.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); }

    /** What only has to be found out once: which way it goes, the ground under it, and room for the ten bolts. */
    private static void stand(Minecraft mc, Art a) {
        var who = mc.level.getEntity(a.owner); double yaw = who == null ? Math.atan2(-(a.to.x - a.from.x), a.to.z - a.from.z) : Math.toRadians(who.getYRot()); a.fx = -Math.sin(yaw); a.fz = Math.cos(yaw); a.rx = -Math.cos(yaw); a.rz = -Math.sin(yaw); a.hand = who instanceof Player p && p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; a.finger[0] = a.cane[0] = a.from.x; a.finger[1] = a.cane[1] = a.from.y; a.finger[2] = a.cane[2] = a.from.z;
        if (a.task == DRAW) { a.ground = new double[5]; a.stone = new BlockState[5]; for (int k = 0; k < 5; k++) floor(mc, a, k, a.from.x + a.fx * (.4 + k), a.from.z + a.fz * (.4 + k), a.from.y); }
        else if (a.task == SENJU) { a.ground = new double[8]; a.stone = new BlockState[8]; for (int k = 0; k < 8; k++) floor(mc, a, k, a.to.x + Math.cos(k * .785) * 2.6, a.to.z + Math.sin(k * .785) * 2.6, a.to.y + 1); room(mc, a, who); var up = a.to.add(0, .5, 0); var hit = mc.level.clip(new ClipContext(up, up.add(0, 7.1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) a.roof = Mth.clamp((hit.getLocation().y - a.to.y - 2.3) / 5.1, .18, 1); }
        else if (a.task == BEAM) meet(mc, a);
    }
    private static void floor(Minecraft mc, Art a, int k, double x, double z, double y) {
        var hit = mc.level.clip(new ClipContext(new Vec3(x, y, z), new Vec3(x, y - 3, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); a.ground[k] = Double.NaN; if (hit.getType() == HitResult.Type.MISS || hit.isInside()) return; a.ground[k] = hit.getLocation().y; var s = mc.level.getBlockState(hit.getBlockPos()); a.stone[k] = s.getRenderShape() == RenderShape.MODEL ? s : null;
    }
    /** Seats of the ten, from the feet of who calls them: with a wall or a ceiling near, each comes as close as it has to. */
    private static void room(Minecraft mc, Art a, Entity who) {
        a.seats = new double[30]; var eye = a.from.add(0, who == null ? 1.6 : who.getEyeHeight(), 0); for (int k = 0; k < 10; k++) { double[] s = SealedShow.SEATS[k]; var to = a.from.add(a.rx * s[0] * a.hand + a.fx * s[2], s[1], a.rz * s[0] * a.hand + a.fz * s[2]); var way = to.subtract(eye); var hit = mc.level.clip(new ClipContext(eye, to.add(way.normalize().scale(.7)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() != HitResult.Type.MISS) to = eye.add(way.normalize().scale(Math.max(.3, Math.min(way.length(), hit.getLocation().distanceTo(eye) - .7)))); a.seats[k * 3] = to.x; a.seats[k * 3 + 1] = to.y; a.seats[k * 3 + 2] = to.z; }
    }
    /** Whom the bar will reach: the same line the server will test on the tick of the blow. */
    private static void meet(Minecraft mc, Art a) {
        double best = 1e9; for (var e : mc.level.getEntities(mc.level.getEntity(a.owner), new AABB(a.from, a.to).inflate(.6), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) { var box = e.getBoundingBox().inflate(.25); double d = e.distanceToSqr(a.from); if (d < best && (box.contains(a.from) || box.clip(a.from, a.to).isPresent())) { best = d; a.target = e.getId(); } }
    }

    // ---- one frame ----
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; drawn = 0; if (ARTS.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) { clear(); return; }
        long start = System.nanoTime(); float partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition(); ARTS.values().removeIf(a -> now - a.start > SealedShow.length(a) || !Double.isNaN(a.end) && now - a.start - a.end > CUT_OFF); if (ARTS.isEmpty()) return;
        SealedShow.begin(mc, partial, cam); KidoMaterial.begin(cam.x, cam.y, cam.z); for (var a : ARTS.values()) { follow(mc, a, now - a.start, partial); SealedShow.draw(mc, a, now - a.start); }
        long built = System.nanoTime(); var model = RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); RenderSystem.applyModelViewMatrix(); KidoMaterial.end(); model.popPose(); RenderSystem.applyModelViewMatrix();
        boolean stones = false; for (var a : ARTS.values()) if (a.stone != null) stones |= SealedShow.stones(mc, a, now - a.start, e.getPoseStack(), mc.renderBuffers().bufferSource()); if (stones) mc.renderBuffers().bufferSource().endBatch(SealedShow.STONE); drawn = KidoMaterial.quads; drawNs = System.nanoTime() - built; costNs = System.nanoTime() - start - drawNs;
    }
    /** Hands and bodies move while it lasts. */
    private static void follow(Minecraft mc, Art a, double t, float partial) {
        a.fingerSeen = KidoHands.finger(a.owner, partial, a.finger) || a.fingerSeen; a.caneSeen = KidoHands.cane(a.owner, partial, a.cane) || a.caneSeen;
        if (a.target >= 0 && mc.level.getEntity(a.target) instanceof LivingEntity b && (b.isAlive() || Double.isNaN(a.body[0]))) { a.body[0] = Mth.lerp(partial, b.xo, b.getX()); a.body[1] = Mth.lerp(partial, b.yo, b.getY()); a.body[2] = Mth.lerp(partial, b.zo, b.getZ()); a.body[3] = b.getBbHeight(); a.body[4] = b.getBbWidth(); }
        else if (a.task == RODS && !Double.isNaN(a.held) && a.holds > t - a.held) a.holds = t - a.held; // the body is gone, and so is what held it
        if (a.task == RODS && !a.looked && t > 9.6) { a.looked = true; var who = mc.level.getEntity(a.owner); var b = mc.level.getEntity(a.target); a.lost = Double.isNaN(a.held) && (who == null || b == null || who.distanceToSqr(b) > 18 * 18 || who instanceof LivingEntity l && !l.hasLineOfSight(b)); }
        if (a.task == RODS && !Double.isNaN(a.body[0]) && (Double.isNaN(a.tx) || t < 9)) { var who = mc.level.getEntity(a.owner); double x = (who == null ? a.from.x : who.getX()) - a.body[0], z = (who == null ? a.from.z : who.getZ()) - a.body[2], l = Math.sqrt(x * x + z * z); if (l < .1) { x = -a.fx; z = -a.fz; l = 1; } a.tx = x / l; a.tz = z / l; }
    }
    static float light(Minecraft mc, double x, double y, double z) { var at = BlockPos.containing(x, y, z); return Math.max(mc.level.getBrightness(LightLayer.BLOCK, at), mc.level.getBrightness(LightLayer.SKY, at) * mc.level.getSkyDarken(1)) / 15F; }
    static boolean still() { return VisualComfort.reducedMotion(); }
}
