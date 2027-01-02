package com.bleachmod.client.spirit;

import com.bleachmod.entity.ZanpakutoSpiritEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import javax.annotation.Nullable;
import java.util.*;

/** Where the free hand of a spirit was the last time it was drawn, in the world: for what is held by it and drawn by somebody else. */
public final class SpiritHands {
    private static final Map<ZanpakutoSpiritEntity, Vec3> LEFT = new WeakHashMap<>(); private static final Vector3f at = new Vector3f();
    private SpiritHands() { }
    static void remember(ZanpakutoSpiritEntity spirit, SpiritMotion body, SpiritMotion.Frame f, float size) {
        // The fingers, a little past the wrist; then the same turns as the renderer: pixels, upside down, turned to its side.
        body.fore[1].transform(at.set(.5F, 7.9F, -.9F)).add(body.elbow[1]); double yaw = Math.toRadians(180 - f.yaw), x = -at.x / 16 * size, y = (1.501 - at.y / 16) * size, z = at.z / 16 * size;
        LEFT.put(spirit, new Vec3(f.x + x * Math.cos(yaw) + z * Math.sin(yaw), f.y + y, f.z - x * Math.sin(yaw) + z * Math.cos(yaw)));
    }
    /** Null before it is drawn for the first time. */
    @Nullable public static Vec3 left(ZanpakutoSpiritEntity spirit) { return LEFT.get(spirit); }
}
