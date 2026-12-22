package com.bleachmod.gametest;

import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.visual.PostureStance;
import com.bleachmod.common.visual.PostureStance.Stance;
import com.bleachmod.common.visual.SheathSoundCue;
import com.bleachmod.common.visual.SheathSoundCue.Cue;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public class PostureBodyGameTests {
    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }

    @GameTest(template = "empty", batch = "posture")
    public static void stanceFollowsPosture(GameTestHelper helper) {
        check(helper, PostureStance.stance(CombatPosture.ZANJUTSU, false, false) == Stance.SWORD, "sword");
        check(helper, PostureStance.stance(CombatPosture.ZANJUTSU, true, false) == Stance.NONE, "nozarashi keeps its pose");
        check(helper, PostureStance.stance(CombatPosture.HAKUDA, false, false) == Stance.FISTS, "fists");
        check(helper, PostureStance.stance(CombatPosture.QUINCY, false, false) == Stance.NONE, "quincy");
        check(helper, PostureStance.stance(CombatPosture.NONE, false, false) == Stance.NONE, "none");
        check(helper, PostureStance.stance(CombatPosture.ZANJUTSU, false, true) == Stance.NONE, "Jinzen pauses the pose");
        var status = new com.bleachmod.common.data.StatusData();
        check(helper, status.updateSyncedMeditating(true) && !status.updateSyncedMeditating(true)
                && status.updateSyncedMeditating(false), "Jinzen start and end are resent once");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void blendTakesFourTicksAndCutsAtOnce(GameTestHelper helper) {
        var blend = new PostureStance.Blend();
        blend.advance(10, Stance.SWORD, false, false);
        for (int tick = 11; tick <= 13; tick++) blend.advance(tick, Stance.SWORD, false, false);
        check(helper, blend.arms() < 1, "full too early");
        blend.advance(14, Stance.SWORD, false, false);
        check(helper, blend.arms() == 1 && blend.legs() == 1, "not full after four ticks");
        for (int tick = 15; tick <= 18; tick++) blend.advance(tick, Stance.SWORD, false, true);
        check(helper, blend.arms() == 1 && blend.legs() == 0, "walking keeps only the arms");
        blend.advance(19, Stance.NONE, false, false);
        check(helper, blend.stance() == Stance.SWORD && blend.arms() == .75F, "exit is not smooth");
        blend.advance(20, Stance.SWORD, true, false);
        check(helper, blend.arms() == 0 && blend.legs() == 0, "attack must cut");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void anglesMirrorForLeftHanded(GameTestHelper helper) {
        for (Stance stance : new Stance[]{Stance.SWORD, Stance.FISTS}) {
            for (String limb : new String[]{"Arm", "Leg"}) {
                float[] right = PostureStance.rotation(stance, "right" + limb, false, false);
                float[] left = PostureStance.rotation(stance, "left" + limb, false, true);
                check(helper, right[0] == left[0] && right[1] == -left[1] && right[2] == -left[2], "mirror " + limb);
            }
        }
        check(helper, PostureStance.rotation(Stance.FISTS, "head", false, false) == null, "head untouched");
        check(helper, PostureStance.rotation(Stance.FISTS, "rightItem", false, false) == null, "item untouched");
        check(helper, PostureStance.bend(Stance.FISTS, "rightArm", false) == PostureStance.bend(Stance.FISTS, "leftArm", true), "bend");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void gestureCurvesEndAtRest(GameTestHelper helper) {
        check(helper, Math.abs(PostureStance.drawOffset(0) - 1) < 1e-4 && Math.abs(PostureStance.drawOffset(1)) < 1e-4, "draw ends");
        check(helper, PostureStance.drawOffset(.1F) > 1 && PostureStance.drawOffset(.6F) < 0, "draw wind-up and settle");
        check(helper, Math.abs(PostureStance.sheatheReach(0)) < 1e-4 && Math.abs(PostureStance.sheatheReach(1)) < 1e-4, "sheathe ends");
        check(helper, PostureStance.sheatheReach(.1F) < 0 && PostureStance.sheatheReach(.5F) > 1, "sheathe wind-up and hit");
        check(helper, PostureStance.weight(0) == 0 && PostureStance.weight(1) == 1, "weight ends");
        helper.succeed();
    }

    private static Cue hold(SheathSoundCue cue, int state, String id) {
        Cue heard = Cue.NONE;
        for (int tick = 0; tick < 4; tick++) {
            Cue next = cue.update(state, id);
            if (next != Cue.NONE) heard = next;
        }
        return heard;
    }

    @GameTest(template = "empty", batch = "posture")
    public static void soundsOnlyOnRealDrawAndSheathe(GameTestHelper helper) {
        var cue = new SheathSoundCue();
        check(helper, hold(cue, 2, "a") == Cue.NONE, "first sight");
        check(helper, hold(cue, 1, "a") == Cue.SHEATHE, "sheathe");
        check(helper, hold(cue, 2, "a") == Cue.DRAW, "draw");
        check(helper, hold(cue, 3, "a") == Cue.NONE, "hand swap");
        check(helper, hold(cue, 1, "b") == Cue.NONE, "identity change");
        check(helper, hold(cue, 0, "b") == Cue.NONE && hold(cue, 2, "b") == Cue.NONE, "losing or gaining");
        hold(cue, 1, "b");
        check(helper, cue.update(2, "b") == Cue.NONE && hold(cue, 1, "b") == Cue.NONE, "one tick flicker");
        helper.succeed();
    }
}
