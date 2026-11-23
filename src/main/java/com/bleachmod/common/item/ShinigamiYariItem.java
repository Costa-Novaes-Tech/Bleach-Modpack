package com.bleachmod.common.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Unique craftable Shinigami Yari polearm (Gate D weapon prototype).
 * Features extended entity reach (+1.25 blocks) and balanced polearm damage/speed.
 */
public class ShinigamiYariItem extends SwordItem {
    private static final UUID REACH_MODIFIER_UUID = UUID.fromString("9b3f6c2e-4a7d-4e91-8f2a-1d5c7e3b0944");
    private final Multimap<Attribute, AttributeModifier> spearAttributes;

    public ShinigamiYariItem() {
        super(Tiers.DIAMOND, 4, -2.55F, new Item.Properties().stacksTo(1).durability(1561).rarity(Rarity.RARE));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
        builder.put(
                ForgeMod.ENTITY_REACH.get(),
                new AttributeModifier(REACH_MODIFIER_UUID, "Shinigami Yari reach bonus", 1.25D, AttributeModifier.Operation.ADDITION)
        );
        this.spearAttributes = builder.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.spearAttributes : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleachmod.shinigami_yari").withStyle(ChatFormatting.GOLD));
    }
}
