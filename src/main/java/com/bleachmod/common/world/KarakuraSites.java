package com.bleachmod.common.world;

import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.common.quest.QuestWaypoint;
import com.bleachmod.common.quest.RukiaHouseEncounter;
import com.bleachmod.server.world.HistoryWorld;
import com.bleachmod.server.world.KarakuraSitesSync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Persistent index of the generated story sites (overworld data storage {@code bleachmod_karakura_sites}).
 * Loading is lenient: a missing tag means "empty", and nothing here ever deletes a record.
 */
public final class KarakuraSites extends SavedData implements SitesView {
    public static final String NAME = "bleachmod_karakura_sites";
    /** A failed terrain search waits this long (game ticks) before the site is tried again. */
    public static final long RETRY_DELAY_TICKS = 6000L;

    private static final class Entry {
        ResourceLocation dimension;
        BlockPos origin; // null while only failed attempts are recorded
        final Map<String, BlockPos> markers = new LinkedHashMap<>();
        boolean fallback;
        int attempts;
        long nextAttempt;
    }

    private final Map<StorySite, Entry> entries = new EnumMap<>(StorySite.class);
    @Nullable private BlockPos anchor;
    private ResourceLocation anchorDimension = Level.OVERWORLD.location();

    /** The world's index (overworld data storage). */
    public static KarakuraSites get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(KarakuraSites::load, KarakuraSites::new, NAME);
    }

    // ---- reads ----

    /** The placed site, or empty if it was never placed. */
    @Override
    public Optional<SiteInfo> site(StorySite site) {
        Entry e = entries.get(site);
        return e == null || e.origin == null ? Optional.empty() : Optional.of(info(site, e));
    }

    @Override @Nullable public BlockPos anchor() { return anchor; }

    @Override public ResourceKey<Level> anchorDimension() {
        return ResourceKey.create(Registries.DIMENSION, anchorDimension);
    }

    /** Number of failed terrain searches recorded for the site. */
    public int attempts(StorySite site) {
        Entry e = entries.get(site);
        return e == null ? 0 : e.attempts;
    }

    /** True when the site is not placed and its retry delay (if any) has passed. */
    public boolean canAttempt(StorySite site, long gameTime) {
        Entry e = entries.get(site);
        return e == null || (e.origin == null && gameTime >= e.nextAttempt);
    }

    /** Immutable copy of every placed site, for syncing. */
    public List<SiteInfo> snapshot() {
        List<SiteInfo> list = new ArrayList<>();
        entries.forEach((site, e) -> { if (e.origin != null) list.add(info(site, e)); });
        return list;
    }

    private static SiteInfo info(StorySite site, Entry e) {
        return new SiteInfo(site, e.dimension, e.origin, e.markers, e.fallback);
    }

    // ---- writes ----

    /** Sets the center of Karakura (overworld unless a dimension is given). */
    public void setAnchor(BlockPos pos, ResourceKey<Level> dimension) {
        if (pos.equals(anchor) && dimension.location().equals(anchorDimension)) return;
        anchor = pos.immutable();
        anchorDimension = dimension.location();
        setDirty();
    }

    public void setAnchor(BlockPos pos) { setAnchor(pos, Level.OVERWORLD); }

    /** Registers a placed site without syncing (tests and pure callers); use {@link #record} on a server. */
    public void put(StorySite site, ResourceKey<Level> dimension, BlockPos origin,
                    Map<String, BlockPos> markers, boolean fallback) {
        Entry e = entries.computeIfAbsent(site, s -> new Entry());
        e.dimension = dimension.location();
        e.origin = origin.immutable();
        e.markers.clear();
        markers.forEach((name, pos) -> e.markers.put(name, pos.immutable()));
        e.fallback = fallback;
        setDirty();
    }

    /** Registers a placed site and sends the updated list to every player. */
    public void record(MinecraftServer server, StorySite site, ResourceKey<Level> dimension, BlockPos origin,
                       Map<String, BlockPos> markers, boolean fallback) {
        put(site, dimension, origin, markers, fallback);
        KarakuraSitesSync.broadcast(server);
    }

    /** Notes a failed terrain search; the next one is allowed after {@link #RETRY_DELAY_TICKS}. */
    public void markAttemptFailed(StorySite site, long gameTime) {
        Entry e = entries.computeIfAbsent(site, s -> new Entry());
        e.attempts++;
        e.nextAttempt = gameTime + RETRY_DELAY_TICKS;
        setDirty();
    }

    /**
     * Returns the anchor, deciding it on first need: a world with a generated house already has it; an old save uses
     * the indexed opening Rukia ({@code karakura_inicio}); History Mode uses the human map's spawn; otherwise the
     * given fallback position (normally the player's) becomes the anchor.
     */
    public BlockPos resolveAnchor(MinecraftServer server, BlockPos fallbackPos) {
        if (anchor != null) return anchor;
        var human = HistoryWorld.destination(HistoryWorld.HUMAN_WORLD);
        if (human.isPresent()) {
            var d = human.get();
            setAnchor(BlockPos.containing(d.x(), d.y(), d.z()), d.dimension());
            return anchor;
        }
        QuestWaypoint rukia = QuestNpcLocations.get(server).resolveContext("rukia", "karakura_inicio",
                Level.OVERWORLD.location(), null, 0, 0, 0);
        if (rukia != null) {
            setAnchor(rukia.pos().subtract(RukiaHouseEncounter.RUKIA_OFFSET));
            return anchor;
        }
        setAnchor(fallbackPos);
        return anchor;
    }

    // ---- save ----

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (anchor != null) {
            tag.putLong("anchor", anchor.asLong());
            tag.putString("anchorDimension", anchorDimension.toString());
        }
        ListTag list = new ListTag();
        entries.forEach((site, e) -> {
            CompoundTag t = new CompoundTag();
            t.putString("site", site.id());
            if (e.origin != null) {
                t.putString("dimension", e.dimension.toString());
                t.putLong("origin", e.origin.asLong());
                ListTag markers = new ListTag();
                e.markers.forEach((name, pos) -> {
                    CompoundTag m = new CompoundTag();
                    m.putString("name", name);
                    m.putLong("pos", pos.asLong());
                    markers.add(m);
                });
                t.put("markers", markers);
                t.putBoolean("fallback", e.fallback);
            }
            t.putInt("attempts", e.attempts);
            t.putLong("nextAttempt", e.nextAttempt);
            list.add(t);
        });
        tag.put("sites", list);
        return tag;
    }

    public static KarakuraSites load(CompoundTag tag) {
        KarakuraSites data = new KarakuraSites();
        if (tag.contains("anchor", Tag.TAG_LONG)) {
            data.anchor = BlockPos.of(tag.getLong("anchor"));
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("anchorDimension"));
            if (dim != null) data.anchorDimension = dim;
        }
        ListTag list = tag.getList("sites", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            StorySite site = StorySite.byId(t.getString("site"));
            if (site == null) continue;
            Entry e = new Entry();
            if (t.contains("origin", Tag.TAG_LONG)) {
                ResourceLocation dim = ResourceLocation.tryParse(t.getString("dimension"));
                e.dimension = dim != null ? dim : site.dimension().location();
                e.origin = BlockPos.of(t.getLong("origin"));
                ListTag markers = t.getList("markers", Tag.TAG_COMPOUND);
                for (int j = 0; j < markers.size(); j++) {
                    CompoundTag m = markers.getCompound(j);
                    if (!m.getString("name").isEmpty() && m.contains("pos", Tag.TAG_LONG)) {
                        e.markers.put(m.getString("name"), BlockPos.of(m.getLong("pos")));
                    }
                }
                e.fallback = t.getBoolean("fallback");
            }
            e.attempts = t.getInt("attempts");
            e.nextAttempt = t.getLong("nextAttempt");
            data.entries.put(site, e);
        }
        return data;
    }
}
