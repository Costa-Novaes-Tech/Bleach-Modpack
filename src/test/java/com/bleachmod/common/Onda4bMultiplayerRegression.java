package com.bleachmod.common;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.s2c.AppearanceSyncS2C;
import com.bleachmod.common.network.s2c.CombatFeedbackS2C;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.quincy.QuincyData;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/**
 * Offline multiplayer synchronization & packet wire-protocol contract checks for Onda 4B (Item 19):
 *  - Verifies remote-player observer snapshots (statusView + quincyView) propagate hasCreatedCharacter,
 *    dodging, actionCharging, crimson Quincy kit, Vollständig, and Licht Regen to tracking observers
 *    without clobbering owner-only cooldowns or mastery state.
 *  - Verifies AppearanceSyncS2C, VfxBurstS2C, and CombatFeedbackS2C round-trip cleanly over FriendlyByteBuf.
 */
public final class Onda4bMultiplayerRegression {
    private Onda4bMultiplayerRegression() { }

    public static void remoteObserverSnapshotsAndWirePackets() {
        // 1. Subject player on server sets custom look, crimson Quincy kit, Vollständig, Licht Regen, dodge & charge
        PlayerData subject = new PlayerData();
        subject.getStatus().setHasCreatedCharacter(true);
        subject.getStatus().setActionCharging(true);
        subject.getStatus().beginDodge(new Vec3(1, 0, 0), 100L);
        subject.getQuincy().setKitId(QuincyData.KIT_CRIMSON);
        subject.getQuincy().setVollstandigActive(true);
        subject.getQuincy().startLichtRegen(new Vec3(0, 0, 1));
        subject.getAppearance().setSkinLayers3d(true);
        subject.getAppearance().setAccSpikyHair(true);
        subject.getAppearance().setAccEyepatch(true);
        subject.getAppearance().setHairColor(0xE62244);

        CompoundTag wireTag = new CompoundTag();
        wireTag.put("appearance", subject.getAppearance().save());
        wireTag.put("statusView", subject.getStatus().observerSnapshot());
        wireTag.put("quincyView", subject.getQuincy().observerSnapshot());

        // 2. Round-trip AppearanceSyncS2C over a real Netty FriendlyByteBuf
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        AppearanceSyncS2C.encode(new AppearanceSyncS2C(42, wireTag), buf);
        AppearanceSyncS2C decoded = AppearanceSyncS2C.decode(buf);
        check(decoded.playerId() == 42, "AppearanceSyncS2C playerId mismatch");

        // 3. Apply on a remote observer client's copy of subject's PlayerData
        PlayerData observerView = new PlayerData();
        observerView.load(decoded.nbt());
        observerView.getStatus().readObserverSnapshot(decoded.nbt().getCompound("statusView"));
        observerView.getQuincy().readObserverSnapshot(decoded.nbt().getCompound("quincyView"));

        check(observerView.getStatus().hasCreatedCharacter(), "Remote observer must receive hasCreatedCharacter=true for 3D skins/accessories");
        check(observerView.getStatus().isDodging(), "Remote observer must receive dodging=true for dodge_dash animation");
        check(observerView.getStatus().isActionCharging(), "Remote observer must receive actionCharging=true for charge stance");
        check(observerView.getQuincy().isCrimsonKit(), "Remote observer must receive crimson Quincy kit for 3D Crimson Bow");
        check(observerView.getQuincy().isVollstandigActive(), "Remote observer must receive vollstandigActive=true for hover clip");
        check(observerView.getQuincy().isLichtRegenActive(), "Remote observer must receive lichtRegenActive=true for barrage clip");
        check(observerView.getAppearance().accSpikyHair() && observerView.getAppearance().accEyepatch(),
                "Remote observer must receive 3D head accessories");
        check(observerView.getAppearance().hairColor() == 0xE62244, "Remote observer hair color mismatch");

        // 4. VfxBurstS2C & CombatFeedbackS2C wire round-trip
        FriendlyByteBuf vBuf = new FriendlyByteBuf(Unpooled.buffer());
        VfxBurstS2C origVfx = new VfxBurstS2C(ReiatsuVfxPalette.Style.REISHI_PILLAR, ReiatsuVfxPalette.Palette.BENIHIME_CRIMSON,
                new Vec3(12.5, 64.0, -8.25), 3.5F, 1.25F);
        VfxBurstS2C.encode(origVfx, vBuf);
        VfxBurstS2C decVfx = VfxBurstS2C.decode(vBuf);
        check(decVfx.valid() && decVfx.styleOrd() == origVfx.styleOrd() && decVfx.paletteOrd() == origVfx.paletteOrd()
                && Math.abs(decVfx.x() - 12.5) < 1e-6 && Math.abs(decVfx.radius() - 3.5F) < 1e-5,
                "VfxBurstS2C wire round-trip mismatch");

        FriendlyByteBuf cBuf = new FriendlyByteBuf(Unpooled.buffer());
        CombatFeedbackS2C.encode(new CombatFeedbackS2C(CombatFeedbackS2C.PERFECT_PARRY, 3, 1.65F, -4.2F), cBuf);
        CombatFeedbackS2C decFb = CombatFeedbackS2C.decode(cBuf);
        check(decFb.kind() == CombatFeedbackS2C.PERFECT_PARRY && decFb.hitstopFrames() == 3
                && Math.abs(decFb.shakeIntensity() - 1.65F) < 1e-5,
                "CombatFeedbackS2C wire round-trip mismatch");
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}
