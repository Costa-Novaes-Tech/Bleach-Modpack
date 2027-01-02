package com.bleachmod.client.order.lure;

import com.bleachmod.Reference;
import com.bleachmod.common.order.item.HollowLureItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** In-world model of the lure; the inventory keeps the flat icon (see models/item/hollow_lure.json). */
public final class LureItemRenderer extends GeoItemRenderer<HollowLureItem> {
    public LureItemRenderer() {
        super(new GeoModel<HollowLureItem>() {
            @Override public ResourceLocation getModelResource(HollowLureItem item) { return Reference.id("geo/item/hollow_lure.geo.json"); }
            @Override public ResourceLocation getTextureResource(HollowLureItem item) { return Reference.id("textures/item/geo/hollow_lure.png"); }
            @Override public ResourceLocation getAnimationResource(HollowLureItem item) { return Reference.id("animations/item/hollow_lure.animation.json"); }
        });
    }
}
