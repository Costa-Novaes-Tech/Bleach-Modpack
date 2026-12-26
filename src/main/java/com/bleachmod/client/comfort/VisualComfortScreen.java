package com.bleachmod.client.comfort;

import com.bleachmod.client.BleachTextures;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.ArtScreen;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.mission.JournalArt;
import com.bleachmod.client.hud.StatusPanel;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.Locale;

/**
 * The six visual comfort options (RV-6), with a picture and an explanation of the one in focus.
 * Layout: gui_layouts/visual_comfort.json. Saved when the screen closes; works without a world.
 */
public final class VisualComfortScreen extends ArtScreen {
    private static final String KEY = "options.bleachmod.comfort.";
    /** Rows, top to bottom: element "row{i}". */
    private static final String[] OPTIONS = {"flashes", "shake", "motion", "hit_pause", "area", "hud_size"};
    private static final int FLASHES = 0, SHAKE = 1, MOTION = 2, PAUSE = 3, AREA = 4, SIZE = 5;
    private static final int BAR_X = 14, BAR_W = 418, STEP = 5;
    private static final int WHITE = 0xFFFFFFFF, DIM = 0xFF8F9BAA;
    /** Cells of 416x236, two columns: combat, impact lines, spark, street, the two warning circles, the standing figure. */
    private static final ResourceLocation PREVIEW = JournalArt.gui("comfort/preview.png");
    private static final int COMBAT = 0, LINES = 1, SPARK = 2, STREET = 3, CIRCLE = 4, CIRCLE_CONTRAST = 5, FIGURE = 6;

    private final Screen parent;
    /** The option the picture and the paper are about. */
    private int shown;
    private int dragging = -1;
    private int jitter;

    public VisualComfortScreen(Screen parent) {
        super(Component.translatable(KEY + "title"), "visual_comfort");
        this.parent = parent;
    }

    @Override
    protected void init() {
        for (int i = 0; i < OPTIONS.length; i++) {
            int option = i;
            target("row" + i, () -> narration(option), () -> {
                click();
                cycle(option);
                narrate();
            });
        }
        target("done", () -> CommonComponents.GUI_DONE, () -> {
            click();
            onClose();
        });
        focus("row" + shown);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private Component narration(int option) {
        return switch (option) {
            case FLASHES -> CommonComponents.optionNameValue(text("flashes"), text("flashes." + name(ClientVisualConfig.FLASHES.get())));
            case SHAKE -> text("shake", ClientVisualConfig.REDUCE_MOTION.get() ? 0 : ClientVisualConfig.SHAKE.get());
            case MOTION -> CommonComponents.optionNameValue(text("motion"), text(ClientVisualConfig.REDUCE_MOTION.get() ? "motion.reduced" : "motion.full"));
            case PAUSE -> CommonComponents.optionNameValue(text("hit_pause"), Component.translatable(ClientVisualConfig.HIT_PAUSE.get() ? "gui.yes" : "gui.no"));
            case AREA -> CommonComponents.optionNameValue(text("area"), text("area." + name(ClientVisualConfig.AREA_WARNING.get())));
            default -> text("hud_size", StatusPanel.widthPercent(width, height));
        };
    }

    /** The two guarantees are on screen; the narrator reads them with the title. */
    @Override
    public Component getNarrationMessage() {
        return CommonComponents.joinForNarration(super.getNarrationMessage(), text("note.area"), text("note.flashes"));
    }

    // ---- what the controls do ----

    @Override
    protected void onAction(String action) {
        if ("done".equals(action)) {
            onClose();
            return;
        }
        String[] parts = action.split(":");
        switch (parts[0]) {
            case "flashes" -> {
                ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.valueOf(parts[1].toUpperCase(Locale.ROOT)));
                focus("row" + FLASHES);
            }
            case "motion" -> {
                ClientVisualConfig.REDUCE_MOTION.set("reduced".equals(parts[1]));
                focus("row" + MOTION);
            }
            case "pause" -> {
                ClientVisualConfig.HIT_PAUSE.set("on".equals(parts[1]));
                focus("row" + PAUSE);
            }
            case "area" -> {
                ClientVisualConfig.AREA_WARNING.set(VisualComfort.AreaWarning.valueOf(parts[1].toUpperCase(Locale.ROOT)));
                focus("row" + AREA);
            }
            default -> { }
        }
    }

