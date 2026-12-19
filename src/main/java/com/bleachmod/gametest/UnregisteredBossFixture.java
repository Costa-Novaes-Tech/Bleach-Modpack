package com.bleachmod.gametest;

import com.bleachmod.common.quest.QuestRegistry;
import com.google.gson.JsonParser;

/**
 * Test-only catalog copy whose KILL objective for one story mission names an entity that is not registered, so the
 * "unregistered boss stays pending" mechanism keeps its coverage now that every campaign boss exists.
 */
final class UnregisteredBossFixture implements AutoCloseable {
    static final String UNREGISTERED = "bleachmod:unregistered_test_actor";
    private final String sagas = QuestRegistry.serializeSagas();
    private final String quests = QuestRegistry.serializeQuests();

    private UnregisteredBossFixture() { }

    static UnregisteredBossFixture install(String storyId) {
        var fixture = new UnregisteredBossFixture();
        var copy = JsonParser.parseString(fixture.quests).getAsJsonArray();
        boolean swapped = false;
        for (var entry : copy) {
            var json = entry.getAsJsonObject();
            if (!json.has("story") || !storyId.equals(json.getAsJsonObject("story").get("id").getAsString())) continue;
            for (var objective : json.getAsJsonArray("objectives")) {
                var o = objective.getAsJsonObject();
                if ("KILL".equals(o.get("type").getAsString())) { o.addProperty("entity", UNREGISTERED); swapped = true; }
            }
        }
        if (!swapped) throw new IllegalStateException("No KILL objective for " + storyId);
        QuestRegistry.installServer(QuestRegistry.parse(fixture.sagas, copy.toString()));
        return fixture;
    }

    @Override public void close() { QuestRegistry.installServer(QuestRegistry.parse(sagas, quests)); }
}
