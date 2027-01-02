package com.bleachmod.common.world;

import com.bleachmod.Reference;
import com.bleachmod.server.world.BleachDimensions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Set;

/** A generated story structure: its template, its dimension and the markers its template must carry. */
public enum StorySite {
    /** The opening house (template is the existing 72x27x63 one; it carries no markers). */
    ICHIGO_HOUSE("ichigo_house", Level.OVERWORLD, Set.of()),
    URAHARA_SHOP("urahara_shop", Level.OVERWORLD,
            Set.of("door", "counter", "hatch", "ladder_top", "npc:urahara", "npc:tessai", "npc:ururu", "npc:jinta")),
    URAHARA_UNDERGROUND("urahara_underground", Level.OVERWORLD,
            Set.of("ladder_bottom", "arena_center", "npc:urahara", "npc:ururu", "senkaimon")),
    CEMETERY("karakura_cemetery", Level.OVERWORLD,
            Set.of("npc:rukia", "grave_masaki", "boss_spawn", "entrance")),
    DANGAI("dangai_corridor", BleachDimensions.DANGAI,
            Set.of("entry", "cp1", "cp2", "cp3", "exit_gate", "arrival_provisional", "return_gate"));

    private final String id;
    private final ResourceKey<Level> dimension;
    private final Set<String> requiredMarkers;

    StorySite(String id, ResourceKey<Level> dimension, Set<String> requiredMarkers) {
        this.id = id;
        this.dimension = dimension;
        this.requiredMarkers = requiredMarkers;
    }

    /** Stable id used in saves and packets (also the template path). */
    public String id() { return id; }

    /** Template location {@code bleachmod:<id>}. */
    public ResourceLocation template() { return Reference.id(id); }

    /** Dimension the site lives in. */
    public ResourceKey<Level> dimension() { return dimension; }

    /** Marker names the template must carry (a structure block in DATA mode per name). */
    public Set<String> requiredMarkers() { return requiredMarkers; }

    public static StorySite byId(String id) {
        for (StorySite site : values()) if (site.id.equals(id)) return site;
        return null;
    }
}