    /** Enter or Space: the next value. */
    private void cycle(int option) {
        switch (option) {
            case SHAKE -> setShake(ClientVisualConfig.SHAKE.get() >= 100 ? 0 : ClientVisualConfig.SHAKE.get() + STEP);
            case SIZE -> setSize(ClientVisualConfig.HUD_SIZE.get() >= ClientVisualConfig.HUD_SIZE_MAX
                    ? ClientVisualConfig.HUD_SIZE_MIN : ClientVisualConfig.HUD_SIZE.get() + STEP);
            default -> move(option, 1, true);
        }
    }

    /** Left and right walk the buttons of a row; Enter goes round them. */
    private void move(int option, int direction, boolean wrap) {
        switch (option) {
            case FLASHES -> ClientVisualConfig.FLASHES.set(next(VisualComfort.FlashMode.values(), ClientVisualConfig.FLASHES.get(), direction, wrap));
            case MOTION -> ClientVisualConfig.REDUCE_MOTION.set(wrap ? !ClientVisualConfig.REDUCE_MOTION.get() : direction > 0);
            case PAUSE -> ClientVisualConfig.HIT_PAUSE.set(wrap ? !ClientVisualConfig.HIT_PAUSE.get() : direction < 0);
            case AREA -> ClientVisualConfig.AREA_WARNING.set(next(VisualComfort.AreaWarning.values(), ClientVisualConfig.AREA_WARNING.get(), direction, wrap));
            default -> { }
        }
    }

    private static <E extends Enum<E>> E next(E[] values, E current, int direction, boolean wrap) {
        int index = current.ordinal() + direction;
        return values[wrap ? Math.floorMod(index, values.length) : Math.max(0, Math.min(values.length - 1, index))];
    }

    @Override
    protected boolean adjust(String id, int direction, boolean fine) {
        if (!id.startsWith("row")) return false;
        int option = id.charAt(3) - '0';
        int step = direction * (fine ? 1 : STEP);
        if (option == SHAKE) setShake(ClientVisualConfig.SHAKE.get() + step);
        else if (option == SIZE) setSize(ClientVisualConfig.HUD_SIZE.get() + step);
        else move(option, direction, false);
        narrate();
        return true;
    }

    /** Locked at zero while motion is reduced; a change shakes the picture for a moment. */
    private void setShake(int value) {
        if (ClientVisualConfig.REDUCE_MOTION.get()) return;
        int next = Math.max(0, Math.min(100, value));
        if (next == ClientVisualConfig.SHAKE.get()) return;
        ClientVisualConfig.SHAKE.set(next);
        jitter = 6;
    }

    private void setSize(int value) {
        ClientVisualConfig.HUD_SIZE.set(Math.max(ClientVisualConfig.HUD_SIZE_MIN, Math.min(ClientVisualConfig.HUD_SIZE_MAX, value)));
    }

    private void slide(int option, double mouseX) {
        var placement = placement();
        int[] box = box("row" + option);
        if (placement == null || box == null) return;
        double x = (mouseX - placement.x()) / placement.scale() - box[0] - BAR_X - 4;
        double ratio = Math.max(0, Math.min(1, x / (BAR_W - 8)));
        if (option == SHAKE) setShake((int) Math.round(ratio * 100));
        else setSize(ClientVisualConfig.HUD_SIZE_MIN
                + (int) Math.round(ratio * (ClientVisualConfig.HUD_SIZE_MAX - ClientVisualConfig.HUD_SIZE_MIN)));
    }

