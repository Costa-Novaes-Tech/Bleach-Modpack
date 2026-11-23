package com.bleachmod.client.model;

import com.bleachmod.common.visual.RyujinBankaiTimeline;
import net.minecraft.world.phys.Vec3;

/** One actor-space field for the interior, face and connecting smoke. */
final class RyujinSmokeBody {
    private RyujinSmokeBody() { }
    static double growth(double tick, double height) {
        double start = 78 + Math.max(0, Math.min(44, height)) * .45;
        return RyujinBankaiTimeline.smooth((tick-start)/26);
    }
    static Vec3 move(Vec3 p, double tick, int seed) {
        double t=tick*.05, phase=Math.floorMod(seed,97)*.317;
        // Keep the mouth's depth mask fixed; rear and upper masses breathe together.
        double protect=RyujinBankaiTimeline.smooth((p.z+8)/12);
        double strength=RyujinBankaiTimeline.smooth((tick-88)/40)*protect;
        double wave=Math.sin(t*.82+phase+p.y*.065+p.x*.035);
        double cross=Math.sin(t*1.13+phase+p.z*.11-p.x*.045);
        return p.add(p.x*.025*wave*strength,
                .5*cross*strength, .65*wave*strength);
    }
    static Vec3 core(double u,double v) {
        double theta=u*Math.PI*2, phi=(v-.5)*Math.PI;
        double ring=Math.cos(phi);
        return new Vec3(22*ring*Math.cos(theta),23+18*Math.sin(phi),9+11*ring*Math.sin(theta));
    }
}
