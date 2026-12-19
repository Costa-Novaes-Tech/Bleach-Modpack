package com.bleachmod.gametest;

import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.quest.QuestAvailabilityChecker;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.FirstZanpakutoChoice.Result;
import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Phase 1.4 g: the first Zanpakuto choice (Inner World), the removed Asauchi release and save schema 12. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class FirstZanpakutoGameTests {
    private static final String PREP = FirstZanpakutoChoice.OPENING_QUEST;

    private static PlayerData fresh() {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        return data;
    }

    private static PlayerData open() {
        PlayerData data = fresh();
        data.getPlayerQuestData().completeQuest(PREP);
        return data;
    }

    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "FirstZanQA"));
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3, 2.5)));
        PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")).initializeShinigami();
        return p;
    }

    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }

    private static void run(FakePlayer p, String cmd) {
        try { p.getServer().getCommands().getDispatcher().execute("bleachdev " + cmd, p.createCommandSourceStack().withPermission(2)); }
        catch (com.mojang.brigadier.exceptions.CommandSyntaxException ex) { throw new IllegalStateException(cmd, ex); }
    }

    /** A save written by schema 11: the two new flags did not exist. */
    private static PlayerData asSchema11(PlayerData old) {
        CompoundTag tag = old.save();
        tag.putInt("schemaVersion", 11);
        CompoundTag character = tag.getCompound("character");
        character.remove("firstZanpakutoChosen"); character.remove("asauchiReleaseLegacy");
        PlayerData loaded = new PlayerData();
        loaded.load(tag);
        return loaded;
    }

    @GameTest(template = "empty")
    public static void stubQuestKeysMatchOptionsAndEverySwordResolves(GameTestHelper h) {
        var fromOptions = FirstZanpakutoChoice.OPTIONS.stream().map(FirstZanpakutoChoice.Option::questKey)
                .collect(java.util.stream.Collectors.toSet());
        h.assertTrue(fromOptions.equals(FirstZanpakutoChoice.STUB_QUEST_KEYS),
                "Item-free stub key set diverged from OPTIONS: " + FirstZanpakutoChoice.STUB_QUEST_KEYS + " vs " + fromOptions);
        h.assertTrue(fromOptions.size() == FirstZanpakutoChoice.OPTIONS.size(), "Two options share a stub quest");
        for (var option : FirstZanpakutoChoice.OPTIONS) {
            h.assertTrue(FirstZanpakutoChoice.isStubQuest(option.questKey()), "Option quest not treated as stub: " + option.questKey());
            h.assertTrue(FirstZanpakutoChoice.sword(option) != null, "Lazy sword did not resolve for " + option.identity());
        }
        h.assertTrue(!FirstZanpakutoChoice.isStubQuest("shinigami_substitute:9"), "Opening quest treated as stub");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void choiceBeforeTheOpeningQuestIsRefused(GameTestHelper h) {
        PlayerData d = fresh();
        h.assertTrue(!FirstZanpakutoChoice.isOpen(d) && !FirstZanpakutoChoice.isPending(d), "Choice open before PREP-01");
        h.assertTrue(FirstZanpakutoChoice.choose(d, CharacterData.BENIHIME) == Result.NOT_OPEN, "Choice accepted before PREP-01");
        h.assertTrue(CharacterData.ASAUCHI.equals(d.getCharacter().getZanpakutoIdentity()) && !d.getCharacter().isFirstZanpakutoChosen(), "Refused choice changed the character");
        d.getPlayerQuestData().completeQuest(PREP);
        h.assertTrue(FirstZanpakutoChoice.isOpen(d) && FirstZanpakutoChoice.isPending(d) && FirstZanpakutoChoice.canChoose(d, CharacterData.SENBONZAKURA), "Choice not pending after PREP-01");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void completingTheOpeningQuestThroughTheServiceOpensTheChoice(GameTestHelper h) {
        var p = player(h); var d = data(p);
        h.assertTrue(!FirstZanpakutoChoice.isPending(d), "Pending before PREP-01");
        run(p, "quest complete \"" + PREP + "\"");
        h.assertTrue(d.getPlayerQuestData().isCompleted(PREP) && FirstZanpakutoChoice.isPending(d), "Dev quest complete did not finish PREP-01 through the service");
        run(p, "zanpakuto choose benihime");
        h.assertTrue(CharacterData.BENIHIME.equals(d.getCharacter().getZanpakutoIdentity()) && d.getCharacter().isFirstZanpakutoChosen(), "Dev choose did not choose");
        h.assertTrue(d.getPlayerQuestData().getStatus("zanpakuto_benihime:1") == QuestStatus.ACCEPTED, "Dev choose did not start the stub quest");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theChoiceIsUnique(GameTestHelper h) {
        PlayerData d = open();
        h.assertTrue(FirstZanpakutoChoice.choose(d, CharacterData.SENBONZAKURA) == Result.OK, "First choice refused");
        h.assertTrue(FirstZanpakutoChoice.choose(d, CharacterData.BENIHIME) == Result.ALREADY_CHOSEN, "Second choice accepted");
        h.assertTrue(CharacterData.SENBONZAKURA.equals(d.getCharacter().getZanpakutoIdentity()), "Identity changed by the refused second choice");
        h.assertTrue(d.getPlayerQuestData().getStatus("zanpakuto_benihime:1") == QuestStatus.NOT_STARTED, "Refused choice started a quest");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void identitiesOutsideTheTableAreRefused(GameTestHelper h) {
        PlayerData d = open();
        for (String id : new String[]{CharacterData.ASAUCHI, CharacterData.RYUJIN, CharacterData.HYORINMARU, CharacterData.NOZARASHI, "zabimaru", ""})
            h.assertTrue(FirstZanpakutoChoice.choose(d, id) == Result.UNKNOWN_IDENTITY, "Identity accepted: " + id);
        h.assertTrue(FirstZanpakutoChoice.isPending(d) && CharacterData.ASAUCHI.equals(d.getCharacter().getZanpakutoIdentity()), "Refused identities changed the character");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void confirmBindsStartsTheStubAndDoesNotDiscoverTheShikai(GameTestHelper h) {
        PlayerData d = open();
        h.assertTrue(FirstZanpakutoChoice.choose(d, CharacterData.BENIHIME) == Result.OK, "Choice refused");
        CharacterData c = d.getCharacter();
        h.assertTrue(CharacterData.BENIHIME.equals(c.getZanpakutoIdentity()) && c.isFirstZanpakutoChosen() && "sealed".equals(c.getActiveForm()), "Not bound to the sealed Benihime");
        h.assertTrue(d.getPlayerQuestData().getStatus("zanpakuto_benihime:1") == QuestStatus.ACCEPTED, "Stub quest not accepted");
        h.assertTrue(!c.isFormDiscovered("shikai") && !c.isFormPurchased("shikai") && !c.isFormDiscovered("bankai"), "Choice discovered or bought a form");
        var quest = QuestRegistry.getQuest("zanpakuto_benihime:1");
        h.assertTrue(quest != null && quest.getRewards().isEmpty() && quest.isStory() && !quest.getStory().pendingContent().isBlank(), "Stub quest missing, rewarded or not pending");
        h.assertTrue(!QuestAvailabilityChecker.isAvailable(d, "zanpakuto_senbonzakura:1") && !QuestAvailabilityChecker.isVisible(d, QuestRegistry.getQuest("zanpakuto_senbonzakura:1")), "Unchosen stub is offered or visible");
        h.assertTrue(!QuestAvailabilityChecker.isAvailable(d, "zanpakuto_benihime:1"), "Stub quest can be started from an NPC or the panel");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void choosingKeepsTheAsauchiHistory(GameTestHelper h) {
        PlayerData d = open();
        d.getCharacter().setAsauchiReleaseLegacy(true);
        d.getCharacter().unlockForm("shikai");
        d.getCharacter().purchaseForm("shikai");
        d.getCharacter().setMastery("zanpakuto", "sealed", 41);
        h.assertTrue(FirstZanpakutoChoice.choose(d, CharacterData.SENBONZAKURA) == Result.OK, "Choice refused");
        h.assertTrue(d.getCharacter().getMastery("zanpakuto", "sealed") == 0 && !d.getCharacter().isFormPurchased("shikai"), "Mastery or purchase leaked into the new Zanpakuto");
        CompoundTag character = d.save().getCompound("character");
        h.assertTrue(character.getCompound("purchasedForms").contains("asauchi|shikai") && character.getCompound("unlockedForms").contains("asauchi|shikai"), "Asauchi purchase or discovery was removed");
        h.assertTrue(d.getCharacter().getZanpakutoMastery(CharacterData.ASAUCHI, "sealed") == 41, "Asauchi mastery was lost or moved");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void newCharacterCannotBuyTheAsauchiRelease(GameTestHelper h) {
        PlayerData d = open();
        d.getResources().addTrainingPoints(5000);
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(!ProgressionService.canPurchaseForm(d, "shikai") && !ProgressionService.purchaseForm(d, "shikai"), "New character bought the Asauchi Shikai");
        h.assertTrue(d.getResources().getTrainingPoints() == 5000 && !d.getCharacter().isFormPurchased("shikai"), "A refused purchase changed SP or ownership");
        h.assertTrue(ProgressionService.offers(d).isEmpty(), "Asauchi release offered to a new character");
        d.getCharacter().setAsauchiReleaseLegacy(true);
        h.assertTrue(ProgressionService.canPurchaseForm(d, "shikai"), "Legacy owner cannot buy its discovered Shikai");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void schema12KeepsAsauchiReleaseOwners(GameTestHelper h) {
        PlayerData bought = fresh();
        bought.getCharacter().unlockForm("shikai"); bought.getCharacter().purchaseForm("shikai");
        PlayerData loaded = asSchema11(bought);
        h.assertTrue(loaded.getCharacter().isAsauchiReleaseLegacy() && !loaded.getCharacter().isFirstZanpakutoChosen(), "Bought Asauchi Shikai not marked legacy");
        h.assertTrue(loaded.getCharacter().isFormPurchased("shikai") && TransformationsHelper.isUnlocked(loaded, "zanpakuto", "shikai"), "Purchased Asauchi Shikai stopped being usable");
        PlayerData discovered = fresh();
        discovered.getCharacter().unlockForm("shikai");
        PlayerData again = asSchema11(discovered);
        again.getResources().addTrainingPoints(5000);
        h.assertTrue(again.getCharacter().isAsauchiReleaseLegacy() && ProgressionService.canPurchaseForm(again, "shikai"), "Discovered Asauchi Shikai is no longer purchasable");
        PlayerData plain = asSchema11(fresh());
        h.assertTrue(!plain.getCharacter().isAsauchiReleaseLegacy() && !plain.getCharacter().isFirstZanpakutoChosen(), "Plain Asauchi save got flags");
        h.assertTrue(plain.save().getInt("schemaVersion") == 13, "Save not written as schema 13");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void schema12CountsADevBoundSaveAsChosen(GameTestHelper h) {
        PlayerData bound = open();
        bound.getCharacter().bindZanpakuto(CharacterData.HYORINMARU);
        PlayerData loaded = asSchema11(bound);
        h.assertTrue(loaded.getCharacter().isFirstZanpakutoChosen() && !loaded.getCharacter().isAsauchiReleaseLegacy(), "Dev-bound save not counted as chosen");
        h.assertTrue(FirstZanpakutoChoice.choose(loaded, CharacterData.BENIHIME) == Result.ALREADY_CHOSEN && CharacterData.HYORINMARU.equals(loaded.getCharacter().getZanpakutoIdentity()), "Dev-bound save could choose again");
        h.assertTrue(loaded.getPlayerQuestData().getStatus("zanpakuto_benihime:1") == QuestStatus.NOT_STARTED, "Migration started a stub quest");
        PlayerData round = new PlayerData(); round.load(loaded.save());
        h.assertTrue(round.getCharacter().isFirstZanpakutoChosen(), "Chosen flag not persisted");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void choiceResetKeepsPurchasesAndMastery(GameTestHelper h) {
        var p = player(h); var d = data(p);
        d.getPlayerQuestData().completeQuest(PREP);
        run(p, "zanpakuto choose senbonzakura");
        d.getCharacter().unlockForm("shikai"); d.getCharacter().purchaseForm("shikai");
        d.getCharacter().setMastery("zanpakuto", "sealed", 33);
        run(p, "zanpakuto choice reset");
        h.assertTrue(!d.getCharacter().isFirstZanpakutoChosen(), "Reset did not clear the flag");
        h.assertTrue(CharacterData.SENBONZAKURA.equals(d.getCharacter().getZanpakutoIdentity()) && d.getCharacter().isFormPurchased("shikai")
                && d.getCharacter().getMastery("zanpakuto", "sealed") == 33, "Reset touched the binding, a purchase or Mastery");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void openingTheInnerWorldIsRefusedBeforePrepAndAfterTheChoice(GameTestHelper h) {
        var p = player(h); var d = data(p);
        h.assertTrue(!FirstZanpakutoChoice.openInnerWorld(p), "Inner World opened before PREP-01");
        d.getPlayerQuestData().completeQuest(PREP);
        h.assertTrue(FirstZanpakutoChoice.openInnerWorld(p), "Inner World refused while the choice is pending");
        h.assertTrue(FirstZanpakutoChoice.choose(p, d, CharacterData.BENIHIME) == Result.OK, "Choice refused");
        h.assertTrue(!FirstZanpakutoChoice.openInnerWorld(p), "Inner World opened after the choice");
        d.getCharacter().setRace("quincy"); d.getCharacter().setFirstZanpakutoChosen(false);
        h.assertTrue(!FirstZanpakutoChoice.openInnerWorld(p), "Inner World opened for a non-Shinigami");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void choosingTurnsTheHeldAsauchiIntoTheChosenSword(GameTestHelper h) {
        var p = player(h); var d = data(p);
        d.getPlayerQuestData().completeQuest(PREP);
        p.getInventory().selected = 2;
        p.getInventory().items.set(2, new net.minecraft.world.item.ItemStack(com.bleachmod.init.ModItems.ASAUCHI.get()));
        h.assertTrue(FirstZanpakutoChoice.choose(p, d, CharacterData.BENIHIME) == Result.OK, "Choice refused");
        h.assertTrue(p.getInventory().items.get(2).is(com.bleachmod.init.ModItems.BENIHIME.get()), "Held Asauchi did not become Benihime in its slot");
        h.assertTrue(p.getInventory().countItem(com.bleachmod.init.ModItems.ASAUCHI.get()) == 0, "An Asauchi stayed in the inventory");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void choosingWithTheAsauchiStoredOrLostStillGivesOneSword(GameTestHelper h) {
        var p = player(h); var d = data(p);
        d.getPlayerQuestData().completeQuest(PREP);
        p.getInventory().items.set(20, new net.minecraft.world.item.ItemStack(com.bleachmod.init.ModItems.ASAUCHI.get()));
        h.assertTrue(FirstZanpakutoChoice.choose(p, d, CharacterData.SENBONZAKURA) == Result.OK, "Choice refused");
        h.assertTrue(p.getInventory().items.get(20).is(com.bleachmod.init.ModItems.SENBONZAKURA.get()), "Stored Asauchi did not become Senbonzakura in its slot");
        h.assertTrue(p.getInventory().countItem(com.bleachmod.init.ModItems.SENBONZAKURA.get()) == 1, "More than one sword formed");
        var lost = player(h); var ld = data(lost);
        ld.getPlayerQuestData().completeQuest(PREP);
        h.assertTrue(FirstZanpakutoChoice.choose(lost, ld, CharacterData.BENIHIME) == Result.OK, "Choice refused without an Asauchi");
        h.assertTrue(lost.getInventory().countItem(com.bleachmod.init.ModItems.BENIHIME.get()) == 1, "A player without the Asauchi got no sword");
        h.assertTrue(FirstZanpakutoChoice.choose(lost, ld, CharacterData.SENBONZAKURA) == Result.ALREADY_CHOSEN
                && lost.getInventory().countItem(com.bleachmod.init.ModItems.SENBONZAKURA.get()) == 0, "A refused second choice formed a sword");
        h.succeed();
    }
}
