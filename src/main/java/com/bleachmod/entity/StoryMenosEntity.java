package com.bleachmod.entity;

import com.bleachmod.common.network.s2c.AreaWarningS2C;
import com.bleachmod.common.visual.WarningArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animation.RawAnimation;

/** Menos Grande: stomp, aimed Cero and inhale. Numbers are provisional early-campaign tuning at Normal difficulty. */
public final class StoryMenosEntity extends StoryBossEntity {
    public static final float WIDTH = 3.2F, HEIGHT = 9.0F;
    public static final int STOMP = 1, CERO = 2, INHALE = 3;
    public static final int STOMP_IMPACT_TICK = 24, STOMP_TOTAL_TICKS = 44, STOMP_COOLDOWN = 60;
    public static final double STOMP_RADIUS = 4.5, STOMP_FORWARD = 2.5;
    public static final float STOMP_DAMAGE = 8;
    public static final int CERO_LOCK_TICK = 35, CERO_FIRE_TICK = 50, CERO_TOTAL_TICKS = 80, CERO_COOLDOWN = 200, CERO_COOLDOWN_ENRAGED = 140;
    public static final double CERO_LENGTH = 24, CERO_WIDTH = 1.5;
    public static final float CERO_DAMAGE = 9;
    public static final int INHALE_WINDUP_TICKS = 20, INHALE_PULL_END_TICK = 60, INHALE_TOTAL_TICKS = 70, INHALE_COOLDOWN = 260, INHALE_DAMAGE_INTERVAL = 10;
    public static final double INHALE_RANGE = 10, INHALE_DAMAGE_RADIUS = 3, INHALE_PULL_FORCE = .10;
    public static final float INHALE_DAMAGE = 1;
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.boss.idle");
    private static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("animation.boss.walk");
    private static final RawAnimation STOMP_ANIMATION = RawAnimation.begin().thenPlay("animation.boss.slam");
    private static final RawAnimation CERO_ANIMATION = RawAnimation.begin().thenPlay("animation.boss.charge");
    private static final RawAnimation INHALE_ANIMATION = RawAnimation.begin().thenPlay("animation.boss.melee");
    private static final DustParticleOptions CERO_RED = new DustParticleOptions(new Vector3f(1F, .08F, .08F), 1.8F);
    private Vec3 ceroDirection = Vec3.ZERO;

