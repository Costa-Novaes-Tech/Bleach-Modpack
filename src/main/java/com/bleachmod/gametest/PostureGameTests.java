package com.bleachmod.gametest;

import com.bleachmod.common.ZanpakutoCarry;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.c2s.PostureC2S;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.PostureService;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class PostureGameTests {
    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "PostureTest"));
        var d = data(p);
        d.initializeShinigami();
        d.getStatus().setHasCreatedCharacter(true);
        d.getCharacter().bindZanpakuto(CharacterData.RYUJIN);
        return p;
    }

    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    private static ItemStack sword() { return new ItemStack(ModItems.RYUJIN_JAKKA.get()); }

    private static List<ItemStack> snapshot(FakePlayer p) {
        var list = new ArrayList<ItemStack>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) list.add(p.getInventory().getItem(i).copy());
        return list;
    }

    private static boolean same(FakePlayer p, List<ItemStack> before) {
        for (int i = 0; i < before.size(); i++)
            if (!ItemStack.matches(before.get(i), p.getInventory().getItem(i))) return false;
        return true;
    }

    /** Full hotbar with the sword in slot 2, fists up. */
    private static FakePlayer raised(GameTestHelper h) {
        var p = player(h);
        for (int i = 0; i < 9; i++) p.getInventory().setItem(i, new ItemStack(Items.STICK, i + 1));
        p.getInventory().setItem(2, sword());
        h.assertTrue(PostureService.raiseFists(p), "Fists refused");
        return p;
    }

    @GameTest(template = "empty", batch = "posture")
    public static void postureFollowsTheHand(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        h.assertTrue(PostureService.of(p, d) == CombatPosture.NONE, "Empty hand had a posture");
        p.setItemInHand(InteractionHand.MAIN_HAND, sword());
        h.assertTrue(PostureService.of(p, d) == CombatPosture.ZANJUTSU, "Drawn sword is not Zanjutsu");
        h.assertTrue(PostureService.tick(p, d) && !PostureService.tick(p, d), "Change not reported once");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, sword());
        h.assertTrue(PostureService.of(p, d) == CombatPosture.NONE, "Off hand counted");
        d.initializeQuincy();
        d.getStatus().setHasCreatedCharacter(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_BOW.get()));
        h.assertTrue(PostureService.of(p, d) == CombatPosture.QUINCY, "Bow is not Quincy");
        h.assertTrue(!PostureService.raiseFists(p), "Quincy raised fists");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void fistsWithFullHotbarNeverMoveItems(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        for (int i = 0; i < 9; i++) p.getInventory().setItem(i, new ItemStack(Items.STICK, i + 1));
        p.getInventory().setItem(2, sword());
        var before = snapshot(p);
        h.assertTrue(PostureService.raiseFists(p) && p.getInventory().selected == 2, "Sword slot not selected");
        h.assertTrue(SheathedWeapon.is(p.getMainHandItem()) && PostureService.of(p, d) == CombatPosture.HAKUDA, "Not Hakuda");
        h.assertTrue(ZanpakutoCarry.state(p, d) == 1, "Sheathed sword shown as drawn");
        var unmarked = p.getMainHandItem().copy();
        SheathedWeapon.clear(unmarked);
        h.assertTrue(ItemStack.matches(unmarked, before.get(2)), "Mark changed more than itself");
        PostureService.lowerFists(p);
        h.assertTrue(same(p, before) && PostureService.of(p, d) == CombatPosture.ZANJUTSU, "Inventory changed");
        p.getInventory().setItem(2, new ItemStack(Items.STICK));
        h.assertTrue(!PostureService.raiseFists(p), "Full hotbar without sword accepted");
        p.getInventory().setItem(7, ItemStack.EMPTY);
        h.assertTrue(PostureService.raiseFists(p) && p.getInventory().selected == 7, "Empty slot not used");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void markClearsOnSwapLoginTossDeathDimensionAndContainer(GameTestHelper h) {
        var p = raised(h);
        p.getInventory().selected = 0;
        PostureService.tick(p, data(p));
        h.assertTrue(!data(p).getStatus().isFistsRaised() && !SheathedWeapon.is(p.getInventory().getItem(2)), "Swap");

        p = raised(h);
        PostureService.login(new PlayerEvent.PlayerLoggedInEvent(p)); // direct: a FakePlayer cannot take the full sync
        h.assertTrue(!SheathedWeapon.is(p.getInventory().getItem(2)), "Login");

        p = raised(h);
        var entity = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), 0, 0, 0, p.getMainHandItem().copy());
        MinecraftForge.EVENT_BUS.post(new ItemTossEvent(entity, p));
        h.assertTrue(!SheathedWeapon.is(entity.getItem()), "Toss");

        p = raised(h);
        net.minecraftforge.common.ForgeHooks.onLivingDeath(p, p.damageSources().generic());
        h.assertTrue(!SheathedWeapon.is(p.getInventory().getItem(2)), "Death");

        p = raised(h);
        PostureService.dimension(new PlayerEvent.PlayerChangedDimensionEvent(p, Level.OVERWORLD, Level.NETHER));
        h.assertTrue(!data(p).getStatus().isFistsRaised() && !SheathedWeapon.is(p.getInventory().getItem(2)), "Dimension");

        p = raised(h);
        MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Open(p, p.inventoryMenu));
        h.assertTrue(!SheathedWeapon.is(p.getInventory().getItem(2)), "Container");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void stuckMarkOpensCleanAndOldSaveOpensEqual(GameTestHelper h) {
        var p = player(h);
        p.getInventory().setItem(0, sword());
        p.getInventory().setItem(20, new ItemStack(Items.STICK));
        var old = snapshot(p);
        var saved = p.getInventory().save(new net.minecraft.nbt.ListTag());
        SheathedWeapon.mark(p.getInventory().getItem(0));
        SheathedWeapon.mark(p.getInventory().getItem(20));
        var stuck = p.getInventory().save(new net.minecraft.nbt.ListTag());
        for (var list : List.of(stuck, saved)) {
            p.getInventory().load(list);
            PostureService.login(new PlayerEvent.PlayerLoggedInEvent(p)); // direct: a FakePlayer cannot take the full sync
            h.assertTrue(same(p, old), "Save did not open as it was");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void sheathedWeaponDealsNoSwordStats(GameTestHelper h) {
        var stack = sword();
        h.assertTrue(stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE), "Sword without damage");
        SheathedWeapon.mark(stack);
        var modifiers = stack.getAttributeModifiers(EquipmentSlot.MAINHAND);
        h.assertTrue(!modifiers.containsKey(Attributes.ATTACK_DAMAGE) && !modifiers.containsKey(Attributes.ATTACK_SPEED), "Sheathed stats");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void sheathingDoesNotSealTheForm(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        d.getCharacter().setActiveForm("zanpakuto", "shikai");
        p.setItemInHand(InteractionHand.MAIN_HAND, sword());
        PostureService.raiseFists(p);
        PostureService.tick(p, d);
        p.getInventory().selected = 4;
        PostureService.tick(p, d);
        h.assertTrue("shikai".equals(d.getCharacter().getActiveForm()), "Sheathing sealed the form");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void unknownValuesAreLenientAndPacketRoundTrips(GameTestHelper h) {
        h.assertTrue(CombatPosture.byId(99) == CombatPosture.NONE && CombatPosture.byId(-1) == CombatPosture.NONE, "Posture id");
        for (var posture : CombatPosture.values()) h.assertTrue(CombatPosture.byId(posture.id()) == posture, "Round trip");
        var character = new CharacterData();
        character.setCarryState(4);
        h.assertTrue(character.getCarryState() == 0, "Unknown carry state kept");
        for (var action : PostureC2S.Action.values()) {
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            PostureC2S.encode(new PostureC2S(action), buffer);
            h.assertTrue(PostureC2S.decode(buffer).action() == action, "Packet action");
        }
        h.succeed();
    }

    /** Appearance packets have no schema version and used to run the old-save migrations on the client. */
    @GameTest(template = "empty", batch = "posture")
    public static void partialSyncNeverGrantsTechniques(GameTestHelper h) {
        var server = new com.bleachmod.common.data.PlayerData();
        server.initializeShinigami();
        server.getStatus().setHasCreatedCharacter(true);
        server.getCharacter().bindZanpakuto("hyorinmaru");
        server.getCharacter().unlockForm("shikai");
        server.getCharacter().purchaseForm("shikai");
        server.getCharacter().setMastery("zanpakuto", "shikai", 45);
        server.getCharacter().purchaseTechnique("shikai", 1);
        var client = new com.bleachmod.common.data.PlayerData();
        client.load(server.save());
        var packet = new net.minecraft.nbt.CompoundTag();
        packet.put("character", server.getCharacter().saveAppearance());
        packet.putBoolean(com.bleachmod.common.data.PlayerData.PARTIAL_SYNC, true);
        client.load(packet);
        var character = client.getCharacter();
        h.assertTrue(character.isTechniquePurchased("shikai", 1), "Purchase lost");
        h.assertTrue(!character.isTechniquePurchased("shikai", 2) && !character.isTechniqueDiscovered("shikai", 4),
                "Appearance packet granted techniques");
        h.succeed();
    }
}
