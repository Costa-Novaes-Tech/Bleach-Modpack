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
    /** Journal column section (M14-05A). Catalogs without the field: sagas with an era are arcs, the rest Zanpakuto chains. */
    public enum Section { ARC, ZANPAKUTO }
    private Section section;
    private int arcOrder = -1;
    public Section getSection() { return section != null ? section : (era > 0 ? Section.ARC : Section.ZANPAKUTO); }
    public void setSection(Section value) { section = value; }
    /** Order in the arc column; defaults to the era, so old catalogs keep the campaign order. */
    public int getArcOrder() { return arcOrder >= 0 ? arcOrder : era; }
    public void setArcOrder(int value) { arcOrder = value; }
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
        json.addProperty("section", getSection().name().toLowerCase(java.util.Locale.ROOT));
        json.addProperty("arc_order", getArcOrder());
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
        if (json.has("section") && json.get("section").isJsonPrimitive()) {
            String name = json.get("section").getAsString().trim().toUpperCase(java.util.Locale.ROOT);
            try { saga.setSection(Section.valueOf(name)); }
            catch (IllegalArgumentException e) { throw new IllegalArgumentException("Unknown saga section: " + name); }
        }
        if (json.has("arc_order") && json.get("arc_order").isJsonPrimitive()) {
            int order = json.get("arc_order").getAsInt();
            if (order < 0) throw new IllegalArgumentException("arc_order must be >= 0");
            saga.setArcOrder(order);
        }
        return saga;
    }
}
