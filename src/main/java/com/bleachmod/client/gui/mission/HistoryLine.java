package com.bleachmod.client.gui.mission;

import com.bleachmod.common.quest.QuestTimeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;

/** Draws the rails, points and names of a story arc. Positions come ready; panning is done by the caller. */
public final class HistoryLine {
    /** Size of the canvas in art pixels. */
    public static final int WIDTH = 342, HEIGHT = 350;

    private static final ResourceLocation ORB = LineArt.gui("missions/node_orb.png");
    private static final ResourceLocation FLAME = LineArt.gui("missions/node_flame.png");
    private static final ResourceLocation SIDE = LineArt.gui("missions/node_side.png");
    private static final ResourceLocation LOCK = LineArt.gui("forms/lock.png");

    /** Rail layers from the outline to the core; each is this far from the centre line. */
    private static final int[] HALF = {3, 2, 1, 0};
    private static final int[] LIT = {0xFF021026, 0xFF0B62C8, 0xFF38D8FF, 0xFFE6FCFF};
    private static final int[] DARK = {0xFF050B18, 0xFF27384F, 0xFF44586F, 0xFF44586F};
    private static final int[] SIDE_LIT = {0xFF0A0618, 0xFF4A3A80, 0xFFB79BFF, 0xFFE9DEFF};
    private static final int[] SIDE_DARK = {0xFF0A0618, 0xFF2A2148, 0xFF5A4E80, 0xFF5A4E80};
    private static final int DASH = 9, DASH_PERIOD = 14;
    /** Length of the slanted step into a branch, on the main line and into a side mission. */
    private static final int STEP = 34, SIDE_STEP = 18;

    private HistoryLine() {}

    /** A rail between two points: indexes into the node list, -1 for a rail that enters from the left or leaves to the right. */
    public record Rail(int from, int to, boolean open, boolean side) {}

    public static void draw(GuiGraphics g, Font font, List<MissionNode> nodes, List<Rail> rails, String selectedKey) {
        if (nodes.isEmpty()) return;
        RenderSystem.enableBlend();
        int main = mainRow(nodes, rails);
        // Layer by layer over every rail, so that the joins stay clean; closed ones first.
        g.drawManaged(() -> {
            for (int layer = 0; layer < HALF.length; layer++)
                for (int pass = 0; pass < 4; pass++)
                    for (Rail rail : rails)
                        if (rail.side() == (pass >= 2) && rail.open() == (pass % 2 == 1)) rail(g, nodes, rail, main, layer);
        });
        for (MissionNode node : nodes)
            if (!LineArt.outside(node, WIDTH)) point(g, font, node, selectedKey);
        for (int i = 0; i < nodes.size(); i++) {
            MissionNode node = nodes.get(i);
            if (LineArt.outside(node, WIDTH)) continue;
            int width = LineArt.room(nodes, node, 112, 20);
            // A name between the two slants of a fork has to be narrow.
            if (forks(nodes, rails, i)) width = Math.min(width, 66);
            LineArt.name(g, font, node, 31, 30, width, WIDTH);
        }
    }

    /** The row of the line itself: where the rail from outside arrives, else the first point. */
    private static int mainRow(List<MissionNode> nodes, List<Rail> rails) {
        for (Rail rail : rails) {
            if (rail.from() < 0 && rail.to() >= 0) return nodes.get(rail.to()).y();
            if (rail.to() < 0 && rail.from() >= 0) return nodes.get(rail.from()).y();
        }
        return nodes.get(0).y();
    }

    /** True when a rail leaves this point towards the side its name is on. */
    private static boolean forks(List<MissionNode> nodes, List<Rail> rails, int index) {
        MissionNode node = nodes.get(index);
        int direction = node.label() == MissionNode.Label.ABOVE ? -1 : 1;
        for (Rail rail : rails) {
            int other = rail.from() == index ? rail.to() : rail.to() == index ? rail.from() : -1;
            if (other >= 0 && (nodes.get(other).y() - node.y()) * direction > 0) return true;
        }
        return false;
    }

