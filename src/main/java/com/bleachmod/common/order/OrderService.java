package com.bleachmod.common.order;

import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/** Order lifecycle on the server. Scaffold: the service slice fills the bodies and keeps these signatures. */
public final class OrderService {
    private OrderService() {}

    /** Offers one order now (null type = weighted draw). Returns null when nothing can be offered. */
    @Nullable
    public static OrderInstance offer(ServerPlayer player, @Nullable OrderType type) { return null; }

    /** The objective is done: ACTIVE becomes CLAIMABLE, with alert and sync. Does nothing in any other state. */
    public static void resolve(ServerPlayer player, OrderInstance order) { }

    /** The order is lost without punishment (a fleeing Hollow escaped, time ran out): becomes MISSED. */
    public static void miss(ServerPlayer player, OrderInstance order) { }

    /** SP for one lure kill, under the shared daily limit. Grants it and returns the amount. */
    public static int awardLureKill(ServerPlayer player) { return 0; }
}
