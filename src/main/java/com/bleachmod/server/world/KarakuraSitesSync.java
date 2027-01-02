package com.bleachmod.server.world;

import com.bleachmod.Reference;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.KarakuraSitesS2C;
import com.bleachmod.common.world.KarakuraSites;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sends the story sites to clients on login, on dimension change and whenever a site is registered. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class KarakuraSitesSync {
    private KarakuraSitesSync() {}

    public static void send(ServerPlayer player) {
        KarakuraSites sites = KarakuraSites.get(player.server);
        NetworkHandler.sendToPlayer(new KarakuraSitesS2C(sites.anchor(), sites.anchorDimension().location(), sites.snapshot()), player);
    }

    public static void broadcast(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) send(player);
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) send(player);
    }
}
