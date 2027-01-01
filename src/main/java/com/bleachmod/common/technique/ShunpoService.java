package com.bleachmod.common.technique;

import com.bleachmod.common.DodgePolicy;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shunpo (Flash Step) high-speed tactical mobility service for Shinigami (Hohō).
 * Swept AABB collision verification over 6 horizontal blocks, preventing block tunneling or falls into precipices.
 */
public final class ShunpoService {
    public static final float PE_COST = 8.0F;
    public static final float STAMINA_COST = 10.0F;
    public static final int COOLDOWN_TICKS = 100; // Legacy ceiling constant
    public static final int BASE_RECHARGE_TICKS = 80; // 4.0s per charge at 0% mastery
    public static final int MIN_RECHARGE_TICKS = 40;  // 2.0s per charge at 100% mastery
    public static final double TOTAL_DISTANCE = 6.0D; // Base distance at 0% mastery
    public static final double MAX_DISTANCE = 8.0D;   // Max distance at 100% mastery
    public static final double STEP_SIZE = 0.5D;
    public static final double UTUSEMI_MASTERY_THRESHOLD = 75.0D;

    private ShunpoService() { }

    public static double effectiveDistance(double mastery) {
        double ratio = Math.max(0.0D, Math.min(1.0D, mastery / 100.0D));
        return TOTAL_DISTANCE + (MAX_DISTANCE - TOTAL_DISTANCE) * ratio;
    }

    public static int effectiveRechargeTicks(double mastery) {
        double ratio = Math.max(0.0D, Math.min(1.0D, mastery / 100.0D));
        return (int) Math.round(BASE_RECHARGE_TICKS - (BASE_RECHARGE_TICKS - MIN_RECHARGE_TICKS) * ratio);
    }

