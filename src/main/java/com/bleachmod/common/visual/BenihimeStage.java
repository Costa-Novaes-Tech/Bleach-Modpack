package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import static com.bleachmod.common.visual.BenihimeEntranceTimeline.progress;

/** Presentation only: no blocks, collision, time of day, status effects or player movement. */
public final class BenihimeStage {
    private BenihimeStage() { }
    public static double floorWeight(double age) {
        return progress(age,72,108)*(1-progress(age,520,560));
    }
    public static double darkness(double age) {
        return .66*progress(age,72,120)*(1-progress(age,376,466));
    }
    /** Theatrical rim penumbra that stays strongly atmospheric during invocation & final anime/manga pose (72..558). */
    public static double finalePenumbra(double age) {
        return .56*progress(age,72,120)*(1-progress(age,520,558));
    }
    /** Converging spotlight intensity aimed at the centered player throughout the transformation. */
    public static double spotlightWeight(double age) {
        return progress(age,82,128)*(1-progress(age,518,554));
    }
    /** Bounded candidates stay in the rear hemisphere; identical scores retain the original axis. */
    public static float chooseYaw(float yaw,ToDoubleFunction<Vec3> obstruction) {
        float best=yaw;double score=Double.POSITIVE_INFINITY;
        for(int offset:new int[]{0,-25,25,-50,50,-75,75}) {
            float candidate=yaw+offset;double value=obstruction.applyAsDouble(Vec3.directionFromRotation(0,candidate));
            if(!Double.isFinite(value))continue;
            value+=Math.abs(offset)*.035;
            if(value<score){score=value;best=candidate;}
        }
        return best;
    }
    /** Final first-person approach happens after orbiting to the rear, away from the face. */
    public static Vec3 returnEye(Vec3 start,Vec3 target,Vec3 look,double blend) {
        double t=Math.max(0,Math.min(1,blend));
        if(t==0)return start;if(t==1)return target;
        Vec3 delta=start.subtract(target);double radius=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(radius<.001)return start.lerp(target,t);
        double a=Math.atan2(delta.z,delta.x),b=Math.atan2(-look.z,-look.x);
        double turn=Math.atan2(Math.sin(b-a),Math.cos(b-a));
        double orbit=progress(t*560,0,392),approach=progress(t*560,392,560);
        double r=(radius*(1-orbit)+Math.min(radius,2.2)*orbit)*(1-approach);
        return target.add(Math.cos(a+turn*orbit)*r,delta.y*(1-t),Math.sin(a+turn*orbit)*r);
    }
    public static double mask(double x,double y,double centerX,double centerY,double radiusX,double radiusY) {
        double dx=(x-centerX)/Math.max(1,radiusX),dy=(y-centerY)/Math.max(1,radiusY);
        double r=Math.sqrt(dx*dx+dy*dy);
        double t=Math.max(0,Math.min(1,(r-.7)/.8));
        return t*t*(3-2*t);
    }
    public static List<BenihimeGeometry.Quad> floor(Vec3 origin,Vec3 forward,double age) {
        double weight=floorWeight(age);if(weight<=0)return List.of();
        Vec3 f=new Vec3(forward.x,0,forward.z).normalize(),left=SenbonGeometry.left(f);
        var out=new ArrayList<BenihimeGeometry.Quad>(468);
        for(int x=-9;x<9;x++)for(int z=-4;z<22;z++) {
            double cx=x+.5,cz=z+.5;
            double spot=Math.exp(-(cx*cx+cz*cz)/3.6);
            double handGlow=Math.exp(-((Math.abs(cx)-1.45)*(Math.abs(cx)-1.45)+(cz-1.15)*(cz-1.15))/1.6)*0.42;
            double pool=Math.min(1.0,spot+handGlow);
            double edge=Math.min(Math.min(x+10,9-x),Math.min(z+5,22-z))/2.;
            int alpha=(int)(248*weight*Math.min(1,edge));
            // Velvet dark-crimson penumbra perimeter converging into warm ivory-gold spotlight at player center
            int r=18+(int)(pool*148),g=9+(int)(pool*126),b=16+(int)(pool*92);
            int color=r<<24|g<<16|b<<8|alpha;
            Vec3 a=origin.add(left.scale(x)).subtract(f.scale(z)).add(0,.018,0);
            Vec3 right=left,back=f.scale(-1);
            out.add(new BenihimeGeometry.Quad(a,a.add(right),a.add(right).add(back),a.add(back),color));
        }
        return List.copyOf(out);
    }

    /**
     * Delicate, edge-feathered converging spotlight shafts descending from high stage rigs
     * to the player's center without obscuring Benihime's porcelain face or kimono behind him.
     */
    public static List<BenihimeGeometry.Quad> spotlightBeams(Vec3 origin,Vec3 forward,double age) {
        double w=spotlightWeight(age);if(w<=0.01)return List.of();
        Vec3 f=new Vec3(forward.x,0,forward.z);
        if(f.lengthSqr()<1e-5)f=new Vec3(0,0,1); else f=f.normalize();
        Vec3 left=SenbonGeometry.left(f),behind=f.scale(-1.0);
        // Converge slightly above the player's shoulders/feet so the beam frames him cleanly
        Vec3 target=origin.add(0,0.06,0).add(behind.scale(-0.08));
        // Two full-height theatrical spotlight shafts from above the frame converging in a clean "V" onto the player
        Vec3[] origins={
                origin.add(left.scale(4.6)).add(0,10.5,0).add(behind.scale(-1.4)),
                origin.add(left.scale(-4.6)).add(0,10.5,0).add(behind.scale(-1.4))
        };
        var out=new ArrayList<BenihimeGeometry.Quad>(4);
        for(int i=0;i<origins.length;i++) {
            Vec3 top=origins[i];
            Vec3 axis=target.subtract(top).normalize();
            Vec3 sideA=axis.cross(new Vec3(0,1,0));
            if(sideA.lengthSqr()<1e-4)sideA=left; else sideA=sideA.normalize();
            double topR=0.10;
            double botR=0.64;
            int alpha=(int)(w*20);
            int color=(255<<24)|(240<<16)|(206<<8)|Math.max(1,Math.min(255,alpha));
            Vec3 t1=top.add(sideA.scale(-topR)),t2=top.add(sideA.scale(topR));
            Vec3 b2=target.add(sideA.scale(botR)),b1=target.add(sideA.scale(-botR));
            out.add(new BenihimeGeometry.Quad(t1,t2,b2,b1,color));
        }
        return List.copyOf(out);
    }
}
