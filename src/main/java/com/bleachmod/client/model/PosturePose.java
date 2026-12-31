package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.berserk.NozarashiStance;
import com.bleachmod.client.cinematic.BenihimeEntranceClient;
import com.bleachmod.client.cinematic.CinematicDirector;
import com.bleachmod.client.cinematic.HyorinmaruCinematicClient;
import com.bleachmod.client.cinematic.RyujinBankaiEntranceClient;
import com.bleachmod.client.cinematic.SenbonzakuraCinematicClient;
import com.bleachmod.client.hud.JinzenHud;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.posture.PostureService;
import com.bleachmod.common.visual.PostureStance;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Low sword guard and raised fists for every visible player, below every action layer. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class PosturePose {
    private PosturePose() { }

    public static void init() {
        // Below the Nozarashi carry (500), attacks (2000) and the guard (3000).
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("combat_posture"), 400, Animation::new);
    }

    private static boolean scripted(AbstractClientPlayer p) {
        return p == Minecraft.getInstance().player && JinzenHud.active()
                || ZanpakutoReleaseAnimation.active(p) || ElementalActionVisuals.busy(p) || ElementalActionVisuals.posing(p) || SignatureActionVisuals.active(p)
                || SenbonHakuteikenVisuals.isActiveFor(p.getId()) || CinematicDirector.progress(p, 0) >= 0
                || BenihimeEntranceClient.active(p.getId()) || HyorinmaruCinematicClient.active(p.getId())
                || RyujinBankaiEntranceClient.active(p.getId()) || SenbonzakuraCinematicClient.active(p.getId());
    }

    private static boolean cut(AbstractClientPlayer p, PlayerData data, float partial) {
        return !p.isAlive() || p.isSpectator() || p.isSleeping() || p.isPassenger() || p.isVisuallySwimming()
                || p.isSwimming() || p.isFallFlying() || p.isUsingItem() || p.swinging
                || ZanpakutoMotion.motion(p).progress(p.tickCount, partial) < 1
                || data.getGuard().shownActive() || ZanpakutoGuardPose.engaged(p, partial) || scripted(p);
    }

    private static void sample(AbstractClientPlayer p, PostureStance.Blend blend, float partial) {
        float now = p.tickCount + partial;
        if (now <= blend.time()) return;
        var data = PlayerCapability.get(p).orElse(null);
        if (data == null) return;
        var wanted = p.isSprinting() ? PostureStance.Stance.NONE
                : PostureStance.stance(PostureService.of(p, data), NozarashiStance.shouldered(p), data.getStatus().isShownMeditating());
        blend.advance(now, wanted, cut(p, data, partial), p.walkAnimation.speed() > .05F);
    }

    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer player;
        private final PostureStance.Blend blend = new PostureStance.Blend();

        Animation(AbstractClientPlayer player) { this.player = player; }

        @Override public boolean isActive() {
            sample(player, blend, 0);
            return blend.arms() > 0 || blend.legs() > 0;
        }

        @Override public void setupAnim(float partial) { sample(player, blend, partial); }

        @Override public FirstPersonMode getFirstPersonMode(float partial) {
            return blend.stance() == PostureStance.Stance.FISTS && blend.arms() > 0
                    ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE;
        }

        @Override public FirstPersonConfiguration getFirstPersonConfiguration(float partial) {
            return new FirstPersonConfiguration(true, true, true, true);
        }

        @Override public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f value) {
            sample(player, blend, partial);
            boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
            float amount = PostureStance.isLeg(part) ? blend.legs() : blend.arms();
            if (amount <= 0) return value;
            float w = PostureStance.weight(amount);
            float[] target = PostureStance.rotation(blend.stance(), part, FirstPersonMode.isFirstPersonPass(), leftHanded);
            if (target == null) return value;
            if (type == TransformType.ROTATION) return mix(value, target[0], target[1], target[2], w);
            if (type == TransformType.BEND && part.endsWith("Arm"))
                return mix(value, 0, PostureStance.bend(blend.stance(), part, leftHanded), 0, w);
            return value;
        }

        private static Vec3f mix(Vec3f from, float x, float y, float z, float w) {
            return new Vec3f(Mth.lerp(w, from.getX(), x), Mth.lerp(w, from.getY(), y), Mth.lerp(w, from.getZ(), z));
        }
    }

    /** First-person fists are the body model: keep the torso facing the view so they stay on screen. */
    @SubscribeEvent
    public static void faceFists(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || !mc.options.getCameraType().isFirstPerson() || player.isPassenger() || player.isSleeping()
                || PlayerCapability.get(player).map(data -> PostureService.of(player, data))
                        .orElse(null) != com.bleachmod.common.posture.CombatPosture.HAKUDA) return;
        player.yBodyRot = player.yHeadRot;
    }
}
