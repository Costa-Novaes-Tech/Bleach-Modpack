package com.bleachmod.client.kido;

import com.bleachmod.client.model.SignatureActionVisuals;
import com.bleachmod.common.visual.SteelChoreography;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The sword hand of the arts of the sealed Senbonzakura, seen from inside, and whether any hand shows the sword at all. */
public final class SteelHands {
    private SteelHands() { }

    /** The main hand event of a steel art. While the sword is in the scabbard nothing is drawn. */
    public static void hands(RenderHandEvent event, LocalPlayer p, String kind) {
        float partial = event.getPartialTick(), age = SignatureActionVisuals.age(p, partial), weight = SignatureActionVisuals.steelWeight(p, partial);
        if (SteelChoreography.sheathed(kind, age) || SteelArts.away(p, partial)) { event.setCanceled(true); return; } // in the scabbard, or gone to cut
        float side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        var held = resting(event, p);
        var grip = held.grip(); var blade = held.blade();
        var row = SteelChoreography.firstPerson(kind, age, SignatureActionVisuals.sinceTouch(p, partial),
                new double[]{grip.x * side, grip.y, grip.z, blade.x * side, blade.y, blade.z});
        var at = new Vector3f((float) row[0] * side, (float) row[1], (float) row[2]).lerp(grip, 1 - weight);
        var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize();
        float shown = Math.max(0, Math.min(1, Math.min(age / 4, (SignatureActionVisuals.steelDuration(p) - age) / 4)));
        arm(event, p, at, age, SignatureActionVisuals.steelDuration(p), weight, side);
        place(event, held, at, way, shown, weight);
    }

    /** Where the game holds the sword: the grip, the way the blade points and the flat of it, all in view space. */
    record Held(Vector3f grip, Vector3f blade, Vector3f flat, /* blocks for each sixteenth of the model */ float scale) { }
    static Held resting(RenderHandEvent event, LocalPlayer p) { return resting(event, p, new Vector3f(7.6F, 8.4F, 8), new Vector3f(21.8F, 21.8F, 8)); }
    /** With the hand and a place further along the blade where this model has them, in its sixteenths. */
    static Held resting(RenderHandEvent event, LocalPlayer p, Vector3f hand, Vector3f ahead) {
        var mc = Minecraft.getInstance(); boolean left = p.getMainArm() == HumanoidArm.LEFT;
        var rest = new PoseStack(); rest.translate((left ? -1 : 1) * .56F, -.52F - .6F * event.getEquipProgress(), -.72F);
        mc.getItemRenderer().getModel(p.getMainHandItem(), p.level(), p, 0).getTransforms().getTransform(left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).apply(left, rest);
        rest.translate(-.5F, -.5F, -.5F);
        var grip = rest.last().pose().transformPosition(new Vector3f(hand).div(16));
        var blade = rest.last().pose().transformPosition(new Vector3f(ahead).div(16)).sub(grip); float scale = blade.length() / ahead.distance(hand); blade.normalize();
        return new Held(grip, blade, rest.last().pose().transformDirection(new Vector3f(0, 0, 1)).normalize(), scale);
    }

    /** Takes the sword from where the game holds it to {@code at}, pointing along {@code way}. */
    static void place(RenderHandEvent event, Held held, Vector3f at, Vector3f way, float shown, float weight) {
        var grip = held.grip();
        var turn = new Quaternionf().rotationTo(held.blade(), way);
        // Rolled round its own length so that the flat of the blade is what is seen, not its edge; at the ends it is the resting hand again.
        var flat = turn.transform(held.flat(), new Vector3f());
        var wanted = new Vector3f(0, .55F, .83F); wanted.sub(new Vector3f(way).mul(wanted.dot(way))).normalize();
        if (flat.dot(wanted) < 0) wanted.negate();
        float angle = (float) Math.atan2(new Vector3f(flat).cross(wanted).dot(way), flat.dot(wanted));
        turn = new Quaternionf().slerp(new Quaternionf().rotationAxis(angle * shown, way).mul(turn), weight);
        event.getPoseStack().mulPoseMatrix(new Matrix4f().translate(at).rotate(turn).translate(-grip.x, -grip.y, -grip.z));
        event.getPoseStack().last().normal().mul(new Matrix3f().set(turn)); // or the steel is lit as if it still lay on its side
    }

    /** The arm that holds it, from a shoulder below the screen; it rises into view with the gesture and sinks out with it. */
    private static void arm(RenderHandEvent event, LocalPlayer p, Vector3f at, float age, int duration, float weight, float side) {
        if (p.isInvisible()) return;
        float in = Math.max(0, Math.min(1, Math.min(age / 3, (duration - age) / 5))) * weight;
        var shoulder = new Vector3f(.40F * side, -.62F, .08F);
        var along = new Vector3f(at).sub(shoulder).normalize();
        var hand = new Vector3f(at).add(0, -.9F * (1 - in) * (1 - in), 0);
        KidoHands.arm(event.getPoseStack(), event.getMultiBufferSource(), p, new KidoHands.Hand(hand, along), p.getMainArm() == HumanoidArm.RIGHT, false, event.getPackedLight());
    }

    /** True when the body of this entity must not show this stack in its hand: the sword is at the waist. */
    public static boolean hidden(LivingEntity who, ItemStack stack, ItemDisplayContext context) {
        if (NozarashiHands.hidden(who, stack, context)) return true; // what the other hand holds, while the sealed Nozarashi needs that hand
        if (!(who instanceof net.minecraft.client.player.AbstractClientPlayer p) || stack != p.getMainHandItem()
                || context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return false;
        if (FrostHands.sheathed(p)) return true; // the sealed Hyorinmaru, still in the scabbard on the back
        if (RyujinHands.sheathed(p)) return true; // the blows of bare hands of the sealed Ryujin Jakka
        var kind = SignatureActionVisuals.steel(p);
        return kind != null && SteelChoreography.sheathed(kind, SignatureActionVisuals.age(p, Minecraft.getInstance().getFrameTime()));
    }
}
