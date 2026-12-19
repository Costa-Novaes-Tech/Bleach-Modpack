package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutInteraction;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.hud.PathTracker;
import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.FormNames;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.*;
import com.bleachmod.common.progression.PathModel;
import com.bleachmod.common.progression.PathModel.PathEntry;
import com.bleachmod.common.progression.PathModel.State;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Character sheet (key K): player preview, resources and two views of the same seven cards. The path view (default)
 * lists forms, techniques and Shunpo with what each still needs ({@link PathModel}); the attribute view buys the
 * seven attributes. Left click on a path price asks for confirmation, a second click within
 * {@link #CONFIRM_MILLIS} buys; right click pins the entry on the HUD ({@link PathTracker}).
 * Layout: gui_layouts/character.json. Attribute i follows {@link AttributeData#IDS} (also the order of attribute_icons.png).
 */
public final class StatusScreen extends LayoutScreen {
    static final int CARDS = 7;
    static final long CONFIRM_MILLIS = 3000L;

    private float previewYaw;
    private boolean dragging;
    private boolean pathView = true;
    private int page;
    private List<PathEntry> pageEntries = List.of();
    private String confirmId = "";
    private long confirmAt;

    public StatusScreen() {
        super(Component.translatable("screen.bleachmod.status"), "character");
    }

    private PlayerData data() {
        return minecraft == null || minecraft.player == null ? null : PlayerCapability.get(minecraft.player).orElse(null);
    }

    @Override
    protected void init() {
        PlayerData d = data();
        List<PathEntry> entries = PathModel.build(d);
        pathView = !entries.isEmpty();
        page = PathModel.firstAvailable(entries) / CARDS;
        confirmId = "";
    }

    @Override
    protected LayoutContext context() {
        LayoutContext ctx = new LayoutContext().text("title", title);
        PlayerData d = data();
        if (d == null) return ctx;
        ctx.entity("player", minecraft.player).number("preview_yaw", previewYaw);
        int points = (int) d.getResources().getTrainingPoints();
        int pending = PathModel.pendingSp(d);
        ctx.text("sp", pending > 0 ? Component.translatable("screen.bleachmod.sp_pending", points, pending)
                : Component.translatable("hud.bleachmod.tp", points));
        ctx.text("bp", Component.translatable("screen.bleachmod.bp", Math.round(d.getBattlePower())));
        CharacterData character = d.getCharacter();
        ctx.text("forms", Component.translatable("screen.bleachmod.forms",
                FormNames.of(character, character.getActiveForm()), FormNames.of(character, character.getSelectedForm())));
        for (String form : List.of("shikai", "bankai"))
            ctx.text(form + "_mastery", Component.translatable("screen.bleachmod.mastery", FormNames.of(character, form),
                    (int) character.getMastery("zanpakuto", form)));

        List<String> ids = AttributeData.IDS;
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            int cost = d.getAttributes().cost(id);
            boolean affordable = cost >= 0 && points >= cost;
            ctx.text("attr" + i + "_label", Component.translatable("attribute.bleachmod." + id).getString()
                    + "  " + d.getAttributes().level(id));
            ctx.text("attr" + i + "_cost", cost < 0 ? Component.translatable("screen.bleachmod.max")
                    : Component.translatable("screen.bleachmod.buy", cost));
            ctx.flag("attr" + i + "_ok", affordable);
            ctx.text("attr" + i + "_tip", Component.translatable("attribute.bleachmod." + id + ".desc").append("\n")
                    .append(Component.translatable(cost < 0 ? "screen.bleachmod.max" : affordable
                            ? "screen.bleachmod.purchase_remaining" : "screen.bleachmod.insufficient_points",
                            Math.max(0, points - cost))));
        }

        pathContext(ctx, d, character, points);
        return ctx;
    }

    private void pathContext(LayoutContext ctx, PlayerData d, CharacterData character, int points) {
        List<PathEntry> entries = PathModel.build(d);
        int pages = Math.max(1, (entries.size() + CARDS - 1) / CARDS);
        page = Math.max(0, Math.min(page, pages - 1));
        if (!confirmId.isEmpty() && Util.getMillis() - confirmAt > CONFIRM_MILLIS) confirmId = "";
        pageEntries = entries.subList(Math.min(entries.size(), page * CARDS), Math.min(entries.size(), (page + 1) * CARDS));
        boolean confirming = false;
        for (int i = 0; i < CARDS; i++) {
            boolean show = pathView && i < pageEntries.size();
            ctx.flag("path" + i + "_show", show);
            // The first Zanpakuto has no button: it is opened by meditating (Jinzen), the line shows the key.
            boolean buyShown = show && pageEntries.get(i).state() == State.AVAILABLE && !PathModel.FIRST_ZANPAKUTO.equals(pageEntries.get(i).id());
            // Only an available entry keeps the buy button; the others give its room to a wider, readable state line.
            ctx.flag("path" + i + "_buyshow", buyShown).flag("path" + i + "_wide", show && !buyShown);
            if (!show) continue;
            PathEntry entry = pageEntries.get(i);
            boolean buyable = entry.state() == State.AVAILABLE && entry.affordable();
            boolean confirm = buyable && entry.id().equals(confirmId);
            confirming |= confirm;
            ctx.flag("path" + i + "_ok", buyable);
            ctx.flag("path" + i + "_done", entry.state() == State.ACQUIRED || entry.state() == State.INCOMPATIBLE);
            ctx.text("path" + i + "_name", PathTexts.name(character, entry));
            ctx.text("path" + i + "_state", confirm
                    ? Component.translatable("screen.bleachmod.path.state.confirm", entry.cost(), Math.max(0, points - entry.cost()))
                    : PathTexts.stateWord(entry));
            ctx.text("path" + i + "_statew", PathTexts.stateLine(character, entry));
            ctx.text("path" + i + "_cost", confirm ? Component.translatable("screen.bleachmod.path.short.confirm")
                    : PathTexts.shortState(character, entry));
            ctx.text("path" + i + "_tip", PathTexts.tooltip(character, entry, points));
        }
        if (!confirming) confirmId = "";
        ctx.flag("path_view", pathView).flag("attr_view", !pathView);
        ctx.flag("can_prev", page > 0).flag("can_next", page < pages - 1);
        ctx.text("path_page", Component.translatable("screen.bleachmod.path.page", page + 1, pages));
        ctx.text("toggle_label", Component.translatable(pathView ? "screen.bleachmod.path.toggle_attributes" : "screen.bleachmod.path.toggle_path"));
        ctx.text("toggle_tip", Component.translatable(pathView ? "screen.bleachmod.path.toggle_tip_attributes" : "screen.bleachmod.path.toggle_tip_path"));
    }

    /** QA bootstrap only: switches between the path and the attribute view. */
    void qaToggleView() {
        onAction("toggle_view");
    }

    @Override
    protected void onAction(String action) {
        if (action.startsWith("buy:")) {
            int index = Integer.parseInt(action.substring(4));
            if (pathView) buyPath(index);
            else if (index >= 0 && index < AttributeData.IDS.size())
                NetworkHandler.sendToServer(new PurchaseAttributeC2S(AttributeData.IDS.get(index)));
            return;
        }
        confirmId = "";
        switch (action) {
            case "toggle_view" -> pathView = !pathView;
            case "page_prev" -> page--;
            case "page_next" -> page++;
            default -> {
            }
        }
    }

    /** First click arms the purchase of this card, a second click within the window sends it. */
    private void buyPath(int index) {
        if (index < 0 || index >= pageEntries.size()) return;
        PathEntry entry = pageEntries.get(index);
        if (entry.state() != State.AVAILABLE || !entry.affordable()) return;
        // The first Zanpakuto is not bought with SP: it opens by meditating with the Asauchi (Jinzen).
        if (PathModel.FIRST_ZANPAKUTO.equals(entry.id())) return;
        if (entry.id().equals(confirmId) && Util.getMillis() - confirmAt <= CONFIRM_MILLIS) {
            NetworkHandler.sendToServer(new UpdateSkillC2S(entry.id(), UpdateSkillC2S.SkillAction.PURCHASE));
            confirmId = "";
        } else {
            confirmId = entry.id();
            confirmAt = Util.getMillis();
        }
    }

    /** Index of the path card a hit belongs to (card or price button), or -1. */
    private int cardOf(LayoutInteraction.Hit hit) {
        if (!pathView || hit == null || hit.action() == null) return -1;
        String action = hit.action();
        return action.startsWith("buy:") || action.startsWith("pick:") ? Integer.parseInt(action.substring(action.indexOf(':') + 1)) : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        LayoutInteraction.Hit hit = interaction.hitAt(mouseX, mouseY);
        if (button == 0 && hit != null && "preview".equals(hit.id())) {
            dragging = true;
            return true;
        }
        int card = cardOf(hit);
        if (button == 1 && card >= 0) {
            if (card < pageEntries.size() && pageEntries.get(card).state() != State.ACQUIRED
                    && pageEntries.get(card).state() != State.INCOMPATIBLE) PathTracker.toggle(pageEntries.get(card).id());
            return true;
        }
        // Any click that is not on the armed card cancels the pending purchase.
        if (!confirmId.isEmpty() && !(card >= 0 && card < pageEntries.size() && pageEntries.get(card).id().equals(confirmId)
                && hit.action().startsWith("buy:"))) confirmId = "";
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && button == 0) {
            previewYaw = (previewYaw - (float) dragX * 2.0F) % 360.0F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
