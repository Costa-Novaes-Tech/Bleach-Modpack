package com.bleachmod.client.gui;

import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ChooseFirstZanpakutoC2S;
import com.bleachmod.common.progression.PriceTable;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Inner World (phase 1.4 g): the one-time choice of the first Zanpakuto. Vanilla widgets and the existing sword icons only.
 * Selecting an option then clicking confirm twice within {@link #CONFIRM_MILLIS} sends the choice; closing costs nothing.
 * The server re-validates everything ({@link FirstZanpakutoChoice#choose}).
 */
public final class FirstZanpakutoScreen extends Screen {
    private static final long CONFIRM_MILLIS = 3000L;
    private static final int PANEL_W = 300, SLOT = 56, GAP = 12;

    private final Screen parent;
    private String selected = "";
    private boolean armed;
    private long armedAt;
    private Button confirm;

    public FirstZanpakutoScreen(Screen parent) {
        super(Component.translatable("screen.bleachmod.first_zanpakuto.title"));
        this.parent = parent;
    }

    private int panelLeft() { return (width - PANEL_W) / 2; }
    private int panelTop() { return Math.max(8, height / 2 - 120); }
    private int slotLeft(int index) {
        int total = FirstZanpakutoChoice.OPTIONS.size() * SLOT + (FirstZanpakutoChoice.OPTIONS.size() - 1) * GAP;
        return (width - total) / 2 + index * (SLOT + GAP);
    }
    private int slotTop() { return panelTop() + 34; }

    @Override
    protected void init() {
        int y = panelTop() + 236 - 28;
        confirm = addRenderableWidget(Button.builder(Component.translatable("screen.bleachmod.first_zanpakuto.choose"), b -> onConfirm())
                .bounds(panelLeft() + 12, y, 134, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.bleachmod.first_zanpakuto.back"), b -> onClose())
                .bounds(panelLeft() + PANEL_W - 146, y, 134, 20).build());
        confirm.active = !selected.isEmpty();
    }

    private void onConfirm() {
        if (selected.isEmpty()) return;
        if (armed && Util.getMillis() - armedAt <= CONFIRM_MILLIS) {
            NetworkHandler.sendToServer(new ChooseFirstZanpakutoC2S(selected));
            onClose();
        } else {
            armed = true;
            armedAt = Util.getMillis();
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public void tick() {
        if (armed && Util.getMillis() - armedAt > CONFIRM_MILLIS) armed = false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) for (int i = 0; i < FirstZanpakutoChoice.OPTIONS.size(); i++) {
            int x = slotLeft(i), y = slotTop();
            if (mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT) {
                String identity = FirstZanpakutoChoice.OPTIONS.get(i).identity();
                if (!identity.equals(selected)) armed = false;
                selected = identity;
                if (confirm != null) confirm.active = true;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int left = panelLeft(), top = panelTop();
        g.fill(left, top, left + PANEL_W, top + 236, 0xEE12101A);
        g.renderOutline(left, top, PANEL_W, 236, 0xFF6E5CA8);
        g.drawCenteredString(font, title, width / 2, top + 10, 0xF4D35E);
        g.drawCenteredString(font, Component.translatable("screen.bleachmod.first_zanpakuto.subtitle"), width / 2, top + 22, 0xBDB5CA);

        for (int i = 0; i < FirstZanpakutoChoice.OPTIONS.size(); i++) {
            var option = FirstZanpakutoChoice.OPTIONS.get(i);
            int x = slotLeft(i), y = slotTop();
            boolean picked = option.identity().equals(selected);
            boolean hover = mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT;
            g.fill(x, y, x + SLOT, y + SLOT, picked ? 0xFF3A2E66 : hover ? 0xFF2A2442 : 0xFF1C182B);
            g.renderOutline(x, y, SLOT, SLOT, picked ? 0xFFF4D35E : 0xFF6E5CA8);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + (SLOT - 32) / 2f, y + 6, 0);
            pose.scale(2f, 2f, 1f);
            g.renderItem(new ItemStack(FirstZanpakutoChoice.sword(option)), 0, 0);
            pose.popPose();
            g.drawCenteredString(font, Component.translatable("item.bleachmod." + option.identity()), x + SLOT / 2, y + SLOT - 14, 0xFFFFFF);
        }

        int textTop = slotTop() + SLOT + 10, textWidth = PANEL_W - 24;
        if (selected.isEmpty()) {
            drawLines(g, Component.translatable("screen.bleachmod.first_zanpakuto.pick"), left + 12, textTop, textWidth, 0xBDB5CA);
        } else {
            int cost = PriceTable.form(selected, "shikai");
            Component name = Component.translatable("item.bleachmod." + selected);
            int y = textTop;
            y = drawLines(g, Component.translatable("screen.bleachmod.first_zanpakuto.unique"), left + 12, y, textWidth, 0xF4D35E);
            y = drawLines(g, Component.translatable("screen.bleachmod.first_zanpakuto.mastery_zero", name), left + 12, y + 3, textWidth, 0xDDDDDD);
            y = drawLines(g, Component.translatable("screen.bleachmod.first_zanpakuto.asauchi_stays"), left + 12, y + 3, textWidth, 0xDDDDDD);
            y = drawLines(g, cost >= 0 ? Component.translatable("screen.bleachmod.first_zanpakuto.shikai_cost", cost)
                    : Component.translatable("screen.bleachmod.first_zanpakuto.shikai_free"), left + 12, y + 3, textWidth, 0x9BE8A0);
            if (armed) drawLines(g, Component.translatable("screen.bleachmod.first_zanpakuto.confirm_hint", name), left + 12, y + 8, textWidth, 0xF4D35E);
        }
        if (confirm != null) confirm.setMessage(Component.translatable(armed
                ? "screen.bleachmod.first_zanpakuto.confirm" : "screen.bleachmod.first_zanpakuto.choose"));
        super.render(g, mouseX, mouseY, partialTick);
    }

    private int drawLines(GuiGraphics g, Component text, int x, int y, int width, int color) {
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(text, width);
        for (var line : lines) { g.drawString(font, line, x, y, color, false); y += font.lineHeight; }
        return y;
    }

    /** QA capture only (InnerWorldQaBootstrap): selects an option as a click on its slot would. */
    void qaSelect(String identity) {
        if (!identity.equals(selected)) armed = false;
        selected = identity;
        if (confirm != null) confirm.active = true;
    }

    /** QA capture only: presses the confirm button. */
    void qaConfirm() { onConfirm(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
