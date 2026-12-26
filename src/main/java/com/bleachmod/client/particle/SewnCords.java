package com.bleachmod.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** The crimson thread of Benihime's arts, lent to her inner world. Points are relative to the camera. Everything that is stroked is gathered and handed over at once. */
public final class SewnCords {
    private SewnCords() { }
    /** {@code shine}: the second pass, only the halo. */
    public static void begin(boolean shine) { CrimsonThread.begin(shine, 0, 0, 1); CrimsonThread.aiming = false; CrimsonThread.own = 1; CrimsonThread.ink = CrimsonThread.strips = false; }
    /** At most 24 points. */
    public static void point(int i, double x, double y, double z, double half) { CrimsonThread.set(i, x, y, z, half); }
    public static void stroke(int points, double away) { if (points > 1) CrimsonThread.cord(points, away); }
    /** Flat on the floor: where a thread goes in. */
    public static void hole(double x, double y, double z, double r) { for (int i = 0; i < 8; i += 2) { double a = i * Math.PI / 4; CrimsonThread.vertex(x, y, z, CrimsonThread.DARK, 255); for (int j = 0; j < 3; j++) CrimsonThread.vertex(x + Math.cos(a + j * Math.PI / 4) * r, y, z + Math.sin(a + j * Math.PI / 4) * r, CrimsonThread.DARK, 255); } }
    public static void hand(VertexConsumer to) { SenkeiSwords.hand(to); }
    /** Faces gathered and not yet handed over, for whoever measures. */
    public static int pending() { return SenkeiSwords.pending(); }
}
