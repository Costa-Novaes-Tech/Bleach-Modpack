package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.*;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.*;
import com.bleachmod.common.data.*;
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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.*;
import java.lang.Math;
import java.util.*;
import static com.bleachmod.common.visual.IceDragonPath.*;

/**
 * Who holds the Shikai of Hyorinmaru on screen: where his sword is, how the chain with the crescent hangs from its grip, where his blade cut the air, and the twenty-four ticks of the release, which goes on as a picture after the rule is over.
 * There is no ice on his body: that is the mark of the Bankai ({@link DaigurenBody}). How it looks is in {@link CrescentShow}. Nothing here decides anything.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class CrescentBody {
    /** Where the blade cut the air: a place, the way outward and the way it went, and when. */
    static final class Mark { double at = -1e9; final double[] p = new double[3], out = new double[3], way = new double[3]; int seed; }
    static final int MARKS = 40;
    static final class Body {
        final int id; double last = Double.NaN, /** the sword was drawn last */ held = -1e9, /** its chain is there since */ born = Double.NaN, /** he let go of the form */ ended = Double.NaN, /** the release began */ release = Double.NaN, /** and was broken off */ broken = Double.NaN, /** his body went on to something else */ left = Double.NaN;
        final CrescentChain chain = new CrescentChain(); /** Guard, way of the blade and its back. */ final double[] blade = new double[9]; /** The ring at the foot of the grip. */ final double[] ring = new double[3]; final double[] stand = new double[7]; double length = 1; boolean eyes; int hand = 1;
        final Mark[] marks = new Mark[MARKS]; int mark, count; double run; final double[] tip = new double[6]; double cut = -1e9; final CrescentRelease.Kept kept = new CrescentRelease.Kept(); int clinks; double swing = -1e9;
        Body(int id) { this.id = id; for (int i = 0; i < MARKS; i++) marks[i] = new Mark(); }
    }
    private static final Map<Integer, Body> ALL = new LinkedHashMap<>(); private static ClientLevel world; private static final int MAX = 16; /** The chain goes back into the grip in so many ticks. */ static final double HIDES = 6;
    private CrescentBody() { }

    /** In the Shikai, alive, to be seen, and with the sword in his hand. */
    private static boolean worn(AbstractClientPlayer p) { return p.isAlive() && !p.isSpectator() && !p.isInvisible() && p.getMainHandItem().is(ModItems.HYORINMARU.get()) && !com.bleachmod.common.posture.SheathedWeapon.is(p.getMainHandItem()) && PlayerCapability.get(p).map(d -> CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity()) && Reference.FORM_SHIKAI.equals(d.getCharacter().getActiveForm())).orElse(false); }
    private static boolean through(AbstractClientPlayer p) { var mc = Minecraft.getInstance(); return mc.player == p && mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson(); }
    private static Body body(int id) { var b = ALL.get(id); if (b == null) { if (ALL.size() >= MAX) ALL.remove(ALL.keySet().iterator().next()); ALL.put(id, b = new Body(id)); } return b; }
    /** Ticks since he began to release it, or -1. */
    private static double releasing(Body b, double now) { double t = now - b.release; return t >= 0 && t < CrescentRelease.LASTS ? t : -1; }

    // ---- where the sword is, from the matrix it is really drawn with ----
    private static final Matrix4f UNVIEW = new Matrix4f(); private static double camX, camY, camZ; private static float scale = 1; private static boolean level; private static final Vector3f G = new Vector3f(), T = new Vector3f(), K = new Vector3f(), R = new Vector3f();
    @SubscribeEvent public static void sky(RenderLevelStageEvent e) { if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return; e.getPoseStack().last().pose().invert(UNVIEW); var at = e.getCamera().getPosition(); camX = at.x; camY = at.y; camZ = at.z; scale = e.getProjectionMatrix().m11(); level = true; }
    /** The sword is about to be drawn in his hand. Through his own eyes it has a field of view of its own: the same place on the screen, seen by the camera of the world. */
    public static void item(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        if (!(who instanceof AbstractClientPlayer p) || stack != p.getMainHandItem() || !stack.is(ModItems.HYORINMARU.get())) return; boolean eyes = context.firstPerson(); if (!eyes && (!level || context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) return; var b = ALL.get(p.getId()); if (b == null) return;
        pose.pushPose(); Minecraft.getInstance().getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(context).apply(left, pose); pose.translate(-.5F, -.5F, -.5F); var m = pose.last().pose(); m.transformPosition(G.set(7.5F, 7.5F, 8).div(16)); m.transformPosition(T.set(21.8F, 21.8F, 8).div(16)); m.transformPosition(K.set(10.5F, 4.5F, 8).div(16)); m.transformPosition(R.set(1.5F, 1.5F, 8).div(16)); pose.popPose();
        if (eyes) { float k = RenderSystem.getProjectionMatrix().m11() / scale; for (var q : new Vector3f[]{G, T, K, R}) q.mul(k, k, 1); } for (var q : new Vector3f[]{G, T, K, R}) { UNVIEW.transformPosition(q); if (!q.isFinite()) return; } // a place that is not one would hold the game forever in the search for the ground
        b.ring[0] = R.x + camX; b.ring[1] = R.y + camY; b.ring[2] = R.z + camZ; T.sub(G); b.length = T.length(); T.normalize(); K.sub(G); K.sub(T.x * K.dot(T), T.y * K.dot(T), T.z * K.dot(T)).normalize(); b.blade[0] = G.x + camX; b.blade[1] = G.y + camY; b.blade[2] = G.z + camZ; b.blade[3] = T.x; b.blade[4] = T.y; b.blade[5] = T.z; b.blade[6] = K.x; b.blade[7] = K.y; b.blade[8] = K.z;
        double now = ImpactClock.now(Minecraft.getInstance().getFrameTime()); if (b.eyes != eyes) { b.eyes = eyes; b.chain.forget(); b.count = 0; } cut(b, p, now); b.held = now;
    }
    /** The blow leaves ice along its way, in the air (the anime of today, against Cang Du: a line of crystals where the blade went by). */
    /** A place of the hand that is drawn through his own eyes, as the camera of the world would see it. */
    static Vector3f lens(Vector3f q) { float k = RenderSystem.getProjectionMatrix().m11() / scale; return q.mul(k, k, 1); }
    /** From the eyes to the world; false when there is no such place now. */
    static boolean world(Vector3f q, double[] to) { UNVIEW.transformPosition(q); if (!q.isFinite()) return false; to[0] = q.x + camX; to[1] = q.y + camY; to[2] = q.z + camZ; return true; }
    private static void cut(Body b, AbstractClientPlayer p, double now) {
        double x = b.blade[0] + b.blade[3] * b.length, y = b.blade[1] + b.blade[4] * b.length, z = b.blade[2] + b.blade[5] * b.length, dx = x - b.tip[0], dy = y - b.tip[1], dz = z - b.tip[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz); boolean on = worn(p) && BladeTrail.cutting(b.id) && now - b.cut < 3 && l < 5;
        if (on) { double gap = .24; if (b.run <= 0) b.swing = now; b.run += l; while (b.run >= gap && l > 1e-4) { b.run -= gap; double f = clamp(1 - b.run / l); var m = b.marks[b.mark = (b.mark + 1) % MARKS]; m.at = now - (1 - f) * (now - b.cut); m.seed = b.count++ * 7 + b.id; double in = .30 * chance(m.seed * 3L) * b.length; for (int k = 0; k < 3; k++) { m.out[k] = b.blade[3 + k]; m.way[k] = (k == 0 ? dx : k == 1 ? dy : dz) / l; m.p[k] = b.tip[k] + (k == 0 ? dx : k == 1 ? dy : dz) * f - b.blade[3 + k] * in; } } } else b.run = 0;
        b.tip[0] = x; b.tip[1] = y; b.tip[2] = z; b.cut = now;
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */ public static long costNs, drawNs; public static int drawn;
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) { level = false; drawn = 0; costNs = drawNs = 0; } if (!KidoStage.ours(e)) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) { clear(); return; } if (mc.level != world) { ALL.clear(); world = mc.level; }
        double now = ImpactClock.now(e.getPartialTick()); for (var p : mc.level.players()) { double t = ZanpakutoReleaseAnimation.frost(p, e.getPartialTick()); if (t < 0 && !ALL.containsKey(p.getId()) && !worn(p)) continue; var b = body(p.getId()); if (t >= 0 && !(Math.abs(now - t - b.release) < 6)) { b.release = now - t; b.broken = b.left = Double.NaN; b.kept.begin(t); } }
        if (ALL.isEmpty()) return; KidoStage.draw(e, (pose, late) -> draw(mc, pose, e.getCamera().getPosition(), e.getPartialTick(), now, late));
    }
    private static void draw(Minecraft mc, PoseStack pose, Vec3 cam, float partial, double now, boolean late) {
        long start = OwnLight.time(); boolean shines = false; CrescentShow.begin(mc, cam, now, partial); KidoMaterial.begin(cam.x, cam.y, cam.z, late);
        for (var it = ALL.values().iterator(); it.hasNext(); ) { var b = it.next(); var p = mc.level.getEntity(b.id) instanceof AbstractClientPlayer q ? q : null; double t = releasing(b, now); boolean on = p != null && worn(p); if (p == null || !on && t < 0 && (Double.isNaN(b.born) || now - b.ended > HIDES + 30)) { it.remove(); continue; }
            stand(b, p, partial); boolean eyes = through(p); if (on) { if (Double.isNaN(b.born) || !Double.isNaN(b.ended)) { b.born = t >= 0 ? now : now - 60; b.ended = Double.NaN; b.chain.forget(); } } else if (!Double.isNaN(b.born) && Double.isNaN(b.ended)) b.ended = now;
            if (t >= 0 && !on && Double.isNaN(b.broken) && ZanpakutoReleaseAnimation.frost(p, partial) < 0) b.broken = t; // somebody broke it off before the form changed, or he let go of it at once
            hang(mc, b, now); CrescentShow.draw(b, now, eyes); shines |= CrescentThrow.draw(mc, b, now, partial, eyes); if (t >= 0) { CrescentRelease.draw(b, t, eyes); CrescentRelease.lamps(b, t); shines |= t < 30; } if (CrescentShow.night() > .4 && now - b.swing < 12 && mc.options.graphicsMode().get() != net.minecraft.client.GraphicsStatus.FAST) shines = true; }
        long built = System.nanoTime(); OwnLight.shineNs = 0; var model = RenderSystem.getModelViewStack(); model.pushPose(); if (late) model.setIdentity(); model.mulPoseMatrix(pose.last().pose()); RenderSystem.applyModelViewMatrix(); float k = (float) (1 - .12 * CrescentShow.night()), cold = 1 - k; RenderSystem.setShaderColor(k - cold * .5F, k, Math.min(1, k + cold * .5F), 1);
        try { if (shines) KidoMaterial.endShining(.26F, .44F, .58F); else KidoMaterial.end(); int all = KidoMaterial.quads; KidoMaterial.begin(cam.x, cam.y, cam.z, late); RenderSystem.setShaderColor(.86F, .96F, 1.10F, 1); for (var b : ALL.values()) { CrescentShow.air(b, now); CrescentThrow.air(b, now); double t = releasing(b, now); if (t >= 0) CrescentRelease.air(b, t); } KidoMaterial.end(); all += KidoMaterial.quads; KidoMaterial.begin(cam.x, cam.y, cam.z, late); RenderSystem.setShaderColor(.66F, .84F, 1.12F, 1); for (var b : ALL.values()) { double t = releasing(b, now); if (t >= 0) CrescentRelease.clouds(b, t); } KidoMaterial.end(); KidoMaterial.quads += all; } finally { RenderSystem.setShaderColor(1, 1, 1, 1); model.popPose(); RenderSystem.applyModelViewMatrix(); } drawn = KidoMaterial.quads; drawNs = OwnLight.time() - built - OwnLight.shineNs; costNs = built - start;
    }
    private static void stand(Body b, AbstractClientPlayer p, float partial) { var at = p.getPosition(partial); double turn = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)), fx = -Math.sin(turn), fz = Math.cos(turn); b.hand = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1; b.stand[0] = at.x; b.stand[1] = at.y; b.stand[2] = at.z; b.stand[3] = -fz; b.stand[4] = fx; b.stand[5] = fx; b.stand[6] = fz; }
    /** The chain falls link by link after the form changed, hangs, and goes back into the grip when he lets go of the form or of the sword. */
    private static void hang(Minecraft mc, Body b, double now) {
        double dt = Double.isNaN(b.last) ? 0 : Math.max(0, now - b.last); b.last = now; if (Double.isNaN(b.born) || now - b.held > 1.6) { b.chain.forget(); return; } double grown = now - b.born; b.chain.size = b.eyes ? .46 : 1; b.chain.out = CrescentChain.LINKS * (Double.isNaN(b.ended) ? clamp((grown - .5) / 6) : 1 - clamp((now - b.ended) / HIDES)); if (dt > 6) b.chain.forget();
        var end = b.chain.at[CrescentChain.NODES - 1]; double floor = SteelArts.floor(mc, grown < 1 ? b.ring[0] : end[0], b.stand[1], grown < 1 ? b.ring[2] : end[2]);
        b.chain.step(b.ring[0], b.ring[1], b.ring[2], b.stand[0], b.stand[1], b.stand[2], (b.stand[3] * b.hand * .80 - b.stand[5] * .62) * AFLOAT, (b.stand[4] * b.hand * .80 - b.stand[6] * .62) * AFLOAT, VisualComfort.reducedMotion() ? 0 : .0026, now * .09 + b.id, dt, (x, y, z) -> floor);
        if (b.clinks == 0 && grown > 5 && grown < 12) { b.clinks = 1; sound(SoundEvents.CHAIN_PLACE, end, .7F, 1.15F); } if (b.clinks == 1 && grown > 7.5 && grown < 14) { b.clinks = 2; sound(SoundEvents.CHAIN_FALL, end, .6F, .9F); sound(SoundEvents.AMETHYST_BLOCK_HIT, end, .5F, .8F); } if (grown < 1) b.clinks = 0;
    }
    /** It does not hang straight down: it floats out to the side of the sword and behind him, as in ch. 132 and 334. */ private static final double AFLOAT = CrescentChain.PULL * 1.12;
    static void sound(SoundEvent what, double[] at, float volume, float pitch) { Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(what, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), at[0], at[1], at[2])); }

    /** Ticks since he began to release it, or -1 when he does not, or it was broken off: then what is on his screen goes at once. */
    static double ownRelease(AbstractClientPlayer p, float partial) { var b = ALL.get(p.getId()); if (b == null || !Double.isNaN(b.broken) || !p.isAlive() || !p.getMainHandItem().is(ModItems.HYORINMARU.get()) || com.bleachmod.common.posture.SheathedWeapon.is(p.getMainHandItem())) return -1; double t = releasing(b, ImpactClock.now(partial)); return t >= 0 && t < CrescentPose.COMMIT - .5 && ZanpakutoReleaseAnimation.frost(p, partial) < 0 ? -1 : t; }

    /** How closed the sky is for who looks from there, 0 to 1: {@link DaigurenBody#gloom} paints it. */
    static double gloom(Vec3 cam, float partial) { double k = 0, now = ImpactClock.now(partial); for (var b : ALL.values()) { double t = releasing(b, now); if (t >= 0) k = Math.max(k, CrescentRelease.gloom(b, t, cam)); } return k; }

    // ---- his own body in the release ----
    /** Where he is in the sheet, and how much of it is left, or null. */
    private static double[] pose(AbstractClientPlayer p, float partial) {
        double now = ImpactClock.now(partial); var b = ALL.get(p.getId()); double t = b == null ? -1 : now - b.release; if (!(t >= 0)) { t = ZanpakutoReleaseAnimation.frost(p, partial); if (t < 0) return null; } if (t >= CrescentPose.LENGTH || !p.isAlive() || p.isSpectator() || p.isSleeping()) return null;
        double left = b == null || Double.isNaN(b.left) ? 1 : 1 - clamp((now - b.left) / 5); if (b != null && !Double.isNaN(b.broken)) left = Math.min(left, 1 - clamp((t - b.broken) / 4)); return left <= 0 ? null : new double[]{t, left};
    }
    /** After the rule gives him back his body, anything he does takes it. */
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return; double now = ImpactClock.ticks();
        for (var b : ALL.values()) { double t = now - b.release; if (!(t >= 2 && t < CrescentPose.LENGTH) || !Double.isNaN(b.left) || !(mc.level.getEntity(b.id) instanceof AbstractClientPlayer p)) continue; boolean free = t >= CrescentPose.BUSY, taken = PlayerCapability.get(p).map(d -> d.getGuard().shownActive() || d.getGuard().shownBroken() || d.getStatus().isDodging()).orElse(false) || p.isUsingItem() || p.isFallFlying() || p.isVisuallySwimming(); if (taken || free && (p.swinging || p.walkAnimation.speed() > .12F || !p.onGround() || ElementalActionVisuals.busy(p))) b.left = now; }
    }
    /** Over the swings and the gestures of the techniques, under the scenes. */
    public static void init() { PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("crescent_release"), 3950, Releasing::new); }
    private record Releasing(AbstractClientPlayer p) implements IAnimation {
        @Override public boolean isActive() { return pose(p, 0) != null; }
        @Override public void setupAnim(float partial) { }
        @Override public FirstPersonMode getFirstPersonMode(float partial) { return FirstPersonMode.VANILLA; }
        @Override public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f v) { var at = pose(p, partial); return at == null ? v : ElementalActionVisuals.stance(p, CrescentPose.release(at[0], p.getMainArm() == HumanoidArm.LEFT ? -1 : 1), (float) at[1], part, type, v); }
    }
    /** The same through his own eyes. */
    @SubscribeEvent public static void hands(RenderHandEvent e) {
        var p = Minecraft.getInstance().player; if (p == null || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !e.getItemStack().is(ModItems.HYORINMARU.get())) return; var at = pose(p, e.getPartialTick()); if (at == null || at[0] >= CrescentPose.HAND_LENGTH) return; double age = at[0]; float weight = (float) at[1], side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        var held = SteelHands.resting(e, p); double[] rest = {held.grip().x * side, held.grip().y, held.grip().z, held.blade().x * side, held.blade().y, held.blade().z}, row = CrescentPose.firstPerson(age, rest); for (int i = 0; i < 6; i++) row[i] = rest[i] + (row[i] - rest[i]) * weight; float in = (float) clamp(Math.min(age / 1.5, (CrescentPose.HAND_LENGTH - age) / 5)) * weight, shown = (float) clamp(Math.min(age / 3, (CrescentPose.HAND_LENGTH - age) / 5)) * weight;
        var hand = new Vector3f((float) row[0] * side, (float) row[1], (float) row[2]); FrostHands.arm(e, p, hand, in, side, side > 0); if (p.getOffhandItem().isEmpty() && age < 17) { var other = CrescentPose.otherHand(age); FrostHands.arm(e, p, new Vector3f((float) other[0] * side, (float) other[1] - (1 - weight) * .6F, (float) other[2]), 1, -side, side < 0); }
        SteelHands.place(e, held, hand, new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize(), shown, 1);
    }

    public static void clear() { ALL.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
