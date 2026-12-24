package com.bleachmod.gametest;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import com.bleachmod.common.technique.JinzenService;
import com.bleachmod.common.technique.JinzenService.Outcome;
import com.bleachmod.common.technique.JinzenService.StartResult;
import com.bleachmod.common.technique.SenbonzakuraTechniqueService;
import com.bleachmod.common.technique.ShikaiTrial;
import com.bleachmod.common.technique.TechniqueProgression;
import com.bleachmod.common.technique.TechniqueRefusal;
import com.bleachmod.init.ModItems;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.FormModeHandler;
import com.bleachmod.server.world.BleachDimensions;
import com.bleachmod.server.world.InnerWorldService;
import com.bleachmod.server.world.InnerWorldService.Way;
import com.bleachmod.server.world.InnerWorldSlots;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * B4 base: the Inner Worlds and the Shikai trial switch. Forge's fake players cannot change dimension, die or be hurt, so
 * the teleport is swapped for a model that moves their level and position, and death and damage are driven through the
 * Forge hooks. NOT covered here (needs a real client or server): the real cross-dimension teleport, the order of the
 * login and logout steps around the .dat save, the key and HUD on the client, and a vanilla death.
 */
@GameTestHolder("bleachmod")
@PrefixGameTestTemplate(false)
public final class InnerWorldGameTests {
    private static final String SENBON = CharacterData.SENBONZAKURA;
    private static final float YAW = 37F, PITCH = -11F;

    /** A fake player whose level and position the test mover may change. */
    private static final class Traveller extends FakePlayer {
        Traveller(ServerLevel level) { super(level, new GameProfile(UUID.randomUUID(), "InnerQA")); }

        PlayerData data() { return PlayerCapability.get(this).orElseThrow(() -> new IllegalStateException("Missing capability")); }

        void relocate(ServerLevel level, Vec3 at) { setLevel(level); setPos(at); }
    }

    /** Swaps the teleport for the duration of one synchronous test body. */
    private static final class Seam implements AutoCloseable {
        Seam() {
            InnerWorldService.useForTest((player, level, at, yaw) -> {
                ((Traveller) player).relocate(level, at);
                player.setYRot(yaw);
            });
        }

        @Override public void close() {
            InnerWorldService.useForTest(null);
            ShikaiTrial.useForTest(null);
        }
    }

    /** A Shinigami who chose the sword and holds it, standing on a small stone floor. */
    private static Traveller traveller(GameTestHelper h, String identity) {
        var floor = new ArrayList<BlockPos>();
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) floor.add(h.absolutePos(new BlockPos(x, 1, z)));
        GameTestStage.build(h, floor, Blocks.STONE.defaultBlockState());
        var p = new Traveller(h.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        p.setYRot(YAW);
        p.setXRot(PITCH);
        p.setOldPosAndRot();
        p.setOnGround(true);
        p.data().initializeShinigami();
        p.data().getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        if (identity != null) {
            h.assertTrue(FirstZanpakutoChoice.choose(p.data(), identity) == FirstZanpakutoChoice.Result.OK, "Choice refused");
            p.setItemInHand(InteractionHand.MAIN_HAND,
                    new ItemStack(FirstZanpakutoChoice.sword(FirstZanpakutoChoice.option(identity).orElseThrow())));
        }
        return p;
    }

    private static InnerWorldService.Block enter(Traveller p, String identity) {
        return InnerWorldService.enter(p, p.data(), identity);
    }

    private static void tick(Traveller p) {
        InnerWorldService.tickPlayer(p, p.data(), p.server.overworld().getGameTime() + 1);
    }

    private static ServerLevel inner(GameTestHelper h, String identity) {
        return h.getLevel().getServer().getLevel(InnerWorldService.dimensionOf(identity));
    }

    private static boolean inside(Traveller p) {
        return BleachDimensions.isInnerWorld(p.level().dimension()) && p.data().getInnerWorld().inside();
    }

