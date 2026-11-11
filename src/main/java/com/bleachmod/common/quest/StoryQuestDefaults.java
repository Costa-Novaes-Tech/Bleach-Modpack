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
            int id = json.get("id").getAsInt();
            if (json.has("version") && json.get("version").getAsInt() == 2 && Files.exists(path) && needsStagedMigration(path, sagaId, id, json)) {
                Path backup = path.resolveSibling(path.getFileName() + ".pre-stages.bak");
                if (!Files.exists(backup)) Files.copy(path, backup);
                replaceDefinition(path, json);
            } else write(path, json);
        }
    }
    private static boolean needsStagedMigration(Path path, String sagaId, int id, JsonObject current) throws IOException {
        var previous = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        if ("shinigami_substitute".equals(sagaId) && id == 1) return RukiaOpeningQuest.legacyDefinition(previous);
        if ("shinigami_substitute".equals(sagaId) && id == 2) return RukiaOpeningQuest.legacyOrihimeDefinition(previous);
        return matchesLegacyStages(previous, sagaId, current);
    }
    static boolean matchesLegacyStages(JsonObject json, Quest quest) {
        try {
            for (var entry : bundled().getAsJsonArray("quests")) {
                var current = entry.getAsJsonObject();
                if (quest.getSagaId().equals(current.get("sagaId").getAsString()) && quest.getNumericId() == current.get("id").getAsInt())
                    return QuestParser.parseQuest(current, quest.getSagaId()).progressDefinition().equals(quest.progressDefinition())
                            && matchesLegacyStages(json, quest.getSagaId(), current);
            }
        } catch (IOException | RuntimeException error) { return false; }
        return false;
    }
    private static boolean matchesLegacyStages(JsonObject json, String sagaId, JsonObject current) {
        try {
            if (!current.has("version") || current.get("version").getAsInt() != 2) return false;
            var expected = current.deepCopy();
            expected.addProperty("version", 1);
            if ("MAIN-SS-02".equals(current.getAsJsonObject("story").get("id").getAsString())) {
                var objectives = new com.google.gson.JsonArray();
                objectives.add(new com.bleachmod.common.quest.objectives.StoryObjective(
                        com.bleachmod.common.quest.objectives.StoryObjective.Action.SPHERE_AND_LAUNCH,
                        "bleachmod.story.ss_02.objective").toJson());
                expected.add("objectives", objectives);
            } else expected.getAsJsonArray("objectives").remove(0);
            var old = QuestParser.parseQuest(expected, sagaId);
            if (!json.has("title")) return JsonParser.parseString(old.progressDefinition()).equals(json);
            return old.toJson().equals(QuestParser.parseQuest(json, sagaId).toJson());
        } catch (RuntimeException error) { return false; }
    }
    private static void replaceDefinition(Path path, JsonObject json) throws IOException {
        Path temporary = Files.createTempFile(path.getParent(), path.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporary, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temporary); }
    }
    private static void write(Path path, JsonObject json) throws IOException {
        if (Files.exists(path)) return;
        Files.createDirectories(path.getParent());
        Files.writeString(path, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW);
    }
}
