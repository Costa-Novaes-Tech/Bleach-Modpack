package com.bleachmod;

import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.init.ModCreativeTabs;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class BleachCommon {

    private BleachCommon() {
    }

    public static void init(FMLJavaModLoadingContext context) {

        IEventBus modBus = context.getModEventBus();

        ModItems.ITEMS.register(modBus);
        com.bleachmod.init.ModParticles.TYPES.register(modBus);
        com.bleachmod.init.ModBlocks.BLOCKS.register(modBus);
        com.bleachmod.init.ModChunkGenerators.GENERATORS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        com.bleachmod.init.ModSounds.SOUND_EVENTS.register(modBus);

        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
                com.bleachmod.common.BleachServerConfig.SPEC, "bleachmod-server.toml");

        modBus.addListener(BleachCommon::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {

        event.enqueueWork(NetworkHandler::register);
        event.enqueueWork(com.bleachmod.common.HealthCeiling::raise);

        BleachMod.LOGGER.info("Bleach Common initialized");
    }
}
