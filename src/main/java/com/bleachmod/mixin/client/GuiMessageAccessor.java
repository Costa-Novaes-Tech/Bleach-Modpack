package com.bleachmod.mixin.client;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long the message above the hotbar stays, so our names never share its line. */
@Mixin(Gui.class)
public interface GuiMessageAccessor {
    @Accessor("overlayMessageTime") int bleachmod$overlayMessageTime();
}
