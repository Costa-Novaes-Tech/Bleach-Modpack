package com.bleachmod.mixin.client;

import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** IF-10: half of the red Minecraft puts over who was hurt. It still warns, and the model keeps its shape. */
@Mixin(OverlayTexture.class)
public abstract class HurtOverlayMixin {
    /** ABGR; the alpha is how much of the model stays: 70% before, 85% now. Optional: another mod may change the same number, and a tint must not stop the game. */
    @ModifyConstant(method = "<init>", require = 0, constant = @Constant(intValue = 0xB20000FF))
    private int bleachmod$halfRed(int red) { return 0xD90000FF; }
}
