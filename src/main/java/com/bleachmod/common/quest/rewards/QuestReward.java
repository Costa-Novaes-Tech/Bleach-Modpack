package com.bleachmod.common.quest.rewards;

import com.bleachmod.common.data.PlayerData;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public abstract class QuestReward {
    public abstract void give(ServerPlayer player, PlayerData data);

    /** False when the reward cannot be delivered right now (for example a full inventory); nothing is lost, it stays pending. */
    public boolean canGive(ServerPlayer player) {
        return true;
    }

    public abstract Component describe();

    public abstract JsonObject toJson();
}
