package com.bleachmod.common.network.c2s;

import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.quest.MissionDifficulty;
import com.bleachmod.common.quest.MissionDifficultyService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Journal request to choose or change the mission difficulty (M14-05D). */
public record SetMissionDifficultyC2S(String difficulty) {
    public static void encode(SetMissionDifficultyC2S msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.difficulty, 16);
    }

    public static SetMissionDifficultyC2S decode(FriendlyByteBuf buf) {
        return new SetMissionDifficultyC2S(buf.readUtf(16));
    }

    public static void handle(SetMissionDifficultyC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isAlive()) return;
            boolean allowed = com.bleachmod.common.data.PlayerCapability.get(player)
                    .map(data -> data.getStatus().allowUiAction(player.level().getGameTime())).orElse(false);
            if (!allowed) return;
            var result = MissionDifficultyService.trySet(player, MissionDifficulty.fromName(msg.difficulty));
            switch (result) {
                case CHANGED -> SyncHelper.progression(player);
                case LOCKED_LEVEL -> NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(
                        Component.translatable("message.bleachmod.mission_difficulty.locked")), player);
                case MISSION_ACCEPTED -> NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(
                        Component.translatable("message.bleachmod.mission_difficulty.mission_accepted")), player);
                default -> { }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
