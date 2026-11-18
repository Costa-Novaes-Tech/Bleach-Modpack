package com.bleachmod.common.visual;

import net.minecraft.world.phys.Vec3;
import java.io.*;
import java.util.*;

/** Strict subset of the native Blockbench OBJ export. Never resolves MTL paths,
 * downloads resources or interprets arbitrary OBJ commands. Positions are pixels. */
public final class RyujinSkullMesh {
    public record Vertex(Vec3 at,float u,float v,Vec3 normal,float smokeMask) { }
    public record Triangle(String part,Vertex a,Vertex b,Vertex c) { }
    private final List<Triangle> triangles;
    private RyujinSkullMesh(List<Triangle> triangles){
        this.triangles=List.copyOf(triangles);
    }
    public List<Triangle> triangles(){return triangles;}

    public static RyujinSkullMesh read(Reader source) throws IOException {
        var positions=new ArrayList<Vec3>();var uv=new ArrayList<float[]>();var normals=new ArrayList<Vec3>();
        var triangles=new ArrayList<Triangle>();String part="";
        try(var reader=new BufferedReader(source)){
            String line;int number=0;
            while((line=reader.readLine())!=null){
                if(++number>100_000)throw new IOException("Skull OBJ exceeds line budget");
                String[] t=line.strip().split("\\s+");
                if(t[0].isEmpty()||t[0].startsWith("#"))continue;
                try{
                    switch(t[0]){
                        case "v" -> {exact(t,4);positions.add(new Vec3(value(t[1])*16,value(t[2])*16,value(t[3])*16));}
                        case "vt" -> {exact(t,3);uv.add(new float[]{(float)value(t[1]),1-(float)value(t[2])});}
                        case "vn" -> {exact(t,4);normals.add(new Vec3(value(t[1]),value(t[2]),value(t[3])).normalize());}
                        case "o" -> {exact(t,2);part=t[1];if(!part.matches("(cranium|lower_jaw)_[a-z0-9_]+|throat"))throw new IllegalArgumentException("Unknown skull part");}
                        case "f" -> {
                            if(part.isEmpty()||t.length!=4)throw new IllegalArgumentException("Expected named triangles");
                            triangles.add(new Triangle(part,vertex(t[1],positions,uv,normals),vertex(t[2],positions,uv,normals),vertex(t[3],positions,uv,normals)));
                            if(triangles.size()>6000)throw new IllegalArgumentException("Skull triangle budget exceeded");
                        }
                        case "mtllib","usemtl","s" -> { /* appearance is owned by our renderer */ }
                        default -> throw new IllegalArgumentException("Unsupported OBJ command: "+t[0]);
                    }
                }catch(IllegalArgumentException|IndexOutOfBoundsException error){throw new IOException("Invalid skull OBJ line "+number,error);}
            }
        }
        if(triangles.isEmpty()||triangles.stream().noneMatch(t->t.part.equals("throat")))throw new IOException("Incomplete skull mesh");
        return new RyujinSkullMesh(triangles);
    }
    private static Vertex vertex(String token,List<Vec3> positions,List<float[]> uv,List<Vec3> normals){
        String[] ids=token.split("/",-1);exact(ids,3);
        Vec3 at=positions.get(index(ids[0],positions.size())),normal=normals.get(index(ids[2],normals.size()));
        float[] tex=uv.get(index(ids[1],uv.size()));
        return new Vertex(at,tex[0],tex[1],normal,RyujinSkullFlow.mask(tex[0],tex[1]));
    }
    private static int index(String text,int size){int i=Integer.parseInt(text);if(i<=0||i>size)throw new IllegalArgumentException("Invalid index");return i-1;}
    private static void exact(String[] tokens,int size){if(tokens.length!=size)throw new IllegalArgumentException("Unexpected field count");}
    private static double value(String text){double v=Double.parseDouble(text);if(!Double.isFinite(v)||Math.abs(v)>1000)throw new IllegalArgumentException("Invalid coordinate");return v;}

    /** The jaw moves down to open, up to bite. The previous whole-mesh ground
     * correction inverted this motion; a spectral chin may dissolve into terrain. */
    public double jawLift(double open){
        return 8-8*open;
    }
    public static Vec3 jawRotate(Vec3 p,double open){
        double angle=Math.toRadians(-20)*open,c=Math.cos(angle),s=Math.sin(angle);
        double y=p.y-7,z=p.z-6;
        return new Vec3(p.x,7+y*c-z*s,6+y*s+z*c);
    }
    public static Vec3 pose(String part,Vec3 p,double open,double jawLift){
        if(part.startsWith("lower_jaw"))return jawRotate(p,open).add(0,jawLift,0);
        if(part.equals("throat")){
            // The rim follows both lips; deeper rings remain recessed as it opens.
            double depth=Math.max(0,Math.min(1,p.z/24));
            double top=9+8+14*open;
            double bottom=jawRotate(new Vec3(0,9,-8),open).y+jawLift;
            double center=(top+bottom)*.5,half=Math.max(3.2,(top-bottom)*.5+1);
            return new Vec3(p.x,center+(p.y-9)/7*half,p.z+depth*2*open);
        }
        return p.add(0,8+14*open,0);
    }
    /** Exact world transform of the v19 mesh (pixels, not block units). */
    public static Vec3 world(Vec3 anchor,Vec3 forward,Vec3 posed){
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        return anchor.subtract(side.scale(posed.x*1.25)).subtract(forward.scale(26+posed.z))
                .add(0,posed.y*.625-2,0);
    }
}
