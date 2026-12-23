package com.bleachmod.entity;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.MissionDifficultyService;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Shared contract of the story bosses that fight a single quest owner: owner-only targeting and boss bar,
 * a server-owned attack clock synced to clients, per-attack cooldowns (counted from attack start), an optional
 * phase, and a retreat-on-defeat body removal. Hit checks belong to the subclasses and run only on impact ticks.
 * Damage figures are provisional early-campaign tuning at Normal difficulty.
 */
public abstract class StoryBossEntity extends Monster implements GeoEntity {
    public static final int IDLE = 0;
    /** Ticks a retreating boss lingers (with smoke) after its health reaches zero. */
    public static final int RETREAT_TICKS = 10;
    private static final int MAX_ATTACKS = 8;
    private static final EntityDataAccessor<Integer> ATTACK = SynchedEntityData.defineId(StoryBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_TICK = SynchedEntityData.defineId(StoryBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(StoryBossEntity.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar;
    private final int[] cooldowns = new int[MAX_ATTACKS];
    private LivingEntity attackTarget;
    private float attackYaw;
    /** Real server ticks since the current attack began; the synced attack tick is the logical clock derived from it. */
    private int realAttackAge;
    /** Pre-impact length of the current attack in logical ticks (0 = not scaled) and in real ticks at the owner's mission difficulty. */
    private int windupBase, windupReal;
    private boolean missionHealthApplied;
    private int warning;

    protected StoryBossEntity(EntityType<? extends StoryBossEntity> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        xpReward = 0; // Campaign reward belongs to the story, not the kill.
        setPersistenceRequired();
        bossBar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.PROGRESS);
    }

    // ---- contract for subclasses -------------------------------------------------------------------------------
    /** True when the body vanishes shortly after defeat instead of falling over. */
    public abstract boolean retreatsOnDefeat();
    /** Largest value {@link #cooldownFor} can return for this attack; also the clamp for saved cooldowns. */
    protected abstract int maxCooldown(int attack);
    protected abstract int totalTicks(int attack);
    protected abstract void onAttackTick(int attack, int tick);
    protected abstract RawAnimation animation(int attack, boolean moving);
    /** Picks and starts an attack. Returns true when the boss is content to hold its position. */
    protected abstract boolean combatTick(LivingEntity target);
    protected int cooldownFor(int attack) { return maxCooldown(attack); }
    /**
     * Logical ticks before the attack's first damaging moment (the time the player has to read it); the mission
     * difficulty stretches or shrinks only this part. 0 leaves the attack unscaled.
     */
    protected int windupTicks(int attack) { return 0; }
    protected int maxPhase() { return 1; }
    /**
     * Shows everyone near where the attack in progress will hurt. {@code hit}: its tick of damage, on the same logical clock as {@link #windupTicks}, so the difficulty stretches both together.
     * {@code last}: the last tick that still hurts there. See AreaWarningS2C for {@code eye} and {@code body}. Refused below ten real ticks.
     */
    protected void warn(com.bleachmod.common.visual.WarningArea area, Vec3 center, int hit, int last, float eye, float body) {
        com.bleachmod.common.AreaWarnings.end(warning); int fill = realTick(hit) - realAttackAge;
        warning = com.bleachmod.common.AreaWarnings.announce(this, com.bleachmod.common.network.s2c.AreaWarningS2C.CLAW, area, center, eye, body, fill, realTick(last) - realTick(hit), this::canTarget);
    }
    /** First real tick on which the logical clock has reached this one. */
    private int realTick(int logical) { return windupBase <= 0 || windupReal == windupBase ? logical : logical <= windupBase ? (logical * windupReal + windupBase - 1) / windupBase : windupReal + logical - windupBase; }
    protected boolean canBegin(int attack, LivingEntity target) { return true; }
    protected void onAttackStart(int attack, LivingEntity target) { }
    protected void onAttackEnd(int attack) { }
    /** Per-tick hook before the attack clock advances (phase changes, stun). */
    protected void tickBoss() { }
    /** True while the boss can neither attack nor move (stun, release). */
    protected boolean isBusy() { return false; }
    protected boolean movementLocked() { return isAttacking() || isBusy(); }
    protected double chaseSpeed() { return 1.0; }

    // ---- state -------------------------------------------------------------------------------------------------
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ATTACK, IDLE);
        entityData.define(ATTACK_TICK, 0);
        entityData.define(PHASE, 1);
    }
    public int getAttackId() { return entityData.get(ATTACK); }
    public int getAttackTick() { return entityData.get(ATTACK_TICK); }
    public boolean isAttacking() { return getAttackId() != IDLE; }
    public int getCooldown(int attack) { return attack > 0 && attack < MAX_ATTACKS ? cooldowns[attack] : 0; }
    public int getPhase() { return entityData.get(PHASE); }
    protected void setPhase(int phase) { entityData.set(PHASE, Mth.clamp(phase, 1, maxPhase())); }
    protected LivingEntity attackTarget() { return attackTarget; }
    protected float attackYaw() { return attackYaw; }
    protected boolean enraged() { return getHealth() <= getMaxHealth() * .5F; }

