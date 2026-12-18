package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.technique.ReleaseAnimationService;
import com.bleachmod.common.technique.RyujinBankaiEntranceService;
import com.bleachmod.common.visual.RyujinBankaiCamera;
import com.bleachmod.common.visual.RyujinBankaiTimeline;
import com.bleachmod.common.visual.RyujinChoreography;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Server-authoritative contract and numerical validation for Ryūjin Jakka / Zanka no Tachi Bankai transformation.
 * Verifies the 60/40 gameplay contract, 320-tick presentation lifecycle, Reiatsu expenditure,
 * movement decoupling, pre- and post-commit cancellation semantics, and camera/timeline curves.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class RyujinBankaiGameTests {

    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "RyujinQA")) {
            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
                return isInvulnerable();
            }
        };
        net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.server.level.ServerPlayer.class, p, 0, "f_8921_");
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(pos.getX() + 0.5, h.getLevel().getMaxBuildHeight() - 110, pos.getZ() + 0.5);
        p.setYRot(0);
        p.setNoGravity(true);
        p.setOnGround(true);
        h.getLevel().getChunkAt(p.blockPosition());
        var d = data(p);
        d.initializeShinigami();
        d.getCharacter().bindZanpakuto("ryujin_jakka");
        d.getSkills().get("zanpakuto").setLevel(2);d.getCharacter().grantOwnedKit();
        for (String form : List.of("shikai", "bankai")) {
            d.getCharacter().unlockForm(form);
            d.getCharacter().setMastery("zanpakuto", form, 100);
        }
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
        return p;
    }

    private static void tickScene(FakePlayer p) {
        RyujinBankaiEntranceService.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
    }

    private static void clean(FakePlayer p) {
        ReleaseAnimationService.cancel(p);
        RyujinBankaiEntranceService.cancel(p);
    }

    @GameTest(template="empty",batch="ryujin_v17_protection",timeoutTicks=340)
    public static void extraCameraSecondDoesNotExtendActivationProtection(GameTestHelper h){
        var p=player(h);
        RyujinBankaiEntranceService.begin(p);
        h.assertTrue(RyujinBankaiEntranceService.snapshot(p).getInt("duration")==320,"Scene packet must advertise sixteen seconds");
        h.runAfterDelay(299,()->{
            h.assertTrue(RyujinBankaiEntranceService.protectionActive(p),"Existing protection ended early");
        });
        h.runAfterDelay(300,()->{
            h.assertTrue(!RyujinBankaiEntranceService.protectionActive(p),"Camera return must not add invulnerability");
            h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(),"Visual snapshot ended before the return");
        });
        h.runAfterDelay(320,()->{
            h.assertTrue(RyujinBankaiEntranceService.snapshot(p).isEmpty(),"Scene snapshot outlived tick 320");
            clean(p);
            h.assertTrue(!RyujinBankaiEntranceService.active(p),"Scene state leaked after cancellation");
            h.succeed();
        });
    }

    @GameTest(template="empty",batch="ryujin_scene_world_fire")
    public static void scenicReleaseAndAuraSuspendWorldFireThenResumeWithoutErasingExistingFlames(GameTestHelper h) {
        var p=player(h);
        var level=h.getLevel();
        var service=com.bleachmod.common.technique.SpiritFlameService.get(level);
        var fireRule=level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK);
        boolean previousRule=fireRule.get();
        try {
            fireRule.set(true,level.getServer());
            for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++) {
                var pos=p.blockPosition().offset(x,0,z);
                level.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                level.removeBlock(pos,false);
            }
            var existing=p.blockPosition().offset(6,0,6);
            var other=p.blockPosition().offset(-6,0,6);
            h.assertTrue(service.place(level,existing,p.getUUID()),"Existing owner flame fixture failed");
            h.assertTrue(service.place(level,other,UUID.randomUUID()),"Other owner's flame fixture failed");
            data(p).getCharacter().setActiveForm("zanpakuto","bankai");
            p.tickCount=80;
            RyujinBankaiEntranceService.begin(p);
            com.bleachmod.common.technique.RyujinReleaseEffects.release(new com.bleachmod.common.events.BleachEvents.FormChangeEvent(
                    p,"zanpakuto","shikai","zanpakuto","bankai"));
            for(int i=0;i<32;i++)com.bleachmod.common.technique.RyujinReleaseEffects.aura(
                    new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p));
            h.assertTrue(ownedSpiritFlames(level,p.getUUID())==1,"Scene created physical fire from release or aura");
            h.assertTrue(level.getBlockState(existing).is(com.bleachmod.init.ModBlocks.SPIRIT_FLAME.get())
                    && level.getBlockState(other).is(com.bleachmod.init.ModBlocks.SPIRIT_FLAME.get()),"Scene erased existing fire");
            RyujinBankaiEntranceService.cancel(p);
            for(int i=0;i<32;i++)com.bleachmod.common.technique.RyujinReleaseEffects.aura(
                    new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p));
            h.assertTrue(ownedSpiritFlames(level,p.getUUID())>1,"Passive world fire did not resume after scene cancellation");
            h.assertTrue(data(p).getCharacter().getActiveForm().equals("bankai"),"Cancelling presentation changed Bankai form");
        } finally {
            clean(p);
            fireRule.set(previousRule,level.getServer());
        }
        h.succeed();
    }
    private static int ownedSpiritFlames(net.minecraft.server.level.ServerLevel level,UUID owner) {
        int count=0;
        var saved=com.bleachmod.common.technique.SpiritFlameService.get(level).save(new net.minecraft.nbt.CompoundTag());
        for(var raw:saved.getList("flames",10))for(var entry:((net.minecraft.nbt.CompoundTag)raw).getList("owners",10))
            if(((net.minecraft.nbt.CompoundTag)entry).getUUID("id").equals(owner))count++;
        return count;
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_commit", timeoutTicks = 90)
    public static void presentationOutlivesReleaseWithoutChangingCommitOrChargingTwice(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);

        h.assertTrue(ReleaseAnimationService.snapshot(p).getInt("duration") == 60
                && RyujinBankaiEntranceService.snapshot(p).getInt("duration") == RyujinBankaiTimeline.DURATION,
                "Gameplay release (60 ticks) and presentation clocks conflated");

        h.onEachTick(() -> {
            tickScene(p);
            ReleaseAnimationService.tick(p);
        });

        // Tick 39: Still pre-commit, sealed, Reiatsu full (100)
        h.runAfterDelay(39, () -> h.assertTrue(d.getCharacter().getActiveForm().equals("sealed")
                && d.getResources().getCurrentReiatsu() == 100, "Bankai committed or charged before tick 40"));

        // Tick 40: Commit executes
        h.runAfterDelay(40, () -> {
            ReleaseAnimationService.tick(p);
            h.assertTrue(d.getCharacter().getActiveForm().equals("bankai")
                    && d.getResources().getCurrentReiatsu() == 88, "Tick-40 commit failed or incorrect Reiatsu cost");
        });

        // Tick 65: Gameplay lock ended (busy == false), but presentation is still active.
        h.runAfterDelay(65, () -> {
            try {
                h.assertTrue(!ReleaseAnimationService.busy(p), "Presentation prolonged gameplay busy state beyond tick 60");
                var snap = RyujinBankaiEntranceService.snapshot(p);
                h.assertTrue(!snap.isEmpty() && snap.getInt("duration") == RyujinBankaiTimeline.DURATION, "Entrance ended prematurely with short release");
                h.assertTrue(d.getResources().getCurrentReiatsu() == 88, "Presentation charged additional Reiatsu");
                h.assertTrue(d.getCharacter().getActiveForm().equals("bankai"), "Active form lost after gameplay release");
            } finally {
                clean(p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_walk", timeoutTicks = 90)
    public static void walkingAfterCommitPreservesBankaiFormAndPresentation(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        var anchor = p.position();
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);

        h.onEachTick(() -> {
            ReleaseAnimationService.tick(p);
            tickScene(p);
        });

        h.runAfterDelay(70, () -> {
            try {
                p.setPos(anchor.add(5, 0, 0));
                tickScene(p);
                var snap = RyujinBankaiEntranceService.snapshot(p);
                h.assertTrue(snap.getInt("duration") == RyujinBankaiTimeline.DURATION && snap.getInt("elapsed") >= 70, "Walking cancelled presentation");
                h.assertTrue(snap.getDouble("x") == anchor.x, "Walking moved scenic sun anchor point");
                h.assertTrue(d.getCharacter().getActiveForm().equals("bankai"), "Walking reverted Bankai form");
                h.assertTrue(d.getResources().getCurrentReiatsu() == 88, "Walking double charged Reiatsu");
            } finally {
                clean(p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_cleanup")
    public static void preCommitCancellationCleansPresentationAndPreservesSealedState(GameTestHelper h) {
        for (int scenario = 0; scenario < 5; scenario++) {
            var p = player(h);
            var d = data(p);
            try {
                ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);
                h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Entrance did not start in scenario " + scenario);
                switch (scenario) {
                    case 0 -> ReleaseAnimationService.cancel(p);
                    case 1 -> {
                        p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                        ReleaseAnimationService.tick(p);
                    }
                    case 2 -> p.setPos(p.position().add(600, 0, 0));
                    case 3 -> p.setServerLevel(p.getServer().getLevel(Level.NETHER));
                    case 4 -> {
                        p.setHealth(0);
                        ReleaseAnimationService.tick(p);
                    }
                }
                tickScene(p);
                h.assertTrue(RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Presentation leaked after invalidation scenario " + scenario);
                h.assertTrue(d.getResources().getCurrentReiatsu() == 100
                        && d.getCharacter().getActiveForm().equals("sealed"), "Gameplay state corrupted after scenario " + scenario);
            } finally {
                clean(p);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_damage", timeoutTicks = 85)
    public static void postCommitDamageBlockedDuringPresentationWithoutCancellingSceneOrRevertingBankai(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);

        h.onEachTick(() -> {
            ReleaseAnimationService.tick(p);
            tickScene(p);
        });

        // Advance past commit (tick 40) and release (tick 60) to tick 70
        h.runAfterDelay(70, () -> {
            try {
                h.assertTrue(d.getCharacter().getActiveForm().equals("bankai"), "Form not Bankai at tick 70");
                h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Presentation inactive at tick 70");
                h.assertTrue(com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Player not protected at tick 70");

                p.setHealth(20.0F);
                boolean dealt = p.hurt(p.damageSources().generic(), 5.0F);
                tickScene(p);

                h.assertTrue(!dealt, "Damage was not blocked during presentation");
                h.assertTrue(p.getHealth() == 20.0F, "Player took health damage during Bankai presentation");
                h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Presentation was cancelled by normal damage");
                h.assertTrue(d.getCharacter().getActiveForm().equals("bankai"), "Bankai was reverted by damage after commit");
            } finally {
                clean(p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_protection_types")
    public static void mobProjectileFireFallDamageBlockedDuringActivation(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);
        try {
            h.assertTrue(com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Not protected at tick 0");
            p.setHealth(20.0F);

            // 1. Mob attack
            boolean mobHit = p.hurt(p.damageSources().mobAttack(p), 6.0F);
            h.assertTrue(!mobHit && p.getHealth() == 20.0F, "Mob attack penetrated Bankai activation protection");

            // 2. Projectile (arrow)
            var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), p);
            boolean arrowHit = p.hurt(p.damageSources().arrow(arrow, p), 8.0F);
            h.assertTrue(!arrowHit && p.getHealth() == 20.0F, "Arrow projectile penetrated Bankai activation protection");

            // 3. Fire / in fire
            boolean fireHit = p.hurt(p.damageSources().inFire(), 4.0F);
            h.assertTrue(!fireHit && p.getHealth() == 20.0F, "Fire damage penetrated Bankai activation protection");

            // 4. Fall
            boolean fallHit = p.hurt(p.damageSources().fall(), 10.0F);
            h.assertTrue(!fallHit && p.getHealth() == 20.0F, "Fall damage penetrated Bankai activation protection");

            h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Scene cancelled by blocked hazards");
        } finally {
            clean(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_protection_totem")
    public static void totemOfUndyingNotConsumedDuringActivationDamage(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
        p.setHealth(2.0F);

        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);
        try {
            h.assertTrue(com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Player not protected during activation");

            // Hit with massive lethal damage
            boolean hit = p.hurt(p.damageSources().generic(), 100.0F);
            h.assertTrue(!hit, "Lethal damage was not blocked during Bankai activation");
            h.assertTrue(p.getHealth() == 2.0F, "Player health dropped despite activation protection");
            h.assertTrue(p.getItemBySlot(EquipmentSlot.OFFHAND).is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), "Totem of Undying was consumed");
            h.assertTrue(p.isAlive(), "Player died during Bankai activation");
        } finally {
            clean(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_protection_expiry", timeoutTicks = RyujinBankaiTimeline.DURATION+20)
    public static void damageImmediatelyAfterPresentationEndsIsAppliedNormally(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);

        h.onEachTick(() -> {
            ReleaseAnimationService.tick(p);
            tickScene(p);
        });

        h.runAfterDelay(RyujinBankaiTimeline.DURATION+2, () -> {
            try {
                h.assertTrue(!com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Protection persisted past presentation end");
                h.assertTrue(RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Presentation did not expire at its scheduled end");
                h.assertTrue(d.getCharacter().getActiveForm().equals("bankai"), "Active form lost after presentation");

                p.setHealth(20.0F);
                p.invulnerableTime = 0;
                boolean hit = p.hurt(p.damageSources().generic(), 5.0F);
                h.assertTrue(hit, "Damage after presentation expiry was erroneously blocked");
                h.assertTrue(p.getHealth() < 20.0F, "Player health was not reduced after protection expired");
            } finally {
                clean(p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_voluntary_exit", timeoutTicks = 85)
    public static void voluntaryCombatActionAfterTick60TerminatesPresentationAndProtection(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);

        h.onEachTick(() -> {
            ReleaseAnimationService.tick(p);
            tickScene(p);
        });

        h.runAfterDelay(70, () -> {
            try {
                h.assertTrue(com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Player not protected at tick 70");
                h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Scene not active at tick 70");

                // Player initiates dodge (voluntary combat action)
                d.getStatus().beginDodge(Vec3.ZERO, 0);
                tickScene(p);

                h.assertTrue(RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Voluntary dodge did not terminate scenic presentation");
                h.assertTrue(!com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Protection persisted after voluntary combat exit");

                // Subsequent damage is no longer blocked
                p.setHealth(20.0F);
                p.invulnerableTime = 0;
                boolean hit = p.hurt(p.damageSources().generic(), 4.0F);
                h.assertTrue(hit && p.getHealth() < 20.0F, "Player remained invulnerable in free combat after exiting scene");
            } finally {
                clean(p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_auto_damage")
    public static void automaticTransformationDamageDoesNotCancelPresentation(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);
        try {
            h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Entrance did not start");

            // Simulate automatic world damage caused by the player's transformation hitting a target
            var mob = new net.minecraft.world.entity.monster.Zombie(h.getLevel());
            mob.setPos(p.position().add(2, 0, 0));
            mob.hurt(p.damageSources().playerAttack(p), 4.0F);

            tickScene(p);
            h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Automatic damage caused by transformation cancelled presentation");
            h.assertTrue(com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Protection lost after automatic damage");
        } finally {
            clean(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_bypasses")
    public static void bypassesInvulnerabilityDamageTerminatesPresentation(GameTestHelper h) {
        var p = player(h);
        var d = data(p);
        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);
        try {
            h.assertTrue(!RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Entrance did not start");

            // Damage that bypasses invulnerability (e.g. /kill, void, genericKill)
            p.setHealth(10.0F);
            p.invulnerableTime = 0;
            boolean hit = p.hurt(p.damageSources().genericKill(), 100.0F);
            h.assertTrue(hit, "Bypasses invulnerability damage was blocked");
            h.assertTrue(!p.isAlive(), "Player survived genericKill");

            tickScene(p);
            h.assertTrue(RyujinBankaiEntranceService.snapshot(p).isEmpty(), "Scene leaked after administrative player death");
            h.assertTrue(!com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Protection persisted after death");
        } finally {
            clean(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_nbt_integrity")
    public static void noPersistentNbtFlagLeftAndExternalInvulnerabilityPreserved(GameTestHelper h) {
        var p = player(h);
        var d = data(p);

        // Verify player does not have any transient invulnerability flag saved to NBT
        var tagBefore = new net.minecraft.nbt.CompoundTag();
        p.addAdditionalSaveData(tagBefore);
        h.assertTrue(!tagBefore.contains("bleachmod_bankai_invulnerable"), "Leaked NBT flag before activation");

        ReleaseAnimationService.begin(p, d, "zanpakuto", "bankai", 12.0F);
        try {
            h.assertTrue(com.bleachmod.common.technique.BankaiActivationProtectionService.isProtected(p), "Protection not active");

            var tagDuring = new net.minecraft.nbt.CompoundTag();
            p.addAdditionalSaveData(tagDuring);
            h.assertTrue(!tagDuring.contains("bleachmod_bankai_invulnerable"), "Invulnerability persisted to NBT during activation");

            // External invulnerability flag (e.g. /god) is not overwritten or corrupted
            p.setInvulnerable(true);
            h.assertTrue(p.isInvulnerable(), "External invulnerability flag was corrupted");
            p.setInvulnerable(false);
        } finally {
            clean(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ryujin_bankai_curves")
    public static void timelineAndCameraCurvesComplyWithContract(GameTestHelper h) {
        // Phase progression
        h.assertTrue(RyujinBankaiTimeline.phase(0) == RyujinBankaiTimeline.Phase.GROWTH, "Phase 0 should be GROWTH");
        h.assertTrue(RyujinBankaiTimeline.phase(30) == RyujinBankaiTimeline.Phase.SUSTAINED_SUN, "Phase 30 should be SUSTAINED_SUN");
        h.assertTrue(RyujinBankaiTimeline.phase(49) == RyujinBankaiTimeline.Phase.ABSORPTION, "Phase 49 should be ABSORPTION after the bite");
        h.assertTrue(RyujinBankaiTimeline.phase(55) == RyujinBankaiTimeline.Phase.CARBONIZATION_HOLD, "Phase 55 should be CARBONIZATION_HOLD");
        h.assertTrue(RyujinBankaiTimeline.phase(80) == RyujinBankaiTimeline.Phase.NAME_PRONUNCIATION, "Phase 80 should be NAME_PRONUNCIATION");
        h.assertTrue(RyujinBankaiTimeline.phase(130) == RyujinBankaiTimeline.Phase.RETURN, "Phase 130 should be RETURN");

        // Sun radius curve
        h.assertTrue(RyujinBankaiTimeline.sunRadius(0) == 0.0, "Sun must be absent during preparation");
        h.assertTrue(RyujinBankaiTimeline.sunRadius(19) == 0.0, "Sun must wait for the completed Bankai voice");
        h.assertTrue(RyujinBankaiTimeline.sunRadius(25) > 0.0, "Sun should form from the flame burst");
        h.assertTrue(RyujinBankaiTimeline.sunRadius(30) > 8.0, "Sun radius at tick 30 must remain sustained");
        h.assertTrue(RyujinBankaiTimeline.sunRadius(52) == 0.0, "Sun radius at tick 52 must be 0 (fully absorbed)");
        h.assertTrue(RyujinBankaiTimeline.sunRadius(70) == 0.0, "Sun radius after tick 52 must remain 0");

        // Carbonization intensity
        h.assertTrue(RyujinBankaiTimeline.carbonization(0) == 0.0F, "Carbonization at tick 0 must be 0");
        h.assertTrue(RyujinBankaiTimeline.carbonization(30) == 0.0F, "Carbonization at tick 30 must be 0");
        h.assertTrue(RyujinBankaiTimeline.carbonization(54) == 1.0F, "Carbonization at tick 54 must reach 1.0");
        h.assertTrue(RyujinBankaiTimeline.carbonization(120) == 1.0F, "Carbonization must remain sustained until return");

        // Subtitle timing (cue 60, signal starts ~65, ends ~105)
        h.assertTrue(RyujinBankaiTimeline.nameSubtitleAlpha(60) == 0.0F, "Subtitle at tick 60 must be 0");
        h.assertTrue(RyujinBankaiTimeline.nameSubtitleAlpha(80) == 1.0F, "Subtitle at tick 80 must be fully visible");
        h.assertTrue(RyujinBankaiTimeline.nameSubtitleAlpha(108) == 0.0F, "Subtitle after tick 106 must be 0");

        // Camera shots
        Vec3 anchor = new Vec3(10, 64, 10);
        Vec3 forward = new Vec3(0, 0, 1);
        RyujinBankaiCamera.Frame frameWide = RyujinBankaiCamera.sample(anchor, forward, 30);
        h.assertTrue(frameWide.fov() == 66.0F, "Solar reveal must retain the approved frontal FOV");
        h.assertTrue(frameWide.eye().distanceTo(anchor) < 8.0 && frameWide.eye().y < anchor.y+3, "Solar reveal must keep the player large, below the former high panorama");
        RyujinBankaiCamera.Frame frameSpeech = RyujinBankaiCamera.sample(anchor, forward, 12);
        h.assertTrue(frameSpeech.fov() == 48.0F && frameSpeech.eye().distanceTo(anchor) < 5.5,
                "Bankai speech shot must frame the vertical sword and actor");

        RyujinBankaiCamera.Frame frameDetail = RyujinBankaiCamera.sample(anchor, forward, 68);
        h.assertTrue(frameDetail.fov() == 48.0F, "Detail shot FOV must be 48");
        h.assertTrue(frameDetail.eye().distanceTo(anchor) > 4.3 && frameDetail.eye().distanceTo(anchor) < 4.7, "Frontal detail must include face and sealed blade without an extreme close-up");

        RyujinBankaiCamera.Frame frameMed = RyujinBankaiCamera.sample(anchor, forward, 100);
        h.assertTrue(frameMed.fov() == 48.0F, "Sealed blade closeup must hold through the name voice");
        h.assertTrue(frameMed.eye().distanceTo(anchor) < 6.0 && frameMed.eye().distanceTo(anchor) > 4.0, "Medium shot distance must be ~4.8 blocks");

        // Left-handed mirroring
        RyujinBankaiCamera.Frame frameDetailLeft = RyujinBankaiCamera.sample(anchor, forward, 68, -1.0F);
        h.assertTrue(frameDetailLeft.fov() == 48.0F, "Left-handed detail FOV must be 48");
        h.assertTrue(frameDetailLeft.eye().distanceTo(anchor) > 4.3 && frameDetailLeft.eye().distanceTo(anchor) < 4.7, "Left-handed detail must retain the same frontal framing");

        // Return transition at tick 140
        Vec3 nativeEye=anchor.add(0,1.62,-4);
        Vec3 returned=RyujinBankaiCamera.returnEye(frameMed.eye(),anchor.add(0,1.62,0),nativeEye,forward,1,false);
        h.assertTrue(returned.distanceTo(nativeEye)<1e-9,"Return must reach actual perspective endpoint");

        // Yamamoto bankai entrance pose
        var pose0 = RyujinChoreography.bankaiEntrance(0, 1.0F);
        h.assertTrue(pose0.weight() == 0.0F, "Pose weight at tick 0 must be 0");

        var poseHold = RyujinChoreography.bankaiEntrance(80, 1.0F);
        h.assertTrue(poseHold.weight() > 0.9F, "Pose weight at tick 80 must be fully active");

        for(float sign:new float[]{-1,1}) {
            var outward=RyujinChoreography.bladeDirection(RyujinChoreography.bankaiEntrance(30,sign));
            h.assertTrue(outward.x*sign>.9 && outward.y<-.15 && outward.y>-.4,
                    "After the burst the blade points outwards and slightly down in either hand");
        }
        h.assertTrue(RyujinBankaiCamera.sample(anchor,forward,19).eye().equals(frameSpeech.eye()),
                "Hold close camera through the spoken Bankai before explosion");
        double low=2,high=0;
        for(int t=0;t<=140;t++)for(int i=0;i<32;i++) {
            double height=com.bleachmod.common.visual.RyujinBankaiPresentation.frontFlameHeight(t,i);
            h.assertTrue(height>=0 && height<=1.0,"Foreground flames must stay below waist height");
            if(t==16){low=Math.min(low,height);high=Math.max(high,height);}
        }
        h.assertTrue(high-low>.3,"Waist fire must vary rather than form a fixed wall");
        h.assertTrue(com.bleachmod.common.visual.RyujinBankaiPresentation.actorShadow(0)==0
                && com.bleachmod.common.visual.RyujinBankaiPresentation.actorShadow(60)==0,
                "Actor shading must clear after sealing");

        var poseEnd = RyujinChoreography.bankaiEntrance(140, 1.0F);
        h.assertTrue(poseEnd.weight() == 0.0F, "Pose weight at tick 140 must return to 0");

        h.succeed();
    }
    @GameTest(template="empty",batch="ryujin_frontal_presentation",timeoutTicks=20)
    public static void frontalPresentationTracksPoseAndReturnsWithoutCrossingActor(GameTestHelper h) {
        Vec3 origin=new Vec3(4,70,-8);
        for(float yaw:new float[]{0,73,180}) {
            Vec3 f=Vec3.directionFromRotation(0,yaw),right=new Vec3(-f.z,0,f.x);
            var invocation=RyujinBankaiCamera.sample(origin,f,12);
            var panorama=RyujinBankaiCamera.sample(origin,f,30);
            var sealed=RyujinBankaiCamera.sample(origin,f,68);
            h.assertTrue(invocation.eye().distanceTo(origin)<5.5,"Invocation must frame the raised katana close up");
            h.assertTrue(panorama.eye().distanceTo(origin)<8 && panorama.eye().y<origin.y+3,
                    "Solar reveal keeps the approved close frontal composition");
            h.assertTrue(sealed.eye().distanceTo(origin)<5.5,"Sealed blade must return to a close shot");
            Vec3 toSun=com.bleachmod.common.visual.RyujinBankaiPresentation.sunCenter(origin,f).subtract(panorama.eye());
            double centerAngle=Math.acos(net.minecraft.util.Mth.clamp(
                    panorama.focus().subtract(panorama.eye()).normalize().dot(toSun.normalize()),-1.0,1.0));
            // The cinema bars cover ten percent of the screen at each edge.
            double visibleHalfAngle=Math.atan(Math.tan(Math.toRadians(panorama.fov()/2.0))*.8);
            h.assertTrue(centerAngle<visibleHalfAngle,
                    "Solar core stays legible; the approved close frame may crop the corona");
            var prev=RyujinBankaiCamera.sample(origin,f,0);
            for(double age=.25;age<=140;age+=.25) {
                var frame=RyujinBankaiCamera.sample(origin,f,age);
                h.assertTrue(Math.abs(frame.eye().subtract(origin).dot(right))<1e-6,"Frontal camera drifted laterally");
                h.assertTrue(frame.eye().subtract(origin).dot(f)>3,"Camera crossed the caster before return");
                h.assertTrue(age==RyujinBankaiTimeline.ABSORPTION_START || (frame.eye().distanceTo(prev.eye())<.4 && frame.focus().distanceTo(prev.focus())<.4),"Discontinuous dolly boundary");
                prev=frame;
            }
            for(float sign:new float[]{-1,1}) {
                var blade=com.bleachmod.common.visual.RyujinBankaiPresentation.blade(origin,f,68,sign);
                h.assertTrue(blade.tip().subtract(blade.hand()).dot(right)*sign>.8,"Blade must point outwards in either hand");
                h.assertTrue(Math.abs(blade.tip().distanceTo(blade.hand())-1.35)<1e-6,"VFX blade anchor length changed");
            }
            Vec3 center=origin.add(0,1.62,0),start=RyujinBankaiCamera.sample(origin,f,112).eye();
            for(int mode=0;mode<3;mode++) {
                Vec3 target=mode==0?center:center.add(f.scale(mode==1?-4:4));
                h.assertTrue(RyujinBankaiCamera.returnEye(start,center,target,f,0,mode==2).equals(start),"Return changed initial eye");
                h.assertTrue(RyujinBankaiCamera.returnEye(start,center,target,f,1,mode==2).equals(target),"Return missed native eye");
                if(mode==1)for(double t=0;t<1;t+=.05)
                    h.assertTrue(RyujinBankaiCamera.returnEye(start,center,target,f,t,false).distanceTo(center)>3,"Rear return crossed actor");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty",batch="ryujin_long_story")
    public static void realClocksPreserveOrderedBeatsInBothPresentationModes(GameTestHelper h){
        for(int duration:new int[]{RyujinBankaiTimeline.DURATION,RyujinBankaiTimeline.COMPACT_DURATION}){
            double previous=-1;
            for(int tick=0;tick<=duration;tick++){
                double age=RyujinBankaiTimeline.storyAge(tick,duration);
                h.assertTrue(age>=previous && Double.isFinite(age),"Story clock reversed or became nonfinite");previous=age;
            }
            for(double beat:new double[]{0,4,12,30,52,60,112,138,140}){
                double actual=RyujinBankaiTimeline.realAge(beat,duration);
                h.assertTrue(Math.abs(RyujinBankaiTimeline.storyAge(actual,duration)-beat)<.0001,"Cue drift in presentation clock");
            }
            h.assertTrue(RyujinBankaiTimeline.storyAge(duration,duration)==140,"Presentation failed to settle");
            h.assertTrue(duration-RyujinBankaiTimeline.realAge(60,duration)>=50,"Name voice would be cut at the end");
        }
        h.assertTrue(RyujinBankaiTimeline.DURATION==320 && RyujinBankaiTimeline.COMPACT_DURATION==320,"Both preferences must share the revised sixteen-second score");
        double full=RyujinBankaiTimeline.realAge(RyujinBankaiTimeline.SUN_FULL,RyujinBankaiTimeline.DURATION);
        double absorb=RyujinBankaiTimeline.realAge(RyujinBankaiTimeline.ABSORPTION_START,RyujinBankaiTimeline.DURATION);
        h.assertTrue(absorb-full>=60,"Full sun must remain exposed for at least three seconds");
        h.succeed();
    }

    @GameTest(template="empty",batch="ryujin_vertical_supreme")
    public static void supremeGripMeetsAndBladeContactsGroundOnImpactForBothHands(GameTestHelper h){
        for(float sign:new float[]{1,-1}){
            for(float tick=10;tick<=46;tick+=.25F){
                var pose=RyujinChoreography.attack("steam_cut",tick,sign);
                var main=RyujinChoreography.bladeHand(pose,sign);var support=RyujinChoreography.supportHand(pose,sign);
                h.assertTrue(main.distanceTo(support)<.22,"Hands separate from the common grip at"+tick+" gap="+main.distanceTo(support));
            }
            var contact=RyujinChoreography.attack("steam_cut",40,sign);
            var hand=RyujinChoreography.bladeHand(contact,sign);var dir=RyujinChoreography.bladeDirection(contact);
            var tip=hand.add(dir.scale(1.35));
            h.assertTrue(Math.abs(hand.x)<.02 && dir.y<-.99 && Math.abs(tip.y)<.04,"Supreme is not centered/vertical/on ground");
            h.assertTrue(RyujinChoreography.attack("steam_cut",56,sign).weight()==0,"Supreme did not release pose");
        }
        h.succeed();
    }

}
