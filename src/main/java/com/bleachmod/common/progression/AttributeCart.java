package com.bleachmod.common.progression;

import com.bleachmod.common.data.AttributeData;

import java.util.LinkedHashMap;
import java.util.Map;

/** Points picked on the character sheet and not paid yet. Nothing is spent until the server takes the whole cart. */
public final class AttributeCart {
    /** In the order they were touched; the last one is the one the sheet explains. */
    private final Map<String, Integer> levels = new LinkedHashMap<>();

    public int picked(String id) { return levels.getOrDefault(id, 0); }

    public boolean isEmpty() { return levels.isEmpty(); }

    public String last() { return levels.keySet().stream().reduce("", (before, id) -> id); }

    public int total(AttributeData attributes) { return attributes.quote(levels); }

    public boolean canAdd(AttributeData attributes, String id, int points, int cap) {
        var more = new LinkedHashMap<>(levels);
        more.merge(id, 1, Integer::sum);
        int total = attributes.quote(more);
        return total >= 0 && total <= points && attributes.fits(more, cap);
    }

    /** Adds up to {@code amount} points, as many as the points allow. */
    public void add(AttributeData attributes, String id, int amount, int points, int cap) {
        for (int i = 0; i < amount && canAdd(attributes, id, points, cap); i++) put(id, picked(id) + 1);
    }

    public void remove(String id, int amount) { put(id, picked(id) - amount); }

    private void put(String id, int amount) {
        levels.remove(id);
        if (amount > 0) levels.put(id, amount);
    }

    public void clear() { levels.clear(); }

    public Map<String, Integer> levels() { return Map.copyOf(levels); }
}
