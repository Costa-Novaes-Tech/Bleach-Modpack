package com.bleachmod.common.quest.objectives;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;

/** Typed content contracts. Pending routes/training cannot be completed by a kill or a conversation. */
public final class StoryObjective extends QuestObjective {
    public enum Action { INTERACT, PANEL_START, PURSUIT, HIT, EXPEDITION, SPHERE_AND_LAUNCH, ROUTE, CIRCUIT, NPC_START, STABILIZE, LAUNCH, /** B4: fights won with the sealed sword (counted). */ BOND }
    private final Action action;
    private final String description;

    public StoryObjective(Action action, String description) {
        this(action, description, 1);
    }
    /** Only {@link Action#BOND} counts to more than one. */
    public StoryObjective(Action action, String description, int count) {
        super(ObjectiveType.STORY, action == Action.BOND ? count : 1);
        this.action = action;
        if (!description.matches("[a-z0-9_.]{1,160}")) throw new IllegalArgumentException("Invalid objective description");
        this.description = description;
    }
    public Action action() { return action; }
    @Override public Component describe() { return Component.translatable(description); }
    @Override protected JsonObject baseJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "STORY"); json.addProperty("action", action.name());
        json.addProperty("description", description); json.addProperty("count", getRequired());
        return json;
    }
}
