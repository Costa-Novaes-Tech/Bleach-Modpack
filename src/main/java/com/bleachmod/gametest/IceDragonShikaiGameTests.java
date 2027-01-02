package com.bleachmod.gametest;

import com.bleachmod.common.data.*;
import com.bleachmod.common.network.s2c.BladeArtS2C;
import com.bleachmod.common.technique.*;
import com.bleachmod.common.visual.IceDragonPath;
import com.bleachmod.entity.IceDragonEntity;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** The ice dragon of the Shikai: what the clients are told about it, and that its picture is where the rule is. */
@GameTestHolder("bleachmod") @PrefixGameTestTemplate(false)
public final class IceDragonShikaiGameTests {
    private static PlayerData data(FakePlayer p) { return PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")); }
    private static FakePlayer player(GameTestHelper h, List<BladeArtS2C> told) {
        var id = UUID.randomUUID(); var p = new FakePlayer(h.getLevel(), new GameProfile(id, "Drag" + id.toString().substring(0, 8))); var at = h.absolutePos(new BlockPos(2, 2, 2));
        p.setPos(at.getX() + .5, h.getLevel().getMaxBuildHeight() - 50, at.getZ() + .5); p.setYRot(0); p.setXRot(0); p.setNoGravity(true); p.setOnGround(true); GameTestStage.around(h, p.position(), 32);
        var d = data(p); d.initializeShinigami(); d.getCharacter().bindZanpakuto("hyorinmaru"); d.getCharacter().preserveLegacyTechniques(); d.getSkills().get("zanpakuto").setLevel(2); d.getCharacter().grantOwnedKit();
        d.getCharacter().unlockForm("shikai"); d.getCharacter().setMastery("zanpakuto", "shikai", 100); d.getCharacter().setActiveForm("zanpakuto", "shikai"); p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HYORINMARU.get()));
        BladeArtService.watch(p, told::add); h.onEachTick(() -> HyorinmaruTechniqueService.tick(p, data(p))); return p;
    }
    private static Husk target(GameTestHelper h, FakePlayer p, double z) {
        var t = EntityType.HUSK.create(h.getLevel()); t.setPos(p.position().add(0, 0, z)); t.setNoAi(true); t.setNoGravity(true); t.setSilent(true); t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); t.setHealth(200); h.getLevel().addFreshEntity(t); return t;
    }
    private static IceDragonEntity sent(GameTestHelper h, FakePlayer p) {
        TechniqueService.executeSlot(p, data(p), 1); var all = h.getLevel().getEntitiesOfClass(IceDragonEntity.class, p.getBoundingBox().inflate(4)); h.assertTrue(all.size() == 1, "Dragons sent: " + all.size()); return all.get(0);
    }
    private static List<BladeArtS2C> of(List<BladeArtS2C> told, int task) { return told.stream().filter(m -> m.task() == task).toList(); }
    private static void done(GameTestHelper h, FakePlayer p, List<BladeArtS2C> told, Entity... targets) {
        for (var m : told) h.assertTrue(m.valid(), "The client would drop " + m); HyorinmaruTechniqueService.cancel(p); BladeArtService.watch(p, null); for (var t : targets) t.discard(); h.succeed();
    }

    @GameTest(template = "empty", batch = "ice_dragon_whole", timeoutTicks = 50)
    public static void dragonTellsWhereItBeganAndEachBlowOnItsTick(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var start = p.position(); var near = target(h, p, 5); var far = target(h, p, 12); var dragon = sent(h, p); var hurt = new HashMap<Integer, Integer>();
        h.onEachTick(() -> { for (var t : List.of(near, far)) if (t.getHealth() < t.getMaxHealth()) hurt.putIfAbsent(t.getId(), dragon.tickCount); });
        h.runAfterDelay(4, () -> { p.setPos(start.add(3, 0, 0)); p.setYRot(120); }); // it does not follow who sent it
        h.runAfterDelay(30, () -> {
            var first = told.isEmpty() ? null : told.get(0); h.assertTrue(first != null && first.task() == BladeArtS2C.DRAGON && first.age() == 0 && first.yaw() == 0 && first.from().equals(start), "Began with: " + first);
            var hits = of(told, BladeArtS2C.HIT); h.assertTrue(hits.size() == 2 && hits.get(0).targets().equals(List.of(near.getId())) && hits.get(1).targets().equals(List.of(far.getId())), "HIT: " + hits);
            h.assertTrue(Math.abs(hits.get(0).age() - hurt.get(near.getId())) <= 1 && Math.abs(hits.get(1).age() - hurt.get(far.getId())) <= 1, "Told at " + hits.get(0).age() + ", " + hits.get(1).age() + "; hurt at " + hurt);
            h.assertTrue(of(told, BladeArtS2C.END).isEmpty() && BladeArtService.running(p) == 0 && dragon.isRemoved(), "END: " + of(told, BladeArtS2C.END)); done(h, p, told, near, far);
        });
    }
    @GameTest(template = "empty", batch = "ice_dragon_line", timeoutTicks = 50)
    public static void drawnHeadIsWhereTheRuleHurts(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var start = p.position(); var dragon = sent(h, p); int[] seen = {0}; var wrong = new ArrayList<String>();
        h.onEachTick(() -> { int t = dragon.tickCount; if (dragon.isRemoved() || t < 5) return; seen[0]++; var head = IceDragonPath.head(t); double off = Math.sqrt(Math.pow(start.x - dragon.getX(), 2) + Math.pow(start.z + head.y - dragon.getZ(), 2) + Math.pow(start.y + head.z - dragon.getY(), 2)); if (off > IceDragonEntity.SHIKAI_HIT_RADIUS) wrong.add(t + ": " + off); });
        h.runAfterDelay(30, () -> { h.assertTrue(seen[0] >= 16 && wrong.isEmpty(), "Seen on " + seen[0] + " ticks, away on " + wrong); done(h, p, told); });
    }
    @GameTest(template = "empty", batch = "ice_dragon_wall", timeoutTicks = 50)
    public static void wallStopsTheDragonAndItIsTold(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var wall = new ArrayList<BlockPos>(); for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) wall.add(p.blockPosition().offset(x, y, 8)); for (var at : wall) h.getLevel().setBlock(at, Blocks.STONE.defaultBlockState(), 2);
        var behind = target(h, p, 10); sent(h, p);
        h.runAfterDelay(30, () -> { for (var at : wall) h.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2); var ends = of(told, BladeArtS2C.END); h.assertTrue(ends.size() == 1 && ends.get(0).age() >= 8 && ends.get(0).age() <= 10 && behind.getHealth() == behind.getMaxHealth(), "END: " + ends + ", behind " + behind.getHealth()); done(h, p, told, behind); });
    }
    @GameTest(template = "empty", batch = "ice_dragon_sealed", timeoutTicks = 50)
    public static void lettingGoOfTheShikaiEndsTheDragon(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var foe = target(h, p, 12); sent(h, p); h.runAfterDelay(6, () -> data(p).getCharacter().setActiveForm("zanpakuto", "sealed"));
        h.runAfterDelay(30, () -> { var ends = of(told, BladeArtS2C.END); h.assertTrue(ends.size() == 1 && ends.get(0).age() <= 8 && of(told, BladeArtS2C.HIT).isEmpty() && foe.getHealth() == foe.getMaxHealth(), "END: " + ends); done(h, p, told, foe); });
    }
    @GameTest(template = "empty", batch = "ice_dragon_death", timeoutTicks = 50)
    public static void deathOfItsOwnerEndsTheDragon(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var foe = target(h, p, 12); var dragon = sent(h, p); h.runAfterDelay(6, () -> p.setHealth(0));
        h.runAfterDelay(30, () -> { var ends = of(told, BladeArtS2C.END); h.assertTrue(dragon.isRemoved() && ends.size() == 1 && ends.get(0).age() <= 8 && of(told, BladeArtS2C.HIT).isEmpty() && foe.getHealth() == foe.getMaxHealth(), "END: " + ends + ", gone " + dragon.isRemoved()); done(h, p, told, foe); });
    }
    /** Two at once, side by side: each one is told apart, with its own blows. */
    @GameTest(template = "empty", batch = "ice_dragon_two", timeoutTicks = 50)
    public static void dragonsOfTwoOwnersAreToldApart(GameTestHelper h) {
        var toldA = new ArrayList<BladeArtS2C>(); var toldB = new ArrayList<BladeArtS2C>(); var a = player(h, toldA); var b = player(h, toldB); b.setPos(a.position().add(6, 0, 0)); var foeA = target(h, a, 8); var foeB = target(h, b, 8);
        TechniqueService.executeSlot(a, data(a), 1); TechniqueService.executeSlot(b, data(b), 1);
        h.runAfterDelay(30, () -> {
            var hitsA = of(toldA, BladeArtS2C.HIT); var hitsB = of(toldB, BladeArtS2C.HIT); h.assertTrue(hitsA.size() == 1 && hitsB.size() == 1 && hitsA.get(0).targets().equals(List.of(foeA.getId())) && hitsB.get(0).targets().equals(List.of(foeB.getId())), "HIT: " + hitsA + " and " + hitsB);
            h.assertTrue(hitsA.get(0).id() != hitsB.get(0).id() && toldA.stream().allMatch(m -> m.owner() == a.getId()) && toldB.stream().allMatch(m -> m.owner() == b.getId()) && of(toldA, BladeArtS2C.END).isEmpty() && of(toldB, BladeArtS2C.END).isEmpty(), "One was told as the other");
            HyorinmaruTechniqueService.cancel(b); BladeArtService.watch(b, null); foeB.discard(); done(h, a, toldA, foeA);
        });
    }
    /** Only the single dragon of the Shikai is a picture apart: every other size keeps its model. */
    @GameTest(template = "empty", batch = "ice_dragon_sizes", timeoutTicks = 20)
    public static void onlyTheShikaiDragonLeavesItsModel(GameTestHelper h) {
        var told = new ArrayList<BladeArtS2C>(); var p = player(h, told); var dragon = com.bleachmod.registry.ModEntities.ICE_DRAGON.get().create(h.getLevel()); var ahead = new net.minecraft.world.phys.Vec3(0, 0, 1);
        dragon.configure(p, ahead, false); h.assertTrue(dragon.isShikai() && !dragon.isManifestation(), "Shikai: " + dragon.getPhantomSize());
        dragon.configure(p, ahead, true); h.assertTrue(!dragon.isShikai() && !dragon.isManifestation() && dragon.getPhantomSize() == IceDragonEntity.BANKAI_SIZE, "Bankai: " + dragon.getPhantomSize());
        dragon.configureStationary(p, p.position(), 0, 20); h.assertTrue(!dragon.isShikai() && dragon.isManifestation(), "Hydra: " + dragon.getPhantomSize());
        dragon.configureAssault(p, 32); h.assertTrue(!dragon.isShikai() && dragon.isAssault(), "Assault: " + dragon.getPhantomSize()); done(h, p, told);
    }
}
