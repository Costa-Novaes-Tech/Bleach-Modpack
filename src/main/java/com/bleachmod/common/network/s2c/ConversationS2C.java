package com.bleachmod.common.network.s2c;

import com.bleachmod.client.network.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** One line of a conversation. {@code token} goes back with the answer; {@code more}: something follows it. */
public record ConversationS2C(int token, int speakerId, Component name, Component text,
                              List<Component> replies, boolean more) {
    public static void encode(ConversationS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.token);
        buf.writeVarInt(msg.speakerId);
        buf.writeComponent(msg.name);
        buf.writeComponent(msg.text);
        buf.writeCollection(msg.replies, FriendlyByteBuf::writeComponent);
        buf.writeBoolean(msg.more);
    }

    public static ConversationS2C decode(FriendlyByteBuf buf) {
        return new ConversationS2C(buf.readVarInt(), buf.readVarInt(), buf.readComponent(), buf.readComponent(),
                buf.readList(FriendlyByteBuf::readComponent), buf.readBoolean());
    }

    public static void handle(ConversationS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleConversation(msg)));
        ctx.get().setPacketHandled(true);
    }
}
