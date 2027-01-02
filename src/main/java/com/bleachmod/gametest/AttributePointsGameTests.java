package com.bleachmod.gametest;

import com.bleachmod.Reference;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.progression.AttributeEffects;
import com.bleachmod.server.events.CapabilityEvents;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;

/** Attributes counted in points (schema 16) and the raised health ceiling. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class AttributePointsGameTests {
    private static FakePlayer player(GameTestHelper h) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "PointsQA"));
        player.setPos(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        return player;
    }

    private static PlayerData data(FakePlayer player) { return PlayerCapability.get(player).orElseThrow(IllegalStateException::new); }

    /** A save of schema 15: attribute levels, and no unit marker. */
    private static CompoundTag oldSave() {
        var source = new PlayerData();
        source.initializeShinigami();
        source.getStatus().setHasCreatedCharacter(true);
        var tag = source.save();
        tag.putInt("schemaVersion", 15);
        var levels = new CompoundTag();
        levels.putInt(AttributeData.ZANJUTSU, 4);
        levels.putInt(AttributeData.VITALITY, 3);
        levels.putInt(AttributeData.RESERVE, 2);
        tag.put("attributes", levels);
        return tag;
    }

    private static void points(GameTestHelper h, PlayerData data, int zanjutsu, int vitality, String when) {
        h.assertTrue(data.getAttributes().points(AttributeData.ZANJUTSU) == zanjutsu && data.getAttributes().points(AttributeData.VITALITY) == vitality,
                when + ": zanjutsu " + data.getAttributes().points(AttributeData.ZANJUTSU) + ", vitality " + data.getAttributes().points(AttributeData.VITALITY));
    }

    @GameTest(template = "empty")
    public static void oldLevelsLoadAsTenPointsOnceAndLoseNothing(GameTestHelper h) {
        var player = player(h);
        var data = data(player);
        data.load(oldSave());
        points(h, data, 40, 30, "Old save");
        ProgressionService.normalize(player, data);
        // Before: two health and twenty Reiatsu per level.
        h.assertTrue(player.getMaxHealth() >= 26, "Health went down: " + player.getMaxHealth());
        h.assertTrue(data.getResources().getMaxReiatsu() >= Reference.BASE_REIATSU + 40, "Reiatsu went down: " + data.getResources().getMaxReiatsu());
        var again = new PlayerData();
        again.load(data.save());
        points(h, again, 40, 30, "Second load");
        var partial = data.save();
        partial.putBoolean(PlayerData.PARTIAL_SYNC, true);
        again.load(partial);
        again.load(partial);
        points(h, again, 40, 30, "Partial sync");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theEraCapsAPurchase(GameTestHelper h) {
        var data = new PlayerData();
        data.initializeShinigami();
        data.getResources().addTrainingPoints(100_000);
        var attributes = data.getAttributes();
        var full = Map.of(AttributeData.ZANJUTSU, 60);
        h.assertTrue(attributes.purchase(full, attributes.quote(full), data.attributeCap(), data.getResources()), "Up to 60 is era 1");
        var one = Map.of(AttributeData.ZANJUTSU, 1);
        float before = data.getResources().getTrainingPoints();
        h.assertTrue(!attributes.purchase(one, attributes.quote(one), data.attributeCap(), data.getResources()), "61 passed the cap of era 1");
        h.assertTrue(data.getResources().getTrainingPoints() == before && attributes.points(AttributeData.ZANJUTSU) == 60, "A refusal spent something");
        data.getCharacter().setPersonalEra(2);
        var rest = Map.of(AttributeData.ZANJUTSU, 20);
        h.assertTrue(attributes.purchase(rest, attributes.quote(rest), data.attributeCap(), data.getResources()), "Era 2 allows 80");
        h.assertTrue(!attributes.purchase(one, attributes.quote(one), data.attributeCap(), data.getResources()), "81 passed the cap of era 2");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aRespawnKeepsThePoints(GameTestHelper h) {
        var original = player(h);
        data(original).load(oldSave());
        var respawned = player(h);
        CapabilityEvents.ForgeBus.clone(new PlayerEvent.Clone(respawned, original, true));
        points(h, data(respawned), 40, 30, "Clone");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aHundredThousandHealthSurvivesSaveAndNetwork(GameTestHelper h) {
        var boss = EntityType.ZOMBIE.create(h.getLevel());
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100_000);
        boss.setHealth(100_000);
        h.assertTrue(boss.getMaxHealth() == 100_000 && boss.getHealth() == 100_000, "Clipped: " + boss.getHealth() + " / " + boss.getMaxHealth());
        boss.setHealth(73_456);
        var loaded = EntityType.ZOMBIE.create(h.getLevel());
        loaded.load(boss.saveWithoutId(new CompoundTag()));
        h.assertTrue(loaded.getMaxHealth() == 100_000 && loaded.getHealth() == 73_456, "After load: " + loaded.getHealth() + " / " + loaded.getMaxHealth());

        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        new ClientboundUpdateAttributesPacket(loaded.getId(), loaded.getAttributes().getSyncableAttributes()).write(buffer);
        double sent = new ClientboundUpdateAttributesPacket(buffer).getValues().stream()
                .filter(value -> value.getAttribute() == Attributes.MAX_HEALTH).findFirst().orElseThrow().getBase();
        h.assertTrue(sent == 100_000, "Max health sent as " + sent);
        buffer.clear();
        new ClientboundSetEntityDataPacket(loaded.getId(), loaded.getEntityData().getNonDefaultValues()).write(buffer);
        h.assertTrue(new ClientboundSetEntityDataPacket(buffer).packedItems().stream()
                .anyMatch(item -> item.value() instanceof Float health && health == 73_456), "Health did not reach the packet");

        var player = player(h);
        var vitality = new CompoundTag();
        vitality.putBoolean("points", true);
        vitality.putInt(AttributeData.VITALITY, 100_000);
        data(player).getAttributes().load(vitality);
        ProgressionService.applyVitality(player, data(player));
        h.assertTrue(player.getMaxHealth() == 1024, "A player keeps the old ceiling: " + player.getMaxHealth());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void noPointReadsAsNothing(GameTestHelper h) {
        for (String id : AttributeData.IDS)
            for (int from = 0; from < 340; from++) {
                var text = AttributeEffects.describe(id, from, from + 1);
                var args = ((net.minecraft.network.chat.contents.TranslatableContents) text.getContents()).getArgs();
                var read = java.util.Arrays.stream(args).map(arg -> ((net.minecraft.network.chat.Component) arg).getString()).toList();
                boolean change = id.equals(AttributeData.RESISTANCE) ? !read.get(0).equals(read.get(1)) && !read.get(2).equals("0")
                        : id.equals(AttributeData.CONTROL) ? !read.get(0).equals(read.get(1)) : !read.get(0).equals("0");
                h.assertTrue(change, id + " from " + from + " reads " + read);
            }
        h.succeed();
    }
}
