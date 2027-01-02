package com.bleachmod.gametest;

import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.progression.BankaiEraGate;
import com.bleachmod.common.progression.PathModel;
import com.bleachmod.common.progression.PriceTable;
import com.bleachmod.common.technique.TechniqueProgression;
import com.bleachmod.common.technique.TechniqueRefusal;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Two stage Bankai: the form opens at era 5 incomplete, slot 3 at era 6, slot 4 with the complete form. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class BankaiStagesGameTests {
    private static final Map<String, Integer> COMPLETE_ERA = Map.of(CharacterData.RYUJIN, 7, CharacterData.SENBONZAKURA, 8,
            CharacterData.HYORINMARU, 9, CharacterData.BENIHIME, 9, CharacterData.NOZARASHI, 9);

    /** The prices.json shipped before the two stages (schema 1). */
    private static final String SCHEMA_ONE = """
            {
              "schema": 1,
              "comment": "SP prices. Sealed form is free. Bankai and its slots follow the era in which that Bankai opens (era 05 default, Ryujin era 07, Benihime and Nozarashi era 09).",
              "bankaiMinEra": { "default": 5, "senbonzakura": 5, "hyorinmaru": 5, "ryujin_jakka": 7, "benihime": 9, "nozarashi": 9 },
              "zanpakuto": {
                "default": {
                  "forms": { "shikai": 200, "bankai": 1200 },
                  "slots": { "sealed": [40, 60, 80, 100], "shikai": [80, 120, 160, 200], "bankai": [360, 480, 600, 720] }
                },
                "identities": {
                  "ryujin_jakka": { "forms": { "bankai": 1650 }, "slots": { "bankai": [500, 660, 830, 990] } },
                  "benihime": { "forms": { "bankai": 2230 }, "slots": { "bankai": [670, 890, 1120, 1340] } },
                  "nozarashi": { "forms": { "bankai": 2230 }, "slots": { "bankai": [670, 890, 1120, 1340] } }
                }
              }
            }
            """;

    private static void withDefaultPrices(Runnable body) {
        PriceTable.Prices previous = PriceTable.get();
        PriceTable.installServer(PriceTable.parse(PriceTable.DEFAULT_JSON));
        try { body.run(); } finally { PriceTable.installServer(previous); }
    }

    /** Shikai and Bankai owned, every Bankai slot's Mastery reached, plenty of SP: only the era can refuse a slot. */
    private static PlayerData master(String identity) {
        PlayerData d = new PlayerData();
        d.initializeShinigami();
        d.getStatus().setHasCreatedCharacter(true);
        CharacterData c = d.getCharacter();
        c.bindZanpakuto(identity);
        d.getResources().addTrainingPoints(20000);
        for (String form : new String[]{"shikai", "bankai"}) {
            c.unlockForm(form);
            c.purchaseForm(form);
            c.setMastery("zanpakuto", form, 100);
        }
        return d;
    }

    @GameTest(template = "empty")
    public static void everyFormOpensAtEraFiveAndSlotsAtTheirEras(GameTestHelper h) {
        withDefaultPrices(() -> COMPLETE_ERA.forEach((id, complete) -> {
            PlayerData d = master(id);
            CharacterData c = d.getCharacter();
            h.assertTrue(BankaiEraGate.minEra(id) == 5, id + " form era");
            c.setPersonalEra(4);
            h.assertTrue(!BankaiEraGate.allows(c, id) && !TechniqueProgression.available(c, "bankai", 1)
                    && !ProgressionService.purchaseTechnique(d, "bankai", 1), id + " open at era 4");
            c.setPersonalEra(5);
            h.assertTrue(BankaiEraGate.allows(c, id) && TechniqueProgression.available(c, "bankai", 1)
                    && TechniqueProgression.available(c, "bankai", 2), id + " first stage at era 5");
            h.assertTrue(!TechniqueProgression.available(c, "bankai", 3) && !ProgressionService.purchaseTechnique(d, "bankai", 3), id + " slot 3 at era 5");
            var locked = PathModel.find(PathModel.build(d), "zanpakuto:bankai:3");
            h.assertTrue(locked.state() == PathModel.State.LOCKED && locked.reason() == PathModel.Reason.ERA && locked.requiresEra() == 6, id + " slot 3 entry " + locked.state());
            c.setPersonalEra(6);
            h.assertTrue(ProgressionService.purchaseTechnique(d, "bankai", 3), id + " slot 3 refused at era 6");
            c.setPersonalEra(complete - 1);
            h.assertTrue(!ProgressionService.canPurchaseTechnique(d, "bankai", 4) && PathModel.find(PathModel.build(d), "zanpakuto:bankai:4").requiresEra() == complete,
                    id + " slot 4 before era " + complete);
            c.setPersonalEra(complete);
            h.assertTrue(ProgressionService.purchaseTechnique(d, "bankai", 4), id + " slot 4 refused at era " + complete);
        }));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ownedSlotsAndExemptCharactersIgnoreTheEra(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData owned = master(CharacterData.BENIHIME);
            owned.getCharacter().setPersonalEra(9);
            h.assertTrue(ProgressionService.purchaseTechnique(owned, "bankai", 4), "Setup");
            owned.getCharacter().unlockTechnique("bankai", 3);
            owned.getCharacter().setPersonalEra(1);
            h.assertTrue(TechniqueProgression.usable(owned.getCharacter(), "bankai", 4), "Bought slot lost at era 1");
            h.assertTrue(TechniqueProgression.available(owned.getCharacter(), "bankai", 3), "Discovered slot lost at era 1");
            h.assertTrue(!TechniqueProgression.available(owned.getCharacter(), "bankai", 1), "An untouched slot must stay closed");

            PlayerData old = master(CharacterData.BENIHIME);
            old.getCharacter().migrateEra(1);
            h.assertTrue(old.getCharacter().getPersonalEra() == 1 && old.getCharacter().isBankaiExempt(CharacterData.BENIHIME), "Setup exempt");
            for (int slot = 1; slot <= 4; slot++)
                h.assertTrue(ProgressionService.purchaseTechnique(old, "bankai", slot), "Exempt character refused slot " + slot);
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void reachingTheEraOpensTheSlotByItself(GameTestHelper h) {
        withDefaultPrices(() -> {
            PlayerData d = master(CharacterData.RYUJIN);
            CharacterData c = d.getCharacter();
            c.setActiveForm("zanpakuto", "bankai");
            c.raisePersonalEra(5);
            TechniqueProgression.unlockEligible(c);
            h.assertTrue(!c.isTechniqueDiscovered("bankai", 4) && !TechniqueProgression.available(c, "bankai", 4), "Slot 4 discovered before its era");
            c.raisePersonalEra(7);
            h.assertTrue(TechniqueProgression.available(c, "bankai", 4) && !c.isTechniquePurchased("bankai", 4), "Slot 4 did not open with the era");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void untouchedSchemaOneFileBecomesTheShippedOne(GameTestHelper h) {
        try {
            Path dir = Files.createTempDirectory("prices");
            Path file = dir.resolve("prices.json");
            Files.writeString(file, SCHEMA_ONE);
            PriceTable.migrateFile(file, SCHEMA_ONE);
            h.assertTrue(Files.readString(file).equals(PriceTable.DEFAULT_JSON), "Migrated file " + Files.readString(file));
            h.assertTrue(Files.readString(dir.resolve("prices.json.schema1.bak")).equals(SCHEMA_ONE), "Backup missing");
            h.assertTrue(PriceTable.parse(SCHEMA_ONE).json().equals(PriceTable.parse(PriceTable.DEFAULT_JSON).json()), "In memory migration differs");
        } catch (IOException e) { throw new IllegalStateException(e); }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void customisedSchemaOneValuesStay(GameTestHelper h) {
        String custom = SCHEMA_ONE.replace("\"ryujin_jakka\": 7", "\"ryujin_jakka\": 8")
                .replace("[670, 890, 1120, 1340] } },\n      \"nozarashi\"", "[700, 890, 1120, 1500] } },\n      \"nozarashi\"")
                .replace("\"bankai\": 2230 }, \"slots\": { \"bankai\": [700", "\"bankai\": 2000 }, \"slots\": { \"bankai\": [700");
        try {
            Path file = Files.createTempDirectory("prices").resolve("prices.json");
            Files.writeString(file, custom);
            PriceTable.migrateFile(file, custom);
            JsonObject written = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            h.assertTrue(written.get("schema").getAsInt() == 2, "File not rewritten");
            for (var prices : new PriceTable.Prices[]{PriceTable.parse(custom), PriceTable.parse(written.toString())}) {
                h.assertTrue(prices.bankaiMinEra(CharacterData.RYUJIN) == 8 && prices.bankaiMinEra(CharacterData.BENIHIME) == 5, "Eras");
                h.assertTrue(prices.form(CharacterData.BENIHIME, "bankai") == 2000 && prices.form(CharacterData.NOZARASHI, "bankai") == 1200, "Form prices");
                h.assertTrue(prices.slot(CharacterData.BENIHIME, "bankai", 1) == 700 && prices.slot(CharacterData.BENIHIME, "bankai", 2) == 480
                        && prices.slot(CharacterData.BENIHIME, "bankai", 4) == 1500, "Slot prices");
                h.assertTrue(prices.bankaiSlotMinEra(CharacterData.SENBONZAKURA, 4) == 8, "Missing key without the shipped eras");
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void slotErasReachTheClientAndTheText(GameTestHelper h) {
        JsonObject root = JsonParser.parseString(PriceTable.DEFAULT_JSON).getAsJsonObject();
        JsonArray eras = new JsonArray();
        for (int value : new int[]{1, 5, 8, 10}) eras.add(value);
        root.getAsJsonObject("bankaiSlotMinEra").add(CharacterData.HYORINMARU, eras);
        var sent = PriceTable.parse(root.toString());
        var client = PriceTable.parse(sent.json());
        h.assertTrue(client.json().equals(sent.json()), "Client text does not round-trip");
        h.assertTrue(client.bankaiSlotMinEra(CharacterData.HYORINMARU, 1) == 5 && client.bankaiSlotMinEra(CharacterData.HYORINMARU, 4) == 10, "Slot eras lost or not floored");

        Component refusal = TechniqueRefusal.text(new TechniqueRefusal.Refusal(TechniqueRefusal.Reason.ERA, 7), 4);
        TranslatableContents text = (TranslatableContents) refusal.getContents();
        h.assertTrue(text.getKey().equals("message.bleachmod.refusal.era") && text.getArgs()[0].equals(7)
                && ((TranslatableContents) ((Component) text.getArgs()[1]).getContents()).getKey().equals("bleachmod.arc.7"), "Refusal text " + refusal);
        h.succeed();
    }
}
