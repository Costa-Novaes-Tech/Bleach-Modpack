package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Four broken, world-space smoke bands, not a screen-facing halo or global fog. */
public final class RyujinSkullVeil {
    public record Quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int alphaFrom,int alphaTo,
                       float from,float to,int band) { }
    private record Edge(Vec3 a,Vec3 b,int alpha) { }
    private RyujinSkullVeil(){ }
    public static boolean enabled(){return !Boolean.getBoolean("bleachmod.ryujinSkullVeilOff")
            &&!Boolean.getBoolean("bleachmod.ryujinLegacySkull");}
    public static List<Quad> sample(Vec3 anchor,Vec3 forward,double tick,RyujinFireLayout.Detail detail,int owner){
        return sample(anchor,forward,tick,detail,owner,enabled());
    }
    public static List<Quad> sample(Vec3 anchor,Vec3 forward,double tick,RyujinFireLayout.Detail detail,int owner,boolean enabled){
        var result=new ArrayList<Quad>(16);
        if(!enabled||!Double.isFinite(tick))return result;
        var frame=RyujinSkullPresentation.sample(tick);
        if(frame.opacity()<.001)return result;
        int segments=detail==RyujinFireLayout.Detail.HIGH?4:detail==RyujinFireLayout.Detail.MEDIUM?2:1;
        for(int band=0;band<4;band++){
            if(detail==RyujinFireLayout.Detail.LOW&&(band==1||band==2))continue;
            for(int j=0;j<segments;j++){
                float from=(float)j/segments,to=(float)(j+1)/segments;
                Edge a=edge(anchor,forward,tick,frame,owner,band,from);
                Edge b=edge(anchor,forward,tick,frame,owner,band,to);
                result.add(new Quad(a.a,a.b,b.b,b.a,a.alpha,b.alpha,from,to,band));
            }
        }
        return result;
    }
    private static Edge edge(Vec3 anchor,Vec3 forward,double tick,RyujinSkullPresentation.Frame frame,
                             int owner,int band,double t){
        double clock=tick*.05,seed=Math.floorMod(owner,97)*.317;
        double wave=Math.sin(clock*.9-t*3.2+band*1.7+seed);
        Vec3 center,width;
        if(band==0){
            double angle=-1.2+2.4*t;
            center=new Vec3(27*Math.sin(angle),41+3*Math.cos(angle)+.7*wave,5+15*Math.cos(angle));
            width=new Vec3(.2*wave,4.2,1.6*wave);
        }else if(band==3){
            double angle=-1.08+2.16*t;
            center=new Vec3(27*Math.sin(angle),31+6*Math.sin(Math.PI*t)+wave,15+7*Math.cos(angle));
            width=new Vec3(.2*wave,4.5,1.5);
        }else{
            double sign=band==1?1:-1;
            // The inner edge overlaps the shell behind its depth mask. A narrow
            // strip outside the silhouette looked like detached fins in 3/4 QA.
            center=new Vec3(sign*(24+1.5*Math.sin(Math.PI*t)+.5*wave),13+30*t,3+9*Math.sin(Math.PI*t)+.6*wave);
            width=new Vec3(sign*5.0,.2*wave,3.0);
        }
        Vec3 a=RyujinSkullMesh.pose("cranium_rear",center.subtract(width),frame.jawOpen(),0);
        Vec3 b=RyujinSkullMesh.pose("cranium_rear",center.add(width),frame.jawOpen(),0);
        double fade=.30+.70*Math.sin(Math.PI*t);
        int alpha=(int)(frame.opacity()*(band==3?105:86)*fade*(.92+.08*wave));
        return new Edge(RyujinSkullMesh.world(anchor,forward,a),RyujinSkullMesh.world(anchor,forward,b),alpha);
    }
}
