package com.bleachmod.common.technique;

import com.bleachmod.common.data.CharacterData;

import java.util.Set;

/**
 * B4: the single place that decides how a Zanpakuto's Shikai is discovered. Today every sword discovers it at Mastery
 * {@link TechniqueProgression#SHIKAI_MASTERY} in the sealed form. A sword whose questline is ready changes to: Mastery
 * plus the finished Substitute arc only OPEN the trial, and passing the trial discovers the Shikai.
 * <p>
 * {@link #READY} is empty on purpose: the missions do not exist yet, and with the new rule on nobody could get the
 * Shikai. Adding an identity here is the switch (it also opens the Jinzen way into its Inner World).
 * Nothing here ever takes a discovered or bought Shikai away.
 */
public final class ShikaiTrial {
    /** Swords whose questline can be played. Only identities of {@link #WITH_QUESTLINE} count. */
    private static final Set<String> READY = Set.of();
    /** Swords that are getting a questline. Every other sword keeps today's rule, whatever READY says. */
    public static final Set<String> WITH_QUESTLINE = Set.of(CharacterData.SENBONZAKURA, CharacterData.BENIHIME);
    /**
     * Personal era once the Substitute arc is finished (PersonalEra raises it to the arc's era + 1 and migrates old
     * saves). It is the existing record of that arc; no second one is kept.
     */
    public static final int ERA_AFTER_SUBSTITUTE_ARC = 2;

    private static volatile Set<String> ready = initial();

    /** Development only: {@code -Dbleachmod.questlines=true} plays the questlines on a client or server built from source. */
    private static Set<String> initial() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production && Boolean.getBoolean("bleachmod.questlines")
                ? WITH_QUESTLINE : READY;
    }

    private ShikaiTrial() {}

    /** GameTests (set and restore within one tick) and the dev command: replaces the ready list, null restores it. */
    public static void useForTest(Set<String> identities) {
        ready = identities == null ? initial() : Set.copyOf(identities);
    }

    /** True when this sword's Shikai comes from the trial instead of from Mastery alone. */
    public static boolean required(String identity) {
        return identity != null && WITH_QUESTLINE.contains(identity) && ready.contains(identity);
    }

    /** True when the character may take the trial of the bound sword and has not passed it yet. */
    public static boolean open(CharacterData character) {
        return required(character.getZanpakutoIdentity()) && !character.isFormDiscovered("shikai")
                && character.getPersonalEra() >= ERA_AFTER_SUBSTITUTE_ARC
                && character.getMastery("zanpakuto", "sealed") >= TechniqueProgression.SHIKAI_MASTERY;
    }

    /** The trial was passed: discovers the Shikai (buying it stays the player's choice). False when it was not open. */
    public static boolean pass(CharacterData character) {
        if (!open(character)) return false;
        character.unlockForm("shikai");
        return true;
    }
}
