package com.bleachmod.gametest;

import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.compat.BetterCombatCompat;
import com.bleachmod.common.data.*;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.PostureService;
import com.bleachmod.common.posture.SheathedWeapon;
import com.bleachmod.common.technique.TechniqueCost;
import com.bleachmod.common.technique.TechniqueRefusal.Reason;
import com.bleachmod.common.technique.TechniqueService;
import com.bleachmod.init.ModItems;
import com.bleachmod.server.events.CombatEvents;
import com.mojang.authlib.GameProfile;
import net.bettercombat.logic.PlayerAttackProperties;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class HakudaGameTests {
    private static final int ZANJUTSU = 20, HAKUDA = 5;

    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "HakudaTest"));
        var d = data(p);
        d.initializeShinigami();
        d.getStatus().setHasCreatedCharacter(true);
        d.getCharacter().bindZanpakuto(CharacterData.RYUJIN);
        d.getCharacter().setActiveForm("zanpakuto", "sealed");
        var ranks = new CompoundTag();
        ranks.putInt(AttributeData.ZANJUTSU, ZANJUTSU);
        ranks.putInt(AttributeData.HAKUDA, HAKUDA);
        d.getAttributes().load(ranks);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
        return p;
    }

    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    private static Zombie zombie(GameTestHelper h) { return EntityType.ZOMBIE.create(h.getLevel()); }

    private static float hit(GameTestHelper h, FakePlayer p) {
        var event = new LivingHurtEvent(zombie(h), p.damageSources().playerAttack(p), 10);
        CombatEvents.hurt(event);
        return event.getAmount();
    }

    private static boolean burns(GameTestHelper h, FakePlayer p) {
        var target = zombie(h);
        CombatEvents.damageApplied(new LivingDamageEvent(target, p.damageSources().playerAttack(p), 5));
        return target.getRemainingFireTicks() > 0;
    }

    @GameTest(template = "empty", batch = "posture")
    public static void punchScalesWithHakudaAndHasNoSwordEffects(GameTestHelper h) {
        var p = player(h);
        data(p).getStatus().setIgnitionActive(true);
        h.assertTrue(PostureService.raiseFists(p) && PostureService.of(p, data(p)) == CombatPosture.HAKUDA, "No Hakuda");
        h.assertTrue(SheathedWeapon.is(p.getMainHandItem()), "Sword not marked");
        h.assertTrue(hit(h, p) == CombatBalance.outgoingDamage(10, HAKUDA * CombatBalance.POINTS_PER_LEVEL, 1, 0), "Punch did not scale with Hakuda only");
        h.assertTrue(!burns(h, p), "Punch carried the Ignition");
        h.assertTrue(!TechniqueService.isRyujinJakkaEquipped(p), "Sheathed sword counted as equipped");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void drawnSwordAndPlainEmptyHandAreUnchanged(GameTestHelper h) {
        var p = player(h);
        data(p).getStatus().setIgnitionActive(true);
        float bonus = TechniqueService.ignitionDamageBonus(data(p));
        h.assertTrue(hit(h, p) == CombatBalance.outgoingDamage(10, ZANJUTSU * CombatBalance.POINTS_PER_LEVEL, 1, bonus), "Drawn sword changed");
        h.assertTrue(burns(h, p), "Drawn sword lost the Ignition");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(hit(h, p) == CombatBalance.outgoingDamage(10, HAKUDA * CombatBalance.POINTS_PER_LEVEL, 1, 0), "Empty hand changed");
        h.assertTrue(WeaponRegistry.getAttributes(ItemStack.EMPTY) == null, "Empty hand gained a combo");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void sheathedSwordLendsNoEnchantment(GameTestHelper h) {
        var stack = new ItemStack(ModItems.RYUJIN_JAKKA.get());
        var sharpness = net.minecraft.world.item.enchantment.Enchantments.SHARPNESS;
        stack.enchant(sharpness, 5);
        float drawn = net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(stack, net.minecraft.world.entity.MobType.UNDEFINED);
        SheathedWeapon.mark(stack);
        h.assertTrue(drawn > 0 && net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(stack,
                net.minecraft.world.entity.MobType.UNDEFINED) == 0 && stack.getEnchantmentLevel(sharpness) == 0, "Punch kept Sharpness");
        SheathedWeapon.clear(stack);
        h.assertTrue(stack.getEnchantmentLevel(sharpness) == 5, "Enchantment lost");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void sheathedStackUsesTheFistProfile(GameTestHelper h) {
        var stack = new ItemStack(ModItems.RYUJIN_JAKKA.get());
        var sword = WeaponRegistry.getAttributes(stack);
        h.assertTrue(sword != null && sword.attackRange() == 3, "Sword profile missing");
        SheathedWeapon.mark(stack);
        var fists = WeaponRegistry.getAttributes(stack);
        h.assertTrue(fists != null && fists.attackRange() == 2.5 && fists.attacks().length == 3, "Fist profile missing");
        h.assertTrue(fists.attacks()[0].animation().equals("bettercombat:one_handed_punch"), "Not a punch");
        var other = new ItemStack(ModItems.NOZARASHI.get());
        SheathedWeapon.mark(other);
        h.assertTrue(WeaponRegistry.getAttributes(other) != null, "Sheathed Nozarashi has no punch");
        SheathedWeapon.clear(stack);
        h.assertTrue(WeaponRegistry.getAttributes(stack).attackRange() == 3, "Sword profile not restored");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void punchFollowsReachAndStaminaRules(GameTestHelper h) {
        var p = player(h);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5));
        p.setPos(at.x, h.getLevel().getMaxBuildHeight() - 40, at.z);
        GameTestStage.around(h, p.position(), 24);
        h.assertTrue(PostureService.raiseFists(p), "Fists refused");
        h.assertTrue(BetterCombatCompat.reachLimit(p) == BetterCombatCompat.HAKUDA_REACH, "Punch kept sword reach");
        var far = zombie(h);
        far.setPos(p.position().add(0, 0, 6));
        h.getLevel().addFreshEntity(far);
        try {
            ((PlayerAttackProperties) p).setComboCount(0);
            h.assertTrue(BetterCombatCompat.insideSwing(p), "Punch has no server scope");
            float health = far.getHealth();
            p.attack(far);
            h.assertTrue(far.getHealth() == health && data(p).getResources().getStamina() == 100, "Remote punch accepted");
        } finally {
            ((PlayerAttackProperties) p).setComboCount(-1);
            far.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void cooldownAndEnergyHaveReasons(GameTestHelper h) {
        var resources = data(player(h)).getResources();
        resources.setCurrentReiatsu(5);
        var cooling = TechniqueCost.check(21, resources, 30).orElseThrow();
        h.assertTrue(cooling.reason() == Reason.COOLDOWN && cooling.value() == 2, "Cooldown seconds: " + cooling);
        var tired = TechniqueCost.check(0, resources, 30).orElseThrow();
        h.assertTrue(tired.reason() == Reason.ENERGY && tired.value() == 25, "Missing energy: " + tired);
        h.assertTrue(TechniqueCost.check(0, resources, 5).isEmpty(), "Refused an affordable technique");
        h.succeed();
    }
}
