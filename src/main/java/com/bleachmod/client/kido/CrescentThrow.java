package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.kido.CrescentBody.Body;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.*;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import com.bleachmod.common.visual.*;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import java.lang.Math;
import java.util.*;
import static com.bleachmod.client.kido.CrescentShow.*;
import static com.bleachmod.client.kido.IceBrush.*;
import static com.bleachmod.client.kido.KidoMaterial.*;
import static com.bleachmod.client.kido.SteelArts.out;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * Crescent Chain on screen: the chain that hangs from his grip is taken by his free hand, thrown, goes around who it meets and freezes him there, pulls, and comes home. Where it is on each tick is in {@link CrescentPath}; whom it took and when it pulled is told by the server, and a chain that did not pull does not look as if it had.
 * Steel stays steel (ch. 132, ep. 48 and 104); ice grows only where it holds somebody (ch. 132; ep. 132, 7.3 to 8.2 s), cut as that of the anime of today.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class CrescentThrow {
    private static final KidoMesh LINK = KidoMesh.of("cr_link"), PLAIN = KidoMesh.of("cr_loop"), MOON = KidoMesh.of("cr_moon"), ARC = KidoMesh.of("line"); private static final int MAX = 16, MOST = 150;
    /** Ice on the ground where he was held or dragged, or where the crescent scratched it. */
    private record Plate(double x, double y, double z, double born, double size, double turn, double melts, int seed) { }
    static final class Art {
        final int id, owner; double start; final Vec3 from; final double fx, fz; Vec3 to; int target = -1; double hit = Double.NaN, cold; final CrescentPath path = new CrescentPath(); final List<Plate> plates = new ArrayList<>(); final Map<Long, Double> ground = new HashMap<>(); int heard, pulls, told; double scratched = -1e9;
        /** The wall it met, and the way out of it. */ Vec3 wall, out; double held, last = Double.NaN; final double[] hand = new double[3]; double handed = -1e9; boolean lived; /** From his feet to the grip and to the fist, as last seen: he may be out of the picture while his chain is in it. */ final double[] grip = new double[3], palm = new double[3]; boolean known, /** he put the sword away, or left the form */ dropped;
        Art(BladeArtS2C m, double start) { id = m.id(); owner = m.owner(); this.start = start; from = m.from(); double yaw = Math.toRadians(m.yaw()); fx = -Math.sin(yaw); fz = Math.cos(yaw); to = from.add(fx * CrescentPath.REACH, 1.2, fz * CrescentPath.REACH); }
        boolean over(double t) { return t > path.loose + CrescentPath.LASTS - CrescentPath.LOOSE; }
        void loose(double t) { if (t < path.loose) path.loose = Math.max(0, t); }
    }
    private static final Map<Integer, Art> ALL = new LinkedHashMap<>(); private static ClientLevel world;
    private CrescentThrow() { }

    /** False when it is not about a chain. */
    static boolean accept(BladeArtS2C m) {
        if (m.task() != BladeArtS2C.CHAIN && !ALL.containsKey(m.id())) return false; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return true; if (world != mc.level) { ALL.clear(); world = mc.level; }
        double now = ImpactClock.arrival(); var a = ALL.get(m.id()); if (a == null) { if (!m.state()) return true; ALL.values().removeIf(old -> old.owner == m.owner() || old.over(now - old.start)); if (ALL.size() >= MAX) ALL.remove(ALL.keySet().iterator().next()); ALL.put(m.id(), a = new Art(m, now - m.age())); a.heard = m.age() > 2 ? 99 : 0; }
        if (now - a.start < m.age()) a.start = now - m.age(); double t = now - a.start;
        switch (m.task()) {
            case BladeArtS2C.CHAIN -> { if (m.targets().isEmpty()) { if (m.age() >= CrescentPath.THROWN - 2 && Double.isNaN(a.hit)) { a.target = -1; a.to = m.to(); wall(mc, a); if (m.age() >= CrescentPath.CATCH) a.loose(CrescentPath.CATCH + 1); } } else { a.target = m.targets().get(0); if (m.age() >= CrescentPath.CATCH) { if (Double.isNaN(a.hit)) a.hit = CrescentPath.CATCH; a.cold = m.size(); if (Double.isNaN(a.path.pulled) && m.age() > CrescentPath.FIRST) a.path.pulled = Math.min(CrescentPath.LAST, m.age() - m.age() % CrescentPath.EVERY); } } }
            case BladeArtS2C.HIT -> { if (mc.level.getEntity(m.targets().isEmpty() ? -1 : m.targets().get(0)) instanceof LivingEntity body) ImpactClock.struck(body, new Vec3(a.fx, 0, a.fz)); }
            case BladeArtS2C.PULL -> { a.path.pulled = Math.max(t - .5, m.age()); a.pulls++; if (mc.level.getEntity(a.target) instanceof LivingEntity body) { Vec3 way = mc.level.getEntity(a.owner) instanceof LivingEntity who ? who.position().subtract(body.position()) : new Vec3(-a.fx, 0, -a.fz); if (way.horizontalDistance() > 1.9) ImpactClock.struck(body, new Vec3(way.x, 0, way.z).normalize().scale(.6)); frost(a, t, body.getX(), body.getY(), body.getZ(), 3, .42, a.pulls * 20); } }
            case BladeArtS2C.END -> a.loose(t);
            default -> { }
        }
        return true;
    }
    private static void wall(Minecraft mc, Art a) { var eye = a.from.add(0, 1, 0); var hit = mc.level.clip(new ClipContext(eye, a.to.add(a.to.subtract(eye).normalize().scale(.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() == HitResult.Type.MISS) { a.wall = null; return; } a.wall = hit.getLocation(); a.out = Vec3.atLowerCornerOf(hit.getDirection().getNormal()); }
    private static Art of(int owner) { Art found = null; for (var a : ALL.values()) if (a.owner == owner) found = a; return found; }

    // ---- what others ask ----
    /** Where he is on the sheet of his body: it follows this clock, and when the chain lets go before its time he takes it back at once. */
    public static float age(int owner, float age, float partial) { var a = of(owner); if (a == null) return age; double t = ImpactClock.now(partial) - a.start; return Math.abs(t - age) > 6 ? age : (float) CrescentPath.pose(t, a.path.loose); }
    /** How hard he pulls right now, 0 to 1. */
    public static double tug(int owner, float partial) { var a = of(owner); return a == null ? 0 : CrescentPath.tug(ImpactClock.now(partial) - a.start, a.path.pulled); }
    /** The chain that hangs from his grip is away. */
    static boolean thrown(int owner, double now) { var a = of(owner); return a != null && now - a.start >= 0 && now - a.start < CrescentPath.over(a.path.loose); }
    /** The frost it left on who it holds, or null. */
    static FrostArts.Coat bound(int entity, float partial) {
        if (ALL.isEmpty()) return null; double now = ImpactClock.now(partial), k = 0; for (var a : ALL.values()) if (a.target == entity && !Double.isNaN(a.hit)) { double t = now - a.start, until = Math.min(a.path.loose, a.cold > 0 ? a.cold : a.path.loose); k = Math.max(k, smooth((t - 9) / 5) * (1 - smooth((t - until) / 7))); }
        return k <= .01 ? null : new FrostArts.Coat((float) (.30 * FrostArts.seen(k)), (float) FrostArts.seen(k), (float) (.9 * FrostArts.seen(k)), (float) (.9 * FrostArts.seen(k)), (float) (.55 * FrostArts.seen(k)), (float) (.25 + .6 * k), true);
    }

    // ---- his free hand ----
    /** Where the fist of his free hand is, from the bones it is really drawn with. */
    public static final class Anchor extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Anchor(PlayerRenderer renderer) { super(renderer); }
        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float swing, float amount, float partial, float age, float yaw, float pitch) {
            if (ALL.isEmpty() || p.isInvisible()) return; var a = of(p.getId()); if (a == null) return; pose.pushPose(); getParentModel().translateToHand(p.getMainArm() == HumanoidArm.RIGHT ? HumanoidArm.LEFT : HumanoidArm.RIGHT, pose); boolean left = p.getMainArm() == HumanoidArm.RIGHT; var q = pose.last().pose().transformPosition(new Vector3f(left ? .06F : -.06F, .60F, -.02F)); pose.popPose(); if (CrescentBody.world(q, a.hand)) a.handed = ImpactClock.now(partial);
        }
    }
    /** The same through his own eyes, from where the hand is drawn. */
    static void seen(AbstractClientPlayer p, Vector3f at, float partial) { var a = of(p.getId()); if (a != null && CrescentBody.world(CrescentBody.lens(new Vector3f(at)), a.hand)) a.handed = ImpactClock.now(partial); }
    /** Nothing else keeps that hand busy. */
    private static boolean free(AbstractClientPlayer p) { return p.getOffhandItem().isEmpty() && !p.isUsingItem() && !p.swinging && !p.isFallFlying() && !com.bleachmod.client.model.ZanpakutoGuardPose.engaged(p, 0); }
    /** After the gesture of the rule he walks and fights as he likes: only that arm still holds the chain. {@code -1}: it does not. */
    private static double holding(AbstractClientPlayer p, float partial) { if (ALL.isEmpty() || !p.isAlive() || p.isSpectator() || p.isSleeping()) return -1; var a = of(p.getId()); if (a == null) return -1; double t = ImpactClock.now(partial) - a.start; return a.dropped || t < 1 || t > a.path.loose + CrescentPath.HOME || !free(p) ? -1 : t; }
    public static void init() { PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("crescent_chain"), 3450, Holding::new); }
    private record Holding(AbstractClientPlayer p) implements IAnimation {
        @Override public boolean isActive() { return holding(p, 0) >= 0; }
        @Override public void setupAnim(float partial) { }
        @Override public FirstPersonMode getFirstPersonMode(float partial) { return FirstPersonMode.VANILLA; }
        @Override public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f v) {
            boolean left = p.getMainArm() == HumanoidArm.RIGHT; if (!part.equals(left ? "leftArm" : "rightArm") || type != TransformType.ROTATION && type != TransformType.BEND) return v; double t = holding(p, partial); var a = of(p.getId()); if (t < 0 || a == null) return v; float w = (float) (smooth((t - 1) / 2) * (1 - smooth((t - a.path.loose - CrescentPath.HOME + 2) / 2))); if (type == TransformType.BEND) return new Vec3f(v.getX() * (1 - w), v.getY() * (1 - w), v.getZ() * (1 - w));
            double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)), dx = (a.target >= 0 ? a.path.at[0] : a.to.x) - p.getX(), dz = (a.target >= 0 ? a.path.at[2] : a.to.z) - p.getZ(), l = Math.max(.1, Math.hypot(dx, dz)), ahead = (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / l, right = (-Math.cos(yaw) * dx - Math.sin(yaw) * dz) / l, tug = CrescentPath.tug(t, a.path.pulled); var to = FrostChoreography.reach(right * (left ? 1 : -1) * (1 - .5 * tug) - .25 * tug, Math.max(.1, ahead) * (1 - .6 * tug), -.30 - .15 * tug, left ? 1 : -1);
            return new Vec3f(Mth.lerp(w, v.getX(), (float) to.x), Mth.lerp(w, v.getY(), (float) to.y), Mth.lerp(w, v.getZ(), (float) to.z));
        }
    }
    @SubscribeEvent public static void hands(RenderHandEvent e) {
        var p = Minecraft.getInstance().player; if (p == null || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || ElementalActionVisuals.frost(p, e.getPartialTick()) != null) return; double t = holding(p, e.getPartialTick()); var a = of(p.getId()); if (t < 0 || a == null) return; float side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; var at = FrostChoreography.chainHand(CrescentPath.pose(t, a.path.loose), CrescentPath.tug(t, a.path.pulled)); var q = new Vector3f((float) at[0] * side, (float) at[1], (float) at[2]); FrostHands.arm(e, p, q, 1, -side, side < 0); seen(p, q, e.getPartialTick());
    }

    // ---- one frame ----
    private static double level(Art a, double x, double y, double z) { long i = (long) Math.floor(x * 2), k = (long) Math.floor(z * 2); return a.ground.computeIfAbsent(i << 32 ^ k & 0xFFFFFFFFL, q -> SteelArts.floor(Minecraft.getInstance(), i / 2.0 + .25, a.from.y, k / 2.0 + .25)); }
    private static void follow(Minecraft mc, Art a, double t, float partial) {
        var p = a.path; p.fx = a.fx; p.fz = a.fz; p.to[0] = a.to.x; p.to[1] = a.to.y; p.to[2] = a.to.z; p.ground = (x, y, z) -> level(a, x, y, z); p.body = a.target >= 0; if (a.target < 0) return;
        if (mc.level.getEntity(a.target) instanceof LivingEntity e && e.isAlive() && !e.isRemoved()) { a.lived = true; p.at[0] = Mth.lerp(partial, e.xo, e.getX()); p.at[1] = Mth.lerp(partial, e.yo, e.getY()); p.at[2] = Mth.lerp(partial, e.zo, e.getZ()); p.tall = e.getBbHeight(); p.wide = e.getBbWidth(); p.turned = Math.toRadians(Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)); if (Math.hypot(p.at[0] - p.feet[0], p.at[2] - p.feet[2]) > 26) a.loose(t); }
        else if (a.lived) a.loose(t); else { a.target = -1; p.body = false; }
    }
    /** It is drawn among what hangs from his sword: {@link CrescentBody} asks for it. Returns whether it shines. */
    static boolean draw(Minecraft mc, Body b, double now, float partial, boolean eyes) {
        var a = of(b.id); if (a == null || world != mc.level) return false; double t = now - a.start; if (t < 0 || a.over(t)) return false; var p = a.path; System.arraycopy(b.stand, 0, p.feet, 0, 3); p.side = b.hand; boolean shown = now - b.held < 1.6; if (!a.known) { a.known = true; for (int k = 0; k < 3; k += 2) { double right = b.stand[3 + k / 2] * b.hand, ahead = b.stand[5 + k / 2]; a.grip[k] = right * .48 + ahead * .15; a.palm[k] = -right * .30 + ahead * .62; } a.grip[1] = .85; a.palm[1] = 1.15; } if (shown) for (int k = 0; k < 3; k++) a.grip[k] = b.ring[k] - b.stand[k]; if (now - a.handed < 1.6) for (int k = 0; k < 3; k++) a.palm[k] = a.hand[k] - b.stand[k]; for (int k = 0; k < 3; k++) p.ring[k] = b.stand[k] + a.grip[k]; follow(mc, a, t, partial);
        double dt = Double.isNaN(a.last) ? 0 : Math.max(0, now - a.last); a.last = now; boolean has = mc.level.getEntity(b.id) instanceof AbstractClientPlayer who && free(who); a.held = clamp(a.held + (has ? dt : -dt) / 2.2); if (t < 3 && has) a.held = Math.max(a.held, smooth((t - .4) / 1.2)); p.held = a.held; for (int k = 0; k < 3; k++) p.fist[k] = b.stand[k] + a.palm[k]; for (int i = 0; i < CrescentChain.NODES; i++) { System.arraycopy(shown ? b.chain.at[i] : p.ring, 0, p.rest[i], 0, 3); if (!shown) p.rest[i][1] -= i * CrescentChain.PITCH; }
        far = away(b.stand[0], b.stand[1] + 1, b.stand[2]) > 46; if (!Double.isNaN(b.ended)) { a.dropped = true; a.loose(t); } through = mc.getCameraEntity() != null && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity().getId() == a.target || DragonArts.through >= 0 && DragonArts.through == a.target; boolean there = Double.isNaN(b.ended) && t < CrescentPath.over(p.loose); if (there) { p.step(t); steel(a, b, t, eyes); arc(a, b, t, eyes); } sounds(a, t);
        near = through ? 1.15 : .3; spark(a, t); if (!Double.isNaN(a.hit)) ice(a, t); else star(a, t); plates(a, t); near = 0; if (there && !p.body && t > CrescentPath.CATCH + 2 && t < p.loose + CrescentPath.HOME - 2 && now - a.scratched > .9) { double[] m = p.line[CrescentPath.NODES - 1]; double g = level(a, m[0], m[1], m[2]); if (m[1] - g < .3) { a.scratched = now; frost(a, t, m[0], g, m[2], 2, .16, (int) (t * 7)); } }
        if (OwnLight.lights() && !Double.isNaN(a.hit)) { double k = smooth((t - 8.5) / 4) * (1 - smooth((t - p.loose - 1) / 6)), flash = VisualComfort.flash() < 1 ? .4 : 1; if (k > .02) OwnLight.lamp(p.at[0], p.at[1] + p.tall * .65, p.at[2], .46F, .76F, .96F, 4, k * (.25 + .5 * night()) + flash * (.9 * Math.exp(-Math.pow((t - 9.5) / 1.6, 2)) + .7 * Math.exp(-Math.pow((t - p.loose - .8) / 1.4, 2)))); }
        return t > 8 && t < 15 || t > p.loose - 1 && t < p.loose + 6 || night() > .4 && mc.options.graphicsMode().get() != net.minecraft.client.GraphicsStatus.FAST && t < p.loose + 8;
    }

    /** Who looks is the one it holds: nothing of it goes right before his eyes. */ private static boolean through;

    // ---- steel ----
    private static final double[] A = new double[3], B = new double[3], C = new double[3];
    /** A place so many blocks before the end of the line. */
    private static double[] sum = new double[CrescentPath.NODES]; private static int seek;
    private static void along(CrescentPath p, double s, double[] to) { while (seek > 0 && sum[seek] > s) seek--; while (seek < CrescentPath.NODES - 2 && sum[seek + 1] < s) seek++; double l = sum[seek + 1] - sum[seek], f = l < 1e-9 ? 0 : clamp((s - sum[seek]) / l); for (int k = 0; k < 3; k++) to[k] = p.line[seek][k] + (p.line[seek + 1][k] - p.line[seek][k]) * f; }
    private static void metal(KidoMesh m, double heat, double lit, double ink, double off) { put(m, STEEL, KidoMaterial.WHITE, 0, 0, 0, heat, lit, 0); if (!far) put(m, INK, KidoMaterial.WHITE, 0, 0, ink * Math.min(1, Math.max(.12, (off - .2) / 2.6)) + (off > 5 ? (off - 5) * .0007 : 0), 0, .25 + .75 * lit, 0); }
    private static void steel(Art a, Body b, double t, boolean eyes) {
        var p = a.path; for (int i = 1; i < CrescentPath.NODES; i++) { double[] q = p.line[i - 1], r = p.line[i]; sum[i] = sum[i - 1] + Math.sqrt((r[0] - q[0]) * (r[0] - q[0]) + (r[1] - q[1]) * (r[1] - q[1]) + (r[2] - q[2]) * (r[2] - q[2])); } double all = sum[CrescentPath.NODES - 1], small = b.chain.size + (1 - b.chain.size) * p.out, run = t - p.pulled; seek = CrescentPath.NODES - 2; if (all < .05) return;
        // A link is as big as far it is from the grip: near it they are those that always hang there.
        double s = all, lit = .5; double more = 1; if (all > 17) more = all / 17; System.arraycopy(p.line[CrescentPath.NODES - 1], 0, B, 0, 3);
        for (int i = 0; i < MOST && s > .02; i++) { double g = (1 + .75 * smooth(s / 1.1) * p.out) * small * more * (eyes ? .40 + .60 * smooth((away(B[0], B[1], B[2]) - .5) / 3) : 1), pitch = CrescentChain.PITCH * g, e = Math.max(0, s - pitch); along(p, e, A); double x = (A[0] + B[0]) / 2, y = (A[1] + B[1]) / 2, z = (A[2] + B[2]) / 2, off = away(x, y, z); if (i % 9 == 0) lit = Math.max(.42, SealedArts.light(mc(), x, y + .3, z));
            if (off > (eyes ? .24 : through ? .95 : .12) && !(far && i % 2 == 0)) { double l = pitch * 1.46 * (far ? 1.8 : 1), d = Math.sqrt((A[0] - B[0]) * (A[0] - B[0]) + (A[1] - B[1]) * (A[1] - B[1]) + (A[2] - B[2]) * (A[2] - B[2])); if (d > 1e-5) { across(B[0] - A[0], B[1] - A[1], B[2] - A[2], b.stand[3] * .8 + b.stand[5] * .6, .05, b.stand[4] * .8 + b.stand[6] * .6); int j = i % 2 == 0 ? 3 : 6, o = 9 - j; double glow = run >= 0 && run < 2.4 ? .55 * Math.exp(-Math.pow((s / all - run / 1.7) * 7, 2)) : 0; at(x, y, z); axes(W[0] * l, W[1] * l, W[2] * l, W[j] * l, W[j + 1] * l, W[j + 2] * l, W[o] * l, W[o + 1] * l, W[o + 2] * l); metal(off < 3.2 ? LINK : PLAIN, .04 * (chance(i * 3L) - .5) + glow, Math.min(1, lit + glow), .0055 * g, off); } }
            System.arraycopy(A, 0, B, 0, 3); s = e; }
        double[] m = p.line[CrescentPath.NODES - 1], d = p.way, n = p.flat; double off = away(m[0], m[1], m[2]); if (off < (eyes ? .40 : through ? 1.35 : .15)) return; lit = Math.max(.46, SealedArts.light(mc(), m[0], m[1] + .3, m[2])); double w = CrescentChain.WIDE * p.big * small, shine = glint(m, n); at(m[0], m[1], m[2]); axes(d[0] * w, d[1] * w, d[2] * w, n[0] * w, n[1] * w, n[2] * w, (d[1] * n[2] - d[2] * n[1]) * w, (d[2] * n[0] - d[0] * n[2]) * w, (d[0] * n[1] - d[1] * n[0]) * w); metal(MOON, .45 * shine, Math.min(1, lit + .25 * shine), .0095, off);
    }
    private static Minecraft mc() { return Minecraft.getInstance(); }
    private static final CrescentPath GHOST = new CrescentPath(); private static final Rail LINE = new Rail();
    /** One thin arc of steel behind the crescent while it swings and flies, and no more. */
    private static void arc(Art a, Body b, double t, boolean eyes) {
        if (still || through || t < 2.2 || t > CrescentPath.CATCH + 3.6 && a.path.body || !a.path.body && t > CrescentPath.CATCH + .5) return; var p = a.path; GHOST.as(p);
        LINE.clear(); int n = 26; double span = t < CrescentPath.CATCH ? 1.5 : .8; double lit = Math.max(.4, SealedArts.light(mc(), b.stand[0], b.stand[1] + 2, b.stand[2])); for (int i = 0; i < n; i++) { double q = t - span * i / (n - 1); if (q < 1.6) break; GHOST.step(q); double[] m = GHOST.line[CrescentPath.NODES - 1], d = GHOST.way; double k = .34 * GHOST.big, x = m[0] + d[0] * k, y = m[1] + d[1] * k, z = m[2] + d[2] * k, w = .085 * (1 - (double) i / (n - 1)) * (eyes ? .5 : 1) + .002; if (away(x, y, z) < (eyes ? .9 : .3)) break; LINE.add(x, y, z, w * .25, w, 1, GHOST.flat[0], GHOST.flat[1], GHOST.flat[2], d[0], d[1], d[2]); }
        if (LINE.n < 3) return; KidoMaterial.along(LINE); put(ARC, STEEL, FROST, 0, 0, 0, .35, lit, 0);
    }
    /** Steel that strikes: a few sparks, for two ticks. */
    private static void spark(Art a, double t) {
        double s = t - CrescentPath.CATCH; if (s < 0 || s > 4 || few() || !a.path.body && a.wall == null) return; double[] h = a.path.line[0]; double x, y, z, ox = -a.fx, oz = -a.fz; if (a.path.body) { x = a.path.at[0] - a.fx * (a.path.wide * .5 + .1); y = a.path.at[1] + a.path.tall * .7; z = a.path.at[2] - a.fz * (a.path.wide * .5 + .1); } else { x = a.wall.x; y = a.wall.y; z = a.wall.z; ox = a.out.x; oz = a.out.z; }
        if (s < 2.6) sparkle(x + ox * .15, y, z + oz * .15, .55 * (1 - s / 3), .8 * (1 - s / 2.6)); for (int i = 0, n = still ? 4 : 11; i < n; i++) { double life = 1.8 + 2 * chance(i * 3L + a.id), q = s / life; if (q >= 1) continue; double vx = ox * .22 + .5 * (chance(i * 5L) - .5), vy = .05 + .34 * (chance(i * 7L) - .25), vz = oz * .22 + .5 * (chance(i * 9L) - .5), r = (1 - Math.exp(-s * .5)) / .5, px = x + vx * r, py = y + vy * r - .02 * s * s, pz = z + vz * r; if (away(px, py, pz) < near) continue; across(vx, vy - .04 * s, vz, .2, 1, .1); double l = .26 * (1 - q), w = .012 * (1 - q); at(px, py, pz); axes(W[0] * l, W[1] * l, W[2] * l, W[3] * w, W[4] * w, W[5] * w, W[6] * w, W[7] * w, W[8] * w); put(SPLINT[i & 3], SPARK, KidoMaterial.WHITE, 0, 0, 0, .25 - .5 * q, 1, 0); }
    }

    // ---- ice ----
    /** Ice opens along the turns and closes over what they hold: blocks with cut faces, longer up and back than down (ch. 132; ep. 132). When the cold ends the big ones fall; when the chain comes loose all of it breaks. */
    private static void ice(Art a, double t) {
        var p = a.path; double until = a.cold > 0 ? Math.min(a.cold, p.loose) : p.loose, size = Math.max(.55, Math.min(2.4, (p.tall / 1.8 + p.wide / .6) / 2)), since = t - p.pulled, shake = since >= 0 && since < 2 && !still ? .03 * Math.sin(since * 9) * (1 - since / 2) : 0; int n = far ? 18 : few() ? 22 : 64;
        for (int i = 0; i < n; i++) { double u = (i + .5) / n, born = 9 + 5.5 * u + chance(i * 3L), leaves = i % 3 == 0 ? p.loose + .6 * chance(i * 5L) : Math.min(p.loose + .8 * chance(i * 5L), until + 3 * chance(i * 7L)), g = out((t - born) / 2.2) * (1 + .18 * Math.sin(Math.PI * clamp((t - born - .8) / 2.5))), fell = t - leaves, gone = smooth((fell - 2) / 7); if (t < born || gone >= 1) continue; p.around(u, A, B); double up = (i % 3 == 0 ? -.70 : .95) * (.45 + .9 * chance(i * 9L)), out = .75, bx = a.fx * .25, bz = a.fz * .25, l = (.24 + .46 * Math.pow(chance(i * 11L), 1.5)) * size * g, w = l * (.19 + .11 * chance(i * 13L)), drop = fell > 0 ? .030 * fell * fell : 0, go = fell > 0 ? .05 * fell : 0, flash = Math.max(.85 * Math.exp(-(t - born) / 2.2), fell > -1 && fell < 2 ? .6 * (1 - Math.abs(fell - .3) / 2) : 0), y = A[1] + (up > 0 ? .06 : -.06) * size + shake - drop; double floor = p.at[1] + .04; if (y < floor) y = floor;
            spike(CRYSTAL[i & 3], A[0] - B[0] * .06 + B[0] * go, y, A[2] - B[2] * .06 + B[2] * go, B[0] * out + bx, up - (fell > 0 ? .1 * fell : 0), B[2] * out + bz, l, w, .22, i + (fell > 0 && !still ? fell * .2 : 0), (i % 4 == 0 ? -.20 : .12) + .55 * chance(i * 15L), flash, gone * 1.05, 2100 + i, .010); }
        if (few() || t < p.loose) { // chips fly to the side he is pulled to
            if (!few() && since >= 0 && since < 7 && t < p.loose) for (int i = 0; i < (still ? 3 : 7); i++) { double life = 4 + 3 * chance(i * 3L + a.pulls), q = since / life; if (q >= 1) continue; p.around(chance(i * 5L + a.pulls), A, B); double v = (1 - Math.exp(-since * .25)) / .25; spike(SPLINT[i & 3], A[0] + (B[0] * .05 - a.fx * .10) * v, A[1] + .06 * v * chance(i * 7L) - .015 * since * since, A[2] + (B[2] * .05 - a.fz * .10) * v, B[0] - a.fx, .5 - .1 * since, B[2] - a.fz, (.10 + .10 * chance(i * 9L)) * (1 - q * q), .020 * (1 - q) + .003, .4, i + since * .3, .6, .5 * (1 - q), 0, 2200 + i, .005); } return; }
        double s = t - p.loose; for (int i = 0; i < (still ? 8 : 22); i++) { double life = 10 + 9 * chance(i * 3L), q = s / life; if (q >= 1) continue; p.around(chance(i * 5L), A, B); double v = (1 - Math.exp(-s * .22)) / .22, k = .05 + .09 * chance(i * 7L), y = Math.max(p.at[1] + .04, A[1] + .09 * v * chance(i * 9L) - .017 * s * s); spike(SPLINT[i & 3], A[0] + B[0] * k * v, y, A[2] + B[2] * k * v, B[0] + .6 * (chance(i * 11L) - .5), .7 - .12 * s, B[2] + .6 * (chance(i * 13L) - .5), (.14 + .22 * chance(i * 15L)) * size * (1 - q * q), .030 * size * (1 - q) + .004, .45, i + (still ? 0 : s * .25), .2 + .5 * chance(i * 17L), .7 * Math.exp(-s / 2.5), 0, 2300 + i, .007); }
    }
    /** Nobody was there: where it met a wall a star of ice stays for a moment. */
    private static void star(Art a, double t) {
        if (a.wall == null || t < CrescentPath.CATCH || a.path.body) return; double s = t - CrescentPath.CATCH, gone = smooth((s - 16 ) / 9); if (gone >= 1) return; double ux = Math.abs(a.out.y) > .5 ? 1 : 0, uy = Math.abs(a.out.y) > .5 ? 0 : 1, rx = a.out.y * 0 - a.out.z * uy, ry = a.out.z * ux, rz = a.out.x * uy - a.out.y * ux; for (int i = 0; i < 11; i++) { double q = 6.2832 * (i + .6 * chance(i * 3L)) / 11, c = Math.cos(q), d = Math.sin(q), g = out((s - .8 * chance(i * 5L)) / 1.6), l = (.24 + .30 * chance(i * 7L)) * g; spike(CRYSTAL[i & 3], a.wall.x + a.out.x * .02, a.wall.y + a.out.y * .02, a.wall.z + a.out.z * .02, rx * c + ux * d + a.out.x * .45, ry * c + uy * d + a.out.y * .45, rz * c + a.out.z * .45, l, l * .17, 0, i, .1 + .4 * chance(i * 9L), .9 * Math.exp(-s / 2.2), gone * 1.1, 2400 + i, .009); }
    }
    private static void frost(Art a, double t, double x, double y, double z, int n, double wide, int seed) { if (a.plates.size() > 90) return; for (int i = 0; i < n; i++) { long k = a.id * 131L + seed + i; double an = 6.2832 * chance(k), r = wide * Math.sqrt(chance(k + 7)) , px = x + Math.cos(an) * r, pz = z + Math.sin(an) * r, g = level(a, px, y, pz); if (Double.isNaN(g) || Math.abs(g - y) > .8 || Math.abs(level(a, px + .3, y, pz) - g) > .1 || Math.abs(level(a, px - .3, y, pz) - g) > .1 || Math.abs(level(a, px, y, pz + .3) - g) > .1 || Math.abs(level(a, px, y, pz - .3) - g) > .1) continue; a.plates.add(new Plate(px, g, pz, t + 1.5 * chance(k + 3), (.10 + .17 * chance(k + 5)) * (wide < .2 ? .6 : 1), an, 16 + 12 * chance(k + 9), (int) (k & 1023))); } }
    private static void plates(Art a, double t) {
        if (!Double.isNaN(a.hit) && a.pulls == 0 && a.plates.isEmpty() && t > 9) frost(a, t, a.path.at[0], a.path.at[1], a.path.at[2], few() ? 6 : 16, .85, 500);
        for (var q : a.plates) { double s = t - q.born, thaw = Math.max(q.born + q.melts, Double.isNaN(a.hit) ? 0 : a.path.loose + 4 + q.melts * .4), gone = smooth((t - thaw) / 8); if (s < 0 || gone >= 1) continue; double g = q.size * (.3 + .7 * out(s / 2.5)), tall = (.015 + .05 * chance(q.seed)) * (1 - .8 * gone) + .004; at(q.x, q.y + .004, q.z); axes(Math.sin(q.turn) * g, 0, Math.cos(q.turn) * g, 0, tall, 0, Math.cos(q.turn) * g, 0, -Math.sin(q.turn) * g); IceBrush.ice(FLOE[q.seed % 5], SHARD, -.35 + .6 * (chance(q.seed * 3L) - .5), .8 * Math.exp(-s / 2.2), gone * 1.15, chance(q.seed * 5L) * 60, .008, away(q.x, q.y, q.z)); }
    }
    /** Cold that leaves the ice, apart because it takes the light of the place. */
    static void air(Body b, double now) {
        var a = of(b.id); if (a == null || few()) return; double t = now - a.start, lit = .42 + .58 * (1 - night()); var p = a.path; if (Double.isNaN(a.hit) || t < 9 || t > p.loose + 14) return; for (int i = 0, n = still ? 3 : 9; i < n; i++) { double life = 12 + 8 * chance(i * 3L), q = ((t - 9) + life * chance(i * 5L)) % life / life, born = t - q * life; if (born < 8.5 || born > p.loose + 2) continue; double an = 6.2832 * chance(i * 7L + (long) Math.floor((t - 9) / life)), r = p.wide * .5 + .15 + .5 * q; puff(p.at[0] + Math.cos(an) * r, p.at[1] + p.tall * .55 - .55 * q, p.at[2] + Math.sin(an) * r, .30 + .35 * q, .20 + .15 * q, .46 * Math.min(1, q * 5) * (1 - q), i + 90, lit); }
    }

    // ---- what is heard ----
    private static void sounds(Art a, double t) {
        double[] cue = {1, 3.2, 5, 8, 10, a.path.loose, a.path.loose + 3, a.path.loose + CrescentPath.HOME}; while (a.heard < cue.length && t >= cue[a.heard]) { int i = a.heard++; if (t > cue[i] + 3) continue; double[] m = a.path.line[CrescentPath.NODES - 1], h = a.path.ring; boolean met = a.path.body || a.wall != null; switch (i) {
            case 0 -> CrescentBody.sound(SoundEvents.CHAIN_PLACE, h, .8F, 1.1F); case 1 -> CrescentBody.sound(SoundEvents.PLAYER_ATTACK_SWEEP, h, .45F, 1.35F); case 2 -> { CrescentBody.sound(SoundEvents.TRIDENT_THROW, h, .6F, 1.15F); CrescentBody.sound(SoundEvents.CHAIN_FALL, h, .9F, 1.2F); }
            case 3 -> { if (met) { CrescentBody.sound(SoundEvents.CHAIN_HIT, m, 1.1F, .85F); CrescentBody.sound(SoundEvents.TRIDENT_HIT, m, .5F, 1.3F); } } case 4 -> { if (met) { CrescentBody.sound(SoundEvents.AMETHYST_CLUSTER_PLACE, m, 1F, .6F); CrescentBody.sound(SoundEvents.POWDER_SNOW_PLACE, m, .9F, .7F); } }
            case 5 -> { if (!Double.isNaN(a.hit)) { CrescentBody.sound(SoundEvents.GLASS_BREAK, m, .8F, .75F); CrescentBody.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, m, .9F, .8F); } else CrescentBody.sound(SoundEvents.CHAIN_FALL, m, .7F, .9F); } case 6 -> CrescentBody.sound(SoundEvents.CHAIN_STEP, m, .8F, .9F); default -> CrescentBody.sound(SoundEvents.CHAIN_PLACE, h, .7F, 1.25F); } }
        if (a.pulls > 0 && a.pulls != a.told) { a.told = a.pulls; if (t - a.path.pulled < 2) { CrescentBody.sound(SoundEvents.CHAIN_BREAK, a.path.line[CrescentPath.NODES / 2], .55F, .80F + .03F * a.pulls); CrescentBody.sound(SoundEvents.AMETHYST_BLOCK_HIT, a.path.at, .7F, .7F + .05F * a.pulls); } }
    }
    public static void clear() { ALL.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
