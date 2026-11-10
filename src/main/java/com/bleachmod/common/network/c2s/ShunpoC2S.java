package com.bleachmod.common.network.c2s;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.technique.ShunpoService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/**
 * C2S request for triggering Shunpo movement (via double-tap or input binding).
 */
public record ShunpoC2S(int forward, int left) {
    public static void encode(ShunpoC2S message, FriendlyByteBuf buffer) {
        buffer.writeByte(message.forward);
        buffer.writeByte(message.left);
    }

    public static ShunpoC2S decode(FriendlyByteBuf buffer) {
        return new ShunpoC2S(buffer.readByte(), buffer.readByte());
    }

    public static void handle(ShunpoC2S message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> {
            var player = context.getSender();
            if (player != null) {
                PlayerCapability.get(player).ifPresent(data -> {
                    if (data.getStatus().allowAction(player.level().getGameTime())) {
                        ShunpoService.execute(player, data, message.forward, message.left);
                    }
                });
            }
        });
        context.setPacketHandled(true);
    }
}
