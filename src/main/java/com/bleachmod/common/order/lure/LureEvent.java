package com.bleachmod.common.order.lure;

import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.s2c.LureStateS2C;
import com.bleachmod.common.order.LureService;
import com.bleachmod.common.order.OrderService;
import com.bleachmod.common.quest.MissionDifficultyService;
import com.bleachmod.common.spawn.HollowSpawner;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.HollowVariant;
import com.bleachmod.entity.StoryMenosEntity;
import com.bleachmod.init.ModItems;
import com.bleachmod.init.ModParticles;
import com.bleachmod.init.ModSounds;
import com.bleachmod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/** One running lure: waves, the cracking sky and the Menos. */
public final class LureEvent {
    public static final int WAVE_TICKS = 1200, SKY_CRACK_TICKS = 200, LINGER_TICKS = 400;
    public static final int MENOS_LIMIT_TICKS = 6000, MAX_ALIVE = 6, MENOS_FRAGMENTS = 4;
    public static final double LEAVE_DISTANCE = 64;
    private static final int FIRST_WAVE_DELAY = 20, WAVE_INTERVAL = 160, CLEARED_INTERVAL = 40, PULSE_INTERVAL = 60;
    private static final UUID HEALTH_BONUS = UUID.fromString("8d5c0c1a-5a0e-4b7e-9d5a-2b8b4f0a6c31");

    private final ServerPlayer player;
    private final ServerLevel level;
    private final BlockPos center;
    private final List<Mob> hollows = new ArrayList<>();
    private LureStateS2C.Phase phase = LureStateS2C.Phase.WAVES;
    @Nullable private StoryMenosEntity menos;
    private int ticks = WAVE_TICKS;
    private int age;
    private int waveCooldown = FIRST_WAVE_DELAY;
    private int kills;
    private long skyCrackAt = -1, menosAt = -1;
    private DoubleSupplier random;

    public LureEvent(ServerPlayer player) {
        this.player = player;
        this.level = player.serverLevel();
        this.center = player.blockPosition();
        this.random = () -> level.random.nextDouble();
    }

    public ServerPlayer player() { return player; }
    public BlockPos center() { return center; }
    public LureStateS2C.Phase phase() { return phase; }
    public int kills() { return kills; }
    public int remainingTicks() { return ticks; }
    public List<Mob> hollows() { return hollows; }
    @Nullable public StoryMenosEntity menos() { return menos; }
    public long skyCrackAt() { return skyCrackAt; }
    public long menosAt() { return menosAt; }

    /** Test seams: the chance roll, the score and the clock. */
    public void setRandom(DoubleSupplier random) { this.random = random; }
    public void setKills(int kills) { this.kills = kills; }
    public void setRemainingTicks(int ticks) { this.ticks = Math.max(1, ticks); }

    public void tick() {
        if (player.isRemoved() || !player.isAlive() || player.hasDisconnected() || player.level() != level
                || MissionDifficultyService.isPeaceful(level)
                || player.position().distanceToSqr(center.getCenter()) > LEAVE_DISTANCE * LEAVE_DISTANCE) {
            LureService.end(this, true);
            return;
        }
        age++;
        hollows.removeIf(mob -> !mob.isAlive() || mob.isRemoved());
        switch (phase) {
            case WAVES -> tickWaves();
            case SKY_CRACK -> tickSkyCrack();
            case MENOS -> tickMenos();
            default -> { }
        }
        if (LureService.event(player) == this && age % 20 == 0) sync();
    }

    private void tickWaves() {
        hunt();
        if (age % PULSE_INTERVAL == 1) pulse();
        if (--ticks <= 0) {
            finishWaves();
            return;
        }
        if (hollows.isEmpty()) waveCooldown = Math.min(waveCooldown, CLEARED_INTERVAL);
        if (waveCooldown > 0) {
            waveCooldown--;
            return;
        }
        LureRules.Wave wave = LureRules.wave(kills);
        int count = Math.min(wave.size(), MAX_ALIVE - hollows.size());
        for (int i = 0; i < count; i++) spawnHollow(wave.variants().get(i % wave.variants().size()), wave.healthBonus());
        waveCooldown = WAVE_INTERVAL;
    }

    private void hunt() {
        for (Mob mob : hollows) if (mob.getTarget() != player) mob.setTarget(player);
    }

    private void pulse() {
        level.sendParticles(ModParticles.LURE_RING.get(), center.getX() + .5, center.getY() + .4, center.getZ() + .5, 1, 0, 0, 0, 0);
        level.playSound(null, center, ModSounds.ORDER_LURE_PULSE.get(), SoundSource.PLAYERS, 1.5F, 1F);
        notify(ModSounds.ORDER_BEEP.get());
    }

    private BlockPos around(int minimum, int spread) {
        double angle = level.random.nextDouble() * Math.PI * 2;
        double radius = minimum + level.random.nextInt(spread + 1);
        return center.offset((int) Math.round(Math.cos(angle) * radius), 0, (int) Math.round(Math.sin(angle) * radius));
    }

