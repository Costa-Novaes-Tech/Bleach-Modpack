package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.init.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShinigamiYariGameTests {
    private ShinigamiYariGameTests() {}

    @GameTest(template = "empty")
    public static void registeredCraftableAndReachIsMainHandOnly(GameTestHelper helper) {
        var item = ModItems.SHINIGAMI_YARI.get();
        var modifiers = item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(ForgeMod.ENTITY_REACH.get());
        helper.assertTrue(modifiers.size() == 1 && Math.abs(modifiers.iterator().next().getAmount() - 1.25D) < 1e-9,
                "Shinigami Yari must grant exactly +1.25 entity reach in the main hand");
        helper.assertTrue(item.getDefaultAttributeModifiers(EquipmentSlot.OFFHAND)
                        .get(ForgeMod.ENTITY_REACH.get()).isEmpty(),
                "Shinigami Yari reach must not apply in the offhand");
        helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                        .byKey(new ResourceLocation(Reference.MOD_ID, "shinigami_yari")).isPresent(),
                "Shinigami Yari crafting recipe is missing");
        helper.succeed();
    }
}
