package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.util.Map;

/** Presentation-only timelines for the remaining existing kits; never moves an entity. */
public final class SignatureChoreography {
    public static final Map<String,Integer> LENGTHS=Map.ofEntries(
        Map.entry("petal_cut",FlowTimeline.PETAL_CUT.pose),Map.entry("five_cuts",FlowTimeline.PETAL_FIVE.pose),Map.entry("petal_stream",FlowTimeline.PETAL_STREAM.pose),Map.entry("petal_convergence",FlowTimeline.PETAL_CONVERGENCE.pose),Map.entry("petal_guard",FlowTimeline.PETAL_GUARD.pose),
        Map.entry("floral_garden",16),Map.entry("floral_bloom",16),Map.entry("senkei",24),Map.entry("ikka_senjinka",26),Map.entry("hakuteiken",26),
        Map.entry("cane_draw",16),Map.entry("byakurai",18),Map.entry("six_rods",20),Map.entry("gigai",12),Map.entry("senju_koten_taiho",24),Map.entry("nake",15),Map.entry("shield",12),Map.entry("shibari",20),Map.entry("hiasobi",28),Map.entry("dissection",24),Map.entry("reconstruction",30),Map.entry("final_stitch",60),Map.entry("path",6));
    /** No gesture is longer; both sides refuse one that is. */
    public static final int LONGEST=80;
    private SignatureChoreography(){ }
    public static int duration(String kind){return LENGTHS.getOrDefault(kind,0);}
    private static RyujinChoreography.Pose empty(){return new RyujinChoreography.Pose(Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,0);}
    private static Vec3 v(double x,double y,double z){return new Vec3(x,y,z);}
    private static double smooth(double t){t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);}
    public static RyujinChoreography.Pose sample(String kind,float age,int duration,float sign){
        if(!Float.isFinite(age)||duration<=0||age<=0||age>=duration)return empty();
        var flow=flow(kind,duration);if(flow!=null)return follow(BEATS.get(flow),age,duration,sign);
        if(SWORDS.containsKey(kind))return follow(SWORDS.get(kind),age,duration,sign);
        double t=duration<=0?1:Math.max(0,Math.min(1,age/duration));
        float w=Float.isFinite(age) && age>0 && age<duration?(float)(smooth(age/1.5)*smooth((duration-age)/2)):0;
        double a=t*Math.PI,roll=Math.sin(a);Vec3 arm=v(-1.2,-.2,-.15),support=v(-.8,.25,.25),body=Vec3.ZERO,leg=Vec3.ZERO,hand=v(-.05,.04,-.08),handRot=Vec3.ZERO;
        switch(kind){
            case "petal_cut","five_cuts"->{double step=kind.equals("five_cuts")?age%12/6.0:t;double sweep=Math.max(0,Math.min(1,step));int cut=kind.equals("five_cuts")?(int)(age/12):0;
                double side=cut%2==0?1:-1;arm=v(-1.25+(cut==4?.65*sweep:0),side*(.9-1.8*sweep),cut==2?-.5:cut==3?.4:-.12);body=v(.04,side*(-.3+.6*sweep),0);leg=v(.16*roll,0,.04);handRot=v(.08,side*(-.6+1.2*sweep),side*(.4-.8*sweep));}
            case "petal_stream","nake"->{double cut=smooth(t/.4);arm=v(-2.1+1.1*cut,.1-.35*cut,-.18);body=v(.14*cut,.2*cut,0);handRot=v(-.55+1.0*cut,0,-.12);}
            case "petal_convergence","shibari"->{arm=v(-1.25,.5-.8*t,-.25);support=v(-1.15,-.45+.7*t,.3);body=v(.06,.2*roll,0);handRot=v(-.1,.3-.6*t,.2);}
            case "petal_guard","shield"->{arm=v(-1.35,-.45,-.35);support=v(-1.1,.25,.3);body=v(-.08,-.18,0);handRot=v(-.15,-.2,.8*roll);}
            case "floral_garden"->{arm=v(-1.9+1.5*smooth(t),.25,-.2);support=v(-1.2,.6,.35);body=v(.18*roll,-.2,0);leg=v(.2*roll,0,.08);handRot=v(-.5+1.0*t,0,-.2);}
            case "floral_bloom","hiasobi"->{arm=v(-1.1+.7*t,.5-.8*t,-.15);support=v(-1.1+.8*t,-.5+.8*t,.2);body=v(.12*roll,.25*roll,0);handRot=v(.15,.4-.8*t,-.3*roll);}
            case "hakuteiken"->{double prep=smooth(age/14.0),dash=smooth((age-14)/2.0);arm=v(-1.1-.55*dash,.15-.15*dash,-.1);support=v(-.9-.2*dash,.3-.1*dash,.4);body=v(.08+.32*dash,-.08-.06*dash,0);leg=v(.15+.25*dash,0,.05);handRot=v(-.2-.2*dash,.1-.1*dash,0);}
            case "dissection"->{double cut=smooth(t);arm=v(-.6-.65*cut,.85-1.5*cut,-.3);body=v(.08,-.35+.65*cut,0);handRot=v(.1,-.6+1.1*cut,.4-.8*cut);}
            case "reconstruction"->{arm=v(-1.1,.18,-.25);support=v(-1.3,-.2,.25);body=v(.08,0,0);handRot=v(-.15,.15,.15*Math.sin(age*Math.PI/5));}
            case "restructure"->{arm=v(-.8,.5,-.2);support=v(-1.2,-.4,.35);body=v(-.08*roll,.2*roll,0);leg=v(.12*roll,0,.06);handRot=v(-.1,.3,-.3*roll);}
            case "path"->{arm=v(-1.65,-.2,-.12);support=v(-1.1,.3,.25);body=v(.2,-.15,0);handRot=v(-.3,0,-.18);}
            case "senju_koten_taiho"->{arm=v(-.65,.15,-.15);support=v(-1.15,.45,.35);body=v(.04,.12*roll,0);leg=v(.06*roll,0,.025);handRot=v(-.10,.02,-.05);}
        }
        return pose(arm,support,body,leg,hand,handRot,w,sign);
    }
    /** The flow this gesture belongs to; null for a basic swing, which borrows the name of a cut but not its time. */
    public static FlowTimeline flow(String kind,int duration){var f=switch(kind){case "petal_cut"->FlowTimeline.PETAL_CUT;case "petal_stream"->FlowTimeline.PETAL_STREAM;case "petal_convergence"->FlowTimeline.PETAL_CONVERGENCE;case "petal_guard"->FlowTimeline.PETAL_GUARD;case "five_cuts"->FlowTimeline.PETAL_FIVE;default->null;};return f!=null&&duration==f.pose?f:null;}
    /** RV-8: wind up, strike a little past the mark, conduct what is still flying, receive the petals, settle. Each row: tick, arm, support arm, body, legs, blade. */
    private static final Map<FlowTimeline,double[][]> BEATS=Map.of(
        FlowTimeline.PETAL_STREAM,new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {4, -.35,.75,.35,     -.55,.35,.2,     .10,-.42,0,     .22,0,.04,  .35,.2,.1},
            {9, -.55,.95,.45,     -.75,.45,.25,    .14,-.55,0,     .30,0,.05,  .5,.3,.15},
            {12,-1.95,-.30,-.10,   .35,.15,.25,    .24,.34,0,     -.28,0,.04, -.35,0,-.1},
            {14.5,-1.62,-.18,-.05, .25,.12,.22,    .20,.22,0,     -.22,0,.04, -.15,0,0},
            {19,-1.70,.40,-.10,    .15,.12,.24,    .15,.02,0,     -.18,0,.04, -.1,.25,0},
            {25,-1.55,-.50,.05,    .25,.12,.24,    .17,.28,0,     -.2,0,.04,  -.05,-.3,0},
            {30,-1.95,.35,-.15,    .10,.15,.24,    .08,-.10,0,    -.15,0,.03, -.3,.2,0},
            {36,-1.40,-.35,.10,    .30,.12,.24,    .22,.30,0,     -.22,0,.04,  .1,-.2,0},
            {43,-1.25,.05,-.05,   -.05,.1,.12,     .07,.05,0,     -.08,0,.02, -.25,0,0},
            {51,-1.05,.0,-.05,    -.10,.05,.08,    .02,-.03,0,     0,0,0,     -.35,0,0},
            {57, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}},
        FlowTimeline.PETAL_CUT,new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {3.5,-.75,.80,.30,    -.50,.30,.20,    .06,-.34,0,     .16,0,.03,  .15,-.35,.2},
            {6.8,-1.15,1.20,.15,  -.75,.42,.25,    .10,-.56,0,     .26,0,.05,  .10,-.7,.4},
            {8.6,-1.35,.55,-.05,  -.20,.25,.25,    .10,-.18,0,     .0,0,.04,   .08,-.2,.1},
            {10.2,-1.38,-.15,-.12, .15,.15,.25,    .09,.16,0,     -.16,0,.04,  .06,.15,-.1},
            {12.8,-1.25,-.95,-.10, .35,.12,.24,    .07,.46,0,     -.26,0,.04,  .08,.65,-.4},
            {17,-1.02,-.78,-.05,   .18,.10,.18,    .05,.30,0,     -.16,0,.03,  .02,.45,-.3},
            {22,-.80,-.20,-.05,   -.05,.08,.10,    .02,.08,0,     -.05,0,.01, -.25,.1,-.05},
            {28, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}},
        FlowTimeline.PETAL_CONVERGENCE,new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {3.5,-.55,.70,.25,    -.70,-.25,.15,   .05,-.32,0,     .16,0,.03,  .3,.2,.1},
            {7.5,-1.60,.35,-.20,  -1.35,-.55,.20,  .10,.10,0,     -.14,0,.04, -.2,.2,0},
            {12,-1.50,-.42,-.15,  -1.42,.38,.15,   .12,.05,0,     -.20,0,.04,  .05,-.15,.1},
            {17,-1.38,-.34,-.12,  -1.25,.30,.14,   .08,.03,0,     -.14,0,.03,  .0,-.1,.05},
            {26, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}},
        FlowTimeline.PETAL_GUARD,new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {3,-1.45,-.50,-.35,   -1.15,.28,.30,  -.10,-.20,0,     .12,0,.05, -.15,-.2,.6},
            {6,-1.32,-.42,-.30,   -1.00,.24,.28,  -.06,-.16,0,     .10,0,.05, -.12,-.18,.75},
            {13,-1.28,-.40,-.28,  -.90,.20,.24,   -.05,-.12,0,     .08,0,.04, -.10,-.15,.7},
            {20, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}},
        // Raises the petals from the ground, then conducts five cuts without stopping: across, back, down from the right, down from the left, and up from below.
        FlowTimeline.PETAL_FIVE,new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {3,  -.25,.55,.35,    -.35,.45,.55,    .16,-.12,0,     .10,0,.05,  .25,-.1,.1},
            {6.8,-1.20,1.20,.15,  -.85,.45,.35,    .06,-.56,0,     .26,0,.05,  .10,-.7,.4},
            {10.2,-1.40,-.15,-.12, .15,.20,.28,    .10,.16,0,     -.16,0,.05,  .06,.15,-.1},
            {13, -1.28,-1.00,-.10, .35,.15,.26,    .08,.48,0,     -.26,0,.05,  .08,.65,-.4},
            {18.8,-1.42,-1.12,.05, .10,.30,.30,    .02,.58,0,     -.20,0,.05, -.05,.75,-.3},
            {22.2,-1.40,.10,-.05, -.30,.25,.26,    .10,-.12,0,     .10,0,.05,  .06,-.1,.1},
            {25, -1.45,1.05,.05,  -.60,.35,.24,    .06,-.46,0,     .24,0,.05,  .0,-.6,.35},
            {30.8,-2.45,.75,.20,  -.80,.45,.30,   -.10,-.42,0,     .22,0,.05, -.35,-.3,.35},
            {34.2,-1.45,-.05,-.10, .10,.25,.28,    .16,.10,0,     -.14,0,.05,  .10,.1,-.1},
            {37, -.70,-.75,-.10,   .30,.18,.26,    .26,.42,0,     -.28,0,.05,  .25,.5,-.4},
            {42.8,-2.40,-.85,-.15,-.20,.35,.30,   -.08,.44,0,     -.16,0,.05, -.35,.35,-.3},
            {46.2,-1.45,.05,.0,   -.30,.25,.26,    .16,-.08,0,     .10,0,.05,  .10,-.1,.1},
            {49, -.65,.85,.10,    -.50,.35,.24,    .26,-.40,0,     .26,0,.05,  .25,-.5,.35},
            {54.8,-.20,.40,.10,   -.15,.40,.35,    .34,-.20,0,     .30,0,.06,  .45,-.1,.1},
            {58.2,-1.45,-.08,-.05,-.90,.30,.25,    .08,.06,0,     -.10,0,.05,  .05,0,0},
            {61.5,-2.75,-.05,-.05,-1.70,.35,.25,  -.20,.04,0,     -.16,0,.05, -.45,0,0},
            {67, -2.30,.15,.10,   -1.35,.45,.35,  -.12,.0,0,      -.08,0,.04, -.30,0,0},
            {72, -1.05,.20,.15,   -.55,.30,.25,    .03,-.02,0,     0,0,.02,   -.20,0,0},
            {78, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}});
    /** Gestures whose swords are drawn on their own (SenkeiSwords), so nothing is scattered around the hand. Same rows as above. */
    private static final Map<String,double[][]> SWORDS=Map.of(
        // Both arms gather low, open and rise with the wave of the rows, and stay a moment held out over them.
        "senkei",new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {3.5,-.35,-.45,-.10,  -.35,.45,.10,    .20,-.08,0,     .14,0,.04,  .30,.1,0},
            {9, -1.05,.55,.55,    -1.05,-.55,-.55,.00,.05,0,      .02,0,.07, -.10,.2,.2},
            {13,-1.45,.80,.75,    -1.45,-.80,-.75,-.13,.00,0,     -.06,0,.08, -.30,.3,.3},
            {17,-1.25,.70,.65,    -1.25,-.70,-.65,-.09,.00,0,     -.04,0,.06, -.25,.2,.2},
            {24, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}},
        // The arm goes up while the swords take aim, and comes down with them: the hand is at the bottom on the tick of the damage.
        "ikka_senjinka",new double[][]{
            {0,  0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0},
            {3, -1.70,.35,.15,    -.55,-.35,-.25,  -.04,-.22,0,    .10,0,.04, -.25,.1,.1},
            {7, -2.75,.25,.10,    -.80,-.50,-.35,  -.16,-.34,0,    .20,0,.05, -.45,.1,.1},
            {9, -2.85,.20,.10,    -.80,-.45,-.35,  -.18,-.34,0,    .22,0,.05, -.45,.1,.1},
            {12,-.95,-.20,-.10,    .35,-.15,-.30,   .26,.26,0,    -.30,0,.05,  .30,-.1,-.1},
            {15,-.72,-.26,-.10,    .42,-.12,-.28,   .30,.30,0,    -.32,0,.05,  .38,-.1,-.1},
            {20,-.62,-.14,-.05,    .15,-.05,-.14,   .14,.14,0,    -.14,0,.03,  .15,0,0},
            {26, 0,0,0,            0,0,0,          0,0,0,          0,0,0,      0,0,0}});
    public static boolean ownSwords(String kind){return SWORDS.containsKey(kind);}
    private static RyujinChoreography.Pose follow(double[][] beats,float age,int duration,float sign){
        int i=0;while(i<beats.length-2&&age>beats[i+1][0])i++;
        double h=beats[i+1][0]-beats[i][0],s=Math.max(0,Math.min(1,(age-beats[i][0])/h)),s2=s*s,s3=s2*s;double[] o=new double[16];
        for(int k=1;k<16;k++)o[k]=(2*s3-3*s2+1)*beats[i][k]+(s3-2*s2+s)*slope(beats,i,k)*h+(-2*s3+3*s2)*beats[i+1][k]+(s3-s2)*slope(beats,i+1,k)*h;
        float w=(float)(smooth(age/2.5)*smooth((duration-age)/6.0));
        return pose(v(o[1],o[2],o[3]),v(o[4],o[5],o[6]),v(o[7],o[8],o[9]),v(o[10],o[11],o[12]),v(-.03,.03,-.05),v(o[13],o[14],o[15]),w,sign);
    }
    private static double slope(double[][] b,int i,int k){return i==0||i==b.length-1?0:(b[i+1][k]-b[i-1][k])/(b[i+1][0]-b[i-1][0]);}
    private static RyujinChoreography.Pose pose(Vec3 a,Vec3 s,Vec3 b,Vec3 l,Vec3 h,Vec3 r,float w,float sign){
        return new RyujinChoreography.Pose(mirror(a,sign),mirror(s,sign),mirror(b,sign),mirror(l,sign),Vec3.ZERO,h.multiply(sign,1,1),mirror(r,sign),w);
    }
    private static Vec3 mirror(Vec3 v,float sign){return v.multiply(1,sign,sign);}
    public static RyujinChoreography.Pose release(String identity,float age,int duration,float sign){
        if(!Float.isFinite(age)||duration<=0||age<=0||age>=duration)return empty();
        float t=Math.max(0,Math.min(1,age/duration)),w=(float)(smooth(age/4)*smooth((duration-age)/6));
        if(!Float.isFinite(age) || age<=0 || age>=duration)w=0;
        double gather=smooth(t/.64),settle=smooth((t-.72)/.22);
        Vec3 arm,support,body;Vec3 handRot;
        switch(identity){
            case "senbonzakura"->{arm=v(-1.2+1.25*gather,.15,.08);support=v(-1.15,.55,.4);body=v(.10*gather,-.1,0);handRot=v(.2*gather,.2,-.5*gather);}
            case "benihime"->{arm=v(-.55-.65*gather,.65-.85*gather,-.3);support=v(-1.35,-.35+.7*gather,.35);body=v(.06,-.22+.3*gather,0);handRot=v(-.15,.3-.6*gather,.35);}
            default->{arm=v(-1.6+.35*gather,-.15,-.2);support=v(-1.1,.3,.15);body=v(.05,-.1,0);handRot=v(-.3,.1,-.15);}
        }
        return pose(arm.scale(1-settle),support.scale(1-settle),body.scale(1-settle),v(.12*Math.sin(t*Math.PI),0,.04),Vec3.ZERO,handRot.scale(1-settle),w,sign);
    }
}
