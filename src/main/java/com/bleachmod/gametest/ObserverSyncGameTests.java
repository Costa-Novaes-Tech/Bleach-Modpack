package com.bleachmod.gametest;

import com.bleachmod.common.DodgeService;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.AppearanceSyncS2C;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.UUID;

/** What the client of another player ends up knowing about this one. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class ObserverSyncGameTests {
    /** The packet over the wire, applied like ClientPacketHandler does to somebody else's data. */
    private static void see(FakePlayer p, PlayerData data, PlayerData seen) {
        var b = new FriendlyByteBuf(Unpooled.buffer());
        AppearanceSyncS2C.encode(new AppearanceSyncS2C(p.getId(), SyncHelper.appearanceTag(p, data)), b);
        var tag = AppearanceSyncS2C.decode(b).nbt(); tag.putBoolean(PlayerData.PARTIAL_SYNC, true); seen.load(tag);
        seen.getStatus().readObserverSnapshot(tag.getCompound("statusView")); seen.getQuincy().readObserverSnapshot(tag.getCompound("quincyView"));
    }

    @GameTest(template = "empty", batch = "observer_sync")
    public static void othersSeeTheCharacterAndWhatItIsDoing(GameTestHelper h) {
        for (int x = 1; x <= 6; x++) for (int z = 1; z <= 6; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "ObserverTest")); p.setPos(h.absoluteVec(new Vec3(2.5, 2, 2.5))); p.setYRot(-90); p.setOnGround(true);
        var d = PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); var seen = new PlayerData();
        see(p, d, seen); h.assertTrue(!seen.getStatus().hasCreatedCharacter(), "A character nobody created");
        d.initializeShinigami(); d.getResources().setActionCharge(30);
        see(p, d, seen); h.assertTrue(seen.getStatus().hasCreatedCharacter(), "Others do not know that the character exists, so they draw the plain skin");
        h.assertTrue(DodgeService.request(p, d, 1, 0), "Dodge refused"); see(p, d, seen); h.assertTrue(seen.getStatus().isDodging(), "The dodge is not seen");
        for (int i = 0; i < 8 && d.getStatus().isDodging(); i++) { p.setOnGround(true); DodgeService.tick(p, d); }
        see(p, d, seen); h.assertTrue(!d.getStatus().isDodging() && !seen.getStatus().isDodging(), "The dodge never ends for the others");
        d.getStatus().setActionCharging(true); d.getQuincy().setVollstandigActive(true); see(p, d, seen);
        h.assertTrue(seen.getStatus().isActionCharging() && seen.getQuincy().isVollstandigActive(), "Charge or Vollstandig not seen");
        d.getStatus().setActionCharging(false); d.getQuincy().setVollstandigActive(false); see(p, d, seen);
        h.assertTrue(!seen.getStatus().isActionCharging() && !seen.getQuincy().isVollstandigActive(), "Charge or Vollstandig stuck");
        var tag = SyncHelper.appearanceTag(p, d);
        for (String own : new String[]{"status", "resources", "quincy", "skills", "attributes", "orders", "playerQuestData"}) h.assertTrue(!tag.contains(own), "Others receive private data: " + own);
        h.succeed();
    }
}
