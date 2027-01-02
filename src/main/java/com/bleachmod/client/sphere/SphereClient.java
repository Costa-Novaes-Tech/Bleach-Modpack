package com.bleachmod.client.sphere;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.network.s2c.SphereStateS2C;
import com.bleachmod.common.quest.CannonSphere;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client side of the cannon orb: what the server said about each player's force, its barrier size and sounds. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class SphereClient {
    /** Updates arrive every few ticks; the force is interpolated over that span. */
    private static final float SPAN = 4F;
    static final int BURST_TICKS = 12, LAUNCH_TICKS = 20;

    /** One player's orb as last reported. */
    static final class Orb {
        float from, to, radius, lastRadius;
        long at;
        int held, required = 200, low = 50, high = 70, over, burst;
        boolean ready, wasUsing;
        Loop loop;

        float force(float partial) {
            return Mth.lerp(Mth.clamp((ticks - at + partial) / SPAN, 0F, 1F), from, to);
        }

        /** -1 weak, 0 inside the band, 1 too strong. */
        int state(float force) {
            return force < low ? -1 : force > high ? 1 : 0;
        }

        float radius(float partial) {
            return Mth.lerp(partial, lastRadius, radius);
        }
    }

    static final Map<Integer, Orb> ORBS = new HashMap<>();
    static long ticks;
    static int launch;
    private static Object level;

    private SphereClient() {}

    public static void accept(SphereStateS2C msg) {
        if ((msg.flags() & SphereStateS2C.LAUNCH) != 0) {
            ORBS.remove(msg.entityId());
            launch = LAUNCH_TICKS;
            return;
        }
        Orb orb = ORBS.computeIfAbsent(msg.entityId(), ignored -> new Orb());
        boolean ready = (msg.flags() & SphereStateS2C.READY) != 0;
        if (ready && !orb.ready && msg.required() > 0 && orb.to > 0) play(msg.entityId(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1F, 1F);
        orb.from = orb.force(0);
        orb.to = msg.force();
        orb.at = ticks;
        orb.held = msg.held();
        orb.required = msg.required();
        orb.low = msg.low();
        orb.high = msg.high();
        orb.ready = ready;
        if ((msg.flags() & SphereStateS2C.BURST) != 0) orb.burst = BURST_TICKS;
        if (msg.force() <= 0) orb.from = 0;
    }

    /** Barrier radius in blocks for a force in percent. */
    static float radiusFor(Orb orb, float force) {
        if (force <= 0) return 0F;
        if (force < orb.low) return .75F + .4F * force / orb.low;
        if (force <= orb.high) return 1.2F + .3F * (force - orb.low) / Math.max(1, orb.high - orb.low);
        return 1.9F + 1.6F * (force - orb.high) / Math.max(1, 100 - orb.high);
    }

    static float centerHeight(float radius) {
        return Math.max(1.05F, Math.min(radius - .1F, 1.3F));
    }

    static boolean using(LivingEntity entity) {
        return entity.isUsingItem() && CannonSphere.isSphere(entity.getUseItem());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            ORBS.clear();
            launch = 0;
        }
        if (mc.level == null || mc.isPaused()) return;
        ticks++;
        if (launch > 0) launch--;
        // The local player shows the indicator from the first tick of use, before the server answers.
        if (mc.player != null && using(mc.player)) ORBS.computeIfAbsent(mc.player.getId(), ignored -> new Orb());
        for (Iterator<Map.Entry<Integer, Orb>> it = ORBS.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Orb orb = entry.getValue();
            if (!(mc.level.getEntity(entry.getKey()) instanceof Player player) || !player.isAlive()) {
                it.remove();
                continue;
            }
            if (orb.to > 0 && ticks - orb.at > 20) orb.from = orb.to = 0;
            tickOrb(mc, player, orb);
            if (orb.to <= 0 && orb.radius <= 0 && orb.burst <= 0 && !using(player)) it.remove();
        }
    }

    private static void tickOrb(Minecraft mc, Player player, Orb orb) {
        float force = orb.force(1F);
        float target = radiusFor(orb, force);
        orb.lastRadius = orb.radius;
        // Between two states the size jumps over four ticks; one tick with reduced motion.
        orb.radius = target == 0 || VisualComfort.reducedMotion() ? target : orb.radius + (target - orb.radius) * .55F;
        if (orb.lastRadius == 0) orb.lastRadius = orb.radius;
        int state = force <= 0 ? -1 : orb.state(force);
        orb.over = force > 0 && state > 0 ? Math.min(6, orb.over + 1) : 0;
        if (orb.burst > 0) orb.burst--;
        boolean using = using(player);
        if (orb.wasUsing && !using && force > 0) play(player.getId(), SoundEvents.BEACON_DEACTIVATE, .4F, 1.4F);
        orb.wasUsing = using;
        if (orb.to > 0 && (orb.loop == null || orb.loop.isStopped())) {
            play(player.getId(), SoundEvents.BEACON_ACTIVATE, .35F, 1.2F);
            orb.loop = new Loop(player, orb);
            mc.getSoundManager().play(orb.loop);
        }
        if (state > 0 && force > 0 && ticks % 10 == 0) play(player.getId(), SoundEvents.GLASS_HIT, .6F, 1.6F);
    }

    private static void play(int entityId, SoundEvent sound, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        var entity = mc.level == null ? null : mc.level.getEntity(entityId);
        if (entity != null) mc.level.playLocalSound(entity.getX(), entity.getY() + 1, entity.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    /** The hum of the barrier, higher with the force. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final Player player;
        private final Orb orb;

        Loop(Player player, Orb orb) {
            super(SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.player = player;
            this.orb = orb;
            looping = true;
            volume = .5F;
            follow();
        }

        private void follow() {
            x = player.getX();
            y = player.getY() + 1;
            z = player.getZ();
            pitch = .7F + .9F * orb.force(1F) / 100F;
        }

        @Override
        public void tick() {
            if (player.isRemoved() || orb.to <= 0 || ORBS.get(player.getId()) != orb) stop();
            else follow();
        }
    }

    // ---- the item ----

    private static final class Pose {
        /** Both arms 52 degrees forward and 9 degrees inward, the orb between the hands. */
        static final HumanoidModel.ArmPose HOLD = HumanoidModel.ArmPose.create("BLEACHMOD_REISHUKAKU", true, (model, entity, arm) -> {
            model.rightArm.xRot = model.leftArm.xRot = (float) Math.toRadians(-52);
            model.rightArm.yRot = (float) Math.toRadians(-9);
            model.leftArm.yRot = (float) Math.toRadians(9);
            model.rightArm.zRot = model.leftArm.zRot = 0;
        });
    }

    public static IClientItemExtensions itemExtensions() {
        // Made now, at item creation: a pose added after the model's first switch over arm poses crashes it.
        var hold = Pose.HOLD;
        return new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new SphereItemRenderer();
                return renderer;
            }

            @Override public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return using(entity) && entity.getUsedItemHand() == hand ? hold : null;
            }
        };
    }
}
