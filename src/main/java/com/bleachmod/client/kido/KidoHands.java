package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.model.SignatureActionVisuals;
import com.bleachmod.common.visual.BenihimeChoreography;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Where the hands of a sealed art are: the two fingers of the free hand and the point of the closed cane, for any player on screen.
 * In first person it also moves the sword hand and draws the free one, which the game never shows empty. In third person the points
 * come from the model as it was posed and drawn; in first person from the same curves the hand is drawn with, so they are never a frame late.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class KidoHands {
    /** One skin pixel of the drawn free arm, in blocks of view space. */
    private static final float UNIT = .05F;
    /** Skin pixels: where the hand is held, where the arm box ends and how long the fingers are. */
    private static final float HELD = 8.5F, END = 10, FINGER = 3.2F;
    private static final ResourceLocation WOOD = Reference.id("textures/item/zanpakuto/benihime_cane.png");
    private static final float FOV_HAND = (float) (1 / Math.tan(Math.toRadians(35)));

    private static final class Drawn { final double[] finger = new double[3], cane = new double[3]; double fingerAt = -1e9, caneAt = -1e9; }
    private static final Map<Integer, Drawn> THIRD = new HashMap<>();
    private static final Matrix4f UNVIEW = new Matrix4f();
    private static double camX, camY, camZ;
    private static float worldScale = FOV_HAND;
    private static boolean inWorld;
    /** How far the sword hand is lowered by the change of item, as last drawn. */
    private static float equip;

    private KidoHands() { }

    // ---- the two points ----

    /** World position of the tip of the two fingers of the free hand, into out[0..2]. False when there are none on screen. */
    public static boolean finger(int owner, float partial, double[] out) {
        var p = player(owner); if (p == null) return false;
        var kind = SignatureActionVisuals.benihime(p); if (kind == null || !BenihimeChoreography.fingers(kind) || !p.getOffhandItem().isEmpty()) return false;
        if (firstPerson(p)) {
            var hand = free(p, kind, SignatureActionVisuals.age(p, partial), partial);
            var tip = new Vector3f(hand.along).mul((END + FINGER - HELD) * UNIT).add(hand.at);
            return world(p, tip, partial, out);
        }
        var d = THIRD.get(owner); if (d == null || Math.abs(ImpactClock.ticks() + partial - d.fingerAt) > 2) return false;
        System.arraycopy(d.finger, 0, out, 0, 3); return true;
    }

    /** World position of the point of the closed cane, into out[0..2]. False while the cane is not closed. */
    public static boolean cane(int owner, float partial, double[] out) {
        var p = player(owner); if (p == null) return false;
        var kind = SignatureActionVisuals.benihime(p); if (kind == null || !BenihimeChoreography.caneClosed(kind, SignatureActionVisuals.age(p, partial))) return false;
        if (firstPerson(p)) {
            var move = main(p, kind, SignatureActionVisuals.age(p, partial));
            return world(p, move.transformPosition(held(p, true)), partial, out);
        }
        var d = THIRD.get(owner); if (d == null || Math.abs(ImpactClock.ticks() + partial - d.caneAt) > 2) return false;
        System.arraycopy(d.cane, 0, out, 0, 3); return true;
    }

    private static AbstractClientPlayer player(int owner) {
        var level = Minecraft.getInstance().level; return level != null && level.getEntity(owner) instanceof AbstractClientPlayer p ? p : null;
    }
    private static boolean firstPerson(AbstractClientPlayer p) {
        var mc = Minecraft.getInstance(); return p == mc.player && mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson();
    }
    /** A point of the drawn hand, as the world camera would have to see it: same place on screen, other field of view. */
    private static boolean world(AbstractClientPlayer p, Vector3f point, float partial, double[] out) {
        var me = (LocalPlayer) p;
        // The hand lags a little behind the look, exactly as the game turns it.
        var sway = new Quaternionf().rotationX((float) Math.toRadians((me.getViewXRot(partial) - net.minecraft.util.Mth.lerp(partial, me.xBobO, me.xBob)) * .1F))
                .rotateY((float) Math.toRadians((me.getViewYRot(partial) - net.minecraft.util.Mth.lerp(partial, me.yBobO, me.yBob)) * .1F));
        var v = sway.transform(new Vector3f(point));
        float k = FOV_HAND / worldScale; v.x *= k; v.y *= k;
        UNVIEW.transformPosition(v);
        out[0] = v.x + camX; out[1] = v.y + camY; out[2] = v.z + camZ;
        return true;
    }

    // ---- first person curves (right handed, view space in blocks) ----

    // tick | grip x,y,z | blade direction x,y,z. A row of NaN is the hand at rest.
    private static final double R = Double.NaN;
    private static final double[][] CANE_MAIN = {
        {0, R, R, R, R, R, R},
        {1.1, .14, -.30, -.74, -.55, .50, -.66},
        {2.4, -.41, -.23, -.74, -.99, .02, -.14},
        {3.7, -.40, -.24, -.74, -.99, .01, -.15},
        {4.5, -.43, -.28, -.72, -.94, -.02, -.34},
        {5.3, -.08, -.24, -.78, -.62, .52, -.59},
        {6, .28, -.19, -.77, -.12, .62, -.77},
        {7.1, .44, -.12, -.76, .20, .96, -.15},
        {8.4, .41, -.16, -.76, .08, .95, -.28},
        {9.5, .41, -.17, -.76, .08, .95, -.30}};
    private static final double[][] BYAKURAI_MAIN = {
        {0, R, R, R, R, R, R}, {3, .68, -.45, -.70, .65, .55, -.52}, {5.5, .72, -.50, -.72, .25, .42, -.87}, {7, .72, -.50, -.72, .25, .42, -.87},
        {8.2, .76, -.54, -.66, .32, .36, -.88}, {9.6, .72, -.49, -.72, .24, .43, -.87}, {11.5, .72, -.49, -.72, .24, .44, -.86}};
    private static final double[][] RODS_MAIN = {
        {0, R, R, R, R, R, R}, {3, .68, -.45, -.70, .55, .60, -.55}, {5.4, .72, -.48, -.70, .22, .55, -.80}, {6, .70, -.46, -.68, .18, .62, -.76},
        {7, .78, -.55, -.74, .38, .32, -.87}, {8.4, .74, -.52, -.73, .30, .40, -.87}, {13, .73, -.51, -.73, .28, .42, -.86}};
    private static final double[][] SENJU_MAIN = {
        {0, R, R, R, R, R, R},
        {1.9, .30, -.46, -.68, -.85, .20, -.45},
        {3.0, .42, -.48, -.60, -.62, .22, -.75},
        {4.6, .31, -.28, -.84, -.26, .20, -.94},
        {5.6, .28, -.24, -.90, -.24, .21, -.95},
        {7, .31, -.28, -.84, -.26, .20, -.94},
        {12.5, .31, -.29, -.84, -.26, .20, -.94},
        {15, .42, -.16, -.58, -.18, .58, -.80},
        {15.9, .43, -.14, -.55, -.17, .62, -.77},
        {17.2, .28, -.33, -.90, -.24, .08, -.97},
        {18.6, .34, -.31, -.78, -.23, .17, -.96},
        {21, .29, -.29, -.87, -.22, .15, -.96},
        {23.8, .19, -.26, -.98, -.18, .11, -.98},
        {25, .37, -.21, -.66, -.19, .42, -.89},
        {26.4, .31, -.31, -.86, -.23, .15, -.96}};
    // On the way back: the tick it starts, the tick it is at rest, and the grip and blade it swings out through, clear of the target.
    private static final double[][] CANE_BACK = {{9.5, 16}, {.66, -.40, -.72, .55, .72, -.42}}, BYAKURAI_BACK = {{11.5, 18}, {.72, -.50, -.70, .62, .60, -.50}},
            RODS_BACK = {{13, 20}, {.72, -.50, -.70, .62, .60, -.50}}, SENJU_BACK = {{26.4, 34}, {.62, -.52, -.72, .35, .55, -.76}};
    // tick | hand x,y,z | direction of the arm, towards the hand.
    private static final double[][] CANE_FREE = {
        {0, -.95, -1.00, -.60, .40, .60, -.68},
        {1.1, -.68, -.38, -.80, .72, .56, -.42},
        {2.4, -.71, -.224, -.782, .75, .55, -.37},
        {3.7, -.70, -.237, -.785, .75, .55, -.37},
        {4.5, -.72, -.25, -.80, .72, .56, -.42},
        {6, -.78, -.31, -.82, .62, .58, -.52},
        {8.4, -.84, -.37, -.82, .52, .60, -.60},
        {10, -.88, -.48, -.82, .45, .62, -.66},
        {12, -.98, -.86, -.72, .38, .66, -.62},
        {16, -.98, -1.15, -.60, .36, .70, -.55}};
    private static final double[][] BYAKURAI_FREE = {
        {0, -.80, -1.00, -.60, .35, .70, -.55},
        {1.8, -.42, -.55, -.66, .30, .68, -.62},
        {4.5, -.46, -.32, -.78, .55, .48, -.66},
        {6, -.47, -.30, -.80, .55, .50, -.66},
        {7, -.46, -.29, -.81, .55, .50, -.66},
        {8.2, -.50, -.24, -.68, .46, .64, -.60},
        {9.6, -.45, -.30, -.83, .57, .47, -.67},
        {11, -.46, -.29, -.81, .55, .50, -.66},
        {13, -.48, -.33, -.79, .55, .50, -.66},
        {15.5, -.64, -.62, -.72, .45, .60, -.62},
        {18, -.85, -1.05, -.60, .40, .70, -.55}};
    private static final double[][] RODS_FREE = {
        {0, -.80, -1.00, -.60, .35, .70, -.55},
        {2.6, -.46, -.46, -.72, .30, .70, -.62},
        {5.4, -.39, -.27, -.76, .30, .74, -.60},
        {6.0, -.40, -.26, -.70, .24, .80, -.54},
        {7.0, -.40, -.24, -.94, .55, .34, -.76},
        {8.4, -.43, -.28, -.87, .53, .42, -.73},
        {10.6, -.43, -.28, -.87, .53, .42, -.73},
        {12.2, -.45, -.36, -.85, .55, .34, -.76},
        {13.4, -.46, -.39, -.85, .55, .33, -.76},
        {16, -.62, -.62, -.74, .45, .55, -.68},
        {20, -.85, -1.05, -.60, .40, .70, -.55}};

    /** The grip and the far end of what the sword hand holds, at rest, in view space. The far end is that of the closed cane. */
    private static Vector3f held(AbstractClientPlayer p, boolean tip) {
        var mc = Minecraft.getInstance(); boolean left = p.getMainArm() == HumanoidArm.LEFT; var stack = p.getMainHandItem();
        var pose = new PoseStack(); pose.translate(left ? -.56F : .56F, -.52F - .6F * equip, -.72F);
        mc.getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).apply(left, pose);
        pose.translate(-.5F, -.5F, -.5F);
        return pose.last().pose().transformPosition(tip ? new Vector3f(21.8F / 16, 21.8F / 16, .5F) : new Vector3f(7.6F / 16, 8.4F / 16, .5F));
    }

    /** What moves the resting sword hand to where the art holds it. */
    private static Matrix4f main(AbstractClientPlayer p, String kind, float age) {
        float side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        var grip = held(p, false); var blade = held(p, true).sub(grip).normalize();
        var sheet = switch (kind) { case "cane_draw" -> CANE_MAIN; case "byakurai" -> BYAKURAI_MAIN; case "six_rods" -> RODS_MAIN; default -> SENJU_MAIN; };
        var rows = new double[sheet.length][];
        for (int i = 0; i < sheet.length; i++) {
            var row = sheet[i];
            rows[i] = Double.isNaN(row[1]) ? new double[]{row[0], grip.x, grip.y, grip.z, blade.x, blade.y, blade.z}
                    : new double[]{row[0], row[1] * side, row[2], row[3], row[4] * side, row[5], row[6]};
        }
        var back = switch (kind) { case "cane_draw" -> CANE_BACK; case "byakurai" -> BYAKURAI_BACK; case "six_rods" -> RODS_BACK; default -> SENJU_BACK; };
        var now = BenihimeChoreography.spline(rows, Math.min(age, back[0][0]));
        var to = new Vector3f((float) now[1], (float) now[2], (float) now[3]);
        var turn = new Quaternionf().rotationTo(blade, new Vector3f((float) now[4], (float) now[5], (float) now[6]).normalize());
        if (age > back[0][0]) { // one eased swing home: a curve through the point out of the way, turning at an even pace
            float u = (float) Math.min(1, (age - back[0][0]) / (back[0][1] - back[0][0])), s = u * u * u * (u * (u * 6 - 15) + 10);
            var via = new Vector3f((float) back[1][0] * side, (float) back[1][1], (float) back[1][2]);
            var bend = new Quaternionf().rotationTo(blade, new Vector3f((float) back[1][3] * side, (float) back[1][4], (float) back[1][5]).normalize());
            to.lerp(via, s).lerp(new Vector3f(via).lerp(grip, s), s);
            turn.slerp(bend, s).slerp(new Quaternionf(bend).slerp(new Quaternionf(), s), s);
        }
        double shake = VisualComfort.reducedMotion() ? 0 : BenihimeChoreography.tremor(kind, age);
        to.add((float) (shake * .017), (float) (shake * .022), 0);
        return new Matrix4f().translate(to).rotate(turn).translate(-grip.x, -grip.y, -grip.z);
    }

    record Hand(Vector3f at, Vector3f along) { }
    private static Hand free(AbstractClientPlayer p, String kind, float age, float partial) {
        float side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        var now = BenihimeChoreography.spline(switch (kind) { case "cane_draw" -> CANE_FREE; case "byakurai" -> BYAKURAI_FREE; default -> RODS_FREE; }, age);
        var at = new Vector3f((float) now[1] * side, (float) now[2], (float) now[3]);
        if (!VisualComfort.reducedMotion()) { // it breathes, a few millimetres
            double t = (p.tickCount + partial) * .21;
            at.add((float) (Math.sin(t) * .004), (float) (Math.sin(t * 1.7) * .005), 0);
        }
        return new Hand(at, new Vector3f((float) now[4] * side, (float) now[5], (float) now[6]).normalize());
    }

    /**
     * The sword hand event of a sealed art: first the free hand, then the move of the sword. In this order and both here, because the
     * pose is shared with the game and with whatever draws after: the free hand must not ride on the sword.
     */
    public static void hands(RenderHandEvent event, LocalPlayer p, String kind) {
        float age = SignatureActionVisuals.age(p, event.getPartialTick());
        equip = event.getEquipProgress();
        free(event, p, kind, age);
        event.getPoseStack().mulPoseMatrix(main(p, kind, age));
    }

    private static void free(RenderHandEvent event, LocalPlayer p, String kind, float age) {
        boolean fingers = BenihimeChoreography.fingers(kind);
        if (p.isInvisible() || !p.getOffhandItem().isEmpty() || !(fingers || kind.equals("cane_draw") && age <= 12.5F)) return;
        var hand = free(p, kind, age, event.getPartialTick());
        boolean right = p.getMainArm() == HumanoidArm.LEFT;
        arm(event.getPoseStack(), event.getMultiBufferSource(), p, hand, right, fingers, event.getPackedLight());
        if (BenihimeChoreography.sheathInHand(kind, age)) {
            // The empty wood keeps the line it had when the blade left it; the hand is a third of a block from its mouth.
            float side = right ? -1 : 1; var d = new Vector3f(-.99F * side, .02F, -.14F).normalize();
            var from = new Vector3f(d).mul(-.30F).add(hand.at);
            wood(event.getPoseStack(), event.getMultiBufferSource(), from, d, .80F, .036F, event.getPackedLight());
        }
    }

    // ---- drawing ----

    private static ModelPart box(float x, float y, float z, float w, float h, float d, int u, int v, int tw, int th) {
        var mesh = new MeshDefinition(); mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, tw, th).bakeRoot().getChild("box");
    }
    private static final ModelPart STICK = box(-.5F, 0, -.5F, 1, 16, 1, 0, 0, 16, 16);
    /** Two fingers hanging off the end of the arm box, coloured by the skin of the hand. [left arm, right arm] */
    private static final ModelPart[][] FINGERS = new ModelPart[2][2];
    static {
        for (int right = 0; right < 2; right++)
            for (int i = 0; i < 2; i++) FINGERS[right][i] = box(i == 0 ? -1.45F : .25F, END - .1F, -.6F, 1.2F, FINGER + .1F, 1.2F, right == 1 ? 43 : 35, right == 1 ? 27 : 59, 64, 64);
    }

    static void arm(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Hand hand, boolean right, boolean fingers, int light) {
        var renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(player);
        var model = renderer.getModel();
        Vector3f y = new Vector3f(hand.along).negate();
        Vector3f x = new Vector3f(y).cross(0, 0, 1).normalize();
        Vector3f z = new Vector3f(x).cross(y);
        pose.pushPose();
        pose.translate(hand.at.x, hand.at.y, hand.at.z);
        Matrix3f basis = new Matrix3f(x, y, z);
        pose.mulPoseMatrix(new Matrix4f(basis));
        pose.last().normal().mul(basis);
        pose.scale(-UNIT * 16, -UNIT * 16, UNIT * 16);
        boolean slim = "slim".equals(player.getModelName());
        float centre = (right ? -1 : 1) * (slim ? .5F : 1);
        pose.translate(-centre / 16, -HELD / 16, 0);
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        part(right ? model.rightArm : model.leftArm, pose, buffer, light);
        part(right ? model.rightSleeve : model.leftSleeve, pose, buffer, light);
        if (fingers) {
            pose.pushPose(); pose.translate(centre / 16, 0, 0);
            for (var finger : FINGERS[right ? 1 : 0]) finger.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        com.bleachmod.client.frost.BodyFrost.arm(pose, buffers, player, right == (player.getMainArm() == HumanoidArm.RIGHT), frost -> part(right ? model.rightArm : model.leftArm, pose, frost, light)); // the frost coat, for whoever draws an arm
        pose.popPose();
    }

    private static void part(ModelPart part, PoseStack pose, VertexConsumer buffer, int light) {
        var was = part.storePose(); float x = part.x, y = part.y, z = part.z; boolean visible = part.visible, skip = part.skipDraw;
        float sx = part.xScale, sy = part.yScale, sz = part.zScale;
        part.setPos(0, 0, 0); part.setRotation(0, 0, 0); part.visible = true; part.skipDraw = false; part.xScale = part.yScale = part.zScale = 1;
        part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        part.loadPose(was); part.setPos(x, y, z); part.visible = visible; part.skipDraw = skip; part.xScale = sx; part.yScale = sy; part.zScale = sz;
    }

    /** A plain stick of cane wood from {@code from} along {@code way}, in the space of the pose. */
    private static void wood(PoseStack pose, MultiBufferSource buffers, Vector3f from, Vector3f way, float length, float thick, int light) {
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        var turn = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way);
        pose.mulPose(turn);
        pose.scale(thick * 16, length, thick * 16);
        STICK.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(WOOD)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    // ---- third person ----

    /** From the player layer, after the model was posed: the fingers and the wood of the free hand, and where the fingertips are. */
    public static void body(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<AbstractClientPlayer> model, float partial) {
        var kind = SignatureActionVisuals.benihime(p); if (kind == null || !p.getOffhandItem().isEmpty()) return;
        float age = SignatureActionVisuals.age(p, partial);
        boolean fingers = BenihimeChoreography.fingers(kind) && age > .5F, wood = BenihimeChoreography.sheathInHand(kind, age);
        if (!fingers && !wood) return;
        boolean right = p.getMainArm() == HumanoidArm.LEFT;
        float centre = (right ? -1 : 1) * ("slim".equals(p.getModelName()) ? .5F : 1);
        pose.pushPose();
        (right ? model.rightArm : model.leftArm).translateAndRotate(pose);
        if (fingers) {
            pose.pushPose(); pose.translate(centre / 16, 0, 0);
            var skin = buffers.getBuffer(RenderType.entityTranslucent(p.getSkinTextureLocation()));
            for (var finger : FINGERS[right ? 1 : 0]) finger.render(pose, skin, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            if (inWorld) {
                var d = THIRD.computeIfAbsent(p.getId(), k -> new Drawn());
                place(pose.last().pose().transformPosition(new Vector3f(centre / 16, (END + FINGER) / 16, 0)), d.finger);
                d.fingerAt = ImpactClock.ticks() + partial;
            }
        }
        if (wood) {
            var way = BenihimeChoreography.sheathInArm(right ? -1 : 1);
            var d = new Vector3f((float) way.x, (float) way.y, (float) way.z).normalize();
            var from = new Vector3f(d).mul(-.55F).add(centre / 16, 9F / 16, 0);
            wood(pose, buffers, from, d, 1.0F, .05F, light);
        }
        pose.popPose();
    }

    /** From the item renderer: where the point of the closed cane was really drawn, in third person. */
    public static void item(LivingEntity who, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        if (!inWorld || !(who instanceof AbstractClientPlayer p) || stack != p.getMainHandItem()
                || context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
        var kind = SignatureActionVisuals.benihime(p); if (kind == null) return;
        var mc = Minecraft.getInstance(); float partial = mc.getFrameTime();
        if (!BenihimeChoreography.caneClosed(kind, SignatureActionVisuals.age(p, partial))) return;
        pose.pushPose();
        mc.getItemRenderer().getModel(stack, p.level(), p, 0).getTransforms().getTransform(context).apply(left, pose);
        pose.translate(-.5F, -.5F, -.5F);
        var d = THIRD.computeIfAbsent(p.getId(), k -> new Drawn());
        place(pose.last().pose().transformPosition(new Vector3f(21.8F / 16, 21.8F / 16, .5F)), d.cane);
        d.caneAt = ImpactClock.ticks() + partial;
        pose.popPose();
    }

    private static void place(Vector3f view, double[] out) {
        UNVIEW.transformPosition(view); out[0] = view.x + camX; out[1] = view.y + camY; out[2] = view.z + camZ;
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            e.getPoseStack().last().pose().invert(UNVIEW);
            var c = e.getCamera().getPosition(); camX = c.x; camY = c.y; camZ = c.z; worldScale = e.getProjectionMatrix().m11(); inWorld = true;
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) inWorld = false; // the inventory draws players too
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) { if (e.getLevel().isClientSide()) { THIRD.clear(); inWorld = false; } }
}
