package com.bleachmod.client.quincy;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quincy.QuincyArrowEntity;
import com.bleachmod.common.quincy.QuincyBowItem;
import com.bleachmod.common.quincy.QuincyVollstandigService;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side visual hand-off bridge for the Quincy spiritual arrow.
 * Bridges the 1-2 tick network latency window between client release input and
 * server entity spawn packet receipt, ensuring zero blackout/empty frames while
 * strictly extinguishing the moment the authoritative QuincyArrowEntity arrives.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class QuincyArrowClientBridge {
    private static boolean wasUsing = false;
    private static int lastUseTicks = 0;

    private static volatile boolean active = false;
    private static Vec3 origin = Vec3.ZERO;
    private static Vec3 velocity = Vec3.ZERO;
    private static float yaw = 0.0F;
    private static float pitch = 0.0F;
    private static int lifetimeTicks = 0;

    private QuincyArrowClientBridge() { }

    public static boolean isActive() {
        return active;
    }

    public static void reset() {
        active = false;
        wasUsing = false;
        lifetimeTicks = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            reset();
            return;
        }

        boolean isUsing = mc.player.isUsingItem() && mc.player.getUseItem().getItem() instanceof QuincyBowItem;
        if (isUsing) {
            lastUseTicks = mc.player.getTicksUsingItem();
            wasUsing = true;
        } else if (wasUsing) {
            wasUsing = false;
            if (lastUseTicks >= QuincyBowItem.MIN_CHARGE_TICKS) {
                triggerBridge(mc.player, lastUseTicks);
            }
        }

        if (active) {
            lifetimeTicks++;
            if (lifetimeTicks > 3 || hasSpawnedArrowInLevel(mc)) {
                active = false;
            }
        }
    }

    private static void triggerBridge(Player player, int useTicks) {
        boolean isVollstandig = PlayerCapability.get(player)
                .map(d -> d.getQuincy().isVollstandigActive())
                .orElse(false);
        int charge = isVollstandig ? QuincyVollstandigService.CHARGE : QuincyBowItem.FULL_CHARGE_TICKS;
        float power = Math.min(1.0F, (float) useTicks / (float) charge);
        float speed = (isVollstandig ? 3.6F : 3.0F) * power;

        Vec3 look = player.getLookAngle();
        velocity = look.scale(speed);

        Vec3 up = new Vec3(0, 1, 0);
        Vec3 right = look.cross(up).normalize();
        if (player.getMainArm() == HumanoidArm.LEFT) {
            right = right.scale(-1.0);
        }
        Vec3 forward = look.normalize();

        // Local nock origin aligned with bowstring release point
        origin = player.getEyePosition().add(forward.scale(0.15)).add(up.scale(-0.24)).add(right.scale(0.22));
        yaw = player.getYRot();
        pitch = player.getXRot();
        lifetimeTicks = 0;
        active = true;
    }

    private static boolean hasSpawnedArrowInLevel(Minecraft mc) {
        if (mc.level == null || mc.player == null) return false;
        return java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .anyMatch(e -> e instanceof QuincyArrowEntity && e.distanceToSqr(mc.player) < 40 * 40);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !active) {
            return;
        }

        // Instantly extinguish if authoritative projectile entity is rendering in client level
        if (hasSpawnedArrowInLevel(mc)) {
            active = false;
            return;
        }

        float partial = event.getPartialTick();
        float t = lifetimeTicks + partial;
        Vec3 pos = origin.add(velocity.scale(t));
        Vec3 cam = event.getCamera().getPosition();

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(pitch));

        VertexConsumer consumer = mc.renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucent(QuincyArrowRenderer.TEXTURE));
        QuincyArrowRenderer.renderBeamGeometry(poseStack, consumer, QuincyArrowRenderer.reducedVfx);

        poseStack.popPose();
    }
}