    public StoryMenosEntity(EntityType<? extends StoryMenosEntity> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.ATTACK_DAMAGE, STOMP_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, .12).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }
    public static float maxSingleHitDamage() { return Math.max(STOMP_DAMAGE, Math.max(CERO_DAMAGE, INHALE_DAMAGE)); }

    /** Nine free blocks above the feet across the footprint: a Menos never starts under a ceiling. */
    public static boolean hasHeadroom(ServerLevel level, BlockPos feet) {
        double x = feet.getX() + .5, z = feet.getZ() + .5, half = WIDTH / 2;
        var column = new AABB(x - half, feet.getY(), z - half, x + half, feet.getY() + HEIGHT, z + half);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(column.minX, column.minY, column.minZ),
                BlockPos.containing(column.maxX, column.maxY - 1.0E-3, column.maxZ)))
            if (!level.hasChunkAt(pos)) return false;
        return level.noCollision(column);
    }

    public Vec3 getCeroDirection() { return ceroDirection; }
    private Vec3 head() { return getEyePosition(); }

    @Override public boolean retreatsOnDefeat() { return true; }
    @Override protected double chaseSpeed() { return .9; }
    @Override protected int maxCooldown(int attack) {
        return switch (attack) { case STOMP -> STOMP_COOLDOWN; case CERO -> CERO_COOLDOWN; case INHALE -> INHALE_COOLDOWN; default -> 0; };
    }
    @Override protected int cooldownFor(int attack) { return attack == CERO && enraged() ? CERO_COOLDOWN_ENRAGED : super.cooldownFor(attack); }
    @Override protected int totalTicks(int attack) {
        return switch (attack) { case STOMP -> STOMP_TOTAL_TICKS; case CERO -> CERO_TOTAL_TICKS; default -> INHALE_TOTAL_TICKS; };
    }
    @Override protected int windupTicks(int attack) {
        return switch (attack) { case STOMP -> STOMP_IMPACT_TICK; case CERO -> CERO_FIRE_TICK; case INHALE -> INHALE_WINDUP_TICKS; default -> 0; };
    }
    @Override protected boolean canBegin(int attack, LivingEntity target) {
        double distance = flatDistance(target);
        return switch (attack) {
            case STOMP -> distance <= STOMP_FORWARD + STOMP_RADIUS - .5;
            case CERO -> distance <= CERO_LENGTH - 2 && hasLineOfSight(target);
            case INHALE -> distance <= INHALE_RANGE;
            default -> false;
        };
    }
    @Override protected void onAttackStart(int attack, LivingEntity target) {
        if (attack == CERO) aimAt(target);
        switch (attack) {
            case STOMP -> warn(WarningArea.circle(STOMP_RADIUS).between(-2.3, 2), position().add(forward().scale(STOMP_FORWARD)), STOMP_IMPACT_TICK, STOMP_IMPACT_TICK, .6F, .6F);
            // The pull reaches further, but only this circle hurts; it does until the inhale ends.
            case INHALE -> warn(WarningArea.circle(INHALE_DAMAGE_RADIUS).between(-4.8, 5), position(), INHALE_WINDUP_TICKS + INHALE_DAMAGE_INTERVAL, INHALE_PULL_END_TICK, AreaWarningS2C.NO_WALLS, 0);
            default -> { }
        }
        playSound(attack == CERO ? SoundEvents.BEACON_ACTIVATE : SoundEvents.RAVAGER_ROAR, 2F, .5F);
    }

    private void aimAt(LivingEntity target) {
        Vec3 aim = target.position().add(0, target.getBbHeight() / 2, 0).subtract(head());
        if (aim.lengthSqr() < 1.0E-4) aim = forward();
        ceroDirection = aim.normalize();
        faceToward(target.position());
    }

    @Override protected void onAttackTick(int attack, int tick) {
        switch (attack) {
            case STOMP -> {
                Vec3 point = position().add(forward().scale(STOMP_FORWARD));
                if (tick == STOMP_IMPACT_TICK) stomp(point);
            }
            case CERO -> ceroTick(tick);
            case INHALE -> inhaleTick(tick);
            default -> { }
        }
    }

    private void stomp(Vec3 point) {
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(point.x - STOMP_RADIUS, getY() - 1, point.z - STOMP_RADIUS,
                point.x + STOMP_RADIUS, getY() + 3, point.z + STOMP_RADIUS), this::canTarget)) {
            if (Math.hypot(victim.getX() - point.x, victim.getZ() - point.z) > STOMP_RADIUS || victim.getY() > getY() + 2
                    || victim.getBoundingBox().maxY < getY() - .5
                    || blocked(point.add(0, .6, 0), victim.position().add(0, .6, 0))) continue;
            strike(victim, STOMP_DAMAGE, .9);
        }
        if (level() instanceof ServerLevel server) com.bleachmod.common.visual.GroundBurst.raise(server, new Vec3(point.x, getY(), point.z), 1.6, 70);
        playSound(SoundEvents.GENERIC_EXPLODE, 2F, .55F);
    }

    private void ceroTick(int tick) {
        if (tick <= CERO_LOCK_TICK && canTarget(attackTarget())) aimAt(attackTarget()); // After the lock the direction never changes.
        if (tick < CERO_FIRE_TICK && tick % 2 == 0) {
            Vec3 mouth = head().add(ceroDirection.scale(1.2));
            double size = tick / (double) CERO_FIRE_TICK;
            particles(CERO_RED, mouth.x, mouth.y, mouth.z, 3 + (int) (size * 8), .4 * size + .1, .4 * size + .1, .4 * size + .1, 0);
        }
        if (tick == CERO_LOCK_TICK) { // only now is the place known
            playSound(SoundEvents.ENDERMAN_STARE, 2F, .5F); Vec3 mouth = head(); double height = mouth.y - getY();
            warn(WarningArea.beam(CERO_LENGTH, CERO_WIDTH + WarningArea.PLAYER, (float) Math.toDegrees(Math.atan2(-ceroDirection.x, ceroDirection.z)), height, ceroDirection.y), new Vec3(mouth.x, getY(), mouth.z), CERO_FIRE_TICK, CERO_FIRE_TICK, (float) height, WarningArea.BODY);
        }
        if (tick == CERO_FIRE_TICK) fireCero();
    }
    private void fireCero() {
        Vec3 start = head(), end = start.add(ceroDirection.scale(CERO_LENGTH));
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(CERO_WIDTH + 2), this::canTarget)) {
            Vec3 center = victim.position().add(0, victim.getBbHeight() / 2, 0);
            if (distanceToSegment(center, start, end) > CERO_WIDTH / 2 + victim.getBbWidth() / 2 || blocked(start, center)) continue;
            strike(victim, CERO_DAMAGE, 1.2);
        }
        // Beam particles stop short of each target player's eyes so the hit does not blind the screen (damage unchanged).
        var eyes = new java.util.ArrayList<Vec3>();
        for (var player : level().players()) if (canTarget(player) && player.distanceToSqr(start) <= (CERO_LENGTH + 4) * (CERO_LENGTH + 4))
            eyes.add(player.getEyePosition());
        for (double d = 1; d <= CERO_LENGTH; d += 1) {
            Vec3 at = start.add(ceroDirection.scale(d));
            if (nearAnyEye(at, eyes)) continue;
            particles(CERO_RED, at.x, at.y, at.z, 2, .3, .3, .3, 0);
            if ((int) d % 3 == 0) particles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, .2, .2, .2, .02);
        }
        playSound(SoundEvents.GENERIC_EXPLODE, 2F, 1.6F);
    }
    /** Particle-free radius around a targeted player's eyes; covers the particle spread too. */
    public static final double CERO_EYE_CLEARANCE = 2.5;
    public static boolean nearAnyEye(Vec3 point, java.util.List<Vec3> eyes) {
        for (Vec3 eye : eyes) if (point.distanceToSqr(eye) < CERO_EYE_CLEARANCE * CERO_EYE_CLEARANCE) return true;
        return false;
    }
    /** Distance from a point to the segment a-b. */
    public static double distanceToSegment(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 line = b.subtract(a);
        double t = Math.max(0, Math.min(1, point.subtract(a).dot(line) / line.lengthSqr()));
        return point.distanceTo(a.add(line.scale(t)));
    }

    private void inhaleTick(int tick) {
        if (tick < INHALE_WINDUP_TICKS) {
            if (tick % 4 == 0) particles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * .85, getZ(), 6, 1, .5, 1, .02);
            return;
        }
        if (tick > INHALE_PULL_END_TICK) return;
        boolean damageTick = (tick - INHALE_WINDUP_TICKS) % INHALE_DAMAGE_INTERVAL == 0 && tick > INHALE_WINDUP_TICKS;
        for (var victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(INHALE_RANGE, 3, INHALE_RANGE), this::canTarget)) {
            double distance = flatDistance(victim);
            if (distance > INHALE_RANGE) continue;
            if (distance > INHALE_DAMAGE_RADIUS - 1) {
                Vec3 pull = position().subtract(victim.position()).multiply(1, 0, 1).normalize().scale(INHALE_PULL_FORCE);
                victim.setDeltaMovement(victim.getDeltaMovement().add(pull));
                victim.hurtMarked = true;
            }
            if (damageTick && distance <= INHALE_DAMAGE_RADIUS) strike(victim, INHALE_DAMAGE, 0, true);
        }
        if (tick % 5 == 0) particles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * .85, getZ(), 4, 1, .5, 1, -.1);
    }

    @Override protected boolean combatTick(LivingEntity target) {
        double distance = flatDistance(target);
        if (distance <= STOMP_FORWARD + STOMP_RADIUS - 1.5 && beginAttack(STOMP, target)) return true;
        if (distance <= INHALE_RANGE && distance > 5 && beginAttack(INHALE, target)) return true;
        if (distance > 4 && beginAttack(CERO, target)) return true;
        return distance <= 3;
    }
    @Override protected RawAnimation animation(int attack, boolean moving) {
        return switch (attack) {
            case STOMP -> STOMP_ANIMATION;
            case CERO -> CERO_ANIMATION;
            case INHALE -> INHALE_ANIMATION;
            default -> moving ? WALK_ANIMATION : IDLE_ANIMATION;
        };
    }
}
