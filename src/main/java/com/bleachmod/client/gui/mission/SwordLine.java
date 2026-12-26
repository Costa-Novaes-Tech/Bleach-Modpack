package com.bleachmod.client.gui.mission;

import com.bleachmod.common.quest.QuestTimeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

/** Draws the questline of a Zanpakuto with the shape of the sword itself: a blade that turns into petals, a seam being sewn. */
public final class SwordLine {
    /** Size of the canvas in art pixels. */
    public static final int WIDTH = 360, HEIGHT = 350;

    private static final ResourceLocation SENBON_NODE = art("senbonzakura/node"), BENI_NODE = art("benihime/node");
    private static final ResourceLocation HILT = art("senbonzakura/hilt"), BLADE = art("senbonzakura/blade");
    private static final ResourceLocation SHARDS = art("senbonzakura/shards"), TRAIL = art("senbonzakura/trail");
    private static final ResourceLocation PETALS = art("senbonzakura/petals");
    private static final ResourceLocation SEAM_CLOSED = art("benihime/seam_closed"), SEAM_OPEN = art("benihime/seam_open");
    private static final ResourceLocation THREAD = art("benihime/thread"), NEEDLE = art("benihime/needle");

    /** Node sheet: cells for done, open, now and locked, with the point at (53, 43). */
    private static final int CELL_W = 106, CELL_H = 86, CELL_X = 53, CELL_Y = 43;
    /** Where the four points of the approved pictures are. */
    private static final int[] SENBON_X = {64, 144, 224, 302}, SENBON_Y = {162, 162, 170, 146};
    private static final int[] BENI_X = {44, 136, 226, 302};
    private static final int BENI_Y = 160, BLADE_Y = 96, SEAM_END = 344;

    /** Loose petals: the first ones float over the whole canvas, the rest leave the tip of the blade. */
    private static final int LOOSE = 60, ADRIFT = 44;
    private static final float[] PETAL_X = new float[LOOSE], PETAL_Y = new float[LOOSE];
    private static final float[] SPEED = new float[LOOSE], PHASE = new float[LOOSE];
    private static final int[] SHAPE = new int[LOOSE];

    static {
        Random random = new Random(9);
        for (int i = 0; i < LOOSE; i++) {
            PETAL_X[i] = random.nextFloat() * 342;
            PETAL_Y[i] = random.nextFloat() * 320;
            SPEED[i] = 3 + random.nextFloat() * 7;
            PHASE[i] = random.nextFloat() * Mth.TWO_PI;
            SHAPE[i] = random.nextInt(24);
        }
    }

    private SwordLine() {}

    private static ResourceLocation art(String name) { return LineArt.gui("missions/" + name + ".png"); }

    /** True for the swords that have their own drawing. */
    public static boolean has(String identity) { return "senbonzakura".equals(identity) || "benihime".equals(identity); }

    /** Centre of point {@code index} of {@code count}, inside the canvas. */
    public static int[] position(String identity, int index, int count) {
        boolean senbon = "senbonzakura".equals(identity);
        int[] xs = senbon ? SENBON_X : BENI_X;
        float along = count < 2 ? 0.5F : index / (float) (count - 1);
        // More than four points need a little more room at both ends.
        int first = count > 4 ? xs[0] - (senbon ? 14 : 0) : xs[0];
        int last = count > 4 ? xs[3] + 12 : xs[3];
        if (count == 4) return new int[] {xs[index], senbon ? SENBON_Y[index] : BENI_Y};
        int x = Math.round(Mth.lerp(along, first, last));
        if (!senbon) return new int[] {x, BENI_Y};
        int at = Math.min(2, (int) (along * 3));
        return new int[] {x, Math.round(Mth.lerp(along * 3 - at, SENBON_Y[at], SENBON_Y[at + 1]))};
    }

    public static void draw(GuiGraphics g, Font font, String identity, List<MissionNode> nodes, String selectedKey, long millis) {
        if (!has(identity) || nodes.isEmpty()) return;
        RenderSystem.enableBlend();
        // How far the sword has come: the current mission, else the last one done. A point without key is the "?".
        int current = -1, lastDone = -1, next = -1;
        for (int i = 0; i < nodes.size(); i++) {
            MissionNode node = nodes.get(i);
            if (node.current() && current < 0) current = i;
            else if (node.state() == QuestTimeline.State.COMPLETED) lastDone = i;
            else if (next < 0 && !node.key().isEmpty()) next = i;
        }
        boolean full = current < 0 && next < 0 && lastDone >= 0;
        int reached = current >= 0 ? current : lastDone;
        boolean senbon = "senbonzakura".equals(identity);
        if (senbon) blade(g, full ? WIDTH - 12 : reached < 0 ? 58 : Math.min(WIDTH - 12, nodes.get(reached).x() + 46), full, millis);
        else seam(g, full ? SEAM_END : reached < 0 ? 0 : Mth.clamp(nodes.get(reached).x(), 0, SEAM_END),
                current >= 0 ? nodes.get(current) : next >= 0 ? nodes.get(next) : null, millis);

        for (MissionNode node : nodes) {
            if (LineArt.outside(node, WIDTH)) continue;
            int x = node.x(), y = node.y();
            boolean done = node.state() == QuestTimeline.State.COMPLETED;
            int cell = node.current() ? 2 : done ? 0 : node.state() == QuestTimeline.State.LOCKED ? 3 : 1;
            g.blit(senbon ? SENBON_NODE : BENI_NODE, x - CELL_X, y - CELL_Y, cell * CELL_W, 0F, CELL_W, CELL_H, 4 * CELL_W, CELL_H);
            LineArt.number(g, font, node, senbon ? 0xFFB9A6D6 : 0xFFC79AA8);
            if (done) LineArt.check(g, x + (senbon ? 13 : 10), y + (senbon ? 14 : 9));
            LineArt.ring(g, node, selectedKey);
        }
        for (MissionNode node : nodes)
            if (!LineArt.outside(node, WIDTH))
                LineArt.name(g, font, node, senbon ? 45 : 35, senbon ? 44 : 34,
                        LineArt.room(nodes, node, senbon ? 72 : 84, 6), WIDTH);
    }