    private static boolean hasGroundSupport(ServerLevel level, Vec3 candidate) {
        BlockPos groundProbe = BlockPos.containing(candidate.x, candidate.y - 0.2, candidate.z);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos check = groundProbe.below(dy);
            BlockState state = level.getBlockState(check);
            if (state.liquid()) {
                return false;
            }
            if (state.isSolid() || !state.getCollisionShape(level, check).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static boolean execute(ServerPlayer player, PlayerData data, int forward, int left) {
        if (player == null || data == null) {
            return false;
        }
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            return false;
        }
        if (!data.getStatus().hasCreatedCharacter()) {
            return false;
        }
        if (!"shinigami".equals(data.getCharacter().getRace())) {
            return false;
        }
        if (data.getSkills().getLevel("shunpo") < 1) {
            return false;
        }

        // Action and stance blocks
        if (data.getStatus().isDodging() || data.getStatus().isActionCharging()) {
            return false;
        }
        if (data.getGuard().active() || data.getGuard().broken()) {
            return false;
        }
        if (ReleaseAnimationService.busy(player) || ElementalTechniqueService.busy(player) || NozarashiTechniqueService.winding(player)
                || BenihimeTechniqueService.busy(player) || SenbonzakuraTechniqueService.busy(player)) {
            return false;
        }
        if (data.getStatus().getFlameDashTicks() > 0) {
            return false;
        }

        // Check charges & cooldown
        if (!data.getStatus().canUseShunpo()) {
            return false;
        }

        // Check stamina exhaustion and resource pools: 8 PE and 10 Stamina
        var resources = data.getResources();
        if (resources.isStaminaExhausted() || resources.getStamina() < STAMINA_COST) {
            player.displayClientMessage(Component.translatable("message.bleachmod.shunpo.low_stamina"), true);
            return false;
        }
        if (!resources.canAffordReiatsu(PE_COST)) {
            player.displayClientMessage(Component.translatable("message.bleachmod.shunpo.low_reiatsu"), true);
            return false;
        }

        // Resolve and sanitize horizontal direction: clamp to valid axis bounds [-1, 1]
        int f = Integer.compare(forward, 0);
        int l = Integer.compare(left, 0);
        if (f == 0 && l == 0) {
            if (player.zza != 0) {
                f = player.zza > 0 ? 1 : -1;
            }
            if (player.xxa != 0) {
                l = player.xxa > 0 ? 1 : -1;
            }
        }
        Vec3 dir;
        if (f == 0 && l == 0) {
            dir = DodgePolicy.direction(1, 0, player.getYRot());
        } else {
            dir = DodgePolicy.direction(f, l, player.getYRot());
        }
        if (dir.lengthSqr() < 1.0E-4D) {
            return false;
        }

        double mastery = data.getCharacter().getMastery("hoho", "shunpo");
        double targetDistance = effectiveDistance(mastery);
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        Vec3 current = walk(player, dir, targetDistance);

        if (current.distanceToSqr(start) < 0.25D) {
            return false;
        }

        resources.consumeReiatsu(PE_COST);
        resources.spendStamina(STAMINA_COST);
        data.getStatus().consumeShunpoCharge(effectiveRechargeTicks(mastery));

        player.teleportTo(current.x, current.y, current.z);
        player.setPos(current.x, current.y, current.z);
        player.resetFallDistance();
        player.hurtMarked = true;

        // Audio & 3-phase warp-streak S2C broadcast (no lingering smoke trail)
        double dist = current.distanceTo(start);
        level.playSound(null, start.x, start.y, start.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.55F, 1.9F);
        level.playSound(null, current.x, current.y, current.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F, 1.65F);

        var shunpoTag = new net.minecraft.nbt.CompoundTag();
        shunpoTag.putDouble("sx", start.x);
        shunpoTag.putDouble("sy", start.y);
        shunpoTag.putDouble("sz", start.z);
        shunpoTag.putDouble("ex", current.x);
        shunpoTag.putDouble("ey", current.y);
        shunpoTag.putDouble("ez", current.z);
        shunpoTag.putInt("forward", f);
        shunpoTag.putInt("left", l);
        shunpoTag.putInt("duration", 8);
        shunpoTag.putBoolean("utsusemi", mastery >= UTUSEMI_MASTERY_THRESHOLD);
        var syncTag = new net.minecraft.nbt.CompoundTag();
        syncTag.put("shunpoView", shunpoTag);
        com.bleachmod.common.network.NetworkHandler.sendToTrackingAndSelf(
                new com.bleachmod.common.network.s2c.AppearanceSyncS2C(player.getId(), syncTag), player);

        // Hohō Practice: only awarded on effective displacement (> 2b) and non-cheat mode
        if (dist >= 2.0D && !resources.areCostsDisabled() && !data.getStatus().areCooldownsDisabled()) {
            data.getCharacter().addMastery("hoho", "shunpo", 0.5D, 100.0D);
        }

        SyncHelper.resources(player);
        return true;
    }

    /** How far this body gets in that horizontal direction without going through a block or losing the ground. Moves nobody. */
    static Vec3 walk(ServerPlayer player, Vec3 dir, double distance) {
        ServerLevel level = player.serverLevel();
        Vec3 current = player.position();
        AABB currentBox = player.getBoundingBox();

        int maxSteps = (int) Math.round(distance / STEP_SIZE);
        for (int i = 1; i <= maxSteps; i++) {
            Vec3 candidate = current.add(dir.scale(STEP_SIZE));
            AABB candidateBox = currentBox.move(candidate.subtract(current));
            AABB sweepBox = currentBox.minmax(candidateBox);

            // Swept volume collision check, with 1-block step-up support if headroom and support allow
            if (!level.noCollision(player, sweepBox) || !level.getWorldBorder().isWithinBounds(candidateBox)) {
                Vec3 stepCandidate = candidate.add(0.0D, 1.0D, 0.0D);
                AABB stepBox = currentBox.move(stepCandidate.subtract(current));
                AABB verticalLift = currentBox.expandTowards(0.0D, 1.0D, 0.0D);
                AABB elevatedSweep = currentBox.move(0.0D, 1.0D, 0.0D).minmax(stepBox);
                boolean canStepUp = level.noCollision(player, verticalLift)
                        && level.noCollision(player, elevatedSweep)
                        && level.getWorldBorder().isWithinBounds(stepBox)
                        && (hasGroundSupport(level, stepCandidate) || player.getAbilities().flying);
                if (!canStepUp) {
                    break;
                }
                candidate = stepCandidate;
                candidateBox = stepBox;
            }

            if (!hasGroundSupport(level, candidate) && !player.getAbilities().flying) {
                break;
            }

            current = candidate;
            currentBox = candidateBox;
        }

        return current;
    }
}
