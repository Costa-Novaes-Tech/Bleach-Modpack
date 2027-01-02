package com.bleachmod.client.kido;

import com.bleachmod.client.model.EyepatchLayer;
import com.bleachmod.client.model.NozarashiSealedVisuals;
import com.bleachmod.common.visual.NozarashiSealedChoreography;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** The hands of the arts of the sealed Nozarashi, seen from inside: the sword, the second hand on its grip, and the hand that takes the eyepatch off. */
public final class NozarashiHands {
    private NozarashiHands() { }
    /** Places of the model of the sword, in its own sixteenths along its length: the hand, and a place further on. It lies on the diagonal of the model. */
    private static final float HAND = 8 - 4.2F * .7071F, AHEAD = 8 + 12 * .7071F;
    /** Blocks of the picture of the hand for each skin pixel of the sword, as last drawn, and where the resting hand has it. */
    private static float pixel = .0424F; private static double[] rest; private static float side = 1;

    /** True while the other hand is needed: what it holds is not drawn. */
    public static boolean busy(AbstractClientPlayer p) { return NozarashiSealedVisuals.now(p, Minecraft.getInstance().getFrameTime()) != null; }
    public static boolean hidden(LivingEntity who, ItemStack stack, ItemDisplayContext context) {
        return who instanceof AbstractClientPlayer p && stack == p.getOffhandItem() && stack != p.getMainHandItem() && !context.firstPerson() && busy(p);
    }

    /** Guard and point of the blade at that age of the cut, in view space; null before the hand was ever drawn. */
    static float[] edge(double age) {
        if (rest == null) return null; var row = NozarashiSealedChoreography.firstPerson(NozarashiSealedChoreography.CUT, age, rest); var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize(); var out = new float[6];
        for (int k = 0; k < 2; k++) { float far = (float) (k == 0 ? NozarashiSealedChoreography.GUARD : NozarashiSealedChoreography.POINT) * pixel; out[k * 3] = (float) row[0] * side + way.x * far; out[k * 3 + 1] = (float) row[1] + way.y * far; out[k * 3 + 2] = (float) row[2] + way.z * far; }
        return out;
    }

    /** Point and guard of the blade as the hand holds it now, in the world: the point first. False before the hand was ever drawn. */
    static boolean blade(AbstractClientPlayer p, float partial, double[] out) {
        if (rest == null) return false; var row = rest.clone(); var now = NozarashiSealedVisuals.now(p, partial);
        if (now != null && !now.kind().equals(NozarashiSealedChoreography.COVERED)) { var art = NozarashiSealedChoreography.firstPerson(now.kind(), now.age(), rest); double from = now.kind().equals(NozarashiSealedChoreography.BARE) ? 6 : 0, k = Math.max(0, Math.min(1, Math.min((now.age() - from) / 3, (NozarashiSealedChoreography.length(now.kind()) - now.age()) / 4))) * now.weight(); for (int i = 0; i < 6; i++) row[i] += (art[i] - rest[i]) * k; }
        var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize(); var found = new double[3];
        for (int k = 0; k < 2; k++) { float far = (float) (k == 0 ? NozarashiSealedChoreography.POINT : NozarashiSealedChoreography.GUARD) * pixel; if (!KidoHands.world(p, new Vector3f((float) row[0] * side + way.x * far, (float) row[1] + way.y * far, (float) row[2] + way.z * far), partial, found)) return false; System.arraycopy(found, 0, out, k * 3, 3); }
        return true;
    }

    /** The other hand of the game, while an art needs it. */
    public static boolean other(RenderHandEvent event, LocalPlayer p) {
        if (!p.getMainHandItem().is(ModItems.NOZARASHI.get()) || NozarashiSealedVisuals.now(p, event.getPartialTick()) == null) return false; event.setCanceled(true); return true;
    }
    /** The main hand event. False when these arts have nothing to do with this hand. */
    public static boolean hands(RenderHandEvent event, LocalPlayer p) {
        if (!event.getItemStack().is(ModItems.NOZARASHI.get())) return false;
        side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        var held = SteelHands.resting(event, p, new Vector3f(HAND, HAND, 8), new Vector3f(AHEAD, AHEAD, 8));
        rest = new double[]{held.grip().x * side, held.grip().y, held.grip().z, held.blade().x * side, held.blade().y, held.blade().z};
        pixel = held.scale() * .8F / .92F; // the model has .8 of its sixteenths for each pixel of the drawing, and the drawing .92 of a skin pixel
        var now = NozarashiSealedVisuals.now(p, event.getPartialTick());
        if (now == null) return false;

        float age = now.age(), weight = now.weight(); String kind = now.kind();
        var art = NozarashiSealedChoreography.firstPerson(kind, age, rest);
        var row = rest.clone();
        for (int i = 0; i < 6; i++) row[i] += (art[i] - rest[i]) * weight;
        int length = NozarashiSealedChoreography.length(kind);
        // Taking the eyepatch off, the sword hand stays where the game has it until the strap is gone.
        float from = kind.equals(NozarashiSealedChoreography.BARE) ? 6 : 0; boolean still = kind.equals(NozarashiSealedChoreography.COVERED);
        float in = still ? 0 : Math.max(0, Math.min(1, Math.min((age - from) / 1.5F, (length - age) / 4))) * weight;
        float shown = still ? 0 : Math.max(0, Math.min(1, Math.min((age - from) / 3, (length - age) / 4))) * weight;
        var at = new Vector3f((float) row[0] * side, (float) row[1], (float) row[2]);
        var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize();
        var s = NozarashiSealedChoreography.shoulder(kind, age); boolean right = p.getMainArm() == HumanoidArm.RIGHT;
        FrostHands.arm(event, p, at, in, new Vector3f((float) s[0] * side, (float) s[1], (float) s[2]), right);
        var other = NozarashiSealedChoreography.otherHand(kind, age, row, NozarashiSealedChoreography.SECOND * pixel);
        if (other != null) {
            var there = new Vector3f((float) other[0] * side, (float) other[1] - (1 - weight) * .6F, (float) other[2]); var shoulder = new Vector3f((float) -s[0] * side, (float) s[1], (float) s[2]);
            FrostHands.arm(event, p, there, 1, shoulder, !right);
            if (NozarashiSealedChoreography.holding(kind, age) && !NozarashiArts.hidden(p.getId())) EyepatchLayer.inHand(event.getPoseStack(), event.getMultiBufferSource(), there, new Vector3f(there).sub(shoulder).normalize(), event.getPackedLight());
        }
        SteelHands.place(event, held, at, way, shown, 1);
        return true;
    }
}