    /** Vitals that a stay must neither heal nor lose. */
    private static void wound(Traveller p) {
        p.setHealth(13);
        p.getFoodData().setFoodLevel(7);
        p.getFoodData().setSaturation(2.5F);
        p.setAirSupply(123);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 900, 1));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
        p.setAbsorptionAmount(3);
        p.data().getResources().setCurrentReiatsu(31);
        p.data().getResources().restoreStamina(44);
        p.giveExperienceLevels(9);
        p.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 12));
        p.getInventory().setItem(10, new ItemStack(Items.TOTEM_OF_UNDYING));
    }

    private static String inventory(Traveller p) { return p.getInventory().save(new ListTag()).toString(); }

    private static boolean sameVitals(Traveller p) {
        var poison = p.getEffect(MobEffects.POISON);
        return p.getHealth() == 13 && p.getFoodData().getFoodLevel() == 7 && p.getFoodData().getSaturationLevel() == 2.5F
                && p.getAirSupply() == 123 && poison != null && poison.getDuration() == 900 && poison.getAmplifier() == 1
                && p.getActiveEffects().size() == 2 && p.getAbsorptionAmount() == 3
                && p.data().getResources().getCurrentReiatsu() == 31 && p.data().getResources().getStamina() == 44
                && p.experienceLevel == 9 && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    private static void changeEverything(Traveller p) {
        p.setHealth(2);
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(9);
        p.setAirSupply(1);
        p.removeAllEffects();
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 3));
        p.setAbsorptionAmount(0);
        p.data().getResources().fillReiatsu();
        p.data().getResources().fillStamina();
    }

    private static boolean at(Traveller p, Level level, Vec3 where) {
        return p.level() == level && p.position().distanceToSqr(where) < 1.0E-6;
    }

    // ---- dimensions and places ----

    @GameTest(template = "empty", batch = "inner_world")
    public static void bothInnerWorldsExistFlatStillAndWithoutBeds(GameTestHelper h) {
        for (String identity : List.of(SENBON, CharacterData.BENIHIME)) {
            var level = inner(h, identity);
            h.assertTrue(level != null, "Missing Inner World of " + identity);
            var type = level.dimensionType();
            h.assertTrue(type.fixedTime().isPresent() && !type.bedWorks() && !type.respawnAnchorWorks() && type.height() == 128
                    && !type.natural() && !type.hasSkyLight() && type.monsterSpawnBlockLightLimit() == 0, "Wrong rules in " + identity);
            var center = InnerWorldSlots.center(3);
            level.getChunk(center);
            h.assertTrue(level.getBlockState(center.below()).isFaceSturdy(level, center.below(), Direction.UP)
                    && level.getBlockState(center).isAir() && level.getBlockState(center.above()).isAir(), "No floor in " + identity);
            h.assertTrue(level.getBiome(center).unwrapKey().orElseThrow().location().getPath().equals("the_void"), "Biome may spawn or rain");
        }
        h.assertTrue(!BleachDimensions.isInnerWorld(Level.OVERWORLD) && !BleachDimensions.isInnerWorld(BleachDimensions.DANGAI), "Wrong dimension set");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void everyPlayerKeepsOnePlaceFarFromTheOthers(GameTestHelper h) {
        var slots = new InnerWorldSlots();
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        h.assertTrue(slots.slot(first) == 0 && slots.slot(second) == 1 && slots.slot(first) == 0, "A place changed");
        var reloaded = InnerWorldSlots.load(slots.save(new CompoundTag()));
        h.assertTrue(reloaded.slot(second) == 1 && reloaded.slot(first) == 0 && reloaded.slot(UUID.randomUUID()) == 2, "Places lost on reload");
        var centers = new ArrayList<BlockPos>();
        for (int i = 0; i < 60; i++) {
            var center = InnerWorldSlots.center(i);
            for (var other : centers)
                h.assertTrue(Math.max(Math.abs(other.getX() - center.getX()), Math.abs(other.getZ() - center.getZ())) >= 512, "Places too close: " + i);
            centers.add(center);
        }
        var damaged = slots.save(new CompoundTag());
        damaged.getList("slots", 10).getCompound(0).remove("player");
        InnerWorldSlots.load(damaged).slot(UUID.randomUUID());
        h.succeed();
    }

    // ---- going in and coming back ----

    @GameTest(template = "empty", batch = "inner_world")
    public static void theWayOutGivesBackExactlyWhatWasThere(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            wound(p);
            var origin = p.position();
            var items = inventory(p);
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.OK && inside(p), "Did not enter");
            h.assertTrue(p.level() == inner(h, SENBON) && p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE
                    && p.getActiveEffects().isEmpty() && inventory(p).equals(items), "Wrong state inside");
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.INSIDE, "Entered twice");
            changeEverything(p);
            p.setYRot(180);
            h.assertTrue(InnerWorldService.leave(p, p.data()) == Way.ORIGIN, "Did not return to the origin");
            h.assertTrue(at(p, h.getLevel(), origin) && p.getYRot() == YAW && p.getXRot() == PITCH, "Position or look changed");
            h.assertTrue(sameVitals(p) && inventory(p).equals(items) && !p.data().getInnerWorld().inside(), "Something was healed or lost");
            h.assertTrue(InnerWorldService.leave(p, p.data()) == Way.NONE && sameVitals(p), "A second way out changed something");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void theOriginIsSavedBeforeTheMoveAndARefusedMoveChangesNothing(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            wound(p);
            var origin = p.position();
            var savedFirst = new boolean[1];
            InnerWorldService.useForTest((player, level, at, yaw) ->
                    savedFirst[0] = p.data().save().getCompound("innerWorld").getCompound("session").contains("origin"));
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.UNAVAILABLE, "A refused teleport reported success");
            h.assertTrue(savedFirst[0], "The player was moved before the origin was saved");
            h.assertTrue(at(p, h.getLevel(), origin) && sameVitals(p) && !p.data().getInnerWorld().inside(), "A refused entry changed something");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void aLogoutOrRestartInsideSendsThePlayerBack(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            wound(p);
            var origin = p.position();
            var items = inventory(p);
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.OK, "Did not enter");
            tick(p);
            h.assertTrue(inside(p), "A live stay was ended by the tick");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p));
            // The next server run: a new player object, loaded from the save, standing where it was.
            var again = new Traveller(h.getLevel());
            again.load(p.saveWithoutId(new CompoundTag()));
            again.data().load(p.data().save());
            again.relocate(inner(h, SENBON), p.position());
            again.gameMode.changeGameModeForPlayer(GameType.ADVENTURE);
            h.assertTrue(inside(again), "The stay did not survive the save");
            tick(again);
            h.assertTrue(at(again, h.getLevel(), origin) && again.getYRot() == YAW && again.getXRot() == PITCH, "Not back at the origin");
            h.assertTrue(sameVitals(again) && inventory(again).equals(items) && !again.data().getInnerWorld().inside(), "Lost or healed something");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void teleportedToAnotherDimensionGoesBackToTheOrigin(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            var origin = p.position();
            enter(p, SENBON);
            p.relocate(h.getLevel(), origin.add(200, 30, 0));
            tick(p);
            h.assertTrue(at(p, h.getLevel(), origin) && !p.data().getInnerWorld().inside()
                    && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "A /tp out kept the stay");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void aBlockedOrMissingOriginStillHasAWayOut(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            var origin = p.position();
            enter(p, SENBON);
            var blocks = List.of(BlockPos.containing(origin), BlockPos.containing(origin).above());
            GameTestStage.build(h, blocks, Blocks.STONE.defaultBlockState());
            h.assertTrue(InnerWorldService.leave(p, p.data()) == Way.NEARBY && p.level() == h.getLevel()
                    && p.position().distanceTo(origin) < 10 && h.getLevel().noCollision(p), "No safe place near the blocked origin");

            var lost = traveller(h, CharacterData.BENIHIME);
            lost.setHealth(9);
            enter(lost, CharacterData.BENIHIME);
            lost.data().getInnerWorld().session().getCompound("origin").putString("dimension", "bleachmod:gone");
            lost.setHealth(3);
            h.assertTrue(InnerWorldService.leave(lost, lost.data()) == Way.RESPAWN && lost.level() == h.getLevel().getServer().overworld()
                    && lost.getHealth() == 9 && !lost.data().getInnerWorld().inside(), "A missing origin dimension trapped the player");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void damagedSessionValuesNeverZeroThePlayer(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            enter(p, SENBON);
            var session = p.data().getInnerWorld().session();
            session.putString("origin", "broken");
            session.putString("health", "broken");
            session.remove("effects");
            session.remove("food");
            session.remove("reiatsu");
            session.remove("stamina");
            session.putString("gamemode", "nonsense");
            p.setHealth(11);
            p.getFoodData().setFoodLevel(12);
            p.data().getResources().setCurrentReiatsu(20);
            h.assertTrue(InnerWorldService.leave(p, p.data()) == Way.RESPAWN && p.getHealth() == 11 && p.getFoodData().getFoodLevel() == 12
                    && p.data().getResources().getCurrentReiatsu() == 20 && !p.data().getInnerWorld().inside(), "A damaged session hurt the player");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void theEdgeBringsThePlayerBackToTheMiddle(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            enter(p, SENBON);
            var middle = p.position();
            p.setPos(middle.add(InnerWorldService.LIMIT - 1, 0, 0));
            tick(p);
            h.assertTrue(p.position().distanceTo(middle) > 40, "Pulled back inside the limit");
            for (Vec3 away : List.of(new Vec3(InnerWorldService.LIMIT + 2, 0, 0), new Vec3(0, 0, -600), new Vec3(1024, 0, 0), new Vec3(0, -20, 0))) {
                p.setPos(middle.add(away));
                tick(p);
                h.assertTrue(p.position().distanceTo(middle) < 8 && inside(p), "Not back in the middle after " + away);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void nobodyStaysInsideWithoutAStay(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            p.relocate(inner(h, SENBON), Vec3.atBottomCenterOf(InnerWorldSlots.center(0)));
            tick(p);
            h.assertTrue(p.level() == h.getLevel().getServer().overworld(), "An intruder stayed inside");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void twoPlayersHaveTheirOwnPlaces(GameTestHelper h) {
        try (var seam = new Seam()) {
            var first = traveller(h, SENBON);
            var second = traveller(h, SENBON);
            var origin = second.position();
            enter(first, SENBON);
            enter(second, SENBON);
            h.assertTrue(first.position().distanceTo(second.position()) >= 512, "Two players share a place");
            var there = second.position();
            InnerWorldService.leave(first, first.data());
            tick(second);
            h.assertTrue(at(second, inner(h, SENBON), there) && inside(second), "One leaving moved the other");
            InnerWorldService.leave(second, second.data());
            h.assertTrue(at(second, h.getLevel(), origin), "The second player did not get home");
        }
        h.succeed();
    }

    // ---- death and harm ----

    @GameTest(template = "empty", batch = "inner_world")
    public static void dyingInsideIsWakingUpWithTheLifeOneHad(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            wound(p);
            var origin = p.position();
            var items = inventory(p);
            enter(p, SENBON);
            p.setHealth(0);
            h.assertTrue(ForgeHooks.onLivingDeath(p, p.damageSources().genericKill()), "Death inside was not refused");
            h.assertTrue(p.getHealth() >= 1, "Left dead");
            tick(p);
            h.assertTrue(at(p, h.getLevel(), origin) && sameVitals(p) && inventory(p).equals(items), "Death took or gave something");
            h.assertTrue(!ForgeHooks.onLivingDeath(p, p.damageSources().genericKill()), "Death outside was refused");

            var away = traveller(h, CharacterData.BENIHIME);
            enter(away, CharacterData.BENIHIME);
            away.relocate(h.getLevel(), origin);
            h.assertTrue(!ForgeHooks.onLivingDeath(away, away.damageSources().genericKill()), "A real death was refused");
            h.assertTrue(!away.data().getInnerWorld().inside() && away.gameMode.getGameModeForPlayer() == GameType.SURVIVAL,
                    "A real death left the stay or adventure mode behind");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void theWorldCannotHurtInsideAndATotemIsNotSpent(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            h.assertTrue(ForgeHooks.onPlayerAttack(p, p.damageSources().fall(), 4), "Control: fall refused outside");
            enter(p, SENBON);
            h.assertTrue(!ForgeHooks.onPlayerAttack(p, p.damageSources().fall(), 4)
                    && !ForgeHooks.onPlayerAttack(p, p.damageSources().starve(), 1), "The world hurts inside");
            h.assertTrue(ForgeHooks.onPlayerAttack(p, p.damageSources().genericKill(), 100), "/kill refused");
            h.assertTrue(MinecraftForge.EVENT_BUS.post(new LivingUseTotemEvent(p, p.damageSources().genericKill(),
                    new ItemStack(Items.TOTEM_OF_UNDYING), InteractionHand.OFF_HAND)), "Totem would be spent");
        }
        h.succeed();
    }

    // ---- no hideout, no storage ----

    private static List<String> refused(Traveller p) {
        var level = p.serverLevel();
        var pos = p.blockPosition();
        var out = new ArrayList<String>();
        var bus = MinecraftForge.EVENT_BUS;
        if (bus.post(new BlockEvent.BreakEvent(level, pos.below(), level.getBlockState(pos.below()), p))) out.add("break");
        if (bus.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(), level, pos), Blocks.AIR.defaultBlockState(), p))) out.add("place");
        if (bus.post(new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND))) out.add("item");
        if (bus.post(new PlayerInteractEvent.RightClickBlock(p, InteractionHand.MAIN_HAND, pos.below(),
                new BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false)))) out.add("block");
        if (bus.post(new PlayerInteractEvent.LeftClickBlock(p, pos.below(), Direction.UP))) out.add("hit");
        if (bus.post(new LivingEntityUseItemEvent.Start(p, new ItemStack(Items.BREAD), 32))) out.add("eat");
        if (bus.post(new EntityTeleportEvent.ChorusFruit(p, 0, 80, 0))) out.add("chorus");
        if (bus.post(new PlayerSetSpawnEvent(p, level.dimension(), pos, false))) out.add("spawn");
        return out;
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void nothingIsBuiltBrokenUsedOrClaimedInside(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            h.assertTrue(refused(p).isEmpty(), "Refused outside: " + refused(p));
            enter(p, SENBON);
            h.assertTrue(refused(p).size() == 8, "Allowed inside, only refused: " + refused(p));
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void onlyPlayersSpiritsAndDroppedItemsComeIn(GameTestHelper h) {
        var level = inner(h, SENBON);
        var at = InnerWorldSlots.center(2);
        var chunk = new ChunkPos(at);
        level.setChunkForced(chunk.x, chunk.z, true);
        var made = new ArrayList<Entity>();
        try {
            GameTestStage.await(level, List.of(chunk));
            for (EntityType<?> type : List.of(EntityType.PIG, EntityType.ZOMBIE, EntityType.ARROW, EntityType.BOAT, EntityType.MINECART,
                    EntityType.ENDER_PEARL, EntityType.EXPERIENCE_ORB, EntityType.HORSE, EntityType.ARMOR_STAND,
                    ModEntities.SPIRIT_SENBONZAKURA.get(), EntityType.ITEM)) {
                Entity entity = type.create(level);
                entity.setPos(Vec3.atBottomCenterOf(at));
                if (entity instanceof ItemEntity item) item.setItem(new ItemStack(Items.STONE));
                boolean in = level.addFreshEntity(entity);
                if (in) made.add(entity);
                boolean allowed = type == ModEntities.SPIRIT_SENBONZAKURA.get() || type == EntityType.ITEM;
                h.assertTrue(in == allowed, "Wrong admission for " + EntityType.getKey(type));
            }
        } finally {
            made.forEach(Entity::discard);
            level.setChunkForced(chunk.x, chunk.z, false);
        }
        h.succeed();
    }

    private static ItemEntity lay(Traveller p, ItemStack stack) {
        var item = new ItemEntity(p.serverLevel(), p.getX() + 2, p.getY(), p.getZ(), stack);
        p.serverLevel().addFreshEntity(item);
        return item;
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void nothingDroppedInsideStaysThere(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            var origin = p.position();
            enter(p, SENBON);
            var level = p.serverLevel();
            var chunk = new ChunkPos(p.blockPosition());
            level.setChunkForced(chunk.x, chunk.z, true);
            try {
                GameTestStage.await(level, List.of(chunk, new ChunkPos(p.blockPosition().east(2))));
                var apple = lay(p, new ItemStack(Items.APPLE, 3));
                var shown = lay(p, new ItemStack(Items.EMERALD));
                shown.makeFakeItem(); // The visual copy /give leaves: handing it back would duplicate.
                tick(p);
                h.assertTrue(!apple.isAlive() && p.getInventory().countItem(Items.APPLE) == 3, "Dropped item not handed back");
                h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 0, "The /give copy was duplicated");
                shown.discard();

                for (int i = 0; i < p.getInventory().items.size(); i++)
                    if (p.getInventory().items.get(i).isEmpty()) p.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
                var gold = lay(p, new ItemStack(Items.GOLD_INGOT, 5));
                tick(p);
                h.assertTrue(!gold.isAlive() && p.data().getInnerWorld().held().size() == 1, "A full inventory lost or left the item");
                h.assertTrue(p.data().save().getCompound("innerWorld").getList("held", 10).size() == 1, "Held item not saved");
                p.getInventory().items.set(20, ItemStack.EMPTY);
                InnerWorldService.leave(p, p.data());
                h.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 5 && p.data().getInnerWorld().held().isEmpty()
                        && p.position().distanceToSqr(origin) < 1, "Held item not delivered on the way out");
            } finally {
                level.setChunkForced(chunk.x, chunk.z, false);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void whatDoesNotFitOutsideWaitsInTheSaveInsteadOfTheGround(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            enter(p, SENBON);
            for (int i = 0; i < p.getInventory().items.size(); i++)
                if (p.getInventory().items.get(i).isEmpty()) p.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
            p.inventoryMenu.setCarried(new ItemStack(Items.DIAMOND, 17));
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p));
            tick(p);
            h.assertTrue(!p.data().getInnerWorld().inside() && p.data().getInnerWorld().held().size() == 1
                    && p.getInventory().countItem(Items.DIAMOND) == 0, "A full inventory lost or dropped the stack");
            tick(p);
            h.assertTrue(p.data().getInnerWorld().held().size() == 1, "The waiting stack vanished");
            p.getInventory().items.set(30, ItemStack.EMPTY);
            tick(p);
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 17 && p.data().getInnerWorld().held().isEmpty(),
                    "Not handed over when there was room");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void aDisconnectKeepsTheCursorAndCraftingItems(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            enter(p, SENBON);
            p.inventoryMenu.setCarried(new ItemStack(Items.DIAMOND, 2));
            p.inventoryMenu.getSlot(1).set(new ItemStack(Items.STICK, 4));
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p));
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 2 && p.getInventory().countItem(Items.STICK) == 4
                    && p.inventoryMenu.getCarried().isEmpty() && !p.inventoryMenu.getSlot(1).hasItem(), "Items would be dropped inside");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void noTechniqueOrReleaseInside(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            var character = p.data().getCharacter();
            character.unlockForm("shikai");
            character.purchaseForm("shikai");
            character.setSelectedForm("zanpakuto", "shikai");
            enter(p, SENBON);
            var refusal = TechniqueProgression.refusal(p, p.data(), 1);
            h.assertTrue(refusal.isPresent() && refusal.get().reason() == TechniqueRefusal.Reason.OTHER, "Technique allowed inside");
            p.data().getResources().setActionCharge(100);
            FormModeHandler.attemptTransform(p, p.data());
            FormModeHandler.instantTransform(p, p.data());
            h.assertTrue(!"shikai".equals(character.getActiveForm()) && p.data().getResources().getActionCharge() == 0, "Released inside");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void nobodyEntersFromCombatOrDanger(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            h.assertTrue(InnerWorldService.check(p, p.data(), SENBON) == InnerWorldService.Block.OK, "Control refused");
            h.assertTrue(InnerWorldService.check(p, p.data(), CharacterData.HYORINMARU) == InnerWorldService.Block.UNAVAILABLE, "No world, yet allowed");
            p.data().getStatus().refreshCombat(100);
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.IN_COMBAT, "Entered in combat");
            p.data().getStatus().clearCombat();
            p.setRemainingFireTicks(60);
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.NOT_SAFE, "Entered burning");
            p.clearFire();
            Zombie hunter = EntityType.ZOMBIE.create(h.getLevel());
            hunter.setPos(p.position().add(1, 0, 0));
            hunter.setNoAi(true);
            h.getLevel().addFreshEntity(hunter);
            try {
                GameTestStage.await(h.getLevel(), List.of(new ChunkPos(hunter.blockPosition())));
                hunter.setTarget(p);
                h.assertTrue(hunter.getTarget() == p && enter(p, SENBON) == InnerWorldService.Block.IN_COMBAT, "Escaped a hunting mob");
                hunter.setTarget(null);
                hunter.setLeashedTo(p, false);
                h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.NOT_SAFE, "Entered leading a mob");
                hunter.dropLeash(false, false);
                h.assertTrue(p.startRiding(hunter, true) && enter(p, SENBON) == InnerWorldService.Block.NOT_SAFE, "Entered riding");
                p.stopRiding();
            } finally {
                hunter.discard();
            }
            h.assertTrue(!p.data().getInnerWorld().inside(), "A refusal left a stay behind");
        }
        h.succeed();
    }

    // ---- the Jinzen and the key ----

    private static Outcome meditate(Traveller p, long start) {
        Outcome last = Outcome.RUNNING;
        for (int t = 0; t <= 105 && last == Outcome.RUNNING; t++) last = JinzenService.tick(p, p.data(), start + t);
        return last;
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void jinzenWithTheChosenSwordIsOffUntilTheQuestlineIsReady(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            h.assertTrue(JinzenService.start(p, p.data(), 5000, new Random(1)) == StartResult.NEUTRAL && !JinzenService.active(p),
                    "With the list empty the chosen player's meditation changed");
            ShikaiTrial.useForTest(Set.of(SENBON));
            var fresh = traveller(h, null);
            fresh.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
            h.assertTrue(JinzenService.start(fresh, fresh.data(), 5000, new Random(1)) == StartResult.STARTED
                    && JinzenService.session(fresh).focusTest(), "The first meditation changed");
            JinzenService.forget(fresh);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void jinzenWithTheSwordLeadsInsideWithoutAFocusTest(GameTestHelper h) {
        try (var seam = new Seam()) {
            ShikaiTrial.useForTest(Set.of(SENBON));
            var p = traveller(h, SENBON);
            var sword = p.getMainHandItem().copy();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
            h.assertTrue(JinzenService.start(p, p.data(), 5000, new Random(1)) == StartResult.NO_SWORD, "Started without the chosen sword");
            p.setItemInHand(InteractionHand.MAIN_HAND, sword);
            p.setOnGround(false);
            h.assertTrue(JinzenService.start(p, p.data(), 5000, new Random(1)) == StartResult.NOT_GROUNDED, "Started in the air");
            p.setOnGround(true);
            p.data().getStatus().refreshCombat(100);
            h.assertTrue(JinzenService.start(p, p.data(), 5000, new Random(1)) == StartResult.IN_COMBAT, "Started in combat");
            p.data().getStatus().clearCombat();
            JinzenService.onDamage(p, 6000);
            h.assertTrue(JinzenService.start(p, p.data(), 6010, new Random(1)) == StartResult.RECENT_DAMAGE, "Started right after damage");
            h.assertTrue(JinzenService.start(p, p.data(), 7000, new Random(1)) == StartResult.STARTED
                    && !JinzenService.session(p).focusTest(), "Refused, or asked for a focus test");
            p.data().getStatus().refreshCombat(100);
            h.assertTrue(JinzenService.tick(p, p.data(), 7001) == Outcome.CANCELLED, "Combat did not break the meditation");
            p.data().getStatus().clearCombat();
            h.assertTrue(JinzenService.start(p, p.data(), 8000, new Random(1)) == StartResult.STARTED, "Second start refused");
            h.assertTrue(meditate(p, 8000) == Outcome.OPENED && inside(p), "The meditation did not lead inside");
            h.assertTrue(JinzenService.start(p, p.data(), 8200, new Random(1)) == StartResult.LEAVING && !JinzenService.active(p),
                    "The key inside did not mean leaving");
            InnerWorldService.leave(p, p.data());
            JinzenService.forget(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void holdingTheKeyLeavesAndReleasingItStays(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            var origin = p.position();
            enter(p, SENBON);
            long now = p.server.overworld().getGameTime();
            long later = now + InnerWorldService.EXIT_GRACE_TICKS + 5;
            InnerWorldService.beginExit(p, now + 1); // The key still held from the entry.
            InnerWorldService.tickPlayer(p, p.data(), later);
            InnerWorldService.tickPlayer(p, p.data(), later + 1);
            h.assertTrue(inside(p), "Left during the grace time");
            InnerWorldService.beginExit(p, later);
            InnerWorldService.cancelExit(p);
            InnerWorldService.tickPlayer(p, p.data(), later + InnerWorldService.EXIT_HOLD_TICKS + 1);
            h.assertTrue(inside(p), "Left after the key was released");
            InnerWorldService.beginExit(p, later);
            InnerWorldService.tickPlayer(p, p.data(), later + InnerWorldService.EXIT_HOLD_TICKS - 1);
            h.assertTrue(inside(p), "Left before the hold ended");
            InnerWorldService.tickPlayer(p, p.data(), later + InnerWorldService.EXIT_HOLD_TICKS);
            InnerWorldService.tickPlayer(p, p.data(), later + InnerWorldService.EXIT_HOLD_TICKS + 1);
            h.assertTrue(at(p, h.getLevel(), origin) && !p.data().getInnerWorld().inside(), "Holding the key did not leave");
        }
        h.succeed();
    }

    // ---- the world border ----

    /** Shrinks the border of one Inner World for one synchronous test body. */
    private static void border(ServerLevel level, double size, Runnable body) {
        var border = level.getWorldBorder();
        double before = border.getSize();
        InnerWorldService.forgetAll();
        border.setSize(size);
        try {
            body.run();
        } finally {
            border.setSize(before);
            InnerWorldService.forgetAll();
        }
    }

    private static BlockPos visit(Traveller p) {
        return InnerWorldService.visitCenter(p.data().getInnerWorld().session());
    }

    /** A border of 1200 blocks holds nine places: the middle one and the ring around it (indexes 0 to 8). */
    @GameTest(template = "empty", batch = "inner_world")
    public static void aSmallBorderLendsPlacesInsteadOfRefusing(GameTestHelper h) {
        try (var seam = new Seam()) {
            var level = inner(h, SENBON);
            var slots = InnerWorldSlots.get(level.getServer());
            border(level, 1200, () -> {
                var far = traveller(h, SENBON);
                while (slots.slot(far.getUUID()) < 9) far = traveller(h, SENBON);
                int own = slots.slot(far.getUUID());
                var origin = far.position();
                h.assertTrue(enter(far, SENBON) == InnerWorldService.Block.OK, "A player whose place is outside was refused");
                h.assertTrue(level.getWorldBorder().isWithinBounds(visit(far)) && !visit(far).equals(InnerWorldSlots.center(own))
                        && slots.slot(far.getUUID()) == own, "Wrong borrowed place, or the own place changed");
                h.assertTrue(InnerWorldService.leave(far, far.data()) == Way.ORIGIN && at(far, h.getLevel(), origin),
                        "Could not come home from a borrowed place");

                var taken = new ArrayList<BlockPos>();
                var inside = new ArrayList<Traveller>();
                for (int i = 0; i < 9; i++) {
                    var p = traveller(h, SENBON);
                    h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.OK, "Visitor " + i + " of nine refused");
                    h.assertTrue(!taken.contains(visit(p)), "Two visitors in one place");
                    taken.add(visit(p));
                    inside.add(p);
                }
                h.assertTrue(enter(traveller(h, SENBON), SENBON) == InnerWorldService.Block.UNAVAILABLE, "A tenth visitor got in");
                for (var p : inside) InnerWorldService.leave(p, p.data());
            });
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void aDropInABorrowedPlaceStillComesHome(GameTestHelper h) {
        try (var seam = new Seam()) {
            var level = inner(h, SENBON);
            border(level, 200, () -> {
                var holder = traveller(h, SENBON);
                var slots = InnerWorldSlots.get(level.getServer());
                while (slots.slot(holder.getUUID()) == 0) holder = traveller(h, SENBON);
                wound(holder);
                var origin = holder.position();
                h.assertTrue(enter(holder, SENBON) == InnerWorldService.Block.OK && visit(holder).equals(InnerWorldSlots.center(0)),
                        "Did not borrow the only place");
                tick(holder);
                h.assertTrue(inside(holder) && holder.position().distanceTo(Vec3.atBottomCenterOf(visit(holder))) < 8,
                        "The borrowed place is not treated as the visit's place");
                MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(holder));
                tick(holder);
                h.assertTrue(at(holder, h.getLevel(), origin) && sameVitals(holder), "A drop in a borrowed place lost the way home");
            });
        }
        h.succeed();
    }

    // ---- release and technique ----

    @GameTest(template = "empty", batch = "inner_world")
    public static void onlyASealedAndIdleSwordGoesInside(GameTestHelper h) {
        try (var seam = new Seam()) {
            var p = traveller(h, SENBON);
            var character = p.data().getCharacter();
            for (String form : List.of("shikai", "bankai")) {
                character.unlockForm(form);
                character.setActiveForm("zanpakuto", form);
                h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.RELEASED, "Entered in " + form);
            }
            character.setActiveForm("zanpakuto", "sealed");
            p.data().getStatus().setFlameDashTicks(10);
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.BUSY, "Entered in the middle of a technique");
            p.data().getStatus().setFlameDashTicks(0);
            character.grantOwnedKit();
            character.setZanpakutoMastery(SENBON, "sealed", 100);
            p.data().getResources().fillReiatsu();
            h.assertTrue(SenbonzakuraTechniqueService.executeSlot(p, p.data(), 1) && SenbonzakuraTechniqueService.busy(p),
                    "Control: the sealed cut did not start");
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.BUSY, "Entered while the blade was cutting");
            ShikaiTrial.useForTest(Set.of(SENBON));
            h.assertTrue(JinzenService.start(p, p.data(), 5000, new Random(1)) == StartResult.TECHNIQUE, "Meditated mid-technique");
            SenbonzakuraTechniqueService.cancel(p);
            character.setActiveForm("zanpakuto", "shikai");
            h.assertTrue(JinzenService.start(p, p.data(), 5100, new Random(1)) == StartResult.RELEASED, "Meditated released");
            character.setActiveForm("zanpakuto", "sealed");
            h.assertTrue(enter(p, SENBON) == InnerWorldService.Block.OK, "The sealed, idle sword was refused");
            InnerWorldService.leave(p, p.data());
            JinzenService.forget(p);
        }
        h.succeed();
    }

    // ---- the Shikai switch ----

    private static CharacterData bound(String identity, double mastery, int era) {
        var character = new CharacterData();
        character.bindZanpakuto(identity);
        character.setFirstZanpakutoChosen(true);
        character.setZanpakutoMastery(identity, "sealed", mastery);
        character.setPersonalEra(era);
        return character;
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void withTheListEmptyTheShikaiStillComesFromMastery(GameTestHelper h) {
        for (String identity : List.of(SENBON, CharacterData.BENIHIME, CharacterData.HYORINMARU, CharacterData.NOZARASHI, CharacterData.RYUJIN)) {
            var short19 = bound(identity, 19, 1);
            TechniqueProgression.unlockEligible(short19);
            h.assertTrue(!short19.isFormDiscovered("shikai"), "Discovered below Mastery 20: " + identity);
            var character = bound(identity, 20, 1);
            TechniqueProgression.unlockEligible(character);
            h.assertTrue(character.isFormDiscovered("shikai") && !ShikaiTrial.required(identity) && !ShikaiTrial.open(character),
                    "Today's rule changed for " + identity);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void withAReadyQuestlineOnlyTheTrialDiscoversTheShikai(GameTestHelper h) {
        try (var seam = new Seam()) {
            ShikaiTrial.useForTest(Set.of(SENBON, CharacterData.BENIHIME, CharacterData.HYORINMARU, CharacterData.NOZARASHI, CharacterData.RYUJIN));
            for (String identity : List.of(CharacterData.HYORINMARU, CharacterData.NOZARASHI, CharacterData.RYUJIN)) {
                var other = bound(identity, 20, 1);
                TechniqueProgression.unlockEligible(other);
                h.assertTrue(other.isFormDiscovered("shikai") && !ShikaiTrial.required(identity), "A sword without questline changed: " + identity);
            }
            for (String identity : List.of(SENBON, CharacterData.BENIHIME)) {
                var character = bound(identity, 80, 1);
                TechniqueProgression.unlockEligible(character);
                h.assertTrue(!character.isFormDiscovered("shikai") && !ShikaiTrial.open(character) && !ShikaiTrial.pass(character),
                        "Before the Substitute arc: " + identity);
                character.raisePersonalEra(ShikaiTrial.ERA_AFTER_SUBSTITUTE_ARC);
                TechniqueProgression.unlockEligible(character);
                h.assertTrue(!character.isFormDiscovered("shikai") && ShikaiTrial.open(character), "The trial did not open: " + identity);
                h.assertTrue(ShikaiTrial.pass(character) && character.isFormDiscovered("shikai") && !character.isFormPurchased("shikai")
                        && !ShikaiTrial.open(character), "Passing did not discover, or bought: " + identity);
                h.assertTrue(!ShikaiTrial.open(bound(identity, 19, 2)), "Trial open below Mastery 20: " + identity);

                var owner = bound(identity, 40, 1);
                owner.unlockForm("shikai");
                owner.purchaseForm("shikai");
                TechniqueProgression.unlockEligible(owner);
                h.assertTrue(owner.isFormDiscovered("shikai") && owner.isFormPurchased("shikai") && !ShikaiTrial.open(owner),
                        "An owner lost the Shikai: " + identity);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void theSubstituteArcQuestIsWhatOpensTheTrial(GameTestHelper h) {
        var data = new PlayerData();
        data.initializeShinigami();
        com.bleachmod.common.progression.PersonalEra.onQuestCompleted(data, "shinigami_substitute:10");
        h.assertTrue(data.getCharacter().getPersonalEra() >= ShikaiTrial.ERA_AFTER_SUBSTITUTE_ARC, "Finishing the arc is not recorded");
        h.succeed();
    }

    // ---- old saves ----

    private static PlayerData old(boolean shikai, double mastery) {
        var data = new PlayerData();
        data.initializeShinigami();
        data.getPlayerQuestData().completeQuest(FirstZanpakutoChoice.OPENING_QUEST);
        FirstZanpakutoChoice.choose(data, SENBON);
        data.getCharacter().setZanpakutoMastery(SENBON, "sealed", mastery);
        if (shikai) { data.getCharacter().unlockForm("shikai"); data.getCharacter().purchaseForm("shikai"); }
        data.getResources().addTrainingPoints(150);
        return data;
    }

    private static PlayerData reload(CompoundTag tag) {
        var data = new PlayerData();
        data.load(tag);
        return data;
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void oldSavesLoadWithNothingTakenAway(GameTestHelper h) {
        for (boolean shikai : new boolean[] {true, false}) for (double mastery : new double[] {5, 20, 65}) {
            CompoundTag tag = old(shikai, mastery).save();
            tag.putInt("schemaVersion", 14);
            tag.remove("innerWorld");
            var loaded = reload(tag);
            var character = loaded.getCharacter();
            h.assertTrue(character.isFormDiscovered("shikai") == shikai && character.isFormPurchased("shikai") == shikai
                    && character.getMastery("zanpakuto", "sealed") == mastery && loaded.getResources().getTrainingPoints() == 150
                    && !loaded.getInnerWorld().inside() && loaded.getInnerWorld().held().isEmpty(), "Schema 14 save changed: " + shikai + " " + mastery);
            h.assertTrue(loaded.getPlayerQuestData().isAccepted("zanpakuto_senbonzakura:1"), "The accepted stub quest was lost");
            h.assertTrue(loaded.save().getInt("schemaVersion") == 15, "Not rewritten as schema 15");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void aDamagedInnerWorldFieldReadsAsNotInside(GameTestHelper h) {
        var tag = old(true, 30).save();
        tag.putString("innerWorld", "broken");
        h.assertTrue(!reload(tag).getInnerWorld().inside() && reload(tag).getCharacter().isFormPurchased("shikai"), "Wrong type broke the load");
        var inner = new CompoundTag();
        inner.putInt("session", 7);
        inner.putString("held", "x");
        tag.put("innerWorld", inner);
        var loaded = reload(tag);
        h.assertTrue(!loaded.getInnerWorld().inside() && loaded.getInnerWorld().held().isEmpty(), "Damaged values read as a stay");
        var partial = new CompoundTag();
        partial.putBoolean(PlayerData.PARTIAL_SYNC, true);
        var stay = new CompoundTag();
        stay.putInt("slot", 1);
        var data = new PlayerData();
        data.getInnerWorld().begin(stay);
        data.load(partial);
        h.assertTrue(data.getInnerWorld().inside(), "A partial sync erased the stay");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "inner_world")
    public static void theCopyMadeOnRespawnKeepsTheStay(GameTestHelper h) {
        var data = old(false, 0);
        var stay = new CompoundTag();
        stay.putString("world", BleachDimensions.INNER_WORLD_SENBONZAKURA.location().toString());
        data.getInnerWorld().begin(stay);
        data.getInnerWorld().held().add(new ItemStack(Items.BREAD).save(new CompoundTag()));
        var copy = new PlayerData();
        copy.copyFrom(data);
        h.assertTrue(copy.getInnerWorld().inside() && copy.getInnerWorld().held().size() == 1, "The copy lost the stay");
        h.succeed();
    }
}
