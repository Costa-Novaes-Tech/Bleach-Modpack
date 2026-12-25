package com.bleachmod.client.gui;


import com.bleachmod.common.network.s2c.StoryToastS2C;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class StoryToastManager {
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> render(graphics, width, height);

    private static Component title = Component.empty();
    private static Component subtitle = Component.empty();
    private static StoryToastS2C.ToastType type = StoryToastS2C.ToastType.START;
    private static long untilMs;
    private static final java.util.ArrayDeque<StoryToastS2C> pending = new java.util.ArrayDeque<>();
    public static void clear() { pending.clear(); untilMs = 0; }

    private StoryToastManager() {
    }

    public static void show(StoryToastS2C msg) {
        if (System.currentTimeMillis() < untilMs) {
            if (pending.size() < 8) pending.addLast(msg);
            return;
        }
        Quest quest = QuestRegistry.getQuest(msg.questId());
        Component questName = quest == null ? Component.literal(msg.questId()) : Component.translatable(quest.getTitle());
        type = msg.type();
        title = switch (msg.type()) {
            case START -> Component.translatable("toast.bleachmod.quest.start");
            case OBJECTIVE -> Component.translatable("toast.bleachmod.quest.objective");
            case COMPLETE -> Component.translatable("toast.bleachmod.quest.complete");
            case FAIL -> Component.translatable("toast.bleachmod.quest.fail");
            case CLAIM -> Component.translatable("toast.bleachmod.quest.claim");
        };
        subtitle = questName;
        untilMs = System.currentTimeMillis() + 3500L;
    }

    /** Bottom of the stamina bar in the hud_status art (stamina bar at y 144, 8 tall), plus a small margin. */
    private static final int STATUS_ART_BOTTOM = 156;

    /** Kept for callers that only know the width: places the toast as if the status panel were absent. */
    public static void render(GuiGraphics graphics, int width) { render(graphics, width, -1); }

    public static void render(GuiGraphics graphics, int width, int height) {
        if (System.currentTimeMillis() > untilMs) {
            if (pending.isEmpty()) return;
            show(pending.removeFirst());
        }
        Minecraft mc = Minecraft.getInstance();
        int toastW = Math.min(280, width - 16);
        int x = (width - toastW) / 2, y = 8;
        // The status panel (top left) and the quest tracker (top right) share the top band: centred there, the toast
        // covered the bar percentages and the tracker. With the status panel on screen it goes right below it, on the left.
        var status = height > 0 && statusPanelShown(mc) ? com.bleachmod.client.gui.layout.GuiLayouts.get("hud_status") : null;
        if (status != null) {
            var placement = com.bleachmod.client.gui.layout.LayoutGeometry.place(status, width, height);
            x = Math.max(8, (int) placement.x());
            y = (int) (placement.y() + STATUS_ART_BOTTOM * placement.scale()) + 4;
            toastW = Math.min(toastW, Math.max(160, width / 2 - x - 12));
        }
        var lines = mc.font.split(subtitle, toastW - 40);
        int toastH = 30 + Math.min(2, lines.size()) * 11;
        int accent = type == StoryToastS2C.ToastType.FAIL ? 0xFFE07B7B : 0xFFE8C547;
        graphics.fill(x, y, x + toastW, y + toastH, 0xF0171321);
        graphics.fill(x, y, x + 3, y + toastH, accent);
        String mark = switch (type) {
            case START -> ">";
            case OBJECTIVE, COMPLETE -> "+";
            case FAIL -> "!";
            case CLAIM -> "*";
        };
        graphics.drawString(mc.font, mark, x + 12, y + 12, accent, false);
        graphics.drawString(mc.font, mc.font.plainSubstrByWidth(title.getString(), toastW - 40), x + 30, y + 9, accent, false);
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            graphics.drawString(mc.font, lines.get(i), x + 30, y + 23 + i * 11, 0xFFF2E9C8, false);
    }

    private static boolean statusPanelShown(Minecraft mc) {
        // A conversation hides the panel: centred at the top, the notice stays clear of the speaker.
        return mc.player != null && !(mc.screen instanceof ConversationScreen) && com.bleachmod.common.data.PlayerCapability.get(mc.player)
                .map(d -> d.isDataLoaded() && d.getStatus().hasCreatedCharacter()).orElse(false);
    }
}
