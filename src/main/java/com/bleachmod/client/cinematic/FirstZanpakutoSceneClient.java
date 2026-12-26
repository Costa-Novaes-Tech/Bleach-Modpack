package com.bleachmod.client.cinematic;

import com.mojang.math.Axis;
import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.gui.FirstZanpakutoSceneScreen;
import com.bleachmod.client.model.JinzenSeatLayer;
import com.bleachmod.common.network.s2c.JinzenStateS2C;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import com.bleachmod.mixin.client.CameraPositionAccessor;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Camera and world side of the first meditation, for the meditating player only: the camera leaves the eyes and settles in
 * front of the seated body, and once the meditation passes the world goes dark behind a halo and the blade lights up.
 * The screen side of the timeline is {@link FirstZanpakutoSceneScreen}. Presentation only: the server decides everything.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FirstZanpakutoSceneClient {
    /** Model pixels to blocks, with the 0.9375 scale of the player renderer. */
    private static final double PX = .9375 / 16;

    /** A camera shot: position and target in the sitter's frame (blocks: left, up, forward) and vertical FOV. */
    private record Shot(double x, double y, double z, double tx, double ty, double tz, float fov) {
        Shot to(Shot o, double t) {
            return new Shot(Mth.lerp(t, x, o.x), Mth.lerp(t, y, o.y), Mth.lerp(t, z, o.z), Mth.lerp(t, tx, o.tx),
                    Mth.lerp(t, ty, o.ty), Mth.lerp(t, tz, o.tz), (float) Mth.lerp(t, fov, o.fov));
        }
    }

    private static Shot orbit(double degrees, double distance, double height, double targetY, float fov) {
        double a = Math.toRadians(degrees);
        return new Shot(Math.sin(a) * distance, height, Math.cos(a) * distance, 0, targetY, 0, fov);
    }

    private static final Shot SIT = orbit(35, 4.3, 1.5, 9 * PX, 46), BREATHE = orbit(6, 3.2, 1.0, 9.5 * PX, 44);
    private static final Shot SILENCE = new Shot(0, 16 * PX, 46 * PX, 0, 9.8 * PX, 0, 44);
    private static final Shot LAP = new Shot(0, 9.5 * PX, 25 * PX, 0, 6.2 * PX, 4 * PX, 44);

    /** Blocks free in front of the sitter needed to leave the eyes: less, and head and sword do not fit in the picture. */
    private static final double ROOM = 2;

    private static boolean firstChoice, camera;
    /** No room for the meditation camera: in the scene it only goes out behind a fully opaque veil. */
    private static boolean cramped;
    private static int duration;
    private static long start;
    private static float bodyYaw, viewYaw, viewPitch;
    private static Vec3 anchor, eye;
    private static CameraType previous;
    private static net.minecraft.client.multiplayer.ClientLevel level;
    private static Shot last = BREATHE;
    private static float fov = 44;

    private FirstZanpakutoSceneClient() { }

    public static boolean cameraOut() { return camera; }

    public static boolean sceneRunning() { return Minecraft.getInstance().screen instanceof FirstZanpakutoSceneScreen; }

    public static void onState(JinzenStateS2C msg) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        switch (msg.kind()) {
            case JinzenStateS2C.START -> {
                release();
                firstChoice = msg.b() == 1;
                duration = Math.max(20, msg.a());
                if (firstChoice) {
                    frame(mc);
                    if (!VisualComfort.reducedMotion()) takeCamera(mc);
                }
            }
            case JinzenStateS2C.NOISE -> { }
            case JinzenStateS2C.PASSED -> {
                if (firstChoice && mc.screen == null) {
                    cramped = !camera && !VisualComfort.reducedMotion();
                    mc.setScreen(new FirstZanpakutoSceneScreen(VisualComfort.reducedMotion()));
                } else release();
                firstChoice = false;
            }
            default -> release();
        }
    }

    /** Remembers where the sitter is; every shot is measured from here. */
    private static void frame(Minecraft mc) {
        LocalPlayer player = mc.player;
        anchor = player.position();
        bodyYaw = player.yBodyRot;
        viewYaw = player.getYRot();
        viewPitch = player.getXRot();
        eye = player.getEyePosition().add(Vec3.directionFromRotation(0, viewYaw).scale(.35));
        level = mc.level;
    }

    private static void takeCamera(Minecraft mc) {
        // Without room along the whole move, the camera stays in the eyes.
        if (reach(SIT) < ROOM || reach(SIT.to(BREATHE, .5)) < ROOM || reach(BREATHE) < ROOM) return;
        last = BREATHE;
        start = mc.level.getGameTime();
        leaveEyes(mc);
    }

    private static void leaveEyes(Minecraft mc) {
        camera = true;
        previous = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    /** Gives the camera back. Safe to call at any time. */
    public static void release() {
        if (previous != null) Minecraft.getInstance().options.setCameraType(previous);
        previous = null;
        camera = false;
        cramped = false;
    }

    private static Vec3 world(double x, double y, double z) {
        return anchor.add(Vec3.directionFromRotation(0, bodyYaw - 90).scale(x))
                .add(Vec3.directionFromRotation(0, bodyYaw).scale(z)).add(0, y, 0);
    }

    /** Free distance from the target towards the camera of a shot. */
    private static double reach(Shot shot) {
        Vec3 from = world(shot.tx, Math.max(shot.ty, .6), shot.tz), to = world(shot.x, shot.y, shot.z);
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
        return hit.getType() == HitResult.Type.MISS ? from.distanceTo(to) : Math.max(0, from.distanceTo(hit.getLocation()) - .2);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void angles(ViewportEvent.ComputeCameraAngles event) {
        var mc = Minecraft.getInstance();
        if (!camera || mc.level != level || mc.player == null) return;
        float partial = (float) event.getPartialTick();
        float leaving = 1;
        Shot shot;
        if (mc.screen instanceof FirstZanpakutoSceneScreen scene) {
            float t = scene.time(partial);
            shot = (cramped ? SILENCE : last).to(SILENCE, FirstZanpakutoTimeline.smooth(t / 12))
                    .to(LAP, FirstZanpakutoTimeline.smooth((t - FirstZanpakutoTimeline.SILENCE_END) / 10));
        } else {
            float t = mc.level.getGameTime() - start + partial;
            shot = SIT.to(BREATHE, FirstZanpakutoTimeline.smooth((t - 16) / Math.max(1, duration - 16)));
            last = shot;
            leaving = FirstZanpakutoTimeline.smooth(t / 16);
        }
        Vec3 position = world(shot.x, shot.y, shot.z), target = world(shot.tx, shot.ty, shot.tz);
        double wanted = position.distanceTo(target), free = reach(shot);
        if (!cramped && free < wanted) position = target.add(position.subtract(target).scale(free / wanted));
        Vec3 look = target.subtract(position);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
        fov = shot.fov;
        if (leaving < 1) { // Out of the eyes and round to the front.
            position = eye.lerp(position, leaving);
            yaw = viewYaw + Mth.wrapDegrees(yaw - viewYaw) * leaving;
            pitch = Mth.lerp(leaving, viewPitch, pitch);
        }
        event.setYaw(yaw);
        event.setPitch(pitch);
        event.setRoll(0);
        ((CameraPositionAccessor) event.getCamera()).bleachmod$setPosition(position);
        ((CameraPositionAccessor) event.getCamera()).bleachmod$setRotation(yaw, pitch);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fieldOfView(ViewportEvent.ComputeFov event) {
        if (camera && event.usedConfiguredFov()) event.setFOV(fov);
    }

    @SubscribeEvent
    public static void hideHud(RenderGuiOverlayEvent.Pre event) {
        boolean scene = sceneRunning();
        if (!camera && !scene) return;
        var id = event.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.SUBTITLES.id())) return;
        if (!scene && (id.equals(VanillaGuiOverlay.CHAT_PANEL.id()) || id.equals(Reference.id("bleach_jinzen")))) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (cramped && mc.screen instanceof FirstZanpakutoSceneScreen scene) {
            boolean interrupted = scene.alpha(0) < 1;
            if (!camera && !interrupted && scene.time(0) >= FirstZanpakutoTimeline.DARK) leaveEyes(mc);
            else if (camera && interrupted) { // The veil is about to thin: back to the eyes first, never a look inside a wall.
                release();
                cramped = true;
            }
        }
        if (!camera) return;
        if (mc.level != level || mc.player == null || !mc.player.isAlive()) release();
        else if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    /** The first-person hand is drawn after the veil: it stays out while the cramped scene darkens. */
    @SubscribeEvent
    public static void hideHand(RenderHandEvent event) {
        if (cramped && sceneRunning()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        release();
        if (sceneRunning()) Minecraft.getInstance().setScreen(null);
    }

    // ---- The world behind the sitter: veil, halo, the body again in front of them, and the lit blade ----

    @SubscribeEvent
    public static void world(RenderLevelStageEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !camera && !cramped || mc.player == null
                || !(mc.screen instanceof FirstZanpakutoSceneScreen scene)) return;
        float partial = event.getPartialTick(), t = scene.time(partial), keep = scene.alpha(partial);
        float dark = FirstZanpakutoTimeline.darkness(t, false) * keep;
        float close = FirstZanpakutoTimeline.smooth((t - FirstZanpakutoTimeline.SILENCE_END) / 8);
        float glow = FirstZanpakutoTimeline.glow(t) * (1 - close) * keep;
        if (dark <= 0 || t >= FirstZanpakutoTimeline.SLIT_END + 6) return; // Stays while the water fades in over it.
        LocalPlayer player = mc.player;
        Matrix4f projection = event.getProjectionMatrix();
        // AFTER_LEVEL hands over the projection stack only: the view rotation is rebuilt from the camera.
        PoseStack pose = new PoseStack();
        pose.mulPose(Axis.XP.rotationDegrees(event.getCamera().getXRot()));
        pose.mulPose(Axis.YP.rotationDegrees(event.getCamera().getYRot() + 180));
        Matrix4f view = pose.last().pose();
        Vec3 eyeAt = event.getCamera().getPosition();

        mc.renderBuffers().bufferSource().endBatch();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        veil(projection, dark, close, cramped);
        if (!camera) { // Cramped, still darkening from the eyes: nothing to redraw yet.
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            return;
        }
        if (glow > 0) {
            // Ellipses (center height, half width, half height in model pixels) roughly around head, torso and legs.
            float[][] body = {{18.8F, 6.5F, 7}, {9, 11, 11}, {3, 17, 7}};
            for (float[] e : body) halo(view, eyeAt, e, 2.1F, 184, 168, 240, .55F * glow);
            for (float[] e : body) halo(view, eyeAt, e, 1.35F, 244, 240, 255, .7F * glow);
        }

        // The body again, over the veil and the halo.
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        var dispatcher = mc.getEntityRenderDispatcher();
        var buffers = mc.renderBuffers().bufferSource();
        Lighting.setupLevel(view);
        dispatcher.setRenderShadow(false);
        Vec3 at = player.getPosition(partial).subtract(eyeAt);
        // Cramped: the body comes out of the opaque veil instead of popping in.
        float shade = (1 - .3F * close) * (cramped ? FirstZanpakutoTimeline.smooth((t - FirstZanpakutoTimeline.DARK) / 6) : 1);
        RenderSystem.setShaderColor(shade, shade, shade, 1);
        dispatcher.render(player, at.x, at.y, at.z, Mth.lerp(partial, player.yRotO, player.getYRot()), partial,
                pose, buffers, LightTexture.FULL_BRIGHT);
        buffers.endBatch();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        dispatcher.setRenderShadow(true);

        ItemStack sword = player.getMainHandItem();
        if (glow > 0 && sword.getItem() instanceof SwordItem) {
            float from = JinzenSeatLayer.SWORD_X + JinzenSeatLayer.SWORD_SCALE * JinzenSeatLayer.BLADE_FROM - .5F;
            float to = JinzenSeatLayer.SWORD_X + JinzenSeatLayer.SWORD_SCALE * JinzenSeatLayer.tip(player, sword) - .3F;
            double y = (JinzenSeatLayer.SWORD_Y + .5) * PX, z = (JinzenSeatLayer.SWORD_Z + .7) * PX; // The blade lies behind the hilt axis: raised to sit on it.
            Vector4f a = toView(view, eyeAt, world(from * PX, y, z)), b = toView(view, eyeAt, world(to * PX, y, z));
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            // A soft cyan halo added around the blade, then a thin near-white core painted over it (never blown out).
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            beam(a, b, (float) (1.7 * PX), 30, 170, 230, .5F * glow);
            beam(a, b, (float) (.8 * PX), 70, 200, 245, .6F * glow);
            RenderSystem.defaultBlendFunc();
            beam(a, b, (float) (.55 * PX), 130, 228, 255, glow);
            beam(a, b, (float) (.4 * PX), 236, 251, 255, glow);
            beam(a, b, (float) (.28 * PX), 255, 255, 255, glow);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private static Vector4f toView(Matrix4f view, Vec3 eyeAt, Vec3 p) {
        return view.transform(new Vector4f((float) (p.x - eyeAt.x), (float) (p.y - eyeAt.y), (float) (p.z - eyeAt.z), 1));
    }

    /** Full screen quad at one block, drawn in view space: a purple-grey middle fading to near black, bluer for the slit. */
    private static void veil(Matrix4f projection, float dark, float close, boolean solid) {
        float halfW = 1.05F / projection.m00(), halfH = 1.05F / projection.m11();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int columns = 12, rows = 8;
        for (int i = 0; i < columns; i++) for (int j = 0; j < rows; j++) {
            int[][] corners = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
            for (int[] c : corners) {
                float x = c[0] * 2F / columns - 1, y = c[1] * 2F / rows - 1;
                float edge = FirstZanpakutoTimeline.clamp((float) Math.hypot(x, y * .9F));
                float r = Mth.lerp(close, Mth.lerp(edge, 50, 4), 8), g = Mth.lerp(close, Mth.lerp(edge, 38, 5), 9),
                        b = Mth.lerp(close, Mth.lerp(edge, 78, 16), 24);
                float a = (solid ? 1 : Mth.lerp(close, Mth.lerp(edge, .84F, .98F), .74F)) * dark;
                buffer.vertex(x * halfW, y * halfH, -1).color((int) r, (int) g, (int) b, (int) (a * 255)).endVertex();
            }
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    /** Soft ellipse facing the camera: solid to about half its radius, then fading out. */
    private static void halo(Matrix4f view, Vec3 eyeAt, float[] e, float size, int r, int g, int b, float alpha) {
        Vector4f c = toView(view, eyeAt, world(0, e[0] * PX, 0));
        float rx = (float) (e[1] * PX) * size, ry = (float) (e[2] * PX) * size;
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] radius = {0, .4F, .62F, .8F, 1};
        float[] strength = {1, .8F, .42F, .14F, 0};
        int segments = 40;
        for (int i = 0; i < segments; i++) {
            float a0 = i * Mth.TWO_PI / segments, a1 = (i + 1) * Mth.TWO_PI / segments;
            for (int k = 0; k < radius.length - 1; k++) {
                float[][] corners = {{a0, radius[k], strength[k]}, {a0, radius[k + 1], strength[k + 1]},
                        {a1, radius[k + 1], strength[k + 1]}, {a1, radius[k], strength[k]}};
                for (float[] p : corners)
                    buffer.vertex(c.x + Mth.cos(p[0]) * p[1] * rx, c.y + Mth.sin(p[0]) * p[1] * ry, c.z)
                            .color(r, g, b, (int) (p[2] * alpha * 255)).endVertex();
            }
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    /** Glow along a segment given in view space: bright on the line, fading to each side, pointed and ending on its ends. */
    private static void beam(Vector4f a, Vector4f b, float width, int r, int g, int blue, float alpha) {
        float dx = b.x - a.x, dy = b.y - a.y, length = (float) Math.hypot(dx, dy);
        if (length < 1.0E-4F) return;
        dx /= length; dy /= length;
        float px = -dy * width, py = dx * width, ex = dx * width, ey = dy * width;
        // Columns along the blade (end, shoulder, shoulder, end) by rows across it (edge, line, edge). Nothing past a or b.
        float[][] along = {{a.x, a.y, a.z, 0}, {a.x + ex, a.y + ey, a.z, 1}, {b.x - ex, b.y - ey, b.z, 1}, {b.x, b.y, b.z, 0}};
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 3; i++) for (int side = -1; side <= 1; side += 2) {
            float[] p = along[i], q = along[i + 1];
            float[][] corners = {{p[0], p[1], p[2], p[3]}, {p[0] + px * side * p[3], p[1] + py * side * p[3], p[2], 0},
                    {q[0] + px * side * q[3], q[1] + py * side * q[3], q[2], 0}, {q[0], q[1], q[2], q[3]}};
            for (float[] c : corners) buffer.vertex(c[0], c[1], c[2]).color(r, g, blue, (int) (c[3] * alpha * 255)).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
    }
}
