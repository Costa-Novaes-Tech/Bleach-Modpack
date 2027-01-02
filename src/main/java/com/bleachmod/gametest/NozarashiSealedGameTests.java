package com.bleachmod.gametest;

import com.bleachmod.common.*;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.*;
import com.bleachmod.common.technique.*;
import com.bleachmod.init.ModItems;
import com.bleachmod.server.events.TickHandler;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.gametest.*;
import java.util.*;
import java.util.function.Consumer;

/** The sealed Nozarashi: two blows that land later than the key, with the aim of that moment; what is refused until then; the weight; and the eyepatch, which now costs what the screen says. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class NozarashiSealedGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<NozarashiArtS2C> told, net.minecraft.world.level.block.Block ground) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Ken" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 50, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var floor = new ArrayList<BlockPos>(); for (int x = -7; x <= 7; x++) for (int z = -7; z <= 8; z++) for (int y = 1; y <= 3; y++) floor.add(p.blockPosition().offset(x, -y, z)); GameTestStage.build(h, floor, ground.defaultBlockState());
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto(CharacterData.NOZARASHI); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        for (var form : List.of("shikai", "bankai")) d.getCharacter().unlockForm(form); for (var form : List.of("sealed", "shikai", "bankai")) d.getCharacter().setMastery("zanpakuto", form, 100);
        d.getCharacter().setActiveForm("zanpakuto", "sealed"); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.NOZARASHI.get()));
        NozarashiArtService.watch(p, told::add); return p;
    }
    /** As the game ticks him: bars, cooldowns, guard and all. */
    private static void live(GameTestHelper h, FakePlayer p) { h.onEachTick(() -> { p.tickCount++; TickHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p)); }); }
    private static Husk target(GameTestHelper h, FakePlayer p, double x, double z) {
        var t = EntityType.HUSK.create(h.getLevel()); t.setPos(p.position().add(x, 0, z)); t.setBaby(false); t.setNoAi(true); t.setNoGravity(true); t.setSilent(true);
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); t.getAttribute(Attributes.ARMOR).setBaseValue(0); t.setHealth(1000); h.getLevel().addFreshEntity(t); return t;
    }
    private static void cast(FakePlayer p, int slot) { TechniqueService.executeSlot(p, data(p), slot); }
    private static boolean hurt(LivingEntity t) { return t.getHealth() < t.getMaxHealth(); }
    private static List<Integer> ages(List<NozarashiArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).map(NozarashiArtS2C::age).toList(); }
    private static void done(GameTestHelper h, FakePlayer p, List<NozarashiArtS2C> told, Entity... targets) {
        for (var m : told) h.assertTrue(m.valid(), "The client would drop " + m);
        NozarashiTechniqueService.cancel(p); NozarashiArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed();
    }

    // ---- NZ-6: the tick and the aim of the damage ----
    /** Uses it looking away from {@code later}, and turns to it just before the blow lands. */
    private static void landsWhereHeLooks(GameTestHelper h, int slot, int lands) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var first = target(h, p, 0, 3); var later = target(h, p, -3, 0); cast(p, slot);
        h.runAfterDelay(lands - 1, () -> { h.assertTrue(!hurt(first) && !hurt(later), "It hurt before tick " + lands); p.setYRot(90); });
        h.runAfterDelay(lands + 1, () -> {
            h.assertTrue(!hurt(first) && hurt(later), "Not the aim of that moment: " + first.getHealth() + " " + later.getHealth());
            var landed = told.stream().filter(m -> m.task() == (slot == 1 ? NozarashiArtS2C.CUT : NozarashiArtS2C.KENDO) && m.age() == lands).toList();
            h.assertTrue(ages(told, NozarashiArtS2C.HIT).equals(List.of(lands)) && landed.size() == 1 && landed.get(0).yaw() == 90, "Told: " + told);
            h.assertTrue(told.stream().filter(m -> m.task() == NozarashiArtS2C.HIT).allMatch(m -> m.targets().equals(List.of(later.getId()))), "Who was hit: " + told); done(h, p, told, first, later);
        });
    }
    @GameTest(template = "empty", batch = "nozarashi_cut", timeoutTicks = 40)
    public static void brutalCutLandsOnTheFifthTickWhereHeLooksThen(GameTestHelper h) { landsWhereHeLooks(h, 1, 5); }
    @GameTest(template = "empty", batch = "nozarashi_kendo", timeoutTicks = 40)
    public static void kendoLandsOnTheTwelfthTickWhereHeLooksThen(GameTestHelper h) { landsWhereHeLooks(h, 4, 12); }

    /** The place is that of the moment too: he may walk, and who leaves in time is safe. */
    @GameTest(template = "empty", batch = "nozarashi_walk", timeoutTicks = 40)
    public static void heMayWalkWhileItComesAndWhoLeavesIsSafe(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var left = target(h, p, 0, 3); var far = target(h, p, 0, 6.5); cast(p, 4);
        h.runAfterDelay(8, () -> { left.setPos(p.position().add(6, 0, 0)); p.setPos(p.position().add(0, 0, 3)); });
        h.runAfterDelay(14, () -> { h.assertTrue(!hurt(left) && hurt(far), "Left " + left.getHealth() + ", reached " + far.getHealth()); var at = told.stream().filter(m -> m.task() == NozarashiArtS2C.KENDO && m.age() == 12).findFirst().orElseThrow().from(); h.assertTrue(at.distanceTo(p.position()) < .01, "Drawn where he was"); done(h, p, told, left, far); });
    }

    /** The area of the first did not change: almost to the side near him, and wide at the end. */
    @GameTest(template = "empty", batch = "nozarashi_area", timeoutTicks = 40)
    public static void brutalCutStillReachesItsWholeArea(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p);
        var inside = List.of(target(h, p, .75, .1), target(h, p, 4.6, 4), target(h, p, -4.6, 4), target(h, p, 0, 4.4)); var outside = List.of(target(h, p, 2.2, 1), target(h, p, -2.2, 1), target(h, p, 0, 5), target(h, p, 0, -1.2)); cast(p, 1);
        h.runAfterDelay(7, () -> { for (var t : inside) h.assertTrue(hurt(t), "Out of reach now: " + t.position().subtract(p.position())); for (var t : outside) h.assertTrue(!hurt(t), "In reach now: " + t.position().subtract(p.position())); var all = new ArrayList<Entity>(inside); all.addAll(outside); done(h, p, told, all.toArray(new Entity[0])); });
    }

    // ---- damage, cost and cooldown, as they were ----
    private static void numbers(GameTestHelper h, int slot, float breath, float damage) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var t = target(h, p, 0, 3); var d = data(p); var definition = TechniqueDefinitions.require(CharacterData.NOZARASHI, "sealed", slot);
        float full = d.getResources().getCurrentReiatsu(); if (breath < 1) d.getResources().spendStamina(d.getResources().getMaxStamina() * (1 - breath)); cast(p, slot);
        int cooldown = slot == 1 ? d.getStatus().getTechniqueSlot1CooldownTicks() : d.getStatus().getTechniqueSlot4CooldownTicks();
        h.assertTrue(full - d.getResources().getCurrentReiatsu() == definition.cost() && cooldown == definition.cooldownTicks(), "Cost " + (full - d.getResources().getCurrentReiatsu()) + " of " + definition.cost() + ", cooldown " + cooldown + " of " + definition.cooldownTicks());
        h.assertTrue(slot != 4 || d.getResources().getStamina() == 0, "The breath is spent on the key");
        h.runAfterDelay(14, () -> {
            float dealt = t.getMaxHealth() - t.getHealth(), wanted = damage * CombatBalance.formMultiplier("sealed", 100, d.getCharacter().getPersonalEra());
            h.assertTrue(Math.abs(dealt - wanted) < .05F * wanted + .01F, "Damage " + dealt + " of " + wanted); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "nozarashi_numbers_cut", timeoutTicks = 40)
    public static void brutalCutKeepsItsNumbers(GameTestHelper h) { numbers(h, 1, 1, 8); }
    @GameTest(template = "empty", batch = "nozarashi_numbers_kendo", timeoutTicks = 40)
    public static void kendoKeepsItsNumbers(GameTestHelper h) { numbers(h, 4, 1, 17); }
    @GameTest(template = "empty", batch = "nozarashi_numbers_tired", timeoutTicks = 40)
    public static void aTiredKendoKeepsItsNumbers(GameTestHelper h) { numbers(h, 4, .5F, 17 * 12 / 18F); }

    // ---- RN-1: the Kendo cuts who is struck where he stands ----
    /** How far a body that walks, but has no wish to, ends from where it was, and whether any block was thrown up. */
    private static void thrown(GameTestHelper h, int slot, int lands, java.util.function.BiConsumer<Double, Integer> told_) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.DIRT); live(h, p); var t = target(h, p, 0, 3); t.setNoAi(false); t.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); t.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0); var at = t.position(); cast(p, slot); int[] blocks = {0};
        for (int i = 0; i < 6; i++) h.runAfterDelay(lands + i, () -> blocks[0] = Math.max(blocks[0], h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class, p.getBoundingBox().inflate(9)).size()));
        h.runAfterDelay(lands + 9, () -> { h.assertTrue(hurt(t), "It was not struck"); told_.accept(t.position().distanceTo(at), blocks[0]); done(h, p, told, t); });
    }
    @GameTest(template = "empty", batch = "nozarashi_stays_kendo", timeoutTicks = 50)
    public static void whoTheKendoStrikesStaysWhereHeStands(GameTestHelper h) { thrown(h, 4, 12, (far, blocks) -> { h.assertTrue(far < .1, "Thrown " + far); h.assertTrue(blocks == 0, blocks + " blocks in the air"); }); }
    @GameTest(template = "empty", batch = "nozarashi_stays_cut", timeoutTicks = 50)
    public static void theBrutalCutStillPushes(GameTestHelper h) { thrown(h, 1, 5, (far, blocks) -> h.assertTrue(far > .5, "Only " + far)); }

    // ---- A-3: what is refused until the blow lands ----
    private static void refused(GameTestHelper h, int slot, int lands) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var t = target(h, p, 3, -3); var d = data(p); cast(p, slot); int other = slot == 1 ? 2 : 1;
        Runnable locked = () -> {
            h.assertTrue(NozarashiTechniqueService.winding(p), "Free already");
            cast(p, other); cast(p, 3); h.assertTrue(!NozarashiTechniqueService.eyepatchActive(p) && (other == 1 ? d.getStatus().getTechniqueSlot1CooldownTicks() : d.getStatus().getTechniqueSlot2CooldownTicks()) == 0, "Another technique went out");
            h.assertTrue(TechniqueProgression.refusal(p, d, other).map(x -> x.reason() == TechniqueRefusal.Reason.BUSY).orElse(false), "Not refused as busy");
            var blow = new AttackEntityEvent(p, t); MinecraftForge.EVENT_BUS.post(blow); h.assertTrue(blow.isCanceled(), "A plain blow went out");
            h.assertTrue(!DodgeService.request(p, d, 1, 0) && !GuardService.eligible(p, d), "He dodged or guarded"); GuardService.request(p, d, true); h.assertTrue(!d.getGuard().active(), "He guarded");
        };
        locked.run(); h.runAfterDelay(lands - 1, locked);
        h.runAfterDelay(lands + 1, () -> {
            h.assertTrue(!NozarashiTechniqueService.winding(p), "Still held after the damage"); var blow = new AttackEntityEvent(p, t); MinecraftForge.EVENT_BUS.post(blow);
            h.assertTrue(!blow.isCanceled() && GuardService.eligible(p, d) && TechniqueProgression.refusal(p, d, other).isEmpty(), "Something is still refused"); d.getResources().fillStamina(); h.assertTrue(DodgeService.request(p, d, 1, 0), "He cannot dodge yet"); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "nozarashi_lock_cut", timeoutTicks = 40)
    public static void nothingElseUntilTheCutLands(GameTestHelper h) { refused(h, 1, 5); }
    @GameTest(template = "empty", batch = "nozarashi_lock_kendo", timeoutTicks = 40)
    public static void nothingElseUntilTheKendoLands(GameTestHelper h) { refused(h, 4, 12); }

    // ---- what ends it before the blow ----
    private static void interrupted(GameTestHelper h, int slot, int when, Consumer<FakePlayer> how) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE); live(h, p); var t = target(h, p, 0, 2.6); var ground = p.blockPosition().offset(0, -1, 3); float full = data(p).getResources().getCurrentReiatsu(); cast(p, slot); int warning = slot == 4 ? AreaWarnings.of(p).id() : 0; h.runAfterDelay(when, () -> how.accept(p));
        h.runAfterDelay(20, () -> {
            var ends = ages(told, NozarashiArtS2C.END); h.assertTrue(!hurt(t) && ages(told, NozarashiArtS2C.HIT).isEmpty() && !h.getLevel().getBlockState(ground).isAir(), "The blow went out: " + t.getHealth());
            h.assertTrue(ends.size() == 1 && ends.get(0) >= when && ends.get(0) <= when + 1 && NozarashiArtService.running(p) == 0 && !NozarashiTechniqueService.winding(p) && AreaWarnings.open(warning) == null, "END " + ends);
            h.assertTrue(data(p).getStatus().getTechniqueSlot1CooldownTicks() + data(p).getStatus().getTechniqueSlot4CooldownTicks() > 0 || full == 0, "The cost came back"); done(h, p, told, t);
        });
    }
    @GameTest(template = "empty", batch = "nozarashi_stop_item", timeoutTicks = 40)
    public static void puttingTheSwordAwayStopsTheCut(GameTestHelper h) { interrupted(h, 1, 3, p -> p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY)); }
    @GameTest(template = "empty", batch = "nozarashi_stop_stun", timeoutTicks = 40)
    public static void aStunStopsTheKendo(GameTestHelper h) { interrupted(h, 4, 9, p -> { var tag = new CompoundTag(); tag.putInt("breakTicks", 30); data(p).getGuard().load(tag); }); }
    @GameTest(template = "empty", batch = "nozarashi_stop_form", timeoutTicks = 40)
    public static void changingFormStopsTheKendo(GameTestHelper h) { interrupted(h, 4, 6, p -> MinecraftForge.EVENT_BUS.post(new com.bleachmod.common.events.BleachEvents.FormChangeEvent(p, "zanpakuto", "sealed", "zanpakuto", "shikai"))); }

    /** The ground opens with the damage, and not before (B-2). */
    @GameTest(template = "empty", batch = "nozarashi_crater", timeoutTicks = 40)
    public static void theGroundOpensWithTheDamage(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE); live(h, p); var ground = p.blockPosition().offset(0, -1, 3); cast(p, 1);
        h.runAfterDelay(4, () -> h.assertTrue(!h.getLevel().getBlockState(ground).isAir(), "The crater came first")); h.runAfterDelay(6, () -> { h.assertTrue(h.getLevel().getBlockState(ground).isAir(), "No crater"); done(h, p, told); });
    }

    // ---- 2. the weight ----
    @GameTest(template = "empty", batch = "nozarashi_pressure", timeoutTicks = 40)
    public static void pressureActsAtOnceAndNamesWhoItHolds(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var near = target(h, p, 0, 4); var behind = target(h, p, -3, -4); var far = target(h, p, 0, 7); cast(p, 2);
        for (var t : List.of(near, behind)) h.assertTrue(t.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() == 60 && t.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 1 && t.getEffect(MobEffects.WEAKNESS).getAmplifier() == 0 && !hurt(t), "The weight changed"); h.assertTrue(!far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !NozarashiTechniqueService.winding(p), "Out of its six blocks");
        h.runAfterDelay(3, () -> { var hit = told.stream().filter(m -> m.task() == NozarashiArtS2C.HIT).toList(); h.assertTrue(hit.size() == 1 && hit.get(0).age() <= 1 && Set.copyOf(hit.get(0).targets()).equals(Set.of(near.getId(), behind.getId())), "Told: " + told); done(h, p, told, near, behind, far); });
    }

    // ---- 3. NZ-7 and who comes later ----
    @GameTest(template = "empty", batch = "nozarashi_drain", timeoutTicks = 80)
    public static void withoutTheEyepatchTwoReiatsuAreLostEachSecond(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var r = data(p).getResources(); float[] at = new float[2]; r.setCurrentReiatsu(60);
        h.runAfterDelay(1, () -> { at[1] = r.getCurrentReiatsu(); h.assertTrue(at[1] > 60, "With it on he recovers"); cast(p, 3); h.assertTrue(NozarashiTechniqueService.eyepatchActive(p), "Still on"); });
        h.runAfterDelay(5, () -> at[0] = r.getCurrentReiatsu());
        h.runAfterDelay(45, () -> { float lost = at[0] - r.getCurrentReiatsu(); h.assertTrue(Math.abs(lost - 4) < .11F, "Lost in two seconds: " + lost); cast(p, 3); at[0] = r.getCurrentReiatsu(); h.assertTrue(!NozarashiTechniqueService.eyepatchActive(p), "It does not go back on"); });
        h.runAfterDelay(65, () -> { h.assertTrue(r.getCurrentReiatsu() > at[0] + 4, "He does not recover with it back on"); done(h, p, told); });
    }
    @GameTest(template = "empty", batch = "nozarashi_empty", timeoutTicks = 60)
    public static void withNoReiatsuLeftItGoesBackOn(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var r = data(p).getResources(); cast(p, 3); r.setCurrentReiatsu(1);
        h.runAfterDelay(14, () -> { h.assertTrue(!NozarashiTechniqueService.eyepatchActive(p) && NozarashiTechniqueService.eyepatchView(p) == 0 && !ages(told, NozarashiArtS2C.COVERED).isEmpty(), "Told: " + told); done(h, p, told); });
    }
    private static int seen(FakePlayer p) { return SyncHelper.appearanceTag(p, data(p)).getInt("eyepatch"); }
    @GameTest(template = "empty", batch = "nozarashi_late", timeoutTicks = 60)
    public static void whoComesLaterSeesTheEyepatchAsItIs(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var r = data(p).getResources(); h.assertTrue(seen(p) == 0, "It begins on his face"); cast(p, 3); h.assertTrue(seen(p) == 3, "Off, with a full bar: " + seen(p));
        h.runAfterDelay(2, () -> r.setCurrentReiatsu(r.getMaxReiatsu() * .5F)); h.runAfterDelay(4, () -> { h.assertTrue(seen(p) == 2, "Half a bar: " + seen(p)); r.setCurrentReiatsu(r.getMaxReiatsu() * .2F); });
        h.runAfterDelay(6, () -> { h.assertTrue(seen(p) == 1, "Little left: " + seen(p)); NozarashiTechniqueService.showEyepatch(p, false); h.assertTrue(seen(p) == 5, "Hidden for everybody: " + seen(p)); cast(p, 3); h.assertTrue(seen(p) == 4, "On, and hidden: " + seen(p)); NozarashiTechniqueService.showEyepatch(p, true); h.assertTrue(seen(p) == 0, "Shown again: " + seen(p)); });
        h.runAfterDelay(8, () -> { data(p).getStatus().clearCooldowns(); cast(p, 3); h.assertTrue(seen(p) > 0, "Off again"); MinecraftForge.EVENT_BUS.post(new com.bleachmod.common.events.BleachEvents.FormChangeEvent(p, "zanpakuto", "sealed", "zanpakuto", "shikai")); h.assertTrue(seen(p) == 0, "The Shikai leaves it off"); done(h, p, told); });
    }
    /** The bonus is the one of the tick of the blow (B-4). */
    @GameTest(template = "empty", batch = "nozarashi_bonus", timeoutTicks = 60)
    public static void withoutTheEyepatchTheKendoHurtsThirtyPercentMore(GameTestHelper h) {
        var told = new ArrayList<NozarashiArtS2C>(); var p = player(h, told, Blocks.STONE_BRICKS); live(h, p); var t = target(h, p, 0, 3); cast(p, 3); cast(p, 4);
        h.runAfterDelay(14, () -> { float dealt = t.getMaxHealth() - t.getHealth(), plain = 17 * CombatBalance.formMultiplier("sealed", 100, data(p).getCharacter().getPersonalEra()); h.assertTrue(Math.abs(dealt / plain - 1.3F) < .03F, "Times " + dealt / plain); h.assertTrue(told.stream().filter(m -> m.task() == NozarashiArtS2C.KENDO).allMatch(NozarashiArtS2C::bare), "Told as if it were on"); done(h, p, told, t); });
    }
}
