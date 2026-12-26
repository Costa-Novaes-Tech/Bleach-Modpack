package com.bleachmod.server.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One place per player in the Inner Worlds, kept in the world save. The same index is used in every Inner World, places
 * are {@link #SPACING} blocks apart and a player never changes place. When the world border leaves a place out, the visit
 * borrows another one (InnerWorldService); nothing is kept in a place, so only the index is recorded here.
 */
public final class InnerWorldSlots extends SavedData {
    public static final int SPACING = 512;
    public static final int FLOOR_Y = 64;
    private static final String NAME = "bleachmod_inner_world_slots";

    private final Map<UUID, Integer> slots = new HashMap<>();

    public static InnerWorldSlots get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(InnerWorldSlots::load, InnerWorldSlots::new, NAME);
    }

    /** The player's place, allocated on first use: the lowest free index. */
    public int slot(UUID player) {
        Integer known = slots.get(player);
        if (known != null) return known;
        var taken = new java.util.HashSet<>(slots.values());
        int free = 0;
        while (taken.contains(free)) free++;
        slots.put(player, free);
        setDirty();
        return free;
    }

    /** Feet position at the middle of a place: a square spiral around the origin, so early players stay close to it. */
    public static BlockPos center(int index) {
        int x = 0, z = 0, dx = 1, dz = 0, leg = 1, walked = 0, turns = 0;
        for (int i = 0; i < index; i++) {
            x += dx;
            z += dz;
            if (++walked == leg) {
                walked = 0;
                int swap = dx;
                dx = -dz;
                dz = swap;
                if (++turns % 2 == 0) leg++;
            }
        }
        return new BlockPos(x * SPACING, FLOOR_Y, z * SPACING);
    }

    public static InnerWorldSlots load(CompoundTag tag) {
        var data = new InnerWorldSlots();
        ListTag list = tag.getList("slots", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (entry.hasUUID("player") && entry.getInt("slot") >= 0 && !data.slots.containsValue(entry.getInt("slot")))
                data.slots.put(entry.getUUID("player"), entry.getInt("slot"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        slots.forEach((player, slot) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putInt("slot", slot);
            list.add(entry);
        });
        tag.put("slots", list);
        return tag;
    }
}
