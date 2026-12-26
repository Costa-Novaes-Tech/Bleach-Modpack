package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.cinematic.FirstZanpakutoSceneClient;
import com.bleachmod.client.hud.JinzenHud;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

/**
 * The seated jinzen pose of every meditating player. Nothing here persists on the shared player model: the legs are
 * hidden after vanilla reset their visibility for the frame, so a cancelled meditation simply stops hiding them.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class JinzenSeat {
    /** Model pixels the body goes down. */
    public static final float DROP = 9.4F;
    private static final float ARM_X = (float) Math.toRadians(-43), ARM_Z = (float) Math.toRadians(17),
            HEAD_X = (float) Math.toRadians(8);

    private static final class State {
        /** The exact instance: entities are equal by id, and a respawn or a return into range makes a new one with the old id. */
        final java.lang.ref.WeakReference<AbstractClientPlayer> owner;
        float amount, time, yaw;

        State(AbstractClientPlayer owner) { this.owner = new java.lang.ref.WeakReference<>(owner); }
    }

    private static final WeakHashMap<AbstractClientPlayer, State> STATES = new WeakHashMap<>();
    /** The player being drawn right now, when seated: the armor and held item mixins look at it. */
    private static AbstractClientPlayer drawing;

    private JinzenSeat() { }

    public static void init() {
        // Above attacks (2000) and the guard (3000), below the release cinematics (5000).
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("jinzen_seat"), 4500, Animation::new);
    }

    private static boolean meditating(AbstractClientPlayer p) {
        if (p == Minecraft.getInstance().player) return JinzenHud.active() || FirstZanpakutoSceneClient.sceneRunning();
        return PlayerCapability.get(p).map(d -> d.getStatus().isShownMeditating()).orElse(false);
    }

    private static boolean able(AbstractClientPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isPassenger() && !p.isSleeping() && !p.isSwimming() && !p.isFallFlying();
    }

    /** 0 standing, 1 fully seated. */
    public static float amount(AbstractClientPlayer p, float partial) {
        boolean wanted = meditating(p);
        State state = STATES.get(p);
        if (state != null && state.owner.get() != p) { STATES.remove(p); state = null; }
        if (!able(p)) { if (state != null) STATES.remove(p); return 0; }
        if (state == null) {
            if (!wanted) return 0;
            state = new State(p);
            state.time = p.tickCount + partial;
            state.yaw = p.yBodyRot;
            STATES.put(p, state);
        }
        float now = p.tickCount + partial;
        state.amount = FirstZanpakutoTimeline.seat(state.amount, wanted, Math.min(2, now - state.time));
        state.time = Math.max(state.time, now);
        if (!wanted && state.amount <= 0) { STATES.remove(p); return 0; }
        return state.amount;
    }

    /** The legs are swapped for the crossed ones once the body is well on its way down. */
    public static boolean crossed(AbstractClientPlayer p, float partial) { return amount(p, partial) >= .35F; }

    /** Eased distance the body is lowered, in model pixels. */
    public static float drop(float amount) { return DROP * FirstZanpakutoTimeline.smooth(amount); }

    /** Body yaw held while seated, so looking around does not spin the sitter under the camera. */
    public static float yaw(AbstractClientPlayer p) {
        State state = STATES.get(p);
        return state == null ? p.yBodyRot : state.yaw;
    }

    public static boolean drawingSeated() { return drawing != null; }

    public static boolean drawingSeated(Object entity) { return entity != null && entity == drawing; }

    /** Before any player: the living event fires inside the player one, so it must not clear the mark. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void reset(RenderPlayerEvent.Pre event) { drawing = null; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void seat(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer p) || !crossed(p, event.getPartialTick())) return;
        drawing = p;
        p.yBodyRot = p.yBodyRotO = yaw(p);
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        model.rightLeg.visible = model.leftLeg.visible = false;
        model.rightPants.visible = model.leftPants.visible = false;
        model.crouching = false;
    }

    @SubscribeEvent
    public static void done(RenderPlayerEvent.Post event) { drawing = null; }

    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer player;
        private float partial;

        Animation(AbstractClientPlayer player) { this.player = player; }

        @Override public boolean isActive() { return amount(player, partial) > 0; }

        @Override public void setupAnim(float tickDelta) { partial = tickDelta; }

        @Override public Vec3f get3DTransform(String part, TransformType type, float tickDelta, Vec3f value) {
            float w = FirstZanpakutoTimeline.smooth(amount(player, tickDelta));
            if (w <= 0) return value;
            if (type == TransformType.ROTATION) return switch (part) {
                case "rightArm" -> mix(value, ARM_X, 0, ARM_Z, w);
                case "leftArm" -> mix(value, ARM_X, 0, -ARM_Z, w);
                case "head" -> mix(value, HEAD_X, 0, 0, w);
                case "torso", "rightLeg", "leftLeg" -> mix(value, 0, 0, 0, w);
                default -> value;
            };
            if (type == TransformType.BEND && !"body".equals(part)) return mix(value, 0, 0, 0, w);
            return value;
        }

        private static Vec3f mix(Vec3f from, float x, float y, float z, float w) {
            return new Vec3f(Mth.lerp(w, from.getX(), x), Mth.lerp(w, from.getY(), y), Mth.lerp(w, from.getZ(), z));
        }
    }
}