    private int rowAt(double mouseX, double mouseY) {
        for (int i = 0; i < OPTIONS.length; i++) if (inside("row" + i, mouseX, mouseY) != null) return i;
        return -1;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        int row = rowAt(mouseX, mouseY);
        if (row >= 0 && dragging < 0) focus("row" + row);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt(mouseX, mouseY);
        if (button == 0 && row >= 0) {
            focus("row" + row);
            double[] at = inside("row" + row, mouseX, mouseY);
            if ((row == SHAKE || row == SIZE) && at[1] >= 22) {
                dragging = row;
                slide(row, mouseX);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging < 0 || button != 0) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        slide(dragging, mouseX);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging < 0 || button != 0) return super.mouseReleased(mouseX, mouseY, button);
        dragging = -1;
        narrate();
        return true;
    }

    @Override
    public void tick() {
        if (jitter > 0) jitter--;
    }

    // ---- drawing ----

    @Override
    public void renderBackground(GuiGraphics graphics) {
        cover(graphics, BleachTextures.CONFIRM_BG, BleachTextures.CONFIRM_BG_W, BleachTextures.CONFIRM_BG_H, 0x8C030711);
    }

    @Override
    protected LayoutContext context() {
        String focused = focusedId();
        if (focused != null && focused.startsWith("row")) shown = focused.charAt(3) - '0';
        var context = new LayoutContext()
                .text("title", text("title.short"))
                .flag("blank_title", blankTitle())
                .flag("flashes_" + name(ClientVisualConfig.FLASHES.get()), true)
                .flag(ClientVisualConfig.REDUCE_MOTION.get() ? "motion_reduced" : "motion_full", true)
                .flag(ClientVisualConfig.HIT_PAUSE.get() ? "pause_on" : "pause_off", true)
                .flag("area_" + name(ClientVisualConfig.AREA_WARNING.get()), true)
                .flag("done_focused", "done".equals(focused))
                .painter("preview", (g, w, h) -> paintPreview(g, w, h))
                .painter("paper", (g, w, h) -> paintPaper(g, w));
        for (int i = 0; i < OPTIONS.length; i++) {
            int option = i;
            context.painter("row" + i, (g, w, h) -> paintRow(g, w, h, option, option == shown && !"done".equals(focused)));
        }
        return context;
    }

    private static Component label(int option) {
        return text(option == SHAKE ? "shake.name" : option == SIZE ? "hud_size.name" : OPTIONS[option]);
    }

    private void paintRow(GuiGraphics g, int w, int h, int option, boolean active) {
        g.fill(0, 0, w, h, active ? 0xAA0A2350 : 0x82030A1C);
        frame(g, 0, 0, w, h, active ? 0xFFA8E6FF : 0xFF1E6FB8, 1);
        JournalArt.text(g, font, label(option), 12, 10, JournalArt.BODY, active ? 0xFFFFE066 : 0xFFD8E6F5, true);
        if (option != SHAKE && option != SIZE) return;
        boolean locked = option == SHAKE && ClientVisualConfig.REDUCE_MOTION.get();
        Component value = option == SHAKE ? locked ? text("shake.reduced") : text("shake.value", ClientVisualConfig.SHAKE.get())
                : text("hud_size.value", StatusPanel.widthPercent(width, height));
        JournalArt.text(g, font, value, w - 12 - font.width(value) * JournalArt.BODY, 10, JournalArt.BODY, locked ? DIM : WHITE, true);
        float ratio = option == SHAKE ? locked ? 0F : ClientVisualConfig.SHAKE.get() / 100F
                : (ClientVisualConfig.HUD_SIZE.get() - ClientVisualConfig.HUD_SIZE_MIN)
                / (float) (ClientVisualConfig.HUD_SIZE_MAX - ClientVisualConfig.HUD_SIZE_MIN);
        JournalArt.slice(g, "forms/progress_bar.png", BAR_X, 29, BAR_W, 19, 10, 6, 10, 6);
        if (ratio > 0) JournalArt.image(g, "forms/progress_fill_shikai.png", BAR_X + 4, 34, Math.round((BAR_W - 8) * ratio), 9);
        int knob = BAR_X + 4 + Math.round((BAR_W - 8) * ratio);
        g.fill(knob - 7, 25, knob + 7, 51, 0xFF060A12);
        g.fill(knob - 5, 27, knob + 5, 49, locked ? 0xFF5E6878 : active ? WHITE : 0xFFC9D6E6);
        g.fill(knob - 1, 31, knob + 1, 45, 0xFF1E3A66);
    }

