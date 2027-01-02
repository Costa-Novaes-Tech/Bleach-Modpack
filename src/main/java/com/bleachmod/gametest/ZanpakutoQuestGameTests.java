package com.bleachmod.gametest;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.ShikaiTrial;
import com.bleachmod.common.technique.TechniqueService;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.dialogue.ConversationService;
import com.bleachmod.server.events.ZanpakutoQuestEvents;
import com.bleachmod.server.world.InnerWorldService;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * B4, missions 1 and 2. Fake players cannot be hurt or click, so blows, deaths and lines are driven through the services
 * and the Forge hooks. The right click on the spirit, the chat on screen and the journal are only seen on a real client.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class ZanpakutoQuestGameTests {
    private static final String SENBON = CharacterData.SENBONZAKURA, BENI = CharacterData.BENIHIME;

    private static final class Fighter extends FakePlayer {
        Fighter(ServerLevel level) { super(level, new GameProfile(UUID.randomUUID(), "BondQA")); }

        PlayerData data() { return PlayerCapability.get(this).orElseThrow(() -> new IllegalStateException("Missing capability")); }

        void relocate(ServerLevel level, Vec3 at) { setLevel(level); setPos(at); }
    }

    private static Fighter fighter(GameTestHelper h, String identity) {
        var p = new Fighter(h.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        p.data().initializeShinigami();
        p.data().getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        h.assertTrue(FirstZanpakutoChoice.choose(p.data(), identity) == FirstZanpakutoChoice.Result.OK, "Choice refused");
        p.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(FirstZanpakutoChoice.sword(FirstZanpakutoChoice.option(identity).orElseThrow())));
        return p;
    }

    /** Voice heard and sealed Mastery 20: the bond mission is running. */
    private static Fighter bonding(GameTestHelper h, String identity) {
        var p = fighter(h, identity);
        p.data().getCharacter().setZanpakutoMastery(identity, "sealed", 20);
        p.data().getPlayerQuestData().completeQuest(ZanpakutoQuestline.voiceKey(identity));
        h.assertTrue(ZanpakutoQuestline.bondKey(identity).equals(ZanpakutoQuestline.ensure(p.data())), "Bond not accepted");
        BondFights.forget(p);
        return p;
    }

    private static int wins(Fighter p, String identity) {
        var progress = p.data().getPlayerQuestData().getProgress(ZanpakutoQuestline.bondKey(identity));
        return progress == null ? 0 : progress.getObjectiveProgress(0);
    }

    private static HollowEntity hollow(GameTestHelper h) {
        HollowEntity hollow = ModEntities.HOLLOW.get().create(h.getLevel());
        hollow.setPos(h.absoluteVec(new Vec3(3.5, 2, 2.5)));
        hollow.setNoAi(true);
        return hollow;
    }

    private static void kill(Fighter p, HollowEntity hollow, long now) {
        BondFights.died(p, p.data(), hollow, p, now);
    }

    /** One clean fight against one Hollow. */
    private static void cleanFight(GameTestHelper h, Fighter p, long now) {
        var foe = hollow(h);
        BondFights.struck(p, p.data(), foe, now);
        kill(p, foe, now + 5);
    }

    // ---- the missions themselves ----

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void bothSwordsHaveTwoMissionsWithoutPayOrNpc(GameTestHelper h) {
        for (String identity : List.of(SENBON, BENI)) {
            var voice = QuestRegistry.getQuest(ZanpakutoQuestline.voiceKey(identity));
            var bond = QuestRegistry.getQuest(ZanpakutoQuestline.bondKey(identity));
            h.assertTrue(voice != null && bond != null, "Missing mission of " + identity);
            h.assertTrue(voice.getRewards().isEmpty() && bond.getRewards().isEmpty() && voice.getQuestGiver().isBlank()
                    && bond.getQuestGiver().isBlank() && bond.getObjectives().get(0).getRequired() == 3, "Wrong mission of " + identity);
            h.assertTrue(FirstZanpakutoChoice.isStubQuest(bond.getQuestKey()), "The bond mission is offered to anybody");
            var data = new PlayerData();
            data.initializeShinigami();
            h.assertTrue(!QuestAvailabilityChecker.isAvailable(data, bond.getQuestKey())
                    && !QuestAvailabilityChecker.isVisible(data, bond), "Visible before being accepted");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void anAcceptedEmptyMissionFromAnOldSaveStillPlays(GameTestHelper h) {
        var p = fighter(h, SENBON);
        p.data().getCharacter().unlockForm("shikai");
        p.data().getCharacter().purchaseForm("shikai");
        var old = p.data().save();
        old.putInt("schemaVersion", 14);
        var loaded = new PlayerData();
        loaded.load(old);
        String key = ZanpakutoQuestline.voiceKey(SENBON);
        loaded.getPlayerQuestData().bindDefinitions();
        h.assertTrue(loaded.getPlayerQuestData().isAccepted(key)
                && loaded.getPlayerQuestData().getProgress(key).matchesDefinition(QuestRegistry.getQuest(key)), "Old attempt no longer matches");
        h.assertTrue(ZanpakutoQuestline.ensure(loaded) == null, "A second mission was accepted before the voice");
        loaded.getPlayerQuestData().completeQuest(key);
        h.assertTrue(ZanpakutoQuestline.bondKey(SENBON).equals(ZanpakutoQuestline.ensure(loaded))
                && ZanpakutoQuestline.ensure(loaded) == null && loaded.getCharacter().isFormPurchased("shikai"),
                "A Shikai owner cannot play, or lost it");
        h.assertTrue(!loaded.getPlayerQuestData().hasDifficultyLockingQuest()
                || loaded.getPlayerQuestData().isAccepted("shinigami_substitute:9"), "The questline froze the difficulty");
        var other = new PlayerData();
        other.initializeShinigami();
        h.assertTrue(ZanpakutoQuestline.ensure(other) == null, "Accepted without a chosen sword");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void theJournalSaysInPreparationUntilTheQuestlineIsOn(GameTestHelper h) {
        var quest = QuestRegistry.getQuest(ZanpakutoQuestline.voiceKey(BENI));
        h.assertTrue(StoryQuestService.pendingReason(quest) != null, "Missions look playable with the list empty");
        try {
            ShikaiTrial.useForTest(Set.of(BENI));
            h.assertTrue(StoryQuestService.pendingReason(quest) == null
                    && StoryQuestService.pendingReason(QuestRegistry.getQuest(ZanpakutoQuestline.voiceKey(SENBON))) != null,
                    "The switch does not follow the sword");
        } finally {
            ShikaiTrial.useForTest(null);
        }
        h.assertTrue(QuestTimeline.where(quest, QuestStatus.ACCEPTED, null, null).nameKey().endsWith("where.inner_world")
                && QuestTimeline.where(QuestRegistry.getQuest(ZanpakutoQuestline.bondKey(BENI)), QuestStatus.ACCEPTED, null, null)
                .nameKey().endsWith("where.hollows"), "The journal points at an NPC");
        h.succeed();
    }

    // ---- mission 1 ----

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void theSpiritWaitsInsideAndTheVoiceEndsWithoutTheName(GameTestHelper h) {
        var floor = new ArrayList<BlockPos>();
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) floor.add(h.absolutePos(new BlockPos(x, 1, z)));
        GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        InnerWorldService.useForTest((player, level, at, yaw) -> ((Fighter) player).relocate(level, at));
        try {
            var p = fighter(h, BENI);
            p.data().getCharacter().setZanpakutoMastery(BENI, "sealed", 4);
            h.assertTrue(InnerWorldService.enter(p, p.data(), BENI) == InnerWorldService.Block.OK, "Did not enter");
            ZanpakutoQuestEvents.attend(p, p.data());
            var spirit = ZanpakutoQuestEvents.spirit(p);
            h.assertTrue(spirit != null && spirit.isBenihime() && spirit.level() == p.level()
                    && spirit.distanceTo(p) > 1.5 && spirit.distanceTo(p) < 9, "No spirit in front of the visitor");
            ZanpakutoQuestEvents.attend(p, p.data());
            h.assertTrue(ZanpakutoQuestEvents.spirit(p) == spirit, "A second spirit was made");
            String voice = ZanpakutoQuestline.voiceKey(BENI);
            for (int line = 1; line < ZanpakutoQuestEvents.VOICE_LINES; line++) {
                long now = 1000 + line * 20L;
                h.assertTrue(ZanpakutoQuestEvents.speak(p, p.data(), BENI, now), "Silent at line " + line);
                ZanpakutoQuestEvents.speak(p, p.data(), BENI, now + 2); // A double click skips nothing.
                h.assertTrue(p.data().getPlayerQuestData().isAccepted(voice), "Heard too early, at line " + line);
            }
            ZanpakutoQuestEvents.speak(p, p.data(), BENI, 2000);
            h.assertTrue(p.data().getPlayerQuestData().isCompleted(voice)
                    && p.data().getPlayerQuestData().isAccepted(ZanpakutoQuestline.bondKey(BENI)), "The voice did not lead to the bond");
            h.assertTrue(!p.data().getCharacter().isFormDiscovered("shikai"), "Talking discovered the Shikai");
            h.assertTrue(ZanpakutoQuestEvents.speak(p, p.data(), BENI, 2100) && wins(p, BENI) == 0, "Talking again broke something");
            InnerWorldService.leave(p, p.data());
            ZanpakutoQuestEvents.attend(p, p.data());
            h.assertTrue(ZanpakutoQuestEvents.spirit(p) == null && spirit.isRemoved(), "The spirit stayed behind");
        } finally {
            InnerWorldService.useForTest(null);
        }
        h.succeed();
    }

    /** Inside, with the spirit in front, about to hear its first line. */
    private static Fighter visitor(GameTestHelper h, String identity) {
        var floor = new ArrayList<BlockPos>();
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) floor.add(h.absolutePos(new BlockPos(x, 1, z)));
        GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        var p = fighter(h, identity);
        h.assertTrue(InnerWorldService.enter(p, p.data(), identity) == InnerWorldService.Block.OK, "Did not enter");
        ZanpakutoQuestEvents.attend(p, p.data());
        h.assertTrue(ZanpakutoQuestEvents.spirit(p) != null, "No spirit");
        return p;
    }

    private static boolean goOn(Fighter p) { return ConversationService.answer(p, ConversationService.waiting(p), ConversationService.CONTINUE); }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void bothRepliesLeadToTheEndOfTheVoice(GameTestHelper h) {
        InnerWorldService.useForTest((player, level, at, yaw) -> ((Fighter) player).relocate(level, at));
        try {
            for (String identity : new String[] {SENBON, BENI}) for (int reply = 0; reply < 2; reply++) {
                var p = visitor(h, identity);
                String voice = ZanpakutoQuestline.voiceKey(identity), who = identity + ", reply " + reply;
                ZanpakutoQuestEvents.speak(p, p.data(), identity, 1000);
                h.assertTrue(goOn(p) && goOn(p) && goOn(p), "The first lines stopped: " + who);
                h.assertTrue(!goOn(p), "The question was skipped: " + who);
                h.assertTrue(!ConversationService.answer(p, ConversationService.waiting(p), 2), "A reply that was not offered: " + who);
                h.assertTrue(ConversationService.answer(p, ConversationService.waiting(p), reply), "The reply was refused: " + who);
                if (reply == 1) h.assertTrue(p.data().getPlayerQuestData().isAccepted(voice) && goOn(p), "Asking the name led nowhere: " + who);
                h.assertTrue(p.data().getPlayerQuestData().isCompleted(voice) && ConversationService.waiting(p) == 0, "The voice did not end: " + who);
                InnerWorldService.leave(p, p.data());
                ZanpakutoQuestEvents.attend(p, p.data());
            }
        } finally {
            InnerWorldService.useForTest(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void aLineIsAnsweredOnceAndOnlyNearItsSpeaker(GameTestHelper h) {
        InnerWorldService.useForTest((player, level, at, yaw) -> ((Fighter) player).relocate(level, at));
        try {
            var p = visitor(h, SENBON);
            h.assertTrue(!goOn(p), "Answered before anybody spoke");
            ZanpakutoQuestEvents.speak(p, p.data(), SENBON, 1000);
            int first = ConversationService.waiting(p);
            h.assertTrue(!ConversationService.answer(p, first + 1, ConversationService.CONTINUE)
                    && !ConversationService.answer(p, first, 0) && ConversationService.waiting(p) == first, "A wrong answer was taken");
            h.assertTrue(goOn(p) && !ConversationService.answer(p, first, ConversationService.CONTINUE), "The same line was answered twice");
            p.setPos(p.position().add(ConversationService.REACH + 6, 0, 0));
            h.assertTrue(!goOn(p) && ConversationService.waiting(p) == 0, "Heard from too far");
            // Whoever walked away speaks to the spirit again and hears what comes next.
            p.setPos(ZanpakutoQuestEvents.spirit(p).position().add(2, 0, 0));
            h.assertTrue(ZanpakutoQuestEvents.speak(p, p.data(), SENBON, 1100) && goOn(p), "Could not take the conversation up again");
            InnerWorldService.leave(p, p.data());
            ZanpakutoQuestEvents.attend(p, p.data());
            h.assertTrue(ConversationService.waiting(p) == 0 && !p.data().getPlayerQuestData().isCompleted(ZanpakutoQuestline.voiceKey(SENBON)),
                    "Leaving kept the conversation or finished the mission");
        } finally {
            InnerWorldService.useForTest(null);
        }
        h.succeed();
    }

    // ---- mission 2 ----

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void threeUntouchedFightsCompleteSenbonzakura(GameTestHelper h) {
        var p = bonding(h, SENBON);
        String key = ZanpakutoQuestline.bondKey(SENBON);
        cleanFight(h, p, 100);
        cleanFight(h, p, 200);
        h.assertTrue(wins(p, SENBON) == 2, "Fights not counted");
        var foe = hollow(h);
        BondFights.struck(p, p.data(), foe, 300);
        BondFights.hurt(p, p.data(), foe, 301);
        kill(p, foe, 302);
        h.assertTrue(wins(p, SENBON) == 2 && p.data().getPlayerQuestData().isAccepted(key), "A lost fight counted or erased others");
        var zombieFight = hollow(h);
        BondFights.struck(p, p.data(), zombieFight, 400);
        Zombie zombie = EntityType.ZOMBIE.create(h.getLevel());
        BondFights.hurt(p, p.data(), zombie, 401);
        kill(p, zombieFight, 402);
        h.assertTrue(wins(p, SENBON) == 2, "A blow from another enemy did not break the fight");
        var ambush = hollow(h);
        BondFights.hurt(p, p.data(), ambush, 500);
        BondFights.struck(p, p.data(), ambush, 501);
        kill(p, ambush, 502);
        h.assertTrue(wins(p, SENBON) == 2, "An ambush that took health counted");
        var poisoned = hollow(h);
        BondFights.struck(p, p.data(), poisoned, 600);
        BondFights.hurt(p, p.data(), null, 601); // Poison, fire and falls have no attacker.
        kill(p, poisoned, 602);
        h.assertTrue(wins(p, SENBON) == 3 && p.data().getPlayerQuestData().isCompleted(key), "Poison broke the fight, or no completion");
        h.assertTrue(!p.data().getCharacter().isFormDiscovered("shikai"), "The bond discovered the Shikai");
        cleanFight(h, p, 700);
        h.assertTrue(wins(p, SENBON) == 3, "Counted after completion");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void severalHollowsTogetherAreOneFight(GameTestHelper h) {
        var p = bonding(h, SENBON);
        var first = hollow(h);
        var second = hollow(h);
        BondFights.struck(p, p.data(), first, 100);
        BondFights.struck(p, p.data(), second, 110);
        kill(p, first, 120);
        h.assertTrue(wins(p, SENBON) == 0 && BondFights.fighting(p), "Closed with a Hollow still standing");
        BondFights.died(p, p.data(), second, null, 130); // The last one dies of something else.
        h.assertTrue(wins(p, SENBON) == 1 && !BondFights.fighting(p), "A group did not count as one fight");

        var stolen = hollow(h);
        BondFights.struck(p, p.data(), stolen, 200);
        BondFights.died(p, p.data(), stolen, null, 201);
        h.assertTrue(wins(p, SENBON) == 1 && !BondFights.fighting(p), "A fight without a kill counted");

        var hunter = hollow(h);
        h.getLevel().addFreshEntity(hunter);
        try {
            GameTestStage.await(h.getLevel(), List.of(new net.minecraft.world.level.ChunkPos(hunter.blockPosition())));
            var prey = hollow(h);
            BondFights.struck(p, p.data(), prey, 300);
            hunter.setTarget(p);
            kill(p, prey, 310);
            h.assertTrue(wins(p, SENBON) == 1 && BondFights.fighting(p), "Closed with another Hollow hunting");
            hunter.setTarget(null);
            BondFights.tick(p, p.data(), 320);
            h.assertTrue(wins(p, SENBON) == 2, "Not closed once the hunter gave up");
        } finally {
            hunter.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void anAbandonedFightCountsNothingAndLosesNothing(GameTestHelper h) {
        var p = bonding(h, SENBON);
        cleanFight(h, p, 10);
        var sword = p.getMainHandItem().copy();

        var idle = hollow(h);
        BondFights.struck(p, p.data(), idle, 100);
        BondFights.tick(p, p.data(), 100 + BondFights.IDLE_TICKS - 1);
        h.assertTrue(BondFights.fighting(p), "Abandoned too soon");
        BondFights.tick(p, p.data(), 100 + BondFights.IDLE_TICKS);
        kill(p, idle, 500);
        h.assertTrue(!BondFights.fighting(p) && wins(p, SENBON) == 1, "An idle fight stayed open");

        var released = hollow(h);
        BondFights.struck(p, p.data(), released, 600);
        p.data().getCharacter().unlockForm("shikai");
        p.data().getCharacter().setActiveForm("zanpakuto", "shikai");
        BondFights.tick(p, p.data(), 601);
        h.assertTrue(!BondFights.fighting(p), "A released fight stayed open");
        p.data().getCharacter().setActiveForm("zanpakuto", "sealed");

        var stick = hollow(h);
        BondFights.struck(p, p.data(), stick, 700);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        BondFights.struck(p, p.data(), stick, 701);
        h.assertTrue(!BondFights.fighting(p), "Another weapon kept the fight");
        BondFights.struck(p, p.data(), stick, 702);
        h.assertTrue(!BondFights.fighting(p), "Another weapon opened a fight");
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);

        var died = hollow(h);
        BondFights.struck(p, p.data(), died, 800);
        ForgeHooks.onLivingDeath(p, p.damageSources().generic());
        h.assertTrue(!BondFights.fighting(p), "Death kept the fight");
        BondFights.struck(p, p.data(), died, 900);
        BondFights.forget(p); // Logout.
        kill(p, died, 901);
        p.setGameMode(GameType.CREATIVE);
        cleanFight(h, p, 1000);
        p.setGameMode(GameType.SURVIVAL);
        p.data().getCharacter().setZanpakutoMastery(SENBON, "sealed", 19);
        cleanFight(h, p, 1100);
        h.assertTrue(wins(p, SENBON) == 1, "Something abandoned, creative or below Mastery 20 counted");
        var plain = fighter(h, SENBON);
        plain.data().getCharacter().setZanpakutoMastery(SENBON, "sealed", 20);
        cleanFight(h, plain, 1200);
        h.assertTrue(!BondFights.fighting(plain) && wins(plain, SENBON) == 0, "Counted without the mission");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void benihimeAsksForTwoDifferentSealedTechniques(GameTestHelper h) {
        var p = bonding(h, BENI);
        var one = hollow(h);
        BondFights.struck(p, p.data(), one, 1000);
        BondFights.used(p, p.data(), 1, 1001);
        BondFights.used(p, p.data(), 1, 1002);
        BondFights.hurt(p, p.data(), one, 1003); // Being hit does not matter to Benihime.
        kill(p, one, 1004);
        h.assertTrue(wins(p, BENI) == 0, "One technique twice counted");

        var two = hollow(h);
        BondFights.struck(p, p.data(), two, 2000);
        BondFights.used(p, p.data(), 1, 2001);
        BondFights.used(p, p.data(), 2, 2002);
        BondFights.hurt(p, p.data(), two, 2003);
        kill(p, two, 2004);
        h.assertTrue(wins(p, BENI) == 1, "Two techniques did not count");

        // A technique just before the first blow belongs to the fight; an old one does not.
        BondFights.used(p, p.data(), 1, 3000);
        BondFights.used(p, p.data(), 2, 3000 + 300);
        var opening = hollow(h);
        BondFights.struck(p, p.data(), opening, 3000 + 300 + 20);
        kill(p, opening, 3400);
        h.assertTrue(wins(p, BENI) == 1, "An old technique counted");
        BondFights.used(p, p.data(), 1, 4000);
        BondFights.used(p, p.data(), 2, 4010);
        var ready = hollow(h);
        BondFights.struck(p, p.data(), ready, 4020);
        kill(p, ready, 4030);
        h.assertTrue(wins(p, BENI) == 2, "Techniques that opened the fight did not count");
        h.succeed();
    }

    /** The real events and the real technique call feed the count. */
    @GameTest(template = "empty", batch = "zanpakuto_quest")
    public static void forgeEventsAndTechniquesFeedTheBond(GameTestHelper h) {
        var p = bonding(h, BENI);
        p.data().getCharacter().grantOwnedKit();
        p.data().getCharacter().setZanpakutoMastery(BENI, "sealed", 100);
        p.data().getResources().fillReiatsu();
        p.data().getResources().fillStamina();
        p.setOnGround(true);
        TechniqueService.executeSlot(p, p.data(), 1);
        BondFights.used(p, p.data(), 2, p.server.overworld().getGameTime());
        var foe = hollow(h);
        ForgeHooks.onLivingDamage(foe, p.damageSources().playerAttack(p), 4);
        h.assertTrue(BondFights.fighting(p), "A blow did not open the fight");
        h.getLevel().addFreshEntity(foe);
        ForgeHooks.onLivingDeath(foe, p.damageSources().playerAttack(p));
        // The death hook looks for players in the level; a fake player is not listed there.
        BondFights.died(p, p.data(), foe, p, p.server.overworld().getGameTime());
        foe.discard();
        h.assertTrue(wins(p, BENI) == 1, "The real technique call was not counted: " + wins(p, BENI));
        h.succeed();
    }
}
