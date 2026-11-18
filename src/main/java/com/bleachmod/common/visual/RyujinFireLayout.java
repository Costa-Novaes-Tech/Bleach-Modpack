package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Pure, bounded staging geometry. Phase controls lifecycle; real ticks drive turbulence. */
public final class RyujinFireLayout {
    public static final int CARD_LIMIT=288;
    public enum Detail { LOW(3,1.65), MEDIUM(2,1.3), HIGH(1,1);
        final int stride;final double width;
        Detail(int stride,double width){this.stride=stride;this.width=width;}
    }
    public enum Layer { BLADE, BASE, CURTAIN, CORONA, ABSORPTION, BACKDROP, LATERAL, SMOKE, INTERMEDIATE, SKULL_SMOKE, SKULL_FIRE, SKULL_THROAT }
    public record Card(Layer layer,Vec3 at,double width,double height,int alpha,boolean alternate,int seed) { }
    private RyujinFireLayout() { }
    private static double noise(int i){double v=Math.sin(i*127.1+311.7)*43758.5453;return v-Math.floor(v);}
    private static void add(List<Card> cards,Layer layer,Vec3 at,double w,double h,double alpha,int i){
        if(cards.size()<CARD_LIMIT && w>.005 && h>.005 && alpha>3)
            cards.add(new Card(layer,at,w,h,(int)Math.min(255,alpha),i%2==0,i+layer.ordinal()*233));
    }
    public static List<Card> sample(Vec3 anchor,Vec3 forward,double phase,double realTick,RyujinBankaiPresentation.Blade blade,Detail detail){
        var full=sample(anchor,forward,phase,realTick,blade);
        if(detail==Detail.HIGH)return full;
        var reduced=new ArrayList<Card>();int index=0;
        for(var c:full)if(index++%detail.stride==0)
            reduced.add(new Card(c.layer,c.at,c.width*(c.layer==Layer.SMOKE?1:detail.width),c.height,c.alpha,reduced.size()%2==0,c.seed));
        return reduced;
    }
    public static List<Card> sample(Vec3 anchor,Vec3 forward,double phase,double realTick,RyujinBankaiPresentation.Blade blade){
        return sample(anchor,forward,phase,realTick,blade,RyujinSealFlow.enabled(),
                !Boolean.getBoolean("bleachmod.ryujinQaNoBackdropSmoke"));
    }

    public static List<Card> sample(Vec3 anchor,Vec3 forward,double phase,double realTick,
                                    RyujinBankaiPresentation.Blade blade,boolean pilot){
        return sample(anchor,forward,phase,realTick,blade,pilot,true);
    }

