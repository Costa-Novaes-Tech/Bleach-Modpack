package com.bleachmod.common.network.c2s;

import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Levels chosen on the character sheet, bought together for the total the player saw, or not at all. */
public record PurchaseAttributesC2S(Map<String, Integer> levels, int total) {
    public static void encode(PurchaseAttributesC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.levels.size());
        msg.levels.forEach((id, amount) -> { buf.writeUtf(id, 32); buf.writeVarInt(amount); });
        buf.writeVarInt(msg.total);
    }

    public static PurchaseAttributesC2S decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > AttributeData.IDS.size()) throw new io.netty.handler.codec.DecoderException("Too many attributes: " + size);
        Map<String, Integer> levels = new HashMap<>();
        for (int i = 0; i < size; i++) levels.put(buf.readUtf(32), buf.readVarInt());
        return new PurchaseAttributesC2S(levels, buf.readVarInt());
    }

    public static void handle(PurchaseAttributesC2S msg, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            var player = context.get().getSender();
            if (player == null || !player.isAlive()) return;
            PlayerCapability.get(player).ifPresent(data -> {
                if (!data.getStatus().allowUiAction(player.level().getGameTime())) return;
                if (data.getStatus().hasCreatedCharacter() && data.getAttributes().purchase(msg.levels, msg.total, data.attributeCap(), data.getResources()))
                    ProgressionService.sync(player, data);
                else player.displayClientMessage(Component.translatable("message.bleachmod.skill.cannot_purchase"), false);
            });
        });
        context.get().setPacketHandled(true);
    }
}
