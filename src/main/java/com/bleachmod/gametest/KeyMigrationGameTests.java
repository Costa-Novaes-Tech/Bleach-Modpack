package com.bleachmod.gametest;

import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.PostureKeys;
import com.bleachmod.common.posture.PostureKeys.Gesture;
import com.bleachmod.common.posture.PostureKeys.Moved;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class KeyMigrationGameTests {
    private static String old(int slot, String value) {
        return "key_key.bleachmod.technique_slot_" + slot + ":" + value;
    }

    private static List<String> defaults() {
        return List.of("fov:0.0", old(1, "key.keyboard.h"), old(2, "key.keyboard.n"), old(3, "key.keyboard.b"),
                old(4, "key.keyboard.c"));
    }

    private static void check(GameTestHelper h, List<String> lines, boolean hadOld, boolean hint, Moved... moved) {
        var result = PostureKeys.migrate(lines);
        h.assertTrue(result.hadOld() == hadOld && result.showHint() == hint && result.moved().equals(List.of(moved)),
                "Unexpected " + result + " for " + lines);
    }

    @GameTest(template = "empty", batch = "posture")
    public static void defaultKeysMoveToNumbers(GameTestHelper h) {
        check(h, defaults(), true, true);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void customAndMixedKeysAreKept(GameTestHelper h) {
        check(h, List.of(old(1, "key.keyboard.g"), old(2, "key.mouse.4"), old(3, "key.keyboard.u"),
                        old(4, "key.keyboard.unknown")), true, false,
                new Moved(1, "key.keyboard.g", "NONE"), new Moved(2, "key.mouse.4", "NONE"),
                new Moved(3, "key.keyboard.u", "NONE"), new Moved(4, "key.keyboard.unknown", "NONE"));
        check(h, List.of(old(1, "key.keyboard.h"), old(2, "key.keyboard.g")), true, false,
                new Moved(2, "key.keyboard.g", "NONE"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void modifierCountsAsCustom(GameTestHelper h) {
        check(h, List.of(old(1, "key.keyboard.h:SHIFT")), true, false, new Moved(1, "key.keyboard.h", "SHIFT"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void absentOrBrokenLinesDoNothing(GameTestHelper h) {
        check(h, List.of(), false, false);
        check(h, List.of("fov:0.0", "key_key.jump:key.keyboard.space"), false, false);
        check(h, Arrays.asList(null, "\u0000\u0001", old(1, ""), old(2, "banana"), old(3, "key.keyboard.g:HYPER"),
                old(4, ":::")), false, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void migratedSlotIsNotOverwritten(GameTestHelper h) {
        check(h, List.of(old(1, "key.keyboard.g"), old(2, "key.keyboard.u"),
                        "key_key.bleachmod.combat_slot_1:key.keyboard.1"), true, false,
                new Moved(2, "key.keyboard.u", "NONE"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void postureKeyTapsAndHolds(GameTestHelper h) {
        var key = new PostureKeys.GestureTracker();
        h.assertTrue(key.update(true, true, 0, false) == Gesture.NONE, "press");
        h.assertTrue(key.update(false, false, 200, false) == Gesture.TAP, "tap on release");
        key.update(true, true, 1000, false);
        h.assertTrue(key.update(false, true, 1250, false) == Gesture.HOLD, "hold at 250 ms");
        h.assertTrue(key.update(true, true, 1600, false) == Gesture.NONE, "key repeat");
        h.assertTrue(key.update(false, false, 1700, false) == Gesture.NONE, "release after hold");
        h.assertTrue(key.update(true, false, 2000, false) == Gesture.TAP, "tap within one tick");
        key.cancel(true);
        h.assertTrue(key.update(false, true, 3000, false) == Gesture.NONE
                && key.update(false, false, 3050, false) == Gesture.NONE, "held through a screen");
        h.assertTrue(key.update(true, true, 4000, true) == Gesture.TAP, "press once");
        key.update(false, false, 4050, true);
        h.assertTrue(key.update(true, true, 4200, true) == Gesture.DOUBLE_TAP, "double tap");
        key.update(false, false, 4250, true);
        h.assertTrue(key.update(true, true, 4400, true) == Gesture.TAP, "third tap starts over");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void keyContextReturnSlotAndWheel(GameTestHelper h) {
        h.assertTrue(PostureKeys.inPosture(false, true, CombatPosture.ZANJUTSU), "drawn");
        h.assertTrue(!PostureKeys.inPosture(true, true, CombatPosture.ZANJUTSU)
                && !PostureKeys.inPosture(false, false, CombatPosture.ZANJUTSU)
                && !PostureKeys.inPosture(false, true, CombatPosture.NONE), "out of posture");
        // The keys never depend on the combat bar option, which is only visual.
        h.assertTrue(PostureKeys.inPosture(false, true, CombatPosture.HAKUDA)
                && PostureKeys.inPosture(false, true, CombatPosture.QUINCY), "every posture has its keys");
        boolean[] weapon = new boolean[9], empty = new boolean[9];
        weapon[0] = true;
        h.assertTrue(PostureKeys.returnSlot(4, weapon, empty) == 4, "previous");
        h.assertTrue(PostureKeys.returnSlot(0, weapon, empty) == 1, "previous now holds the weapon");
        empty[6] = true;
        h.assertTrue(PostureKeys.returnSlot(-1, weapon, empty) == 6, "empty preferred");
        Arrays.fill(weapon, true);
        h.assertTrue(PostureKeys.returnSlot(-1, weapon, empty) == -1, "nowhere to go");
        h.assertTrue(PostureKeys.wheel(true, CombatPosture.NONE, false) == PostureKeys.Wheel.KIDO
                && PostureKeys.wheel(false, CombatPosture.ZANJUTSU, true) == PostureKeys.Wheel.LOCKED
                && PostureKeys.wheel(false, CombatPosture.ZANJUTSU, false) == PostureKeys.Wheel.FREE
                && PostureKeys.wheel(false, CombatPosture.NONE, true) == PostureKeys.Wheel.FREE, "wheel");
        h.succeed();
    }
}
