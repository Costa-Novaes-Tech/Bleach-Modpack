package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.progression.PathModel;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.text.NumberFormat;
import java.util.Locale;

/** The row of tabs every menu shares: missions, character, the power of the race and the guide. */
public final class MenuTabs {
    public static final int MISSIONS = 0, CHARACTER = 1, POWER = 2, GUIDE = 3;
    private static final String[] KEYS = {"missions", "character", "power", "guide"};

    private MenuTabs() {}

    public static void context(LayoutContext context, int selected, PlayerData data) {
        for (int i = 0; i < KEYS.length; i++) {
            Component closed = closed(i, data);
            context.text("tab" + i + "_name", name(i, data)).text("tab" + i + "_tip", closed)
                    .flag("tab" + i + "_on", i == selected).flag("tab" + i + "_open", closed.getString().isEmpty());
        }
    }

    private static Component name(int tab, PlayerData data) {
        String key = "screen.bleachmod.tab." + KEYS[tab];
        String own = data == null ? "" : key + "." + data.getCharacter().getRace();
        return Component.translatable(tab == POWER && net.minecraft.client.resources.language.I18n.exists(own) ? own : key);
    }

    /** Why a tab cannot be opened yet; empty when it can. */
    private static Component closed(int tab, PlayerData data) {
        if (tab == GUIDE) return Component.translatable("screen.bleachmod.tab.guide.closed");
        if (tab == POWER && PathModel.build(data).isEmpty()) return Component.translatable("screen.bleachmod.tab.power.closed");
        return Component.empty();
    }

    /** Opens the tab of a "tab:n" action. False when the action is something else. */
    public static boolean open(String action, int selected) {
        if (!action.startsWith("tab:")) return false;
        int tab = Integer.parseInt(action.substring(4));
        if (tab == selected) return true;
        switch (tab) {
            case MISSIONS -> Minecraft.getInstance().setScreen(new JournalScreen());
            case CHARACTER -> Minecraft.getInstance().setScreen(new CharacterScreen());
            case POWER -> Minecraft.getInstance().setScreen(new ZanpakutoPathScreen());
            default -> { }
        }
        return true;
    }

    /** A number with the thousands mark of the player's language. */
    public static String number(double value) {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag(language.replace('_', '-'))).format(Math.floor(value));
    }
}
