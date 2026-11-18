package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

/** Contact and continuity gates for the low entrance; visual QA remains necessary. */
public final class BenihimeEntrancePoseRegression {
    private BenihimeEntrancePoseRegression() { }

    public static void lowEntranceAndRightHandGrip() {
        var reach = BenihimeEntranceGeometry.sample(158);
        var before = BenihimeEntranceGeometry.sample(120);
        check(reach.chest().y > before.chest().y + .3, "brief reach lift");
        var grip = BenihimeEntranceGeometry.sample(175);
        Vec3 hem = BenihimeEntranceGeometry.hemAnchor(175);
        check(grip.right().wrist().distanceTo(hem) < 1.3, "right hand owns curtain edge");
        check(grip.left().wrist().distanceTo(hem) > 2.0, "left hand remains support");
        for (int tick = 176; tick <= 236; tick += 4)
            check(BenihimeEntranceGeometry.sample(tick).right().wrist()
                    .distanceTo(BenihimeEntranceGeometry.hemAnchor(tick)) < 1.3,
                    "right hand follows moving edge at " + tick);
        var low = BenihimeEntranceGeometry.sample(340);
        var stitch = BenihimeEntranceGeometry.sample(450);
        check(low.chest().y > low.waist().y + 1.0, "chest stays supported");
        check(stitch.chest().y < low.chest().y + .3, "no standing rise");
        check(stitch.right().wrist().distanceTo(new Vec3(.52, 1.65, .55)) < .05, "right hand reaches face");
        check(stitch.left().wrist().distanceTo(new Vec3(-.52, 1.65, .55)) < .05, "left hand tensions thread");
        Vec3 previous = BenihimeEntranceGeometry.sample(0).right().wrist();
        for (int i = 1; i <= 2240; i++) {
            var rig = BenihimeEntranceGeometry.sample(i / 4.0);
            check(finite(rig.head()) && finite(rig.left().wrist()) && finite(rig.right().wrist()), "finite rig");
            check(rig.right().wrist().distanceTo(previous) < .5, "right wrist continuity at " + i / 4.0);
            previous = rig.right().wrist();
        }
    }

    private static boolean finite(Vec3 p) {
        return Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("Benihime entrance: " + message);
    }
}
