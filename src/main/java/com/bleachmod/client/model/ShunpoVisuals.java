package com.bleachmod.client.model;

import com.bleachmod.Reference;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 3-phase Shunpo client presentation: preparation crouch (0-2t), brief vanish + FOV kick (2-5t),
 * and landing brace settle (5-10t), driven by server-authoritative AppearanceSyncS2C events.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ShunpoVisuals {
    public static final int DEFAULT_DURATION_TICKS = 10;
    public static final float VANISH_START_TICK = 2.0F;
    public static final float VANISH_END_TICK = 5.0F;

    public record View(Vec3 start, Vec3 end, int forward, int left, int duration, long startTick) { }

    private static final Map<Integer, View> VIEWS = new LinkedHashMap<>();
    private static ClientLevel world;

    private ShunpoVisuals() { }

    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(Reference.id("shunpo_step"), 3800, Animation::new);
    }

    public static void clear() {
        VIEWS.clear();
        world = null;
    }

    public static void cancel(int ownerId) {
        VIEWS.remove(ownerId);
    }

    public static void accept(int ownerId, CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || tag == null) {
            return;
        }
        if (world != level) {
            clear();
            world = level;
        }
        Vec3 start = new Vec3(tag.getDouble("sx"), tag.getDouble("sy"), tag.getDouble("sz"));
        Vec3 end = new Vec3(tag.getDouble("ex"), tag.getDouble("ey"), tag.getDouble("ez"));
        int duration = Mth.clamp(tag.getInt("duration"), 6, 20);
        int forward = Integer.compare(tag.getInt("forward"), 0);
        int left = Integer.compare(tag.getInt("left"), 0);
        if (!Double.isFinite(start.lengthSqr()) || !Double.isFinite(end.lengthSqr())) {
            return;
        }
        if (VIEWS.size() >= 24 && !VIEWS.containsKey(ownerId)) {
            VIEWS.remove(VIEWS.keySet().iterator().next());
        }
        VIEWS.put(ownerId, new View(start, end, forward, left, duration, level.getGameTime()));
        spawnClientFlashTrail(level, start, end);
    }

    private static void spawnClientFlashTrail(ClientLevel level, Vec3 start, Vec3 end) {
        double dist = start.distanceTo(end);
        int steps = Math.max(4, Math.min(18, (int) Math.round(dist * 3.0D)));
        for (int i = 0; i <= steps; i++) {
            double frac = (double) i / steps;
            Vec3 pos = start.lerp(end, frac);
            level.addParticle(ParticleTypes.CLOUD, pos.x, pos.y + 0.15D, pos.z, 0.0D, 0.01D, 0.0D);
            if (i % 2 == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.x, pos.y + 0.9D, pos.z, 0.0D, 0.01D, 0.0D);
            }
        }
    }

    static float age(View view, float partial) {
        return world == null ? 999.0F : (float) (world.getGameTime() - view.startTick()) + partial;
    }

    public static View activeView(Player player, float partial) {
        if (player == null || world != player.level() || !player.isAlive()) {
            return null;
        }
        View view = VIEWS.get(player.getId());
        if (view == null) {
            return null;
        }
        float a = age(view, partial);
        if (a < 0.0F || a >= view.duration()) {
            return null;
        }
        return view;
    }

    public static boolean isVanishedAt(float age, int duration) {
        return duration > 0 && age >= VANISH_START_TICK && age < Math.min(VANISH_END_TICK, duration - 1.0F);
    }

    public static double fovBoostAt(float age, int duration) {
        if (duration <= 0 || age < 0.0F || age >= duration) {
            return 0.0D;
        }
        // Peaks during the vanish dash window (2-5t) and eases out cleanly on landing.
        if (age < VANISH_START_TICK) {
            return 2.5D * (age / VANISH_START_TICK);
        }
        if (age < VANISH_END_TICK) {
            float mid = (age - VANISH_START_TICK) / (VANISH_END_TICK - VANISH_START_TICK);
            return 2.5D + 8.5D * Math.sin(Math.PI * Math.min(1.0F, mid * 0.7F + 0.15F));
        }
        float settle = (age - VANISH_END_TICK) / Math.max(1.0F, duration - VANISH_END_TICK);
        return 7.5D * Math.max(0.0F, 1.0F - settle) * (1.0F - settle);
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player entity = event.getEntity();
        float partial = event.getPartialTick();
        View view = activeView(entity, partial);
        if (view == null) {
            return;
        }
        float a = age(view, partial);
        if (isVanishedAt(a, view.duration())) {
            event.setCanceled(true);
            return;
        }
        // During Phase 1 (preparation crouch 0..2t), keep the 3D model visually anchored at the launch origin
        // so observers see: crouch at A -> vanish + flash trail -> reappear landing at B.
        if (a < VANISH_START_TICK) {
            double px = Mth.lerp(partial, entity.xo, entity.getX());
            double py = Mth.lerp(partial, entity.yo, entity.getY());
            double pz = Mth.lerp(partial, entity.zo, entity.getZ());
            event.getPoseStack().translate(view.start().x - px, view.start().y - py, view.start().z - pz);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float partial = event.getPartialTick();
        View view = activeView(mc.player, partial);
        if (view != null && isVanishedAt(age(view, partial), view.duration())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        View view = activeView(mc.player, partial);
        if (view != null) {
            double boost = fovBoostAt(age(view, partial), view.duration());
            if (boost > 0.0D) {
                event.setFOV(event.getFOV() + boost);
            }
        }
    }

    private static Vec3f mix(Vec3f base, float x, float y, float z, float weight) {
        return new Vec3f(Mth.lerp(weight, base.getX(), x), Mth.lerp(weight, base.getY(), y), Mth.lerp(weight, base.getZ(), z));
    }

    private static final class Animation implements IAnimation {
        private final AbstractClientPlayer player;

        Animation(AbstractClientPlayer player) {
            this.player = player;
        }

        @Override
        public boolean isActive() {
            return activeView(player, 0.0F) != null;
        }

        @Override
        public void setupAnim(float partial) { }

        @Override
        public FirstPersonMode getFirstPersonMode(float partial) {
            return FirstPersonMode.VANILLA;
        }

        @Override
        public Vec3f get3DTransform(String part, TransformType type, float partial, Vec3f value) {
            View view = activeView(player, partial);
            if (view == null) {
                return value;
            }
            float a = age(view, partial);
            float dur = view.duration();
            float leanSign = view.forward() < 0 ? -1.0F : 1.0F;
            float sideLean = view.left() * 0.22F;

            // Phase 1 (0..2t): Preparation crouch & tension
            if (a < VANISH_START_TICK) {
                float w = Mth.clamp(a / VANISH_START_TICK, 0.0F, 1.0F);
                if (type == TransformType.POSITION && part.equals("body")) {
                    return mix(value, 0.0F, -2.6F, 0.0F, w);
                }
                if (type == TransformType.ROTATION) {
                    if (part.equals("torso") || part.equals("body")) return mix(value, 0.38F * leanSign, 0.0F, sideLean, w);
                    if (part.equals("head")) return mix(value, -0.32F * leanSign, 0.0F, 0.0F, w);
                    if (part.equals("rightLeg")) return mix(value, -0.58F, 0.0F, 0.05F, w);
                    if (part.equals("leftLeg")) return mix(value, 0.64F, 0.0F, -0.05F, w);
                    if (part.equals("rightArm")) return mix(value, 0.62F, 0.0F, 0.18F, w);
                    if (part.equals("leftArm")) return mix(value, 0.52F, 0.0F, -0.18F, w);
                }
                if (type == TransformType.BEND) {
                    if (part.equals("rightLeg") || part.equals("leftLeg")) return mix(value, 0.85F, 0.0F, 0.0F, w);
                    if (part.equals("rightArm") || part.equals("leftArm")) return mix(value, 0.35F, 0.0F, 0.0F, w);
                }
                return value;
            }

            // Phase 3 (5..10t): Reappearance landing brace -> smooth settle to idle
            float settleT = Mth.clamp((a - VANISH_END_TICK) / Math.max(1.0F, dur - VANISH_END_TICK), 0.0F, 1.0F);
            float w = 1.0F - settleT * settleT;
            if (type == TransformType.POSITION && part.equals("body")) {
                return mix(value, 0.0F, -1.8F, 0.0F, w);
            }
            if (type == TransformType.ROTATION) {
                if (part.equals("torso") || part.equals("body")) return mix(value, 0.44F * leanSign, 0.18F, sideLean, w);
                if (part.equals("head")) return mix(value, -0.38F * leanSign, -0.15F, 0.0F, w);
                if (part.equals("leftLeg")) return mix(value, -0.72F, 0.0F, -0.06F, w);
                if (part.equals("rightLeg")) return mix(value, 0.48F, 0.0F, 0.06F, w);
                if (part.equals("rightArm")) return mix(value, -0.42F, 0.0F, 0.22F, w);
                if (part.equals("leftArm")) return mix(value, 0.58F, 0.0F, -0.22F, w);
            }
            if (type == TransformType.BEND) {
                if (part.equals("leftLeg")) return mix(value, 0.90F, 0.0F, 0.0F, w);
                if (part.equals("rightLeg")) return mix(value, 0.35F, 0.0F, 0.0F, w);
                if (part.equals("rightArm") || part.equals("leftArm")) return mix(value, 0.30F, 0.0F, 0.0F, w);
            }
            return value;
        }
    }
}
