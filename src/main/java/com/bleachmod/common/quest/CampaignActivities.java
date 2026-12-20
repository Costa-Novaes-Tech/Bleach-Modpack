package com.bleachmod.common.quest;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.entity.CampaignTrainingActor;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import com.bleachmod.server.events.QuestNavigationEvents;
import com.bleachmod.server.world.BleachDimensions;
import com.bleachmod.server.world.DangaiPassageService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-thread state for the M13 exercises and authored routes. An interrupted simulation cannot earn credit. */
public final class CampaignActivities {
    private static final Map<MinecraftServer, Map<UUID, Run>> ACTIVE = new WeakHashMap<>();

    private static final class Run {
        final CampaignMission.Activity kind;
        final CampaignSites.Site site;
        final QuestWaypoint anchor;
        final UUID attempt;
        final int stage;
        UUID actor;
        /** Dangai runs: the placed corridor's route, and whether the player was already sent into it. */
        DangaiPassageService.Route dangai;
        boolean entered;
        int ticks, elapsed, nextPoint, intensity, held, hidden;
        /** Max Health at the start of this stage; the Health limits scale with it, not with later changes. */
        float referenceMaxHealth, healthFloor;

        Run(CampaignMission.Activity kind, CampaignSites.Site site, QuestWaypoint anchor, UUID attempt, int stage) {
            this.kind = kind;
            this.site = site;
            this.anchor = anchor;
            this.attempt = attempt;
            this.stage = stage;
        }

        /** Where the player must be: the NPC's dimension, or the Dangai once a corridor run sent them in. */
        net.minecraft.resources.ResourceLocation dimension() {
            return entered ? BleachDimensions.DANGAI.location() : anchor.dimension();
        }

        List<CampaignSites.Point> points() {
            if (site instanceof CampaignSites.Passage passage) return passage.points();
            if (site instanceof CampaignSites.Trail trail) return trail.points();
            if (site instanceof CampaignSites.DangaiPassage && dangai != null) return dangai.points();
            return List.of();
        }
    }

    private CampaignActivities() {}

    private static Run active(ServerPlayer player) {
        var world = ACTIVE.get(player.server);
        return world == null ? null : world.get(player.getUUID());
    }

    private static Run remove(ServerPlayer player) {
        var world = ACTIVE.get(player.server);
        return world == null ? null : world.remove(player.getUUID());
    }

    static void begin(ServerPlayer player, PlayerData data, Quest quest, QuestProgress progress, CampaignMission.Activity kind) {
        if (active(player) != null) return;
        var pending = StoryQuestService.pendingReason(quest);
        if (pending != null) { com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, pending); return; }
        var site = QuestRegistry.campaignSite(quest.getQuestKey());
        if (site == null) { tell(player, kind.pending()); return; }
        if (kind != CampaignMission.Activity.EXPEDITION && MissionDifficultyService.blockedByPeaceful(player, quest)) { tell(player, MissionDifficultyService.PEACEFUL_BLOCKED); return; }
        var target = StoryQuestService.target(player, quest, progress);
        if (target == null || !target.dimension().equals(player.level().dimension().location())
                || !(player.serverLevel().getEntity(target.entityId()) instanceof QuestNpcEntity npc)
                || !npc.isAlive() || !npc.getUUID().equals(progress.getQuestGiverUuid()) || player.distanceToSqr(npc) > 36
                || !npc.getNpcId().equals(quest.getStory().targetNpc()) || !npc.getQuestContext().equals(target.context())) {
            tell(player, "message.bleachmod.story.location_required");
            return;
        }
        int stage = CampaignMission.stage(quest, progress);
        if (stage >= quest.getObjectives().size()) return;
        var anchor = new QuestWaypoint(npc.getUUID(), target.npcId(), target.dimension(), npc.blockPosition(), target.context());
        var run = new Run(kind, site, anchor, progress.getAttemptId(), stage);
        if (!prepare(player, data, quest, progress, run)) return;

