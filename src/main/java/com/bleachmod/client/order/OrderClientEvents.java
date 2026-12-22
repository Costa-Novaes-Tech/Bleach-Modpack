package com.bleachmod.client.order;

import com.bleachmod.Reference;
import com.bleachmod.client.cinematic.BenihimeEntranceClient;
import com.bleachmod.client.cinematic.CinematicDirector;
import com.bleachmod.client.cinematic.RukiaBossCamera;
import com.bleachmod.client.cinematic.RyujinBankaiEntranceClient;
import com.bleachmod.client.cinematic.SenbonzakuraCinematicClient;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.order.OrderData;
import com.bleachmod.common.order.OrderInstance;
import com.bleachmod.common.order.OrderState;
import com.bleachmod.common.order.OrderType;
import com.bleachmod.init.ModParticles;
import com.bleachmod.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Client driver of the order HUD: alert queue, beep, TRACK_ORDER key, tracked signal and arrival particles. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class OrderClientEvents {
    private static final OrderAlertQueue QUEUE = new OrderAlertQueue();
    private static final double PARTICLE_RANGE = 96;
    private static long ticks;
    private static double pulsePhase;
    private static double trendDistance = -1;
    private static UUID trendOrder;
    private static boolean fleeing;

    static {
        ClientOrderState.ALERTS = alert -> QUEUE.add(alert.kind(), alert.orderId(), alert.type(), ticks);
    }

    private OrderClientEvents() {}

    /** The order shown by the compass, with where its signal currently points. */
    public record Tracked(OrderInstance order, Vec3 target, boolean sameDimension, double distance,
                          boolean weak, boolean fleeing, float pulse) {
        /** Degrees to the target relative to where the player looks; positive is to the right. */
        public double bearing(float yaw) {
            var player = Minecraft.getInstance().player;
            return net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(
                    Math.atan2(-(target.x - player.getX()), target.z - player.getZ())) - yaw);
        }

        public double fanHalfAngle() { return weak || distance <= OrderSignal.POINT_RANGE ? OrderSignal.fanHalfAngle(distance) : 0; }
    }

    public static OrderAlertQueue queue() { return QUEUE; }

    public static boolean open(OrderInstance order) {
        return order.state == OrderState.OFFERED || order.state == OrderState.ACTIVE;
    }

    public static int openCount() {
        int count = 0;
        for (OrderInstance order : ClientOrderState.get().orders) if (open(order)) count++;
        return count;
    }

    @Nullable
    public static OrderInstance trackedOrder() {
        OrderData data = ClientOrderState.get();
        OrderInstance order = data.trackedOrder == null ? null : data.find(data.trackedOrder);
        return order != null && open(order) ? order : null;
    }

    /** The order's rendered, living actors. */
    public static List<Entity> actors(OrderInstance order) {
        List<Entity> found = new ArrayList<>();
        var level = Minecraft.getInstance().level;
        if (level == null || order.actors.isEmpty()) return found;
        for (Entity entity : level.entitiesForRendering())
            if (order.actors.contains(entity.getUUID()) && (!(entity instanceof LivingEntity living) || living.isAlive()))
                found.add(entity);
        return found;
    }

    @Nullable
    public static Tracked tracked() {
        var mc = Minecraft.getInstance();
        OrderInstance order = trackedOrder();
        if (order == null || mc.player == null || mc.level == null) return null;
        boolean same = order.dimension.equals(mc.level.dimension().location());
        Vec3 target = Vec3.atCenterOf(order.center);
        boolean weak = true;
        if (order.arrived && same) {
            double best = Double.MAX_VALUE;
            for (Entity actor : actors(order)) {
                double d = actor.distanceToSqr(mc.player);
                if (d < best) {
                    best = d;
                    target = actor.position();
                    weak = false;
                }
            }
        }
        double distance = Math.hypot(target.x - mc.player.getX(), target.z - mc.player.getZ());
        double wave = Math.sin(pulsePhase * Math.PI * 2);
        return new Tracked(order, target, same, distance, weak, fleeing && !weak, (float) (0.5 + 0.5 * wave));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        ticks++;
        boolean combat = PlayerCapability.get(mc.player)
                .map(d -> d.getStatus().isHudInCombat()).orElse(false);
        boolean busy = mc.screen != null || cinematic();
        OrderData data = ClientOrderState.get();
        boolean beep = QUEUE.tick(ticks, new OrderAlertQueue.Context(combat, busy, data.doNotDisturb), alert -> {
            if (!alert.needsOrder()) return 0;
            OrderInstance order = data.find(alert.orderId);
            // Once there, the offer is old news.
            if (order == null || !open(order) || alert.kind == OrderAlertS2C.Kind.OFFER && order.arrived) return OrderAlertQueue.GONE;
            return order.expiresAt;
        });
        if (beep) mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.ORDER_BEEP.get(), 1.0F, 1.0F));
        while (ModKeybinds.TRACK_ORDER.consumeClick()) if (mc.screen == null) track();
        signal(mc);
    }

    private static boolean cinematic() {
        return CinematicDirector.localActive() || RyujinBankaiEntranceClient.localEntranceActive()
                || BenihimeEntranceClient.localEntranceActive() || SenbonzakuraCinematicClient.isCameraActive()
                || RukiaBossCamera.active();
    }

    /** The order on the toast, else the most urgent offer, else the tracked one, else the most urgent active one. */
    private static void track() {
        OrderData data = ClientOrderState.get();
        OrderAlertQueue.Alert toast = QUEUE.current();
        OrderInstance pick = toast == null ? null : data.find(toast.orderId);
        if (pick != null && (!open(pick) || pick.id.equals(data.trackedOrder))) pick = null;
        if (pick == null) pick = urgent(data.pending(), data.trackedOrder);
        if (pick == null) pick = trackedOrder();
        if (pick == null) pick = urgent(data.active(), null);
        if (pick != null) NetworkHandler.sendToServer(new OrderActionC2S(OrderActionC2S.Action.TRACK, pick.id));
    }

    @Nullable
    private static OrderInstance urgent(List<OrderInstance> orders, @Nullable UUID except) {
        OrderInstance best = null;
        for (OrderInstance order : orders)
            if (!order.id.equals(except) && (best == null || order.expiresAt < best.expiresAt)) best = order;
        return best;
    }

    private static void signal(Minecraft mc) {
        Tracked tracked = tracked();
        if (tracked == null || !tracked.sameDimension()) {
            trendOrder = null;
            fleeing = false;
            return;
        }
        pulsePhase = (pulsePhase + 1.0 / OrderSignal.pulsePeriod(tracked.distance())) % 1.0;
        if (!tracked.order().id.equals(trendOrder) || tracked.weak() || tracked.order().type != OrderType.FLEEING) {
            trendOrder = tracked.order().id;
            trendDistance = tracked.distance();
            fleeing = false;
        } else if (ticks % 10 == 0) {
            double change = tracked.distance() - trendDistance;
            fleeing = change > 1.0;
            trendDistance = tracked.distance();
        }
        Vec3 center = Vec3.atBottomCenterOf(tracked.order().center);
        if (ticks % 4 == 0 && mc.player.position().distanceTo(center) <= PARTICLE_RANGE) {
            var random = mc.level.random;
            mc.level.addParticle(ModParticles.DARK_REIATSU.get(), center.x + random.nextDouble() * 3 - 1.5,
                    center.y + 0.2, center.z + random.nextDouble() * 3 - 1.5, 0, 0.06, 0);
        }
    }

    /** Placing blocks is building: the toast waits. */
    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        var mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) return;
        if (mc.player.getItemInHand(event.getHand()).getItem() instanceof BlockItem) QUEUE.blockPlaced(ticks);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        QUEUE.clear();
        ClientOrderState.clear();
        trendOrder = null;
        fleeing = false;
    }
}
