package com.bleachmod.client.spirit;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.*;
import java.util.*;

/**
 * Draws the pieces of a spirit as their {@link ModelPart}s would, in a third of the time: the eight corners of a box are turned once and not once
 * per side, nothing is allocated, and sides that look away from the camera are not sent. The bones stay ordinary model parts.
 */
final class SpiritMesh {
    /** {@code boxes}: per box, two corners, the texture edges u0..u5 and v0..v2, 1 when its texture has holes, through which its far sides are seen, and where it is drawn: 0 only close, 1 everywhere, 2 only far away, 3 only as the image in the mirror. */
    private static final class Bone {
        final ModelPart part; final float[] boxes; final List<Bone> children = new ArrayList<>(); boolean far;
        Bone(ModelPart part, float[] boxes) { this.part = part; this.boxes = boxes; }
        /** Whether it or anything it carries is part of the simple body. */
        boolean mark() { for (int i = 16; i < boxes.length; i += STRIDE) far |= boxes[i] > 0; for (var c : children) far |= c.mark(); return far; }
    }
    static final int STRIDE = 17;
    private final Bone root; private final float[] x = new float[8], y = new float[8], z = new float[8]; private final Vector3f p = new Vector3f(), nx = new Vector3f(), ny = new Vector3f(), nz = new Vector3f();

    SpiritMesh(ModelPart pieces, String[] bones, Map<String, float[]> boxes) {
        var made = new HashMap<String, Bone>(); root = new Bone(pieces, new float[0]); made.put("", root);
        for (String bone : bones) { int cut = bone.indexOf('/'); String name = bone.substring(cut + 1); var parent = made.get(bone.substring(0, cut)); var b = new Bone(parent.part.getChild(name), boxes.getOrDefault(name, new float[0])); parent.children.add(b); made.put(name, b); }
        root.mark();
    }
    /** {@code far}: the simple body of the distance. {@code hide}: leave out what looks away. Only where the camera is at the origin and sees in perspective, as in the world. */
    void render(PoseStack pose, VertexConsumer out, int light, int overlay, boolean hide, boolean far, boolean image) { this.hide = hide; this.far = far; this.image = image; render(root, pose, out, light, overlay); }
    private boolean hide, far, image;
    /** The sword in the mirror keeps a light of its own, as the blades under the trees do, or the night would hide it. */
    private static final int IMAGE_LIGHT = 12 << 4;
    private void render(Bone bone, PoseStack pose, VertexConsumer out, int light, int overlay) {
        if (!bone.part.visible || far && !bone.far) return; pose.pushPose(); bone.part.translateAndRotate(pose);
        if (bone.boxes.length > 0) boxes(bone.boxes, pose.last(), out, light, overlay);
        for (int i = 0; i < bone.children.size(); i++) render(bone.children.get(i), pose, out, light, overlay); pose.popPose();
    }
    private void boxes(float[] b, PoseStack.Pose pose, VertexConsumer out, int light, int overlay) {
        var m = pose.pose(); var n = pose.normal(); n.transform(nx.set(1, 0, 0)); n.transform(ny.set(0, 1, 0)); n.transform(nz.set(0, 0, 1));
        for (int o = 0; o < b.length; o += STRIDE) {
            float where = b[o + 16]; if (where == 3 ? !image : where == (far ? 0 : 2)) continue;
            int lit = where == 3 ? light & ~0xFFFF | java.lang.Math.max(light & 0xFFFF, IMAGE_LIGHT) : light;
            for (int i = 0; i < 8; i++) { m.transformPosition(b[o + ((i & 1) == 0 ? 0 : 3)] / 16, b[o + ((i & 2) == 0 ? 1 : 4)] / 16, b[o + ((i & 4) == 0 ? 2 : 5)] / 16, p); x[i] = p.x; y[i] = p.y; z[i] = p.z; }
            float u0 = b[o + 6], u1 = b[o + 7], u2 = b[o + 8], u3 = b[o + 9], u4 = b[o + 10], u5 = b[o + 11], v0 = b[o + 12], v1 = b[o + 13], v2 = b[o + 14];
            // Bit 0 to 5: the sides at the near and far end of each axis that can be seen.
            int seen = 63; if (hide && b[o + 15] == 0) seen = facing(1, 0) | facing(2, 2) | facing(4, 4);
            if ((seen & 4) != 0) side(out, 5, 4, 0, 1, u1, v0, u2, v1, ny, -1, lit, overlay); if ((seen & 8) != 0) side(out, 3, 2, 6, 7, u2, v1, u3, v0, ny, 1, lit, overlay);
            if ((seen & 1) != 0) side(out, 0, 4, 6, 2, u0, v1, u1, v2, nx, -1, lit, overlay); if ((seen & 16) != 0) side(out, 1, 0, 2, 3, u1, v1, u2, v2, nz, -1, lit, overlay);
            if ((seen & 2) != 0) side(out, 5, 1, 3, 7, u2, v1, u4, v2, nx, 1, lit, overlay); if ((seen & 32) != 0) side(out, 4, 5, 7, 6, u4, v1, u5, v2, nz, 1, lit, overlay);
        }
    }
    private int facing(int corner, int bit) {
        float ex = x[corner] - x[0], ey = y[corner] - y[0], ez = z[corner] - z[0]; return (ex * x[0] + ey * y[0] + ez * z[0] > 0 ? 1 << bit : 0) | (ex * x[corner] + ey * y[corner] + ez * z[corner] < 0 ? 2 << bit : 0);
    }
    private void side(VertexConsumer out, int a, int b, int c, int d, float u0, float v0, float u1, float v1, Vector3f n, float way, int light, int overlay) {
        float nx = n.x * way, ny = n.y * way, nz = n.z * way;
        out.vertex(x[a], y[a], z[a], 1, 1, 1, 1, u1, v0, overlay, light, nx, ny, nz); out.vertex(x[b], y[b], z[b], 1, 1, 1, 1, u0, v0, overlay, light, nx, ny, nz);
        out.vertex(x[c], y[c], z[c], 1, 1, 1, 1, u0, v1, overlay, light, nx, ny, nz); out.vertex(x[d], y[d], z[d], 1, 1, 1, 1, u1, v1, overlay, light, nx, ny, nz);
    }
}
