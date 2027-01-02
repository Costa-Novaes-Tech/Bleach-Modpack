package com.bleachmod.common.quest.objectives;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;

public abstract class QuestObjective {
    private final ObjectiveType type;
    private final int required;
    private boolean checkpoint;

    protected QuestObjective(ObjectiveType type, int required) {
        this.type = type;
        this.required = Math.max(1, required);
    }

    public ObjectiveType getType() {
        return type;
    }

    public int getRequired() {
        return required;
    }

    public abstract Component describe();

    /** Objective-specific JSON, without the optional checkpoint flag. */
    protected abstract JsonObject baseJson();

    public final JsonObject toJson() {
        JsonObject json = baseJson();
        if (checkpoint) json.addProperty("checkpoint", true);
        return json;
    }

    /** A completed checkpoint objective is kept when the quest fails (saved milestone). */
    public boolean isCheckpoint() { return checkpoint; }

    public QuestObjective setCheckpoint(boolean value) { checkpoint = value; return this; }

    public enum ObjectiveType {
        KILL,
        ITEM,
        STORY
    }
}
