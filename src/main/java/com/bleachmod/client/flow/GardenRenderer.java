package com.bleachmod.client.flow;

import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.particle.SenbonGardenFloor;
import com.bleachmod.common.visual.*;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import static com.bleachmod.client.flow.FlowRenderer.*;

/**
 * What the garden of the Bankai adds to a flow: the carpet, a spring of petals under each one hurt by the opening, and the sphere around each captive of the bloom.
 * Every petal is a function of its number and of the time, over the shapes of {@link PetalGarden}: nothing is kept per petal but where the ground is.
 */
final class GardenRenderer {
    private GardenRenderer() { }
    private static final int CARPET = 1600, FULL = 150, SIMPLE = 54, SPRING = 36, SPRINGS = 700, FADE = 26;
    /** Only the nearest ones get bands and the crowded shell. */
    static final int NEAREST = 4;
    private static final double HIT = FlowTimeline.PETAL_GARDEN.hit(0), CLOSED = FlowTimeline.PETAL_BLOOM.hit(0);
    /** For the capture only: the camera is in the head of this one. */
    static int captiveView = -1;

    // ---- carpet ----
    static final class Carpet {
        final int count; final float[] x, y, z, r, cos, sin, size, tone, wave; final byte[] sprite; int ready;
        Carpet(FlowCast c, float share) {
            count = (int) (CARPET * share); x = new float[count]; y = new float[count]; z = new float[count]; r = new float[count]; cos = new float[count]; sin = new float[count]; size = new float[count]; tone = new float[count]; wave = new float[count]; sprite = new byte[count];
            for (int i = 0; i < count; i++) {
                double far = PetalGarden.lies(PetalChoreography.GARDEN, i, count), a = i * PetalGarden.GOLDEN + .5 * PetalGarden.hash(i, 1), turn = PetalGarden.hash(i, 2) * 6.283; r[i] = (float) far; x[i] = (float) (Math.cos(a) * far); z[i] = (float) (Math.sin(a) * far);
                cos[i] = (float) Math.cos(turn); sin[i] = (float) Math.sin(turn); size[i] = (float) ((.12 + .085 * PetalGarden.hash(i, 3)) / Math.sqrt(Math.max(.5, share))); tone[i] = (float) (.2 + .5 * PetalGarden.hash(i, 4)); wave[i] = (float) (far * .42 + Math.sin(a * 3) * .9); sprite[i] = (byte) (i * 7 & 3);
            }
        }
        /** The ground is looked for a few petals at a time, from the middle out, and never later than the front that lays them. */
        void settle(FlowCast c, double t) { for (int left = 70; ready < count && (left-- > 0 || PetalGarden.front(PetalChoreography.GARDEN, t + .5) >= r[ready]); ready++) { double floor = SenbonGardenFloor.ground(c.anchor[0] + x[ready], c.anchor[1], c.anchor[2] + z[ready]); y[ready] = Double.isNaN(floor) ? Float.NaN : (float) (floor - c.anchor[1]); } }
    }
    static void carpet(FlowCast c, double now, float share) {
        if (c.carpet == null) c.carpet = new Carpet(c, share); var p = c.carpet; p.settle(c, now); boolean still = VisualComfort.reducedMotion(); double tb = -1e9; for (var o : FlowClient.CASTS) if (o.timeline == FlowTimeline.PETAL_BLOOM && o.message.owner() == c.message.owner()) tb = o.now;
        float fade = (float) (1 - FlowStyle.smooth((now - c.leaves) / FADE)), ox = (float) (c.anchor[0] - camX), oy = (float) (c.anchor[1] - camY), oz = (float) (c.anchor[2] - camZ), t = (float) now; if (fade <= 0) return;
        float middle = ox * ox + oy * oy + oz * oz; int step = middle > 1936 ? 8 : middle > 484 ? 3 : 1; float coarse = step == 8 ? 2.3F : step == 3 ? 1.5F : 1; // from far away the skipped ones are not even looked at
        for (int i = step - 1; i < p.ready; i += step) {
            float y = p.y[i]; if (y != y) continue; float wx = p.x[i] + ox, wy = y + oy, wz = p.z[i] + oz, d2 = wx * wx + wy * wy + wz * wz, grow = coarse; if (d2 > 4096) continue; if (d2 > 400 && step == 1) { if ((i & 1) == 0) continue; grow = 1.3F; } if (d2 > 1296 && step == 3) { if ((i / 3 & 1) == 0) continue; grow = 2; }
            if (vz(wx, wy, wz) > .5F) continue; float laid = (float) (now - HIT * p.r[i] / PetalChoreography.GARDEN); if (laid <= 0) continue; float in = laid > 5 ? 1 : (float) FlowStyle.smooth(laid / 5);
            // a slow swell from the middle out; petals ride it and lean with it
            boolean flat = still || d2 > 900; float w = p.wave[i] - t * .11F, swell = flat ? 0 : Mth.sin(w), lean = flat ? 0 : .32F * Mth.cos(w), up = .025F + .055F * (1 + swell) * in + (1 - in) * (.75F + .5F * swell);
            if (tb > 0 && tb < CLOSED + 14) { float call = (float) (FlowStyle.smooth((tb - p.r[i] * .16) / 6) * (1 - FlowStyle.smooth((tb - CLOSED) / 14))); up += call * (.22F + .5F * p.tone[i]) * (still ? .4F : 1); lean += call * .5F; } // the bloom calls them off the ground
            float near = d2 > 6 ? 1 : (float) FlowStyle.smooth((Math.sqrt(d2) - .8) / 1.5), s = p.size[i] * grow * near * fade * (.35F + .65F * in); if (s < .01F) continue; float cs = p.cos[i], sn = p.sin[i], a = s * 1.25F, b = s * .85F; wy += up;
            float lx = cs * a, ly = lean * cs * a, lz = sn * a, qx = -sn * b, qy = -lean * sn * b, qz = cs * b, vx = vx(wx, wy, wz), vy = vy(wx, wy, wz), vz = vz(wx, wy, wz), ax = vx(lx, ly, lz), ay = vy(lx, ly, lz), az = vz(lx, ly, lz), bx = vx(qx, qy, qz), by = vy(qx, qy, qz), bz = vz(qx, qy, qz);
            int k = (int) (p.tone[i] * FlowStyle.TONES); float lit = .9F + .1F * swell, r = LOOK.r[k] * lit, g = LOOK.g[k] * lit, bl = LOOK.b[k] * lit, u0 = p.sprite[i] * .0625F, u1 = u0 + .0625F;
            v(SOLID_BUF, vx - ax + bx, vy - ay + by, vz - az + bz, r, g, bl, u0, .125F); v(SOLID_BUF, vx - ax - bx, vy - ay - by, vz - az - bz, r, g, bl, u1, .125F); v(SOLID_BUF, vx + ax - bx, vy + ay - by, vz + az - bz, r, g, bl, u1, 0); v(SOLID_BUF, vx + ax + bx, vy + ay + by, vz + az + bz, r, g, bl, u0, 0); pieces++;
        }
    }

