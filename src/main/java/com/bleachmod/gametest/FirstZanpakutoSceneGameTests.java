package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.JinzenService;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import com.bleachmod.common.visual.FirstZanpakutoTimeline.Phase;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Random;
import java.util.UUID;

/** The scene before the first Zanpakuto choice: its timeline, and that interrupting it never costs the choice. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class FirstZanpakutoSceneGameTests {
    @GameTest(template = "empty")
    public static void sceneTimelineFollowsTheApprovedTicks(GameTestHelper h) {
        float[] from = {0, 24, 44, 92, 124, 144};
        Phase[] phases = Phase.values();
        for (int i = 0; i < 5; i++) {
            h.assertTrue(FirstZanpakutoTimeline.phase(from[i], false) == phases[i], "Wrong phase at " + from[i]);
            h.assertTrue(FirstZanpakutoTimeline.phase(from[i + 1] - .1F, false) == phases[i], "Phase ended early before " + from[i + 1]);
        }
        h.assertTrue(FirstZanpakutoTimeline.phase(144, false) == Phase.DONE && FirstZanpakutoTimeline.length(false) == 144, "Scene is not 144 ticks");
        h.assertTrue(FirstZanpakutoTimeline.length(true) == 20 && FirstZanpakutoTimeline.phase(20, true) == Phase.DONE, "Reduced motion is not 20 ticks");
        h.assertTrue(FirstZanpakutoTimeline.darkness(0, false) == 0 && FirstZanpakutoTimeline.darkness(8, false) == 1, "World does not darken in 8 ticks");
        h.assertTrue(FirstZanpakutoTimeline.slit(24) == 0 && FirstZanpakutoTimeline.slit(44) == 1, "Slit does not open from 24 to 44");
        h.assertTrue(FirstZanpakutoTimeline.interruptAlpha(0) == 1 && FirstZanpakutoTimeline.interruptAlpha(4) == 0, "Interruption is not 4 ticks");
        h.assertTrue(!FirstZanpakutoTimeline.maySkip(false, true) && FirstZanpakutoTimeline.maySkip(true, true)
                && !FirstZanpakutoTimeline.maySkip(true, false), "Skip rule is wrong");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fallAndCardsMoveWithoutStopping(GameTestHelper h) {
        h.assertTrue(FirstZanpakutoTimeline.fall(44) == 0 && FirstZanpakutoTimeline.fall(68) == .5F && FirstZanpakutoTimeline.fall(92) == 1, "Fall is not 48 ticks");
        h.assertTrue(Math.abs(FirstZanpakutoTimeline.key(0, -28, -66, -94) + 28) < .001F
                && Math.abs(FirstZanpakutoTimeline.key(.5F, -28, -66, -94) + 66) < .001F
                && Math.abs(FirstZanpakutoTimeline.key(1, -28, -66, -94) + 94) < .001F, "Limb does not pass through the three poses");
        float before = FirstZanpakutoTimeline.key(0, 300, 392, 470);
        for (int tick = 45; tick <= 92; tick++) {
            float hips = FirstZanpakutoTimeline.key(FirstZanpakutoTimeline.fall(tick), 300, 392, 470);
            h.assertTrue(hips > before, "The body stopped or rose at tick " + tick);
            before = hips;
        }
        h.assertTrue(FirstZanpakutoTimeline.cardRise(124) == 0 && FirstZanpakutoTimeline.cardRise(144) == 1, "Cards do not finish rising");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void damageAfterPassingKeepsTheChoicePending(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "SceneQA"));
        p.setPos(h.absoluteVec(new Vec3(2.5, 3, 2.5)));
        p.setOldPosAndRot();
        p.setOnGround(true);
        PlayerData data = PlayerCapability.get(p).orElseThrow(IllegalStateException::new);
        data.initializeShinigami();
        data.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        data.getCharacter().setInnerWorldAwakened(true); // The plain meditation: no focus test.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        long start = 9000;
        h.assertTrue(JinzenService.start(p, data, start, new Random(3)) == JinzenService.StartResult.STARTED, "Start refused");
        var outcome = JinzenService.Outcome.RUNNING;
        for (int t = 0; t < 400 && outcome == JinzenService.Outcome.RUNNING; t++) outcome = JinzenService.tick(p, data, start + t);
        h.assertTrue(outcome == JinzenService.Outcome.OPENED, "Meditation did not open the choice: " + outcome);
        JinzenService.onDamage(p, start + 401); // What closes the scene on the client.
        h.assertTrue(FirstZanpakutoChoice.isPending(data), "The interruption consumed the choice");
        h.assertTrue(FirstZanpakutoChoice.openInnerWorld(p), "The choice cannot be opened again");
        JinzenService.forget(p);
        h.succeed();
    }
}
