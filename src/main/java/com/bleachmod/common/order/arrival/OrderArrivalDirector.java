package com.bleachmod.common.order.arrival;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.network.s2c.OrderCueS2C;
import com.bleachmod.common.order.OrderHooks;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderService;
import com.bleachmod.common.order.OrderState;
import com.bleachmod.common.order.OrderTemplate;
import com.bleachmod.common.order.OrderTemplateRegistry;
import com.bleachmod.common.order.OrderType;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.spawn.HollowSpawner;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.HollowVariant;
import com.bleachmod.entity.order.OrderShinigamiEntity;
import com.bleachmod.entity.order.PlusSoulEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.init.ModParticles;
import com.bleachmod.init.ModSounds;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Stages an order once the player reaches its area: the pressure, the rift, the Hollows, the Plus soul and the
 * Shinigami who got there first. Everything is counted in calls of {@link #tick} and kept in memory per order id.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class OrderArrivalDirector implements OrderHooks.ArrivalDirector {
    /** Test seams: GameTests wrap these to observe the calls; the game never reassigns them. */
    public static volatile BiConsumer<ServerPlayer, OrderInstance> resolve = OrderService::resolve;
    public static volatile BiConsumer<ServerPlayer, OrderInstance> miss = OrderService::miss;

    public static final String TAG_STAGED = "blc_order_staged";
    public static final int PRESSURE_AT = 100;
    public static final int RIFT_AT = 120;
    public static final int RIFT_STAGGER = 15;
    public static final int EMERGE_TICKS = 20;
    /** How long a spawn keeps looking for a spot before the order is given up. */
    public static final int SPAWN_PATIENCE = 600;
    private static final int PROWL_RANGE = 14;
    private static final double FLEE_HEALTH = .6;
    private static final int FLEE_TICKS = 160;
    private static final int FIGHT_TICKS = 200;
    private static final double ESCAPE_DISTANCE = 96;
    private static final int ESCAPE_TICKS = 1200;
    private static final double ESCAPE_GAP = 24;
    private static final UUID HARD_MODIFIER = UUID.fromString("0d5c9a51-6a43-4f0e-9a37-3d0b8f7c2a19");

    private static final Map<UUID, Stage> STAGES = new HashMap<>();
    static final OrderArrivalDirector INSTANCE = new OrderArrivalDirector();

    static {
        OrderHooks.ARRIVAL = INSTANCE;
        KonsoService.install();
    }

    private OrderArrivalDirector() { }

    public static OrderArrivalDirector instance() { return INSTANCE; }

    static Stage stage(UUID orderId) { return STAGES.get(orderId); }

    /** The Hollows of the order's scene that are in the world. */
    public static List<Mob> hollows(UUID orderId) {
        Stage s = STAGES.get(orderId);
        if (s == null) return List.of();
        return s.slots.stream().map(slot -> slot.mob).filter(mob -> mob != null && mob.isAlive()).toList();
    }

    @javax.annotation.Nullable
    public static PlusSoulEntity plus(UUID orderId) {
        Stage s = STAGES.get(orderId);
        return s == null ? null : s.plus;
    }

    @javax.annotation.Nullable
    public static OrderShinigamiEntity shinigami(UUID orderId) {
        Stage s = STAGES.get(orderId);
        return s == null ? null : s.shinigami;
    }

    public static boolean fleeing(UUID orderId) {
        Stage s = STAGES.get(orderId);
        return s != null && s.slots.stream().anyMatch(slot -> slot.fleeing);
    }

    // ---- Lifecycle ----

    @Override
    public void begin(ServerPlayer p, OrderInstance o) {
        end(p, o);
        if (o.state != OrderState.ACTIVE) return;
        Stage s = new Stage();
        STAGES.put(o.id, s);
        discardActors(p.serverLevel(), o);
        plan(p, o, s);
        if (o.type != OrderType.RESOLVED) sound(p.serverLevel(), o.center, SoundEvents.BEACON_AMBIENT, 1.6F, .5F);
        SyncHelper.orders(p);
    }

    private void plan(ServerPlayer p, OrderInstance o, Stage s) {
        if (o.type == OrderType.RESOLVED || MissionDifficultyService.isPeaceful(p.level())) return;
        List<Stage.Slot> planned;
        if (o.type == OrderType.PLUS_RESCUE) {
            Stage.Slot only = slot(template(o), 0);
            only.hard = o.plusTurned;
            planned = new ArrayList<>(List.of(only));
            if (o.plusTurned) {
                // No soul to come back to: just the Hollow it became.
                o.required = o.kills + 1;
            } else if (o.required > 0 && o.kills >= o.required) {
                planned.clear();
            }
        } else {
            planned = roll(p, o);
            // A scene staged again only brings back what was not killed.
            if (o.required > 0) {
                int left = Math.max(0, o.required - o.kills);
                while (planned.size() > left) planned.remove(0);
            }
        }
        for (int i = 0; i < planned.size(); i++) planned.get(i).riftAt = RIFT_AT + i * RIFT_STAGGER;
        s.slots.addAll(planned);
        s.sequence = !s.slots.isEmpty();
    }

    private static OrderTemplate template(OrderInstance o) {
        OrderTemplate template = OrderTemplateRegistry.get(o.templateId);
        if (template != null) return template;
        List<OrderTemplate> same = OrderTemplateRegistry.byType(o.type);
        return same.isEmpty() ? null : same.get(0);
    }

    private static Stage.Slot slot(OrderTemplate template, int spec) {
        Stage.Slot slot = new Stage.Slot();
        if (template != null && !template.enemies().isEmpty()) {
            var enemy = template.enemies().get(spec);
            slot.entity = enemy.entity();
            slot.variant = enemy.variant();
        }
        return slot;
    }

    private static List<Stage.Slot> roll(ServerPlayer p, OrderInstance o) {
        OrderTemplate template = template(o);
        List<Stage.Slot> list = new ArrayList<>();
        if (template != null) {
            for (int i = 0; i < template.enemies().size(); i++) {
                var enemy = template.enemies().get(i);
                int count = enemy.min() + p.getRandom().nextInt(Math.max(1, enemy.max() - enemy.min() + 1));
                for (int n = 0; n < count; n++) list.add(slot(template, i));
            }
        }
        if (o.type != OrderType.PACK) {
            if (list.isEmpty()) list.add(slot(template, 0));
            while (list.size() > 1) list.remove(list.size() - 1);
            if (o.type == OrderType.FLEEING) list.get(0).variant = HollowVariant.SWIFT.id;
        } else {
            while (list.size() > 5) list.remove(list.size() - 1);
            while (list.size() < 3) list.add(slot(template, 0));
        }
        return list;
    }

    @Override
    public void tick(ServerPlayer p, OrderInstance o) {
        if (o.state != OrderState.ACTIVE) return;
        Stage s = STAGES.get(o.id);
        if (s == null) {
            begin(p, o);
            s = STAGES.get(o.id);
        }
        if (s.done || !p.serverLevel().hasChunkAt(o.center)) return;
        s.age++;
        ServerLevel level = p.serverLevel();
        if (o.type == OrderType.RESOLVED) {
            tickResolved(p, o, s);
            return;
        }
        if (o.type == OrderType.PLUS_RESCUE && !o.plusTurned && !tickPlus(p, o, s)) return;
        if (s.done) return;
        boolean peaceful = MissionDifficultyService.isPeaceful(level);
        if (peaceful) return;
        if (s.sequence) {
            if (s.age <= PRESSURE_AT && s.age % 4 == 0) {
                particles(level, ModParticles.DARK_REIATSU.get(), Vec3.atBottomCenterOf(o.center), 6, 2.5, .3, 2.5, .02);
            }
            if (s.age == PRESSURE_AT) {
                sound(level, o.center, SoundEvents.WARDEN_HEARTBEAT, 1.5F, .6F);
                cue(p, new OrderCueS2C(OrderCueS2C.Cue.PRESSURE, p.getId(), RIFT_AT - PRESSURE_AT + 2 * EMERGE_TICKS));
            }
        }
        for (Stage.Slot slot : new ArrayList<>(s.slots)) {
            tickSlot(p, o, s, slot);
            if (s.done) return;
        }
    }

    // ---- Hollows ----

    private void tickSlot(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot) {
        ServerLevel level = p.serverLevel();
        if (slot.dead) return;
        if (slot.mob != null) {
            if (slot.mob.isRemoved()) {
                var reason = slot.mob.getRemovalReason();
                if (reason == Entity.RemovalReason.KILLED) slot.dead = true;
                else if (reason == Entity.RemovalReason.DISCARDED) reset(s, slot);
                else if (level.getEntity(slot.mob.getUUID()) instanceof Mob loaded) slot.mob = loaded;
                return;
            }
            if (!slot.mob.isAlive()) return;
            if (!slot.released) emerge(p, o, s, slot);
            else if (o.type == OrderType.FLEEING) tickFleeing(p, o, s, slot);
            else if (slot.prowling) tickProwl(p, s, slot);
            return;
        }
        if (s.age < slot.riftAt) return;
        if (slot.spawnAt < 0) {
            openRift(p, o, s, slot);
        } else if (s.age >= slot.spawnAt) {
            spawnHollow(p, o, s, slot);
        }
    }

    private static void reset(Stage s, Stage.Slot slot) {
        slot.mob = null;
        slot.released = false;
        slot.spawnAt = -1;
        slot.releaseAt = -1;
        slot.riftAt = s.age + 20;
    }

    private void openRift(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot) {
        if (slot.failingSince >= 0 && (s.age - slot.failingSince) % 20 != 0) return;
        ServerLevel level = p.serverLevel();
        int index = s.slots.indexOf(slot);
        BlockPos anchor = o.center;
        int minimum = 0;
        if (s.slots.size() > 1 && o.type == OrderType.PACK) {
            double angle = Math.PI * 2 * index / s.slots.size();
            anchor = o.center.offset((int) Math.round(Math.cos(angle) * 8), 0, (int) Math.round(Math.sin(angle) * 8));
        } else {
            minimum = 4;
        }
        Vec3 spot = findSpot(p, s, slot, anchor, minimum, minimum + 6);
        if (spot == null && !anchor.equals(o.center)) spot = findSpot(p, s, slot, o.center, 2, 14);
        if (spot == null) {
            failed(p, o, s, slot);
            return;
        }
        slot.spot = spot;
        slot.spawnAt = s.age + EMERGE_TICKS;
        // The rift opens over the head of an ordinary Hollow; a giant needs one of its own size.
        float height = entityType(slot).getHeight();
        boolean giant = height > 4;
        Vec3 rift = spot.add(0, giant ? height * .7 : 3.5, 0);
        particles(level, ModParticles.RIFT_LINE.get(), rift, giant ? 40 : 12, giant ? 1.8 : .7, giant ? 2 : .5, giant ? 1.8 : .7, 0);
        sound(level, BlockPos.containing(rift), (giant ? ModSounds.ORDER_GARGANTA_OPEN : ModSounds.ORDER_RIFT_CRACK).get(), 2F, 1F);
    }

    private static Vec3 findSpot(ServerPlayer p, Stage s, Stage.Slot slot, BlockPos anchor, int minimum, int maximum) {
        if (!(entityType(slot).create(p.serverLevel()) instanceof Mob probe)) return null;
        Vec3 spot = HollowSpawner.placeActor(p, probe, anchor, minimum, maximum, others(s)) ? probe.position() : null;
        probe.discard();
        return spot;
    }

    private static net.minecraft.world.entity.EntityType<?> entityType(Stage.Slot slot) {
        var type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(slot.entity));
        return type == null ? ModEntities.HOLLOW.get() : type;
    }

    private static List<Mob> others(Stage s) {
        List<Mob> list = new ArrayList<>();
        for (Stage.Slot slot : s.slots) if (slot.mob != null && slot.mob.isAlive()) list.add(slot.mob);
        if (s.plus != null) list.add(s.plus);
        return list;
    }

    private void spawnHollow(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot) {
        Mob mob = createHollow(p, o, s, slot, BlockPos.containing(slot.spot), 0, 6);
        if (mob == null) {
            if (slot.failingSince < 0) slot.failingSince = s.age;
            slot.spawnAt = -1;
            slot.riftAt = s.age + 20;
            if (s.age - slot.failingSince >= SPAWN_PATIENCE) failed(p, o, s, slot);
            return;
        }
        slot.failingSince = -1;
        slot.spot = mob.position();
        slot.releaseAt = s.age + EMERGE_TICKS;
        mob.setNoAi(true);
        mob.setInvulnerable(true);
        mob.setPos(slot.spot.x, slot.spot.y + 2, slot.spot.z);
        if (!s.appeared) {
            s.appeared = true;
            int unborn = (int) s.slots.stream().filter(other -> !other.dead).count();
            // Set all at once, so killing the first of a pack never completes the order.
            o.required = o.kills + unborn;
            alert(p, o, OrderAlertS2C.Kind.APPEARED);
        }
        SyncHelper.orders(p);
    }

    private static Mob createHollow(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot, BlockPos anchor,
                                    int minimum, int maximum) {
        Mob mob = HollowSpawner.spawn(p, entityType(slot), anchor, minimum, maximum, others(s), created -> {
            HollowSpawner.tagOrder(created, p, o.id);
            created.getPersistentData().putUUID(TAG_STAGED, s.token);
            // It comes out facing its hunter. Turned before it enters the level: without AI, clients keep the first yaw they get.
            float yaw = (float) Math.toDegrees(Math.atan2(created.getX() - p.getX(), p.getZ() - created.getZ()));
            created.setYRot(yaw);
            created.setYBodyRot(yaw);
            created.setYHeadRot(yaw);
            // Listed before the mob enters the level: unlisted order mobs are dropped on join.
            o.actors.add(created.getUUID());
        });
        if (mob == null) return null;
        if (mob instanceof HollowEntity hollow && slot.variant != null) hollow.setVariant(HollowVariant.byId(slot.variant));
        PlayerCapability.get(p).ifPresent(data ->
                MissionDifficultyService.applyOrderPower(mob, data.getCharacter().getPersonalEra()));
        if (slot.hard) {
            mob.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(HARD_MODIFIER,
                    "bleachmod:turned_soul", .25, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        mob.setHealth(mob.getMaxHealth());
        HollowSpawner.applyDifficulty(mob);
        slot.mob = mob;
        return mob;
    }

    /** No spot for a long while: the pack goes on without this one; alone, the order is lost. */
    private void failed(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot) {
        if (slot.failingSince < 0) slot.failingSince = s.age;
        if (s.age - slot.failingSince < SPAWN_PATIENCE) return;
        s.slots.remove(slot);
        if (o.required > 0) o.required--;
        if (!s.slots.isEmpty()) {
            if (o.required > 0 && o.kills >= o.required) resolve.accept(p, o);
        } else if (o.required > 0 && o.kills >= o.required) {
            s.done = true;
            resolve.accept(p, o);
        } else {
            s.done = true;
            miss.accept(p, o);
        }
    }

    private void emerge(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot) {
        Mob mob = slot.mob;
        ServerLevel level = p.serverLevel();
        if (s.age < slot.releaseAt) {
            double left = (slot.releaseAt - s.age) / (double) EMERGE_TICKS;
            mob.setPos(slot.spot.x, slot.spot.y + 2 * left, slot.spot.z);
            particles(level, ModParticles.DARK_REIATSU.get(), slot.spot.add(0, 3, 0), 4, .5, .5, .5, 0);
            return;
        }
        release(p, slot);
        if (s.slots.indexOf(slot) == 0) howl(p, mob.position());
        slot.prowling = o.type == OrderType.PLUS_RESCUE && s.plus != null;
        if (!slot.prowling) mob.setTarget(p);
    }

    private static void release(ServerPlayer p, Stage.Slot slot) {
        slot.released = true;
        slot.mob.setPos(slot.spot.x, slot.spot.y, slot.spot.z);
        slot.mob.setNoAi(false);
        slot.mob.setInvulnerable(false);
    }

    private static void howl(ServerPlayer p, Vec3 at) {
        ServerLevel level = p.serverLevel();
        sound(level, BlockPos.containing(at), ModSounds.ORDER_HOLLOW_HOWL.get(), 2.5F, 1F);
        particles(level, ModParticles.SHOCK_RING.get(), at.add(0, 1.5, 0), 1, 0, 0, 0, 0);
        for (ServerPlayer viewer : level.players()) {
            if (viewer != p && viewer.position().distanceToSqr(at) <= 32 * 32) {
                cue(viewer, new OrderCueS2C(OrderCueS2C.Cue.SHAKE, viewer.getId(), 6));
            }
        }
        if (p.position().distanceToSqr(at) <= 32 * 32) cue(p, new OrderCueS2C(OrderCueS2C.Cue.SHAKE, p.getId(), 6));
    }

    /** Circles the soul and leaves the player alone until approached or hit. */
    private static void tickProwl(ServerPlayer p, Stage s, Stage.Slot slot) {
        Mob mob = slot.mob;
        if (s.plus == null || mob.getLastHurtByMob() != null || mob.distanceToSqr(p) <= PROWL_RANGE * PROWL_RANGE) {
            slot.prowling = false;
            mob.setTarget(p);
            return;
        }
        if (mob.getTarget() != null) mob.setTarget(null);
        if (s.age % 30 == 0) {
            double angle = s.age / 30 * 1.1;
            mob.getNavigation().moveTo(s.plus.getX() + Math.cos(angle) * 5, s.plus.getY(),
                    s.plus.getZ() + Math.sin(angle) * 5, .8);
        }
    }

    private void tickFleeing(ServerPlayer p, OrderInstance o, Stage s, Stage.Slot slot) {
        Mob mob = slot.mob;
        boolean wounded = mob.getHealth() < mob.getMaxHealth() * FLEE_HEALTH;
        if (!wounded) return;
        slot.farTicks = mob.distanceToSqr(p) > ESCAPE_GAP * ESCAPE_GAP ? slot.farTicks + 1 : 0;
        double dx = mob.getX() - (o.center.getX() + .5), dz = mob.getZ() - (o.center.getZ() + .5);
        if (dx * dx + dz * dz > ESCAPE_DISTANCE * ESCAPE_DISTANCE || slot.farTicks >= ESCAPE_TICKS) {
            particles(p.serverLevel(), ModParticles.DARK_REIATSU.get(), mob.position().add(0, 1, 0), 30, .6, .8, .6, .05);
            mob.discard();
            s.done = true;
            miss.accept(p, o);
            return;
        }
        if (!slot.fleeing && s.age >= slot.fightUntil) {
            slot.fleeing = true;
            slot.fleeSince = s.age;
            mob.setTarget(null);
        }
        if (!slot.fleeing) return;
        if (s.age - slot.fleeSince >= FLEE_TICKS) {
            slot.fleeing = false;
            slot.fightUntil = s.age + FIGHT_TICKS;
            mob.getNavigation().stop();
            mob.setTarget(p);
            return;
        }
        if (mob.getTarget() != null) mob.setTarget(null);
        if (s.age % 2 == 0) particles(p.serverLevel(), ModParticles.DARK_REIATSU.get(), mob.position().add(0, .8, 0), 3, .2, .3, .2, 0);
        if (mob.getNavigation().isDone() || s.age % 20 == 0) {
            Vec3 away = mob instanceof net.minecraft.world.entity.PathfinderMob walker
                    ? DefaultRandomPos.getPosAway(walker, 16, 7, p.position()) : null;
            if (away == null) away = mob.position().add(mob.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(10));
            mob.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
        }
    }

    // ---- Plus soul ----

    /** Returns false when the order ended this tick. */
    private boolean tickPlus(ServerPlayer p, OrderInstance o, Stage s) {
        ServerLevel level = p.serverLevel();
        PlusSoulEntity plus = s.plus;
        if (plus != null && plus.isRemoved()) {
            var reason = plus.getRemovalReason();
            if (reason != null && reason.shouldDestroy()) s.plus = null;
            else if (level.getEntity(plus.getUUID()) instanceof PlusSoulEntity loaded) s.plus = loaded;
            else return true;
        }
        if (s.plus == null) {
            if (s.plusRetries++ % 20 == 0) spawnPlus(p, o, s);
            if (s.plus == null) {
                if (s.plusRetries >= SPAWN_PATIENCE) {
                    s.done = true;
                    miss.accept(p, o);
                    return false;
                }
                return true;
            }
        }
        if (o.plusChainTicks > 0) o.plusChainTicks--;
        s.plus.setChain(o.plusChainTicks, Math.max(1, o.plusChainTotal));
        if (s.age % 20 == 0) SyncHelper.orders(p);
        if (o.plusChainTicks > 0) return true;
        if (MissionDifficultyService.isPeaceful(level)) {
            s.done = true;
            miss.accept(p, o);
            return false;
        }
        if (s.age % 20 == 0 || o.plusChainTicks == 0) turn(p, o, s);
        return true;
    }

    private static void spawnPlus(ServerPlayer p, OrderInstance o, Stage s) {
        Mob mob = HollowSpawner.spawn(p, ModEntities.PLUS_SOUL.get(), o.center, 0, 10, others(s), created -> {
            created.getPersistentData().putUUID(TAG_STAGED, s.token);
            ((PlusSoulEntity) created).setOrderId(o.id);
            o.actors.add(created.getUUID());
        });
        if (mob == null) return;
        s.plus = (PlusSoulEntity) mob;
        s.plus.setChain(o.plusChainTicks, Math.max(1, o.plusChainTotal));
    }

    /** The chain ran out: the soul becomes a Hollow and the order goes on. Retried until a spot fits. */
    private void turn(ServerPlayer p, OrderInstance o, Stage s) {
        Stage.Slot slot = slot(template(o), 0);
        slot.hard = true;
        BlockPos at = s.plus.blockPosition();
        PlusSoulEntity plus = s.plus;
        s.plus = null;
        Mob mob = createHollow(p, o, s, slot, at, 0, 12);
        if (mob == null) {
            s.plus = plus;
            return;
        }
        KonsoService.cancel(p, s);
        plus.discard();
        o.plusTurned = true;
        o.required++;
        slot.spot = mob.position();
        slot.spawnAt = slot.releaseAt = s.age;
        release(p, slot);
        mob.setTarget(p);
        s.slots.add(slot);
        sound(p.serverLevel(), at, ModSounds.ORDER_RIFT_CRACK.get(), 2F, .7F);
        howl(p, mob.position());
        alert(p, o, OrderAlertS2C.Kind.PLUS_TURNED);
        SyncHelper.orders(p);
    }

    // ---- Already resolved ----

    private void tickResolved(ServerPlayer p, OrderInstance o, Stage s) {
        ServerLevel level = p.serverLevel();
        if (s.shinigami != null && s.shinigami.isRemoved()) s.shinigami = null;
        if (s.shinigami == null) {
            if (s.shinigamiRetries++ % 20 != 0) return;
            Mob mob = HollowSpawner.spawn(p, ModEntities.ORDER_SHINIGAMI.get(), o.center, 0, 10, new ArrayList<>(),
                    created -> {
                        created.getPersistentData().putUUID(TAG_STAGED, s.token);
                        o.actors.add(created.getUUID());
                    });
            if (mob == null) {
                if (s.shinigamiRetries >= SPAWN_PATIENCE) {
                    s.done = true;
                    miss.accept(p, o);
                }
                return;
            }
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASAUCHI.get()));
            s.shinigami = (OrderShinigamiEntity) mob;
            SyncHelper.orders(p);
        }
        if (s.age % 6 == 0 && s.age < 200) {
            particles(level, ModParticles.DARK_REIATSU.get(), s.shinigami.position().add(1.5, .8, 0), 2, .4, .4, .4, 0);
        }
        if (p.distanceToSqr(s.shinigami) > 36) return;
        p.sendSystemMessage(Component.translatable("bleachmod.order.shinigami.line." + (1 + p.getRandom().nextInt(6))));
        s.shinigami.leave(200);
        s.done = true;
        o.resolvedByOther = true;
        resolve.accept(p, o);
    }

    // ---- End ----

    @Override
    public void end(ServerPlayer p, OrderInstance o) {
        Stage s = STAGES.remove(o.id);
        if (s == null) return;
        KonsoService.cancel(p, s);
        for (Stage.Slot slot : s.slots) if (slot.mob != null && slot.mob.isAlive()) slot.mob.discard();
        // A soul on its way up and a Shinigami taking leave finish on their own.
        if (s.plus != null && !s.plus.isAscending()) s.plus.discard();
        if (s.shinigami != null && !s.shinigami.isLeaving()) s.shinigami.discard();
        if (s.sequence && s.age < RIFT_AT + 2 * EMERGE_TICKS) cue(p, new OrderCueS2C(OrderCueS2C.Cue.PRESSURE, p.getId(), 0));
    }

    /** Leftovers of a scene whose memory was lost. */
    private static void discardActors(ServerLevel level, OrderInstance o) {
        for (UUID id : o.actors) {
            Entity actor = level.getEntity(id);
            if (actor != null && actor.getPersistentData().hasUUID(TAG_STAGED)) actor.discard();
        }
        o.actors.clear();
    }

    // ---- Helpers ----

    static void cue(ServerPlayer p, OrderCueS2C cue) { NetworkHandler.sendToPlayer(cue, p); }

    private static void alert(ServerPlayer p, OrderInstance o, OrderAlertS2C.Kind kind) {
        NetworkHandler.sendToPlayer(new OrderAlertS2C(kind, o.id, o.type), p);
    }

    static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(type, at.x, at.y, at.z, count, dx, dy, dz, speed);
    }

    static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at, sound, SoundSource.HOSTILE, volume, pitch);
    }

    // ---- Events ----

    @SubscribeEvent
    public static void keepCalm(LivingChangeTargetEvent event) {
        if (event.getNewTarget() == null || !(event.getEntity() instanceof Mob mob)
                || !mob.getPersistentData().hasUUID(TAG_STAGED)) return;
        for (Stage s : STAGES.values()) {
            for (Stage.Slot slot : s.slots) {
                if (slot.mob != mob) continue;
                // Being hit ends the prowl at once, so the Hollow can answer.
                if (slot.fleeing || slot.prowling && mob.getLastHurtByMob() == null
                        && mob.distanceToSqr(event.getNewTarget()) > PROWL_RANGE * PROWL_RANGE) event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void dropLeftovers(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !event.loadedFromDisk()) return;
        var tag = event.getEntity().getPersistentData();
        if (!tag.hasUUID(TAG_STAGED)) return;
        UUID token = tag.getUUID(TAG_STAGED);
        if (STAGES.values().stream().noneMatch(s -> s.token.equals(token))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void interruptKonso(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getAmount() <= 0) return;
        for (Stage s : STAGES.values()) {
            if (s.konso != null && s.konso.player().equals(p.getUUID())) KonsoService.interrupt(p, s);
        }
    }

    @SubscribeEvent
    public static void clear(ServerStoppedEvent event) { STAGES.clear(); }
}
