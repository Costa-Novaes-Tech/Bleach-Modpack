package com.bleachmod.common.network.s2c;

import com.bleachmod.client.network.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Phase 1.4 g2: the server tells the owner how the Jinzen meditation stands, so the HUD can draw the ring.
 * {@code kind} is START (a = duration in ticks, flag = focus test), NOISE (a = noise index, b = window ticks) or an
 * end kind (PASSED, BROKEN, CANCELLED). On START, b = 1 marks the meditation that leads to the first Zanpakuto choice.
 */
public record JinzenStateS2C(byte kind, int a, int b, boolean flag) {
    public static final byte START = 0, NOISE = 1, PASSED = 2, BROKEN = 3, CANCELLED = 4;

    public static JinzenStateS2C start(int duration, boolean focusTest) { return new JinzenStateS2C(START, duration, 0, focusTest); }
    /** The first meditation: passing it plays the scene before the choice. */
    public static JinzenStateS2C firstChoice(int duration, boolean focusTest) { return new JinzenStateS2C(START, duration, 1, focusTest); }
    public static JinzenStateS2C noise(int index, int windowTicks) { return new JinzenStateS2C(NOISE, index, windowTicks, false); }
    public static JinzenStateS2C end(byte kind) { return new JinzenStateS2C(kind, 0, 0, false); }

    public static void encode(JinzenStateS2C msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.kind); buf.writeVarInt(msg.a); buf.writeVarInt(msg.b); buf.writeBoolean(msg.flag);
    }

    public static JinzenStateS2C decode(FriendlyByteBuf buf) {
        return new JinzenStateS2C(buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(JinzenStateS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleJinzenState(msg)));
        ctx.get().setPacketHandled(true);
    }
}
