package com.bleachmod.gametest;

import com.bleachmod.common.CombatBalance;
import com.bleachmod.common.CombatFoes;
import com.bleachmod.common.evolution.FormDefaults;
import com.bleachmod.common.evolution.FormRegistry;
import com.bleachmod.common.data.*;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.*;

/** The approved numbers of Docs/planejamento/balanceamento-proposta-2026-12-26.md, measured on a real target. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class BalanceGameTests {
    private BalanceGameTests() { }

    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }

    private static Item sword(String identity) {
        return switch (identity) {
            case CharacterData.RYUJIN -> ModItems.RYUJIN_JAKKA.get();
            case CharacterData.HYORINMARU -> ModItems.HYORINMARU.get();
            case CharacterData.SENBONZAKURA -> ModItems.SENBONZAKURA.get();
            case CharacterData.BENIHIME -> ModItems.BENIHIME.get();
            default -> ModItems.NOZARASHI.get();
        };
    }

    /** A fighter with the whole kit, alone on a strip of floor; {@code lane} keeps scenes of the same batch out of each other's reach. */
    private static FakePlayer player(GameTestHelper h, String identity, String form, int lane) {
        var p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Balance" + lane));
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        int y = h.getLevel().getMaxBuildHeight() - 50;
        p.setPos(Math.floor(at.x) + lane * 160 + .5, y, Math.floor(at.z) + .5);
        p.setYRot(0); p.setXRot(0); p.setOnGround(true); p.setNoGravity(true);
        GameTestStage.ahead(h, p.position(), 40);
        var floor = new ArrayList<BlockPos>();
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= 34; z++) floor.add(p.blockPosition().offset(x, -1, z));
        GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        var d = data(p);
        d.initializeShinigami(); d.getCharacter().bindZanpakuto(identity); d.getCharacter().preserveLegacyTechniques();
        d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); d.getCharacter().unlockForm("bankai");
        for (String f : List.of("sealed", "shikai", "bankai")) d.getCharacter().setMastery("zanpakuto", f, 100);
        d.getCharacter().setActiveForm("zanpakuto", form);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(sword(identity)));
        return p;
    }

    private static Zombie zombie(GameTestHelper h, FakePlayer p, double x, double z) {
        var t = EntityType.ZOMBIE.create(h.getLevel());
        t.setPos(p.position().add(x, 0, z));
        t.setNoAi(true); t.setNoGravity(true); t.setBaby(false);
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        t.getAttribute(Attributes.ARMOR).setBaseValue(0);
        t.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        t.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200));
        t.setHealth(1024);
        h.getLevel().addFreshEntity(t);
        return t;
    }

    private static void ticks(GameTestHelper h, FakePlayer p) {
        h.onEachTick(() -> {
            var d = data(p);
            p.tickCount++; d.getStatus().tickTransientState();
            TechniqueService.tickFlameDash(p, d);
            HyorinmaruTechniqueService.tick(p, d);
            NozarashiTechniqueService.tick(p, d);
            SenbonzakuraTechniqueService.tick(p, d);
            BenihimeTechniqueService.tick(p, d);
        });
    }

    /** Damage the caster did to the target. Freezing and fire have no attacker and stay out of the approved totals. */
    private record Watch(UUID caster, float[] taken) { }
    private static final Map<UUID, Watch> WATCHED = new HashMap<>();
    private static boolean listening;

    private static float[] hurtBy(FakePlayer p, LivingEntity target) {
        if (!listening) {
            listening = true;
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent event) -> {
                var watch = WATCHED.get(event.getEntity().getUUID());
                if (watch != null && event.getSource().getEntity() != null && event.getSource().getEntity().getUUID().equals(watch.caster()))
                    watch.taken()[0] += event.getAmount();
            });
        }
        var watch = new Watch(p.getUUID(), new float[1]);
        WATCHED.put(target.getUUID(), watch);
        return watch.taken();
    }

    private static float multiplier(FakePlayer p) {
        var c = data(p).getCharacter();
        return CombatBalance.formMultiplier(c.getActiveForm(), c.getMastery("zanpakuto", c.getActiveForm()), c.getPersonalEra());
    }

    private static void cancel(FakePlayer p) {
        ElementalTechniqueService.cancel(p); RyujinTechniqueService.cancel(p); HyorinmaruTechniqueService.cancel(p);
        NozarashiTechniqueService.cancel(p); SenbonzakuraTechniqueService.cancel(p); BenihimeTechniqueService.cancel(p);
    }

    /** One use of a technique; {@code follow}: further presses, as pairs of tick and slot. */
    private record Use(String name, String identity, String form, int slot, double distance, int ticks, float total, int... follow) { }

    private static final List<Use> USES = List.of(
            new Use("ryujin_cut", "ryujin_jakka", "sealed", 1, 3, 30, 7),
            new Use("ryujin_sweep", "ryujin_jakka", "sealed", 2, 3, 30, 6),
            new Use("ryujin_ikkotsu", "ryujin_jakka", "sealed", 3, 3, 30, 12),
            new Use("ryujin_sokotsu", "ryujin_jakka", "sealed", 4, 2.9, 40, 16),
            new Use("ryujin_barrage", "ryujin_jakka", "shikai", 1, 4, 30, 15),
            new Use("ryujin_fan", "ryujin_jakka", "shikai", 2, 4, 30, 16),
            new Use("ryujin_tornado", "ryujin_jakka", "shikai", 3, 5, 215, 36),
            new Use("ryujin_jokaku", "ryujin_jakka", "shikai", 4, 6, 130, 25),
            new Use("ryujin_dash", "ryujin_jakka", "bankai", 1, 1.5, 30, 21),
            new Use("ryujin_higashi", "ryujin_jakka", "bankai", 2, 3, 30, 27),
            new Use("ryujin_minami", "ryujin_jakka", "bankai", 3, -1.2, 190, 31),
            new Use("ryujin_steam", "ryujin_jakka", "bankai", 4, 10, 70, 78),
            new Use("hyorin_cut", "hyorinmaru", "sealed", 1, 3, 30, 8),
            new Use("hyorin_sweep", "hyorinmaru", "sealed", 2, 3, 30, 7),
            new Use("hyorin_dragon", "hyorinmaru", "shikai", 1, 6, 40, 16),
            new Use("hyorin_chain", "hyorinmaru", "shikai", 2, 6, 70, 10),
            new Use("hyorin_sennen", "hyorinmaru", "shikai", 3, 15, 110, 15),
            new Use("hyorin_zone_shikai", "hyorinmaru", "shikai", 4, 4, 100, 23),
            new Use("hyorin_ryusenka", "hyorinmaru", "bankai", 1, 6, 80, 27),
            new Use("hyorin_hydra", "hyorinmaru", "bankai", 2, 15, 170, 33),
            new Use("hyorin_eruption", "hyorinmaru", "bankai", 3, 10, 100, 29),
            new Use("hyorin_zone_bankai", "hyorinmaru", "bankai", 4, 4, 140, 29),
            new Use("senbon_sealed_cut", "senbonzakura", "sealed", 1, 4, 50, 8),
            new Use("senbon_sealed_stream", "senbonzakura", "sealed", 2, 5, 60, 11),
            new Use("senbon_sealed_convergence", "senbonzakura", "sealed", 3, 10, 100, 7),
            new Use("senbon_cut", "senbonzakura", "shikai", 1, 4, 50, 12),
            new Use("senbon_stream", "senbonzakura", "shikai", 2, 5, 60, 16),
            new Use("senbon_convergence", "senbonzakura", "shikai", 3, 10, 100, 10),
            new Use("senbon_five_cuts", "senbonzakura", "bankai", 1, 4, 90, 27),
            new Use("senbon_garden", "senbonzakura", "bankai", 2, 4, 130, 21, 45, 2),
            new Use("senbon_ikka", "senbonzakura", "bankai", 3, 6, 100, 30, 30, 3),
            new Use("senbon_hakuteiken", "senbonzakura", "bankai", 4, 8, 60, 41),
            new Use("beni_cane", "benihime", "sealed", 1, 2, 30, 7),
            new Use("beni_byakurai", "benihime", "sealed", 2, 8, 30, 10),
            new Use("beni_hado91", "benihime", "sealed", 4, 12, 40, 15),
            new Use("beni_nake", "benihime", "shikai", 1, 6, 30, 13),
            new Use("beni_hiasobi_lash", "benihime", "shikai", 4, 4, 50, 25),
            new Use("beni_hiasobi_net", "benihime", "shikai", 3, 8, 70, 25, 30, 4),
            new Use("beni_dissection", "benihime", "bankai", 1, 5, 40, 26),
            new Use("beni_final", "benihime", "bankai", 4, 5, 80, 57),
            new Use("zaraki_brutal", "nozarashi", "sealed", 1, 3, 20, 8),
            new Use("zaraki_kendo", "nozarashi", "sealed", 4, 3, 20, 17),
            new Use("zaraki_cut", "nozarashi", "shikai", 1, 5, 20, 19),
            new Use("zaraki_leap", "nozarashi", "shikai", 2, 3, 20, 18),
            new Use("zaraki_drink", "nozarashi", "shikai", 4, 5, 20, 40),
            new Use("zaraki_charge", "nozarashi", "bankai", 1, 1, 20, 24),
            new Use("zaraki_fury", "nozarashi", "bankai", 2, 3, 40, 30),
            new Use("zaraki_roar", "nozarashi", "bankai", 3, 4, 20, 19),
            new Use("zaraki_cleaver", "nozarashi", "bankai", 4, 5, 40, 88));

    @GameTestGenerator
    public static Collection<TestFunction> approvedTotals() {
        var tests = new ArrayList<TestFunction>();
        for (int i = 0; i < USES.size(); i++) {
            var use = USES.get(i); int lane = i + 1;
            tests.add(new TestFunction("balance_totals", "balance_total_" + use.name(), "bleachmod:empty", use.ticks() + 40, 0, true,
                    h -> measure(h, use, lane)));
        }
        return tests;
    }

    private static void measure(GameTestHelper h, Use use, int lane) {
        var p = player(h, use.identity(), use.form(), lane);
        var t = zombie(h, p, 0, use.distance());
        ticks(h, p);
        var taken = hurtBy(p, t);
        h.runAfterDelay(3, () -> {
            TechniqueService.executeSlot(p, data(p), use.slot());
            for (int i = 0; i + 1 < use.follow().length; i += 2) {
                int slot = use.follow()[i + 1];
                h.runAfterDelay(use.follow()[i], () -> TechniqueService.executeSlot(p, data(p), slot));
            }
        });
        h.runAfterDelay(use.ticks() + 3, () -> {
            float total = taken[0] / multiplier(p);
            cancel(p); t.discard(); WATCHED.remove(t.getUUID());
            h.assertTrue(Math.abs(total - use.total()) < .06F, "TOTAL " + use.name() + " expected " + use.total() + " measured " + total);
            h.succeed();
        });
    }

    private static void points(FakePlayer p, String id, int points) {
        var tag = data(p).getAttributes().save();
        tag.putInt(id, points);
        data(p).getAttributes().load(tag);
    }

    private static void energy(FakePlayer p, float value) { data(p).getResources().setCurrentReiatsu(value); }

    private static float energy(FakePlayer p) { return data(p).getResources().getCurrentReiatsu(); }

    @GameTest(template = "empty", batch = "balance_refund", timeoutTicks = 60)
    public static void plainBlowsOnEnemiesGiveEnergyBackOncePerSwing(GameTestHelper h) {
        var p = player(h, "ryujin_jakka", "shikai", 60);
        var first = zombie(h, p, -.5, 2); var second = zombie(h, p, .5, 2); var third = zombie(h, p, 0, 2.5);
        var fourth = zombie(h, p, -1, 2.5);
        var cow = EntityType.COW.create(h.getLevel()); cow.setPos(p.position().add(1, 0, 2)); cow.setNoAi(true); cow.setNoGravity(true); h.getLevel().addFreshEntity(cow);
        h.runAfterDelay(3, () -> {
            energy(p, 50);
            p.attack(cow);
            h.assertTrue(cow.getHealth() < cow.getMaxHealth() && energy(p) == 50, "A cow paid energy: " + energy(p));
            p.attack(first); p.attack(second);
            h.assertTrue(first.getHealth() < 1024 && second.getHealth() < 1024, "The swing did not land");
            h.assertTrue(energy(p) == 50 + CombatBalance.REIATSU_PER_HIT, "Two targets of one swing paid " + (energy(p) - 50));
        });
        h.runAfterDelay(5, () -> {
            float before = energy(p);
            p.attack(third);
            h.assertTrue(energy(p) == before, "Paid again inside five ticks");
        });
        h.runAfterDelay(20, () -> {
            energy(p, 50);
            p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            p.attack(fourth);
            h.assertTrue(energy(p) == 50 + CombatBalance.REIATSU_PER_HIT, "A punch while released paid " + (energy(p) - 50));
        });
        h.runAfterDelay(35, () -> {
            energy(p, 50);
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RYUJIN_JAKKA.get()));
            data(p).getCharacter().setActiveForm("zanpakuto", "sealed");
            float health = third.getHealth();
            p.attack(third);
            h.assertTrue(third.getHealth() < health && energy(p) == 50, "The sealed sword paid energy: " + energy(p));
            for (var e : List.of(first, second, third, fourth, cow)) e.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "balance_refund_technique", timeoutTicks = 50)
    public static void techniquesGiveNoEnergyBack(GameTestHelper h) {
        var p = player(h, "ryujin_jakka", "shikai", 61);
        var t = zombie(h, p, 0, 4);
        ticks(h, p);
        h.runAfterDelay(3, () -> { energy(p, 50); TechniqueService.executeSlot(p, data(p), 1); });
        h.runAfterDelay(30, () -> {
            var cost = TechniqueDefinitions.require("ryujin_jakka", "shikai", 1).cost();
            h.assertTrue(t.getHealth() < 1024, "The barrage missed");
            h.assertTrue(energy(p) == 50 - cost, "A technique paid energy back: " + energy(p));
            cancel(p); t.discard(); h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "balance_foes")
    public static void onlyEnemiesPay(GameTestHelper h) {
        var p = player(h, "ryujin_jakka", "shikai", 62);
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        h.assertTrue(CombatFoes.fights(zombie), "A zombie is an enemy");
        zombie.getPersistentData().putBoolean("bleachmod_ash_soldier", true);
        h.assertTrue(!CombatFoes.fights(zombie), "An ash soldier is a summon");
        h.assertTrue(!CombatFoes.fights(com.bleachmod.registry.ModEntities.ICE_DRAGON.get().create(h.getLevel())), "The ice dragon is a summon");
        h.assertTrue(!CombatFoes.fights(EntityType.COW.create(h.getLevel())) && !CombatFoes.fights(EntityType.ARMOR_STAND.create(h.getLevel()))
                && !CombatFoes.fights(p), "A cow, a stand or a player passed as an enemy");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "balance_spell_kidou", timeoutTicks = 50)
    public static void spellsGrowWithKidou(GameTestHelper h) { spell(h, 63, 100, 0, 100); }

    @GameTest(template = "empty", batch = "balance_spell_half", timeoutTicks = 50)
    public static void spellsKeepHalfOfZanjutsu(GameTestHelper h) { spell(h, 64, 0, 100, 50); }

    private static void spell(GameTestHelper h, int lane, int kidou, int zanjutsu, int expected) {
        var p = player(h, "benihime", "sealed", lane);
        points(p, AttributeData.KIDOU, kidou); points(p, AttributeData.ZANJUTSU, zanjutsu);
        var t = zombie(h, p, 0, 8);
        ticks(h, p);
        h.runAfterDelay(3, () -> TechniqueService.executeSlot(p, data(p), 2));
        h.runAfterDelay(30, () -> {
            float taken = 1024 - t.getHealth(), wanted = BenihimePolicy.BYAKURAI_DAMAGE * CombatBalance.growth(expected);
            cancel(p); t.discard();
            h.assertTrue(Math.abs(taken - wanted) < .06F, "Byakurai dealt " + taken + ", expected " + wanted);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "balance_lifesteal", timeoutTicks = 50)
    public static void drinkingFromDamageDoesNotGrowWithIt(GameTestHelper h) {
        var p = player(h, "nozarashi", "shikai", 65);
        points(p, AttributeData.ZANJUTSU, 100);
        var t = zombie(h, p, 0, 5);
        ticks(h, p);
        h.runAfterDelay(3, () -> { TechniqueService.executeSlot(p, data(p), 3); p.setHealth(1); TechniqueService.executeSlot(p, data(p), 1); });
        h.runAfterDelay(20, () -> {
            float healed = p.getHealth() - 1, wanted = 19 * NozarashiTechniqueService.THIRST_LIFESTEAL;
            h.assertTrue(1024 - t.getHealth() > 19 * 4, "The cut did not grow: " + (1024 - t.getHealth()));
            cancel(p); t.discard();
            h.assertTrue(Math.abs(healed - wanted) < .06F, "Healed " + healed + ", expected " + wanted);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "balance_duel")
    public static void damageBetweenPlayersIgnoresGrowth(GameTestHelper h) {
        var p = player(h, "ryujin_jakka", "bankai", 66);
        var other = player(h, "ryujin_jakka", "sealed", 67);
        points(p, AttributeData.ZANJUTSU, 100);
        var event = new net.minecraftforge.event.entity.living.LivingHurtEvent(other, p.damageSources().playerAttack(p), 10);
        com.bleachmod.server.events.CombatEvents.hurt(event);
        float wanted = CombatBalance.duelDamage(10, 100, "bankai", 0);
        h.assertTrue(Math.abs(event.getAmount() - wanted) < .001F, "Duel hit " + event.getAmount() + ", expected " + wanted);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "balance_forms")
    public static void formFilesMoveOnlyTheOldShippedDrains(GameTestHelper h) {
        try {
            var folder = java.nio.file.Files.createTempDirectory("bleach-forms");
            var file = folder.resolve("shinigami.json");
            var groups = new com.google.gson.JsonObject();
            var shipped = FormDefaults.shinigamiGroup();
            shipped.getForms().get("shikai").setEnergyDrain(.08); shipped.getForms().get("bankai").setEnergyDrain(.16);
            groups.add("zanpakuto", shipped.toJson());
            var root = new com.google.gson.JsonObject(); root.addProperty("race", "shinigami"); root.add("groups", groups);
            java.nio.file.Files.writeString(file, root.toString());
            FormDefaults.migrateDrains(folder);
            var moved = drains(file);
            h.assertTrue(moved[0] == 0 && moved[1] == .04 && moved[2] == .10, "Old drains not moved: " + Arrays.toString(moved));
            shipped.getForms().get("shikai").setEnergyDrain(.07); shipped.getForms().get("bankai").setEnergyDrain(.2);
            groups.add("zanpakuto", shipped.toJson());
            String custom = root.toString();
            java.nio.file.Files.writeString(file, custom);
            FormDefaults.migrateDrains(folder);
            h.assertTrue(java.nio.file.Files.readString(file).equals(custom), "A customised form file was rewritten");
            java.nio.file.Files.delete(file); java.nio.file.Files.delete(folder);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        h.succeed();
    }

    private static double[] drains(java.nio.file.Path file) throws java.io.IOException {
        var forms = FormRegistry.parse("{\"shinigami\":" + com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file))
                .getAsJsonObject().get("groups") + "}").get("shinigami").get("zanpakuto").getForms();
        return new double[]{forms.get("sealed").getEnergyDrain(), forms.get("shikai").getEnergyDrain(), forms.get("bankai").getEnergyDrain()};
    }
}
