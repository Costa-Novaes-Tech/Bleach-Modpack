package com.bleachmod.common.network.c2s;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.posture.PostureService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public record PostureC2S(@Nullable Action action) {
    public enum Action { RAISE_FISTS, LOWER_FISTS }

    public static void encode(PostureC2S msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action == null ? -1 : msg.action.ordinal());
    }

    /** An unknown action decodes as null and is ignored. */
    public static PostureC2S decode(FriendlyByteBuf buf) {
        int id = buf.readByte();
        return new PostureC2S(id >= 0 && id < Action.values().length ? Action.values()[id] : null);
    }

    public static void handle(PostureC2S msg, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || msg.action == null) return;
            PlayerCapability.get(player).ifPresent(data -> {
                if (!data.getStatus().allowPostureAction(player.level().getGameTime())) return;
                if (msg.action == Action.RAISE_FISTS) PostureService.raiseFists(player);
                else PostureService.lowerFists(player);
            });
        });
        context.setPacketHandled(true);
    }
}
