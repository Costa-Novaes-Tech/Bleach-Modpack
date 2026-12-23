package com.bleachmod.gametest;

import com.bleachmod.common.ImpactService;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.ImpactS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.bettercombat.logic.PlayerAttackProperties;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.UUID;

/** RV-1: a blow is announced once, only when a basic attack really hurt, and announcing it changes nothing. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class ImpactGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, Item weapon, String identity, String form) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Impact")); var pos = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        p.setPos(pos.x, h.getLevel().getMaxBuildHeight() - 45, pos.z); p.setYRot(0); p.setXRot(0); p.setOnGround(true); p.setNoGravity(true); GameTestStage.around(h, p.position(), 24);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto(identity); d.getCharacter().unlockForm("shikai"); d.getCharacter().setMastery("zanpakuto", "shikai", 100); d.getCharacter().setActiveForm("zanpakuto", form);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon)); return p;
    }
    private static Zombie target(GameTestHelper h, FakePlayer p, double x, double z) {
        var t = EntityType.ZOMBIE.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setNoAi(true); t.setNoGravity(true); t.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        t.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500); t.setHealth(500); h.getLevel().addFreshEntity(t); return t;
    }

    @GameTest(template = "empty", batch = "impact_light")
    public static void swordHitIsAnnouncedOnceWithItsDirection(GameTestHelper h) {
        var p = player(h, ModItems.SENBONZAKURA.get(), CharacterData.SENBONZAKURA, "shikai"); var t = target(h, p, 0, 2); ImpactService.forget();
        try {
            ((PlayerAttackProperties) p).setComboCount(0); p.attack(t); var m = ImpactService.last();
            h.assertTrue(t.getHealth() < 500 && m != null && m.valid(), "A hit that hurt was not announced"); h.assertTrue(m.attacker() == p.getId() && m.target() == t.getId() && m.weight() == ImpactS2C.LIGHT, "Wrong blow announced"); h.assertTrue(m.direction().z > .99, "Wrong direction");
            float health = t.getHealth(); ImpactService.forget(); p.attack(t); h.assertTrue(t.getHealth() == health && ImpactService.last() == null, "A refused repeat was announced");
        } finally { ((PlayerAttackProperties) p).setComboCount(-1); t.discard(); } h.succeed();
    }
    @GameTest(template = "empty", batch = "impact_heavy")
    public static void nozarashiIsHeavyAndItsAreaHammerStaysSilent(GameTestHelper h) {
        var p = player(h, ModItems.NOZARASHI.get(), CharacterData.NOZARASHI, "shikai"); var t = target(h, p, 0, 2); var near = target(h, p, 1.2, 2.4); ImpactService.forget();
        try { p.attack(t); var m = ImpactService.last(); h.assertTrue(m != null && m.weight() == ImpactS2C.HEAVY && m.target() == t.getId(), "Nozarashi's own target must be the one announced"); } finally { t.discard(); near.discard(); } h.succeed();
    }
    @GameTest(template = "empty", batch = "impact_none")
    public static void blocksAndTechniquesAreNotBasicHits(GameTestHelper h) {
        var p = player(h, ModItems.SENBONZAKURA.get(), CharacterData.SENBONZAKURA, "shikai"); var t = target(h, p, 0, 2); ImpactService.forget();
        try {
            t.setInvulnerable(true); ((PlayerAttackProperties) p).setComboCount(0); p.attack(t); h.assertTrue(t.getHealth() == 500 && ImpactService.last() == null, "A blow without damage was announced"); ((PlayerAttackProperties) p).setComboCount(-1); t.setInvulnerable(false);
            MasteryPracticeService.hurt(p, t, p.damageSources().playerAttack(p), 4, 2); h.assertTrue(t.getHealth() < 500 && ImpactService.last() == null, "Technique damage was announced as a basic hit");
        } finally { t.discard(); } h.succeed();
    }
}
