package com.bleachmod.common.progression;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * SP prices of the Zanpakuto kit (Docs/planejamento/orcamento-sp-2026-12-18.md, section 3).
 * Lives in {@code <save>/bleachmod/progression/prices.json} so playtests can recalibrate without a
 * rebuild. An identity entry overrides the default only where it names a value: the Bankai price
 * follows the era in which that Bankai becomes available (O-D2).
 */
public final class PriceTable {
    public static final List<String> FORMS = List.of("sealed", "shikai", "bankai");
    private static final Set<String> PURCHASABLE_FORMS = Set.of("shikai", "bankai");
    /** Version of prices.json; version 1 files are migrated, see {@link #upgrade}. */
    public static final int SCHEMA = 2;
    private static final String COMMENT = "SP prices. Sealed form is free. Every Bankai opens in era 05, still incomplete: techniques 1 and 2 in era 05, technique 3 in era 06, technique 4 in the era of the complete form (bankaiSlotMinEra).";
    private static final String COMMENT_V1 = "SP prices. Sealed form is free. Bankai and its slots follow the era in which that Bankai opens (era 05 default, Ryujin era 07, Benihime and Nozarashi era 09).";
    public static final String DEFAULT_JSON = """
            {
              "schema": 2,
              "comment": "%s",
              "bankaiMinEra": { "default": 5, "senbonzakura": 5, "hyorinmaru": 5, "ryujin_jakka": 5, "benihime": 5, "nozarashi": 5 },
              "bankaiSlotMinEra": {
                "default": [5, 5, 6, 9],
                "ryujin_jakka": [5, 5, 6, 7],
                "senbonzakura": [5, 5, 6, 8],
                "hyorinmaru": [5, 5, 6, 9],
                "benihime": [5, 5, 6, 9],
                "nozarashi": [5, 5, 6, 9]
              },
              "zanpakuto": {
                "default": {
                  "forms": { "shikai": 200, "bankai": 1200 },
                  "slots": {
                    "sealed": [40, 60, 80, 100],
                    "shikai": [80, 120, 160, 200],
                    "bankai": [360, 480, 600, 720]
                  }
                },
                "identities": {
                  "ryujin_jakka": { "slots": { "bankai": [360, 480, 600, 990] } },
                  "benihime": { "slots": { "bankai": [360, 480, 600, 1340] } },
                  "nozarashi": { "slots": { "bankai": [360, 480, 600, 1340] } }
                }
              }
            }
            """.formatted(COMMENT);
    private static final int MAX_PRICE = 1_000_000;
    /** Code floor of the Bankai era gate: a prices.json value below it is raised to it. */
    public static final int MIN_BANKAI_ERA = 5;

    /** Parsed, validated table. {@code json} is the canonical text sent to clients. */
    public record Prices(JsonObject zanpakuto, JsonObject bankaiMinEra, JsonObject bankaiSlotMinEra, String json) {
        /** Minimum personal era of a Bankai: identity entry (file over shipped), else "default", else {@link #MIN_BANKAI_ERA}; never below the floor. */
        public int bankaiMinEra(String identity) {
            JsonElement value = identity != null && bankaiMinEra.has(identity) ? bankaiMinEra.get(identity) : bankaiMinEra.get("default");
            return Math.max(MIN_BANKAI_ERA, value == null ? MIN_BANKAI_ERA : value.getAsInt());
        }

        /** Minimum personal era of a Bankai technique slot (1 to 4): identity entry, else "default"; never below the floor. */
        public int bankaiSlotMinEra(String identity, int slot) {
            if (slot < 1 || slot > 4) return MIN_BANKAI_ERA;
            JsonArray values = bankaiSlotMinEra.getAsJsonArray(identity != null && bankaiSlotMinEra.has(identity) ? identity : "default");
            return Math.max(MIN_BANKAI_ERA, values.get(slot - 1).getAsInt());
        }

        public int form(String identity, String form) {
            if ("sealed".equals(form)) return 0;
            return lookup(identity, "forms", form, -1);
        }

        public int slot(String identity, String form, int slot) {
            if (slot < 1 || slot > 4) return -1;
            return lookup(identity, "slots", form, slot - 1);
        }

        private int lookup(String identity, String section, String key, int index) {
            JsonObject identities = zanpakuto.getAsJsonObject("identities");
            if (identity != null && identities.has(identity)) {
                int value = read(identities.getAsJsonObject(identity), section, key, index);
                if (value >= 0) return value;
            }
            return read(zanpakuto.getAsJsonObject("default"), section, key, index);
        }

        private static int read(JsonObject kit, String section, String key, int index) {
            if (!kit.has(section) || !kit.getAsJsonObject(section).has(key)) return -1;
            JsonElement value = kit.getAsJsonObject(section).get(key);
            return index < 0 ? value.getAsInt() : value.getAsJsonArray().get(index).getAsInt();
        }
    }

    private static volatile Prices serverState = parse(DEFAULT_JSON), clientState = parse(DEFAULT_JSON);

    private PriceTable() {}

    public static Prices get() { return EffectiveSide.get().isServer() ? serverState : clientState; }

