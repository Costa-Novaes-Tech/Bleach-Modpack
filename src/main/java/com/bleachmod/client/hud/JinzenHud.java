package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.JinzenInputC2S;
import com.bleachmod.common.network.s2c.JinzenStateS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Phase 1.4 g2: client side of the Jinzen meditation. It only draws the progress ring and the noise warning (from the
 * server state packets) and forwards the key and the left click. While meditating the click is swallowed here, so the
 * sword does not swing; the server judges it. No texture, no animation: the ring is drawn with plain fills.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class JinzenHud {
    private static final int SEGMENTS = 72;
    private static boolean active;
    private static boolean focusTest;
    private static int duration = 1;
    private static long startGameTime;
    private static long noiseUntil = Long.MIN_VALUE;
    private static int noiseIndex;
    private static long endShownUntil = Long.MIN_VALUE;
    private static byte endKind;
    private static boolean keyHeld;

    private JinzenHud() {}

    public static boolean active() { return active; }

    public static void onState(JinzenStateS2C msg) {
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        com.bleachmod.client.cinematic.FirstZanpakutoSceneClient.onState(msg);
        switch (msg.kind()) {
            case JinzenStateS2C.START -> {
                active = true; focusTest = msg.flag(); duration = Math.max(1, msg.a()); startGameTime = now;
                noiseUntil = Long.MIN_VALUE; endShownUntil = Long.MIN_VALUE;
            }
            case JinzenStateS2C.NOISE -> { noiseIndex = msg.a(); noiseUntil = now + msg.b(); }
            default -> { active = false; endKind = msg.kind(); endShownUntil = System.currentTimeMillis() + 700L; noiseUntil = Long.MIN_VALUE; }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        boolean down = mc.player != null && mc.player.isAlive() && mc.screen == null && mc.isWindowActive() && ModKeybinds.JINZEN.isDown();
        if (mc.player == null) active = false;
        if (down != keyHeld) {
            keyHeld = down;
            NetworkHandler.sendToServer(new JinzenInputC2S(down ? JinzenInputC2S.START : JinzenInputC2S.STOP));
        }
    }

    /** While meditating the attack and use buttons are swallowed; a left click is the response to a noise. */
    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        var mc = Minecraft.getInstance();
        if (!active || mc.screen != null || event.getAction() != GLFW.GLFW_PRESS) return;
        if (mc.options.keyAttack.matchesMouse(event.getButton())) {
            event.setCanceled(true);
            NetworkHandler.sendToServer(new JinzenInputC2S(JinzenInputC2S.RESPOND));
        } else if (mc.options.keyUse.matchesMouse(event.getButton())) {
            event.setCanceled(true);
        }
    }

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.level == null) return;
        boolean ending = !active && System.currentTimeMillis() < endShownUntil;
        if (!active && !ending) return;
        float progress = 1.0F;
        boolean noise = false;
        if (active) {
            progress = Math.min(1.0F, (mc.level.getGameTime() - startGameTime + partialTick) / duration);
            noise = mc.level.getGameTime() <= noiseUntil;
        }
        // With the scene camera out, the ring goes to the foot of the screen so it does not cover the hands.
        int cx = width / 2, cy = com.bleachmod.client.cinematic.FirstZanpakutoSceneClient.cameraOut() ? height - 38 : height / 2 + 34, radius = 20 + (noise ? 3 : 0);
        int filled = Math.round(SEGMENTS * progress);
        int fillColor = ending ? (endKind == JinzenStateS2C.PASSED ? 0xFF9BE8A0 : 0xFFE85C5C) : noise ? 0xFFFFFFFF : 0xFFF4D35E;
        for (int i = 0; i < SEGMENTS; i++) {
            double angle = -Math.PI / 2 + i * 2 * Math.PI / SEGMENTS;
            int x = cx + (int) Math.round(Math.cos(angle) * radius), y = cy + (int) Math.round(Math.sin(angle) * radius);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, i < filled ? fillColor : 0x66202030);
        }
        if (noise) {
            graphics.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF); // The pulse: a core that only lives during the window.
            graphics.drawCenteredString(mc.font, Component.translatable("hud.bleachmod.jinzen.noise." + (noiseIndex % 3)),
                    cx, cy + radius + 8, 0xFFFFFF);
        } else if (active) {
            graphics.drawCenteredString(mc.font, Component.translatable(focusTest ? "hud.bleachmod.jinzen.focus" : "hud.bleachmod.jinzen.hold"),
                    cx, cy + radius + 8, 0xBDB5CA);
        }
    };
}