    public static List<Card> sample(Vec3 anchor,Vec3 forward,double phase,double realTick,
                                    RyujinBankaiPresentation.Blade blade,boolean pilot,boolean smoke){
        var cards=new ArrayList<Card>(CARD_LIMIT);
        if(!Double.isFinite(phase)||!Double.isFinite(realTick)||phase<0||phase>=RyujinBankaiTimeline.ABSORPTION_END)return cards;
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        double ignition=RyujinBankaiPresentation.ignition(phase);
        double drain=1-RyujinBankaiTimeline.progress(phase,48,52);
        double wall=RyujinBankaiTimeline.progress(phase,10,20)*drain;
        double burst=RyujinBankaiTimeline.progress(phase,20,23)*(1-RyujinBankaiTimeline.progress(phase,26,30));
        double contract=RyujinBankaiTimeline.progress(phase,48,52);
        Vec3 target=blade==null?anchor.add(0,1,0):blade.hand().lerp(blade.tip(),.55);

        // Two interleaved tongues coat the blade; keep the guard/hand readable.
        if(blade!=null)for(int i=0;i<36;i++){
            double p=.12+.86*(i/2.0)/18;
            double grip=Math.min(1,p/.34);
            double h=ignition*(.38+.48*noise(i+23))*(.86+.14*Math.sin(realTick*.22+i*1.6))*grip;
            if(phase<20)h*=.28; // Vertical invocation: keep the hand, eye and blade silhouette readable.
            Vec3 at=blade.hand().lerp(blade.tip(),p).add(side.scale((i%2==0?1:-1)*.045)).add(0,h*.46,0);
            add(cards,Layer.BLADE,at,.16+.09*noise(i+43),h,230*ignition,i);
        }

        // Grounded base. The sprite's bottom, rather than its centre, touches the floor.
        for(int i=0;i<40;i++){
            if(pilot && i%4==1)continue;
            double theta=i*Math.PI*2/40, front=Math.cos(theta), r=1.1+2.0*noise(i+81);
            boolean nearFront=front>0;
            double h=ignition*(nearFront?.3+.5*noise(i+92):.8+1.3*noise(i+105));
            h*=.82+.18*Math.sin(realTick*.17+i*1.3);
            Vec3 at=anchor.add(side.scale(Math.sin(theta)*r)).add(forward.scale(front*r)).add(0,.04+h*.5,0);
            add(cards,Layer.BASE,at,(nearFront?.3:.65)*ignition,h,(nearFront?140:210)*ignition,i);
        }
        if(pilot && phase>20)addLateralFire(cards,anchor,forward,side,phase,realTick,drain,burst);

        // 18 columns, three depths and two overlapping tiers: a sustained rear mass.
        int curtainCount=pilot?54:108;
        for(int i=0;i<curtainCount;i++){
            if(pilot && smoke && i%9==4)continue;
            int column=i%18, depth=(i/18)%3, tier=i/54;
            double x=(column/17.0*2-1)*6.8+.9*(noise(i+77)-.5)+.16*Math.sin(realTick*.11+i);
            double edge=1-.6*Math.pow(Math.min(1,Math.abs(x)/7),2.5);
            double d=3.0+depth*1.45+.8*(1-Math.min(1,Math.abs(x)/7))+.5*noise(i+14);
            double h=(2.6+2.2*noise(i+55))*(.86+.14*Math.sin(realTick*.13+i*1.73))*(1+.35*burst)*edge;
            if(pilot){
                // Stable groups breathe at different rates instead of identical columns.
                double group=(i%18)/3;
                h*=.80+.20*Math.sin(realTick*.083+group*1.91+depth*.7);
                if(i%9==0)h*=1.22;
            }
            double floor=tier==0?.02:(1.8+1.0*noise(i+113))*edge;
            Vec3 at=anchor.add(side.scale(x)).subtract(forward.scale(d)).add(0,(floor+h*.5)*wall,0);
            at=at.lerp(target,contract*.85);
            add(cards,Layer.CURTAIN,at,(.65+.55*noise(i+31))*wall,h*wall,(125+65*noise(i+9))*wall,i);
        }
        if(pilot && phase>20) addBackdrop(cards,anchor,forward,side,phase,realTick,drain,contract);
        if(pilot && phase>20) addIntermediate(cards,anchor,forward,side,phase,realTick,drain);
        if(pilot && smoke && phase>=20)addSmoke(cards,anchor,forward,side,phase,realTick,drain);
        if(pilot && smoke)addSkullSmoke(cards,anchor,forward,side,realTick);

        // Corona follows the model, with real-time motion even during the scenic hold.
        Vec3 centre=(pilot||RyujinSolarPose.pilot())?RyujinSolarPose.center(anchor,forward,phase,blade):RyujinBankaiPresentation.sunCenter(anchor,forward);
        double radius=RyujinBankaiTimeline.sunRadius(phase);
        int coronaCount=realTick>=RyujinBankaiTimeline.SKULL_FORMATION_TICK?36:48;
        if(radius>.08)for(int i=0;i<coronaCount;i++){
            double a=i*Math.PI*2/coronaCount+realTick*.003;
            double r=radius*((pilot?.94:.82)+.06*Math.sin(realTick*.07+i));
            double depth=radius*(pilot?-.29+.08*Math.sin(i*1.9):Math.sin(i*1.9)*.13);
            Vec3 at=centre.add(side.scale(Math.cos(a)*r)).add(0,Math.sin(a)*r*.85,0)
                    .add(forward.scale(depth));
            double width=radius*(pilot?.115+.045*noise(i+29):.16);
            double height=radius*((pilot?.19:.25)+.10*noise(i+4));
            if(realTick>=194){
                double aperture=RyujinSkullPresentation.sample(realTick).solarAperture();
                if(aperture<=.001)continue;
                double lo=Math.max(at.y-height*.5,centre.y-radius*aperture);
                double hi=Math.min(at.y+height*.5,centre.y+radius*aperture);
                height=Math.max(0,hi-lo);
                at=new Vec3(at.x,(lo+hi)*.5,at.z);
            }
            add(cards,Layer.CORONA,at,width,height,pilot?164:190,i);
        }

        // Directed streams replace the old tall body-centred vortex during absorption.
        double absorption=blade==null?0:RyujinBankaiTimeline.absorption(phase);
        if(!pilot&&absorption>.01)for(int i=0;i<32;i++){
            int stream=i/8;
            double t=((i%8)+((realTick*.18+stream*.23)%1))/8;
            double angle=stream*Math.PI*.5;
            Vec3 from=centre.add(side.scale(Math.cos(angle)*Math.max(.3,radius*.7)))
                    .add(0,Math.sin(angle)*Math.max(.3,radius*.7),0);
            Vec3 end=blade.hand().lerp(blade.tip(),.3+.18*stream);
            Vec3 at=from.lerp(end,t).add(side.scale(Math.sin(t*10+realTick*.1)*.15*(1-t)));
            add(cards,Layer.ABSORPTION,at,.34*absorption,.9*absorption,220*absorption,i);
        }
        if(pilot)clearMouth(cards,anchor,forward,realTick);
        return cards;
    }

