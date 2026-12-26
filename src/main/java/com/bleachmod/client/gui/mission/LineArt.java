package com.bleachmod.client.gui.mission;

import com.bleachmod.Reference;
import com.bleachmod.common.quest.QuestTimeline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** What the story line and the sword lines draw the same way: numbers, names, ticks and rings. */
final class LineArt {
    static final ResourceLocation CHECK = gui("journal/objective_marker.png");
    static final ResourceLocation RING = gui("missions/ring.png");

    private static final ResourceLocation TITLE = new ResourceLocation(Reference.MOD_ID, "title");
    /** The title font sits this far above the line it is drawn at, and its letters overlap this much. */
    private static final int TITLE_RISE = 9, TITLE_SPACING = -3;
    private static final float NAME_SCALE = 1.5F, LINE_STEP = 12.5F;
    private static final int NAME_BACK = 0xCD020817, NAME = 0xFFFFFFFF, NAME_NOW = 0xFFFFE066, NAME_LOCKED = 0xFF93A0B0;

    private LineArt() {}

    static ResourceLocation gui(String path) {
        return new ResourceLocation(Reference.MOD_ID, "textures/gui/" + path);
    }

    /** Far outside the canvas: not worth drawing. */
    static boolean outside(MissionNode node, int width) {
        return node.x() < -60 || node.x() > width + 60;
    }

    /** Text centred on {@code x} whose capitals start at {@code top}. */
    static void centred(GuiGraphics g, Font font, FormattedCharSequence text, float x, float top,
                        float scale, int color, boolean shadow) {
        g.pose().pushPose();
        g.pose().translate(Math.round(x * 2 - font.width(text) * scale) / 2F, top, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, 0, 0, color, shadow);
        g.pose().popPose();
    }

    /** The number of a point: the art font, or plain text in {@code locked} colour for a closed one. */
    static void number(GuiGraphics g, Font font, MissionNode node, int locked) {
        boolean closed = node.state() == QuestTimeline.State.LOCKED;
        String text = node.number();
        if (closed || "?".equals(text)) {
            centred(g, font, Component.literal(text).getVisualOrderText(), node.x(), node.y() - 7, 2F,
                    closed ? locked : NAME, true);
            return;
        }
        title(g, font, text, node.x() - 1, node.y() - 11, 1.1F);
    }

    static void title(GuiGraphics g, Font font, String text, float x, float top, float scale) {
        Component[] glyphs = new Component[text.length()];
        int width = 0;
        for (int i = 0; i < glyphs.length; i++) {
            glyphs[i] = Component.literal(String.valueOf(text.charAt(i))).withStyle(s -> s.withFont(TITLE));
            width += font.width(glyphs[i]) + TITLE_SPACING;
        }
        g.pose().pushPose();
        g.pose().translate(x - width * scale / 2F, top + TITLE_RISE * scale, 0);
        g.pose().scale(scale, scale, 1F);
        int cursor = 0;
        for (Component glyph : glyphs) {
            g.drawString(font, glyph, cursor, 0, 0xFFFFFFFF, false);
            cursor += font.width(glyph) + TITLE_SPACING;
        }
        g.pose().popPose();
    }

    static void check(GuiGraphics g, int x, int y) {
        g.blit(CHECK, x, y, 16F, 0F, 16, 16, 48, 16);
    }

    /** A thin light ring around the chosen point, when the flame is not already on it. */
    static void ring(GuiGraphics g, MissionNode node, String selectedKey) {
        if (node.current() || node.key().isEmpty() || !node.key().equals(selectedKey)) return;
        g.blit(RING, node.x() - 26, node.y() - 26, node.side() ? 52F : 0F, 0F, 52, 52, 104, 52);
    }

    /** The widest a name may be before it reaches the next one of the same row. */
    static int room(List<MissionNode> nodes, MissionNode node, int most, int gap) {
        int width = most;
        for (MissionNode other : nodes)
            if (other != node && other.label() == node.label() && Math.abs(other.y() - node.y()) < 30)
                width = Math.min(width, Math.abs(other.x() - node.x()) - gap);
        return Math.max(56, width);
    }

    /**
     * The name of a point on its dark patch, up to three lines.
     *
     * @param below from the centre of the point to the first line, for names under it
     * @param above from the centre of the point to the end of the last line, for names over it
     * @param width widest a line may be, in art pixels
     */
    static void name(GuiGraphics g, Font font, MissionNode node, int below, int above, int width, int canvas) {
        List<FormattedCharSequence> lines = font.split(node.name(), (int) (width / NAME_SCALE));
        while (lines.size() > 3 && width < 168) {
            width += 12;
            lines = font.split(node.name(), (int) (width / NAME_SCALE));
        }
        int count = Math.min(3, lines.size());
        if (count == 0) return;
        float widest = 0;
        for (int i = 0; i < count; i++) widest = Math.max(widest, font.width(lines.get(i)) * NAME_SCALE);
        int half = Mth.ceil(widest / 2F) + 5;
        int x = node.x();
        // Nudge a name at the edge back inside; only a little, so it does not stick while the map moves.
        if (x >= 0 && x <= canvas) x += Mth.clamp(Mth.clamp(x, half, canvas - half) - x, -16, 16);
        int top = switch (node.label()) {
            case BELOW -> node.y() + below;
            case BELOW_LOW -> node.y() + below + 46;
            case ABOVE -> node.y() - above - 12 * count;
        };
        g.fill(x - half, top - 4, x + half, top + 12 * count + 1, NAME_BACK);
        int color = node.current() ? NAME_NOW : node.state() == QuestTimeline.State.LOCKED ? NAME_LOCKED : NAME;
        for (int i = 0; i < count; i++) centred(g, font, lines.get(i), x, top + i * LINE_STEP, NAME_SCALE, color, true);
    }
}