        progress.setStoryTargetUuid(anchor.entityId());
        progress.setEncounterStarted(true);
        ACTIVE.computeIfAbsent(player.server, ignored -> new HashMap<>()).put(player.getUUID(), run);
        if (site instanceof CampaignSites.DangaiPassage) {
            if (!DangaiPassageService.enter(player, run.dangai)) { fail(player, quest, progress, "message.bleachmod.story.unsafe_arrival"); return; }
            run.entered = true;
        }
        if (site instanceof CampaignSites.Cannon cannon) {
            if (stage == 0) updateGauge(player, progress, run, cannon);
            else {
                if (moveTo(player, player.serverLevel(), cannon.arrival())) finish(player, data, quest, progress, run);
                else fail(player, quest, progress, "message.bleachmod.story.unsafe_arrival");
                return;
            }
        }
        QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }

    private static boolean prepare(ServerPlayer player, PlayerData data, Quest quest, QuestProgress progress, Run run) {
        if (run.site instanceof CampaignSites.Training training) return spawnTrainingActor(player, quest, progress, run, training);
        if (run.site instanceof CampaignSites.Passage passage) {
            if (data.getStatus().isInCombat() || !travelReady(player, passage)) {
                tell(player, "message.bleachmod.story.travel_unavailable");
                return false;
            }
            tell(player, "message.bleachmod.story.dangai_context");
        }
        if (run.site instanceof CampaignSites.DangaiPassage) {
            var route = DangaiPassageService.route(player.server);
            if (data.getStatus().isInCombat() || route.isEmpty() || player.server.getLevel(BleachDimensions.DANGAI) == null) {
                tell(player, "message.bleachmod.story.travel_unavailable");
                return false;
            }
            run.dangai = route.get();
            tell(player, "message.bleachmod.story.dangai_context");
        }
        if (run.site instanceof CampaignSites.Cannon cannon && (data.getStatus().isInCombat()
                || !safeArrival(player, player.serverLevel(), cannon.arrival()))) {
            tell(player, "message.bleachmod.story.travel_unavailable");
            return false;
        }
        return true;
    }

    private static boolean spawnTrainingActor(ServerPlayer player, Quest quest, QuestProgress progress, Run run, CampaignSites.Training training) {
        boolean pursuit = run.stage == 0;
        run.referenceMaxHealth = player.getMaxHealth();
        if (pursuit) {
            run.healthFloor = run.referenceMaxHealth * PrepTrainingBalance.PURSUIT_FLOOR;
            if (player.isCreative() || player.getHealth() <= run.healthFloor) {
                tell(player, "message.bleachmod.story.pursuit_health");
                return false;
            }
        }
        var type = pursuit ? ModEntities.TRAINING_URURU : ModEntities.TRAINING_URAHARA;
        var actor = type.get().create(player.serverLevel());
        if (actor == null) return false;
        if (!StoryQuestService.placeActor(player, actor, run.anchor.pos(), 4, Math.min(20, training.arenaRadius() - 1), List.of())) {
            actor.discard();
            tell(player, "message.bleachmod.story.no_space");
            return false;
        }
        StoryQuestService.tagActor(player, quest, progress, run.stage, actor);
        actor.setBlowDamage(training.actorDamage(run.stage, run.referenceMaxHealth));
        actor.setPersistenceRequired();
        if (!player.serverLevel().addFreshEntity(actor)) { actor.discard(); return false; }
        actor.setTarget(player);
        run.actor = actor.getUUID();
        return true;
    }

    public static void tick(ServerPlayer player) {
        var run = active(player);
        if (run == null && player.tickCount % 20 != 0) return;
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null) return;
        if (run == null) {
            var quests = data.getPlayerQuestData();
            for (String key : quests.getAcceptedQuestIds()) {
                var quest = QuestRegistry.getQuest(key);
                if (CampaignMission.Activity.forQuest(quest) != null) CampaignMission.retry(player, quest, quests.getProgress(key));
            }
            var hint = preStartHint(player);
            if (hint != null) player.displayClientMessage(hint, true);
            return;
        }
        Quest quest = QuestRegistry.getQuest(run.kind.key());
        var progress = data.getPlayerQuestData().getProgress(run.kind.key());
        if (!valid(quest, progress, run) || CampaignMission.Activity.forQuest(quest) != run.kind) {
            remove(player);
            StoryQuestService.cleanup(player, run.kind.key());
            return;
        }
        if (!player.isAlive() || player.isSpectator() || !"shinigami".equals(data.getCharacter().getRace())
                || !run.dimension().equals(player.level().dimension().location())
                || !run.site.equals(QuestRegistry.campaignSite(quest.getQuestKey()))) {
            fail(player, quest, progress, "message.bleachmod.story.activity_retry");
            return;
        }
        run.ticks++;
        if (run.site instanceof CampaignSites.Training training) tickTraining(player, data, quest, progress, run, training);
        else if (run.site instanceof CampaignSites.Cannon cannon) tickSphere(player, data, quest, progress, run, cannon);
        else tickRoute(player, data, quest, progress, run);
    }

    private static boolean valid(Quest quest, QuestProgress progress, Run run) {
        return quest != null && progress != null && progress.getStatus() == QuestStatus.ACCEPTED && progress.matchesDefinition(quest)
                && progress.isEncounterStarted() && run.attempt.equals(progress.getAttemptId())
                && run.stage == CampaignMission.stage(quest, progress);
    }

    private static void tickTraining(ServerPlayer player, PlayerData data, Quest quest, QuestProgress progress, Run run, CampaignSites.Training training) {
        var level = player.serverLevel();
        if (!(level.getEntity(run.actor) instanceof CampaignTrainingActor actor) || !actor.isAlive()
                || !level.isPositionEntityTicking(actor.blockPosition()) || !inRadius(player.position(), run.anchor.pos(), training.arenaRadius())
                || !inRadius(actor.position(), run.anchor.pos(), training.arenaRadius()) || player.isCreative()) {
            fail(player, quest, progress, "message.bleachmod.story.activity_retry");
            return;
        }
        if (actor.getTarget() != player) actor.setTarget(player);
        if (run.stage != 0) return; // Damage to the real duel actor resolves stage two.
        if (player.getHealth() <= run.healthFloor) { fail(player, quest, progress, "message.bleachmod.story.pursuit_failed"); return; }
        var path = actor.getNavigation().getPath();
        boolean reachable = actor.hasLineOfSight(player) && (actor.distanceToSqr(player) <= 9 || path != null && !path.isDone() && path.canReach());
        run.hidden = reachable ? 0 : run.hidden + 1;
        if (run.hidden >= PrepTrainingBalance.HIDE_LIMIT_TICKS) { abandonHidden(player, quest, progress); return; }
        if (reachable && ++run.elapsed >= PrepTrainingBalance.PURSUIT_TICKS) { finish(player, data, quest, progress, run); return; }
        if (run.ticks % 20 == 1) player.displayClientMessage(Component.translatable(reachable
                        ? "hud.bleachmod.campaign.ururu_timer" : "hud.bleachmod.campaign.ururu_paused",
                (PrepTrainingBalance.PURSUIT_TICKS - run.elapsed + 19) / 20, (int) Math.ceil(run.healthFloor * 10) / 10.0), true);
    }

    /** Hiding out of Ururu's reach restarts the exercise; it is not a failure and keeps every counter. */
    private static void abandonHidden(ServerPlayer player, Quest quest, QuestProgress progress) {
        remove(player);
        StoryQuestService.cleanup(player, quest.getQuestKey());
        progress.abandonEncounterAttempt();
        tell(player, "message.bleachmod.story.pursuit_hidden");
        QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }

    /** Actionbar text shown before the pursuit starts, near the bound Urahara; null when it does not apply. */
    public static Component preStartHint(ServerPlayer player) {
        if (active(player) != null) return null;
        var data = PlayerCapability.get(player).orElse(null);
        String key = CampaignMission.Activity.PREPARATION.key();
        var quest = QuestRegistry.getQuest(key);
        if (data == null || quest == null || !(QuestRegistry.campaignSite(key) instanceof CampaignSites.Training)) return null;
        var progress = data.getPlayerQuestData().getProgress(key);
        if (progress == null || progress.getStatus() != QuestStatus.ACCEPTED || progress.isEncounterStarted()
                || !progress.matchesDefinition(quest) || CampaignMission.stage(quest, progress) != 0
                || progress.getQuestGiverUuid() == null
                || !(player.serverLevel().getEntity(progress.getQuestGiverUuid()) instanceof QuestNpcEntity npc) || !npc.isAlive()
                || player.distanceToSqr(npc) > (double) PrepTrainingBalance.PREVIEW_RADIUS * PrepTrainingBalance.PREVIEW_RADIUS) return null;
        double limit = Math.round(player.getMaxHealth() * (double) PrepTrainingBalance.PURSUIT_FLOOR * 10) / 10.0;
        return Component.translatable("hud.bleachmod.campaign.ururu_preview", PrepTrainingBalance.PURSUIT_TICKS / 20, limit,
                Math.round(PrepTrainingBalance.PURSUIT_FLOOR * 100));
    }

    public static void damage(LivingDamageEvent event) {
        if (event.getAmount() <= 0) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            var run = active(player);
            if (run == null || run.kind != CampaignMission.Activity.PREPARATION) return;
            if (run.stage == 0 && player.getHealth() - event.getAmount() <= run.healthFloor)
                interrupt(player, "message.bleachmod.story.pursuit_failed");
            else if (run.stage == 1 && run.actor != null && event.getSource().getEntity() != null
                    && run.actor.equals(event.getSource().getEntity().getUUID())
                    && player.getHealth() - event.getAmount() <= run.referenceMaxHealth * PrepTrainingBalance.DUEL_FLOOR) {
                // A lethal blow ends the duel instead of the player: no damage, no death path, stage A stays.
                event.setAmount(0);
                interrupt(player, "message.bleachmod.story.duel_interrupted");
            }
            return;
        }
        if (!(event.getEntity() instanceof CampaignTrainingActor actor) || actor.isUruru()
                || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var run = active(player);
        if (run == null || run.kind != CampaignMission.Activity.PREPARATION || run.stage != 1 || !actor.getUUID().equals(run.actor)) return;
        if (strike(player, actor, event.getSource()) != Strike.VALID) { event.setAmount(0); return; }
        var quest = QuestRegistry.getQuest(run.kind.key());
        PlayerCapability.get(player).ifPresent(data -> {
            var progress = data.getPlayerQuestData().getProgress(run.kind.key());
            if (!valid(quest, progress, run) || player.serverLevel() != actor.level() || !player.isAlive()
                    || !(run.site instanceof CampaignSites.Training training)
                    || !inRadius(player.position(), run.anchor.pos(), training.arenaRadius())) return;
            event.setAmount(0);
            finish(player, data, quest, progress, run);
        });
    }

    private enum Strike { VALID, PARRIED, IGNORED }

    /** Direct melee by the owner counts only while Urahara is open or when it comes from outside his frontal cone. */
    private static Strike strike(ServerPlayer player, CampaignTrainingActor actor, net.minecraft.world.damagesource.DamageSource source) {
        if (source.getEntity() != player || source.getDirectEntity() != player) return Strike.IGNORED;
        if (actor.getDuelState() == CampaignTrainingActor.DuelState.OPENING || !actor.isInFrontalCone(player)) return Strike.VALID;
        return Strike.PARRIED;
    }

    /** Attack-side filter on Urahara: a frontal hit outside the opening is parried and fully cancelled. */
    public static void attack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof CampaignTrainingActor actor) || actor.isUruru() || actor.level().isClientSide
                || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var run = active(player);
        if (run == null || run.kind != CampaignMission.Activity.PREPARATION || run.stage != 1 || !actor.getUUID().equals(run.actor)) return;
        var verdict = strike(player, actor, event.getSource());
        if (verdict == Strike.VALID) return;
        event.setCanceled(true);
        if (verdict == Strike.PARRIED) {
            actor.level().playSound(null, actor.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1F, 1F);
            player.displayClientMessage(Component.translatable("hud.bleachmod.campaign.urahara_parry"), true);
        }
    }

    public static void adjustSphere(ServerPlayer player, Quest quest, int npcId, int direction) {
        if (quest == null || CampaignMission.Activity.forQuest(quest) != CampaignMission.Activity.CANNON) return;
        var run = active(player);
        if (run == null || !(run.site instanceof CampaignSites.Cannon cannon) || run.stage != 0
                || !(player.level().getEntity(npcId) instanceof QuestNpcEntity npc) || !npc.getUUID().equals(run.anchor.entityId())
                || !QuestAvailabilityChecker.isOfferedBy(quest, npc) || player.distanceToSqr(npc) > 36
                || !inRadius(player.position(), run.anchor.pos(), cannon.arenaRadius())) return;
        PlayerCapability.get(player).ifPresent(data -> {
            var progress = data.getPlayerQuestData().getProgress(quest.getQuestKey());
            if (!valid(quest, progress, run)) return;
            run.intensity = Mth.clamp(run.intensity + Integer.signum(direction) * cannon.step(), 0, 100);
            if (!inBand(run, cannon)) run.held = 0;
            updateGauge(player, progress, run, cannon);
        });
    }

    private static void tickSphere(ServerPlayer player, PlayerData data, Quest quest, QuestProgress progress, Run run, CampaignSites.Cannon cannon) {
        if (!inRadius(player.position(), run.anchor.pos(), cannon.arenaRadius())
                || !(player.serverLevel().getEntity(run.anchor.entityId()) instanceof QuestNpcEntity npc) || !npc.isAlive()) {
            fail(player, quest, progress, "message.bleachmod.story.activity_retry");
            return;
        }
        if (run.ticks % cannon.driftTicks() == 0) run.intensity = Math.max(0, run.intensity - 1);
        run.held = inBand(run, cannon) ? run.held + 1 : 0;
        if (run.held >= cannon.holdTicks()) finish(player, data, quest, progress, run);
        else if (run.ticks % 5 == 0) updateGauge(player, progress, run, cannon);
    }

    private static boolean inBand(Run run, CampaignSites.Cannon cannon) { return run.intensity >= cannon.low() && run.intensity <= cannon.high(); }

    private static void updateGauge(ServerPlayer player, QuestProgress progress, Run run, CampaignSites.Cannon cannon) {
        var gauge = new QuestProgress.SphereGauge(run.intensity, cannon.low(), cannon.high(), run.held, cannon.holdTicks());
        if (!gauge.equals(progress.getSphereGauge())) {
            progress.setSphereGauge(gauge);
            SyncHelper.progression(player);
        }
    }

    private static void tickRoute(ServerPlayer player, PlayerData data, Quest quest, QuestProgress progress, Run run) {
        if (run.site instanceof CampaignSites.Trail trail && trail.timeTicks() > 0) {
            if (run.ticks > trail.timeTicks()) { fail(player, quest, progress, "message.bleachmod.story.circuit_timeout"); return; }
            if (run.ticks % 20 == 1) player.displayClientMessage(Component.translatable("hud.bleachmod.campaign.circuit_timer",
                    (trail.timeTicks() - run.ticks + 19) / 20), true);
        }
        var points = run.points();
        if (run.nextPoint < points.size()) {
            var point = points.get(run.nextPoint);
            if (!inRadius(player.position(), point.pos(), point.radius())) return;
            run.nextPoint++;
            QuestNavigationEvents.refresh(player);
        }
        if (run.nextPoint != points.size() || run.kind == CampaignMission.Activity.RESCUE_DRILL) return;
        if (run.site instanceof CampaignSites.DangaiPassage) {
            var arrival = DangaiPassageService.arrive(player, run.dangai);
            if (arrival == DangaiPassageService.Arrival.NONE) {
                fail(player, quest, progress, "message.bleachmod.story.travel_unavailable");
                return;
            }
            tell(player, arrival == DangaiPassageService.Arrival.SOUL_SOCIETY
                    ? "message.bleachmod.story.dangai_arrival_soul" : "message.bleachmod.story.dangai_arrival_gate");
        } else if (run.site instanceof CampaignSites.Passage passage) {
            if (data.getStatus().isInCombat() || !travelReady(player, passage)
                    || !moveTo(player, player.server.getLevel(BleachDimensions.SOUL_SOCIETY), passage.arrival())) {
                fail(player, quest, progress, "message.bleachmod.story.travel_unavailable");
                return;
            }
            tell(player, "message.bleachmod.story.return_coordinates", passage.returnGate().getX(), passage.returnGate().getY(), passage.returnGate().getZ());
        }
        finish(player, data, quest, progress, run);
    }

    public static boolean useBlock(ServerPlayer player, BlockPos pos) {
        if (!player.isAlive() || player.isSpectator() || !inRadius(player.position(), pos, 6)) return false;
        if (DangaiPassageService.useBlock(player, pos)) return true;
        var data = PlayerCapability.get(player).orElse(null);
        if (data == null || !"shinigami".equals(data.getCharacter().getRace())) return false;
        var run = active(player);
        if (run != null && run.kind == CampaignMission.Activity.RESCUE_DRILL && run.site instanceof CampaignSites.Trail trail
                && pos.equals(trail.finishBlock()) && run.anchor.dimension().equals(player.level().dimension().location())) {
            Quest quest = QuestRegistry.getQuest(run.kind.key());
            var progress = data.getPlayerQuestData().getProgress(run.kind.key());
            if (valid(quest, progress, run) && run.nextPoint == trail.points().size() && run.ticks <= trail.timeTicks()
                    && !player.serverLevel().getBlockState(pos).isAir()) finish(player, data, quest, progress, run);
            else tell(player, "message.bleachmod.story.circuit_finish_required");
            return true;
        }
        String key = CampaignMission.Activity.EXPEDITION.key();
        if (player.level().dimension() == BleachDimensions.SOUL_SOCIETY && data.getPlayerQuestData().isCompleted(key)
                && QuestRegistry.campaignSite(key) instanceof CampaignSites.Passage passage && pos.equals(passage.returnGate())) {
            if (data.getStatus().isInCombat() || !moveTo(player, player.server.overworld(), passage.returnArrival()))
                tell(player, "message.bleachmod.story.travel_unavailable");
            return true;
        }
        return false;
    }

    static QuestWaypoint waypoint(ServerPlayer player, Quest quest, QuestProgress progress) {
        var run = active(player);
        if (run == null || !quest.getQuestKey().equals(run.kind.key()) || !valid(quest, progress, run)) return null;
        if (run.actor != null && player.serverLevel().getEntity(run.actor) instanceof CampaignTrainingActor actor && actor.isAlive())
            return new QuestWaypoint(run.actor, actor.isUruru() ? "story_training_ururu" : "story_training_urahara",
                    run.anchor.dimension(), actor.blockPosition(), run.anchor.context());
        var points = run.points();
        if (run.nextPoint < points.size()) return marker(run, CampaignMission.CHECKPOINT_MARKER, points.get(run.nextPoint).pos());
        if (run.kind == CampaignMission.Activity.RESCUE_DRILL && run.site instanceof CampaignSites.Trail trail)
            return marker(run, CampaignMission.FINISH_MARKER, trail.finishBlock());
        return null;
    }

    private static QuestWaypoint marker(Run run, String id, BlockPos pos) {
        return new QuestWaypoint(run.attempt, id, run.dimension(), pos, run.anchor.context());
    }

    public static void interrupt(ServerPlayer player) { interrupt(player, "message.bleachmod.story.activity_retry"); }

    /** Drops the live run of this quest without failing it; the caller abandons the attempt (Peaceful pause). */
    static void abandonRun(ServerPlayer player, String key) {
        var run = active(player);
        if (run != null && run.kind.key().equals(key)) remove(player);
    }

    private static void interrupt(ServerPlayer player, String reason) {
        var run = active(player);
        if (run == null) return;
        var data = PlayerCapability.get(player).orElse(null);
        var quest = QuestRegistry.getQuest(run.kind.key());
        var progress = data == null ? null : data.getPlayerQuestData().getProgress(run.kind.key());
        if (valid(quest, progress, run)) fail(player, quest, progress, reason);
        else { remove(player); StoryQuestService.cleanup(player, run.kind.key()); }
    }

    private static void fail(ServerPlayer player, Quest quest, QuestProgress progress, String reason) {
        remove(player);
        CampaignMission.retry(player, quest, progress);
        tell(player, reason);
    }

    private static void finish(ServerPlayer player, PlayerData data, Quest quest, QuestProgress progress, Run run) {
        remove(player);
        QuestService.incrementObjective(player, data, quest.getQuestKey(), quest, run.stage, 1);
        if (progress.getObjectiveProgress(run.stage) == 0 || progress.getStatus() == QuestStatus.ACCEPTED && progress.allObjectivesComplete(quest)) {
            CampaignMission.retry(player, quest, progress);
            return;
        }
        StoryQuestService.cleanup(player, quest.getQuestKey());
        progress.finishCampaignStage();
        QuestNavigationEvents.refresh(player);
        SyncHelper.progression(player);
    }

    private static boolean travelReady(ServerPlayer player, CampaignSites.Passage passage) {
        var soul = player.server.getLevel(BleachDimensions.SOUL_SOCIETY);
        return safeArrival(player, soul, passage.arrival()) && !soul.isOutsideBuildHeight(passage.returnGate())
                && soul.getWorldBorder().isWithinBounds(passage.returnGate()) && !soul.getBlockState(passage.returnGate()).isAir()
                && safeArrival(player, player.server.overworld(), passage.returnArrival());
    }

    /** True while the player has a live campaign activity (it ends on completion, failure, death and logout). */
    public static boolean isRunning(ServerPlayer player) { return active(player) != null; }

    public static boolean safeArrival(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (level == null || level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var at = Vec3.atBottomCenterOf(pos);
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(at.x, at.y, at.z);
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && level.getWorldBorder().isWithinBounds(box) && level.noCollision(player, box) && !level.containsAnyLiquid(box);
    }

    private static boolean moveTo(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!safeArrival(player, level, pos)) return false;
        var at = Vec3.atBottomCenterOf(pos);
        player.teleportTo(level, at.x, at.y, at.z, player.getYRot(), player.getXRot());
        return player.serverLevel() == level && player.position().distanceToSqr(at) < 1;
    }

    private static boolean inRadius(Vec3 position, BlockPos center, int radius) {
        return center.distToCenterSqr(position) <= radius * radius;
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        com.bleachmod.common.network.s2c.ActionFeedbackS2C.refuse(player, Component.translatable(key, args));
    }
}
