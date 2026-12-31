package com.bleachmod.client.frost;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import com.bleachmod.client.kido.FrostArts.Coat;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * The frost of one body, {@link com.bleachmod.client.kido.FrostArts.Coat}: takes the quads of a model as it draws itself and passes them on a little bigger, so it works the same for vanilla and
 * GeckoLib models. Each face has its own amount of frost. On a skin the texture place of the face says which part it is; on any other
 * body ({@code tiled}) the frost hangs from the upper edge of each face and goes with it, whatever the model's own texture is.
 */
final class FrostShell implements VertexConsumer {
    /** Over the clothes; the head also goes over the second layer of the skin, where the hair often is. */
    private static final float GROW = .022F, GROW_HEAD = .034F;
    /** The frost never gets darker than this block light. */
    private static final int LEAST_LIGHT = 7;
    private static final float HEAD = .52F, FACE = .12F, BODY = .5F, SWORD_ARM = .56F, OTHER_ARM = .48F, LEG = .34F, ANYWHERE = .62F;

    private final VertexConsumer out;
    private final boolean tiled;
    private final Coat coat;
    private final boolean lefty;
    private final float[][] at = new float[4][13];
    private int count, face;
    private final Matrix3f toWorld;
    private final Vector3f p = new Vector3f();
    private final float feet, height, texels;

    FrostShell(VertexConsumer out, boolean tiled, LivingEntity entity, float partial, Coat coat) {
        this.out = out;
        this.tiled = tiled;
        this.coat = coat;
        lefty = entity.getMainArm() == HumanoidArm.LEFT;
        toWorld = new Matrix3f(RenderSystem.getInverseViewRotationMatrix());
        feet = (float) (entity.getPosition(partial).y - Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y);
        height = Math.max(.1F, entity.getBbHeight());
        texels = 16 / Math.max(1, height / 2);
    }

    /** One arm, seen from inside: the same amount on all of it, as the texture of the sleeve has its own order. */
    FrostShell(VertexConsumer out, float left) {
        this.out = out;
        tiled = lefty = false;
        coat = new Coat(0, 0, left / SWORD_ARM * FrostTextures.MOST, left / OTHER_ARM * FrostTextures.MOST, 0, 1, false);
        toWorld = null;
        feet = height = texels = 1;
    }

    @Override public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        float[] q = at[count];
        q[0] = x; q[1] = y; q[2] = z; q[3] = u; q[4] = v; q[5] = overlay; q[6] = light; q[7] = nx; q[8] = ny; q[9] = nz;
        if (++count == 4) { count = 0; face++; quad(); }
    }

    private void quad() {
        // Flat cubes (GeckoLib planes) have sides with no area: nothing to cover there.
        for (int i = 0; i < 4; i++) if (square(at[i], at[(i + 1) % 4]) < 1e-9F) return;
        float share = tiled ? anywhere() : onSkin((at[0][3] + at[2][3]) * 32, (at[0][4] + at[2][4]) * 32);
        boolean head = !tiled && at[0][4] <= .25F && at[2][4] <= .25F, brow = head && !(at[0][4] > .124F && at[2][4] > .124F && Math.min(at[0][3], at[2][3]) > .124F && Math.max(at[0][3], at[2][3]) < .251F);
        float grow = head ? GROW_HEAD : GROW, corner = head ? .4F : 1; // the face stays bare: a full corner would stand around it like a frame
        float wide = Mth.sqrt(square(at[0], at[1])) * texels, tall = Math.min(FrostTextures.SIZE - .02F, Mth.sqrt(square(at[1], at[2])) * texels), from = face * 23 % FrostTextures.SIZE;
        // A body of many small boxes would be all upper edges: there each face takes another strip of the frost, and some take little.
        float small = tiled ? Math.max(0, 1 - tall / 10) : 0, below = small * 11 * Mth.frac(face * .618F);
        int level = FrostTextures.level(share * (1 - .5F * small * Mth.frac(face * .382F)));
        if (level == 0) return;
        for (int i = 0; i < 4; i++) {
            float[] q = at[i], next = at[(i + 1) % 4], last = at[(i + 3) % 4];
            float length = Math.max(1e-5F, Mth.sqrt(q[7] * q[7] + q[8] * q[8] + q[9] * q[9]));
            float toNext = Mth.sqrt(square(q, next)), toLast = Mth.sqrt(square(q, last));
            // Out along the face's normal and along both of its edges: a box grows into a bigger box, with no gaps.
            // Where the head meets the bare face the frost comes down to it, or its edge would hang in the air like a lid.
            boolean lip = brow && (at[0][4] < .124F || at[2][4] < .124F ? q[4] > .124F : Math.abs(q[3] - .125F) < .001F || Math.abs(q[3] - .25F) < .001F);
            for (int k = 0; k < 3; k++) q[10 + k] = q[k] + (lip ? .004F : grow) * (q[7 + k] / length + corner * ((q[k] - next[k]) / toNext + (q[k] - last[k]) / toLast));
        }
        for (int i = 0; i < 4; i++) {
            float[] q = at[i];
            // The first two corners of a face are its upper edge, in vanilla and in GeckoLib boxes.
            float u = tiled ? (from + (i == 0 || i == 3 ? wide : 0)) / FrostTextures.SIZE : q[3], v = tiled ? (below + (i < 2 ? 0 : tall)) / FrostTextures.SIZE : q[4];
            int light = (int) q[6];
            light = LightTexture.pack(Math.max(LEAST_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
            out.vertex(q[10], q[11], q[12], 1, 1, 1, 1, u, (level - 1 + v) / FrostTextures.LEVELS, (int) q[5], light, q[7], q[8], q[9]);
        }
    }

    /** The middle of the face on the 64x64 skin: which part it is. The second layer is left out. */
    private float onSkin(float u, float v) {
        if (v < 16) return coat.head() * (u >= 32 ? 0 : u > 8 && u < 16 && v > 8 ? FACE : HEAD);
        if (v < 32) return u < 16 ? LEG * coat.legs() : u < 40 ? BODY * coat.chest() : arm(!lefty);
        return v < 48 || u < 16 || u >= 48 ? 0 : u < 32 ? LEG * coat.legs() : arm(lefty);
    }

    private float arm(boolean sword) { return sword ? SWORD_ARM * coat.sword() : OTHER_ARM * coat.arm(); }

    /** Most on the chest, less towards the ends, little on the face; more on what faces up, none below. */
    private float anywhere() {
        p.set((at[0][0] + at[2][0]) / 2, (at[0][1] + at[2][1]) / 2, (at[0][2] + at[2][2]) / 2).mul(toWorld);
        float high = (p.y - feet) / height;
        p.set(at[0][7], at[0][8], at[0][9]).mul(toWorld);
        float up = p.y / Math.max(1e-5F, p.length());
        float off = Math.abs(high - .6F), share = (high > .8F ? .34F : Mth.lerp(Mth.clamp(off / .5F, 0, 1), ANYWHERE, .42F)) * Math.min(1, coat.chest()) * Mth.clamp((coat.spread() * .75F - off) / .16F, 0, 1);
        return share * (up > 0 ? 1 + .25F * up : 1 + up);
    }

    private static float square(float[] a, float[] b) {
        float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return x * x + y * y + z * z;
    }

    @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
    @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
    @Override public VertexConsumer uv(float u, float v) { return this; }
    @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
    @Override public VertexConsumer uv2(int u, int v) { return this; }
    @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    @Override public void endVertex() { }
    @Override public void defaultColor(int r, int g, int b, int a) { }
    @Override public void unsetDefaultColor() { }
}
