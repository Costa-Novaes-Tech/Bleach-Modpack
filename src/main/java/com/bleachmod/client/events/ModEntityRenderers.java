package com.bleachmod.client.events;

import com.bleachmod.Reference;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.entity.CampaignTrainingActor;
import com.bleachmod.registry.ModEntities;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.bleachmod.client.model.HollowBossRenderer;
import com.bleachmod.entity.HollowBossEntity;

@Mod.EventBusSubscriber(
        modid = Reference.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public class ModEntityRenderers {

    @SubscribeEvent
    public static void registerRenderers(
            EntityRenderersEvent.RegisterRenderers event
    ) {
        event.registerEntityRenderer(ModEntities.PLUS_SOUL.get(), com.bleachmod.client.order.PlusSoulRenderer::new);
        event.registerEntityRenderer(ModEntities.ORDER_SHINIGAMI.get(), ctx -> new com.bleachmod.client.order.OrderActorRenderer(ctx, "order_shinigami"));
        event.registerEntityRenderer(ModEntities.QUINCY_ARROW.get(), com.bleachmod.client.quincy.QuincyArrowRenderer::new);
        event.registerEntityRenderer(ModEntities.SEELE_SCHNEIDER_PROJECTILE.get(), com.bleachmod.client.quincy.SeeleSchneiderRenderer::new);
        event.registerEntityRenderer(ModEntities.SPRENGER_NODE.get(), com.bleachmod.client.quincy.SprengerNodeRenderer::new);
        event.registerEntityRenderer(ModEntities.ACIDWIRE.get(), com.bleachmod.client.model.AcidwireRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_SHRIEKER.get(), com.bleachmod.client.model.StoryShriekerRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_GRAND_FISHER.get(), com.bleachmod.client.model.StoryGrandFisherRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAND_FISHER_LURE.get(), com.bleachmod.client.model.GrandFisherLureRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_MENOS.get(), com.bleachmod.client.model.StoryMenosRenderer::new);
        event.registerEntityRenderer(ModEntities.STORY_RENJI_KARAKURA.get(), com.bleachmod.client.model.StoryRenjiRenderer::new);
        com.bleachmod.client.spirit.ZanpakutoSpiritRenderer.register(event);
        event.registerEntityRenderer(ModEntities.TRAINING_URURU.get(), TrainingActorRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAINING_URAHARA.get(), TrainingActorRenderer::new);
        event.registerEntityRenderer(ModEntities.ICE_DRAGON.get(), com.bleachmod.client.model.IceDragonRenderer::new);
        event.registerEntityRenderer(
                ModEntities.HOLLOW.get(),
                com.bleachmod.client.model.HollowRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.HOLLOW_BOSS.get(),
                HollowBossRenderer::new
        );

        ModEntities.questNpcs().values().forEach(type ->
                event.registerEntityRenderer(type.get(), QuestNpcRenderer::new)
        );
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(
            EntityRenderersEvent.RegisterLayerDefinitions event
    ) {
        com.bleachmod.client.spirit.ZanpakutoSpiritRenderer.register(event);
        event.registerLayerDefinition(com.bleachmod.client.model.IceArmorLayer.LAYER, com.bleachmod.client.model.IceArmorLayer::createLayer);
        event.registerLayerDefinition(com.bleachmod.client.model.ZanpakutoSheathLayer.LAYER, com.bleachmod.client.model.ZanpakutoSheathLayer::createLayer);
    }

    @SubscribeEvent public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        net.minecraft.client.renderer.entity.LivingEntityRenderer<net.minecraft.world.entity.monster.AbstractSkeleton, net.minecraft.client.model.SkeletonModel<net.minecraft.world.entity.monster.AbstractSkeleton>> ashRenderer = event.getRenderer(net.minecraft.world.entity.EntityType.WITHER_SKELETON);
        if(ashRenderer!=null)ashRenderer.addLayer(new com.bleachmod.client.model.AshSoldierLayer(ashRenderer));
        for (String skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new com.bleachmod.client.model.IceArmorLayer(playerRenderer,
                    event.getEntityModels().bakeLayer(com.bleachmod.client.model.IceArmorLayer.LAYER)));
                playerRenderer.addLayer(new com.bleachmod.client.particle.HakuteikenLight.Anchor(playerRenderer));
                playerRenderer.addLayer(new com.bleachmod.client.kido.DaigurenBody.Anchor(playerRenderer));
                playerRenderer.addLayer(new com.bleachmod.client.berserk.BerserkSkinLayer(playerRenderer));
                playerRenderer.addLayer(new com.bleachmod.client.model.JinzenSeatLayer(playerRenderer));
                playerRenderer.addLayer(new com.bleachmod.client.model.EyepatchLayer(playerRenderer));
                playerRenderer.addLayer(new com.bleachmod.client.model.ZanpakutoSheathLayer(playerRenderer,
                    event.getEntityModels().bakeLayer(com.bleachmod.client.model.ZanpakutoSheathLayer.LAYER)));
            }
        }
    }
    public static class QuestNpcRenderer extends MobRenderer<QuestNpcEntity, PlayerModel<QuestNpcEntity>> {
        public QuestNpcRenderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(QuestNpcEntity entity) {
            if (java.util.Set.of("jidanbo", "ganju", "kukaku", "hanataro", "ururu", "kon", "tessai", "jinta").contains(entity.getNpcId()))
                return new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");
            return Reference.id("textures/entity/" + entity.getNpcId() + ".png");
        }
    }

    private static final class TrainingActorRenderer extends MobRenderer<CampaignTrainingActor, PlayerModel<CampaignTrainingActor>> {
        private TrainingActorRenderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        }

        @Override public ResourceLocation getTextureLocation(CampaignTrainingActor actor) {
            return actor.isUruru() ? new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png")
                    : Reference.id("textures/entity/urahara.png");
        }
    }
}
