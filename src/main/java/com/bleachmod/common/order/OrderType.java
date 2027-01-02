package com.bleachmod.common.order;

import javax.annotation.Nullable;
import java.util.Locale;

/** Kinds of Denreishinki order. {@link #id()} is the persisted and file-facing name. */
public enum OrderType {
    PURIFICATION, PLUS_RESCUE, PACK, FLEEING, RESOLVED;

    public String id() { return name().toLowerCase(Locale.ROOT); }

    /** Returns null for an unknown id. */
    @Nullable
    public static OrderType fromId(@Nullable String id) {
        if (id == null) return null;
        for (OrderType type : values()) if (type.id().equals(id)) return type;
        return null;
    }
}
