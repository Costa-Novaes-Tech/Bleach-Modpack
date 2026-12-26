package com.bleachmod.gametest;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.JinzenService;
import com.bleachmod.common.technique.JinzenService.Outcome;
import com.bleachmod.common.technique.JinzenService.StartResult;
import com.bleachmod.common.technique.JinzenSession;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Random;
import java.util.UUID;

/** Phase 1.4 g2: Jinzen meditation, its start conditions, cancels and the first-entry focus test. Driven with fake ticks. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class JinzenGameTests {
    private static final long T0 = 5000L;

    /** A Shinigami with PREP-01 done, the Asauchi in hand, standing still on the ground. */
    private static FakePlayer ready(GameTestHelper h, boolean prep, boolean asauchi) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "JinzenQA"));
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3, 2.5)));
        p.setOldPosAndRot();
        p.setOnGround(true);
        data(p).initializeShinigami();
        if (prep) data(p).getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        if (asauchi) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        return p;
    }

    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }

    private static StartResult start(FakePlayer p, long now) { return JinzenService.start(p, data(p), now, new Random(7)); }

    /** Runs the whole test at one tick per step; clicks on every noise (or none when {@code answer} is false). Returns the last outcome. */
    private static Outcome play(FakePlayer p, long start, boolean answer, int skipNoise) {
        JinzenSession session = JinzenService.session(p);
        int[] noises = new int[session.noiseCount()];
        for (int i = 0; i < noises.length; i++) noises[i] = session.noiseTick(i);
        Outcome last = Outcome.RUNNING;
        for (int t = 0; t <= session.duration() + 2 && last == Outcome.RUNNING; t++) {
            long now = start + t;
            last = JinzenService.tick(p, data(p), now);
            if (last != Outcome.RUNNING) break;
            for (int i = 0; i < noises.length; i++)
                if (answer && i != skipNoise && t == noises[i] + 3) last = JinzenService.respond(p, data(p), now);
        }
        return last;
    }

    @GameTest(template = "empty")
    public static void doesNotStartWithoutThePrepQuest(GameTestHelper h) {
        var p = ready(h, false, true);
        h.assertTrue(start(p, T0) == StartResult.NOT_OPEN && !JinzenService.active(p), "Meditation started before PREP-01");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void doesNotStartWithoutTheAsauchiInTheMainHand(GameTestHelper h) {
        var p = ready(h, true, false);
        h.assertTrue(start(p, T0) == StartResult.NO_ASAUCHI && !JinzenService.active(p), "Meditation started with an empty hand");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        h.assertTrue(start(p, T0) == StartResult.NO_ASAUCHI, "Meditation started with the Asauchi only in the off hand");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        h.assertTrue(start(p, T0) == StartResult.STARTED && JinzenService.active(p), "Meditation refused with the Asauchi in hand");
        JinzenService.forget(p);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void doesNotStartInTheAirOrWhileMoving(GameTestHelper h) {
        var p = ready(h, true, true);
        p.setOnGround(false);
        h.assertTrue(start(p, T0) == StartResult.NOT_GROUNDED, "Meditation started in the air");
        p.setOnGround(true);
        p.setPos(p.getX() + 0.5, p.getY(), p.getZ());
        h.assertTrue(start(p, T0) == StartResult.MOVING, "Meditation started while moving");
        h.assertTrue(!JinzenService.active(p), "A refused start left a session");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void movementCancelsTheMeditation(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        h.assertTrue(JinzenService.tick(p, data(p), T0 + 5) == Outcome.RUNNING, "Standing still cancelled");
        p.setPos(p.getX() + 0.2, p.getY(), p.getZ());
        h.assertTrue(JinzenService.tick(p, data(p), T0 + 6) == Outcome.RUNNING, "A tiny shift under the threshold cancelled");
        p.setPos(p.getX() + 1.0, p.getY(), p.getZ());
        h.assertTrue(JinzenService.tick(p, data(p), T0 + 7) == Outcome.CANCELLED && !JinzenService.active(p), "Moving did not cancel");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void damageCancelsAndBlocksARestartForAShortGrace(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        JinzenService.onDamage(p, T0 + 10);
        h.assertTrue(!JinzenService.active(p), "Damage did not cancel");
        h.assertTrue(start(p, T0 + 20) == StartResult.RECENT_DAMAGE, "Restart allowed right after damage");
        h.assertTrue(start(p, T0 + 10 + JinzenSession.DAMAGE_GRACE_TICKS) == StartResult.STARTED, "Restart refused after the grace");
        JinzenService.forget(p);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void changingTheMainHandItemCancels(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(JinzenService.tick(p, data(p), T0 + 3) == Outcome.CANCELLED && !JinzenService.active(p), "Item change did not cancel");
        h.assertTrue(JinzenService.stop(p) == Outcome.NONE, "Stop with no session reported an outcome");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void releasingTheKeyCancelsWithoutPenalty(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        h.assertTrue(JinzenService.stop(p) == Outcome.CANCELLED && !JinzenService.active(p), "Release did not cancel");
        h.assertTrue(start(p, T0 + 1) == StartResult.STARTED, "Restart right after a release was refused");
        JinzenService.forget(p);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theFirstEntryRequiresTheFocusTest(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(!data(p).getCharacter().isInnerWorldAwakened(), "Awakened before the test");
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        JinzenSession s = JinzenService.session(p);
        h.assertTrue(s.focusTest() && s.duration() == JinzenSession.TEST_TICKS && s.noiseCount() == JinzenSession.NOISE_COUNT, "First entry is not the focus test");
        // Holding for the short time of a plain meditation is not enough: the test is still running.
        for (int t = 0; t <= JinzenSession.HOLD_TICKS; t++) {
            if (t > s.noiseTick(0) - 1) break;
            h.assertTrue(JinzenService.tick(p, data(p), T0 + t) == Outcome.RUNNING, "Test ended before the first noise");
        }
        h.assertTrue(!data(p).getCharacter().isInnerWorldAwakened(), "Awakened without answering any noise");
        JinzenService.forget(p);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void answeringAllThreeWindowsAwakensTheInnerWorld(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        Outcome out = play(p, T0, true, -1);
        h.assertTrue(out == Outcome.AWAKENED, "Test not passed: " + out);
        h.assertTrue(data(p).getCharacter().isInnerWorldAwakened() && !JinzenService.active(p), "Flag not set or session left over");
        h.assertTrue(!data(p).getCharacter().isFirstZanpakutoChosen() && FirstZanpakutoChoice.isPending(data(p)), "Passing the test chose for the player");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void missingAWindowBreaksTheConcentrationAndAllowsAnImmediateRetry(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        Outcome out = play(p, T0, true, 1);
        h.assertTrue(out == Outcome.BROKEN && !JinzenService.active(p), "A missed window did not break: " + out);
        h.assertTrue(!data(p).getCharacter().isInnerWorldAwakened(), "Flag set after failing");
        h.assertTrue(start(p, T0 + 500) == StartResult.STARTED, "No immediate retry after failing");
        JinzenService.forget(p);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aClickOutsideAWindowFails(GameTestHelper h) {
        var p = ready(h, true, true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        JinzenSession s = JinzenService.session(p);
        long early = T0 + Math.max(0, s.noiseTick(0) - 5);
        h.assertTrue(JinzenService.respond(p, data(p), early) == Outcome.BROKEN, "A click before the first noise did not fail");
        h.assertTrue(!data(p).getCharacter().isInnerWorldAwakened() && !JinzenService.active(p), "Flag set or session alive after a stray click");
        // A late click, after the window and its latency slack, also fails.
        h.assertTrue(start(p, T0 + 1000) == StartResult.STARTED, "Restart refused");
        JinzenSession s2 = JinzenService.session(p);
        long late = T0 + 1000 + s2.noiseTick(0) + JinzenSession.WINDOW_TICKS + JinzenSession.LATENCY_SLACK_TICKS + 1;
        h.assertTrue(JinzenService.respond(p, data(p), late) == Outcome.BROKEN, "A late click did not fail");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sessionNoisesAreSpacedAndInsideTheLoudPart(GameTestHelper h) {
        for (int seed = 0; seed < 300; seed++) {
            JinzenSession s = new JinzenSession(true, 0, new Random(seed));
            int prevEnd = -1;
            for (int i = 0; i < s.noiseCount(); i++) {
                int t = s.noiseTick(i);
                int end = t + JinzenSession.WINDOW_TICKS + JinzenSession.LATENCY_SLACK_TICKS;
                h.assertTrue(t >= JinzenSession.QUIET_TICKS && end <= s.duration() - JinzenSession.QUIET_TICKS + JinzenSession.WINDOW_TICKS, "Noise out of bounds, seed " + seed);
                h.assertTrue(t > prevEnd, "Windows overlap, seed " + seed);
                prevEnd = end;
            }
            JinzenSession plain = new JinzenSession(false, 0, new Random(seed));
            h.assertTrue(plain.noiseCount() == 0 && plain.duration() == JinzenSession.HOLD_TICKS, "Plain meditation has noises");
        }
        JinzenSession s = new JinzenSession(false, 100, new Random(1));
        h.assertTrue(s.tick(150) == JinzenSession.State.RUNNING && Math.abs(s.progress(150) - 0.5F) < 0.001F, "Progress is not linear");
        h.assertTrue(s.respond(120) == JinzenSession.State.RUNNING, "A click broke a plain meditation");
        h.assertTrue(s.tick(100 + JinzenSession.HOLD_TICKS) == JinzenSession.State.PASSED, "Plain meditation did not pass at the hold time");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theAwakenedFlagSurvivesSaveAndLoad(GameTestHelper h) {
        PlayerData d = new PlayerData();
        d.initializeShinigami();
        h.assertTrue(!d.getCharacter().isInnerWorldAwakened(), "Fresh character already awakened");
        d.getCharacter().setInnerWorldAwakened(true);
        CompoundTag tag = d.save();
        h.assertTrue(tag.getCompound("character").getBoolean("innerWorldAwakened"), "Flag not written");
        PlayerData loaded = new PlayerData();
        loaded.load(tag);
        h.assertTrue(loaded.getCharacter().isInnerWorldAwakened() && !loaded.getCharacter().isFirstZanpakutoChosen(), "Flag lost on load");
        PlayerData chosen = new PlayerData();
        chosen.initializeShinigami();
        chosen.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        FirstZanpakutoChoice.choose(chosen, CharacterData.BENIHIME);
        h.assertTrue(chosen.getCharacter().isInnerWorldAwakened(), "Choosing did not imply awakened");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aDevBoundSchema11SaveSkipsTheTest(GameTestHelper h) {
        PlayerData old = new PlayerData();
        old.initializeShinigami();
        old.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        old.getCharacter().bindZanpakuto(CharacterData.SENBONZAKURA);
        CompoundTag tag = old.save();
        tag.putInt("schemaVersion", 11);
        CompoundTag character = tag.getCompound("character");
        character.remove("firstZanpakutoChosen"); character.remove("asauchiReleaseLegacy"); character.remove("innerWorldAwakened");
        PlayerData loaded = new PlayerData();
        loaded.load(tag);
        h.assertTrue(loaded.getCharacter().isFirstZanpakutoChosen() && loaded.getCharacter().isInnerWorldAwakened(), "Dev-bound save still needs the test");
        // A plain Asauchi save of the same schema keeps the test.
        PlayerData plain = new PlayerData();
        plain.initializeShinigami();
        CompoundTag plainTag = plain.save();
        plainTag.putInt("schemaVersion", 11);
        plainTag.getCompound("character").remove("innerWorldAwakened");
        PlayerData plainLoaded = new PlayerData();
        plainLoaded.load(plainTag);
        h.assertTrue(!plainLoaded.getCharacter().isInnerWorldAwakened(), "Asauchi save skipped the test");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aLaterEntryOpensTheChoiceWithoutTheTest(GameTestHelper h) {
        var p = ready(h, true, true);
        data(p).getCharacter().setInnerWorldAwakened(true);
        h.assertTrue(start(p, T0) == StartResult.STARTED, "Start refused");
        JinzenSession s = JinzenService.session(p);
        h.assertTrue(!s.focusTest() && s.duration() == JinzenSession.HOLD_TICKS && s.noiseCount() == 0, "Later entry carries the test");
        Outcome last = Outcome.RUNNING;
        for (int t = 0; t <= JinzenSession.HOLD_TICKS && last == Outcome.RUNNING; t++) last = JinzenService.tick(p, data(p), T0 + t);
        h.assertTrue(last == Outcome.OPENED && !JinzenService.active(p), "Later entry did not open the choice: " + last);
        h.assertTrue(FirstZanpakutoChoice.isPending(data(p)), "Opening the screen changed the choice state");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void afterTheChoiceMeditatingOnlyShowsANeutralMessage(GameTestHelper h) {
        var p = ready(h, true, true);
        FirstZanpakutoChoice.choose(data(p), CharacterData.SENBONZAKURA);
        h.assertTrue(start(p, T0) == StartResult.NEUTRAL && !JinzenService.active(p), "Meditation after the choice opened a session");
        h.succeed();
    }
}
