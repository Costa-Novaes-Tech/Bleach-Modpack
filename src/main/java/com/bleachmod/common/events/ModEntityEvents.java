package com.bleachmod.common.events;

import com.bleachmod.Reference;
import com.bleachmod.entity.HollowBossEntity;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;

import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = Reference.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD
)
public class ModEntityEvents {

    @SubscribeEvent
    public static void registerAttributes(
            EntityAttributeCreationEvent event
    ) {
        event.put(ModEntities.PLUS_SOUL.get(), com.bleachmod.entity.order.PlusSoulEntity.createAttributes().build());
        event.put(ModEntities.ORDER_SHINIGAMI.get(), com.bleachmod.entity.order.OrderShinigamiEntity.createAttributes().build());
        event.put(ModEntities.ACIDWIRE.get(), com.bleachmod.entity.AcidwireEntity.createAttributes().build());
        event.put(ModEntities.STORY_SHRIEKER.get(), com.bleachmod.entity.StoryShriekerEntity.createAttributes().build());
        event.put(ModEntities.STORY_GRAND_FISHER.get(), com.bleachmod.entity.StoryGrandFisherEntity.createAttributes().build());
        event.put(ModEntities.GRAND_FISHER_LURE.get(), com.bleachmod.entity.GrandFisherLureEntity.createAttributes().build());
        event.put(ModEntities.STORY_MENOS.get(), com.bleachmod.entity.StoryMenosEntity.createAttributes().build());
        event.put(ModEntities.STORY_RENJI_KARAKURA.get(), com.bleachmod.entity.StoryRenjiEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_SENBONZAKURA.get(), com.bleachmod.entity.ZanpakutoSpiritEntity.createAttributes().build());
        event.put(ModEntities.SPIRIT_BENIHIME.get(), com.bleachmod.entity.ZanpakutoSpiritEntity.createAttributes().build());
        event.put(ModEntities.TRAINING_URURU.get(), com.bleachmod.entity.CampaignTrainingActor.createAttributes().build());
        event.put(ModEntities.TRAINING_URAHARA.get(), com.bleachmod.entity.CampaignTrainingActor.createAttributes().build());
        event.put(ModEntities.ICE_DRAGON.get(), net.minecraft.world.entity.monster.Monster.createMonsterAttributes().build());
        event.put(
                ModEntities.HOLLOW.get(),
                HollowEntity.createAttributes().build()
        );

        event.put(
                ModEntities.HOLLOW_BOSS.get(),
                HollowBossEntity.createAttributes().build()
        );

        ModEntities.questNpcs().values().forEach(type ->
                event.put(type.get(), QuestNpcEntity.createAttributes().build()));
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(
            SpawnPlacementRegisterEvent event
    ) {
        event.register(
                ModEntities.HOLLOW.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HollowEntity::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE
        );
    }
}
