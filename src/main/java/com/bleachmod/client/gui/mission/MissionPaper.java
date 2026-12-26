package com.bleachmod.client.gui.mission;

import com.bleachmod.common.data.StatusData;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The mission parchment: paper and title, the line under the title and the sections, which follow one another
 * according to their size. When they do not fit, every gap gives up a little, only as much as is missing, and what
 * still does not fit scrolls. The journal has a row of buttons at the bottom; the NPC talk screen asks for no room there.
 */
public final class MissionPaper {
    private static final int INK = 0xFF3A2A1C, META = 0xFF6B5540, NOTICE = 0xFF8B1A1A, SP = 0xFF2D6E33, BUTTONS = 42;
    private static final int PAW_ROW = 64, NOTE_ROW = 121, EMBLEM_ROW = 26;

    /** PAWS: the dodge counter. NOTE: Rukia's crayon drawing. EMBLEM: a prize with the sealed sword's emblem. */
    public enum Kind { TEXT, OBJECTIVE, SP, MEDAL, PAWS, NOTE, EMBLEM }

    /**
     * One line of a section. {@code state} is the cell of the objective marker (pending, done, failed) or, for PAWS, the
     * dodges done. {@code color} is the colour of the text; 0 keeps the ink.
     */
    public record Item(Kind kind, Component text, int state, int color) {
        public Item(Kind kind, Component text, int state) { this(kind, text, state, 0); }

        public static Item text(Component text) { return new Item(Kind.TEXT, text, 0); }

        public static Item note() { return new Item(Kind.NOTE, Component.empty(), 0); }
    }

    public record Section(Component header, List<Item> items) {}

    private final List<Section> sections = new ArrayList<>();
    private Component meta = Component.empty();
    private boolean notice;
    private int bottom = BUTTONS;

    /** Room kept free under the body; the journal's buttons by default. */
    public MissionPaper bottom(int room) {
        bottom = room;
        return this;
    }

    /** The height of a paper {@code w} wide that holds everything without squeezing. */
    public int naturalHeight(Font font, int w) {
        return 59 + headLines(font, w) * 13 + height(font, w, new Squeeze(0F)) + bottom;
    }

    private int headLines(Font font, int w) {
        return Math.min(JournalArt.wrap(font, meta, w - 82, JournalArt.BODY).size(), notice ? 4 : 2);
    }

    public MissionPaper meta(Component text, boolean isNotice) {
        meta = text;
        notice = isNotice;
        return this;
    }

    public MissionPaper section(Component header, List<Item> items) {
        sections.add(new Section(header, items));
        return this;
    }

    /** Paper, decorations, brush and title. */
    public static void sheet(GuiGraphics g, Font font, int x, int y, int w, int h, Component title, boolean mask) {
        sheet(g, font, x, y, w, h, title, mask, 1F);
    }

    public static void sheet(GuiGraphics g, Font font, int x, int y, int w, int h, Component title, boolean mask,
                             float castleAlpha) {
        JournalArt.slice(g, "ui/parchment_journal.png", x, y, w, h, 60, 60, 60, 60);
        g.setColor(1F, 1F, 1F, 0.55F);
        if (mask) JournalArt.image(g, "ui/parchment_mask_small.png", x + w - 105, y + 8, 95, 120);
        g.setColor(1F, 1F, 1F, castleAlpha);
        JournalArt.image(g, "ui/parchment_castle_small.png", x + w - 93, y + h - 71, 85, 63);
        g.setColor(1F, 1F, 1F, 1F);
        if (title != null) {
            JournalArt.slice(g, "ui/title_brush.png", x + 8, y + 8, Math.min(w - 26, 236), 48, 60, 4, 80, 4);
            JournalArt.title(g, font, title, x + 34, y + 30, Math.min(w - 90, 190), 1F, -3F, false);
        }
    }

