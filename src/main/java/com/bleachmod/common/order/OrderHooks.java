package com.bleachmod.common.order;

import com.bleachmod.common.network.c2s.OrderActionC2S;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.UUID;

/** Extension points set by the later order slices; the defaults do nothing. */
public final class OrderHooks {
    private OrderHooks() {}

    /** Receives every action except KONSO_* and LURE_CONFIRM. */
    public interface OrderActions { void handle(ServerPlayer p, OrderActionC2S.Action a, @Nullable UUID id); }

    public interface KonsoHandler {
        void start(ServerPlayer p, UUID id);
        void finish(ServerPlayer p, UUID id);
    }

    public interface LureHandler { void confirm(ServerPlayer p); }

    /** Urahara trade: mask fragments for a Hollow lure. */
    public interface TradeHandler { void tradeLure(ServerPlayer p); }

    public interface ArrivalDirector {
        /** Once, when the player first enters the area of an ACTIVE order (the service sets {@code arrived} before calling). */
        void begin(ServerPlayer p, OrderInstance o);
        /** Every server tick while the order is ACTIVE and arrived and the owner is in its dimension. */
        void tick(ServerPlayer p, OrderInstance o);
        /** Once, when the order leaves ACTIVE for any reason (resolved, missed, dismissed, logout): remove what was staged. */
        void end(ServerPlayer p, OrderInstance o);
    }

    public static volatile OrderActions ORDERS = (p, a, id) -> { };
    public static volatile KonsoHandler KONSO = new KonsoHandler() {
        @Override public void start(ServerPlayer p, UUID id) { }
        @Override public void finish(ServerPlayer p, UUID id) { }
    };
    public static volatile LureHandler LURE = p -> { };
    public static volatile TradeHandler TRADE = p -> { };
    public static volatile ArrivalDirector ARRIVAL = new ArrivalDirector() {
        @Override public void begin(ServerPlayer p, OrderInstance o) { }
        @Override public void tick(ServerPlayer p, OrderInstance o) { }
        @Override public void end(ServerPlayer p, OrderInstance o) { }
    };
}
