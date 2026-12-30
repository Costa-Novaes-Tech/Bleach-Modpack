package com.bleachmod.common.order;

import com.bleachmod.Reference;
import com.bleachmod.common.order.OrderTemplate.EnemySpec;
import com.bleachmod.common.util.ResourceIds;
import com.bleachmod.entity.HollowVariant;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.util.thread.EffectiveSide;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Order templates. Shipped files are copied once to {@code <save>/bleachmod/orders/}; administrator edits survive.
 * Same life cycle as {@code PriceTable}: {@link #prepare} validates, {@link #installServer} publishes,
 * {@link #installClient} applies the {@link #serialize()} text received from the server.
 */
public final class OrderTemplateRegistry {
    /** Shipped file names (one template each), also the resource names under data/bleachmod/orders. */
    public static final List<String> SHIPPED = List.of("purification.json", "plus_rescue.json", "pack.json", "fleeing.json", "resolved.json", "gillian.json");
    private static final int MAX_FILE_BYTES = 65536;

    /** Parsed templates; {@code json} is the canonical array text sent to clients. */
    public record Loaded(Map<String, OrderTemplate> templates, String json) {}

    private static volatile Loaded serverState, clientState, bundledState;

    private OrderTemplateRegistry() {}

    private static Loaded state() {
        Loaded state = EffectiveSide.get().isServer() ? serverState : clientState;
        return state != null ? state : bundledDefaults();
    }

    private static Loaded bundledDefaults() {
        Loaded cached = bundledState;
        if (cached == null) {
            try {
                cached = bundled();
            } catch (IOException e) {
                throw new IllegalStateException("Shipped order templates are invalid: " + e.getMessage(), e);
            }
            bundledState = cached;
        }
        return cached;
    }

    @javax.annotation.Nullable
    public static OrderTemplate get(String id) { return state().templates().get(id); }

    public static Collection<OrderTemplate> all() { return state().templates().values(); }

    /** Ordinary templates first, so whoever wants "the" template of a type never gets a rare one. */
    public static List<OrderTemplate> byType(OrderType type) {
        List<OrderTemplate> list = new ArrayList<>();
        for (OrderTemplate template : all()) if (template.type() == type) list.add(template);
        list.sort(java.util.Comparator.<OrderTemplate, Boolean>comparing(template -> template.foe() != null).thenComparing(OrderTemplate::id));
        return list;
    }

    public static String serialize() { return state().json(); }

    /** Templates straight from the shipped resources (no save involved). */
    public static Loaded bundled() throws IOException {
        Map<String, OrderTemplate> map = new LinkedHashMap<>();
        for (String name : SHIPPED) {
            try (InputStream in = OrderTemplateRegistry.class.getResourceAsStream("/data/bleachmod/orders/" + name)) {
                if (in == null) throw new IOException(name + ": missing shipped template");
                add(map, parseFile(name, new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            }
        }
        return build(map);
    }

    /** Copies missing shipped files into the save and parses everything found in the folder. */
    public static Loaded prepare(MinecraftServer server) throws IOException {
        Path root = server.getWorldPath(LevelResource.ROOT).resolve(Reference.MOD_ID).resolve("orders");
        Files.createDirectories(root);
        for (String name : SHIPPED) {
            Path file = root.resolve(name);
            if (Files.exists(file)) continue;
            try (InputStream in = OrderTemplateRegistry.class.getResourceAsStream("/data/bleachmod/orders/" + name)) {
                if (in == null) throw new IOException(name + ": missing shipped template");
                Files.write(file, in.readAllBytes());
            }
        }
        List<Path> files;
        try (var stream = Files.list(root)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
        }
        Map<String, OrderTemplate> map = new LinkedHashMap<>();
        for (Path file : files) {
            if (Files.size(file) > MAX_FILE_BYTES) throw new IOException(file.getFileName() + ": file exceeds 64 KiB");
            add(map, parseFile(file.getFileName().toString(), Files.readString(file)));
        }
        return build(map);
    }

    public static void installServer(Loaded loaded) { serverState = loaded; }

    /** Applies the text of {@link #serialize()}; a malformed text keeps the previous client state. */
    public static void installClient(String json) {
        try {
            Map<String, OrderTemplate> map = new LinkedHashMap<>();
            for (JsonElement element : JsonParser.parseString(json).getAsJsonArray())
                add(map, List.of(parseTemplate(element.getAsJsonObject(), "sync")));
            clientState = build(map);
        } catch (Exception e) {
            com.bleachmod.BleachMod.LOGGER.warn("Ignoring invalid order template sync: {}", e.getMessage());
        }
    }

    public static void clearClient() { clientState = null; }

    private static void add(Map<String, OrderTemplate> map, List<OrderTemplate> parsed) throws IOException {
        for (OrderTemplate template : parsed) {
            if (map.put(template.id(), template) != null) throw new IOException("duplicate order template id " + template.id());
        }
    }

    private static Loaded build(Map<String, OrderTemplate> map) {
        JsonArray array = new JsonArray();
        for (OrderTemplate template : map.values()) array.add(template.toJson());
        return new Loaded(Map.copyOf(map), array.toString());
    }

    private static List<OrderTemplate> parseFile(String name, String text) throws IOException {
        List<OrderTemplate> list = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(text);
            if (root.isJsonArray()) for (JsonElement element : root.getAsJsonArray()) list.add(parseTemplate(element.getAsJsonObject(), name));
            else list.add(parseTemplate(root.getAsJsonObject(), name));
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(name + ": " + e.getMessage(), e);
        }
        return list;
    }

    /** Parses and validates one template. {@code source} (file name) prefixes every error. */
    public static OrderTemplate parseTemplate(JsonObject json, String source) throws IOException {
        try {
            String id = string(json, "id");
            OrderType type = OrderType.fromId(string(json, "type"));
            if (type == null) throw new IOException(source + ": unknown order type " + json.get("type"));
            int minEra = integer(json, "minEra", 1, 0), maxEra = integer(json, "maxEra", 99, 0);
            if (maxEra < minEra) throw new IOException(source + ": maxEra below minEra");
            int weight = integer(json, "weight", 1, 0);
            List<EnemySpec> enemies = new ArrayList<>();
            if (json.has("enemies")) {
                for (JsonElement element : json.getAsJsonArray("enemies")) {
                    JsonObject e = element.getAsJsonObject();
                    String entity = string(e, "entity");
                    var location = ResourceIds.parse(entity);
                    if (location == null || !ForgeRegistries.ENTITY_TYPES.containsKey(location))
                        throw new IOException(source + ": unknown entity " + entity);
                    String variant = e.has("variant") && !e.get("variant").isJsonNull() ? e.get("variant").getAsString() : null;
                    if (variant != null && java.util.Arrays.stream(HollowVariant.values()).noneMatch(v -> v.id.equals(variant)))
                        throw new IOException(source + ": unknown variant " + variant);
                    int min = integer(e, "min", 1, 0), max = integer(e, "max", min, 0);
                    if (max < min) throw new IOException(source + ": enemy max below min");
                    enemies.add(new EnemySpec(entity, variant, min, max));
                }
            }
            return new OrderTemplate(id, type, minEra, maxEra, weight, List.copyOf(enemies),
                    integer(json, "sp", 0, 0), integer(json, "fragments", 0, 0),
                    integer(json, "offerTicks", OrderTemplate.DEFAULT_OFFER_TICKS, 1), integer(json, "durationTicks", 0, 0),
                    integer(json, "areaRadius", OrderTemplate.DEFAULT_AREA_RADIUS, 1),
                    json.has("peacefulAllowed") && json.get("peacefulAllowed").getAsBoolean(),
                    integer(json, "plusChainTicks", OrderTemplate.DEFAULT_PLUS_CHAIN_TICKS, 0),
                    json.has("foe") && !json.get("foe").isJsonNull() ? string(json, "foe") : null, integer(json, "dailyLimit", 0, 0));
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IOException(source + ": " + e.getMessage(), e);
        }
    }

    private static String string(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) throw new IllegalArgumentException("missing field " + key);
        return json.get(key).getAsString();
    }

    private static int integer(JsonObject json, String key, int fallback, int min) {
        if (!json.has(key)) return fallback;
        int value = json.get(key).getAsInt();
        if (value < min) throw new IllegalArgumentException(key + " below " + min);
        return value;
    }
}
