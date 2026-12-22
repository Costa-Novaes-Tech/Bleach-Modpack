package com.bleachmod.common.posture;

import java.util.ArrayList;
import java.util.List;

/** Pure rules of the posture keys; no client classes, so GameTests can reach them. */
public final class PostureKeys {
    public static final long HOLD_MS = 250, DOUBLE_TAP_MS = 300;
    public static final int HOTBAR = 9;

    private PostureKeys() { }

    /** The IN_POSTURE key context; its negation is OUT_OF_POSTURE. */
    public static boolean inPosture(boolean screenOpen, boolean alive, CombatPosture posture, boolean combatBar) {
        return !screenOpen && alive && posture != CombatPosture.NONE && combatBar;
    }

    public enum Gesture { NONE, TAP, HOLD, DOUBLE_TAP }

    /** Tap on release, hold at HOLD_MS; with pressOnce a press acts at once and two make DOUBLE_TAP. */
    public static final class GestureTracker {
        private boolean active, fired;
        private long start, lastTap = Long.MIN_VALUE / 2;

        /** clicked: a press arrived since the last call; down: the key is held now. */
        public Gesture update(boolean clicked, boolean down, long now, boolean pressOnce) {
            if (!active) {
                if (!clicked && !down) return Gesture.NONE;
                active = true;
                start = now;
                fired = pressOnce;
                if (pressOnce) {
                    active = down;
                    boolean twice = now - lastTap <= DOUBLE_TAP_MS;
                    lastTap = twice ? Long.MIN_VALUE / 2 : now;
                    return twice ? Gesture.DOUBLE_TAP : Gesture.TAP;
                }
            }
            if (!down) {
                active = false;
                return !fired && now - start < HOLD_MS ? Gesture.TAP : Gesture.NONE;
            }
            if (!fired && now - start >= HOLD_MS) {
                fired = true;
                return Gesture.HOLD;
            }
            return Gesture.NONE;
        }

        /** A key still held is ignored until it is released. */
        public void cancel(boolean down) {
            active = down;
            fired = down;
        }

        public void clear() {
            active = fired = false;
            lastTap = Long.MIN_VALUE / 2;
        }
    }

    /** Hotbar slot to go back to: the previous one, else the first non-weapon slot (empty preferred), else -1. */
    public static int returnSlot(int previous, boolean[] weapon, boolean[] empty) {
        if (previous >= 0 && previous < HOTBAR && !weapon[previous]) return previous;
        for (int i = 0; i < HOTBAR; i++) if (empty[i] && !weapon[i]) return i;
        for (int i = 0; i < HOTBAR; i++) if (!weapon[i]) return i;
        return -1;
    }

    public enum Wheel { FREE, KIDO, LOCKED }

    public static Wheel wheel(boolean kidoHeld, CombatPosture posture, boolean inCombat) {
        if (kidoHeld) return Wheel.KIDO;
        return posture != CombatPosture.NONE && inCombat ? Wheel.LOCKED : Wheel.FREE;
    }

    /** A custom binding to carry to combat_slot_N; modifier is NONE, SHIFT, CONTROL or ALT. */
    public record Moved(int slot, String key, String modifier) { }

    /** hadOld: options.txt still had technique_slot lines. */
    public record Migration(List<Moved> moved, boolean hadOld) {
        public boolean showHint() { return hadOld && moved.isEmpty(); }
    }

    private static final String[] OLD_DEFAULTS = {"key.keyboard.h", "key.keyboard.n", "key.keyboard.b", "key.keyboard.c"};

    public static Migration migrate(List<String> options) {
        List<Moved> moved = new ArrayList<>();
        boolean hadOld = false;
        for (int slot = 1; slot <= OLD_DEFAULTS.length; slot++) {
            String old = value(options, "key_key.bleachmod.technique_slot_" + slot + ":");
            if (old == null) continue;
            String[] parts = old.split(":");
            if (parts.length < 1 || parts.length > 2 || !parts[0].startsWith("key.")) continue;
            String modifier = parts.length == 2 ? parts[1] : "NONE";
            if (!List.of("NONE", "SHIFT", "CONTROL", "ALT").contains(modifier)) continue;
            hadOld = true;
            if (value(options, "key_key.bleachmod.combat_slot_" + slot + ":") != null) continue;
            if (parts[0].equals(OLD_DEFAULTS[slot - 1]) && modifier.equals("NONE")) continue;
            moved.add(new Moved(slot, parts[0], modifier));
        }
        return new Migration(List.copyOf(moved), hadOld);
    }

    private static String value(List<String> options, String prefix) {
        for (String line : options) if (line != null && line.startsWith(prefix)) return line.substring(prefix.length()).trim();
        return null;
    }
}
