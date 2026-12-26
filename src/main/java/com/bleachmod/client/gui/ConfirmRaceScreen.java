package com.bleachmod.client.gui;

import com.bleachmod.client.BleachTextures;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.gui.layout.ArtScreen;
import com.bleachmod.client.gui.layout.GuiTextures;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutRenderer;
import com.bleachmod.client.gui.mission.JournalArt;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Origin choice is a local preview; creation is confirmed in the appearance editor. Layout: gui_layouts/race_select.json,
 * one canvas per card (card and button under it). Locked origins take the focus, to be read, and do nothing.
 */
public class ConfirmRaceScreen extends ArtScreen {
    private static final String KEY = "screen.bleachmod.class_select.";
    /** Also the order of the columns of origins.png. */
    private static final String[] CLASSES = {"shinigami", "hollow", "quincy", "fullbringer"};
    /** Row 0: the portraits; row 1: the same, faded, for locked origins. */
    private static final ResourceLocation ART = JournalArt.gui("character/origins.png");
    private static final ResourceLocation FRAME = JournalArt.gui("character/portrait_frame.png");
    private static final ResourceLocation FRAME_LOCKED = JournalArt.gui("character/portrait_frame_locked.png");
    private static final ResourceLocation NAME_FONT = new ResourceLocation("bleachmod", "title");
    private static final ResourceLocation NAME_FONT_LOCKED = new ResourceLocation("bleachmod", "title_dim");
    private static final float ZOOM = .03F;

    private final float[] emphasis = new float[CLASSES.length];
    private long lastFrame = Util.getMillis();
    private int hovered = -1;

    public ConfirmRaceScreen() {
        super(Component.translatable("screen.bleachmod.confirm_race"), "race_select");
    }

    private static boolean open(int card) {
        return card == 0 || card == 2;
    }

    @Override
    protected void init() {
        // The portraits are paintings drawn smaller than their pixels: smooth them.
        minecraft.getTextureManager().getTexture(ART).setFilter(true, false);
        for (int i = 0; i < CLASSES.length; i++) {
            int card = i;
            target("card" + i, () -> narration(card), () -> choose(card));
        }
    }

    private Component narration(int card) {
        return CommonComponents.joinForNarration(Component.translatable(KEY + CLASSES[card]),
                Component.translatable(KEY + (open(card) ? "available" : "locked")),
                Component.translatable(KEY + CLASSES[card] + ".desc"));
    }

    private void choose(int card) {
        if (!open(card)) return;
        click();
        minecraft.setScreen(new CharacterAppearanceScreen(CLASSES[card], true));
    }

    /** The card under the mouse or with the keyboard focus, or -1. */
    private int shown() {
        if (hovered >= 0) return hovered;
        String focused = focusedId();
        return focused != null && focused.startsWith("card") ? focused.charAt(4) - '0' : -1;
    }

