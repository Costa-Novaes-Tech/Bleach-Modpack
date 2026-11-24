package com.bleachmod.client.cinematic;

import com.bleachmod.common.visual.BenihimeStage;
import net.minecraft.world.phys.Vec3;

/** Step 3 regression: Benihime theatrical spotlights/penumbra contracts and boundary safety. */
public final class Step3LightingRegression {
    private Step3LightingRegression() { }

    public static void main(String[] args) {
        // 1. Existing BenihimeStage.darkness contract stays intact
        check(BenihimeStage.darkness(0) == 0.0, "darkness(0) must remain 0");
        check(BenihimeStage.darkness(300) > 0.6, "darkness(300) must stay > 0.6");
        check(BenihimeStage.darkness(466) == 0.0, "darkness(466) must remain 0");

        // 2. Finale rim penumbra stays gently active through t=480..520 and fades to 0 by t=560
        check(BenihimeStage.finalePenumbra(0) == 0.0, "finalePenumbra(0) == 0");
        check(BenihimeStage.finalePenumbra(480) > 0.25, "finalePenumbra(480) active during manga pose");
        check(BenihimeStage.finalePenumbra(560) == 0.0, "finalePenumbra(560) fades cleanly");

        // 3. Converging theatrical spotlight beams exist only during active transformation and converge on player center
        check(BenihimeStage.spotlightBeams(Vec3.ZERO, new Vec3(0, 0, 1), 0).isEmpty(), "no spotlights at t=0");
        check(BenihimeStage.spotlightBeams(Vec3.ZERO, new Vec3(0, 0, 1), 560).isEmpty(), "no spotlights at t=560");
        var beams = BenihimeStage.spotlightBeams(Vec3.ZERO, new Vec3(0, 0, 1), 480);
        check(beams.size() == 2, "2 full-height converging theatrical spotlights expected, got " + beams.size());
        for (var q : beams) {
            Vec3 bottomMid = q.c().add(q.d()).scale(0.5);
            check(Math.abs(bottomMid.x) < 1e-4 && Math.abs(bottomMid.z - 0.08) < 0.2,
                    "spotlight bottom must converge to player center, got " + bottomMid);
            check(q.a().y > 9.0 && q.b().y > 9.0, "spotlight origin must be elevated above camera frame");
        }
        System.out.println("PASS Step 3 Benihime converging spotlights & theatrical penumbra contracts");
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}
