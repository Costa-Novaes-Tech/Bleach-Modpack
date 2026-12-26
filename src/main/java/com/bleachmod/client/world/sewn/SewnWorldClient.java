package com.bleachmod.client.world.sewn;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.particle.SewnCords;
import com.bleachmod.client.spirit.SpiritHands;
import com.bleachmod.common.network.s2c.SewnSceneS2C;
import com.bleachmod.common.network.s2c.SewnSceneS2C.Kind;
import com.bleachmod.common.world.sewn.*;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.server.world.BleachDimensions;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.function.Consumer;
import static com.bleachmod.common.world.sewn.SewnScene.*;

/**
 * Draws the sewn world: the room of cloth (made once and kept on the card), the needle, the thread that ends in her hand, both scenes and the stitches
 * that steps leave. The camera always belongs to the player. The server says which scene runs and since when.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SewnWorldClient {
    private static final int FEET = SewnLayout.FLOOR + 1;
    private static Kind kind = Kind.CLOSED; private static BlockPos center = BlockPos.ZERO; private static long since; private static int spirit = -1; private static ClientLevel world;
    private static final SewnSteps STEPS = new SewnSteps();
    private static VertexBuffer closed, open, needle, seam;
    /** For whoever measures: what the last sky and the last scene took on the processor. */
    public static long skyNs, sceneNs; public static int quads;
    /** For whoever measures: nothing of this class is drawn. */
    public static boolean bare;
    private SewnWorldClient() { }

    private static final class Types extends RenderType {
        private Types() { super("unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
        static final RenderType SOLID = create("sewn_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 17, false, false, CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType VEIL = create("sewn_veil", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 15, false, false, CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        static final RenderType SHINE = create("sewn_shine", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    // ---- state ----
    public static void accept(SewnSceneS2C m) { var mc = Minecraft.getInstance(); if (mc.level == null) return; if (world != mc.level) forget(mc.level); kind = m.kind(); center = m.center(); since = mc.level.getGameTime() - m.elapsed(); spirit = m.spirit(); }
    private static void forget(ClientLevel level) { world = level; kind = Kind.CLOSED; spirit = -1; STEPS.clear(); }
    private static boolean here(ClientLevel level) { return level != null && level.dimension() == BleachDimensions.INNER_WORLD_BENIHIME; }
    private static double age(float partial) { return Math.max(0, world.getGameTime() - since + partial); }
    /** Ticks into the scene of the name, 0 before it and {@link SewnScene#NAME} after it. */
    private static double named(float partial) { return kind == Kind.OPEN ? NAME : kind == Kind.NAME ? Math.min(NAME, age(partial)) : 0; }
    /** 0..1: how open the sky is, for the light. */
    static float opened(float partial) { return world == null ? 0 : (float) smooth((named(partial) - 28) / 50); }
    private static ZanpakutoSpiritEntity doll() { return spirit >= 0 && world.getEntity(spirit) instanceof ZanpakutoSpiritEntity s && s.isBenihime() ? s : null; }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.isPaused()) return; if (world != mc.level) forget(mc.level); if (!here(mc.level) || mc.player == null) return; double now = mc.level.getGameTime();
        // Another place than the one last heard of: as new.
        int x = SewnLayout.middle(mc.player.getBlockX()), z = SewnLayout.middle(mc.player.getBlockZ()); if (center.getX() != x || center.getZ() != z) { center = new BlockPos(x, FEET, z); kind = Kind.CLOSED; spirit = -1; STEPS.clear(); }
        for (var p : mc.level.players()) if (!p.isSpectator()) STEPS.walk(p.getId(), p.getX(), p.getZ(), p.onGround(), now); STEPS.expire(now);
    }
    @SubscribeEvent public static void fog(ViewportEvent.RenderFog e) {
        if (!here(Minecraft.getInstance().level) || e.getType() != net.minecraft.world.level.material.FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        // The floor under the room goes on where blocks are not drawn, so a short view needs no nearer fog.
        e.setNearPlaneDistance(SewnEffects.FOG_FROM); e.setFarPlaneDistance(SewnEffects.FOG_TO); e.setCanceled(true);
    }
    @SubscribeEvent public static void fogColor(ViewportEvent.ComputeFogColor e) { if (here(Minecraft.getInstance().level)) { e.setRed(0); e.setGreen(0); e.setBlue(0); } }
    /** With reduced motion she does not glide: she is simply there when the cloth thins out. */
    @SubscribeEvent public static void hide(RenderLivingEvent.Pre<?, ?> e) { if (kind == Kind.ARRIVAL && world != null && e.getEntity().getId() == spirit && e.getEntity().level() == world && VisualComfort.reducedMotion() && age(e.getPartialTick()) < THERE + 1) e.setCanceled(true); }

    // ---- the room ----
    private static VertexBuffer keep(Consumer<SewnMesh.Sink> shape) { var made = new VertexBuffer(VertexBuffer.Usage.STATIC); made.bind(); made.upload(gather(shape)); VertexBuffer.unbind(); return made; }
    private static BufferBuilder.RenderedBuffer gather(Consumer<SewnMesh.Sink> shape) { var b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); shape.accept((x, y, z, c) -> b.vertex(x, y, z).color(c).endVertex()); return b.end(); }
    private static void room(SewnMesh.Sink to, double t) { var r = new SewnRoom(to, t); r.build(); quads = r.quads; }

    static void sky(ClientLevel level, float partial, PoseStack pose, Camera camera, Matrix4f projection) {
        if (world != level || !here(level) || bare) return; long began = System.nanoTime(); if (closed == null) { closed = keep(s -> room(s, 0)); open = keep(s -> room(s, NAME)); }
        var eye = camera.getPosition(); double t = named(partial); pose.pushPose(); pose.translate(center.getX() + .5 - eye.x, FEET - eye.y, center.getZ() + .5 - eye.z); var at = pose.last().pose();
        float from = RenderSystem.getShaderFogStart(), to = RenderSystem.getShaderFogEnd(); RenderSystem.setShaderFogStart(1e6F); RenderSystem.setShaderFogEnd(2e6F); RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableCull(); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); var shader = GameRenderer.getRendertypeLightningShader();
        if (t <= 0) send(closed, at, projection, shader); else if (t >= NAME) send(open, at, projection, shader);
        else if (VisualComfort.reducedMotion()) { // one picture gives way to the other
            send(open, at, projection, shader); RenderSystem.depthMask(false); RenderSystem.disableDepthTest(); RenderSystem.setShaderColor(1, 1, 1, (float) (1 - smooth((t - 6) / 66))); send(closed, at, projection, shader); RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.enableDepthTest(); RenderSystem.depthMask(true);
        } else { var stack = RenderSystem.getModelViewStack(); stack.pushPose(); stack.setIdentity(); stack.mulPoseMatrix(at); RenderSystem.applyModelViewMatrix(); RenderSystem.setShader(GameRenderer::getRendertypeLightningShader); BufferUploader.drawWithShader(gather(s -> room(s, t))); stack.popPose(); RenderSystem.applyModelViewMatrix(); }
        RenderSystem.enableCull(); RenderSystem.disableBlend(); RenderSystem.setShaderFogStart(from); RenderSystem.setShaderFogEnd(to); pose.popPose(); skyNs = System.nanoTime() - began;
    }
    private static void send(VertexBuffer what, Matrix4f at, Matrix4f projection, ShaderInstance shader) { what.bind(); what.drawWithShader(at, projection, shader); VertexBuffer.unbind(); }

    // ---- what stands in it ----
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        boolean solid = e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES, shine = e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES; if (!solid && !shine || world == null || world != Minecraft.getInstance().level || !here(world) || bare) return;
        long began = System.nanoTime(); var buffers = Minecraft.getInstance().renderBuffers().bufferSource(); var stack = RenderSystem.getModelViewStack(); stack.pushPose(); stack.mulPoseMatrix(e.getPoseStack().last().pose()); RenderSystem.applyModelViewMatrix();
        float partial = e.getPartialTick(); var eye = e.getCamera().getPosition(); cx = center.getX() + .5 - eye.x; cy = FEET - eye.y; cz = center.getZ() + .5 - eye.z; double t = named(partial); boolean still = VisualComfort.reducedMotion();
        float fogFrom = RenderSystem.getShaderFogStart(), fogTo = RenderSystem.getShaderFogEnd(); RenderSystem.setShaderFogStart(50); RenderSystem.setShaderFogEnd(190); // steel and thread are seen from further than the floor
        if (solid) { if (seam == null) seam = keep(to -> new SewnSeam(to).build()); RenderSystem.disableBlend(); RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableCull(); RenderSystem.setShaderFogStart(SewnEffects.FOG_FROM); RenderSystem.setShaderFogEnd(SewnEffects.FOG_TO); send(seam, new Matrix4f(RenderSystem.getModelViewMatrix()).translate((float) cx, (float) cy, (float) cz), e.getProjectionMatrix(), GameRenderer.getRendertypeLightningShader()); RenderSystem.enableCull(); RenderSystem.setShaderFogStart(50); RenderSystem.setShaderFogEnd(190); }
        if (solid) { needle(t, still, partial, e.getProjectionMatrix()); cloths(partial, still, buffers); } else pose(t, still, partial);
        if (shine && kind == Kind.ARRIVAL && !still) glow(buffers, age(partial));
        SewnCords.begin(shine); threads(t, still, partial, shine); steps(world.getGameTime() + partial); var type = solid ? Types.SOLID : Types.SHINE; SewnCords.hand(buffers.getBuffer(type)); buffers.endBatch(type);
        RenderSystem.setShaderFogStart(fogFrom); RenderSystem.setShaderFogEnd(fogTo); stack.popPose(); RenderSystem.applyModelViewMatrix(); sceneNs = (solid ? 0 : sceneNs) + System.nanoTime() - began;
    }
    /** Middle of the place, from the camera. */
    private static double cx, cy, cz; private static final Matrix4f NEEDLE = new Matrix4f(); private static final Vector3f EYE = new Vector3f();
    /** Point in the seam, leaning a little to the west; after the name it hangs over it. */
    private static void pose(double t, boolean still, float partial) {
        double up = still ? t >= NAME / 2.0 ? 1 : 0 : lift(t), hang = up > 0 && !still ? Math.sin((world.getGameTime() % 100000 + partial) * .035) * .18 * up : 0;
        NEEDLE.translation((float) cx, (float) (cy - SewnNeedle.SUNK + 6 * up + hang), (float) (cz + SewnLayout.NEEDLE - 11 * up)).rotateZ((float) Math.toRadians(8.5 - 3 * up)).rotateX((float) Math.toRadians(-3)); NEEDLE.transformPosition(EYE.set(0, (float) SewnNeedle.EYE, 0));
    }
    private static void needle(double t, boolean still, float partial, Matrix4f projection) {
        if (needle == null) needle = keep(s -> new SewnNeedle(s).build()); pose(t, still, partial); float there = still && t > 0 && t < NAME ? (float) smooth(Math.abs(t - NAME / 2.0) / 16) : 1; if (there <= .01F) return;
        if (there < 1) { RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.setShaderColor(1, 1, 1, there); } else RenderSystem.disableBlend(); RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableCull();
        send(needle, new Matrix4f(RenderSystem.getModelViewMatrix()).mul(NEEDLE), projection, GameRenderer.getRendertypeLightningShader()); RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.disableBlend(); RenderSystem.enableCull();
    }

    private static void cloths(float partial, boolean still, MultiBufferSource.BufferSource buffers) {
        if (kind != Kind.ARRIVAL) return; double t = age(partial); if (t >= ARRIVAL) return; double x = cx + (still ? SPOT_X : CLOTH_X), z = cz + (still ? SPOT_Z - .05 : CLOTH_Z), alpha = still ? smooth(t / 14) * (1 - smooth((t - 100) / 20)) : 1; var to = buffers.getBuffer(Types.VEIL);
        new SewnCloth((a, b, c, argb) -> to.vertex(x + a, cy + b, z + c).color(argb).endVertex(), still ? 1 : tall(t), still ? 0 : slit(t), alpha, still ? 0 : t, still ? .62 : 1, -x, -z).build(); buffers.endBatch(Types.VEIL);
    }

    /** Light that falls out of the slit on the floor. */
    private static void glow(MultiBufferSource.BufferSource buffers, double t) {
        double power = Math.min(1, slit(t)) * tall(t); if (power <= .02) return; var to = buffers.getBuffer(Types.SHINE); double x = cx + CLOTH_X, z = cz + CLOTH_Z + CLOTH_DEEP, y = cy + .03, wide = SewnCloth.open(slit(t), 0); int lit = (int) (95 * power);
        for (int i = -4; i < 4; i++) { double a = i / 4.0, b = (i + 1) / 4.0, spread = wide + 1.5 * power; int ca = (int) (lit * (1 - a * a)), cb = (int) (lit * (1 - b * b)); to.vertex(x + a * wide, y, z).color(255, 70, 84, ca).endVertex(); to.vertex(x + b * wide, y, z).color(255, 70, 84, cb).endVertex(); to.vertex(x + b * spread, y, z + 4.2).color(255, 70, 84, 0).endVertex(); to.vertex(x + a * spread, y, z + 4.2).color(255, 70, 84, 0).endVertex(); }
        buffers.endBatch(Types.SHINE);
    }

    // ---- thread ----
    private static double[] bend(double[] a, double[] c, double[] b, double k) { double r = 1 - k; return new double[]{r * r * a[0] + 2 * r * k * c[0] + k * k * b[0], r * r * a[1] + 2 * r * k * c[1] + k * k * b[1], r * r * a[2] + 2 * r * k * c[2] + k * k * b[2]}; }
    private static double far(double[] p) { return Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]); }
    /** From one place over a second to a third, as much of it as {@code from..to}. */
    private static void line(double[] a, double[] c, double[] b, double from, double to, double half) { int n = 22; double away = 1e9; for (int i = 0; i < n; i++) { var p = bend(a, c, b, from + (to - from) * i / (n - 1)); away = Math.min(away, far(p)); SewnCords.point(i, p[0], p[1], p[2], half * (1 + far(p) * .022)); } SewnCords.stroke(n, away); }

    private static void threads(double t, boolean still, float partial, boolean shine) {
        double[] top = {EYE.x, EYE.y, EYE.z}; double fade = still && t > 0 && t < NAME ? smooth(Math.abs(t - NAME / 2.0) / 16) : 1;
        // To her hand, once she is at her place, until the name makes her let go.
        var doll = doll(); double held = kind == Kind.ARRIVAL ? smooth((age(partial) - THERE) / 14) : 1, gone = still ? smooth(t / 14) : smooth((t - 14) / 16);
        if (doll != null && gone < 1 && (kind != Kind.ARRIVAL || age(partial) > THERE)) { var hand = SpiritHands.left(doll); if (hand != null) { double[] h = {hand.x - cx0(), hand.y - cy0(), hand.z - cz0()}, over = {top[0] + (h[0] - top[0]) * .95, top[1] - .4, top[2] + (h[2] - top[2]) * .5}; line(top, over, h, 0, held * (1 - gone), still ? .05 * (1 - gone) : .05); } }
        // From the eye to the stitch it is in: the first one, or the one that is being pulled out.
        double i = still ? 0 : clamp((t - 10) / 40) * (SewnRoom.STITCHES - 1); int n = (int) i; double[] a = SewnRoom.stitch(n), b = SewnRoom.stitch(Math.min(SewnRoom.STITCHES - 1, n + 1)); double f = i - n; double[] end = {cx + a[0] + (b[0] - a[0]) * f, cy + a[1] + (b[1] - a[1]) * f, cz + a[2] + (b[2] - a[2]) * f}; double free = smooth((t - 50) / 24);
        double[] loose = {top[0] + 2.6, top[1] - 13, top[2] + 1.5}; for (int k = 0; k < 3; k++) end[k] += (loose[k] - end[k]) * free; double slack = still ? 1 : 1 - smooth(t / 12) + free; double[] over = {(top[0] + end[0]) / 2 + 2.4 * slack, (top[1] + end[1]) / 2 - 2.0 * slack, (top[2] + end[2]) / 2 + .8 * slack}; if (fade > .02) line(top, over, end, 0, 1, .05 * fade);
        // What is left of the thread where the needle stood: two ends that stand up out of the seam and sway.
        double ends = still ? t >= NAME / 2.0 ? fade : 0 : smooth((t - 44) / 26); if (ends > .02) for (int side = -1; side <= 1; side += 2) { double away = 1e9; for (int j = 0; j < 14; j++) { double u = j / 13.0, sway = still ? 0 : Math.sin((world.getGameTime() % 100000 + partial) * .05 + u * 3 + side) * .22 * u, x = cx + side * (.35 + 2.1 * Math.sin(u * 2.2) * (.35 + .65 * u) + .5 * Math.sin(u * 6.5) * u) * ends + sway, y = cy + .1 + 5.2 * u * ends, z = cz + SewnLayout.NEEDLE + .5 * Math.sin(u * 5 + side); away = Math.min(away, Math.sqrt(x * x + y * y + z * z)); SewnCords.point(j, x, y, z, .055 * (1 - .5 * u)); } SewnCords.stroke(14, away); }
        // Large stitches on the floor, past the needle.
        for (int k = 0; k < SewnRoom.FLOOR_STITCHES; k++) {
            var m = SewnRoom.stitch(k); double lean = (k % 2 == 0 ? .5 : -.4) * (.7 + .6 * SewnMesh.dice(k, 22)); if (!shine) for (int s = -1; s <= 1; s += 2) SewnCords.hole(cx + s * 2.62, cy + .012, cz + m[2] + s * (k % 2 == 0 ? 1 : -1) * lean * .97, .19); double out = still ? smooth((t - 6) / 60) : loose(k, SewnRoom.STITCHES, t); if (out >= 1) continue; int side = k % 2 == 0 ? 1 : -1, points = 9; double x = cx, y = cy, z = cz + m[2], away = Math.sqrt(x * x + y * y + z * z), run = still ? 0 : out;
            for (int j = 0; j < points; j++) { double u = -1 + 2 * (1 - run) * j / (points - 1), bow = 1 - u * u; SewnCords.point(j, x + side * u * 2.62, y - .03 + .66 * bow + 1.4 * run * bow, z + lean * u, (j == 0 || j == points - 1 ? .06 : .11) * (still ? 1 - out : 1)); } SewnCords.stroke(points, away);
        }
    }
    private static double cx0() { return center.getX() + .5 - cx; } private static double cy0() { return FEET - cy; } private static double cz0() { return center.getZ() + .5 - cz; }

    /** One short stitch across the way that was walked, and the thread from the step before it. */
    private static void steps(double now) {
        double ox = cx - center.getX() - .5, oz = cz - center.getZ() - .5; for (var s : STEPS.all()) {
            double left = s.left(now), x = s.x() + ox, z = s.z() + oz, away = Math.sqrt(x * x + cy * cy + z * z); if (left <= .02 || away > 40) continue;
            for (int j = 0; j < 5; j++) { double u = (j - 2) / 2.0; SewnCords.point(j, x - s.dz() * u * .34 + s.dx() * u * .06, cy + .02 + .07 * (1 - u * u) * left, z + s.dx() * u * .34 + s.dz() * u * .06, .034 * left * (j == 0 || j == 4 ? .6 : 1)); } SewnCords.stroke(5, away);
            if (s.joined()) { for (int j = 0; j < 4; j++) { double k = SewnSteps.STRIDE * j / 3; SewnCords.point(j, x - s.dx() * k, cy + .055, z - s.dz() * k, .016 * left); } SewnCords.stroke(4, away); }
        }
    }
}
