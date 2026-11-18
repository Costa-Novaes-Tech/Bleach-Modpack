package com.bleachmod.client.model;

import net.minecraft.world.phys.Vec3;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** Read-only strict parser for copied ryujin_skull_volume.obj (4398 tris, 6 parts). */
public final class RyujinSmokeV21Mesh {
    public record Vertex(Vec3 at, float u, float v, Vec3 normal) {}
    public record Triangle(String part, Vertex a, Vertex b, Vertex c) {}

    private final List<Triangle> triangles;

    private RyujinSmokeV21Mesh(List<Triangle> triangles) {
        this.triangles = List.copyOf(triangles);
    }

    public List<Triangle> triangles() {
        return triangles;
    }

    public static RyujinSmokeV21Mesh read(Reader source) throws IOException {
        var positions = new ArrayList<Vec3>();
        var uvs = new ArrayList<float[]>();
        var normals = new ArrayList<Vec3>();
        var triangles = new ArrayList<Triangle>();
        String part = "";
        try (var reader = new BufferedReader(source)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] t = line.strip().split("\\s+");
                if (t[0].isEmpty() || t[0].startsWith("#")) continue;
                switch (t[0]) {
                    case "v" -> positions.add(new Vec3(Double.parseDouble(t[1]) * 16.0, Double.parseDouble(t[2]) * 16.0, Double.parseDouble(t[3]) * 16.0));
                    case "vt" -> uvs.add(new float[]{(float) Double.parseDouble(t[1]), 1.0F - (float) Double.parseDouble(t[2])});
                    case "vn" -> normals.add(new Vec3(Double.parseDouble(t[1]), Double.parseDouble(t[2]), Double.parseDouble(t[3])).normalize());
                    case "o" -> part = t[1];
                    case "f" -> triangles.add(new Triangle(part, vertex(t[1], positions, uvs, normals), vertex(t[2], positions, uvs, normals), vertex(t[3], positions, uvs, normals)));
                    default -> { /* ignore mtllib/usemtl/s */ }
                }
            }
        }
        return new RyujinSmokeV21Mesh(triangles);
    }

    private static Vertex vertex(String token, List<Vec3> positions, List<float[]> uvs, List<Vec3> normals) {
        String[] ids = token.split("/", -1);
        return new Vertex(
                positions.get(Integer.parseInt(ids[0]) - 1),
                uvs.get(Integer.parseInt(ids[1]) - 1)[0],
                uvs.get(Integer.parseInt(ids[1]) - 1)[1],
                normals.get(Integer.parseInt(ids[2]) - 1)
        );
    }

    public static double jawLift(double open) {
        return 8.0 - 8.0 * open;
    }

    public static Vec3 jawRotate(Vec3 p, double open) {
        double angle = Math.toRadians(-20.0) * open;
        double c = Math.cos(angle), s = Math.sin(angle);
        double y = p.y - 7.0, z = p.z - 6.0;
        return new Vec3(p.x, 7.0 + y * c - z * s, 6.0 + y * s + z * c);
    }

    public static Vec3 pose(String part, Vec3 p, double open, double jawLiftVal) {
        if (part.startsWith("lower_jaw")) {
            return jawRotate(p, open).add(0.0, jawLiftVal, 0.0);
        }
        if (part.equals("throat")) {
            double depth = Math.max(0.0, Math.min(1.0, p.z / 24.0));
            double top = 9.0 + 8.0 + 14.0 * open;
            double bottom = jawRotate(new Vec3(0.0, 9.0, -8.0), open).y + jawLiftVal;
            double center = (top + bottom) * 0.5;
            double half = Math.max(3.2, (top - bottom) * 0.5 + 1.0);
            return new Vec3(p.x, center + (p.y - 9.0) / 7.0 * half, p.z + depth * 2.0 * open);
        }
        return p.add(0.0, 8.0 + 14.0 * open, 0.0);
    }
}
