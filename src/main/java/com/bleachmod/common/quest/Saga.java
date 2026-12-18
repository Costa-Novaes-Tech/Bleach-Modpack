package com.bleachmod.common.quest;

import com.google.gson.JsonObject;

public class Saga {
    private String id;
    private String name;
    private String previousSaga = "";
    private String questFolder;
    private String completionQuest = "";
    /** Campaign era of this saga (0 = none). Completing its completion quest raises the personal era to era + 1. */
    private int era;
    public int getEra() { return era; }
    public void setEra(int value) { era = Math.max(0, value); }
    public String getCompletionQuest() { return completionQuest; }
    public void setCompletionQuest(String value) { completionQuest = value; }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPreviousSaga() {
        return previousSaga;
    }

    public void setPreviousSaga(String previousSaga) {
        this.previousSaga = previousSaga == null ? "" : previousSaga;
    }

    public String getQuestFolder() {
        return questFolder;
    }

    public void setQuestFolder(String questFolder) {
        this.questFolder = questFolder;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        json.addProperty("name", name);
        JsonObject requirements = new JsonObject();
        requirements.addProperty("previousSaga", previousSaga);
        if (!completionQuest.isBlank()) json.addProperty("completion_quest", completionQuest);
        if (era > 0) json.addProperty("era", era);
        json.add("requirements", requirements);
        json.addProperty("questFolder", questFolder);
        return json;
    }

    public static Saga fromJson(JsonObject json) {
        Saga saga = new Saga();
        saga.setId(json.get("id").getAsString());
        saga.setName(json.get("name").getAsString());
        if (json.has("requirements") && json.getAsJsonObject("requirements").has("previousSaga")) {
            saga.setPreviousSaga(json.getAsJsonObject("requirements").get("previousSaga").getAsString());
        }
        saga.setQuestFolder(json.get("questFolder").getAsString());
        if (json.has("completion_quest")) saga.setCompletionQuest(json.get("completion_quest").getAsString());
        try { if (json.has("era") && json.get("era").isJsonPrimitive()) saga.setEra(json.get("era").getAsInt()); }
        catch (RuntimeException lenient) { /* malformed era: no era effect */ }
        return saga;
    }
}