    private static void rail(GuiGraphics g, List<MissionNode> nodes, Rail rail, int main, int layer) {
        int half = HALF[layer];
        int color = (rail.side() ? rail.open() ? SIDE_LIT : SIDE_DARK : rail.open() ? LIT : DARK)[layer];
        MissionNode a = rail.from() < 0 ? null : nodes.get(rail.from());
        MissionNode b = rail.to() < 0 ? null : nodes.get(rail.to());
        if (a == null && b == null) return;
        if (a == null) {
            segment(g, 2, b.y(), b.x(), b.y(), half, color, rail.side());
        } else if (b == null) {
            segment(g, a.x(), a.y(), WIDTH - 2, a.y(), half, color, rail.side());
        } else if (a.y() == b.y()) {
            segment(g, a.x(), a.y(), b.x(), b.y(), half, color, rail.side());
        } else {
            // The slant sits next to the end that is on the main line; the rest runs level with the other one.
            boolean fromMain = rail.side() ? !a.side() : a.y() == main;
            boolean toMain = rail.side() ? !b.side() : b.y() == main;
            int step = Math.min(rail.side() ? SIDE_STEP : STEP, Math.abs(b.x() - a.x()) / 2) * Integer.signum(b.x() - a.x());
            if (fromMain) {
                segment(g, a.x(), a.y(), a.x() + step, b.y(), half, color, rail.side());
                segment(g, a.x() + step, b.y(), b.x(), b.y(), half, color, rail.side());
            } else if (toMain) {
                segment(g, a.x(), a.y(), b.x() - step, a.y(), half, color, rail.side());
                segment(g, b.x() - step, a.y(), b.x(), b.y(), half, color, rail.side());
            } else {
                segment(g, a.x(), a.y(), b.x(), b.y(), half, color, rail.side());
            }
        }
    }

    private static void segment(GuiGraphics g, int x0, int y0, int x1, int y1, int half, int color, boolean dashed) {
        // Level rails are cut at the edges of the area; slanted ones are short.
        if (y0 == y1) {
            x0 = Mth.clamp(x0, -60, WIDTH + 60);
            x1 = Mth.clamp(x1, -60, WIDTH + 60);
            if (x0 == x1) return;
        } else if (Math.max(x0, x1) < -60 || Math.min(x0, x1) > WIDTH + 60) {
            return;
        }
        int length = Math.round(Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0)));
        g.pose().pushPose();
        g.pose().translate(x0, y0 + 0.5F, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
        g.pose().translate(0, -0.5F, 0);
        if (!dashed) g.fill(0, -half, length + 1, half + 1, color);
        else for (int at = 0; at < length; at += DASH_PERIOD) g.fill(at, -half, Math.min(length, at + DASH), half + 1, color);
        g.pose().popPose();
    }

    private static void point(GuiGraphics g, Font font, MissionNode node, String selectedKey) {
        int x = node.x(), y = node.y();
        boolean done = node.state() == QuestTimeline.State.COMPLETED;
        boolean closed = node.state() == QuestTimeline.State.LOCKED;
        if (node.current()) g.blit(FLAME, x - 53, y - 34, 0F, 0F, 76, 57, 76, 57);
        if (node.side()) {
            g.blit(SIDE, x - 22, y - 22, closed ? 45F : 0F, 0F, 45, 45, 90, 45);
            if (closed) g.blit(LOCK, x - 7, y - 9, 14, 17, 0F, 0F, 30, 36, 30, 36);
            else LineArt.title(g, font, node.number(), x, y - 10, 1F);
        } else {
            if (!node.current()) g.blit(ORB, x - 23, y - 23, done ? 0F : closed ? 92F : 46F, 0F, 46, 46, 138, 46);
            LineArt.number(g, font, node, 0xFF76808E);
        }
        if (done) LineArt.check(g, x + 9, y + 8);
        LineArt.ring(g, node, selectedKey);
    }
}
