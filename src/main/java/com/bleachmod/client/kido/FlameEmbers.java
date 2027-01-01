package com.bleachmod.client.kido;

import com.bleachmod.client.comfort.VisualComfort;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import static com.bleachmod.common.visual.TaimatsuPath.*;

/** What the fire leaves in the air: points of light that climb and float for as long as it burns (ep. 371, 354 to 369 s), and the dark smoke of its end (ep. 367, 36 to 38 s). */
final class FlameEmbers {
    private record Smoke(double x, double y, double z, double born, double wide, double high, int many) { } private static final List<Smoke> ALL = new ArrayList<>(); private static final double LASTS = 64;
    private FlameEmbers() { }
    static void clear() { ALL.clear(); }
    static boolean any() { return !ALL.isEmpty(); }
    static void tick(double now) { ALL.removeIf(s -> now - s.born > LASTS); }
    static void smoke(double x, double y, double z, double wide, double high, int many, double now) { if (ALL.size() > 11) ALL.remove(0); ALL.add(new Smoke(x, y, z, now, wide, high, many)); }

    /** Around a place: each ember has its own way up, slows down, sways and goes from white to red. */
    static void climb(double x, double y, double z, double near, double wide, double high, int many, int seed, double now, double much, double size) {
        var p = Minecraft.getInstance().options.particles().get(); if (p == ParticleStatus.MINIMAL || much < .03) return; boolean still = VisualComfort.reducedMotion(); if (still || p == ParticleStatus.DECREASED) many = (many + 1) / 2;
        for (int j = 0; j < many; j++) { double per = (30 + 34 * chance(j * 3 + seed)) * (still ? 1.8 : 1), f = now + per * chance(j * 7 + seed), a = f % per / per; int gen = (int) (f / per); double h = j * 17 + gen * 29 + seed, th = 6.2832 * chance(h), r = near + (wide - near) * Math.sqrt(chance(h + 1)), way = now * .09 + 6.2832 * chance(h + 2), sway = (.10 + .16 * a) * Math.min(1.6, wide); double up = high * (.10 * chance(h + 3) + (.35 + .65 * chance(h + 4)) * Math.pow(a, .8));
            FlameTaimatsu.leaf(x + Math.cos(th) * r + Math.sin(way) * sway, y + up, z + Math.sin(th) * r + Math.cos(way * .8) * sway, way * .6, size * (.55 + .9 * chance(h + 5)) * Math.min(1, a * 8) * (1 - a * a) * much, (1 - .62 * a) * (.86 + .14 * Math.sin(now * 1.7 + j)), j); }
    }
    /** With the clouds of the other arts, in their pass. */
    static void air(Minecraft mc, double now) {
        var p = mc.options.particles().get(); if (p == ParticleStatus.MINIMAL) return; int step = p == ParticleStatus.DECREASED || VisualComfort.reducedMotion() ? 2 : 1;
        for (var s : ALL) { double day = SealedArts.light(mc, s.x, s.y + 2, s.z); for (int i = 0; i < s.many; i += step) { double life = 30 + 32 * chance(i * 3 + 1), a = (now - s.born - 5 * chance(i * 5)) / life; if (a <= 0 || a >= 1) continue; double th = 6.2832 * chance(i * 7 + 2) + a * .7, r = s.wide * Math.sqrt(chance(i * 11)) * (1 + .25 * a), big = (.34 + .20 * s.wide) * (.7 + .6 * chance(i * 13)) * (1 + 1.5 * a);
            FlameTaimatsu.puff(s.x + Math.cos(th) * r, s.y + .3 + s.high * (.35 * chance(i * 9) + .9 * out(a) * (.5 + .5 * chance(i * 15))), s.z + Math.sin(th) * r, big, big * .85, .80 * Math.min(1, a * 6) * Math.pow(1 - a, 1.2), i * .47, .045 + .07 * day); } }
    }
}
