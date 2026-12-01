package com.bleachmod.common.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Lightweight client combat-feel impulse packet (micro hitstop frames, camera pulse, parry flash).
 * Pure client presentation; never alters server tick rate or multiplayer timing.
 */
public record CombatFeedbackS2C(int kind, int hitstopFrames, float shakeIntensity, float fovPunch) {
    public static final int HIT_HEAVY = 0;
    public static final int PERFECT_PARRY = 1;
    public static final int COUNTER_STRIKE = 2;

    public static void encode(CombatFeedbackS2C m, FriendlyByteBuf b) {
        b.writeByte(m.kind);
        b.writeByte(Math.max(0, Math.min(8, m.hitstopFrames)));
        b.writeFloat(m.shakeIntensity);
        b.writeFloat(m.fovPunch);
    }

    public static CombatFeedbackS2C decode(FriendlyByteBuf b) {
        return new CombatFeedbackS2C(b.readUnsignedByte(), b.readUnsignedByte(), b.readFloat(), b.readFloat());
    }

    public static void handle(CombatFeedbackS2C m, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.bleachmod.client.cinematic.CombatFeelClient.acceptFeedback(m)));
        ctx.setPacketHandled(true);
    }
}
