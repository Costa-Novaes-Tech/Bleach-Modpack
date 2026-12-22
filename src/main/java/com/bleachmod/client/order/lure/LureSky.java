package com.bleachmod.client.order.lure;

import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.entity.StoryMenosEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.Random;

/** The cracking sky and the Garganta above the lure, drawn as plain jagged black and white quads. */
@Mod.EventBusSubscriber(modid = "bleachmod", value = Dist.CLIENT)
public final class LureSky {
    private static final int GARGANTA_TICKS = 160;
    private static final double CRACK_HEIGHT = 30;

    private static Vec3 center;
    private static Vec3 garganta;
    private static LureStateS2C.Phase phase = LureStateS2C.Phase.NONE;
    private static int phaseAge;

    private static final class Types extends RenderType {
        private Types() { super("unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {}); }
        static final RenderType SKY = create("lure_sky", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    }

    private LureSky() {}

    /** Client ticks since the Menos phase began. */
    public static int menosAge() { return phase == LureStateS2C.Phase.MENOS ? phaseAge : Integer.MAX_VALUE; }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        if (mc.level == null || mc.player == null || !ClientOrderState.lure.active) {
            center = null;
            garganta = null;
            phase = LureStateS2C.Phase.NONE;
            return;
        }
        if (center == null) center = mc.player.position(); // The first state arrives where the lure was crushed.
        if (phase != ClientOrderState.lure.phase) {
            phase = ClientOrderState.lure.phase;
            phaseAge = 0;
            garganta = null;
        } else phaseAge++;
        if (phase == LureStateS2C.Phase.MENOS && garganta == null) {
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof StoryMenosEntity && entity.position().distanceToSqr(center) < 64 * 64) {
                    garganta = entity.position().add(0, StoryMenosEntity.HEIGHT + 4, 0);
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || center == null
                || phase != LureStateS2C.Phase.SKY_CRACK && phase != LureStateS2C.Phase.MENOS) return;
        float age = phaseAge + event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(Types.SKY);
        RenderSystem.disableCull();

        pose.pushPose();
        pose.translate(center.x - camera.x, center.y + CRACK_HEIGHT - camera.y, center.z - camera.z);
        float growth = phase == LureStateS2C.Phase.SKY_CRACK ? Math.min(1, age / 120F) : 1;
        cracks(out, pose.last().pose(), growth);
        pose.popPose();

        if (phase == LureStateS2C.Phase.MENOS && age < GARGANTA_TICKS) {
            Vec3 at = garganta != null ? garganta : center.add(0, 16, 0);
            float open = Math.min(1, Math.min(age / 25F, (GARGANTA_TICKS - age) / 25F));
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees((float) -Math.toDegrees(Math.atan2(at.x - camera.x, at.z - camera.z))));
            mouth(out, pose.last().pose(), open);
            pose.popPose();
        }
        buffers.endBatch(Types.SKY);
    }

    /** Horizontal jagged cracks: a white line over a wider black one. The same seed keeps their shape. */
    private static void cracks(VertexConsumer out, Matrix4f matrix, float growth) {
        Random random = new Random(41);
        for (int crack = 0; crack < 6; crack++) {
            double angle = crack * Math.PI / 3 + random.nextDouble() * .6;
            float x = (float) (Math.cos(angle) * 4), z = (float) (Math.sin(angle) * 4);
            int segments = 8;
            for (int i = 0; i < segments; i++) {
                double turn = angle + (random.nextDouble() - .5) * 1.8;
                float length = 2 + random.nextFloat() * 2;
                float nextX = x + (float) Math.cos(turn) * length, nextZ = z + (float) Math.sin(turn) * length;
                float branch = (float) (turn + (random.nextBoolean() ? 1.1 : -1.1));
                if (i < growth * segments) {
                    float width = .35F * (1 - (float) i / (segments + 1));
                    line(out, matrix, x, z, nextX, nextZ, width * 2.2F, .02F, 8, 4, 14);
                    line(out, matrix, x, z, nextX, nextZ, width, -.02F, 235, 230, 250);
                    if (i % 3 == 1) line(out, matrix, x, z, x + (float) Math.cos(branch) * 1.8F,
                            z + (float) Math.sin(branch) * 1.8F, width * .6F, -.03F, 235, 230, 250);
                }
                x = nextX;
                z = nextZ;
            }
        }
    }

    private static void line(VertexConsumer out, Matrix4f m, float ax, float az, float bx, float bz, float width, float y,
                             int r, int g, int b) {
        float dx = bx - ax, dz = bz - az, length = (float) Math.max(1.0E-3, Math.hypot(dx, dz));
        float sx = -dz / length * width / 2, sz = dx / length * width / 2;
        vertex(out, m, ax + sx, y, az + sz, r, g, b);
        vertex(out, m, bx + sx, y, bz + sz, r, g, b);
        vertex(out, m, bx - sx, y, bz - sz, r, g, b);
        vertex(out, m, ax - sx, y, az - sz, r, g, b);
    }

    /** The Garganta: a torn black mouth with pale teeth and huge fingers pulling its sides apart. */
    private static void mouth(VertexConsumer out, Matrix4f m, float open) {
        int columns = 18;
        float half = 8, height = 4.5F * open;
        for (int i = 0; i < columns; i++) {
            float x0 = -half + 2 * half * i / columns, x1 = -half + 2 * half * (i + 1) / columns;
            float h0 = edge(x0 / half, i) * height, h1 = edge(x1 / half, i + 1) * height;
            quad(out, m, x0, -h0, x1, -h1, x1, h1, x0, h0, 0, 3, 1, 6);
            quad(out, m, x0, h0, x1, h1, x1, h1 + .25F, x0, h0 + .25F, -.02F, 170, 150, 200);
            quad(out, m, x0, -h0, x1, -h1, x1, -h1 - .25F, x0, -h0 - .25F, -.02F, 170, 150, 200);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int finger = 0; finger < 3; finger++) {
                float y = (finger - 1) * 1.5F * open;
                float outer = side * (half * .95F), inner = side * (half * .95F - 3F * open);
                quad(out, m, outer, y - .5F, inner, y - .35F, inner, y + .35F, outer, y + .5F, -.05F, 34, 30, 40);
            }
        }
    }

    private static float edge(float u, int index) {
        float envelope = (float) Math.pow(Math.max(0, 1 - u * u), .5) * .85F + .15F;
        return envelope * (index % 2 == 0 ? .9F : 1.08F);
    }

    private static void quad(VertexConsumer out, Matrix4f m, float ax, float ay, float bx, float by, float cx, float cy,
                             float dx, float dy, float z, int r, int g, int b) {
        vertex(out, m, ax, ay, z, r, g, b);
        vertex(out, m, bx, by, z, r, g, b);
        vertex(out, m, cx, cy, z, r, g, b);
        vertex(out, m, dx, dy, z, r, g, b);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, int r, int g, int b) {
        out.vertex(m, x, y, z).color(r, g, b, 255).endVertex();
    }
}
