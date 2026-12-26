package com.bleachmod.common.data;
import net.minecraft.nbt.CompoundTag;
import java.util.*;
/**
 * Purchased points only; derived bonuses are never accumulated in the save. Ten points are what was one level before schema 16
 * ({@link com.bleachmod.common.CombatBalance#POINTS_PER_LEVEL}).
 */
public final class AttributeData {
    public static final String ZANJUTSU = "zanjutsu";
    public static final String HAKUDA = "hakuda";
    public static final String VITALITY = "vitality";
    public static final String RESISTANCE = "resistance";
    public static final String KIDOU = "kidou";
    public static final String RESERVE = "reserve";
    public static final String CONTROL = "control";
    /** Also the order in which a mixed purchase is priced. */
    public static final List<String> IDS=List.of(ZANJUTSU, HAKUDA, VITALITY, RESISTANCE, KIDOU, RESERVE, CONTROL);
    public static final int NO_CAP = Integer.MAX_VALUE;
    private static final int MAX_PURCHASE_COST = 1_000_000;
    /** Points one attribute can be bought up to in each personal era, from era 1. */
    private static final int[] CAPS = {60, 80, 100, 120, 160, 180, 220, 260, 300, 340};
    /** Present in every tag that counts points; a tag without it counts the old levels. */
    private static final String UNIT = "points";
    private final Map<String,Integer> points=new HashMap<>();

    public int points(String id) { return points.getOrDefault(id,0); }
    public long total() { long sum=0; for (int value : points.values()) sum+=value; return sum; }
    public static int cap(int era) { return CAPS[Math.max(1, Math.min(CAPS.length, era)) - 1]; }

    private static long price(long total, long own) { return Math.min(MAX_PURCHASE_COST, Math.round(5 + total / 14.0 + own / 2.0)); }
    /** Price of the next point: it follows both what the player has in all and what this attribute has. */
    public int cost(String id) {
        if (!IDS.contains(id) || points(id) == Integer.MAX_VALUE) return -1;
        return (int)price(total(), points(id));
    }
    /** What a point costs a player with these points spread evenly. Rewards that follow the player use it. */
    public int typicalCost() { return (int)price(total(), total() / IDS.size()); }
    /** One point, whatever the era: tools and tests. A player's purchase goes through the whole cart. */
    public boolean purchase(String id, ResourcesData resources) { return purchase(Map.of(id, 1), cost(id), NO_CAP, resources); }
    /** Price of several points at once, each one dearer than the one before. -1 when any of them cannot be bought. */
    public int quote(Map<String,Integer> added) {
        for (var entry : added.entrySet())
            if (!IDS.contains(entry.getKey()) || entry.getValue() <= 0 || points(entry.getKey()) > Integer.MAX_VALUE - entry.getValue()) return -1;
        long price=0, total=total();
        for (String id : IDS) {
            // Nobody holds more SP than this, so a dearer cart needs no exact price.
            for (int i=0; i<added.getOrDefault(id,0) && price<=MAX_PURCHASE_COST; i++) price+=price(total++, (long)points(id)+i);
        }
        return (int)Math.min(Integer.MAX_VALUE, price);
    }
    /** Whether no attribute would pass {@code cap}. What an old save already has above it stays. */
    public boolean fits(Map<String,Integer> added, int cap) {
        return added.entrySet().stream().allMatch(entry -> (long)points(entry.getKey()) + entry.getValue() <= cap);
    }
    /** Buys every point or none. {@code total} is what the player agreed to pay: another price means the points changed. */
    public boolean purchase(Map<String,Integer> added, int total, int cap, ResourcesData resources) {
        int price=quote(added);
        if (added.isEmpty() || price<0 || price!=total || !fits(added, cap) || !resources.consumeTrainingPoints(price)) return false;
        added.forEach((id,amount)->points.merge(id,amount,Integer::sum)); return true;
    }
    public CompoundTag save() { CompoundTag tag=new CompoundTag(); tag.putBoolean(UNIT, true); IDS.forEach(id->tag.putInt(id,points(id))); return tag; }
    public void load(CompoundTag tag) {
        points.clear();
        long unit = tag.getBoolean(UNIT) ? 1 : com.bleachmod.common.CombatBalance.POINTS_PER_LEVEL;
        // Version 2 used "power" for Asauchi damage. Preserve that investment as Zanjutsu.
        IDS.forEach(id->points.put(id, (int)Math.min(Integer.MAX_VALUE, unit * Math.max(0, tag.getInt(ZANJUTSU.equals(id) && !tag.contains(id) ? "power" : id)))));
    }
}