    /** Senbonzakura: the blade up to {@code tip}, and from there on it comes apart. */
    private static void blade(GuiGraphics g, int tip, boolean full, long millis) {
        float seconds = millis % 3_600_000L / 1000F;
        petals(g, 0, ADRIFT, tip, seconds);
        g.blit(HILT, 3, BLADE_Y - 19, 0F, 0F, 48, 39, 48, 39);
        int length = Math.min(320, tip - 51);
        if (length > 0) g.blit(BLADE, 51, BLADE_Y - 10, 0F, 0F, length, 21, 320, 21);
        if (!full) g.blit(SHARDS, tip, BLADE_Y - 8, 0F, 0F, Math.min(72, WIDTH - tip), 18, 72, 18);
        // The two halves of the cloud drift against each other.
        int width = Math.min(188, WIDTH - (tip - 28));
        for (int layer = 0; layer < 2; layer++) {
            float side = layer == 0 ? 1 : -1;
            g.pose().pushPose();
            g.pose().translate(side * Mth.sin(seconds * 1.1F) * 2F, side * Mth.sin(seconds * 0.8F) * 2.5F, 0);
            g.blit(TRAIL, tip - 28, BLADE_Y - 60, 0F, layer * 132, width, 132, 188, 264);
            g.pose().popPose();
        }
        petals(g, ADRIFT, LOOSE, tip, seconds);
    }

    /** All the loose petals of a range in one draw call. */
    private static void petals(GuiGraphics g, int from, int to, int tip, float seconds) {
        g.flush();
        RenderSystem.setShaderTexture(0, PETALS);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        Matrix4f pose = g.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = from; i < to; i++) {
            float x, y;
            if (i < ADRIFT) {
                x = (PETAL_X[i] + seconds * SPEED[i]) % 342;
                y = 30 + (PETAL_Y[i] + seconds * SPEED[i] * 1.3F) % 316 + Mth.sin(seconds + PHASE[i]) * 3;
            } else {
                float travel = (PETAL_X[i] + seconds * SPEED[i] * 2) % 150;
                x = tip - 10 + travel;
                y = BLADE_Y + Mth.sin(travel * 0.05F) * 20 + Mth.sin(seconds * 0.7F + PHASE[i]) * (6 + travel * 0.12F);
            }
            int px = Math.round(x), py = Math.round(y);
            if (px > WIDTH - 5) continue;
            float u = SHAPE[i] % 6 * 5 / 30F, v = SHAPE[i] / 6 * 4 / 16F;
            buffer.vertex(pose, px, py, 0).uv(u, v).endVertex();
            buffer.vertex(pose, px, py + 4, 0).uv(u, v + 4 / 16F).endVertex();
            buffer.vertex(pose, px + 5, py + 4, 0).uv(u + 5 / 30F, v + 4 / 16F).endVertex();
            buffer.vertex(pose, px + 5, py, 0).uv(u + 5 / 30F, v).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    /** Benihime: sewn shut up to {@code sewn}, still open after it, the needle at the mission being worked on. */
    private static void seam(GuiGraphics g, int sewn, MissionNode needle, long millis) {
        int top = BENI_Y - 23;
        if (sewn > 0) g.blit(SEAM_CLOSED, 0, top, 0F, 0F, sewn, 47, SEAM_END, 47);
        if (sewn < SEAM_END) g.blit(SEAM_OPEN, sewn, top, 0F, 0F, SEAM_END - sewn, 47, SEAM_END, 47);
        if (needle == null || LineArt.outside(needle, WIDTH)) return;
        int frame = (int) (millis / 160 % 8);
        int x = needle.x(), y = needle.y();
        // Near the right edge the needle leans the other way.
        if (x + 104 <= WIDTH) {
            g.blit(THREAD, x - 4, y - 108, frame * 100, 0F, 100, 108, 800, 108);
            g.blit(NEEDLE, x + 30, y - 116, 0F, 0F, 74, 90, 74, 90);
        } else {
            g.blit(THREAD, x - 96, y - 108, 100, 108, (frame + 1) * 100, 0F, -100, 108, 800, 108);
            g.blit(NEEDLE, x - 104, y - 116, 74, 90, 74F, 0F, -74, 90, 74, 90);
        }
    }
}
