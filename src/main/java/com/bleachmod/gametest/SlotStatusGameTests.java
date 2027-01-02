package com.bleachmod.gametest;

import com.bleachmod.common.posture.SlotStatus;
import com.bleachmod.common.posture.SlotStatus.State;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The combat bar's pure rules: slot state priority, cooldown smoothing, refusal repeat, flip and geometry. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class SlotStatusGameTests {
    /** A ready slot with any number of problems added by name. */
    private static State state(String... problems) {
        var set = java.util.Set.of(problems);
        return SlotStatus.of(new SlotStatus.Input(!set.contains("empty"), !set.contains("locked"), !set.contains("buy"),
                !set.contains("form"), set.contains("cooldown") ? 40 : 0, set.contains("energy") ? 5 : 100, 10,
                set.contains("use"), set.contains("continuation"), set.contains("busy")));
    }

    private static void check(GameTestHelper h, State expected, String... problems) {
        State got = state(problems);
        h.assertTrue(got == expected, java.util.List.of(problems) + " gave " + got + ", expected " + expected);
    }

    @GameTest(template = "empty", batch = "posture")
    public static void eachSlotState(GameTestHelper h) {
        check(h, State.READY);
        check(h, State.EMPTY, "empty");
        check(h, State.LOCKED, "locked");
        check(h, State.LOCKED, "form");
        check(h, State.BUY, "buy");
        check(h, State.CONTINUATION, "continuation");
        check(h, State.IN_USE, "use");
        check(h, State.COOLDOWN, "cooldown");
        check(h, State.NO_ENERGY, "energy");
        check(h, State.BUSY, "busy");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void slotStatePriority(GameTestHelper h) {
        check(h, State.EMPTY, "empty", "locked", "buy", "continuation", "cooldown", "energy", "busy");
        check(h, State.LOCKED, "locked", "buy");
        check(h, State.BUY, "buy", "continuation");
        check(h, State.CONTINUATION, "continuation", "use");
        check(h, State.IN_USE, "use", "cooldown");
        check(h, State.COOLDOWN, "cooldown", "energy");
        check(h, State.NO_ENERGY, "energy", "busy");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void cooldownIsSmoothedBetweenSyncs(GameTestHelper h) {
        var c = new SlotStatus.Cooldown();
        h.assertTrue(!c.update(60, 100) && c.fraction(100) == 1, "New cooldown is not full");
        h.assertTrue(c.remaining(102) == 58, "Not interpolated");
        h.assertTrue(c.remaining(200) == 56, "Ran past the next sync");
        h.assertTrue(!c.update(28, 132) && Math.abs(c.fraction(132) - 28F / 60) < 1e-5, "Fraction lost its peak");
        h.assertTrue(c.update(0, 160) && c.fraction(160) == 0, "End not reported");
        h.assertTrue(!c.update(0, 164), "End reported twice");
        c.update(20, 200);
        h.assertTrue(c.fraction(200) == 1, "Old peak kept");
        h.assertTrue("3".equals(SlotStatus.cooldownLabel(41)) && "1".equals(SlotStatus.cooldownLabel(20))
                && "0.4".equals(SlotStatus.cooldownLabel(8)), "Wrong cooldown label");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void repeatedRefusalAndFlipTiming(GameTestHelper h) {
        h.assertTrue(SlotStatus.repeats(2, "COOLDOWN", 1000, 2, "COOLDOWN", 1499), "Early repeat not muted");
        h.assertTrue(!SlotStatus.repeats(2, "COOLDOWN", 1000, 2, "COOLDOWN", 1500)
                && !SlotStatus.repeats(2, "COOLDOWN", 1000, 3, "COOLDOWN", 1100)
                && !SlotStatus.repeats(2, "COOLDOWN", 1000, 2, "ENERGY", 1100), "A different refusal was muted");
        for (int i = 0; i < 4; i++) {
            h.assertTrue(!SlotStatus.flip(0, i, false).showNew() && SlotStatus.flip(SlotStatus.FLIP_MS, i, false).showNew(),
                    "Flip does not start old and end new: " + i);
        }
        h.assertTrue(SlotStatus.flip(160, 0, false).showNew() && !SlotStatus.flip(160, 3, false).showNew(),
                "Release does not run left to right");
        h.assertTrue(SlotStatus.flip(160, 3, true).showNew() && !SlotStatus.flip(160, 0, true).showNew(),
                "Sealing does not run right to left");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void barFitsNarrowScreens(GameTestHelper h) {
        for (int width : new int[]{340, 399, 400, 427, 640, 960}) {
            var layout = new SlotStatus.Layout(width, false);
            h.assertTrue(layout.left() >= 0 && layout.right() <= width, "Bar leaves a screen of " + width);
        }
        h.assertTrue(new SlotStatus.Layout(427, true).right() <= 427, "Bar with F does not fit 854x480");
        h.assertTrue(new SlotStatus.Layout(400, false).beltFramed() && !new SlotStatus.Layout(399, false).beltFramed(),
                "Frames do not drop below 400");
        h.assertTrue(new SlotStatus.Layout(340, false).beltShown() && !new SlotStatus.Layout(339, false).beltShown(),
                "Items do not hide below 340");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void cooldownLabelCountsSecondsThenTenths(GameTestHelper h) {
        var cooldown = new SlotStatus.Cooldown();
        h.assertTrue(cooldown.label(0) == null, "Label with no cooldown");
        cooldown.update(41, 0);
        h.assertTrue("3".equals(cooldown.label(0)), "Seconds: " + cooldown.label(0));
        cooldown.update(10, 0);
        h.assertTrue("0.5".equals(cooldown.label(0)), "Tenths: " + cooldown.label(0));
        h.succeed();
    }
}
