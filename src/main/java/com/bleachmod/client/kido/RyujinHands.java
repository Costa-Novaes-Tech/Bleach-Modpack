package com.bleachmod.client.kido;

import com.bleachmod.client.model.RyujinSealedVisuals;
import com.bleachmod.common.visual.RyujinSealedChoreography;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** The hands of the arts of the sealed Ryujin Jakka, seen from inside: the sword of the two cuts and the bare hands of the two blows. */
public final class RyujinHands {
    private RyujinHands() { }
    /** True while the sword of this player rests in the scabbard for a blow of bare hands. */
    public static boolean sheathed(AbstractClientPlayer p) {
        var now = RyujinSealedVisuals.now(p, Minecraft.getInstance().getFrameTime()); return now != null && now.weight() >= 1 && RyujinSealedChoreography.sheathed(now.kind(), now.age());
    }
    /** The main hand event. False when these arts have nothing to do with this hand. */
    public static boolean hands(RenderHandEvent event, LocalPlayer p) {
        if (FlameHands.hands(event, p)) return true;
        if (!event.getItemStack().is(ModItems.RYUJIN_JAKKA.get())) return false;
        var now = RyujinSealedVisuals.now(p, event.getPartialTick());
        if (now == null) return false;

        float side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1, age = now.age(), weight = now.weight();
        var held = SteelHands.resting(event, p);
        double[] rest = {held.grip().x * side, held.grip().y, held.grip().z, held.blade().x * side, held.blade().y, held.blade().z};
        var art = RyujinSealedChoreography.firstPerson(now.kind(), age, rest);
        var row = rest.clone();
        for (int i = 0; i < 6; i++) row[i] += (art[i] - rest[i]) * weight;
        int length = RyujinSealedChoreography.length(now.kind());
        float in = Math.max(0, Math.min(1, Math.min(age / 1.5F, (length - age) / 4))) * weight;
        float shown = Math.max(0, Math.min(1, Math.min(age / 3, (length - age) / 4))) * weight;
        var at = new Vector3f((float) row[0] * side, (float) row[1], (float) row[2]);
        var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize();
        FrostHands.arm(event, p, at, in, side, p.getMainArm() == HumanoidArm.RIGHT);
        if (p.getOffhandItem().isEmpty()) {
            var other = RyujinSealedChoreography.otherHand(now.kind(), age);
            if (other != null) FrostHands.arm(event, p, new Vector3f((float) other[0] * side, (float) other[1] - (1 - weight) * .6F, (float) other[2]), 1, -side, p.getMainArm() != HumanoidArm.RIGHT);
        }
        // Bare hands: the sword is at the waist and is not drawn.
        if (weight >= 1 && RyujinSealedChoreography.sheathed(now.kind(), age)) { event.setCanceled(true); return true; }
        SteelHands.place(event, held, at, way, shown, 1);
        return true;
    }
}
