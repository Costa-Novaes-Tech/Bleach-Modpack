package com.bleachmod.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The player's own body (skin, clothes and hair are all in the skin texture) posed limb by limb and drawn flat on a screen,
 * orthographically, as the design renders it. Model pixels, y up, front +z, the right arm at -x, origin at the hips.
 */
final class SceneAvatar {
    /** Rotations in degrees, applied X, then Y, then Z. A negative X lifts a limb forward; Z opens it. */
    record Pose(float headX, float headY, float rightArmX, float rightArmZ, float leftArmX, float leftArmZ,
                float rightLegX, float rightLegZ, float leftLegX, float leftLegZ, boolean eyesClosed) { }

    private static final int MAX = 6 * 2 * 6 + 4;
    private final float[] xyz = new float[MAX * 12], uv = new float[MAX * 8], light = new float[MAX];
    private int quads;
    float minX, minY, maxX, maxY;
    private final ResourceLocation skin;

    /**
     * @param view rotation from the model to the screen (x right, y up, z towards the viewer)
     * @param x    screen position of the hips
     * @param unit screen units per model pixel
     */
    SceneAvatar(AbstractClientPlayer player, Pose pose, Matrix3f view, float x, float y, float unit) {
        skin = player.getSkinTextureLocation();
        int arm = "slim".equals(player.getModelName()) ? 3 : 4;
        Matrix3f still = new Matrix3f();
        Vector3f zero = new Vector3f();
        part(16, 16, 8, 12, 4, -4, 0, -2, 0, still, zero);
        part(16, 32, 8, 12, 4, -4, 0, -2, .25F, still, zero);
        Matrix3f head = zyx(pose.headX, pose.headY, 0);
        Vector3f neck = new Vector3f(0, 12, 0);
        part(0, 0, 8, 8, 8, -4, 12, -4, 0, head, neck);
        part(32, 0, 8, 8, 8, -4, 12, -4, .5F, head, neck);
        if (pose.eyesClosed) eyes(head, neck);
        Matrix3f right = zyx(pose.rightArmX, 0, pose.rightArmZ), left = zyx(pose.leftArmX, 0, pose.leftArmZ);
        Vector3f rightShoulder = new Vector3f(-5, 10, 0), leftShoulder = new Vector3f(5, 10, 0);
        part(40, 16, arm, 12, 4, -4 - arm, 0, -2, 0, right, rightShoulder);
        part(40, 32, arm, 12, 4, -4 - arm, 0, -2, .25F, right, rightShoulder);
        part(32, 48, arm, 12, 4, 4, 0, -2, 0, left, leftShoulder);
        part(48, 48, arm, 12, 4, 4, 0, -2, .25F, left, leftShoulder);
        Matrix3f rightLeg = zyx(pose.rightLegX, 0, pose.rightLegZ), leftLeg = zyx(pose.leftLegX, 0, pose.leftLegZ);
        Vector3f rightHip = new Vector3f(-2, 0, 0), leftHip = new Vector3f(2, 0, 0);
        part(0, 16, 4, 12, 4, -4, -12, -2, 0, rightLeg, rightHip);
        part(0, 32, 4, 12, 4, -4, -12, -2, .25F, rightLeg, rightHip);
        part(16, 48, 4, 12, 4, 0, -12, -2, 0, leftLeg, leftHip);
        part(0, 48, 4, 12, 4, 0, -12, -2, .25F, leftLeg, leftHip);

        Vector3f p = new Vector3f();
        minX = minY = Float.MAX_VALUE;
        maxX = maxY = -Float.MAX_VALUE;
        for (int i = 0; i < quads * 4; i++) {
            view.transform(p.set(xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]));
            xyz[i * 3] = x + p.x * unit;
            xyz[i * 3 + 1] = y - p.y * unit;
            xyz[i * 3 + 2] = p.z * unit;
            minX = Math.min(minX, xyz[i * 3]); maxX = Math.max(maxX, xyz[i * 3]);
            minY = Math.min(minY, xyz[i * 3 + 1]); maxY = Math.max(maxY, xyz[i * 3 + 1]);
        }
        normals = view;
    }

    private final Matrix3f normals;
    private final float[] nx = new float[MAX * 3];

    static Matrix3f zyx(float x, float y, float z) {
        return new Matrix3f().rotationZ((float) Math.toRadians(z)).rotateY((float) Math.toRadians(y)).rotateX((float) Math.toRadians(x));
    }

    private void part(int u, int v, int w, int h, int d, float x, float y, float z, float inflate, Matrix3f turn, Vector3f pivot) {
        float x0 = x - inflate, x1 = x + w + inflate, y0 = y - inflate, y1 = y + h + inflate, z0 = z - inflate, z1 = z + d + inflate;
        float X = x1 - x0, Y = y1 - y0, Z = z1 - z0;
        face(turn, pivot, x0, y1, z0, 0, 0, Z, 0, -Y, 0, -1, 0, 0, u, v + d, d, h);
        face(turn, pivot, x0, y1, z1, X, 0, 0, 0, -Y, 0, 0, 0, 1, u + d, v + d, w, h);
        face(turn, pivot, x1, y1, z1, 0, 0, -Z, 0, -Y, 0, 1, 0, 0, u + d + w, v + d, d, h);
        face(turn, pivot, x1, y1, z0, -X, 0, 0, 0, -Y, 0, 0, 0, -1, u + 2 * d + w, v + d, w, h);
        face(turn, pivot, x0, y1, z0, X, 0, 0, 0, 0, Z, 0, 1, 0, u + d, v, w, d);
        face(turn, pivot, x0, y0, z1, X, 0, 0, 0, 0, -Z, 0, -1, 0, u + d + w, v, w, d);
    }

    /** Skin patches over the eyes with a lash line, colored by a chin texel of the same skin. */
    private void eyes(Matrix3f head, Vector3f neck) {
        for (int eye : new int[]{-3, 1}) {
            face(head, neck, eye, 16, 4.02F, 2, 0, 0, 0, -2, 0, 0, 0, 1, 12, 15, 1, 1);
            face(head, neck, eye, 15, 4.04F, 2, 0, 0, 0, -.5F, 0, 0, 0, 1, 12, 15, 1, 1);
            light[quads - 1] = .4F;
        }
    }

    private void face(Matrix3f turn, Vector3f pivot, float ox, float oy, float oz, float ux, float uy, float uz,
                      float vx, float vy, float vz, float a, float b, float c, int u, int v, int w, int h) {
        Vector3f p = new Vector3f();
        for (int i = 0; i < 4; i++) {
            int s = i == 2 || i == 3 ? 1 : 0, t = i == 1 || i == 2 ? 1 : 0;
            p.set(ox + s * ux + t * vx, oy + s * uy + t * vy, oz + s * uz + t * vz);
            turn.transform(p.sub(pivot)).add(pivot);
            int at = quads * 4 + i;
            xyz[at * 3] = p.x; xyz[at * 3 + 1] = p.y; xyz[at * 3 + 2] = p.z;
            uv[at * 2] = (u + s * w) / 64F; uv[at * 2 + 1] = (v + t * h) / 64F;
        }
        turn.transform(p.set(a, b, c));
        nx[quads * 3] = p.x; nx[quads * 3 + 1] = p.y; nx[quads * 3 + 2] = p.z;
        light[quads] = 1;
        quads++;
    }

    /** Light around the silhouette, in one flat color, drawn before the body. */
    void glow(GuiGraphics g, float radius, float rise, int rgb, float alpha) {
        if (alpha <= 0) return;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        // One flat depth per pass and a strict test: a pass never adds up over its own overlapping faces.
        RenderSystem.depthFunc(513);
        RenderSystem.setShader(GameRenderer::getRendertypeOutlineShader);
        RenderSystem.setShaderTexture(0, skin);
        RenderSystem.setShaderColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha / 7);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        for (int pass = 0; pass < 24; pass++) {
            double angle = pass * Math.PI / 6 + (pass >= 12 ? Math.PI / 12 : 0);
            float reach = radius * (pass >= 12 ? 1 : .5F);
            float dx = (float) Math.cos(angle) * reach, dy = (float) Math.sin(angle) * reach - rise, z = 20 + pass;
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            for (int i = 0; i < quads * 4; i++)
                b.vertex(m, xyz[i * 3] + dx, xyz[i * 3 + 1] + dy, z).color(255, 255, 255, 255).uv(uv[i * 2], uv[i * 2 + 1]).endVertex();
            BufferUploader.drawWithShader(b.end());
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthFunc(515);
        RenderSystem.disableDepthTest();
    }

    /**
     * The body, shaded per face by a fixed light and tinted from the top ({@code topR..}) to the bottom of the silhouette.
     */
    void draw(GuiGraphics g, Vector3f lightFrom, float[] top, float[] bottom, float alpha) {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.clear(256, net.minecraft.client.Minecraft.ON_OSX);
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, skin);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        Vector3f toLight = new Vector3f(lightFrom).normalize(), n = new Vector3f();
        float height = Math.max(1, maxY - minY);
        for (int q = 0; q < quads; q++) {
            normals.transform(n.set(nx[q * 3], nx[q * 3 + 1], nx[q * 3 + 2])).normalize();
            float shade = (.62F + .38F * Math.max(0, n.dot(toLight))) * light[q];
            for (int i = q * 4; i < q * 4 + 4; i++) {
                float t = (xyz[i * 3 + 1] - minY) / height;
                b.vertex(m, xyz[i * 3], xyz[i * 3 + 1], 300 + xyz[i * 3 + 2])
                        .color(channel(shade, top[0], bottom[0], t), channel(shade, top[1], bottom[1], t),
                                channel(shade, top[2], bottom[2], t), alpha)
                        .uv(uv[i * 2], uv[i * 2 + 1]).endVertex();
            }
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.disableDepthTest();
    }

    private static float channel(float shade, float top, float bottom, float t) {
        return Math.min(1, shade * (top + (bottom - top) * t));
    }
}
