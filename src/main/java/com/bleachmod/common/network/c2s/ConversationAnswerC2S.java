package com.bleachmod.common.network.c2s;

import com.bleachmod.server.dialogue.ConversationService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The reply picked for one line, or {@link ConversationService#CONTINUE}. */
public record ConversationAnswerC2S(int token, int choice) {
    public static void encode(ConversationAnswerC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.token);
        buf.writeByte(msg.choice);
    }

    public static ConversationAnswerC2S decode(FriendlyByteBuf buf) {
        return new ConversationAnswerC2S(buf.readVarInt(), buf.readByte());
    }

    public static void handle(ConversationAnswerC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var player = ctx.get().getSender();
            if (player != null) ConversationService.answer(player, msg.token, msg.choice);
        });
        ctx.get().setPacketHandled(true);
    }
}
