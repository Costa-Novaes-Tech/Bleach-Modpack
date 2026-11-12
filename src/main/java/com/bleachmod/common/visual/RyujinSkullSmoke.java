package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** World-anchored smoke veins linking the rear wall to the cheeks; independent of camera/FPS. */
public final class RyujinSkullSmoke {
    public record Ribbon(Vec3 from,Vec3 to,double width,int alpha,int seed) { }
    private RyujinSkullSmoke(){ }
    public static List<Ribbon> sample(Vec3 anchor,Vec3 forward,double tick,RyujinFireLayout.Detail detail){
        var result=new ArrayList<Ribbon>();
        double opacity=RyujinSkullPresentation.smoke(tick);
        if(opacity<=0)return result;
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        int segments=detail==RyujinFireLayout.Detail.HIGH?3:detail==RyujinFireLayout.Detail.MEDIUM?2:1;
        double tip=RyujinBankaiTimeline.smooth((tick-76)/84);
        double[] roots={-24,-15,-7,7,15,24};
        for(int branch=0;branch<roots.length;branch++){
            double sign=Math.signum(roots[branch]),outer=Math.abs(roots[branch]);
            Vec3 a=anchor.add(side.scale(roots[branch])).subtract(forward.scale(16.2)).add(0,6.5,0);
            Vec3 b=anchor.add(side.scale(sign*(outer>20?29:outer>10?23:13)))
                    .subtract(forward.scale(20.5)).add(0,outer>20?23:outer>10?20:14,0);
            for(int segment=0;segment<segments;segment++){
                double from=(double)segment/segments,to=Math.min((double)(segment+1)/segments,tip);
                if(to<=from+.002)continue;
                result.add(new Ribbon(flow(a,b,side,sign,branch,from,tick),flow(a,b,side,sign,branch,to,tick),
                        3.3+.65*Math.sin(tick*.06+segment+branch),(int)(145*opacity),branch*7+segment));
            }
        }
        return result;
    }
    /** A travelling bend carries smoke up from each root. All adjacent segments
     * share the same evaluation at their join, including reduced-detail paths. */
    private static Vec3 flow(Vec3 a,Vec3 b,Vec3 side,double sign,int branch,double t,double tick){
        double gathered=RyujinBankaiTimeline.smooth((tick-116)/56);
        Vec3 control=a.lerp(b,.5).add(side.scale(sign*(3.2+1.2*Math.sin(tick*.045+branch)))).add(0,4,0);
        double envelope=Math.sin(Math.PI*t);
        double wave=tick*.085-t*5.0+branch*1.73;
        // Quiet endpoints preserve anatomy; the moving belly makes the influx readable.
        double swirl=envelope*(2.1-.7*gathered)*Math.sin(wave);
        double depth=envelope*.70*Math.cos(wave);
        Vec3 back=b.subtract(a);back=new Vec3(back.x,0,back.z).normalize();
        Vec3 p=bezier(a,control,b,t).add(side.scale(swirl)).add(back.scale(depth));
        return p;
    }
    private static Vec3 bezier(Vec3 a,Vec3 b,Vec3 c,double t){return a.scale((1-t)*(1-t)).add(b.scale(2*t*(1-t))).add(c.scale(t*t));}
}
