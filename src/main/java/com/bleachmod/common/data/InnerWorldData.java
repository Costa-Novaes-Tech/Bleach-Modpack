package com.bleachmod.common.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * B4 (save schema 15): the Inner World stay of one player. It lives in the player's own save, next to the position and
 * the inventory, so a crash can never separate "where the player is" from "where they came from".
 * <p>
 * {@code session} is empty outside an Inner World; {@code held} keeps items that had to be taken off the ground inside
 * and did not fit in the inventory, until the way out. A damaged or older save reads both empty.
 */
public final class InnerWorldData {
    private CompoundTag session = new CompoundTag();
    private ListTag held = new ListTag();

    public boolean inside() { return !session.isEmpty(); }
    /** The session written on entry (see InnerWorldService); empty when not inside. */
    public CompoundTag session() { return session; }
    public void begin(CompoundTag value) { session = value.copy(); }
    public void end() { session = new CompoundTag(); }
    public ListTag held() { return held; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (!session.isEmpty()) tag.put("session", session.copy());
        if (!held.isEmpty()) tag.put("held", held.copy());
        return tag;
    }

    public void load(CompoundTag tag) {
        session = tag.getCompound("session").copy(); // A wrong type reads as an empty compound.
        held = tag.getList("held", Tag.TAG_COMPOUND).copy();
    }
}
