package com.bleachmod.common.network.c2s;

import com.bleachmod.common.technique.NozarashiTechniqueService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Whether this player wants the eyepatch of Nozarashi drawn on his face, for everybody. Looks only; told when he joins and when he changes his mind. */
public record EyepatchC2S(boolean shown) {
    public static void encode(EyepatchC2S m, FriendlyByteBuf b) { b.writeBoolean(m.shown); }
    public static EyepatchC2S decode(FriendlyByteBuf b) { return new EyepatchC2S(b.readBoolean()); }
    public static void handle(EyepatchC2S m, Supplier<NetworkEvent.Context> s) {
        var c = s.get(); c.enqueueWork(() -> { var p = c.getSender(); if (p != null) NozarashiTechniqueService.showEyepatch(p, m.shown); }); c.setPacketHandled(true);
    }
}
