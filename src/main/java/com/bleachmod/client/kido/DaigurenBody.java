package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.cinematic.HyorinmaruCinematicClient;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.ElementalActionVisuals;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.DaigurenS2C;
import com.bleachmod.common.visual.*;
import com.bleachmod.init.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.*;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * Who is in the Bankai of Hyorinmaru on screen, and how what hangs from each of them moves: the wings open, close and trail behind what the body does, the tail is a chain that follows its root and never stretches, and the third blow of the combo throws it around ({@link DaigurenTail}).
 * How it looks is in {@link DaigurenShow}. Nothing here decides anything: what hurts is told by the server.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class DaigurenBody {
    static final int PIECES = 150;
    /** Who was touched by the tail, and when. */
    record Bite(int target, double at, double x, double y, double z, double tall, double wide) { }
    static final class Body extends DaigurenMotion {
        final int id; double last = Double.NaN, born, ended = Double.NaN;
        final Matrix4f torso = new Matrix4f(), armR = new Matrix4f(), armL = new Matrix4f(), legR = new Matrix4f(), legL = new Matrix4f(); double camX, camY, camZ, caught = -1e9, held = -1e9;
        /** Guard of the blade, where it points and where its back is. */ final double[] blade = new double[9];
        private final Quaterniond turn = new Quaterniond(); private double yaw; final double[] back = new double[3]; final DaigurenMotion.Drive drive = new DaigurenMotion.Drive(); final List<Bite> bites = new ArrayList<>(); int heard;
        int petals = 12; final double[] gone = new double[12]; /** Where the tail left ice on the ground: place, and whether it is known. */ final double[][] ring = new double[DaigurenShow.RING][4];
        /** What the last whole picture was made of: place, way, length, width. */ final double[][] pieces = new double[PIECES][8]; int kept, broke; boolean keeps;
        Body(int id) { this.id = id; }
        void keep(double[] at, double[] way, double length, double wide) { if (kept >= PIECES) return; var q = pieces[kept++]; System.arraycopy(at, 0, q, 0, 3); System.arraycopy(way, 0, q, 3, 3); q[6] = length; q[7] = wide; }
        Matrix4f main() { return hand > 0 ? armR : armL; }
        Matrix4f other() { return hand > 0 ? armL : armR; }
        private final Vector3f v = new Vector3f();
        /** A place of a part of his body, in skin pixels from where it turns, to the world. */
        void part(Matrix4f m, double x, double y, double z, double[] to) { m.transformPosition(v.set((float) (x / 16), (float) (y / 16), (float) (z / 16))); to[0] = v.x + camX; to[1] = v.y + camY; to[2] = v.z + camZ; }
        /** A way in the axes of that part, of length 1. */
        void direction(Matrix4f m, double x, double y, double z, double[] to) { m.transformDirection(v.set((float) x, (float) y, (float) z)).normalize(); to[0] = v.x; to[1] = v.y; to[2] = v.z; }
    }
    private static final Map<Integer, Body> ALL = new LinkedHashMap<>(); private static ClientLevel world; private static final int MAX = 16;
    private DaigurenBody() { }

    /** In the Bankai, alive and to be seen. */
    public static boolean worn(AbstractClientPlayer p) { return p.isAlive() && !p.isSpectator() && PlayerCapability.get(p).map(d -> CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity()) && Reference.FORM_BANKAI.equals(d.getCharacter().getActiveForm())).orElse(false); }
    private static boolean through(AbstractClientPlayer p) { var mc = Minecraft.getInstance(); return mc.player == p && mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson(); }

    // ---- what the server says ----
    public static void accept(DaigurenS2C m) {
        var mc = Minecraft.getInstance(); if (mc.level == null) return; if (world != mc.level) { ALL.clear(); world = mc.level; } var b = ALL.computeIfAbsent(m.owner(), DaigurenBody::fresh); double now = ImpactClock.arrival();
        switch (m.task()) {
            case DaigurenS2C.PETALS -> b.petals = m.value();
            case DaigurenS2C.TAIL -> { b.tail = now - m.value(); b.tailYaw = Math.toRadians(m.yaw()); b.bites.clear(); b.heard = 0; for (var q : b.ring) q[3] = 0; }
            case DaigurenS2C.HIT -> { for (int id : m.targets()) if (mc.level.getEntity(id) instanceof LivingEntity e && b.bites.size() < 32) { b.bites.add(new Bite(id, now, e.getX(), e.getY(), e.getZ(), e.getBbHeight(), e.getBbWidth())); double a = Math.atan2(e.getZ() - b.stand[2], e.getX() - b.stand[0]) + Math.PI / 2 * b.hand; ImpactClock.struck(e, new Vec3(Math.cos(a), 0, Math.sin(a))); if (b.bites.size() == 1) ImpactClock.hold(b.id, id); if (b.bites.size() < 4) { sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, e.position(), 1, .58F); sound(SoundEvents.GLASS_BREAK, e.position(), .9F, .60F); sound(SoundEvents.AMETHYST_BLOCK_BREAK, e.position(), .9F, .62F); } } }
            case DaigurenS2C.STOP -> { if (b.strike(now) >= 0 && b.strike(now) < DaigurenTail.ROUND) b.tail = Double.NaN; }
        }
    }
    private static void sound(SoundEvent what, Vec3 at, float volume, float pitch) { var mc = Minecraft.getInstance(); mc.getSoundManager().play(new SimpleSoundInstance(what, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), at.x, at.y + 1, at.z)); }
    /** The ice creaks while the tail gathers; then the air it throws; and it is quiet until it lands. */
    private static void sounds(Body b, double t) {
        if (t < 0) return; var at = new Vec3(b.stand[0], b.stand[1], b.stand[2]); if (b.heard < 1) { b.heard = 1; if (t < 3) { sound(SoundEvents.AMETHYST_CLUSTER_BREAK, at, .8F, .50F); sound(SoundEvents.POWDER_SNOW_STEP, at, .9F, .55F); } }
        if (b.heard < 2 && t >= DaigurenTail.GATHER + 1.5) { b.heard = 2; if (t < 12) { sound(SoundEvents.ENDER_DRAGON_FLAP, at, .9F, .62F); sound(SoundEvents.TRIDENT_THROW, at, .8F, .55F); } } if (b.heard < 3 && t >= 14.5) { b.heard = 3; if (t < 18 && b.bites.isEmpty()) sound(SoundEvents.AMETHYST_BLOCK_STEP, at, .9F, .55F); }
    }
    private static Body fresh(int id) { if (ALL.size() >= MAX) ALL.remove(ALL.keySet().iterator().next()); var b = new Body(id); b.born = Double.NaN; return b; }
    /** A blow of the combo began for this player. */
    public static void swung(AbstractClientPlayer p, float length, float upswing) { var b = ALL.get(p.getId()); if (b != null) { b.swung = ImpactClock.now(Minecraft.getInstance().getFrameTime()); b.upswing = length * upswing; } }
    /** Ticks since the blade called the tail of this player, or -1: for the pose of his body. */
    public static double strike(int id, float partial) { var b = ALL.get(id); return b == null ? -1 : b.strike(ImpactClock.now(partial)); }

    // ---- the body, exactly as it was drawn ----
    private static final Matrix4f UNVIEW = new Matrix4f(); private static double camX, camY, camZ; private static boolean level;
    @SubscribeEvent public static void sky(RenderLevelStageEvent e) { if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return; e.getPoseStack().last().pose().invert(UNVIEW); var at = e.getCamera().getPosition(); camX = at.x; camY = at.y; camZ = at.z; level = true; gloom(e, at); }
    /** How closed the sky is for who looks from there, 0 to 1; the clouds of the game take it too. */
    public static double gloom(Vec3 cam, float partial) { double k = 0; if (!com.bleachmod.client.model.RyujinSolarShader.shaderPackActive()) for (int id : HyorinmaruCinematicClient.releasing()) k = Math.max(k, DaigurenRelease.gloom(HyorinmaruCinematicClient.stage(id)[0], HyorinmaruCinematicClient.elapsed(id, partial), cam)); return com.bleachmod.client.model.RyujinSolarShader.shaderPackActive() ? 0 : Math.max(k, CrescentBody.gloom(cam, partial)); }
    /** And what is far: or the clouds would stay as light as the fog they fade into. */
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e) { double k = .85 * gloom(e.getCamera().getPosition(), (float) e.getPartialTick()); if (k < .01) return; double day = 1 - .8 * (1 - SealedArts.light(Minecraft.getInstance(), e.getCamera().getPosition().x, e.getCamera().getPosition().y, e.getCamera().getPosition().z)); e.setRed((float) (e.getRed() + (.24 * day - e.getRed()) * k)); e.setGreen((float) (e.getGreen() + (.31 * day - e.getGreen()) * k)); e.setBlue((float) (e.getBlue() + (.42 * day - e.getBlue()) * k)); }
    /** Under a release the sky closes: a dome over what the game painted there, behind everything else. A shader pack paints its own sky, and keeps it. */
    private static void gloom(RenderLevelStageEvent e, Vec3 cam) {
        double k = gloom(cam, e.getPartialTick()); if (k < .01) return; double day = 1 - .8 * (1 - SealedArts.light(Minecraft.getInstance(), cam.x, cam.y, cam.z));
        var m = e.getPoseStack().last().pose(); var out = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder(); boolean writes = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.disableCull(); RenderSystem.depthMask(false); RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader); out.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        double[][] bands = {{-.25, .36, .44, .54, .0}, {.02, .36, .44, .54, .62}, {.22, .22, .30, .42, .86}, {.60, .11, .17, .28, .92}, {1.571, .07, .11, .21, .94}}; for (int i = 0; i < 4; i++) for (int j = 0; j < 16; j++) for (int c = 0; c < 4; c++) { var b = bands[i + (c == 1 || c == 2 ? 1 : 0)]; double a = 6.2832 * (j + (c > 1 ? 1 : 0)) / 16; out.vertex(m, (float) (Math.cos(b[0]) * Math.cos(a) * 90), (float) (Math.sin(b[0]) * 90), (float) (Math.cos(b[0]) * Math.sin(a) * 90)).color((float) (b[1] * day), (float) (b[2] * day), (float) (b[3] * day), (float) (b[4] * k)).endVertex(); }
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(out.end()); RenderSystem.depthMask(writes); RenderSystem.enableCull(); RenderSystem.disableBlend();
    }
    /** Draws nothing: it takes where each part of him is. */
    public static final class Anchor extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Anchor(PlayerRenderer renderer) { super(renderer); }
        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float swing, float amount, float partial, float age, float yaw, float pitch) {
            if (!level || p.isInvisible()) return; var b = ALL.get(p.getId()); if (b == null) { if (!worn(p) && HyorinmaruCinematicClient.elapsed(p.getId(), partial) < 0) return; ALL.put(p.getId(), b = fresh(p.getId())); } var m = getParentModel();
            take(pose, m.body, b.torso); take(pose, m.rightArm, b.armR); take(pose, m.leftArm, b.armL); take(pose, m.rightLeg, b.legR); take(pose, m.leftLeg, b.legL); b.camX = camX; b.camY = camY; b.camZ = camZ; b.caught = ImpactClock.now(partial);
        }
        private static void take(PoseStack pose, net.minecraft.client.model.geom.ModelPart part, Matrix4f to) { pose.pushPose(); part.translateAndRotate(pose); to.set(UNVIEW).mul(pose.last().pose()); pose.popPose(); }
    }
    /** Above the hand of who looks through his own eyes, the same neck and the same head, drawn with the hand itself. */
    private static void hand(Body b, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, AbstractClientPlayer p) {
        pose.pushPose(); Minecraft.getInstance().getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5F, -.5F, -.5F); var m = pose.last().pose(); m.transformPosition(G.set(GUARD, GUARD, 8).div(16)); m.transformPosition(T.set(21.8F, 21.8F, 8).div(16)); m.transformPosition(K.set(GUARD + 3, GUARD - 3, 8).div(16)); pose.popPose();
        T.sub(G).normalize(); K.sub(G); K.sub(T.x * K.dot(T), T.y * K.dot(T), T.z * K.dot(T)).normalize(); double now = ImpactClock.now(Minecraft.getInstance().getFrameTime()); float k = (float) (1 - .30 * DaigurenShow.night()); RenderSystem.setShaderColor(k * .96F, k, Math.min(1, k * 1.06F), 1);
        try { KidoMaterial.begin(0, 0, 0, false); DaigurenShow.hand(G, T, K, left ? -1 : 1, now - b.born); KidoMaterial.end(); } finally { RenderSystem.setShaderColor(1, 1, 1, 1); }
    }
    /** The arm of the sword is the dragon: once its neck and its head are there, his own is not drawn. Only in the world: the doll of the screens has no ice. The game makes every part visible again before each body. */
    @SubscribeEvent public static void arm(RenderPlayerEvent.Pre e) { if (!level || !(e.getEntity() instanceof AbstractClientPlayer p) || !p.getMainHandItem().is(ModItems.HYORINMARU.get())) return; var b = ALL.get(p.getId()); if (b == null || Double.isNaN(b.born) || !Double.isNaN(b.ended) || !worn(p) || ImpactClock.now(e.getPartialTick()) - b.born < 2) return; var m = e.getRenderer().getModel(); boolean left = p.getMainArm() == HumanoidArm.LEFT; (left ? m.leftArm : m.rightArm).visible = false; (left ? m.leftSleeve : m.rightSleeve).visible = false; }
    /** In his own eyes the hand is a little higher in the Bankai: or the star and the head of the dragon would be under the edge of the screen. */
    @SubscribeEvent public static void lift(RenderHandEvent e) { var p = Minecraft.getInstance().player; if (p == null || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !p.getMainHandItem().is(ModItems.HYORINMARU.get())) return; var b = ALL.get(p.getId()); if (b == null || Double.isNaN(b.born) || !Double.isNaN(b.ended)) return; double g = smooth((ImpactClock.now(e.getPartialTick()) - b.born) / 10); e.getPoseStack().translate((p.getMainArm() == HumanoidArm.LEFT ? .09 : -.09) * g, .14 * g, -.05 * g); }
    private static final Vector3f G = new Vector3f(), T = new Vector3f(), K = new Vector3f();
    /** The sword is about to be drawn in his hand: guard, point and back of the blade, from its model. */
    public static void item(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        if (context.firstPerson()) { if (who instanceof AbstractClientPlayer me && stack == me.getMainHandItem() && stack.is(ModItems.HYORINMARU.get()) && !me.isInvisible()) { var own = ALL.get(me.getId()); if (own != null && !Double.isNaN(own.born) && Double.isNaN(own.ended)) hand(own, stack, context, left, pose, me); } return; }
        if (!level || !(who instanceof AbstractClientPlayer p) || context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND || stack != p.getMainHandItem() || !stack.is(ModItems.HYORINMARU.get())) return; var b = ALL.get(p.getId()); if (b == null) return;
        pose.pushPose(); Minecraft.getInstance().getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5F, -.5F, -.5F); var m = pose.last().pose(); UNVIEW.transformPosition(m.transformPosition(G.set(GUARD, GUARD, 8).div(16))); UNVIEW.transformPosition(m.transformPosition(T.set(21.8F, 21.8F, 8).div(16))); UNVIEW.transformPosition(m.transformPosition(K.set(GUARD + 3, GUARD - 3, 8).div(16))); pose.popPose();
        T.sub(G).normalize(); K.sub(G); K.sub(T.x * K.dot(T), T.y * K.dot(T), T.z * K.dot(T)).normalize(); b.blade[0] = G.x + camX; b.blade[1] = G.y + camY; b.blade[2] = G.z + camZ; b.blade[3] = T.x; b.blade[4] = T.y; b.blade[5] = T.z; b.blade[6] = K.x; b.blade[7] = K.y; b.blade[8] = K.z; b.held = ImpactClock.now(Minecraft.getInstance().getFrameTime());
    }
    /** Where the star of the guard is along the diagonal of the picture of the sword, in its pixels. */ private static final float GUARD = 7.5F;

    // ---- how it moves ----
    private static final double[] P = new double[3];
    private static void move(Body b, AbstractClientPlayer p, double now, float partial, double closed) {
        double dt = Double.isNaN(b.last) ? 0 : Math.max(0, Math.min(3, now - b.last)); boolean first = Double.isNaN(b.last) || now - b.last > 10; b.last = now; b.hand = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; var at = p.getPosition(partial); double turn = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)), vx = p.getX() - p.xo, vy = p.getY() - p.yo, vz = p.getZ() - p.zo; if (at.distanceToSqr(b.stand[0], b.stand[1], b.stand[2]) > 64) first = true;
        b.yaw = first ? turn : b.yaw + Math.IEEEremainder(turn - b.yaw, 2 * Math.PI) * (1 - Math.exp(-dt / 2.4)); double fx = -Math.sin(b.yaw), fz = Math.cos(b.yaw), tx = -Math.sin(turn), tz = Math.cos(turn); b.stand[0] = at.x; b.stand[1] = at.y; b.stand[2] = at.z; b.stand[3] = -fz; b.stand[4] = fx; b.stand[5] = fx; b.stand[6] = fz;
        boolean seen = now - b.caught < 1.6; var q = new Quaterniond(); var ground = new Quaterniond().setFromNormalized(new Matrix3d(-tz, 0, tx, 0, 1, 0, -tx, 0, -tz)); if (seen) { b.direction(b.torso, -1, 0, 0, P); double ax = P[0], ay = P[1], az = P[2]; b.direction(b.torso, 0, 0, -1, P); double bx = P[0], by = P[1], bz = P[2]; b.direction(b.torso, 0, -1, 0, P); q.setFromNormalized(new Matrix3d(ax, ay, az, P[0], P[1], P[2], -bx, -by, -bz)); ground.slerp(q, .42, q); } else q.set(ground); // the wings take less than half of the turns of a blow: whole, they would cross in front of whom he strikes
        if (first) b.turn.set(q); else b.turn.slerp(q, 1 - Math.exp(-dt / 1.5)); var v = new Vector3d(); b.turn.transform(v.set(1, 0, 0)); b.hung[0] = v.x; b.hung[1] = v.y; b.hung[2] = v.z; b.turn.transform(v.set(0, 0, -1)); b.hung[3] = v.x; b.hung[4] = v.y; b.hung[5] = v.z; b.turn.transform(v.set(0, 1, 0)); b.hung[6] = v.x; b.hung[7] = v.y; b.hung[8] = v.z; b.back[0] = -b.hung[3]; b.back[1] = -b.hung[4]; b.back[2] = -b.hung[5];
        if (seen) { b.part(b.torso, -1.9, 2.4, 2.0, b.root[0]); b.part(b.torso, 1.9, 2.4, 2.0, b.root[1]); b.part(b.torso, 0, 10.2, 1.9, b.hip); } else { for (int s = 0; s < 2; s++) { double o = s == 0 ? .11 : -.11; b.root[s][0] = at.x - tz * o - tx * .12; b.root[s][1] = at.y + 1.26; b.root[s][2] = at.z + tx * o - tz * .12; } b.hip[0] = at.x - tx * .12; b.hip[1] = at.y + .80; b.hip[2] = at.z - tz * .12; }
        if (now - b.held > 1.6 && seen) { b.part(b.main(), b.hand * -1, 10.5, -2.4, P); System.arraycopy(P, 0, b.blade, 0, 3); b.direction(b.main(), 0, .10, -1, P); System.arraycopy(P, 0, b.blade, 3, 3); b.direction(b.main(), 0, -1, -.10, P); System.arraycopy(P, 0, b.blade, 6, 3); }
        var d = b.drive; d.speed = Math.sqrt(vx * vx + vz * vz); d.forward = vx * tx + vz * tz; d.rise = vy; d.runs = p.isSprinting(); d.ground = p.onGround(); d.falls = !p.onGround() && !p.getAbilities().flying; d.calm = com.bleachmod.client.comfort.VisualComfort.reducedMotion(); d.scene = HyorinmaruCinematicClient.elapsed(p.getId(), partial); var g = ElementalActionVisuals.gesture(p); d.act = g == null ? null : g.kind(); d.acting = g == null ? 0 : p.level().getGameTime() - g.start() + partial; d.closed = closed; b.step(d, now, dt, first);
        for (int i = 0; i < 12; i++) b.gone[i] = Math.max(0, Math.min(1, b.gone[i] + (i >= b.petals ? dt : -dt) / 12));
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */
    public static long costNs, drawNs; public static int drawn; /** The camera of the QA capture stands where this body has its eyes, or -1. */ public static int through = -1;
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) { level = false; drawn = 0; } if (!KidoStage.ours(e)) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) { clear(); return; } if (mc.level != world) { ALL.clear(); world = mc.level; }
        double now = ImpactClock.now(e.getPartialTick()); for (var p : mc.level.players()) if (!ALL.containsKey(p.getId()) && worn(p)) ALL.put(p.getId(), fresh(p.getId())); BIRTHS.keySet().retainAll(HyorinmaruCinematicClient.releasing()); if (ALL.isEmpty() && HyorinmaruCinematicClient.releasing().isEmpty()) return;
        KidoStage.draw(e, (pose, late) -> draw(mc, pose, e.getCamera().getPosition(), e.getPartialTick(), now, late));
    }
    /** What each release on screen keeps. */ private static final Map<Integer, DaigurenRelease.Kept> BIRTHS = new HashMap<>();
    private static void draw(Minecraft mc, PoseStack pose, Vec3 cam, float partial, double now, boolean late) {
        long start = OwnLight.time(); boolean shines = false; DaigurenShow.begin(mc, cam, now, partial); KidoMaterial.begin(cam.x, cam.y, cam.z, late);
        for (var it = ALL.values().iterator(); it.hasNext(); ) { var b = it.next(); var p = mc.level.getEntity(b.id) instanceof AbstractClientPlayer q ? q : null; boolean on = p != null && worn(p) && !p.isInvisible();
            if (on) { if (Double.isNaN(b.born) || !Double.isNaN(b.ended)) { b.born = now; b.ended = Double.NaN; b.last = Double.NaN; p.noCulling = true; } } else if (!Double.isNaN(b.born) && Double.isNaN(b.ended)) { b.ended = now; if (p != null) p.noCulling = false; var at = new Vec3(b.stand[0], b.stand[1], b.stand[2]); sound(SoundEvents.GLASS_BREAK, at, 1, .62F); sound(SoundEvents.AMETHYST_BLOCK_BREAK, at, 1, .72F); } else if (Double.isNaN(b.born) && (p == null || HyorinmaruCinematicClient.elapsed(b.id, partial) < 0) || now - b.ended > 40) { it.remove(); continue; }
            if (!Double.isNaN(b.ended)) { DaigurenShow.broken(b, now - b.ended); shines |= now - b.ended < 8; continue; } if (!on) continue; move(b, p, now, partial, p == mc.player ? DaigurenShow.closed() : 0); double grown = now - b.born, strike = b.strike(now); boolean mine = through(p); sounds(b, strike); DaigurenShow.draw(b, grown, strike, mine, p == mc.player); if (b.kept > 0) b.broke = b.kept; if (DaigurenShow.night() > .4 && mc.options.graphicsMode().get() != net.minecraft.client.GraphicsStatus.FAST || grown < 30 || strike >= 0) { shines = true; DaigurenShow.lamps(b, grown, strike, mine); } }
        for (int id : HyorinmaruCinematicClient.releasing()) { var at = HyorinmaruCinematicClient.stage(id); double t = HyorinmaruCinematicClient.elapsed(id, partial); var k = BIRTHS.computeIfAbsent(id, i -> { var n = new DaigurenRelease.Kept(); n.heard = t > 20 ? 99 : 0; return n; }); DaigurenRelease.draw(k, at[0], at[1], t, ALL.get(id), mc.level.getEntity(id) instanceof AbstractClientPlayer p && through(p)); DaigurenRelease.lamps(k, at[0], at[1], t); if (t > 84 && t < 262) shines = true; }
        long built = System.nanoTime(); OwnLight.shineNs = 0; var model = RenderSystem.getModelViewStack(); model.pushPose(); if (late) model.setIdentity(); model.mulPoseMatrix(pose.last().pose()); RenderSystem.applyModelViewMatrix(); float k = (float) (1 - .12 * DaigurenShow.night()), cold = 1 - k; RenderSystem.setShaderColor(k - cold * .5F, k, Math.min(1, k + cold * .5F), 1);
        try { if (shines) KidoMaterial.endShining(.26F, .44F, .58F); else KidoMaterial.end(); int all = KidoMaterial.quads; KidoMaterial.begin(cam.x, cam.y, cam.z, late); RenderSystem.setShaderColor(1, 1, 1, 1); for (var b : ALL.values()) if (!Double.isNaN(b.born) && Double.isNaN(b.ended) && mc.level.getEntity(b.id) instanceof AbstractClientPlayer p && !p.isInvisible()) DaigurenShow.air(b, now - b.born, now - b.tail, through(p)); for (var birth : BIRTHS.entrySet()) { var at = HyorinmaruCinematicClient.stage(birth.getKey()); if (at != null) DaigurenRelease.air(birth.getValue(), at[0], at[1], HyorinmaruCinematicClient.elapsed(birth.getKey(), partial)); } KidoMaterial.end(); KidoMaterial.quads += all; } finally { RenderSystem.setShaderColor(1, 1, 1, 1); model.popPose(); RenderSystem.applyModelViewMatrix(); } drawn = KidoMaterial.quads; drawNs = OwnLight.time() - built - OwnLight.shineNs; costNs = built - start;
    }

    // ---- his own body under it ----
    /** Over whatever the blade is doing: he goes by with the blow and looks back over his shoulder while the tail comes around ({@link DaigurenPose#blow}). When he strikes again before that, his arms go with the new blow and only the turn of the trunk is left, smaller. */
    public static void init() { PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("daiguren_tail"), 3900, Turn::new); }
    private record Turn(AbstractClientPlayer p) implements IAnimation {
        private double t(float partial) { return ALL.isEmpty() ? -1 : strike(p.getId(), partial); }
        @Override public boolean isActive() { double t = t(Minecraft.getInstance().getFrameTime()); return t >= 0 && t < DaigurenPose.LENGTH; }
        @Override public void setupAnim(float partial) { }
        @Override public FirstPersonMode getFirstPersonMode(float partial) { return FirstPersonMode.NONE; }
        @Override public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f v) {
            double t = t(partial); if (t < 0 || ElementalActionVisuals.gesture(p) != null) return v; var b = ALL.get(p.getId()); double next = b == null || b.swung < b.tail + 1 ? 0 : smooth((ImpactClock.now(partial) - b.swung) / 2.5); var s = DaigurenPose.blow(t, p.getMainArm() == HumanoidArm.LEFT ? -1 : 1);
            var from = v; if (part.equals("head") && type == TransformType.ROTATION) { float k = s.weight(); from = new Vec3f(Mth.lerp(k, v.getX(), (float) Math.toRadians(p.getViewXRot(partial))), Mth.lerp(k, v.getY(), (float) Math.toRadians(Mth.wrapDegrees(Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot) - Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)))), v.getZ()); } // his eyes stay where he looks, whatever the swing did with his head
            var whole = next < 1 ? ElementalActionVisuals.stance(p, s, 1, part, type, from) : v; if (next <= 0) return whole; var light = type == TransformType.ROTATION && (part.equals("body") || part.equals("head")) ? new Vec3f((float) (v.getX() + s.body().x * .25 * s.weight()), (float) (v.getY() + s.body().y * .40 * s.weight()), v.getZ()) : v;
            float k = (float) next; return new Vec3f(Mth.lerp(k, whole.getX(), light.getX()), Mth.lerp(k, whole.getY(), light.getY()), Mth.lerp(k, whole.getZ(), light.getZ()));
        }
    }

    public static void clear() { ALL.clear(); BIRTHS.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