    /** Actor-space staging, never a camera/screen mask. Keep the base rooted while
     * yielding the central jaw silhouette gradually; the side wall stays intense. */
    private static void clearMouth(List<Card> cards,Vec3 anchor,Vec3 forward,double tick){
        double gather=RyujinBankaiTimeline.smooth((tick-144)/40);
        if(gather==0)return;
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        for(int i=0;i<cards.size();i++){
            Card c=cards.get(i);
            if(c.layer!=Layer.CURTAIN&&c.layer!=Layer.INTERMEDIATE&&c.layer!=Layer.BACKDROP)continue;
            double x=c.at.subtract(anchor).dot(side);
            double central=1-RyujinBankaiTimeline.smooth((Math.abs(x)-6)/12);
            double amount=gather*central;
            double floor=c.at.y-c.height*.5;
            double cap=c.layer==Layer.BACKDROP?2.8:1.15;
            double h=c.height+(Math.min(c.height,cap)-c.height)*amount;
            // Roots bend outwards without crossing the actor or changing card count.
            double deflect=Math.tanh(x*.4)*2.2*amount;
            Vec3 at=c.at.add(side.scale(deflect)).add(0,(h-c.height)*.5,0);
            cards.set(i,new Card(c.layer,new Vec3(at.x,floor+h*.5,at.z),c.width,h,c.alpha,c.alternate,c.seed));
        }
    }

    private static void addLateralFire(List<Card> cards,Vec3 anchor,Vec3 forward,Vec3 side,
                                       double phase,double tick,double drain,double burst){
        for(int i=0;i<10;i++){
            int group=i%5;
            double sign=i<5?-1:1;
            double strength=RyujinBankaiTimeline.progress(phase,20+.3*group,23+.3*group)*drain;
            double flicker=.82+.18*Math.sin(tick*.22+i*1.37);
            double h=(.60+.38*noise(i+31)+.48*burst)*strength*flicker;
            Vec3 at=anchor.add(side.scale(sign*(2.7+.59*group+.34*noise(i+8))))
                    .subtract(forward.scale(-.25+.70*group+.37*noise(i+14))).add(0,.04+h*.5,0);
            add(cards,Layer.LATERAL,at,(.82+.42*noise(i+71))*strength,h,(210+37*burst)*strength,i);
        }
    }

    private static void addSmoke(List<Card> cards,Vec3 anchor,Vec3 forward,Vec3 side,
                                 double phase,double tick,double drain){
        for(int i=0;i<12;i++){
            double opacity=RyujinBankaiTimeline.smooth((tick-70-i%4*1.8)/28)*drain;
            double x=-25+50*i/11.0+.65*Math.sin(tick*.037+i);
            double height=6.8+2.2*noise(i+64)+.5*Math.sin(tick*.058+i);
            Vec3 at=anchor.add(side.scale(x)).subtract(forward.scale(16.5+noise(i+10)*2.1))
                    .add(0,8.4+height*.40+noise(i+5)*1.2,0);
            add(cards,Layer.SMOKE,at,7.8+2.1*noise(i+82),height,(130+50*noise(i+18))*opacity,i);
        }
    }

