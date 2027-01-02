package com.bleachmod.common.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure layout of one arc's missions on the journal map. A queue is one row; missions that share the same
 * prerequisite and are all required by a later one form a branch (same column, several rows); a tagged mission
 * that no other one needs is an off-line side mission above the queue. Unknown prerequisites and cycles are
 * ignored, so a hand-edited catalog can never break the screen.
 */
public final class MissionGraph {
    private MissionGraph() {}

    /** Distance between two columns, in art pixels: in the queue and next to a branch. */
    public static final int QUEUE_GAP = 56, BRANCH_GAP = 96;

    /** One mission: its key, the keys it requires and whether it is a tagged (filler / original) one. */
    public record Step(String key, List<String> requires, boolean tagged) {}

    /**
     * A placed mission. Main line: {@code column} and {@code branch} of {@code width} missions sharing the column.
     * Side missions: {@code column} is the column they leave from and {@code branch} counts the ones stacked there.
     */
    public record Point(String key, int column, int branch, int width, boolean side, int x) {}

    /** A rail between two points, as indexes into {@link Plan#points()}; {@code side} rails are the dashed ones. */
    public record Link(int from, int to, boolean side) {}

    /** Points in reading order (column, then row; side missions after the column they leave from) and their rails. */
    public record Plan(List<Point> points, List<Link> links, int columns) {}

    public static Plan of(List<Step> steps) {
        java.util.Map<String, Step> byKey = new java.util.LinkedHashMap<>();
        for (Step step : steps) byKey.putIfAbsent(step.key(), step);
        Set<String> required = new HashSet<>();
        for (Step step : byKey.values())
            for (String key : step.requires()) if (!key.equals(step.key())) required.add(key);
        List<Step> main = new ArrayList<>(), sides = new ArrayList<>();
        for (Step step : byKey.values()) (step.tagged() && !required.contains(step.key()) ? sides : main).add(step);
        if (main.isEmpty()) { main = sides; sides = new ArrayList<>(); }

        List<List<Step>> columns = columns(main);
        List<Integer> xs = new ArrayList<>();
        for (int c = 0, x = 0; c < columns.size(); c++) {
            xs.add(x);
            if (c + 1 < columns.size())
                x += columns.get(c).size() > 1 || columns.get(c + 1).size() > 1 ? BRANCH_GAP : QUEUE_GAP;
        }

        // Every side mission leaves from the column of its latest prerequisite, else of the mission before it.
        java.util.Map<String, Integer> columnOf = new HashMap<>();
        for (int c = 0; c < columns.size(); c++) for (Step step : columns.get(c)) columnOf.put(step.key(), c);
        java.util.Map<Integer, List<Step>> off = new HashMap<>();
        int before = 0;
        for (Step step : byKey.values()) {
            if (columnOf.containsKey(step.key())) { before = columnOf.get(step.key()); continue; }
            int from = step.requires().stream().filter(columnOf::containsKey).mapToInt(columnOf::get).max().orElse(before);
            off.computeIfAbsent(from, k -> new ArrayList<>()).add(step);
        }

        List<Point> points = new ArrayList<>();
        List<List<Integer>> placed = new ArrayList<>();
        List<Link> sideLinks = new ArrayList<>();
        java.util.Map<Integer, List<Integer>> sidesAt = new HashMap<>();
        for (int c = 0; c < columns.size(); c++) {
            List<Integer> own = new ArrayList<>();
            List<Step> column = columns.get(c);
            for (int i = 0; i < column.size(); i++) {
                own.add(points.size());
                points.add(new Point(column.get(i).key(), c, i, column.size(), false, xs.get(c)));
            }
            placed.add(own);
            List<Step> above = off.getOrDefault(c, List.of());
            for (int i = 0; i < above.size(); i++) {
                int x = xs.get(c) + (c + 1 < columns.size() ? (xs.get(c + 1) - xs.get(c)) / 2 : QUEUE_GAP / 2);
                sidesAt.computeIfAbsent(c, k -> new ArrayList<>()).add(points.size());
                points.add(new Point(above.get(i).key(), c, i, above.size(), true, x));
            }
        }
        List<Link> links = new ArrayList<>();
        for (int c = 0; c + 1 < columns.size(); c++)
            for (int from : placed.get(c)) for (int to : placed.get(c + 1)) links.add(new Link(from, to, false));
        for (var entry : sidesAt.entrySet()) {
            int c = entry.getKey();
            for (int side : entry.getValue()) {
                sideLinks.add(new Link(placed.get(c).get(0), side, true));
                if (c + 1 < columns.size()) sideLinks.add(new Link(side, placed.get(c + 1).get(0), true));
            }
        }
        links.addAll(sideLinks);
        return new Plan(List.copyOf(points), List.copyOf(links), columns.size());
    }

    /** Catalog order, moved only as far as prerequisites ask; a branch takes a single column. */
    private static List<List<Step>> columns(List<Step> main) {
        java.util.Map<String, Step> byKey = new java.util.LinkedHashMap<>();
        main.forEach(step -> byKey.put(step.key(), step));
        java.util.Map<String, Set<String>> needs = new HashMap<>();
        for (Step step : main) {
            Set<String> own = new HashSet<>(step.requires());
            own.retainAll(byKey.keySet());
            own.remove(step.key());
            needs.put(step.key(), own);
        }
        // Siblings with the same prerequisites that one later mission needs all of.
        java.util.Map<String, List<Step>> branchOf = new HashMap<>();
        for (Step join : main) {
            java.util.Map<Set<String>, List<Step>> same = new java.util.LinkedHashMap<>();
            for (Step step : main)
                if (needs.get(join.key()).contains(step.key()) && !needs.get(step.key()).isEmpty())
                    same.computeIfAbsent(needs.get(step.key()), k -> new ArrayList<>()).add(step);
            for (List<Step> group : same.values())
                if (group.size() > 1 && group.stream().noneMatch(s -> branchOf.containsKey(s.key())))
                    group.forEach(s -> branchOf.put(s.key(), group));
        }
        List<List<Step>> columns = new ArrayList<>();
        Set<String> done = new HashSet<>();
        List<Step> waiting = new ArrayList<>(main);
        while (!waiting.isEmpty()) {
            // The first mission whose prerequisites are placed; inside a cycle, simply the first one.
            Step next = waiting.stream().filter(s -> done.containsAll(needs.get(s.key()))).findFirst().orElse(waiting.get(0));
            List<Step> column = branchOf.getOrDefault(next.key(), List.of(next));
            columns.add(column);
            waiting.removeAll(column);
            column.forEach(s -> done.add(s.key()));
        }
        return columns;
    }
}
