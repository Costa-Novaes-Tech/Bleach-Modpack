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
    /** For whoever measures or records: the faces of the strokes in the last frame, and the scene and tick that were shown. */
    public static int faces; public static Kind shownKind = Kind.CLOSED; public static double shownAt;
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
        if (solid) { thread(t, still, partial); needle(t, still, e.getProjectionMatrix()); } // the second pass draws the same curves
        if (shine && kind == Kind.ARRIVAL && !still) glow(buffers, age(partial));
        SewnCords.begin(shine); threads(t, still, shine); steps(world.getGameTime() + partial); var type = solid ? Types.SOLID : Types.SHINE; faces = (solid ? 0 : faces) + SewnCords.pending(); shownKind = kind; shownAt = kind == Kind.ARRIVAL ? age(partial) : t; SewnCords.hand(buffers.getBuffer(type)); buffers.endBatch(type);
        if (solid) cloths(partial, still, buffers); // last, so that what is behind them shows through while they thin out
        RenderSystem.setShaderFogStart(fogFrom); RenderSystem.setShaderFogEnd(fogTo); stack.popPose(); RenderSystem.applyModelViewMatrix(); sceneNs = (solid ? 0 : sceneNs) + System.nanoTime() - began;
    }
    /** Middle of the place, from the camera. */
    private static double cx, cy, cz; private static final Matrix4f NEEDLE = new Matrix4f();
    /** The needle and the thread of this frame, and the thread as it is before she is there, for the fade of the reduced arrival. */
    private static final SewnThread THREAD = new SewnThread(), BARE = new SewnThread(); private static final double[] HAND = new double[3];
    /** How much of her side of the thread is seen, and how much of the bare one. */
    private static double hers, bare2, seamWidth;
    /** All curves of the frame, once, for both passes. */
    private static void thread(double t, boolean still, float partial) {
        var doll = doll(); double arrival = kind == Kind.ARRIVAL ? age(partial) : -1, clock = world.getGameTime() % 100000 + partial; double[] hand = null;
        if (doll != null && (arrival < 0 || arrival >= SewnThread.TAKEN)) { var at = SpiritHands.left(doll); if (at != null) { HAND[0] = at.x - center.getX() - .5; HAND[1] = at.y - FEET; HAND[2] = at.z - center.getZ() - .5; hand = HAND; } }
        // Reduced motion: two still pictures, one gives way to the other.
        double at = still ? t < NAME / 2.0 ? 0 : NAME : t; seamWidth = still && t > 0 && t < NAME ? t < 24 ? 1 - smooth(t / 24) : smooth((t - 40) / 16) : 1; hers = seamWidth; bare2 = 0;
        // With reduced motion she does not walk out: the thread is in her hand as the cloth thins out, and nothing of it goes over a cloth.
        if (still && arrival >= 0) { double there = hand == null ? 0 : smooth((arrival - 100) / 20); hers = there; bare2 = 1 - there; if (bare2 > 0) BARE.update(0, clock, true, -1, null, true); THREAD.update(0, clock, true, -1, hand, true); }
        else THREAD.update(at, clock, still, arrival, hand, hand != null && kind != Kind.OPEN);
        NEEDLE.set(THREAD.needle).translateLocal((float) cx, (float) cy, (float) cz);
    }
    private static void needle(double t, boolean still, Matrix4f projection) {
        if (needle == null) needle = keep(s -> new SewnNeedle(s).build()); float there = still && t > 0 && t < NAME ? (float) seamWidth : 1; if (there <= .01F) return;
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
    /** As much of a strand as there is, at {@code width} of its thickness. */
    private static void cord(double[] p, int n, double width) {
        if (width <= .02) return; double away = 1e9; for (int i = 0; i < n; i++) { double x = cx + p[i * 3], y = cy + p[i * 3 + 1], z = cz + p[i * 3 + 2], d = Math.sqrt(x * x + y * y + z * z); away = Math.min(away, d); SewnCords.point(i, x, y, z, Math.min(.08, SewnThread.RADIUS * (1 + d * .022)) * width); } SewnCords.stroke(n, away);
    }
    /** The strand to the knot, and the knot: a short thick stroke along the thread, at its end. */
    private static void end(SewnThread of, double width, boolean shine) {
        cord(of.tail, of.tailPoints, width); if (shine || width <= .02) return; int e = (of.tailPoints - 1) * 3; var k = of.knot; double x = cx + of.tail[e], y = cy + of.tail[e + 1], z = cz + of.tail[e + 2], away = Math.sqrt(x * x + y * y + z * z);
        for (int i = 0; i < SewnThread.KNOT_POINTS; i++) SewnCords.point(i, cx + k[i * 3], cy + k[i * 3 + 1], cz + k[i * 3 + 2], of.knotHalf * width); SewnCords.stroke(SewnThread.KNOT_POINTS, away);
    }

    private static void threads(double t, boolean still, boolean shine) {
        end(THREAD, hers, shine); if (bare2 > 0) end(BARE, bare2, shine); cord(THREAD.seam, SewnThread.POINTS, seamWidth);
        // Where the needle stood: a small hole in the cloth.
        if (!shine && (still ? t >= NAME / 2.0 : t >= SewnThread.FREE)) SewnCords.hole(cx + SewnThread.STUCK_X, cy + .02, cz + SewnThread.STUCK_Z, .16);
        // Large stitches on the floor, past the needle.
        for (int k = 0; k < SewnRoom.FLOOR_STITCHES; k++) {
            var m = SewnRoom.stitch(k); double lean = (k % 2 == 0 ? .5 : -.4) * (.7 + .6 * SewnMesh.dice(k, 22)); if (!shine) for (int s = -1; s <= 1; s += 2) SewnCords.hole(cx + s * 2.62, cy + .012, cz + m[2] + s * (k % 2 == 0 ? 1 : -1) * lean * .97, .19); double out = still ? smooth((t - 6) / 60) : loose(k, SewnRoom.STITCHES, t); if (out >= 1) continue; int side = k % 2 == 0 ? 1 : -1, points = 9; double x = cx, y = cy, z = cz + m[2], away = Math.sqrt(x * x + y * y + z * z), run = still ? 0 : out;
            for (int j = 0; j < points; j++) { double u = (-1 + 2.0 * j / (points - 1)) * (1 - run), bow = 1 - u * u; SewnCords.point(j, x + side * u * 2.62, y - .03 + .66 * bow + 1.4 * run * bow, z + lean * u, (j == 0 || j == points - 1 ? .06 : .11) * (still ? 1 - out : 1)); } SewnCords.stroke(points, away);
        }
    }

    /** One short stitch across the way that was walked, and the thread from the step before it. */
    private static void steps(double now) {
        double ox = cx - center.getX() - .5, oz = cz - center.getZ() - .5; for (var s : STEPS.all()) {
            double left = s.left(now), x = s.x() + ox, z = s.z() + oz, away = Math.sqrt(x * x + cy * cy + z * z); if (left <= .02 || away > 40) continue;
            for (int j = 0; j < 5; j++) { double u = (j - 2) / 2.0; SewnCords.point(j, x - s.dz() * u * .34 + s.dx() * u * .06, cy + .02 + .07 * (1 - u * u) * left, z + s.dx() * u * .34 + s.dz() * u * .06, .034 * left * (j == 0 || j == 4 ? .6 : 1)); } SewnCords.stroke(5, away);
            if (s.joined()) { for (int j = 0; j < 4; j++) { double k = SewnSteps.STRIDE * j / 3; SewnCords.point(j, x - s.dx() * k, cy + .055, z - s.dz() * k, .016 * left); } SewnCords.stroke(4, away); }
        }
    }
}