    private static void addBackdrop(List<Card> cards,Vec3 anchor,Vec3 forward,Vec3 side,
                                    double phase,double realTick,double drain,double contract){
        int[] counts=realTick>=RyujinBankaiTimeline.SKULL_FORMATION_TICK?new int[]{12,10,6}:new int[]{18,14,8};
        double[] spans={25,22,19};
        for(int layer=0;layer<counts.length;layer++){
            int count=counts[layer];
            for(int column=0;column<count;column++){
                int seed=layer*31+column;
                double x=((2.0*column/(count-1)-1)*spans[layer]+(noise(seed+7)-.5)*2)
                        *(1-.20*contract);
                double start=20+1.7*noise(seed+19);
                double intensity=RyujinBankaiTimeline.progress(phase,start,start+7)*drain;
                double breath=.88+.12*Math.sin(realTick*.11+noise(seed+27)*6);
                double height=(4.1+layer*2.15+noise(seed+15)*(3.5+layer))*breath*intensity;
                double depth=12.4+(2-layer)*1.55+noise(seed+39)*1.25-1.05*contract;
                double width=(5.8-layer*.85+noise(seed+46)*1.65)*(.72+.28*intensity);
                double alpha=(97+layer*14+noise(seed+55)*68)*intensity;
                Vec3 at=anchor.add(side.scale(x)).subtract(forward.scale(depth)).add(0,.02+height*.5,0);
                add(cards,Layer.BACKDROP,at,width,height,alpha,seed);
            }
        }
    }

    private static void addIntermediate(List<Card> cards,Vec3 anchor,Vec3 forward,Vec3 side,
                                         double phase,double tick,double drain){
        for(int i=0;i<12;i++){
            double strength=RyujinBankaiTimeline.progress(phase,23+i%3*.3,29+i%3*.3)*drain;
            double height=(4.5+2.2*noise(i+413))*(.78+.22*Math.sin(tick*.32+i*1.79))*strength;
            Vec3 at=anchor.add(side.scale(-7+14*i/11.0+.24*Math.sin(tick*.19+i)))
                    .subtract(forward.scale(10.5+noise(i+27)*.8)).add(0,.04+height*.5,0);
            add(cards,Layer.INTERMEDIATE,at,(1.25+.55*noise(i+19))*strength,height,195*strength,i);
        }
    }

    private static void addSkullSmoke(List<Card> cards,Vec3 anchor,Vec3 forward,Vec3 side,double tick){
        var skull=RyujinSkullPresentation.sample(tick);
        double smoke=RyujinSkullPresentation.smoke(tick);
        if(smoke<.001)return;
        for(int i=0;i<4;i++){
            // Replace these billboards with curved bands; do not simply stack more cards.
            if(RyujinSkullVeil.enabled())continue;
            double theta=i*Math.PI*2/4;
            double x=Math.cos(theta)*(17+.5*Math.sin(tick*.15+i));
            double y=15+Math.sin(theta)*12;
            Vec3 at=anchor.add(side.scale(x)).subtract(forward.scale(18.9+.4*noise(i+51))).add(0,y,0);
            add(cards,Layer.SKULL_SMOKE,at,4.8+noise(i+22)*2,5+noise(i+41)*2,
                    160*smoke,i);
        }
        for(int i=0;i<4;i++){
            double sign=i<2?-1:1;
            double x=sign*(i%2==0?24:15),height=3+.8*Math.sin(tick*.18+i);
            Vec3 at=anchor.add(side.scale(x)).subtract(forward.scale(34)).add(0,4.8+height*.5,0);
            add(cards,Layer.SKULL_FIRE,at,2.3,height,170*smoke,i);
        }
        // Nested smoke cavities are behind the open face, never screen-space black masks.
        for(int i=0;i<3;i++){
            Vec3 at=anchor.subtract(forward.scale(22+i*3)).add(0,8.625,0);
            add(cards,Layer.SKULL_THROAT,at,30-i*6,8+24*skull.jawOpen(),
                    (200+i*20)*skull.opacity()*(.65+.35*skull.jawOpen()),i);
        }
    }
}
