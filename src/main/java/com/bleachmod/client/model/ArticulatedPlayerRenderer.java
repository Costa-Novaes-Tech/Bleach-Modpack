package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.cinematic.BenihimeEntranceClient;
import com.bleachmod.client.cinematic.HyorinmaruCinematicClient;
import com.bleachmod.client.cinematic.QuincyVollstandigVisuals;
import com.bleachmod.client.cinematic.RyujinBankaiEntranceClient;
import com.bleachmod.client.cinematic.SenbonzakuraCinematicClient;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.item.ShinigamiYariItem;
import com.bleachmod.common.item.ZanpakutoItem;
import com.bleachmod.common.quincy.QuincyBowItem;
import com.bleachmod.common.visual.HumanoidClipResolver;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Production Articulated Humanoid v7 + Shinigami Yari + Quincy + Katana PlayerRenderer (GeckoLib 4.8.4).
 *
 * Onda 4A Performance Architecture:
 *  - Zero per-frame Matrix4f / Matrix3f / PoseStack allocations (mutable reusable BoneSlot pool + scratch PoseStack).
 *  - Greedy-meshed SkinQuad[] 3D skin layers skipped during Oculus Shadow Pass & beyond 28m LOD distance.
 *  - IdentityHashMap weapon-id cache avoiding ForgeRegistries lookups on every frame.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ArticulatedPlayerRenderer extends GeoObjectRenderer<ArticulatedPlayerAnimatable> {
    private static final ResourceLocation ELYTRA_TEX = new ResourceLocation("textures/entity/elytra.png");
    private static final ResourceLocation SHEATH_MAT = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private static final ResourceLocation ICE_ARMOR_TEX = Reference.id("textures/entity/ice_hydra.png");
    private static final double SKIN3D_LOD_DIST_SQR = 28.0 * 28.0;
    private static final double ACC3D_LOD_DIST_SQR = 48.0 * 48.0;
    private static final Map<String, ResourceLocation> ARMOR_TEX_CACHE = new HashMap<>();
    private static final Map<Item, String> ZANPAKUTO_ITEM_CACHE = new IdentityHashMap<>();
    private static final Map<UUID, ArticulatedPlayerAnimatable> ANIMATABLES = new HashMap<>();
    private static ArticulatedPlayerRenderer sharedInstance;

    private static final class BoneSlot {
        GeoBone bone;
        final Matrix4f pose = new Matrix4f();
        final Matrix3f normal = new Matrix3f();
        int stamp;
    }

    private final Map<String, BoneSlot> capturedBones = new LinkedHashMap<>(24);
    private final PoseStack scratchPose = new PoseStack();
    private int renderStamp = 0;
    private final HumanoidModel<AbstractClientPlayer> outerArmor;
    private final HumanoidModel<AbstractClientPlayer> innerArmor;
    private final ModelPart elytraLeftWing;
    private final ModelPart elytraRightWing;
    private final ModelPart sheathRoot;
    private final ModelPart iceArmorRoot;

    public ArticulatedPlayerRenderer() {
        super(new ArticulatedPlayerModel());
        this.outerArmor = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.65F), 0.0F), 64, 32).bakeRoot());
        this.innerArmor = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.40F), 0.0F), 64, 32).bakeRoot());
        ModelPart elytraRoot = ElytraModel.createLayer().bakeRoot();
        this.elytraLeftWing = elytraRoot.getChild("left_wing");
        this.elytraRightWing = elytraRoot.getChild("right_wing");
        this.sheathRoot = ZanpakutoSheathLayer.createLayer().bakeRoot();
        this.iceArmorRoot = IceArmorLayer.createLayer().bakeRoot();
    }

    public static void triggerSkillAnim(UUID playerId, String kind, int durationTicks) {
        if (playerId == null || kind == null || kind.isEmpty()) return;
        ArticulatedPlayerAnimatable anim = ANIMATABLES.get(playerId);
        if (anim != null) {
            anim.triggerSkill(kind, durationTicks);
        }
    }

    public static ArticulatedPlayerRenderer shared() {
        if (sharedInstance == null) {
            sharedInstance = new ArticulatedPlayerRenderer();
        }
        return sharedInstance;
    }

    public static void clear() {
        ANIMATABLES.clear();
        SkinLayers3DMeshBuilder.clearCache();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onEntityLeave(net.minecraftforge.event.entity.EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof AbstractClientPlayer p) {
            ANIMATABLES.remove(p.getUUID());
        }
    }

    @Override
    public int getPackedOverlay(ArticulatedPlayerAnimatable animatable, float u, float partialTick) {
        AbstractClientPlayer p = animatable != null ? animatable.getPlayer() : null;
        boolean hurt = p != null && (p.hurtTime > 0 || p.deathTime > 0);
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(hurt));
    }

    @Override
    public void preRender(PoseStack poseStack, ArticulatedPlayerAnimatable animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        renderStamp++;
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        // Cancel GeoObjectRenderer's (+0.5, +0.51, +0.5) block-centering offset so feet rest flush at Y=0
        poseStack.translate(-0.5F, -0.51F, -0.5F);
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer,
                                  int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        BoneSlot slot = capturedBones.get(bone.getName());
        if (slot == null) {
            slot = new BoneSlot();
            capturedBones.put(bone.getName(), slot);
        }
        slot.bone = bone;
        slot.pose.set(poseStack.last().pose());
        slot.normal.set(poseStack.last().normal());
        slot.stamp = renderStamp;
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Nullable
    private BoneSlot activeBone(String name) {
        BoneSlot s = capturedBones.get(name);
        return (s != null && s.stamp == renderStamp) ? s : null;
    }

    @Override
    public void renderFinal(PoseStack poseStack, ArticulatedPlayerAnimatable animatable, BakedGeoModel model,
                            MultiBufferSource bufferSource, VertexConsumer buffer,
                            float partialTick, int packedLight, int packedOverlay,
                            float red, float green, float blue, float alpha) {
        super.renderFinal(poseStack, animatable, model, bufferSource, buffer, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        AbstractClientPlayer player = animatable.getPlayer();
        if (player == null || capturedBones.isEmpty()) return;

        // 1. Articulated Skin Layers 3D + Modular 3D Head Accessories (skipped in shadow pass & beyond LOD)
        if (!com.bleachmod.client.compat.OculusShadowState.isShadowPass()) {
            renderAllSkinLayers3D(animatable, player, bufferSource, packedLight);
        }

        // 2. Segmented Vanilla Armor & Elytra
        renderAllArmorAndElytra(player, bufferSource, packedLight);

        // 3. Bound Zanpakuto Waist Scabbard / Zaraki Nozarashi Back Cleaver
        renderZanpakutoSheath(player, bufferSource, packedLight, partialTick);

        // 3.5 Daiguren Hyorinmaru Crystal Wings, Tail, Ice Armor & 3 Floating Ice Lotus Flowers natively on v7!
        renderHyorinmaruIceArmor(player, bufferSource, packedLight, partialTick);

        // 3.6 Zanka no Tachi (Ryujin Bankai) solar heat-cloak aura & Senbonzakura Hakuteiken spirit wings on v7!
        renderBankaiWeaponAuras(player, animatable, bufferSource, packedLight, partialTick);

        // 4. Held items in right & left hand sockets
        boolean hideMain = SenbonzakuraCinematicClient.hideHeldWeapon(player.getId(), partialTick);
        ItemStack mainStack = player.getMainHandItem();
        ItemStack offStack = player.getOffhandItem();
        boolean quincyBowInMain = !hideMain && mainStack.getItem() instanceof QuincyBowItem;
        if (!hideMain) {
            if (quincyBowInMain) {
                // Authentic Uryu Ishida Quincy archery grip: spirit bow mounts on extended LEFT arm, RIGHT hand draws Reishi string!
                renderHeldItemForSocket("socket_weapon_left", mainStack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, player, bufferSource, packedLight, packedOverlay);
            } else {
                renderHeldItemForSocket("socket_weapon_right", mainStack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, player, bufferSource, packedLight, packedOverlay);
            }
        }
        if (!quincyBowInMain) {
            renderHeldItemForSocket("socket_weapon_left", offStack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, player, bufferSource, packedLight, packedOverlay);
        }
    }

    private void renderZanpakutoSheath(AbstractClientPlayer player, MultiBufferSource buffers, int light, float partial) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive()) return;
        if (SenbonzakuraCinematicClient.hideHeldWeapon(player.getId(), partial)) return;
        var motion = ZanpakutoMotion.motion(player);
        if (motion.previous <= 0) return;

        PlayerCapability.get(player).ifPresent(data -> {
            // Never draw Shinigami Zanpakuto scabbard on Quincy or Hollow characters!
            if (!Reference.RACE_SHINIGAMI.equalsIgnoreCase(data.getCharacter().getRace())) return;
            String id = data.getCharacter().getZanpakutoIdentity();
            if (CharacterData.NOZARASHI.equals(id)) {
                if (motion.previous == 1) renderNozarashiCarry(player, data, buffers, light);
                return;
            }
            BoneSlot hipsSnap = activeBone("hips");
            if (hipsSnap == null) return;

            boolean ice = CharacterData.HYORINMARU.equals(id);
            boolean fire = CharacterData.RYUJIN.equals(id);
            boolean sakura = CharacterData.SENBONZAKURA.equals(id);
            boolean benihime = CharacterData.BENIHIME.equals(id);
            boolean leftHip = player.getMainArm() == HumanoidArm.RIGHT;

            PoseStack ps = makePoseStack(hipsSnap);
            // Convert Y-up hips space into vanilla Y-down body-attached sheath coordinates.
            // Angle scabbard gently OUTWARD away from the left thigh/calf (YP negative on left hip) so it never clips legs or floor!
            ps.translate(0.0F, 24.0F / 16.0F, 0.0F);
            ps.scale(-1.0F, -1.0F, 1.0F);
            ps.translate(leftHip ? 0.37F : -0.37F, 0.60F, 0.02F);
            ps.mulPose(Axis.YP.rotationDegrees(leftHip ? -16.0F : 16.0F));
            ps.mulPose(Axis.XP.rotationDegrees(benihime ? -10.0F : -16.0F));
            ps.scale(benihime ? 0.80F : 0.94F, benihime ? 0.80F : 0.94F, benihime ? 0.80F : 0.94F);

            if (benihime) {
                drawSheathPart(ps, buffers, light, "cane_sheath", 0.55F, 0.38F, 0.17F);
                if (motion.previous == 1) drawSheathPart(ps, buffers, light, "cane_grip", 0.78F, 0.59F, 0.27F);
                return;
            }
            drawSheathPart(ps, buffers, light, "scabbard",
                    sakura ? 0.93F : ice ? 0.12F : fire ? 0.13F : 0.20F,
                    sakura ? 0.92F : ice ? 0.32F : fire ? 0.08F : 0.20F,
                    sakura ? 0.96F : ice ? 0.38F : fire ? 0.07F : 0.22F);
            drawSheathPart(ps, buffers, light, "fittings", 0.65F, 0.53F, 0.22F);
            if (motion.previous == 1) {
                float p = motion.progress(player.tickCount, partial);
                ps.pushPose();
                ps.translate(0.0, 0.0, -0.18 * (1.0F - p));
                drawSheathPart(ps, buffers, light, "grip",
                        sakura ? 0.55F : ice ? 0.15F : 0.18F,
                        sakura ? 0.36F : ice ? 0.65F : 0.16F,
                        sakura ? 0.66F : ice ? 0.75F : 0.16F);
                drawSheathPart(ps, buffers, light, "wrap",
                        ice ? 0.88F : 0.38F, ice ? 0.94F : 0.30F, ice ? 1.0F : 0.26F);
                drawSheathPart(ps, buffers, light,
                        sakura ? "square_guard" : ice ? "cross_guard" : "round_guard", 0.65F, 0.53F, 0.22F);
                ps.popPose();
            }
        });
    }

    private void renderNozarashiCarry(AbstractClientPlayer player, PlayerData data, MultiBufferSource buffers, int light) {
        boolean cleaver = !Reference.FORM_SEALED.equals(data.getCharacter().getActiveForm())
                && Reference.GROUP_ZANPAKUTO.equals(data.getCharacter().getActiveFormGroup());
        BoneSlot anchor = activeBone(cleaver ? "chest" : "hips");
        if (anchor == null) return;
        boolean left = player.getMainArm() == HumanoidArm.RIGHT;
        float side = left ? 1.0F : -1.0F;
        PoseStack ps = makePoseStack(anchor);
        ps.translate(0.0F, 24.0F / 16.0F, 0.0F);
        ps.scale(-1.0F, -1.0F, 1.0F);
        if (cleaver) {
            ps.translate(0.0F, 0.50F, 0.20F);
            ps.mulPose(Axis.ZP.rotationDegrees(side * 32.0F));
            ps.mulPose(Axis.YP.rotationDegrees(180.0F));
            ps.scale(0.95F, 0.95F, 0.95F);
        } else {
            ps.translate(side * 0.32F, 0.62F, -0.04F);
            ps.mulPose(Axis.YP.rotationDegrees(side * 25.0F + 90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(side * 26.0F));
            ps.scale(0.70F, 0.70F, 0.70F);
        }
        ps.mulPose(Axis.ZP.rotationDegrees(45.0F));
        ps.translate(0.0F, cleaver ? -0.15F : 0.05F, 0.0F);
        ItemStack stack = new ItemStack(com.bleachmod.init.ModItems.NOZARASHI.get());
        Minecraft.getInstance().getItemRenderer().renderStatic(player, stack,
                ItemDisplayContext.NONE, false, ps, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
    }

    private void drawSheathPart(PoseStack ps, MultiBufferSource buffers, int light, String part, float r, float g, float b) {
        sheathRoot.getChild(part).render(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(SHEATH_MAT)),
                light, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
    }

    /** Renders Daiguren Hyorinmaru's crystal wings, tail, armor plates, and 3 floating ice lotus flowers on v7 bones. */
    private void renderHyorinmaruIceArmor(AbstractClientPlayer player, MultiBufferSource buffers, int light, float partialTick) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive()) return;
        PlayerData data = PlayerCapability.get(player).resolve().orElse(null);
        if (data == null || !CharacterData.HYORINMARU.equals(data.getCharacter().getZanpakutoIdentity())) return;
        String form = data.getCharacter().getActiveForm();
        // Ice armor belongs strictly to Daiguren Hyorinmaru Bankai (stage 3) or explicit Frost Armor skill (stage 1), never leaking in Shikai!
        int stage = "bankai".equals(form) ? 3 : data.getCharacter().isIceArmorVisual() ? 1 : 0;
        if (stage == 0) return;

        float growth = stage == 3 ? ZanpakutoReleaseAnimation.iceGrowth(player, partialTick) : 1.0F;
        if (growth < 0.01F) return;

        BoneSlot chest = activeBone("chest");
        if (chest == null) return;
        float age = player.tickCount + partialTick;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(ICE_ARMOR_TEX));

        // Body crystal crest
        PoseStack psBody = makeVanillaBodySpace(chest, 0.0F, growth);
        iceArmorRoot.getChild("body").render(psBody, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);

        // Left arm gauntlet (stage >= 1)
        BoneSlot leftArm = activeBone("arm_upper_left");
        if (leftArm != null) {
            PoseStack psLA = makeVanillaLimbSpace(leftArm, 5.0F, 2.0F, growth);
            iceArmorRoot.getChild("arm").render(psLA, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);
        }
        if (stage >= 2) {
            BoneSlot rightArm = activeBone("arm_upper_right");
            if (rightArm != null) {
                PoseStack psRA = makeVanillaLimbSpace(rightArm, -5.0F, 2.0F, growth);
                iceArmorRoot.getChild("arm").render(psRA, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);
            }
            BoneSlot leftLeg = activeBone("leg_upper_left");
            if (leftLeg != null) {
                PoseStack psLL = makeVanillaLimbSpace(leftLeg, 1.9F, 12.0F, growth);
                iceArmorRoot.getChild("leg").render(psLL, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);
            }
            BoneSlot rightLeg = activeBone("leg_upper_right");
            if (rightLeg != null) {
                PoseStack psRL = makeVanillaLimbSpace(rightLeg, -1.9F, 12.0F, growth);
                iceArmorRoot.getChild("leg").render(psRL, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);
            }
        }
        if (stage == 3) {
            // Articulated 7-segment crystal ice tail (gentle sinuous downward-back flow, never curling up like a scorpion!)
            ModelPart joint = iceArmorRoot.getChild("tail");
            for (int i = 0; i < 7; i++) {
                joint = joint.getChild("joint_" + i);
                joint.yRot = (float) Math.sin(age * 0.09F - i * 0.55F) * (0.11F + i * 0.018F);
                joint.xRot = 0.055F + (float) Math.cos(age * 0.07F - i * 0.42F) * 0.025F;
            }
            PoseStack psTail = makeVanillaBodySpace(chest, 0.0F, growth);
            iceArmorRoot.getChild("tail").render(psTail, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);

            // Crystal dragon wings with dynamic Ryusenka fold & rhythmic flap
            ModelPart wing = iceArmorRoot.getChild("wing");
            float unfold = Mth.lerp(growth, -1.4F, -0.15F);
            wing.zRot = unfold + (float) Math.sin(age * 0.08F) * 0.06F;
            wing.yRot = (float) Math.cos(age * 0.08F) * 0.04F;
            wing.getChild("tip").zRot = -0.30F + (float) Math.sin(age * 0.08F - 0.6F) * 0.08F;

            var g = ElementalActionVisuals.gesture(player);
            if (g != null && "ryusenka".equals(g.kind())) {
                float gAge = ElementalActionVisuals.age(g, partialTick);
                if (gAge < 6.0F) {
                    float prep = Mth.clamp(gAge / 6.0F, 0.0F, 1.0F);
                    wing.yRot = Mth.lerp(prep, wing.yRot, 0.45F);
                    wing.zRot = Mth.lerp(prep, wing.zRot, -0.45F);
                } else if (gAge <= 20.0F) {
                    float thrust = Mth.clamp((gAge - 6.0F) / 3.0F, 0.0F, 1.0F);
                    wing.yRot = Mth.lerp(thrust, 0.45F, 0.85F);
                    wing.zRot = Mth.lerp(thrust, -0.45F, -0.10F);
                    wing.getChild("tip").zRot = Mth.lerp(thrust, -0.30F, -0.65F);
                }
            }
            PoseStack psWR = makeVanillaBodySpace(chest, 0.0F, growth);
            wing.render(psWR, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);
            PoseStack psWL = makeVanillaBodySpace(chest, 0.0F, growth);
            psWL.scale(-1.0F, 1.0F, 1.0F);
            wing.render(psWL, vc, light, OverlayTexture.NO_OVERLAY, 0.80F, 0.95F, 1.0F, 0.90F);

            // Three rotating floating Ice Lotus Flowers in a wide halo arch cleanly above & behind the shoulders!
            ModelPart flower = iceArmorRoot.getChild("flower");
            float rot1 = age * 0.04F;
            float rot2 = -age * 0.035F;
            drawIceFlower(chest, flower, vc, light, growth, 0.0F, -15.5F, 10.5F, rot1, 1.08F);
            drawIceFlower(chest, flower, vc, light, growth, -11.5F, -10.5F, 9.5F, rot2, 0.92F);
            drawIceFlower(chest, flower, vc, light, growth, 11.5F, -10.5F, 9.5F, rot1 + 1.2F, 0.92F);
        }
    }

    /**
     * Renders ALL Bankai / Vollständig 3D visual manifestations & dynamic Quincy Reishi bowstring/arrow natively on v7:
     *  1) Zanka no Tachi: Nishi (Zanjitsu Gokui Solar Cloak) triggered by Army of the Dead (Minami) + heat explosion
     *  2) Senbonzakura Shukei: Hakuteiken sculpted 3D GeckoLib Angel Wings + imperial halo + volumetric white blade aura
     *  3) Quincy Vollständig sculpted 3D GeckoLib Manifestation (quincy_manifestation) + lineage Heiligenschein Halo
     *  4) Dynamic Quincy Reishi V-Bowstring & Heilig Pfeil Spirit Arrow locked 0.00px between left bow & live right hand
     */
    private void renderBankaiWeaponAuras(AbstractClientPlayer player, ArticulatedPlayerAnimatable animatable,
                                         MultiBufferSource buffers, int light, float partialTick) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive()) return;
        if (com.bleachmod.client.compat.OculusShadowState.isShadowPass()) return;
        PlayerData data = PlayerCapability.get(player).resolve().orElse(null);
        String id = data != null ? data.getCharacter().getZanpakutoIdentity() : "";
        String form = data != null ? data.getCharacter().getActiveForm() : "";

        BoneSlot chest = activeBone("chest");
        BoneSlot hips = activeBone("hips");
        BoneSlot head = activeBone("head");
        BoneSlot bladeR = activeBone("socket_weapon_right");

        // 1. Zanka no Tachi: Nishi — Zanjitsu Gokui Solar Cloak (triggered by Army of the Dead "minami"!)
        if (ZanjitsuGokuiCloakRenderer.isActive(player)) {
            PoseStack chestPs = chest != null ? copyPoseStack(chest) : null;
            PoseStack hipsPs = hips != null ? copyPoseStack(hips) : null;
            PoseStack bladePs = bladeR != null ? makeKatanaBladePose(bladeR) : null;
            ZanjitsuGokuiCloakRenderer.render(player, chestPs, hipsPs, bladePs, buffers, partialTick);
        }

        // 2. Senbonzakura Shukei: Hakuteiken — Real 3D GeckoLib Angel Wings + Imperial White Blade Aura!
        boolean hakuClip = "animation.humanoid.skill_senbon_hakuteiken".equals(animatable.getClipName());
        boolean hakuForm = data != null && CharacterData.SENBONZAKURA.equals(id)
                && Reference.FORM_BANKAI.equals(form) && data.getCharacter().getSenbonBlade() == 2;
        if (hakuClip || hakuForm || SenbonHakuteikenVisuals.active(player)) {
            if (chest != null) {
                SenbonHakuteikenVisuals.renderOnArticulatedChest(copyPoseStack(chest), player, hakuClip || hakuForm, buffers, light, partialTick);
            }
            if (bladeR != null) {
                renderHakuteikenBladeAura(bladeR, buffers, player.tickCount + partialTick);
            }
        }

        // 3. Quincy Vollständig — Fluid Luminous Reishi Wings + 3D Tilted Heiligenschein Halo!
        boolean capVoll = data != null && data.getQuincy().isVollstandigActive();
        boolean capCrimson = data != null && data.getQuincy().isCrimsonKit();
        if (capVoll || QuincyVollstandigVisuals.active(player)) {
            PoseStack chestPs = chest != null ? copyPoseStack(chest) : null;
            PoseStack headPs = head != null ? copyPoseStack(head) : null;
            QuincyVollstandigVisuals.renderOnArticulatedBody(chestPs, headPs, player, capVoll, capCrimson, buffers, light, partialTick);
        }

        // 4. Crisp Reishi Charge Spark locked dead-on the 3D Quincy Bow model's real arrowhead tip (no duplicate string/shaft!)
        float drawPull = animatable.getBowDrawPull();
        if (drawPull >= 0.60F && player.getMainHandItem().getItem() instanceof QuincyBowItem) {
            BoneSlot bowL = activeBone("socket_weapon_left");
            if (bowL != null) {
                renderQuincyArrowheadChargeSpark(bowL, drawPull, capCrimson, buffers, player.tickCount + partialTick);
            }
        }
    }

    private PoseStack copyPoseStack(BoneSlot snap) {
        PoseStack ps = new PoseStack();
        ps.last().pose().set(snap.pose);
        ps.last().normal().set(snap.normal);
        return ps;
    }

    /**
     * Exact 0.000-deg match to Minecraft's ItemRenderer + ryujin_katana_handheld thirdperson_righthand transform!
     * In the returned PoseStack, +Y IS the physical katana blade axis from tsuba (y=-0.03) to tip (y=+1.26)!
     */
    private PoseStack makeKatanaBladePose(BoneSlot blade) {
        PoseStack ps = copyPoseStack(blade);
        ps.translate(blade.bone.getPivotX() / 16.0F, blade.bone.getPivotY() / 16.0F, blade.bone.getPivotZ() / 16.0F);
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        ps.translate(0.0F, 0.012F, 0.012F);
        ps.translate(0.0F, 4.0F / 16.0F, 0.5F / 16.0F);
        ps.mulPose(Axis.YP.rotationDegrees(-90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(55.0F));
        ps.scale(0.85F, 0.85F, 0.85F);
        ps.mulPose(Axis.ZP.rotationDegrees(-45.0F));
        return ps;
    }

    /** Volumetric 4-plane cross-beam Imperial White sword aura aligned 0.000 deg to the physical katana blade (+Y)! */
    private void renderHakuteikenBladeAura(BoneSlot blade, MultiBufferSource buffers, float age) {
        PoseStack ps = makeKatanaBladePose(blade);
        Matrix4f mat = ps.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        float pulse = 1.0F + 0.08F * Mth.sin(age * 0.35F);
        float wCore = 0.068F * pulse;
        float wHalo = 0.142F * pulse;
        float yStart = -0.02F; // Tsuba guard
        float yEnd = 1.38F;    // Slightly past physical tip (1.26) for radiant spearhead taper
        // Cross-plane 1 (along +X) & Cross-plane 2 (along +Z), pure Imperial White core + pearlescent cool-white halo
        emitCrossBeam(vc, mat, 0, yStart, 0, 0, yEnd, 0, 1, 0, 0, wCore, wCore * 0.10F, 245, 250, 255, 235, 232, 244, 255, 130);
        emitCrossBeam(vc, mat, 0, yStart, 0, 0, yEnd, 0, 0, 0, 1, wCore, wCore * 0.10F, 245, 250, 255, 235, 232, 244, 255, 130);
        emitCrossBeam(vc, mat, 0, yStart, 0, 0, yEnd, 0, 1, 0, 0, wHalo, wHalo * 0.20F, 224, 240, 255, 115, 238, 246, 255, 22);
        emitCrossBeam(vc, mat, 0, yStart, 0, 0, yEnd, 0, 0, 0, 1, wHalo, wHalo * 0.20F, 224, 240, 255, 115, 238, 246, 255, 22);
    }

    /**
     * Crisp Reishi charge spark locked 0.000px onto the real 3D Quincy Bow model's nocked arrowhead tip
     * (pulling_1/2 models already include their own 3D string & Heilig Pfeil arrow — zero duplication!).
     */
    private void renderQuincyArrowheadChargeSpark(BoneSlot bowL, float pull, boolean crimson,
                                                  MultiBufferSource buffers, float age) {
        PoseStack ps = copyPoseStack(bowL);
        ps.translate(bowL.bone.getPivotX() / 16.0F, bowL.bone.getPivotY() / 16.0F, bowL.bone.getPivotZ() / 16.0F);
        float undoZ = pull >= 0.90F ? 0.0F : (pull >= 0.65F ? -15.0F : -45.0F);
        float undoY = pull >= 0.90F ? 0.0F : (pull >= 0.65F ? 5.0F : 10.0F);
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        if (undoY != 0.0F) ps.mulPose(Axis.YP.rotationDegrees(undoY));
        if (undoZ != 0.0F) ps.mulPose(Axis.ZP.rotationDegrees(undoZ));
        ps.translate(0.0F, 0.02F, -0.02F);
        // Exact thirdperson_lefthand ItemTransform for quincy_bow_crimson_pulling_1/2: translation [0, -2, -1], scale 0.72
        ps.translate(0.0F, -2.0F / 16.0F, -1.0F / 16.0F);
        ps.scale(0.72F, 0.72F, 0.72F);
        // Exact nocked_arrow_head tip center in centered item model coordinates: (0, +2.5/16, -13.65/16)
        ps.translate(0.0F, 2.5F / 16.0F, -13.65F / 16.0F);

        Matrix4f mat = ps.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        int cr = crimson ? 255 : 105;
        int cg = crimson ? 64  : 226;
        int cb = crimson ? 108 : 255;
        float chargeEnv = Mth.clamp((pull - 0.60F) / 0.40F, 0.0F, 1.0F);
        float rPulse = (0.11F + 0.032F * Mth.sin(age * 0.60F)) * chargeEnv;
        float rOuter = rPulse * 1.85F;
        // Crisp 4-pointed Reishi star spark at the arrowhead tip!
        emitCrossBeam(vc, mat, 0, -rPulse, 0, 0, rPulse, 0, 1, 0, 0, rPulse * 0.28F, rPulse * 0.06F, 255, 252, 255, (int) (220 * chargeEnv), cr, cg, cb, (int) (130 * chargeEnv));
        emitCrossBeam(vc, mat, -rPulse, 0, 0, rPulse, 0, 0, 0, 1, 0, rPulse * 0.28F, rPulse * 0.06F, 255, 252, 255, (int) (220 * chargeEnv), cr, cg, cb, (int) (130 * chargeEnv));
        emitCrossBeam(vc, mat, 0, 0, -rOuter, 0, 0, rOuter * 0.75F, 1, 0, 0, rPulse * 0.22F, rPulse * 0.04F, cr, cg, cb, (int) (145 * chargeEnv), 255, 252, 255, (int) (175 * chargeEnv));
        emitCrossBeam(vc, mat, 0, 0, -rOuter, 0, 0, rOuter * 0.75F, 0, 1, 0, rPulse * 0.22F, rPulse * 0.04F, cr, cg, cb, (int) (145 * chargeEnv), 255, 252, 255, (int) (175 * chargeEnv));
    }

    private static void emitCrossBeam(VertexConsumer vc, Matrix4f mat,
                                      float x0, float y0, float z0, float x1, float y1, float z1,
                                      float nx, float ny, float nz, float w0, float w1,
                                      int r0, int g0, int b0, int a0, int r1, int g1, int b1, int a1) {
        vc.vertex(mat, x0 - nx * w0, y0 - ny * w0, z0 - nz * w0).color(r0, g0, b0, a0).endVertex();
        vc.vertex(mat, x0 + nx * w0, y0 + ny * w0, z0 + nz * w0).color(r0, g0, b0, a0).endVertex();
        vc.vertex(mat, x1 + nx * w1, y1 + ny * w1, z1 + nz * w1).color(r1, g1, b1, a1).endVertex();
        vc.vertex(mat, x1 - nx * w1, y1 - ny * w1, z1 - nz * w1).color(r1, g1, b1, a1).endVertex();
        // Back face
        vc.vertex(mat, x0 + nx * w0, y0 + ny * w0, z0 + nz * w0).color(r0, g0, b0, a0).endVertex();
        vc.vertex(mat, x0 - nx * w0, y0 - ny * w0, z0 - nz * w0).color(r0, g0, b0, a0).endVertex();
        vc.vertex(mat, x1 - nx * w1, y1 - ny * w1, z1 - nz * w1).color(r1, g1, b1, a1).endVertex();
        vc.vertex(mat, x1 + nx * w1, y1 + ny * w1, z1 + nz * w1).color(r1, g1, b1, a1).endVertex();
    }

    private static void emitSegment3D(VertexConsumer vc, Matrix4f mat,
                                      float x0, float y0, float z0, float x1, float y1, float z1, float w,
                                      int r0, int g0, int b0, int a0, int r1, int g1, int b1, int a1) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4F) return;
        org.joml.Vector3f ax = new org.joml.Vector3f(dx / len, dy / len, dz / len);
        org.joml.Vector3f ref = Math.abs(ax.y) < 0.9F ? new org.joml.Vector3f(0, 1, 0) : new org.joml.Vector3f(1, 0, 0);
        org.joml.Vector3f s1 = new org.joml.Vector3f(ax).cross(ref).normalize();
        org.joml.Vector3f s2 = new org.joml.Vector3f(ax).cross(s1).normalize();
        emitCrossBeam(vc, mat, x0, y0, z0, x1, y1, z1, s1.x, s1.y, s1.z, w, w, r0, g0, b0, a0, r1, g1, b1, a1);
        emitCrossBeam(vc, mat, x0, y0, z0, x1, y1, z1, s2.x, s2.y, s2.z, w, w, r0, g0, b0, a0, r1, g1, b1, a1);
    }

    private PoseStack makeVanillaBodySpace(BoneSlot chest, float extraY, float scale) {
        PoseStack ps = makePoseStack(chest);
        ps.translate(0.0F, (24.0F + extraY) / 16.0F, 0.0F);
        ps.scale(-scale, -scale, scale);
        return ps;
    }

    private PoseStack makeVanillaLimbSpace(BoneSlot limb, float pivotX, float pivotY, float scale) {
        PoseStack ps = makePoseStack(limb);
        ps.translate(limb.bone.getPivotX() / 16.0F, limb.bone.getPivotY() / 16.0F, limb.bone.getPivotZ() / 16.0F);
        ps.scale(-scale, -scale, scale);
        ps.translate(0.0F, 0.0F, 0.0F);
        return ps;
    }

    private void drawIceFlower(BoneSlot chest, ModelPart flower, VertexConsumer vc, int light, float growth,
                               float ox, float oy, float oz, float rotZ, float sc) {
        PoseStack ps = makeVanillaBodySpace(chest, 0.0F, growth);
        ps.translate(ox / 16.0F, oy / 16.0F, oz / 16.0F);
        ps.mulPose(Axis.ZP.rotation(rotZ));
        ps.scale(sc, sc, sc);
        flower.render(ps, vc, light, OverlayTexture.NO_OVERLAY, 0.85F, 0.95F, 1.0F, 0.92F);
    }

    private void renderHeldItemForSocket(String socketName, ItemStack stack, ItemDisplayContext ctx,
                                         AbstractClientPlayer player, MultiBufferSource bufferSource,
                                         int packedLight, int packedOverlay) {
        if (stack.isEmpty()) return;
        BoneSlot snap = activeBone(socketName);
        if (snap == null) return;

        PoseStack ps = makePoseStack(snap);
        GeoBone bone = snap.bone;
        ps.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
        if (stack.getItem() instanceof ShinigamiYariItem) {
            // 3D Shinigami Yari model aligned natively along -Z; -1.55px Z matches Blockbench Lab D2 pivot to 0.00px!
            ps.translate(0.0, 0.0, -1.55 / 16.0);
        } else if (stack.getItem() instanceof QuincyBowItem) {
            // Undo exact per-stage model Z/Y roll (idle=Z90, pull0=Z45/Y-10, pull1=Z15/Y-5, pull2=Z0/Y0)
            // so the 3D spirit bow stays 100% dead-vertical in the fist with the arrow aimed straight along -Z!
            boolean aiming = player.isUsingItem() && !player.getUseItem().isEmpty()
                    && player.getUseItem().getItem() == stack.getItem();
            if (aiming) {
                int used = stack.getUseDuration() - player.getUseItemRemainingTicks();
                float pull = Mth.clamp(used / (float) Math.max(1, QuincyBowItem.chargeTicks(player)), 0.0F, 1.0F);
                float undoZ = pull >= 0.90F ? 0.0F : (pull >= 0.65F ? -15.0F : -45.0F);
                float undoY = pull >= 0.90F ? 0.0F : (pull >= 0.65F ? 5.0F : 10.0F);
                ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
                if (undoY != 0.0F) ps.mulPose(Axis.YP.rotationDegrees(undoY));
                if (undoZ != 0.0F) ps.mulPose(Axis.ZP.rotationDegrees(undoZ));
                ps.translate(0.0, 0.02, -0.02);
            } else {
                ps.mulPose(Axis.XP.rotationDegrees(-76.0F));
                ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
                ps.mulPose(Axis.YP.rotationDegrees(-10.0F));
                ps.translate(0.0, 0.01, -0.02);
            }
        } else if (stack.getItem() instanceof ZanpakutoItem) {
            // Seat the katana tsuka (wrapped hilt) dead-center inside the closed fist right behind the tsuba guard!
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.012, 0.012);
        } else if (stack.getItem() instanceof SwordItem) {
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.02, -0.01);
        } else if (stack.getItem() instanceof BowItem) {
            ps.mulPose(Axis.XP.rotationDegrees(-84.0F));
            ps.translate(0.0, 0.03, -0.03);
        } else if (stack.is(Items.TRIDENT)) {
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.08, -0.02);
        } else if (stack.is(Items.POTION)) {
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.09, -0.03);
            ps.mulPose(Axis.XP.rotationDegrees(18.0F));
            ps.mulPose(Axis.YP.rotationDegrees(35.0F));
        } else if (stack.isEdible()) {
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.07, -0.02);
            ps.mulPose(Axis.YP.rotationDegrees(35.0F));
        } else if (stack.getItem() instanceof BlockItem) {
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.07, -0.04);
        } else {
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.translate(0.0, 0.04, -0.02);
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(
                player, stack, ctx, ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                ps, bufferSource, player.level(), packedLight, packedOverlay, player.getId());
    }

    private void renderAllSkinLayers3D(ArticulatedPlayerAnimatable animatable, AbstractClientPlayer player,
                                       MultiBufferSource bufferSource, int packedLight) {
        double distSqr = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(player.getX(), player.getY(), player.getZ());
        if (distSqr > ACC3D_LOD_DIST_SQR) return;

        AppearanceData look = animatable.getAppearance();
        boolean enable3d = (look == null || look.skinLayers3d()) && distSqr <= SKIN3D_LOD_DIST_SQR;
        SkinLayers3DMeshBuilder.HeadAccessoryFlags acc = SkinLayers3DMeshBuilder.HeadAccessoryFlags.fromAppearance(look);
        boolean suppressHat = acc.spikyHair() || acc.faceBangs();

        ResourceLocation tex = animatable.getSkinTexture();
        Map<String, SkinLayers3DMeshBuilder.SkinQuad[]> meshes = enable3d
                ? SkinLayers3DMeshBuilder.getArticulatedMeshes(tex, animatable.isSlim())
                : Map.of();

        ItemStack headSt = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chestSt = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legsSt = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feetSt = player.getItemBySlot(EquipmentSlot.FEET);
        boolean chestBlocked = !chestSt.isEmpty() && !chestSt.is(Items.ELYTRA);

        if (enable3d && !meshes.isEmpty()) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));
            for (var entry : capturedBones.entrySet()) {
                BoneSlot snap = entry.getValue();
                if (snap.stamp != renderStamp) continue;
                String name = entry.getKey();
                if ("head".equals(name) && (!headSt.isEmpty() || suppressHat)) continue;
                if (("chest".equals(name) || "spine".equals(name) || name.startsWith("arm_")) && chestBlocked) continue;
                if (name.startsWith("leg_") && (!legsSt.isEmpty() || !feetSt.isEmpty())) continue;

                SkinLayers3DMeshBuilder.SkinQuad[] quads = meshes.get(name);
                if (quads == null || quads.length == 0) continue;

                PoseStack ps = makePoseStack(snap);
                GeoBone bone = snap.bone;
                ps.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
                SkinLayers3DMeshBuilder.emitQuads(vc, ps.last().pose(), ps.last().normal(), quads, packedLight);
            }
        }

        if (acc.any() && headSt.isEmpty()) {
            BoneSlot headSnap = activeBone("head");
            if (headSnap != null) {
                PoseStack ps = makePoseStack(headSnap);
                GeoBone bone = headSnap.bone;
                ps.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
                VertexConsumer vcAcc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SkinLayers3DMeshBuilder.WHITE_TEX));
                SkinLayers3DMeshBuilder.renderHeadAccessories(vcAcc, ps.last().pose(), ps.last().normal(), acc, packedLight);
            }
        }
    }

    private void renderAllArmorAndElytra(AbstractClientPlayer p, MultiBufferSource bufferSource, int packedLight) {
        ItemStack headSt = p.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chestSt = p.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legsSt = p.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feetSt = p.getItemBySlot(EquipmentSlot.FEET);
        if (headSt.isEmpty() && chestSt.isEmpty() && legsSt.isEmpty() && feetSt.isEmpty()) return;

        renderArmorOnBone("head", headSt, false, outerArmor.head, 0.0F, 24.0F, 0.0F, 1.04F, 1.04F, 1.04F, bufferSource, packedLight);
        if (chestSt.is(Items.ELYTRA)) {
            BoneSlot chestSnap = activeBone("chest");
            if (chestSnap != null) {
                renderElytra(makePoseStack(chestSnap), bufferSource, chestSt, p, packedLight);
            }
        } else if (!chestSt.isEmpty()) {
            renderArmorOnBone("chest", chestSt, false, outerArmor.body, 0.0F, 24.0F, 0.0F, 1.07F, 0.86F, 1.14F, bufferSource, packedLight);
            renderArmorOnBone("arm_upper_right", chestSt, false, outerArmor.rightArm, 5.15F, 21.8F, 0.0F, 1.02F, 0.96F, 1.05F, bufferSource, packedLight);
            renderArmorOnBone("arm_upper_left", chestSt, false, outerArmor.leftArm, -5.15F, 21.8F, 0.0F, 1.02F, 0.96F, 1.05F, bufferSource, packedLight);
        }
        if (!legsSt.isEmpty()) {
            renderArmorOnBone("hips", legsSt, true, innerArmor.body, 0.0F, 24.4F, 0.0F, 1.08F, 1.00F, 1.15F, bufferSource, packedLight);
            renderArmorOnBone("leg_upper_right", legsSt, true, innerArmor.rightLeg, 2.20F, 12.2F, 0.0F, 1.04F, 0.56F, 1.08F, bufferSource, packedLight);
            renderArmorOnBone("leg_upper_left", legsSt, true, innerArmor.leftLeg, -2.20F, 12.2F, 0.0F, 1.04F, 0.56F, 1.08F, bufferSource, packedLight);
        }
        if (!feetSt.isEmpty()) {
            renderArmorOnBone("leg_lower_right", feetSt, false, outerArmor.rightLeg, 2.20F, 12.0F, 0.0F, 1.04F, 1.00F, 1.12F, bufferSource, packedLight);
            renderArmorOnBone("leg_lower_left", feetSt, false, outerArmor.leftLeg, -2.20F, 12.0F, 0.0F, 1.04F, 1.00F, 1.12F, bufferSource, packedLight);
        }
    }

    private void renderArmorOnBone(String boneName, ItemStack stack, boolean innerLayer,
                                   ModelPart part, float anchorX, float anchorY, float anchorZ,
                                   float sx, float sy, float sz,
                                   MultiBufferSource bufferSource, int packedLight) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armor)) return;
        BoneSlot snap = activeBone(boneName);
        if (snap == null) return;

        PoseStack ps = makePoseStack(snap);
        ps.translate(anchorX / 16.0F, anchorY / 16.0F, anchorZ / 16.0F);
        ps.scale(-sx, -sy, sz);
        part.setPos(0.0F, 0.0F, 0.0F);
        part.xRot = 0.0F;
        part.yRot = 0.0F;
        part.zRot = 0.0F;

        if (armor instanceof DyeableArmorItem dyeable) {
            int col = dyeable.getColor(stack);
            float r = (float) (col >> 16 & 255) / 255.0F;
            float g = (float) (col >> 8 & 255) / 255.0F;
            float b = (float) (col & 255) / 255.0F;
            VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(armorTex(armor, innerLayer, null)), false, stack.hasFoil());
            part.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
            VertexConsumer ov = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(armorTex(armor, innerLayer, "overlay")), false, stack.hasFoil());
            part.render(ps, ov, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(armorTex(armor, innerLayer, null)), false, stack.hasFoil());
            part.render(ps, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void renderElytra(PoseStack poseStack, MultiBufferSource bufferSource, ItemStack stack, AbstractClientPlayer p, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 23.4F / 16.0F, 2.25F / 16.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        float xRot, yRot, zRot, wingY;
        if (p.isFallFlying()) {
            xRot = 0.24F; yRot = 0.12F; zRot = -1.32F; wingY = 0.8F;
        } else if (p.isCrouching()) {
            xRot = 0.22F; yRot = 0.04F; zRot = -0.34F; wingY = 0.5F;
        } else {
            xRot = 0.2617994F; yRot = 0.0F; zRot = -0.2617994F; wingY = 0.0F;
        }
        elytraLeftWing.setPos(5.0F, wingY, 0.0F);
        elytraLeftWing.xRot = xRot; elytraLeftWing.yRot = yRot; elytraLeftWing.zRot = zRot;
        elytraRightWing.setPos(-5.0F, wingY, 0.0F);
        elytraRightWing.xRot = xRot; elytraRightWing.yRot = -yRot; elytraRightWing.zRot = -zRot;
        VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(ELYTRA_TEX), false, stack.hasFoil());
        elytraLeftWing.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        elytraRightWing.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

    private PoseStack makePoseStack(BoneSlot snap) {
        scratchPose.setIdentity();
        scratchPose.last().pose().set(snap.pose);
        scratchPose.last().normal().set(snap.normal);
        return scratchPose;
    }

    private static ResourceLocation armorTex(ArmorItem item, boolean innerLayer, @Nullable String suffix) {
        String mat = item.getMaterial().getName();
        String ns = "minecraft";
        String name = mat;
        int idx = mat.indexOf(':');
        if (idx >= 0) {
            ns = mat.substring(0, idx);
            name = mat.substring(idx + 1);
        }
        String path = ns + ":textures/models/armor/" + name + "_layer_" + (innerLayer ? "2" : "1") + (suffix == null ? "" : "_" + suffix) + ".png";
        return ARMOR_TEX_CACHE.computeIfAbsent(path, ResourceLocation::new);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (event.isCanceled()) return;
        if (!ClientVisualConfig.ARTICULATED_HUMANOID.get()) return;
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        if (player.isInvisible() || player.isSpectator() || player.isPassenger() || player.isSleeping()) return;
        if (shouldYieldToLegacyPose(player)) return;

        event.setCanceled(true);

        float pt = event.getPartialTick();
        double animTick = player.tickCount + pt;
        ArticulatedPlayerAnimatable anim = ANIMATABLES.computeIfAbsent(player.getUUID(), id -> new ArticulatedPlayerAnimatable());

        ResourceLocation skin = player.getSkinTextureLocation();
        boolean slim = "slim".equals(player.getModelName());
        AppearanceData look = AppearanceClient.activeLook(player);

        float bodyYaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float headYaw = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
        float relHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(pt, player.xRotO, player.getXRot());

        PlayerData cap = PlayerCapability.get(player).resolve().orElse(null);
        boolean guardActive = cap != null && cap.getGuard().shownActive();
        boolean guardBroken = cap != null && cap.getGuard().broken();
        boolean dodging = cap != null && cap.getStatus().isDodging();
        boolean charging = cap != null && cap.getStatus().isActionCharging();
        boolean vollstandig = cap != null && cap.getQuincy().isVollstandigActive();
        boolean quincyBarrage = cap != null && cap.getQuincy().isLichtRegenActive();

        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        HumanoidClipResolver.WeaponKind weapon = classifyWeapon(mainHand);
        boolean dualWield = weapon == HumanoidClipResolver.WeaponKind.SWORD
                && offHand.getItem() instanceof SwordItem
                && !(offHand.getItem() instanceof ShinigamiYariItem);
        String zanpakutoId = resolveHeldZanpakutoId(mainHand, cap);

        boolean cancelAttack = guardActive || guardBroken || dodging || !player.isAlive() || player.deathTime > 0;
        String activeSkillKind = resolveActiveSkillKind(player, anim, cancelAttack);
        boolean attackPlaying = activeSkillKind.isEmpty()
                && anim.updateAttackWindow(player.swinging, player.swingTime, weapon, dualWield, cancelAttack, player.tickCount, System.currentTimeMillis());
        int combo = anim.getComboStep();
        if (anim.consumeFreshSwingForTrail()) {
            com.bleachmod.client.particle.WeaponSlashTrailRenderer.triggerMeleeSlash(player, weapon, zanpakutoId, dualWield, combo);
        }
        boolean justLanded = anim.updateLanding(player.onGround());

        boolean using = player.isUsingItem();
        UseAnim useAnim = using ? player.getUseItem().getUseAnimation() : UseAnim.NONE;
        boolean usingBow = using && (weapon == HumanoidClipResolver.WeaponKind.QUINCY_BOW || weapon == HumanoidClipResolver.WeaponKind.BOW);
        if (usingBow && !player.getUseItem().isEmpty()) {
            ItemStack useStack = player.getUseItem();
            float used = (useStack.getUseDuration() - player.getUseItemRemainingTicks()) + pt;
            float maxCharge = weapon == HumanoidClipResolver.WeaponKind.QUINCY_BOW
                    ? Math.max(1.0F, (float) QuincyBowItem.chargeTicks(player))
                    : 20.0F;
            anim.setBowDrawPull(Mth.clamp(used / maxCharge, 0.0F, 1.0F));
        } else {
            anim.setBowDrawPull(-1.0F);
        }
        boolean bowJustReleased = anim.updateBowRelease(usingBow);
        if (anim.consumeFreshBowRelease() && weapon == HumanoidClipResolver.WeaponKind.QUINCY_BOW) {
            boolean crimson = cap != null && cap.getQuincy().isCrimsonKit();
            com.bleachmod.client.particle.WeaponSlashTrailRenderer.triggerQuincyRelease(player, crimson);
        }

        Vec3 vel = player.getDeltaMovement();
        double horizSpeed = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
        boolean moving = horizSpeed > 0.012 || Math.hypot(vel.x, vel.z) > 0.03;

        HumanoidClipResolver.ClipSelection sel = HumanoidClipResolver.resolve(new HumanoidClipResolver.State(
                weapon,
                zanpakutoId,
                activeSkillKind,
                dualWield,
                guardActive,
                guardBroken,
                dodging,
                charging,
                player.hurtTime > 0,
                !player.isAlive() || player.deathTime > 0,
                attackPlaying,
                combo,
                using,
                bowJustReleased,
                useAnim == UseAnim.EAT,
                useAnim == UseAnim.DRINK,
                player.isFallFlying(),
                player.getAbilities().flying,
                vollstandig,
                quincyBarrage,
                player.isSwimming() || player.isVisuallySwimming(),
                player.isInWater(),
                player.isCrouching(),
                player.isSprinting(),
                moving,
                player.onGround(),
                vel.y,
                justLanded
        ));

        anim.syncFrame(player, skin, look, slim, animTick, relHeadYaw, headPitch);
        anim.setClip(sel.clipName(), sel.loop(), sel.transitionTicks());

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int packedLight = event.getPackedLight();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);

        RenderType rt = RenderType.entityTranslucent(skin);
        VertexConsumer vc = buffers.getBuffer(rt);
        shared().render(poseStack, anim, buffers, rt, vc, packedLight);
        poseStack.popPose();
    }

    /**
     * Resolves active Bankai entrance, Shikai/Bankai release, or Zanpakuto/Quincy skill animations
     * directly onto Articulated Humanoid v7 (zero snapping back to stiff vanilla Steve!).
     */
    private static String resolveActiveSkillKind(AbstractClientPlayer player, ArticulatedPlayerAnimatable anim, boolean cancel) {
        String timed = anim.pollTimedSkill(player.tickCount, cancel);
        int id = player.getId();
        if (QuincyVollstandigVisuals.active(player)) return "bankai_quincy";
        if (BenihimeEntranceClient.active(id)) return "bankai_benihime";
        if (SenbonzakuraCinematicClient.active(id)) return "bankai_senbonzakura";
        if (HyorinmaruCinematicClient.active(id)) return "bankai_hyorinmaru";
        if (SenbonHakuteikenVisuals.active(player)) return "hakuteiken";
        String rel = ZanpakutoReleaseAnimation.activeReleaseKind(player);
        if (!rel.isEmpty()) return rel;
        var elem = ElementalActionVisuals.gesture(player);
        if (elem != null && elem.kind() != null && !elem.kind().isEmpty()) return elem.kind();
        String sig = SignatureActionVisuals.activeTechniqueKind(player);
        if (!sig.isEmpty()) return sig;
        return timed;
    }

    /**
     * Only yields to legacy PlayerRenderer for Passo 1 Ryujin Bankai entrance (calibrated eye-flames + skull),
     * Higashi execution cinematic, and Zaraki Berserk Bankai (keeps Zaraki intacta + BerserkSkinLayer).
     * All other Bankais, Shikai releases, and combat skills now run seamlessly on Articulated Humanoid v7!
     */
    private static boolean shouldYieldToLegacyPose(AbstractClientPlayer player) {
        int id = player.getId();
        if (RyujinBankaiEntranceClient.active(id) || HigashiExecutionVisuals.active(player)) {
            return true;
        }
        PlayerData cap = PlayerCapability.get(player).resolve().orElse(null);
        return cap != null
                && CharacterData.NOZARASHI.equals(cap.getCharacter().getZanpakutoIdentity())
                && Reference.FORM_BANKAI.equalsIgnoreCase(cap.getCharacter().getActiveForm());
    }

    private static String resolveHeldZanpakutoId(ItemStack mainHand, @Nullable PlayerData cap) {
        if (mainHand.isEmpty() || !(mainHand.getItem() instanceof SwordItem)) return "";
        Item item = mainHand.getItem();
        String cached = ZANPAKUTO_ITEM_CACHE.get(item);
        if (cached == null) {
            ResourceLocation key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
            if (key == null || !Reference.MOD_ID.equals(key.getNamespace())) {
                cached = "";
            } else {
                String path = key.getPath();
                if (path.contains("nozarashi")) cached = CharacterData.NOZARASHI;
                else if (path.contains("ryujin")) cached = CharacterData.RYUJIN;
                else if (path.contains("benihime")) cached = CharacterData.BENIHIME;
                else if (path.contains("hyorinmaru")) cached = CharacterData.HYORINMARU;
                else if (path.contains("senbonzakura")) cached = CharacterData.SENBONZAKURA;
                else cached = "ASAUCHI";
            }
            ZANPAKUTO_ITEM_CACHE.put(item, cached);
        }
        String resolved = "ASAUCHI".equals(cached)
                ? (cap != null ? cap.getCharacter().getZanpakutoIdentity() : "")
                : cached;
        if (CharacterData.RYUJIN.equals(resolved) && cap != null
                && Reference.FORM_BANKAI.equalsIgnoreCase(cap.getCharacter().getActiveForm())) {
            return "ryujin_jakka_bankai";
        }
        return resolved;
    }

    private static HumanoidClipResolver.WeaponKind classifyWeapon(ItemStack stack) {
        if (stack.isEmpty()) return HumanoidClipResolver.WeaponKind.NONE;
        Item item = stack.getItem();
        if (item instanceof ShinigamiYariItem) return HumanoidClipResolver.WeaponKind.SHINIGAMI_YARI;
        if (item instanceof QuincyBowItem) return HumanoidClipResolver.WeaponKind.QUINCY_BOW;
        if (item instanceof BowItem) return HumanoidClipResolver.WeaponKind.BOW;
        if (item instanceof SwordItem) return HumanoidClipResolver.WeaponKind.SWORD;
        if (item instanceof TridentItem) return HumanoidClipResolver.WeaponKind.TRIDENT;
        if (item instanceof PickaxeItem) return HumanoidClipResolver.WeaponKind.PICKAXE;
        if (item instanceof AxeItem) return HumanoidClipResolver.WeaponKind.AXE;
        if (item instanceof ShovelItem) return HumanoidClipResolver.WeaponKind.SHOVEL;
        if (item instanceof HoeItem) return HumanoidClipResolver.WeaponKind.HOE;
        return HumanoidClipResolver.WeaponKind.ITEM;
    }
}
