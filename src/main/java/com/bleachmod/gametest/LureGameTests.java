package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.order.LureService;
import com.bleachmod.common.order.OrderEligibility;
import com.bleachmod.common.order.OrderHooks;
import com.bleachmod.common.order.lure.LureEvent;
import com.bleachmod.common.order.lure.LureRules;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.quest.MissionDifficulty;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.spawn.HollowSpawner;
import com.bleachmod.entity.StoryMenosEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Hollow lure: refusals, waves, owner-only hunting, the Menos and the endings. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class LureGameTests {
    private static final int FLOOR = 24;

    private static BlockPos floor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos base = new BlockPos(origin.getX(), level.getMaxBuildHeight() - 14, origin.getZ());
        GameTestStage.around(helper, net.minecraft.world.phys.Vec3.atCenterOf(base), FLOOR);
        for (int x = -FLOOR; x <= FLOOR; x++)
            for (int z = -FLOOR; z <= FLOOR; z++) level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
        return base.above();
    }

    private static void clearFloor(GameTestHelper helper, BlockPos at) {
        for (int x = -FLOOR; x <= FLOOR; x++)
            for (int z = -FLOOR; z <= FLOOR; z++) helper.getLevel().setBlock(at.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 2);
    }

    private static FakePlayer player(ServerLevel level, BlockPos at, boolean shinigami) {
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "lure-test"));
        PlayerData data = data(player);
        if (shinigami) data.initializeShinigami();
        else data.initializeQuincy();
        data.getPlayerQuestData().getOrCreateProgress(OrderEligibility.LURE_UNLOCK_KEY).setStatus(QuestStatus.SUCCESS);
        player.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        return player;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerCapability.get(player).orElseThrow(IllegalStateException::new);
    }

    private static ItemStack lures(FakePlayer player) {
        ItemStack stack = new ItemStack(ModItems.HOLLOW_LURE.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    /** Holds use to the end, as the server sees it. */
    private static void crush(FakePlayer player, ItemStack stack) {
        stack.use(player.level(), player, InteractionHand.MAIN_HAND);
        stack.finishUsingItem(player.level(), player);
        player.stopUsingItem();
    }

    private static String why(ServerPlayer player) {
        var refusal = LureService.refusal(player, true);
        return "refusal=" + (refusal == null ? "none" : refusal.getString()) + " difficulty=" + player.level().getDifficulty()
                + " confirmed=" + data(player).getOrders().lureConfirmed;
    }

    private static void refused(GameTestHelper helper, FakePlayer player, String why) {
        ItemStack stack = lures(player);
        crush(player, stack);
        helper.assertTrue(stack.getCount() == 3 && !LureService.isActive(player), "Refused use must keep the item: " + why);
    }

    private static LureEvent run(LureEvent event, int ticks) {
        for (int i = 0; i < ticks; i++) event.tick();
        return event;
    }

    private static List<Mob> spawnFirstWave(GameTestHelper helper, FakePlayer player) {
        boolean started = LureService.start(player);
        helper.assertTrue(started, "Lure must start: " + why(player));
        run(LureService.event(player), 25);
        List<Mob> mobs = new ArrayList<>(LureService.event(player).hollows());
        helper.assertTrue(mobs.size() == LureRules.wave(0).size(), "First wave size, got " + mobs.size());
        return mobs;
    }

    @GameTest(template = "empty", batch = "lure_rules")
    public static void refusalsKeepTheLureAndConfirmationIsAskedOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = floor(helper);

        FakePlayer player = player(level, at, true);
        refused(helper, player, "not confirmed");
        OrderHooks.LURE.confirm(player);
        helper.assertTrue(data(player).getOrders().lureConfirmed, "Confirmation must be stored");

        FakePlayer quincy = player(level, at, false);
        data(quincy).getOrders().lureConfirmed = true;
        refused(helper, quincy, "not a Shinigami");
        helper.assertTrue(!LureService.start(quincy), "The command keeps the race rule");

        FakePlayer locked = player(level, at, true);
        data(locked).getOrders().lureConfirmed = true;
        data(locked).getPlayerQuestData().getOrCreateProgress(OrderEligibility.LURE_UNLOCK_KEY).setStatus(QuestStatus.ACCEPTED);
        refused(helper, locked, "mission not completed");

        Quest combat = null;
        for (int i = 1; i <= 30 && combat == null; i++) {
            Quest quest = QuestRegistry.getQuest("shinigami_substitute:" + i);
            if (quest != null && quest.isStory() && MissionDifficultyService.isCombatMission(quest)) combat = quest;
        }
        helper.assertTrue(combat != null, "No combat story mission found");
        var progress = data(player).getPlayerQuestData().getOrCreateProgress(combat.getQuestKey());
        progress.setStatus(QuestStatus.ACCEPTED);
        progress.setEncounterStarted(true);
        refused(helper, player, "combat mission in progress");
        progress.setEncounterStarted(false);
        progress.setStatus(QuestStatus.SUCCESS);

        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        FakePlayer away = player(nether, new BlockPos(0, 80, 0), true);
        data(away).getOrders().lureConfirmed = true;
        refused(helper, away, "outside the Overworld");

        var before = level.getDifficulty();
        level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
        try {
            refused(helper, player, "Peaceful");
        } finally {
            level.getServer().setDifficulty(before, true);
        }

        var option = LureService.enabled;
        LureService.enabled = () -> false;
        try {
            refused(helper, player, "server option off");
            helper.assertTrue(!LureService.start(player), "The command respects the server option");
        } finally {
            LureService.enabled = option;
        }

        ItemStack stack = lures(player);
        crush(player, stack);
        helper.assertTrue(stack.getCount() == 2 && LureService.isActive(player), "Confirmed use consumes one and starts: count="
                + stack.getCount() + " active=" + LureService.isActive(player) + " " + why(player));
        crush(player, stack);
        helper.assertTrue(stack.getCount() == 2, "A running lure refuses a second one");
        LureService.abort(player);

        FakePlayer command = player(level, at, true);
        data(command).getPlayerQuestData().getOrCreateProgress(OrderEligibility.LURE_UNLOCK_KEY).setStatus(QuestStatus.ACCEPTED);
        helper.assertTrue(LureService.start(command), "The command skips the unlock mission and the confirmation");
        LureService.abort(command);
        clearFloor(helper, at);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "lure_waves")
    public static void wavesGrowWithKillsAndKeepTheCap(GameTestHelper helper) {
        BlockPos at = floor(helper);
        FakePlayer player = player(helper.getLevel(), at, true);
        String quests = data(player).getPlayerQuestData().save().toString();
        List<Mob> wave = spawnFirstWave(helper, player);
        LureEvent event = LureService.event(player);
        for (Mob mob : wave) helper.assertTrue(player.getUUID().equals(mob.getPersistentData().getUUID(HollowSpawner.TAG_LURE_OWNER))
                && HollowSpawner.orderId(mob) == null, "Lure tags, and no order credit");

        for (int i = 0; i < 600; i++) {
            event.tick();
            helper.assertTrue(event.hollows().size() <= LureEvent.MAX_ALIVE, "Alive over the cap: " + event.hollows().size());
        }
        helper.assertTrue(event.hollows().size() == LureEvent.MAX_ALIVE, "Unkilled waves fill up to the cap, got " + event.hollows().size());

        event.hollows().get(0).kill(); // Not the user's kill.
        run(event, 1);
        helper.assertTrue(event.kills() == 0, "Only the user's kills score");

        for (Mob mob : new ArrayList<>(event.hollows())) mob.hurt(player.damageSources().playerAttack(player), 10000);
        helper.assertTrue(event.kills() == 5 && event.hollows().isEmpty(), "Kills counted, got " + event.kills());
        event.setKills(10);
        run(event, 45);
        helper.assertTrue(event.hollows().size() == LureRules.wave(10).size() && LureRules.wave(10).size() > LureRules.wave(0).size(),
                "Bigger wave after kills, got " + event.hollows().size());

        for (int x = -FLOOR; x <= FLOOR; x++)
            for (int z = -FLOOR; z <= FLOOR; z++)
                helper.assertTrue(helper.getLevel().getBlockState(at.offset(x, -1, z)).is(Blocks.STONE), "A block was broken");
        helper.assertTrue(quests.equals(data(player).getPlayerQuestData().save().toString()), "Quest progress changed");
        LureService.abort(player);
        clearFloor(helper, at);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "lure_targets")
    public static void lureHollowsOnlyHuntTheUser(GameTestHelper helper) {
        BlockPos at = floor(helper);
        FakePlayer player = player(helper.getLevel(), at, true);
        FakePlayer other = player(helper.getLevel(), at.offset(2, 0, 0), true);
        var villager = EntityType.VILLAGER.create(helper.getLevel());
        villager.moveTo(at.getX() + 1.5, at.getY(), at.getZ() + 1.5, 0, 0);
        helper.getLevel().addFreshEntity(villager);
        for (Mob mob : spawnFirstWave(helper, player)) {
            helper.assertTrue(mob.getTarget() == player, "Lure Hollow must target its user");
            mob.setTarget(other);
            mob.setTarget(villager);
            helper.assertTrue(mob.getTarget() == player, "Another target was accepted");
            var source = mob.damageSources().mobAttack(mob);
            helper.assertTrue(!ForgeHooks.onPlayerAttack(other, source, 4), "Another player can be hurt");
            helper.assertTrue(ForgeHooks.onPlayerAttack(player, source, 4), "The user must be hurtable");
            float health = villager.getHealth();
            mob.doHurtTarget(villager);
            helper.assertTrue(villager.getHealth() == health, "A bystander was hurt");
        }
        villager.discard();
        LureService.abort(player);
        clearFloor(helper, at);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "lure_menos")
    public static void menosNeverOnEasyAndComesAfterTheSkyCracksOnNormal(GameTestHelper helper) {
        helper.assertTrue(LureRules.menosChance(5, MissionDifficulty.NORMAL) == 0
                && LureRules.menosChance(6, MissionDifficulty.NORMAL) > 0
                && LureRules.menosChance(100, MissionDifficulty.HARD) == .6
                && LureRules.menosChance(100, MissionDifficulty.EASY) == 0, "Menos chance table");
        BlockPos at = floor(helper);

        FakePlayer easy = player(helper.getLevel(), at, true);
        data(easy).getPlayerQuestData().setMissionDifficulty(MissionDifficulty.EASY);
        spawnFirstWave(helper, easy);
        LureEvent event = LureService.event(easy);
        event.setKills(20);
        event.setRandom(() -> 0);
        event.setRemainingTicks(1);
        event.tick();
        helper.assertTrue(!LureService.isActive(easy) && event.skyCrackAt() < 0 && event.menos() == null, "No Menos on Easy");
        LureService.abort(easy);

        FakePlayer player = player(helper.getLevel(), at, true);
        List<Mob> wave = spawnFirstWave(helper, player);
        event = LureService.event(player);
        event.setKills(6);
        event.setRandom(() -> 0);
        event.setRemainingTicks(1);
        event.tick();
        helper.assertTrue(event.phase() == LureStateS2C.Phase.SKY_CRACK, "The sky must crack first, got " + event.phase());
        for (Mob mob : wave) helper.assertTrue(mob.isNoAi() && mob.getTarget() == null, "Hollows stop and look up");
        run(event, LureEvent.SKY_CRACK_TICKS - 1);
        helper.assertTrue(event.phase() == LureStateS2C.Phase.SKY_CRACK && event.menos() == null, "Ten seconds to flee");
        event.tick();
        StoryMenosEntity menos = event.menos();
        helper.assertTrue(event.phase() == LureStateS2C.Phase.MENOS && menos != null, "The Menos arrives after the warning");
        helper.assertTrue(menos.canTarget(player) && !menos.canTarget(player(helper.getLevel(), at.offset(3, 0, 0), true)),
                "The Menos hunts only the user");
        helper.assertTrue(menos.getPersistentData().getString(com.bleachmod.Reference.TAG_QUEST_KEY).isEmpty(), "No quest key");
        String quests = data(player).getPlayerQuestData().save().toString();
        menos.hurt(player.damageSources().playerAttack(player), 100000);
        helper.assertTrue(!LureService.isActive(player), "Defeat ends the lure");
        helper.assertTrue(player.getInventory().countItem(ModItems.MASK_FRAGMENT.get()) == LureEvent.MENOS_FRAGMENTS, "Menos reward");
        helper.assertTrue(quests.equals(data(player).getPlayerQuestData().save().toString()), "Quest progress changed");
        LureService.abort(player);
        menos.discard();
        clearFloor(helper, at);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "lure_room")
    public static void leavingCancelsTheMenosAndNoRoomCancelsQuietly(GameTestHelper helper) {
        BlockPos at = floor(helper);
        FakePlayer player = player(helper.getLevel(), at, true);
        List<Mob> wave = spawnFirstWave(helper, player);
        LureEvent event = LureService.event(player);
        LureService.forceMenos(player);
        helper.assertTrue(event.phase() == LureStateS2C.Phase.SKY_CRACK, "forceMenos cracks the sky");
        player.moveTo(player.getX() + LureEvent.LEAVE_DISTANCE + 5, player.getY(), player.getZ(), 0, 0);
        run(event, LureEvent.SKY_CRACK_TICKS + 1);
        helper.assertTrue(!LureService.isActive(player) && event.menos() == null, "Leaving cancels the Menos");
        helper.assertTrue(wave.stream().allMatch(Mob::isRemoved), "Leaving removes the Hollows");

        for (int x = -FLOOR; x <= FLOOR; x++)
            for (int z = -FLOOR; z <= FLOOR; z++) helper.getLevel().setBlock(at.offset(x, 5, z), Blocks.STONE.defaultBlockState(), 2);
        player.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        helper.assertTrue(LureService.start(player), "Restart");
        event = LureService.event(player);
        LureService.forceMenos(player);
        helper.assertTrue(!LureService.isActive(player) && event.skyCrackAt() < 0, "No room: cancel quietly");
        LureService.abort(player);
        for (int x = -FLOOR; x <= FLOOR; x++)
            for (int z = -FLOOR; z <= FLOOR; z++) helper.getLevel().setBlock(at.offset(x, 5, z), Blocks.AIR.defaultBlockState(), 2);
        clearFloor(helper, at);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "lure_end", timeoutTicks = 600)
    public static void deathLogoutDimensionAndTimeCleanEverything(GameTestHelper helper) {
        BlockPos at = floor(helper);
        FakePlayer player = player(helper.getLevel(), at, true);
        List<java.util.function.Consumer<FakePlayer>> endings = List.of(
                p -> MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(p, p.damageSources().generic())),
                p -> MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p)),
                p -> MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(p, Level.OVERWORLD, Level.NETHER)));
        for (var ending : endings) {
            List<Mob> wave = spawnFirstWave(helper, player);
            ending.accept(player);
            helper.assertTrue(!LureService.isActive(player) && wave.stream().allMatch(Mob::isRemoved), "Ending must clean at once");
        }
        List<Mob> wave = spawnFirstWave(helper, player);
        LureEvent event = LureService.event(player);
        event.setRemainingTicks(1);
        event.tick();
        helper.assertTrue(!LureService.isActive(player) && wave.stream().noneMatch(Mob::isRemoved), "Hollows linger after the time");
        helper.runAfterDelay(LureEvent.LINGER_TICKS + 10, () -> {
            helper.assertTrue(wave.stream().allMatch(Mob::isRemoved), "Hollows vanish 20 s after the end");
            helper.assertTrue(wave.stream().noneMatch(LureService::tracks), "Nothing left tracked");
            clearFloor(helper, at);
            helper.succeed();
        });
    }
}
