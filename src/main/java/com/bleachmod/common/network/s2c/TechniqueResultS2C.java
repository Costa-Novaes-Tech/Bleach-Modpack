package com.bleachmod.common.network.s2c;

import com.bleachmod.common.technique.TechniqueRefusal;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Owner-only refusal; json is an optional message of its own. */
public record TechniqueResultS2C(int slot, TechniqueRefusal.Reason reason, float value, @Nullable String json) {
    public static void encode(TechniqueResultS2C msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.slot);
        buf.writeByte(msg.reason.ordinal());
        buf.writeFloat(msg.value);
        buf.writeNullable(msg.json, (b, text) -> b.writeUtf(text));
    }

    public static TechniqueResultS2C decode(FriendlyByteBuf buf) {
        return new TechniqueResultS2C(buf.readUnsignedByte(), TechniqueRefusal.Reason.byId(buf.readUnsignedByte()),
                buf.readFloat(), buf.readNullable(b -> b.readUtf()));
    }

    public static void handle(TechniqueResultS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.bleachmod.client.network.ClientPacketHandler.handleTechniqueResult(msg)));
        ctx.get().setPacketHandled(true);
    }
}
