package com.bleachmod.client.gui;

import java.util.List;
import java.util.function.Predicate;

/**
 * State and geometry of the first Zanpakuto carousel, free of rendering so it can be tested: which card is at the center,
 * whether the pact warning is open and the single send of the choice.
 */
public final class ZanpakutoCarousel {
    /** Ticks of one step. */
    public static final int STEP_TICKS = 6;

    /** Center x, center y is always 372; height, night tint and opacity of a card (design screen 1260x792). */
    public record Place(float x, float height, float dim, float alpha) { }

    private static final float[] X = {630, 319, 92, -90}, HEIGHT = {486, 372, 276, 220};

    private final List<String> cards;
    private final Predicate<String> available;
    private int current;
    private boolean asking, sent;

    public ZanpakutoCarousel(List<String> cards, Predicate<String> available) {
        this.cards = List.copyOf(cards);
        this.available = available;
    }

    public int size() { return cards.size(); }

    public int current() { return current; }

    public String selected() { return cards.get(current); }

    public boolean available() { return available.test(selected()); }

    public boolean asking() { return asking; }

    /** Moves one card along the list, which wraps around. Nothing turns while the warning is open. */
    public boolean turn(int direction) {
        if (asking || sent || direction == 0) return false;
        current = Math.floorMod(current + Integer.signum(direction), cards.size());
        return true;
    }

    /** Opens the warning; a card that is still to come never gets there. */
    public boolean ask() {
        if (asking || sent || !available()) return false;
        asking = true;
        return true;
    }

    public void back() { asking = false; }

    /** The identity to send, once; null when there is nothing to send. */
    public String seal() {
        if (!asking || sent || !available()) return null;
        sent = true;
        return selected();
    }

    /**
     * Signed distance of a card from the center, in cards, within [-size/2, size/2): each card has exactly one place.
     *
     * @param turn what is left of the current turn, in cards (1 right after stepping forward, 0 at rest)
     */
    public static float offset(int card, int current, float turn, int size) {
        float half = size / 2F, d = (card - current + turn + half) % size;
        return (d < 0 ? d + size : d) - half;
    }

    /** Where a card stands at that distance. It fades out between 2 and 2.5 cards and comes back on the other side. */
    public static Place place(float offset) {
        float a = Math.abs(offset), q = Math.min(a, X.length - 1.4F);
        int j = (int) q;
        float f = q - j;
        float x = X[j] + (X[j + 1] - X[j]) * f;
        return new Place(offset <= 0 ? x : 1260 - x, HEIGHT[j] + (HEIGHT[j + 1] - HEIGHT[j]) * f,
                Math.min(.62F, .30F * a), Math.max(0, Math.min(1, (2.5F - a) / .5F)));
    }
}
