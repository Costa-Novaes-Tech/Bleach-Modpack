package com.bleachmod.gametest;

import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.data.StatusData;
import com.bleachmod.common.progression.PathModel;
import com.bleachmod.common.progression.PathModel.PathEntry;
import com.bleachmod.common.progression.PathModel.Reason;
import com.bleachmod.common.progression.PathModel.State;
import com.bleachmod.common.progression.PriceTable;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.common.technique.TechniqueDefinitions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Phase 1.4 f: the path model behind the K screen (states, order, pending SP) and its purchase rules. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class PathModelGameTests {
    private static PlayerData shinigami(String identity) {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        data.getStatus().setHasCreatedCharacter(true);
        data.getCharacter().bindZanpakuto(identity);
        return data;
    }

    private static PathEntry entry(PlayerData d, String id) {
        PathEntry entry = PathModel.find(PathModel.build(d), id);
        if (entry == null) throw new AssertionError("Path has no entry " + id);
        return entry;
    }

    @GameTest(template = "empty")
    public static void bankaiBeforeItsEraIsLocked(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.SENBONZAKURA);
        d.getCharacter().unlockForm("shikai");
        d.getCharacter().unlockForm("bankai");
        d.getResources().addTrainingPoints(5000);
        ProgressionService.purchaseForm(d, "shikai");
        PathEntry bankai = entry(d, "zanpakuto:bankai");
        h.assertTrue(bankai.state() == State.LOCKED && bankai.reason() == Reason.ERA, "Bankai before the era was " + bankai.state());
        h.assertTrue(bankai.requiresEra() == 5 && bankai.requiresEra() == com.bleachmod.common.progression.BankaiEraGate.minEra(CharacterData.SENBONZAKURA),
                "Locked Bankai shows era " + bankai.requiresEra());
        h.assertTrue(!ProgressionService.purchaseForm(d, "bankai"), "Locked Bankai was bought");
        d.getCharacter().setPersonalEra(5);
        h.assertTrue(entry(d, "zanpakuto:bankai").state() == State.AVAILABLE, "Bankai stayed locked at era 5");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void unmetRequirementsAreListedWithTheirReason(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        PathEntry shikai = entry(d, "zanpakuto:shikai");
        h.assertTrue(shikai.state() == State.REQUIREMENT && shikai.reason() == Reason.NOT_DISCOVERED, "Undiscovered Shikai was " + shikai.state());
        h.assertTrue(entry(d, "zanpakuto:shikai:1").reason() == Reason.BUY_FORM_FIRST, "Shikai slot before the form");
        d.getCharacter().setPersonalEra(com.bleachmod.common.progression.BankaiEraGate.minEra(CharacterData.RYUJIN));
        d.getCharacter().unlockForm("bankai");
        h.assertTrue(entry(d, "zanpakuto:bankai").reason() == Reason.BUY_SHIKAI_FIRST, "Bankai before Shikai");

        int needed = TechniqueDefinitions.require(CharacterData.RYUJIN, "sealed", 2).mastery();
        d.getCharacter().setMastery("zanpakuto", "sealed", needed - 5);
        PathEntry slot = entry(d, "zanpakuto:sealed:2");
        h.assertTrue(slot.state() == State.REQUIREMENT && slot.reason() == Reason.MASTERY && slot.progress() == needed - 5 && slot.required() == needed,
                "Sealed slot 2 requirement was " + slot.progress() + "/" + slot.required());
        d.getCharacter().setMastery("zanpakuto", "sealed", needed);
        h.assertTrue(entry(d, "zanpakuto:sealed:2").state() == State.AVAILABLE, "Slot stayed closed with enough mastery");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void availableEntriesKnowIfTheyAreAffordable(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        d.getResources().addTrainingPoints(30);
        PathEntry slot = entry(d, "zanpakuto:sealed:1");
        h.assertTrue(slot.state() == State.AVAILABLE && slot.cost() == PriceTable.slot(CharacterData.RYUJIN, "sealed", 1), "Slot 1 not available at its price");
        h.assertTrue(!slot.affordable(), "30 SP reported as enough");
        h.assertTrue(!ProgressionService.purchaseSkill(d, slot.id()), "Purchase went through without SP");
        h.assertTrue(d.getResources().getTrainingPoints() == 30 && !d.getCharacter().isTechniquePurchased("sealed", 1), "SP or purchase changed after a refused buy");
        d.getResources().addTrainingPoints(100);
        h.assertTrue(entry(d, slot.id()).affordable(), "130 SP reported as not enough");
        // Every buyable offer of the service appears on the path as AVAILABLE with the same id and price.
        d.getCharacter().unlockForm("shikai");
        for (ProgressionService.Offer offer : ProgressionService.offers(d)) {
            PathEntry match = entry(d, offer.id());
            h.assertTrue(match.state() == State.AVAILABLE && match.cost() == offer.cost(), "Offer " + offer.id() + " missing on the path");
        }
        h.assertTrue(ProgressionService.purchaseSkill(d, slot.id()), "Purchase with enough SP refused");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void acquiredEntriesShowMastery(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        d.getResources().addTrainingPoints(500);
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(ProgressionService.purchaseForm(d, "shikai") && ProgressionService.purchaseTechnique(d, "sealed", 1), "Setup purchases failed");
        d.getCharacter().setMastery("zanpakuto", "shikai", 34);
        d.getCharacter().addTechniqueMastery("sealed", 1, 12);
        PathEntry form = entry(d, "zanpakuto:shikai");
        h.assertTrue(form.state() == State.ACQUIRED && form.progress() == 34, "Shikai acquired entry: " + form.state() + " m" + form.progress());
        PathEntry slot = entry(d, "zanpakuto:sealed:1");
        h.assertTrue(slot.state() == State.ACQUIRED && slot.progress() == 12, "Sealed slot 1 acquired entry: " + slot.state() + " m" + slot.progress());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void techniqueOfAnotherFormIsIncompatible(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        d.getResources().addTrainingPoints(1000);
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(ProgressionService.purchaseForm(d, "shikai"), "Shikai purchase failed");
        d.getCharacter().setMastery("zanpakuto", "shikai", 100);
        h.assertTrue(ProgressionService.purchaseTechnique(d, "shikai", 1), "Shikai slot 1 purchase failed");
        h.assertTrue(entry(d, "zanpakuto:shikai:1").state() == State.INCOMPATIBLE && entry(d, "zanpakuto:shikai:1").reason() == Reason.WRONG_FORM,
                "Shikai technique while sealed was " + entry(d, "zanpakuto:shikai:1").state());
        d.getCharacter().setActiveForm("zanpakuto", "shikai");
        h.assertTrue(entry(d, "zanpakuto:shikai:1").state() == State.ACQUIRED, "Shikai technique in Shikai was " + entry(d, "zanpakuto:shikai:1").state());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shunpoIsNeverBoughtOnTheScreen(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        d.getResources().addTrainingPoints(500);
        PathEntry shunpo = entry(d, "shunpo");
        h.assertTrue(shunpo.state() == State.REQUIREMENT && shunpo.reason() == Reason.DODGES && shunpo.required() == StatusData.SHUNPO_REQUIRED_DODGES
                && shunpo.cost() == ProgressionService.SHUNPO_COST, "Shunpo before the dodges: " + shunpo.state());
        for (int i = 0; i < StatusData.SHUNPO_REQUIRED_DODGES; i++) d.getStatus().recordValidDodge();
        h.assertTrue(entry(d, "shunpo").state() == State.REQUIREMENT && entry(d, "shunpo").progress() == StatusData.SHUNPO_REQUIRED_DODGES,
                "Shunpo became buyable here");
        h.assertTrue(ProgressionService.purchaseSkill(d, "shunpo"), "Shunpo purchase (NPC route) failed");
        PathEntry bought = entry(d, "shunpo");
        h.assertTrue(bought.state() == State.ACQUIRED && bought.progress() == 0, "Shunpo acquired entry: " + bought.state());
        d.getCharacter().setMastery("hoho", "shunpo", 7);
        h.assertTrue(entry(d, "shunpo").progress() == 7, "Shunpo mastery not shown");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void newCharacterSeesTheChoiceAndNoAsauchiRelease(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.ASAUCHI);
        d.getResources().addTrainingPoints(5000);
        d.getCharacter().setMastery("zanpakuto", "sealed", 100);
        d.getCharacter().setPersonalEra(9);
        // Before MAIN-SUB-PREP-01 the choice is a requirement and there is still no Asauchi release.
        h.assertTrue(PathModel.build(d).stream().map(PathEntry::id).toList().equals(List.of("first_zanpakuto", "shunpo")), "Asauchi path before PREP-01 was " + PathModel.build(d).stream().map(PathEntry::id).toList());
        h.assertTrue(entry(d, "first_zanpakuto").state() == State.REQUIREMENT && entry(d, "first_zanpakuto").reason() == Reason.QUEST, "Choice before PREP-01 was " + entry(d, "first_zanpakuto").state());
        d.getPlayerQuestData().completeQuest("shinigami_substitute:9");
        List<String> ids = PathModel.build(d).stream().map(PathEntry::id).toList();
        h.assertTrue(ids.equals(List.of("first_zanpakuto", "shunpo")), "Asauchi path was " + ids);
        h.assertTrue(entry(d, "first_zanpakuto").state() == State.AVAILABLE, "Choice after PREP-01 was " + entry(d, "first_zanpakuto").state());
        h.assertTrue(PathModel.find(PathModel.build(d), "zanpakuto:shikai") == null && PathModel.find(PathModel.build(d), "zanpakuto:bankai") == null, "New character sees an Asauchi release");
        h.assertTrue(com.bleachmod.common.technique.FirstZanpakutoChoice.choose(d, CharacterData.BENIHIME) == com.bleachmod.common.technique.FirstZanpakutoChoice.Result.OK, "Choice refused");
        PathEntry chosen = entry(d, "first_zanpakuto");
        h.assertTrue(chosen.state() == State.ACQUIRED && CharacterData.BENIHIME.equals(chosen.form()), "Chosen entry was " + chosen.state() + " " + chosen.form());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void legacySaveKeepsTheAsauchiRelease(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.ASAUCHI);
        d.getCharacter().setAsauchiReleaseLegacy(true);
        d.getResources().addTrainingPoints(5000);
        d.getCharacter().setMastery("zanpakuto", "sealed", 100);
        d.getCharacter().setPersonalEra(9);
        List<String> ids = PathModel.build(d).stream().map(PathEntry::id).toList();
        h.assertTrue(ids.equals(List.of("first_zanpakuto", "zanpakuto:shikai", "shunpo")), "Legacy Asauchi path was " + ids);
        h.assertTrue(entry(d, "zanpakuto:shikai").state() == State.REQUIREMENT, "Asauchi Shikai state " + entry(d, "zanpakuto:shikai").state());
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(entry(d, "zanpakuto:shikai").state() == State.AVAILABLE, "Discovered legacy Shikai was " + entry(d, "zanpakuto:shikai").state());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void pathFollowsSealedShikaiBankaiShunpoOrder(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        List<String> ids = PathModel.build(d).stream().map(PathEntry::id).toList();
        h.assertTrue(ids.equals(List.of("zanpakuto:sealed:1", "zanpakuto:sealed:2", "zanpakuto:sealed:3", "zanpakuto:sealed:4",
                "zanpakuto:shikai", "zanpakuto:shikai:1", "zanpakuto:shikai:2", "zanpakuto:shikai:3", "zanpakuto:shikai:4",
                "zanpakuto:bankai", "zanpakuto:bankai:1", "zanpakuto:bankai:2", "zanpakuto:bankai:3", "zanpakuto:bankai:4", "shunpo")),
                "Ryujin path order was " + ids);
        h.assertTrue(PathModel.build(new PlayerData()).isEmpty(), "Path listed for a character that was never created");
        PlayerData quincy = new PlayerData();
        quincy.getStatus().setHasCreatedCharacter(true);
        h.assertTrue(PathModel.build(quincy).isEmpty(), "Path listed for a non-Shinigami");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void pendingSpCountsOnlyUnclaimedFinishedQuests(GameTestHelper h) {
        PlayerData d = new PlayerData();
        Quest done = new Quest();
        done.setStringId("path_test_done");
        done.getRewards().add(new TpsReward(100));
        done.getRewards().add(new TpsReward(50));
        Quest open = new Quest();
        open.setStringId("path_test_open");
        open.getRewards().add(new TpsReward(999));
        List<Quest> quests = List.of(done, open);
        h.assertTrue(PathModel.pendingSp(d, quests) == 0, "Pending SP without progress");
        d.getPlayerQuestData().getOrCreateProgress("path_test_open").setStatus(QuestStatus.ACCEPTED);
        d.getPlayerQuestData().getOrCreateProgress("path_test_done").setStatus(QuestStatus.SUCCESS);
        h.assertTrue(PathModel.pendingSp(d, quests) == 150, "Unclaimed rewards of a finished quest: " + PathModel.pendingSp(d, quests));
        d.getPlayerQuestData().getProgress("path_test_done").claimReward(0);
        h.assertTrue(PathModel.pendingSp(d, quests) == 50, "Claimed reward still pending");
        d.getPlayerQuestData().getProgress("path_test_done").claimReward(1);
        h.assertTrue(PathModel.pendingSp(d, quests) == 0, "Fully claimed quest still pending");
        h.succeed();
    }
}
