package com.bleachmod.client.gui;

import com.bleachmod.client.hud.PathTracker;
import com.bleachmod.client.hud.ZanpakutoHud;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.evolution.FormNames;
import com.bleachmod.common.progression.BankaiEraGate;
import com.bleachmod.common.progression.PathModel;
import com.bleachmod.common.progression.PathModel.PathEntry;
import com.bleachmod.common.progression.PathModel.State;
import com.bleachmod.common.technique.TechniqueProgression;
import net.minecraft.network.chat.Component;

/** Names and short/long texts of {@link PathEntry} rows, shared by the character screen and the tracker HUD. */
public final class PathTexts {
    private PathTexts() {}

    private static boolean first(PathEntry entry) { return PathModel.FIRST_ZANPAKUTO.equals(entry.id()); }

    /** The bound key of the Jinzen meditation, as the player sees it in the controls. */
    private static Component jinzenKey() { return com.bleachmod.client.input.ModKeybinds.JINZEN.getTranslatedKeyMessage(); }

    private static Component swordName(String identity) { return Component.translatable("item.bleachmod." + identity); }

    public static Component name(CharacterData character, PathEntry entry) {
        if (first(entry)) return Component.translatable("screen.bleachmod.path.first_zanpakuto");
        if (entry.isShunpo()) return Component.translatable("ability.bleachmod.shunpo");
        if (entry.slot() == 0) return FormNames.of(character, entry.form());
        return Component.translatable(ZanpakutoHud.abilityKey(character.getZanpakutoIdentity(), entry.form(), entry.slot()));
    }

    /** Price when buyable, else the short status ("Era 5", "Maestria 12/20", ...). */
    public static Component shortState(CharacterData character, PathEntry entry) {
        if (first(entry)) return switch (entry.state()) {
            case AVAILABLE -> Component.translatable("screen.bleachmod.path.short.meditate", jinzenKey());
            case ACQUIRED -> Component.translatable("screen.bleachmod.path.short.chosen", swordName(entry.form()));
            default -> Component.translatable("screen.bleachmod.path.short.quest");
        };
        return switch (entry.state()) {
            case AVAILABLE -> Component.translatable("screen.bleachmod.buy", entry.cost());
            case LOCKED -> BankaiEraGate.opensIn(entry.requiresEra());
            case ACQUIRED -> Component.translatable("screen.bleachmod.path.short.acquired", entry.progress());
            case INCOMPATIBLE -> Component.translatable("screen.bleachmod.path.short.incompatible");
            case REQUIREMENT -> switch (entry.reason()) {
                case MASTERY -> Component.translatable("screen.bleachmod.path.short.mastery", entry.progress(), entry.required());
                case DODGES -> Component.translatable("screen.bleachmod.path.short.dodges", entry.progress(), entry.required());
                case BUY_SHIKAI_FIRST -> Component.translatable("screen.bleachmod.path.short.form_first", FormNames.of(character, "shikai"));
                case BUY_FORM_FIRST -> Component.translatable("screen.bleachmod.path.short.form_first", FormNames.of(character, entry.form()));
                default -> Component.translatable("screen.bleachmod.path.short.undiscovered");
            };
        };
    }

    /** Full-width card line for entries without a buy button: the state and what it needs, without repeating words. */
    public static Component stateLine(CharacterData character, PathEntry entry) {
        return switch (entry.state()) {
            // A locked line already says when it opens, so it takes no state word.
            case ACQUIRED, INCOMPATIBLE, AVAILABLE, LOCKED -> shortState(character, entry);
            case REQUIREMENT -> Component.empty().append(stateWord(entry)).append(" · ").append(shortState(character, entry));
        };
    }

    public static Component stateWord(PathEntry entry) {
        return Component.translatable("screen.bleachmod.path.state." + switch (entry.state()) {
            case AVAILABLE -> "available";
            case LOCKED -> "locked";
            case REQUIREMENT -> "requirement";
            case ACQUIRED -> "acquired";
            case INCOMPATIBLE -> "incompatible";
        });
    }

    /** The Bankai entry tells both stages while the strongest technique is still to come. */
    private static Component withBankaiStages(CharacterData character, PathEntry entry, Component tip) {
        String identity = character.getZanpakutoIdentity();
        if (entry.section() != PathModel.Section.BANKAI || entry.slot() != 0
                || !TechniqueProgression.closedByEra(character, "bankai", 4)
                || BankaiEraGate.slotEra(identity, 4) <= BankaiEraGate.minEra(identity)) return tip;
        return tip.copy().append("\n").append(Component.translatable("screen.bleachmod.path.tip.bankai_stages",
                BankaiEraGate.slotEra(identity, 4)));
    }

    /** Full reason, the cost line for buyable entries and the right-click hint. */
    public static Component tooltip(CharacterData character, PathEntry entry, int points) {
        if (first(entry)) {
            Component tip = switch (entry.state()) {
                case AVAILABLE -> Component.translatable("screen.bleachmod.path.tip.first_available", jinzenKey());
                case ACQUIRED -> Component.translatable("screen.bleachmod.path.tip.first_acquired", swordName(entry.form()));
                default -> Component.translatable("screen.bleachmod.path.tip.first_quest");
            };
            if (entry.state() == State.ACQUIRED) return tip;
            return tip.copy().append("\n").append(Component.translatable(PathTracker.isTracked(entry.id())
                    ? "screen.bleachmod.path.tip.untrack" : "screen.bleachmod.path.tip.track"));
        }
        Component name = name(character, entry);
        Component reason = switch (entry.state()) {
            case AVAILABLE -> Component.translatable("screen.bleachmod.path.tip.available", name, entry.cost()).append("\n")
                    .append(Component.translatable(entry.affordable() ? "screen.bleachmod.purchase_remaining"
                            : "screen.bleachmod.insufficient_points", Math.max(0, points - entry.cost())));
            case LOCKED -> Component.translatable("screen.bleachmod.path.tip.era", name, entry.requiresEra(), BankaiEraGate.arcName(entry.requiresEra()));
            case ACQUIRED -> Component.translatable("screen.bleachmod.path.tip.acquired", entry.progress());
            case INCOMPATIBLE -> Component.translatable("screen.bleachmod.path.tip.incompatible",
                    FormNames.of(character, entry.form()), FormNames.of(character, character.getActiveForm()));
            case REQUIREMENT -> switch (entry.reason()) {
                case MASTERY -> Component.translatable("screen.bleachmod.path.tip.mastery",
                        FormNames.of(character, entry.form()), entry.required(), entry.progress());
                case DODGES -> Component.translatable("screen.bleachmod.path.tip.dodges", entry.progress(), entry.required(), entry.cost());
                case BUY_SHIKAI_FIRST -> Component.translatable("screen.bleachmod.path.tip.buy_shikai");
                case BUY_FORM_FIRST -> Component.translatable("screen.bleachmod.path.tip.buy_form", FormNames.of(character, entry.form()));
                default -> Component.translatable("screen.bleachmod.path.tip.undiscovered", name);
            };
        };
        reason = withBankaiStages(character, entry, reason);
        boolean pinnable = entry.state() != State.ACQUIRED && entry.state() != State.INCOMPATIBLE;
        if (!pinnable) return reason;
        return reason.copy().append("\n").append(Component.translatable(PathTracker.isTracked(entry.id())
                ? "screen.bleachmod.path.tip.untrack" : "screen.bleachmod.path.tip.track"));
    }
}
