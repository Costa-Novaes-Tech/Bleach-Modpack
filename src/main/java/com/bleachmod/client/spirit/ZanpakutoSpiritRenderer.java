package com.bleachmod.client.spirit;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.util.*;

/** One texture and one body of boxes per spirit. Each spirit in sight keeps its own {@link SpiritMotion}. */
public final class ZanpakutoSpiritRenderer extends MobRenderer<ZanpakutoSpiritEntity, ZanpakutoSpiritRenderer.Body> {
    public static final ModelLayerLocation SENBONZAKURA = new ModelLayerLocation(Reference.id("spirit_senbonzakura"), "main"), BENIHIME = new ModelLayerLocation(Reference.id("spirit_benihime"), "main");
    /** Beyond this many blocks only the simple body is drawn, straight into the buffer, and cloth and hair are not simulated. */
    static final double FAR = 30;

    public static void register(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.bleachmod.registry.ModEntities.SPIRIT_SENBONZAKURA.get(), c -> new ZanpakutoSpiritRenderer(c, false)); event.registerEntityRenderer(com.bleachmod.registry.ModEntities.SPIRIT_BENIHIME.get(), c -> new ZanpakutoSpiritRenderer(c, true));
    }
    public static void register(net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) { event.registerLayerDefinition(SENBONZAKURA, SpiritGeometry::senbonzakura); event.registerLayerDefinition(BENIHIME, SpiritGeometry::benihime); }

    private final ResourceLocation texture; private final float size;
    private ZanpakutoSpiritRenderer(EntityRendererProvider.Context context, boolean doll) {
        super(context, new Body(context.bakeLayer(doll ? BENIHIME : SENBONZAKURA), doll), .5F); texture = Reference.id("textures/entity/spirit/" + (doll ? "benihime" : "senbonzakura") + ".png"); size = doll ? BenihimeMotion.SCALE : SenbonzakuraMotion.SCALE;
    }
    @Override public ResourceLocation getTextureLocation(ZanpakutoSpiritEntity spirit) { return texture; }
    @Override protected void scale(ZanpakutoSpiritEntity spirit, PoseStack pose, float partial) { pose.scale(size, size, size); }
    /** Loops, tail and sword reach out of the body that can be hit. In her own world the thread hangs from her fingers: she is posed even out of view, or they would not be known. */
    @Override public boolean shouldRender(ZanpakutoSpiritEntity spirit, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return super.shouldRender(spirit, frustum, x, y, z) || spirit.isBenihime() && spirit.level().dimension() == com.bleachmod.server.world.BleachDimensions.INNER_WORLD_BENIHIME || spirit.shouldRender(x, y, z) && frustum.isVisible(spirit.getBoundingBox().inflate(1.2).expandTowards(0, spirit.isBenihime() ? 0 : -3, 0)); }

    @Override public void render(ZanpakutoSpiritEntity spirit, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model.far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(spirit.position()) > FAR * FAR;
        model.reflect(spirit, partial, size);
        if (!model.far || spirit.isInvisible() || shouldShowName(spirit)) { super.render(spirit, yaw, partial, pose, buffers, light); return; }
        model.move(spirit, 0, 0, partial); pose.pushPose(); pose.mulPose(Axis.YP.rotationDegrees(180 - model.yaw(spirit, partial))); pose.scale(-size, -size, size); pose.translate(0, -1.501F, 0);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(texture)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1); pose.popPose();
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
    static final class Body extends EntityModel<ZanpakutoSpiritEntity> {
        private final Map<ZanpakutoSpiritEntity, Actor> actors = new WeakHashMap<>(); private final ModelPart pieces; private final SpiritMesh mesh; private final boolean doll; private SpiritMotion current; private boolean far, image;
        private Body(ModelPart pieces, boolean doll) { this.pieces = pieces; mesh = doll ? SpiritGeometry.benihimeMesh(pieces) : SpiritGeometry.senbonzakuraMesh(pieces); this.doll = doll; }
        /** Over the mirror the samurai has an image under it: a sword. As deep below the water as he is above it. */
        private void reflect(ZanpakutoSpiritEntity spirit, float partial, float size) {
            image = false; if (doll) return; double y = Mth.lerp(partial, spirit.yo, spirit.getY()); var at = new net.minecraft.core.BlockPos.MutableBlockPos();
            for (int down = 0; down < 4; down++) {
                var state = spirit.level().getBlockState(at.set(spirit.getBlockX(), Mth.floor(y - .01) - down, spirit.getBlockZ())); if (state.isAir()) continue;
                image = state.is(com.bleachmod.init.ModBlocks.INNER_MIRROR.get()) && state.getValue(com.bleachmod.common.world.mirror.MirrorBlock.REFLECT); if (image) pieces.getChild("image").setPos(0, 24 + (float) (y - at.getY() - 1) * 32 / size, 0); return;
            }
        }
        private float yaw(ZanpakutoSpiritEntity spirit, float partial) { return Mth.rotLerp(partial, spirit.yBodyRotO, spirit.yBodyRot); }
        @Override public void setupAnim(ZanpakutoSpiritEntity spirit, float walk, float amount, float age, float yaw, float pitch) { move(spirit, yaw, pitch, Minecraft.getInstance().getFrameTime()); }
        private void move(ZanpakutoSpiritEntity spirit, float lookYaw, float lookPitch, float partial) {
            var actor = actors.computeIfAbsent(spirit, s -> new Actor(doll ? new BenihimeMotion(pieces) : new SenbonzakuraMotion(pieces)));
            var f = actor.frame; f.time = actor.now(spirit, partial); f.x = Mth.lerp(partial, spirit.xo, spirit.getX()); f.y = Mth.lerp(partial, spirit.yo, spirit.getY()); f.z = Mth.lerp(partial, spirit.zo, spirit.getZ());
            f.yaw = yaw(spirit, partial); f.lookYaw = lookYaw; f.lookPitch = lookPitch; f.pose = spirit.getStance(); f.poseTime = (float) Math.max(0, f.time - actor.began); f.reduced = VisualComfort.reducedMotion(); f.seed = Math.floorMod(spirit.getUUID().hashCode(), 9973); f.detail = far ? 1 : 0;
            // Far away one new shape per tick is enough, as long as the bones still hold this body and not another one.
            if (far && current == actor.motion && f.time >= actor.shaped && f.time - actor.shaped < 1) return; actor.shaped = f.time; current = actor.motion; current.update(f); SpiritHands.remember(spirit, current, f, doll ? BenihimeMotion.SCALE : SenbonzakuraMotion.SCALE);
        }
        @Override public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) { mesh.render(pose, buffer, light, overlay, RenderSystem.getProjectionMatrix().m33() == 0, far, image); }
    }
}
