package com.bleachmod.client.input;

import com.bleachmod.Reference;
import com.bleachmod.common.posture.PostureKeys;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.util.List;

/** Carries custom technique_slot bindings to combat_slot before the game rewrites options.txt. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class KeyMigration {
    private static boolean read, savePending, hintPending;

    private KeyMigration() { }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        if (read) return;
        read = true;
        try {
            var file = FMLPaths.GAMEDIR.get().resolve("options.txt");
            if (!Files.isRegularFile(file)) return;
            apply(PostureKeys.migrate(Files.readAllLines(file)));
        } catch (Exception e) {
            LogUtils.getLogger().warn("Could not migrate technique keys", e);
        }
    }

    private static void apply(PostureKeys.Migration migration) {
        KeyMapping[] slots = ModKeybinds.combatSlots();
        for (var moved : migration.moved()) {
            try {
                slots[moved.slot() - 1].setKeyModifierAndCode(KeyModifier.valueFromString(moved.modifier()),
                        InputConstants.getKey(moved.key()));
            } catch (IllegalArgumentException e) {
                LogUtils.getLogger().warn("Unknown old technique key {}", moved.key());
            }
        }
        savePending = migration.hadOld();
        hintPending = migration.showHint();
    }

    /** Called every client tick in a world. */
    static void tick(Minecraft mc) {
        if (savePending) {
            savePending = false;
            KeyMapping.resetMapping();
            mc.options.save();
        }
        if (hintPending && mc.screen == null) {
            hintPending = false;
            var slots = ModKeybinds.combatSlots();
            mc.player.displayClientMessage(Component.translatable("message.bleachmod.posture.keys_moved",
                    slots[0].getTranslatedKeyMessage(), slots[3].getTranslatedKeyMessage()), false);
        }
    }
}
