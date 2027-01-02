package com.bleachmod.client.hud;

import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.progression.PathModel;

import java.util.List;

/** The one path entry the player pinned on the HUD (client only, not saved). */
public final class PathTracker {
    private static String trackedId = "";

    private PathTracker() {}

    public static String trackedId() { return trackedId; }

    public static boolean isTracked(String id) { return id != null && id.equals(trackedId); }

    /** Pins the entry; pinning the one already pinned unpins it. */
    public static void toggle(String id) { trackedId = isTracked(id) || id == null ? "" : id; }

    public static void clear() { trackedId = ""; }

    /** The pinned entry as it is now, or null; clears itself once the entry is bought. */
    public static PathModel.PathEntry current(PlayerData data) {
        if (trackedId.isEmpty()) return null;
        List<PathModel.PathEntry> entries = PathModel.build(data);
        PathModel.PathEntry entry = PathModel.find(entries, trackedId);
        if (entry == null || entry.state() == PathModel.State.ACQUIRED || entry.state() == PathModel.State.INCOMPATIBLE) {
            trackedId = "";
            return null;
        }
        return entry;
    }
}
