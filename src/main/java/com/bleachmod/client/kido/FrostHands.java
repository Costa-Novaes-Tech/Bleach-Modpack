package com.bleachmod.client.kido;

import com.bleachmod.client.impact.ImpactClock;
import com.bleachmod.client.model.ElementalActionVisuals;
import com.bleachmod.client.model.ZanpakutoGuardPose;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.FrostChoreography;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** The hands of the arts of the sealed Hyorinmaru, seen from inside: the sword, the other hand of the shove, and the hand that waits while the frost is on. */
public final class FrostHands {
    private FrostHands() { }

    /** Ticks the waiting hand takes to leave for a blow or an item, and to come back. */
    private static final float SWAP = 3;
    /** The frost is over at this age of its own clock. */
    private static final double COAT_ENDS = 120, COAT_HOME = 4;
    private static float waiting; private static double seen = -1e9;

    /** True while the blade of this player is still in the scabbard. */
    public static boolean sheathed(AbstractClientPlayer p) {
        var f = ElementalActionVisuals.frost(p, Minecraft.getInstance().getFrameTime());
        return f != null && f.weight() >= 1 && FrostChoreography.sheathed(f.kind(), f.age());
    }

    private static boolean waits(LocalPlayer p, float partial) {
        double coat = FrostArts.coat(p.getId(), partial);
        return coat >= 0 && coat < COAT_ENDS - COAT_HOME && !p.swinging && !p.isUsingItem() && !ZanpakutoGuardPose.engaged(p, partial)
                && PlayerCapability.get(p).map(d -> CharacterData.HYORINMARU.equals(d.getCharacter().getZanpakutoIdentity())
                        && com.bleachmod.Reference.FORM_SEALED.equals(d.getCharacter().getActiveForm())).orElse(false);
    }

    /** The main hand event. False when the frost has nothing to do with this hand. */
    public static boolean hands(RenderHandEvent event, LocalPlayer p) {
        float partial = event.getPartialTick();
        double now = ImpactClock.now(partial), passed = Math.max(0, Math.min(SWAP, now - seen)); seen = now;
        if (!event.getItemStack().is(ModItems.HYORINMARU.get())) { waiting = 0; return false; }
        waiting = Math.max(0, Math.min(1, waiting + (float) (waits(p, partial) ? passed : -passed) / SWAP));
        var f = ElementalActionVisuals.frost(p, partial);
        if (f == null && waiting <= 0) return false;

        float side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        var held = SteelHands.resting(event, p);
        double[] game = {held.grip().x * side, held.grip().y, held.grip().z, held.blade().x * side, held.blade().y, held.blade().z}, on = FrostChoreography.held(), rest = new double[6];
        float w = waiting * waiting * (3 - 2 * waiting);
        for (int i = 0; i < 6; i++) rest[i] = game[i] + (on[i] - game[i]) * w;
        var row = rest.clone();
        float in = w, shown = w;
        if (f != null) {
            var art = FrostChoreography.firstPerson(f.kind(), f.age(), rest);
            for (int i = 0; i < 6; i++) row[i] = rest[i] + (art[i] - rest[i]) * f.weight();
            int length = FrostChoreography.length(f.kind());
            in = Math.max(w, Math.min(1, Math.min(f.age() / 1.5F, (length - f.age()) / 4)) * f.weight());
            shown = Math.max(w, Math.min(1, Math.min(f.age() / 3, (length - f.age()) / 4)) * f.weight());
        }
        double flinch = FrostChoreography.flinch(FrostArts.sinceTouch(p.getId(), partial));
        var at = new Vector3f((float) row[0] * side, (float) row[1], (float) row[2] + (float) flinch * .5F);
        var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize();
        arm(event, p, at, in, side, p.getMainArm() == HumanoidArm.RIGHT);
        if (f != null && p.getOffhandItem().isEmpty()) {
            boolean chain = f.kind().equals(FrostChoreography.CHAIN);
            var other = chain && FrostChoreography.otherHand(f.kind(), f.age()) != null ? FrostChoreography.chainHand(f.age(), CrescentThrow.tug(p.getId(), partial)) : FrostChoreography.otherHand(f.kind(), f.age());
            if (other != null) { var hand = new Vector3f((float) other[0] * side, (float) other[1] - (1 - f.weight()) * .6F, (float) other[2]); arm(event, p, hand, 1, -side, p.getMainArm() != HumanoidArm.RIGHT); if (chain) CrescentThrow.seen(p, hand, partial); }
        }
        if (f != null && f.weight() >= 1 && FrostChoreography.sheathed(f.kind(), f.age())) { event.setCanceled(true); return true; }
        SteelHands.place(event, held, at, way, shown, 1);
        return true;
    }

    /** An arm from a shoulder below the screen; {@code in} is how much of it has risen into view. */
    static void arm(RenderHandEvent event, LocalPlayer p, Vector3f at, float in, float side, boolean right) {
        if (p.isInvisible() || in <= 0) return;
        arm(event, p, at, in, new Vector3f(.40F * side, -.62F, .08F), right);
    }
    static void arm(RenderHandEvent event, LocalPlayer p, Vector3f at, float in, Vector3f shoulder, boolean right) {
        if (p.isInvisible() || in <= 0) return;
        var along = new Vector3f(at).sub(shoulder).normalize();
        var hand = new Vector3f(at).add(0, -.9F * (1 - in) * (1 - in), 0);
        KidoHands.arm(event.getPoseStack(), event.getMultiBufferSource(), p, new KidoHands.Hand(hand, along), right, false, event.getPackedLight());
    }
}
