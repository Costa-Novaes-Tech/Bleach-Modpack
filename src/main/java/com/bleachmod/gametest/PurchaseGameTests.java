package com.bleachmod.gametest;

import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.evolution.TransformationsHelper;
import com.bleachmod.common.progression.PriceTable;
import com.bleachmod.common.technique.TechniqueProgression;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Phase 1.4 a: SP buys Shikai/Bankai per Zanpakuto and each technique slot; mastery only makes them available. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class PurchaseGameTests {
    private static PlayerData shinigami(String identity) {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        data.getStatus().setHasCreatedCharacter(true);
        data.getCharacter().bindZanpakuto(identity);
        return data;
    }

    @GameTest(template = "empty")
    public static void shikaiIsBoughtPerZanpakuto(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        d.getResources().addTrainingPoints(1000);
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(!TransformationsHelper.isUnlocked(d, "zanpakuto", "shikai"), "Discovery alone released Shikai");
        h.assertTrue(ProgressionService.purchaseSkill(d, "zanpakuto:shikai"), "Shikai purchase refused");
        h.assertTrue(d.getResources().getTrainingPoints() == 800, "Shikai did not cost 200 SP");
        h.assertTrue(TransformationsHelper.isUnlocked(d, "zanpakuto", "shikai"), "Bought Shikai stayed locked");
        h.assertTrue(!ProgressionService.purchaseForm(d, "shikai"), "Shikai bought twice");

        d.getCharacter().bindZanpakuto(CharacterData.HYORINMARU);
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(!TransformationsHelper.isUnlocked(d, "zanpakuto", "shikai"), "Switching Zanpakuto gave a free Shikai");
        h.assertTrue(ProgressionService.purchaseForm(d, "shikai") && d.getResources().getTrainingPoints() == 600, "Second Zanpakuto Shikai not charged");
        d.getCharacter().bindZanpakuto(CharacterData.RYUJIN);
        h.assertTrue(TransformationsHelper.isUnlocked(d, "zanpakuto", "shikai"), "Ryujin lost its Shikai after the switch");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void formPurchaseRefusals(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.SENBONZAKURA);
        h.assertTrue(!ProgressionService.purchaseForm(d, "shikai"), "Bought an undiscovered Shikai");
        d.getCharacter().unlockForm("shikai");
        h.assertTrue(!ProgressionService.purchaseForm(d, "shikai"), "Bought Shikai without SP");
        d.getResources().addTrainingPoints(5000);
        d.getCharacter().setPersonalEra(5); // phase 1.4 e: Bankai purchases open at era 5
        d.getCharacter().unlockForm("bankai");
        h.assertTrue(!ProgressionService.purchaseForm(d, "bankai"), "Bought Bankai before Shikai");
        h.assertTrue(ProgressionService.purchaseForm(d, "shikai") && ProgressionService.purchaseForm(d, "bankai"), "Valid chain refused");
        h.assertTrue(d.getResources().getTrainingPoints() == 5000 - 200 - PriceTable.form(CharacterData.SENBONZAKURA, "bankai"), "Wrong Bankai price");
        h.assertTrue(!ProgressionService.purchaseForm(d, "sealed"), "Sealed form is never sold");
        PlayerData asauchi = shinigami(CharacterData.ASAUCHI);
        asauchi.getResources().addTrainingPoints(5000);
        asauchi.getCharacter().setMastery("zanpakuto", "sealed", 100);
        h.assertTrue(ProgressionService.offers(asauchi).isEmpty(), "Asauchi offered techniques");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void techniqueSlotsAreBoughtAfterMastery(GameTestHelper h) {
        PlayerData d = shinigami(CharacterData.RYUJIN);
        CharacterData c = d.getCharacter();
        d.getResources().addTrainingPoints(150);
        h.assertTrue(TechniqueProgression.available(c, "sealed", 1) && !TechniqueProgression.usable(c, "sealed", 1), "Slot 1 usable before purchase");
        h.assertTrue(!ProgressionService.purchaseTechnique(d, "sealed", 2), "Bought a slot mastery has not opened");
        h.assertTrue(ProgressionService.purchaseSkill(d, "zanpakuto:sealed:1") && TechniqueProgression.usable(c, "sealed", 1), "Slot 1 purchase failed");
        h.assertTrue(d.getResources().getTrainingPoints() == 110, "Sealed slot 1 did not cost 40 SP");
        c.setMastery("zanpakuto", "sealed", 20);
        h.assertTrue(ProgressionService.purchaseTechnique(d, "sealed", 2) && d.getResources().getTrainingPoints() == 50, "Sealed slot 2 did not cost 60 SP");
        c.setMastery("zanpakuto", "sealed", 60);
        h.assertTrue(!ProgressionService.purchaseTechnique(d, "sealed", 3), "Bought slot 3 without enough SP");
        c.unlockForm("shikai"); c.setMastery("zanpakuto", "shikai", 100);
        h.assertTrue(!ProgressionService.purchaseTechnique(d, "shikai", 1), "Bought a Shikai slot before the Shikai");
        h.assertTrue(!ProgressionService.purchaseSkill(d, "zanpakuto:sealed:9") && !ProgressionService.purchaseSkill(d, "zanpakuto:sealed:x"), "Malformed id accepted");
        var offers = ProgressionService.offers(d).stream().map(ProgressionService.Offer::id).toList();
        h.assertTrue(offers.contains("zanpakuto:shikai") && !offers.contains("zanpakuto:sealed:1") && !offers.contains("zanpakuto:sealed:2")
                && offers.stream().noneMatch(id -> id.startsWith("zanpakuto:shikai:")), "Wrong offers: " + offers);
        int shikai = offers.indexOf("zanpakuto:shikai");
        h.assertTrue(offers.subList(0, shikai).stream().allMatch(id -> id.startsWith("zanpakuto:sealed:")), "Offers out of path order: " + offers);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void schemaNineSavesKeepTheirAccess(GameTestHelper h) {
        PlayerData old = shinigami(CharacterData.HYORINMARU);
        old.getSkills().setSkillLevel("zanpakuto", 2);
        old.getCharacter().unlockForm("shikai"); old.getCharacter().unlockForm("bankai");
        old.getCharacter().setMastery("zanpakuto", "sealed", 45);
        old.getCharacter().setMastery("zanpakuto", "shikai", 30);
        old.getCharacter().unlockTechnique("shikai", 4);
        CompoundTag tag = old.save();
        tag.putInt("schemaVersion", 9);
        tag.getCompound("character").remove("purchasedForms");
        tag.getCompound("character").remove("purchasedTechniques");
        PlayerData loaded = new PlayerData();
        loaded.load(tag);
        CharacterData c = loaded.getCharacter();
        h.assertTrue(c.isFormPurchased("shikai") && c.isFormPurchased("bankai"), "Legacy Shikai/Bankai lost");
        h.assertTrue(TransformationsHelper.isUnlocked(loaded, "zanpakuto", "bankai"), "Legacy Bankai no longer releases");
        h.assertTrue(c.isTechniquePurchased("sealed", 1) && c.isTechniquePurchased("sealed", 3) && !c.isTechniquePurchased("sealed", 4),
                "Mastery-opened sealed slots not migrated exactly");
        h.assertTrue(c.isTechniquePurchased("shikai", 4), "Discovered technique not migrated");
        c.bindZanpakuto(CharacterData.RYUJIN);
        h.assertTrue(!c.isFormPurchased("shikai") && !c.isTechniquePurchased("sealed", 1), "Unused Zanpakuto received purchases");

        PlayerData partial = shinigami(CharacterData.BENIHIME);
        partial.getSkills().setSkillLevel("zanpakuto", 1);
        partial.getCharacter().unlockForm("shikai"); partial.getCharacter().unlockForm("bankai");
        CompoundTag partialTag = partial.save();
        partialTag.putInt("schemaVersion", 9);
        PlayerData partialLoaded = new PlayerData();
        partialLoaded.load(partialTag);
        h.assertTrue(partialLoaded.getCharacter().isFormPurchased("shikai") && !partialLoaded.getCharacter().isFormPurchased("bankai"),
                "Legacy level 1 must keep Shikai and leave Bankai to buy");

        PlayerData fresh = new PlayerData();
        fresh.load(fresh.save());
        h.assertTrue(!fresh.getCharacter().isFormPurchased("shikai"), "Fresh save gained purchases");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void priceTableDefaultsAndValidation(GameTestHelper h) {
        var prices = PriceTable.parse(PriceTable.DEFAULT_JSON);
        h.assertTrue(prices.form(CharacterData.SENBONZAKURA, "shikai") == 200 && prices.form(CharacterData.SENBONZAKURA, "sealed") == 0, "Form defaults");
        h.assertTrue(prices.form(CharacterData.SENBONZAKURA, "bankai") == 1200 && prices.form(CharacterData.BENIHIME, "bankai") == 1200
                && prices.form(CharacterData.RYUJIN, "bankai") == 1200, "Bankai must follow its era");
        h.assertTrue(prices.slot(CharacterData.HYORINMARU, "sealed", 1) == 40 && prices.slot(CharacterData.HYORINMARU, "shikai", 4) == 200
                && prices.slot(CharacterData.NOZARASHI, "bankai", 4) == 1340 && prices.slot(CharacterData.NOZARASHI, "sealed", 2) == 60, "Slot prices");
        h.assertTrue(prices.slot(CharacterData.RYUJIN, "sealed", 5) < 0, "Slot 5 priced");
        h.assertTrue(PriceTable.parse(prices.json()).json().equals(prices.json()), "Network form does not round-trip");
        for (String bad : new String[]{
                "{\"schema\":1,\"zanpakuto\":{\"default\":{\"forms\":{\"shikai\":200},\"slots\":{}}}}",
                "{\"schema\":2,\"zanpakuto\":{}}",
                "{\"schema\":3,\"zanpakuto\":{}}",
                PriceTable.DEFAULT_JSON.replace("\"shikai\": 200", "\"shikai\": -5"),
                PriceTable.DEFAULT_JSON.replace("[40, 60, 80, 100]", "[40, 60, 80]"),
                PriceTable.DEFAULT_JSON.replace("\"benihime\":", "\"zangetsu\":")}) {
            boolean rejected = false;
            try { PriceTable.parse(bad); } catch (RuntimeException expected) { rejected = true; }
            h.assertTrue(rejected, "Invalid prices accepted: " + bad);
        }
        h.succeed();
    }
}
