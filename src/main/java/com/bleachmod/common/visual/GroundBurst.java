package com.bleachmod.common.visual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What a heavy blow lifts from the ground: pale dust, dark chips and pieces of the very block under it. It replaces Minecraft's explosion puff, a flat white disc. */
public final class GroundBurst {
    private static final ParticleOptions DUST = new DustParticleOptions(new Vector3f(.76F, .72F, .66F), 2.2F), CHIP = new DustParticleOptions(new Vector3f(.42F, .39F, .36F), 1F);
    private GroundBurst() { }
    /** {@code spread}: half the width of the cloud, in blocks. */
    public static void raise(ServerLevel level, Vec3 at, double spread, int amount) {
        var under = level.getBlockState(BlockPos.containing(at.x, at.y - .4, at.z)); if (under.isAir() || !under.getFluidState().isEmpty()) under = Blocks.STONE.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + .15, at.z, amount, spread, .1, spread, .25);
        level.sendParticles(DUST, at.x, at.y + .25, at.z, amount * 2 / 3, spread, .15, spread, .03); level.sendParticles(CHIP, at.x, at.y + .4, at.z, amount / 3, spread * .8, .3, spread * .8, .08);
    }
}