    /**
     * Draws the body inside the paper at (x, y, w, h). {@code header} and {@code flame} name the section textures and
     * {@code headerColor} its text. Returns how far it can scroll. {@code clip} turns a box of art pixels into the scissor.
     */
    public int body(GuiGraphics g, Font font, int x, int y, int w, int h, String header, String flame, int headerColor,
                    int scroll, Clip clip) {
        int top = y + 58;
        // Stops before the mask of the corner.
        List<FormattedCharSequence> head = JournalArt.wrap(font, meta, w - 82, JournalArt.BODY);
        for (int i = 0; i < head.size() && i < (notice ? 4 : 2); i++, top += 13)
            JournalArt.text(g, font, head.get(i), x + 24, top, JournalArt.BODY, notice ? NOTICE : META, false);
        top += 1;
        int room = y + h - bottom - top;
        Squeeze measure = new Squeeze(0F);
        int natural = height(font, w, measure);
        float ratio = measure.available == 0 ? 0F : Math.max(0F, Math.min(1F, (natural - room) / (float) measure.available));
        int max = Math.max(0, height(font, w, new Squeeze(ratio)) - room);
        clip.scissor(x, top, w, room);
        content(g, font, x, top - Math.min(scroll, max), w, new Squeeze(ratio), header, flame, headerColor);
        g.disableScissor();
        if (max > 0) {
            if (scroll > 0) JournalArt.text(g, font, Component.literal("▲"), x + w - 20, top, JournalArt.BODY, META, false);
            if (scroll < max) JournalArt.text(g, font, Component.literal("▼"), x + w - 20, top + room - 10, JournalArt.BODY, META, false);
        }
        return max;
    }

    @FunctionalInterface
    public interface Clip {
        void scissor(int x, int y, int w, int h);
    }

    /** Shares what is missing among all the gaps, in proportion to what each one can give up. */
    private static final class Squeeze {
        private final float ratio;
        private int available;

        private Squeeze(float ratio) { this.ratio = ratio; }

        /** The size of a gap that is {@code normal} with room to spare and {@code least} without. */
        int gap(int normal, int least) {
            int before = Math.round(available * ratio);
            available += normal - least;
            return normal - (Math.round(available * ratio) - before);
        }
    }

    /** Same walk as {@link #content}, so that the measure and the drawing cannot drift apart. */
    private int height(Font font, int w, Squeeze squeeze) {
        int total = 0, after = 0;
        for (Section section : sections) {
            total += after + squeeze.gap(28, 25);
            for (Item item : section.items()) total += switch (item.kind()) {
                case TEXT -> lines(font, item.text(), w - 46, squeeze);
                case OBJECTIVE -> lines(font, item.text(), w - 70, squeeze) + squeeze.gap(3, 1);
                case SP -> squeeze.gap(22, 19);
                case MEDAL -> squeeze.gap(34, 30);
                case PAWS -> squeeze.gap(PAW_ROW, PAW_ROW);
                case NOTE -> squeeze.gap(NOTE_ROW, NOTE_ROW);
                case EMBLEM -> squeeze.gap(EMBLEM_ROW, EMBLEM_ROW);
            };
            after = section == sections.get(sections.size() - 1) ? 0 : squeeze.gap(3, 0);
        }
        return total;
    }

    private static int lines(Font font, Component text, int width, Squeeze squeeze) {
        int total = 0;
        for (int i = JournalArt.wrap(font, text, width, JournalArt.BODY).size(); i > 0; i--) total += squeeze.gap(13, 12);
        return total;
    }

