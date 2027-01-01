package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.light.OwnLight;
import com.bleachmod.client.model.RyujinSolarShader;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import com.bleachmod.common.visual.IceDragonPath;
import com.bleachmod.common.visual.IceDragonPath.Course;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;
import java.util.*;

/**
 * The ice dragons of the Shikai on screen: who sent each one, since when, whom it met and where it stopped. How one looks is in {@link DragonShow}, where it is on each tick in {@link IceDragonPath}.
 * What hurts is the entity on the server; this follows the same clock and knows the same walls, so nothing has to be told while it flies.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class DragonArts {
    /** On screen at once; those that still fly may be more, up to the second. */
    private static final int MAX = 6, MAX_FLYING = 16, MAX_BITES = 16;
    /** Nothing is left after this tick. */
    static final double OVER = 95;
    /** Whom the head went through: the body, seen as last known. */
    static final class Bite { final int target; final double t; double x = Double.NaN, y, z, tall = 1.8, wide = .6; Bite(int target, double t) { this.target = target; this.t = t; } }
    static final class Dragon {
        final int id, owner; double start; final Vec3 from; final double fx, fz; /** 1, or -1 for who holds the sword in the left hand: all of it is the mirror image. */ final double side;
        Course course = Course.WHOLE; boolean cut; /** The wall it will meet: a place on it and the way out of it. */ Vec3 wall, out; final List<Bite> bites = new ArrayList<>(); final double[] snaps = new double[MAX_BITES];
        /** What {@link DragonShow} found out once and keeps. */ final DragonShow.Kept kept = new DragonShow.Kept();
        Dragon(BladeArtS2C m, double start, double side) { id = m.id(); owner = m.owner(); this.start = start; from = m.from(); double yaw = Math.toRadians(m.yaw()); fx = -Math.sin(yaw); fz = Math.cos(yaw); this.side = side; }
        /** From the axes of the drawing to the world. */
        double wx(double x, double y) { return from.x - fz * x * side + fx * y; }
        double wz(double x, double y) { return from.z + fx * x * side + fz * y; }
        double over() { return course.end() + OVER - IceDragonPath.BREAK; }
    }
    private static final Map<Integer, Dragon> ALL = new LinkedHashMap<>(); private static ClientLevel world;
    private DragonArts() { }

    /** False when it is not about a dragon. */
    static boolean accept(BladeArtS2C m) {
        if (m.task() != BladeArtS2C.DRAGON && !ALL.containsKey(m.id())) return false; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return true; if (world != mc.level) { ALL.clear(); world = mc.level; }
        double now = ImpactClock.arrival(), age = m.age(); var d = ALL.get(m.id());
        if (m.state()) {
            if (d != null) return true; double side = mc.level.getEntity(m.owner()) instanceof LivingEntity who && who.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
            ALL.values().removeIf(old -> now - old.start > old.over()); int gone = IceDragonPath.leaves(ALL.values().stream().mapToDouble(old -> now - old.start - old.course.end()).toArray(), MAX, MAX_FLYING); if (gone >= 0) ALL.remove(List.copyOf(ALL.keySet()).get(gone)); ALL.put(m.id(), d = new Dragon(m, now - age, side)); d.kept.sounded = age > 3 ? 9 : 0; wall(mc, d); return true;
        }
        if (d == null) return true; if (now - d.start < age) d.start = now - age; double t = now - d.start;
        if (m.task() == BladeArtS2C.HIT) for (int id : m.targets()) {
            if (d.bites.size() >= MAX_BITES || d.bites.stream().anyMatch(b -> b.target == id)) continue; var b = new Bite(id, t); follow(mc, b, 1); d.snaps[d.bites.size()] = t; d.bites.add(b); if (mc.level.getEntity(id) instanceof LivingEntity body) ImpactClock.struck(body, new Vec3(d.fx, 0, d.fz));
        } else if (m.task() == BladeArtS2C.END && t < d.course.end()) { if (d.wall == null || t < d.course.stop() - 1.5 || !able(mc, d)) { d.course = Course.cut(t); d.cut = true; } }
        return true;
    }
    /** Alive and still in the Shikai: then what stopped the dragon was in its way. */
    private static boolean able(Minecraft mc, Dragon d) {
        return mc.level.getEntity(d.owner) instanceof AbstractClientPlayer p && p.isAlive() && PlayerCapability.get(p).map(x -> Reference.FORM_SHIKAI.equals(x.getCharacter().getActiveForm())).orElse(true);
    }
    /** The same look ahead as the rule, once: the line of the head at its own height. */
    private static void wall(Minecraft mc, Dragon d) {
        var a = d.from.add(0, 1.2, 0); double far = IceDragonPath.START + IceDragonPath.RUN; var hit = mc.level.clip(new ClipContext(a, a.add(d.fx * far, 0, d.fz * far), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (hit.getType() == HitResult.Type.MISS) return;
        d.wall = hit.getLocation(); d.out = Vec3.atLowerCornerOf(hit.getDirection().getNormal()); d.course = Course.wall(Math.max(0, (d.wall.distanceTo(a) - IceDragonPath.START) / IceDragonPath.SPEED));
    }

    /** The frost a dragon left on who it met, or null: it holds as long as the cold does. */
    static FrostArts.Coat bitten(int entity, float partial) {
        if (ALL.isEmpty()) return null; double now = ImpactClock.now(partial), k = 0; for (var d : ALL.values()) for (var b : d.bites) if (b.target == entity) { double a = now - d.start - b.t; if (a > 0) k = Math.max(k, IceDragonPath.smooth(a / 3) * (1 - IceDragonPath.smooth((a - 48) / 14))); }
        return k <= .01 ? null : new FrostArts.Coat((float) (.55 * FrostArts.seen(k)), (float) FrostArts.seen(k), (float) (.9 * FrostArts.seen(k)), (float) FrostArts.seen(k), (float) FrostArts.seen(k), (float) (.35 + .65 * k), true);
    }

    // ---- one frame ----
    /** Cost of the last frame in nanoseconds, building and drawing, and faces sent, for the QA capture. */
    public static long costNs, drawNs; public static int drawn; /** The camera of the QA capture stands where this body has its eyes, or -1. */ public static int through = -1;
    /** Among the other things of the world; with a shader pack on, after it: the pack would leave one colour for each corner. */
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        boolean entities = e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES, end = e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL; if (!entities && !end) return; if (entities) drawn = 0; if (ALL.isEmpty()) return;
        boolean late = RyujinSolarShader.compositeAfterLevel(); if (late ? !end : !entities) return; var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.level != world) { clear(); return; }
        PoseStack pose = e.getPoseStack(); if (late) { pose = new PoseStack(); pose.mulPoseMatrix(OwnLight.view(e)); } // this stage hands over the stack of the projection
        float fogFrom = RenderSystem.getShaderFogStart(), fogTo = RenderSystem.getShaderFogEnd();
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), writes = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        if (late) { mc.getMainRenderTarget().bindWrite(false); RenderSystem.backupProjectionMatrix(); RenderSystem.setProjectionMatrix(e.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN); RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.depthMask(true); float far = mc.gameRenderer.getRenderDistance(); RenderSystem.setShaderFogStart(far * .8F); RenderSystem.setShaderFogEnd(far); } // the pack leaves the depth closed, and our types only close what they do not use
        try { draw(mc, pose, e.getCamera().getPosition(), e.getPartialTick(), late); } finally { if (late) { RenderSystem.restoreProjectionMatrix(); RenderSystem.setShaderFogStart(fogFrom); RenderSystem.setShaderFogEnd(fogTo); RenderSystem.depthMask(writes); } if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend(); }
    }
    private static void draw(Minecraft mc, PoseStack pose, Vec3 cam, float partial, boolean late) {
        long start = OwnLight.time(); double now = ImpactClock.now(partial); ALL.values().removeIf(d -> now - d.start > d.over()); if (ALL.isEmpty()) return;
        DragonShow.begin(mc, cam); KidoMaterial.begin(cam.x, cam.y, cam.z, late); for (var d : ALL.values()) { for (var b : d.bites) follow(mc, b, partial); DragonShow.draw(d, now - d.start); DragonShow.lamps(d, now - d.start); }
        long built = System.nanoTime(); OwnLight.shineNs = 0; var model = RenderSystem.getModelViewStack(); model.pushPose(); if (late) model.setIdentity(); model.mulPoseMatrix(pose.last().pose()); RenderSystem.applyModelViewMatrix(); float k = (float) DragonShow.shine(cam), cold = 1 - k; RenderSystem.setShaderColor(k - cold * .5F, k, Math.min(1, k + cold * .5F), 1); // at night it is a little dimmer, and bluer
        try { KidoMaterial.endShining(.50F, .80F, 1F); int all = KidoMaterial.quads; KidoMaterial.begin(cam.x, cam.y, cam.z, late); RenderSystem.setShaderColor(1, 1, 1, 1); for (var d : ALL.values()) DragonShow.air(d, now - d.start); KidoMaterial.end(); KidoMaterial.quads += all; } finally { RenderSystem.setShaderColor(1, 1, 1, 1); model.popPose(); RenderSystem.applyModelViewMatrix(); } drawn = KidoMaterial.quads; drawNs = OwnLight.time() - built - OwnLight.shineNs; costNs = built - start;
    }
    private static void follow(Minecraft mc, Bite b, float partial) { if (mc.level.getEntity(b.target) instanceof LivingEntity e && (e.isAlive() || Double.isNaN(b.x))) { b.x = Mth.lerp(partial, e.xo, e.getX()); b.y = Mth.lerp(partial, e.yo, e.getY()); b.z = Mth.lerp(partial, e.zo, e.getZ()); b.tall = e.getBbHeight(); b.wide = e.getBbWidth(); } }

    public static void clear() { ALL.clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { clear(); world = null; }
}
