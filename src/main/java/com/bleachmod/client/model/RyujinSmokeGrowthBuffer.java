package com.bleachmod.client.model;

import com.bleachmod.common.visual.RyujinSkullPresentation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;

/** Reveals smoke from the wall upward, in actor/world coordinates rather than screen coordinates. */
final class RyujinSmokeGrowthBuffer implements VertexConsumer {
    private final VertexConsumer out;
    private final Vector3f origin,up,side;
    private final double tick;
    private float reveal;
    RyujinSmokeGrowthBuffer(VertexConsumer out,Vector3f origin,Vector3f up,Vector3f side,double tick){
        this.out=out;this.origin=new Vector3f(origin);this.up=new Vector3f(up);this.side=new Vector3f(side);this.tick=tick;
    }
    @Override public VertexConsumer vertex(double x,double y,double z){
        var p=new Vector3f((float)x,(float)y,(float)z).sub(origin);
        reveal=RyujinSkullPresentation.reveal(tick,p.dot(up),p.dot(side));
        out.vertex(x,y,z);return this;
    }
    @Override public VertexConsumer color(int r,int g,int b,int a){out.color(r,g,b,(int)(a*reveal));return this;}
    @Override public VertexConsumer uv(float u,float v){out.uv(u,v);return this;}
    @Override public VertexConsumer overlayCoords(int u,int v){out.overlayCoords(u,v);return this;}
    @Override public VertexConsumer uv2(int u,int v){out.uv2(u,v);return this;}
    @Override public VertexConsumer normal(float x,float y,float z){out.normal(x,y,z);return this;}
    @Override public void defaultColor(int r,int g,int b,int a){out.defaultColor(r,g,b,(int)(a*reveal));}
    @Override public void unsetDefaultColor(){out.unsetDefaultColor();}
    @Override public void endVertex(){out.endVertex();}
}
