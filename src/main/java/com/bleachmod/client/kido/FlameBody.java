package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.common.visual.TaimatsuPath;
import net.minecraft.client.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.bleachmod.client.kido.FlameMaterial.*;
import static com.bleachmod.common.visual.TaimatsuPath.*;

/** Who burns with the fire of Ryujin Jakka: tongues that climb around the body for as long as it burns. Who stands inside of the Taimatsu is a dark shape with a lit border, so its owner never loses sight of whom he aims at. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FlameBody {
    private static final class Burn { double since, until, seen; } private static final Map<Integer, Burn> ALL = new HashMap<>(); private static final int MOST = 64;
    private FlameBody() { }
    static void clear() { ALL.clear(); }
    static boolean any() { return !ALL.isEmpty(); }
    static void burn(int id, double until) { if (ALL.size() >= MOST && !ALL.containsKey(id)) return; double now = com.bleachmod.client.impact.ImpactClock.ticks(); var b = ALL.computeIfAbsent(id, k -> { var n = new Burn(); n.since = now; return n; }); b.until = Math.max(b.until, until); b.seen = now; }
    public static boolean burning(int id) { return ALL.containsKey(id); }
    static void tick(double now) { var level = Minecraft.getInstance().level; ALL.entrySet().removeIf(e -> { var who = level.getEntity(e.getKey()); var b = e.getValue(); if (who == null || now > b.until + 6) { if (who != null) FlameEmbers.smoke(who.getX(), who.getY() + who.getBbHeight() * .3, who.getZ(), who.getBbWidth() * .6, 2.2, 7, now); return true; } if (who.isOnFire()) b.seen = now; else if (now - b.seen > 4) b.until = Math.min(b.until, now); return false; }); } // water put it out, or it never took

    /** Dark against the fire, for who is in the ring; its light comes from the lamps, on the side they are. */
    public static int light(Entity who, int light) {
        if (FlameArts.TURNING.isEmpty() && !FlameFan.any() && !FlameLance.any() || !(who instanceof LivingEntity)) return light; double k = ring(who, com.bleachmod.client.impact.ImpactClock.ticks()); return k < .01 ? light : LightTexture.pack((int) Mth.lerp(k, LightTexture.block(light), 2), (int) Mth.lerp(k, LightTexture.sky(light), 2));
    }
    /** How much this body stands in the ring of someone else. */
    static double ring(Entity who, double now) {
        double k = 0; for (var t : FlameArts.TURNING.values()) { double age = now - t.start; if (t.owner == who.getId() || age < 0 || age > t.end + 10 || t.ticks < 1) continue; double[] at = t.was[Math.floorMod(t.ticks - 1, t.was.length)]; double r = Math.hypot(who.getX() - at[0], who.getZ() - at[2]); if (who.getY() - at[1] > 10 || who.getY() - at[1] < -2) continue; k = Math.max(k, smooth((r - 2.4) / .8) * (1 - smooth((r - 9.2) / 1.2)) * smooth(age / 4) * (1 - smooth((age - t.end) / 10))); }
        return Math.max(Math.max(k, FlameFan.holds(who, now)), FlameLance.holds(who, now));
    }
    static Set<Integer> all() { return ALL.keySet(); }
    static double burns(int id, double now) { var b = ALL.get(id); return b == null ? 0 : smooth((now - b.since) / 4) * (1 - smooth((now - b.until) / 6)); }

    private static final double[][] W = new double[24][4];
    static void draw(Minecraft mc, double now, float partial, Vec3 cam) {
        boolean still = VisualComfort.reducedMotion(); int eyes = FlameArts.eyes(mc);
        for (var e : ALL.entrySet()) {
            if (!(mc.level.getEntity(e.getKey()) instanceof LivingEntity who) || who.isInvisible() && e.getKey() != eyes) continue; double x = Mth.lerp(partial, who.xo, who.getX()), y = Mth.lerp(partial, who.yo, who.getY()), z = Mth.lerp(partial, who.zo, who.getZ()), far = cam.distanceTo(new Vec3(x, y + 1, z)); if (far > 90) continue; var b = e.getValue();
            double k = smooth((now - b.since) / 4) * (1 - smooth((now - b.until) / 6)), tall = who.getBbHeight(), wide = Math.max(.34, who.getBbWidth() * .62); if (k < .02) continue; boolean own = e.getKey() == eyes; int n = far > 30 ? 9 : 14, m = own ? 5 : far > 40 ? 5 : 11;
            for (int j = 0; j < m; j++) {
                double per = 11 + 6 * chance(j * 3 + who.getId()), f = now * (still ? .5 : 1) + per * chance(j * 7), a = f % per / per; int gen = (int) (f / per); double th = 6.2832 * (j / (double) m + .37 * chance(gen * 5 + j)) + a * 1.3, len = (.30 + .36 * chance(gen * 3 + j)) * tall, foot = (own ? -.1 : .66 * chance(gen * 11 + j)) * tall * (own ? 1 : a + .35), r = own ? .95 : wide;
                for (int i = 0; i < n; i++) { double s = i / (n - 1.0), q = th + s * 1.0 + .22 * Math.sin(s * 5 - now * .6 + j); W[i][0] = Math.cos(q) * r * (1 - .35 * s * s); W[i][1] = foot + s * len * (own ? .45 : 1); W[i][2] = Math.sin(q) * r * (1 - .35 * s * s); W[i][3] = (.13 + .10 * chance(gen + j)) * Math.pow(1 - s, .80) * Math.min(1, s * 4.5 + .16) * Math.pow(Math.sin(Math.PI * clamp(a)), .6) * k * Math.min(1.8, .5 + tall * .28) + .002; }
                flame(x, y, z, W, n, cam, .20 * now, 4.4, .62, 1, .70, .55 * a * a + (1 - k) * .4, .17, 130 + j, ALIVE);
            }
            if (!own) FlameEmbers.climb(x, y + tall * .2, z, wide * .3, wide * 1.5, tall * 1.5, far > 30 ? 5 : 12, who.getId() % 97, now, k, .030);
            if (!own) OwnLight.lamp(x, y + tall * .6, z, 1, .52F, .20F, 3.4, .42 * k);
        }
    }
    /** How much of the next flames is only light: whiter, and without ink. */ static double glow;
    /** A flame on a path around a place, always turned to whoever looks, so it never goes thin. {@code cool}: how much of its yellow and white it loses from its foot to its point. */
    static void flame(double x, double y, double z, double[][] w, int n, Vec3 cam, double run, double grain, double lead, double full, double cool, double torn, double teeth, int seed) { flame(x, y, z, w, n, cam, run, grain, lead, full, cool, torn, teeth, seed, BAND); }
    /** {@code kind}: a {@link FlameMaterial#BAND}, drawn, for what is big; or {@link FlameMaterial#ALIVE}, eaten by its own noise and without ink, for what is small or right before the eyes. */
    static void flame(double x, double y, double z, double[][] w, int n, Vec3 cam, double run, double grain, double lead, double full, double cool, double torn, double teeth, int seed, int kind) {
        double u = 0; for (int i = 0; i < n; i++) { double c = i / (n - 1.0);
            double[] p = w[i], b = w[Math.max(0, i - 1)], d = w[Math.min(n - 1, i + 1)]; if (i > 0) u += Math.sqrt(Math.pow(p[0] - b[0], 2) + Math.pow(p[1] - b[1], 2) + Math.pow(p[2] - b[2], 2)); double tx = d[0] - b[0], ty = d[1] - b[1], tz = d[2] - b[2], ex = cam.x - x - p[0], ey = cam.y - y - p[1], ez = cam.z - z - p[2], sx = ty * ez - tz * ey, sy = tz * ex - tx * ez, sz = tx * ey - ty * ex, l = 1 / Math.max(1e-7, Math.sqrt(sx * sx + sy * sy + sz * sz)); sx *= l; sy *= l; sz *= l; double tooth = p[3] > .05 ? teeth * Math.min(1, p[3] / .16) : 0;
            for (int j = 0; j < 5; j++) { double v = (j - 2) / 2.0, dv = v * (p[3] + tooth * 1.05); int k = i * 5 + j; at(k, x + p[0] + sx * dv, y + p[1] + sy * dv, z + p[2] + sz * dv); U[k] = (float) ((u - run) * grain); V[k] = (float) (dv * grain); look(k).set(lead * (1 - .8 * Math.abs(v)) * (1 - Math.min(1, cool * 1.35) * c), full * (1 - cool * c), glow, 0, torn, p[3] * grain, tooth * grain); }
        }
        sheet(n, 5, kind, seed, Double.NaN, 0);
    }
    /** In first person the picture of a burning block over half of the screen gives way to the fire around him. */
    @SubscribeEvent public static void overlay(RenderBlockScreenEffectEvent e) { if (e.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && burning(e.getPlayer().getId())) e.setCanceled(true); }
}
