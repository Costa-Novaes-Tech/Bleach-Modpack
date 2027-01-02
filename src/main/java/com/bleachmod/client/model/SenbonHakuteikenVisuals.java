package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.client.particle.HakuteikenLight;
import com.bleachmod.init.ModParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client-side 3D GeckoLib + PlayerAnimator visuals for Senbonzakura Bankai Slot 4
 * (Shukei: Hakuteiken — Imperial White Sword).
 *
 * Replaces only the flat procedural quad WINGS construct on the client while preserving
 * all server-side mechanics, hitboxes, damage, and SenbonConstructGeometry regression contracts.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SenbonHakuteikenVisuals {
    public static final ResourceLocation POSE_LAYER = Reference.id("hakuteiken_pose");
    public static final ResourceLocation POSE_DRIVER = Reference.id("hakuteiken_pose_driver");
    public static final ResourceLocation DASH_ANIM = Reference.id("hakuteiken_dash");

    public static final String[] EXPECTED_BONES = {
            "root", "wing_nexus",
            "wing_left_root", "wing_left_mid", "wing_left_tip", "wing_left_feathers",
            "wing_right_root", "wing_right_mid", "wing_right_tip", "wing_right_feathers",
            "petal_streams"
    };

    /** 0: preparation, 1: dash, 2: form; see {@link HakuteikenLight}, which draws the wings. */
    private static final class ActiveState {
        int pattern;
        final HakuteikenAnimatable animatable = new HakuteikenAnimatable();
    }

    private static final Map<Integer, ActiveState> STATES = new LinkedHashMap<>();
    private static HakuteikenRenderer RENDERER;

    private SenbonHakuteikenVisuals() {
    }

    public static void init() {
        PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player, stack) -> {
            var layer = new ModifierLayer<IAnimation>();
            stack.addAnimLayer(3800, layer);
            PlayerAnimationAccess.getPlayerAssociatedData(player).set(POSE_LAYER, layer);
        });
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(POSE_DRIVER, 3950, DirectPoseAnimation::new);
    }

    @SuppressWarnings("unchecked")
    public static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player) {
        return PlayerAnimationAccess.getPlayerAssociatedData(player).get(POSE_LAYER) instanceof ModifierLayer<?> layer
                ? (ModifierLayer<IAnimation>) layer
                : null;
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (mc.level == null) {
            STATES.clear();
            return;
        }
        STATES.keySet().removeIf(id -> HakuteikenLight.phase(id) == HakuteikenLight.NONE);
        for (AbstractClientPlayer player : mc.level.players()) {
            int phase = HakuteikenLight.phase(player.getId());
            if (phase == HakuteikenLight.NONE) continue;
            STATES.computeIfAbsent(player.getId(), id -> new ActiveState()).pattern = phase;
        }
    }

    public static HakuteikenRenderer getOrCreateRenderer() {
        if (RENDERER == null) {
            RENDERER = new HakuteikenRenderer();
        }
        return RENDERER;
    }

    public static int verifyBakedBones() {
        HakuteikenRenderer renderer = getOrCreateRenderer();
        BakedGeoModel baked = renderer.getGeoModel().getBakedModel(HakuteikenModel.GEO);
        if (baked == null) {
            return 0;
        }
        int found = 0;
        for (String bone : EXPECTED_BONES) {
            if (baked.getBone(bone).isPresent()) {
                found++;
            }
        }
        return found;
    }

    public static boolean isActiveFor(int ownerId) {
        return STATES.containsKey(ownerId);
    }

    public static String getActiveClip(int ownerId) {
        ActiveState s = STATES.get(ownerId);
        return s != null ? s.animatable.getClip() : "none";
    }

    public static void clear() {
        STATES.clear();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        clear();
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            clear();
        }
    }

    // -----------------------------------------------------------------------------------------
    // High-Priority PlayerAnimator Driver matching Blockbench Windup + Lunge Keyframes
    // -----------------------------------------------------------------------------------------

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static Vec3f mix(Vec3f from, float x, float y, float z, float w) {
        return new Vec3f(
                Mth.lerp(w, from.getX(), x),
                Mth.lerp(w, from.getY(), y),
                Mth.lerp(w, from.getZ(), z)
        );
    }

    /** How far the body leans in the dash, in radians. */
    private static final float LEAN = 0.98F;

    private static final class DirectPoseAnimation implements IAnimation {
        private final AbstractClientPlayer player;

        DirectPoseAnimation(AbstractClientPlayer player) {
            this.player = player;
        }

        @Override
        public boolean isActive() {
            ActiveState s = STATES.get(player.getId());
            return s != null && (s.pattern != 2 || HakuteikenLight.settled(player.getId(), 0) < 5) && !ZanpakutoReleaseAnimation.active(player);
        }

        @Override
        public void setupAnim(float partialTick) {
        }

        @Override
        public FirstPersonMode getFirstPersonMode(float partialTick) {
            return FirstPersonMode.VANILLA;
        }

        @Override
        public Vec3f get3DTransform(String part, TransformType type, float partialTick, Vec3f value) {
            ActiveState state = STATES.get(player.getId());
            if (state == null || player.level() == null) {
                return value;
            }
            float sign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            boolean mainArm = part.equals(sign > 0 ? "rightArm" : "leftArm");
            boolean supportArm = part.equals(sign > 0 ? "leftArm" : "rightArm");
            boolean mainLeg = part.equals(sign > 0 ? "rightLeg" : "leftLeg");
            boolean backLeg = part.equals(sign > 0 ? "leftLeg" : "rightLeg");
            boolean mainItem = part.equals(sign > 0 ? "rightItem" : "leftItem");

            boolean isDash = state.pattern != 0;
            float age = (float) HakuteikenLight.since(player.getId(), partialTick);
            // Sword gathered in front of the chest, then raised beside the head: the threat; and in the dash the whole body lies along the way behind the point.
            float ready = smooth((age - 9.0F) / 8.0F);
            float still = 0.03F * Mth.sin(age * 0.22F);
            float dash = isDash ? 0.62F + 0.38F * smooth(age / 1.4F) : 0.62F * smooth((age - 26.0F) / 4.0F);
            float w = state.pattern == 2 ? 1.0F - smooth((float) HakuteikenLight.settled(player.getId(), partialTick) / 4.0F)
                    : isDash ? 1.0F : smooth(age / 3.0F);

            if (type == TransformType.ROTATION) {
                if (part.equals("body")) {
                    return mix(value, Mth.lerp(dash, 0.04F * ready, -LEAN), 0.0F, 0.0F, w);
                }
                if (part.equals("torso")) {
                    return mix(value, Mth.lerp(dash, -0.06F * ready, 0.10F), Mth.lerp(dash, -0.16F * ready, 0.0F) * sign, 0.0F, w);
                }
                if (part.equals("head")) {
                    return mix(value, Mth.lerp(dash, -0.04F, -LEAN + 0.15F), 0.0F, 0.0F, isDash ? w : w * smooth((age - 26.0F) / 4.0F));
                }
                if (mainArm) {
                    return mix(value, Mth.lerp(dash, Mth.lerp(ready, -1.15F, -1.55F) + still, -1.57F - LEAN * 0.80F),
                            sign * Mth.lerp(dash, Mth.lerp(ready, -0.35F, 0.30F), -0.05F), sign * Mth.lerp(dash, 0.05F, 0.0F), w);
                }
                if (supportArm) {
                    return mix(value, Mth.lerp(dash, Mth.lerp(ready, -1.05F, 0.12F) - still, 0.55F),
                            sign * Mth.lerp(dash, Mth.lerp(ready, 0.45F, 0.0F), 0.0F), sign * Mth.lerp(dash, Mth.lerp(ready, 0.0F, -0.42F), -0.30F), w);
                }
                if (mainItem) {
                    return mix(value, Mth.lerp(dash, Mth.lerp(ready, 0.0F, 0.20F), -1.25F), 0.0F, 0.0F, w);
                }
                if (mainLeg) {
                    return mix(value, Mth.lerp(dash, -0.10F * ready, 0.18F), 0.0F, sign * 0.05F, w);
                }
                if (backLeg) {
                    return mix(value, Mth.lerp(dash, 0.22F * ready, 0.42F), 0.0F, -sign * 0.05F, w);
                }
            }
            return value;
        }
    }

    // -----------------------------------------------------------------------------------------
    // GeckoLib 4.8.4 Model, Animatable, and Renderer
    // -----------------------------------------------------------------------------------------

    public static final class HakuteikenModel extends GeoModel<HakuteikenAnimatable> {
        public static final ResourceLocation GEO = Reference.id("geo/senbon_hakuteiken.geo.json");
        public static final ResourceLocation TEX = Reference.id("textures/entity/senbon_hakuteiken.png");
        public static final ResourceLocation ANIM = Reference.id("animations/senbon_hakuteiken.animation.json");

        @Override
        public ResourceLocation getModelResource(HakuteikenAnimatable animatable) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(HakuteikenAnimatable animatable) {
            return TEX;
        }

        @Override
        public ResourceLocation getAnimationResource(HakuteikenAnimatable animatable) {
            return ANIM;
        }

        @Override
        public RenderType getRenderType(HakuteikenAnimatable animatable, ResourceLocation texture) {
            return RenderType.entityTranslucent(texture);
        }
    }

    public static final class HakuteikenAnimatable implements GeoAnimatable {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private String currentClip = "windup";
        private double currentTick = 0;

        public void setClip(String clip) {
            this.currentClip = clip;
        }

        public void setTick(double tick) {
            this.currentTick = tick;
        }

        public String getClip() {
            return currentClip;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "hakuteiken_controller", 2, state -> {
                String animName = "animation.hakuteiken." + currentClip;
                if ("idle".equals(currentClip)) {
                    return state.setAndContinue(RawAnimation.begin().thenLoop(animName));
                }
                return state.setAndContinue(RawAnimation.begin().then(animName, Animation.LoopType.HOLD_ON_LAST_FRAME));
            }));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public double getTick(Object o) {
            return currentTick;
        }
    }

    public static final class HakuteikenRenderer extends GeoObjectRenderer<HakuteikenAnimatable> {
        public HakuteikenRenderer() {
            super(new HakuteikenModel());
        }

        @Override
        public void preRender(PoseStack poseStack, HakuteikenAnimatable animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
            super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
            // Cancel GeoObjectRenderer's default block-centering translation (+0.5, +0.51, +0.5)
            // so the model origin stays exactly at (0, 0, 0) centered on the player spine!
            poseStack.translate(-0.5F, -0.51F, -0.5F);
        }
    }
}
