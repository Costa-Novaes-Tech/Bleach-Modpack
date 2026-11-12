package com.bleachmod.client.model;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

/** Exercises the actual quad clipper used by the solar renderer, including observer rotations. */
public final class RyujinMaskRegression {
    private record Sample(Vector3f point,float v,int alpha,int light){ }
    private static final class Capture implements VertexConsumer {
        final List<Sample> vertices=new ArrayList<>();
        Vector3f point;float v;int alpha,light;
        @Override public VertexConsumer vertex(double x,double y,double z){point=new Vector3f((float)x,(float)y,(float)z);return this;}
        @Override public VertexConsumer color(int r,int g,int b,int a){if(r!=200||g!=100||b!=50)throw new AssertionError("Tint changed");alpha=a;return this;}
        @Override public VertexConsumer uv(float u,float v){this.v=v;return this;}
        @Override public VertexConsumer overlayCoords(int u,int v){return this;}
        @Override public VertexConsumer uv2(int u,int v){light=u|(v<<16);return this;}
        @Override public VertexConsumer normal(float x,float y,float z){return this;}
        @Override public void defaultColor(int r,int g,int b,int a){ }
        @Override public void unsetDefaultColor(){ }
        @Override public void endVertex(){vertices.add(new Sample(point,v,alpha,light));}
    }
    public static void verify(){
        for(float pitch:new float[]{0,.6F})for(float yaw:new float[]{0,.8F,2.3F}){
            Matrix4f transform=new Matrix4f().rotateX(pitch).rotateY(yaw);
            var top=transform.transformPosition(new Vector3f(0,.75F,0));
            var bottom=transform.transformPosition(new Vector3f(0,-.5F,0));
            var up=transform.transformDirection(new Vector3f(0,1,0)).normalize();
            var capture=new Capture();
            VertexConsumer clip=new PortalClippedBuffer(new PortalClippedBuffer(capture,bottom,up),top,new Vector3f(up).negate());
            for(float[] xy:new float[][]{{-2,-2},{2,-2},{2,2},{-2,2}}){
                var p=transform.transformPosition(new Vector3f(xy[0],xy[1],0));
                clip.vertex(p.x,p.y,p.z).color(200,100,50,160).uv((xy[0]+2)/4,(xy[1]+2)/4)
                        .overlayCoords(0,0).uv2(240,240).normal(0,0,-1).endVertex();
            }
            if(capture.vertices.isEmpty()||capture.vertices.size()%4!=0)throw new AssertionError("Missing clipped quads");
            Matrix4f inverse=new Matrix4f(transform).invert();
            float lo=Float.POSITIVE_INFINITY,hi=Float.NEGATIVE_INFINITY;
            for(var sample:capture.vertices){
                var p=inverse.transformPosition(new Vector3f(sample.point));
                if(p.y<-.5001||p.y>.7501||Math.abs(sample.v-(p.y+2)/4)>.0001
                        ||sample.alpha!=160||sample.light!=(240|(240<<16)))throw new AssertionError("Clip lost position/UV/material");
                lo=Math.min(lo,p.x);hi=Math.max(hi,p.x);
            }
            if(Math.abs(lo+2)>.0001||Math.abs(hi-2)>.0001)throw new AssertionError("Clip shrank the disk width");
        }
    }
    private RyujinMaskRegression(){ }
}
