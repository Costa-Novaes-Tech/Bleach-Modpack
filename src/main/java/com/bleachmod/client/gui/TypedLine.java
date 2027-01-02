package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.GuiLayout;
import com.bleachmod.client.gui.layout.GuiLayouts;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** A spoken line writing itself out in a box, a few rows at a time. */
final class TypedLine {
    private static final float LETTERS_PER_SECOND = 45;
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?\u2026])\\s+");

    /** When true the page is written whole, for the reduced motion setting. */
    boolean atOnce;
    private List<String> pages = List.of("");
    private int page;
    private long since;

    /** Starts from the first page again. */
    void restart() {
        page = 0;
        since = Util.getMillis();
    }

    /** Starts the clock of a line that has not been shown yet. */
    void start() {
        if (since == 0) since = Util.getMillis();
    }

    /**
     * Wraps the text for the text element "line" of the layout.
     *
     * @param sentences a page ends at the end of a sentence whenever one fits
     */
    void wrap(Font font, String text, String layoutId, boolean sentences) {
        int width = 280, rows = 3;
        var layout = GuiLayouts.get(layoutId);
        if (layout != null) for (var element : layout.elements())
            if (element instanceof GuiLayout.Text t && "line".equals(t.common().id())) {
                width = Math.max(40, (int) (t.maxWidth() / (t.label().scale() * layout.density())));
                rows = Math.max(1, t.maxLines());
            }
        List<String> cut = new ArrayList<>();
        if (sentences) {
            String open = "";
            for (String sentence : SENTENCE_END.split(text)) {
                String longer = open.isEmpty() ? sentence : open + " " + sentence;
                if (lines(font, longer, width).size() <= rows) {
                    open = longer;
                    continue;
                }
                if (!open.isEmpty()) cut.addAll(cut(lines(font, open, width), rows));
                open = sentence;
            }
            if (!open.isEmpty()) cut.addAll(cut(lines(font, open, width), rows));
        } else cut.addAll(cut(lines(font, text, width), rows));
        pages = cut.isEmpty() ? List.of("") : cut;
        page = Math.min(page, pages.size() - 1);
    }

    private static List<String> lines(Font font, String text, int width) {
        return font.getSplitter().splitLines(text, width, Style.EMPTY).stream().map(part -> part.getString().stripTrailing()).toList();
    }

    private static List<String> cut(List<String> lines, int rows) {
        List<String> cut = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += rows) cut.add(String.join("\n", lines.subList(i, Math.min(lines.size(), i + rows))));
        return cut;
    }

    private int written() {
        int length = pages.get(page).length();
        return atOnce ? length : Math.min(length, (int) ((Util.getMillis() - since) * LETTERS_PER_SECOND / 1000));
    }

    /** What is on screen now. */
    String visible() { return pages.get(page).substring(0, written()); }

    boolean writing() { return written() < pages.get(page).length(); }

    boolean lastPage() { return page == pages.size() - 1; }

    /** Writes the rest of the page at once. */
    void finish() { since = 0; }

    void turn() {
        page++;
        since = Util.getMillis();
    }
}
