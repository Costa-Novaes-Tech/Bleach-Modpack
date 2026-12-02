package com.bleachmod.client.particle;

import com.bleachmod.Reference;
import com.bleachmod.common.network.s2c.VfxBurstS2C;
import com.bleachmod.common.visual.ReiatsuVfxPalette;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Unified Shader-Aware Explosion, Shockwave, Reishi Pillar, Parry Clash, and Melee Impact VFX renderer.
 * Calibrated for {@code BleachPrototype-G2.5} (G3-Proto v7):
 *  - Pairs dark-framed FBM blast smoke puffs with saturated luminous cores & outer shockwave rings so
 *    impacts read dramatically against bright daylight skies AND glow cleanly with colortex1 bloom at night
 *    without washing out to flat white.
 *  - Pure client presentation; zero gameplay or server side effects.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class BleachVfxRenderer {
    private static final int MAX_BURSTS = 24;
    private static final int MAX_SPARKS = 260;
    private static final int MAX_PLUMES = 96;

    private static final class Types extends RenderType {
        private Types() {
            super("bleach_vfx_unused", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true, () -> {}, () -> {});
        }
        static final RenderType ENERGY = create("bleach_vfx_energy", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
        static final RenderType SOLID_GLOW = create("bleach_vfx_solid_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }

    private static final class Burst {
        ReiatsuVfxPalette.Style style;
        ReiatsuVfxPalette.Palette palette;
        Vec3 pos;
        float radius;
        float intensity;
        double age;
        double maxAge;
        float seedAngle;
    }

    private static final class Spark {
        double x, y, z;
        double vx, vy, vz;
        double drag, gravity;
        double age, maxAge;
        float length, width;
        int rgb;
    }

    private static final class SmokePlume {
        double x, y, z;
        double vx, vy, vz;
        double age, maxAge;
        float startRadius, endRadius;
        float spin, spinRate;
        int rgb;
        float maxAlpha;
    }

    private static final List<Burst> BURSTS = new ArrayList<>(MAX_BURSTS);
    private static final List<Spark> SPARKS = new ArrayList<>(MAX_SPARKS);
    private static final List<SmokePlume> PLUMES = new ArrayList<>(MAX_PLUMES);
    private static final Random RNG = new Random();
    private static Level trackedLevel;
    private static long lastTick = Long.MIN_VALUE;
    private static ResourceLocation blastCloudTex;

    private BleachVfxRenderer() { }

    public static void accept(VfxBurstS2C msg) {
        if (msg == null || !msg.valid()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (trackedLevel != mc.level) {
            clear();
            trackedLevel = mc.level;
        }
        Vec3 pos = new Vec3(msg.x(), msg.y(), msg.z());
        if (mc.player.position().distanceToSqr(pos) > 112.0 * 112.0) return;

        if (BURSTS.size() >= MAX_BURSTS) BURSTS.remove(0);
        ReiatsuVfxPalette.Style style = ReiatsuVfxPalette.Style.byOrdinal(msg.styleOrd());
        ReiatsuVfxPalette.Palette palette = ReiatsuVfxPalette.Palette.byOrdinal(msg.paletteOrd());

        // Trigger synchronized Articulated Humanoid v7 Quincy skill animations for caster & remote observers
        if (style == ReiatsuVfxPalette.Style.REISHI_PILLAR || style == ReiatsuVfxPalette.Style.CRIMSON_BURST) {
            for (var p : mc.level.players()) {
                if (p.position().add(0.0, 1.0, 0.0).distanceToSqr(pos) <= 3.8 * 3.8) {
                    var cap = com.bleachmod.common.data.PlayerCapability.get(p).resolve().orElse(null);
                    if (cap != null && Reference.RACE_QUINCY.equalsIgnoreCase(cap.getCharacter().getRace())) {
                        String kind = (style == ReiatsuVfxPalette.Style.CRIMSON_BURST
                                && palette == ReiatsuVfxPalette.Palette.QUINCY_REISHI)
                                ? "seele_schneider" : "heilig_nova";
                        com.bleachmod.client.model.ArticulatedPlayerRenderer.triggerSkillAnim(p.getUUID(), kind, 17);
                        break;
                    }
                }
            }
        }

        Burst b = new Burst();
        b.style = style;
        b.palette = palette;
        b.pos = pos;
        b.radius = msg.radius();
        b.intensity = msg.intensity();
        b.age = 0.0;
        b.maxAge = switch (style) {
            case SHOCKWAVE_BLAST -> 26.0;
            case REISHI_PILLAR -> 30.0;
            case CRIMSON_BURST -> 24.0;
            case PARRY_SPARK -> 14.0;
            case MELEE_IMPACT -> 10.0;
        };
        b.seedAngle = RNG.nextFloat() * 6.283F;
        BURSTS.add(b);

        spawnBurstDebris(b);
        if (style != ReiatsuVfxPalette.Style.MELEE_IMPACT) {
            com.bleachmod.client.compat.PhotonPilotBridge.energyBurst(
                    pos.add(0, style == ReiatsuVfxPalette.Style.REISHI_PILLAR ? 0.6 : 0.35, 0),
                    palette.coreRgb, palette.midRgb, msg.radius(),
                    style == ReiatsuVfxPalette.Style.REISHI_PILLAR);
        }
    }

    public static void clear() {
        BURSTS.clear();
        SPARKS.clear();
        PLUMES.clear();
        trackedLevel = null;
        lastTick = Long.MIN_VALUE;
    }

    private static void spawnBurstDebris(Burst b) {
        int sparkCount = switch (b.style) {
            case SHOCKWAVE_BLAST -> 32;
            case REISHI_PILLAR -> 28;
            case CRIMSON_BURST -> 28;
            case PARRY_SPARK -> 22;
            case MELEE_IMPACT -> 10;
        };
        for (int i = 0; i < sparkCount; i++) {
            if (SPARKS.size() >= MAX_SPARKS) SPARKS.remove(0);
            Spark s = new Spark();
            double theta = RNG.nextDouble() * Math.PI * 2.0;
            double elev = b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR
                    ? (0.45 + RNG.nextDouble() * 0.95)
                    : ((RNG.nextDouble() - 0.35) * 1.15);
            double horiz = Math.cos(elev);
            double speed = (0.18 + RNG.nextDouble() * 0.42) * Math.max(0.65, Math.min(2.0, b.radius * 0.28)) * b.intensity;
            s.x = b.pos.x + Math.cos(theta) * (b.radius * 0.10);
            s.y = b.pos.y + (RNG.nextDouble() - 0.3) * 0.35;
            s.z = b.pos.z + Math.sin(theta) * (b.radius * 0.10);
            s.vx = Math.cos(theta) * horiz * speed;
            s.vy = Math.sin(elev) * speed + (b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR ? 0.14 : 0.05);
            s.vz = Math.sin(theta) * horiz * speed;
            s.drag = 0.89;
            s.gravity = b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR ? -0.008 : 0.018;
            s.age = 0.0;
            s.maxAge = 8.0 + RNG.nextDouble() * 12.0;
            s.length = (float) (0.28 + RNG.nextDouble() * 0.42) * Math.min(1.6F, 0.7F + b.radius * 0.14F);
            s.width = b.style == ReiatsuVfxPalette.Style.PARRY_SPARK ? 0.032F : 0.044F;
            s.rgb = (i % 3 == 0) ? b.palette.coreRgb : b.palette.midRgb;
            SPARKS.add(s);
        }

        // Framing dark FBM outer smoke + glowing inner plasma/fireball billows for true volumetric anime explosions!
        int plumeCount = switch (b.style) {
            case SHOCKWAVE_BLAST -> 22;
            case CRIMSON_BURST -> 20;
            case REISHI_PILLAR -> 14;
            case PARRY_SPARK -> 6;
            case MELEE_IMPACT -> 3;
        };
        for (int i = 0; i < plumeCount; i++) {
            if (PLUMES.size() >= MAX_PLUMES) PLUMES.remove(0);
            SmokePlume p = new SmokePlume();
            boolean innerGlow = (i % 2 == 0);
            double ang = (i / (double) Math.max(1, plumeCount)) * Math.PI * 2.0 + RNG.nextDouble() * 0.55;
            double spread = (innerGlow ? (0.06 + RNG.nextDouble() * 0.22) : (0.18 + RNG.nextDouble() * 0.36)) * b.radius;
            p.x = b.pos.x + Math.cos(ang) * spread;
            p.y = b.pos.y + (innerGlow ? (0.25 + RNG.nextDouble() * b.radius * 0.42) : (0.15 + RNG.nextDouble() * b.radius * 0.32));
            p.z = b.pos.z + Math.sin(ang) * spread;
            double spd = (innerGlow ? 0.04 : 0.07 + RNG.nextDouble() * 0.11) * Math.min(1.8, 0.55 + b.radius * 0.22);
            p.vx = Math.cos(ang) * spd;
            p.vz = Math.sin(ang) * spd;
            p.vy = innerGlow ? (0.06 + RNG.nextDouble() * 0.11) : (0.03 + RNG.nextDouble() * 0.08);
            p.age = 0.0;
            p.maxAge = innerGlow ? (15.0 + RNG.nextDouble() * 11.0) : (22.0 + RNG.nextDouble() * 16.0);
            p.startRadius = Math.max(0.45F, b.radius * (innerGlow ? (0.24F + RNG.nextFloat() * 0.16F) : (0.22F + RNG.nextFloat() * 0.16F)));
            p.endRadius = p.startRadius * (innerGlow ? (1.55F + RNG.nextFloat() * 0.40F) : (1.95F + RNG.nextFloat() * 0.55F));
            p.spin = RNG.nextFloat() * 6.283F;
            p.spinRate = (RNG.nextFloat() - 0.5F) * 0.09F;
            if (innerGlow) {
                p.rgb = (i % 4 == 0) ? b.palette.coreRgb : b.palette.midRgb;
                p.maxAlpha = 0.68F;
            } else {
                p.rgb = (i % 3 == 0) ? b.palette.outerRgb : b.palette.smokeRgb;
                p.maxAlpha = 0.54F;
            }
            PLUMES.add(p);
        }
    }

    private static ResourceLocation ensureBlastCloudTex() {
        if (blastCloudTex != null) return blastCloudTex;
        int size = 128;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, true);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double nx = (x + 0.5) / size * 2.0 - 1.0;
                double ny = (y + 0.5) / size * 2.0 - 1.0;
                double dist = Math.hypot(nx, ny);
                if (dist >= 1.0) {
                    img.setPixelRGBA(x, y, 0);
                    continue;
                }
                double n1 = 0.5 + 0.5 * Math.sin(nx * 4.7 + 0.8) * Math.cos(ny * 4.3 - 0.6);
                double n2 = 0.5 + 0.5 * Math.sin((nx * 1.3 - ny) * 7.2 + 1.5);
                double n3 = 0.5 + 0.5 * Math.cos((nx + ny * 1.4) * 11.0 - 0.9);
                double fbm = n1 * 0.52 + n2 * 0.31 + n3 * 0.17;
                double radial = Math.max(0.0, 1.0 - dist);
                double a = Mth.clamp(Math.pow(radial, 1.35) * (0.45 + 0.90 * fbm), 0.0, 1.0);
                double shade = Mth.clamp(0.45 + 0.55 * (0.55 - ny * 0.28) * (0.65 + 0.55 * fbm), 0.35, 1.0);
                int alpha = Math.max(0, Math.min(255, (int) Math.round(a * 255.0)));
                int lum = Math.max(92, Math.min(255, (int) Math.round(shade * 255.0)));
                img.setPixelRGBA(x, y, (alpha << 24) | (lum << 16) | (lum << 8) | lum);
            }
        }
        blastCloudTex = Minecraft.getInstance().getTextureManager().register("bleach_vfx_blast_cloud", new DynamicTexture(img));
        return blastCloudTex;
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

        // O(1) swap-remove avoids O(n^2) shifting
        for (int i = BURSTS.size() - 1; i >= 0; i--) {
            Burst b = BURSTS.get(i);
            b.age += 1.0;
            if (b.age >= b.maxAge) {
                int last = BURSTS.size() - 1;
                if (i != last) BURSTS.set(i, BURSTS.get(last));
                BURSTS.remove(last);
            }
        }
        for (int i = SPARKS.size() - 1; i >= 0; i--) {
            Spark s = SPARKS.get(i);
            s.age += 1.0;
            s.x += s.vx;
            s.y += s.vy;
            s.z += s.vz;
            s.vx *= s.drag;
            s.vy = s.vy * s.drag - s.gravity;
            s.vz *= s.drag;
            if (s.age >= s.maxAge) {
                int last = SPARKS.size() - 1;
                if (i != last) SPARKS.set(i, SPARKS.get(last));
                SPARKS.remove(last);
            }
        }
        for (int i = PLUMES.size() - 1; i >= 0; i--) {
            SmokePlume p = PLUMES.get(i);
            p.age += 1.0;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vx *= 0.93;
            p.vz *= 0.93;
            p.vy *= 0.96;
            p.spin += p.spinRate;
            if (p.age >= p.maxAge) {
                int last = PLUMES.size() - 1;
                if (i != last) PLUMES.set(i, PLUMES.get(last));
                PLUMES.remove(last);
            }
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (BURSTS.isEmpty() && SPARKS.isEmpty() && PLUMES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float pt = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        org.joml.Vector3f look = event.getCamera().getLookVector();
        double lx = look.x(), ly = look.y(), lz = look.z();
        Matrix4f m = event.getPoseStack().last().pose();
        Matrix3f nm = event.getPoseStack().last().normal();
        var buffers = mc.renderBuffers().bufferSource();

        // Day/night shader-calibrated exposure balance: keeps bloom crisp at night and high-contrast in daylight!
        long tod = mc.level.getDayTime() % 24000L;
        boolean night = tod >= 12800L && tod <= 23200L;
        float glowGain = night ? 0.84F : 1.08F;

        // Pass 1: Framing FBM blast smoke plumes (with behind-camera frustum culling!)
        if (!PLUMES.isEmpty()) {
            RenderType rt = RenderType.entityTranslucent(ensureBlastCloudTex());
            VertexConsumer cv = buffers.getBuffer(rt);
            boolean drew = false;
            for (int i = 0, sz = PLUMES.size(); i < sz; i++) {
                SmokePlume p = PLUMES.get(i);
                double life = Mth.clamp((p.age + pt) / p.maxAge, 0.0, 1.0);
                float r = Mth.lerp((float) life, p.startRadius, p.endRadius);
                double rx = p.x + p.vx * pt - cam.x;
                double ry = p.y + p.vy * pt - cam.y;
                double rz = p.z + p.vz * pt - cam.z;
                if (rx * lx + ry * ly + rz * lz < -r * 1.25) continue;
                double distSqr = rx * rx + ry * ry + rz * rz;
                if (distSqr < 1.44 || distSqr > 96.0 * 96.0) continue;
                float env = (float) Math.sin(Math.pow(life, 0.65) * Math.PI);
                int a = Math.max(0, Math.min(200, (int) (p.maxAlpha * env * (night ? 0.72F : 1.0F) * 255.0F)));
                if (a <= 4) continue;
                emitBillboard(cv, m, nm, new Vec3(rx, ry, rz), r, p.spin + p.spinRate * pt,
                        (p.rgb >> 16) & 0xFF, (p.rgb >> 8) & 0xFF, p.rgb & 0xFF, a);
                drew = true;
            }
            if (drew) buffers.endBatch(rt);
        }

        // Pass 2: Translucent outer saturated shockwave rings (with behind-camera & 96m distance culling!)
        if (!BURSTS.isEmpty()) {
            VertexConsumer solid = buffers.getBuffer(Types.SOLID_GLOW);
            boolean drewSolid = false;
            for (int i = 0, sz = BURSTS.size(); i < sz; i++) {
                Burst b = BURSTS.get(i);
                double rx = b.pos.x - cam.x, ry = b.pos.y - cam.y, rz = b.pos.z - cam.z;
                double cullR = b.radius * (b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR ? 3.8 : 1.5);
                if (rx * lx + ry * ly + rz * lz < -cullR) continue;
                if (rx * rx + ry * ry + rz * rz > 96.0 * 96.0) continue;
                double t = Mth.clamp((b.age + pt) / b.maxAge, 0.0, 1.0);
                Vec3 rel = new Vec3(rx, ry, rz);
                float easeOut = (float) (1.0 - Math.pow(1.0 - t, 3.0));
                float fade = (float) Math.pow(1.0 - t, 1.30);
                int outA = Math.max(0, Math.min(215, (int) (170.0F * fade * glowGain)));
                if (outA <= 4) continue;

                double ringR = b.radius * (0.28 + 0.96 * easeOut);
                double ringW = Math.max(0.07, b.radius * 0.13 * (1.0 - 0.55 * t));
                emitHorizontalRing(solid, m, rel.add(0, 0.08, 0), ringR, ringW, 32, b.palette.outerRgb, outA);
                if (b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR) {
                    emitVerticalPillar(solid, m, rel, b.radius * 0.38 * (1.0 - 0.30 * t), b.radius * 3.8 * (0.38 + 0.62 * easeOut), b.palette.outerRgb, (int) (outA * 0.58F));
                } else if (b.style == ReiatsuVfxPalette.Style.SHOCKWAVE_BLAST || b.style == ReiatsuVfxPalette.Style.CRIMSON_BURST) {
                    emitEnergySphere(solid, m, rel, b.radius * (0.30 + 0.72 * easeOut), b.palette.outerRgb, (int) (outA * 0.22F));
                }
                drewSolid = true;
            }
            if (drewSolid) buffers.endBatch(Types.SOLID_GLOW);
        }

        // Pass 3: Next-Gen Emissive "LED-Neon" Multi-Layer Core (with behind-camera & 96m distance culling!)
        VertexConsumer add = buffers.getBuffer(Types.ENERGY);
        boolean drewAdd = false;
        for (int i = 0, sz = BURSTS.size(); i < sz; i++) {
            Burst b = BURSTS.get(i);
            double brx = b.pos.x - cam.x, bry = b.pos.y - cam.y, brz = b.pos.z - cam.z;
            double cullR = b.radius * (b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR ? 4.2 : 1.6);
            if (brx * lx + bry * ly + brz * lz < -cullR) continue;
            if (brx * brx + bry * bry + brz * brz > 96.0 * 96.0) continue;
            double t = Mth.clamp((b.age + pt) / b.maxAge, 0.0, 1.0);
            Vec3 rel = new Vec3(brx, bry, brz);
            float easeOut = (float) (1.0 - Math.pow(1.0 - t, 2.5));
            float coreFade = (float) Math.pow(1.0 - t, 1.55);
            int coreA = Math.max(0, Math.min(250, (int) (240.0F * coreFade * glowGain)));
            int midA = Math.max(0, Math.min(230, (int) (208.0F * (1.0 - t) * glowGain)));
            if (midA <= 4) continue;

            // Razor-sharp 2-layer LED ground shockwave (saturated neon glow + incandescent white-hot inner LED stripe)
            double innerRingR = b.radius * (0.24 + 0.90 * easeOut);
            emitHorizontalRing(add, m, rel.add(0, 0.13, 0), innerRingR, Math.max(0.06, b.radius * 0.085 * (1.0 - 0.48 * t)), 32, b.palette.midRgb, midA);
            emitHorizontalRing(add, m, rel.add(0, 0.15, 0), innerRingR, Math.max(0.025, b.radius * 0.032 * (1.0 - 0.48 * t)), 32, b.palette.coreRgb, coreA);

            if (b.style == ReiatsuVfxPalette.Style.PARRY_SPARK) {
                // Blinding razor-sharp 8-point LED parry cross + tilted metallic shock-ring + radial shards
                emitStarFlare(add, m, rel, b.radius * (0.55 + 1.05 * easeOut), b.seedAngle + (float) t * 0.55F, b.palette.coreRgb, coreA);
                emitStarFlare(add, m, rel, b.radius * (0.38 + 0.72 * easeOut), b.seedAngle + 0.785F, b.palette.midRgb, midA);
                emitTiltedLedRing(add, m, rel, b.radius * (0.25 + 0.75 * easeOut), 0.09, 0.65F, 0.45F, b.seedAngle + (float) t * 2.2F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitLightShardCrown(add, m, rel, b.radius * (0.45 + 0.95 * easeOut), 10, b.seedAngle, b.palette.coreRgb, b.palette.midRgb, coreA);
            } else if (b.style == ReiatsuVfxPalette.Style.MELEE_IMPACT) {
                // Crisp angled glowing anime slash crescent + pinpoint LED star flash
                emitCrescentSlashArc(add, m, rel, b.radius * (0.55 + 0.60 * easeOut), b.seedAngle, 0.48F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitStarFlare(add, m, rel, b.radius * (0.35 + 0.65 * easeOut), b.seedAngle + 0.4F, b.palette.coreRgb, coreA);
            } else if (b.style == ReiatsuVfxPalette.Style.REISHI_PILLAR) {
                // Towering LED celestial light column + 3 counter-rotating double-helix neon filaments + 4 ascending LED rings!
                double pHeight = b.radius * 4.2 * (0.42 + 0.58 * easeOut);
                emitVerticalPillar(add, m, rel, b.radius * 0.28 * (1.0 - 0.35 * t), pHeight, b.palette.midRgb, midA);
                emitVerticalPillar(add, m, rel, b.radius * 0.13 * (1.0 - 0.45 * t), pHeight * 1.05, b.palette.coreRgb, coreA);
                for (int strand = 0; strand < 3; strand++) {
                    double phase = b.seedAngle + strand * (Math.PI * 2.0 / 3.0) + t * 5.2;
                    emitHelixLedArc(add, m, rel, b.radius * (0.38 + 0.22 * easeOut), pHeight * 0.94, phase, 2.2,
                            0.11, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                }
                for (int ringIdx = 0; ringIdx < 4; ringIdx++) {
                    double ry = b.radius * (0.28 + ringIdx * 0.68 + easeOut * 1.25);
                    double rr = b.radius * (0.64 - ringIdx * 0.07 + 0.14 * easeOut);
                    emitHorizontalRing(add, m, rel.add(0, ry, 0), rr, 0.095, 28, b.palette.midRgb, (int) (midA * (1.0F - ringIdx * 0.18F)));
                    emitHorizontalRing(add, m, rel.add(0, ry + 0.02, 0), rr, 0.036, 28, b.palette.coreRgb, (int) (coreA * (1.0F - ringIdx * 0.18F)));
                }
                emitStarFlare(add, m, rel.add(0, b.radius * 0.45, 0), b.radius * (0.75 + 0.95 * easeOut), b.seedAngle, b.palette.coreRgb, coreA);
                emitLightShardCrown(add, m, rel.add(0, 0.4, 0), b.radius * (0.65 + 1.10 * easeOut), 12, b.seedAngle, b.palette.coreRgb, b.palette.midRgb, coreA);
            } else if (b.style == ReiatsuVfxPalette.Style.CRIMSON_BURST) {
                // Benihime / Sternritter / Hollow Cero: 3 crisscrossing glowing anime slash-crescents + 2 tilted LED gyro-rings + starburst!
                Vec3 center = rel.add(0, b.radius * 0.34, 0);
                for (int slash = 0; slash < 3; slash++) {
                    float yaw = b.seedAngle + slash * 2.094F + (float) t * 1.4F;
                    float tilt = (slash == 0 ? 0.55F : (slash == 1 ? -0.72F : 0.28F));
                    emitCrescentSlashArc(add, m, center, b.radius * (0.48 + 0.72 * easeOut), yaw, tilt, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                }
                emitTiltedLedRing(add, m, center, b.radius * (0.34 + 0.68 * easeOut), 0.11, 0.78F, -0.35F, b.seedAngle + (float) t * 1.8F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitTiltedLedRing(add, m, center, b.radius * (0.28 + 0.60 * easeOut), 0.09, -0.62F, 0.55F, b.seedAngle - (float) t * 2.1F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitStarFlare(add, m, center, b.radius * (0.68 + 0.92 * easeOut), b.seedAngle, b.palette.coreRgb, coreA);
                emitLightShardCrown(add, m, center, b.radius * (0.60 + 1.05 * easeOut), 12, b.seedAngle + 0.3F, b.palette.coreRgb, b.palette.midRgb, coreA);
            } else {
                // SHOCKWAVE_BLAST (Ryūjin Solar / Frost / Gold): 3 intersecting rotating 3D LED gyro-rings + helical plasma arcs + 14 radiant LED light-rays!
                Vec3 center = rel.add(0, b.radius * 0.32, 0);
                emitTiltedLedRing(add, m, center, b.radius * (0.32 + 0.74 * easeOut), 0.13, 0.68F, 0.25F, b.seedAngle + (float) t * 2.0F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitTiltedLedRing(add, m, center, b.radius * (0.28 + 0.66 * easeOut), 0.11, -0.74F, 0.42F, b.seedAngle - (float) t * 1.7F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitTiltedLedRing(add, m, center, b.radius * (0.22 + 0.54 * easeOut), 0.09, 0.22F, -0.88F, b.seedAngle + (float) t * 2.6F, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitHelixLedArc(add, m, rel, b.radius * (0.34 + 0.42 * easeOut), b.radius * (1.2 + 0.9 * easeOut), b.seedAngle + t * 4.0, 1.5, 0.11, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitHelixLedArc(add, m, rel, b.radius * (0.34 + 0.42 * easeOut), b.radius * (1.2 + 0.9 * easeOut), b.seedAngle + Math.PI + t * 4.0, 1.5, 0.11, b.palette.midRgb, b.palette.coreRgb, midA, coreA);
                emitStarFlare(add, m, center, b.radius * (0.72 + 1.05 * easeOut), b.seedAngle, b.palette.coreRgb, coreA);
                emitStarFlare(add, m, center, b.radius * (0.50 + 0.78 * easeOut), b.seedAngle + 0.785F, b.palette.midRgb, midA);
                emitLightShardCrown(add, m, center, b.radius * (0.65 + 1.18 * easeOut), 14, b.seedAngle, b.palette.coreRgb, b.palette.midRgb, coreA);
            }
            drewAdd = true;
        }

        for (Spark s : SPARKS) {
            double life = Mth.clamp((s.age + pt) / s.maxAge, 0.0, 1.0);
            int a = Math.max(0, Math.min(235, (int) (220.0 * (1.0 - life) * glowGain)));
            if (a <= 4) continue;
            Vec3 head = new Vec3(s.x + s.vx * pt, s.y + s.vy * pt, s.z + s.vz * pt).subtract(cam);
            Vec3 vel = new Vec3(s.vx, s.vy, s.vz);
            double vLen = vel.length();
            if (vLen < 1.0e-4) continue;
            Vec3 tail = head.subtract(vel.scale(s.length / vLen));
            Vec3 side = vel.cross(head.normalize());
            double sl = side.length();
            if (sl < 1.0e-4) continue;
            side = side.scale(s.width / sl);
            emitQuad(add, m, head.add(side), head.subtract(side), tail.subtract(side), tail.add(side), s.rgb, a);
            drewAdd = true;
        }
        if (drewAdd) buffers.endBatch(Types.ENERGY);
    }

    private static void emitHorizontalRing(VertexConsumer vc, Matrix4f m, Vec3 c, double r, double width, int segs, int rgb, int a) {
        double inner = Math.max(0.02, r - width * 0.5);
        double outer = r + width * 0.5;
        for (int i = 0; i < segs; i++) {
            double a0 = (i / (double) segs) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            emitQuad(vc, m,
                    c.add(c0 * inner, 0, s0 * inner),
                    c.add(c0 * outer, 0, s0 * outer),
                    c.add(c1 * outer, 0, s1 * outer),
                    c.add(c1 * inner, 0, s1 * inner),
                    rgb, a);
        }
    }

    private static void emitEnergySphere(VertexConsumer vc, Matrix4f m, Vec3 c, double r, int rgb, int a) {
        int stacks = 10, slices = 18;
        int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        for (int st = 0; st < stacks; st++) {
            double p0 = Math.PI * 0.5 * st / stacks;
            double p1 = Math.PI * 0.5 * (st + 1) / stacks;
            double y0 = Math.sin(p0) * r, r0 = Math.cos(p0) * r;
            double y1 = Math.sin(p1) * r, r1 = Math.cos(p1) * r;
            // Smooth feathered rim fade from base to crown so the dome never looks like a hard low-poly shell
            int a0 = Math.max(0, (int) (a * (1.0 - 0.55 * (st / (double) stacks))));
            int a1 = Math.max(0, (int) (a * (1.0 - 0.55 * ((st + 1) / (double) stacks))));
            for (int sl = 0; sl < slices; sl++) {
                double th0 = Math.PI * 2.0 * sl / slices;
                double th1 = Math.PI * 2.0 * (sl + 1) / slices;
                Vec3 v0 = c.add(Math.cos(th0) * r0, y0, Math.sin(th0) * r0);
                Vec3 v1 = c.add(Math.cos(th1) * r0, y0, Math.sin(th1) * r0);
                Vec3 v2 = c.add(Math.cos(th1) * r1, y1, Math.sin(th1) * r1);
                Vec3 v3 = c.add(Math.cos(th0) * r1, y1, Math.sin(th0) * r1);
                vc.vertex(m, (float) v0.x, (float) v0.y, (float) v0.z).color(cr, cg, cb, a0).endVertex();
                vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(cr, cg, cb, a0).endVertex();
                vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(cr, cg, cb, a1).endVertex();
                vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(cr, cg, cb, a1).endVertex();
            }
        }
    }

    private static void emitVerticalPillar(VertexConsumer vc, Matrix4f m, Vec3 c, double r, double height, int rgb, int a) {
        int sides = 16;
        int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        int topA = Math.max(0, a / 3);
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2.0 * i / sides;
            double a1 = Math.PI * 2.0 * (i + 1) / sides;
            Vec3 b0 = c.add(Math.cos(a0) * r, 0, Math.sin(a0) * r);
            Vec3 b1 = c.add(Math.cos(a1) * r, 0, Math.sin(a1) * r);
            Vec3 t1 = b1.add(0, height, 0);
            Vec3 t0 = b0.add(0, height, 0);
            vc.vertex(m, (float) b0.x, (float) b0.y, (float) b0.z).color(cr, cg, cb, a).endVertex();
            vc.vertex(m, (float) b1.x, (float) b1.y, (float) b1.z).color(cr, cg, cb, a).endVertex();
            vc.vertex(m, (float) t1.x, (float) t1.y, (float) t1.z).color(cr, cg, cb, topA).endVertex();
            vc.vertex(m, (float) t0.x, (float) t0.y, (float) t0.z).color(cr, cg, cb, topA).endVertex();
        }
    }

    /**
     * Emits a razor-sharp tapered 4-point anime star flare (diamond center fading smoothly to alpha=0 needle tips)
     * — completely eliminates blunt rectangular bars!
     */
    private static void emitStarFlare(VertexConsumer vc, Matrix4f m, Vec3 c, double halfLen, float angle, int rgb, int a) {
        double dist = c.length();
        if (dist < 0.2) return;
        Vec3 toCam = c.scale(-1.0 / dist);
        Vec3 upRef = Math.abs(toCam.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right0 = upRef.cross(toCam).normalize();
        Vec3 up0 = toCam.cross(right0).normalize();
        double hw = Math.max(0.04, halfLen * 0.13);
        int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        for (int arm = 0; arm < 2; arm++) {
            float ang = angle + arm * 1.5707963F;
            Vec3 axis = right0.scale(Mth.cos(ang)).add(up0.scale(Mth.sin(ang)));
            Vec3 perp = up0.scale(Mth.cos(ang)).subtract(right0.scale(Mth.sin(ang)));
            Vec3 tipNeg = c.subtract(axis.scale(halfLen));
            Vec3 tipPos = c.add(axis.scale(halfLen));
            Vec3 midL = c.add(perp.scale(hw));
            Vec3 midR = c.subtract(perp.scale(hw));
            // Tapered needle diamond: bright core at (midL, midR), razor-sharp transparent tips at (tipNeg, tipPos)
            vc.vertex(m, (float) tipNeg.x, (float) tipNeg.y, (float) tipNeg.z).color(cr, cg, cb, 0).endVertex();
            vc.vertex(m, (float) midL.x, (float) midL.y, (float) midL.z).color(cr, cg, cb, a).endVertex();
            vc.vertex(m, (float) tipPos.x, (float) tipPos.y, (float) tipPos.z).color(cr, cg, cb, 0).endVertex();
            vc.vertex(m, (float) midR.x, (float) midR.y, (float) midR.z).color(cr, cg, cb, a).endVertex();
        }
    }

    private static void emitBillboard(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 rel, float radius,
                                      float spin, int r, int g, int b, int a) {
        double dist = rel.length();
        if (dist < 0.2) return;
        Vec3 toCam = rel.scale(-1.0 / dist);
        Vec3 upRef = Math.abs(toCam.y) < 0.94 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right0 = upRef.cross(toCam).normalize();
        Vec3 up0 = toCam.cross(right0).normalize();
        float cs = Mth.cos(spin), sn = Mth.sin(spin);
        Vec3 right = right0.scale(cs).add(up0.scale(sn)).scale(radius);
        Vec3 up = up0.scale(cs).subtract(right0.scale(sn)).scale(radius);
        Vec3 v0 = rel.subtract(right).subtract(up);
        Vec3 v1 = rel.add(right).subtract(up);
        Vec3 v2 = rel.add(right).add(up);
        Vec3 v3 = rel.subtract(right).add(up);
        int light = LightTexture.FULL_BRIGHT;
        vc.vertex(m, (float) v0.x, (float) v0.y, (float) v0.z).color(r, g, b, a).uv(0F, 1F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
        vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).uv(1F, 1F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
        vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).uv(1F, 0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
        vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).uv(0F, 0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nm, 0F, 1F, 0F).endVertex();
    }

    /** Emits a 2-layer tilted 3D LED-neon orbital ring (saturated outer halo + razor-thin blazing core stripe). */
    private static void emitTiltedLedRing(VertexConsumer vc, Matrix4f m, Vec3 c, double r, double width,
                                          float pitch, float roll, float yaw, int midRgb, int coreRgb, int midA, int coreA) {
        int segs = 28;
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        double cr = Math.cos(roll), sr = Math.sin(roll);
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        Vec3 axU = rotateEuler(1, 0, 0, cp, sp, cr, sr, cy, sy);
        Vec3 axV = rotateEuler(0, 0, 1, cp, sp, cr, sr, cy, sy);
        double[] widths = {width, width * 0.36};
        int[] rgbs = {midRgb, coreRgb};
        int[] alphas = {midA, coreA};
        for (int pass = 0; pass < 2; pass++) {
            double hw = widths[pass] * 0.5;
            double in = Math.max(0.02, r - hw), out = r + hw;
            int a = alphas[pass];
            if (a <= 3) continue;
            for (int i = 0; i < segs; i++) {
                double a0 = (i / (double) segs) * Math.PI * 2.0;
                double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;
                Vec3 d0 = axU.scale(Math.cos(a0)).add(axV.scale(Math.sin(a0)));
                Vec3 d1 = axU.scale(Math.cos(a1)).add(axV.scale(Math.sin(a1)));
                emitQuad(vc, m, c.add(d0.scale(in)), c.add(d0.scale(out)), c.add(d1.scale(out)), c.add(d1.scale(in)), rgbs[pass], a);
            }
        }
    }

    /** Emits a spiraling 2-layer LED plasma/Reishi energy filament coiling upward around a pillar or explosion. */
    private static void emitHelixLedArc(VertexConsumer vc, Matrix4f m, Vec3 base, double radius, double height,
                                        double phase, double turns, double width, int midRgb, int coreRgb, int midA, int coreA) {
        int segs = 22;
        Vec3 prev = null;
        for (int i = 0; i <= segs; i++) {
            double f = i / (double) segs;
            double ang = phase + f * Math.PI * 2.0 * turns;
            double rad = radius * (1.0 - 0.25 * f);
            Vec3 pt = base.add(Math.cos(ang) * rad, f * height, Math.sin(ang) * rad);
            if (prev != null) {
                float env = (float) Math.sin(f * Math.PI);
                Vec3 dir = pt.subtract(prev);
                double len = dir.length();
                if (len > 1.0e-4) {
                    Vec3 side = dir.cross(pt.normalize());
                    double sl = side.length();
                    if (sl > 1.0e-4) {
                        Vec3 sMid = side.scale((width * (0.45 + 0.55 * env)) / sl);
                        Vec3 sCore = side.scale((width * 0.34 * (0.45 + 0.55 * env)) / sl);
                        emitQuad(vc, m, prev.add(sMid), prev.subtract(sMid), pt.subtract(sMid), pt.add(sMid), midRgb, (int) (midA * env));
                        emitQuad(vc, m, prev.add(sCore), prev.subtract(sCore), pt.subtract(sCore), pt.add(sCore), coreRgb, (int) (coreA * env));
                    }
                }
            }
            prev = pt;
        }
    }

    /** Emits a razor-sharp anime crescent blade-wave ribbon with blazing white-hot LED leading edge. */
    private static void emitCrescentSlashArc(VertexConsumer vc, Matrix4f m, Vec3 c, double radius,
                                             float yaw, float tilt, int midRgb, int coreRgb, int midA, int coreA) {
        int segs = 16;
        double arcSpan = Math.PI * 1.15;
        double cp = Math.cos(tilt), sp = Math.sin(tilt);
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        Vec3 axU = rotateEuler(1, 0, 0, cp, sp, 1, 0, cy, sy);
        Vec3 axV = rotateEuler(0, 0, 1, cp, sp, 1, 0, cy, sy);
        for (int i = 0; i < segs; i++) {
            double f0 = i / (double) segs, f1 = (i + 1) / (double) segs;
            double a0 = (f0 - 0.5) * arcSpan, a1 = (f1 - 0.5) * arcSpan;
            double taper0 = Math.sin(f0 * Math.PI), taper1 = Math.sin(f1 * Math.PI);
            double w0 = radius * 0.24 * taper0, w1 = radius * 0.24 * taper1;
            Vec3 d0 = axU.scale(Math.cos(a0)).add(axV.scale(Math.sin(a0)));
            Vec3 d1 = axU.scale(Math.cos(a1)).add(axV.scale(Math.sin(a1)));
            // Outer saturated crimson/energy crescent blade
            emitQuad(vc, m, c.add(d0.scale(radius - w0)), c.add(d0.scale(radius)), c.add(d1.scale(radius)), c.add(d1.scale(radius - w1)), midRgb, (int) (midA * Math.max(taper0, taper1)));
            // Razor-thin LED incandescent leading edge
            double cw0 = w0 * 0.30, cw1 = w1 * 0.30;
            emitQuad(vc, m, c.add(d0.scale(radius - cw0)), c.add(d0.scale(radius + 0.02)), c.add(d1.scale(radius + 0.02)), c.add(d1.scale(radius - cw1)), coreRgb, (int) (coreA * Math.max(taper0, taper1)));
        }
    }

    /** Emits a 3D crown of needle-thin radial incandescent LED light-rays bursting outward from an explosion core. */
    private static void emitLightShardCrown(VertexConsumer vc, Matrix4f m, Vec3 c, double length, int count,
                                            float seed, int coreRgb, int midRgb, int alpha) {
        if (alpha <= 4) return;
        int cr = (coreRgb >> 16) & 0xFF, cg = (coreRgb >> 8) & 0xFF, cb = coreRgb & 0xFF;
        int mr = (midRgb >> 16) & 0xFF, mg = (midRgb >> 8) & 0xFF, mb = midRgb & 0xFF;
        for (int i = 0; i < count; i++) {
            double theta = seed + i * (Math.PI * 2.0 / count) + Math.sin(i * 3.1) * 0.18;
            double elev = 0.12 + 0.92 * ((i % 4) / 3.0);
            double len = length * (0.68 + 0.42 * ((i * 7) % 5) / 4.0);
            Vec3 dir = new Vec3(Math.cos(theta) * Math.cos(elev), Math.sin(elev), Math.sin(theta) * Math.cos(elev));
            Vec3 tip = c.add(dir.scale(len));
            Vec3 side = dir.cross(c.normalize());
            double sl = side.length();
            if (sl < 1.0e-4) continue;
            double hw = Math.max(0.035, len * 0.032);
            Vec3 sVec = side.scale(hw / sl);
            Vec3 bL = c.add(sVec), bR = c.subtract(sVec);
            // Tapered needle ray: blazing white-hot LED base fading smoothly to saturated neon alpha=0 tip!
            vc.vertex(m, (float) bL.x, (float) bL.y, (float) bL.z).color(cr, cg, cb, alpha).endVertex();
            vc.vertex(m, (float) bR.x, (float) bR.y, (float) bR.z).color(cr, cg, cb, alpha).endVertex();
            vc.vertex(m, (float) tip.x, (float) tip.y, (float) tip.z).color(mr, mg, mb, 0).endVertex();
            vc.vertex(m, (float) tip.x, (float) tip.y, (float) tip.z).color(mr, mg, mb, 0).endVertex();
        }
    }

    private static Vec3 rotateEuler(double x, double y, double z,
                                    double cp, double sp, double cr, double sr, double cy, double sy) {
        // Pitch (X) -> Roll (Z) -> Yaw (Y)
        double y1 = y * cp - z * sp;
        double z1 = y * sp + z * cp;
        double x2 = x * cr - y1 * sr;
        double y2 = x * sr + y1 * cr;
        double x3 = x2 * cy + z1 * sy;
        double z3 = -x2 * sy + z1 * cy;
        return new Vec3(x3, y2, z3);
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f m, Vec3 v1, Vec3 v2, Vec3 v3, Vec3 v4, int rgb, int a) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        vc.vertex(m, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
        vc.vertex(m, (float) v4.x, (float) v4.y, (float) v4.z).color(r, g, b, a).endVertex();
    }
}
