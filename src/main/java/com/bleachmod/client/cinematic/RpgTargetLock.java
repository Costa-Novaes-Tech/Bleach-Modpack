package com.bleachmod.client.cinematic;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.input.ModKeybinds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.List;

/**
 * Hybrid Action-RPG Target Lock-On system:
 *  - Hard Lock-On (Middle Mouse / ModKeybinds.LOCK_ON): smooth camera & player steering toward a living target,
 *    mouse-flick left/right target cycling, shader-proof screen-projected spiritual diamond reticle, and smooth auto-release.
 *  - Soft Lock (automatic when unlocked in 3rd-person RPG mode): subtle angular melee assist (<= 24 deg, <= 6.5m)
 *    so sword/Yari swings land cleanly against groups without forcing hard camera lock.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class RpgTargetLock {
    private static final double ACQUIRE_RANGE = 26.0;
    private static final double KEEP_RANGE = 31.0;
    private static final double SOFT_LOCK_RANGE = 6.5;
    private static final double SOFT_LOCK_MAX_COS = Math.cos(Math.toRadians(24.0));

    private static int lockedEntityId = -1;
    private static int occludedTicks = 0;
    private static float flickAccumYaw = 0.0F;
    private static long lastFlickSwitchMs = 0L;
    private static long lastRenderNanos = 0L;

    // Projected screen-space reticle state (100% immune to Oculus/Photon depth & post-processing!)
    private static boolean hasProjectedReticle = false;
    private static float reticleNdcX = 0.0F;
    private static float reticleNdcY = 0.0F;
    private static float reticleDist = 10.0F;

    private RpgTargetLock() { }

    public static void clear() {
        lockedEntityId = -1;
        occludedTicks = 0;
        flickAccumYaw = 0.0F;
        hasProjectedReticle = false;
    }

    /** Called by RpgCameraController when mouse moves horizontally so quick flicks switch targets cleanly. */
    static void onMouseYawDelta(float dYaw) {
        if (!isLocked()) {
            flickAccumYaw = 0.0F;
            return;
        }
        flickAccumYaw = flickAccumYaw * 0.72F + dYaw;
        long nowMs = System.currentTimeMillis();
        if (Math.abs(flickAccumYaw) > 16.0F && nowMs - lastFlickSwitchMs > 280L) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                int side = flickAccumYaw > 0 ? 1 : -1;
                LivingEntity next = findBestTarget(mc.player, ACQUIRE_RANGE, side);
                if (next != null && next.getId() != lockedEntityId) {
                    lockedEntityId = next.getId();
                    occludedTicks = 0;
                    lastFlickSwitchMs = nowMs;
                    flickAccumYaw = 0.0F;
                }
            }
        }
    }

    /** Dev-only QA helper to lock onto a specific entity deterministically. */
    static void lockForQa(int entityId) {
        lockedEntityId = entityId;
        occludedTicks = 0;
        flickAccumYaw = 0.0F;
    }

    public static LivingEntity currentTarget() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || lockedEntityId < 0) return null;
        Entity e = mc.level.getEntity(lockedEntityId);
        if (e instanceof LivingEntity living && isValidTarget(mc.player, living, KEEP_RANGE)) {
            return living;
        }
        return null;
    }

    public static boolean isLocked() {
        return currentTarget() != null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        if (!ClientVisualConfig.RPG_LOCK_ON.get() || mc.screen != null || RpgCameraController.cinematicBusy(mc.player.getId())) {
            while (ModKeybinds.LOCK_ON.consumeClick()) { /* drain */ }
            if (!ClientVisualConfig.RPG_LOCK_ON.get()) clear();
            return;
        }

        // Toggle hard lock-on
        while (ModKeybinds.LOCK_ON.consumeClick()) {
            if (isLocked()) {
                clear();
            } else {
                LivingEntity candidate = findBestTarget(mc.player, ACQUIRE_RANGE, 0);
                if (candidate != null) {
                    lockedEntityId = candidate.getId();
                    occludedTicks = 0;
                    flickAccumYaw = 0.0F;
                }
            }
        }

        LivingEntity target = currentTarget();
        if (target == null) {
            if (lockedEntityId >= 0) clear();
            return;
        }

        // Track line-of-sight occlusion; auto-release cleanly after 2 seconds blocked
        if (hasLineOfSight(mc.player, target)) {
            occludedTicks = 0;
        } else {
            occludedTicks++;
            if (occludedTicks > 40) {
                clear();
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.screen != null) {
            lastRenderNanos = 0L;
            return;
        }
        if (RpgCameraController.cinematicBusy(mc.player.getId())) {
            lastRenderNanos = 0L;
            return;
        }

        LivingEntity target = currentTarget();
        if (target == null) {
            lastRenderNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float dt = lastRenderNanos == 0L ? 0.016F : Math.min(0.05F, (now - lastRenderNanos) / 1_000_000_000.0F);
        lastRenderNanos = now;

        // Smoothly steer BOTH camera and player toward target center (allows free WASD circular strafing!)
        float currentYaw = RpgCameraController.isRpgCameraActive() ? RpgCameraController.getCameraYaw() : mc.player.getYRot();
        float currentPitch = RpgCameraController.isRpgCameraActive() ? RpgCameraController.getCameraPitch() : mc.player.getXRot();
        Vec3 eye = mc.player.getEyePosition(event.renderTickTime);
        Vec3 aimPoint = targetAimPoint(target, event.renderTickTime);
        Vec3 delta = aimPoint.subtract(eye);
        double horiz = Math.hypot(delta.x, delta.z);
        if (horiz > 1.0e-4) {
            float desiredYaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            float desiredPitch = (float) Mth.clamp(-Math.toDegrees(Math.atan2(delta.y, horiz)) + 3.5, -55.0, 55.0);
            float blend = 1.0F - (float) Math.exp(-dt * 12.5);
            float newYaw = currentYaw + Mth.wrapDegrees(desiredYaw - currentYaw) * blend;
            float newPitch = currentPitch + (desiredPitch - currentPitch) * blend;
            mc.player.setYRot(newYaw);
            mc.player.setXRot(newPitch);
            mc.player.yHeadRot = newYaw;
            if (RpgCameraController.isRpgCameraActive()) {
                RpgCameraController.steerCameraAngles(newYaw, newPitch);
            }
        }
    }

    /** Soft Lock: gentle melee angular assist + combat camera align when unlocked in 3rd-person RPG camera. */
    @SubscribeEvent
    public static void onAttackInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) return;
        if (RpgCameraController.isRpgCameraActive()) {
            RpgCameraController.notifyCombatAction();
            mc.player.setYRot(RpgCameraController.getCameraYaw());
            mc.player.setXRot(RpgCameraController.getCameraPitch());
            mc.player.yBodyRot = RpgCameraController.getCameraYaw();
            mc.player.yHeadRot = RpgCameraController.getCameraYaw();
        }
        if (!ClientVisualConfig.RPG_LOCK_ON.get() || isLocked() || !RpgCameraController.isRpgCameraActive()) return;

        LivingEntity best = findSoftLockTarget(mc.player);
        if (best == null) return;

        Vec3 eye = mc.player.getEyePosition(1.0F);
        Vec3 aim = targetAimPoint(best, 1.0F);
        Vec3 delta = aim.subtract(eye);
        double horiz = Math.hypot(delta.x, delta.z);
        if (horiz < 0.2) return;

        float desiredYaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float yawDiff = Mth.wrapDegrees(desiredYaw - mc.player.getYRot());
        float newYaw = mc.player.getYRot() + yawDiff * 0.52F;
        mc.player.setYRot(newYaw);
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
        RpgCameraController.steerCameraAngles(newYaw, RpgCameraController.getCameraPitch());
    }

    @SubscribeEvent
    public static void onProjectReticle(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        hasProjectedReticle = false;
        LivingEntity target = currentTarget();
        if (target == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float pt = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        Vec3 rel = targetAimPoint(target, pt).subtract(cam);
        double dist = rel.length();
        if (dist < 0.4) return;

        Matrix4f mvp = new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
        Vector4f clip = new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1.0F).mul(mvp);
        if (clip.w <= 0.05F) return;
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        if (ndcX < -1.15F || ndcX > 1.15F || ndcY < -1.15F || ndcY > 1.15F) return;

        reticleNdcX = ndcX;
        reticleNdcY = ndcY;
        reticleDist = (float) dist;
        hasProjectedReticle = true;
    }

    @SubscribeEvent
    public static void onRenderReticleHud(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) return;
        if (!hasProjectedReticle || !isLocked()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) return;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        float cx = (reticleNdcX * 0.5F + 0.5F) * sw;
        float cy = (0.5F - reticleNdcY * 0.5F) * sh;

        double t = (mc.level.getGameTime() + event.getPartialTick()) * 0.095;
        float scale = Mth.clamp(1.22F - reticleDist * 0.022F, 0.72F, 1.18F);
        float outerR = 13.5F * scale;
        float innerR = 7.8F * scale;
        float thick = 1.65F * scale;

        // Authorial Bleach spiritual reticle tailored by Race, Zanpakuto identity & Quincy kit!
        int primaryRgb = 0x60E8FF;
        int coreRgb = 0xF5FCFF;
        int style = 0; // 0 = Shinigami Reiatsu Crest, 1 = Quincy Heilig Kreuz, 2 = Hollow Cero Ring
        var cap = com.bleachmod.common.data.PlayerCapability.get(mc.player).resolve().orElse(null);
        if (cap != null) {
            String race = cap.getCharacter().getRace();
            if (Reference.RACE_QUINCY.equalsIgnoreCase(race)) {
                style = 1;
                boolean crimson = cap.getQuincy().isCrimsonKit();
                primaryRgb = crimson ? 0xFF3850 : 0x60E8FF;
                coreRgb = crimson ? 0xFFE28A : 0xE8FAFF;
            } else if ("hollow".equalsIgnoreCase(race) || "arrancar".equalsIgnoreCase(race)) {
                style = 2;
                primaryRgb = 0xD92458;
                coreRgb = 0xFFE6EE;
            } else {
                String id = cap.getCharacter().getZanpakutoIdentity();
                if ("ryujin_jakka".equals(id)) { primaryRgb = 0xFF9B2A; coreRgb = 0xFFF2C2; }
                else if ("benihime".equals(id)) { primaryRgb = 0xE62646; coreRgb = 0xFFD4DC; }
                else if ("hyorinmaru".equals(id)) { primaryRgb = 0x78E6FF; coreRgb = 0xF0FDFF; }
                else if ("senbonzakura".equals(id)) { primaryRgb = 0xFF94C8; coreRgb = 0xFFF0F8; }
                else if ("nozarashi".equals(id)) { primaryRgb = 0xFFE164; coreRgb = 0xFFFBE0; }
            }
        }
        int pr = (primaryRgb >> 16) & 0xFF, pg = (primaryRgb >> 8) & 0xFF, pb = primaryRgb & 0xFF;
        int cr = (coreRgb >> 16) & 0xFF, cg = (coreRgb >> 8) & 0xFF, cb = coreRgb & 0xFF;

        Matrix4f m = event.getGuiGraphics().pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // Dark readability shadow backing
        drawSegmentedRing2D(bb, m, cx, cy, outerR * 1.08F, thick + 1.5F, t * 0.55, 4, 0.72, 10, 14, 22, 130);

        if (style == 1) {
            // QUINCY HEILIG KREUZ: 4-point elongated Reishi cross-star + rotating outer spirit ring
            drawSegmentedRing2D(bb, m, cx, cy, outerR * 1.08F, thick * 0.90F, t * 0.55, 4, 0.72, pr, pg, pb, 225);
            drawHeiligCross2D(bb, m, cx, cy, outerR * 1.18F, innerR * 0.36F, -t * 0.35, pr, pg, pb, 240);
            drawHeiligCross2D(bb, m, cx, cy, outerR * 0.72F, innerR * 0.22F, -t * 0.35 + Math.PI * 0.25, cr, cg, cb, 245);
        } else if (style == 2) {
            // HOLLOW CERO RING: dual counter-rotating jagged crescent arcs + crimson core
            drawSegmentedRing2D(bb, m, cx, cy, outerR * 1.12F, thick * 1.15F, t * 0.95, 3, 0.62, pr, pg, pb, 240);
            drawSegmentedRing2D(bb, m, cx, cy, innerR * 0.92F, thick * 0.85F, -t * 1.35, 3, 0.58, cr, cg, cb, 245);
        } else {
            // SHINIGAMI SPIRITUAL CREST: 4 curved Reiatsu seal arcs + 4 cardinal katana-tick blades + inner diamond
            drawSegmentedRing2D(bb, m, cx, cy, outerR * 1.08F, thick * 0.95F, t * 0.65, 4, 0.68, pr, pg, pb, 235);
            drawCardinalTicks2D(bb, m, cx, cy, innerR * 0.82F, outerR * 1.32F, thick * 0.85F, -t * 0.45, cr, cg, cb, 240);
            drawDiamondRing2D(bb, m, cx, cy, innerR * 0.88F, thick * 0.76F, -t * 1.15 + Math.PI * 0.25, pr, pg, pb, 245);
        }

        // Crisp luminous center focal dot
        float dot = 1.8F * scale;
        emitQuad2D(bb, m, cx - dot, cy - dot, cx + dot, cy - dot, cx + dot, cy + dot, cx - dot, cy + dot, cr, cg, cb, 250);

        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void drawSegmentedRing2D(BufferBuilder bb, Matrix4f m, float cx, float cy,
                                            float r, float thick, double baseAngle, int arcs, double fillFrac,
                                            int cr, int cg, int cb, int ca) {
        double arcSpan = (Math.PI * 2.0 / arcs) * fillFrac;
        int steps = 5;
        for (int a = 0; a < arcs; a++) {
            double start = baseAngle + a * (Math.PI * 2.0 / arcs);
            for (int s = 0; s < steps; s++) {
                double a0 = start + (arcSpan * s) / steps;
                double a1 = start + (arcSpan * (s + 1)) / steps;
                float x0 = cx + (float) (Math.cos(a0) * r);
                float y0 = cy + (float) (Math.sin(a0) * r);
                float x1 = cx + (float) (Math.cos(a1) * r);
                float y1 = cy + (float) (Math.sin(a1) * r);
                drawLineQuad2D(bb, m, x0, y0, x1, y1, thick, cr, cg, cb, ca);
            }
        }
    }

    private static void drawHeiligCross2D(BufferBuilder bb, Matrix4f m, float cx, float cy,
                                          float tipR, float waistR, double angle, int cr, int cg, int cb, int ca) {
        for (int i = 0; i < 4; i++) {
            double a = angle + i * (Math.PI * 0.5);
            double aL = a - Math.PI * 0.25;
            double aR = a + Math.PI * 0.25;
            float tx = cx + (float) (Math.cos(a) * tipR);
            float ty = cy + (float) (Math.sin(a) * tipR);
            float lx = cx + (float) (Math.cos(aL) * waistR);
            float ly = cy + (float) (Math.sin(aL) * waistR);
            float rx = cx + (float) (Math.cos(aR) * waistR);
            float ry = cy + (float) (Math.sin(aR) * waistR);
            emitQuad2D(bb, m, cx, cy, lx, ly, tx, ty, rx, ry, cr, cg, cb, ca);
        }
    }

    private static void drawCardinalTicks2D(BufferBuilder bb, Matrix4f m, float cx, float cy,
                                            float rIn, float rOut, float thick, double angle, int cr, int cg, int cb, int ca) {
        for (int i = 0; i < 4; i++) {
            double a = angle + i * (Math.PI * 0.5);
            float x0 = cx + (float) (Math.cos(a) * rIn);
            float y0 = cy + (float) (Math.sin(a) * rIn);
            float x1 = cx + (float) (Math.cos(a) * rOut);
            float y1 = cy + (float) (Math.sin(a) * rOut);
            drawLineQuad2D(bb, m, x0, y0, x1, y1, thick, cr, cg, cb, ca);
        }
    }

    private static void drawLineQuad2D(BufferBuilder bb, Matrix4f m, float x0, float y0, float x1, float y1,
                                       float thick, int cr, int cg, int cb, int ca) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 0.01F) return;
        float nx = -dy / len * (thick * 0.5F);
        float ny = dx / len * (thick * 0.5F);
        emitQuad2D(bb, m, x0 - nx, y0 - ny, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, cr, cg, cb, ca);
    }

    private static void drawDiamondRing2D(BufferBuilder bb, Matrix4f m, float cx, float cy,
                                          float r, float thick, double angle, int cr, int cg, int cb, int ca) {
        float[] px = new float[4];
        float[] py = new float[4];
        for (int i = 0; i < 4; i++) {
            double a = angle + i * (Math.PI * 0.5);
            px[i] = cx + (float) (Math.cos(a) * r);
            py[i] = cy + (float) (Math.sin(a) * r);
        }
        for (int i = 0; i < 4; i++) {
            int n = (i + 1) & 3;
            float dx = px[n] - px[i];
            float dy = py[n] - py[i];
            float len = Mth.sqrt(dx * dx + dy * dy);
            if (len < 0.01F) continue;
            float nx = -dy / len * (thick * 0.5F);
            float ny = dx / len * (thick * 0.5F);
            emitQuad2D(bb, m,
                    px[i] - nx, py[i] - ny,
                    px[i] + nx, py[i] + ny,
                    px[n] + nx, py[n] + ny,
                    px[n] - nx, py[n] - ny,
                    cr, cg, cb, ca);
        }
    }

    private static void emitQuad2D(BufferBuilder bb, Matrix4f m,
                                   float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4,
                                   int r, int g, int b, int a) {
        bb.vertex(m, x1, y1, 0F).color(r, g, b, a).endVertex();
        bb.vertex(m, x2, y2, 0F).color(r, g, b, a).endVertex();
        bb.vertex(m, x3, y3, 0F).color(r, g, b, a).endVertex();
        bb.vertex(m, x4, y4, 0F).color(r, g, b, a).endVertex();
    }

    public static Vec3 targetAimPoint(LivingEntity target, float partialTick) {
        Vec3 pos = target.getPosition(partialTick);
        return pos.add(0.0, target.getBbHeight() * 0.62, 0.0);
    }

    private static LivingEntity findSoftLockTarget(Player player) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getLookAngle().normalize();
        AABB box = player.getBoundingBox().inflate(SOFT_LOCK_RANGE);
        List<LivingEntity> list = player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> isValidTarget(player, e, SOFT_LOCK_RANGE));
        LivingEntity best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (LivingEntity e : list) {
            Vec3 to = targetAimPoint(e, 1.0F).subtract(eye);
            double dist = to.length();
            if (dist < 0.25 || dist > SOFT_LOCK_RANGE) continue;
            double cos = to.scale(1.0 / dist).dot(look);
            if (cos < SOFT_LOCK_MAX_COS) continue;
            if (!hasLineOfSight(player, e)) continue;
            double score = cos * 3.0 - dist * 0.22;
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    /** sideBias: 0 = closest to crosshair; -1 = switch left; +1 = switch right. */
    private static LivingEntity findBestTarget(Player player, double maxRange, int sideBias) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flatRight = new Vec3(-look.z, 0.0, look.x);
        double rl = flatRight.length();
        flatRight = rl > 1.0e-4 ? flatRight.scale(1.0 / rl) : new Vec3(1, 0, 0);

        AABB box = player.getBoundingBox().inflate(maxRange);
        List<LivingEntity> list = player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> isValidTarget(player, e, maxRange));

        LivingEntity best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (LivingEntity e : list) {
            if (sideBias != 0 && e.getId() == lockedEntityId) continue;
            Vec3 to = targetAimPoint(e, 1.0F).subtract(eye);
            double dist = to.length();
            if (dist < 0.5 || dist > maxRange) continue;
            Vec3 dir = to.scale(1.0 / dist);
            double cos = dir.dot(look);
            if (sideBias == 0 && cos < 0.35) continue;
            if (sideBias != 0) {
                double sideProj = dir.dot(flatRight) * sideBias;
                if (sideProj <= 0.06 || cos < -0.15) continue;
            }
            if (!hasLineOfSight(player, e)) continue;
            double score = (sideBias == 0 ? cos * 4.5 : (1.5 - Math.abs(dir.dot(flatRight)))) - dist * 0.08;
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static boolean isValidTarget(Player player, LivingEntity entity, double maxRange) {
        if (entity == null || entity == player || !entity.isAlive() || entity.isSpectator() || entity.isInvisible()) {
            return false;
        }
        if (entity instanceof ArmorStand) return false;
        if (entity instanceof TamableAnimal pet && pet.isOwnedBy(player)) return false;
        return entity.distanceToSqr(player) <= maxRange * maxRange;
    }

    private static boolean hasLineOfSight(Player player, LivingEntity target) {
        Vec3 start = player.getEyePosition(1.0F);
        Vec3 end = targetAimPoint(target, 1.0F);
        HitResult hit = player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }
}
