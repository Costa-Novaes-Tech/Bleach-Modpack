package com.bleachmod.client.comfort;

import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.hud.StatusPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.Locale;

/** The five visual comfort options (RV-6), with vanilla widgets so keyboard and narrator work. */
public final class VisualComfortScreen extends Screen {
    private static final String KEY = "options.bleachmod.comfort.";
    private static final int WIDTH = 220, ROW = 24;
    private final Screen parent;

    public VisualComfortScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    @Override protected void init() {
        int x = (width - WIDTH) / 2, y = 30;
        addRenderableWidget(CycleButton.<VisualComfort.FlashMode>builder(mode -> text("flashes." + name(mode)))
                .withValues(VisualComfort.FlashMode.values())
                .withInitialValue(ClientVisualConfig.FLASHES.get())
                .withTooltip(mode -> Tooltip.create(text("flashes.tooltip")))
                .create(x, y, WIDTH, 20, text("flashes"), (button, value) -> ClientVisualConfig.FLASHES.set(value)));
        var shake = new ShakeSlider(x, y + ROW);
        shake.setTooltip(Tooltip.create(text("shake.tooltip")));
        addRenderableWidget(shake);
        addRenderableWidget(CycleButton.<Boolean>builder(reduced -> text(reduced ? "motion.reduced" : "motion.full"))
                .withValues(Boolean.FALSE, Boolean.TRUE)
                .withInitialValue(ClientVisualConfig.REDUCE_MOTION.get())
                .withTooltip(value -> Tooltip.create(text("motion.tooltip")))
                .create(x, y + 2 * ROW, WIDTH, 20, text("motion"), (button, value) -> ClientVisualConfig.REDUCE_MOTION.set(value)));
        addRenderableWidget(CycleButton.onOffBuilder(ClientVisualConfig.HIT_PAUSE.get())
                .withTooltip(value -> Tooltip.create(text("hit_pause.tooltip")))
                .create(x, y + 3 * ROW, WIDTH, 20, text("hit_pause"), (button, value) -> ClientVisualConfig.HIT_PAUSE.set(value)));
        addRenderableWidget(CycleButton.<VisualComfort.AreaWarning>builder(style -> text("area." + name(style)))
                .withValues(VisualComfort.AreaWarning.values())
                .withInitialValue(ClientVisualConfig.AREA_WARNING.get())
                .withTooltip(style -> Tooltip.create(text("area.tooltip")))
                .create(x, y + 4 * ROW, WIDTH, 20, text("area"), (button, value) -> ClientVisualConfig.AREA_WARNING.set(value)));
        var size = new HudSizeSlider(x, y + 5 * ROW);
        size.setTooltip(Tooltip.create(text("hud_size.tooltip")));
        addRenderableWidget(size);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x, height - 28, WIDTH, 20).build());
    }

    private static Component text(String key) { return Component.translatable(KEY + key); }
    private static String name(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }

    /** The two guarantees are on screen, not only in tooltips; the narrator reads them with the title. */
    @Override public Component getNarrationMessage() {
        return CommonComponents.joinForNarration(super.getNarrationMessage(), text("note.area"), text("note.flashes"));
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        int y = 30 + 6 * ROW + 4;
        for (String note : new String[]{"note.area", "note.flashes"}) {
            for (FormattedCharSequence line : font.split(text(note), Math.min(width - 20, 320))) {
                graphics.drawCenteredString(font, line, width / 2, y, 0xA0A0A0);
                y += font.lineHeight + 1;
            }
        }
        super.render(graphics, mouseX, mouseY, partial);
    }

    @Override public void removed() { ClientVisualConfig.SPEC.save(); }

    @Override public void onClose() { minecraft.setScreen(parent); }

    private static final class ShakeSlider extends AbstractSliderButton {
        ShakeSlider(int x, int y) {
            super(x, y, WIDTH, 20, CommonComponents.EMPTY, ClientVisualConfig.SHAKE.get() / 100.0);
            updateMessage();
        }
        private int percent() { return (int) Math.round(value * 100); }
        @Override protected void updateMessage() {
            setMessage(Component.translatable(KEY + "shake", percent()));
        }
        @Override protected void applyValue() { ClientVisualConfig.SHAKE.set(percent()); }
    }

    /** Shows the share of this screen the panel takes, which is what the player sees. */
    private final class HudSizeSlider extends AbstractSliderButton {
        private static final int MIN = ClientVisualConfig.HUD_SIZE_MIN, SPAN = ClientVisualConfig.HUD_SIZE_MAX - MIN;

        HudSizeSlider(int x, int y) {
            super(x, y, WIDTH, 20, CommonComponents.EMPTY, (ClientVisualConfig.HUD_SIZE.get() - MIN) / (double) SPAN);
            updateMessage();
        }
        @Override protected void updateMessage() {
            setMessage(Component.translatable(KEY + "hud_size", StatusPanel.widthPercent(VisualComfortScreen.this.width, VisualComfortScreen.this.height)));
        }
        // AbstractSliderButton writes the message before the value is applied.
        @Override protected void applyValue() {
            ClientVisualConfig.HUD_SIZE.set(MIN + (int) Math.round(value * SPAN));
            updateMessage();
        }
    }
}
