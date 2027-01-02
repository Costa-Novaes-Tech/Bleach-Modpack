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
    @GameTest(template = "empty", batch = "impact_hammer")
    public static void hammerBloodWaitsForTheBladeButDamageDoesNot(GameTestHelper h) {
        var p = player(h, ModItems.NOZARASHI.get(), CharacterData.NOZARASHI, "shikai"); var t = target(h, p, 0, 2);
        var ground = net.minecraft.core.BlockPos.containing(t.position()).below(); h.getLevel().setBlockAndUpdate(ground, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
        p.attack(t); h.assertTrue(!h.getLevel().getBlockState(ground).isAir(), "The crater came before the blade"); h.assertTrue(t.getHealth() < 500 && NozarashiTechniqueService.fallingHammers(p) == 1, "The damage must land at once and the blast must wait");
        NozarashiTechniqueService.tick(p, data(p)); h.assertTrue(NozarashiTechniqueService.fallingHammers(p) == 1, "The blast came before the blade");
        h.runAfterDelay(NozarashiTechniqueService.HAMMER_FALL, () -> { NozarashiTechniqueService.tick(p, data(p)); boolean landed = NozarashiTechniqueService.fallingHammers(p) == 0, open = h.getLevel().getBlockState(ground).isAir(); t.discard(); h.getLevel().setBlockAndUpdate(ground, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); h.assertTrue(landed, "The blast never came"); h.assertTrue(open, "The crater never opened"); h.succeed(); });
    }
    /** Particles each heavy blow asked for while it still had explosions. One emitter spawned forty-eight more on the client. */
    @GameTest(template = "empty", batch = "impact_heavy_cost")
    public static void heavyBlowsCostNoMoreThanWithExplosions(GameTestHelper h) {
        var p = player(h, ModItems.NOZARASHI.get(), CharacterData.NOZARASHI, "shikai"); Vec3 at = p.position(), ahead = new Vec3(0, 0, 1);
        float[] strength = {1.2F, 1.4F, 1.5F, 1.8F, 2.2F, 2.5F}; int[] before = {43, 47, 50, 56, 66, 72}; for (int i = 0; i < strength.length; i++) { int now = com.bleachmod.common.visual.BerserkVisuals.impact(p, at, strength[i]); h.assertTrue(now > 0 && now <= before[i], "Impact " + strength[i] + ": " + now + " instead of " + before[i]); }
        int crescent = com.bleachmod.common.visual.BerserkVisuals.crescent(p, ahead, 8, 8, true), shikai = com.bleachmod.common.visual.BerserkVisuals.fissure(p, at, ahead, 12, false), bankai = com.bleachmod.common.visual.BerserkVisuals.fissure(p, at, ahead, 12, true), pillar = com.bleachmod.common.visual.BerserkVisuals.pillar(p, ahead, 4);
        h.assertTrue(crescent > 0 && crescent <= 454, "Crescent: " + crescent); h.assertTrue(shikai > 0 && shikai <= 244, "Fissure: " + shikai); h.assertTrue(bankai > 0 && bankai <= 344, "Bankai fissure: " + bankai); h.assertTrue(pillar > 0 && pillar <= 581 + 48, "Pillar: " + pillar); h.succeed();
    }
    @GameTest(template = "empty", batch = "impact_own_particles")
    public static void ownParticlesKeepTheirOptions(GameTestHelper h) {
        for (var particle : new net.minecraft.core.particles.ParticleOptions[]{com.bleachmod.common.visual.BerserkVisuals.BLOOD_LARGE, com.bleachmod.common.visual.BerserkVisuals.EMBER, net.minecraft.core.particles.ParticleTypes.FLAME}) {
            var b = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); var sent = new com.bleachmod.common.network.s2c.OwnParticlesS2C(particle, 1, 2, 3, 7, .1F, .2F, .3F, .4F); com.bleachmod.common.network.s2c.OwnParticlesS2C.encode(sent, b); var got = com.bleachmod.common.network.s2c.OwnParticlesS2C.decode(b);
            h.assertTrue(got.valid() && got.count() == 7 && got.x() == 1 && got.speed() == .4F && got.particle().writeToString().equals(particle.writeToString()) && b.readableBytes() == 0, "Changed on the way: " + particle.writeToString());
        }
        h.assertTrue(!new com.bleachmod.common.network.s2c.OwnParticlesS2C(net.minecraft.core.particles.ParticleTypes.FLAME, Double.NaN, 0, 0, 1, 0, 0, 0, 0).valid(), "Accepted a place that is not a number"); h.succeed();
    }
}
