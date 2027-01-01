package com.bleachmod.client.kido;

import com.bleachmod.client.model.RyujinShikaiPose;
import com.bleachmod.common.visual.RyujinShikaiChoreography;
import com.bleachmod.init.ModItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** The hands of the release and of the Taimatsu of Ryujin Jakka, seen from inside. */
final class FlameHands {
    private FlameHands() { }
    static boolean hands(RenderHandEvent event, LocalPlayer p) {
        if (!event.getItemStack().is(ModItems.RYUJIN_JAKKA.get())) return false; var now = RyujinShikaiPose.now(p, event.getPartialTick()); if (now == null) return false;
        float side = p.getMainArm() == HumanoidArm.LEFT ? -1 : 1, weight = now.weight(); double age = now.age(); int length = RyujinShikaiChoreography.length(now.kind()); var held = SteelHands.resting(event, p); double[] rest = {held.grip().x * side, held.grip().y, held.grip().z, held.blade().x * side, held.blade().y, held.blade().z}; var art = RyujinShikaiChoreography.firstPerson(now.kind(), age, rest); var row = rest.clone(); for (int i = 0; i < 6; i++) row[i] += (art[i] - rest[i]) * weight;
        float in = (float) Math.max(0, Math.min(1, Math.min(age / 1.5, (length - age) / 6))) * weight, shown = (float) Math.max(0, Math.min(1, Math.min(age / 3, (length - age) / 6))) * weight;
        var at = new Vector3f((float) row[0] * side, (float) row[1], (float) row[2]); var way = new Vector3f((float) row[3] * side, (float) row[4], (float) row[5]).normalize(); FrostHands.arm(event, p, at, in, side, p.getMainArm() == HumanoidArm.RIGHT);
        if (p.getOffhandItem().isEmpty()) { var other = RyujinShikaiChoreography.otherHand(now.kind(), age); if (other != null) FrostHands.arm(event, p, new Vector3f((float) other[0] * side, (float) other[1] - (1 - weight) * .6F, (float) other[2]), 1, -side, p.getMainArm() != HumanoidArm.RIGHT); }
        SteelHands.place(event, held, at, way, shown, 1); return true;
    }
}
