package com.bleachmod.common.order;

import net.minecraft.server.level.ServerPlayer;

/** Hollow lure event on the server. Scaffold: the lure slice fills the bodies and keeps these signatures. */
public final class LureService {
    private LureService() {}

    /** Starts the lure around the player. False when it cannot start (disabled, locked, Peaceful, already running). */
    public static boolean start(ServerPlayer player) { return false; }

    public static boolean isActive(ServerPlayer player) { return false; }

    /** Development and QA: jumps a running lure to the cracking sky, which ends in the Menos. */
    public static void forceMenos(ServerPlayer player) { }
}
