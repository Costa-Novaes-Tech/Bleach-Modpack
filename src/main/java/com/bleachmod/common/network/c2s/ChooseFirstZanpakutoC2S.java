package com.bleachmod.common.network.c2s;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Phase 1.4 g: the player confirmed the first Zanpakuto in the Inner World screen. The server decides everything. */
public record ChooseFirstZanpakutoC2S(String identity) {
    public static void encode(ChooseFirstZanpakutoC2S msg, FriendlyByteBuf buf) { buf.writeUtf(msg.identity, 64); }

    public static ChooseFirstZanpakutoC2S decode(FriendlyByteBuf buf) { return new ChooseFirstZanpakutoC2S(buf.readUtf(64)); }

    public static void handle(ChooseFirstZanpakutoC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            PlayerCapability.get(player).ifPresent(data -> {
                if (!data.getStatus().hasCreatedCharacter() || !player.isAlive() || !data.getStatus().allowUiAction(player.level().getGameTime())) return;
                if (FirstZanpakutoChoice.choose(player, data, msg.identity) != FirstZanpakutoChoice.Result.OK)
                    NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(Component.translatable("message.bleachmod.first_zanpakuto.refused")), player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
