package com.bleachmod.client.model;

import com.bleachmod.common.visual.*;
import net.minecraft.world.phys.Vec3;

/** Geometry/material contracts; actual GLSL appearance still requires the client. */
public final class RyujinSkullFlowRegression {
    private static void require(boolean ok){if(!ok)throw new AssertionError("Skull flow contract");}
    public static void masks(){
        for(float[] uv:new float[][]{{.31F,.42F},{.69F,.42F},{.5F,.53F},{.5F,.68F},{.5F,.855F}})
            require(RyujinSkullFlow.mask(uv[0],uv[1])==0);
        for(float[] uv:new float[][]{{.5F,.18F},{.2F,.57F},{.8F,.57F},{.5F,.95F}})
            require(RyujinSkullFlow.mask(uv[0],uv[1])>.5);
        for(int x=0;x<=100;x++)for(int y=0;y<=100;y++){
            float mask=RyujinSkullFlow.mask(x/100F,y/100F);
            require(Float.isFinite(mask)&&mask>=0&&mask<=1);
            require(Math.abs(mask-RyujinSkullFlow.mask(1-x/100F,y/100F))<.00001);
        }
        require(RyujinSkullFlow.mask(Float.NaN,.5F)==0);
    }
    public static void motion(){
        var source=new Vec3(3,7,-8);
        for(double t:new double[]{0,70,115,116,210,320,Double.NaN})
            require(RyujinSkullFlow.sample(t,1,true).strength()==0);
        require(RyujinSkullFlow.sample(180,1,false).strength()==0);
        for(int t=117;t<210;t++){
            var frame=RyujinSkullFlow.sample(t,7,true);
            require(frame.equals(RyujinSkullFlow.sample(t,7,true)));
            for(float[] uv:new float[][]{{.5F,.18F},{.2F,.57F},{.8F,.57F},{.5F,.95F}}){
                float mask=RyujinSkullFlow.mask(uv[0],uv[1]);
                var a=RyujinSkullFlow.deform(source,uv[0],uv[1],mask,frame);
                var b=RyujinSkullFlow.deform(source,uv[0],uv[1],mask,RyujinSkullFlow.sample(t+.001,7,true));
                require(a.distanceTo(source)<.16&&a.distanceTo(b)<.0001);
            }
            require(RyujinSkullFlow.deform(source,.31F,.42F,0,frame).equals(source));
        }
        require(!RyujinSkullFlow.sample(180,7,true).equals(RyujinSkullFlow.sample(180,8,true)));
    }
    public static void veil(){
        var zero=Vec3.ZERO;var front=new Vec3(0,0,1);
        var high=RyujinFireLayout.Detail.HIGH;
        require(RyujinSkullVeil.sample(zero,front,180,high,3,true).size()==16);
        require(RyujinSkullVeil.sample(zero,front,180,RyujinFireLayout.Detail.MEDIUM,3,true).size()==8);
        require(RyujinSkullVeil.sample(zero,front,180,RyujinFireLayout.Detail.LOW,3,true).size()==2);
        require(RyujinSkullVeil.sample(zero,front,180,high,3,false).isEmpty());
        for(int t:new int[]{0,70,115,116,210,320})require(RyujinSkullVeil.sample(zero,front,t,high,3,true).isEmpty());
        var offset=new Vec3(17,3,-12);
        var a=RyujinSkullVeil.sample(zero,front,180,high,3,true);
        var b=RyujinSkullVeil.sample(offset,front,180,high,3,true);
        var c=RyujinSkullVeil.sample(zero,front,180.001,high,3,true);
        var rotated=RyujinSkullVeil.sample(zero,new Vec3(1,0,0),180,high,3,true);
        require(a.equals(RyujinSkullVeil.sample(zero,front,180,high,3,true)));
        for(int i=0;i<a.size();i++){
            var q=a.get(i);
            require(q.a().add(offset).distanceTo(b.get(i).a())<.000001);
            require(q.a().distanceTo(c.get(i).a())<.001);
            require(new Vec3(q.a().z,q.a().y,-q.a().x).distanceTo(rotated.get(i).a())<.000001);
            require(q.alphaFrom()>0&&q.alphaFrom()<=105&&q.alphaTo()>0&&q.alphaTo()<=105);
            if(i%4!=3){
                require(q.c().equals(a.get(i+1).b())&&q.d().equals(a.get(i+1).a()));
                require(q.alphaTo()==a.get(i+1).alphaFrom());
            }
        }
    }
}
