package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.ground.GroundGlyph;
import com.bleachmod.client.impact.*;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.HakuteikenS2C;
import com.bleachmod.common.technique.SenbonPolicy;
import com.bleachmod.common.visual.WhiteWings;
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
 * The light of the Hakuteiken: wings of white energy, the arc behind the head, the flame around the waist, the wake of the dash and the cut on each body. Everything is a white core over a violet outline, unlit, so it reads
 * against the sky by day and does not darken by night. The shape is in {@link WhiteWings}; the server says when each beat happens, and everything drawn is a function of the time, so whatever ends leaves nothing behind.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class HakuteikenLight {
    /** What the body is doing, for its pose. */
    public static final int NONE = -1, PREPARE = 0, DASH = 1, FORM = 2;
    private static final int MAX = 12, CUTS = 24, WAKE = 48; private static final double FADE = 8, CUT_LIFE = 6, PETALS = 18, END = 34, WAKE_LIFE = 7, LAND = 6, FORM_SIZE = .56, SIZE = .90;
    private static final int CORE = 0xFFFFFF, SHADE = 0xE3DAFF, RIM = 0x7B4DE8, HALO = 0xA98BFF;
    private static final class Cast {
        final int owner; double prepared = Double.NaN, dash = Double.NaN, stop = Double.NaN, form = Double.NaN, fade = Double.NaN; double sx, sy, sz, fx, fz = 1, ground; float yaw;
        /** Base of the neck and the axes of the torso as it was last drawn: right, up, back; in the world. */
        final double[] body = new double[12]; double bodyAt = -1e9; final double[][] cuts = new double[CUTS][]; int cut; final double[][] wake = new double[WAKE][7]; int trail; double heading = Double.NaN, seen; /** Blocks of the dash done on screen, and when. */ double run, ranAt; /** Again while the form was on: the blade is already white and the wings only grow. */ boolean again, first = true; /** 0 on the ground, 1 in flight. */ double fly, flySeen; /** Swords of the Senkei went into the blade. */ boolean swords; /** Where the wings fell apart. */ double[] rest; /** Guard and point of the blade, in the world, as it was drawn last. */ final double[] blade = new double[6]; double bladeAt = -1e9;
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
            case HakuteikenS2C.STOP -> { if (c == null) return; c.stop = now; if (Double.isNaN(c.dash)) c.form = now; else { c.form = now + 1; burst(c, m.at(), now); } }
        }
    }
    private static Cast fresh(int owner) { CASTS.remove(owner); if (CASTS.size() >= MAX) CASTS.remove(CASTS.keySet().iterator().next()); var c = new Cast(owner); CASTS.put(owner, c); return c; }
    /** The server confirmed the damage: the cut crosses the body on this very moment. */
    private static void hurt(Minecraft mc, Cast c, HakuteikenS2C m, double now) {
        var body = mc.level.getEntity(m.target()); double tall = body == null ? 1.8 : body.getBbHeight(); cut(c, now, m.at().x, m.at().y + tall * .56, m.at().z, Mth.clamp(tall / 1.8, .7, 2.2), 0); if (body instanceof LivingEntity l) ImpactClock.struck(l, new Vec3(c.fx, 0, c.fz)); if (c.first) { c.first = false; ImpactClock.hold(c.owner, m.target()); if (own() == c.owner || own() == m.target()) ImpactFrame.start("hakuteiken" + c.owner, now); } if (QA) measure(c, m, now);
    }
    private static void burst(Cast c, Vec3 at, double now) { cut(c, now, at.x, at.y + 1, at.z, 1, 1); }
    /** kind 0: a cut and its petals; 1: only petals, all around, where the dash ends. */
    private static void cut(Cast c, double now, double x, double y, double z, double size, int kind) { c.cuts[c.cut % CUTS] = new double[]{now, x, y, z, size, c.cut % 2 == 0 ? 1 : -1, kind, c.cut, c.cut == 0 ? 1 : 0}; c.cut++; }

    // ---- where the body is on screen ----
    private static final double[] Q = new double[3];
    /** The server moves the body once per tick, in jumps of a block and a half. On screen it runs the same line smoothly, one tick behind, and never ahead of what the server said: nobody is passed before being hurt. False when it is not running. */
    private static boolean place(Cast c, double now, double x, double y, double z) {
        if (Double.isNaN(c.dash)) return false; boolean mine = c.owner == own(), over = !Double.isNaN(c.stop) && now > c.stop;
        if (!over) { double told = mine ? Mth.clamp((x - c.sx) * c.fx + (z - c.sz) * c.fz, 0, SenbonPolicy.HAKU_RANGE) : WhiteWings.travelled(now - c.dash) * SenbonPolicy.HAKU_RANGE, behind = told - c.run; if (now - c.dash > SenbonPolicy.HAKU_DASH_TICKS + 6) return false; // what other players see comes late from the game itself, so there it runs by the clock
            c.run = mine ? Math.max(c.run, Math.min(told, c.run + SenbonPolicy.HAKU_STEP * Math.max(0, now - c.ranAt) * Math.max(1, behind / SenbonPolicy.HAKU_STEP))) : told; c.ranAt = now; }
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
        for (var c : CASTS.values()) wake(c, now);
        for (int pass = 0; pass < 3; pass++) { // solid light, wings of the form, glow
            light = pass == 2; glow = light ? .45 + .35 * VisualComfort.flash() : 0; quads0 = quads;
            for (var c : CASTS.values()) {
                boolean mine = c.owner == own() && first && mc.getCameraEntity() == mc.player; tint = glass(c, now) ? 150 : 255; if (tint < 255 == (pass == 1) || light) { if (mine) edges(mc, c, now, e); else body(mc, c, now, e.getPartialTick()); } tint = 255;
                if (pass != 1) { trail(c, now, mine); for (var cut : c.cuts) if (cut != null) slash(c, cut, now, mine); if (!light) fall(c, now, mine); }
            }
            if (quads == quads0) continue; long from = System.nanoTime();
            if (pass == 1) { var out = buffers.getBuffer(Types.DEPTH); SenkeiSwords.hand(out, true); buffers.endBatch(Types.DEPTH); out = buffers.getBuffer(Types.GLASS); SenkeiSwords.hand(out); buffers.endBatch(Types.GLASS); }
            else { var type = light ? SenkeiSwords.Types.LIGHT : SenkeiSwords.Types.BLADE; var out = buffers.getBuffer(type); SenkeiSwords.hand(out); buffers.endBatch(type); } drawing += System.nanoTime() - from;
        }
        model.popPose(); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); drawNs = drawing; costNs = System.nanoTime() - start - drawing;
    }
    private static boolean light; private static double glow; private static int tint = 255, quads0;
    private static boolean glass(Cast c, double now) { return !Double.isNaN(c.form) && now - c.form > LAND * .5 || c.again && now - c.prepared < WhiteWings.OPENS; }
    private static double ox, oy, oz, rx, ry, rz, ux, uy, uz, bx, by, bz, size;
    /** 0..1: how much of it is still there after the form ended. */
    private static double left(Cast c, double now) { return Double.isNaN(c.fade) ? 1 : 1 - WhiteWings.smooth((now - c.fade) / FADE); }

    private static void body(Minecraft mc, Cast c, double now, float partial) {
        double left = left(c, now); if (left <= 0 || Math.abs(now - c.bodyAt) > 1.5) return; double[] b = c.body; ox = b[0] - camX; oy = b[1] - camY; oz = b[2] - camZ; double away = Math.sqrt(ox * ox + oy * oy + oz * oz); if (away > 64 || ox * lookX + oy * lookY + oz * lookZ < -6) return; int lod = away < 18 ? 0 : away < 36 ? 1 : 2; if (light && lod == 2) return; boolean still = VisualComfort.reducedMotion(); double moving = now - ImpactClock.lag(c.owner, partial);
        double age = Double.isNaN(c.prepared) ? 1e3 : now - c.prepared, formed = Double.isNaN(c.form) ? 0 : WhiteWings.smooth((now - c.form) / LAND), was = c.again ? 1 - WhiteWings.smooth((age - WhiteWings.OPENS) / 9) : 0, sweep = Double.isNaN(c.dash) ? 0 : WhiteWings.smooth((now - c.dash + .6) / 1.8) * (1 - formed);
        if (c.again) age += WhiteWings.WHOLE + 9; formed = Math.max(formed, was); fly(mc, c, now); double folded = formed * (1 - c.fly), unfold = WhiteWings.smooth((age - WhiteWings.OPENS) / 8); unfold += (.60 - unfold) * folded; size = SIZE + (FORM_SIZE - SIZE) * folded;
        // Spread, they hang from the torso; in the dash they follow the way, whatever the body does.
        double yaw = Math.toRadians(c.yaw), k = sweep, rise = .10; axes(b, k, Math.cos(yaw) * -1, 0, Math.sin(yaw) * -1, -c.fx * rise, 1, -c.fz * rise, -c.fx, rise, -c.fz);
        if (age > WhiteWings.OPENS - 1) for (int side = -1; side <= 1; side += 2) wing(side, age, moving, unfold, sweep, left, lod, away, still);
        double closed = WhiteWings.smooth((age - WhiteWings.ARC) / 6) * left; if (closed > 0) arc(closed, lod, away, 1 - .28 * formed);
        double burns = WhiteWings.smooth((age - WhiteWings.WAIST) / 7) * left * (1 - formed * .6); if (burns > .02 && lod < 2) waist(burns, sweep, moving, still, lod, away);
        if (!light && lod < 2 && age < 16) gather(mc, c, age, still); if (light && !c.again && age > WhiteWings.WHITE - 2 && age < WhiteWings.WHITE + 5) flare(c, age - WhiteWings.WHITE, away);
    }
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
    private static final double[] S = new double[WhiteWings.JOINTS * 4], P = new double[32 * 4], A = new double[3];
    /** From right, up, back and half width, to the world, relative to the camera. */
    private static void put(int at, double r, double u, double b, double half) { P[at] = ox + rx * r + ux * u + bx * b; P[at + 1] = oy + ry * r + uy * u + by * b; P[at + 2] = oz + rz * r + uz * u + bz * b; P[at + 3] = half; }

    private static void wing(int side, double age, double now, double unfold, double sweep, double left, int lod, double away, boolean still) {
        int step = lod == 0 ? 1 : lod == 1 ? 2 : 4, joint = lod == 2 ? 2 : 1; double fat = lod == 0 ? 1 : lod == 1 ? 1.55 : 2.4;
        for (int i = 0; i < WhiteWings.STREAKS; i += step) {
            double grown = WhiteWings.opened(i, age) * (left >= 1 ? 1 : left <= 0 ? 0 : WhiteWings.smooth(left * 1.8 - .8 * WhiteWings.hash(i, 19))); if (grown <= .02) continue; double sway = still ? 0 : (.045 + .03 * sweep) * Math.sin(now * (.16 + .5 * sweep) + i * .9 + side) + .05 * Math.sin(now * .11 + side * .3); WhiteWings.streak(i, unfold, sweep, grown, sway, S);
            int n = 0; for (int j = 0; j < WhiteWings.JOINTS; j += joint) put(n++ * 4, S[j * 4] * side * size, S[j * 4 + 1] * size, S[j * 4 + 2] * size, S[j * 4 + 3] * size * fat); ribbon(n, bx + (rx * side * .8 + ux * .6 - bx) * sweep, by + (ry * side * .8 + uy * .6 - by) * sweep, bz + (rz * side * .8 + uz * .6 - bz) * sweep, fill(i), CORE, away, 1);
            if (lod == 0 && i % 3 == 1) { // a flame leaves the upper edge of the arm: energy, not feathers
                double u = WhiteWings.along(i), h = (.20 + .30 * WhiteWings.hash(i, 13)) * grown, lean = .35 + .25 * WhiteWings.hash(i, 15) + sway * 2; WhiteWings.arm(u, unfold, sweep, A); for (int j = 0; j < 3; j++) { double s = j / 2.0; put(j * 4, (A[0] + h * s * (lean + .3 * s)) * side * size, (A[1] + h * s * (1 - .55 * sweep)) * size, (A[2] + h * s * (.25 + 1.6 * sweep)) * size, .085 * (1 - s * s) * size); } ribbon(3, bx, by, bz, CORE, CORE, away, 1);
            }
        }
        double out = Mth.clamp((age - WhiteWings.OPENS) / (WhiteWings.WHOLE - WhiteWings.OPENS), 0, 1) * left; int n = lod == 0 ? 9 : 5; if (out > .03) { for (int j = 0; j < n; j++) { double u = j / (n - 1.0) * out; WhiteWings.arm(u, unfold, sweep, A); put(j * 4, A[0] * side * size, A[1] * size, A[2] * size, (.115 - .06 * j / (n - 1)) * (j == n - 1 ? .2 : 1) * size * fat); } ribbon(n, bx, by, bz, CORE, CORE, away, 1); }
    }
    /** Not a flat sheet: some streaks are a little less white, so the mass keeps its grain. */
    private static int fill(int i) { double k = WhiteWings.hash(i, 17); return SenkeiSwords.mix(CORE, SHADE, i % 2 == 0 ? k * .35 : .45 + k * .55); }

    private static void arc(double closed, int lod, double away, double scale) {
        int n = lod == 0 ? 29 : lod == 1 ? 15 : 9, k = 0; double full = size; size = scale; double[] at = new double[4];
        for (int half = 0; half < 2; half++) { k = 0; for (int i = 0; i <= n / 2; i++) { WhiteWings.arc(half == 0 ? i / (n - 1.0) : 1 - i / (n - 1.0), closed, at, 0); if (at[3] < 0) break; put(k++ * 4, at[0] * size, at[1] * size, at[2] * size, Math.max(.006, at[3]) * size * (lod == 2 ? 2 : 1)); } if (k > 1) ribbon(k, bx, by, bz, CORE, CORE, away, .8); }
        size = full;
    }
    /** A belt of energy that comes from the back and meets in front, under the waist, with tongues of flame. */
    private static void waist(double burns, double sweep, double now, boolean still, int lod, double away) {
        double full = size; size = 1; for (int side = -1; side <= 1; side += 2) {
            int n = 7; for (int j = 0; j < n; j++) { double f = j / (n - 1.0) * burns, a = Math.PI * f; put(j * 4, Math.sin(a) * .40 * side, -.60 - .20 * f * f, Math.cos(a) * .31, .05 + .035 * f); } ribbon(n, rx * side * .5, ry * side * .5, rz * side * .5, CORE, CORE, away, .8);
            for (int i = 0; i < 6; i++) { double f = (i + 1) / 6.0; if (f > burns + .01) break; double a = Math.PI * f, tall = (.16 + .30 * f * (.65 + .5 * WhiteWings.hash(i, side + 23))) * Math.min(1, (burns - f) * 4 + .3), wave = still ? 0 : .12 * Math.sin(now * .35 + i * 1.7 + side), out = .55 + .5 * WhiteWings.hash(i, side + 27);
                for (int j = 0; j < 3; j++) { double s = j / 2.0, r = tall * s; put(j * 4, (Math.sin(a) * (.40 + r * out) + .10 * r) * side + wave * r, -.60 - .20 * f * f + r * (1 - .5 * sweep) * (.7 + .5 * s), Math.cos(a) * (.31 + r * out * .8) + r * sweep * 1.6, .075 * (1 - s * s)); } ribbon(3, bx, by, bz, CORE, CORE, away, .8); }
        }
        size = full;
    }

    // ---- first person: only the ends of the wings, at both edges ----
    /** Where the edge of the screen is, whatever its shape; the middle stays free. In the dash they are pulled back. */
    private static void edges(Minecraft mc, Cast c, double now, RenderLevelStageEvent e) {
        double left = left(c, now), age = Double.isNaN(c.prepared) || c.again ? 1e3 : now - c.prepared; if (left <= 0 || age < WhiteWings.OPENS) return; fly(mc, c, now); boolean still = VisualComfort.reducedMotion(); var cam = e.getCamera(); var l = cam.getLeftVector(); var u = cam.getUpVector(); double wide = 1 / e.getProjectionMatrix().m00(), tall = 1 / e.getProjectionMatrix().m11(), deep = .9;
        ox = lookX * deep; oy = lookY * deep; oz = lookZ * deep; rx = -l.x() * wide * deep; ry = -l.y() * wide * deep; rz = -l.z() * wide * deep; ux = u.x() * tall * deep; uy = u.y() * tall * deep; uz = u.z() * tall * deep; bx = -lookX; by = -lookY; bz = -lookZ;
        double yaw = cam.getYRot(), pace = Mth.clamp(now - c.seen, 0, 2); if (Double.isNaN(c.heading)) c.heading = yaw; double turn = Mth.wrapDegrees(yaw - c.heading); if (!light) { c.heading += turn * (1 - Math.exp(-.45 * pace)); c.seen = now; } double lag = still ? 0 : Mth.clamp(turn / 200, -.10, .10); // they follow the look a little late
        double formed = Double.isNaN(c.form) ? 0 : WhiteWings.smooth((now - c.form) / LAND), sweep = Double.isNaN(c.dash) ? 0 : WhiteWings.smooth((now - c.dash) / 2) * (1 - formed);
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 6; i++) {
            double grown = WhiteWings.smooth((age - WhiteWings.OPENS - 6 - i * .9) / 4) * left; if (grown <= .02) continue; double h = WhiteWings.hash(i, 31 + side), f = i / 5.0, reach = (.15 + .10 * h) * grown * (1 - .45 * formed * (1 - c.fly)) * (1 - .25 * sweep), y0 = -.30 + 1.05 * f, wave = still ? 0 : .025 * Math.sin(now * (.14 + .5 * sweep) + i + side);
            for (int j = 0; j < 4; j++) { double s = j / 3.0; put(j * 4, side * (1.06 - reach * s) - lag * s, y0 + (.16 + .20 * f) * s * (1 - 1.7 * sweep) - .10 * s * s + wave * s, 0, .045 * (1 - Math.pow(s, 1.7))); } ribbon(4, bx, by, bz, fill(i), CORE, 1.4, .30);
        }
    }

    // ---- the wake ----
    /** Remembers where the drawn blade has been during the dash. */
    private static void wake(Cast c, double now) {
        if (Double.isNaN(c.dash) || now < c.dash || now > c.end() + .5) return; double[] held = c.held(); if (held == null) return; if (c.trail > 0 && now - c.wake[(c.trail - 1) % WAKE][0] < .04) return; double[] w = c.wake[c.trail++ % WAKE]; w[0] = now; for (int k = 0; k < 3; k++) { w[1 + k] = held[k] + (held[3 + k] - held[k]) * .55; w[4 + k] = held[3 + k]; }
    }
    private static void trail(Cast c, double now, boolean mine) {
        if (mine || c.trail < 2) return; int n = 0, count = Math.min(c.trail, WAKE), skip = Math.max(1, count / 14); double away = 1e9;
        for (int back = 0; back < count && n < 30; back += back + skip < count || back == count - 1 ? skip : count - 1 - back) { double[] w = c.wake[(c.trail - 1 - back) % WAKE]; double age = (now - w[0]) / WAKE_LIFE; if (age >= 1) break; P[n * 4] = w[4] - camX; P[n * 4 + 1] = w[5] - camY; P[n * 4 + 2] = w[6] - camZ; P[n * 4 + 3] = .085 * (1 - age) * Math.min(1, .25 + n * .35); away = Math.min(away, Math.sqrt(P[n * 4] * P[n * 4] + P[n * 4 + 1] * P[n * 4 + 1] + P[n * 4 + 2] * P[n * 4 + 2])); n++; if (back == count - 1) break; }
        if (n > 1 && away < 64) ribbon(n, 0, 1, 0, CORE, CORE, away, 1);
    }

    // ---- the cut on a body ----
    private static void slash(Cast c, double[] cut, double now, boolean mine) {
        double age = now - cut[0]; if (age > PETALS) return; age = Math.max(0, age - (cut[8] > 0 ? ImpactClock.lag(c.owner, Minecraft.getInstance().getFrameTime()) : 0)); double x = cut[1] - camX, y = cut[2] - camY, z = cut[3] - camZ, away = Math.sqrt(x * x + y * y + z * z), scale = cut[4]; if (away > 64) return;
        if (cut[6] == 0 && age < CUT_LIFE && away > 1.1) {
            double open = Math.min(1, .55 + age * .9), thin = 1 - WhiteWings.smooth(age / CUT_LIFE), side = cut[5], half = 2.1 * scale * open, dx = c.fx * .55 - c.fz * .75 * side, dy = .42 * side, dz = c.fz * .55 + c.fx * .75 * side, l = Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= l; dy /= l; dz /= l; int n = 9;
            double ahead = Math.min(.55, away * .3) * scale / away; x -= x * ahead; y -= y * ahead; z -= z * ahead; // over the body, not inside it
            for (int j = 0; j < n; j++) { double s = j / (n - 1.0) * 2 - 1, bow = .30 * scale * (1 - s * s); P[j * 4] = x + dx * half * s + c.fx * bow; P[j * 4 + 1] = y + dy * half * s; P[j * 4 + 2] = z + dz * half * s + c.fz * bow; P[j * 4 + 3] = .17 * scale * thin * (1 - Math.pow(Math.abs(s), 1.6)); } ribbon(n, 0, 1, 0, CORE, CORE, away, 1);
        }
        if (light) return; int petals = switch (Minecraft.getInstance().options.particles().get()) { case ALL -> 26; case DECREASED -> 14; case MINIMAL -> 5; }; if (VisualComfort.reducedMotion()) petals = (petals + 1) / 2; if (away > 30) petals = Math.min(petals, 6); if (cut[6] == 1) petals *= 2;
        for (int k = 0; k < petals; k++) {
            int seed = (int) cut[7] * 64 + k + c.owner * 7; double life = PETALS * (.6 + .4 * WhiteWings.hash(seed, 41)); if (age >= life) continue; double a = WhiteWings.hash(seed, 42) * Math.PI * 2, push = (.05 + .22 * WhiteWings.hash(seed, 43)) * scale, run = (1 - Math.exp(-.28 * age)) / .28, ahead = cut[6] == 1 ? 0 : .16 + .22 * WhiteWings.hash(seed, 45), up = .02 + .14 * WhiteWings.hash(seed, 44);
            double px = x + (Math.cos(a) * push + c.fx * ahead) * run, pz = z + (Math.sin(a) * push + c.fz * ahead) * run, py = Math.max(y - (cut[6] == 1 ? .95 : 1.0 * scale), y + up * run - .012 * age * age + (WhiteWings.hash(seed, 46) - .5) * .5); if (mine && px * px + py * py + pz * pz < 2.6) continue; SenkeiSwords.leaf(seed, px, py, pz, a + age * .24, age * .3 + a, .115 * Math.min(1, .4 + age) * Math.min(1, (life - age) / 5));
        }
    }
    /** While the blade lights up, a few petals rise from the ground into it. With the Senkei open its swords do it instead: see {@link SenkeiSwords#gather}. */
    private static void gather(Minecraft mc, Cast c, double age, boolean still) {
        double[] held = c.held(); if (held == null || still || c.swords || c.again) return; int n = switch (mc.options.particles().get()) { case ALL -> 44; case DECREASED -> 24; case MINIMAL -> 8; }; double hx = (held[0] + held[3]) * .5 - camX, hy = (held[1] + held[4]) * .5 - camY, hz = (held[2] + held[5]) * .5 - camZ, floor = c.body[1] - 1.4 - camY;
        for (int k = 0; k < n; k++) { double t = (age - 5 * WhiteWings.hash(k, 51)) / 9; if (t <= 0 || t >= 1) continue; double go = t * t * (3 - 2 * t), a = WhiteWings.hash(k, 52) * Math.PI * 2 + go * 2.4, r = (1.2 + 1.8 * WhiteWings.hash(k, 53)) * (1 - go); SenkeiSwords.leaf(k + 900, hx + Math.cos(a) * r, floor + (hy - floor) * go + .05, hz + Math.sin(a) * r, a, a * 2, .11 * Math.min(1, t * 5) * Math.min(1, (1 - t) * 5)); }
    }

    // ---- the end ----
    /** The wings come apart into petals, each from its place on them, that sway down to the ground. */
    private static void fall(Cast c, double now, boolean mine) {
        if (Double.isNaN(c.fade)) { c.rest = null; return; } var mc = Minecraft.getInstance(); int each = switch (mc.options.particles().get()) { case ALL -> 4; case DECREASED -> 2; case MINIMAL -> 1; }; if (VisualComfort.reducedMotion()) each = (each + 1) / 2;
        if (c.rest == null) { // once, on the first frame: whatever happens to the body afterwards, they fall from here
            if (!(mc.level.getEntity(c.owner) instanceof AbstractClientPlayer p)) return; double age = Double.isNaN(c.prepared) || c.again || !Double.isNaN(c.form) ? 1e3 : now - c.prepared, yaw = Math.toRadians(p.yBodyRot); double[] b = Math.abs(now - c.bodyAt) < 3 ? c.body : new double[]{p.getX(), p.getY() + 1.4, p.getZ(), -Math.cos(yaw), 0, -Math.sin(yaw), 0, 1, 0, Math.sin(yaw), 0, -Math.cos(yaw)};
            boolean form = !Double.isNaN(c.form); double large = form ? FORM_SIZE + (SIZE - FORM_SIZE) * c.fly : SIZE, unfold = form ? .6 + .4 * c.fly : WhiteWings.smooth((age - WhiteWings.OPENS) / 8); var at = new double[WhiteWings.STREAKS * 2 * 4 * 3]; int n = 0;
            for (int side = -1; side <= 1; side += 2) for (int i = 0; i < WhiteWings.STREAKS; i++) { double grown = WhiteWings.opened(i, age); if (grown < .1) continue; WhiteWings.streak(i, unfold, 0, grown, 0, S); for (int k = 0; k < 4; k++) { int j = k == 0 ? 2 : k; double q = k == 0 ? .5 : 1, u = S[j * 4] * side * large * q, v = S[j * 4 + 1] * large * q, w = S[j * 4 + 2] * large * q; for (int a = 0; a < 3; a++) at[n++] = b[a] + b[3 + a] * u + b[6 + a] * v + b[9 + a] * w; } }
            c.rest = Arrays.copyOf(at, n); var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(p.position().add(0, .5, 0), p.position().add(0, -24, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); c.ground = hit.getLocation().y;
        }
        double since = now - c.fade; for (int i = 0; i * 3 < c.rest.length; i++) {
            if (i % 4 >= each) continue; double t = since - 4 * WhiteWings.hash(i, 61), life = END * (.65 + .35 * WhiteWings.hash(i, 62)); if (t <= 0 || t >= life) continue; double a = WhiteWings.hash(i, 63) * Math.PI * 2, sway = .22 * Math.sin(t * .22 + a), x = c.rest[i * 3] + Math.cos(a) * (.018 * t + sway) - camX, y = Math.max(c.ground + .04, c.rest[i * 3 + 1] + .03 * t - (.045 + .03 * WhiteWings.hash(i, 64)) * t * Math.min(1, t / 8)) - camY, z = c.rest[i * 3 + 2] + Math.sin(a) * (.018 * t + sway) - camZ, away = x * x + y * y + z * z; if (away > 1600 || mine && away < 3) continue;
            SenkeiSwords.leaf(i + 300, x, y, z, a + t * .13, y + camY <= c.ground + .05 ? 0 : t * .2 + a, .125 * Math.min(1, t / 2) * Math.min(1, (life - t) / 7)); quads++;
        }
    }

    // ---- one strip of light, in P ----
    /** A chain of points with half widths. It lies in the plane whose normal is given, but always turns a little to whoever looks, so it never vanishes edge-on. Core over a wider violet outline that is pushed away from the camera, or, in the light pass, a halo. */
    private static void ribbon(int n, double nx, double ny, double nz, int root, int tip, double away, double near) {
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz); if (nl > 1e-6) { nx /= nl; ny /= nl; nz /= nl; } double rim = (.032 + away * .0022) * Math.min(1, near + .2), push = (.16 + away * .012) * near, least = away * .0011; double px = 0, py = 0, pz = 0, pw = 0, plx = 0, ply = 0, plz = 0; boolean had = false;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 4, b = Math.min(n - 1, i + 1) * 4, o = i * 4; double x = P[o], y = P[o + 1], z = P[o + 2], d = Math.sqrt(x * x + y * y + z * z), w = P[o + 3] * (near > .5 /* thin where it passes by the camera */ ? Mth.clamp((d - .9) / 3.2, 0, 1) : 1), tx = P[b] - P[a], ty = P[b + 1] - P[a + 1], tz = P[b + 2] - P[a + 2]; if (d < 1e-4 || near > .5 && d < 1.0) { had = false; continue; }
            double vx = x / d, vy = y / d, vz = z / d, dot = nx * vx + ny * vy + nz * vz, sign = dot > 0 ? -1 : 1, mx = nx * sign * .55 - vx, my = ny * sign * .55 - vy, mz = nz * sign * .55 - vz, lx = ty * mz - tz * my, ly = tz * mx - tx * mz, lz = tx * my - ty * mx, l = Math.sqrt(lx * lx + ly * ly + lz * lz); if (l < 1e-9) { had = false; continue; } lx /= l; ly /= l; lz /= l;
            if (had) {
                double s = i / (n - 1.0), q = (i - 1) / (n - 1.0);
                if (light) { int c0 = (int) (70 * glow), wide = 0; double h0 = pw * 2.2 + .10 * Math.min(1, near + .1), h1 = w * 2.2 + .10 * Math.min(1, near + .1); for (int k = -1; k <= 1; k += 2) { SenkeiSwords.light(px, py, pz, HALO, c0); SenkeiSwords.light(px + plx * h0 * k, py + ply * h0 * k, pz + plz * h0 * k, HALO, wide); SenkeiSwords.light(x + lx * h1 * k, y + ly * h1 * k, z + lz * h1 * k, HALO, wide); SenkeiSwords.light(x, y, z, HALO, i == n - 1 ? c0 / 3 : c0); quads++; } }
                else {
                    int c0 = SenkeiSwords.mix(root, tip, q), c1 = SenkeiSwords.mix(root, tip, s); double w0 = Math.max(least, pw), w1 = Math.max(least * .5, w); quad(px, py, pz, plx, ply, plz, w0, c0, x, y, z, lx, ly, lz, w1, c1);
                    double pd = Math.sqrt(px * px + py * py + pz * pz), k0 = 1 + push / pd, k1 = 1 + push / d, over = i == n - 1 ? rim * 1.2 / Math.max(.01, Math.sqrt(tx * tx + ty * ty + tz * tz)) : 0; quad(px * k0, py * k0, pz * k0, plx, ply, plz, (w0 + rim * (near > .5 ? Math.min(1, .2 + pd / 4) : 1)) * k0, RIM, (x + tx * over) * k1, (y + ty * over) * k1, (z + tz * over) * k1, lx, ly, lz, (w1 + rim * (i == n - 1 ? .35 : 1) * (near > .5 ? Math.min(1, .2 + d / 4) : 1)) * k1, RIM);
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
        if (!CASTS.isEmpty()) return; ox = 4; oy = 0; oz = 9; rx = 1; ry = rz = 0; uy = 1; ux = uz = 0; bz = 1; bx = by = 0; size = 1; long until = System.nanoTime() + 1_500_000; for (int k = 0; k < 24 && System.nanoTime() < until; k++) { light = k % 2 == 1; glow = .5; for (int side = -1; side <= 1; side += 2) wing(side, 14 + k * 3, k, 1, k % 3 * .5, 1, k % 3, 9 + k * 10, false); arc(1, 0, 9, 1); waist(1, 0, k, false, 0, 9); } light = false; SenkeiSwords.drop();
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
