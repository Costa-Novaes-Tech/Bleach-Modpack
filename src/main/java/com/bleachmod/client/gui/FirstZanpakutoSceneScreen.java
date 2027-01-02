package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.cinematic.FirstZanpakutoSceneClient;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * The scene between the first meditation passing and the choice screen (ticks 0 to 144). A screen only so that movement,
 * look and clicks rest while it plays; the world stays visible behind it. Closing it for any reason costs nothing: the
 * choice stays pending on the server.
 */
public final class FirstZanpakutoSceneScreen extends Screen {
    /** The player's own inner world seen through the slit: 420x264, drawn three times larger in the design. */
    private static final ResourceLocation INNER_WORLD = Reference.id("textures/gui/zanpakuto/alma.png");
    private static final int DARK_WATER = 0x030716;

    private final boolean reduced;
    private int ticks, interrupted = -1;
    private float health = -1;
    private boolean ready, finished;
    private net.minecraft.world.level.Level level;

    public FirstZanpakutoSceneScreen(boolean reduced) {
        super(Component.translatable("screen.bleachmod.first_zanpakuto.title"));
        this.reduced = reduced;
    }

    /** The server offered the choice; it opens when the scene ends. */
    public void choiceReady() { ready = true; }

    public float time(float partial) { return Math.min(ticks + partial, FirstZanpakutoTimeline.length(reduced)); }

    /** 1 while playing, falling to 0 during an interruption. */
    public float alpha(float partial) {
        return interrupted < 0 ? 1 : FirstZanpakutoTimeline.interruptAlpha(ticks - interrupted + partial);
    }

    @Override
    protected void init() {
        if (level == null && minecraft.player != null) {
            level = minecraft.level;
            health = minecraft.player.getHealth() + minecraft.player.getAbsorptionAmount();
        }
    }

    @Override
    public void tick() {
        var player = minecraft.player;
        if (player == null || minecraft.level != level) { minecraft.setScreen(null); return; }
        ticks++;
        float now = player.getHealth() + player.getAbsorptionAmount();
        if (interrupted < 0 && (!player.isAlive() || now < health || player.hurtTime > 0)) interrupted = ticks;
        health = now;
        if (interrupted >= 0) {
            if (ticks - interrupted >= FirstZanpakutoTimeline.INTERRUPT_FADE) minecraft.setScreen(null);
        } else if (ticks >= FirstZanpakutoTimeline.length(reduced)) finish();
    }

    private void finish() {
        if (finished) return;
        finished = true;
        if (!ClientVisualConfig.ZANPAKUTO_SCENE_SEEN.get()) {
            ClientVisualConfig.ZANPAKUTO_SCENE_SEEN.set(true);
            ClientVisualConfig.ZANPAKUTO_SCENE_SEEN.save();
        }
        minecraft.setScreen(ready ? FirstZanpakutoScreen.afterScene() : null);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        boolean skipKey = key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ESCAPE;
        if (interrupted < 0 && FirstZanpakutoTimeline.maySkip(ClientVisualConfig.ZANPAKUTO_SCENE_SEEN.get(), skipKey)) finish();
        return true;
    }

