package com.bleachmod.client.spirit;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.util.*;

/** A player model with a layer of pieces over it. Each spirit in sight keeps its own {@link SpiritMotion}. */
public final class ZanpakutoSpiritRenderer extends HumanoidMobRenderer<ZanpakutoSpiritEntity, PlayerModel<ZanpakutoSpiritEntity>> {
    public static final ModelLayerLocation SENBONZAKURA = new ModelLayerLocation(Reference.id("spirit_senbonzakura"), "pieces"), BENIHIME = new ModelLayerLocation(Reference.id("spirit_benihime"), "pieces");
    /** Beyond the first distance cloth and hair stop being simulated and only what makes the shape is drawn; beyond the second one the smallest pieces are left out. */
    static final double STILL = 30, PLAIN = 20;
    /** For the capture that measures: nanoseconds of the whole body, how many of them went into sending what was already in the buffer to the card, into moving the body and into its pieces, and bodies, since it last read them. */
    public static long costNs, sendNs, moveNs, pieceNs; public static int drawn; private static final boolean MEASURE = Boolean.getBoolean("bleachmod.fluxoQa");

    public static void register(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.bleachmod.registry.ModEntities.SPIRIT_SENBONZAKURA.get(), c -> new ZanpakutoSpiritRenderer(c, false)); event.registerEntityRenderer(com.bleachmod.registry.ModEntities.SPIRIT_BENIHIME.get(), c -> new ZanpakutoSpiritRenderer(c, true));
    }
    public static void register(net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) { event.registerLayerDefinition(SENBONZAKURA, SpiritGeometry::senbonzakura); event.registerLayerDefinition(BENIHIME, SpiritGeometry::benihime); }

    private final ResourceLocation skin, pieces;
    private ZanpakutoSpiritRenderer(EntityRendererProvider.Context context, boolean doll) {
        super(context, new Body(context, doll), .5F); String name = doll ? "benihime" : "senbonzakura"; skin = Reference.id("textures/entity/spirit/" + name + ".png"); pieces = Reference.id("textures/entity/spirit/" + name + "_pieces.png"); addLayer(new Pieces(this));
    }
    @Override public ResourceLocation getTextureLocation(ZanpakutoSpiritEntity spirit) { return skin; }
    @Override protected void scale(ZanpakutoSpiritEntity spirit, PoseStack pose, float partial) { float s = spirit.isBenihime() ? BenihimeMotion.SCALE : SenbonzakuraMotion.SCALE; pose.scale(s, s, s); }
    /** Loops, tail and sword reach out of the body that can be hit. */
    @Override public boolean shouldRender(ZanpakutoSpiritEntity spirit, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) { return super.shouldRender(spirit, frustum, x, y, z) || spirit.shouldRender(x, y, z) && frustum.isVisible(spirit.getBoundingBox().inflate(1.2)); }
    @Override public void render(ZanpakutoSpiritEntity spirit, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!MEASURE) { super.render(spirit, yaw, partial, pose, buffers, light); return; }
        long began = System.nanoTime(); super.render(spirit, yaw, partial, pose, type -> { long asked = System.nanoTime(); var buffer = buffers.getBuffer(type); sendNs += System.nanoTime() - asked; return buffer; }, light); costNs += System.nanoTime() - began; drawn++;
    }

    /** One moving body and what it needs to follow the stance on a clock without jumps. */
    private static final class Actor {
        final SpiritMotion motion; final SpiritMotion.Frame frame = new SpiritMotion.Frame(); private long since = Long.MIN_VALUE; private double began, offset = Double.NaN, shaped = Double.NEGATIVE_INFINITY;
        Actor(SpiritMotion motion) { this.motion = motion; }
        /** World time as this body counts it: its own ticks, tied to the clock of the world, which the server corrects now and then. */
        double now(ZanpakutoSpiritEntity s, float partial) {
            double own = s.tickCount + partial, world = s.level().getGameTime() + partial; if (Double.isNaN(offset) || Math.abs(world - own - offset) > 6) { offset = world - own; since = Long.MIN_VALUE; }
            double now = own + offset; if (since != s.getStanceSince()) { boolean late = since == Long.MIN_VALUE || now - s.getStanceSince() > 10; since = s.getStanceSince(); began = late ? since : Math.max(since, now - 1); } // a stance that has just arrived starts from its beginning
            return now;
        }
    }
    private static final class Body extends PlayerModel<ZanpakutoSpiritEntity> {
        private final Map<ZanpakutoSpiritEntity, Actor> actors = new WeakHashMap<>(); private final ModelPart pieces; private final SpiritMesh mesh; private final boolean doll; private SpiritMotion current;
        Body(EntityRendererProvider.Context context, boolean doll) { this(context.bakeLayer(ModelLayers.PLAYER), context.bakeLayer(doll ? BENIHIME : SENBONZAKURA), doll); }
        private Body(ModelPart root, ModelPart pieces, boolean doll) { super(root, false); this.pieces = pieces; mesh = doll ? SpiritGeometry.benihimeMesh(pieces) : SpiritGeometry.senbonzakuraMesh(pieces); this.doll = doll; setAllVisible(false); jacket.visible = leftSleeve.visible = rightSleeve.visible = leftPants.visible = rightPants.visible = false; head.visible = body.visible = true; leftLeg.visible = rightLeg.visible = !doll; }
        @Override public void setupAnim(ZanpakutoSpiritEntity spirit, float walk, float amount, float age, float yaw, float pitch) {
            float partial = Minecraft.getInstance().getFrameTime(); var actor = actors.computeIfAbsent(spirit, s -> new Actor(doll ? new BenihimeMotion(pieces, head, body, rightLeg, leftLeg) : new SenbonzakuraMotion(pieces, head, body, rightLeg, leftLeg)));
            var f = actor.frame; f.time = actor.now(spirit, partial); f.x = Mth.lerp(partial, spirit.xo, spirit.getX()); f.y = Mth.lerp(partial, spirit.yo, spirit.getY()); f.z = Mth.lerp(partial, spirit.zo, spirit.getZ());
            f.yaw = Mth.rotLerp(partial, spirit.yBodyRotO, spirit.yBodyRot); f.lookYaw = yaw; f.lookPitch = pitch; f.pose = spirit.getStance(); f.poseTime = (float) Math.max(0, f.time - actor.began); f.reduced = VisualComfort.reducedMotion(); f.seed = Math.floorMod(spirit.getUUID().hashCode(), 9973);
            double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(spirit.position()); f.detail = far > STILL ? 1 : 0;
            // Far away one new shape per tick is enough, as long as the bones still hold this body and not another one.
            if (f.detail == 1 && current == actor.motion && f.time >= actor.shaped && f.time - actor.shaped < 1) return; actor.shaped = f.time; current = actor.motion; long began = MEASURE ? System.nanoTime() : 0; current.update(f); if (MEASURE) moveNs += System.nanoTime() - began; current.plain(far > STILL ? 2 : far > PLAIN ? 1 : 0);
        }
        @Override protected Iterable<ModelPart> headParts() { return List.of(head); }
        @Override protected Iterable<ModelPart> bodyParts() { return doll ? List.of(body) : List.of(body, rightLeg, leftLeg); }
    }
    private final class Pieces extends RenderLayer<ZanpakutoSpiritEntity, PlayerModel<ZanpakutoSpiritEntity>> {
        Pieces(RenderLayerParent<ZanpakutoSpiritEntity, PlayerModel<ZanpakutoSpiritEntity>> parent) { super(parent); }
        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, ZanpakutoSpiritEntity spirit, float walk, float amount, float partial, float age, float yaw, float pitch) {
            if (spirit.isInvisible()) return; var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(pieces)); long began = MEASURE ? System.nanoTime() : 0; ((Body) getParentModel()).mesh.render(pose, buffer, light, LivingEntityRenderer.getOverlayCoords(spirit, 0), com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().m33() == 0); if (MEASURE) pieceNs += System.nanoTime() - began;
        }
    }
}
