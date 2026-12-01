package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.common.CombatInputBuffer;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.DodgeC2S;
import com.bleachmod.common.network.c2s.ExecuteTechniqueSlotC2S;
import com.bleachmod.common.network.s2c.CombatFeedbackS2C;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Action-RPG Combat Feel controller (client presentation & responsiveness):
 *  - Selective 1-slot Input Buffer (220 ms) so dodge/technique inputs near recovery end execute cleanly.
 *  - Subtle Forward Lunge on grounded Zanpakuto/sword attacks toward soft/hard target or facing vector.
 *  - Micro Hitstop visual impact pulse (2-4 frames camera hold + crisp rotational kick + FOV punch)
 *    triggered by Perfect Parries, heavy strikes, and counter-attacks without affecting server ticks.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class CombatFeelClient {
    private static final CombatInputBuffer INPUT_BUFFER = new CombatInputBuffer();

    private static int hitstopFramesRemaining = 0;
    private static float shakeTimer = 0.0F;
    private static float shakeMaxTime = 0.14F;
    private static float shakeAmplitude = 0.0F;
    private static float fovPunchCurrent = 0.0F;
    private static long lastFrameNanos = 0L;
    private static long lastLungeMs = 0L;

    private CombatFeelClient() { }

    public static void acceptFeedback(CombatFeedbackS2C msg) {
        if (!ClientVisualConfig.COMBAT_FEEL.get()) return;
        hitstopFramesRemaining = Math.max(hitstopFramesRemaining, Math.min(4, msg.hitstopFrames()));
        shakeAmplitude = Math.max(shakeAmplitude, Mth.clamp(msg.shakeIntensity(), 0.0F, 3.0F));
        shakeMaxTime = msg.kind() == CombatFeedbackS2C.PERFECT_PARRY ? 0.19F : 0.13F;
        shakeTimer = shakeMaxTime;
        fovPunchCurrent = Mth.clamp(fovPunchCurrent + msg.fovPunch(), -6.5F, 5.5F);
    }

    /** Subtle kinetic micro-kick & FOV pulse synced with the explosive snap frame of heavy melee swings / Quincy shots. */
    public static void triggerSwingImpulse(boolean heavy, boolean ranged) {
        if (!ClientVisualConfig.COMBAT_FEEL.get()) return;
        float amp = heavy ? 0.58F : (ranged ? 0.42F : 0.22F);
        shakeAmplitude = Math.max(shakeAmplitude, amp);
        shakeMaxTime = heavy ? 0.11F : 0.08F;
        shakeTimer = Math.max(shakeTimer, shakeMaxTime);
        float fov = heavy ? -1.45F : (ranged ? 1.15F : -0.55F);
        fovPunchCurrent = Mth.clamp(fovPunchCurrent + fov, -5.5F, 4.5F);
    }

    /** Queues an action into the 1-slot selective input buffer when player is briefly busy. */
    public static void bufferAction(CombatInputBuffer.Action action, int forward, int left) {
        if (!ClientVisualConfig.COMBAT_FEEL.get()) return;
        INPUT_BUFFER.queue(action, forward, left, System.currentTimeMillis());
    }

    public static boolean isPlayerBrieflyBusy(Player player) {
        if (player == null) return false;
        return player.swinging && player.swingTime >= 2 && player.swingTime <= 5;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        INPUT_BUFFER.clear();
        hitstopFramesRemaining = 0;
        shakeTimer = 0.0F;
        shakeAmplitude = 0.0F;
        fovPunchCurrent = 0.0F;
        lastFrameNanos = 0L;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || !mc.isWindowActive()) {
            INPUT_BUFFER.clear();
            return;
        }
        if (!ClientVisualConfig.COMBAT_FEEL.get()) {
            INPUT_BUFFER.clear();
            return;
        }

        boolean readyNow = mc.player.isAlive()
                && !isPlayerBrieflyBusy(mc.player)
                && PlayerCapability.get(mc.player).map(d -> !d.getStatus().isDodging() && !d.getGuard().shownActive()).orElse(true);
        CombatInputBuffer.Buffered next = INPUT_BUFFER.pollIfReady(readyNow, System.currentTimeMillis());
        if (next.present()) {
            switch (next.action()) {
                case DODGE -> NetworkHandler.sendToServer(new DodgeC2S(next.forward(), next.left()));
                case TECHNIQUE_1 -> NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(1));
                case TECHNIQUE_2 -> NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(2));
                case TECHNIQUE_3 -> NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(3, next.forward(), next.left()));
                case TECHNIQUE_4 -> NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(4));
                default -> { }
            }
        }
    }

    /** Controlled grounded forward lunge on Zanpakuto/sword melee swings so combos feel weighty and connected. */
    @SubscribeEvent
    public static void onMeleeAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack() || !ClientVisualConfig.COMBAT_FEEL.get()) return;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.level == null || mc.screen != null || !p.isAlive()) return;
        if (!p.onGround() || p.isInWater() || p.isShiftKeyDown()) return;
        if (!isMeleeBlade(p.getMainHandItem())) return;
        if (PlayerCapability.get(p).map(d -> d.getGuard().shownActive() || d.getStatus().isDodging()).orElse(false)) return;

        long now = System.currentTimeMillis();
        if (now - lastLungeMs < 320L) return;
        lastLungeMs = now;

        // Compute lunge vector (toward locked target if in sweet spot 1.6..5.2m, else along look vector)
        Vec3 dir;
        double lungeSpeed = 0.24;
        LivingEntity locked = RpgTargetLock.currentTarget();
        if (locked != null) {
            Vec3 toTarget = locked.position().subtract(p.position());
            double horiz = Math.hypot(toTarget.x, toTarget.z);
            if (horiz < 1.55) {
                // Already touching enemy — do not clip through them
                return;
            }
            dir = new Vec3(toTarget.x / horiz, 0.0, toTarget.z / horiz);
            lungeSpeed = Mth.clamp((horiz - 1.35) * 0.12, 0.12, 0.30);
        } else {
            float yaw = RpgCameraController.isRpgCameraActive() ? RpgCameraController.getCameraYaw() : p.getYRot();
            dir = Vec3.directionFromRotation(0.0F, yaw).normalize();
        }

        Vec3 vel = p.getDeltaMovement();
        p.setDeltaMovement(vel.x * 0.45 + dir.x * lungeSpeed, vel.y, vel.z * 0.45 + dir.z * lungeSpeed);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onCameraImpulse(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientVisualConfig.COMBAT_FEEL.get()) {
            hitstopFramesRemaining = 0;
            shakeTimer = 0.0F;
            fovPunchCurrent = 0.0F;
            return;
        }
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.05F, (now - lastFrameNanos) / 1_000_000_000.0F);
        lastFrameNanos = now;

        // Micro hitstop camera crunch + damped rotational impact shake
        if (hitstopFramesRemaining > 0) {
            hitstopFramesRemaining--;
            event.setRoll(event.getRoll() + (hitstopFramesRemaining % 2 == 0 ? 1.35F : -1.35F));
            event.setPitch(event.getPitch() - 0.55F);
            return;
        }

        if (shakeTimer > 0.0F) {
            shakeTimer = Math.max(0.0F, shakeTimer - dt);
            float frac = shakeMaxTime > 1.0e-4F ? (shakeTimer / shakeMaxTime) : 0.0F;
            float env = frac * frac;
            double phase = (now / 1_000_000.0) * 0.075;
            float kickYaw = (float) Math.sin(phase * 1.9) * shakeAmplitude * env;
            float kickPitch = (float) Math.cos(phase * 2.3) * shakeAmplitude * 0.75F * env;
            float kickRoll = (float) Math.sin(phase * 2.7) * shakeAmplitude * 0.90F * env;
            event.setYaw(event.getYaw() + kickYaw);
            event.setPitch(event.getPitch() + kickPitch);
            event.setRoll(event.getRoll() + kickRoll);
        } else {
            shakeAmplitude = 0.0F;
        }

        if (Math.abs(fovPunchCurrent) > 0.02F) {
            fovPunchCurrent *= (float) Math.exp(-dt * 14.0);
        } else {
            fovPunchCurrent = 0.0F;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (!ClientVisualConfig.COMBAT_FEEL.get() || Math.abs(fovPunchCurrent) <= 0.02F) return;
        event.setFOV(Mth.clamp(event.getFOV() + fovPunchCurrent, 35.0, 120.0));
    }

    private static boolean isMeleeBlade(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof SwordItem
                || stack.is(ModItems.ASAUCHI.get())
                || stack.is(ModItems.RYUJIN_JAKKA.get())
                || stack.is(ModItems.HYORINMARU.get())
                || stack.is(ModItems.SENBONZAKURA.get())
                || stack.is(ModItems.BENIHIME.get())
                || stack.is(ModItems.NOZARASHI.get());
    }
}