    private void paintPreview(GuiGraphics g, int w, int h) {
        boolean still = ClientVisualConfig.REDUCE_MOTION.get();
        int shift = 0;
        if (shown == SHAKE && jitter > 0 && !still && ClientVisualConfig.SHAKE.get() > 0)
            shift = Math.max(1, Math.round(3 * ClientVisualConfig.SHAKE.get() / 100F)) * (jitter % 2 == 0 ? 1 : -1);
        g.pose().pushPose();
        g.pose().translate(shift, 0, 0);
        if (shown == AREA) {
            cell(g, STREET, 1F);
            cell(g, ClientVisualConfig.AREA_WARNING.get() == VisualComfort.AreaWarning.HIGH_CONTRAST ? CIRCLE_CONTRAST : CIRCLE, 1F);
            cell(g, FIGURE, 1F);
        } else {
            cell(g, COMBAT, 1F);
            if (shown == FLASHES) {
                // A still picture: it shows the strength and never blinks.
                VisualComfort.FlashMode mode = ClientVisualConfig.FLASHES.get();
                cell(g, LINES, mode.strength());
                g.fill(0, 0, w, h, Math.round(255 * .62F * mode.strength()) << 24 | 0xFFFFFF);
            } else if (shown == MOTION && !still) cell(g, LINES, .7F);
            cell(g, SPARK, 1F);
            if (shown == SIZE) paintPanel(g);
        }
        g.pose().popPose();
    }

    private static void cell(GuiGraphics g, int index, float alpha) {
        if (alpha <= 0) return;
        RenderSystem.enableBlend();
        g.setColor(1F, 1F, 1F, alpha);
        g.blit(PREVIEW, 0, 0, 416, 236, (index % 2) * 416, (index / 2) * 236, 416, 236, 832, 944);
        g.setColor(1F, 1F, 1F, 1F);
    }

    /** The status panel at the share of the screen it takes in play, with its measure. */
    private void paintPanel(GuiGraphics g) {
        int percent = StatusPanel.widthPercent(width, height);
        int w = 416 * percent / 100;
        JournalArt.image(g, "hud/status_panel.png", 5, 5, w, Math.round(w * 118F / 480F));
        int y = 65;
        g.fill(5, y, 5 + w, y + 2, 0xFFFFE066);
        g.fill(5, y - 4, 7, y + 6, 0xFFFFE066);
        g.fill(3 + w, y - 4, 5 + w, y + 6, 0xFFFFE066);
        g.fill(5, y + 8, 39, y + 25, 0xD70A0614);
        JournalArt.text(g, font, Component.literal(percent + "%"), 8, y + 12, JournalArt.BODY, 0xFFFFE066, true);
    }

    private void paintPaper(GuiGraphics g, int w) {
        JournalArt.text(g, font, label(shown), 26, 22, 2.4F, 0xFF8B1A1A, false);
        g.fill(26, 45, w - 26, 47, 0xFFB08B57);
        int y = 51;
        for (FormattedCharSequence line : JournalArt.wrap(font, text(OPTIONS[shown] + ".tooltip"), w - 56, JournalArt.LARGE)) {
            JournalArt.text(g, font, line, 26, y, JournalArt.LARGE, 0xFF3A2A1C, false);
            y += 18;
        }
        for (String note : new String[]{"area", "flashes"}) {
            boolean applies = OPTIONS[shown].equals(note);
            for (FormattedCharSequence line : JournalArt.wrap(font, text("note." + note), w - 52, JournalArt.BODY)) {
                JournalArt.text(g, font, line, 26, y + 4, JournalArt.BODY, applies ? 0xFF8B1A1A : 0xFF6B5540, false);
                y += 14;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void removed() {
        ClientVisualConfig.SPEC.save();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
