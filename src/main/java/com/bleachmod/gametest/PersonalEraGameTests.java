package com.bleachmod.gametest;

import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.progression.PersonalEra;
import com.bleachmod.common.progression.PriceTable;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.rewards.SkillReward;
import com.bleachmod.common.quest.rewards.TransformationReward;
import com.bleachmod.common.technique.TechniqueProgression;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Phase 1.4 e: the personal era gates the discovery and purchase of Bankai; old saves keep what they had. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class PersonalEraGameTests {
    private static PlayerData shinigami(String identity) {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        data.getStatus().setHasCreatedCharacter(true);
        data.getCharacter().bindZanpakuto(identity);
        return data;
    }

    /** Shikai bought, Bankai discovered by a dev shortcut, plenty of SP: only the era can refuse the Bankai. */
    private static PlayerData readyForBankai(String identity) {
        PlayerData d = shinigami(identity);
        d.getResources().addTrainingPoints(10000);
        d.getCharacter().unlockForm("shikai");
        d.getCharacter().purchaseForm("shikai");
        d.getCharacter().unlockForm("bankai");
        return d;
    }

    /** Skill level and Mastery that TransformationsHelper.isUnlocked asks of Bankai besides discovery and purchase. */
    private static void meetPrerequisites(PlayerData d) {
        d.getSkills().setSkillLevel("zanpakuto", 2);
        for (String form : new String[]{"sealed", "shikai", "bankai"}) d.getCharacter().setMastery("zanpakuto", form, 100);
    }

    /** Runs with the shipped default prices, whatever an older test world holds in prices.json. */
    private static void withDefaultPrices(Runnable body) {
        PriceTable.Prices previous = PriceTable.get();
        PriceTable.installServer(PriceTable.parse(PriceTable.DEFAULT_JSON));
        try { body.run(); } finally { PriceTable.installServer(previous); }
    }

    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "EraQA"));
        PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")).initializeShinigami();
        return p;
    }

    private static PlayerData reload(PlayerData old, int schema) {
        CompoundTag tag = old.save();
        tag.putInt("schemaVersion", schema);
        if (schema < 11) {
            CompoundTag character = tag.getCompound("character");
            character.remove("personalEra"); character.remove("bankaiExempt"); character.remove("bankaiPending");
        }
        PlayerData loaded = new PlayerData();
        loaded.load(tag);
        return loaded;
    }

    @GameTest(template = "empty")
    public static void bankaiPurchaseNeedsEraFive(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData d = readyForBankai(CharacterData.SENBONZAKURA);
            h.assertTrue(d.getCharacter().getPersonalEra() == 1, "New characters must start at era 1");
            for (int era = 1; era < 5; era++) {
                d.getCharacter().setPersonalEra(era);
                h.assertTrue(!ProgressionService.canPurchaseForm(d, "bankai") && !ProgressionService.purchaseForm(d, "bankai"), "Bankai bought at era " + era);
            }
            d.getCharacter().setPersonalEra(1);
            var locked = ProgressionService.offers(d).stream().filter(o -> o.form().equals("bankai") && o.slot() == 0).toList();
            h.assertTrue(locked.size() == 1 && locked.get(0).requiresEra() == 5, "K sheet must show the locked Bankai with era 5");
            d.getCharacter().raisePersonalEra(5);
            h.assertTrue(ProgressionService.offers(d).stream().anyMatch(o -> o.id().equals("zanpakuto:bankai") && o.requiresEra() == 0), "Offer still locked at era 5");
            h.assertTrue(ProgressionService.purchaseForm(d, "bankai") && d.getCharacter().isFormPurchased("bankai"), "Bankai refused at era 5");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void benihimeBankaiNeedsEraNine(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData d = readyForBankai(CharacterData.BENIHIME);
            d.getCharacter().setPersonalEra(5);
            h.assertTrue(!ProgressionService.purchaseForm(d, "bankai"), "Benihime Bankai bought at era 5");
            d.getCharacter().setPersonalEra(8);
            h.assertTrue(!ProgressionService.purchaseForm(d, "bankai"), "Benihime Bankai bought at era 8");
            d.getCharacter().raisePersonalEra(9);
            h.assertTrue(ProgressionService.purchaseForm(d, "bankai"), "Benihime Bankai refused at era 9");
            PlayerData ryujin = readyForBankai(CharacterData.RYUJIN);
            ryujin.getCharacter().setPersonalEra(6);
            h.assertTrue(!ProgressionService.canPurchaseForm(ryujin, "bankai"), "Ryujin Bankai open at era 6");
            ryujin.getCharacter().setPersonalEra(7);
            h.assertTrue(ProgressionService.canPurchaseForm(ryujin, "bankai"), "Ryujin Bankai closed at era 7");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void masteryDiscoveryWaitsForTheEra(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData d = shinigami(CharacterData.HYORINMARU);
            CharacterData c = d.getCharacter();
            c.unlockForm("shikai");
            c.setZanpakutoMastery(CharacterData.HYORINMARU, "shikai", 25);
            c.raisePersonalEra(2);
            TechniqueProgression.unlockEligible(c);
            h.assertTrue(!c.isFormDiscovered("bankai"), "Mastery 25 discovered Bankai at era 2");
            c.raisePersonalEra(5);
            h.assertTrue(c.isFormDiscovered("bankai"), "Pending Bankai not discovered when the era rose");
            h.assertTrue(!c.isFormPurchased("bankai"), "Discovery must not buy the Bankai");
            // Same through the dev setter, and a lower Mastery never discovers.
            PlayerData e = shinigami(CharacterData.HYORINMARU);
            e.getCharacter().unlockForm("shikai");
            e.getCharacter().setZanpakutoMastery(CharacterData.HYORINMARU, "shikai", 24);
            e.getCharacter().setPersonalEra(9);
            TechniqueProgression.unlockEligible(e.getCharacter());
            h.assertTrue(!e.getCharacter().isFormDiscovered("bankai"), "Bankai discovered below Mastery 25");
            e.getCharacter().setZanpakutoMastery(CharacterData.HYORINMARU, "shikai", 25);
            TechniqueProgression.unlockEligible(e.getCharacter());
            h.assertTrue(e.getCharacter().isFormDiscovered("bankai"), "Mastery 25 at era 9 did not discover Bankai");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bankaiRewardsStayPendingUntilTheEra(GameTestHelper h) {
        withDefaultPrices(() -> {
            var player = player(h);
            PlayerData skill = shinigami(CharacterData.RYUJIN);
            new SkillReward("zanpakuto", 2).give(player, skill);
            h.assertTrue(skill.getCharacter().isFormDiscovered("shikai") && !skill.getCharacter().isFormDiscovered("bankai"), "SkillReward discovered Bankai at era 1");
            h.assertTrue(skill.getCharacter().isBankaiDiscoveryPending(CharacterData.RYUJIN), "Gated reward left no pending record");
            skill.getCharacter().raisePersonalEra(5);
            h.assertTrue(!skill.getCharacter().isFormDiscovered("bankai"), "Ryujin Bankai discovered before era 7");
            skill = reload(skill, 11);
            skill.getCharacter().raisePersonalEra(7);
            h.assertTrue(skill.getCharacter().isFormDiscovered("bankai") && !skill.getCharacter().isBankaiDiscoveryPending(CharacterData.RYUJIN), "Pending flag lost across a save or not honored");
            PlayerData form = shinigami(CharacterData.SENBONZAKURA);
            new TransformationReward("zanpakuto", "bankai", 0).give(player, form);
            h.assertTrue(!form.getCharacter().isFormDiscovered("bankai"), "TransformationReward discovered Bankai at era 1");
            form.getCharacter().raisePersonalEra(4);
            h.assertTrue(!form.getCharacter().isFormDiscovered("bankai"), "Discovered at era 4");
            form.getCharacter().raisePersonalEra(5);
            h.assertTrue(form.getCharacter().isFormDiscovered("bankai") && !form.getCharacter().isFormPurchased("bankai"), "Pending Bankai not discovered at era 5");
            PlayerData shikai = shinigami(CharacterData.SENBONZAKURA);
            new TransformationReward("zanpakuto", "shikai", 0).give(player, shikai);
            h.assertTrue(shikai.getCharacter().isFormDiscovered("shikai"), "Shikai reward must not be gated");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sagaCompletionRaisesTheEraAndNeverLowersIt(GameTestHelper h) {
        h.assertTrue(QuestRegistry.getSaga("shinigami_substitute").getEra() == 1 && QuestRegistry.getSaga("shinigami_soul_society").getEra() == 2, "Catalog eras missing");
        PlayerData d = shinigami(CharacterData.SENBONZAKURA);
        h.assertTrue(!PersonalEra.onQuestCompleted(d, "shinigami_substitute:3"), "A mid-saga quest raised the era");
        h.assertTrue(PersonalEra.onQuestCompleted(d, "shinigami_substitute:10") && d.getCharacter().getPersonalEra() == 2, "Substitute saga should lead to era 2");
        h.assertTrue(PersonalEra.onQuestCompleted(d, "shinigami_soul_society:18") && d.getCharacter().getPersonalEra() == 3, "Soul Society saga should lead to era 3");
        h.assertTrue(!d.getCharacter().raisePersonalEra(1) && !d.getCharacter().raisePersonalEra(3) && d.getCharacter().getPersonalEra() == 3, "Era lowered or re-raised");
        h.assertTrue(!PersonalEra.onQuestCompleted(d, "shinigami_substitute:10") && d.getCharacter().getPersonalEra() == 3, "Replaying a saga lowered the era");
        PlayerData saved = reload(d, 11);
        h.assertTrue(saved.getCharacter().getPersonalEra() == 3, "Era not persisted");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void schemaTenBankaiStaysUsable(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData old = readyForBankai(CharacterData.BENIHIME);
            old.getCharacter().purchaseForm("bankai");
            meetPrerequisites(old);
            PlayerData loaded = reload(old, 10);
            h.assertTrue(loaded.getCharacter().getPersonalEra() == 1, "No completed saga must leave era 1");
            h.assertTrue(loaded.getCharacter().isFormPurchased("bankai") && TransformationsHelper.isUnlocked(loaded, "zanpakuto", "bankai"), "Bought Bankai was re-gated by the migration");
            h.assertTrue(loaded.getCharacter().isBankaiExempt(CharacterData.BENIHIME), "Owned Bankai not exempt");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void schemaTenDiscoveredBankaiCanStillBeBought(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData old = readyForBankai(CharacterData.BENIHIME);
            PlayerData loaded = reload(old, 10);
            h.assertTrue(loaded.getCharacter().getPersonalEra() == 1 && !loaded.getCharacter().isFormPurchased("bankai"), "Setup wrong");
            h.assertTrue(ProgressionService.purchaseForm(loaded, "bankai"), "Discovered Bankai of a v10 save refused at era 1");
            PlayerData untouched = reload(shinigami(CharacterData.BENIHIME), 10);
            h.assertTrue(!untouched.getCharacter().isBankaiExempt(CharacterData.BENIHIME), "A Zanpakuto without Bankai became exempt");
            untouched.getCharacter().unlockForm("shikai");
            untouched.getCharacter().setZanpakutoMastery(CharacterData.BENIHIME, "shikai", 100);
            TechniqueProgression.unlockEligible(untouched.getCharacter());
            h.assertTrue(!untouched.getCharacter().isFormDiscovered("bankai"), "Non-exempt Zanpakuto skipped the era gate");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void schemaTenEraComesFromCompletedSagas(GameTestHelper h) {
        PlayerData old = shinigami(CharacterData.SENBONZAKURA);
        old.getPlayerQuestData().completeQuest("shinigami_substitute:10");
        h.assertTrue(reload(old, 10).getCharacter().getPersonalEra() == 2, "One saga should give era 2");
        old.getPlayerQuestData().completeQuest("shinigami_soul_society:18");
        h.assertTrue(reload(old, 10).getCharacter().getPersonalEra() == 3, "Two sagas should give era 3");
        PlayerData fresh = new PlayerData();
        fresh.getCharacter().raisePersonalEra(6);
        CompoundTag tag = fresh.save();
        h.assertTrue(tag.getInt("schemaVersion") == 13, "Save schema should be 13");
        PlayerData again = new PlayerData(); again.load(tag);
        h.assertTrue(again.getCharacter().getPersonalEra() == 6, "Schema 11 era must not be recomputed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void devKitIgnoresTheEraGate(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.SENBONZAKURA);
        d.getCharacter().unlockForm("shikai"); d.getCharacter().unlockForm("bankai");
        d.getCharacter().grantOwnedKit();
        meetPrerequisites(d);
        h.assertTrue(d.getCharacter().getPersonalEra() == 1 && TransformationsHelper.isUnlocked(d, "zanpakuto", "bankai"), "Dev kit Bankai not usable at era 1");
        var p = player(h);
        var data = PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3, 2.5)));
        try {
            var dispatcher = p.getServer().getCommands().getDispatcher();
            dispatcher.execute("bleachdev era set 7", p.createCommandSourceStack().withPermission(2));
            h.assertTrue(data.getCharacter().getPersonalEra() == 7, "/bleachdev era set 7 ignored");
            dispatcher.execute("bleachdev era set 2", p.createCommandSourceStack().withPermission(2));
            h.assertTrue(data.getCharacter().getPersonalEra() == 2, "/bleachdev era set 2 ignored");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException ex) { throw new IllegalStateException(ex); }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void pricesWithoutBankaiMinEraKeepShippedEras(GameTestHelper h) {
        JsonObject root = JsonParser.parseString(PriceTable.DEFAULT_JSON).getAsJsonObject();
        h.assertTrue(PriceTable.parse(root.toString()).bankaiMinEra(CharacterData.BENIHIME) == 9, "Shipped table lost Benihime era 9");
        root.remove("bankaiMinEra");
        var legacy = PriceTable.parse(root.toString());
        for (String id : new String[]{"default", CharacterData.SENBONZAKURA, CharacterData.HYORINMARU, CharacterData.ASAUCHI})
            h.assertTrue(legacy.bankaiMinEra(id) == 5, "Missing key must keep shipped era 5 for " + id);
        h.assertTrue(legacy.bankaiMinEra(CharacterData.RYUJIN) == 7 && legacy.bankaiMinEra(CharacterData.BENIHIME) == 9,
                "Missing key must keep the shipped late eras (Ryujin 7, Benihime 9)");
        JsonObject low = new JsonObject(); low.addProperty("default", 2); low.addProperty("benihime", 1); low.addProperty("ryujin_jakka", 7);
        root.add("bankaiMinEra", low);
        var floored = PriceTable.parse(root.toString());
        h.assertTrue(floored.bankaiMinEra(CharacterData.BENIHIME) == 5 && floored.bankaiMinEra(CharacterData.HYORINMARU) == 5, "Values below 5 must be floored");
        h.assertTrue(floored.bankaiMinEra(CharacterData.RYUJIN) == 7, "Valid value lost");
        h.assertTrue(PriceTable.parse(floored.json()).bankaiMinEra(CharacterData.RYUJIN) == 7, "Canonical client JSON lost bankaiMinEra");
        h.succeed();
    }
}
