package com.bleachmod.client.flow;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.common.visual.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.*;

/**
 * Draws every flow (RV-7): an opaque core that is the place where the head already was, and pieces on its shell.
 * Everything per piece is computed in view space over flat arrays, and nothing is allocated in the loops.
 * Two draw calls per style: cutout for core and pieces, additive for the head glow and the hit cut.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FlowRenderer {
    static final BufferBuilder SOLID_BUF = new BufferBuilder(1 << 18); private static final BufferBuilder GLOW_BUF = new BufferBuilder(1 << 14);
    /** Two casts at full detail; and the levels that have no pieces, or nothing at all. */
    private static final int SAMPLES = 72, MAX_PIECES = 2600, RIBBON = 2, HIDDEN = 3;
    /** From far away a body thinner than this is not worth its time. */
    private static final double THIN = .3;
    static final boolean QA = Boolean.getBoolean("bleachmod.fluxoQa") && !Boolean.getBoolean("bleachmod.fluxoQaBench");
    /** Share of the pieces kept from sixteen blocks on; they are bigger there, so the body stays full. */
    private static final float MIDDLE = .34F;
    private static final float GLOW_POWER = .36F;
    private static final Comparator<FlowCast> NEAREST = Comparator.comparingDouble(c -> c.far);
    private FlowRenderer() { }
    private static float profile(double u) { return LOOK.profile[(int) (u * FlowStyle.TONES)]; }

    // ---- frame ----
    private static final double[] RAW = new double[6];
    static final float[] PX = new float[SAMPLES + 1], PY = new float[SAMPLES + 1], PZ = new float[SAMPLES + 1], TX = new float[SAMPLES + 1], TY = new float[SAMPLES + 1], TZ = new float[SAMPLES + 1], NX = new float[SAMPLES + 1], NY = new float[SAMPLES + 1], NZ = new float[SAMPLES + 1], BX = new float[SAMPLES + 1], BY = new float[SAMPLES + 1], BZ = new float[SAMPLES + 1];
    // view matrix, camera, target and light in view space, constant normal
    static float m00, m01, m02, m10, m11, m12, m20, m21, m22, gx, gy, gz, glen, half, hx, hy, hz, ux, uy, uz; static double camX, camY, camZ;
    static FlowStyle LOOK; private static float share = 1;

    /** Counters of the last frame, for the QA capture: build and draw time in nanoseconds, pieces and vertices. */
    public static long buildNs, drawNs; public static int pieces, vertices;

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || FlowClient.CASTS.isEmpty()) return;
        var mc = Minecraft.getInstance(); if (mc.level == null) { FlowClient.CASTS.clear(); return; }
        long t0 = System.nanoTime(); pieces = 0; vertices = 0; float partial = e.getPartialTick(); double time = ImpactClock.now(partial); var cam = e.getCamera().getPosition(); view(cam.x, cam.y, cam.z, e.getPoseStack().last().pose());
        var casts = FlowClient.CASTS; for (int i = casts.size() - 1; i >= 0; i--) { var c = casts.get(i); if (time - c.start > c.end) casts.remove(i); else { c.now = time - c.start; c.follow(partial, c.now); c.far = distance(c); } }
        detail(casts, switch (mc.options.particles().get()) { case ALL -> 1F; case DECREASED -> .5F; case MINIMAL -> .15F; }); long drawing = 0;
        FlowStyle style = null;
        for (int k = 0; k < casts.size(); k++) { // one pass per style; casts of the same style share the two draw calls
            style = casts.get(k).style; boolean seen = false; for (int j = 0; j < k; j++) seen |= casts.get(j).style == style; if (seen) continue;
            begin(); for (var c : casts) if (c.style == style && c.lod < HIDDEN) { double raw = time - c.start; draw(c, raw, c.viewerFights && VisualComfort.hitPause() ? c.struck + HitPause.warp(raw - c.struck, HitPause.LIGHT) : raw); }
            long t = System.nanoTime(); style.solid.end(SOLID_BUF, RenderSystem.getVertexSorting()); style.glow.end(GLOW_BUF, RenderSystem.getVertexSorting()); drawing += System.nanoTime() - t;
        }
        drawNs = drawing; buildNs = System.nanoTime() - t0 - drawing;
    }
    private static void begin() { SOLID_BUF.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY); GLOW_BUF.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY); }
    private static void view(double x, double y, double z, Matrix4f m) {
        camX = x; camY = y; camZ = z; m00 = m.m00(); m01 = m.m01(); m02 = m.m02(); m10 = m.m10(); m11 = m.m11(); m12 = m.m12(); m20 = m.m20(); m21 = m.m21(); m22 = m.m22();
        ux = m10; uy = m11; uz = m12; float lx = .38F, ly = .8F, lz = -.46F; hx = m00 * lx + m10 * ly + m20 * lz; hy = m01 * lx + m11 * ly + m21 * lz; hz = m02 * lx + m12 * ly + m22 * lz;
    }
    /** The real loop without the drawing; see FlowClient.warm. */
    static void rehearse(FlowCast c, double now) {
        share = 1; view(4.2, 3, -5.2, BEHIND); c.lod = 0; begin(); draw(c, now, now);
        var a = SOLID_BUF.endOrDiscardIfEmpty(); if (a != null) a.release(); var b = GLOW_BUF.endOrDiscardIfEmpty(); if (b != null) b.release();
    }
    private static final Matrix4f BEHIND = new Matrix4f().rotationY((float) Math.PI);

    /** Nearest casts first; whatever does not fit under the ceiling drops a level, starting with the farthest. */
    private static void detail(List<FlowCast> casts, float particles) {
        share = particles; int left = MAX_PIECES;
        if (casts.size() > 1) casts.sort(NEAREST);
        for (var c : casts) {
            c.lod = c.far < 16 ? 0 : c.far < 32 ? 1 : c.far < 64 ? RIBBON : HIDDEN; int want = 0; for (var b : c.bodies) want += b.count; want = (int) (want * particles);
            while (c.lod < RIBBON) { int n = c.lod == 0 ? want : (int) (want * MIDDLE); if (n <= left) { left -= n; break; } c.lod++; }
        }
    }

    private static double distance(FlowCast c) { // to the owner-target segment
        if (c.timeline == FlowTimeline.PETAL_BLOOM) { double best = 1e9; for (var h : c.held) if (h.seen) best = Math.min(best, Math.sqrt(Mth.square(h.x - camX) + Mth.square(h.y - camY) + Mth.square(h.z - camZ))); return best; } // to the nearest captive
        double[] a = c.anchor; double dx = a[3] - a[0], dy = a[4] - a[1], dz = a[5] - a[2], px = camX - a[0], py = camY - a[1], pz = camZ - a[2], l = dx * dx + dy * dy + dz * dz, k = l < 1e-6 ? 0 : Mth.clamp((px * dx + py * dy + pz * dz) / l, 0, 1);
        px -= dx * k; py -= dy * k; pz -= dz * k; double d = Math.sqrt(px * px + py * py + pz * pz); return c.timeline == FlowTimeline.PETAL_GARDEN ? Math.max(0, d - 8) : d; // the garden comes to who stands outside of it
    }

    /** {@code raw} is real time and drives what answers the blow; {@code now} may be held by the hit pause and drives the bodies. */
    private static void draw(FlowCast c, double raw, double now) {
        int lod = c.lod; LOOK = c.style;
        aimAt(c.anchor[3] - camX, c.anchor[4] - camY, c.anchor[5] - camZ, c.half);
        for (int i = 0; i < FlowCast.CUES; i++) if (!c.cueDone[i] && raw >= c.cueAt[i] && c.cueAt[i] > -1) { c.cueDone[i] = true; if (lod < RIBBON) burst(c, i); }
        double since = raw - c.blocked, swell = since < 0 || since > 7 ? 0 : (VisualComfort.reducedMotion() ? .25 : .7) * Math.min(1, since / .7) * (1 - FlowStyle.smooth(since / 7)); // the wall takes the blow
        if (c.timeline == FlowTimeline.PETAL_GARDEN) { GardenRenderer.carpet(c, now, Math.max(.2F, share)); GardenRenderer.springs(c, now, lod, share); } else if (c.timeline == FlowTimeline.PETAL_BLOOM) GardenRenderer.spheres(c, now, lod, share);
        for (int k = 0; k < c.bodies.size(); k++) { var b = c.bodies.get(k);
            if (now <= b.born) continue; var path = b.path; path.advance(now); if (path.size() < 2 || lod == RIBBON && b.radius < THIN) continue;
            double headS = path.headArc(now), end = path.end(), over = Math.max(0, now - end), cut = over == 0 ? 0 : over * Math.max(1.2, path.headArc(end) - path.headArc(end - 1)); // once home, the rest keeps flowing into the hilt
            double visible = Math.min(b.length * (.55 + .45 * FlowStyle.smooth((now - b.born) / 12)), headS + cut); if (cut >= visible || visible < .05) continue;
            double speed = Math.max(.05, headS - path.headArc(now - 1)), squeeze = Mth.clamp(Math.pow(.95 / speed, .15), .88, 1.15), grow = (.2 + .8 * FlowStyle.smooth((now - b.born) / (c.timeline == FlowTimeline.PETAL_GARDEN ? 3 : 15))) * (1 - .5 * FlowStyle.smooth(over / 6)); float R = (float) (b.radius * squeeze * grow * (1 + swell));
            int n = lod == 0 ? c.bodies.size() > 4 ? 40 : SAMPLES : lod == 1 ? c.bodies.size() > 4 ? 18 : 30 : c.bodies.size() > 4 ? 10 : 14; float glow = GLOW_POWER * VisualComfort.flash(); curve(path, headS + cut, visible, n, now);
            core(n, lod == 0 && c.bodies.size() <= 4 ? 2 : 1, cut / visible, visible, R, now, lod);
            if (lod < RIBBON) { pieces(b, n, cut, headS + cut, visible, R, now, speed, grow, lod); if (over == 0) tip(R, (float) grow); if (over < 3 && glow > 0) glow(n, R, glow * (float) (Math.min(1, (now - b.born) / 5) * (1 - over / 3))); }
            if (over == 0 && lod < RIBBON) shed(c, b, path, headS, visible, speed, R, now);
            if (now > c.rests && lod < RIBBON) rest(c, b, path, headS + cut, cut, visible, now);
        }
        if (lod < RIBBON) { if (c.timeline.settles()) spring(c, now); strays(c, now, lod); cuts(c, raw); }
        if (QA) c.measure(raw);
    }
    /** Whom {@link #miss} keeps readable: the middle of the body, from the camera, and half its height. */
    static void aimAt(double wx, double wy, double wz, float tall) { gx = vx(wx, wy, wz); gy = vy(wx, wy, wz); gz = vz(wx, wy, wz); glen = (float) Math.sqrt(gx * gx + gy * gy + gz * gz); half = tall; }
    static float vx(double x, double y, double z) { return (float) (m00 * x + m10 * y + m20 * z); }
    static float vy(double x, double y, double z) { return (float) (m01 * x + m11 * y + m21 * z); }
    static float vz(double x, double y, double z) { return (float) (m02 * x + m12 * y + m22 * z); }

    /** Samples position, tangent and a twisted frame, head to tail, already in view space. */
    private static void curve(FlowPath path, double front, double visible, int n, double now) {
        double[] r = RAW;
        for (int i = 0; i <= n; i++) {
            double abs = front - i / (double) n * visible; path.sample(Math.max(0, abs), r, 0);
            double wx = r[0] - camX, wy = r[1] - camY, wz = r[2] - camZ; PX[i] = vx(wx, wy, wz); PY[i] = vy(wx, wy, wz); PZ[i] = vz(wx, wy, wz);
            float tx = vx(r[3], r[4], r[5]), ty = vy(r[3], r[4], r[5]), tz = vz(r[3], r[4], r[5]); TX[i] = tx; TY[i] = ty; TZ[i] = tz;
            // N = T x up
            double ax = r[4] * .07 - r[5], ay = r[5] * .13 - r[3] * .07, az = r[3] - r[4] * .13, l = Math.sqrt(ax * ax + ay * ay + az * az); if (l < .01) { ax = 1; ay = 0; az = 0; l = 1; } ax /= l; ay /= l; az /= l;
            float nx = vx(ax, ay, az), ny = vy(ax, ay, az), nz = vz(ax, ay, az), bx = ty * nz - tz * ny, by = tz * nx - tx * nz, bz = tx * ny - ty * nx, a = (float) (abs * .95 - now * .16), cs = Mth.cos(a), sn = Mth.sin(a);
            NX[i] = nx * cs + bx * sn; NY[i] = ny * cs + by * sn; NZ[i] = nz * cs + bz * sn; BX[i] = bx * cs - nx * sn; BY[i] = by * cs - ny * sn; BZ[i] = bz * cs - nz * sn;
        }
    }
    /** How far from the target a point appears on screen, in blocks at the target's distance. Large when the point is behind the target. */
    static float miss(float x, float y, float z) {
        float vx = gx / glen, vy = gy / glen, vz = gz / glen, along = x * vx + y * vy + z * vz; if (along > glen + .3F || along < .4F) return 9;
        float k = glen / along, a = (x - vx * along) * k, b = (y - vy * along) * k, c = (z - vz * along) * k, h = a * ux + b * uy + c * uz; // as seen at the target's distance
        h = h > half ? half : h < -half ? -half : h; a -= ux * h; b -= uy * h; c -= uz * h; return (float) Math.sqrt(a * a + b * b + c * c); // a capsule: head to feet, not only the chest
    }
    static float near(float x, float y, float z) { float d = (float) Math.sqrt(x * x + y * y + z * z); return d > 3F ? 1 : (float) FlowStyle.smooth((d - 1.3) / 1.7); }

    /** Opaque body under the petals: closes every gap. Cutout, so it needs no sorting. It narrows in front of the target and next to the camera. */
    static void core(int n, int step, double from, double visible, float R, double now, int lod) {
        float ax = 0, ay = 0, az = 0, aw = 0, bw = 0, cw = 0, au = 0, ar = 0, ag = 0, ab = 0; boolean open = false; float wide = lod == RIBBON ? 1.05F : .86F;
        for (int i = 0; i <= n; i += step) {
            double un = i / (double) n; if (un < from) continue; float x = PX[i], y = PY[i], z = PZ[i];
            float sx = TY[i] * z - TZ[i] * y, sy = TZ[i] * x - TX[i] * z, sz = TX[i] * y - TY[i] * x, l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-4F) { sx = 0; sy = 1; sz = 0; l = 1; }
            float w = profile(un) * R * wide * near(x, y, z) * near(x, y, z); float apart = miss(x, y, z); if (apart < 9) w = Math.min(w, Math.max(.05F, (apart - .28F) * (float) Math.sqrt((x * x + y * y + z * z)) / glen)); // the target stays readable
            w /= l; sx *= w; sy *= w; sz *= w;
            float u = (float) (-un * visible / 2.6 + now * .012); int k = (int) (un * FlowStyle.TONES); float shade = (float) (1 - .12 * FlowStyle.smooth((un - .2) / .2)), r = LOOK.r[k] * shade, g = LOOK.g[k] * shade, b = LOOK.b[k] * shade;
            if (open) { // two halves: bright ridge, darker edges, so the strip reads as a round body
                boolean head = i <= FlowStyle.HEAD * n; float e0 = head ? .94F : Math.max(.7F, .94F - (i / (float) n - FlowStyle.HEAD) * 2.4F), v0 = head ? .755F : .255F, v1 = head ? .875F : .5F, v2 = head ? .995F : .745F;
                v(SOLID_BUF, ax + aw, ay + bw, az + cw, ar * e0, ag * e0, ab * e0, au, v0); v(SOLID_BUF, x + sx, y + sy, z + sz, r * e0, g * e0, b * e0, u, v0); v(SOLID_BUF, x, y, z, r, g, b, u, v1); v(SOLID_BUF, ax, ay, az, ar, ag, ab, au, v1);
                v(SOLID_BUF, ax, ay, az, ar, ag, ab, au, v1); v(SOLID_BUF, x, y, z, r, g, b, u, v1); v(SOLID_BUF, x - sx, y - sy, z - sz, r * e0, g * e0, b * e0, u, v2); v(SOLID_BUF, ax - aw, ay - bw, az - cw, ar * e0, ag * e0, ab * e0, au, v2);
            }
            open = true; ax = x; ay = y; az = z; aw = sx; bw = sy; cw = sz; au = u; ar = r; ag = g; ab = b;
        }
    }

    private static void pieces(FlowBody b, int n, double cut, double front, double visible, float R, double now, double speed, double grow, int lod) {
        int count = (int) (b.count * share * (lod == 0 ? 1 : MIDDLE)); float bigger = lod == 0 ? 1 : 1.7F, stretch = (float) (1 + Mth.clamp((speed - .4) * .85, 0, 1.7)), vis = (float) visible, from = (float) (cut / visible), t = (float) now, sizeG = (float) (.8 + .2 * grow) * .094F * bigger;
        float[] q0 = b.q, cos = b.cos, sin = b.sin, rad = b.rad, slip = b.slip, spin = b.spin, phase = b.phase, size = b.size, skip = b.skip; float open = .5F + .13F * stretch, wave = (float) (front * 1.7 - now * .55);
        for (int i = 0; i < count; i++) {
            float u = q0[i] + t * slip[i]; u -= (int) u; if (u < from) continue;
            float li = u * n; int lo = (int) li; if (lo >= n) lo = n - 1; float f = li - lo; int hi = lo + 1;
            float cx = PX[lo] + (PX[hi] - PX[lo]) * f, cy = PY[lo] + (PY[hi] - PY[lo]) * f, cz = PZ[lo] + (PZ[hi] - PZ[lo]) * f, ca = cos[i], sa = sin[i];
            float rx = (NX[lo] + (NX[hi] - NX[lo]) * f) * ca + (BX[lo] + (BX[hi] - BX[lo]) * f) * sa, ry = (NY[lo] + (NY[hi] - NY[lo]) * f) * ca + (BY[lo] + (BY[hi] - BY[lo]) * f) * sa, rz = (NZ[lo] + (NZ[hi] - NZ[lo]) * f) * ca + (BZ[lo] + (BZ[hi] - BZ[lo]) * f) * sa;
            float ph = phase[i], r = rad[i] * profile(u) * R * (1 + .13F * Mth.sin(wave - u * vis * 1.7F + ph * .3F)); cx += rx * r; cy += ry * r; cz += rz * r;
            if (cz > .5F) continue; float d2 = cx * cx + cy * cy + cz * cz, close = 1; if (d2 < 10.2F) { if (d2 < 2.3F) continue; close = near(cx, cy, cz); }
            if (skip[i] < .9F && miss(cx, cy, cz) < open) continue; // the target stays readable
            float fl = .2F * Mth.sin(t * .8F + ph) * Math.min(1, u * 6), lx = TX[lo] + (TX[hi] - TX[lo]) * f + rx * fl, ly = TY[lo] + (TY[hi] - TY[lo]) * f + ry * fl, lz = TZ[lo] + (TZ[hi] - TZ[lo]) * f + rz * fl;
            float k = 1 / (float) Math.sqrt(lx * lx + ly * ly + lz * lz); lx *= k; ly *= k; lz *= k;
            float edge = Math.min(1, Math.min(u * 16, (1 - u) * 8)), s = size[i] * sizeG * (.45F + .55F * edge) * close;
            piece(cx, cy, cz, lx, ly, lz, rx, ry, rz, ph + t * spin[i], s * stretch, s * .92F, b.sprite[i], u, rad[i]); pieces++;
        }
    }
    /** The point: two long pieces crossed on the very end of the head, so it stays sharp when it comes straight at the camera. */
    private static void tip(float R, float grow) {
        float x = PX[0], y = PY[0], z = PZ[0], close = near(x, y, z); if (z > 0 || close < .1F) return; close *= close; float l = R * .85F * close, w = R * .24F * close, ahead = l * .35F; x += TX[0] * ahead; y += TY[0] * ahead; z += TZ[0] * ahead;
        piece(x, y, z, TX[0], TY[0], TZ[0], NX[0], NY[0], NZ[0], 0, l * grow, w, 1, 0, 1); piece(x, y, z, TX[0], TY[0], TZ[0], NX[0], NY[0], NZ[0], 1.5708F, l * grow, w, 1, 0, 1); pieces += 2;
    }
    /** l: long axis (unit); r: any vector not parallel to it, to build the plane; roll turns the petal around l. */
    static void piece(float x, float y, float z, float lx, float ly, float lz, float rx, float ry, float rz, float roll, float sl, float sw, int sprite, float u, float rad) {
        float ax = ly * rz - lz * ry, ay = lz * rx - lx * rz, az = lx * ry - ly * rx, k = 1 / (float) Math.sqrt(ax * ax + ay * ay + az * az + 1e-9F); ax *= k; ay *= k; az *= k;
        float bx = ay * lz - az * ly, by = az * lx - ax * lz, bz = ax * ly - ay * lx, c = Mth.cos(roll), s = Mth.sin(roll), wx = (ax * c + bx * s) * sw, wy = (ay * c + by * s) * sw, wz = (az * c + bz * s) * sw;
        float lit = Math.abs((ax * s - bx * c) * hx + (ay * s - by * c) * hy + (az * s - bz * c) * hz); int t = (int) (u * FlowStyle.TONES);
        float dark = (1 - lit) * .46F * (1.15F - .5F * rad) * (u < .2F ? .18F + .82F * u * 5 * u * 5 : 1), keep = 1 - dark, cr = LOOK.r[t] * keep + LOOK.shadeR * dark, cg = LOOK.g[t] * keep + LOOK.shadeG * dark, cb = LOOK.b[t] * keep + LOOK.shadeB * dark;
        if (lit > .985F) { cr += (1 - cr) * .6F; cg += (1 - cg) * .6F; cb += (1 - cb) * .6F; }
        lx *= sl; ly *= sl; lz *= sl; float u0 = sprite * .0625F, u1 = u0 + .0625F, v0 = u < FlowStyle.HEAD ? .125F : 0, v1 = v0 + .125F;
        v(SOLID_BUF, x - lx + wx, y - ly + wy, z - lz + wz, cr, cg, cb, u0, v1); v(SOLID_BUF, x - lx - wx, y - ly - wy, z - lz - wz, cr, cg, cb, u1, v1); v(SOLID_BUF, x + lx - wx, y + ly - wy, z + lz - wz, cr, cg, cb, u1, v0); v(SOLID_BUF, x + lx + wx, y + ly + wy, z + lz + wz, cr, cg, cb, u0, v0);
    }
    static void v(BufferBuilder o, float x, float y, float z, float r, float g, float b, float u, float v) { o.vertex(x, y, z, r, g, b, 1, u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, ux, uy, uz); vertices++; }

    /** Soft light around the head only: the brightest part of the flow, but it dims in front of the target instead of flashing over it. */
    private static void glow(int n, float R, float power) {
        int last = Math.max(3, (int) (n * .26)); boolean open = false; float ax = 0, ay = 0, az = 0, aw = 0, bw = 0, cw = 0, ac = 0, au = 0;
        for (int i = -1; i <= last; i++) {
            int j = Math.max(0, i); float ext = i < 0 ? R * .7F : 0, x = PX[j] + TX[j] * ext, y = PY[j] + TY[j] * ext, z = PZ[j] + TZ[j] * ext, un = j / (float) last;
            float sx = TY[j] * z - TZ[j] * y, sy = TZ[j] * x - TX[j] * z, sz = TX[j] * y - TY[j] * x, l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-4F) { sx = 0; sy = 1; sz = 0; l = 1; }
            float side = l / (float) Math.sqrt(x * x + y * y + z * z + 1e-6F), w = R * (i < 0 ? .5F : 1.1F + 1.1F * Mth.sin(Math.min(1, un * 1.6F) * 1.5708F)) / l; sx *= w; sy *= w; sz *= w;
            float c = i < 0 ? 0 : power * (float) FlowStyle.smooth((side - .2) / .5) * (1 - un) * Math.min(1, (x * x + y * y + z * z) / 49) * (float) (.2 + .8 * FlowStyle.smooth((miss(x, y, z) - .5) / 1.2)), u = .18F * (1 - un);
            if (open) { g(x + sx, y + sy, z + sz, c, u, 0); g(x - sx, y - sy, z - sz, c, u, 1); g(ax - aw, ay - bw, az - cw, ac, au, 1); g(ax + aw, ay + bw, az + cw, ac, au, 0); }
            open = true; ax = x; ay = y; az = z; aw = sx; bw = sy; cw = sz; ac = c; au = u;
        }
        int j = Math.max(1, n / 14); float x = PX[j], y = PY[j], z = PZ[j], far = Math.min(1, (float) Math.sqrt(x * x + y * y + z * z) / 7), s = R * 2.1F, c = power * .5F * far * far * (float) (.12 + .88 * FlowStyle.smooth((miss(x, y, z) - .6) / 1.2)), d = (float) Math.sqrt(x * x + y * y + z * z) + 1e-4F, pull = Math.min(R, d * .3F) / d; x -= x * pull; y -= y * pull; z -= z * pull;
        g(x - s, y - s, z, c, .5F, 1); g(x + s, y - s, z, c, .746F, 1); g(x + s, y + s, z, c, .746F, 0); g(x - s, y + s, z, c, .5F, 0);
    }
    private static void g(float x, float y, float z, float c, float u, float v) { GLOW_BUF.vertex(x, y, z, c, c * LOOK.glowG, c * LOOK.glowB, 1, u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, ux, uy, uz); vertices++; }

    // ---- loose pieces ----
    private static void shed(FlowCast c, FlowBody b, FlowPath path, double headS, double visible, double speed, float R, double now) {
        double[] a = RAW;
        while (b.lastShed < now) { b.lastShed += 1 / (b.shedRate * (.6 + speed) * (VisualComfort.reducedMotion() ? .5 : 1)); double q = .12 + .8 * c.random.nextDouble(), abs = headS - q * visible; if (abs < .3) continue; path.sample(abs, a, 0); double s = profile(q) * R, k = .16 + .2 * speed * c.random.nextDouble();
            c.stray(a[0] + c.spread(s), a[1] + c.spread(s), a[2] + c.spread(s), a[3] * k + c.spread(.05), a[4] * k + c.spread(.05), a[5] * k + c.spread(.05), now, 13 + c.random.nextFloat() * 16, (float) q); }
    }
    /** While the mass gathers, loose petals keep coming out of the ground at both sides of the caster and turn upwards. */
    private static void spring(FlowCast c, double now) {
        double[] born = c.stage.firstPerson ? PetalChoreography.BORN_IN_SIGHT : PetalChoreography.BORN; double fx = c.anchor[FlowPath.FACE], fz = c.anchor[FlowPath.FACE + 1];
        while (c.sprung < Math.min(now, Math.min(c.rests, FlowTimeline.CUT_SWEEP + 1))) { c.sprung += 1 / (11 * Math.max(.15, share) * (VisualComfort.reducedMotion() ? .5 : 1)); double a = c.random.nextDouble() * Math.PI * 2, r = .25 + .75 * Math.sqrt(c.random.nextDouble()), ahead = born[0] + Math.cos(a) * r, left = born[1] * (c.random.nextBoolean() ? 1 : -1) + Math.sin(a) * r;
            c.stray(c.anchor[0] + fx * ahead + fz * left, c.anchor[1] + .04, c.anchor[2] + fz * ahead - fx * left, -Math.sin(a) * .09, .16 + .2 * c.random.nextDouble(), Math.cos(a) * .09, now, 11 + c.random.nextFloat() * 9, .1F + .5F * c.random.nextFloat()); }
    }
    /** What runs low over the ground leaves petals on it, a little to the sides, still sliding the way it went. */
    private static void rest(FlowCast c, FlowBody b, FlowPath path, double front, double cut, double visible, double now) {
        double[] a = RAW; if (b.lastRest < c.rests) b.lastRest = c.rests;
        while (b.lastRest < now) { b.lastRest += 1 / (b.radius * 26 * Math.max(.15, share)); double abs = front - cut - c.random.nextDouble() * (visible - cut); if (abs < .3) continue; path.sample(abs, a, 0); if (a[1] - c.anchor[1] > 1.3) continue;
            double k = .05 + .16 * c.random.nextDouble(); c.lay(a[0] + c.spread(1.7), a[1], a[2] + c.spread(1.7), a[3] * k + c.spread(.05), a[5] * k + c.spread(.05), now); }
    }
    /** The blow leaves in the direction the head was going: that is what reads as a cut, not a pop. */
    private static void burst(FlowCast c, int cue) {
        var body = Minecraft.getInstance().level.getEntity(c.cueOn[cue]); if (body == null) return; double t = c.cueAt[cue], h = body.getBbHeight(), x = body.getX(), y = body.getY() + h * .58, z = body.getZ(), ax = c.cueX[cue], ay = c.cueY[cue], az = c.cueZ[cue];
        GroundGlyph.mark(GroundGlyph.CUT, body.position(), 1.1, Math.atan2(az, ax), 0, (int) t);
        for (int i = VisualComfort.reducedMotion() ? 17 : 0; i < 34; i++) { double k = .35 + .75 * c.random.nextDouble(); c.stray(x + c.spread(.35), y + c.spread(.35), z + c.spread(.35), ax * k + c.spread(.26), ay * k + c.spread(.26), az * k + c.spread(.26), t, 9 + c.random.nextFloat() * 14, .06F + .4F * c.random.nextFloat()); }
    }
    private static void strays(FlowCast c, double now, int lod) {
        for (int i = 0; i < FlowCast.STRAYS; i += lod + 1) {
            float a = (float) (now - c.born[i]), life = c.life[i]; if (a > life || a < 0) continue; float ph = c.ph[i], e = (float) Math.exp(-.16 * a), k = (1 - e) / .16F;
            if (c.flat[i]) { // on the ground: slides, stops, and closes up at the end
                double lx = c.sx[i] + c.vx[i] * k - camX, ly = c.sy[i] - camY, lz = c.sz[i] + c.vz[i] * k - camZ; float x = vx(lx, ly, lz), y = vy(lx, ly, lz), z = vz(lx, ly, lz); if (z > 0) continue; float close = near(x, y, z); if (close < .05F) continue;
                float turn = ph + c.spin[i] * 2 * (1 - e), s = close * c.size[i] * .1F * Math.min(1, a * .5F) * Math.min(1, (life - a) / (life * .35F)) * (lod == 0 ? 1 : 1.5F), dx = Mth.cos(turn), dz = Mth.sin(turn); piece(x, y, z, vx(dx, 0, dz), vy(dx, 0, dz), vz(dx, 0, dz), ux, uy, uz, .12F * Mth.sin(ph * 5), s * 1.2F, s, i & 3, c.tone[i], .9F); pieces++; continue;
            }
            double wx = c.sx[i] + c.vx[i] * k + Mth.sin(a * .33F + ph) * .012F * a - camX, wy = c.sy[i] + c.vy[i] * k - .0016F * a * a - camY, wz = c.sz[i] + c.vz[i] * k + Mth.cos(a * .27F + ph) * .012F * a - camZ;
            float x = vx(wx, wy, wz), y = vy(wx, wy, wz), z = vz(wx, wy, wz); if (z > 0) continue; float close = near(x, y, z); if (close < .05F) continue;
            float dx = c.vx[i] * e + Mth.cos(a * .33F + ph) * .02F, dy = c.vy[i] * e - .02F, dz = c.vz[i] * e + Mth.sin(a * .29F + ph) * .02F, l = 1 / (float) Math.sqrt(dx * dx + dy * dy + dz * dz + 1e-9F); dx *= l; dy *= l; dz *= l;
            float s = close * c.size[i] * .088F * Math.min(1, (life - a) / (life * .35F)) * (lod == 0 ? 1 : 1.5F); piece(x, y, z, vx(dx, dy, dz), vy(dx, dy, dz), vz(dx, dy, dz), vx(.2, 1, .1), vy(.2, 1, .1), vz(.2, 1, .1), ph + a * c.spin[i], s * (1 + e * .8F), s * .9F, i & 3, c.tone[i], .8F); pieces++;
        }
    }
    /** Hit cue: one thin cut across whoever was really hurt, 4 ticks; a line, never a disc. It is at full length on the frame of the damage. */
    private static void cuts(FlowCast c, double now) {
        float partial = Minecraft.getInstance().getFrameTime();
        for (int i = 0; i < FlowCast.CUES; i++) {
            double a = now - c.cueAt[i]; if (a < 0 || a > 4) continue; var body = Minecraft.getInstance().level.getEntity(c.cueOn[i]); if (body == null) continue;
            line(a, Mth.lerp(partial, body.xo, body.getX()) - camX, Mth.lerp(partial, body.yo, body.getY()) + body.getBbHeight() * .58 - camY, Mth.lerp(partial, body.zo, body.getZ()) - camZ, c.cueX[i], c.cueY[i], c.cueZ[i]);
        }
        double a = now - c.blocked; if (a >= 0 && a <= 4) line(a, c.blockX - camX, c.blockY - camY, c.blockZ - camZ, -c.anchor[FlowPath.FACE + 1] * .8 * c.blockTilt, .6, c.anchor[FlowPath.FACE] * .8 * c.blockTilt); // where the wall was hit
    }
    /** Close to the camera it shrinks: it marks a place, it never crosses the screen. */
    private static void line(double a, double wx0, double wy0, double wz0, double wayX, double wayY, double wayZ) {
        float tx = vx(wx0, wy0, wz0), ty = vy(wx0, wy0, wz0), tz = vz(wx0, wy0, wz0), tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz); if (tl < .5F) return;
        float dx = vx(wayX, wayY, wayZ), dy = vy(wayX, wayY, wayZ), dz = vz(wayX, wayY, wayZ), qx = tx / tl, qy = ty / tl, qz = tz / tl, k = dx * qx + dy * qy + dz * qz; dx -= qx * k; dy -= qy * k; dz -= qz * k;
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz); if (l < .15F) { dx = .5F; dy = .87F; dz = 0; l = 1; } dx /= l; dy /= l; dz /= l; float wx = dy * qz - dz * qy, wy = dz * qx - dx * qz, wz = dx * qy - dy * qx;
        float close = (float) FlowStyle.smooth((a - 1.2) / 2.8), size = Math.min(1, tl * tl / 16), pull = Math.min(.7F, tl * .15F), len = 1.35F * size * (float) (.72 + .28 * FlowStyle.smooth(a / .8)), wid = .12F * size * (1 - close), mx = tx - qx * pull + dx * close * .7F * size, my = ty - qy * pull + dy * close * .7F * size, mz = tz - qz * pull + dz * close * .7F * size, back = len * (1 - close * .6F); wx *= wid; wy *= wid; wz *= wid; float u0 = 52 / 128F, u1 = 60 / 128F, bright = VisualComfort.flash() > 0 ? 1 : .6F;
        g(mx - dx * back + wx, my - dy * back + wy, mz - dz * back + wz, bright, u0, 1); g(mx - dx * back - wx, my - dy * back - wy, mz - dz * back - wz, bright, u1, 1); g(mx + dx * len - wx, my + dy * len - wy, mz + dz * len - wz, bright, u1, 0); g(mx + dx * len + wx, my + dy * len + wy, mz + dz * len + wz, bright, u0, 0);
    }
}