    @Override public boolean mouseClicked(double x, double y, int button) { return true; }

    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void removed() { FirstZanpakutoSceneClient.release(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float t = time(partial), alpha = alpha(partial);
        if (reduced) {
            g.fill(0, 0, width, height, argb(FirstZanpakutoTimeline.darkness(t, true) * alpha, DARK_WATER));
            return;
        }
        switch (FirstZanpakutoTimeline.phase(t, false)) {
            case SILENCE -> vignette(g, width, height, .75F * FirstZanpakutoTimeline.darkness(t, false) * alpha);
            case SLIT -> {
                vignette(g, width, height, .75F * alpha);
                slit(g, FirstZanpakutoTimeline.slit(t), alpha);
            }
            case FALL -> {
                // The water comes in over the open slit instead of cutting to it.
                if (t - FirstZanpakutoTimeline.SLIT_END < 6) {
                    vignette(g, width, height, .75F * alpha);
                    slit(g, 1, alpha);
                }
                SceneFrames.fall(g, width, height, t - FirstZanpakutoTimeline.SLIT_END, alpha);
            }
            case ARRIVAL -> SceneFrames.arrival(g, width, height, t - FirstZanpakutoTimeline.FALL_END, alpha);
            default -> SceneFrames.cards(g, width, height, t - FirstZanpakutoTimeline.ARRIVAL_END, alpha);
        }
    }

    private static int argb(float alpha, int rgb) { return (int) (FirstZanpakutoTimeline.clamp(alpha) * 255) << 24 | rgb; }

    static void vignette(GuiGraphics g, int width, int height, float strength) {
        g.flush();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder buffer = colorQuads();
        int columns = 16, rows = 10;
        for (int i = 0; i < columns; i++) for (int j = 0; j < rows; j++) {
            int[][] corners = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
            for (int[] c : corners) {
                float x = c[0] * 2F / columns - 1, y = c[1] * 2F / rows - 1;
                float a = FirstZanpakutoTimeline.clamp(((float) Math.hypot(x, y * .9F) - .45F) * 2 * strength);
                buffer.vertex(m, c[0] * width / (float) columns, c[1] * height / (float) rows, 0)
                        .color(3, 5, 16, (int) (Math.min(.98F, a) * 255)).endVertex();
            }
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static BufferBuilder colorQuads() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        return buffer;
    }

    /** Lens opening across the screen (design: 1260x792, center row 404, half height up to 150), stepped like pixel art. */
    private void slit(GuiGraphics g, float open, float alpha) {
        if (open <= 0) return;
        g.flush();
        int columns = 210;
        float unit = height / 792F, center = 404 * unit, step = 4 * unit;
        float[] half = new float[columns];
        for (int i = 0; i < columns; i++) {
            float x = (i + .5F) * 2 / columns - 1;
            half[i] = Mth.floor(150 * open * (1 - (float) Math.pow(Math.abs(x), 2.2)) / 4) * step;
        }
        float column = width / (float) columns;
        Matrix4f m = g.pose().last().pose();

        // Cyan light around the lens, then the inner world inside it, then the white rim.
        BufferBuilder buffer = colorQuads();
        for (int i = 0; i < columns; i++) {
            float x0 = i * column, x1 = x0 + column, h = half[i];
            fade(buffer, m, x0, x1, center - h, center - h - 34 * unit * open, 16, 168, 255, .85F * alpha);
            fade(buffer, m, x0, x1, center + h, center + h + 34 * unit * open, 16, 168, 255, .85F * alpha);
        }
        BufferUploader.drawWithShader(buffer.end());

        // The texture covers the screen, keeping its shape.
        float scale = Math.max(width / 420F, height / 264F), w = 420 * scale, h = 264 * scale;
        float left = (width - w) / 2, top = Math.max(height - h, Math.min(0, center - 360F / 792 * h));
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, INNER_WORLD);
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < columns; i++) {
            float x0 = i * column, x1 = x0 + column, y0 = center - half[i], y1 = center + half[i];
            if (y1 <= y0) continue;
            float u0 = (x0 - left) / w, u1 = (x1 - left) / w, v0 = (y0 - top) / h, v1 = (y1 - top) / h;
            buffer.vertex(m, x0, y0, 0).uv(u0, v0).endVertex();
            buffer.vertex(m, x0, y1, 0).uv(u0, v1).endVertex();
            buffer.vertex(m, x1, y1, 0).uv(u1, v1).endVertex();
            buffer.vertex(m, x1, y0, 0).uv(u1, v0).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);

        buffer = colorQuads();
        float rim = 4 * unit;
        for (int i = 0; i < columns; i++) {
            float x0 = i * column, x1 = x0 + column;
            float previous = half[Math.max(0, i - 1)], next = half[Math.min(columns - 1, i + 1)];
            // The rim joins neighbouring steps so the edge never breaks.
            float low = Math.min(half[i], Math.min(previous, next));
            for (int side = -1; side <= 1; side += 2) {
                float outer = center + side * (half[i] + rim / 2), inner = center + side * (Math.max(0, low) - rim / 2);
                fade(buffer, m, x0, x1, outer, outer + side * 12 * unit, 16, 236, 255, .8F * alpha);
                flat(buffer, m, x0, x1, Math.min(inner, outer), Math.max(inner, outer), 240, 254, 255, alpha);
            }
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.disableBlend();
    }

    private static void flat(BufferBuilder b, Matrix4f m, float x0, float x1, float y0, float y1, int r, int g, int blue, float a) {
        int alpha = (int) (a * 255);
        b.vertex(m, x0, y0, 0).color(r, g, blue, alpha).endVertex();
        b.vertex(m, x0, y1, 0).color(r, g, blue, alpha).endVertex();
        b.vertex(m, x1, y1, 0).color(r, g, blue, alpha).endVertex();
        b.vertex(m, x1, y0, 0).color(r, g, blue, alpha).endVertex();
    }

    /** A strip with full alpha at {@code from} and none at {@code to}, wound the same way whichever is higher. */
    private static void fade(BufferBuilder b, Matrix4f m, float x0, float x1, float from, float to, int r, int g, int blue, float a) {
        float top = Math.min(from, to), bottom = Math.max(from, to);
        int alpha = (int) (a * 255), atTop = from == top ? alpha : 0, atBottom = from == bottom ? alpha : 0;
        b.vertex(m, x0, top, 0).color(r, g, blue, atTop).endVertex();
        b.vertex(m, x0, bottom, 0).color(r, g, blue, atBottom).endVertex();
        b.vertex(m, x1, bottom, 0).color(r, g, blue, atBottom).endVertex();
        b.vertex(m, x1, top, 0).color(r, g, blue, atTop).endVertex();
    }
}
