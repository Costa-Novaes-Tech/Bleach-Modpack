package com.bleachmod.common.order;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One order offered to a player. Plain mutable state; services own the transitions. */
public final class OrderInstance {
    public UUID id = UUID.randomUUID();
    public String templateId = "";
    public OrderType type = OrderType.PURIFICATION;
    public OrderState state = OrderState.OFFERED;
    public ResourceLocation dimension = new ResourceLocation("minecraft", "overworld");
    public BlockPos center = BlockPos.ZERO;
    public int areaRadius = OrderTemplate.DEFAULT_AREA_RADIUS;
    /** Server gameTime of the offer. */
    public long offeredAt;
    /** gameTime: offer expiry while OFFERED, time limit while ACTIVE, 0 = none. */
    public long expiresAt;
    /** Level dayTime at the offer; flavor only (the "arrived at" line). */
    public long arrivalDayTime;
    public int plusChainTicks = OrderTemplate.DEFAULT_PLUS_CHAIN_TICKS;
    public boolean plusTurned;
    public int kills;
    public int required;
    public List<UUID> actors = new ArrayList<>();
    public int spAward;
    public int fragmentAward;
    public boolean resolvedByOther;
    /** The player reached the area and {@link OrderHooks.ArrivalDirector#begin} ran for this order. */
    public boolean arrived;
    /** PLUS_RESCUE: chain ticks at the start, for the "soul at risk" bar ({@link #plusChainTicks} counts down). */
    public int plusChainTotal = OrderTemplate.DEFAULT_PLUS_CHAIN_TICKS;

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("template", templateId);
        tag.putString("type", type.id());
        tag.putString("state", state.name());
        tag.putString("dimension", dimension.toString());
        tag.putLong("center", center.asLong());
        tag.putInt("radius", areaRadius);
        tag.putLong("offeredAt", offeredAt);
        tag.putLong("expiresAt", expiresAt);
        tag.putLong("arrivalDayTime", arrivalDayTime);
        tag.putInt("plusChainTicks", plusChainTicks);
        tag.putBoolean("plusTurned", plusTurned);
        tag.putInt("kills", kills);
        tag.putInt("required", required);
        ListTag list = new ListTag();
        for (UUID actor : actors) list.add(NbtUtils.createUUID(actor));
        tag.put("actors", list);
        tag.putInt("sp", spAward);
        tag.putInt("fragments", fragmentAward);
        tag.putBoolean("resolvedByOther", resolvedByOther);
        tag.putBoolean("arrived", arrived);
        tag.putInt("plusChainTotal", plusChainTotal);
        return tag;
    }

    /** Lenient: missing keys keep defaults. Returns null (instance dropped) when the type is unknown or absent. */
    @Nullable
    public static OrderInstance load(CompoundTag tag) {
        OrderType type = tag.contains("type", Tag.TAG_STRING) ? OrderType.fromId(tag.getString("type")) : null;
        if (type == null) return null;
        OrderInstance o = new OrderInstance();
        o.type = type;
        if (tag.hasUUID("id")) o.id = tag.getUUID("id");
        o.templateId = tag.getString("template");
        o.state = parseState(tag.getString("state"));
        ResourceLocation dim = tag.contains("dimension", Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString("dimension")) : null;
        if (dim != null) o.dimension = dim;
        if (tag.contains("center", Tag.TAG_LONG)) o.center = BlockPos.of(tag.getLong("center"));
        if (tag.contains("radius", Tag.TAG_ANY_NUMERIC)) o.areaRadius = tag.getInt("radius");
        o.offeredAt = tag.getLong("offeredAt");
        o.expiresAt = tag.getLong("expiresAt");
        o.arrivalDayTime = tag.getLong("arrivalDayTime");
        if (tag.contains("plusChainTicks", Tag.TAG_ANY_NUMERIC)) o.plusChainTicks = tag.getInt("plusChainTicks");
        o.plusTurned = tag.getBoolean("plusTurned");
        o.kills = tag.getInt("kills");
        o.required = tag.getInt("required");
        for (Tag element : tag.getList("actors", Tag.TAG_INT_ARRAY)) {
            try { o.actors.add(NbtUtils.loadUUID(element)); } catch (IllegalArgumentException ignored) { }
        }
        o.spAward = tag.getInt("sp");
        o.fragmentAward = tag.getInt("fragments");
        o.resolvedByOther = tag.getBoolean("resolvedByOther");
        o.arrived = tag.getBoolean("arrived");
        o.plusChainTotal = tag.contains("plusChainTotal", Tag.TAG_ANY_NUMERIC) ? tag.getInt("plusChainTotal") : Math.max(1, o.plusChainTicks);
        return o;
    }

    private static OrderState parseState(String name) {
        for (OrderState state : OrderState.values()) if (state.name().equals(name)) return state;
        return OrderState.OFFERED;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUtf(templateId, 64);
        buf.writeEnum(type);
        buf.writeEnum(state);
        buf.writeResourceLocation(dimension);
        buf.writeBlockPos(center);
        buf.writeVarInt(areaRadius);
        buf.writeLong(offeredAt);
        buf.writeLong(expiresAt);
        buf.writeLong(arrivalDayTime);
        buf.writeVarInt(plusChainTicks);
        buf.writeBoolean(plusTurned);
        buf.writeVarInt(kills);
        buf.writeVarInt(required);
        buf.writeVarInt(actors.size());
        for (UUID actor : actors) buf.writeUUID(actor);
        buf.writeVarInt(spAward);
        buf.writeVarInt(fragmentAward);
        buf.writeBoolean(resolvedByOther);
        buf.writeBoolean(arrived);
        buf.writeVarInt(plusChainTotal);
    }

    public static OrderInstance read(FriendlyByteBuf buf) {
        OrderInstance o = new OrderInstance();
        o.id = buf.readUUID();
        o.templateId = buf.readUtf(64);
        o.type = buf.readEnum(OrderType.class);
        o.state = buf.readEnum(OrderState.class);
        o.dimension = buf.readResourceLocation();
        o.center = buf.readBlockPos();
        o.areaRadius = buf.readVarInt();
        o.offeredAt = buf.readLong();
        o.expiresAt = buf.readLong();
        o.arrivalDayTime = buf.readLong();
        o.plusChainTicks = buf.readVarInt();
        o.plusTurned = buf.readBoolean();
        o.kills = buf.readVarInt();
        o.required = buf.readVarInt();
        int actors = Math.min(buf.readVarInt(), 64);
        for (int i = 0; i < actors; i++) o.actors.add(buf.readUUID());
        o.spAward = buf.readVarInt();
        o.fragmentAward = buf.readVarInt();
        o.resolvedByOther = buf.readBoolean();
        o.arrived = buf.readBoolean();
        o.plusChainTotal = buf.readVarInt();
        return o;
    }
}
