package com.bleachmod.client.kido;

import com.bleachmod.Reference;
import com.bleachmod.client.kido.SteelArts.*;
import com.bleachmod.client.model.AlphaTintVertexConsumer;
import com.bleachmod.common.visual.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/**
 * Who runs in the tendon cut: at each ankle, on the tick it opens, his own body is seen bent over the blade, and two ticks later it is gone. The dark smear goes from one of these images to the next.
 * It is the very model of the player, so the clothes, the hair and the sword are his. Only an image: nobody is there for the game.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SteelGhost {
    /** Ticks around the cut: it is there from the first, whole until the second, and gone by the third. */
    private static final double BEFORE = .35, WHOLE = 1.3, AFTER = 2.5; private static final double RANGE = 48, ROOM = 1.5;
    private static boolean drawing; private static int side; private static final double[] AT = new double[3], FROM = new double[3];
    private SteelGhost() { }

    public static boolean drawing() { return drawing; }
    /** The body of the image being drawn, or null when it is the player himself. */
    public static BenihimeChoreography.Stance stance(float sign) { return drawing ? SteelChoreography.crouched(side, sign) : null; }
    @SubscribeEvent public static void name(RenderNameTagEvent e) { if (drawing) e.setResult(Event.Result.DENY); }

    static void draw(Minecraft mc, Art a, double t, PoseStack pose, Vec3 cam, float partial) {
        if (a.task != SteelArts.TENDON || SteelArts.still() || a.gone(t) > 0 || t < SteelChoreography.GONE - 1 || t > SteelChoreography.LAST + AFTER || !(mc.level.getEntity(a.owner) instanceof AbstractClientPlayer p) || p.isInvisible()) return;
        for (var pass : a.passes) if (!Double.isNaN(pass.body.x)) one(mc, a, p, t - pass.t, pass.t, pass.side, pose, cam, partial);
        if (a.passes.isEmpty()) { double far = (SteelChoreography.GONE + SteelChoreography.BACK) / 2; one(mc, a, p, t - far, far, 1, pose, cam, partial); } // nobody there: where he turns
    }
    private static void one(Minecraft mc, Art a, AbstractClientPlayer p, double age, double when, int hand, PoseStack pose, Vec3 cam, float partial) {
        if (age < -BEFORE || age > AFTER) return; SteelShow.spot(a, when, AT); SteelShow.spot(a, Math.max(SteelChoreography.GONE, when - .35), FROM); double dx = AT[0] - FROM[0], dz = AT[2] - FROM[2], away = cam.distanceTo(new Vec3(AT[0], AT[1] + .8, AT[2]));
        if (away > RANGE || away < ROOM || dx * dx + dz * dz < 1e-6) return; float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), left = (float) (1 - Mth.clamp((age - WHOLE) / (AFTER - WHOLE), 0, 1)), dark = .30F + .70F * left;
        float body = p.yBodyRot, bodyO = p.yBodyRotO, head = p.yHeadRot, headO = p.yHeadRotO, pitch = p.getXRot(), pitchO = p.xRotO; int hurt = p.hurtTime; var out = mc.renderBuffers().bufferSource(); var dispatcher = mc.getEntityRenderDispatcher(); int light = LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(AT[0], AT[1] + .6, AT[2]));
        MultiBufferSource buffers = left >= 1 ? out : type -> new AlphaTintVertexConsumer(out.getBuffer(type), left, dark);
        try {
            drawing = true; side = hand; p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = yaw; p.setXRot(0); p.xRotO = 0; p.hurtTime = 0; dispatcher.setRenderShadow(false);
            dispatcher.render(p, AT[0] - cam.x, AT[1] - cam.y, AT[2] - cam.z, yaw, partial, pose, buffers, light); out.endBatch();
        } finally { drawing = false; p.yBodyRot = body; p.yBodyRotO = bodyO; p.yHeadRot = head; p.yHeadRotO = headO; p.setXRot(pitch); p.xRotO = pitchO; p.hurtTime = hurt; dispatcher.setRenderShadow(mc.options.entityShadows().get()); }
    }
}
