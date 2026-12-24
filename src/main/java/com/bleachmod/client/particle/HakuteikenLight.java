package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.HakuteikenS2C;
import com.bleachmod.common.technique.SenbonPolicy;
import com.bleachmod.common.visual.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.*;

/**
 * The light of the Hakuteiken: wings of loose lances of white energy, born from a tide of petals, two tails, a breast in V and a golden arc behind the head; in the dash the whole body goes inside a bird of light; and the cut on each body. Everything is a white core over a thin violet
 * outline, unlit, so it reads against the sky by day and does not darken by night. The shapes are in {@link WhiteWings}, {@link LightBird} and {@link WhitePetals}; the server says when each beat happens, and everything drawn is a function of the time, so whatever ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class HakuteikenLight {
    /** What the body is doing, for its pose. */
    public static final int NONE = -1, PREPARE = 0, DASH = 1, FORM = 2;
    private static final int MAX = 12, CUTS = 24; private static final double FADE = 8, CUT_LIFE = 6, PETALS = 18, END = WhitePetals.SHED + 4, LAND = 6, FORM_SIZE = .47, SIZE = .95, BIRD_SIZE = 1.25, /** The bird is centered behind the neck: its beak ends at half of the blade. */ BEHIND = 1.22;
    private static final int CORE = 0xFFFFFF, SHADE = 0xD9CDFF, RIM = 0x7B4DE8, HALO = 0xA98BFF, GOLD = 0xFFF1B0, GOLD_RIM = 0xC8952B, GOLD_HALO = 0xFFD66B, ROSE = 0xFFC4E2, HOLLOW = 0x2B1450;
    private static final class Cast {
        final int owner; double prepared = Double.NaN, dash = Double.NaN, stop = Double.NaN, form = Double.NaN, fade = Double.NaN; double sx, sy, sz, fx, fz = 1, ground; float yaw;
        /** Base of the neck and the axes of the torso as it was last drawn: right, up, back; in the world. */
        final double[] body = new double[12]; double bodyAt = -1e9; final double[][] cuts = new double[CUTS][]; int cut; /** The torso in the preparation: the tide stays there. */ final double[] stood = new double[12]; boolean grounded; /** 0..1 of the bird, as drawn last. */ double bird; /** When the body got to each block of the way. */ final double[] passed = new double[(int) SenbonPolicy.HAKU_RANGE + 1]; int marks; double heading = Double.NaN, seen; /** Blocks of the dash done on screen, and when. */ double run, ranAt; /** Again while the form was on: the blade is already white and the wings only grow. */ boolean again, first = true; /** 0 on the ground, 1 in flight. */ double fly, flySeen; /** Swords of the Senkei went into the blade. */ boolean swords; /** What fell apart, and where: the bird when the dash ended, the wings when the form did. */ double[] shed, rest; /** Guard and point of the blade, in the world, as it was drawn last. */ final double[] blade = new double[6]; double bladeAt = -1e9;
        double[] held() { return Math.abs(ImpactClock.now(Minecraft.getInstance().getFrameTime()) - bladeAt) > 1.5 ? null : blade; }
        Cast(int owner) { this.owner = owner; }
        double end() { return Double.isNaN(stop) ? dash + SenbonPolicy.HAKU_DASH_TICKS + 3 : stop; }
    }
    private static final Map<Integer, Cast> CASTS = new LinkedHashMap<>();
    /** Cost of the last frame in nanoseconds, and quads, for the QA capture. */
    public static long costNs, drawNs; public static int quads;
    private static final boolean QA = Boolean.getBoolean("bleachmod.fluxoQa");
    private HakuteikenLight() { }

    public static void accept(HakuteikenS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null) return; double now = ImpactClock.arrival(); var c = CASTS.get(m.owner());
        switch (m.task()) {
            case HakuteikenS2C.PREPARE -> { boolean again = c != null && !Double.isNaN(c.form) && Double.isNaN(c.fade); c = fresh(m.owner()); c.again = again; c.prepared = now - m.age(); c.swords = m.age() < 5 && SenkeiSwords.gather(m.owner(), now); }
            case HakuteikenS2C.DASH -> { if (c == null || Double.isNaN(c.prepared)) { c = fresh(m.owner()); c.prepared = now - WhiteWings.DASH; } c.dash = c.ranAt = now; c.run = 0; c.sx = m.at().x; c.sy = m.at().y; c.sz = m.at().z; c.ground = m.ground(); c.yaw = m.yaw(); double a = Math.toRadians(m.yaw()); c.fx = -Math.sin(a); c.fz = Math.cos(a); GroundGlyph.lock(m.owner(), m.yaw(), m.at()); }
            case HakuteikenS2C.HIT -> { if (c != null) hurt(mc, c, m, now); }
            case HakuteikenS2C.STOP -> { if (c == null) return; c.stop = now; if (Double.isNaN(c.dash)) c.form = now; else c.form = now + 1; }
        }
    }
    private static Cast fresh(int owner) { CASTS.remove(owner); if (CASTS.size() >= MAX) CASTS.remove(CASTS.keySet().iterator().next()); var c = new Cast(owner); CASTS.put(owner, c); return c; }
    /** The server confirmed the damage: the cut crosses the body on this very moment. */
    private static void hurt(Minecraft mc, Cast c, HakuteikenS2C m, double now) {
        var body = mc.level.getEntity(m.target()); double tall = body == null ? 1.8 : body.getBbHeight(); cut(c, now, m.at().x, m.at().y + tall * .56, m.at().z, Mth.clamp(tall / 1.8, .7, 2.2)); if (body instanceof LivingEntity l) ImpactClock.struck(l, new Vec3(c.fx, 0, c.fz)); if (c.first) { c.first = false; ImpactClock.hold(c.owner, m.target()); if (own() == c.owner || own() == m.target()) ImpactFrame.start("hakuteiken" + c.owner, now); } if (QA) measure(c, m, now);
    }
    private static void cut(Cast c, double now, double x, double y, double z, double size) { c.cuts[c.cut % CUTS] = new double[]{now, x, y, z, size, c.cut % 2 == 0 ? 1 : -1, c.cut, c.cut == 0 ? 1 : 0}; c.cut++; }

    // ---- where the body is on screen ----
    private static final double[] Q = new double[3];
    /** The server moves the body once per tick, in jumps of a block and a half. On screen it runs the same line smoothly, one tick behind, and never ahead of what the server said: nobody is passed before being hurt. False when it is not running. */
    private static boolean place(Cast c, double now, double x, double y, double z) {
        if (Double.isNaN(c.dash)) return false; boolean mine = c.owner == own(), over = !Double.isNaN(c.stop) && now > c.stop;
        if (!over) { double told = mine ? Mth.clamp((x - c.sx) * c.fx + (z - c.sz) * c.fz, 0, SenbonPolicy.HAKU_RANGE) : WhiteWings.travelled(now - c.dash) * SenbonPolicy.HAKU_RANGE, behind = told - c.run; if (now - c.dash > SenbonPolicy.HAKU_DASH_TICKS + 6) return false; // what other players see comes late from the game itself, so there it runs by the clock
            c.run = mine ? Math.max(c.run, Math.min(told, c.run + SenbonPolicy.HAKU_STEP * Math.max(0, now - c.ranAt) * Math.max(1, behind / SenbonPolicy.HAKU_STEP))) : told; c.ranAt = now; while (c.marks < c.passed.length && c.marks <= c.run + 1e-6) c.passed[c.marks++] = now; }
        double drop = c.run / SenbonPolicy.HAKU_RANGE; Q[0] = c.sx + c.fx * c.run; Q[1] = Math.max(c.ground, c.sy + (c.ground - c.sy) * drop); Q[2] = c.sz + c.fz * c.run; if (!over) return true;
        double k = (now - c.stop) / (mine ? 1 : 4); if (k >= 1) return false; Q[0] += (x - Q[0]) * k; Q[1] += (y - Q[1]) * k; Q[2] += (z - Q[2]) * k; return true;
    }
    private static int own() { var p = Minecraft.getInstance().player; return p == null ? -1 : p.getId(); }
    private record Moved(LivingEntity who, double x, double y, double z, double xo, double yo, double zo, double xOld, double yOld, double zOld) { }
    private static final List<Moved> MOVED = new ArrayList<>();
    /** Only while the frame is drawn: the real place comes back before anything else runs. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void frame(TickEvent.RenderTickEvent e) {
        for (int i = MOVED.size() - 1; i >= 0; i--) { var m = MOVED.get(i); m.who.setPosRaw(m.x, m.y, m.z); m.who.xo = m.xo; m.who.yo = m.yo; m.who.zo = m.zo; m.who.xOld = m.xOld; m.who.yOld = m.yOld; m.who.zOld = m.zOld; } MOVED.clear();
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.START || mc.level == null || CASTS.isEmpty()) return; double now = ImpactClock.now(e.renderTickTime);
        for (var c : CASTS.values()) if (mc.level.getEntity(c.owner) instanceof AbstractClientPlayer p && place(c, now, p.getX(), p.getY(), p.getZ())) {
            MOVED.add(new Moved(p, p.getX(), p.getY(), p.getZ(), p.xo, p.yo, p.zo, p.xOld, p.yOld, p.zOld)); p.setPosRaw(Q[0], Q[1], Q[2]); p.xo = p.xOld = Q[0]; p.yo = p.yOld = Q[1]; p.zo = p.zOld = Q[2];
        }
    }

    // ---- what is going on ----
    private static boolean white(AbstractClientPlayer p) { return p.isAlive() && !p.isSpectator() && PlayerCapability.get(p).map(d -> CharacterData.SENBONZAKURA.equals(d.getCharacter().getZanpakutoIdentity()) && Reference.FORM_BANKAI.equals(d.getCharacter().getActiveForm()) && d.getCharacter().getSenbonBlade() == 2).orElse(false); }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; var mc = Minecraft.getInstance(); if (mc.level == null) { CASTS.clear(); return; } double now = ImpactClock.now(0);
        for (var p : mc.level.players()) { var c = CASTS.get(p.getId()); if (c == null && white(p)) { c = fresh(p.getId()); c.form = now - 20; } } // who arrives late finds the form
        CASTS.values().removeIf(c -> { var p = mc.level.getEntity(c.owner); if (p == null) return true; boolean waits = !Double.isNaN(c.prepared) && now - c.prepared < 4; // the blade is told at the end of the tick
            if (p instanceof AbstractClientPlayer q && !white(q) && !waits) { if (Double.isNaN(c.fade)) c.fade = now; } else c.fade = Double.NaN;
            if (Double.isNaN(c.form) && now - c.prepared > WhiteWings.DASH + SenbonPolicy.HAKU_DASH_TICKS + 12) c.form = now; return !Double.isNaN(c.fade) && now - c.fade > END + 5; });
    }
    public static int phase(int owner) { var c = CASTS.get(owner); if (c == null || !Double.isNaN(c.fade)) return NONE; double now = ImpactClock.now(0); return !Double.isNaN(c.form) && now >= c.form ? FORM : !Double.isNaN(c.dash) ? DASH : PREPARE; }
    /** Ticks since the preparation, or since the dash. */
    public static double since(int owner, float partial) { var c = CASTS.get(owner); if (c == null) return 0; double now = ImpactClock.now(partial); return !Double.isNaN(c.dash) ? now - c.dash : now - c.prepared; }

    /** Ticks since the dash gave way to the form, or since the form was seen. */
    public static double settled(int owner, float partial) { var c = CASTS.get(owner); return c == null || Double.isNaN(c.form) ? 0 : ImpactClock.now(partial) - c.form; }

    /** For the swords of the Senkei: where the blade is; null when only its first person hand is drawn. */
    static double[] held(int owner) { var c = CASTS.get(owner); return c == null ? null : c.held(); }
    /** 0..1: how far up the blade the white has got. */
    public static double lit(int owner) { var c = CASTS.get(owner); return c == null || c.again || Double.isNaN(c.prepared) || !Double.isNaN(c.form) || !Double.isNaN(c.dash) ? 1 : Mth.clamp((ImpactClock.now(Minecraft.getInstance().getFrameTime()) - c.prepared - WhiteWings.KINDLE) / (WhiteWings.WHITE - WhiteWings.KINDLE), 0, 1); }
    private static final double[][] PIECES = {{7.27, 8.63, 7.7, 13}, {7.37, 8.73, 13, 18}, {7.57, 8.93, 18, 23}, {7.92, 9.28, 23, 26.5}, {8.22, 9.48, 26.5, 27.4}, {8.82, 9.48, 27.4, 28.2}};
    /** While it lights up, from the guard to the point, the white is drawn over the blade that was there; then the white model takes its place. The numbers are the ones of that model. */
    public static void kindle(LivingEntity who, net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers) {
        if (CASTS.isEmpty() || !(who instanceof AbstractClientPlayer p) || stack != p.getMainHandItem() || !stack.is(com.bleachmod.init.ModItems.SENBONZAKURA.get()) || !context.firstPerson() && !level) return; var c = CASTS.get(p.getId()); if (c == null) return; double lit = lit(p.getId()); if (context.firstPerson() && (lit <= 0 || lit >= 1)) return;
        pose.pushPose(); Minecraft.getInstance().getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(context).apply(left, pose); pose.scale(1 / 16F, 1 / 16F, 1 / 16F); pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-45)); pose.translate(-8, -8, -8); var m = pose.last().pose();
        if (!context.firstPerson()) { var guard = UNVIEW.transformPosition(m.transformPosition(new Vector3f(8, 7.7F, 8))); var tip = UNVIEW.transformPosition(m.transformPosition(new Vector3f(9.1F, 28.2F, 8))); c.blade[0] = guard.x + camX; c.blade[1] = guard.y + camY; c.blade[2] = guard.z + camZ; c.blade[3] = tip.x + camX; c.blade[4] = tip.y + camY; c.blade[5] = tip.z + camZ; c.bladeAt = ImpactClock.now(Minecraft.getInstance().getFrameTime()); if (lit <= 0 || lit >= 1) { pose.popPose(); return; } }
        double top = 7.7 + (28.2 - 7.7) * lit;
        for (int pass = 0; pass < 2; pass++) { var out = buffers.getBuffer(pass == 0 ? HULL : SenkeiSwords.Types.BLADE); for (var piece : PIECES) { if (piece[2] >= top) break; double end = Math.min(piece[3], top), g = pass == 0 ? .28 : .07; boolean edge = end == top; float x0 = (float) (piece[0] - g), x1 = (float) (piece[1] + g), y0 = (float) piece[2], y1 = (float) (end + (edge ? g : 0)), z0 = (float) (7.75 - g), z1 = (float) (8.25 + g);
            if (pass == 0) box(m, out, x1, y1, z1, x0, y0, z0, RIM); else box(m, out, x0, y0, z0, x1, y1, z1, CORE); } }
        pose.popPose();
    }
    /** With both corners exchanged it is inside out: only its far side is drawn, an outline. */
    private static void box(Matrix4f m, com.mojang.blaze3d.vertex.VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        float[][] f = {{x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0}, {x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1}, {x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0}, {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}, {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0}, {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1}};
        for (var q : f) for (int k = 0; k < 12; k += 3) out.vertex(m, q[k], q[k + 1], q[k + 2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
    }
    private static final class Types extends RenderType {
        private Types() { super("", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
        private static RenderType make(String name, TransparencyStateShard mix, CullStateShard cull, WriteMaskStateShard mask) { return create(name, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(mix).setCullState(cull).setWriteMaskState(mask).createCompositeState(false)); }
        static final RenderType HULL = make("bleachmod_white_hull", NO_TRANSPARENCY, CULL, COLOR_DEPTH_WRITE);
        /** The wings of the form let the world through, but not themselves: first only how deep they are, then the color of what is in front. */
        static final RenderType DEPTH = make("bleachmod_white_depth", NO_TRANSPARENCY, NO_CULL, DEPTH_WRITE), GLASS = make("bleachmod_white_glass", TRANSLUCENT_TRANSPARENCY, NO_CULL, COLOR_WRITE);
    }
    private static final RenderType HULL = Types.HULL;

    // ---- the torso, exactly as it was drawn ----
    private static final Matrix4f UNVIEW = new Matrix4f(); private static double camX, camY, camZ; private static boolean level; private static float lookX, lookY, lookZ;
    public static final class Anchor extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Anchor(PlayerRenderer renderer) { super(renderer); }
        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float swing, float amount, float partial, float age, float yaw, float pitch) {
            var c = level ? CASTS.get(p.getId()) : null; if (c == null || p.isInvisible()) return; pose.pushPose(); getParentModel().body.translateAndRotate(pose); var m = new Matrix4f(UNVIEW).mul(pose.last().pose()); pose.popPose();
            var o = m.transformPosition(new Vector3f()); float[][] axes = {{-1, 0, 0}, {0, -1, 0}, {0, 0, 1}}; c.body[0] = o.x + camX; c.body[1] = o.y + camY; c.body[2] = o.z + camZ; for (int i = 0; i < 3; i++) { var v = m.transformDirection(new Vector3f(axes[i][0], axes[i][1], axes[i][2])); c.body[3 + i * 3] = v.x; c.body[4 + i * 3] = v.y; c.body[5 + i * 3] = v.z; } c.bodyAt = ImpactClock.now(partial);
        }
    }

    // ---- one frame ----
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        var mc = Minecraft.getInstance(); if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { e.getPoseStack().last().pose().invert(UNVIEW); var at = e.getCamera().getPosition(); camX = at.x; camY = at.y; camZ = at.z; level = true; return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; level = false; quads = 0; if (CASTS.isEmpty()) return; if (mc.level == null) { CASTS.clear(); return; }
        double now = ImpactClock.now(e.getPartialTick()); if (QA) for (var c : CASTS.values()) watch(c, now); // its own cost does not count
        long start = System.nanoTime(), drawing = 0; var look = e.getCamera().getLookVector(); lookX = look.x(); lookY = look.y(); lookZ = look.z(); var buffers = mc.renderBuffers().bufferSource(); boolean first = mc.options.getCameraType().isFirstPerson() && !e.getCamera().isDetached();
        var model = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(); model.pushPose(); model.mulPoseMatrix(e.getPoseStack().last().pose()); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        for (int pass = 0; pass < 3; pass++) { // solid light, wings of the form, glow
            light = pass == 2; glow = light ? .45 + .35 * VisualComfort.flash() : 0; quads0 = quads;
            for (var c : CASTS.values()) {
                boolean mine = c.owner == own() && first && mc.getCameraEntity() == mc.player; boolean glass = glass(c, now); tint = glass ? 150 : 255; if (!mine) body(mc, c, now, e.getPartialTick(), pass, glass); else { if (glass == (pass == 1) || light) edges(mc, c, now, e); if (pass == 0) around(mc, c, now, e.getPartialTick()); } tint = 255;
                if (pass != 1) { if (!light) way(mc, c, now, mine); for (var cut : c.cuts) if (cut != null) slash(c, cut, now, mine); if (!light) fall(c, now, mine); }
            }
            if (quads == quads0) continue; long from = System.nanoTime();
            if (pass == 1) { var out = buffers.getBuffer(Types.DEPTH); SenkeiSwords.hand(out, true); buffers.endBatch(Types.DEPTH); out = buffers.getBuffer(Types.GLASS); SenkeiSwords.hand(out); buffers.endBatch(Types.GLASS); }
            else { var type = light ? SenkeiSwords.Types.LIGHT : SenkeiSwords.Types.BLADE; var out = buffers.getBuffer(type); SenkeiSwords.hand(out); buffers.endBatch(type); } drawing += System.nanoTime() - from;
        }
        model.popPose(); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); drawNs = drawing; costNs = System.nanoTime() - start - drawing;
    }
    private static boolean light; private static double glow; private static int tint = 255, quads0;
    private static boolean glass(Cast c, double now) { return !Double.isNaN(c.form) && now - c.form > LAND * .5 || c.again && now - c.prepared < WhiteWings.OPENS; }
    /** Colors of the outline and of the halo; {@code bare}: no outline. */ private static int rimmed = RIM, halo = HALO; private static boolean bare;
    private static double ox, oy, oz, rx, ry, rz, ux, uy, uz, bx, by, bz, size;
    /** 0..1: how much of it is still there after the form ended. */
    private static double left(Cast c, double now) { return Double.isNaN(c.fade) ? 1 : 1 - WhiteWings.smooth((now - c.fade) / FADE); }

    private static void body(Minecraft mc, Cast c, double now, float partial, int pass, boolean glass) {
        double left = left(c, now); if (left <= 0 || Math.abs(now - c.bodyAt) > 1.5) return; double[] b = c.body; ox = b[0] - camX; oy = b[1] - camY; oz = b[2] - camZ; double away = Math.sqrt(ox * ox + oy * oy + oz * oz); if (away > 64 || ox * lookX + oy * lookY + oz * lookZ < -9) return; int lod = LightBird.detail(away); if (light && lod == 2) return; boolean still = VisualComfort.reducedMotion(); double moving = now - ImpactClock.lag(c.owner, partial);
        double age = Double.isNaN(c.prepared) ? 1e3 : now - c.prepared, real = age, formed = Double.isNaN(c.form) ? 0 : WhiteWings.smooth((now - c.form) / LAND), was = c.again ? 1 - WhiteWings.smooth((age - WhiteWings.OPENS) / 9) : 0, sweep = (Double.isNaN(c.dash) ? .20 * WhiteWings.smooth((age - 27.5) / 2.5) : .20 + .80 * WhiteWings.smooth((now - c.dash + .6) / 1.8)) * (1 - formed); if (Double.isNaN(c.prepared) && Double.isNaN(c.dash)) sweep = 0;
        if (c.again) age += WhiteWings.WHOLE + 9; formed = Math.max(formed, was); fly(mc, c, now); double folded = formed * (1 - c.fly), unfold = WhiteWings.raised(age); unfold += (.55 - unfold) * folded; size = SIZE + (FORM_SIZE - SIZE) * folded; size += (BIRD_SIZE - size) * sweep;
        var p = mc.level.getEntity(c.owner); if (Double.isNaN(c.dash) && p != null) aim(c, p.getViewYRot(partial)); double floor = floor(mc, c, p); if (pass == 0 && Double.isNaN(c.dash)) System.arraycopy(b, 0, c.stood, 0, 12);
        // Spread, they hang from the torso; in the dash they follow the way, whatever the body does, and their middle is behind the neck.
        axes(b, sweep, -c.fz, 0, c.fx, 0, 1, 0, -c.fx, 0, -c.fz); double[] held = c.held(); double aside = held == null ? .3 : Mth.clamp((held[3] - b[0]) * rx + (held[5] - b[2]) * rz, -.6, .6), over = (held == null ? 0 : Mth.clamp(held[4] - b[1], -.4, .4)) - LightBird.POINT * BIRD_SIZE; ox += (bx * BEHIND + rx * aside) * sweep; oy += over * sweep; oz += (bz * BEHIND + rz * aside) * sweep; // the sword comes out of the point of the beak
        double low = (floor + .07 - camY - oy) / size;
        if (pass == 1 && !glass) { if (!c.again && age < WhiteWings.WHOLE && lod < 2) veil(age, unfold, away); return; }
        if (glass == (pass == 1) || light) {
            if (age > WhiteWings.OPENS - 1) for (int side = -1; side <= 1; side += 2) { wing(side, age, moving, unfold, sweep, left, lod, away, still); tails(side, WhiteWings.smooth((age - WhiteWings.WAIST) / 9) * left, unfold, sweep, moving, low, still, lod, away); }
            double breast = WhiteWings.smooth((age - WhiteWings.WAIST) / 6) * left * (1 - sweep * 1.5); if (breast > .02 && lod < 2) breast(breast, formed, away);
            double closed = WhiteWings.smooth((age - WhiteWings.ARC) / 6) * left; if (closed > 0) arc(closed, lod, away, 1 - .28 * formed + .45 * sweep);
            if (!c.again && age > 14 && age < 28 && lod < 2) threads(age, unfold, away);
        }
        if (pass == 1) return; bird(c.bird = Double.isNaN(c.prepared) ? 0 : LightBird.born(real, after(c, now)), moving, lod, away, still);
        if (!light) { if (lod < 2 && age < 16) gather(mc, c, age, still); if (!c.again) tide(mc, c, real, lod, still, false); } else if (!c.again && age > WhiteWings.WHITE - 2 && age < WhiteWings.WHITE + 5) flare(c, age - WhiteWings.WHITE, away);
    }
    private static void aim(Cast c, float yaw) { c.yaw = yaw; double a = Math.toRadians(yaw); c.fx = -Math.sin(a); c.fz = Math.cos(a); }
    /** Ticks since the dash was over, or cut short; negative until then. */
    private static double after(Cast c, double now) { return !Double.isNaN(c.stop) ? now - c.stop : !Double.isNaN(c.form) ? now - c.form : !Double.isNaN(c.dash) ? now - c.end() : -1; }
    /** The ground under the light: found once in the preparation; in the form, only while he stands on it. */
    private static double floor(Minecraft mc, Cast c, net.minecraft.world.entity.Entity p) {
        if (!Double.isNaN(c.form) || Double.isNaN(c.prepared)) return p != null && p.onGround() ? p.getY() : -1e6; if (!c.grounded && Double.isNaN(c.dash) && p != null) { c.grounded = true; c.ground = below(mc, p, .5, -4); } return c.ground;
    }
    private static double below(Minecraft mc, net.minecraft.world.entity.Entity p, double from, double to) { return mc.level.clip(new net.minecraft.world.level.ClipContext(p.position().add(0, from, 0), p.position().add(0, to, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getLocation().y; }
    private static void axes(double[] b, double k, double r0, double r1, double r2, double u0, double u1, double u2, double b0, double b1, double b2) {
        rx = b[3] + (r0 - b[3]) * k; ry = b[4] + (r1 - b[4]) * k; rz = b[5] + (r2 - b[5]) * k; ux = b[6] + (u0 - b[6]) * k; uy = b[7] + (u1 - b[7]) * k; uz = b[8] + (u2 - b[8]) * k; bx = b[9] + (b0 - b[9]) * k; by = b[10] + (b1 - b[10]) * k; bz = b[11] + (b2 - b[11]) * k;
    }
    /** Opens whole while the body is in the air, and folds again on the ground. */
    private static void fly(Minecraft mc, Cast c, double now) {
        if (light) return; double pace = Mth.clamp(now - c.flySeen, 0, 2); c.flySeen = now; if (!(mc.level.getEntity(c.owner) instanceof AbstractClientPlayer p)) return; boolean up = c.owner == own() ? p.getAbilities().flying : !p.onGround() && p.fallDistance <= 0 && mc.level.noCollision(p, p.getBoundingBox().expandTowards(0, -.6, 0)); c.fly = Mth.clamp(c.fly + (up ? 1 : -1) * pace / 7, 0, 1);
    }
    /** The moment the blade is whole: a short light along it. It takes its place in the budget of flashes. */
    private static void flare(Cast c, double since, double away) {
        double[] held = c.held(); if (held == null) return; float power = com.bleachmod.client.comfort.FlashBudget.level("haku blade" + c.owner, (float) Mth.clamp(since < 0 ? 1 + since / 2 : 1 - since / 5, 0, 1)); if (power <= .02F) return; double was = glow; glow = power * 2.4;
        for (int j = 0; j < 4; j++) { double k = -.1 + 1.25 * j / 3; P[j * 4] = held[0] + (held[3] - held[0]) * k - camX; P[j * 4 + 1] = held[1] + (held[4] - held[1]) * k - camY; P[j * 4 + 2] = held[2] + (held[5] - held[2]) * k - camZ; P[j * 4 + 3] = j == 0 || j == 3 ? .02 : .16; } ribbon(4, 0, 1, 0, CORE, CORE, away, 1); glow = was;
    }
    private static final double[] S = new double[WhiteWings.TAIL_JOINTS * 4], P = new double[40 * 4], A = new double[4];
    /** From right, up, back and half width, to the world, relative to the camera. */
    private static void put(int at, double r, double u, double b, double half) { P[at] = ox + rx * r + ux * u + bx * b; P[at + 1] = oy + ry * r + uy * u + by * b; P[at + 2] = oz + rz * r + uz * u + bz * b; P[at + 3] = half; }

    private static void wing(int side, double age, double now, double unfold, double sweep, double left, int lod, double away, boolean still) {
        int step = WhiteWings.step(lod), joint = WhiteWings.joint(lod); double fat = lod == 0 ? 1 : lod == 1 ? 1.4 : 2;
        for (int i = 0; i < WhiteWings.STREAKS; i += step) {
            double grown = WhiteWings.opened(i, age) * (left >= 1 ? 1 : left <= 0 ? 0 : WhiteWings.smooth(left * 1.8 - .8 * WhiteWings.hash(i, 19))); if (grown <= .02) continue; double sway = still ? 0 : (.035 + .02 * sweep) * Math.sin(now * (.16 + .5 * sweep) + i * .9 + side) + .05 * Math.sin(now * .11 + side * .3); WhiteWings.streak(i, unfold, sweep, grown, sway, S);
            int n = 0; for (int j = 0; j < WhiteWings.JOINTS; j += joint) put(n++ * 4, S[j * 4] * side * size, S[j * 4 + 1] * size, S[j * 4 + 2] * size, S[j * 4 + 3] * size * fat); ribbon(n, bx - (rx * side * .8 - ux * .6 + bx) * sweep, by - (ry * side * .8 - uy * .6 + by) * sweep, bz - (rz * side * .8 - uz * .6 + bz) * sweep, fill(i), CORE, away, 1);
        }
    }
    /** Not a flat sheet: the long lances are a little less white than the short ones over them, so the mass keeps its grain. */
    private static int fill(int i) { return FILL[i]; }
    private static final int[] FILL = new int[WhiteWings.STREAKS]; static { for (int i = 0; i < FILL.length; i++) { int kind = WhiteWings.kind(i); FILL[i] = SenkeiSwords.mix(CORE, SHADE, kind == 0 ? .35 + .65 * WhiteWings.hash(i, 17) : kind == 1 ? 0 : .15); } }

    private static void tails(int side, double grown, double unfold, double sweep, double now, double low, boolean still, int lod, double away) {
        if (grown <= .02) return; for (int i = 0; i < WhiteWings.tails(lod); i++) { WhiteWings.tail(i, unfold, sweep, grown, still ? 0 : .09 * Math.sin(now * .23 + i + side * .4), low, S); int n = 0; for (int j = 0; j < WhiteWings.TAIL_JOINTS; j += lod == 2 ? 7 : 1) put(n++ * 4, S[j * 4] * side * size, S[j * 4 + 1] * size, S[j * 4 + 2] * size, S[j * 4 + 3] * size * (1 + lod * .5)); ribbon(n, bx + (ux - bx) * sweep, by + (uy - by) * sweep, bz + (uz - bz) * sweep, CORE, CORE, away, 1); }
    }
    private static void breast(double grown, double formed, double away) {
        double full = size; size = 1 - .22 * formed; for (int side = -1; side <= 1; side += 2) for (int part = 0; part < 4; part++) { WhiteWings.breast(part < 2, part % 2, grown, S); for (int j = 0; j < 3; j++) put(j * 4, S[j * 4] * side * size, S[j * 4 + 1] * size, S[j * 4 + 2] * size, S[j * 4 + 3] * size); ribbon(3, bx, by, bz, part % 2 == 0 ? CORE : SHADE, CORE, away, .8); } size = full;
    }
    private static void arc(double closed, int lod, double away, double scale) {
        int n = WhiteWings.arcs(lod), k = 0; double full = size; size = scale; rimmed = GOLD_RIM; halo = GOLD_HALO;
        for (int half = 0; half < 2; half++) { k = 0; for (int i = 0; i <= n / 2; i++) { WhiteWings.arc(half == 0 ? i / (n - 1.0) : 1 - i / (n - 1.0), closed, A, 0); if (A[3] < 0) break; put(k++ * 4, A[0] * size, A[1] * size, A[2] * size, Math.max(.005, A[3]) * size * (lod == 2 ? 2 : 1)); } if (k > 1) ribbon(k, bx, by, bz, GOLD, GOLD, away, .8); }
        size = full; rimmed = RIM; halo = HALO;
    }

    // ---- the wings are born ----
    /** Every lance, whole, as it would be now: the shape that the tide takes. */
    private static final double[] SHAPE = new double[WhiteWings.STREAKS * WhiteWings.JOINTS * 4], TAIL = new double[WhiteWings.TAIL_JOINTS * 4], T = new double[4]; private static final double[] LIT = new double[WhiteWings.STREAKS + 1];
    private static void shape(double unfold, double age) { for (int i = 0; i < WhiteWings.STREAKS; i++) { WhiteWings.streak(i, unfold, 0, 1, 0, S); System.arraycopy(S, 0, SHAPE, i * WhiteWings.JOINTS * 4, WhiteWings.JOINTS * 4); LIT[i] = WhiteWings.opened(i, age); } LIT[WhiteWings.STREAKS] = WhiteWings.smooth((age - WhiteWings.WAIST) / 9); }
    /** The mass of the tide on the wings, before each lance is light: rosy, and it lets the world through. */
    private static void veil(double age, double unfold, double away) {
        double thick = 120 * WhiteWings.smooth((age - 10) / 5); if (thick < 3) return; shape(unfold, age); bare = true;
        for (int i = 0; i < WhiteWings.STREAKS; i++) { int a = (int) (thick * (1 - LIT[i])); if (a < 4) continue; tint = a; int o = i * WhiteWings.JOINTS * 4; for (int side = -1; side <= 1; side += 2) { for (int j = 0; j < WhiteWings.JOINTS; j++) put(j * 4, SHAPE[o + j * 4] * side * size, SHAPE[o + j * 4 + 1] * size, SHAPE[o + j * 4 + 2] * size + .05, (SHAPE[o + j * 4 + 3] * 2.1 + (j == 0 ? .10 : 0)) * size); ribbon(WhiteWings.JOINTS, bx, by, bz, ROSE, 0xFFE9F5, away, 1); } } bare = false; tint = 255;
    }
    private static final int[] RUNS = {9, 6, 3, 1, 8};
    /** White threads run from the breast to the ends, and behind each one the lances light up. */
    private static void threads(double age, double unfold, double away) {
        shape(unfold, age); for (int k = 0; k < RUNS.length; k++) { double head = (age - 14 - k * 1.1) / 6.5; if (head <= 0 || head >= 1.5) continue; int o = RUNS[k] * WhiteWings.JOINTS * 4;
            for (int side = -1; side <= 1; side += 2) { for (int j = 0; j < 8; j++) { double q = Mth.clamp(head - .5 * (1 - j / 7.0), 0, 1), s = Math.max(0, (q - .12) / .88) * (WhiteWings.JOINTS - 1), g = Math.min(1, q / .12), wave = .30 * Math.sin(q * 6.5 + k * 2) * Math.sin(Math.PI * q); int i = Math.min(WhiteWings.JOINTS - 2, (int) s); double f = s - i; int m = o + i * 4;
                    put(j * 4, (SHAPE[m] + (SHAPE[m + 4] - SHAPE[m]) * f) * g * side * size, ((SHAPE[m + 1] + (SHAPE[m + 5] - SHAPE[m + 1]) * f) * g - .45 * (1 - g) + wave) * size, ((SHAPE[m + 2] + (SHAPE[m + 6] - SHAPE[m + 2]) * f) - .12) * size, .038 * Math.sin(Math.PI * (j + .3) / 7.6)); } ribbon(8, bx, by, bz, CORE, CORE, away, .8); } }
    }
    private static int amount(Minecraft mc, int all) { int n = switch (mc.options.particles().get()) { case ALL -> all; case DECREASED -> all / 2; case MINIMAL -> all / 8; }; return VisualComfort.reducedMotion() ? (n + 1) / 2 : n; }
    /** From the ground and from both sides, in place where he stood when the dash leaves. */
    private static void tide(Minecraft mc, Cast c, double age, int lod, boolean still, boolean mine) {
        if (age < 1.5 || age > 42 || c.stood[4] == 0 && c.stood[7] == 0) return; int n = amount(mc, WhitePetals.TIDE); n = Math.min(n, WhitePetals.tideAt(lod)); double fat = lod == 0 ? 1 : 1.3 + lod * .4, unfold = WhiteWings.raised(age); double[] b = c.stood; shape(unfold, age); WhiteWings.tail(0, unfold, 0, 1, 0, -9, TAIL); double floor = (c.ground - b[1]) / SIZE, x0 = b[0] - camX, y0 = b[1] - camY, z0 = b[2] - camZ;
        for (int k = 0; k < n; k++) for (int side = -1; side <= 1; side += 2) {
            if ((k & 1) == (side < 0 ? 1 : 0) && n < WhitePetals.TIDE) continue; int lance = WhitePetals.LANCE[k]; double[] from = lance == WhiteWings.STREAKS ? TAIL : SHAPE; int joints = from == TAIL ? WhiteWings.TAIL_JOINTS : WhiteWings.JOINTS; double s = WhitePetals.ALONG[k] * (joints - 1); int i = Math.min(joints - 2, (int) s), o = (from == TAIL ? 0 : lance * WhiteWings.JOINTS * 4) + i * 4; s -= i;
            WhitePetals.tide(k, side, age, LIT[lance], (from[o] + (from[o + 4] - from[o]) * s) * side, from[o + 1] + (from[o + 5] - from[o + 1]) * s, from[o + 2] + (from[o + 6] - from[o + 2]) * s, floor, T); if (T[3] <= .02) continue; double r = T[0] * SIZE, u = T[1] * SIZE, q = T[2] * SIZE; if (mine) q -= 4.2 * Math.max(0, 1 - age / 22); // from inside, they go by on both sides
            flake(k, x0 + b[3] * r + b[6] * u + b[9] * q, y0 + b[4] * r + b[7] * u + b[10] * q, z0 + b[5] * r + b[8] * u + b[11] * q, k + age * .21, k * 1.7 + age * .3, WhitePetals.LARGE[k] * T[3] * fat, mine ? 1.7 : .8);
        }
    }

    // ---- the bird ----
    private static final double[] V = new double[LightBird.MESH.length], R = new double[LightBird.MESH.length], EYES = new double[LightBird.EYE * 6]; private static final int[] SKIN = new int[LightBird.MESH.length / 3]; static { for (int i = 0; i < SKIN.length; i++) SKIN[i] = SenkeiSwords.mix(CORE, SHADE, Mth.clamp(.10 - .95 * LightBird.OUT[i * 3 + 1], 0, .85)); }
    private static void at(double[] to, int o, double r, double u, double b) { to[o] = ox + rx * r + ux * u + bx * b; to[o + 1] = oy + ry * r + uy * u + by * b; to[o + 2] = oz + rz * r + uz * u + bz * b; }
    /** The body that hides the swordsman, over a violet one a little larger of which only the far side is drawn. */
    private static void bird(double grown, double now, int lod, double away, boolean still) {
        if (grown <= .04) return; double inv = 1 / BIRD_SIZE, r0 = -(ox * rx + oy * ry + oz * rz) * inv, u0 = -(ox * ux + oy * uy + oz * uz) * inv, b0 = -(ox * bx + oy * by + oz * bz) * inv; if (LightBird.near(r0, u0, b0, .30)) return; // it goes through whoever looks: it never fills the eyes
        double full = size; size = BIRD_SIZE; double wide = size * grown, len = size * (.45 + .55 * grown);
        if (light) { for (int i = 0; i < LightBird.RINGS; i++) { LightBird.skin(LightBird.back(i), 0, 0, A, 0); put(i * 4, 0, A[1] * wide, A[2] * len, (A[0] * .8 + .03) * wide); } ribbon(LightBird.RINGS, rx, ry, rz, CORE, CORE, away, 1); }
        else { double[] m = LightBird.MESH, out = LightBird.OUT; double rim = .018 + away * .0016; int g = LightBird.coarse(lod); for (int v = 0; v * 3 < m.length; v += v % LightBird.SIDES + g < LightBird.SIDES ? g : g + (g - 1) * LightBird.SIDES) { int o = v * 3; at(V, o, m[o] * wide, m[o + 1] * wide, m[o + 2] * len); at(R, o, m[o] * wide + out[o] * rim, m[o + 1] * wide + out[o + 1] * rim, m[o + 2] * len + out[o + 2] * rim); }
            int n = LightBird.SIDES; for (int i = 0; i + g < LightBird.RINGS; i += g) for (int j = 0; j < n; j += g) { int a = i * n + j, b = i * n + (j + g) % n, d = a + g * n, e = b + g * n; if (faces(V, a * 3, b * 3, e * 3, d * 3)) skin(V, a, b, e, d, false); if (!faces(R, a * 3, b * 3, e * 3, d * 3)) skin(R, a, b, e, d, true); }
            if (grown > .4 && lod < 2) { int dark = SenkeiSwords.swapped(HOLLOW) | 0xFF000000; for (int side = -1; side <= 1; side += 2) { for (int i = 0; i < LightBird.EYE; i++) for (int k = 0; k < 2; k++) { LightBird.eye(i, k == 1, A, 0); at(EYES, (i * 2 + k) * 3, A[0] * side * wide, A[1] * wide, A[2] * len); } for (int i = 0; i + 1 < LightBird.EYE; i++) { corner(EYES, i * 2, dark); corner(EYES, i * 2 + 1, dark); corner(EYES, i * 2 + 3, dark); corner(EYES, i * 2 + 2, dark); quads++; } } } }
        if (lod < 2 && !light) { for (int side = -1; side <= 1; side += 2) for (int i = 0; i < LightBird.PLUME_COUNT; i++) { LightBird.plume(i, still ? 0 : .05 * Math.sin(now * .9 + i * 1.3), S); for (int j = 0; j < LightBird.PLUME_JOINTS; j++) put(j * 4, S[j * 4] * side * wide, S[j * 4 + 1] * wide, S[j * 4 + 2] * len, S[j * 4 + 3] * wide); ribbon(LightBird.PLUME_JOINTS, rx * side + ux * .2, ry * side + uy * .2, rz * side + uz * .2, i % 3 == 1 ? SHADE : CORE, CORE, away, .8); }
            LightBird.jaw(S); for (int j = 0; j < 3; j++) put(j * 4, 0, S[j * 4 + 1] * wide, S[j * 4 + 2] * len, S[j * 4 + 3] * wide); ribbon(3, ux, uy, uz, CORE, CORE, away, .8); }
        size = full;
    }
    private static void corner(double[] v, int i, int c) { SenkeiSwords.corner(v[i * 3], v[i * 3 + 1], v[i * 3 + 2], c); }
    private static void skin(double[] v, int a, int b, int e, int d, boolean rim) { int c = SenkeiSwords.swapped(RIM) | 0xFF000000; corner(v, a, rim ? c : SenkeiSwords.swapped(SKIN[a]) | 0xFF000000); corner(v, b, rim ? c : SenkeiSwords.swapped(SKIN[b]) | 0xFF000000); corner(v, e, rim ? c : SenkeiSwords.swapped(SKIN[e]) | 0xFF000000); corner(v, d, rim ? c : SenkeiSwords.swapped(SKIN[d]) | 0xFF000000); quads++; }
    /** Whether this side of the skin is turned to the camera. */
    private static boolean faces(double[] v, int a, int b, int c, int d) {
        double x1 = v[c] - v[a], y1 = v[c + 1] - v[a + 1], z1 = v[c + 2] - v[a + 2], x2 = v[d] - v[b], y2 = v[d + 1] - v[b + 1], z2 = v[d + 2] - v[b + 2]; return (y1 * z2 - z1 * y2) * (v[a] + v[c]) + (z1 * x2 - x1 * z2) * (v[a + 1] + v[c + 1]) + (x1 * y2 - y1 * x2) * (v[a + 2] + v[c + 2]) < 0;
    }
    /** The swordsman is inside: his own body is not drawn, so nothing of it comes out. */
    @SubscribeEvent public static void inside(RenderPlayerEvent.Pre e) { if (CASTS.isEmpty() || !level) return; var c = CASTS.get(e.getEntity().getId()); if (c != null && LightBird.hides(c.bird) && Math.abs(ImpactClock.now(e.getPartialTick()) - c.bodyAt) < 3) e.getRenderer().getModel().setAllVisible(false); }
    /** In first person his sword is the one that comes out of the beak. */
    @SubscribeEvent public static void hand(RenderHandEvent e) { if (CASTS.isEmpty()) return; var c = CASTS.get(own()); if (c != null && c.bird > .3) e.setCanceled(true); }

    // ---- first person: he is inside, the wings at both edges and, in the dash, the beak and the sword ahead ----
    /** The tide needs the shoulders, and here no body is drawn. */
    private static void around(Minecraft mc, Cast c, double now, float partial) {
        if (Double.isNaN(c.prepared) || c.again) return; var p = mc.player; if (Double.isNaN(c.dash)) { double yaw = Math.toRadians(p.getViewYRot(partial)), sin = Math.sin(yaw), cos = Math.cos(yaw); floor(mc, c, p); double[] b = c.stood; b[0] = Mth.lerp(partial, p.xo, p.getX()) + sin * .2; b[1] = Mth.lerp(partial, p.yo, p.getY()) + 1.4; b[2] = Mth.lerp(partial, p.zo, p.getZ()) - cos * .2; b[3] = -cos; b[4] = 0; b[5] = -sin; b[6] = 0; b[7] = 1; b[8] = 0; b[9] = sin; b[10] = 0; b[11] = -cos; }
        tide(mc, c, now - c.prepared, 0, VisualComfort.reducedMotion(), true);
    }
    /** Where the edge of the screen is, whatever its shape. The middle stays free, so the enemies are in sight. */
    private static void edges(Minecraft mc, Cast c, double now, RenderLevelStageEvent e) {
        double left = left(c, now), age = Double.isNaN(c.prepared) || c.again ? 1e3 : now - c.prepared; c.bird = Double.isNaN(c.prepared) ? 0 : LightBird.born(now - c.prepared, after(c, now)); if (left <= 0 || age < WhiteWings.OPENS) return; fly(mc, c, now); boolean still = VisualComfort.reducedMotion(); var cam = e.getCamera(); var l = cam.getLeftVector(); var u = cam.getUpVector(); double wide = 1 / e.getProjectionMatrix().m00(), tall = 1 / e.getProjectionMatrix().m11(), deep = .9;
        ox = lookX * deep; oy = lookY * deep; oz = lookZ * deep; rx = -l.x() * wide * deep; ry = -l.y() * wide * deep; rz = -l.z() * wide * deep; ux = u.x() * tall * deep; uy = u.y() * tall * deep; uz = u.z() * tall * deep; bx = -lookX; by = -lookY; bz = -lookZ;
        double yaw = cam.getYRot(), pace = Mth.clamp(now - c.seen, 0, 2); if (Double.isNaN(c.heading)) c.heading = yaw; double turn = Mth.wrapDegrees(yaw - c.heading); if (!light) { c.heading += turn * (1 - Math.exp(-.45 * pace)); c.seen = now; } double lag = still ? 0 : Mth.clamp(turn / 200, -.10, .10); // they follow the look a little late
        double formed = Double.isNaN(c.form) ? 0 : WhiteWings.smooth((now - c.form) / LAND), open = 1 - c.bird;
        if (open > .02) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 9; i++) {
            double grown = WhiteWings.smooth((age - WhiteWings.OPENS - 4 - i * .8) / 4) * left * open; if (grown <= .02) continue; double h = WhiteWings.hash(i, 31 + side), f = i / 8.0, reach = (.20 + .22 * h) * grown * (1 - .52 * formed * (1 - c.fly)), y0 = -.42 + 1.05 * f, wave = still ? 0 : .025 * Math.sin(now * .14 + i + side);
            for (int j = 0; j < 4; j++) { double s = j / 3.0; put(j * 4, side * (1.08 - reach * s) - lag * s, y0 + (.22 + .30 * f) * s * reach * 3 - .06 * s * s + wave * s, 0, (.030 + .016 * h) * (1 - Math.pow(s, 1.7))); } ribbon(4, bx, by, bz, i % 2 == 0 ? CORE : SHADE, CORE, 1.4, .30);
        }
        if (c.bird > .02) within(c.bird, now, still, lag);
    }
    /** From the eyes of the bird: lances of both wings that stream by, the brow over the look, and the beak with the sword. */
    private static void within(double g, double now, boolean still, double lag) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 11; i++) { double h = WhiteWings.hash(i, 91 + side), a = Math.toRadians(-46 + 98 * i / 10.0 + 5 * (h - .5)), in = 1.7 - (1.7 - (i % 2 == 0 ? .60 : .80) - .16 * h - (still ? 0 : .05 * Math.sin(now * 1.7 + i * 2.1 + side))) * g; for (int j = 0; j < 4; j++) { double s = j / 3.0, r = 1.75 + (in - 1.75) * s; put(j * 4, side * Math.cos(a) * r - lag * s, Math.sin(a) * r - .06 + .05 * s * (1 - s), 0, (.085 + .03 * h) * (1 - Math.pow(s, 1.6))); } ribbon(4, bx, by, bz, i % 2 == 0 ? CORE : SHADE, CORE, 1.4, .30); }
            for (int i = 0; i < 2; i++) { for (int j = 0; j < 4; j++) { double s = j / 3.0; put(j * 4, side * (1.15 - (.98 + .05 * i) * s), 1.22 + .30 * (1 - g) - (.50 - .20 * i) * Math.sqrt(s), 0, .060 * (1 - s * s) + .002); } ribbon(4, bx, by, bz, i == 0 ? CORE : SHADE, CORE, 1.4, .30); }
        }
        double down = -1.0 * (1 - g); for (int j = 0; j < 3; j++) put(j * 4, 0, -.46 + .37 * j / 2 + down, -.002, .0135 * (1 - .45 * j / 2) * (j == 2 ? .1 : 1)); ribbon(3, bx, by, bz, CORE, CORE, 1.4, .30); if (light) return;
        for (int pass = 0; pass < 2; pass++) for (int side = -1; side <= 1; side += 2) for (int j = 0; j < 3; j++) { double m = pass == 0 ? .016 : 0; int color = SenkeiSwords.swapped(pass == 0 ? RIM : side < 0 ? CORE : SHADE) | 0xFF000000; beak(side * (BEAK_X[j] + m), BEAK_Y[j] + down, pass, color); beak(0, BEAK_Y[j] + down, pass, color); beak(0, BEAK_Y[j + 1] + m * 2 + down, pass, color); beak(side * (BEAK_X[j + 1] + m), BEAK_Y[j + 1] + m * (j == 2 ? 2 : 0) + down, pass, color); quads++; }
    }
    private static final double[] BEAK_X = {.50, .25, .085, .0}, BEAK_Y = {-1.25, -.82, -.55, -.38};
    private static void beak(double x, double y, int pass, int color) { double k = pass == 0 ? 1.0 : .985; SenkeiSwords.corner((ox + rx * x + ux * y) * k, (oy + ry * x + uy * y) * k, (oz + rz * x + uz * y) * k, color); }

    // ---- what it leaves on its way ----
    /** White petals hang where the bird went by, and then they fall. */
    private static void way(Minecraft mc, Cast c, double now, boolean mine) {
        if (c.marks < 2 || now - c.passed[c.marks - 1] > WhitePetals.LIFE) return; int each = amount(mc, WhitePetals.WAY), lod; double x0 = c.sx + c.fx * c.run - camX, z0 = c.sz + c.fz * c.run - camZ, y0 = c.ground - camY, away = Math.sqrt(x0 * x0 + y0 * y0 + z0 * z0), fat = 1; if (away > 64) return; lod = LightBird.detail(away); each = Math.min(each, WhitePetals.wayAt(lod)); fat = lod == 0 ? 1 : lod == 1 ? 1.5 : 2.3;
        double sx = c.sx - camX, sz = c.sz - camZ; int n = (c.marks - 1) * each; for (int k = 0; k < n; k++) { double d = (k + .5) / each; WhitePetals.way(k, now - WhitePetals.passed(c.passed, d) - .5, T); if (T[3] <= .02) continue; d += T[2]; flake(k + 77, sx + c.fx * d - c.fz * T[0], y0 + T[1], sz + c.fz * d + c.fx * T[0], k + now * .17, T[1] <= .05 ? 0 : k * 1.7 + now * .23, (k % 17 == 0 ? .21 : .085 + .06 * WhiteWings.hash(k, 87)) * T[3] * fat, mine ? 1.8 : .8); }
    }
    private static final int TONES = 32; private static final int[] BODY = new int[TONES], EDGE = new int[TONES]; static { for (int i = 0; i < TONES; i++) { double k = WhiteWings.hash(i, 88); BODY[i] = SenkeiSwords.swapped(SenkeiSwords.mix(0xFFB9DD, 0xFFF3FA, Math.min(1, k * 1.5))) | 0xFF000000; EDGE[i] = SenkeiSwords.swapped(SenkeiSwords.mix(0xFFE4F2, CORE, k * 2)) | 0xFF000000; } }
    /** A petal of this light, whiter than the ones of the Senkei. {@code near}: none closer to the eyes than this. */
    private static void flake(int k, double x, double y, double z, double yaw, double roll, double size, double near) {
        if (size <= .006 || x * lookX + y * lookY + z * lookZ < 0) return; double d = x * x + y * y + z * z; if (d < near * near) return; if (size * size > d * .0018) size = Math.sqrt(d * .0018); double cx = Mth.cos((float) yaw), sx = Mth.sin((float) yaw), cr = Mth.cos((float) roll), sr = Mth.sin((float) roll), lx = cx * size, ly = sr * size * .6, lz = sx * size, wx = -sx * cr * size * .62, wy = sr * size * .5 + cr * size * .2, wz = cx * cr * size * .62; int body = BODY[k & TONES - 1], edge = EDGE[k & TONES - 1];
        SenkeiSwords.corner(x - lx, y - ly, z - lz, body); SenkeiSwords.corner(x + wx - lx * .1, y + wy, z + wz - lz * .1, edge); SenkeiSwords.corner(x + lx, y + ly, z + lz, edge); SenkeiSwords.corner(x - wx - lx * .1, y - wy, z - wz - lz * .1, body); quads++;
    }

    // ---- the cut on a body ----
    private static void slash(Cast c, double[] cut, double now, boolean mine) {
        double age = now - cut[0]; if (age > PETALS) return; age = Math.max(0, age - (cut[7] > 0 ? ImpactClock.lag(c.owner, Minecraft.getInstance().getFrameTime()) : 0)); double x = cut[1] - camX, y = cut[2] - camY, z = cut[3] - camZ, away = Math.sqrt(x * x + y * y + z * z), scale = cut[4]; if (away > 64) return;
        if (age < CUT_LIFE && away > 1.1) {
            double open = Math.min(1, .55 + age * .9), thin = 1 - WhiteWings.smooth(age / CUT_LIFE), side = cut[5], half = 2.1 * scale * open, dx = c.fx * .55 - c.fz * .75 * side, dy = .42 * side, dz = c.fz * .55 + c.fx * .75 * side, l = Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= l; dy /= l; dz /= l; int n = 9;
            double ahead = Math.min(.55, away * .3) * scale / away; x -= x * ahead; y -= y * ahead; z -= z * ahead; // over the body, not inside it
            for (int j = 0; j < n; j++) { double s = j / (n - 1.0) * 2 - 1, bow = .30 * scale * (1 - s * s); P[j * 4] = x + dx * half * s + c.fx * bow; P[j * 4 + 1] = y + dy * half * s; P[j * 4 + 2] = z + dz * half * s + c.fz * bow; P[j * 4 + 3] = .17 * scale * thin * (1 - Math.pow(Math.abs(s), 1.6)); } ribbon(n, 0, 1, 0, CORE, CORE, away, 1);
        }
        if (light) return; int petals = switch (Minecraft.getInstance().options.particles().get()) { case ALL -> 26; case DECREASED -> 14; case MINIMAL -> 5; }; if (VisualComfort.reducedMotion()) petals = (petals + 1) / 2; if (away > 30) petals = Math.min(petals, 6);
        for (int k = 0; k < petals; k++) {
            int seed = (int) cut[6] * 64 + k + c.owner * 7; double life = PETALS * (.6 + .4 * WhiteWings.hash(seed, 41)); if (age >= life) continue; double a = WhiteWings.hash(seed, 42) * Math.PI * 2, push = (.05 + .22 * WhiteWings.hash(seed, 43)) * scale, run = (1 - Math.exp(-.28 * age)) / .28, ahead = .16 + .22 * WhiteWings.hash(seed, 45), up = .02 + .14 * WhiteWings.hash(seed, 44);
            double px = x + (Math.cos(a) * push + c.fx * ahead) * run, pz = z + (Math.sin(a) * push + c.fz * ahead) * run, py = Math.max(y - scale, y + up * run - .012 * age * age + (WhiteWings.hash(seed, 46) - .5) * .5); if (mine && px * px + py * py + pz * pz < 2.6) continue; SenkeiSwords.leaf(seed, px, py, pz, a + age * .24, age * .3 + a, .115 * Math.min(1, .4 + age) * Math.min(1, (life - age) / 5));
        }
    }
    /** While the blade lights up, a few petals rise from the ground into it. With the Senkei open its swords do it instead: see {@link SenkeiSwords#gather}. */
    private static void gather(Minecraft mc, Cast c, double age, boolean still) {
        double[] held = c.held(); if (held == null || still || c.swords || c.again) return; int n = switch (mc.options.particles().get()) { case ALL -> 44; case DECREASED -> 24; case MINIMAL -> 8; }; double hx = (held[0] + held[3]) * .5 - camX, hy = (held[1] + held[4]) * .5 - camY, hz = (held[2] + held[5]) * .5 - camZ, floor = c.body[1] - 1.4 - camY;
        for (int k = 0; k < n; k++) { double t = (age - 5 * WhiteWings.hash(k, 51)) / 9; if (t <= 0 || t >= 1) continue; double go = t * t * (3 - 2 * t), a = WhiteWings.hash(k, 52) * Math.PI * 2 + go * 2.4, r = (1.2 + 1.8 * WhiteWings.hash(k, 53)) * (1 - go); SenkeiSwords.leaf(k + 900, hx + Math.cos(a) * r, floor + (hy - floor) * go + .05, hz + Math.sin(a) * r, a, a * 2, .11 * Math.min(1, t * 5) * Math.min(1, (1 - t) * 5)); }
    }

    // ---- the end ----
    /** The bird, when the dash is over, and the wings, when the form is, come apart into petals, each from its place on them, that sway down to the ground. */
    private static void fall(Cast c, double now, boolean mine) {
        var mc = Minecraft.getInstance(); double over = after(c, now); if (!Double.isNaN(c.dash) && over >= 0 && over < END) { if (c.shed == null) c.shed = scatter(mc, c, now, true); flakes(c, c.shed, over, .42, mine); }
        if (Double.isNaN(c.fade)) { c.rest = null; return; } if (c.rest == null) { if (!(mc.level.getEntity(c.owner) instanceof AbstractClientPlayer p)) return; c.rest = scatter(mc, c, now, false); c.ground = below(mc, p, .5, -24); } flakes(c, c.rest, now - c.fade, 0, mine);
    }
    private static void flakes(Cast c, double[] at, double since, double push, boolean mine) {
        if (at.length == 0) return; double x0 = at[0] - camX, y0 = at[1] - camY, z0 = at[2] - camZ; int lod = LightBird.detail(Math.sqrt(x0 * x0 + y0 * y0 + z0 * z0)); double fat = lod == 0 ? 1 : lod == 1 ? 1.35 : 2.2;
        for (int i = 0; i * 3 < at.length; i += WhitePetals.shedStep(lod)) { WhitePetals.shed(i, since, push, T); if (T[3] <= .02) continue; double y = Math.max(c.ground + .04, at[i * 3 + 1] + T[2]); flake(i, at[i * 3] + c.fx * T[0] - c.fz * T[1] - camX, y - camY, at[i * 3 + 2] + c.fz * T[0] + c.fx * T[1] - camZ, i + since * .13, y <= c.ground + .05 ? 0 : since * .2 + i, (i % 13 == 0 ? .20 : .085 + .05 * WhiteWings.hash(i, 66)) * T[3] * fat, mine ? 1.8 : .8); }
    }
    /** Once, on the first frame: whatever happens to the body afterwards, they fall from here. */
    private static double[] scatter(Minecraft mc, Cast c, double now, boolean bird) {
        double age = Double.isNaN(c.prepared) || c.again || !Double.isNaN(c.form) || bird ? 1e3 : now - c.prepared, yaw = Math.toRadians(c.yaw); var p = mc.level.getEntity(c.owner); if (!bird && p instanceof LivingEntity l) { yaw = Math.toRadians(l.yBodyRot); aim(c, l.yBodyRot); } boolean form = !Double.isNaN(c.form) && !bird; double large = bird ? BIRD_SIZE : form ? FORM_SIZE + (SIZE - FORM_SIZE) * c.fly : SIZE, unfold = form ? .55 + .45 * c.fly : bird ? 1 : WhiteWings.raised(age);
        double[] b = !bird && Math.abs(now - c.bodyAt) < 3 ? c.body : new double[]{0, 0, 0, -Math.cos(yaw), 0, -Math.sin(yaw), 0, 1, 0, Math.sin(yaw), 0, -Math.cos(yaw)}; double x = b[0], y = b[1], z = b[2]; if (bird) { double way = c.run + .59 - BEHIND; x = c.sx + c.fx * way; y = c.ground + 1.09 - LightBird.POINT * BIRD_SIZE; z = c.sz + c.fz * way; } else if (b != c.body && p != null) { x = p.getX(); y = p.getY() + 1.4; z = p.getZ(); }
        int n = amount(mc, bird ? 460 : 560), k = 0; var at = new double[n * 3]; for (int i = 0; i < n; i++) {
            int lance = i % WhiteWings.STREAKS, side = i / WhiteWings.STREAKS % 2 == 0 ? 1 : -1; double r, u, w; if (bird && i % 4 == 0) { int o = i * 7 % (LightBird.MESH.length / 3) * 3; r = LightBird.MESH[o]; u = LightBird.MESH[o + 1]; w = LightBird.MESH[o + 2]; }
            else { double grown = WhiteWings.opened(lance, age); if (grown < .1) continue; WhiteWings.streak(lance, unfold, bird ? 1 : 0, grown, 0, S); double s = WhiteWings.hash(i, 67) * (WhiteWings.JOINTS - 1.01); int o = (int) s * 4; s -= (int) s; r = (S[o] + (S[o + 4] - S[o]) * s) * side; u = S[o + 1] + (S[o + 5] - S[o + 1]) * s; w = S[o + 2] + (S[o + 6] - S[o + 2]) * s; }
            r *= large; u *= large; w *= large; at[k++] = x + b[3] * r + b[6] * u + b[9] * w; at[k++] = y + b[4] * r + b[7] * u + b[10] * w; at[k++] = z + b[5] * r + b[8] * u + b[11] * w;
        } return Arrays.copyOf(at, k);
    }

    // ---- one strip of light, in P ----
    /** A chain of points with half widths. It lies in the plane whose normal is given, but always turns a little to whoever looks, so it never vanishes edge-on. Core over a wider violet outline that is pushed away from the camera, or, in the light pass, a halo. */
    private static void ribbon(int n, double nx, double ny, double nz, int root, int tip, double away, double near) {
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz); if (nl > 1e-6) { nx /= nl; ny /= nl; nz /= nl; } double rim = (.016 + away * .0016) * Math.min(1, near + .2), push = (.16 + away * .012) * near, least = away * .0011; double px = 0, py = 0, pz = 0, pw = 0, plx = 0, ply = 0, plz = 0; boolean had = false;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 4, b = Math.min(n - 1, i + 1) * 4, o = i * 4; double x = P[o], y = P[o + 1], z = P[o + 2], d = Math.sqrt(x * x + y * y + z * z), w = P[o + 3] * (near > .5 /* thin where it passes by the camera */ ? Mth.clamp((d - .9) / 1.8, 0, 1) : 1), tx = P[b] - P[a], ty = P[b + 1] - P[a + 1], tz = P[b + 2] - P[a + 2]; if (d < 1e-4 || near > .5 && d < 1.0) { had = false; continue; }
            double vx = x / d, vy = y / d, vz = z / d, dot = nx * vx + ny * vy + nz * vz, sign = dot > 0 ? -1 : 1, mx = nx * sign * .55 - vx, my = ny * sign * .55 - vy, mz = nz * sign * .55 - vz, lx = ty * mz - tz * my, ly = tz * mx - tx * mz, lz = tx * my - ty * mx, l = Math.sqrt(lx * lx + ly * ly + lz * lz); if (l < 1e-9) { had = false; continue; } lx /= l; ly /= l; lz /= l;
            if (had) {
                double s = i / (n - 1.0), q = (i - 1) / (n - 1.0);
                if (light) { int c0 = (int) (70 * glow), wide = 0; double h0 = pw * 2.2 + .10 * Math.min(1, near + .1), h1 = w * 2.2 + .10 * Math.min(1, near + .1); for (int k = -1; k <= 1; k += 2) { SenkeiSwords.light(px, py, pz, halo, c0); SenkeiSwords.light(px + plx * h0 * k, py + ply * h0 * k, pz + plz * h0 * k, halo, wide); SenkeiSwords.light(x + lx * h1 * k, y + ly * h1 * k, z + lz * h1 * k, halo, wide); SenkeiSwords.light(x, y, z, halo, i == n - 1 ? c0 / 3 : c0); quads++; } }
                else {
                    int c0 = SenkeiSwords.mix(root, tip, q), c1 = SenkeiSwords.mix(root, tip, s); double w0 = Math.max(least, pw), w1 = Math.max(least * .5, w); quad(px, py, pz, plx, ply, plz, w0, c0, x, y, z, lx, ly, lz, w1, c1);
                    if (!bare) { double pd = Math.sqrt(px * px + py * py + pz * pz), k0 = 1 + push / pd, k1 = 1 + push / d, over = i == n - 1 ? rim * 1.2 / Math.max(.01, Math.sqrt(tx * tx + ty * ty + tz * tz)) : 0; quad(px * k0, py * k0, pz * k0, plx, ply, plz, (w0 + rim * (near > .5 ? Math.min(1, .2 + pd / 4) : 1)) * k0, rimmed, (x + tx * over) * k1, (y + ty * over) * k1, (z + tz * over) * k1, lx, ly, lz, (w1 + rim * (i == n - 1 ? .35 : 1) * (near > .5 ? Math.min(1, .2 + d / 4) : 1)) * k1, rimmed); }
                }
            }
            px = x; py = y; pz = z; pw = w; plx = lx; ply = ly; plz = lz; had = true;
        }
    }
    private static void quad(double x, double y, double z, double lx, double ly, double lz, double w, int c, double x1, double y1, double z1, double mx, double my, double mz, double w1, int c1) {
int a = SenkeiSwords.swapped(c) | tint << 24, b = SenkeiSwords.swapped(c1) | tint << 24;
        SenkeiSwords.corner(x - lx * w, y - ly * w, z - lz * w, a); SenkeiSwords.corner(x + lx * w, y + ly * w, z + lz * w, a); SenkeiSwords.corner(x1 + mx * w1, y1 + my * w1, z1 + mz * w1, b); SenkeiSwords.corner(x1 - mx * w1, y1 - my * w1, z1 - mz * w1, b); quads++;
    }

    /** Java only optimizes what already ran, and the first wings must cost the same as the tenth: a few are computed and thrown away after joining. */
    public static void rehearse() {
        if (!CASTS.isEmpty()) return; ox = 4; oy = 0; oz = 9; rx = 1; ry = rz = 0; uy = 1; ux = uz = 0; bz = 1; bx = by = 0; size = 1; long until = System.nanoTime() + 1_500_000; for (int k = 0; k < 24 && System.nanoTime() < until; k++) { light = k % 2 == 1; glow = .5; for (int side = -1; side <= 1; side += 2) wing(side, 14 + k * 3, k, 1, k % 3 * .5, 1, k % 3, 9 + k * 10, false); arc(1, 0, 9, 1); tails(1, 1, 1, k % 3 * .5, k, -9, false, 0, 9); bird(1, k, 0, 9, false); if (!light) veil(18, 1, 9); } light = false; tint = 255; SenkeiSwords.drop();
    }

    // ---- for the capture only ----
    /** When the drawn blade got to the body, against the moment the damage was told. Read from the frames themselves, two ticks later. */
    private static final List<double[]> TOLD = new ArrayList<>(); private static final Map<Integer, List<double[]>> SEEN = new HashMap<>();
    private static void measure(Cast c, HakuteikenS2C m, double now) { TOLD.add(new double[]{c.owner, now, (m.at().x - c.sx) * c.fx + (m.at().z - c.sz) * c.fz, m.target()}); }
    private static void watch(Cast c, double now) {
        if (Double.isNaN(c.dash)) return; var seen = SEEN.computeIfAbsent(c.owner, k -> new ArrayList<>()); double[] held = c.held(); double tip = held == null ? c.run + 1.9 : (held[3] - c.sx) * c.fx + (held[5] - c.sz) * c.fz; if (now < c.end() + 2) seen.add(new double[]{now, tip, c.run});
        for (var it = TOLD.iterator(); it.hasNext(); ) { var t = it.next(); if (t[0] != c.owner || now < t[1] + 2.5) continue; it.remove(); double blade = Double.NaN, chest = Double.NaN; for (var at : seen) if (at[0] >= c.dash) { if (Double.isNaN(blade) && at[1] >= t[2] - .3) blade = at[0]; if (Double.isNaN(chest) && at[2] >= t[2]) chest = at[0]; }
            com.mojang.logging.LogUtils.getLogger().info("FLUXOHAKU body={} way={} told={} blade={} chest={} cut=0.00", (int) t[3], f(t[2]), f(t[1] - c.dash), f(blade - t[1]), f(chest - t[1])); }
    }
    private static String f(double v) { return String.format(Locale.ROOT, "%.2f", v); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { CASTS.clear(); MOVED.clear(); }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e) { if (e.getLevel().isClientSide()) { CASTS.clear(); MOVED.clear(); } }
}
