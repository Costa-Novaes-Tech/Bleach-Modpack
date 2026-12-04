package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.client.cinematic.CombatFeelClient;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.visual.HumanoidClipResolver;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * 3D Anime Weapon Slash Arc / Air-Cut Smear & Quincy Discharge Ring Renderer.
 * Syncs with the exact explosive snap window (~3-6 ticks after windup) of Articulated Humanoid v7
 * Zanpakutō, Shinigami Yari, Dual-Wield, Sword, and Quincy Bow attacks so every swing carries crisp
 * visual velocity, directional cutting plane readability, and Reiatsu color identity!
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class WeaponSlashTrailRenderer {
    private static final int MAX_SLASHES = 32;
    private static final int MAX_MIST_SPARKS = 140;

    public enum ArcShape {
        HORIZ_R_TO_L,
        HORIZ_L_TO_R,
        DIAG_DOWN_R_TO_L,
        DIAG_UP_L_TO_R,
        VERTICAL_SLAM,
        THRUST_PIERCE,
        TORNADO_360,
        X_CROSS,
        QUINCY_RELEASE
    }

    private static final class Types extends RenderType {
        private Types() {
            super("bleach_slash_unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true, () -> {}, () -> {});
        }
        static final RenderType SLASH_ADD = create("bleach_weapon_slash_add", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }

    private static final class SlashArc {
        int ownerId;
        ArcShape shape;
        Vec3 origin;
        float yawDeg;
        float pitchDeg;
        float radius;
        float ribbonWidth;
        int coreRgb;
        int outerRgb;
        double delayTicks;
        double age;
        double maxAge;
        boolean audioFired;
        boolean heavy;
        float audioPitch;
    }

    private static final class TrailSpark {
        double x, y, z;
        double vx, vy, vz;
        double age, maxAge;
        float length, width;
        int rgb;
    }

    private static final List<SlashArc> SLASHES = new ArrayList<>(MAX_SLASHES);
    private static final List<TrailSpark> SPARKS = new ArrayList<>(MAX_MIST_SPARKS);
    private static final Random RNG = new Random();
    private static Level trackedLevel;
    private static long lastTick = Long.MIN_VALUE;

    private WeaponSlashTrailRenderer() { }

    public static void clear() {
        SLASHES.clear();
        SPARKS.clear();
        trackedLevel = null;
        lastTick = Long.MIN_VALUE;
    }

    /** Schedules a weapon slash arc synced to the exact explosive snap frame of the active v7 combat clip. */
    public static void triggerMeleeSlash(AbstractClientPlayer player, HumanoidClipResolver.WeaponKind weapon,
                                         String zanpakutoId, boolean dualWield, int comboStep) {
        if (player == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (trackedLevel != mc.level) {
            clear();
            trackedLevel = mc.level;
        }

        // Palette by weapon / Zanpakutō identity
        int coreRgb = 0xFFFFFF;
        int outerRgb = 0x9AD8FF;
        float radius = 1.95F;
        float width = 0.42F;
        double delay = 3.2;
        double duration = 6.5;
        boolean heavy = false;
        float audioPitch = 1.05F;
        ArcShape shape = ArcShape.HORIZ_R_TO_L;

        if (weapon == HumanoidClipResolver.WeaponKind.SHINIGAMI_YARI) {
            coreRgb = 0xFFF2F4;
            outerRgb = 0xE62E48;
            int step = Math.floorMod(comboStep, 5);
            switch (step) {
                case 0 -> { shape = ArcShape.THRUST_PIERCE; radius = 2.65F; width = 0.34F; delay = 3.2; duration = 6.0; audioPitch = 1.25F; }
                case 1 -> { shape = ArcShape.HORIZ_R_TO_L; radius = 2.55F; width = 0.46F; delay = 4.0; duration = 7.0; audioPitch = 0.96F; }
                case 2 -> { shape = ArcShape.DIAG_UP_L_TO_R; radius = 2.45F; width = 0.44F; delay = 3.8; duration = 6.8; audioPitch = 1.12F; }
                case 3 -> { shape = ArcShape.TORNADO_360; radius = 2.65F; width = 0.48F; delay = 4.2; duration = 8.5; heavy = true; audioPitch = 0.88F; }
                default -> { shape = ArcShape.VERTICAL_SLAM; radius = 2.80F; width = 0.56F; delay = 7.2; duration = 8.0; heavy = true; audioPitch = 0.74F; }
            }
        } else if (dualWield) {
            coreRgb = 0xFFF8E8;
            outerRgb = 0x68D4FF;
            int step = Math.floorMod(comboStep, 5);
            switch (step) {
                case 0 -> { shape = ArcShape.X_CROSS; radius = 2.15F; width = 0.38F; delay = 3.6; duration = 6.8; audioPitch = 1.22F; }
                case 1 -> {
                    // Hit 2: Staggered 1-2 alternating horizontal twin whip (Right R->L + Left L->R!)
                    shape = ArcShape.HORIZ_R_TO_L; radius = 2.25F; width = 0.40F; delay = 2.4; duration = 6.8; audioPitch = 1.32F;
                    if (SLASHES.size() >= MAX_SLASHES) SLASHES.remove(0);
                    SlashArc second = new SlashArc();
                    second.ownerId = player.getId();
                    second.shape = ArcShape.HORIZ_L_TO_R;
                    second.origin = player.position().add(0, 1.24, 0);
                    second.yawDeg = player.yBodyRot;
                    second.pitchDeg = Mth.clamp(player.getXRot() * 0.45F, -28.0F, 28.0F);
                    second.radius = 2.25F;
                    second.ribbonWidth = 0.40F;
                    second.coreRgb = coreRgb;
                    second.outerRgb = outerRgb;
                    second.delayTicks = 6.4;
                    second.age = 0.0;
                    second.maxAge = 6.4 + 6.6;
                    second.heavy = false;
                    second.audioPitch = 1.40F;
                    SLASHES.add(second);
                }
                case 2 -> { shape = ArcShape.DIAG_UP_L_TO_R; radius = 2.30F; width = 0.46F; delay = 4.2; duration = 7.0; audioPitch = 1.26F; }
                case 3 -> { shape = ArcShape.TORNADO_360; radius = 2.45F; width = 0.48F; delay = 3.2; duration = 8.4; heavy = true; audioPitch = 1.08F; }
                default -> { shape = ArcShape.VERTICAL_SLAM; radius = 2.65F; width = 0.58F; delay = 6.0; duration = 8.0; heavy = true; audioPitch = 0.78F; }
            }
        } else if (weapon == HumanoidClipResolver.WeaponKind.SWORD) {
            int step = Math.floorMod(comboStep, 3);
            switch (zanpakutoId != null ? zanpakutoId : "") {
                case CharacterData.RYUJIN, "ryujin_jakka_bankai" -> {
                    coreRgb = 0xFFF6C4; outerRgb = 0xFF6B14;
                    if (step == 0) { shape = ArcShape.HORIZ_R_TO_L; radius = 2.30F; width = 0.52F; delay = 4.2; duration = 7.2; heavy = true; audioPitch = 0.82F; }
                    else if (step == 1) { shape = ArcShape.DIAG_UP_L_TO_R; radius = 2.35F; width = 0.52F; delay = 4.4; duration = 7.2; heavy = true; audioPitch = 0.80F; }
                    else { shape = ArcShape.VERTICAL_SLAM; radius = 2.60F; width = 0.60F; delay = 5.6; duration = 8.0; heavy = true; audioPitch = 0.72F; }
                }
                case CharacterData.BENIHIME -> {
                    coreRgb = 0xFFE6EC; outerRgb = 0xE61E48;
                    if (step == 0) { shape = ArcShape.THRUST_PIERCE; radius = 2.45F; width = 0.30F; delay = 3.8; duration = 6.2; audioPitch = 1.42F; }
                    else if (step == 1) { shape = ArcShape.HORIZ_L_TO_R; radius = 2.25F; width = 0.44F; delay = 4.0; duration = 6.8; audioPitch = 1.24F; }
                    else { shape = ArcShape.DIAG_UP_L_TO_R; radius = 2.30F; width = 0.44F; delay = 4.2; duration = 6.8; audioPitch = 1.20F; }
                }
                case CharacterData.HYORINMARU -> {
                    coreRgb = 0xECFBFF; outerRgb = 0x42C8FF;
                    if (step == 0) { shape = ArcShape.DIAG_DOWN_R_TO_L; radius = 2.15F; width = 0.42F; delay = 3.6; duration = 6.5; audioPitch = 1.28F; }
                    else if (step == 1) { shape = ArcShape.DIAG_UP_L_TO_R; radius = 2.20F; width = 0.44F; delay = 3.8; duration = 6.8; audioPitch = 1.32F; }
                    else { shape = ArcShape.HORIZ_L_TO_R; radius = 2.25F; width = 0.44F; delay = 3.8; duration = 6.8; audioPitch = 1.18F; }
                }
                case CharacterData.SENBONZAKURA -> {
                    coreRgb = 0xFFF2F8; outerRgb = 0xFF72B8;
                    if (step == 0) { shape = ArcShape.HORIZ_R_TO_L; radius = 2.20F; width = 0.34F; delay = 3.6; duration = 6.4; audioPitch = 1.38F; }
                    else if (step == 1) { shape = ArcShape.THRUST_PIERCE; radius = 2.35F; width = 0.28F; delay = 3.6; duration = 6.0; audioPitch = 1.45F; }
                    else { shape = ArcShape.DIAG_DOWN_R_TO_L; radius = 2.25F; width = 0.38F; delay = 4.0; duration = 6.5; audioPitch = 1.30F; }
                }
                case CharacterData.NOZARASHI -> {
                    coreRgb = 0xFFF4B0; outerRgb = 0xE6A218;
                    if (step == 0) { shape = ArcShape.HORIZ_R_TO_L; radius = 2.68F; width = 0.64F; delay = 5.6; duration = 8.0; heavy = true; audioPitch = 0.68F; }
                    else if (step == 1) { shape = ArcShape.DIAG_UP_L_TO_R; radius = 2.70F; width = 0.64F; delay = 5.2; duration = 8.0; heavy = true; audioPitch = 0.66F; }
                    else { shape = ArcShape.VERTICAL_SLAM; radius = 2.95F; width = 0.72F; delay = 6.4; duration = 8.6; heavy = true; audioPitch = 0.58F; }
                }
                default -> {
                    coreRgb = 0xFFFFFF; outerRgb = 0x90D4FF;
                    if (step == 0) { shape = ArcShape.HORIZ_R_TO_L; delay = 3.5; }
                    else if (step == 1) { shape = ArcShape.HORIZ_L_TO_R; delay = 3.5; }
                    else { shape = ArcShape.DIAG_DOWN_R_TO_L; delay = 4.5; heavy = true; }
                }
            }
        } else {
            return;
        }

        if (SLASHES.size() >= MAX_SLASHES) SLASHES.remove(0);
        SlashArc s = new SlashArc();
        s.ownerId = player.getId();
        s.shape = shape;
        s.origin = player.position().add(0, 1.18, 0);
        s.yawDeg = player.yBodyRot;
        s.pitchDeg = Mth.clamp(player.getXRot() * 0.45F, -28.0F, 28.0F);
        s.radius = radius;
        s.ribbonWidth = width;
        s.coreRgb = coreRgb;
        s.outerRgb = outerRgb;
        s.delayTicks = delay;
        s.age = 0.0;
        s.maxAge = delay + duration;
        s.heavy = heavy;
        s.audioPitch = audioPitch;
        SLASHES.add(s);
    }

    /** Fires a crisp luminous Reishi muzzle-ring + flash at the bow hand on Quincy arrow release! */
    public static void triggerQuincyRelease(AbstractClientPlayer player, boolean crimson) {
        if (player == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (trackedLevel != mc.level) {
            clear();
            trackedLevel = mc.level;
        }
        if (SLASHES.size() >= MAX_SLASHES) SLASHES.remove(0);
        Vec3 look = player.getLookAngle();
        SlashArc s = new SlashArc();
        s.ownerId = player.getId();
        s.shape = ArcShape.QUINCY_RELEASE;
        s.origin = player.getEyePosition().add(look.scale(0.85)).add(0, -0.16, 0);
        s.yawDeg = player.getYRot();
        s.pitchDeg = player.getXRot();
        s.radius = 0.85F;
        s.ribbonWidth = 0.14F;
        s.coreRgb = crimson ? 0xFFE8EE : 0xECFAFF;
        s.outerRgb = crimson ? 0xFF325A : 0x3AC8FF;
        s.delayTicks = 0.0;
        s.age = 0.0;
        s.maxAge = 7.0;
        s.heavy = false;
        s.audioPitch = 1.45F;
        SLASHES.add(s);
        if (player == mc.player) {
            CombatFeelClient.triggerSwingImpulse(false, true);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() == trackedLevel) clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        if (trackedLevel != mc.level) {
            clear();
            trackedLevel = mc.level;
        }
        long gt = mc.level.getGameTime();
        if (gt == lastTick) return;
        lastTick = gt;

        for (int i = SLASHES.size() - 1; i >= 0; i--) {
            SlashArc s = SLASHES.get(i);
            s.age += 1.0;
            if (s.age <= s.delayTicks + 1.0 && s.shape != ArcShape.QUINCY_RELEASE) {
                var ent = mc.level.getEntity(s.ownerId);
                if (ent != null) {
                    s.origin = ent.position().add(0, 1.18, 0);
                    s.yawDeg = ent.getYRot();
                }
            }
            if (!s.audioFired && s.age >= s.delayTicks) {
                s.audioFired = true;
                spawnSnapSparks(s);
                if (mc.player != null && s.ownerId == mc.player.getId() && s.shape != ArcShape.QUINCY_RELEASE) {
                    CombatFeelClient.triggerSwingImpulse(s.heavy, false);
                    mc.level.playLocalSound(s.origin.x, s.origin.y, s.origin.z,
                            s.heavy ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.PLAYER_ATTACK_NODAMAGE,
                            SoundSource.PLAYERS, s.heavy ? 0.55F : 0.38F, s.audioPitch, false);
                }
            }
            if (s.age >= s.maxAge) {
                int last = SLASHES.size() - 1;
                if (i != last) SLASHES.set(i, SLASHES.get(last));
                SLASHES.remove(last);
            }
        }
        for (int i = SPARKS.size() - 1; i >= 0; i--) {
            TrailSpark sp = SPARKS.get(i);
            sp.age += 1.0;
            sp.x += sp.vx;
            sp.y += sp.vy;
            sp.z += sp.vz;
            sp.vx *= 0.87;
            sp.vy *= 0.87;
            sp.vz *= 0.87;
            if (sp.age >= sp.maxAge) {
                int last = SPARKS.size() - 1;
                if (i != last) SPARKS.set(i, SPARKS.get(last));
                SPARKS.remove(last);
            }
        }
    }

    private static void spawnSnapSparks(SlashArc s) {
        int count = s.heavy ? 12 : (s.shape == ArcShape.QUINCY_RELEASE ? 8 : 7);
        Vec3 fwd = Vec3.directionFromRotation(s.pitchDeg, s.yawDeg);
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        for (int i = 0; i < count; i++) {
            if (SPARKS.size() >= MAX_MIST_SPARKS) SPARKS.remove(0);
            TrailSpark sp = new TrailSpark();
            double ang = (i / (double) Math.max(1, count) - 0.5) * 2.2;
            Vec3 dir = fwd.scale(Math.cos(ang)).add(right.scale(Math.sin(ang))).add(0, (RNG.nextDouble() - 0.45) * 0.45, 0).normalize();
            double dist = s.shape == ArcShape.QUINCY_RELEASE ? 0.25 : (s.radius * (0.65 + RNG.nextDouble() * 0.35));
            sp.x = s.origin.x + dir.x * dist;
            sp.y = s.origin.y + dir.y * dist;
            sp.z = s.origin.z + dir.z * dist;
            double spd = 0.14 + RNG.nextDouble() * 0.22;
            sp.vx = dir.x * spd;
            sp.vy = dir.y * spd + 0.02;
            sp.vz = dir.z * spd;
            sp.age = 0.0;
            sp.maxAge = 5.5 + RNG.nextDouble() * 4.5;
            sp.length = s.heavy ? 0.36F : 0.24F;
            sp.width = 0.026F;
            sp.rgb = (i % 2 == 0) ? s.coreRgb : s.outerRgb;
            SPARKS.add(sp);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (SLASHES.isEmpty() && SPARKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float pt = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f m = event.getPoseStack().last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(Types.SLASH_ADD);
        boolean drew = false;

        for (SlashArc s : SLASHES) {
            double tNow = s.age + pt;
            if (tNow < s.delayTicks) continue;
            double activeLen = Math.max(1.0, s.maxAge - s.delayTicks);
            double u = Mth.clamp((tNow - s.delayTicks) / activeLen, 0.0, 1.0);
            float env = (float) (Math.pow(1.0 - u, 1.35) * Math.min(1.0, u * 5.0));
            int outA = Math.max(0, Math.min(225, (int) (210.0F * env)));
            int coreA = Math.max(0, Math.min(250, (int) (245.0F * env)));
            if (outA <= 4) continue;

            Vec3 rel = s.origin.subtract(cam);
            float yawRad = (float) Math.toRadians(s.yawDeg);
            Vec3 fwd = new Vec3(-Mth.sin(yawRad), 0, Mth.cos(yawRad));
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
            Vec3 up = new Vec3(0, 1, 0);

            switch (s.shape) {
                case HORIZ_R_TO_L -> drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 165.0, u, 14.0F, 1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                case HORIZ_L_TO_R -> drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 165.0, u, -14.0F, -1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                case DIAG_DOWN_R_TO_L -> drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 155.0, u, 38.0F, 1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                case DIAG_UP_L_TO_R -> drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 155.0, u, -38.0F, -1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                case VERTICAL_SLAM -> {
                    drawCrescentRibbon(vc, m, rel.add(0, 0.2, 0), fwd, right, up, s.radius, s.ribbonWidth, 150.0, u, 88.0F, 1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                    // Ground impact shock-ring right in front of the slam!
                    drawGroundRing(vc, m, rel.add(fwd.scale(s.radius * 0.72)).add(0, -1.06, 0), 0.45 + u * 1.45, 0.14 * (1.0 - 0.5 * u), s.outerRgb, s.coreRgb, (int) (outA * 0.85F), coreA);
                }
                case TORNADO_360 -> drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 310.0, u, 8.0F, 1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                case X_CROSS -> {
                    drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 145.0, u, 34.0F, 1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                    drawCrescentRibbon(vc, m, rel, fwd, right, up, s.radius, s.ribbonWidth, 145.0, u, -34.0F, -1.0F, s.outerRgb, s.coreRgb, outA, coreA);
                }
                case THRUST_PIERCE -> drawThrustLance(vc, m, rel, Vec3.directionFromRotation(s.pitchDeg, s.yawDeg), s.radius, s.ribbonWidth, u, s.outerRgb, s.coreRgb, outA, coreA);
                case QUINCY_RELEASE -> drawMuzzleRing(vc, m, rel, Vec3.directionFromRotation(s.pitchDeg, s.yawDeg), 0.22 + u * s.radius, s.ribbonWidth * (1.0 - 0.55 * u), s.outerRgb, s.coreRgb, outA, coreA);
            }
            drew = true;
        }

        for (TrailSpark sp : SPARKS) {
            double life = Mth.clamp((sp.age + pt) / sp.maxAge, 0.0, 1.0);
            int a = Math.max(0, Math.min(235, (int) (225.0 * (1.0 - life))));
            if (a <= 4) continue;
            Vec3 head = new Vec3(sp.x + sp.vx * pt, sp.y + sp.vy * pt, sp.z + sp.vz * pt).subtract(cam);
            Vec3 vel = new Vec3(sp.vx, sp.vy, sp.vz);
            double vl = vel.length();
            if (vl < 1e-4) continue;
            Vec3 tail = head.subtract(vel.scale(sp.length / vl));
            Vec3 side = vel.cross(head.normalize());
            double sl = side.length();
            if (sl < 1e-4) continue;
            side = side.scale(sp.width / sl);
            emitQuad(vc, m, head.add(side), head.subtract(side), tail.subtract(side), tail.add(side), sp.rgb, a);
            drew = true;
        }

        if (drew) buffers.endBatch(Types.SLASH_ADD);
    }

    /** Draws a 2-layer LED-neon curved crescent slash arc (broad glowing outer blade + blazing white leading edge). */
    private static void drawCrescentRibbon(VertexConsumer vc, Matrix4f m, Vec3 center, Vec3 fwd, Vec3 right, Vec3 up,
                                           double radius, double width, double spanDeg, double progress, float tiltDeg, float dirSign,
                                           int outerRgb, int coreRgb, int outA, int coreA) {
        int segs = 20;
        double tiltRad = Math.toRadians(tiltDeg);
        Vec3 planeRight = right.scale(Math.cos(tiltRad)).add(up.scale(Math.sin(tiltRad)));
        double halfSpan = Math.toRadians(spanDeg * 0.5);
        // Active crescent sweeps dynamically along the arc from tail -> leading tip!
        double leadFrac = Mth.clamp(0.35 + progress * 0.95, 0.0, 1.0);
        double tailFrac = Mth.clamp((progress - 0.25) * 1.15, 0.0, Math.max(0.0, leadFrac - 0.05));
        double rOuter = radius * (0.94 + 0.14 * progress);

        for (int i = 0; i < segs; i++) {
            double f0 = tailFrac + (leadFrac - tailFrac) * (i / (double) segs);
            double f1 = tailFrac + (leadFrac - tailFrac) * ((i + 1) / (double) segs);
            double a0 = dirSign * ((f0 - 0.5) * 2.0 * halfSpan);
            double a1 = dirSign * ((f1 - 0.5) * 2.0 * halfSpan);
            double tap0 = Math.sin(Mth.clamp((f0 - tailFrac) / Math.max(0.05, leadFrac - tailFrac), 0.0, 1.0) * Math.PI);
            double tap1 = Math.sin(Mth.clamp((f1 - tailFrac) / Math.max(0.05, leadFrac - tailFrac), 0.0, 1.0) * Math.PI);
            double w0 = width * tap0, w1 = width * tap1;
            Vec3 d0 = fwd.scale(Math.cos(a0)).add(planeRight.scale(Math.sin(a0)));
            Vec3 d1 = fwd.scale(Math.cos(a1)).add(planeRight.scale(Math.sin(a1)));

            int segOutA = (int) (outA * Math.max(tap0, tap1));
            int segCoreA = (int) (coreA * Math.max(tap0, tap1));
            if (segOutA <= 3) continue;

            // Outer Reiatsu crescent smear
            emitQuad(vc, m,
                    center.add(d0.scale(rOuter - w0)), center.add(d0.scale(rOuter)),
                    center.add(d1.scale(rOuter)), center.add(d1.scale(rOuter - w1)),
                    outerRgb, segOutA);
            // Blazing white-hot LED leading cutting edge
            double cw0 = w0 * 0.28, cw1 = w1 * 0.28;
            emitQuad(vc, m,
                    center.add(d0.scale(rOuter - cw0)), center.add(d0.scale(rOuter + 0.025)),
                    center.add(d1.scale(rOuter + 0.025)), center.add(d1.scale(rOuter - cw1)),
                    coreRgb, segCoreA);
        }
    }

    /** Draws a piercing linear thrust lance + shock-collar for Benihime / Senbonzakura / Yari Hit 1 thrusts! */
    private static void drawThrustLance(VertexConsumer vc, Matrix4f m, Vec3 origin, Vec3 dir,
                                        double length, double width, double progress,
                                        int outerRgb, int coreRgb, int outA, int coreA) {
        Vec3 upRef = Math.abs(dir.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 side1 = dir.cross(upRef).normalize();
        Vec3 side2 = dir.cross(side1).normalize();
        double reach = length * (0.45 + 0.70 * progress);
        Vec3 base = origin.add(dir.scale(0.35 + progress * 0.45));
        Vec3 tip = origin.add(dir.scale(reach));
        double hw = width * 0.45 * (1.0 - 0.45 * progress);
        double chw = hw * 0.36;

        // Crossed piercing light-lance planes (readable from every camera angle!)
        for (Vec3 s : new Vec3[]{side1, side2}) {
            emitQuad(vc, m, base.add(s.scale(hw)), base.subtract(s.scale(hw)), tip, tip, outerRgb, outA);
            emitQuad(vc, m, base.add(s.scale(chw)), base.subtract(s.scale(chw)), tip, tip, coreRgb, coreA);
        }
        // Expanding piercing sonic-ring around the thrust shaft!
        drawMuzzleRing(vc, m, origin.add(dir.scale(0.95 + progress * 0.85)), dir, 0.25 + progress * 0.65, 0.09 * (1.0 - 0.5 * progress), outerRgb, coreRgb, outA, coreA);
    }

    /** Draws a glowing ring perpendicular to the firing/thrust axis. */
    private static void drawMuzzleRing(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 axis, double r, double w,
                                       int outerRgb, int coreRgb, int outA, int coreA) {
        Vec3 upRef = Math.abs(axis.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = axis.cross(upRef).normalize();
        Vec3 v = axis.cross(u).normalize();
        int segs = 20;
        double in = Math.max(0.02, r - w), ex = r + w;
        double cin = Math.max(0.02, r - w * 0.35), cex = r + w * 0.35;
        for (int i = 0; i < segs; i++) {
            double a0 = Math.PI * 2.0 * i / segs, a1 = Math.PI * 2.0 * (i + 1) / segs;
            Vec3 d0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
            Vec3 d1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));
            emitQuad(vc, m, c.add(d0.scale(in)), c.add(d0.scale(ex)), c.add(d1.scale(ex)), c.add(d1.scale(in)), outerRgb, outA);
            emitQuad(vc, m, c.add(d0.scale(cin)), c.add(d0.scale(cex)), c.add(d1.scale(cex)), c.add(d1.scale(cin)), coreRgb, coreA);
        }
    }

    private static void drawGroundRing(VertexConsumer vc, Matrix4f m, Vec3 c, double r, double w,
                                       int outerRgb, int coreRgb, int outA, int coreA) {
        drawMuzzleRing(vc, m, c, new Vec3(0, 1, 0), r, w, outerRgb, coreRgb, outA, coreA);
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f m, Vec3 v1, Vec3 v2, Vec3 v3, Vec3 v4, int rgb, int a) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, a).endVertex();
    }
}
