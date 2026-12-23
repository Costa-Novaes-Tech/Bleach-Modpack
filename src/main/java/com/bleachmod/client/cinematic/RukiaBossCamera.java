package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.common.visual.HigashiCinematicPath;
import com.bleachmod.entity.HollowBossEntity;
import com.bleachmod.mixin.client.CameraPositionAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Static shot for the quest owner at the clinic. The actor's entrance clock ends the shot. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class RukiaBossCamera {
    private static HollowBossEntity boss;
    private static Shot shot;

    private RukiaBossCamera() {}

    public static boolean active() {
        return activeBoss() != null;
    }

    /** The static shot and the held look; off with reduced motion, while the movement lock stays. */
    public static boolean directing() {
        return active() && !com.bleachmod.client.comfort.VisualComfort.reducedMotion();
    }

    static HollowBossEntity activeBoss() {
        var mc = Minecraft.getInstance();
        return boss != null && !boss.isRemoved() && mc.player != null && mc.player.isAlive()
                && mc.level == boss.level() && boss.hasOpeningViewer(mc.player.getUUID()) ? boss : null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || active()) return;
        clear();
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.player.isAlive()) return;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HollowBossEntity entering && entering.hasOpeningViewer(mc.player.getUUID())) {
                boss = entering;
                // Frame the portal on the road with the lamp post and Rukia on the left.
                Vec3 eye = boss.position().add(-9, 4.6, 3);
                Vec3 focus = boss.position().add(-1.8, 1.9, -3.2);
                shot = new Shot(eye, HigashiCinematicPath.yaw(eye, focus), HigashiCinematicPath.pitch(eye, focus));
                break;
            }
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        boss = null;
        shot = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if (!directing()) return;
        ((CameraPositionAccessor) event.getCamera()).bleachmod$setPosition(shot.eye());
        event.setYaw(shot.yaw());
        event.setPitch(shot.pitch());
        event.setRoll(0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fov(ViewportEvent.ComputeFov event) {
        if (directing() && event.usedConfiguredFov()) event.setFOV(58);
    }

    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent event) {
        if (!active() || event.getEntity() != Minecraft.getInstance().player) return;
        var input = event.getInput();
        input.forwardImpulse = input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        if (active()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if (directing()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void player(RenderPlayerEvent.Pre event) {
        if (directing() && event.getEntity() == Minecraft.getInstance().player) event.setCanceled(true);
    }

    private record Shot(Vec3 eye, float yaw, float pitch) {}
}
