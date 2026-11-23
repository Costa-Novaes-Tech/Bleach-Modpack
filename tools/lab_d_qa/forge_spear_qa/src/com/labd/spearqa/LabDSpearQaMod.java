package com.labd.spearqa;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(LabDSpearQaMod.MOD_ID)
public final class LabDSpearQaMod {
    public static final String MOD_ID = "labdspearqa";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);

    public static final RegistryObject<EntityType<SpearDummyEntity>> SPEAR_DUMMY = ENTITIES.register(
            "spear_dummy",
            () -> EntityType.Builder.<SpearDummyEntity>of(SpearDummyEntity::new, MobCategory.MISC)
                    .sized(0.75f, 1.95f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("spear_dummy")
    );

    public static final RegistryObject<EntityType<HumanoidDummyEntity>> HUMANOID_DUMMY = ENTITIES.register(
            "humanoid_dummy",
            () -> EntityType.Builder.<HumanoidDummyEntity>of(HumanoidDummyEntity::new, MobCategory.MISC)
                    .sized(0.60f, 1.85f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("humanoid_dummy")
    );

    public LabDSpearQaMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        bus.addListener(this::onAttributes);
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(SPEAR_DUMMY.get(), SpearDummyEntity.createAttributes().build());
        event.put(HUMANOID_DUMMY.get(), HumanoidDummyEntity.createAttributes().build());
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientModInit {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(SPEAR_DUMMY.get(), SpearDummyRenderer::new);
            event.registerEntityRenderer(HUMANOID_DUMMY.get(), HumanoidDummyRenderer::new);
        }
    }
}
