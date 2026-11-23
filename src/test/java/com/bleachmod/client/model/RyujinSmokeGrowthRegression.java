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
        // A closed shell must meet at its longitude seam after animation too.
        for(double tick:new double[]{90,116,144,172,198})for(int seed:new int[]{0,42}) {
            for(double v:new double[]{0,.2,.5,.8,1}) {
                var a=RyujinSmokeBody.move(RyujinSmokeBody.core(0,v),tick,seed);
                var b=RyujinSmokeBody.move(RyujinSmokeBody.core(1,v),tick,seed);
                if(a.distanceTo(b)>1e-8)throw new AssertionError("Smoke shell seam opened");
                var next=RyujinSmokeBody.move(RyujinSmokeBody.core(0,v),tick+.01,seed);
                if(a.distanceTo(next)>.01)throw new AssertionError("Discontinuous smoke body motion");
            }
            if(RyujinSmokeBody.growth(tick,40)>RyujinSmokeBody.growth(tick,2))
                throw new AssertionError("Smoke crown precedes wall connection");
        }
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

        // P1 isolation: production v21 readiness depends only on smoke + skullBase, never on experimental core.
        if (!RyujinSmokeV21Material.productionReady(new Object(), new Object()))
            throw new AssertionError("Production v21 shaders should report ready without experimental core");
        if (RyujinSmokeV21Material.productionReady(null, new Object()) || RyujinSmokeV21Material.productionReady(new Object(), null))
            throw new AssertionError("Missing production v21 shader must not report ready");
        if (RyujinSmokeV21Material.opaqueCoreExperimentEnabled() || RyujinSmokeV21Material.opaqueCoreExperimentReady())
            throw new AssertionError("Experimental opaque core must stay disabled by default");

        // P0 rear bite occluder: closed jaw (open=0) must seal rear behind sun/corona with vertical overlap
        // and extend below the solar disk floor (Y_skull <= 0) while leaving frontal solar aperture (|X|<15, Z<0) untouched.
        double closedLift = RyujinSmokeV21Mesh.jawLift(0.0);
        var cranBot = RyujinSmokeV21Renderer.occluderPoint(0, 0.5F, 0.12F, 0.0, closedLift);
        var jawTop = RyujinSmokeV21Renderer.occluderPoint(1, 0.5F, 0.86F, 0.0, closedLift);
        var jawBot = RyujinSmokeV21Renderer.occluderPoint(1, 0.5F, 0.08F, 0.0, closedLift);
        if (cranBot.y >= jawTop.y - 2.0)
            throw new AssertionError("Closed bite rear occluder lacks vertical overlap between cranium and jaw");
        if (jawBot.y > 0.0)
            throw new AssertionError("Closed bite rear jaw occluder leaves lower gap above floor: y=" + jawBot.y);
        if (cranBot.z <= 2.0 || jawTop.z <= 2.0)
            throw new AssertionError("Rear occluder must stay behind the swallowed sun/corona in frontal view");
        for (int shell : new int[]{2, 3, 4, 5}) {
            var flank = RyujinSmokeV21Renderer.occluderPoint(shell, 0.0F, 0.5F, 0.0, closedLift);
            if (Math.abs(flank.x) < 15.0)
                throw new AssertionError("Lateral occluder flank encroaches on frontal solar aperture: x=" + flank.x);
        }
        // Open jaw (open=1, tick 193) must separate cranium and jaw rear shells in step with jaw opening.
        double openLift = RyujinSmokeV21Mesh.jawLift(1.0);
        var openCranBot = RyujinSmokeV21Renderer.occluderPoint(0, 0.5F, 0.12F, 1.0, openLift);
        var openJawTop = RyujinSmokeV21Renderer.occluderPoint(1, 0.5F, 0.86F, 1.0, openLift);
        if (openCranBot.y - openJawTop.y < 10.0)
            throw new AssertionError("Open jaw rear shells did not separate with jaw opening");
    }
    private RyujinSmokeGrowthRegression(){ }
}
