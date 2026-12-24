package com.bleachmod.client.model;

import com.bleachmod.Reference;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterNamedRenderTypesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** For item models made of light: {@code "render_type": "bleachmod:white_light"}. The color of the texture as it is, without the shade of the world or of the faces. Back faces are not drawn, so a box turned inside out is an outline. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WhiteLightType extends RenderType {
    private WhiteLightType() { super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
    private static final RenderType LIGHT = create("bleachmod_white_light", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER)
            .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false)).setTransparencyState(NO_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    @SubscribeEvent public static void register(RegisterNamedRenderTypesEvent e) { e.register("white_light", RenderType.solid(), LIGHT); }
}
