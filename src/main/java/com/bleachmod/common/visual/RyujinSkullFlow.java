package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;

/** Actor/atlas-space smoke field. No accumulated simulation or render-FPS clock. */
public final class RyujinSkullFlow {
    public record Frame(Vec3 left,Vec3 right,Vec3 brow,Vec3 jaw,float strength) { }
    private static final Frame STILL=new Frame(Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,Vec3.ZERO,0);
    private RyujinSkullFlow(){ }
    public static boolean enabled(){return !Boolean.getBoolean("bleachmod.ryujinSkullFlowOff")
            &&!Boolean.getBoolean("bleachmod.ryujinLegacySkull");}
    private static double smooth(double x){return RyujinBankaiTimeline.smooth(x);}
    private static double lobe(double u,double v,double x,double y,double rx,double ry){
        double a=(u-x)/rx,b=(v-y)/ry;return smooth(1-a*a-b*b);
    }
    private static double guard(double u,double v,double x,double y,double rx,double ry){
        double a=(u-x)/rx,b=(v-y)/ry;return 1-smooth((a*a+b*b-1)/.5);
    }
    /** Baked once into each loaded vertex, then interpolated by the material.
     * Empty sockets, nasal cavity and both tooth margins are deliberately fixed. */
    public static float mask(float u,float v){
        if(!Float.isFinite(u)||!Float.isFinite(v))return 0;
        double region=Math.max(lobe(u,v,.5,.18,.36,.22),
                Math.max(lobe(u,v,.20,.57,.19,.20),lobe(u,v,.80,.57,.19,.20)));
        region=Math.max(region,lobe(u,v,.5,.96,.34,.09));
        double fixed=Math.max(guard(u,v,.31,.42,.17,.11),guard(u,v,.69,.42,.17,.11));
        fixed=Math.max(fixed,guard(u,v,.5,.53,.105,.16));
        fixed=Math.max(fixed,guard(u,v,.5,.68,.29,.075));
        fixed=Math.max(fixed,guard(u,v,.5,.855,.28,.065));
        double edge=smooth((u-.08)/.07)*smooth((.92-u)/.07)
                *smooth((v-.02)/.06)*smooth((.995-v)/.03);
        return (float)(region*(1-fixed)*edge);
    }
    public static Frame sample(double tick,int owner,boolean enabled){
        if(!enabled||!Double.isFinite(tick)||tick<116||tick>=210)return STILL;
        float strength=(float)(smooth((tick-116)/36)*(1-smooth((tick-207)/3)));
        double t=tick*.05,seed=Math.floorMod(owner,97)*.317;
        // Four spatially coherent motions, evaluated once per actor/frame.
        return new Frame(new Vec3(-.07*Math.sin(t*1.3+seed),.05*Math.sin(t*.9+seed),.08*Math.cos(t*.8+seed)),
                new Vec3(.07*Math.sin(t*1.1+seed+1.7),.05*Math.cos(t+seed),.08*Math.sin(t*.85+seed)),
                new Vec3(.06*Math.sin(t*.8+seed),.07*Math.cos(t*1.1+seed),.06*Math.sin(t*.7+seed)),
                new Vec3(.05*Math.cos(t+seed),.04*Math.sin(t*.8+seed),.06*Math.cos(t*.9+seed)),strength);
    }
    public static Vec3 deform(Vec3 source,float u,float v,float mask,Frame frame){
        if(mask<=0||frame.strength==0)return source;
        Vec3 motion=v<.30?frame.brow:v>.76?frame.jaw:u<.5?frame.left:frame.right;
        return source.add(motion.scale(mask*frame.strength));
    }
}
