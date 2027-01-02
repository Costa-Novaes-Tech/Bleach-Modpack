package com.bleachmod.gametest;

import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.*;
import com.bleachmod.common.progression.PriceTable;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** The sealed Hyorinmaru got new names and icons: purchases, numbers and resources must survive it. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class FrostSealedSaveGameTests {
    private static final String[] IDS = {"front_cut", "wide_cut", "frost_armor", "duel_control"};

    private static PlayerData shinigami() {
        PlayerData data = new PlayerData();
        data.initializeShinigami();
        data.getStatus().setHasCreatedCharacter(true);
        data.getCharacter().bindZanpakuto(CharacterData.HYORINMARU);
        data.getCharacter().setMastery("zanpakuto", "sealed", 100);
        return data;
    }

    private static void assertOwnsOnly(GameTestHelper h, CharacterData c, int owned, String when) {
        for (int slot = 1; slot <= 4; slot++) {
            h.assertTrue(c.isTechniquePurchased("sealed", slot) == (slot == owned), when + ": wrong ownership of slot " + slot);
            h.assertTrue(TechniqueProgression.usable(c, "sealed", slot) == (slot == owned), when + ": wrong use of slot " + slot);
        }
    }

    @GameTest(template = "empty")
    public static void eachBoughtSlotSurvivesTheSaveById(GameTestHelper h) {
        for (int slot = 1; slot <= 4; slot++) {
            String key = "hyorinmaru|sealed|" + IDS[slot - 1];

            PlayerData bought = shinigami();
            bought.getResources().addTrainingPoints(1000);
            h.assertTrue(ProgressionService.purchaseTechnique(bought, "sealed", slot), "Purchase refused: " + key);
            CompoundTag tag = bought.save();
            h.assertTrue(tag.getCompound("character").getCompound("purchasedTechniques").getAllKeys()
                    .equals(java.util.Set.of(key)), "Purchase not saved by id: " + key);
            PlayerData reloaded = new PlayerData();
            reloaded.load(tag);
            assertOwnsOnly(h, reloaded.getCharacter(), slot, "Reload");

            // A save written before the rename: the key is spelled here, not produced by the current code.
            CompoundTag old = shinigami().save();
            CompoundTag techniques = new CompoundTag();
            techniques.putBoolean(key, true);
            old.getCompound("character").put("purchasedTechniques", techniques);
            PlayerData loaded = new PlayerData();
            loaded.load(old);
            assertOwnsOnly(h, loaded.getCharacter(), slot, "Old save");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sealedNumbersDidNotChange(GameTestHelper h) {
        var prices = PriceTable.parse(PriceTable.DEFAULT_JSON);
        int[] sp = {40, 60, 80, 100}, cooldowns = {100, 160, 240, 300};
        float[] costs = {8, 8, 12, 18};
        for (int slot = 1; slot <= 4; slot++) {
            var definition = TechniqueDefinitions.require(CharacterData.HYORINMARU, "sealed", slot);
            h.assertTrue(definition.id().equals(IDS[slot - 1]), "Id changed in slot " + slot);
            h.assertTrue(definition.nameKey().equals("ability.bleachmod.hyorinmaru." + IDS[slot - 1]), "Name key changed in slot " + slot);
            h.assertTrue(prices.slot(CharacterData.HYORINMARU, "sealed", slot) == sp[slot - 1], "SP price changed in slot " + slot);
            h.assertTrue(definition.cost() == costs[slot - 1], "Reiatsu cost changed in slot " + slot);
            h.assertTrue(definition.cooldownTicks() == cooldowns[slot - 1], "Cooldown changed in slot " + slot);
        }
        h.assertTrue(IceArmorService.REDUCTION == 0.25F && IceArmorService.DURATION == 120, "Frost coating numbers changed");
        h.succeed();
    }

    private static InputStream resource(GameTestHelper h, String path) {
        InputStream stream = FrostSealedSaveGameTests.class.getResourceAsStream("/assets/bleachmod/" + path);
        h.assertTrue(stream != null, "Missing resource " + path);
        return stream;
    }

    @GameTest(template = "empty")
    public static void namesExistInBothLanguages(GameTestHelper h) {
        String[][] names = {
                {"pt_br", "Saque das Costas", "Corte Amplo", "Revestimento de Geada", "Choque Frio"},
                {"en_us", "Over-Shoulder Draw", "Wide Cut", "Frost Coating", "Cold Shove"}};
        for (String[] language : names) {
            JsonObject lang;
            try (var reader = new InputStreamReader(resource(h, "lang/" + language[0] + ".json"), StandardCharsets.UTF_8)) {
                lang = JsonParser.parseReader(reader).getAsJsonObject();
            } catch (IOException failure) {
                throw new IllegalStateException("Cannot read lang " + language[0], failure);
            }
            for (int i = 0; i < IDS.length; i++) {
                String key = "ability.bleachmod.hyorinmaru." + IDS[i];
                h.assertTrue(lang.has(key) && lang.get(key).getAsString().equals(language[i + 1]), language[0] + ": wrong " + key);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void iconsAreEighteenPixelsSquare(GameTestHelper h) {
        for (String id : IDS) {
            try (InputStream stream = resource(h, "textures/gui/technique/hyorinmaru/" + id + ".png")) {
                var image = ImageIO.read(stream);
                h.assertTrue(image != null && image.getWidth() == 18 && image.getHeight() == 18, "Icon is not 18x18: " + id);
                h.assertTrue(image.getColorModel().hasAlpha(), "Icon has no alpha: " + id);
            } catch (IOException failure) {
                throw new IllegalStateException("Cannot read icon " + id, failure);
            }
        }
        h.succeed();
    }

    private static Zombie target(GameTestHelper h, FakePlayer p, double z) {
        Zombie t = EntityType.ZOMBIE.create(h.getLevel());
        t.setNoAi(true);
        t.setNoGravity(true);
        t.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        t.setPos(p.position().add(0, 0, z));
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
        t.setHealth(80);
        h.getLevel().getChunkAt(t.blockPosition());
        h.getLevel().addFreshEntity(t);
        return t;
    }

    /** The cut reaches six blocks and no further, with the same raw damage as before. */
    private static void cut(GameTestHelper h, int slot, float raw) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "FrostSave"));
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(pos.getX() + .5, h.getLevel().getMaxBuildHeight() - 70, pos.getZ() + .5);
        p.setYRot(0);
        p.setXRot(0);
        p.setNoGravity(true);
        p.setOnGround(true);
        GameTestStage.ahead(h, p.position(), 40);
        var d = PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));
        d.initializeShinigami();
        d.getCharacter().bindZanpakuto(CharacterData.HYORINMARU);
        d.getCharacter().setMastery("zanpakuto", "sealed", 100);
        d.getCharacter().grantOwnedKit();
        d.getSkills().get("zanpakuto").setLevel(2);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HYORINMARU.get()));
        var near = target(h, p, 5.9);
        var far = target(h, p, 6.4);
        TechniqueService.executeSlot(p, d, slot);
        h.runAfterDelay(10, () -> {
            try {
                var c = d.getCharacter();
                float scaled = CombatBalance.outgoingDamage(raw, d.getAttributes().points(AttributeData.ZANJUTSU),
                        CombatBalance.formMultiplier(c.getActiveForm(), c.getMastery("zanpakuto", c.getActiveForm()), c.getPersonalEra()), 0);
                float expected = CombatRules.getDamageAfterAbsorb(scaled, near.getArmorValue(),
                        (float) near.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
                h.assertTrue(Math.abs(80 - near.getHealth() - expected) < .05F,
                        "Cut damage changed: expected " + expected + ", dealt " + (80 - near.getHealth()));
                h.assertTrue(far.getHealth() == 80, "Cut reaches past six blocks");
            } finally {
                RyujinTechniqueService.cancel(p);
                near.discard();
                far.discard();
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "frost_save_front", timeoutTicks = 40)
    public static void frontCutKeepsDamageAndReach(GameTestHelper h) {
        cut(h, 1, 8);
    }

    @GameTest(template = "empty", batch = "frost_save_wide", timeoutTicks = 40)
    public static void wideCutKeepsDamageAndReach(GameTestHelper h) {
        cut(h, 2, 7);
    }
}
