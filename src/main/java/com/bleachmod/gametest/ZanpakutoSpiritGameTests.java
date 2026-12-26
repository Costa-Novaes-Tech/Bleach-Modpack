package com.bleachmod.gametest;

import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.entity.ZanpakutoSpiritEntity.Stance;
import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** B4, step 1: the two spirits as bodies with stances. In a batch of their own, so that the other tests keep their places on the grid. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class ZanpakutoSpiritGameTests {
    private static List<EntityType<ZanpakutoSpiritEntity>> both() { return List.of(ModEntities.SPIRIT_SENBONZAKURA.get(), ModEntities.SPIRIT_BENIHIME.get()); }
    private static ZanpakutoSpiritEntity spawn(GameTestHelper h, EntityType<ZanpakutoSpiritEntity> type, double x, double z) {
        var spirit = type.create(h.getLevel()); var at = h.absoluteVec(new Vec3(x, 2, z)); spirit.moveTo(at.x, at.y, at.z, 0, 0); spirit.setNoGravity(true); h.getLevel().addFreshEntity(spirit); return spirit;
    }

    @GameTest(batch = "zanpakuto_spirits", template = "empty")
    public static void spiritsAreBornStillAndWithTheirOwnSize(GameTestHelper h) {
        for (var type : both()) {
            var spirit = spawn(h, type, 1.5, 1.5); boolean doll = type == ModEntities.SPIRIT_BENIHIME.get();
            h.assertTrue(spirit.isAddedToWorld() && spirit.isAlive() && spirit.getStance() == Stance.IDLE && spirit.isBenihime() == doll, "Spirit was not born idle");
            h.assertTrue(Math.abs(spirit.getBbHeight() - (doll ? 1.95F : 2.1F)) < .001F && Math.abs(spirit.getBbWidth() - (doll ? .6F : .7F)) < .001F, "Hair and sleeves changed the body that can be hit");
            h.assertTrue(!type.canSerialize() && !spirit.save(new CompoundTag()), "Spirit would be written into the chunk"); spirit.discard();
        }
        h.succeed();
    }
    @GameTest(batch = "zanpakuto_spirits", template = "empty", timeoutTicks = 120)
    public static void attackAndNameEndByThemselves(GameTestHelper h) {
        var cut = spawn(h, both().get(0), 1.5, 1.5); var named = spawn(h, both().get(1), 3.5, 1.5); long now = h.getLevel().getGameTime(); cut.setStance(Stance.ATTACK); named.setStance(Stance.NAME);
        h.assertTrue(cut.getStance() == Stance.ATTACK && cut.getStanceSince() == now && named.getStance() == Stance.NAME, "Stance or its beginning was not published");
        h.runAfterDelay(Stance.ATTACK.ticks / 2, () -> h.assertTrue(cut.getStance() == Stance.ATTACK && cut.getStanceSince() == now, "The attack was cut short"));
        h.runAfterDelay(Stance.ATTACK.ticks + 3, () -> h.assertTrue(cut.getStance() == Stance.GUARD && named.getStance() == Stance.NAME, "The attack must go home to the guard"));
        h.runAfterDelay(Stance.NAME.ticks + 3, () -> { h.assertTrue(named.getStance() == Stance.IDLE, "After the name she stands"); cut.discard(); named.discard(); h.succeed(); });
    }
    @GameTest(batch = "zanpakuto_spirits", template = "empty", timeoutTicks = 80)
    public static void walkStanceReallyWalksAndStops(GameTestHelper h) {
        for (int x = 0; x < 4; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE); // feet on the ground, as in the game
        var spirit = spawn(h, both().get(0), 1.5, .5); spirit.setNoGravity(false); var from = spirit.position(); spirit.setStance(Stance.WALK); var stopped = new Vec3[1];
        h.runAfterDelay(20, () -> { double far = spirit.position().distanceTo(from); h.assertTrue(far > .8 && far < 2, "Slow steps expected, walked " + far); spirit.setStance(Stance.IDLE); });
        h.runAfterDelay(35, () -> stopped[0] = spirit.position());
        h.runAfterDelay(45, () -> { h.assertTrue(stopped[0].distanceTo(spirit.position()) < .02, "Idle spirit kept moving"); spirit.discard(); h.succeed(); });
    }
    @GameTest(batch = "zanpakuto_spirits", template = "empty")
    public static void stanceSurvivesSaveAndLoad(GameTestHelper h) {
        for (var type : both()) for (var stance : Stance.values()) {
            var spirit = spawn(h, type, 1.5, 1.5); spirit.setStance(stance); var tag = spirit.saveWithoutId(new CompoundTag()); tag.putLong("SpiritStanceTicks", 11); spirit.discard();
            var again = type.create(h.getLevel()); again.load(tag);
            h.assertTrue(again.getStance() == stance && h.getLevel().getGameTime() - again.getStanceSince() == 11, "Lost " + stance);
        }
        var odd = both().get(0).create(h.getLevel()); var tag = odd.saveWithoutId(new CompoundTag()); tag.putString("SpiritStance", "dancing"); tag.remove("SpiritStanceTicks"); odd.load(tag);
        h.assertTrue(odd.getStance() == Stance.IDLE, "Unknown stance must be read as idle"); h.succeed();
    }
    @GameTest(batch = "zanpakuto_spirits", template = "empty")
    public static void spiritsNeitherHurtNorAreHurt(GameTestHelper h) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "SpiritTest")); player.setPos(h.absoluteVec(new Vec3(1.5, 2, 2.5))); var source = h.getLevel().damageSources();
        for (var type : both()) {
            var spirit = spawn(h, type, 1.5, 1.5); float life = spirit.getHealth(), own = player.getHealth();
            for (var blow : List.of(source.playerAttack(player), source.magic(), source.lava(), source.fall(), source.explosion(null, null))) h.assertTrue(!spirit.hurt(blow, 100) && spirit.getHealth() == life, "Hurt by " + blow.getMsgId());
            h.assertTrue(!spirit.doHurtTarget(player) && !spirit.canAttack(player) && !spirit.canBeSeenAsEnemy() && !spirit.isPushable() && player.getHealth() == own, "Spirit takes part in the fight");
            spirit.kill(); h.assertTrue(!spirit.isAlive(), "The command to kill must still remove it"); spirit.discard();
        }
        h.succeed();
    }
    @GameTest(batch = "zanpakuto_spirits", template = "empty")
    public static void devCommandCallsPosesAndClears(GameTestHelper h) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "SpiritDev")); var at = h.absoluteVec(new Vec3(1.5, 60, 1.5)); player.setPos(at); // far above the other tests
        var source = player.createCommandSourceStack().withSuppressedOutput(); var commands = h.getLevel().getServer().getCommands(); java.util.function.Supplier<List<ZanpakutoSpiritEntity>> near = () -> h.getLevel().getEntitiesOfClass(ZanpakutoSpiritEntity.class, player.getBoundingBox().inflate(12));
        h.assertTrue(run(commands, source.withPermission(0), "bleachdev spirit summon benihime") == 0 && near.get().isEmpty(), "Anyone could call a spirit"); source = source.withPermission(2);
        run(commands, source, "bleachdev spirit summon benihime guard"); run(commands, source, "bleachdev spirit summon senbonzakura"); run(commands, source, "bleachdev spirit summon benihime"); h.assertTrue(near.get().size() == 2, "One of each expected");
        run(commands, source, "bleachdev spirit pose attack"); h.assertTrue(near.get().stream().allMatch(s -> s.getStance() == Stance.ATTACK), "Pose was not applied");
        run(commands, source, "bleachdev spirit pose nothing"); run(commands, source, "bleachdev spirit summon zangetsu"); h.assertTrue(near.get().size() == 2 && near.get().stream().allMatch(s -> s.getStance() == Stance.ATTACK), "A wrong word changed something");
        near.get().forEach(ZanpakutoSpiritEntity::discard); h.assertTrue(near.get().isEmpty(), "Spirits stayed"); h.succeed();
    }
    private static int run(net.minecraft.commands.Commands commands, net.minecraft.commands.CommandSourceStack source, String text) { return commands.performPrefixedCommand(source, text); }
}
