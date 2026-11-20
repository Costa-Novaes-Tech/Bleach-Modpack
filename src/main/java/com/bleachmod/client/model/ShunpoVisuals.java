package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fast 3-phase Shunpo presentation: brief launch crouch (0-1.5t), instant vanish with anime-style
 * vertical glitch/warp streaks at origin and destination (no lingering smoke trail), and snappy landing settle.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ShunpoVisuals {
    public static final int DEFAULT_DURATION_TICKS = 8;
    public static final float VANISH_START_TICK = 1.5F;
    public static final float VANISH_END_TICK = 4.5F;

    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");

    // Precomputed vertical glitch-streak descriptors (xOffset, zOffset, yMin, yMax, width, darkStreak)
    private static final float[][] STREAKS = {
            {-0.38F, -0.10F, 0.15F, 1.85F, 0.032F, 1.0F},
            {-0.29F,  0.14F, 0.05F, 1.35F, 0.040F, 0.0F},
            {-0.22F, -0.18F, 0.70F, 1.92F, 0.024F, 1.0F},
            {-0.14F,  0.22F, 0.10F, 1.60F, 0.036F, 0.0F},
            {-0.06F, -0.24F, 0.40F, 1.95F, 0.028F, 1.0F},
            { 0.02F,  0.16F, 0.00F, 1.25F, 0.044F, 0.0F},
            { 0.08F, -0.12F, 0.85F, 1.90F, 0.026F, 1.0F},
            { 0.15F,  0.24F, 0.20F, 1.72F, 0.038F, 0.0F},
            { 0.23F, -0.19F, 0.05F, 1.48F, 0.030F, 1.0F},
            { 0.31F,  0.11F, 0.55F, 1.88F, 0.034F, 0.0F},
            { 0.39F, -0.08F, 0.12F, 1.65F, 0.025F, 1.0F},
            {-0.34F,  0.04F, 1.15F, 1.96F, 0.022F, 0.0F},
            { 0.27F, -0.02F, 1.05F, 1.94F, 0.022F, 1.0F},
            { 0.00F,  0.00F, 0.30F, 1.75F, 0.048F, 0.0F}
    };

    public record View(Vec3 start, Vec3 end, int forward, int left, int duration, long startTick) { }

    private static final Map<Integer, View> VIEWS = new LinkedHashMap<>();
    private static ClientLevel world;

    private ShunpoVisuals() { }

    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("shunpo_step"), 3800, Animation::new);
    }

    public static void clear() {
        VIEWS.clear();
        world = null;
    }

    public static void cancel(int ownerId) {
        VIEWS.remove(ownerId);
    }

    public static void accept(int ownerId, CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || tag == null) {
            return;
        }
        if (world != level) {
            clear();
            world = level;
        }
        Vec3 start = new Vec3(tag.getDouble("sx"), tag.getDouble("sy"), tag.getDouble("sz"));
        Vec3 end = new Vec3(tag.getDouble("ex"), tag.getDouble("ey"), tag.getDouble("ez"));
        int duration = Mth.clamp(tag.getInt("duration"), 6, 20);
        int forward = Integer.compare(tag.getInt("forward"), 0);
        int left = Integer.compare(tag.getInt("left"), 0);
        if (!Double.isFinite(start.lengthSqr()) || !Double.isFinite(end.lengthSqr())) {
            return;
        }
        if (VIEWS.size() >= 24 && !VIEWS.containsKey(ownerId)) {
            VIEWS.remove(VIEWS.keySet().iterator().next());
        }
        VIEWS.put(ownerId, new View(start, end, forward, left, duration, level.getGameTime()));
    }

    static float age(View view, float partial) {
        return world == null ? 999.0F : (float) (world.getGameTime() - view.startTick()) + partial;
    }

    public static View activeView(Player player, float partial) {
        if (player == null || world != player.level() || !player.isAlive()) {
            return null;
        }
        View view = VIEWS.get(player.getId());
        if (view == null) {
            return null;
        }
        float a = age(view, partial);
        if (a < 0.0F || a >= view.duration()) {
            return null;
        }
        return view;
    }

    public static boolean isVanishedAt(float age, int duration) {
        return duration > 0 && age >= VANISH_START_TICK && age < Math.min(VANISH_END_TICK, duration - 1.0F);
    }

    public static double fovBoostAt(float age, int duration) {
        if (duration <= 0 || age < 0.0F || age >= duration) {
            return 0.0D;
        }
        if (age < VANISH_START_TICK) {
            return 2.5D * (age / VANISH_START_TICK);
        }
        if (age < VANISH_END_TICK) {
            float mid = (age - VANISH_START_TICK) / (VANISH_END_TICK - VANISH_START_TICK);
            return 2.5D + 9.0D * Math.sin(Math.PI * Math.min(1.0F, mid * 0.7F + 0.15F));
        }
        float settle = (age - VANISH_END_TICK) / Math.max(1.0F, duration - VANISH_END_TICK);
        return 7.5D * Math.max(0.0F, 1.0F - settle) * (1.0F - settle);
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player entity = event.getEntity();
        float partial = event.getPartialTick();
        View view = activeView(entity, partial);
        if (view == null) {
            return;
        }
        float a = age(view, partial);
        if (isVanishedAt(a, view.duration())) {
            event.setCanceled(true);
            return;
        }
        if (a < VANISH_START_TICK) {
            double px = Mth.lerp(partial, entity.xo, entity.getX());
            double py = Mth.lerp(partial, entity.yo, entity.getY());
            double pz = Mth.lerp(partial, entity.zo, entity.getZ());
            event.getPoseStack().translate(view.start().x - px, view.start().y - py, view.start().z - pz);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float partial = event.getPartialTick();
        View view = activeView(mc.player, partial);
        if (view != null && isVanishedAt(age(view, partial), view.duration())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        View view = activeView(mc.player, partial);
        if (view != null) {
            double boost = fovBoostAt(age(view, partial), view.duration());
            if (boost > 0.0D) {
                event.setFOV(event.getFOV() + boost);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || VIEWS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || world != mc.level) {
            return;
        }
        float partial = event.getPartialTick();
        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));

        for (View view : VIEWS.values()) {
            float a = age(view, partial);
            if (a < 0.0F || a >= view.duration()) {
                continue;
            }
            // Departure warp streaks: snap in as body vanishes (0.5 .. 4.5 ticks)
            if (a >= 0.5F && a < 4.5F) {
                float alpha = a < 1.5F ? (a - 0.5F) : 1.0F - (a - 1.5F) / 3.0F;
                renderWarpStreaks(poseStack, consumer, camPos, view.start(), Mth.clamp(alpha, 0.0F, 1.0F), a);
            }
            // Arrival warp streaks: snap in as body rematerializes (3.8 .. 7.5 ticks)
            if (a >= 3.8F && a < 7.5F) {
                float alpha = a < 4.6F ? (a - 3.8F) / 0.8F : 1.0F - (a - 4.6F) / 2.9F;
                renderWarpStreaks(poseStack, consumer, camPos, view.end(), Mth.clamp(alpha, 0.0F, 1.0F), a + 1.7F);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));
    }

    private static void renderWarpStreaks(PoseStack poseStack, VertexConsumer consumer, Vec3 camPos,
                                          Vec3 center, float intensity, float animTick) {
        if (intensity <= 0.02F) {
            return;
        }
        // Horizontal billboard right vector facing camera so thin vertical slices read cleanly from all angles
        double dx = camPos.x - center.x;
        double dz = camPos.z - center.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        double rx = len > 1.0E-4D ? -dz / len : 1.0D;
        double rz = len > 1.0E-4D ? dx / len : 0.0D;

        poseStack.pushPose();
        poseStack.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);
        Matrix4f mat = poseStack.last().pose();

        for (int i = 0; i < STREAKS.length; i++) {
            float[] s = STREAKS[i];
            // Subtle vertical jitter ("glitch" break) per tick
            float jitter = ((int) (animTick * 2.0F + i * 3) % 3 - 1) * 0.07F;
            float y0 = Math.max(0.0F, s[2] + jitter);
            float y1 = Math.min(2.05F, s[3] + jitter);
            float halfW = s[4] * (0.65F + 0.35F * intensity);
            float cx = s[0];
            float cz = s[1];

            int r, g, b, a;
            if (s[5] > 0.5F) {
                // Dark residual silhouette slices (DBZ black speed lines)
                r = 18; g = 22; b = 34;
                a = (int) (215 * intensity);
            } else {
                // Bright cyan-white flash slices
                r = 145; g = 225; b = 255;
                a = (int) (230 * intensity);
            }

            float x0 = (float) (cx - rx * halfW);
            float z0 = (float) (cz - rz * halfW);
            float x1 = (float) (cx + rx * halfW);
            float z1 = (float) (cz + rz * halfW);

            // Front & back quad vertices
            consumer.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x1, y0, z1).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x0, y1, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();

            consumer.vertex(mat, x1, y0, z1).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x0, y1, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            consumer.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
        poseStack.popPose();
    }

    private static Vec3f mix(Vec3f base, float x, float y, float z, float weight) {
        return new Vec3f(Mth.lerp(weight, base.getX(), x), Mth.lerp(weight, base.getY(), y), Mth.lerp(weight, base.getZ(), z));
    }

    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer player;

        Animation(AbstractClientPlayer player) {
            this.player = player;
        }

        @Override
        public boolean isActive() {
            return activeView(player, 0.0F) != null;
        }

        @Override
        public void setupAnim(float partial) { }

        @Override
        public FirstPersonMode getFirstPersonMode(float partial) {
            return FirstPersonMode.VANILLA;
        }

        @Override
        public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f value) {
            View view = activeView(player, partial);
            if (view == null) {
                return value;
            }
            float a = age(view, partial);
            float dur = view.duration();
            float leanSign = view.forward() < 0 ? -1.0F : 1.0F;
            float sideLean = view.left() * 0.22F;

            // Phase 1 (0..1.5t): Quick launch crouch
            if (a < VANISH_START_TICK) {
                float w = Mth.clamp(a / VANISH_START_TICK, 0.0F, 1.0F);
                if (type == TransformType.POSITION && part.equals("body")) {
                    return mix(value, 0.0F, -2.4F, 0.0F, w);
                }
                if (type == TransformType.ROTATION) {
                    if (part.equals("torso") || part.equals("body")) return mix(value, 0.38F * leanSign, 0.0F, sideLean, w);
                    if (part.equals("head")) return mix(value, -0.32F * leanSign, 0.0F, 0.0F, w);
                    if (part.equals("rightLeg")) return mix(value, -0.58F, 0.0F, 0.05F, w);
                    if (part.equals("leftLeg")) return mix(value, 0.64F, 0.0F, -0.05F, w);
                    if (part.equals("rightArm")) return mix(value, 0.62F, 0.0F, 0.18F, w);
                    if (part.equals("leftArm")) return mix(value, 0.52F, 0.0F, -0.18F, w);
                }
                if (type == TransformType.BEND) {
                    if (part.equals("rightLeg") || part.equals("leftLeg")) return mix(value, 0.85F, 0.0F, 0.0F, w);
                    if (part.equals("rightArm") || part.equals("leftArm")) return mix(value, 0.35F, 0.0F, 0.0F, w);
                }
                return value;
            }

            // Phase 3 (4.5..8t): Snappy landing brace -> settle to idle
            float settleT = Mth.clamp((a - VANISH_END_TICK) / Math.max(1.0F, dur - VANISH_END_TICK), 0.0F, 1.0F);
            float w = 1.0F - settleT * settleT;
            if (type == TransformType.POSITION && part.equals("body")) {
                return mix(value, 0.0F, -1.6F, 0.0F, w);
            }
            if (type == TransformType.ROTATION) {
                if (part.equals("torso") || part.equals("body")) return mix(value, 0.42F * leanSign, 0.18F, sideLean, w);
                if (part.equals("head")) return mix(value, -0.36F * leanSign, -0.15F, 0.0F, w);
                if (part.equals("leftLeg")) return mix(value, -0.70F, 0.0F, -0.06F, w);
                if (part.equals("rightLeg")) return mix(value, 0.46F, 0.0F, 0.06F, w);
                if (part.equals("rightArm")) return mix(value, -0.40F, 0.0F, 0.22F, w);
                if (part.equals("leftArm")) return mix(value, 0.55F, 0.0F, -0.22F, w);
            }
            if (type == TransformType.BEND) {
                if (part.equals("leftLeg")) return mix(value, 0.85F, 0.0F, 0.0F, w);
                if (part.equals("rightLeg")) return mix(value, 0.35F, 0.0F, 0.0F, w);
                if (part.equals("rightArm") || part.equals("leftArm")) return mix(value, 0.30F, 0.0F, 0.0F, w);
            }
            return value;
        }
    }
}
