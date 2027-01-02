package com.bleachmod.mixin.qa;

import com.bleachmod.client.flow.FluxoSound;
import com.mojang.blaze3d.audio.Library;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.IntBuffer;

/**
 * Makes the game mix its sound into memory instead of the speakers, for the recordings of FluxoQaBootstrap.
 * Lives in bleachmod.qa.mixins.json, which only the recorder's run loads: the game people play never sees it.
 */
@Mixin(Library.class)
public abstract class SilentRecordingLibraryMixin {
    @Redirect(method = "tryOpenDevice", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/ALC10;alcOpenDevice(Ljava/lang/CharSequence;)J", remap = false))
    private static long bleachmod$openInMemory(CharSequence name) { return FluxoSound.open(); }

    @Redirect(method = "init", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/ALC10;alcCreateContext(JLjava/nio/IntBuffer;)J", remap = false))
    private long bleachmod$fixedFormat(long device, IntBuffer attributes) { return FluxoSound.context(device); }

    /** Resetting the device would drop the format asked for above. */
    @Inject(method = "setHrtf", at = @At("HEAD"), cancellable = true)
    private void bleachmod$keepFormat(boolean on, CallbackInfo ci) { ci.cancel(); }
}
