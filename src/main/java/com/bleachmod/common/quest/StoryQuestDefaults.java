package com.bleachmod.common.quest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Bundled authored content is copied once; administrator edits and existing player records survive. */
public final class StoryQuestDefaults {
    private StoryQuestDefaults() {}
    public static JsonObject bundled() throws IOException {
        try (InputStream input = StoryQuestDefaults.class.getResourceAsStream("/data/bleachmod/quests/story_catalog.json")) {
            if (input == null) throw new IOException("Missing story catalog");
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
    public static void writeIfMissing(Path root) throws IOException {
        JsonObject catalog = bundled();
        for (var entry : catalog.getAsJsonArray("sagas")) {
            Saga saga = Saga.fromJson(entry.getAsJsonObject());
            write(root.resolve("sagas").resolve(saga.getId() + ".json"), entry.getAsJsonObject());
        }
        for (var entry : catalog.getAsJsonArray("quests")) {
            JsonObject json = entry.getAsJsonObject().deepCopy();
            String sagaId = json.remove("sagaId").getAsString();
            Path path = root.resolve("quests").resolve(sagaId).resolve(String.format("%02d.json", json.get("id").getAsInt()));
            if ("shinigami_substitute".equals(sagaId) && json.get("id").getAsInt() == 1 && Files.exists(path)
                    && RukiaOpeningQuest.legacyDefinition(JsonParser.parseString(Files.readString(path)).getAsJsonObject())) {
                Path backup = path.resolveSibling(path.getFileName() + ".pre-stages.bak");
                if (!Files.exists(backup)) Files.copy(path, backup);
                Files.writeString(path, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8);
            } else if (Files.exists(path) && onlyMissesBundledAdditions(path, json)) {
                // Updates only untouched copies: SP prizes (phase 1.4 c) and objective checkpoints arrived after worlds copied the catalog.
                String suffix = missesRewards(path, json) ? ".pre-rewards.bak" : ".pre-checkpoints.bak";
                Path backup = path.resolveSibling(path.getFileName() + suffix);
                if (!Files.exists(backup)) Files.copy(path, backup);
                Files.writeString(path, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8);
            } else write(path, json);
        }
    }
    /** True when the bundled quest has rewards and the world copy has none. */
    private static boolean missesRewards(Path path, JsonObject bundled) {
        try {
            JsonObject world = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            return bundled.has("rewards") && !bundled.getAsJsonArray("rewards").isEmpty()
                    && (!world.has("rewards") || world.getAsJsonArray("rewards").isEmpty());
        } catch (Exception malformed) {
            return false;
        }
    }
    /**
     * True when the world copy differs from the bundled quest only in fields the bundle added later:
     * an empty reward list and/or missing {@code checkpoint} flags on objectives. Any other edit keeps it untouched.
     */
    static boolean onlyMissesBundledAdditions(Path path, JsonObject bundled) {
        try {
            JsonObject world = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (world.equals(bundled)) return false;
            boolean changed = false;
            if (bundled.has("rewards") && !bundled.getAsJsonArray("rewards").isEmpty()
                    && (!world.has("rewards") || world.getAsJsonArray("rewards").isEmpty())) {
                world.add("rewards", bundled.getAsJsonArray("rewards").deepCopy());
                changed = true;
            }
            if (world.has("objectives") && bundled.has("objectives")
                    && world.getAsJsonArray("objectives").size() == bundled.getAsJsonArray("objectives").size()) {
                var worldObjectives = world.getAsJsonArray("objectives");
                var bundledObjectives = bundled.getAsJsonArray("objectives");
                for (int i = 0; i < worldObjectives.size(); i++) {
                    JsonObject w = worldObjectives.get(i).getAsJsonObject(), b = bundledObjectives.get(i).getAsJsonObject();
                    if (!w.has("checkpoint") && b.has("checkpoint")) { w.add("checkpoint", b.get("checkpoint")); changed = true; }
                }
            }
            return changed && world.equals(bundled);
        } catch (Exception malformed) {
            return false;
        }
    }
    private static void write(Path path, JsonObject json) throws IOException {
        if (Files.exists(path)) return;
        Files.createDirectories(path.getParent());
        Files.writeString(path, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW);
    }
}
