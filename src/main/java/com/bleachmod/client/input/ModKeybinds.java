package com.bleachmod.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeybinds {
    public static final KeyMapping GUARD = new KeyMapping("key.bleachmod.guard", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.bleachmod");
    public static final KeyMapping DODGE = new KeyMapping("key.bleachmod.dodge", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.bleachmod");
    public static final String CATEGORY = "key.categories.bleachmod";

    public static final KeyMapping JOURNAL = new KeyMapping(
            "key.bleachmod.journal",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            CATEGORY
    );

    public static final KeyMapping CHARGE = new KeyMapping(
            "key.bleachmod.charge",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static final KeyMapping CYCLE_FORM = new KeyMapping(
            "key.bleachmod.cycle_form",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY
    );

    public static final KeyMapping DESCEND = new KeyMapping(
            "key.bleachmod.descend",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY
    );

    public static final KeyMapping STATUS = new KeyMapping("key.bleachmod.status", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyMapping WHEEL = new KeyMapping("key.bleachmod.wheel", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping COMBAT_SLOT_1 = new KeyMapping("key.bleachmod.combat_slot_1", PostureKeyContext.IN_POSTURE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_1, CATEGORY);
    public static final KeyMapping COMBAT_SLOT_2 = new KeyMapping("key.bleachmod.combat_slot_2", PostureKeyContext.IN_POSTURE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_2, CATEGORY);
    public static final KeyMapping COMBAT_SLOT_3 = new KeyMapping("key.bleachmod.combat_slot_3", PostureKeyContext.IN_POSTURE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_3, CATEGORY);
    public static final KeyMapping COMBAT_SLOT_4 = new KeyMapping("key.bleachmod.combat_slot_4", PostureKeyContext.IN_POSTURE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_4, CATEGORY);
    public static final KeyMapping KIDO = new KeyMapping("key.bleachmod.kido", PostureKeyContext.IN_POSTURE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);
    public static final KeyMapping POSTURE = new KeyMapping("key.bleachmod.posture", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping RAISE_FISTS = new KeyMapping("key.bleachmod.raise_fists", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY);

    /** Phase 1.4 g2: hold to meditate (Jinzen). M is unused by vanilla 1.20.1 and by every other mod key. */
    public static final KeyMapping JINZEN = new KeyMapping(
            "key.bleachmod.jinzen",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            CATEGORY
    );

    /** Denreishinki: track (and accept) the announced order. The G of the prototype already cycles forms; Y is free. */
    public static final KeyMapping TRACK_ORDER = new KeyMapping(
            "key.bleachmod.track_order",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            CATEGORY
    );

    /** The four technique keys, in slot order. */
    public static KeyMapping[] combatSlots() {
        return new KeyMapping[]{COMBAT_SLOT_1, COMBAT_SLOT_2, COMBAT_SLOT_3, COMBAT_SLOT_4};
    }

    /** Every mapping to register. */
    public static java.util.List<KeyMapping> all() {
        return java.util.List.of(GUARD, DODGE, JOURNAL, STATUS, WHEEL, CHARGE, CYCLE_FORM, DESCEND, JINZEN, TRACK_ORDER,
                COMBAT_SLOT_1, COMBAT_SLOT_2, COMBAT_SLOT_3, COMBAT_SLOT_4,
                KIDO, POSTURE, RAISE_FISTS);
    }

    private ModKeybinds() {
    }
}
