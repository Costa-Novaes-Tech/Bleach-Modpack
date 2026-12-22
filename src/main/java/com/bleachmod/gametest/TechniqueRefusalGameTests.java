package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.TechniqueResultS2C;
import com.bleachmod.common.quincy.QuincyTechniqueService;
import com.bleachmod.common.technique.TechniqueInput;
import com.bleachmod.common.technique.TechniqueProgression;
import com.bleachmod.common.technique.TechniqueRefusal;
import com.bleachmod.common.technique.TechniqueRefusal.Reason;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class TechniqueRefusalGameTests {
    private static FakePlayer player(GameTestHelper h) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "RefusalTest"));
        var d = data(p);
        d.initializeShinigami();
        d.getStatus().setHasCreatedCharacter(true);
        d.getCharacter().bindZanpakuto(CharacterData.RYUJIN);
        d.getCharacter().setActiveForm("zanpakuto", "sealed");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
        return p;
    }

    private static PlayerData data(FakePlayer p) {
        return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
    }

    /** Sealed slot 1 bought; a run shows as the slot cooldown. */
    private static FakePlayer ready(GameTestHelper h) {
        var p = player(h);
        data(p).getCharacter().unlockTechnique("sealed", 1);
        data(p).getCharacter().purchaseTechnique("sealed", 1);
        return p;
    }

    private static void expect(GameTestHelper h, FakePlayer p, int slot, Reason reason) {
        var refusal = TechniqueInput.refusal(p, data(p), slot);
        h.assertTrue(refusal.isPresent() && refusal.get().reason() == reason, "Expected " + reason + ", got " + refusal);
        boolean allowed = QuincyTechniqueService.isQuincy(data(p)) ? QuincyTechniqueService.authorize(p, data(p), slot)
                : TechniqueProgression.authorize(p, data(p), slot);
        h.assertTrue(!allowed, "Authorized despite " + reason);
    }

    @GameTest(template = "empty", batch = "posture")
    public static void refusesWhileGuarding(GameTestHelper h) {
        var p = ready(h);
        data(p).getGuard().request(h.getLevel().getGameTime());
        h.assertTrue(data(p).getGuard().active(), "Guard not up");
        expect(h, p, 1, Reason.GUARD);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void refusesWhileDodgingOrCharging(GameTestHelper h) {
        var p = ready(h);
        data(p).getStatus().beginDodge(new net.minecraft.world.phys.Vec3(1, 0, 0), h.getLevel().getGameTime());
        expect(h, p, 1, Reason.DODGING);
        data(p).initializeQuincy();
        data(p).getStatus().setHasCreatedCharacter(true);
        data(p).getStatus().setActionCharging(true);
        expect(h, p, 3, Reason.CHARGING);
        data(p).getStatus().setActionCharging(false);
        expect(h, p, 1, Reason.NOT_DRAWN);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void refusesUndrawnLockedAndAsauchi(GameTestHelper h) {
        var p = ready(h);
        com.bleachmod.common.posture.SheathedWeapon.mark(p.getMainHandItem());
        expect(h, p, 1, Reason.NOT_DRAWN);
        com.bleachmod.common.posture.SheathedWeapon.clear(p.getMainHandItem());
        data(p).getCharacter().setActiveForm("zanpakuto", "bankai");
        expect(h, p, 1, Reason.FORM_LOCKED);
        data(p).getCharacter().bindZanpakuto(CharacterData.ASAUCHI);
        expect(h, p, 1, Reason.ASAUCHI);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void refusesMasteryAndPurchaseWithValues(GameTestHelper h) {
        var p = player(h);
        expect(h, p, 2, Reason.MASTERY);
        h.assertTrue(TechniqueProgression.refusal(p, data(p), 2).orElseThrow().value() == 20, "Mastery value");
        expect(h, p, 1, Reason.PURCHASE);
        h.assertTrue(TechniqueProgression.refusal(p, data(p), 1).orElseThrow().value() == 40, "Price value");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void authorizeMatchesRefusalEverywhere(GameTestHelper h) {
        String[] identities = {CharacterData.ASAUCHI, CharacterData.RYUJIN, CharacterData.HYORINMARU,
                CharacterData.SENBONZAKURA, CharacterData.BENIHIME, CharacterData.NOZARASHI};
        for (String identity : identities) {
            for (String form : new String[]{"sealed", "shikai", "bankai"}) {
                for (boolean trained : new boolean[]{false, true}) {
                    var p = player(h);
                    var c = data(p).getCharacter();
                    c.bindZanpakuto(identity);
                    c.setPersonalEra(5);
                    if (trained) for (String f : new String[]{"sealed", "shikai", "bankai"}) {
                        c.setMastery("zanpakuto", f, 100);
                        if (!"sealed".equals(f)) {
                            c.unlockForm(f);
                            com.bleachmod.common.ProgressionService.purchaseForm(data(p), f);
                        }
                        for (int slot = 1; slot <= 4; slot++) c.purchaseTechnique(f, slot);
                    }
                    c.setActiveForm("zanpakuto", form);
                    p.setItemInHand(InteractionHand.MAIN_HAND,
                            new ItemStack(com.bleachmod.common.ZanpakutoCarry.item(identity)));
                    for (int slot = 0; slot <= 5; slot++)
                        h.assertTrue(TechniqueProgression.authorize(p, data(p), slot)
                                        == TechniqueProgression.refusal(p, data(p), slot).isEmpty(),
                                "Mismatch " + identity + " " + form + " " + slot);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void queueRunsOnceWithoutSkippingCooldown(GameTestHelper h) {
        var p = ready(h);
        var status = data(p).getStatus();
        status.setTechniqueSlot1CooldownTicks(3);
        TechniqueInput.request(p, data(p), 1, 0, 0);
        TechniqueInput.tick(p, data(p));
        h.assertTrue(status.getTechniqueSlot1CooldownTicks() == 3 && status.getPendingTechnique() != null, "Skipped cooldown");
        status.setTechniqueSlot1CooldownTicks(0);
        TechniqueInput.tick(p, data(p));
        int cooldown = status.getTechniqueSlot1CooldownTicks();
        h.assertTrue(cooldown > 0 && status.getPendingTechnique() == null, "Queued press lost");
        float energy = data(p).getResources().getCurrentReiatsu();
        TechniqueInput.tick(p, data(p));
        h.assertTrue(status.getTechniqueSlot1CooldownTicks() == cooldown
                && data(p).getResources().getCurrentReiatsu() == energy, "Ran twice");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture")
    public static void queueReplacesAndDropsOnItemSwap(GameTestHelper h) {
        var p = ready(h);
        var status = data(p).getStatus();
        status.setTechniqueSlot1CooldownTicks(3);
        status.setTechniqueSlot2CooldownTicks(3);
        TechniqueInput.request(p, data(p), 1, 0, 0);
        TechniqueInput.request(p, data(p), 2, 0, 0);
        h.assertTrue(status.getPendingTechnique().slot() == 2, "Newest did not replace");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        TechniqueInput.tick(p, data(p));
        h.assertTrue(status.getPendingTechnique() == null, "Survived item swap");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "posture", timeoutTicks = 40)
    public static void queueExpiresAfterSixTicks(GameTestHelper h) {
        var p = ready(h);
        var status = data(p).getStatus();
        status.setTechniqueSlot1CooldownTicks(5);
        TechniqueInput.request(p, data(p), 1, 0, 0);
        h.runAfterDelay(TechniqueInput.QUEUE_TICKS + 1, () -> {
            status.setTechniqueSlot1CooldownTicks(0);
            TechniqueInput.tick(p, data(p));
            h.assertTrue(status.getTechniqueSlot1CooldownTicks() == 0 && status.getPendingTechnique() == null, "Expired press ran");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "posture")
    public static void resultPacketRoundTripsAndEveryReasonHasText(GameTestHelper h) {
        for (var reason : Reason.values()) {
            var sent = new TechniqueResultS2C(2, reason, 12, reason == Reason.OTHER ? "{\"text\":\"x\"}" : null);
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            TechniqueResultS2C.encode(sent, buffer);
            h.assertTrue(sent.equals(TechniqueResultS2C.decode(buffer)), "Round trip " + reason);
            h.assertTrue(TechniqueRefusal.text(new TechniqueRefusal.Refusal(reason, 12), 2) != null, "Text " + reason);
        }
        h.assertTrue(Reason.byId(200) == Reason.OTHER, "Unknown reason");
        h.succeed();
    }
}
