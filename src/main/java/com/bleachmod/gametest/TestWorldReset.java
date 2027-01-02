package com.bleachmod.gametest;

import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.entity.QuestNpcEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * The GameTest world is persistent between runs: quest NPCs and index entries left by an old run (or by a test that
 * failed halfway) must not leak into tests that look NPCs up by context. Tests call these to start from a clean state.
 */
public final class TestWorldReset {
    private TestWorldReset() {}

    /** Removes the index entries of the given quest contexts and discards the loaded NPCs that carried them. */
    public static void clearNpcContexts(ServerLevel level, String... contexts) {
        var gone = QuestNpcLocations.get(level.getServer()).removeContexts(List.of(contexts));
        for (var id : gone) {
            var entity = level.getEntity(id);
            if (entity != null) entity.discard();
        }
        var stray = new java.util.ArrayList<QuestNpcEntity>();
        for (var entity : level.getAllEntities()) {
            if (entity instanceof QuestNpcEntity npc && List.of(contexts).contains(npc.getQuestContext())) stray.add(npc);
        }
        stray.forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** Discards every quest NPC inside the box (the chunks must already be loaded). */
    public static void discardNpcs(ServerLevel level, AABB box) {
        level.getEntitiesOfClass(QuestNpcEntity.class, box).forEach(npc -> {
            QuestNpcLocations.get(level.getServer()).remove(npc.getUUID(), level.dimension().location());
            npc.discard();
        });
    }
}
