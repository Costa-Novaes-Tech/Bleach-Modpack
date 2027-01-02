package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.*;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.network.s2c.BenihimeArtS2C;
import com.bleachmod.common.technique.BenihimePolicy;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.bleachmod.client.particle.CrimsonThread.*;
import static com.bleachmod.common.visual.CrimsonNet.*;

/**
 * The crimson arts of Benihime. Nake: a torn sheet of red leaves the cut, its smooth front where it hurts, and goes to shreds on whoever it meets. Shibari: a net is thrown from the blade, opens over the area, falls on it and wraps each body it holds, while it tightens.
 * Chikasumi no Tate is in {@link BenihimeWard}, and what the Bankai sews in {@link BenihimeSeams}. Hiasobi alone: a thread leaves the blade with three beads, and one bursts on each of its three blows. Hiasobi over that net: the point touches it, beads of fire light up one after the other along the cords, and it all blows up. The server says what begins, who is held and who is hurt; every place is a function of the time, so whatever ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class BenihimeArts {
    private static final int MAX = 24; private static final double LOOSE = 9, SPLINTER = 15, BURN = 17, SHEET = 4.4, FAR = 34, /* from here on only the outline of things; it is measured to the nearest edge */ LAST_FAR = 38, SPAN = 2.1;
    private static final class Art {
        final int id, owner, task; double start; Vec3 from, to; double held = Double.NaN, fire = Double.NaN, blast = Double.NaN, end = Double.NaN, size = BenihimePolicy.NET_RADIUS;
        // the sheet of Nake
        double fx, fy, fz, reach; double[] s, o; int hits; final List<double[]> blows = new ArrayList<>(); 
        // the net
        final double[] tip = new double[6]; boolean aimed; double high = 5.5, roof = 99; final float[] ground = new float[CELLS * CELLS]; int sounded; { Arrays.fill(ground, Float.NaN); } int[] bodies = {}; double[] freed = {}; double[][] seen = {}; double[] lit; int[] parent; int entry; int[] burnt = {};
        // the thread
        final double[] pulses = {Double.NaN, Double.NaN, Double.NaN}; final double[][] places = new double[3][]; @SuppressWarnings("unchecked") final List<double[]>[] cut = new List[3];
        Art(BenihimeArtS2C m, double start) { id = m.id(); owner = m.owner(); task = m.task() == BenihimeArtS2C.NAKE || m.task() == BenihimeArtS2C.LASH ? m.task() : BenihimeArtS2C.NET; this.start = start; from = m.from(); to = m.to(); }
        boolean nake() { return task == BenihimeArtS2C.NAKE; }
        boolean lash() { return task == BenihimeArtS2C.LASH; }
        double over() { return !Double.isNaN(blast) ? blast : end; }
    }
    private static final Map<Integer, Art> ARTS = new LinkedHashMap<>();
    /** Cost of the last frame in nanoseconds, and quads, for the QA capture. */
    public static long costNs, drawNs; public static int drawn; static final boolean QA = Boolean.getBoolean("bleachmod.fluxoQa");
    private BenihimeArts() { }

    public static void accept(BenihimeArtS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null) return; double now = ImpactClock.arrival(), began = now - m.age(); var a = ARTS.get(m.id()); int task = m.task();
        if (com.bleachmod.client.kido.SealedArts.accept(mc, m, now) || BenihimeWard.accept(m, now) || BenihimeSeams.accept(mc, m, now)) return; if (a == null) { if (task > BenihimeArtS2C.LASH) return; if (ARTS.size() >= MAX) ARTS.remove(ARTS.keySet().iterator().next()); a = new Art(m, began); ARTS.put(m.id(), a); if (a.nake()) aim(mc, a); else if (!a.lash()) land(mc, a); }
        switch (task) {
            case BenihimeArtS2C.HELD -> { if (!Double.isNaN(a.held)) return; a.held = began; hold(a, m.targets()); if (QA) log("held age=%.2f", now - a.start); }
            case BenihimeArtS2C.FIRE -> { if (!Double.isNaN(a.fire)) return; if (Double.isNaN(a.held)) hold(a, m.targets()); a.fire = began; a.size = Math.max(1, m.size()); var who = mc.level.getEntity(a.owner); var way = (who == null ? a.from : who.position()).subtract(a.to); a.entry = entry(way.x, way.z); a.lit = lights(a.entry); a.parent = parents(a.lit); }
            case BenihimeArtS2C.HIT -> { if (a.lash()) { pulse(mc, a, m, now); return; } a.start = Math.min(a.start, began); a.hits++; // never behind the damage it is doing
                for (int id : m.targets()) if (mc.level.getEntity(id) instanceof LivingEntity b) { a.blows.add(new double[]{now, m.to().x, m.to().y, m.to().z, b.getBbHeight(), b.getBbWidth()}); ImpactClock.struck(b, new Vec3(a.fx, 0, a.fz)); if (QA) log("hit age=%.2f crescent=%.2f body=%.2f", now - a.start, flown(now - a.start, a.reach), m.to().subtract(a.from).multiply(1, 0, 1).dot(new Vec3(a.fx, 0, a.fz))); } }
            case BenihimeArtS2C.BLAST -> { a.blast = now; a.burnt = m.targets().stream().mapToInt(Integer::intValue).toArray(); if (QA) log("blast age=%.2f", now - a.fire); if (mc.player != null) GroundGlyph.mark(GroundGlyph.BURN, a.to, Math.min(4, 1.2 + a.size * .3), 0, 0, a.id);
                for (int k = 0; k < a.burnt.length; k++) if (mc.level.getEntity(a.burnt[k]) instanceof LivingEntity b) { var way = b.position().subtract(a.to).multiply(1, 0, 1); ImpactClock.struck(b, way.lengthSqr() < 1e-3 ? new Vec3(0, 0, 1) : way.normalize()); if (k < 6 && a.size > 4) GroundGlyph.mark(GroundGlyph.BURN, b.position(), 1.3, 0, 0, a.burnt[k]); } }
            case BenihimeArtS2C.END -> { if (Double.isNaN(a.over())) { a.end = now; if (a.nake()) a.reach = Math.min(a.reach, Math.max(0, m.to().distanceTo(a.from))); } }
            default -> { }
        }
    }
    static void log(String text, Object... values) { com.mojang.logging.LogUtils.getLogger().info("FLUXOBENI " + String.format(Locale.ROOT, text, values)); }
    private static void hold(Art a, List<Integer> ids) { a.bodies = ids.stream().mapToInt(Integer::intValue).toArray(); a.freed = new double[ids.size()]; Arrays.fill(a.freed, Double.NaN); a.seen = new double[ids.size()][]; }
    private static boolean own(Art a, Minecraft mc) { return own(a.owner, mc); }
    static boolean own(int owner, Minecraft mc) { return mc.player != null && mc.player.getId() == owner && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson(); }

    /** The plane of the cut: from over the shoulder of the sword to the other hip. For its own user, in first person, it is flatter and opens under the aim. */
    private static void aim(Minecraft mc, Art a) {
        var way = a.to.subtract(a.from); a.reach = way.length(); var who = mc.level.getEntity(a.owner); var f = a.reach < .01 ? who == null ? new Vec3(0, 0, 1) : who.getLookAngle() : way.normalize(); if (a.reach >= BenihimePolicy.SHOT_RANGE - .01) a.reach = BenihimePolicy.SHOT_RANGE; a.fx = f.x; a.fy = f.y; a.fz = f.z;
        double yaw = Math.toRadians(who == null ? Math.toDegrees(Math.atan2(-f.x, f.z)) : who.getYRot()), hand = who instanceof Player p && p.getMainArm() == HumanoidArm.LEFT ? -1 : 1, roll = Math.toRadians(own(a, mc) ? 16 : 52), tilt = Math.toRadians(36);
        var right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)); var up = right.cross(f).normalize(); right = f.cross(up).normalize(); var s = right.scale(Math.cos(roll) * hand).add(up.scale(Math.sin(roll))); var n = s.cross(f); if (n.dot(up) > 0) n = n.scale(-1); var o = f.scale(Math.cos(tilt)).add(n.scale(Math.sin(tilt))); a.s = new double[]{s.x, s.y, s.z}; a.o = new double[]{o.x, o.y, o.z};
    }
    /** How high the net may open, and the ground under each node. */
    private static void land(Minecraft mc, Art a) { var c = a.to.add(0, .5, 0); var hit = mc.level.clip(new ClipContext(c, c.add(0, 9, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)); a.roof = hit.getType() == HitResult.Type.MISS ? 99 : hit.getLocation().y - a.to.y; a.high = hit.getType() == HitResult.Type.MISS ? 5.5 : Mth.clamp(hit.getLocation().y - a.to.y - .5, .8, 5.5); a.tip[0] = a.from.x; a.tip[1] = a.from.y + 1.5; a.tip[2] = a.from.z; }
    /** The ground under the area, block by block: it is asked once, a few blocks per frame while the net is in the air. */
    private static final int CELLS = 23, HALF = CELLS / 2;
    private static void sound(Minecraft mc, Art a, int many) {
        for (int k = 0; k < many && a.sounded < a.ground.length; k++) { int i = a.sounded++, dx = i % CELLS - HALF, dz = i / CELLS - HALF; if (dx * dx + dz * dz > 11.5 * 11.5) { continue; } double x = Math.floor(a.to.x) + dx + .5, z = Math.floor(a.to.z) + dz + .5; var hit = mc.level.clip(new ClipContext(new Vec3(x, a.to.y + 2.2, z), new Vec3(x, a.to.y - 3, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); a.ground[i] = (float) (hit.getType() == HitResult.Type.MISS || hit.isInside() ? a.to.y : hit.getLocation().y); }
    }
    private static double cell(Art a, double x, double z) { int i = (int) (Math.floor(x) - Math.floor(a.to.x)) + HALF, j = (int) (Math.floor(z) - Math.floor(a.to.z)) + HALF; if (i < 0 || j < 0 || i >= CELLS || j >= CELLS) return a.to.y; float y = a.ground[j * CELLS + i]; return Float.isNaN(y) ? a.to.y : y; }
    /** Height of the ground there, and of any step right beside it: a cord lies on the step, not in it. */
    private static double ground(Art a, double x, double z) { return Math.max(Math.max(cell(a, x - .3, z - .3), cell(a, x + .3, z - .3)), Math.max(cell(a, x - .3, z + .3), cell(a, x + .3, z + .3))); }
    private static double ground(Art a, int node, double r) { return ground(a, a.to.x + X[node] * r, a.to.z + Z[node] * r); }
    private static double radius(Art a, double now) { return !Double.isNaN(a.fire) ? a.size : Double.isNaN(a.held) ? BenihimePolicy.NET_RADIUS : BenihimePolicy.netRadius(Math.max(0, now - a.held)); }

    // ---- one frame ----
    static double camX, camY, camZ; private static boolean still; private static int sparks; private static float partial;
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; drawn = 0; if (ARTS.isEmpty() && BenihimeWard.idle() && BenihimeSeams.idle()) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) { clear(); return; }
        long start = System.nanoTime(), drawing = 0; partial = e.getPartialTick(); double now = ImpactClock.now(partial); var cam = e.getCamera().getPosition(); camX = cam.x; camY = cam.y; camZ = cam.z; still = VisualComfort.reducedMotion(); sparks = switch (mc.options.particles().get()) { case ALL -> 3; case DECREASED -> 2; case MINIMAL -> 1; }; quads = 0;
        var eyes = e.getCamera().getBlockPosition(); lit(Math.max(mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, eyes), mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, eyes) * mc.level.getSkyDarken(partial)) / 15);
        ARTS.values().removeIf(a -> !step(mc, a, now)); BenihimeWard.step(now); BenihimeSeams.step(mc, now, e.getCamera(), 1 / e.getProjectionMatrix().m00(), 1 / e.getProjectionMatrix().m11(), partial, still, sparks); double[] eye = BenihimeWard.eye(new BenihimeWard.RenderLevelStageEventView(new Vec3(e.getCamera().getLookVector()), e.getCamera().getLeftVector(), e.getCamera().getUpVector(), 1 / e.getProjectionMatrix().m00(), 1 / e.getProjectionMatrix().m11())); var look = e.getCamera().getLookVector(); var buffers = mc.renderBuffers().bufferSource();
        var model = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        for (int pass = 0; pass < 3; pass++) { // solid, the glass of the shields, light
            begin(pass == 2, look.x(), look.y(), look.z()); int before = quads; if (pass != 1) for (var a : ARTS.values()) { mine = own(a, mc); aiming = mine && a.nake(); if (a.nake()) nake(a, now); else { ink = strips = true; if (a.lash()) lash(a, now); else net(mc, a, now); ink = strips = false; } } aiming = false; if (pass != 1) BenihimeSeams.draw(mc, now); BenihimeWard.draw(mc, now, partial, pass, eye, still, sparks); if (quads == before) { SenkeiSwords.drop(); continue; }
            long from = System.nanoTime(); var type = light ? SenkeiSwords.Types.LIGHT : pass == 1 ? SenkeiSwords.Types.VEIL : SenkeiSwords.Types.BLADE; SenkeiSwords.hand(buffers.getBuffer(type)); buffers.endBatch(type); drawing += System.nanoTime() - from;
        }
        model.popPose(); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); drawn = quads; drawNs = drawing; costNs = System.nanoTime() - start - drawing;
    }
    private static final double[] HELD = new double[6], O = new double[3];
    /** False when nothing of it is left. */
    private static boolean step(Minecraft mc, Art a, double now) {
        double over = a.over(); if (!Double.isNaN(over) && now - over > (a.nake() || a.lash() ? SPLINTER : Double.isNaN(a.blast) ? LOOSE + 4 : BURN + 5)) return false;
        if (a.nake()) {
            if (Double.isNaN(a.end) && flown(now - a.start, a.reach) >= a.reach) a.end = now; return true;
        }
        if (a.lash()) { if (Double.isNaN(over) && now - a.start > PULSES[2] + 6) a.end = now; return true; }
        sound(mc, a, away(a.to.x - camX, a.to.y - camY, a.to.z - camZ) > 40 ? 0 : 40); /* from there nobody tells one step from another */ if (Double.isNaN(over)) { // the last word never came
            if (!Double.isNaN(a.fire) ? now - a.fire > FIRE_TICKS + 6 : !Double.isNaN(a.held) ? now - a.held > BenihimePolicy.NET_TICKS + 4 : now - a.start > FALL + 8) a.end = now;
        }
        if (now - a.start < THROWN && BladeTrail.point(a.owner, HELD)) { System.arraycopy(HELD, 0, a.tip, 0, 6); a.aimed = true; }
        for (int k = 0; k < a.bodies.length; k++) if (Double.isNaN(a.freed[k])) {
            if (mc.level.getEntity(a.bodies[k]) instanceof LivingEntity b && b.isAlive() && Math.hypot(b.getX() - a.to.x, b.getZ() - a.to.z) <= 14 && Math.abs(b.getY() - a.to.y) <= 5) { double[] at = a.seen[k] == null ? a.seen[k] = new double[5] : a.seen[k]; at[0] = Mth.lerp(partial, b.xo, b.getX()); at[1] = Mth.lerp(partial, b.yo, b.getY()); at[2] = Mth.lerp(partial, b.zo, b.getZ()); at[3] = b.getBbWidth(); at[4] = b.getBbHeight(); } else a.freed[k] = now;
        }
        return true;
    }
    private static boolean mine;
    /** In first person the point of the blade is out of the screen: what leaves it is seen from a place on the blade that shows. */
    private static void onBlade(double[] held) { for (int k = 0; k < 3; k++) held[k] = held[3 + k] + (held[k] - held[3 + k]) * .10; }
    private static double away(double x, double y, double z) { return Math.sqrt(x * x + y * y + z * z); }

    // ---- Nake ----
    private static void nake(Art a, double now) {
        double x0 = a.from.x - camX, y0 = a.from.y - camY, z0 = a.from.z - camZ, age = now - a.start, gone = Double.isNaN(a.end) ? -1 : now - a.end, run = flown(age, a.reach), half = SPAN * (aiming ? .85 : 1), away = away(x0 + a.fx * run, y0 + a.fy * run, z0 + a.fz * run); if (away > 80) return;
        double grown = .45 + .55 * smooth((age - .2) / 2), hx = x0 + a.fx * run, hy = y0 + a.fy * run, hz = z0 + a.fz * run, h = half * grown, wave = still ? a.id : now * .7 + a.id, tall = Math.min(SHEET, .6 + run * .9), torn = gone < 0 ? 0 : smooth(gone / 6);
        sheet(hx, hy, hz, a.s, a.o, a.fx, a.fy, a.fz, h, tall, torn, wave, a.id, away); // its front is where it already hurt
        if (gone >= 0 && gone < SPLINTER) { int n = 6 * sparks; for (int i = 0; i < n; i++) { double u = (i + .5) / n * 2 - 1, b = -.60 * u * u, back = tall * .7 * hash(i, a.id); splinter(i + a.id * 7, gone, hx + a.s[0] * h * u + a.o[0] * h * b - a.fx * back, hy + a.s[1] * h * u + a.o[1] * h * b - a.fy * back, hz + a.s[2] * h * u + a.o[2] * h * b - a.fz * back, a.fx * .24 + a.s[0] * u * .14, a.fy * .24 + a.s[1] * u * .14 + .05, a.fz * .24 + a.s[2] * u * .14, .42 * h, away); } }
        if (!aiming && age < 7) sweep(a, age, x0, y0 + .25, z0);
        for (int b = 0; b < a.blows.size() && b < 16; b++) blow(a, a.blows.get(b), b, now);
    }
    /** The cut itself, around the shoulder, in the plane of the sheet: a sector of the same red that opens from high to low behind the sword, torn where it began. */
    private static void sweep(Art a, double age, double x, double y, double z) {
        if (light) return; double head = smooth((age - .2) / 2.6), tail = smooth((age - 2.6) / 4); if (head <= tail + .03) return; int n = 10; double ox = 0, oy = 0, oz = 0, ix = 0, iy = 0, iz = 0; int before = 0;
        for (int j = 0; j <= n; j++) { double u = tail + (head - tail) * j / n, turn = 1.45 - 2.7 * u, c = Math.cos(turn), s = Math.sin(turn), out = 2.05, deep = Math.sin(Math.PI * Math.min(1, .12 + .88 * j / n)) * (j % 2 == 0 ? 1.15 : .62) * (1 - .6 * tail), in = Math.max(.75, out - .12 - deep); double qx = x + (a.fx * c + a.s[0] * s) * out, qy = y + (a.fy * c + a.s[1] * s) * out, qz = z + (a.fz * c + a.s[2] * s) * out, wx = x + (a.fx * c + a.s[0] * s) * in, wy = y + (a.fy * c + a.s[1] * s) * in, wz = z + (a.fz * c + a.s[2] * s) * in; int tint = j % 2 == 0 ? RED : RED_LOW;
            if (j > 0) { vertex(ox, oy, oz, RED_LIT, 255); vertex(qx, qy, qz, RED_LIT, 255); vertex(wx, wy, wz, tint, 255); vertex(ix, iy, iz, before, 255); quads++; } ox = qx; oy = qy; oz = qz; ix = wx; iy = wy; iz = wz; before = tint; }
    }
    /** What the sheet does to a body: short dark red cuts beside it, and shreds that go on with the blow. */
    private static void blow(Art a, double[] at, int k, double now) {
        double t = now - at[0]; if (t > SPLINTER) return; double x = at[1] - camX, y = at[2] + at[4] * .55 - camY, z = at[3] - camZ, away = away(x, y, z), big = Mth.clamp(at[4] / 1.8, .7, 2); if (away > 64) return;
        if (t < 5) { double open = smooth((t + .8) / 1.6), thin = 1 - smooth(t / 5); for (int i = 0; i < 5; i++) { double turn = i * 1.2566 + .5 + k, c = Math.cos(turn), s = Math.sin(turn), in = .30 * big, out = (.75 + .75 * hash(i, k + a.id)) * big * open; // it leaves the middle of the body clear
            for (int j = 0; j < 3; j++) { double r = in + out * j / 2; set(j, x + (a.s[0] * c - a.fx * .25) * r - a.fx * .35, y + (a.s[1] * c + s * .8) * r, z + (a.s[2] * c - a.fz * .25) * r - a.fz * .35, .13 * big * thin * (2 - j) / 2); } cord(3, away, RED, RED); } }
        if (light) { float power = flash("nake" + a.id, Math.max(0, 1 - t / 3)); if (power > .02F) shine(x - a.fx * .4, y, z - a.fz * .4, 1.0 * big, RED_LIT, .45 * power); }
        int n = (k < 6 ? 4 : 2) * sparks; for (int i = 0; i < n; i++) { double turn = hash(i, 11 + k) * 6.283, push = .06 + .16 * hash(i, 12 + k); splinter(i + k * 31, t, x + a.s[0] * Math.cos(turn) * .3, y + Math.sin(turn) * .4 * big, z + a.s[2] * Math.cos(turn) * .3, a.fx * .26 + a.s[0] * Math.cos(turn) * push, a.fy * .2 + Math.sin(turn) * push + .07, a.fz * .26 + a.s[2] * Math.cos(turn) * push, .30 * big, away); }
    }
    /** A curved claw that flies on, slows down, turns and closes. */
    static void splinter(int seed, double t, double x, double y, double z, double vx, double vy, double vz, double size, double away) {
        double life = SPLINTER * (.55 + .45 * hash(seed, 3)); if (t >= life || light && away > 18 || away > FAR && seed % 3 != 0) return; double run = still ? t * .4 : (1 - Math.exp(-.20 * t)) / .20, left = 1 - Math.pow(t / life, 2.2), l = size * (.7 + .8 * hash(seed, 4)) * left, spin = still ? 0 : (hash(seed, 5) - .5) * .5 * t, v = Math.max(.01, Math.sqrt(vx * vx + vy * vy + vz * vz)), dx = vx / v, dy = vy / v, dz = vz / v, c = Math.cos(spin + seed), s = Math.sin(spin + seed);
        double qx = -dz, qz = dx, q = Math.max(.01, Math.hypot(qx, qz)); qx /= q; qz /= q; double ax = dx * c + qx * s * .6, ay = dy * c + s * .8, az = dz * c + qz * s * .6, wx = -dx * s + qx * c * .6, wy = -dy * s + c * .8, wz = -dz * s + qz * c * .6; x += vx * run; y += vy * run - .006 * t * t; z += vz * run;
        for (int j = 0; j < 4; j++) { double u = j / 1.5 - 1, bow = .38 * (1 - u * u); set(j, x + (ax * u + wx * bow) * l, y + (ay * u + wy * bow) * l, z + (az * u + wz * bow) * l, (ink ? .15 : .19) * l * (j == 0 ? .5 : j == 3 ? 0 : 1)); } if (ink) cord(4, away); else if (!light) cord(4, away, RED, RED);
    }

    // ---- Shibari, and Hiasobi over it ----
    private static final double[][] CORD = new double[4][3]; private static final double[] CENTER = new double[3];
    private static void net(Minecraft mc, Art a, double now) {
        double over = a.over(), at = Double.isNaN(over) ? now : Math.min(now, over), loose = Double.isNaN(over) ? 0 : now - over, r = radius(a, at), cx = a.to.x - camX, cy = a.to.y - camY, cz = a.to.z - camZ, far = away(cx, cy, cz), away = Math.max(1, far - r * .8); if (away > 80) return; boolean burst = !Double.isNaN(a.blast);
        CENTER[0] = a.to.x; CENTER[1] = a.to.y; CENTER[2] = a.to.z; double t = at - a.start; boolean falling = Double.isNaN(a.held) && Double.isNaN(a.fire); if (falling) throwing(a, t, loose, away); double lit = Double.isNaN(a.fire) ? -1 : at - a.fire;
        if (loose < LOOSE + 4) field(a, falling, t, at, r, loose, burst, lit, away);
        if (a.bodies.length > 0 && loose < LOOSE + 4) for (int k = 0; k < a.bodies.length; k++) { double[] b = a.seen[k]; if (b == null) continue; boolean inside = hidden(mc, a.bodies[k]); double free = !Double.isNaN(a.freed[k]) ? Math.max(loose, now - a.freed[k]) : loose; if (free > LOOSE) continue; wrap(a, b, k, at - (Double.isNaN(a.held) ? a.fire - 20 : a.held), at, burst ? free * 2 : free, lit, inside); }
        if (lit >= 0 && loose < 5) beads(a, lit, r, burst ? 1 : 1 - smooth(loose / 5), burst, loose, away);
        if (burst) blast(mc, a, now - a.blast, away);
    }
    /** The one who looks from inside only sees the cords from his waist down. */
    private static boolean hidden(Minecraft mc, int id) { return com.bleachmod.client.flow.FluxoQaBootstrap.captive() == id || mc.getCameraEntity() != null && mc.getCameraEntity().getId() == id && mc.options.getCameraType().isFirstPerson(); }

    /** Cords come out of the whole blade and wind around it; then they pull the net after them. */
    private static void throwing(Art a, double t, double loose, double away) {
        double left = 1 - smooth(loose / 4); if (left <= 0) return; if (t < THROWN + 1.5 && a.aimed) { double grow = smooth(t / THROWN) * (1 - smooth((t - THROWN) / 1.5)) * left, gx = a.tip[3], gy = a.tip[4], gz = a.tip[5], dx = a.tip[0] - gx, dy = a.tip[1] - gy, dz = a.tip[2] - gz, l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz)), h = Math.max(.01, Math.hypot(dx, dz)), qx = -dz / h, qz = dx / h, px = -dy * qz / l, py = (dx * qz - dz * qx) / l, pz = dy * qx / l;
            for (int i = 0; i < 3; i++) { for (int j = 0; j < 8; j++) { double u = j / 7.0, turn = i * 2.094 + u * 5 + (still ? 0 : t * .9), w = (.05 + .24 * u) * grow, c = Math.cos(turn) * w, s = Math.sin(turn) * w, k = u * (1 + .25 * grow); set(j, gx + dx * k + qx * c + px * s - camX, gy + dy * k + py * s - camY, gz + dz * k + qz * c + pz * s - camZ, .062 * grow * (1 - .55 * u)); } cord(8, away(a.tip[0] - camX, a.tip[1] - camY, a.tip[2] - camZ)); } }
        if (t > THROWN && t < 13) { double[] tip = BladeTrail.point(a.owner, HELD) ? HELD : a.tip; double gone = smooth((t - 8) / 5), grow = smooth((t - THROWN) / 1.5) * left; for (int i = 0; i < 3; i++) { int n = RIM + (i * 5 + a.id) % 16; place(X[n] * .5, Z[n] * .5, .5, t, a.tip, CENTER, a.high, a.to.y, still, O); for (int j = 0; j < 7; j++) { double u = gone + (1 - gone) * j / 6; set(j, tip[0] + (O[0] - tip[0]) * u - camX, tip[1] + (O[1] - tip[1]) * u + Math.sin(Math.PI * u) * (.5 + i * .3) - camY, tip[2] + (O[2] - tip[2]) * u - camZ, .075 * grow * (1 - gone) * (1.25 - .5 * u)); } cord(7, away); } }
    }
    private static void field(Art a, boolean falling, double t, double at, double r, double loose, boolean burst, double lit, double away) {
        int parts = away < 14 ? 3 : away < 34 ? 2 : 1; double open = falling ? BenihimePolicy.NET_RADIUS * spread(t) : r, fresh = falling ? 0 : Double.isNaN(a.held) ? 0 : Math.exp(-(at - a.held) / 3), width = .078 * (1 + .45 * fresh);
        for (int e = 0; e < EDGES.length; e++) {
            int i = EDGES[e][0], j = EDGES[e][1]; double span = length(i, j) * open, w = width * clamp((span - .10) / .9); boolean rim = i >= RIM && j >= RIM; if (rim) w = Math.max(w, .03 * clamp((open - .8) / 1.5)); if (w < .004 || light && away > 30 || away > FAR && !rim && e % (away > LAST_FAR ? 4 : 2) != 1) continue; // from there a cord is one pixel wide
            double from = 0, to = 1, up = 0; if (loose > 0) { double late = burst ? hash(e, 7) * 1.2 : hash(e, 7) * 4, k = clamp((loose - late) / (burst ? 2.6 : LOOSE - 4)); if (k >= 1) continue; double u = .25 + .5 * hash(e, 8); from = u * k; to = 1 - (1 - u) * k; up = (burst ? 1.6 : .35) * k; w *= 1 - .5 * k; }
            for (int p = 0; p <= parts; p++) {
                double u = from + (to - from) * p / parts, x = X[i] + (X[j] - X[i]) * u, z = Z[i] + (Z[j] - Z[i]) * u; double[] c = O;
                if (falling) place(x, z, R[i] + (R[j] - R[i]) * u, Math.min(FALL, t), a.tip, CENTER, a.high, ground(a, a.to.x + x * r, a.to.z + z * r) + .06, still, c);
                else { c[0] = a.to.x + x * r; c[2] = a.to.z + z * r; c[1] = ground(a, c[0], c[2]) + .06; double lift = 0; if (away < FAR) for (double[] b : a.seen) if (b != null) { double dx = c[0] - b[0], dz = c[2] - b[2], q = dx * dx + dz * dz, reach = 1.5 + b[3]; if (q < reach * reach) lift = Math.max(lift, b[4] * .55 * (1 - Math.sqrt(q) / reach)); } c[1] += lift; }
                set(p, c[0] - camX, c[1] + up - camY, c[2] - camZ, w * (1 + .85 * (2 * u - 1) * (2 * u - 1))); // thicker where the cords meet
            }
            cord(parts + 1, away);
        }
    }
    private static final double[] TALL = {1.10, 1.00, .78, .54, .33, .12, .02}, WIDE = {.12, .66, .70, .84, .74, .80, 1.3};
    /** The net around one body: a hood of crossed cords that starts wide, closes on it, and stays with it while the net shrinks. */
    private static void wrap(Art a, double[] b, int k, double age, double now, double free, double lit, boolean inside) {
        double x = b[0] - camX, y = b[1] - camY, z = b[2] - camZ, away = away(x, y + b[4] / 2, z); if (away > 64) return; if (away > FAR) { if (light || k >= (away > LAST_FAR ? 6 : 12)) return; for (int c = 0; c < 3; c++) { corner(0, 1, c, 3, x, y, z, b, k, 1, 1, smooth(free / LOOSE), .05); corner(1, 3, c + 1, 3, x, y, z, b, k, 1, 1, smooth(free / LOOSE), .05); corner(2, 5, c, 3, x, y, z, b, k, 1, 1, smooth(free / LOOSE), .05); cord(3, away); } return; } boolean plain = away > 22 || a.bodies.length > 8 && away > 12; int columns = plain ? 3 : 4; double tight = smooth(age / 6), wide = 1 + 1.15 * (1 - tight) + (still ? 0 : .035 * Math.sin(now * .55 + k)) + .8 * smooth(free / LOOSE), sink = smooth(free / LOOSE), w = .044 * Mth.clamp(b[4] / 1.8, .7, 1.8) * (1 - sink); if (w <= .002) return;
        for (int level = inside ? 3 : 0; level + 1 < TALL.length; level++) for (int c = 0; c < columns; c++) for (int side = 0; side < 2; side++) { corner(0, level, c, columns, x, y, z, b, k, wide, tight, sink, w); corner(1, level + 1, side == 0 ? c : c + (level % 2 == 0 ? -1 : 1), columns, x, y, z, b, k, wide, tight, sink, w); cord(2, away); }
        for (int level = 3; level < 4; level++) if (!inside) for (int c = 0; c < columns; c++) { corner(0, level, c, columns, x, y, z, b, k, wide, tight, sink, w * .9); corner(1, level, c + 1, columns, x, y, z, b, k, wide, tight, sink, w * .9); cord(2, away); }
    }
    private static void corner(int i, int level, int c, int columns, double x, double y, double z, double[] b, int k, double wide, double tight, double sink, double w) { double turn = (c + (level % 2) * .5) * 2 * Math.PI / columns + k * .8 + level * .12, d = WIDE[level] * b[3] * wide * (level == 0 ? 1 : 1 + .10 * (hash(level * 7 + c, k) - .5)); set(i, x + Math.cos(turn) * d, y + b[4] * TALL[level] * (1 - .55 * sink) + .5 * (1 - tight) * TALL[level], z + Math.sin(turn) * d, w * (level == 0 ? .8 : 1)); }

    /** From which knot the ball of each one comes: its neighbor that was lit first. */
    private static int[] parents(double[] lit) { int[] from = new int[NODES]; Arrays.fill(from, -1); for (int[] e : EDGES) for (int k = 0; k < 2; k++) { int i = e[k], j = e[1 - k]; if (lit[j] < lit[i] && (from[i] < 0 || lit[j] < lit[from[i]])) from[i] = j; } return from; }
    /** Black balls with fire inside leave the point one behind the other and run along the strips, each to its own knot. */
    private static void beads(Art a, double t, double r, double left, boolean burst, double gone, double away) {
        if (burst && gone > 1) return; double[] n = {a.to.x + X[a.entry] * r, ground(a, a.entry, r) + .12, a.to.z + Z[a.entry] * r}; double run = smooth((t - FUSE + .8) / (FIRST - FUSE + .8)), tail = smooth((t - FIRST - 1) / 3); double[] tip = BladeTrail.point(a.owner, HELD) ? HELD : null;
        if (tip != null && mine) onBlade(HELD);
        if (tip != null && run > 0 && tail < 1) { for (int j = 0; j < 9; j++) { double u = tail + (Math.max(tail, run) - tail) * j / 8; set(j, tip[0] + (n[0] - tip[0]) * u - camX, tip[1] + (n[1] - tip[1]) * (1 - (1 - u) * (1 - u)) - camY, tip[2] + (n[2] - tip[2]) * u - camZ, .085 * left * (1.2 - .4 * j / 8)); } cord(9, away); if (run < 1) bead(P[32], P[33], P[34], .26, .6, away); }
        int every = r < 2.2 ? 4 : r < 4.5 ? 2 : 1; double size = Mth.clamp(.15 + r * .028, .20, .42) * left; for (int i = 0; i < NODES; i++) { if (i != a.entry && (i % every != 0 || away > FAR && i % (away > LAST_FAR ? 5 : 3) != 0)) continue; int home = a.parent[i]; double since = t - a.lit[i], left0 = home < 0 ? a.lit[i] : a.lit[home]; if (t <= left0) continue; double on = home < 0 || still ? since > 0 ? 1 : 0 : smooth((t - left0) / Math.max(.6, a.lit[i] - left0)); if (on <= 0) continue; double px = X[i], pz = Z[i]; if (on < 1) { px = X[home] + (px - X[home]) * on; pz = Z[home] + (pz - Z[home]) * on; } since = Math.max(0, since); double pop = still || on < 1 ? 1 : 1 + .16 * Math.sin(Math.PI * clamp(since / 2.2)), heat = clamp(since / Math.max(1, FIRE_TICKS - a.lit[i])), x = a.to.x + px * r - camX, y = ground(a, a.to.x + px * r, a.to.z + pz * r) + .10 + size - camY, z = a.to.z + pz * r - camZ; bead(x, y, z, size * pop, heat, away); }
        for (int k = 0; k < a.bodies.length && k < 16 && away < FAR; k++) { double[] b = a.seen[k]; if (b == null || !Double.isNaN(a.freed[k])) continue; for (int i = 0; i < 3; i++) { double since = t - LAST + 3.4 - i * 1.3; if (since <= 0) continue; double turn = i * 2.1 + k, d = b[3] * .85; bead(b[0] + Math.cos(turn) * d - camX, b[1] + b[4] * (.22 + .27 * i) - camY, b[2] + Math.sin(turn) * d - camZ, .17 * left * smooth(since), clamp(since / 3), away); } }
    }

    // ---- Hiasobi alone ----
    /** Ticks of its three blows, and how far along the thread each bead waits for its own. */
    private static final double[] PULSES = {8, 18, 28}, ALONG = {.34, .64, .94};
    private static void pulse(Minecraft mc, Art a, BenihimeArtS2C m, double now) {
        int k = m.age() <= 10 ? 0 : m.age() <= 20 ? 1 : 2; thread(a, now, ALONG[k]); var seen = new ArrayList<double[]>(); for (int id : m.targets()) if (mc.level.getEntity(id) instanceof LivingEntity b) { if (seen.size() < 12) seen.add(new double[]{b.getX(), b.getY(), b.getZ(), b.getBbHeight(), b.getBbWidth()}); ImpactClock.struck(b, new Vec3(a.to.x - a.from.x, 0, a.to.z - a.from.z).normalize()); }
        a.pulses[k] = now; a.places[k] = new double[]{O[0], O[1], O[2]}; a.cut[k] = seen; if (QA) log("lash %d age=%.2f hurt=%d", k, now - a.start, m.targets().size());
    }
    /** A place on the thread, into O: it whips from side to side, never farther than it cuts. */
    private static void thread(Art a, double now, double u) {
        double t = now - a.start, dx = a.to.x - a.tip[0], dy = a.to.y - a.tip[1], dz = a.to.z - a.tip[2], l = Math.max(.1, Math.hypot(dx, dz)), room = Math.min(1, l / 6), side = Math.sin(Math.PI * Math.min(1, u * 1.04)) * Math.sin(u * 8.5 - (still ? 0 : t * .42)) * 1.35 * room, up = Math.sin(Math.PI * u) * (.35 + .45 * Math.sin(u * 6 - (still ? 0 : t * .3) + 1)) * room; O[0] = a.tip[0] + dx * u - dz / l * side; O[1] = a.tip[1] + dy * u + up; O[2] = a.tip[2] + dz * u + dx / l * side;
    }
    private static void lash(Art a, double now) {
        double t = now - a.start, over = Double.isNaN(a.end) ? -1 : now - a.end; boolean whole = t > PULSES[2] - 1.5; double cx = a.from.x - camX, cz = a.from.z - camZ, ex = a.to.x - camX, ez = a.to.z - camZ, lx = ex - cx, lz = ez - cz, k = clamp(-(cx * lx + cz * lz) / Math.max(.01, lx * lx + lz * lz)), away = Math.max(1, away(cx + lx * k, a.from.y - camY, cz + lz * k)); if (away > 64) return;
        if (over < 0 && BladeTrail.point(a.owner, HELD)) { if (mine) onBlade(HELD); System.arraycopy(HELD, 0, a.tip, 0, 3); a.aimed = true; } else if (!a.aimed) { a.tip[0] = a.from.x; a.tip[1] = a.from.y; a.tip[2] = a.from.z; }
        double head = smooth((t - .5) / 6.5), back = whole ? smooth((t - PULSES[2] - 1) / 6) : over >= 0 ? smooth(over / 5) : 0, end = head * (1 - back); double shown = over >= 0 && !whole ? a.end : now;
        if (end > .02) { int n = away > FAR ? 8 : away > 30 ? 12 : 22; for (int j = 0; j < n; j++) { double u = end * j / (n - 1.0); thread(a, shown, u); set(j, O[0] - camX, O[1] - camY, O[2] - camZ, .092 * (1.15 - .60 * j / (n - 1.0)) * (over >= 0 && !whole ? 1 - back : 1)); } cord(n, away); }
        for (int i = 0; i < 3; i++) {
            if (!Double.isNaN(a.pulses[i])) { bang(a, i, now - a.pulses[i], away); continue; } if (over >= 0) continue; double on = ALONG[i] * smooth(t / (PULSES[i] - 1.5)); on = Math.min(on, head); if (on <= .02) continue; double heat = clamp(t / PULSES[i]); thread(a, now, on); double x = O[0] - camX, y = O[1] - camY, z = O[2] - camZ, r = .28 + .10 * heat; bead(x, y, z, r, heat, away);
        }
    }
    /** One bead: it bursts where it is, and fire jumps from it along a cord to each one it cut. Always smaller than the blast of the net. */
    private static void bang(Art a, int i, double t, double away) {
        if (t > SPLINTER) return; double[] p = a.places[i]; double x = p[0] - camX, y = p[1] - camY, z = p[2] - camZ; var cut = a.cut[i]; if (light) { float power = flash("hiasobi" + a.id + "." + i, Math.max(0, 1 - t / 3)); if (power > .02F) { shine(x, y, z, .9, FIRE, .5 * power); for (double[] b : cut) shine(b[0] - camX, b[1] + b[3] * .5 - camY, b[2] - camZ, 1.1, FIRE, .5 * power); } }
        puff(x, y, z, cut.isEmpty() ? 1.1 : .9, t, i * 9 + a.id, away);
        for (int k = 0; k < Math.min(cut.size(), away > FAR ? 4 : 12); k++) { double[] b = cut.get(k); double bx = b[0] - camX, by = b[1] - camY, bz = b[2] - camZ, tall = Mth.clamp(b[3] / 1.8, .7, 2); if (t < 5) { double thin = .045 * (1 - smooth(t / 5)); for (int j = 0; j < 5; j++) { double u = j / 4.0; set(j, x + (bx - x) * u, y + (by + b[3] * .55 - y) * u + Math.sin(Math.PI * u) * .35, z + (bz - z) * u, thin); } cord(5, away, FIRE, PALE); }
            double d = Math.max(.5, Math.hypot(bx, bz)), s = t / 11; if (s < 1) { double behind = b[4] * .5 + .35; tongue(bx + bx / d * behind, by, bz + bz / d * behind, 2.6 * tall, .66 * tall, s, k + i * 5, t, away); if (k < 5 && away < FAR) for (int q = 0; q < 3; q++) { double turn = q * 2.094 + k + i, dx = Math.cos(turn), dz = Math.sin(turn), front = -(dx * bx + dz * bz) / d; tongue(bx + dx * (b[4] + .15), by, bz + dz * (b[4] + .15), tall * (1.15 - .55 * Math.max(0, front)), .25 * tall, Math.min(1, s * 1.2), q + k * 3, t, away); } }
            if (k < 6) for (int q = 0; q < 2 * sparks; q++) { double turn = hash(q, k + 81) * 6.283, push = .06 + .10 * hash(q, k + 82); splinter(q + k * 11 + i * 5, t, bx, by + b[3] * .6, bz, Math.cos(turn) * push, .12 + .10 * hash(q, 83), Math.sin(turn) * push, .20 * tall, away); } }
    }
    private static void puff(double x, double y, double z, double big, double t, int seed, double away) {
        if (t < 6) { double open = smooth((t + 1) / 2.5), thin = 1 - smooth(t / 6); face(x, y, z); for (int i = 0; i < 7; i++) { double turn = i * .8976 + seed, c = Math.cos(turn), s = Math.sin(turn), in = .10 * big, out = (.55 + .45 * hash(i, seed)) * big * open; double[] side = CrimsonThread.side(c, s); for (int j = 0; j < 3; j++) { double r = in + out * j / 2; set(j, x + side[0] * r, y + side[1] * r, z + side[2] * r, .10 * big * thin * (2 - j) / 2); } cord(3, away, FIRE, PALE); } }
        for (int i = 0; i < 2 * sparks; i++) { double turn = hash(i, seed + 5) * 6.283; splinter(i + seed, t, x, y, z, Math.cos(turn) * .10, .10 * hash(i, seed + 6), Math.sin(turn) * .10, .18 * big, away); }
    }

    /** Fire where every knot was, a pillar in the middle and one behind each body, so nobody disappears inside. All of it inside the area that hurts. */
    private static void blast(Minecraft mc, Art a, double t, double away) {
        double size = a.size, big = Mth.clamp(.62 + size * .05, .65, 1.1), cx = a.to.x - camX, cy = a.to.y - camY, cz = a.to.z - camZ;
        if (light && away > FAR) { flash("hiasobi" + a.id, 0); return; } if (light) { float power = flash("hiasobi" + a.id, Math.max(0, 1 - t / 4)); if (power > .02F) { shine(cx, cy + 1.2, cz, 2 + size * .55, FIRE, .60 * power); for (int k = 0; k < a.bodies.length && k < 8; k++) if (a.seen[k] != null) shine(a.seen[k][0] - camX, a.seen[k][1] + 1 - camY, a.seen[k][2] - camZ, 1.9, FIRE, .5 * power); } }
        if (t < 7) { double ring = size * (.72 + .28 * smooth((t + .4) / 1.4)), w = .20 * big * (1 - smooth(t / 7)); int n = 9; for (int q = 0; q < 4; q++) { for (int j = 0; j < n; j++) { double turn = (q + j / (n - 1.0)) * Math.PI / 2; set(j, cx + Math.cos(turn) * ring, ground(a, cx + camX + Math.cos(turn) * ring, cz + camZ + Math.sin(turn) * ring) + .18 - camY, cz + Math.sin(turn) * ring, w); } cord(n, away, FIRE, PALE); } }
        int every = size < 2.2 ? 5 : size < 4.5 ? 3 : sparks == 3 ? 1 : 2; if (away > LAST_FAR) every *= 5; else if (away > FAR) every *= 3; else if (away > 30) every *= 2; for (int i = 0; i < NODES; i += every) { double s = (t - 1.6 * hash(i, 41)) / (8 + 6 * hash(i, 42)); if (s <= 0 || s >= 1) continue; tongue(a.to.x + X[i] * size * .94 - camX, ground(a, i, size * .94) - camY, a.to.z + Z[i] * size * .94 - camZ, big * (1.1 + 1.3 * hash(i, 43)), .36 * big, s, i, t, away); }
        double p = (t + .3) / 15; if (p < 1) { pillar(cx, cy, cz, Math.min(a.roof, 9 * big), 1.65 * big * Math.min(1, .3 + .7 * a.roof / (9 * big)), p, t, 5, away); }
        for (int k = 0, shown = 0; k < a.bodies.length && shown < (away > FAR ? 3 : 16); k++) { double[] b = a.seen[k]; if (b == null) continue; boolean hurt = false; for (int id : a.burnt) hurt |= id == a.bodies[k]; if (!hurt) continue; shown++; double x = b[0] - camX, y = b[1] - camY, z = b[2] - camZ, d = Math.max(.5, Math.hypot(x, z)), tall = Mth.clamp(b[4] / 1.8, .7, 2), s = (t - .3 * hash(k, 44)) / (12 + 3 * hash(k, 45)); if (s <= 0 || s >= 1) continue; double back = b[3] * .5 + .55;
            pillar(x + x / d * back, y, z + z / d * back, Math.min(a.roof, 4.6 * tall), tall * Math.min(1, .3 + .7 * a.roof / (4.6 * tall)), s, t, k + 20, away); for (int i = 0; i < (shown > 8 ? 0 : 4); i++) { double turn = i * 1.571 + k, dx = Math.cos(turn), dz = Math.sin(turn), front = -(dx * x + dz * z) / d; tongue(x + dx * (b[3] + .35), y, z + dz * (b[3] + .35), tall * (1.5 - .75 * Math.max(0, front)), .30 * tall, Math.min(1, s * 1.25), i + k * 5, t, away); } }
        int n = 7 * sparks; for (int i = 0; i < n; i++) { double turn = hash(i, 51) * 6.283, d = Math.sqrt(hash(i, 52)) * size * .8, push = .05 + .10 * hash(i, 53); splinter(i + 700 + a.id, t, cx + Math.cos(turn) * d, cy + .4, cz + Math.sin(turn) * d, Math.cos(turn) * push, .20 + .22 * hash(i, 54), Math.sin(turn) * push, .30 * big, away); }
    }
    private static double rise(double s) { return smooth(s * 6 + .25) * (1 - Math.pow(s, 2.4)); }
    private static void tongue(double x, double y, double z, double tall, double wide, double s, int seed, double t, double away) { if (s >= 1) return; flame(x, y + (s > .55 ? (s - .55) * 1.4 * tall : 0), z, tall * rise(s), wide * (1 - .55 * s * s) * (.25 + .75 * smooth(s * 7)), (hash(seed, 46) - .5) * .5, (hash(seed, 47) - .5) * .5, still ? seed : seed + t * .7, away); }
    /** A tall flame with two smaller ones at its foot, and dark smoke over them. */
    private static void pillar(double x, double y, double z, double tall, double wide, double s, double t, int seed, double away) {
        tongue(x, y, z, tall, wide, s, seed, t, away); double l = Math.max(.5, Math.hypot(x, z)); for (int k = -1; k <= 1; k += 2) tongue(x - z / l * wide * .85 * k, y, z + x / l * wide * .85 * k, tall * (.52 + .1 * k), wide * .62, Math.min(1, s * 1.15), seed + 2 + k, t, away);
        if (light || sparks == 1 || away > 40) return; for (int i = 0; i < sparks + 2; i++) { double q = (s * 1.5 - .10 * i); if (q <= .30 || q >= 1) continue; double turn = hash(seed, i) * 6.283, px = x + Math.cos(turn) * wide * (.4 + .6 * q), pz = z + Math.sin(turn) * wide * (.4 + .6 * q), py = y + tall * (.55 + .75 * q) * (.6 + .4 * hash(i, seed)), r = wide * .42 * smooth((q - .30) * 5) * (1 - q * q) * room(px, py, pz); int c = SenkeiSwords.mix(DEEP, 0x3A0812, (q - .3) / .7); face(px, py, pz); solid(px, py, pz, r * 1.14, .25, DARK, .10, turn); solid(px, py, pz, r, 0, c, .10, turn); }
    }

    /** Flashes go through the budget of the player; a rehearsal does not take a place in it. */
    static float flash(String key, double raw) { return rehearsing ? (float) raw : FlashBudget.level(key, (float) raw); }
    private static boolean rehearsing; private static int turn; private static final Art[] DUMMY = new Art[3];
    /** Java only optimizes what already ran, and the first art of a session must cost the same as the tenth: for five seconds after joining, every part of them is computed a few times per tick and thrown away. */
    public static void rehearse() {
        var mc = Minecraft.getInstance(); if (!ARTS.isEmpty() || !BenihimeWard.idle() || !BenihimeSeams.idle() || mc.player == null) return; long until = System.nanoTime() + 3_000_000; camX = camY = camZ = 0; sparks = 3; rehearsing = true;
        if (DUMMY[0] == null) {
            var net = DUMMY[0] = new Art(new BenihimeArtS2C(1, -1, BenihimeArtS2C.NET, 0, Vec3.ZERO, new Vec3(0, -1, 9), 10, List.of()), 0); hold(net, List.of(-2, -3)); net.seen[0] = new double[]{1, -1, 9, .6, 1.95}; net.seen[1] = new double[]{-3, -1, 7, .6, 1.95}; net.burnt = new int[]{-2, -3}; net.entry = RIM; net.lit = lights(RIM); net.parent = parents(net.lit); net.tip[1] = net.tip[4] = 1; net.tip[2] = 1; net.aimed = true;
            var cut = DUMMY[1] = new Art(new BenihimeArtS2C(2, -1, BenihimeArtS2C.NAKE, 0, new Vec3(0, 0, 2), new Vec3(0, 0, 16), 0, List.of()), 0); aim(mc, cut); cut.blows.add(new double[]{0, 0, -1, 6, 1.95, .6});
            var fire = DUMMY[2] = new Art(new BenihimeArtS2C(3, -1, BenihimeArtS2C.LASH, 0, new Vec3(0, 0, 1), new Vec3(0, 0, 15), 0, List.of()), 0); for (int k = 0; k < 2; k++) { fire.pulses[k] = 0; fire.places[k] = new double[]{0, 0, 5}; fire.cut[k] = List.of(new double[]{1, -1, 6, 1.95, .6}); }
        }
        var net = DUMMY[0]; while (System.nanoTime() < until) {
            int k = turn++; begin(k % 2 == 1, 0, 0, 1); ink = strips = k / 2 % 8 < 3; double t = k / 2 % 20; aiming = k % 8 == 7; switch (k / 2 % 8) {
                case 0 -> { net.held = net.fire = net.blast = Double.NaN; net(mc, net, t); }
                case 1 -> { net.held = 0; net.fire = net.blast = Double.NaN; net(mc, net, t * 4); }
                case 2 -> { net.held = -30; net.fire = 0; net.size = 7; net.blast = k % 3 == 0 ? 16 : Double.NaN; net(mc, net, k % 3 == 0 ? 16 + t * .8 : Math.min(15.9, t)); }
                case 3 -> { DUMMY[1].end = k % 3 == 0 ? 0 : Double.NaN; nake(DUMMY[1], t * .5); lash(DUMMY[2], t); }
                case 4 -> BenihimeWard.rehearse(t * .8);
                default -> BenihimeSeams.rehearse(mc, k / 2, t);
            } SenkeiSwords.drop();
        }
        light = aiming = rehearsing = ink = strips = false; quads = 0;
    }
    private static void clear() { ARTS.clear(); BenihimeWard.clear(); BenihimeSeams.clear(); com.bleachmod.client.kido.SealedArts.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e) { if (e.getLevel().isClientSide()) clear(); }
}
