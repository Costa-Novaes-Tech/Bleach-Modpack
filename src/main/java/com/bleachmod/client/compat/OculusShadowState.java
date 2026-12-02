package com.bleachmod.client.compat;

import net.minecraftforge.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Zero-dependency, near-zero-overhead bridge to query Oculus / Iris shadow-pass state.
 * Allows micro-detail render layers (e.g. 0.45px 3D Skin Layers voxel extrusions) to skip
 * the shadow map pass where sub-pixel extrusions cast zero visible shadow difference.
 */
public final class OculusShadowState {
    private static boolean initialized = false;
    private static MethodHandle isShadowPassBound = null;

    private OculusShadowState() { }

    public static boolean isShadowPass() {
        if (!initialized) {
            init();
        }
        if (isShadowPassBound == null) return false;
        try {
            return (boolean) isShadowPassBound.invokeExact();
        } catch (Throwable t) {
            isShadowPassBound = null;
            return false;
        }
    }

    private static void init() {
        initialized = true;
        if (!ModList.get().isLoaded("oculus") && !ModList.get().isLoaded("iris")) return;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke();
            isShadowPassBound = lookup.findVirtual(api, "isRenderingShadowPass", MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (Throwable ignored) {
            isShadowPassBound = null;
        }
    }
}
