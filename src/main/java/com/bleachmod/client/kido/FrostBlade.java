package com.bleachmod.client.kido;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import org.joml.*;
import java.lang.Math;

/**
 * Frost on the blade while the coat lasts: a crust on its faces and thirty bristles on its back. It goes back from the point to the guard, so what is left of it is what is left of the protection.
 * It is drawn where the item is, in both views, with a plain entity type that every shader pack knows. The shape of the blade is read from its own model: a longer or more curved one needs nothing here.
 */
public final class FrostBlade {
    private static final RenderType WHITE = RenderType.entityCutoutNoCull(new ResourceLocation("textures/misc/white.png"));
    private static final KidoMesh RIME = KidoMesh.of("rime"), CRUST = KidoMesh.of("crust"), TUFT = KidoMesh.of("tuft");
    private static final int BINS = 24; /** Pixels of the model, along the blade: where the frost begins. */ private static final double GUARD = 8;
    /** The frost never gets darker than this block light. */ private static final int LEAST_LIGHT = 7;
    private static BakedModel measured; private static double top; private static final double[] back = new double[BINS], edge = new double[BINS], flat = new double[BINS];
    private FrostBlade() { }

    /** From the item renderer, before the item is drawn. */
    public static void item(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(who instanceof Player p) || stack != p.getMainHandItem()) return; boolean near = context.firstPerson(); if (!near && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
        var mc = Minecraft.getInstance(); double k = FrostArts.rime(p.getId(), mc.getFrameTime()); if (k <= .02 || p.isInvisible() || !near && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(p.position()) > 24 * 24 || !PlayerCapability.get(p).map(d -> CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity())).orElse(false)) return;
        long began = System.nanoTime(); var model = mc.getItemRenderer().getModel(stack, p.level(), p, 0); if (model != measured) measure(model); if (top < GUARD + 4) return;
        pose.pushPose(); model.getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5F, -.5F, -.5F); var m = pose.last().pose(); var out = buffers.getBuffer(WHITE); int lit = LightTexture.pack(Math.max(LEAST_LIGHT, LightTexture.block(light)), LightTexture.sky(light)); double fat = near ? 1.3 : 1.15;
        blade(CRUST, m, out, lit, k, 1, 0); blade(RIME, m, out, lit, k, fat, 0); blade(RIME, m, out, lit, k, fat, near ? .09 : .13); pose.popPose(); FrostArts.worn += System.nanoTime() - began;
    }
    private static final float[] X = new float[512], Y = new float[512], Z = new float[512]; private static final Vector3f P = new Vector3f();
    private static void blade(KidoMesh q, Matrix4f m, VertexConsumer out, int lit, double k, double fat, double ink) {
        double long_ = top - .3 - GUARD; boolean crust = q == CRUST;
        for (int i = 0; i < q.vertices; i++) {
            double s = q.last[i], g = Math.max(0, Math.min(1, (k - s) * 7)), along = s + (q.at[i * 3] - s) * (crust ? 1 : (.4 + .6 * g) * fat), h = q.at[i * 3 + 1], z = q.at[i * 3 + 2]; int bin = (int) Math.max(0, Math.min(BINS - 1, s * BINS)); double u = GUARD + long_ * Math.min(1, along), w = back[bin], wide = w - edge[bin];
            if (crust) { w += h * wide * (h > 0 ? .5 : .8 * g); z *= flat[bin] + .035; } else { w += h * .82 * fat * g + (h < 0 ? 0 : .02); z *= .34 * fat; }
            if (ink > 0) { double grow = ink * q.ink[i]; along = q.normal[i * 3] * grow; u += along; w += q.normal[i * 3 + 1] * grow; z += q.normal[i * 3 + 2] * grow; }
            u -= 8; w -= 8; P.set((float) ((8 + (u + w) * .70710678) / 16), (float) ((8 + (u - w) * .70710678) / 16), (float) ((8 + z) / 16)).mulPosition(m); X[i] = P.x; Y[i] = P.y; Z[i] = P.z;
        }
        send(q, out, lit, k, ink > 0, true);
    }
    /** Bristles along an edge of a body, from one place to another, that stand {@code high} on it; in pixels of the part the pose is at. */
    public static void tuft(PoseStack pose, MultiBufferSource buffers, int light, float x0, float y0, float z0, float x1, float y1, float z1, float ux, float uy, float uz, float high, float grown) {
        if (grown <= .05F) return; var m = pose.last().pose(); var out = buffers.getBuffer(WHITE); int lit = LightTexture.pack(Math.max(LEAST_LIGHT, LightTexture.block(light)), LightTexture.sky(light)); float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), cx = (dy * uz - dz * uy) / l, cy = (dz * ux - dx * uz) / l, cz = (dx * uy - dy * ux) / l;
        for (int ink = 0; ink < 2; ink++) { for (int i = 0; i < TUFT.vertices; i++) {
            float grow = ink == 0 ? 0 : .11F * TUFT.ink[i], a = TUFT.at[i * 3], h = TUFT.at[i * 3 + 1] * high * grown + TUFT.normal[i * 3 + 1] * grow, z = TUFT.at[i * 3 + 2] * .9F + TUFT.normal[i * 3 + 2] * grow, g = TUFT.normal[i * 3] * grow / l; a += g;
            P.set((x0 + dx * a + ux * h + cx * z) / 16, (y0 + dy * a + uy * h + cy * z) / 16, (z0 + dz * a + uz * h + cz * z) / 16).mulPosition(m); X[i] = P.x; Y[i] = P.y; Z[i] = P.z; }
            send(TUFT, out, lit, 2, ink > 0, false); }
    }
    /** The outline is the same shape a little bigger, of which only the inside is sent: here the eye is at the origin of the pose. */
    private static void send(KidoMesh q, VertexConsumer out, int lit, double k, boolean ink, boolean mirrored) {
        var up = new Vector3f(0, 1, 0).mul(new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).transpose()); int[] c = q.corners; // lit as what looks up: frost is never in the shade of its own blade
        for (int f = 0; f < c.length; f += 4) {
            int a = c[f], b = c[f + 1], d = c[f + 2], e = c[f + 3]; if (q.last[a] >= k) continue;
            if (ink) { float ex = X[d] - X[a], ey = Y[d] - Y[a], ez = Z[d] - Z[a], hx = X[e] - X[b], hy = Y[e] - Y[b], hz = Z[e] - Z[b], face = (ey * hz - ez * hy) * X[a] + (ez * hx - ex * hz) * Y[a] + (ex * hy - ey * hx) * Z[a]; if (face < 0 != mirrored) continue; }
            for (int i = f; i < f + 4; i++) { int v = c[i]; float heat = q.heat[v]; int color = ink ? 0x14202E : heat > .7F ? 0xFBFDFF : 0xD5E6F2; out.vertex(X[v], Y[v], Z[v], (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1, .5F, .5F, OverlayTexture.NO_OVERLAY, lit, up.x, up.y, up.z); }
        }
    }

    /** Where the back, the edge and the faces of this blade are, from its faces: x and y of the model turned back by the 45 degrees it is laid at. */
    private static void measure(BakedModel model) {
        measured = model; top = 0; java.util.Arrays.fill(back, -99); java.util.Arrays.fill(edge, 99); java.util.Arrays.fill(flat, 0); var all = model.getQuads(null, null, RandomSource.create(1)); double[] u = new double[4], w = new double[4];
        for (int pass = 0; pass < 2; pass++) for (var quad : all) {
            int[] v = quad.getVertices(); int stride = v.length / 4; double low = 1e9, high = -1e9, b = -1e9, e = 1e9, z = 0; for (int i = 0; i < 4; i++) { double x = Float.intBitsToFloat(v[i * stride]) * 16 - 8, y = Float.intBitsToFloat(v[i * stride + 1]) * 16 - 8; u[i] = 8 + (x + y) * .70710678; w[i] = 8 + (x - y) * .70710678; low = Math.min(low, u[i]); high = Math.max(high, u[i]); b = Math.max(b, w[i]); e = Math.min(e, w[i]); z = Math.max(z, Math.abs(Float.intBitsToFloat(v[i * stride + 2]) * 16 - 8)); }
            if (pass == 0) { top = Math.max(top, high); continue; } if (high < GUARD || low < GUARD - 1) continue; // what crosses the guard is not the blade
            for (int i = 0; i < BINS; i++) { double at = GUARD + (top - GUARD) * (i + .5) / BINS; if (at < low - .3 || at > high + .3) continue; back[i] = Math.max(back[i], b); edge[i] = Math.min(edge[i], e); flat[i] = Math.max(flat[i], z); }
        }
        for (int i = 0; i < BINS; i++) if (back[i] < -90) { back[i] = i > 0 ? back[i - 1] : 8.6; edge[i] = i > 0 ? edge[i - 1] : 7.4; flat[i] = i > 0 ? flat[i - 1] : .25; }
    }
}
