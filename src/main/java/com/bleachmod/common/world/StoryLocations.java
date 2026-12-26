package com.bleachmod.common.world;

import com.bleachmod.common.quest.RukiaHouseEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure map from a quest NPC context (e.g. {@code karakura_loja}) to the place where that NPC stands,
 * resolved from the placed story sites. Used by the server and by the client (compass, journal).
 */
public final class StoryLocations {
    /** Computes a context's position from the placed sites; empty while the site is not there. */
    @FunctionalInterface
    public interface Resolver {
        Optional<GlobalPos> resolve(SitesView view);
    }

    private static final Map<String, Resolver> RESOLVERS = new ConcurrentHashMap<>();

    /**
     * Uryu waits here for the Menos mission (06B), relative to the Karakura anchor (the house origin in a generated
     * house; the house template is 72x27x63, so z >= 63 is the street in front of it). 17 blocks past the street, in
     * the open, because the Menos needs nine free blocks above its feet.
     */
    public static final BlockPos MENOS_OFFSET = new BlockPos(45, 1, 80);
    /** Kon waits here for the Renji mission (07): the street in front of the house, at the door's x (RUKIA_OFFSET.x). */
    public static final BlockPos PRISON_OFFSET = new BlockPos(RukiaHouseEncounter.RUKIA_OFFSET.getX(), 1, 67);

    static {
        register("karakura_inicio", view -> view.site(StorySite.ICHIGO_HOUSE)
                .map(info -> GlobalPos.of(info.dimensionKey(), info.origin().offset(RukiaHouseEncounter.RUKIA_OFFSET))));
        register("karakura_loja", marker(StorySite.URAHARA_SHOP, "npc:urahara"));
        register("karakura_escola", marker(StorySite.URAHARA_SHOP, "door"));
        register("karakura_campo", marker(StorySite.URAHARA_UNDERGROUND, "npc:urahara"));
        register("karakura_passagem", marker(StorySite.URAHARA_UNDERGROUND, "senkaimon"));
        register("karakura_cemiterio", marker(StorySite.CEMETERY, "npc:rukia"));
        // Contexts without a structure stand at fixed offsets from the Karakura anchor (same offsets the server uses
        // to place the NPCs, see CampaignNpcEvents). The static block runs on the client too: no server-only classes.
        register("karakura_menos", relativeToAnchor(MENOS_OFFSET.getX(), MENOS_OFFSET.getY(), MENOS_OFFSET.getZ()));
        register("karakura_prisao", relativeToAnchor(PRISON_OFFSET.getX(), PRISON_OFFSET.getY(), PRISON_OFFSET.getZ()));
        // Deliberately NOT resolved: karakura_isca, karakura_orihime and karakura_periquito. Their NPCs are placed
        // near the player (RukiaOpeningEvents / OrihimeQuestEvents) and only the live NPC index can locate them.
    }

    private StoryLocations() {}

    /** Adds or replaces the resolver of a context. */
    public static void register(String context, Resolver resolver) {
        RESOLVERS.put(context, resolver);
    }

    /** Resolver for a marker of a site. */
    public static Resolver marker(StorySite site, String name) {
        return view -> view.globalMarker(site, name);
    }

    /** Resolver for a fixed offset from the Karakura anchor (contexts without a structure). */
    public static Resolver relativeToAnchor(int dx, int dy, int dz) {
        return view -> view.anchorGlobal().map(anchor ->
                GlobalPos.of(anchor.dimension(), anchor.pos().offset(new BlockPos(dx, dy, dz))));
    }

    public static boolean hasContext(String context) {
        return RESOLVERS.containsKey(context);
    }

    /** Where the context's NPC stands, or empty if unknown or its site is not placed yet. */
    public static Optional<GlobalPos> locate(String context, SitesView view) {
        Resolver resolver = RESOLVERS.get(context);
        return resolver == null ? Optional.empty() : resolver.resolve(view);
    }
}
