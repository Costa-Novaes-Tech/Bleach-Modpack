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
            } else if (Files.exists(path) && onlyMissesBundledAdditions(path, json)) {
                // Updates only untouched copies: SP prizes (phase 1.4 c), objective checkpoints and the branched
                // Soul Society arrival arrived after worlds copied the catalog.
                String suffix = missesRewards(path, json) ? ".pre-rewards.bak"
                        : holdsQueuedPrerequisites(path, json) ? ".pre-branch.bak" : ".pre-checkpoints.bak";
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
    private static boolean holdsQueuedPrerequisites(Path path, JsonObject bundled) {
        try {
            JsonObject old = queued(bundled);
            return old != null && old.get("prerequisites").equals(
                    JsonParser.parseString(Files.readString(path)).getAsJsonObject().get("prerequisites"));
        } catch (Exception malformed) {
            return false;
        }
    }
    /**
     * Soul Society quests 3 to 7 used to be a queue; 5, 6 and 7 now branch. Returns the bundled quest with the
     * prerequisite it had before (only the quest right before it), or null when it never changed.
     */
    private static JsonObject queued(JsonObject bundled) {
        var story = bundled.getAsJsonObject("story");
        if (story == null || !java.util.Set.of("MAIN-SS-03B", "MAIN-SS-04", "MAIN-SS-05").contains(story.get("id").getAsString()))
            return null;
        JsonObject old = bundled.deepCopy();
        var conditions = new com.google.gson.JsonArray();
        for (var entry : old.getAsJsonObject("prerequisites").getAsJsonArray("conditions"))
            if (!"SAGA_QUEST".equals(entry.getAsJsonObject().get("type").getAsString())) conditions.add(entry);
        var previous = new JsonObject();
        previous.addProperty("type", "SAGA_QUEST");
        previous.addProperty("sagaId", "shinigami_soul_society");
        previous.addProperty("questId", bundled.get("id").getAsInt() - 1);
        conditions.add(previous);
        old.getAsJsonObject("prerequisites").add("conditions", conditions);
        return old;
    }
    /**
     * True when the world copy differs from the bundled quest only in things the bundle changed later:
     * an empty reward list, missing {@code checkpoint} flags on objectives and/or the queued prerequisites.
     * Any other edit keeps it untouched.
     */
    static boolean onlyMissesBundledAdditions(Path path, JsonObject bundled) {
        try {
            JsonObject world = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (world.equals(bundled)) return false;
            boolean changed = false;
            if (holdsQueuedPrerequisites(path, bundled)) {
                world.add("prerequisites", bundled.get("prerequisites").deepCopy());
                changed = true;
            }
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
            // Worlds copied before the SP prizes and checkpoint flags (phase 1.4 c/d) hold the legacy stage without them.
            var withoutAdditions = expected.deepCopy();
            withoutAdditions.add("rewards", new com.google.gson.JsonArray());
            withoutAdditions.getAsJsonArray("objectives").forEach(o -> o.getAsJsonObject().remove("checkpoint"));
            var candidates = new java.util.ArrayList<>(java.util.List.of(expected, withoutAdditions));
            for (var candidate : java.util.List.of(expected, withoutAdditions)) {
                var beforeBranch = queued(candidate);
                if (beforeBranch != null) candidates.add(beforeBranch);
            }
            for (var candidate : candidates) {
                var old = QuestParser.parseQuest(candidate, sagaId);
                if (!json.has("title") ? JsonParser.parseString(old.progressDefinition()).equals(json)
                        : old.toJson().equals(QuestParser.parseQuest(json, sagaId).toJson())) return true;
            }
            return false;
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
