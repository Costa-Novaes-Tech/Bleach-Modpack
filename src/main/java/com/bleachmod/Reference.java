package com.bleachmod;

import net.minecraft.resources.ResourceLocation;

public final class Reference {
    public static final String MOD_ID = "bleachmod";
    public static final String NETWORK_PROTOCOL = "2.68"; // whom the tendon cut will run through is told before the damage; the crescent chain of the Shikai of Hyorinmaru, the fire of the Shikai of Ryujin Jakka, the tail and the petals of the Bankai of Hyorinmaru, and the arts of the sealed Senbonzakura, Hyorinmaru, Ryujin Jakka and Nozarashi and the ice dragon of the Shikai are told to the clients: an older one would be hurt by what it does not see

    public static final String RACE_SHINIGAMI = "shinigami";
    public static final String RACE_QUINCY = "quincy";
    public static final String GROUP_ZANPAKUTO = "zanpakuto";
    public static final String FORM_SEALED = "sealed";
    public static final String FORM_SHIKAI = "shikai";
    public static final String FORM_BANKAI = "bankai";
    public static final String SKILL_ZANPAKUTO = "zanpakuto";

    public static final String TAG_QUEST_KEY = "blc_quest_key";
    public static final String TAG_QUEST_OBJECTIVE_INDEX = "blc_quest_objective_index";
    public static final String TAG_QUEST_OWNER = "blc_quest_owner";

    public static final int ZANPAKUTO_MAX_LEVEL = 2;
    public static final float BASE_REIATSU = 100.0F;
    public static final float REIATSU_REGEN_PER_TICK = 0.25F;
    public static final float REVERT_REIATSU_RATIO = 0.05F;

    private Reference() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

