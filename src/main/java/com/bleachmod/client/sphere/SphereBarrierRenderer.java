package com.bleachmod.client.sphere;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * The barrier around a player who uses the orb. Seen from outside it is a sphere in the world, cut by ground and
 * blocks; in first person it is drawn by the angle from the sight, so the centre stays readable. No shader of its own.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SphereBarrierRenderer {
    private static final ResourceLocation WEAK = Reference.id("textures/effect/reishukaku_weak.png");
    private static final int LON = 24, LAT = 12;
    /** Film, rim blue, white, cyan and the pale core of the barrier, then cracks and sparks. */
    private static final int FILM = 0xAFCDF5, BLUE = 0x7FA6DC, WHITE = 0xF6FBFF, CYAN = 0x5FE0F7, GLARE = 0x4FCDF0,
            PALE = 0xF4FDFF, RIM = 0xE9FCFF, CRACK = 0x266E96, SPARK = 0xFFE066;

    private SphereBarrierRenderer() {}

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        boolean world = event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES;
        boolean sight = event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL;
        var mc = Minecraft.getInstance();
        if (!world && !sight || SphereClient.ORBS.isEmpty() || mc.level == null || mc.player == null) return;
        float partial = event.getPartialTick();
        var camera = event.getCamera().getPosition();
        float night = 1F - .3F * Mth.clamp(1F - (mc.level.getSkyDarken(partial) - .2F) / .8F, 0F, 1F);
        var view = RenderSystem.getModelViewStack();
        view.pushPose();
        if (world) view.mulPoseMatrix(event.getPoseStack().last().pose());
        else view.setIdentity();
        RenderSystem.applyModelViewMatrix();
        // Focal length in screen pixels, so rims keep their width in pixels.
        float focal = event.getProjectionMatrix().m11() * mc.getWindow().getHeight() / 2F;
        for (var entry : SphereClient.ORBS.entrySet()) {
            if (!(mc.level.getEntity(entry.getKey()) instanceof Player player) || player.isInvisible()) continue;
            var orb = entry.getValue();
            boolean self = player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
            float force = orb.force(partial), radius = orb.radius(partial);
            Vec3 feet = player.getPosition(partial).subtract(camera);
            if (sight) {
                if (self) SphereSight.render(orb, force, night, focal, partial);
                continue;
            }
            double distance = feet.length();
            if (distance > 64 && !self || force <= 0 && orb.burst <= 0) continue;
            float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
            if (orb.burst > 0) burst(orb, feet, night, focal, partial);
            if (force <= 0 || radius <= 0) continue;
            int state = orb.state(force);
            Vector3f center = new Vector3f((float) feet.x, (float) feet.y + SphereClient.centerHeight(radius), (float) feet.z);
            float strength = state > 0 ? Math.min(1F, (orb.over + partial) / 6F) : 1F;
            if (state > 0 && VisualComfort.flash() > 0) ground(feet, radius, night * strength);
            if (self) continue;
            boolean near = distance <= 32;
            if (near) shell(center, radius, state, yaw, night, strength);
            rim(center, radius, state, night * strength, focal, near);
            if (near && SphereClient.using(player)) {
                Vector3f hands = new Vector3f((float) (feet.x - Math.sin(yaw) * .42), (float) feet.y + .98F,
                        (float) (feet.z + Math.cos(yaw) * .42));
                hands.sub(new Vector3f(hands).normalize(.25F));
                billboardGlow(hands, state >= 0 ? .75F : .5F, state < 0 ? .35F : state == 0 ? .6F : .9F);
            }
        }
        view.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private static Vector3f[] basis(Vector3f towards) {
        Vector3f n = new Vector3f(towards).normalize();
        Vector3f right = new Vector3f(n).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-5F) right.set(1, 0, 0);
        right.normalize();
        return new Vector3f[]{right, new Vector3f(right).cross(n).normalize()};
    }

    private static void billboardGlow(Vector3f at, float radius, float alpha) {
        Vector3f[] b = basis(at);
        SphereDraw.state(true, true);
        var buffer = SphereDraw.quads();
        int sides = 20;
        for (int ring = 0; ring < 4; ring++) for (int i = 0; i < sides; i++) {
            double a = i * Math.PI * 2 / sides, c = (i + 1) * Math.PI * 2 / sides;
            float r0 = ring / 4F, r1 = (ring + 1) / 4F;
            SphereDraw.vertex(buffer, on(at, b, a, r0 * radius), 0xCFE6FF, (1 - r0) * (1 - r0) * alpha);
            SphereDraw.vertex(buffer, on(at, b, a, r1 * radius), 0xCFE6FF, (1 - r1) * (1 - r1) * alpha);
            SphereDraw.vertex(buffer, on(at, b, c, r1 * radius), 0xCFE6FF, (1 - r1) * (1 - r1) * alpha);
            SphereDraw.vertex(buffer, on(at, b, c, r0 * radius), 0xCFE6FF, (1 - r0) * (1 - r0) * alpha);
        }
        SphereDraw.end();
        SphereDraw.restore();
    }

    private static Vector3f on(Vector3f center, Vector3f[] b, double angle, float radius) {
        float c = (float) Math.cos(angle) * radius, s = (float) Math.sin(angle) * radius;
        return new Vector3f(center.x + b[0].x * c + b[1].x * s, center.y + b[0].y * c + b[1].y * s, center.z + b[0].z * c + b[1].z * s);
    }

    /** The surface, far half first. */
    private static void shell(Vector3f center, float radius, int state, float yaw, float night, float strength) {
        float flash = VisualComfort.flash();
        if (state > 0 && flash <= 0) return;
        float cap = flash >= 1 ? 1F : .35F;
        for (int pass = 0; pass < 2; pass++) {
            boolean front = pass == 1;
            SphereDraw.state(false, true);
            BufferBuilder buffer;
            if (state < 0) {
                RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
                RenderSystem.setShaderTexture(0, WEAK);
                buffer = Tesselator.getInstance().getBuilder();
                buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            } else buffer = SphereDraw.quads();
            for (int lat = 0; lat < LAT; lat++) for (int lon = 0; lon < LON; lon++) {
                Vector3f middle = direction(lon + .5F, lat + .5F, yaw);
                Vector3f point = new Vector3f(middle).mul(radius).add(center);
                if (middle.dot(point) < 0 != front) continue;
                for (int corner = 0; corner < 4; corner++) {
                    int i = lon + (corner == 1 || corner == 2 ? 1 : 0), j = lat + (corner >= 2 ? 1 : 0);
                    Vector3f n = direction(i, j, yaw);
                    Vector3f p = new Vector3f(n).mul(radius).add(center);
                    float facing = Math.abs(n.dot(new Vector3f(p).normalize()));
                    float k = facing * facing;
                    if (state < 0) {
                        buffer.vertex(p.x, p.y, p.z).color(255, 255, 255, Math.round(255 * .95F * night * (front ? 1F : .55F)))
                                .uv(i / (float) LON, j / (float) LAT).endVertex();
                    } else if (state == 0) {
                        SphereDraw.vertex(buffer, p, FILM, (.2F + .16F * (1 - k)) * night);
                    } else {
                        float w = Math.min(1F, k * 1.9F);
                        SphereDraw.vertex(buffer, p, mix(CYAN, PALE, w), Math.min(cap, .74F) * night * strength);
                    }
                }
            }
            SphereDraw.end();
            SphereDraw.restore();
        }
    }

    /** Point of the unit sphere in the body frame: column 0 is straight behind, row 0 the top. */
    private static Vector3f direction(float lon, float lat, float yaw) {
        float az = (lon / LON - .5F) * Mth.TWO_PI, el = (.5F - lat / LAT) * Mth.PI;
        float x = Mth.cos(el) * Mth.sin(az), z = Mth.cos(el) * Mth.cos(az);
        float sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        return new Vector3f(x * cos - z * sin, Mth.sin(el), x * sin + z * cos);
    }

    static int mix(int a, int b, float t) {
        int r = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int g = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int blue = Math.round(Mth.lerp(t, a & 255, b & 255));
        return r << 16 | g << 8 | blue;
    }

    /** What faces the camera at the edge of the sphere: the white outline and its shines, or the glare and cracks. */
    private static void rim(Vector3f center, float radius, int state, float alpha, float focal, boolean near) {
        float distance = center.length();
        if (distance <= radius * 1.02F || state < 0 && near) return;
        float shrink = radius * radius / (distance * distance);
        Vector3f c = new Vector3f(center).mul(1 - shrink);
        float r = radius * (float) Math.sqrt(1 - shrink);
        Vector3f[] b = basis(c);
        float pixel = c.length() / focal;
        boolean off = VisualComfort.flash() <= 0;
        SphereDraw.state(false, true);
        var buffer = SphereDraw.quads();
        if (state < 0) {
            arc(buffer, c, b, r, 2.2F * pixel, 40, 300, WHITE, .95F * alpha);
        } else if (state == 0) {
            arc(buffer, c, b, r * .987F, 2.2F * pixel, 0, 360, WHITE, .95F * alpha);
            arc(buffer, c, b, r * 1.002F, 1.6F * pixel, 0, 360, BLUE, .8F * alpha);
            if (near) {
                shine(buffer, c, b, r, 112, 168, alpha);
                shine(buffer, c, b, r, -62, -18, alpha);
            }
        } else {
            arc(buffer, c, b, r * .985F, 2.4F * pixel, 0, 360, off ? CYAN : RIM, .9F * alpha);
        }
        SphereDraw.end();
        SphereDraw.restore();
        if (state <= 0 || off || !near) return;
        float cap = VisualComfort.flash() >= 1 ? .85F : .35F;
        SphereDraw.state(true, true);
        buffer = SphereDraw.quads();
        ring(buffer, c, b, r, r * 1.085F, 0, 360, GLARE, cap * alpha, cap * .33F * alpha);
        ring(buffer, c, b, r * 1.085F, r * 1.17F, 0, 360, GLARE, cap * .33F * alpha, 0);
        SphereDraw.end();
        SphereDraw.restore();
        SphereDraw.state(false, true);
        buffer = SphereDraw.quads();
        var random = new java.util.Random(3);
        for (int crack = 0; crack < 9; crack++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vector3f last = null;
            for (int j = 0; j < 4; j++) {
                Vector3f next = on(c, b, a + j * .05 * (j % 2 == 0 ? 1 : -1), r * (1 - .09F * j));
                if (last != null) line(buffer, c, last, next, pixel, CRACK, alpha);
                last = next;
            }
        }
        // Six sparks a second, each living one second.
        float time = VisualComfort.reducedMotion() ? 0 : SphereClient.ticks / 20F;
        for (int i = 0; i < 6; i++) {
            float phase = time + i / 6F;
            var spark = new java.util.Random((long) Math.floor(phase) * 31 + i);
            double a = spark.nextDouble() * Math.PI * 2;
            float from = r * (1.03F + spark.nextFloat() * .13F) + (phase - (float) Math.floor(phase)) * .15F;
            line(buffer, c, on(c, b, a, from), on(c, b, a, from + 11 * pixel), 1.5F * pixel, SPARK, alpha);
        }
        SphereDraw.end();
        SphereDraw.restore();
    }

    private static void shine(BufferBuilder buffer, Vector3f c, Vector3f[] b, float r, int from, int to, float alpha) {
        for (int i = 0; i < 16; i++) {
            float a0 = Mth.lerp(i / 16F, from, to), a1 = Mth.lerp((i + 1) / 16F, from, to);
            float w0 = .055F * r * (float) Math.sqrt(1 - Math.abs(i / 8F - 1)), w1 = .055F * r * (float) Math.sqrt(1 - Math.abs((i + 1) / 8F - 1));
            SphereDraw.vertex(buffer, on(c, b, Math.toRadians(a0), r * .86F - w0), 0xFFFFFF, .6F * alpha);
            SphereDraw.vertex(buffer, on(c, b, Math.toRadians(a0), r * .86F + w0), 0xFFFFFF, .6F * alpha);
            SphereDraw.vertex(buffer, on(c, b, Math.toRadians(a1), r * .86F + w1), 0xFFFFFF, .6F * alpha);
            SphereDraw.vertex(buffer, on(c, b, Math.toRadians(a1), r * .86F - w1), 0xFFFFFF, .6F * alpha);
        }
    }

    private static void arc(BufferBuilder buffer, Vector3f c, Vector3f[] b, float r, float half, float from, float to, int color, float alpha) {
        ring(buffer, c, b, r - half, r + half, from, to, color, alpha, alpha);
    }

    private static void ring(BufferBuilder buffer, Vector3f c, Vector3f[] b, float inner, float outer, float from, float to,
                             int color, float innerAlpha, float outerAlpha) {
        int steps = Math.max(1, Math.round((to - from) / 7.5F));
        for (int i = 0; i < steps; i++) {
            double a = Math.toRadians(from + (to - from) * i / steps), d = Math.toRadians(from + (to - from) * (i + 1) / steps);
            SphereDraw.vertex(buffer, on(c, b, a, inner), color, innerAlpha);
            SphereDraw.vertex(buffer, on(c, b, a, outer), color, outerAlpha);
            SphereDraw.vertex(buffer, on(c, b, d, outer), color, outerAlpha);
            SphereDraw.vertex(buffer, on(c, b, d, inner), color, innerAlpha);
        }
    }

    /** A segment in the plane of the rim. */
    private static void line(BufferBuilder buffer, Vector3f towards, Vector3f a, Vector3f b, float half, int color, float alpha) {
        Vector3f side = new Vector3f(b).sub(a).cross(towards).normalize(half);
        SphereDraw.vertex(buffer, new Vector3f(a).add(side), color, alpha);
        SphereDraw.vertex(buffer, new Vector3f(b).add(side), color, alpha);
        SphereDraw.vertex(buffer, new Vector3f(b).sub(side), color, alpha);
        SphereDraw.vertex(buffer, new Vector3f(a).sub(side), color, alpha);
    }

    /** Ring where a barrier too strong meets the ground. */
    private static void ground(Vec3 feet, float radius, float alpha) {
        float height = SphereClient.centerHeight(radius);
        if (radius <= height) return;
        float r = (float) Math.sqrt(radius * radius - height * height);
        Vector3f c = new Vector3f((float) feet.x, (float) feet.y + .02F, (float) feet.z);
        Vector3f[] flat = {new Vector3f(1, 0, 0), new Vector3f(0, 0, 1)};
        float cap = VisualComfort.flash() >= 1 ? 1F : .35F;
        SphereDraw.state(true, true);
        var buffer = SphereDraw.quads();
        ring(buffer, c, flat, Math.max(0, r - .45F), r, 0, 360, GLARE, 0, .55F * alpha * cap);
        ring(buffer, c, flat, r, r + .45F, 0, 360, GLARE, .55F * alpha * cap, 0);
        SphereDraw.end();
        SphereDraw.restore();
        SphereDraw.state(false, true);
        buffer = SphereDraw.quads();
        ring(buffer, c, flat, Math.max(0, r - .06F), r + .06F, 0, 360, RIM, .9F * alpha * cap, .9F * alpha * cap);
        SphereDraw.end();
        SphereDraw.restore();
    }

    /** The broken barrier: pieces of its outline fly out and fade. */
    private static void burst(SphereClient.Orb orb, Vec3 feet, float night, float focal, float partial) {
        float age = SphereClient.BURST_TICKS - orb.burst + partial;
        float radius = 3.5F * (VisualComfort.reducedMotion() ? 1F : 1F + age * .035F);
        Vector3f center = new Vector3f((float) feet.x, (float) feet.y + 1.3F, (float) feet.z);
        float distance = center.length();
        Vector3f c = center;
        if (distance > radius * 1.02F) c = new Vector3f(center).mul(1 - radius * radius / (distance * distance));
        else return;
        float r = radius * (float) Math.sqrt(1 - radius * radius / (distance * distance));
        Vector3f[] b = basis(c);
        float alpha = Math.max(0, 1 - age / SphereClient.BURST_TICKS) * night;
        SphereDraw.state(false, true);
        var buffer = SphereDraw.quads();
        for (int i = 0; i < 12; i++) arc(buffer, c, b, r * (i % 2 == 0 ? 1F : .93F), 3 * c.length() / focal, i * 30, i * 30 + 18,
                VisualComfort.flash() <= 0 ? CYAN : RIM, alpha);
        SphereDraw.end();
        SphereDraw.restore();
    }
}
