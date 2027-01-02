package com.bleachmod.client.order;

import com.bleachmod.common.network.s2c.OrderAlertS2C;
import com.bleachmod.common.order.OrderType;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.ToLongFunction;

/**
 * Decides when an order alert may interrupt the player. Pure logic (no client classes), driven once per client tick;
 * {@code now} is any monotonic tick counter.
 */
public final class OrderAlertQueue {
    public static final int COMBAT_DELAY = 60;
    public static final int BUILD_DELAY = 100;
    public static final int TOAST_TICKS = 120;
    public static final int SHORT_TOAST_TICKS = 60;
    /** An alert may arrive just before the order sync, so a missing order is tolerated this long. */
    public static final int SYNC_GRACE = 20;
    /** "Hollow appeared" is stale news after this. */
    public static final int APPEARED_STALE = 300;
    /** {@code expiry} result for an order that no longer exists. */
    public static final long GONE = -1L;

    public enum Mode { NONE, TOAST, ICON, PILL_PULSE }

    public static final class Alert {
        public final OrderAlertS2C.Kind kind;
        public final UUID orderId;
        public final OrderType type;
        private final long addedAt;
        private boolean beeped;

        private Alert(OrderAlertS2C.Kind kind, UUID orderId, OrderType type, long addedAt) {
            this.kind = kind;
            this.orderId = orderId;
            this.type = type;
            this.addedAt = addedAt;
        }

        /** Ending alerts stay valid after the order is gone. */
        public boolean needsOrder() {
            return kind == OrderAlertS2C.Kind.OFFER || kind == OrderAlertS2C.Kind.APPEARED || kind == OrderAlertS2C.Kind.PLUS_TURNED;
        }

        public int duration() { return kind == OrderAlertS2C.Kind.OFFER ? TOAST_TICKS : SHORT_TOAST_TICKS; }
    }

    public record Context(boolean inCombat, boolean busy, boolean doNotDisturb) { }

    private final List<Alert> pending = new ArrayList<>();
    private Alert current;
    private Mode mode = Mode.NONE;
    private int shown;
    private int silentTicks;
    private long lastCombatAt = Long.MIN_VALUE / 2;
    private long lastPlacedAt = Long.MIN_VALUE / 2;

    public void add(OrderAlertS2C.Kind kind, UUID orderId, OrderType type, long now) {
        for (Alert alert : pending) if (alert.kind == kind && alert.orderId.equals(orderId)) return;
        pending.add(new Alert(kind, orderId, type, now));
    }

    public void blockPlaced(long now) { lastPlacedAt = now; }

    /** Advances one tick; returns true when the beep must play now. */
    public boolean tick(long now, Context context, ToLongFunction<Alert> expiry) {
        if (context.inCombat()) lastCombatAt = now;
        pending.removeIf(alert -> alert.needsOrder() && now - alert.addedAt >= SYNC_GRACE && expiry.applyAsLong(alert) == GONE
                || alert.kind == OrderAlertS2C.Kind.APPEARED && now - alert.addedAt >= APPEARED_STALE);
        if (current != null && (!pending.contains(current) || current.needsOrder() && expiry.applyAsLong(current) == GONE)) current = null;
        if (current != null && shown >= current.duration()) {
            pending.remove(current);
            current = null;
        }
        if (pending.isEmpty()) return quiet(Mode.NONE);
        if (context.doNotDisturb()) {
            // The alarm is silenced for good: the icon shakes for a toast's length and the alert is consumed.
            if (++silentTicks > TOAST_TICKS) {
                pending.remove(mostUrgent(expiry));
                silentTicks = 0;
                if (pending.isEmpty()) return quiet(Mode.NONE);
            }
            return quiet(Mode.ICON);
        }
        silentTicks = 0;
        if (now - lastCombatAt < COMBAT_DELAY) return quiet(Mode.PILL_PULSE);
        if (context.busy() || now - lastPlacedAt < BUILD_DELAY) return quiet(Mode.ICON);
        if (current == null) {
            current = mostUrgent(expiry);
            shown = 0;
            if (current == null) return quiet(Mode.NONE);
        }
        mode = Mode.TOAST;
        shown++;
        if (current.kind != OrderAlertS2C.Kind.OFFER || current.beeped) return false;
        current.beeped = true;
        return true;
    }

    private boolean quiet(Mode next) {
        mode = next;
        current = null;
        return false;
    }

    /** Soonest expiry first; alerts without one come last; ties keep arrival order. */
    @Nullable
    private Alert mostUrgent(ToLongFunction<Alert> expiry) {
        Alert best = null;
        long bestKey = 0;
        for (Alert alert : pending) {
            long at = expiry.applyAsLong(alert);
            if (at == GONE && alert.needsOrder()) continue;
            long key = at <= 0 ? Long.MAX_VALUE : at;
            if (best == null || key < bestKey) {
                best = alert;
                bestKey = key;
            }
        }
        return best;
    }

    public Mode mode() { return mode; }

    /** The alert whose toast is on screen, or null. */
    @Nullable public Alert current() { return current; }

    /** Ticks the current toast has been on screen. */
    public int shownTicks() { return shown; }

    public int size() { return pending.size(); }

    public void clear() {
        pending.clear();
        current = null;
        mode = Mode.NONE;
        shown = 0;
        silentTicks = 0;
        lastCombatAt = Long.MIN_VALUE / 2;
        lastPlacedAt = Long.MIN_VALUE / 2;
    }
}
