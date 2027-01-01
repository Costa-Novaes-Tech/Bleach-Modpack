package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.BladeTrail;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.*;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.visual.RyujinReleasePose;
import com.bleachmod.common.visual.RyujinWallPath;
import com.bleachmod.init.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.*;
import static com.bleachmod.client.kido.FlameMaterial.*;
import static com.bleachmod.common.visual.RyujinReleasePose.*;
import static com.bleachmod.common.visual.TaimatsuPath.*;

/**
 * The Shikai of Ryujin Jakka in the hand: one old, heavy flame that swallows the blade and bends away from where it goes, hot air over its owner, and steps that stay burnt on the ground.
 * And its release (ep. 55, 73 to 130 s): the sword becomes a bar of light with two pale wings; all of it goes out at once; then strips leave it and the fire stands up behind him, higher than a house is wide, while the sky turns to copper.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FlameBlade {
    /** Ticks after it opens until nothing of the release is left. */ private static final double TAIL = 34;
    private static final class Owner { double opened = -1e9, began = -1e9; boolean holds, opening, smoked = true; boolean fumed; double[][] wall; double alight; final double[] tip = new double[3], guard = new double[3], drag = new double[3], was = new double[3]; double seen = -1e9; double stepX = 1e9, stepZ, stoodX = 1e9, stoodZ; int stood, sounded; FlameAir.Mark under; FlameSound.Roar hum; }
    private static final Map<Integer, Owner> ALL = new HashMap<>(); private static final double[] AT = new double[6]; private static final double[][] W = new double[40][4];
    private FlameBlade() { }
    /** What the blade went through just now, from guard to point, as {@link BladeTrail} keeps it: in the world, newest first. */ private static final class Sweep { final double[][] at = new double[40][8]; double life, when = -1e9; } private static final Map<Integer, Sweep> SWEEPS = new HashMap<>();
    /** In the Shikai the trail of a blow is this fire, and not the one every blade has. */ public static boolean burns(int owner) { var o = ALL.get(owner); return o != null && o.holds && !FlameMaterial.plain(); }
    public static void sweep(int owner, double[][] even, double life, Matrix4f out, double x, double y, double z) {
        var s = SWEEPS.computeIfAbsent(owner, k -> new Sweep()); s.life = life; s.when = ImpactClock.now(Minecraft.getInstance().getFrameTime()); var v = new Vector3f(); for (int i = 0; i < 40; i++) { System.arraycopy(even[i], 0, s.at[i], 0, 8); if (out != null) for (int k = 0; k < 6; k += 3) { out.transformPosition(v.set((float) even[i][k], (float) even[i][k + 1], (float) even[i][k + 2])); s.at[i][k] = v.x + x; s.at[i][k + 1] = v.y + y; s.at[i][k + 2] = v.z + z; } }
    }
    /** A scythe of fire where the blade passed: almost white at its point and where it is now, red and torn where it was. */
    private static void scythe(Sweep s, int id, Vec3 cam) {
        double[][] p = s.at; int n = 40; double from = p[0][7]; for (int i = 0; i < n; i++) { double a = clamp(p[i][6] / s.life), dx = p[i][3] - p[i][0], dy = p[i][4] - p[i][1], dz = p[i][5] - p[i][2], len = Math.sqrt(dx * dx + dy * dy + dz * dz), low = .22 + .48 * a, high = 1.06 + .10 * (1 - a), half = (high - low) / 2, mid = (high + low) / 2, tip = Math.min(1, i / 2.5 + .25) * (1 - smooth((i - n * .7) / (n * .3)) * .9);
            for (int j = 0; j < 5; j++) { double v = (j - 2) / 2.0, teeth = .20 * (.4 + a), q = mid + v * (half * tip + teeth * 1.05 / Math.max(.3, len)); int k = i * 5 + j; at(k, p[i][0] + dx * q, p[i][1] + dy * q + .35 * a * a, p[i][2] + dz * q); U[k] = (float) ((from - p[i][7]) * 1.7); V[k] = (float) (v * (half * tip * len + teeth * 1.05) * 1.7); look(k).set((1 - a) * (.25 + .85 * smooth((v + .5) / 1.2)), .75 - .45 * a, 0, 0, smooth((a - .40) / .60) * .98, half * tip * len * 1.7, teeth * 1.7); } }
        sheet(n, 5, BAND, 170 + id % 11, Double.NaN, 0);
        for (int i = 0; i < n; i++) { double a = clamp(p[i][6] / s.life), u = i / (n - 1.0); W[i][0] = p[i][3]; W[i][1] = p[i][4] + .45 * a * a; W[i][2] = p[i][5]; W[i][3] = .15 * Math.pow(Math.sin(Math.PI * Math.min(1, u * .97 + .03)), .5) * (1 - .8 * a) + .002; } FlameBody.flame(0, 0, 0, W, n, cam, 0, 2.6, 1.3, .8, .9, smooth((p[0][6] / s.life - .3) / .7) * .95, .24, 176 + id % 11); // seen from its edge a flat cut would be a line: its point burns to every side
    }
    static void clear() { ALL.values().forEach(o -> { if (o.hum != null) o.hum.wanted = 0; }); ALL.clear(); SWEEPS.clear(); hand = null; }
    static boolean any() { return !ALL.isEmpty(); }
    static Set<Integer> all() { return ALL.keySet(); }
    /** How much this body stands before the wall of its own release. */ static double stands(int id, double now) { var o = ALL.get(id); double t = o == null ? 99 : now - o.opened; return t < 0 || t > TAIL ? 0 : smooth((t - .5) / 3) * (1 - smooth((t - 20) / 12)); } // for as long as the wall stands behind him
    private static boolean holds(AbstractClientPlayer p) { return p.isAlive() && !p.isSpectator() && p.getMainHandItem().is(ModItems.RYUJIN_JAKKA.get()) && !SheathedWeapon.is(p.getMainHandItem()) && PlayerCapability.get(p).map(d -> "ryujin_jakka".equals(d.getCharacter().getZanpakutoIdentity()) && Reference.FORM_SHIKAI.equals(d.getCharacter().getActiveForm())).orElse(false); }

    /** The light of its own fire on the sword: it is never dark in the hand that holds it. */ public static int light(LivingEntity who, ItemStack stack, int light) { return who instanceof AbstractClientPlayer p && stack == p.getMainHandItem() && alight(p.getId()) ? net.minecraft.client.renderer.LightTexture.pack(Math.max(13, net.minecraft.client.renderer.LightTexture.block(light)), net.minecraft.client.renderer.LightTexture.sky(light)) : light; }
    /** This sword is out and burning in its Shikai. */ public static boolean alight(int owner) { var o = ALL.get(owner); return o != null && o.holds && !o.opening; }
    /** Ticks since this sword began to open, while anything of it is still seen, or -1. */ public static double releasing(int owner, double now) { var o = ALL.get(owner); return o != null && (o.opening || now - o.opened < 32) ? now - o.began : -1; }
    /** Where a blow of the Shikai landed the ground stays burnt. False when that sword is in another form. */
    public static boolean brands(int owner, Vec3 at) { var o = ALL.get(owner); if (o == null || !o.holds) return false; FlameAir.mark(at.x, at.y, at.z, .95, 0, ImpactClock.ticks(), 40, 90); return true; }
    static void tick(Minecraft mc, double now) {
        for (var p : mc.level.players()) {
            double r = ZanpakutoReleaseAnimation.flame(p, 0); boolean on = holds(p); if (r < 0 && !on && !ALL.containsKey(p.getId()) || p.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 96 * 96) continue; var o = ALL.computeIfAbsent(p.getId(), k -> new Owner()); double x = p.getX(), y = p.getY(), z = p.getZ();
            if (o.opening && r < 0 && o.sounded == 1) { o.sounded = 2; mc.getSoundManager().stop(SoundEvents.BEACON_ACTIVATE.getLocation(), SoundSource.PLAYERS); } o.opening = r >= 0; // it may be cut short
            if (r >= 0) { if (now - o.began > RyujinReleasePose.LASTS + 4) { o.began = now - r; o.sounded = 0; } release(mc, p, o, r, now); }
            o.holds = on; boolean out = r >= 0 && r < OPENS; o.alight += Mth.clamp((on && !out ? 1 : 0) - o.alight, -.25, out ? -1 : .34); if (out) o.alight = 0; double open = now - o.opened;
            if (open >= 25 && !o.smoked) { o.smoked = true; if (open < TAIL) FlameEmbers.smoke(x, y, z, 2.6, 5.5, 18, now); } if (open >= 27 && o.wall != null && !o.fumed) { o.fumed = true; if (open < TAIL) for (int k = -1; k < 2; k++) { var at = column(o.wall, k * 42); FlameEmbers.smoke(at[0], at[1] + 1, at[2], 3.2, Math.min(6, at[3] * .7), 10, now); } } if (open < TAIL) { FlameAir.burn(mc, x, y + 1, z, .96 * (1 - smooth((open - 16) / 18)), .50 * (1 - smooth((open - 10) / 18)), 14, 60, 1 / 6.0); FlameAir.heat(x, y, z, 3.2); }
            if (!on || out) { if (o.hum != null) { o.hum.wanted = 0; o.hum = null; } continue; }
            if (FlameArts.eyes(mc) != p.getId() && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z) < 11 * 11) FlameAir.heat(x, y, z, 1.15); // the air over him trembles, for who is near
            if (o.hum == null) o.hum = FlameSound.roar(mc, FlameSound.FIRE, .92F, .08F, x, y + 1, z); o.hum.move(x, y + 1, z); o.hum.wanted = .16F;
            if (!p.onGround()) continue; // the ground keeps his steps, and dries under him when he stands
            if (Math.hypot(x - o.stepX, z - o.stepZ) > 1.15) { FlameAir.mark(x + (chance(now) - .5) * .3, y, z + (chance(now + 3) - .5) * .3, .52 + .2 * chance(now + 5), 0, now, 34, 80); o.stepX = x; o.stepZ = z; }
            if (Math.hypot(x - o.stoodX, z - o.stoodZ) > .6) { o.stoodX = x; o.stoodZ = z; o.stood = 0; o.under = null; } else if (++o.stood == 14) o.under = FlameAir.mark(x, y, z, .7, 0, now, 60, 120); if (o.under != null) { o.under.fed = now; o.under.radius = Math.min(1.35, o.under.radius + .02); }
        }
        ALL.entrySet().removeIf(e -> { var who = mc.level.getEntity(e.getKey()); var o = e.getValue(); boolean gone = who == null || !(who instanceof AbstractClientPlayer p) || !p.isAlive() || !o.holds && o.alight <= 0 && now - o.opened > TAIL && ZanpakutoReleaseAnimation.flame(p, 0) < 0; if (gone && o.hum != null) o.hum.wanted = 0; return gone; });
    }
    /** What is heard: a rising breath, nothing at all, and then the whole of it. */
    private static void release(Minecraft mc, AbstractClientPlayer p, Owner o, double r, double now) {
        double x = p.getX(), y = p.getY() + 1, z = p.getZ(); if (o.sounded == 0) { o.sounded = 1; FlameSound.play(mc, SoundEvents.BEACON_ACTIVATE, x, y, z, .9F, .62F); FlameSound.play(mc, SoundEvents.FIRECHARGE_USE, x, y, z, .35F, 1.5F); }
        if (o.sounded == 1 && r >= OPENS) { o.sounded = 2; o.opened = o.began + OPENS; o.smoked = o.fumed = false; raise(mc, p, o); mc.getSoundManager().stop(SoundEvents.BEACON_ACTIVATE.getLocation(), SoundSource.PLAYERS); FlameSound.play(mc, SoundEvents.GENERIC_EXPLODE, x, y, z, 1.5F, .60F); FlameSound.play(mc, SoundEvents.FIRECHARGE_USE, x, y, z, 1.4F, .55F); FlameSound.play(mc, SoundEvents.ENDER_DRAGON_FLAP, x, y, z, 1.2F, .50F); var m = FlameAir.mark(x, y - 1, z, 3.6, .5, now, 110, 200); m.fed = now + 14; }
        else if (o.sounded == 1 && r >= OUT - .6) mc.getSoundManager().stop(SoundEvents.BEACON_ACTIVATE.getLocation(), SoundSource.PLAYERS);
    }

    // ---- one frame, in the world ----
    static void draw(Minecraft mc, double now, float partial, Vec3 cam) {
        for (var e : ALL.entrySet()) {
            if (!(mc.level.getEntity(e.getKey()) instanceof AbstractClientPlayer p)) continue; var o = e.getValue(); double r = o.opening ? now - o.began : -1, open = now - o.opened, x = Mth.lerp(partial, p.xo, p.getX()), y = Mth.lerp(partial, p.yo, p.getY()), z = Mth.lerp(partial, p.zo, p.getZ()), yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)); boolean own = FlameArts.eyes(mc) == e.getKey();
            if (open < TAIL) rise(x, y, z, yaw, open, cam, own, o); if (p.isInvisible()) continue; if (o.alight > .5 && p.onGround()) feet(x, y, z, now, cam, o);
            if (BladeTrail.point(e.getKey(), AT)) { System.arraycopy(AT, 0, o.tip, 0, 3); System.arraycopy(AT, 3, o.guard, 0, 3); o.seen = now; } else if (now - o.seen > 3 || own) { o.tip[0] = x - Math.sin(yaw) * 1.1; o.tip[1] = y + 1.4; o.tip[2] = z + Math.cos(yaw) * 1.1; o.guard[0] = x - Math.sin(yaw) * .5; o.guard[1] = y + 1.1; o.guard[2] = z + Math.cos(yaw) * .5; }
            drag(o, now, .0); double near = own && RyujinSolarShader.shaderPackActive() ? .28 : 1, lit = light(r, o.alight, now) * near; // with a pack the hand is in the picture, right by these lamps: whole, they would burn it white double mx = (o.tip[0] + o.guard[0]) / 2, my = (o.tip[1] + o.guard[1]) / 2, mz = (o.tip[2] + o.guard[2]) / 2; if (lit > .01) { double night = 1 - SealedArts.light(mc, mx, my, mz); OwnLight.lamp(mx, my + .15, mz, 1, .60F, .26F, (6 + 3 * Math.min(1, lit)) * (1 + .5 * night), lit * (1 + 1.6 * night)); } if (open < TAIL) OwnLight.lamp(x + Math.sin(yaw) * 1.6, y + 2, z - Math.cos(yaw) * 1.6, 1, .60F, .26F, 17, near * 3.4 * Math.min(1, open / 2 + .3) * (1 - smooth((open - 12) / 20)));
            if (open < TAIL && o.wall != null) for (int k = -1; k < 2; k += 2) { var at = column(o.wall, k * 48); OwnLight.lamp(at[0], at[1] + Math.min(3, at[3] * .6), at[2], 1, .52F, .20F, 15, (own ? .9 * near : 2.1) * RyujinWallPath.grown(open) * (1 - RyujinWallPath.lost(open))); }
            var cut = SWEEPS.get(e.getKey()); if (cut != null && now - cut.when < .05) scythe(cut, e.getKey(), cam);
            if (!own || BladeTrail.onBody(e.getKey())) sword(o, r, now, new Vec3(0, 1, 0), cam, 1, e.getKey());
        }
    }
    private static double light(double r, double alight, double now) { double k = alight * (1.15 + .16 * Math.sin(now * .83) + .10 * Math.sin(now * 2.1)); if (r >= 0 && r < OUT) k = Math.max(k, 2.1 * Math.min(1, r / RISEN)); return k; }
    private static double last; /** The flame stays behind the blade: which way, and how much, in blocks. */
    private static void drag(Owner o, double now, double less) { for (int k = 0; k < 3; k++) { double v = o.tip[k] - o.was[k]; if (Math.abs(v) > 3) v = 0; o.drag[k] += (-v * 1.5 - o.drag[k]) * .22; o.was[k] = o.tip[k]; } double l = Math.sqrt(o.drag[0] * o.drag[0] + o.drag[1] * o.drag[1] + o.drag[2] * o.drag[2]); if (l > .75) for (int k = 0; k < 3; k++) o.drag[k] *= .75 / l; }

    /** The flame of the blade, from guard to point, in any space: {@code up} is where fire climbs there and {@code size} how big a block is. */
    private static void sword(Owner o, double r, double now, Vec3 up, Vec3 cam, double size, int id) {
        double dx = o.tip[0] - o.guard[0], dy = o.tip[1] - o.guard[1], dz = o.tip[2] - o.guard[2], run = now * .17 * (VisualComfort.reducedMotion() ? .5 : 1); double swing = Math.min(1, Math.sqrt(o.drag[0] * o.drag[0] + o.drag[1] * o.drag[1] + o.drag[2] * o.drag[2]) / .45);
        if (r >= 0 && r < OUT + .5) { bar(o, r, now, up, cam, size, dx, dy, dz, run); return; } double k = o.alight; if (k < .02) return;
        double reach = 1.20 + .30 * swing, sway = .045 * size, ex = cam.x - o.guard[0] - dx / 2, ey = cam.y - o.guard[1] - dy / 2, ez = cam.z - o.guard[2] - dz / 2, el = 1 / Math.max(.2, Math.sqrt(ex * ex + ey * ey + ez * ez)); ex *= el; ey *= el; ez *= el; boolean hand = size < 1;
        // Behind the steel the whole flame; before it only thin tongues: the blade is read inside of its own fire.
        // Fire climbs: on a blade that points to the ground it is born at the point and leaves by the guard. Between the two ways one gives place to the other.
        double tall = Math.sqrt(dx * dx + dy * dy + dz * dz), rises = (dx * up.x + dy * up.y + dz * up.z) / Math.max(1e-6, tall), falls = smooth((-.02 - rises) / .42);
        for (int way = 0; way < 2; way++) for (int layer = 0; layer < 2; layer++) {
            double part = way == 0 ? 1 - falls : falls; if (part < .04) continue; part = Math.sqrt(part); int n = 24; double long_ = layer == 0 ? reach + .12 : reach - .10, half = (layer == 0 ? .165 : .095) * size * (1 + .35 * swing) * part, teeth = (layer == 0 ? .10 : .05) * size * part, back = (layer == 0 ? .075 : .045) * size;
            for (int i = 0; i < n; i++) { double s = i / (n - 1.0), a = way == 0 ? .02 + s * long_ * k : 1.04 - s * .98, b = way == 0 ? a * a : 1 - a, climb = way == 0 ? .20 * s * s + .02 : (.10 * s + .46 * s * s * s) * (.4 + .6 * falls), lift = (climb + sway * Math.sin(s * 5 - now * .34 + layer) * s) * size; W[i][0] = dx * a + o.drag[0] * b * .6 + up.x * lift - ex * back; W[i][1] = dy * a + o.drag[1] * b * .6 + up.y * lift - ey * back; W[i][2] = dz * a + o.drag[2] * b * .6 + up.z * lift - ez * back; W[i][3] = half * Math.min(1, s * 6 + .22) * Math.pow(1 - s, .58) * (1 + .18 * Math.sin(s * 7 - now * .5 + layer * 2)) * (way == 0 ? 1 : k) + .0015 * size; }
            FlameBody.flame(o.guard[0], o.guard[1], o.guard[2], W, n, cam, run * (1.3 + .5 * layer), (hand ? 4.6 : 3.6) / size, layer == 0 ? .2 : 1.1, 1, layer == 0 ? .72 : .50, 0, teeth, 150 + layer + id % 7, ALIVE);
        }
        for (int j = 0; j < 5; j++) { // over the steel: they are born on its edge, lick it and go
            double per = 9 + 5 * chance(j * 3 + 1), f = now + per * chance(j * 5 + id), a = f % per / per; int gen = (int) (f / per), n = 9; double s0 = .04 + .72 * chance(gen * 3 + j), len = .16 + .22 * chance(gen * 7 + j), side = (chance(gen * 11 + j) - .5) * .07 * size, px = (dy * ez - dz * ey), py = (dz * ex - dx * ez), pz = (dx * ey - dy * ex), pl = 1 / Math.max(1e-6, Math.sqrt(px * px + py * py + pz * pz));
            for (int i = 0; i < n; i++) { double s = i / (n - 1.0), at = s0 + (a * .35 + s) * len, w = side + .030 * size * Math.sin(s * 4 + a * 5 + j); W[i][0] = dx * at + px * pl * w + ex * .05 * size + up.x * .05 * s * size; W[i][1] = dy * at + py * pl * w + ey * .05 * size + up.y * .05 * s * size; W[i][2] = dz * at + pz * pl * w + ez * .05 * size + up.z * .05 * s * size; W[i][3] = .034 * size * Math.pow(1 - s, .7) * Math.min(1, s * 6 + .1) * Math.sqrt(Math.sin(Math.PI * a)) * k + .0008 * size; }
            FlameBody.flame(o.guard[0], o.guard[1], o.guard[2], W, n, cam, run * 2, 7 / size, .9, 1, .55, .3 * a * a, .010 * size, 156 + j, ALIVE);
        }
        for (int j = 0; j < 5; j++) { // pieces of it that come loose and climb
            double per = 15 + 6 * chance(j), f = now + per * chance(j * 5 + id), a = f % per / per; int gen = (int) (f / per), n = 10; double s0 = hand ? .06 + .60 * chance(gen * 3 + j) : .22 + .84 * chance(gen * 3 + j), len = (.20 + .24 * chance(gen * 7 + j)) * size * Math.sin(Math.PI * Math.min(1, a + .15)), curl = (chance(gen * 9 + j) - .5) * 1.6;
            for (int i = 0; i < n; i++) { double s = i / (n - 1.0), h = (.06 + a * .46) * size + s * len, c = Math.sin(s * 2.4 + a * 2) * curl * .14 * size; W[i][0] = dx * (s0 + .12 * s) + up.x * h + o.drag[0] * (a + s) * .5 + c - ex * .05 * size; W[i][1] = dy * (s0 + .12 * s) + up.y * h + o.drag[1] * (a + s) * .5 - ey * .05 * size; W[i][2] = dz * (s0 + .12 * s) + up.z * h + o.drag[2] * (a + s) * .5 - c * .6 - ez * .05 * size; W[i][3] = .062 * size * Math.pow(1 - s, .75) * Math.min(1, s * 4 + .05) * Math.pow(Math.sin(Math.PI * a), .6) * k + .001 * size; }
            FlameBody.flame(o.guard[0], o.guard[1], o.guard[2], W, n, cam, run * 1.6, 5 / size, .4, 1, .8, .45 * a * a, .03 * size, 160 + j, ALIVE);
        }
        halo(o, dx, dy, dz, cam, .34 * size * (1 + .3 * swing), (hand ? .24 : .34) * k);
        if (size == 1) FlameEmbers.climb(o.guard[0] + dx * .6, o.guard[1] + dy * .6, o.guard[2] + dz * .6, .05, .55, 2.2, 14, id % 89, now, k, .026);
    }
    /** A soft body of light along the blade. */
    private static void halo(Owner o, double dx, double dy, double dz, Vec3 cam, double wide, double power) {
        double ex = cam.x - o.guard[0] - dx / 2, ey = cam.y - o.guard[1] - dy / 2, ez = cam.z - o.guard[2] - dz / 2, sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex, l = 1 / Math.max(1e-7, Math.sqrt(sx * sx + sy * sy + sz * sz)); double[] ends = {-.18, .12, .9, 1.30}, strong = {0, 1, 1, 0};
        for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) { int k = i * 3 + j; double v = (j - 1) * wide * l; at(k, o.guard[0] + dx * ends[i] + sx * v, o.guard[1] + dy * ends[i] + sy * v, o.guard[2] + dz * ends[i] + sz * v); U[k] = 0; V[k] = j - 1; look(k).set(0, 1, power * strong[i], 0, 0, 1, 0); } sheet(4, 3, LIGHT, 0, Double.NaN, 0);
    }
    /** Before it opens: the whole sword is a bar of light, and two pale wings stand up from the hand; then it is laid, they fold, and all of it goes out at once. */
    private static void bar(Owner o, double r, double now, Vec3 up, Vec3 cam, double size, double dx, double dy, double dz, double run) {
        if (r >= OUT) return; FlameBody.glow = size < 1 ? .30 : .8; double g = smooth(r / RISEN), n = 14, out = 1 - .35 * smooth((r - 13) / 2); for (int layer = 0; layer < 2; layer++) { for (int i = 0; i < n; i++) { double s = i / (n - 1), a = size < 1 ? .03 + 1.03 * s * g : -.34 + 1.40 * s * g; W[i][0] = dx * a; W[i][1] = dy * a; W[i][2] = dz * a; W[i][3] = (layer == 0 ? .105 : .060) * size * Math.pow(Math.sin(Math.PI * Math.min(1, s * .94 + .05)), .45) * g; } double ex = cam.x - o.guard[0], ey = cam.y - o.guard[1], ez = cam.z - o.guard[2], l = .07 * size / Math.max(.2, Math.sqrt(ex * ex + ey * ey + ez * ez)); FlameBody.flame(o.guard[0] + ex * l, o.guard[1] + ey * l, o.guard[2] + ez * l, W, (int) n, cam, run * 2, 3 / size, layer == 0 ? .75 : 1.5, 1, 0, 0, layer == 0 ? .07 * size : 0, 170 + layer); }
        double w = smooth((r - 3) / 4) * out, fold = smooth((r - LAID) / 2.4); if (w > .02) for (int side = -1; side < 2; side += 2) for (int f = 0; f < 3; f++) { // it opens as a wing: three broad feathers on each side, and only their points are torn
            double ex = cam.x - o.guard[0], ey = cam.y - o.guard[1], ez = cam.z - o.guard[2], rx = up.y * ez - up.z * ey, ry = up.z * ex - up.x * ez, rz = up.x * ey - up.y * ex, l = side / Math.max(1e-7, Math.sqrt(rx * rx + ry * ry + rz * rz)); rx *= l; ry *= l; rz *= l; int m = 18; double tall = (size < 1 ? 1.15 - .60 * fold : 2.5) * (1 - .22 * f) * w * size * (1 + .05 * Math.sin(now * .6 + f + side)), wide = (.16 + .27 * f) * size;
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), h = -.25 * size + tall * s, v = wide * (.25 + Math.sin(s * 2.2) * .95) * (1 - .3 * fold) + .06 * size * Math.sin(s * 4 - now * .5 + f); W[i][0] = up.x * h + rx * v + dx * fold * .5 * s; W[i][1] = up.y * h + ry * v + dy * fold * .5 * s; W[i][2] = up.z * h + rz * v + dz * fold * .5 * s; W[i][3] = (.27 - .035 * f) * size * Math.pow(1 - s, .62) * Math.pow(s + .03, .32) * w + .001; }
            double deep = .02 * (f + 1) + (size < 1 ? 0 : 1.15 / Math.max(1.5, Math.sqrt(ex * ex + ey * ey + ez * ez))); // from outside the wings stand behind his head: the face is never lost in them (ep. 55, 79 to 81 s)
            FlameBody.flame(o.guard[0] - ex * deep, o.guard[1] - ey * deep, o.guard[2] - ez * deep, W, m, cam, now * .30, 2.3 / size, 1.35 - .25 * f, 1, .30, .15 * smooth((r - 11) / 3), .34 * size, 180 + f + side * 4);
        }
        FlameBody.glow = 0; halo(o, dx, dy, dz, cam, (size < 1 ? .75 : .50) * size * g, (size < 1 ? .85 : .55) * g * out);
    }

    /** While he stands, the fire comes to his feet: a few low tongues that rise and lie down (ch. 155). Walking leaves them behind. */
    private static void feet(double x, double y, double z, double now, Vec3 cam, Owner o) {
        double k = smooth((o.stood - 16) / 24.0); if (k < .02) return; int n = 12; double calm = VisualComfort.reducedMotion() ? .5 : 1;
        for (int j = 0; j < 7; j++) { double per = (20 + 12 * chance(j * 3)) / calm, f = now + per * chance(j * 7), a = f % per / per; int gen = (int) (f / per); double th = 6.2832 * chance(gen * 5 + j * 3), r = .62 + .62 * chance(gen * 7 + j), tall = (.28 + .42 * chance(gen * 11 + j)) * Math.sin(Math.PI * a) * k;
            for (int i = 0; i < n; i++) { double s = i / (n - 1.0), b = th + .30 * Math.sin(s * 3 - now * .22 + j) * s; W[i][0] = Math.cos(b) * r * (1 - .25 * s); W[i][1] = tall * s - .03; W[i][2] = Math.sin(b) * r * (1 - .25 * s); W[i][3] = .13 * Math.pow(1 - s, .85) * Math.min(1, s * 9 + .4) * Math.sqrt(Math.sin(Math.PI * a)) * k + .001; } FlameBody.flame(x, y, z, W, n, cam, now * .2, 4.4, .5, 1, .75, .5 * a * a, .09, 230 + j, ALIVE); }
    }

    // ---- when it opens ----
    /** The fire stands up around and behind him and curls over (ch. 156; ep. 55, 127 to 130 s), strips of light leave the blade and turn to coal, and low tongues run on the ground. Before him it stays open: he is seen, and he sees. */
    private static void rise(double x, double y, double z, double yaw, double t, Vec3 cam, boolean own, Owner o) {
        if (t < 0) return; double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -fz, rz = fx; boolean still = VisualComfort.reducedMotion();
        wall(o, t, cam, own);
        FlameEmbers.climb(x, y, z, 1.1, 4.2, 7.5, 72, 31, t + 200, smooth(t / 3) * (1 - smooth((t - 20) / 14)), .042);
        for (int j = 0; j < 20; j++) { // small ones at their feet, all around
            double life = 9 + 8 * chance(j * 3 + 5), born = 1.2 * chance(j * 7) + (j % 2) * 7, q = (t - born) / life; if (q <= 0 || q >= 1) continue; double a = Math.toRadians(58 + 244 * (j + chance(j)) / 20.0), r = 1.0 + 1.7 * chance(j * 11), tall = (.5 + .8 * chance(j * 13)) * Math.sin(Math.PI * Math.min(1, q + .2)); int n = 12;
            for (int i = 0; i < n; i++) { double s = i / (n - 1.0), b = a + .22 * Math.sin(s * 3 + j + t * .2); W[i][0] = fx * Math.cos(b) * r + rx * Math.sin(b) * r; W[i][1] = tall * s - .06; W[i][2] = fz * Math.cos(b) * r + rz * Math.sin(b) * r; W[i][3] = .17 * Math.pow(1 - s, .85) * Math.min(1, s * 9 + .4); } FlameBody.flame(x, y, z, W, n, cam, t * .3, 3, .8, .7, .9, .7 * q * q, .20, 140 + j); }
        for (int j = 0; j < 6; j++) { double a = j * 1.047 + .8 * (chance(j * 3) - .5) + .5, len = (1.9 + 1.5 * chance(j * 5)) * out(t / 6), q = t / (13 + 7 * chance(j)); if (q >= 1) continue; int n = 16; for (int i = 0; i < n; i++) { double s = i / (n - 1.0), r = .5 + len * s, b = a + .5 * Math.sin(s * 3 + j); W[i][0] = fx * Math.cos(b) * r + rx * Math.sin(b) * r; W[i][1] = .16 + .12 * Math.sin(s * 9 - t * .7); W[i][2] = fz * Math.cos(b) * r + rz * Math.sin(b) * r; W[i][3] = .15 * Math.pow(Math.sin(Math.PI * Math.min(1, s * .9 + .1)), .7) * (1 - .5 * q) + .002; } FlameBody.flame(x, y, z, W, n, cam, t * .4, 1.8, .9, .6, .6, smooth(q * 1.2 - .2) * .95, .22, 210 + j); }
        double mx = (o.tip[0] + o.guard[0]) / 2 - x, my = (o.tip[1] + o.guard[1]) / 2 - y, mz = (o.tip[2] + o.guard[2]) / 2 - z; if (own) return;
        for (int j = 0; j < 12; j++) { // strips of light that turn to coal
            double life = 13 + 9 * chance(j * 3), q = t / life; if (q >= 1) continue; double a = j * .5236 + chance(j) * .5, up = .2 + 1.3 * chance(j * 5), v = (1.1 + 1.3 * chance(j * 7)) * out(q * 1.6), len = .45 + .7 * chance(j * 9), dirX = Math.cos(a), dirZ = Math.sin(a), spin = (still ? 0 : t * .16) + j; int n = 10;
            for (int i = 0; i < n; i++) { double s = i / (n - 1.0) - .5, c = s * len, arc = .5 * len * (1 - 4 * s * s); W[i][0] = mx + dirX * (v + arc * .6) + -dirZ * c * Math.cos(spin); W[i][1] = my + up * v * .7 - .9 * q * q + c * Math.sin(spin) + arc * .3; W[i][2] = mz + dirZ * (v + arc * .6) + dirX * c * Math.cos(spin); W[i][3] = .050 * Math.pow(1 - 4 * s * s, .6) + .001; }
            FlameBody.flame(x, y, z, W, n, cam, 0, 2.4, 1.5 * (1 - q * 1.7), 1 - q * 1.3, 0, smooth((q - .45) / .55), .03, 220 + j);
        }
        for (int j = 0; j < (still ? 10 : 26); j++) { double life = 16 + 18 * chance(j * 3), q = t / life; if (q >= 1) continue; double a = 6.2832 * chance(j * 5), r = .6 + (1.4 + 2.2 * chance(j * 7)) * out(q); FlameTaimatsu.leaf(x + Math.cos(a) * r, y + .4 + (1.6 + 3.4 * chance(j * 9)) * q * (1.4 - .4 * q), z + Math.sin(a) * r, j + t * .12, (.06 + .09 * chance(j * 11)) * (1 - q * q), q < .5 ? 1 : q < .75 ? .6 : .3, j); }
    }
    /** Where the wall can stand: each column is before whatever is in its way, on the ground there is, and under the ceiling there is. Asked once, when it opens; it does not turn with him. */
    private static void raise(Minecraft mc, AbstractClientPlayer p, Owner o) {
        int n = RyujinWallPath.COLUMNS; double[][] w = new double[n][4]; double yaw = Math.toRadians(p.yBodyRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), eye = p.getY() + 1.4; var from = new Vec3(p.getX(), eye, p.getZ());
        for (int j = 0; j < n; j++) {
            double a = -RyujinWallPath.OWN + j * RyujinWallPath.STEP, s = RyujinWallPath.side(a), f = RyujinWallPath.ahead(a), dx = fx * f - fz * s, dz = fz * f + fx * s, far = Math.hypot(dx, dz), k = 1; var hit = clip(mc, p, from, from.add(dx, 0, dz)); if (hit != null) k = Math.max(.9, Math.hypot(hit.x - from.x, hit.z - from.z) - .45) / far; k = Math.min(1, k);
            var at = from.add(dx * k, 0, dz * k); var under = clip(mc, p, at, at.add(0, -5, 0)); var over = clip(mc, p, at, at.add(0, RyujinWallPath.TALL * 1.3, 0)); w[j][0] = at.x; w[j][1] = under == null ? p.getY() - 1.5 : under.y; w[j][2] = at.z; w[j][3] = over == null ? 99 : over.y - .06 - w[j][1];
        }
        o.wall = new double[n][]; for (int j = 0; j < n; j++) { o.wall[j] = w[j].clone(); for (int b = Math.max(0, j - 1); b <= Math.min(n - 1, j + 1); b++) o.wall[j][3] = Math.min(o.wall[j][3], w[b][3]); } // a low ceiling beside it lowers it too: it never goes through a corner
    }
    private static Vec3 clip(Minecraft mc, AbstractClientPlayer p, Vec3 from, Vec3 to) { var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : hit.getLocation(); }
    /** One closed curtain, an open and brighter one a step before it, and live tongues at its foot and over its top. */
    private static void wall(Owner o, double t, Vec3 cam, boolean own) {
        double[][] w = o.wall; double grown = RyujinWallPath.grown(t), lost = RyujinWallPath.lost(t); if (w == null || grown <= 0 || lost >= 1) return; double half = own ? RyujinWallPath.OWN : RyujinWallPath.HALF, calm = VisualComfort.reducedMotion() ? .5 : 1; int first = (int) Math.ceil((RyujinWallPath.OWN - half) / RyujinWallPath.STEP), c = RyujinWallPath.COLUMNS - 2 * first, n = 13; boolean plain = FlameMaterial.plain();
        double mx = w[w.length / 2][0], mz = w[w.length / 2][2], hx = (w[first][0] + w[first + c - 1][0]) / 2 - mx, hz = (w[first][2] + w[first + c - 1][2]) / 2 - mz, hl = 1 / Math.max(.1, Math.hypot(hx, hz)); hx *= hl; hz *= hl; // to him
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < n; i++) for (int j = 0; j < c; j++) {
                double[] at = w[first + j]; double a = -RyujinWallPath.OWN + (first + j) * RyujinWallPath.STEP, s = i / (n - 1.0), tall = tall(a, half, t * calm, layer) * grown, h = s * Math.min(tall, at[3]), wave = (.22 * Math.sin(h * .7 - t * .34 * calm + a * .11) + .10 * Math.sin(h * 1.9 - t * .6 * calm + a * .3)) * s, in = layer * .50 + wave + .9 * s * s; int k = i * c + j; // it leans over him
                at(k, at[0] + hx * in, at[1] - .05 + h, at[2] + hz * in); U[k] = (float) (h - t * .42 * calm); V[k] = (float) (Math.toRadians(a) * RyujinWallPath.RADIUS); look(k).set(0, 1 - s * Math.min(1, at[3] / Math.max(.1, tall)), 0, 0, Math.max(lost * 1.1, plain ? Math.pow(s, 5) : 0), Math.max(0, tall - h), layer);
            }
            sheet(n, c, WALL, 240 + layer, Double.NaN, 0);
        }
        for (int j = 0; j < (own ? 30 : 22); j++) { // at its foot
            double per = (9 + 7 * chance(j * 3)) / calm, f = t + per * chance(j * 7), q = f % per / per; int gen = (int) (f / per), m = 11; double a = (2 * chance(gen * 5 + j * 11) - 1) * half * .94; double[] at = column(w, a); double high = Math.min(at[3], (.9 + 2.1 * chance(gen * 3 + j)) * Math.min(1, grown * 1.2)) * Math.sin(Math.PI * Math.min(1, q + .2)), side = (chance(gen * 9 + j) - .5) * .8, out = .7 + .7 * chance(gen * 13 + j);
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), b = side * s * s + .12 * Math.sin(s * 5 - t * .5 + j); W[i][0] = hx * out - hz * b; W[i][1] = high * s - .05; W[i][2] = hz * out + hx * b; W[i][3] = (.20 + .16 * chance(gen + j)) * Math.pow(1 - s, .8) * Math.min(1, s * 5 + .3) + .002; } FlameBody.flame(at[0], at[1], at[2], W, m, cam, t * .3, 2.6, .6, 1, .55, lost * .9 + .4 * q * q, .16, 120 + j, ALIVE);
        }
        for (int j = 0; j < 14; j++) { // over its top, pieces that let go
            double per = (13 + 8 * chance(j * 3 + 1)) / calm, f = t + per * chance(j * 7 + 1), q = f % per / per; int gen = (int) (f / per), m = 11; double a = (2 * chance(gen * 5 + j * 13 + 2) - 1) * half * .84; double[] at = column(w, a); double tall = tall(a, half, t * calm, 0) * grown, from = tall * (.72 + .30 * q), high = (1.2 + 1.8 * chance(gen * 3 + j)) * Math.sin(Math.PI * Math.min(1, q + .12)), side = (chance(gen * 9 + j) - .5) * 1.5; if (at[3] < tall * 1.35 + 1) continue;
            for (int i = 0; i < m; i++) { double s = i / (m - 1.0), b = side * s * s + .18 * Math.sin(s * 5 - t * .4 + j); W[i][0] = hx * (.9 + .4 * s) - hz * b; W[i][1] = from + high * s; W[i][2] = hz * (.9 + .4 * s) + hx * b; W[i][3] = (.24 + .20 * chance(gen + j)) * Math.pow(1 - s, .8) * Math.min(1, s * 3 + .05) * Math.sqrt(Math.sin(Math.PI * q)) + .002; } FlameBody.flame(at[0], at[1], at[2], W, m, cam, t * .36, 2.2, .4, .9, .8, lost * .9 + .55 * q * q, .22, 190 + j, ALIVE);
        }
    }
    private static double tall(double a, double half, double t, int layer) { return RyujinWallPath.TALL * RyujinWallPath.crest(a, half) * (layer == 0 ? 1 : .80) * (1 + .07 * Math.sin(a * .17 + t * .21 + layer) + .05 * Math.sin(a * .43 - t * .37)); }
    private static double[] column(double[][] w, double a) { return w[Mth.clamp((int) Math.round((a + RyujinWallPath.OWN) / RyujinWallPath.STEP), 0, w.length - 1)]; }
    private static final KidoMesh CLOUD = KidoMesh.of("cloud");
    /** Dust of the ground that the opening throws out. */
    static void air(Minecraft mc, double now, Vec3 cam) {
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) return; for (var e : ALL.entrySet()) { var o = e.getValue(); double t = now - o.opened; if (t < 0 || t > TAIL || !(mc.level.getEntity(e.getKey()) instanceof AbstractClientPlayer p)) continue; double day = SealedArts.light(mc, p.getX(), p.getY() + 1, p.getZ()), turned = Math.toRadians(p.yBodyRot); for (int i = 0; i < 22; i++) { double life = 16 + 16 * chance(i * 3), a = (t - 2) / life; if (a <= 0 || a >= 1) continue; double th = i * .2856 + chance(i * 5) * .2, r = 3.0 + (2.2 + 2.6 * chance(i * 7)) * out(a), x = p.getX() + Math.cos(th) * r, y = p.getY() + .35 + .7 * chance(i * 9) * a, z = p.getZ() + Math.sin(th) * r, left = (Math.sin(th) * Math.cos(turned) - Math.cos(th) * Math.sin(turned)) * r < 3.2 ? 0 : .55 * Math.min(1, a * 5) * (1 - a) * clamp((KidoMaterial.away(x, y, z) - 1.4) / 2); if (left < .03) continue; KidoMaterial.at(x, y, z); KidoMaterial.face(.8 + 1.5 * a, .55 + .8 * a, 0); KidoMaterial.put(CLOUD, KidoMaterial.DUST, KidoMaterial.WHITE, .92 - .84 * left, i * .37, 0, 0, .30 + .55 * day, 0); } }
    }

    // ---- in the hand, in first person ----
    private record Hand(Matrix4f projection, int id, double at) { } private static Hand hand; private static final Owner VIEW = new Owner();
    /** From the item renderer, before the sword is drawn. With a shader pack the hand is part of its picture, so its fire waits for the end of it. */
    public static void item(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        var mc = Minecraft.getInstance(); if (!context.firstPerson() || !(who instanceof AbstractClientPlayer p) || stack != p.getMainHandItem()) return; var o = ALL.get(p.getId()); if (o == null || mc.level == null) return; double now = ImpactClock.now(mc.getFrameTime()), r = o.opening ? now - o.began : -1; if (o.alight < .02 && !(r >= 0 && r < OUT)) return;
        pose.pushPose(); mc.getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5F, -.5F, -.5F); var m = pose.last().pose(); var guard = m.transformPosition(new Vector3f(8.1F / 16, 7.9F / 16, .5F)); var tip = m.transformPosition(new Vector3f(22.6F / 16, 21.6F / 16, .5F)); pose.popPose();
        for (int k = 0; k < 3; k++) { VIEW.tip[k] = tip.get(k); VIEW.guard[k] = guard.get(k); } drag(VIEW, now, 0); for (int k = 0; k < 3; k++) VIEW.drag[k] = Mth.clamp(VIEW.drag[k], -.25, .25); VIEW.drag[2] = Math.min(0, VIEW.drag[2]); VIEW.alight = o.alight; VIEW.began = o.began; VIEW.opening = o.opening; hand = new Hand(new Matrix4f(RenderSystem.getProjectionMatrix()), p.getId(), now); if (!RyujinSolarShader.shaderPackActive()) hand(mc, now);
    }
    private static void hand(Minecraft mc, double now) {
        var up = new Vector3f(0, 1, 0).mul(new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).transpose()); FlameMaterial.begin(0, 0, 0, now); sword(VIEW, VIEW.opening ? now - VIEW.began : -1, now, new Vec3(up.x, up.y, up.z), Vec3.ZERO, .62, hand.id); float from = RenderSystem.getShaderFogStart(); RenderSystem.setShaderFogStart(1e6F); var model = RenderSystem.getModelViewStack(); model.pushPose(); model.setIdentity(); RenderSystem.applyModelViewMatrix(); try { FlameMaterial.end(false); } finally { model.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.setShaderFogStart(from); }
    }
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void late(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || hand == null) return; var h = hand; hand = null; var mc = Minecraft.getInstance(); double now = ImpactClock.now(e.getPartialTick()); if (!RyujinSolarShader.shaderPackActive() || !mc.options.getCameraType().isFirstPerson() || Math.abs(now - h.at) > 1) return; hand = h;
        mc.getMainRenderTarget().bindWrite(false); RenderSystem.backupProjectionMatrix(); RenderSystem.setProjectionMatrix(h.projection, VertexSorting.DISTANCE_TO_ORIGIN); RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX); try { hand(mc, now); } finally { RenderSystem.restoreProjectionMatrix(); hand = null; }
    }
}