    public boolean canTarget(LivingEntity target) {
        if (target == null || target == this || target instanceof StoryBossEntity || target instanceof GrandFisherLureEntity
                || !target.isAlive() || target.isRemoved() || target.level() != level()
                || target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        var tag = getPersistentData();
        return !tag.hasUUID(Reference.TAG_QUEST_OWNER) || target.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER));
    }

    /** The quest owner (or the current target when the boss is not quest-bound) if present in this level. */
    protected LivingEntity currentVictim() {
        var target = getTarget();
        if (canTarget(target)) return target;
        var tag = getPersistentData();
        if (tag.hasUUID(Reference.TAG_QUEST_OWNER) && level() instanceof ServerLevel server) {
            var player = server.getServer().getPlayerList().getPlayer(tag.getUUID(Reference.TAG_QUEST_OWNER));
            if (canTarget(player)) return player;
        }
        return null;
    }

    public final boolean beginAttack(int attack, LivingEntity target) {
        if (level().isClientSide || !isAlive() || isNoAi() || isAttacking() || isBusy() || attack <= IDLE || attack >= MAX_ATTACKS
                || cooldowns[attack] > 0 || !canTarget(target) || !canBegin(attack, target)) return false;
        setTarget(target);
        attackTarget = target;
        Vec3 direction = target.position().subtract(position());
        attackYaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        applyYaw(attackYaw);
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        cooldowns[attack] = cooldownFor(attack);
        realAttackAge = 0;
        windupBase = Math.max(0, windupTicks(attack));
        windupReal = windupBase > 0 ? MissionDifficultyService.scaleWindup(this, windupBase) : 0;
        entityData.set(ATTACK, attack);
        entityData.set(ATTACK_TICK, 0);
        onAttackStart(attack, target);
        return true;
    }

    public void cancelAttack() {
        int old = getAttackId();
        entityData.set(ATTACK, IDLE);
        entityData.set(ATTACK_TICK, 0);
        attackTarget = null;
        realAttackAge = 0;
        com.bleachmod.common.AreaWarnings.end(warning); warning = 0;
        if (old != IDLE) onAttackEnd(old);
    }

    @Override public void setNoAi(boolean value) { super.setNoAi(value); if (value) cancelAttack(); }

    @Override public void travel(Vec3 input) {
        if (movementLocked()) { setDeltaMovement(0, getDeltaMovement().y, 0); super.travel(Vec3.ZERO); }
        else super.travel(input);
    }

    @Override public void aiStep() {
        if (!level().isClientSide) serverTick();
        super.aiStep();
    }

    private void serverTick() {
        bossBar.setName(getDisplayName());
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        if (!isAlive()) return;
        applyMissionHealth();
        for (int i = 0; i < MAX_ATTACKS; i++) if (cooldowns[i] > 0) cooldowns[i]--;
        tickBoss();
        int attack = getAttackId();
        if (attack == IDLE) return;
        if (isNoAi() || isBusy() || !canTarget(attackTarget)) { cancelAttack(); return; }
        getNavigation().stop();
        applyYaw(attackYaw);
        // The logical clock runs at 1/scale per real tick until the impact, then at 1 per tick. At NORMAL it equals the real age.
        int next = logicalTick(++realAttackAge);
        for (int age = getAttackTick() + 1; age <= next; age++) {
            entityData.set(ATTACK_TICK, age);
            onAttackTick(attack, age);
            if (getAttackId() != attack) return;
            if (age >= totalTicks(attack)) { cancelAttack(); return; }
        }
    }

    private int logicalTick(int real) {
        if (windupBase <= 0 || windupReal == windupBase) return real;
        return real <= windupReal ? real * windupBase / windupReal : windupBase + real - windupReal;
    }

    /** Applies the owner's mission health multiplier once the owner is online; idempotent, so reloads are safe. */
    private void applyMissionHealth() {
        if (missionHealthApplied || !getPersistentData().hasUUID(Reference.TAG_QUEST_OWNER) || MissionDifficultyService.owner(this) == null) return;
        missionHealthApplied = true;
        MissionDifficultyService.applyHealth(this);
    }

    protected void setAttackYaw(float yaw) { attackYaw = yaw; applyYaw(yaw); }
    protected void faceToward(Vec3 point) {
        Vec3 direction = point.subtract(position());
        if (direction.x * direction.x + direction.z * direction.z > 1.0E-4)
            setAttackYaw((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
    }
    private void applyYaw(float yaw) { setYRot(yaw); setYBodyRot(yaw); setYHeadRot(yaw); }
    protected Vec3 forward() {
        return new Vec3(-Math.sin(Math.toRadians(attackYaw)), 0, Math.cos(Math.toRadians(attackYaw)));
    }

    // ---- hit helpers: every check runs on an impact tick, never on contact ---------------------------------------
    protected double flatDistance(Entity other) { return Math.hypot(other.getX() - getX(), other.getZ() - getZ()); }
    protected boolean verticalOverlap(LivingEntity victim) {
        return victim.getBoundingBox().maxY > getY() - .5 && victim.getY() < getY() + getBbHeight();
    }
    /** Cosine between the locked facing and the direction to the point, on the horizontal plane. */
    protected double facingDot(Vec3 point) {
        Vec3 direction = point.subtract(position()).multiply(1, 0, 1);
        return direction.lengthSqr() < 1.0E-4 ? 1 : forward().dot(direction.normalize());
    }
    protected boolean blocked(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }
    protected boolean reaches(LivingEntity victim, double reach) {
        return flatDistance(victim) <= reach && verticalOverlap(victim) && hasLineOfSight(victim);
    }

    /** Mission-attack damage (ignores the world difficulty, scaled by the owner's mission difficulty); the owner-only rule applies to every victim. */
    protected boolean strike(LivingEntity victim, float amount, double knockback) { return strike(victim, amount, knockback, false); }
    protected boolean strike(LivingEntity victim, float amount, double knockback, boolean ignoreInvulnerability) {
        if (!canTarget(victim)) return false;
        if (ignoreInvulnerability) victim.invulnerableTime = 0;
        boolean hurt = MissionDifficultyService.hurt(this, victim, amount);
        if (hurt && knockback > 0) victim.knockback(knockback, getX() - victim.getX(), getZ() - victim.getZ());
        return hurt;
    }

    /** Moves a victim without relying on its tick (players need the connection to accept the position). */
    protected static void forceMove(LivingEntity victim, Vec3 to) {
        if (victim instanceof ServerPlayer player && !(player instanceof net.minecraftforge.common.util.FakePlayer) && player.connection != null)
            player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
        else victim.moveTo(to.x, to.y, to.z, victim.getYRot(), victim.getXRot());
        victim.fallDistance = 0;
    }

    protected void particles(ParticleOptions type, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        if (level() instanceof ServerLevel server) server.sendParticles(type, x, y, z, count, dx, dy, dz, speed);
    }
    protected void ring(ParticleOptions type, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2 / points;
            particles(type, center.x + Math.cos(angle) * radius, center.y + .1, center.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    // ---- goals -------------------------------------------------------------------------------------------------
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return canTarget(getTarget()); }
            @Override public boolean canContinueToUse() { return canUse(); }
            @Override public boolean requiresUpdateEveryTick() { return true; }
            @Override public void tick() {
                var target = getTarget();
                if (!canTarget(target) || isAttacking() || isBusy()) return;
                getLookControl().setLookAt(target, 30, 30);
                if (combatTick(target)) getNavigation().stop();
                else getNavigation().moveTo(target, chaseSpeed());
            }
            @Override public void stop() { getNavigation().stop(); cancelAttack(); }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::canTarget));
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity attacker && canTarget(attacker)) setTarget(attacker);
        return hurt;
    }

    // ---- death, boss bar ---------------------------------------------------------------------------------------
    @Override public void die(DamageSource source) { cancelAttack(); bossBar.removeAllPlayers(); super.die(source); }

    @Override protected void tickDeath() {
        if (!retreatsOnDefeat()) { super.tickDeath(); return; }
        deathTime++;
        if (level() instanceof ServerLevel server && !isRemoved()) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight() / 2, getZ(), 6,
                    getBbWidth() / 3, getBbHeight() / 3, getBbWidth() / 3, .02);
            if (deathTime >= RETREAT_TICKS) {
                server.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 40,
                        getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, .05);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override public void remove(RemovalReason reason) { com.bleachmod.common.AreaWarnings.end(warning); warning = 0; bossBar.removeAllPlayers(); super.remove(reason); }
    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!getPersistentData().hasUUID(Reference.TAG_QUEST_OWNER)
                || player.getUUID().equals(getPersistentData().getUUID(Reference.TAG_QUEST_OWNER))) bossBar.addPlayer(player);
    }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }

    // ---- persistence -------------------------------------------------------------------------------------------
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putIntArray("StoryBossCooldowns", cooldowns.clone());
        tag.putInt("StoryBossPhase", getPhase());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cancelAttack();
        int[] saved = tag.getIntArray("StoryBossCooldowns");
        for (int i = 0; i < MAX_ATTACKS; i++) cooldowns[i] = i < saved.length ? Mth.clamp(saved[i], 0, maxCooldown(i)) : 0;
        if (tag.contains("StoryBossPhase")) setPhase(tag.getInt("StoryBossPhase"));
    }

    // ---- animation ---------------------------------------------------------------------------------------------
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0,
                state -> state.setAndContinue(animation(getAttackId(), state.isMoving()))));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
