package com.bleachmod.common.posture;

/** What the player is ready to fight with. Computed by the server, only shown by the client. */
public enum CombatPosture {
    NONE, ZANJUTSU, HAKUDA, QUINCY;

    public int id() { return ordinal(); }

    /** Lenient: an unknown id is NONE. */
    public static CombatPosture byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : NONE;
    }
}