    private int cardAt(double mouseX, double mouseY) {
        for (int i = 0; i < CLASSES.length; i++) if (inside("card" + i, mouseX, mouseY) != null) return i;
        return -1;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (cardAt(mouseX, mouseY) >= 0) focus(null);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int card = cardAt(mouseX, mouseY);
        if (button == 0 && card >= 0) {
            choose(card);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void onAction(String action) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        hovered = cardAt(mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics graphics) {
        cover(graphics, BleachTextures.CONFIRM_BG, BleachTextures.CONFIRM_BG_W, BleachTextures.CONFIRM_BG_H, 0x85030711);
    }

    @Override
    protected LayoutContext context() {
        long now = Util.getMillis();
        float delta = Math.min(100, now - lastFrame) / 1000F;
        lastFrame = now;
        int shown = shown();
        var context = new LayoutContext().text("title", title).flag("blank_title", blankTitle())
                .painter("band", (graphics, w, h) -> paintBand(graphics, w, shown));
        for (int i = 0; i < CLASSES.length; i++) {
            int card = i;
            float aim = card == shown && open(card) ? 1F : 0F;
            emphasis[i] = VisualComfort.reducedMotion() ? 0F : emphasis[i] + (aim - emphasis[i]) * (1F - (float) Math.exp(-14F * delta));
            context.painter("card" + i, (graphics, w, h) -> paintCard(graphics, w, card, card == shown));
        }
        return context;
    }

    private void paintCard(GuiGraphics g, int width, int card, boolean highlighted) {
        boolean open = open(card);
        int height = 310;
        g.pose().pushPose();
        float zoom = 1F + emphasis[card] * ZOOM;
        g.pose().translate(width / 2F, height / 2F, 0);
        g.pose().scale(zoom, zoom, 1F);
        g.pose().translate(-width / 2F, -height / 2F, 0);
        g.fill(3, 4, width + 3, height + 4, 0x78000000);
        float light = open ? highlighted ? 1F : .78F : highlighted ? 1F : .74F;
        g.setColor(light, light, light, 1F);
        g.blit(ART, 8, 8, width - 16, height - 16, card * 392, open ? 0 : 572, 392, 572, 1568, 1144);
        g.setColor(1F, 1F, 1F, 1F);
        g.fillGradient(8, height - 98, width - 8, height - 8, 0x00030814, 0xF0030814);
        LayoutRenderer.drawSlice(g, open ? FRAME : FRAME_LOCKED, 0, 0, width, height, 56, 152, 56, 78);
        LayoutRenderer.drawTitle(g, font, Component.translatable(KEY + CLASSES[card])
                        .setStyle(Style.EMPTY.withFont(open ? NAME_FONT : NAME_FONT_LOCKED)),
                width / 2F, height - 32, width - 56, 1.1F, -3F, true);
        g.pose().popPose();
        if (highlighted && !open) frame(g, -3, -3, width + 6, height + 6, 0xFFA8E6FF, 2);
        paintChoice(g, open, highlighted);
    }

    /** The button under the card: red when highlighted, padlock when locked. */
    private void paintChoice(GuiGraphics g, boolean open, boolean highlighted) {
        int x = 8, y = 318, w = 198, h = 32;
        // Cells: normal, hover, selected, completed, locked.
        int cell = !open ? 4 : highlighted ? 2 : 0;
        LayoutRenderer.drawSliceCell(g, JournalArt.gui("journal/quest_row.png"), cell, 5, x, y, w, h, 14, 10, 30, 10);
        Component label = Component.translatable(KEY + (open ? "available" : "locked"));
        float scale = Math.min(JournalArt.LARGE, (w - 40F) / font.width(label));
        float text = font.width(label) * scale, centre = x + w / 2F - (open ? 0 : 9);
        JournalArt.text(g, font, label, centre - text / 2F, y + h / 2F - 3.5F * scale, scale, open ? 0xFFFFFFFF : 0xFFA7B0BD, true);
        if (!open) {
            var lock = GuiTextures.get(JournalArt.gui("forms/lock.png"));
            g.blit(lock.location(), Math.round(centre + text / 2F) + 6, y + h / 2 - 8, 14, 16, 0, 0,
                    lock.width(), lock.height(), lock.width(), lock.height());
        }
    }

    /** What the highlighted origin is; with none, the invitation. */
    private void paintBand(GuiGraphics g, int width, int shown) {
        Component text = shown >= 0 ? Component.translatable(KEY + CLASSES[shown] + ".desc")
                : Component.translatable(KEY + "eyebrow_line", Component.translatable(KEY + "subtitle"));
        List<FormattedCharSequence> lines = JournalArt.wrap(font, text, 640, JournalArt.LARGE);
        int top = lines.size() > 1 ? 27 : 37;
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            JournalArt.text(g, font, lines.get(i), width / 2F - font.width(lines.get(i)) * JournalArt.LARGE / 2F,
                    top + i * 20, JournalArt.LARGE, 0xFFF2F6FF, true);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
