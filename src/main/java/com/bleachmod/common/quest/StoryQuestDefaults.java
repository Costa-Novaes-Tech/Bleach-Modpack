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
            } else if (Files.exists(path) && onlyMissesRewards(path, json)) {
                // Phase 1.4 c: SP prizes arrived after worlds copied the catalog. Update only untouched copies.
                Path backup = path.resolveSibling(path.getFileName() + ".pre-rewards.bak");
                if (!Files.exists(backup)) Files.copy(path, backup);
                Files.writeString(path, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8);
            } else write(path, json);
        }
    }
    /** True when the world copy equals the bundled quest except for an empty reward list. */
    static boolean onlyMissesRewards(Path path, JsonObject bundled) {
        if (!bundled.has("rewards") || bundled.getAsJsonArray("rewards").isEmpty()) return false;
        try {
            JsonObject world = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (world.has("rewards") && !world.getAsJsonArray("rewards").isEmpty()) return false;
            world.add("rewards", bundled.getAsJsonArray("rewards").deepCopy());
            return world.equals(bundled);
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
