package com.bleachmod.client.hud;

import java.util.function.BiFunction;
import java.util.function.ToIntFunction;

/** Only changes to the task or its dimension start a new reading window. */
public final class TrackedQuestLayout {
    public record Key(String quest, String objective, String dimension, String destination) {}
    private Key key;
    private boolean pending;
    private long started;

    public void clear() { key = null; }

    public float expansion(Key current, long now, boolean blocked, boolean reduced) {
        if (!current.equals(key)) {
            key = current;
            pending = true;
        }
        if (blocked) return 0;
        if (pending) {
            started = now;
            pending = false;
        }
        long elapsed = now - started;
        if (reduced) return elapsed < 6000 ? 1 : 0;
        return Math.max(0, Math.min(1, Math.min(elapsed, 6200 - elapsed) / 200F));
    }

    public record Lines(String first, String second) {
        public int count() { return second.isEmpty() ? 1 : 2; }
    }

    public static Lines fit(String text, String counter, int width, boolean wrap,
                            ToIntFunction<String> measure, BiFunction<String, Integer, String> prefix) {
        String suffix = counter.isEmpty() ? "" : " " + counter;
        if (measure.applyAsInt(text + suffix) <= width) return new Lines(text + suffix, "");
        String first = "";
        if (wrap) {
            String head = prefix.apply(text, width);
            int space = head.lastIndexOf(' ');
            if (space > 0 && head.length() < text.length() && text.charAt(head.length()) != ' ')
                head = head.substring(0, space);
            first = head.stripTrailing();
            text = text.substring(head.length()).stripLeading();
        }
        String last = text + suffix;
        if (measure.applyAsInt(last) > width) {
            int room = width - measure.applyAsInt("…" + suffix);
            last = room < 0 ? counter : prefix.apply(text, room).stripTrailing() + "…" + suffix;
        }
        return first.isEmpty() ? new Lines(last.stripLeading(), "") : new Lines(first, last.stripLeading());
    }
}
