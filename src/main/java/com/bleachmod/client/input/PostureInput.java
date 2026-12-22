package com.bleachmod.client.input;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.posture.ClientPosture;
import com.bleachmod.common.ZanpakutoCarry;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ExecuteTechniqueSlotC2S;
import com.bleachmod.common.network.c2s.PostureC2S;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.PostureKeys;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.technique.TechniqueRefusal;
import com.bleachmod.init.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Posture keys: draw and sheathe, fists, techniques, Kido and the vanilla keys they cover. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PostureInput {
    private static final long WHEEL_MESSAGE_MS = 30_000, KIDO_MS = 500;

    private static final PostureKeys.GestureTracker GESTURE = new PostureKeys.GestureTracker();
    private static final boolean[] LATCHED = new boolean[4];
    private static int previousSlot = -1;
    private static boolean raiseHeld;
    private static long wheelMessageAt, kidoAt;

    private PostureInput() { }

    public static void init() {
        var options = Minecraft.getInstance().options;
        for (int i = 0; i < 4; i++) options.keyHotbarSlots[i].setKeyConflictContext(PostureKeyContext.OUT_OF_POSTURE);
        options.keySwapOffhand.setKeyConflictContext(PostureKeyContext.OUT_OF_POSTURE);
        options.keyDrop.setKeyConflictContext(PostureKeyContext.OUT_OF_POSTURE);
    }

    /** Every tick, screens included: a key held before the posture does not count until released. */
    public static void track() {
        KeyMapping[] slots = ModKeybinds.combatSlots();
        boolean posture = PostureKeyContext.IN_POSTURE.isActive();
        for (int i = 0; i < 4; i++) {
            boolean down = physicallyDown(slots[i]);
            if (!posture) LATCHED[i] = down;
            else if (LATCHED[i] && !down) {
                drain(slots[i]); // key repeats queued before the release
                LATCHED[i] = false;
            }
        }
    }

    /** A screen or an unfocused window has the keys. */
    public static void suspend() {
        GESTURE.cancel(physicallyDown(ModKeybinds.POSTURE));
        raiseHeld = physicallyDown(ModKeybinds.RAISE_FISTS);
        drain(ModKeybinds.POSTURE);
        drain(ModKeybinds.RAISE_FISTS);
        drain(ModKeybinds.KIDO);
        for (KeyMapping slot : ModKeybinds.combatSlots()) drain(slot);
    }

    /** Every tick in the world with no screen. */
    public static void tick(Minecraft mc) {
        KeyMigration.tick(mc);
        techniques(mc);
        long now = System.currentTimeMillis();
        if (drain(ModKeybinds.KIDO) && now - kidoAt >= KIDO_MS) {
            kidoAt = now;
            var refusal = new TechniqueRefusal.Refusal(TechniqueRefusal.Reason.NO_KIDO, 0);
            ClientPosture.onRefusal(0, refusal.reason(), 0, TechniqueRefusal.text(refusal, 0));
        }
        boolean pressOnce = ClientVisualConfig.PRESS_ONCE.get();
        var gesture = GESTURE.update(drain(ModKeybinds.POSTURE), ModKeybinds.POSTURE.isDown(), now, pressOnce);
        boolean raiseClicked = drain(ModKeybinds.RAISE_FISTS);
        boolean raise = !raiseHeld && (raiseClicked || ModKeybinds.RAISE_FISTS.isDown());
        raiseHeld = ModKeybinds.RAISE_FISTS.isDown();
        if (!mc.player.isAlive() || mc.player.isSpectator()) return;
        if (raise || gesture == PostureKeys.Gesture.HOLD || gesture == PostureKeys.Gesture.DOUBLE_TAP) toggleFists();
        else if (gesture == PostureKeys.Gesture.TAP) drawOrSheathe(mc);
    }

    private static void techniques(Minecraft mc) {
        KeyMapping[] slots = ModKeybinds.combatSlots();
        for (int i = 0; i < 4; i++) {
            while (slots[i].consumeClick()) {
                if (LATCHED[i]) continue;
                int forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
                int left = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
                NetworkHandler.sendToServer(new ExecuteTechniqueSlotC2S(i + 1, forward, left));
            }
        }
    }

    private static void toggleFists() {
        NetworkHandler.sendToServer(new PostureC2S(ClientPosture.raw() == CombatPosture.HAKUDA
                ? PostureC2S.Action.LOWER_FISTS : PostureC2S.Action.RAISE_FISTS));
    }

    private static void drawOrSheathe(Minecraft mc) {
        PlayerData data = PlayerCapability.get(mc.player).orElse(null);
        if (data == null || !data.getStatus().hasCreatedCharacter()) return;
        Item weapon = weapon(data);
        if (weapon == null) return;
        var inventory = mc.player.getInventory();
        boolean[] isWeapon = new boolean[PostureKeys.HOTBAR], empty = new boolean[PostureKeys.HOTBAR];
        int slot = -1;
        for (int i = 0; i < PostureKeys.HOTBAR; i++) {
            isWeapon[i] = inventory.getItem(i).is(weapon);
            empty[i] = inventory.getItem(i).isEmpty();
            if (slot < 0 && isWeapon[i]) slot = i;
        }
        CombatPosture posture = ClientPosture.raw();
        if (posture != CombatPosture.NONE) {
            if (posture == CombatPosture.HAKUDA) lowerFists();
            int back = PostureKeys.returnSlot(previousSlot, isWeapon, empty);
            if (back >= 0) inventory.selected = back;
        } else if (slot < 0) {
            mc.player.displayClientMessage(
                    Component.translatable("message.bleachmod.posture.sword_not_in_hotbar"), true);
        } else if (!isWeapon[inventory.selected]) {
            previousSlot = inventory.selected;
            inventory.selected = slot;
        }
    }

    /** The bound Zanpakuto or the Quincy bow; null for other races. */
    private static Item weapon(PlayerData data) {
        String race = data.getCharacter().getRace();
        if (Reference.RACE_QUINCY.equalsIgnoreCase(race)) return ModItems.QUINCY_BOW.get();
        if (!Reference.RACE_SHINIGAMI.equalsIgnoreCase(race)) return null;
        return ZanpakutoCarry.item(data.getCharacter().getZanpakutoIdentity());
    }

    private static void lowerFists() {
        NetworkHandler.sendToServer(new PostureC2S(PostureC2S.Action.LOWER_FISTS));
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_PRESS) pressed(InputConstants.getKey(event.getKey(), event.getScanCode()));
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Post event) {
        if (event.getAction() == GLFW.GLFW_PRESS) pressed(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
    }

    /** Vanilla keys 5-9 and drop, seen as they happen so the request precedes the slot packet. */
    private static void pressed(InputConstants.Key key) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.player.isAlive()) return;
        if (ClientPosture.raw() == CombatPosture.HAKUDA) {
            // 1-4 reach vanilla only out of the posture context (combat bar off).
            for (int i = PostureKeyContext.IN_POSTURE.isActive() ? 4 : 0; i < PostureKeys.HOTBAR; i++) {
                if (mc.options.keyHotbarSlots[i].getKey().equals(key)) lowerFists();
            }
        }
        if (PostureKeyContext.IN_POSTURE.isActive() && mc.options.keyDrop.getKey().equals(key)) {
            var held = mc.player.getMainHandItem();
            boolean sword = SheathedWeapon.is(held) || PlayerCapability.get(mc.player)
                    .map(d -> Reference.RACE_SHINIGAMI.equalsIgnoreCase(d.getCharacter().getRace())
                            && held.is(ZanpakutoCarry.item(d.getCharacter().getZanpakutoIdentity()))).orElse(false);
            if (sword) mc.player.displayClientMessage(
                    Component.translatable("message.bleachmod.posture.drop_locked"), true);
        }
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getScrollDelta() == 0) return;
        boolean combat = PlayerCapability.get(mc.player).map(d -> d.getStatus().isHudInCombat()).orElse(false);
        switch (PostureKeys.wheel(ModKeybinds.KIDO.isDown(), ClientPosture.current(), combat)) {
            case KIDO -> event.setCanceled(true);
            case LOCKED -> {
                event.setCanceled(true);
                long now = System.currentTimeMillis();
                if (now - wheelMessageAt >= WHEEL_MESSAGE_MS) {
                    wheelMessageAt = now;
                    mc.player.displayClientMessage(Component.translatable("message.bleachmod.posture.wheel_locked",
                            ModKeybinds.POSTURE.getTranslatedKeyMessage()), true);
                }
            }
            case FREE -> {
                if (ClientPosture.raw() == CombatPosture.HAKUDA) lowerFists();
            }
        }
    }

    public static void clear() {
        GESTURE.clear();
        java.util.Arrays.fill(LATCHED, false);
        previousSlot = -1;
        raiseHeld = false;
        wheelMessageAt = kidoAt = 0;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }

    private static boolean drain(KeyMapping key) {
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        return clicked;
    }

    /** Ignores the conflict context, unlike KeyMapping.isDown. Scancode bindings read as up. */
    private static boolean physicallyDown(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getValue() == InputConstants.UNKNOWN.getValue()) return false;
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(window, key.getValue());
    }
}
