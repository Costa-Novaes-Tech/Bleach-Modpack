package com.bleachmod.common.order.item;

import net.minecraft.world.item.Item;

/** Hollow lure. Use behavior is added by the lure slice. */
public class HollowLureItem extends Item {
    public HollowLureItem() {
        super(new Item.Properties().stacksTo(16));
    }
}
