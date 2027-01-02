package com.bleachmod.client.comfort;

import com.bleachmod.common.network.s2c.OwnParticlesS2C;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;

/** Particles of the local player's own power. In first person the ones stuck to the eye are not drawn: they would cover the blow. */
public final class OwnParticles {
    /** Blocks from the eye. The aura of a released blade is born .7 ahead; whoever is hit stands beyond this. */
    public static final double CLEAR = 1.6;
    private static boolean marking;
    private OwnParticles() { }

    /** Whatever the action creates belongs to the local player. */
    public static void of(boolean own, Runnable action) { boolean before = marking; marking = own; try { action.run(); } finally { marking = before; } }
    public static boolean marking() { return marking; }
    public static boolean hides(Camera camera, double x, double y, double z) { return Minecraft.getInstance().options.getCameraType().isFirstPerson() && !camera.isDetached() && camera.getPosition().distanceToSqr(x, y, z) < CLEAR * CLEAR; }

    /** What Minecraft does with its own particle packet. */
    public static void spawn(OwnParticlesS2C m) {
        var level = Minecraft.getInstance().level; if (level == null) return; var random = level.random;
        of(true, () -> { for (int i = 0; i < m.count(); i++) level.addParticle(m.particle(), false, m.x() + random.nextGaussian() * m.dx(), m.y() + random.nextGaussian() * m.dy(), m.z() + random.nextGaussian() * m.dz(), random.nextGaussian() * m.speed(), random.nextGaussian() * m.speed(), random.nextGaussian() * m.speed()); });
    }
    /** Carried by every particle (see NearParticleMixin). */
    public interface Marked { boolean bleachmod$own(); }
}
