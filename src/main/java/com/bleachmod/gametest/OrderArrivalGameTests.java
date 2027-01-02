package com.bleachmod.gametest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.order.OrderCards;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderService;
import com.bleachmod.common.order.OrderState;
import com.bleachmod.common.order.OrderType;
import com.bleachmod.common.order.arrival.KonsoService;
import com.bleachmod.common.order.arrival.OrderArrivalDirector;
import com.bleachmod.common.spawn.HollowSpawner;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.HollowVariant;
import com.bleachmod.init.ModItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Denreishinki arrival scene, Plus soul and Konso. Scenes are driven by calling the director directly. */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class OrderArrivalGameTests {
    private static final Map<UUID, Integer> RESOLVED = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> MISSED = new ConcurrentHashMap<>();
    private static final int OUT = OrderArrivalDirector.RIFT_AT + 2 * OrderArrivalDirector.EMERGE_TICKS + 1;

    static {
        var resolve = OrderArrivalDirector.resolve;
        var miss = OrderArrivalDirector.miss;
        OrderArrivalDirector.resolve = (p, o) -> { RESOLVED.merge(o.id, 1, Integer::sum); resolve.accept(p, o); };
        OrderArrivalDirector.miss = (p, o) -> { MISSED.merge(o.id, 1, Integer::sum); miss.accept(p, o); };
    }

    private record Scene(GameTestHelper h, ServerPlayer player, OrderInstance order, BlockPos floor) {
        void tick(int times) {
            for (int i = 0; i < times; i++) OrderArrivalDirector.instance().tick(player, order);
        }

        List<Mob> hollows() { return OrderArrivalDirector.hollows(order.id); }

        /** Ends the scene and takes the floor away, so no later test finds a roof over its heightmap. */
        void end() {
            OrderArrivalDirector.instance().end(player, order);
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-22, 0, -22), floor.offset(22, 0, 22))) {
                h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static Scene scene(GameTestHelper h, OrderType type) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(1, 0, 1));
        BlockPos floor = new BlockPos(base.getX(), level.getMaxBuildHeight() - 45, base.getZ());
        GameTestStage.around(h, net.minecraft.world.phys.Vec3.atCenterOf(floor), 24);
        for (int x = -22; x <= 22; x++) {
            for (int z = -22; z <= 22; z++) {
                level.setBlockAndUpdate(floor.offset(x, 0, z), Blocks.STONE.defaultBlockState());
                for (int y = 1; y <= 5; y++) level.setBlockAndUpdate(floor.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
        ServerPlayer player = player(h, "OrderArrival");
        player.moveTo(floor.getX() + 18.5, floor.getY() + 1, floor.getZ() + .5);
        OrderInstance order = new OrderInstance();
        order.type = type;
        order.templateId = type.id() + "_01";
        order.state = OrderState.ACTIVE;
        order.arrived = true;
        order.center = floor.above();
        PlayerCapability.get(player).orElseThrow(IllegalStateException::new).getOrders().add(order);
        OrderArrivalDirector.instance().begin(player, order);
        return new Scene(h, player, order, floor);
    }

    private static ServerPlayer player(GameTestHelper h, String name) {
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        PlayerCapability.get(player).orElseThrow(IllegalStateException::new).initializeShinigami();
        return player;
    }

    /** Puts the player two blocks from the soul, looking at it. */
    private static void face(Scene scene, double distance) {
        var soul = OrderArrivalDirector.plus(scene.order.id);
        var p = scene.player;
        p.moveTo(soul.getX() + distance, soul.getY(), soul.getZ());
        Vec3 to = soul.position().add(0, 1, 0).subtract(p.getEyePosition());
        p.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        p.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
    }

    /** A pack of the given arc, out of the rift. Attributes are raised to show that only the arc counts. */
    private static List<Mob> packOfEra(Scene s, int era) {
        var data = PlayerCapability.get(s.player).orElseThrow(IllegalStateException::new);
        data.getCharacter().setPersonalEra(era);
        var bought = Map.of(com.bleachmod.common.data.AttributeData.ZANJUTSU, 60);
        int price = data.getAttributes().quote(bought);
        data.getResources().addTrainingPoints(price);
        data.getAttributes().purchase(bought, price, com.bleachmod.common.data.AttributeData.NO_CAP, data.getResources());
        s.tick(OrderArrivalDirector.RIFT_AT + 200);
        return s.hollows();
    }

    private static void checkPack(GameTestHelper h, Scene s, int era, double bruteHealth, double bruteDamage) {
        var pack = packOfEra(s, era);
        h.assertTrue(pack.size() >= 3, "Era " + era + " pack: " + pack.size());
        for (Mob mob : pack) {
            var variant = ((HollowEntity) mob).getVariant();
            double health = bruteHealth * variant.health / HollowVariant.BRUTE.health, damage = bruteDamage * variant.damage / HollowVariant.BRUTE.damage;
            h.assertTrue(Math.abs(mob.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) - health) < .01
                    && Math.abs(mob.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) - damage) < .01
                    && mob.getHealth() == mob.getMaxHealth(), "Era " + era + " " + variant.id + ": " + mob.getMaxHealth());
        }
        s.end();
    }

    @GameTest(template = "empty", batch = "orderArrivalArcOne", timeoutTicks = 200)
    public static void orderEnemiesOfTheFirstArcKeepTheirOwnNumbers(GameTestHelper h) {
        checkPack(h, scene(h, OrderType.PACK), 1, HollowVariant.BRUTE.health, HollowVariant.BRUTE.damage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalArcTwo", timeoutTicks = 200)
    public static void orderEnemiesFollowTheArcTheOwnerReached(GameTestHelper h) {
        checkPack(h, scene(h, OrderType.PACK), 2, 73, 7);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalArcSeven", timeoutTicks = 200)
    public static void orderEnemiesOfALateArcAreStrongEnoughForIt(GameTestHelper h) {
        checkPack(h, scene(h, OrderType.PACK), 7, 1000, 17);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalGillian", timeoutTicks = 200)
    public static void theGillianOrderWarnsComesOncePerDayAndPays(GameTestHelper h) {
        Scene s = scene(h, OrderType.PURIFICATION);
        OrderArrivalDirector.instance().end(s.player, s.order);
        var data = PlayerCapability.get(s.player).orElseThrow(IllegalStateException::new);
        var orders = data.getOrders();
        orders.orders.clear();
        orders.ownDevice = true;
        data.getCharacter().setPersonalEra(2);
        var template = com.bleachmod.common.order.OrderTemplateRegistry.get("gillian_01");
        long now = com.bleachmod.common.order.OrderData.DAY_TICKS * 1000;
        OrderInstance order = OrderService.offerTemplate(s.player, template, now, s.floor::above);
        h.assertTrue(order != null && "gillian".equals(OrderCards.foe(order)), "Open ground must take the Gillian");
        h.assertTrue(((net.minecraft.network.chat.contents.TranslatableContents) OrderCards.classText(order).getContents()).getKey()
                .equals("bleachmod.order.danger"), "The sheet must warn");

        // The day's only one is spent, and a save keeps it spent.
        var saved = new com.bleachmod.common.order.OrderData();
        saved.load(orders.save());
        h.assertTrue(saved.limitedToday.getOrDefault("gillian_01", 0) == 1, "Daily limit lost in the save");
        orders.orders.clear();
        for (int i = 0; i < 60; i++) {
            OrderInstance other = OrderService.offer(s.player, OrderType.PURIFICATION, now, s.floor::above);
            h.assertTrue(other != null && OrderCards.foe(other) == null, "A second Gillian on the same day");
            orders.orders.clear();
        }
        boolean again = false;
        for (int i = 1; i <= 200 && !again; i++) {
            again = OrderCards.foe(OrderService.offer(s.player, OrderType.PURIFICATION, now + i * com.bleachmod.common.order.OrderData.DAY_TICKS, s.floor::above)) != null;
            orders.orders.clear();
        }
        h.assertTrue(again, "It must come back on another day");

        orders.add(order);
        OrderService.accept(s.player, order);
        order.arrived = true;
        Scene fight = new Scene(h, s.player, order, s.floor);
        OrderArrivalDirector.instance().begin(s.player, order);
        fight.tick(OUT);
        var giants = fight.hollows();
        h.assertTrue(giants.size() == 1 && giants.get(0) instanceof com.bleachmod.entity.StoryMenosEntity && order.required == 1, "One Menos");
        Mob giant = giants.get(0);
        Vec3 facing = Vec3.directionFromRotation(0, giant.yBodyRot), toPlayer = s.player.position().subtract(giant.position()).multiply(1, 0, 1).normalize();
        h.assertTrue(facing.dot(toPlayer) > .95, "It must come out facing the player");
        h.assertTrue(giant.getMaxHealth() == 600 && giant.getHealth() == 600, "Health " + giant.getMaxHealth());
        h.assertTrue(giant.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                == com.bleachmod.entity.StoryMenosEntity.STOMP_DAMAGE, "Its own damage stays");
        OrderService.onOrderMobDeath(s.player, giant);
        h.assertTrue(order.state == OrderState.CLAIMABLE && order.spAward == 40 && order.fragmentAward == 2, "Prize " + order.spAward);
        fight.end();
        giant.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalPurification")
    public static void purificationStagesOneHollowAfterTheRift(GameTestHelper h) {
        Scene s = scene(h, OrderType.PURIFICATION);
        s.tick(OrderArrivalDirector.RIFT_AT + OrderArrivalDirector.EMERGE_TICKS - 1);
        h.assertTrue(s.hollows().isEmpty() && s.order.required == 0, "No Hollow before it steps out of the rift");
        s.tick(2);
        h.assertTrue(s.hollows().size() == 1 && s.order.required == 1, "One Hollow, required 1");
        Mob hollow = s.hollows().get(0);
        h.assertTrue(s.order.id.equals(HollowSpawner.orderId(hollow)) && s.order.actors.contains(hollow.getUUID()), "Tagged and listed");
        h.assertTrue(hollow.isNoAi() && !hollow.hurt(h.getLevel().damageSources().generic(), 2), "Not attackable while emerging");
        s.tick(OrderArrivalDirector.EMERGE_TICKS);
        h.assertTrue(!hollow.isNoAi() && !hollow.isInvulnerable() && hollow.getTarget() == s.player, "Out, and after the owner");
        s.end();
        h.assertTrue(hollow.isRemoved() && s.hollows().isEmpty(), "end() leaves nothing");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalPack")
    public static void packStagesThreeToFiveVariants(GameTestHelper h) {
        Scene s = scene(h, OrderType.PACK);
        s.tick(OUT);
        h.assertTrue(s.order.required >= 3 && s.order.required <= 5, "Required is the whole pack from the first Hollow");
        s.tick(5 * OrderArrivalDirector.RIFT_STAGGER);
        h.assertTrue(s.hollows().size() == s.order.required, "Every rift gave its Hollow: " + s.hollows().size());
        var variants = s.hollows().stream().map(m -> ((HollowEntity) m).getVariant()).distinct().count();
        h.assertTrue(variants == HollowVariant.values().length, "The pack mixes the variants");
        s.end();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalFleeing")
    public static void fleeingHollowEscapesAndMisses(GameTestHelper h) {
        Scene s = scene(h, OrderType.FLEEING);
        s.tick(OUT);
        HollowEntity hollow = (HollowEntity) s.hollows().get(0);
        h.assertTrue(hollow.getVariant() == HollowVariant.SWIFT, "SWIFT variant");
        hollow.setHealth(hollow.getMaxHealth() * .7F);
        s.tick(2);
        h.assertTrue(!OrderArrivalDirector.fleeing(s.order.id), "Fights above the threshold");
        hollow.setHealth(hollow.getMaxHealth() * .5F);
        s.tick(2);
        h.assertTrue(OrderArrivalDirector.fleeing(s.order.id) && hollow.getTarget() == null, "Flees when wounded");
        BlockPos far = s.order.center.offset(160, 0, 0);
        h.getLevel().getChunkAt(far);
        s.order.center = far;
        s.tick(1);
        h.assertTrue(MISSED.getOrDefault(s.order.id, 0) == 1 && hollow.isRemoved(), "Escaped: missed once, Hollow gone");
        s.tick(5);
        h.assertTrue(MISSED.get(s.order.id) == 1, "Missed only once");
        s.end();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalPeaceful")
    public static void peacefulRescueHasNoHollowAndTimesOut(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Difficulty before = h.getLevel().getDifficulty();
        server.setDifficulty(Difficulty.PEACEFUL, true);
        try {
            Scene s = scene(h, OrderType.PLUS_RESCUE);
            s.order.plusChainTicks = s.order.plusChainTotal = OUT + 40;
            s.tick(OUT);
            h.assertTrue(OrderArrivalDirector.plus(s.order.id) != null, "The soul is there");
            h.assertTrue(s.hollows().isEmpty() && s.order.required == 0, "No Hollow on Peaceful");
            s.tick(41);
            h.assertTrue(MISSED.getOrDefault(s.order.id, 0) == 1 && !s.order.plusTurned, "Chain out on Peaceful misses");
            s.end();
        } finally {
            server.setDifficulty(before, true);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalTurn")
    public static void brokenChainTurnsTheSoul(GameTestHelper h) {
        Scene s = scene(h, OrderType.PLUS_RESCUE);
        s.order.plusChainTicks = s.order.plusChainTotal = OUT + 40;
        s.tick(OUT);
        var soul = OrderArrivalDirector.plus(s.order.id);
        h.assertTrue(soul != null && s.hollows().size() == 1 && s.order.required == 1, "Soul and prowling Hollow");
        h.assertTrue(!soul.hurt(h.getLevel().damageSources().generic(), 5) && soul.chain() < 1F, "Soul is unharmed, chain shrinks");
        s.tick(40);
        h.assertTrue(s.order.plusTurned && s.order.required == 2 && s.order.state == OrderState.ACTIVE, "Turned, same order goes on");
        h.assertTrue(soul.isRemoved() && OrderArrivalDirector.plus(s.order.id) == null && s.hollows().size() == 2, "The soul is now a Hollow");
        Mob turned = s.hollows().get(1);
        h.assertTrue(turned.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .getModifiers().stream().anyMatch(m -> m.getAmount() == .25), "Harder than the usual one");
        List<Mob> all = List.copyOf(s.hollows());
        s.end();
        h.assertTrue(all.stream().allMatch(Mob::isRemoved), "end() leaves nothing");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalRestage")
    public static void suspendedSceneComesBackWithRequiredAssigned(GameTestHelper h) {
        Scene s = scene(h, OrderType.PLUS_RESCUE);
        OrderArrivalDirector.instance().end(s.player, s.order);
        // What the service keeps after suspending a turned order.
        s.order.plusTurned = true;
        s.order.required = 1;
        s.order.kills = 0;
        s.order.actors.clear();
        s.tick(OUT);
        h.assertTrue(OrderArrivalDirector.plus(s.order.id) == null, "The soul does not come back");
        h.assertTrue(s.hollows().size() == 1 && s.order.required == 1, "Only the turned Hollow, required 1");
        h.assertTrue(s.order.actors.contains(s.hollows().get(0).getUUID()), "Listed as actor");
        s.end();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalKonso")
    public static void konsoIsValidatedAndResolvesOnce(GameTestHelper h) {
        Scene s = scene(h, OrderType.PLUS_RESCUE);
        s.tick(OUT);
        var soul = OrderArrivalDirector.plus(s.order.id);
        face(s, 2);
        UUID id = s.order.id;
        h.assertTrue(KonsoService.start(s.player, id) == KonsoService.Result.NO_BLADE, "Needs a Zanpakuto");
        s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        h.assertTrue(KonsoService.start(s.player, id) == KonsoService.Result.HOLLOW_ALIVE, "Refused while the Hollow lives");
        s.hollows().get(0).setHealth(0);
        face(s, 6);
        h.assertTrue(KonsoService.start(s.player, id) == KonsoService.Result.TOO_FAR, "Too far");
        face(s, 2);
        ServerPlayer other = player(h, "OrderStranger");
        other.moveTo(s.player.getX(), s.player.getY(), s.player.getZ());
        h.assertTrue(KonsoService.start(other, id) == KonsoService.Result.NO_ORDER, "Not the owner");
        h.assertTrue(KonsoService.finish(s.player, id) == KonsoService.Result.NOT_STARTED, "Finish without start");
        h.assertTrue(KonsoService.start(s.player, id) == KonsoService.Result.OK, "Start");
        s.tick(5);
        h.assertTrue(KonsoService.finish(s.player, id) == KonsoService.Result.TOO_SHORT, "Too short");
        h.assertTrue(KonsoService.start(s.player, id) == KonsoService.Result.OK, "Start again");
        s.tick(KonsoService.HOLD_TICKS);
        h.assertTrue(KonsoService.finish(s.player, id) == KonsoService.Result.OK && soul.isAscending(), "Soul ascends");
        h.assertTrue(KonsoService.finish(s.player, id) == KonsoService.Result.NO_ORDER
                && RESOLVED.getOrDefault(id, 0) == 1, "Resolved exactly once");
        s.end();
        h.assertTrue(!soul.isRemoved(), "The ascent is not cut short");
        soul.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "orderArrivalResolved")
    public static void resolvedOrderShinigamiSpeaksNearby(GameTestHelper h) {
        Scene s = scene(h, OrderType.RESOLVED);
        s.tick(5);
        var npc = OrderArrivalDirector.shinigami(s.order.id);
        h.assertTrue(npc != null && !npc.getMainHandItem().isEmpty(), "A Shinigami with a sword");
        s.player.moveTo(npc.getX() + 10, npc.getY(), npc.getZ());
        s.tick(5);
        h.assertTrue(!RESOLVED.containsKey(s.order.id), "Silent from afar");
        s.player.moveTo(npc.getX() + 4, npc.getY(), npc.getZ());
        s.tick(5);
        h.assertTrue(RESOLVED.getOrDefault(s.order.id, 0) == 1 && s.order.resolvedByOther && npc.isLeaving(), "Speaks, resolves, leaves");
        s.end();
        npc.discard();
        h.succeed();
    }
}
