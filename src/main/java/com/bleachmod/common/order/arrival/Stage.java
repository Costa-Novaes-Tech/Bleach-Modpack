package com.bleachmod.common.order.arrival;

import com.bleachmod.entity.order.OrderShinigamiEntity;
import com.bleachmod.entity.order.PlusSoulEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** In-memory scene of one order. Losing it is safe: the director stages the order again from its saved counters. */
final class Stage {
    /** Written on every staged entity; a saved entity whose token is no longer live is a leftover. */
    final UUID token = UUID.randomUUID();
    int age;
    /** The order was resolved or lost: nothing more happens. */
    boolean done;
    boolean appeared;
    boolean sequence;
    final List<Slot> slots = new ArrayList<>();
    @Nullable PlusSoulEntity plus;
    int plusRetries;
    @Nullable OrderShinigamiEntity shinigami;
    int shinigamiRetries;
    @Nullable Konso konso;

    /** One Hollow of the scene, from its rift to its death. */
    static final class Slot {
        String entity = "bleachmod:hollow";
        @Nullable String variant;
        boolean hard;
        /** Stage age at which the rift opens. */
        int riftAt;
        /** Stage age at which the Hollow steps out, -1 before the rift. */
        int spawnAt = -1;
        /** Stage age at which it may act and be hit, -1 while not spawned. */
        int releaseAt = -1;
        @Nullable Vec3 spot;
        @Nullable Mob mob;
        boolean released;
        boolean dead;
        int failingSince = -1;
        boolean prowling;
        boolean fleeing;
        int fleeSince;
        int fightUntil;
        int farTicks;
    }

    record Konso(UUID player, int startAge, Vec3 origin) { }
}