    public static int form(String identity, String form) { return get().form(identity, form); }

    public static int slot(String identity, String form, int slot) { return get().slot(identity, form, slot); }

    public static int bankaiMinEra(String identity) { return get().bankaiMinEra(identity); }

    public static int bankaiSlotMinEra(String identity, int slot) { return get().bankaiSlotMinEra(identity, slot); }

    public static Prices prepare(MinecraftServer server) throws IOException {
        Path root = server.getWorldPath(LevelResource.ROOT).resolve(Reference.MOD_ID).resolve("progression");
        Files.createDirectories(root);
        Path file = root.resolve("prices.json");
        if (!Files.exists(file)) Files.writeString(file, DEFAULT_JSON);
        try {
            if (Files.size(file) > 65536) throw new IllegalArgumentException("File exceeds 64 KiB");
            String text = Files.readString(file);
            Prices prices = parse(text);
            migrateFile(file, text);
            return prices;
        } catch (Exception e) {
            throw new IOException(file + ": " + e.getMessage(), e);
        }
    }

    /** Rewrites a version 1 file of the world as version 2, keeping the original next to it. */
    public static void migrateFile(Path file, String text) throws IOException {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        if (root.get("schema").getAsInt() != 1) return;
        Path backup = file.resolveSibling(file.getFileName() + ".schema1.bak");
        if (!Files.exists(backup)) Files.copy(file, backup);
        upgrade(root);
        // An untouched file becomes the shipped one; a customised one keeps its values.
        Files.writeString(file, parse(root.toString()).json().equals(parse(DEFAULT_JSON).json())
                ? DEFAULT_JSON : new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root));
    }

    /**
     * Version 1 to 2 (two stage Bankai), on a valid file: every value still equal to the old shipped one moves to the
     * new shipped one, customised values stay and missing era keys get the shipped values.
     */
    private static void upgrade(JsonObject root) {
        JsonObject shipped = JsonParser.parseString(DEFAULT_JSON).getAsJsonObject();
        root.addProperty("schema", SCHEMA);
        if (root.has("comment") && root.get("comment").isJsonPrimitive() && COMMENT_V1.equals(root.get("comment").getAsString()))
            root.addProperty("comment", COMMENT);
        for (String key : new String[]{"bankaiMinEra", "bankaiSlotMinEra"}) {
            if (!root.has(key)) root.add(key, new JsonObject());
            JsonObject eras = root.getAsJsonObject(key);
            shipped.getAsJsonObject(key).asMap().forEach((identity, value) -> { if (!eras.has(identity)) eras.add(identity, value); });
        }
        JsonObject minEra = root.getAsJsonObject("bankaiMinEra");
        oldEra(minEra, CharacterData.RYUJIN, 7);
        oldEra(minEra, CharacterData.BENIHIME, 9);
        oldEra(minEra, CharacterData.NOZARASHI, 9);
        JsonObject zanpakuto = root.getAsJsonObject("zanpakuto");
        JsonObject defaults = zanpakuto.getAsJsonObject("default");
        oldPrices(zanpakuto, defaults, CharacterData.RYUJIN, 1650, 500, 660, 830);
        oldPrices(zanpakuto, defaults, CharacterData.BENIHIME, 2230, 670, 890, 1120);
        oldPrices(zanpakuto, defaults, CharacterData.NOZARASHI, 2230, 670, 890, 1120);
    }

    private static void oldEra(JsonObject eras, String identity, int old) {
        JsonElement value = eras.get(identity);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() && value.getAsDouble() == old)
            eras.addProperty(identity, MIN_BANKAI_ERA);
    }

    /** Old shipped Bankai form and slot 1 to 3 prices become the file's default ones; slot 4 keeps its price. */
    private static void oldPrices(JsonObject zanpakuto, JsonObject defaults, String identity, int form, int... slots) {
        if (!zanpakuto.has("identities") || !zanpakuto.getAsJsonObject("identities").has(identity)) return;
        JsonObject kit = zanpakuto.getAsJsonObject("identities").getAsJsonObject(identity);
        if (kit.has("forms")) {
            JsonObject forms = kit.getAsJsonObject("forms");
            if (forms.has("bankai") && forms.get("bankai").getAsInt() == form) forms.remove("bankai");
            if (forms.size() == 0) kit.remove("forms");
        }
        if (!kit.has("slots") || !kit.getAsJsonObject("slots").has("bankai")) return;
        JsonArray values = kit.getAsJsonObject("slots").getAsJsonArray("bankai");
        for (int i = 0; i < slots.length; i++)
            if (values.get(i).getAsInt() == slots[i]) values.set(i, defaults.getAsJsonObject("slots").getAsJsonArray("bankai").get(i));
    }

    public static void installServer(Prices prices) { serverState = prices; }

    public static void replaceFromNetwork(String json) { clientState = parse(json); }

    public static void clearClient() { clientState = parse(DEFAULT_JSON); }

    public static String serialize() { return get().json(); }

    public static Prices parse(String text) {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        int schema = root.has("schema") ? root.get("schema").getAsInt() : 0;
        if (schema != 1 && schema != SCHEMA) throw new IllegalArgumentException("Unsupported prices schema");
        for (String key : root.keySet())
            if (!Set.of("schema", "comment", "zanpakuto", "bankaiMinEra", "bankaiSlotMinEra").contains(key))
                throw new IllegalArgumentException("Unknown key " + key);
        JsonObject zanpakuto = root.getAsJsonObject("zanpakuto");
        if (zanpakuto == null || !zanpakuto.has("default")) throw new IllegalArgumentException("Missing zanpakuto.default");
        if (!zanpakuto.has("identities")) zanpakuto.add("identities", new JsonObject());
        for (String key : zanpakuto.keySet())
            if (!Set.of("default", "identities").contains(key)) throw new IllegalArgumentException("Unknown key zanpakuto." + key);
        validateKit("default", zanpakuto.getAsJsonObject("default"), true);
        JsonObject identities = zanpakuto.getAsJsonObject("identities");
        for (String identity : identities.keySet()) {
            if (!CharacterData.knownIdentity(identity) || CharacterData.ASAUCHI.equals(identity))
                throw new IllegalArgumentException("Unknown identity " + identity);
            validateKit(identity, identities.getAsJsonObject(identity), false);
        }
        if (schema == 1) upgrade(root);
        // Lenient: both era keys are optional. A missing key or identity keeps the shipped eras.
        JsonObject shipped = JsonParser.parseString(DEFAULT_JSON).getAsJsonObject();
        JsonObject minEra = shipped.getAsJsonObject("bankaiMinEra");
        if (root.has("bankaiMinEra")) {
            JsonObject source = root.getAsJsonObject("bankaiMinEra");
            for (String identity : source.keySet())
                minEra.addProperty(identity, era("bankaiMinEra", identity, source.get(identity)));
        }
        JsonObject slotEra = shipped.getAsJsonObject("bankaiSlotMinEra");
        if (root.has("bankaiSlotMinEra")) {
            JsonObject source = root.getAsJsonObject("bankaiSlotMinEra");
            for (String identity : source.keySet()) {
                JsonElement value = source.get(identity);
                if (!value.isJsonArray() || value.getAsJsonArray().size() != 4)
                    throw new IllegalArgumentException("bankaiSlotMinEra." + identity + ": expected 4 eras");
                JsonArray floored = new JsonArray();
                for (JsonElement slot : value.getAsJsonArray()) floored.add(era("bankaiSlotMinEra", identity, slot));
                slotEra.add(identity, floored);
            }
        }
        JsonObject canonical = new JsonObject();
        canonical.addProperty("schema", SCHEMA);
        canonical.add("bankaiMinEra", minEra);
        canonical.add("bankaiSlotMinEra", slotEra);
        canonical.add("zanpakuto", zanpakuto);
        return new Prices(zanpakuto, minEra, slotEra, canonical.toString());
    }

    /** A validated era of one of the two era tables, raised to the floor. */
    private static int era(String table, String identity, JsonElement value) {
        if (!"default".equals(identity) && (!CharacterData.knownIdentity(identity) || CharacterData.ASAUCHI.equals(identity)))
            throw new IllegalArgumentException(table + ": unknown identity " + identity);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || value.getAsDouble() != Math.rint(value.getAsDouble())
                || value.getAsDouble() > 1000)
            throw new IllegalArgumentException(table + "." + identity + ": invalid era " + value);
        return Math.max(MIN_BANKAI_ERA, value.getAsInt());
    }

    private static void validateKit(String name, JsonObject kit, boolean complete) {
        for (String key : kit.keySet())
            if (!Set.of("forms", "slots").contains(key)) throw new IllegalArgumentException(name + ": unknown key " + key);
        JsonObject forms = kit.has("forms") ? kit.getAsJsonObject("forms") : new JsonObject();
        JsonObject slots = kit.has("slots") ? kit.getAsJsonObject("slots") : new JsonObject();
        for (String form : forms.keySet()) {
            if (!PURCHASABLE_FORMS.contains(form)) throw new IllegalArgumentException(name + ": form " + form + " has no price");
            price(name + "." + form, forms.get(form));
        }
        for (String form : slots.keySet()) {
            if (!FORMS.contains(form)) throw new IllegalArgumentException(name + ": unknown form " + form);
            JsonArray values = slots.getAsJsonArray(form);
            if (values == null || values.size() != 4) throw new IllegalArgumentException(name + "." + form + ": expected 4 slot prices");
            for (JsonElement value : values) price(name + "." + form, value);
        }
        if (complete && (!forms.keySet().containsAll(PURCHASABLE_FORMS) || !slots.keySet().containsAll(FORMS)))
            throw new IllegalArgumentException(name + ": default must price shikai, bankai and every slot");
    }

    private static void price(String name, JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw new IllegalArgumentException(name + ": price must be a number");
        double number = value.getAsDouble();
        if (number != Math.rint(number) || number < 1 || number > MAX_PRICE) throw new IllegalArgumentException(name + ": invalid price " + value);
    }
}
