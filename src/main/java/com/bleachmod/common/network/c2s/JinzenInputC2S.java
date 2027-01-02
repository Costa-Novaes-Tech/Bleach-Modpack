package com.bleachmod.common.network.c2s;

import com.bleachmod.common.technique.JinzenService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Random;
import java.util.function.Supplier;

/** Phase 1.4 g2: the meditation key and click, as seen by the client. The server validates and decides everything. */
public record JinzenInputC2S(byte action) {
    public static final byte START = 0, STOP = 1, RESPOND = 2;

    public static void encode(JinzenInputC2S msg, FriendlyByteBuf buf) { buf.writeByte(msg.action); }

    public static JinzenInputC2S decode(FriendlyByteBuf buf) { return new JinzenInputC2S(buf.readByte()); }

    public static void handle(JinzenInputC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            var data = JinzenService.data(player);
            if (data == null) return;
            long now = player.level().getGameTime();
            switch (msg.action) {
                case START -> { if (data.getStatus().allowUiAction(now)) JinzenService.start(player, data, now, new Random()); }
                case STOP -> JinzenService.stop(player);
                case RESPOND -> JinzenService.respond(player, data, now);
                default -> { }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
