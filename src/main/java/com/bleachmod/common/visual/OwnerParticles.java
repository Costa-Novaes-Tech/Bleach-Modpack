package com.bleachmod.common.visual;

import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.OwnParticlesS2C;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.*;

/**
 * Particles of a player's own power. Everyone else gets the plain Minecraft packet; the owner gets the same particles marked as theirs, so that in first
 * person the client can leave out the ones stuck to the eye. Same count, place and range as {@link ServerLevel#sendParticles}.
 */
public final class OwnerParticles {
    private OwnerParticles() { }
    public static void send(ServerPlayer owner, ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer receiver : owner.serverLevel().players()) to(receiver, owner, particle, x, y, z, count, dx, dy, dz, speed);
    }
    public static void to(ServerPlayer receiver, ServerPlayer owner, ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        if (receiver != owner) { receiver.serverLevel().sendParticles(receiver, particle, false, x, y, z, count, dx, dy, dz, speed); return; }
        if (owner.blockPosition().closerToCenterThan(new net.minecraft.world.phys.Vec3(x, y, z), 32)) NetworkHandler.sendToPlayer(new OwnParticlesS2C(particle, x, y, z, count, (float) dx, (float) dy, (float) dz, (float) speed), owner);
    }
}
