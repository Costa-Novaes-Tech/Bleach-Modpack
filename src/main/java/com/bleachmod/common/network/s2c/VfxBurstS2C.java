package com.bleachmod.common.network.s2c;

import com.bleachmod.common.visual.ReiatsuVfxPalette;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Unified server-to-client shader-aware VFX / explosion burst packet.
 */
public record VfxBurstS2C(int styleOrd, int paletteOrd, double x, double y, double z, float radius, float intensity) {
    public VfxBurstS2C(ReiatsuVfxPalette.Style style, ReiatsuVfxPalette.Palette palette, Vec3 pos, float radius, float intensity) {
        this(style.ordinal(), palette.ordinal(), pos.x, pos.y, pos.z, radius, intensity);
    }

    public boolean valid() {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                && Float.isFinite(radius) && radius > 0.05F && radius <= 32.0F
                && Float.isFinite(intensity) && intensity > 0.0F && intensity <= 4.0F;
    }

    public static void encode(VfxBurstS2C m, FriendlyByteBuf b) {
        b.writeByte(m.styleOrd);
        b.writeByte(m.paletteOrd);
        b.writeDouble(m.x);
        b.writeDouble(m.y);
        b.writeDouble(m.z);
        b.writeFloat(m.radius);
        b.writeFloat(m.intensity);
    }

    public static VfxBurstS2C decode(FriendlyByteBuf b) {
        return new VfxBurstS2C(b.readUnsignedByte(), b.readUnsignedByte(),
                b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat());
    }

    public static void handle(VfxBurstS2C m, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            if (m.valid()) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        com.bleachmod.client.particle.BleachVfxRenderer.accept(m));
            }
        });
        ctx.setPacketHandled(true);
    }
}
