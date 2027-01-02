package com.bleachmod.common.quest;

import com.bleachmod.BleachMod;
import com.bleachmod.Reference;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.RegistryReload;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.SyncHelper;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Adds generated entries to the save's {@code campaign_sites.json} without touching what an administrator authored.
 * An entry is only written when its activity key is absent; a malformed file is left alone.
 */
public final class CampaignSitesFile {
    private CampaignSitesFile() {}

    public static Path path(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve(Reference.MOD_ID).resolve("campaign_sites.json");
    }

    /**
     * Writes {@code key → entry} when the key is missing, then reloads the registries and syncs every player.
     * Returns true when the file now holds the key (written now or already present).
     */
    public static boolean ensureEntry(MinecraftServer server, String key, JsonObject entry) {
        Path file = path(server);
        try {
            JsonObject root = new JsonObject();
            if (Files.exists(file)) {
                try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    root = JsonParser.parseReader(reader).getAsJsonObject();
                }
            }
            if (root.has(key)) return true;
            root.add(key, entry);
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling("campaign_sites.json.tmp");
            Files.writeString(temporary, new GsonBuilder().setPrettyPrinting().create().toJson(root), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException invalid) {
            BleachMod.LOGGER.warn("campaign_sites.json was not updated with {}: {}", key, invalid.getMessage());
            return false;
        }
        reloadAndSync(server);
        return true;
    }

    /** Same reload path as {@code /bleachreload quests}. */
    public static void reloadAndSync(MinecraftServer server) {
        try {
            RegistryReload.reload(server);
        } catch (IOException | RuntimeException invalid) {
            BleachMod.LOGGER.error("Registry reload after a campaign site update failed", invalid);
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerCapability.get(player).ifPresent(data -> ProgressionService.sync(player, data));
            SyncHelper.questRegistry(player);
        }
    }
}
