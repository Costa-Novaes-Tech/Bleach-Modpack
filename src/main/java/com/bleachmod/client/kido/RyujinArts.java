package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.network.s2c.RyujinArtS2C;
import com.bleachmod.common.visual.RyujinSealedChoreography;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/**
 * What the server told about the arts of the sealed Ryujin Jakka: where each one stands and since when, and how the bodies they reached lean. How each one looks is in {@link RyujinShow}; the body and the hands of its owner take their clock from here too.
 * Every answer is a function of the time, so what ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class RyujinArts {
    private static final int MAX = 16, MAX_HITS = 64; private static final double GONE = 4; private static final double[] LASTS = {26, 28, 40, 44};
    /** One body: its feet and size, as seen last; {@code t}: when it was hurt, not a number while it was not. */
    static final class Body {
        final int id; double t = Double.NaN, x = Double.NaN, y, z, tall = 1.8, wide = .6, yaw;
        /** Where it stood when it was hurt, the way of the blow, and when it touched the ground again after it flew. */ double x0, y0, z0, wayX, wayZ, landed = Double.NaN; boolean heavy, rooted; /** How far that way is free for it. */ double room = 9;
        Body(int id) { this.id = id; } boolean seen() { return !Double.isNaN(x); }
    }
    /** One use of one of them. Times are ticks since it began; no number: it did not happen. */
    static final class Art {
        final int id, owner, task; double start; Vec3 from; float yaw; double end = Double.NaN; final double seed;
        /** The body the fists go for, and since when both of them hold it. */ Body aim; double held = Double.NaN;
        final List<Body> hits = new ArrayList<>();
        /** Feet of its owner, where he looks and where his body is turned, now. */ double x, y, z, look, body; final double[] blade = new double[6]; boolean bladeSeen, there;
        /** Where the point of the blade was on the last frames: time, grip, point. */ final double[][] tips = new double[20][7]; int tip = -1, tipCount;
        /** For the drawing: anything it finds once and keeps. */ Object kept;
        Art(RyujinArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task(); this.start = start; seed = id * 7.31 % 50; from = m.from(); yaw = m.yaw(); x = from.x; y = from.y; z = from.z; look = body = yaw; }
        double last() { return LASTS[task]; }
        /** 0 while it runs, 1 when it was cut short and is gone. */
        double gone(double t) { return Double.isNaN(end) ? 0 : SealedShow.smooth((t - end) / GONE); }
        boolean alive(double t) { return t <= last() && (Double.isNaN(end) || t <= end + GONE); }
    }
    private static final Map<Integer, Art> ARTS = new LinkedHashMap<>(); private static ClientLevel world;
    private RyujinArts() { }

    public static void accept(RyujinArtS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; if (world != mc.level) { clear(); world = mc.level; } double now = ImpactClock.arrival(); var a = ARTS.get(m.id());
        if (m.state()) {
            if (a == null) { ARTS.values().removeIf(old -> !old.alive(now - old.start)); if (ARTS.size() >= MAX) ARTS.remove(ARTS.keySet().iterator().next()); ARTS.put(m.id(), a = new Art(m, now - m.age())); }
            double t = late(a, m, now); a.from = m.from(); a.yaw = m.yaw(); int id = m.targets().isEmpty() ? -1 : m.targets().get(0);
            if (id < 0) a.aim = null; else if (a.aim == null || a.aim.id != id) { a.aim = new Body(id); follow(mc, a.aim, 1); }
            if (a.task == RyujinArtS2C.FISTS) { if (a.aim == null) a.held = Double.NaN; else if (m.age() >= RyujinArtS2C.FISTS_ARRIVE && Double.isNaN(a.held)) a.held = Math.min(t, RyujinArtS2C.FISTS_ARRIVE); }
            return;
        }
        if (a == null) return; double t = late(a, m, now);
        if (m.task() == RyujinArtS2C.END) { if (Double.isNaN(a.end)) a.end = t; return; }
        for (int id : m.targets()) {
            if (a.hits.size() >= MAX_HITS) a.hits.remove(0); var b = a.aim != null && a.aim.id == id ? a.aim : new Body(id); follow(mc, b, 1); b.t = t; b.x0 = b.x; b.y0 = b.y; b.z0 = b.z; double q = Math.toRadians(a.yaw); b.wayX = -Math.sin(q); b.wayZ = Math.cos(q); a.hits.add(b);
            if (!(mc.level.getEntity(id) instanceof LivingEntity who)) continue; b.heavy = who instanceof Player || who.getMaxHealth() >= 100; b.rooted = who.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null && who.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1;
            if (a.task == RyujinArtS2C.FIST) { var from = new Vec3(b.x, b.y + Math.min(1, b.tall * .5), b.z); var wall = mc.level.clip(new ClipContext(from, from.add(b.wayX * 9, 0, b.wayZ * 9), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)); b.room = wall.getType() == HitResult.Type.MISS ? 9 : Math.max(0, wall.getLocation().distanceTo(from) - b.wide * .5 - .02); }
            if (a.task == RyujinArtS2C.CUT) ImpactClock.struck(who, new Vec3(b.wayX, 0, b.wayZ));
            else if (a.task == RyujinArtS2C.REBUFF) { var way = new Vec3(b.x - a.from.x, 0, b.z - a.from.z); ImpactClock.struck(who, way.lengthSqr() < 1e-3 ? new Vec3(b.wayX, 0, b.wayZ) : way.normalize()); }
        }
    }
    /** Its age now; the drawing is never behind the tick the server is on. */
    private static double late(Art a, RyujinArtS2C m, double now) { if (now - a.start < m.age()) a.start = now - m.age(); return now - a.start; }

    /** The art the body of this player shows: its kind, its age, and how long ago it was cut short, not a number while it was not. */
    public record Gesture(int id, String kind, double age, double cut) { }
    public static Gesture gesture(int owner, float partial) {
        if (ARTS.isEmpty() || Minecraft.getInstance().level != world) return null; double now = ImpactClock.now(partial); Art found = null; for (var a : ARTS.values()) if (a.owner == owner && a.alive(now - a.start)) found = a;
        return found == null ? null : new Gesture(found.id, RyujinSealedChoreography.KINDS.get(found.task), now - found.start, now - found.start - found.end);
    }

    /** Other bodies reach this client some ticks late, and a blow like that has to be seen at once: until the truth catches up, the thrown one is shown where the same push already has it. Blocks along the blow, and up, past where it is. */
    static double ahead(Body b, double t) { double n = t - b.t; if (n <= 0 || n > 13 || b.rooted) return 0; double flown = (b.heavy ? .4 : .8) * (1 - Math.pow(.91, n)) / .09; return Math.max(0, Math.min(b.room, flown) - went(b)) * (1 - SealedShow.smooth((n - 8) / 5)); }
    static double higher(Body b, double t) { double n = t - b.t; if (n <= 0 || n > 13 || b.rooted) return 0; double up = 0, v = b.heavy ? .175 : .35; for (double i = n; i > 0; i--) { up += v * Math.min(1, i); v = (v - .08) * .98; } return Math.max(0, up - Math.max(0, b.y - b.y0)) * (1 - SealedShow.smooth((n - 8) / 5)); }
    static double went(Body b) { return (b.x - b.x0) * b.wayX + (b.z - b.z0) * b.wayZ; }

    /** How who was thrown, or broken where it stands, leans now: degrees, the axis to turn around in the world, and blocks to lift and to shift along the blow; null when it stands. */
    public static float[] tilt(LivingEntity who, float partial) {
        if (ARTS.isEmpty()) return null; double now = ImpactClock.now(partial); Body b = null; Art a = null; double t = 0;
        for (var art : ARTS.values()) { if (art.task < RyujinArtS2C.FIST) continue; double age = now - art.start; if (!art.alive(age)) continue; for (var hit : art.hits) if (hit.id == who.getId()) { b = hit; a = art; t = age; } if (b == null && art.aim != null && art.aim.id == who.getId() && !Double.isNaN(art.held)) { b = art.aim; a = art; t = age; } }
        if (b == null || b.rooted) return null; double left = who.deathTime > 0 ? Math.max(0, 1 - (who.deathTime + partial) / 6) : 1, degrees, lift = 0, shift = 0;
        if (Double.isNaN(b.t)) { double q = Math.toRadians(a.yaw); return tremble(t - a.held, Math.cos(q), Math.sin(q)); } // it does not move while it cracks: it only trembles
        if (a.task == RyujinArtS2C.FIST) { // who never touches the ground again gets up too
            double k = SealedShow.smooth((t - b.t) / 6.5), down = Double.isNaN(b.landed) ? b.t + 16 : Math.min(b.landed, b.t + 16), up = SealedShow.smooth((t - down - 2) / 7); degrees = (b.heavy ? 26 : 80) * k * (1 - up); lift = who.getBbWidth() * .30 * Math.sin(Math.toRadians(degrees)) + higher(b, t); shift = ahead(b, t);
        } else { double k = 1 - Math.pow(1 - SealedShow.clamp((t - b.t) / 1.6), 3); degrees = (b.heavy ? 12 : 23) * k * (1 - SealedShow.smooth((t - b.t - 10) / 10)); shift = .20 * k * (1 - SealedShow.smooth((t - b.t - 10) / 10)); }
        degrees *= left; return degrees < .05 && shift < .01 ? null : new float[]{(float) degrees, (float) b.wayZ, 0, (float) -b.wayX, (float) (lift * left), (float) (b.wayX * shift * left), (float) (b.wayZ * shift * left)};
    }
    private static float[] tremble(double since, double acrossX, double acrossZ) {
        double j = VisualComfort.reducedMotion() ? 0 : .016 * Math.sin(since * 9) * SealedShow.clamp(since) * SealedShow.clamp((4 - since) * 2.5); return j == 0 ? null : new float[]{0, 1, 0, 0, 0, (float) (acrossX * j), (float) (acrossZ * j)};
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */
    public static long costNs, drawNs; public static int drawn; /** The camera of the QA capture stands where this body has its eyes, or -1. */ public static int through = -1;
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; drawn = 0; if (ARTS.isEmpty()) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.level != world) { clear(); return; }
        long start = System.nanoTime(); float partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition(); ARTS.values().removeIf(a -> !a.alive(now - a.start)); if (ARTS.isEmpty()) return;
        RyujinShow.begin(mc, partial); KidoMaterial.begin(cam.x, cam.y, cam.z); for (var a : ARTS.values()) { double t = now - a.start; follow(mc, a, t, partial); RyujinShow.draw(a, t); }
        long built = System.nanoTime(); var model = RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); RenderSystem.applyModelViewMatrix(); KidoMaterial.end(); model.popPose(); RenderSystem.applyModelViewMatrix(); drawn = KidoMaterial.quads + PaperDust.flush(e.getPoseStack().last().pose(), cam); drawNs = System.nanoTime() - built; costNs = built - start;
    }
    private static void follow(Minecraft mc, Art a, double t, float partial) {
        a.there = mc.level.getEntity(a.owner) instanceof LivingEntity; if (a.there) { var who = (LivingEntity) mc.level.getEntity(a.owner); a.x = Mth.lerp(partial, who.xo, who.getX()); a.y = Mth.lerp(partial, who.yo, who.getY()); a.z = Mth.lerp(partial, who.zo, who.getZ()); a.look = who.getViewYRot(partial); a.body = Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot); }
        a.bladeSeen = a.task <= RyujinArtS2C.REBUFF && BladeTrail.point(a.owner, a.blade); if (a.bladeSeen && t < 9) { a.tip = (a.tip + 1) % a.tips.length; a.tipCount = Math.min(a.tips.length, a.tipCount + 1); a.tips[a.tip][0] = t; System.arraycopy(a.blade, 0, a.tips[a.tip], 1, 6); }
        if (a.aim != null && !a.hits.contains(a.aim)) follow(mc, a.aim, partial);
        for (var b : a.hits) { follow(mc, b, partial); if (Double.isNaN(b.landed) && t > b.t + 3 && (!(mc.level.getEntity(b.id) instanceof LivingEntity who) || who.onGround())) b.landed = t; }
    }
    private static void follow(Minecraft mc, Body b, float partial) { if (mc.level.getEntity(b.id) instanceof LivingEntity e && (e.isAlive() || !b.seen())) { b.x = Mth.lerp(partial, e.xo, e.getX()); b.y = Mth.lerp(partial, e.yo, e.getY()); b.z = Mth.lerp(partial, e.zo, e.getZ()); b.tall = e.getBbHeight(); b.wide = e.getBbWidth(); b.yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot); } }

    public static void clear() { ARTS.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
