package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.quincy.QuincyBowItem;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;

/**
 * Native Action-RPG Third-Person Camera Controller with TRUE 360-degree decoupled free orbit:
 *  - Mouse freely orbits cameraYaw/cameraPitch around the player in 3rd-person exploration.
 *  - WASD moves relative to the camera direction and smoothly turns the player toward travel direction
 *    (so walking toward the camera faces the camera naturally!).
 *  - Attacking, guarding (X), aiming Quincy bow, casting techniques (H/N/B/C), charging (R) or Lock-On
 *    instantly aligns the character to the camera aim direction.
 *  - Contextual framing: Exploration OTS (3.85m), Combat/Bankai Pull-Back (5.20m), Bow Aim OTS (2.55m),
 *    Lock-On duo framing (4.35..6.20m), plus 5-ray asymmetric Cave Spring-Arm.
 *  - Yields cleanly to all Bankai & execution cinematics with zero conflict.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class RpgCameraController {
    private static Method cameraPositionMethod;

    private static boolean initializedOrbit = false;
    private static float cameraYaw = 0.0F;
    private static float cameraPitch = 12.0F;
    private static float shoulderSide = 1.0F; // +1 = right shoulder, -1 = left shoulder
    private static float currentShoulder = 0.58F;
    private static float currentDistance = 3.85F;
    private static float currentHeight = 0.22F;
    private static float resolvedDistance = 3.85F;
    private static float lastResolvedEyeDist = 3.85F;
    private static long lastFrameNanos = 0L;
    private static boolean activeThisFrame = false;
    private static int combatSnapTicks = 0;

    // Dev-only multi-angle animation audit camera override (inactive during normal gameplay)
    private static boolean qaOrbitActive = false;
    private static float qaOrbitYaw = 0.0F;
    private static float qaOrbitPitch = 8.0F;
    private static float qaOrbitDist = 3.6F;
    private static float qaOrbitHeight = -0.35F;

    private RpgCameraController() { }

    public static void setQaOrbit(boolean active, float yaw, float pitch, float dist, float heightOffset) {
        qaOrbitActive = active;
        if (active) {
            qaOrbitYaw = yaw;
            qaOrbitPitch = Mth.clamp(pitch, -80.0F, 80.0F);
            qaOrbitDist = Math.max(1.2F, dist);
            qaOrbitHeight = heightOffset;
            cameraYaw = qaOrbitYaw;
            cameraPitch = qaOrbitPitch;
            initializedOrbit = true;
        }
    }

    public static boolean isQaOrbitActive() {
        return qaOrbitActive;
    }

    public static boolean cinematicBusy(int playerId) {
        return CinematicDirector.localActive()
                || BenihimeEntranceClient.active(playerId)
                || RyujinBankaiEntranceClient.active(playerId)
                || SenbonzakuraCinematicClient.active(playerId)
                || HyorinmaruCinematicClient.active(playerId);
    }

    public static boolean isRpgCameraActive() {
        return activeThisFrame;
    }

    public static float getCameraYaw() {
        return cameraYaw;
    }

    public static float getCameraPitch() {
        return cameraPitch;
    }

    public static void steerCameraAngles(float yaw, float pitch) {
        cameraYaw = yaw;
        cameraPitch = Mth.clamp(pitch, -80.0F, 80.0F);
        initializedOrbit = true;
    }

    public static void notifyCombatAction() {
        combatSnapTicks = Math.max(combatSnapTicks, 14);
    }

    /** Called by RpgCameraTurnMixin when the player moves the mouse. Returns true when camera orbit consumes the turn. */
    public static boolean handleFreeLookTurn(double yRotDelta, double xRotDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) return false;
        if (!shouldUseRpgCamera(mc)) {
            initializedOrbit = false;
            return false;
        }
        if (!initializedOrbit) {
            cameraYaw = mc.player.getYRot();
            cameraPitch = mc.player.getXRot();
            initializedOrbit = true;
        }

        float dYaw = (float) (yRotDelta * 0.15);
        float dPitch = (float) (xRotDelta * 0.15);
        cameraYaw = Mth.wrapDegrees(cameraYaw + dYaw);
        cameraPitch = Mth.clamp(cameraPitch + dPitch, -80.0F, 80.0F);

        // Notify Lock-On of mouse flick for target cycling
        RpgTargetLock.onMouseYawDelta(dYaw);

        if (isCombatAligned(mc)) {
            // While aiming, attacking, guarding, or locked on, keep player aligned to camera
            mc.player.setYRot(cameraYaw);
            mc.player.setXRot(cameraPitch);
            mc.player.yHeadRot = cameraYaw;
            return true;
        }
        // Free exploration orbit: mouse rotates ONLY the camera, leaving player body free!
        return true;
    }

    private static boolean shouldUseRpgCamera(Minecraft mc) {
        if (mc.player == null || mc.getCameraEntity() != mc.player) return false;
        ClientVisualConfig.RpgCameraMode mode = ClientVisualConfig.RPG_CAMERA_MODE.get();
        return mode != ClientVisualConfig.RpgCameraMode.VANILLA
                && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK
                && !cinematicBusy(mc.player.getId());
    }

    private static boolean isCombatAligned(Minecraft mc) {
        if (mc.player == null) return false;
        return combatSnapTicks > 0
                || RpgTargetLock.isLocked()
                || mc.player.swinging
                || mc.player.isUsingItem()
                || ModKeybinds.GUARD.isDown()
                || ModKeybinds.CHARGE.isDown()
                || ModKeybinds.TECHNIQUE_SLOT_1.isDown()
                || ModKeybinds.TECHNIQUE_SLOT_2.isDown()
                || ModKeybinds.TECHNIQUE_SLOT_3.isDown()
                || ModKeybinds.TECHNIQUE_SLOT_4.isDown()
                || mc.options.keyAttack.isDown()
                || mc.options.keyUse.isDown();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        initializedOrbit = false;
        currentDistance = 3.85F;
        resolvedDistance = 3.85F;
        lastResolvedEyeDist = 3.85F;
        lastFrameNanos = 0L;
        activeThisFrame = false;
        combatSnapTicks = 0;
        qaOrbitActive = false;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (qaOrbitActive) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getEntity() != mc.player || !shouldUseRpgCamera(mc) || !initializedOrbit) {
            return;
        }
        var input = event.getInput();
        float fwd = input.forwardImpulse;
        float left = input.leftImpulse;
        if (Math.abs(fwd) < 1.0e-4F && Math.abs(left) < 1.0e-4F) {
            return;
        }

        // Compute desired world travel vector relative to cameraYaw
        float camRad = (float) Math.toRadians(cameraYaw);
        float worldX = -Mth.sin(camRad) * fwd + Mth.cos(camRad) * left;
        float worldZ =  Mth.cos(camRad) * fwd + Mth.sin(camRad) * left;

        boolean combatAligned = isCombatAligned(mc);
        if (combatAligned) {
            // In combat/aim/lock-on, face the camera/target while strafing cleanly
            float diff = Mth.wrapDegrees(cameraYaw - mc.player.getYRot());
            mc.player.setYRot(mc.player.getYRot() + diff * 0.55F);
            mc.player.setXRot(cameraPitch);
        } else {
            // Free 360 exploration: turn character smoothly toward movement vector!
            float moveYaw = (float) Math.toDegrees(Math.atan2(-worldX, worldZ));
            float diff = Mth.wrapDegrees(moveYaw - mc.player.getYRot());
            mc.player.setYRot(mc.player.getYRot() + diff * 0.36F);
            mc.player.yBodyRot = mc.player.getYRot();
            mc.player.yHeadRot = mc.player.getYRot();
            mc.player.setXRot(Mth.lerp(0.20F, mc.player.getXRot(), 0.0F));
        }

        // Remap impulses into the player's current facing basis so physics moves along (worldX, worldZ)
        float pRad = (float) Math.toRadians(mc.player.getYRot());
        float newFwd  = -Mth.sin(pRad) * worldX + Mth.cos(pRad) * worldZ;
        float newLeft =  Mth.cos(pRad) * worldX + Mth.sin(pRad) * worldZ;
        input.forwardImpulse = Mth.clamp(newFwd, -1.0F, 1.0F);
        input.leftImpulse = Mth.clamp(newLeft, -1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) return;

        if (combatSnapTicks > 0) combatSnapTicks--;
        if (qaOrbitActive) return;

        // Key U: swap shoulder (right <-> left); Shift + U: cycle mode (OTS -> CENTERED -> VANILLA)
        while (ModKeybinds.SWAP_SHOULDER.consumeClick()) {
            if (mc.player.isShiftKeyDown()) {
                ClientVisualConfig.RpgCameraMode cur = ClientVisualConfig.RPG_CAMERA_MODE.get();
                ClientVisualConfig.RpgCameraMode next = switch (cur) {
                    case OTS -> ClientVisualConfig.RpgCameraMode.CENTERED;
                    case CENTERED -> ClientVisualConfig.RpgCameraMode.VANILLA;
                    case VANILLA -> ClientVisualConfig.RpgCameraMode.OTS;
                };
                ClientVisualConfig.RPG_CAMERA_MODE.set(next);
                if (next == ClientVisualConfig.RpgCameraMode.VANILLA) {
                    initializedOrbit = false;
                }
                String label = switch (next) {
                    case OTS -> "Camera RPG: Ombro Livre 360 (OTS)";
                    case CENTERED -> "Camera RPG: Centralizada Livre 360";
                    case VANILLA -> "Camera RPG: Desativada (Vanilla)";
                };
                mc.player.displayClientMessage(Component.literal(label), true);
            } else {
                shoulderSide = -shoulderSide;
                mc.player.displayClientMessage(Component.literal(shoulderSide > 0 ? "Camera RPG: Ombro Direito" : "Camera RPG: Ombro Esquerdo"), true);
            }
        }

        if (!shouldUseRpgCamera(mc)) {
            initializedOrbit = false;
            return;
        }
        if (!initializedOrbit) {
            cameraYaw = mc.player.getYRot();
            cameraPitch = mc.player.getXRot();
            initializedOrbit = true;
        }

        // Instant alignment when aiming ranged bow OR triggering combat/guard/techniques
        boolean aimingBow = isAimingRanged(mc.player);
        if ((aimingBow || isCombatAligned(mc)) && !RpgTargetLock.isLocked()) {
            float diff = Mth.wrapDegrees(cameraYaw - mc.player.getYRot());
            float snap = aimingBow ? 0.90F : 0.65F;
            mc.player.setYRot(mc.player.getYRot() + diff * snap);
            mc.player.setXRot(cameraPitch);
            mc.player.yHeadRot = mc.player.getYRot();
            mc.player.yBodyRot = mc.player.getYRot();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        activeThisFrame = false;
        if (qaOrbitActive && mc.level != null && mc.player != null) {
            activeThisFrame = true;
            event.setYaw(qaOrbitYaw);
            event.setPitch(qaOrbitPitch);
            float pt = (float) event.getPartialTick();
            float yawRad = (float) Math.toRadians(qaOrbitYaw);
            float pitchRad = (float) Math.toRadians(qaOrbitPitch);
            Vec3 forward = new Vec3(-Mth.sin(yawRad) * Mth.cos(pitchRad), -Mth.sin(pitchRad), Mth.cos(yawRad) * Mth.cos(pitchRad)).normalize();
            Vec3 rawEye = mc.player.getEyePosition(pt);
            Vec3 pivot = rawEye.add(0.0, qaOrbitHeight, 0.0);
            Vec3 finalPos = pivot.subtract(forward.scale(qaOrbitDist));
            lastResolvedEyeDist = (float) finalPos.distanceTo(rawEye);
            setCameraPosition(event.getCamera(), finalPos);
            return;
        }
        if (mc.level == null || mc.player == null || !shouldUseRpgCamera(mc)) {
            lastFrameNanos = 0L;
            lastResolvedEyeDist = 4.0F;
            return;
        }

        if (!initializedOrbit) {
            cameraYaw = event.getYaw();
            cameraPitch = event.getPitch();
            initializedOrbit = true;
        }

        activeThisFrame = true;
        ClientVisualConfig.RpgCameraMode mode = ClientVisualConfig.RPG_CAMERA_MODE.get();
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.05F, (now - lastFrameNanos) / 1_000_000_000.0F);
        lastFrameNanos = now;

        // Drive camera orientation from our decoupled free-orbit angles!
        event.setYaw(cameraYaw);
        event.setPitch(cameraPitch);

        float pt = (float) event.getPartialTick();
        boolean aimingBow = isAimingRanged(mc.player);
        boolean inCombatOrBankai = isInCombatOrBankai(mc.player);
        LivingEntity locked = RpgTargetLock.currentTarget();

        // Contextual target framing
        float targetDist;
        float targetShoulder;
        float targetHeight;
        if (aimingBow) {
            targetDist = 2.15F;
            targetShoulder = (mode == ClientVisualConfig.RpgCameraMode.OTS ? 0.62F : 0.42F) * shoulderSide;
            targetHeight = 0.22F;
        } else if (locked != null) {
            float bossScale = Math.max(0.0F, locked.getBbHeight() - 2.2F) * 0.65F;
            targetDist = Mth.clamp(4.40F + bossScale + (inCombatOrBankai ? 0.55F : 0.0F), 4.2F, 6.2F);
            targetShoulder = (mode == ClientVisualConfig.RpgCameraMode.OTS ? 0.52F : 0.0F) * shoulderSide;
            targetHeight = 0.28F;
        } else if (inCombatOrBankai) {
            targetDist = 5.20F;
            targetShoulder = (mode == ClientVisualConfig.RpgCameraMode.OTS ? 0.42F : 0.0F) * shoulderSide;
            targetHeight = 0.28F;
        } else {
            targetDist = mode == ClientVisualConfig.RpgCameraMode.OTS ? 3.95F : 4.30F;
            targetShoulder = (mode == ClientVisualConfig.RpgCameraMode.OTS ? 0.60F : 0.0F) * shoulderSide;
            targetHeight = 0.24F;
        }

        float smooth = 1.0F - (float) Math.exp(-dt * 8.5);
        currentDistance += (targetDist - currentDistance) * smooth;
        currentShoulder += (targetShoulder - currentShoulder) * smooth;
        currentHeight += (targetHeight - currentHeight) * smooth;

        float yawRad = (float) Math.toRadians(cameraYaw);
        float pitchRad = (float) Math.toRadians(cameraPitch);
        Vec3 forward = new Vec3(-Mth.sin(yawRad) * Mth.cos(pitchRad), -Mth.sin(pitchRad), Mth.cos(yawRad) * Mth.cos(pitchRad)).normalize();
        Vec3 right = new Vec3(-Mth.cos(yawRad), 0.0, -Mth.sin(yawRad)).normalize();
        Vec3 up = right.cross(forward).normalize();

        Vec3 rawEye = mc.player.getEyePosition(pt);
        Vec3 pivot = rawEye.add(0.0, currentHeight, 0.0);
        HitResult headHit = mc.level.clip(new ClipContext(rawEye, pivot, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (headHit.getType() != HitResult.Type.MISS) {
            pivot = headHit.getLocation().add(rawEye.subtract(pivot).normalize().scale(0.18));
        }

        Vec3 desiredPos = pivot.subtract(forward.scale(currentDistance)).add(right.scale(currentShoulder));
        Vec3 toDesired = desiredPos.subtract(pivot);
        double desiredLen = toDesired.length();
        double safeLen = desiredLen;

        // 5-ray cave spring-arm collision check
        if (desiredLen > 0.05) {
            Vec3 rayDir = toDesired.scale(1.0 / desiredLen);
            Vec3[] offsets = new Vec3[]{
                    Vec3.ZERO,
                    right.scale(0.16), right.scale(-0.16),
                    up.scale(0.16), up.scale(-0.16)
            };
            for (Vec3 off : offsets) {
                Vec3 start = pivot.add(off);
                Vec3 end = desiredPos.add(off);
                HitResult hit = mc.level.clip(new ClipContext(start, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() != HitResult.Type.MISS) {
                    double d = Math.max(0.25, hit.getLocation().distanceTo(start) - 0.24);
                    if (d < safeLen) safeLen = d;
                }
            }

            float targetResolved = (float) safeLen;
            float springRate = targetResolved < resolvedDistance ? 24.0F : 7.5F;
            float springBlend = 1.0F - (float) Math.exp(-dt * springRate);
            resolvedDistance += (targetResolved - resolvedDistance) * springBlend;
            if (resolvedDistance > safeLen) resolvedDistance = (float) safeLen;
            Vec3 finalPos = pivot.add(rayDir.scale(resolvedDistance));
            lastResolvedEyeDist = (float) finalPos.distanceTo(rawEye);
            setCameraPosition(event.getCamera(), finalPos);
        }
    }

    @SubscribeEvent
    public static void onRenderLocalPlayer(RenderPlayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!activeThisFrame || event.getEntity() != mc.player) return;
        if (lastResolvedEyeDist < 0.95F) {
            event.setCanceled(true);
        }
    }

    private static boolean isAimingRanged(Player player) {
        if (!player.isUsingItem()) return false;
        ItemStack stack = player.getUseItem();
        return stack.getItem() instanceof QuincyBowItem
                || stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem;
    }

    private static boolean isInCombatOrBankai(Player player) {
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null) return false;
        if (data.getStatus().isHudInCombat()) return true;
        return "bankai".equals(data.getCharacter().getActiveForm());
    }

    private static void setCameraPosition(Camera camera, Vec3 pos) {
        try {
            if (cameraPositionMethod == null) {
                cameraPositionMethod = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(Camera.class, "m_90581_", Vec3.class);
            }
            cameraPositionMethod.invoke(camera, pos);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Safe fallback
        }
    }
}
