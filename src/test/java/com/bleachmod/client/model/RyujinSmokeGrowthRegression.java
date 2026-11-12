package com.bleachmod.client.model;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Exercises the real vertex reveal under independent observer rotations. */
public final class RyujinSmokeGrowthRegression {
    private static final class Capture implements VertexConsumer {
        int alpha,light;float u,v;
        @Override public VertexConsumer vertex(double x,double y,double z){return this;}
        @Override public VertexConsumer color(int r,int g,int b,int a){if(r!=200||g!=100||b!=50)throw new AssertionError("Tint changed");alpha=a;return this;}
        @Override public VertexConsumer uv(float u,float v){this.u=u;this.v=v;return this;}
        @Override public VertexConsumer overlayCoords(int u,int v){return this;}
        @Override public VertexConsumer uv2(int u,int v){light=u|(v<<16);return this;}
        @Override public VertexConsumer normal(float x,float y,float z){return this;}
        @Override public void defaultColor(int r,int g,int b,int a){ }
        @Override public void unsetDefaultColor(){ }
        @Override public void endVertex(){ }
    }
    public static void verify(){
        for(float yaw:new float[]{0,.61F,1.57F})for(float pitch:new float[]{0,.35F}){
            Matrix4f view=new Matrix4f().rotateX(pitch).rotateY(yaw);
            Vector3f origin=view.transformPosition(new Vector3f(9,3,-7));
            Vector3f up=view.transformDirection(new Vector3f(0,1,0)).normalize();
            Vector3f side=view.transformDirection(new Vector3f(1,0,0)).normalize();
            for(int tick:new int[]{116,128,144,156,172})for(float height:new float[]{5,16,30}){
                var sink=new Capture();var out=new RyujinSmokeGrowthBuffer(sink,origin,up,side,tick);
                var vertex=view.transformPosition(new Vector3f(12,3+height,-7));
                out.vertex(vertex.x,vertex.y,vertex.z).color(200,100,50,180).uv(.25F,.75F)
                        .overlayCoords(0,0).uv2(240,240).normal(0,1,0).endVertex();
                int expected=(int)(180*com.bleachmod.common.visual.RyujinSkullPresentation.reveal(tick,height,3));
                if(Math.abs(sink.alpha-expected)>1||sink.u!=.25F||sink.v!=.75F||sink.light!=(240|(240<<16)))
                    throw new AssertionError("Reveal depends on view or lost UV/light");
            }
        }
        if(com.bleachmod.common.visual.RyujinSkullPresentation.reveal(144,8,0)
                <=com.bleachmod.common.visual.RyujinSkullPresentation.reveal(144,28,0))
            throw new AssertionError("The crown formed before the rising smoke reached it");
    }
    private RyujinSmokeGrowthRegression(){ }
}