    // ---- springs ----
    /** Someone the opening really hurt: where, how tall, and when. */
    record Spring(double x, double y, double z, float tall, double at) { }
    static void springs(FlowCast c, double now, int lod, float share) {
        if (c.springs.isEmpty()) return; int n = Math.max(5, (int) (Math.min(SPRING, SPRINGS / c.springs.size()) * (lod == 0 ? 1 : lod == 1 ? .5F : .3F) * Math.max(.3F, share))); float bigger = lod == 0 ? 1 : lod == 1 ? 1.5F : 2.2F;
        for (var s : c.springs) { double age = now - s.at; if (age < 0 || age > PetalGarden.SPRING_END) continue;
            for (int i = 0; i < n; i++) {
                double a = age - PetalGarden.springBorn(i, n); if (a <= 0) continue; double h1 = PetalGarden.hash(i, 11), h2 = PetalGarden.hash(i, 12), high = PetalGarden.springHeight(a) * s.tall * (.7 + .5 * h1); boolean down = high <= .03 && a > 4; double run = Math.min(a, 14), turn = i * PetalGarden.GOLDEN + .34 * run * (1 - run * .02), wide = (.4 + run * (.02 + .11 * h2)) * Math.min(1.3, s.tall), cs = Math.cos(turn), sn = Math.sin(turn);
                float x = (float) (s.x + cs * wide - camX), y = (float) (s.y + Math.max(.03, high) - camY), z = (float) (s.z + sn * wide - camZ), px = vx(x, y, z), py = vy(x, y, z), pz = vz(x, y, z); if (pz > 0) continue; float close = near(px, py, pz); if (close < .05F) continue;
                float size = (float) ((.115 + .05 * h2) * bigger * close * Math.min(1, a * 2) * (1 - FlowStyle.smooth((age - 24) / 10))); if (size < .01F) continue; double rise = down ? 0 : PetalGarden.springHeight(a + .5) - PetalGarden.springHeight(a), l = Math.sqrt(.04 + rise * rise * 4); float dx = (float) (-sn * .2 / l), dy = (float) (rise * 2 / l), dz = (float) (cs * .2 / l);
                piece(px, py, pz, vx(dx, dy, dz), vy(dx, dy, dz), vz(dx, dy, dz), down ? ux : vx(cs, .1, sn), down ? uy : vy(cs, .1, sn), down ? uz : vz(cs, .1, sn), down ? .1F : (float) (h1 * 6 + a * .3), size * (down ? 1.2F : 1.7F), size, i & 3, (float) Math.min(.6, .04 + a * .05), .85F); pieces++;
            }
        }
    }