    private void spawnHollow(HollowVariant variant, double healthBonus) {
        List<Mob> prepared = new ArrayList<>(hollows);
        Mob mob = HollowSpawner.spawn(player, ModEntities.HOLLOW.get(), around(10, 8), 0, 6, prepared,
                m -> HollowSpawner.tagLure(m, player));
        if (mob == null) mob = HollowSpawner.spawn(player, ModEntities.HOLLOW.get(), center, 6, 22, prepared,
                m -> HollowSpawner.tagLure(m, player));
        if (mob == null) return;
        if (mob instanceof HollowEntity hollow) {
            hollow.setVariant(variant);
            var health = hollow.getAttribute(Attributes.MAX_HEALTH);
            if (healthBonus > 0 && health != null) health.addPermanentModifier(new AttributeModifier(HEALTH_BONUS,
                    "bleachmod:lure_wave_health", healthBonus, AttributeModifier.Operation.MULTIPLY_TOTAL));
            hollow.setHealth(hollow.getMaxHealth());
        }
        HollowSpawner.applyDifficulty(mob);
        mob.setTarget(player);
        hollows.add(mob);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1, mob.getZ(), 12, .5, .8, .5, .02);
    }

    private void finishWaves() {
        double chance = LureRules.menosChance(kills, MissionDifficultyService.forPlayer(player));
        if (chance > 0 && random.getAsDouble() < chance && hasRoomForMenos()) startSkyCrack();
        else LureService.end(this, false);
    }

    private boolean hasRoomForMenos() {
        StoryMenosEntity probe = ModEntities.STORY_MENOS.get().create(level);
        if (probe == null) return false;
        boolean room = HollowSpawner.placeActor(player, probe, center, 6, 20, List.of());
        probe.discard();
        return room;
    }

    public void forceMenos() {
        if (phase != LureStateS2C.Phase.WAVES) return;
        if (hasRoomForMenos()) startSkyCrack();
        else LureService.end(this, false);
    }

    private void startSkyCrack() {
        phase = LureStateS2C.Phase.SKY_CRACK;
        ticks = SKY_CRACK_TICKS;
        skyCrackAt = level.getGameTime();
        for (Mob mob : hollows) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setNoAi(true);
            mob.setXRot(-65);
        }
        player.displayClientMessage(Component.translatable("bleachmod.lure.sky_crack"), true);
        notify(ModSounds.ORDER_SKY_CRACK.get());
        sync();
    }

    private void tickSkyCrack() {
        if (--ticks <= 0) openGarganta();
    }

    private void openGarganta() {
        List<Mob> prepared = new ArrayList<>(hollows);
        Mob mob = HollowSpawner.spawn(player, ModEntities.STORY_MENOS.get(), around(12, 3), 0, 6, prepared,
                m -> HollowSpawner.tagLure(m, player));
        if (mob == null) mob = HollowSpawner.spawn(player, ModEntities.STORY_MENOS.get(), center, 6, 20, prepared,
                m -> HollowSpawner.tagLure(m, player));
        if (!(mob instanceof StoryMenosEntity spawned)) {
            LureService.end(this, false); // No room left: cancel quietly.
            return;
        }
        menos = spawned;
        HollowSpawner.applyDifficulty(spawned);
        spawned.setTarget(player);
        for (Mob hollow : hollows) hollow.setNoAi(false);
        phase = LureStateS2C.Phase.MENOS;
        ticks = MENOS_LIMIT_TICKS;
        menosAt = level.getGameTime();
        notify(ModSounds.ORDER_GARGANTA_OPEN.get());
        sync();
    }

    private void tickMenos() {
        hunt();
        if (menos == null || !menos.isAlive() || menos.isRemoved() || --ticks <= 0) LureService.end(this, false);
    }

    /** A death of one of this lure's enemies; only the user's kills score. */
    void onDeath(Mob mob, boolean byUser) {
        if (mob == menos) {
            ItemStack reward = new ItemStack(ModItems.MASK_FRAGMENT.get(), MENOS_FRAGMENTS);
            if (!player.getInventory().add(reward)) player.drop(reward, false);
            LureService.end(this, false);
            return;
        }
        if (hollows.remove(mob) && byUser) {
            kills++;
            OrderService.awardLureKill(player);
            sync();
        }
    }

    /** Called by the service once the event is out of the map. */
    public void close(boolean immediate) {
        for (Mob mob : hollows) {
            mob.setNoAi(false);
            if (immediate) vanish(mob);
        }
        // A defeated Menos finishes its own retreat.
        if (menos != null && menos.isAlive()) vanish(menos);
        if (!player.hasDisconnected())
            NetworkHandler.sendToPlayer(new LureStateS2C(false, kills, 0, LureStateS2C.Phase.NONE), player);
    }

    public static void vanish(Mob mob) {
        if (mob.isRemoved()) return;
        if (mob.level() instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 10, .3, .5, .3, .02);
        mob.discard();
    }

    public void sync() {
        int remaining = phase == LureStateS2C.Phase.MENOS ? 0 : ticks;
        NetworkHandler.sendToPlayer(new LureStateS2C(true, kills, remaining, phase), player);
    }

    private void notify(SoundEvent sound) {
        player.playNotifySound(sound, SoundSource.PLAYERS, 1F, 1F);
    }
}
