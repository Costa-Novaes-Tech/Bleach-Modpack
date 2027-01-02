package com.bleachmod.client.model;

import com.bleachmod.client.berserk.BerserkSkinLayer;
import com.bleachmod.client.berserk.BerserkSkins;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraftforge.client.ForgeHooksClient;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the seated player shows instead of the vanilla legs: two thighs, two shins and two feet cut from the player's own
 * skin (both layers, plus worn leggings and boots), closed eyes and the sword lying across the lap. Coordinates are model
 * pixels, x towards the sitter's left, y up from the ground, z forward. The geometry is built once.
 */
public final class JinzenSeatLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Sword across the lap: item origin, scale and the pixel where the blade starts (above the guard). */
    public static final float SWORD_X = -12.5F, SWORD_Y = 5.4F, SWORD_Z = 7.6F, SWORD_SCALE = .8F, BLADE_FROM = 8;

    private record Quad(float[] xyz, float[] uv, Vector3f normal) { }

    private static final List<Quad> SKIN = new ArrayList<>(), PANTS = new ArrayList<>(),
            LEGGINGS = new ArrayList<>(), BOOTS = new ArrayList<>();
    private static final Map<Item, Float> TIPS = new IdentityHashMap<>();

    private enum Part { ALL, LEG, FOOT }

    static {
        for (boolean right : new boolean[]{true, false}) {
            limb(SKIN, right, right ? 0 : 16, right ? 16 : 48, 64, 0, false, Part.ALL);
            limb(PANTS, right, 0, right ? 32 : 48, 64, .25F, false, Part.ALL);
            limb(LEGGINGS, right, 0, 16, 32, .5F, !right, Part.LEG);
            limb(BOOTS, right, 0, 16, 32, 1F, !right, Part.FOOT);
        }
    }

    private static Quaternionf zyx(float x, float y, float z) {
        return new Quaternionf().rotationZYX((float) Math.toRadians(z), (float) Math.toRadians(y), (float) Math.toRadians(x));
    }

    /** One crossed leg: thigh from the hip, shin folded back inwards and the foot at its end. */
    private static void limb(List<Quad> out, boolean right, int u, int v, int texHeight, float inflate, boolean mirror, Part part) {
        float side = right ? -1 : 1;
        float kneeX = side * (2 + 8.2F * (float) Math.sin(Math.toRadians(60))), kneeZ = 1 + 8.2F * (float) Math.cos(Math.toRadians(60));
        float height = right ? 1.95F : 2.3F;
        Quaternionf thigh = zyx(-86, side * 60, 0), shin = zyx(-91, -side * 72, 0);
        if (part != Part.FOOT) {
            box(out, u, v, texHeight, 0, 7, 8.5F, inflate, mirror, thigh, new Vector3f(side * 2, 2.3F, 1), 1);
            box(out, u, v, texHeight, 0, 7, 8.2F, inflate, mirror, shin, new Vector3f(kneeX, height, kneeZ), 1);
        }
        if (part != Part.LEG) {
            Vector3f end = shin.transform(new Vector3f(0, -8.2F, 0));
            box(out, u, v, texHeight, 9, 12, 3, inflate, mirror, shin, end.add(kneeX, height - .3F, kneeZ), .82F);
        }
    }

    /** A piece of a 4x12x4 leg: texture rows h0..h1 stretched over {@code length}, hanging from the pivot. */
    private static void box(List<Quad> out, int u, int v, int th, int h0, int h1, float length, float inflate, boolean mirror,
                            Quaternionf rotation, Vector3f at, float slim) {
        float x0 = -2 - inflate, x1 = 2 + inflate, y0 = -length - inflate, y1 = inflate, z0 = -2 - inflate, z1 = 2 + inflate;
        int top = v + 4 + h0, bottom = v + 4 + h1;
        int outer = mirror ? 8 : 0, inner = mirror ? 0 : 8;
        // Each face: origin, edge along u, edge down v, normal, texture rectangle.
        float[][] faces = {
                {x0, y1, z0, 0, 0, z1 - z0, 0, y0 - y1, 0, -1, 0, 0, u + outer, top, u + outer + 4, bottom},
                {x0, y1, z1, x1 - x0, 0, 0, 0, y0 - y1, 0, 0, 0, 1, u + 4, top, u + 8, bottom},
                {x1, y1, z1, 0, 0, z0 - z1, 0, y0 - y1, 0, 1, 0, 0, u + inner, top, u + inner + 4, bottom},
                {x1, y1, z0, x0 - x1, 0, 0, 0, y0 - y1, 0, 0, 0, -1, u + 12, top, u + 16, bottom},
                {x0, y1, z0, x1 - x0, 0, 0, 0, 0, z1 - z0, 0, 1, 0, u + 4, v, u + 8, v + 4},
                h1 == 12 ? new float[]{x0, y0, z1, x1 - x0, 0, 0, 0, 0, z0 - z1, 0, -1, 0, u + 8, v, u + 12, v + 4}
                        : new float[]{x0, y0, z1, x1 - x0, 0, 0, 0, 0, z0 - z1, 0, -1, 0, u + 4, bottom - 4, u + 8, bottom}};
        for (float[] f : faces) {
            float[] xyz = new float[12], uv = new float[8];
            for (int c = 0; c < 4; c++) {
                int a = c == 1 || c == 2 ? 1 : 0, b = c >= 2 ? 1 : 0;
                Vector3f p = new Vector3f((f[0] + a * f[3] + b * f[6]) * slim, f[1] + a * f[4] + b * f[7],
                        (f[2] + a * f[5] + b * f[8]) * slim);
                rotation.transform(p).add(at);
                xyz[c * 3] = p.x / 16; xyz[c * 3 + 1] = p.y / 16; xyz[c * 3 + 2] = p.z / 16;
                boolean far = mirror ? a == 0 : a == 1;
                uv[c * 2] = (far ? f[14] : f[12]) / 64F;
                uv[c * 2 + 1] = (b == 1 ? f[15] : f[13]) / th;
            }
            out.add(new Quad(xyz, uv, rotation.transform(new Vector3f(f[9], f[10], f[11]))));
        }
    }

    public JinzenSeatLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing,
                       float amount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible() || !JinzenSeat.crossed(player, partial)) return;
        float drop = JinzenSeat.drop(JinzenSeat.amount(player, partial));
        ResourceLocation skin = player.getSkinTextureLocation();
        if (BerserkSkinLayer.active(player)) skin = BerserkSkins.of(skin);
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);

        closedEyes(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, overlay);

        pose.pushPose();
        // Model space is y-down with the front at -z; the ground is 24 pixels below the origin, less the drop.
        pose.translate(0, (24 - drop) / 16F, 0);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(skin));
        draw(pose, buffer, SKIN, light, overlay, 1, 1, 1);
        draw(pose, buffer, PANTS, light, overlay, 1, 1, 1);
        armor(pose, buffers, light, player, EquipmentSlot.LEGS, LEGGINGS);
        armor(pose, buffers, light, player, EquipmentSlot.FEET, BOOTS);
        sword(pose, buffers, light, player);
        pose.popPose();
    }

    private void closedEyes(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        // A skin-colored patch over each eye and a lash line: the color is a chin texel of the player's own skin.
        for (int eye : new int[]{-3, 1}) {
            face(pose, buffer, eye, -4, eye + 2, -2, -4.02F, light, overlay, 1, 1, 1);
            face(pose, buffer, eye, -3, eye + 2, -2.5F, -4.04F, light, overlay, .42F, .3F, .26F);
        }
        pose.popPose();
    }

    private static void face(PoseStack pose, VertexConsumer buffer, float x0, float y0, float x1, float y1, float z,
                             int light, int overlay, float r, float g, float b) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float u = 12.5F / 64, v = 15.5F / 64;
        float[][] corners = {{x0, y0}, {x0, y1}, {x1, y1}, {x1, y0}};
        for (float[] c : corners)
            buffer.vertex(m, c[0] / 16, c[1] / 16, z / 16).color(r, g, b, 1).uv(u, v).overlayCoords(overlay)
                    .uv2(light).normal(n, 0, 0, -1).endVertex();
    }

    private static void draw(PoseStack pose, VertexConsumer buffer, List<Quad> quads, int light, int overlay,
                             float r, float g, float b) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (Quad q : quads) for (int c = 0; c < 4; c++)
            buffer.vertex(m, q.xyz[c * 3], q.xyz[c * 3 + 1], q.xyz[c * 3 + 2]).color(r, g, b, 1)
                    .uv(q.uv[c * 2], q.uv[c * 2 + 1]).overlayCoords(overlay).uv2(light)
                    .normal(n, q.normal.x, q.normal.y, q.normal.z).endVertex();
    }

    private static void armor(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                              EquipmentSlot slot, List<Quad> quads) {
        ItemStack stack = player.getItemBySlot(slot);
        if (!(stack.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != slot) return;
        int layer = slot == EquipmentSlot.LEGS ? 2 : 1;
        String material = armor.getMaterial().getName();
        String namespace = "minecraft";
        int colon = material.indexOf(':');
        if (colon >= 0) { namespace = material.substring(0, colon); material = material.substring(colon + 1); }
        String base = namespace + ":textures/models/armor/" + material + "_layer_" + layer;
        ResourceLocation texture = new ResourceLocation(ForgeHooksClient.getArmorTexture(player, stack, base + ".png", slot, null));
        float r = 1, g = 1, b = 1;
        if (armor instanceof DyeableLeatherItem dyed) {
            int color = dyed.getColor(stack);
            r = (color >> 16 & 255) / 255F; g = (color >> 8 & 255) / 255F; b = (color & 255) / 255F;
        }
        draw(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(texture)), quads, light, OverlayTexture.NO_OVERLAY, r, g, b);
        if (armor instanceof DyeableLeatherItem) {
            ResourceLocation trim = new ResourceLocation(base + "_overlay.png");
            draw(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(trim)), quads, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
        }
    }

    /** The sword on the lap: whatever sword the meditating player holds (the Asauchi or the sealed Zanpakuto). */
    private static void sword(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof SwordItem)) return;
        pose.pushPose();
        pose.translate(SWORD_X / 16, SWORD_Y / 16, SWORD_Z / 16);
        pose.mulPose(Axis.ZP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.scale(SWORD_SCALE, SWORD_SCALE, SWORD_SCALE);
        pose.translate(0, .5F, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(45)); // Item models run diagonally; stand the blade up first.
        Minecraft.getInstance().getItemRenderer().renderStatic(player, stack, ItemDisplayContext.NONE, false, pose, buffers,
                player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        pose.popPose();
    }

    /** Model pixels from the pommel to the tip of the stood-up sword; measured once per item. */
    public static float tip(AbstractClientPlayer player, ItemStack stack) {
        return TIPS.computeIfAbsent(stack.getItem(), item -> {
            BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, 0);
            RandomSource random = RandomSource.create(0);
            float best = 16;
            for (Direction side : new Direction[]{null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                for (BakedQuad quad : model.getQuads(null, side, random)) {
                    int[] data = quad.getVertices();
                    for (int i = 0; i < data.length; i += data.length / 4) {
                        float x = Float.intBitsToFloat(data[i]) - .5F, y = Float.intBitsToFloat(data[i + 1]) - .5F;
                        best = Math.max(best, ((x + y) * .70710678F + .5F) * 16);
                    }
                }
            }
            return best;
        });
    }
}
