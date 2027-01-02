package com.bleachmod.client.frost;

import com.bleachmod.Reference;
import com.mojang.blaze3d.vertex.PoseStack;
import com.bleachmod.client.kido.FrostArts;
import com.bleachmod.client.kido.FrostBlade;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.event.GeoRenderEvent;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.function.Consumer;

/**
 * A thin frost on the body of any creature, the model drawn again a little bigger with our texture: on who wears the frost coat of the sealed Hyorinmaru, and on who was shoved by it.
 * How much and where comes from {@link FrostArts#on}; here is only how it is drawn.
 */
public final class BodyFrost {
    private BodyFrost() { }

    /** The frost to draw on this creature now, or null. */
    private static FrostArts.Coat frost(LivingEntity entity, float partial) {
        return entity.isInvisible() ? null : FrostArts.on(entity.getId(), partial);
    }

    /** The arm of who wears it, seen from inside: white from the hand up, and less of the sleeve as the time goes. From where that arm was just drawn. */
    public static void arm(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, boolean sword, Consumer<VertexConsumer> draw) {
        float left = FrostArts.sleeve(player.getId(), Minecraft.getInstance().getFrameTime());
        if (left <= .02F || player.isInvisible()) return;
        boolean slim = "slim".equals(player.getModelName());
        draw.accept(new FrostShell(buffers.getBuffer(RenderType.entityCutoutNoCull(FrostTextures.get(slim ? FrostTextures.SLEEVE_SLIM : FrostTextures.SLEEVE_WIDE))), left));
    }

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Vanilla {
        @SuppressWarnings({"unchecked", "rawtypes"})
        @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins())
                if ((Object) event.getSkin(skin) instanceof LivingEntityRenderer renderer)
                    renderer.addLayer(new Layer(renderer, skin.equals("slim") ? FrostTextures.SLIM : FrostTextures.WIDE, null));
            for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES)
                if (type != EntityType.PLAYER && (Object) event.getEntityRenderer((EntityType) type) instanceof LivingEntityRenderer renderer) {
                    // A slime's own model is only its core: the frost goes on the jelly around it.
                    EntityModel outer = renderer.getModel() instanceof SlimeModel ? new SlimeModel<>(event.getEntityModels().bakeLayer(ModelLayers.SLIME_OUTER)) : null;
                    renderer.addLayer(new Layer(renderer, renderer.getModel() instanceof PlayerModel ? FrostTextures.WIDE : FrostTextures.ANY, outer));
                }
        }
    }

    private static final class Layer extends RenderLayer<LivingEntity, EntityModel<LivingEntity>> {
        private final int kind;
        private final EntityModel<LivingEntity> instead;

        Layer(RenderLayerParent<LivingEntity, EntityModel<LivingEntity>> parent, int kind, EntityModel<LivingEntity> instead) {
            super(parent);
            this.kind = kind;
            this.instead = instead;
        }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float swing, float swingAmount,
                float partial, float age, float yaw, float pitch) {
            var frost = frost(entity, partial);
            if (frost == null) return;
            long began = System.nanoTime();
            var type = RenderType.entityCutoutNoCull(FrostTextures.get(kind));
            var shell = new FrostShell(buffers.getBuffer(type), kind == FrostTextures.ANY, entity, partial, frost);
            // Most creatures leave the second layer of the head empty: frost on it would be a lid in the air.
            var hat = kind == FrostTextures.ANY && getParentModel() instanceof HumanoidModel<?> body ? body.hat : null;
            boolean worn = hat != null && hat.visible;
            if (worn) hat.visible = false;
            (instead != null ? instead : getParentModel()).renderToBuffer(pose, shell, light, LivingEntityRenderer.getOverlayCoords(entity, 0), 1, 1, 1, 1);
            if (worn) hat.visible = true;
            if (kind != FrostTextures.ANY && entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 18 * 18 && getParentModel() instanceof PlayerModel<?> body) bristles(pose, buffers, light, body, frost, kind == FrostTextures.SLIM);
            FrostArts.worn += System.nanoTime() - began;
        }
    }

    /** What changes the outline: short bristles on the shoulders. None on the hair: in a row along a square head they read as a crown. */
    private static void bristles(PoseStack pose, MultiBufferSource buffers, int light, PlayerModel<?> body, FrostArts.Coat coat, boolean slim) {
        for (int side = -1; side <= 1; side += 2) {
            float grown = Math.min(1, (side < 0 ? coat.sword() : coat.arm()) * 1.3F), out = slim ? 2 : 3;
            pose.pushPose(); (side < 0 ? body.rightArm : body.leftArm).translateAndRotate(pose);
            for (int z = -1; z <= 1; z += 2) FrostBlade.tuft(pose, buffers, light, side * -.9F, -2.3F, z * 1.7F, side * (out + .2F), -2.3F, z * 1.7F, side * .25F, -.97F, z * .15F, 1.05F, grown);
            FrostBlade.tuft(pose, buffers, light, side * (out + .3F), -2, 1.9F, side * (out + .3F), -2, -1.9F, side * .6F, -.8F, 0, .9F, grown);
            pose.popPose();
        }
    }

    /** GeckoLib creatures are not drawn by the renderer above: they get the same frost as one of their layers. */
    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
    public static final class Gecko {
        @SuppressWarnings({"unchecked", "rawtypes"})
        @SubscribeEvent public static void layers(GeoRenderEvent.Entity.CompileRenderLayers event) {
            event.addLayer(new GeoLayer((GeoRenderer) event.getRenderer()));
        }
    }

    private static final class GeoLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
        GeoLayer(GeoRenderer<T> renderer) {
            super(renderer);
        }

        @Override public void render(PoseStack pose, T animatable, BakedGeoModel model, RenderType own, MultiBufferSource buffers,
                com.mojang.blaze3d.vertex.VertexConsumer buffer, float partial, int light, int overlay) {
            if (!(animatable instanceof LivingEntity entity)) return;
            var frost = frost(entity, partial);
            if (frost == null) return;
            long began = System.nanoTime();
            var type = RenderType.entityCutoutNoCull(FrostTextures.get(FrostTextures.ANY));
            var shell = new FrostShell(buffers.getBuffer(type), true, entity, partial, frost);
            getRenderer().reRender(model, pose, buffers, animatable, type, shell, partial, light, overlay, 1, 1, 1, 1);
            FrostArts.worn += System.nanoTime() - began;
        }
    }
}