    // ---- spheres ----
    static final class Held {
        final int id, rank; final double since; double left = Double.POSITIVE_INFINITY, x, y, z, floor = Double.NaN; float tall = 1.8F, wide = .6F; boolean seen;
        Held(int id, int rank, double since) { this.id = id; this.rank = rank; this.since = since; }
        void follow(float partial, double now) {
            if (now > left && seen) return; var e = Minecraft.getInstance().level.getEntity(id); if (e == null) return; x = Mth.lerp(partial, e.xo, e.getX()); y = Mth.lerp(partial, e.yo, e.getY()); z = Mth.lerp(partial, e.zo, e.getZ()); tall = e.getBbHeight(); wide = e.getBbWidth(); seen = true;
            if (Double.isNaN(floor)) { floor = SenbonGardenFloor.ground(x, y, z); if (Double.isNaN(floor)) floor = y; }
        }
    }
    private static final float[] AROUND = new float[FULL], H1 = new float[FULL], H2 = new float[FULL];
    static { for (int i = 0; i < FULL; i++) { AROUND[i] = (float) (i * PetalGarden.GOLDEN % (Math.PI * 2)); H1[i] = (float) PetalGarden.hash(i, 21); H2[i] = (float) PetalGarden.hash(i, 22); } }
    static void spheres(FlowCast c, double now, int lod, float share) {
        var mc = Minecraft.getInstance(); boolean eyes = mc.options.getCameraType().isFirstPerson(); int me = captiveView >= 0 ? captiveView : eyes && mc.player != null ? mc.player.getId() : -1; double pace = VisualComfort.reducedMotion() ? .35 : 1;
        for (var held : c.held) if (held.seen && now - held.left < 34) sphere(c, held, now, lod, share, held.id == me, pace);
    }
    private static void sphere(FlowCast c, Held held, double now, int lod, float share, boolean self, double pace) {
        boolean full = held.rank < NEAREST; int n = Math.max(6, (int) ((full ? FULL : SIMPLE) * (lod == 0 ? 1 : lod == 1 ? full ? .36F : .3F : full ? .08F : .12F) * Math.max(.3F, share))); float bigger = (lod == 0 ? 1 : lod == 1 ? 1.65F : 3) * (full ? 1 : 1.35F) * (share < .5F ? 1.4F : 1);
        double body = PetalGarden.size(held.tall, held.wide), t = Math.min(now, held.left), part = PetalGarden.radius(t), R = body * part * (self ? 1.9 : 1), away = now - held.left, from = Math.max(c.begins, held.since), middle = held.tall * .5, floor = held.floor - held.y, spin = .15 * now * pace;
        double wx = held.x - camX, wy = held.y - camY, wz = held.z - camZ; aimAt(wx, wy + middle, wz, held.tall * .46F);
        if (full && !self) for (int band = 0; band < 2; band++) bands(band, wx, wy + middle, wz, R * 1.04, floor - middle, PetalGarden.risen(t, from, .5), away, spin, now, lod);
        for (int i = 0; i < n; i++) {
            double up = 1 - 2 * (i + .5) / n, ring = Math.sqrt(1 - up * up), k = PetalGarden.risen(t, from, (up + 1) * .5); double a = AROUND[i] + spin * (1 + .35 * up) + (1 - k) * 2.2, out = 1.6 + 2.4 * H1[i], rough = 1 + .1 * (H2[i] - .5);
            double r = out + (R * ring * rough - out) * k, y = floor + .04 + (middle + up * R * rough - floor) * Math.pow(k, 1.25); boolean down = k <= .01;
            if (away > 0) { double e = (1 - Math.exp(-.2 * away)) / .2; r += (.12 + .1 * H1[i]) * e; y += (.1 + .08 * H2[i]) * away - .017 * away * away; if (y < floor + .04) { y = floor + .04; down = true; } }
            double cs = Math.cos(a), sn = Math.sin(a); float px = (float) (wx + cs * r), py = (float) (wy + y), pz = (float) (wz + sn * r), x = vx(px, py, pz), yy = vy(px, py, pz), z = vz(px, py, pz); if (z > 0) continue; float close = near(x, yy, z), tight = .5F;
            if (self) { float d = (float) Math.sqrt(x * x + yy * yy + z * z); close = (float) (FlowStyle.smooth((d - .8) / 1) * FlowStyle.smooth((.93 + z / d) / .14)); tight = 0; } // whoever is inside looks out through an opening that follows the eyes
            if (close < .05F) continue; if (tight > 0 && H2[i] < .8F && away <= 0 && miss(x, yy, z) < .42F) continue; // the captive stays readable
            float size = (float) ((.105 + .05 * H1[i]) * bigger * close * (.55 + .45 * k) * (away > 0 ? 1 - FlowStyle.smooth((away - 22) / 12) : 1) * Math.min(1, (now - from) * .4)); if (size < .01F) continue;
            float lx = (float) -sn, ly = (float) (.28 * (H2[i] - .5) + (1 - k) * k * 2.5), lz = (float) cs, q = 1 / (float) Math.sqrt(1 + ly * ly); lx *= q; ly *= q; lz *= q; float nx = down ? 0 : (float) (cs * ring), ny = down ? 1 : (float) up + .05F, nz = down ? 0 : (float) (sn * ring);
            piece(x, yy, z, vx(lx, ly, lz), vy(lx, ly, lz), vz(lx, ly, lz), vx(nx, ny, nz), vy(nx, ny, nz), vz(nx, ny, nz), down ? .1F : .7F * (H1[i] - .5F), size * 1.55F, size, i & 3, .08F + .5F * H2[i], .8F); pieces++;
        }
    }
    /** Two streams that chase their own tail around the captive. */
    private static void bands(int band, double cx, double cy, double cz, double R, double ground, double k, double away, double spin, double now, int lod) {
        double thin = k * (away > 0 ? 1 - FlowStyle.smooth(away / 6) : 1); if (thin < .05) return; int n = lod == 0 ? 26 : lod == 1 ? 14 : 8, dir = band == 0 ? 1 : -1; double long0 = 4.9, tilt = dir * .52, yaw = .2 * spin * dir + band * 1.3, wide = R * (1 + .9 * (1 - k)) + (away > 0 ? away * .1 : 0), high = cy + (ground + .3) * (1 - k), ct = Math.cos(tilt), st = Math.sin(tilt), cw = Math.cos(yaw), sw = Math.sin(yaw);
        for (int i = 0; i <= n; i++) {
            double a = dir * (spin * 1.7 + band * 2.4 - i / (double) n * long0), c = Math.cos(a), s = Math.sin(a), x0 = c, y0 = s * st, z0 = s * ct, dx = -s * dir, dy = c * st * dir, dz = c * ct * dir; double wx = cx + (x0 * cw - z0 * sw) * wide, wy = high + y0 * wide, wz = cz + (x0 * sw + z0 * cw) * wide;
            PX[i] = vx(wx, wy, wz); PY[i] = vy(wx, wy, wz); PZ[i] = vz(wx, wy, wz); double tx = dx * cw - dz * sw, tz = dx * sw + dz * cw; TX[i] = vx(tx, dy, tz); TY[i] = vy(tx, dy, tz); TZ[i] = vz(tx, dy, tz);
        }
        core(n, 1, 0, long0 * R, (float) (.26 * thin * Math.min(1.5, R / 1.4)), now, lod);
    }
}