    private void content(GuiGraphics g, Font font, int x, int y, int w, Squeeze squeeze, String header, String flame,
                         int headerColor) {
        for (Section section : sections) {
            Component name = section.header();
            int width = Math.max(180, Math.round(font.width(name) * JournalArt.BODY) + 110);
            JournalArt.slice(g, header, x + 16, y, Math.min(width, w - 32), 24, 40, 2, 100, 2);
            JournalArt.text(g, font, name, x + 46, y + 9, JournalArt.BODY, headerColor, true);
            y += squeeze.gap(28, 25);
            for (Item item : section.items()) {
                switch (item.kind()) {
                    case TEXT -> {
                        for (var row : JournalArt.wrap(font, item.text(), w - 46, JournalArt.BODY)) {
                            JournalArt.text(g, font, row, x + 22, y, JournalArt.BODY, ink(item), false);
                            y += squeeze.gap(13, 12);
                        }
                    }
                    case OBJECTIVE -> {
                        JournalArt.region(g, "journal/objective_marker.png", x + 22, y - 4, 16, 16, item.state() * 16, 0, 16, 16);
                        for (var row : JournalArt.wrap(font, item.text(), w - 70, JournalArt.BODY)) {
                            JournalArt.text(g, font, row, x + 42, y, JournalArt.BODY, ink(item), false);
                            y += squeeze.gap(13, 12);
                        }
                        y += squeeze.gap(3, 1);
                    }
                    case SP -> {
                        JournalArt.image(g, flame, x + 22, y - 8, 20, 26);
                        JournalArt.text(g, font, item.text(), x + 48, y + 1, JournalArt.LARGE, SP, false);
                        y += squeeze.gap(22, 19);
                    }
                    case MEDAL -> {
                        JournalArt.region(g, "forms/medal_shikai.png", x + 20, y - 8, 40, 39, 352, 0, 176, 172);
                        JournalArt.text(g, font, JournalArt.wrap(font, item.text(), w - 90, JournalArt.BODY).get(0),
                                x + 64, y + 8, JournalArt.BODY, INK, false);
                        y += squeeze.gap(34, 30);
                    }
                    case PAWS -> {
                        paws(g, font, x + 22, y, w - 44, item);
                        y += squeeze.gap(PAW_ROW, PAW_ROW);
                    }
                    case NOTE -> {
                        JournalArt.image(g, "npc/rukia_note.png", x + 22 + (w - 44 - 198) / 2, y - 3, 198, 120);
                        y += squeeze.gap(NOTE_ROW, NOTE_ROW);
                    }
                    case EMBLEM -> {
                        // The sealed sword's emblem is a 38x38 cell whose art starts one pixel down.
                        JournalArt.region(g, "hud/emblem/asauchi_sealed.png", x + 20, y - 3, 25, 25, 0, 1, 37, 37);
                        JournalArt.text(g, font, item.text(), x + 48, y + 3, JournalArt.LARGE, SP, false);
                        y += squeeze.gap(EMBLEM_ROW, EMBLEM_ROW);
                    }
                }
            }
            if (section != sections.get(sections.size() - 1)) y += squeeze.gap(3, 0);
        }
    }

    private static int ink(Item item) {
        return item.color() == 0 ? INK : item.color();
    }

    /** Three paw prints, the count and what is still missing, on a band in the colour of the state. */
    private static void paws(GuiGraphics g, Font font, int x, int y, int w, Item item) {
        int done = item.state(), needed = StatusData.SHUNPO_REQUIRED_DODGES;
        int color = done < needed ? NOTICE : SP;
        g.fill(x - 6, y - 6, x + w, y + 56, 0x1A000000 | color & 0xFFFFFF);
        g.fill(x - 6, y - 6, x - 3, y + 56, color);
        for (int i = 0; i < needed; i++)
            JournalArt.region(g, "npc/paw.png", x + 6 + i * 40, y + 1, 35, 30, i < done ? 0 : 14, 0, 14, 12);
        Component count = Component.literal(done + "/" + needed);
        JournalArt.text(g, font, count, x + w - 10 - font.width(count) * 4F, y + 4, 4F, color, false);
        JournalArt.text(g, font, item.text(), x + 6, y + 37, JournalArt.LARGE, color, false);
    }
}
