package com.bleachmod.common.progression;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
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
    public static final String DEFAULT_JSON = """
            {
              "schema": 1,
              "comment": "SP prices. Sealed form is free. Bankai and its slots follow the era in which that Bankai opens (era 05 default, Ryujin era 07, Benihime and Nozarashi era 09).",
              "bankaiMinEra": { "default": 5, "senbonzakura": 5, "hyorinmaru": 5, "ryujin_jakka": 7, "benihime": 9, "nozarashi": 9 },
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
                  "ryujin_jakka": { "forms": { "bankai": 1650 }, "slots": { "bankai": [500, 660, 830, 990] } },
                  "benihime": { "forms": { "bankai": 2230 }, "slots": { "bankai": [670, 890, 1120, 1340] } },
                  "nozarashi": { "forms": { "bankai": 2230 }, "slots": { "bankai": [670, 890, 1120, 1340] } }
                }
              }
            }
            """;
    private static final int MAX_PRICE = 1_000_000;
    /** Code floor of the Bankai era gate: a prices.json value below it is raised to it. */
    public static final int MIN_BANKAI_ERA = 5;

    /** Parsed, validated table. {@code json} is the canonical text sent to clients. */
    public record Prices(JsonObject zanpakuto, JsonObject bankaiMinEra, String json) {
        /** Minimum personal era of a Bankai: identity entry (file over shipped), else "default", else {@link #MIN_BANKAI_ERA}; never below the floor. */
        public int bankaiMinEra(String identity) {
            JsonElement value = identity != null && bankaiMinEra.has(identity) ? bankaiMinEra.get(identity) : bankaiMinEra.get("default");
            return Math.max(MIN_BANKAI_ERA, value == null ? MIN_BANKAI_ERA : value.getAsInt());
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

    public static Prices prepare(MinecraftServer server) throws IOException {
        Path root = server.getWorldPath(LevelResource.ROOT).resolve(Reference.MOD_ID).resolve("progression");
        Files.createDirectories(root);
        Path file = root.resolve("prices.json");
        if (!Files.exists(file)) Files.writeString(file, DEFAULT_JSON);
        try {
            if (Files.size(file) > 65536) throw new IllegalArgumentException("File exceeds 64 KiB");
            return parse(Files.readString(file));
        } catch (Exception e) {
            throw new IOException(file + ": " + e.getMessage(), e);
        }
    }

    public static void installServer(Prices prices) { serverState = prices; }

    public static void replaceFromNetwork(String json) { clientState = parse(json); }

    public static void clearClient() { clientState = parse(DEFAULT_JSON); }

    public static String serialize() { return get().json(); }

    public static Prices parse(String text) {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        if (!root.has("schema") || root.get("schema").getAsInt() != 1) throw new IllegalArgumentException("Unsupported prices schema");
        for (String key : root.keySet())
            if (!Set.of("schema", "comment", "zanpakuto", "bankaiMinEra").contains(key)) throw new IllegalArgumentException("Unknown key " + key);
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
        // Lenient: the key is optional (older prices.json files). A missing key or identity keeps the shipped era
        // (Ryujin 7, Benihime and Nozarashi 9), so an old file never opens a late Bankai at era 5.
        JsonObject minEra = JsonParser.parseString(DEFAULT_JSON).getAsJsonObject().getAsJsonObject("bankaiMinEra").deepCopy();
        if (root.has("bankaiMinEra")) {
            JsonObject source = root.getAsJsonObject("bankaiMinEra");
            for (String identity : source.keySet()) {
                if (!"default".equals(identity) && (!CharacterData.knownIdentity(identity) || CharacterData.ASAUCHI.equals(identity)))
                    throw new IllegalArgumentException("bankaiMinEra: unknown identity " + identity);
                JsonElement value = source.get(identity);
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || value.getAsDouble() != Math.rint(value.getAsDouble())
                        || value.getAsDouble() > 1000)
                    throw new IllegalArgumentException("bankaiMinEra." + identity + ": invalid era " + value);
                minEra.addProperty(identity, Math.max(MIN_BANKAI_ERA, value.getAsInt()));
            }
        }
        JsonObject canonical = new JsonObject();
        canonical.addProperty("schema", 1);
        canonical.add("bankaiMinEra", minEra);
        canonical.add("zanpakuto", zanpakuto);
        return new Prices(zanpakuto, minEra, canonical.toString());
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
