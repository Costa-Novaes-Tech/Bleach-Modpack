package com.bleachmod.common.network.c2s;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The K screen asks to open the Inner World; the server validates and answers with the screen (or refuses). */
public record OpenInnerWorldC2S() {
    public static void encode(OpenInnerWorldC2S msg, FriendlyByteBuf buf) { }

    public static OpenInnerWorldC2S decode(FriendlyByteBuf buf) { return new OpenInnerWorldC2S(); }

    public static void handle(OpenInnerWorldC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            PlayerCapability.get(player).ifPresent(data -> {
                if (!player.isAlive() || !data.getStatus().allowUiAction(player.level().getGameTime())) return;
                FirstZanpakutoChoice.openInnerWorld(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
