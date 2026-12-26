package com.bleachmod.client.hud;

import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.GuiLayout;
import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import org.jetbrains.annotations.Nullable;

/** The hud_status panel at the size the player picked. Whatever sits around the panel asks here where it ends. */
public final class StatusPanel {
    private StatusPanel() {
    }

    @Nullable
    public static GuiLayout layout() {
        var layout = GuiLayouts.get("hud_status");
        return layout == null ? null : layout.resized(ClientVisualConfig.HUD_SIZE.get() / 100F);
    }

    @Nullable
    public static LayoutGeometry.Placement place(int screenWidth, int screenHeight) {
        var layout = layout();
        return layout == null ? null : LayoutGeometry.place(layout, screenWidth, screenHeight);
    }

    /** Right edge in GUI pixels, 0 without the panel. */
    public static int right(int screenWidth, int screenHeight) {
        var layout = layout();
        return layout == null ? 0 : right(layout, screenWidth, screenHeight);
    }

    public static int right(GuiLayout layout, int screenWidth, int screenHeight) {
        var placement = LayoutGeometry.place(layout, screenWidth, screenHeight);
        return (int) Math.ceil(placement.x() + placement.width(layout));
    }

    /** Lower edge in GUI pixels, 0 without the panel. */
    public static int bottom(int screenWidth, int screenHeight) {
        var layout = layout();
        if (layout == null) return 0;
        var placement = LayoutGeometry.place(layout, screenWidth, screenHeight);
        return (int) Math.ceil(placement.y() + placement.height(layout));
    }

    /** Share of the screen width the panel takes, in percent. */
    public static int widthPercent(int screenWidth, int screenHeight) {
        var layout = layout();
        return layout == null ? 0
                : Math.round(LayoutGeometry.place(layout, screenWidth, screenHeight).width(layout) * 100 / screenWidth);
    }
}
