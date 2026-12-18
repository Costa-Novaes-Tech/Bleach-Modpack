package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutInteraction;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.hud.ZanpakutoHud;
import com.bleachmod.common.ProgressionService;
import com.bleachmod.common.data.*;
import com.bleachmod.common.evolution.FormNames;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.*;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Character sheet: player preview, resources, the seven attributes and, in the footer, the
 * Zanpakuto kit purchases (left click buys, right click shows the next offer). The footer is a
 * stopgap until K becomes the path screen (phase 1.4 f). Layout: gui_layouts/character.json.
 * Attribute i follows {@link AttributeData#IDS} (also the order of attribute_icons.png).
 */
public final class StatusScreen extends LayoutScreen {
    private float previewYaw;
    private boolean dragging;
    private int offerIndex;
    private String offerId = "";

    public StatusScreen() {
        super(Component.translatable("screen.bleachmod.status"), "character");
    }

    private PlayerData data() {
        return minecraft == null || minecraft.player == null ? null : PlayerCapability.get(minecraft.player).orElse(null);
    }

    @Override
    protected LayoutContext context() {
        LayoutContext ctx = new LayoutContext().text("title", title);
        PlayerData d = data();
        if (d == null) return ctx;
        ctx.entity("player", minecraft.player).number("preview_yaw", previewYaw);
        int points = (int) d.getResources().getTrainingPoints();
        ctx.text("sp", Component.translatable("hud.bleachmod.tp", points));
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

        List<ProgressionService.Offer> offers = ProgressionService.offers(d);
        if (offers.isEmpty()) {
            offerId = "";
            ctx.flag("skill_ok", false);
            ctx.text("skill_label", Component.translatable("screen.bleachmod.kit.none"));
            ctx.text("skill_tip", Component.translatable("screen.bleachmod.kit.none_tip"));
            return ctx;
        }
        offerIndex = Math.floorMod(offerIndex, offers.size());
        ProgressionService.Offer offer = offers.get(offerIndex);
        offerId = offer.id();
        boolean canBuy = points >= offer.cost() && offer.requiresEra() == 0;
        Component name = offer.slot() == 0 ? FormNames.of(character, offer.form())
                : Component.translatable(ZanpakutoHud.abilityKey(character.getZanpakutoIdentity(), offer.form(), offer.slot()));
        if (offer.requiresEra() > 0) {
            ctx.flag("skill_ok", false);
            ctx.text("skill_label", Component.translatable("screen.bleachmod.kit.requires_era", name, offer.requiresEra()));
            ctx.text("skill_tip", Component.translatable("screen.bleachmod.kit.requires_era_tip", name, offer.requiresEra()));
            return ctx;
        }
        ctx.flag("skill_ok", canBuy);
        ctx.text("skill_label", Component.translatable("screen.bleachmod.kit.buy", name, offer.cost()));
        Component tip = Component.translatable(offer.slot() == 0 ? "screen.bleachmod.kit.form" : "screen.bleachmod.kit.technique",
                name, FormNames.of(character, offer.form())).append("\n")
                .append(Component.translatable(canBuy ? "screen.bleachmod.purchase_remaining" : "screen.bleachmod.insufficient_points",
                        Math.max(0, points - offer.cost())));
        if (offers.size() > 1) tip = tip.copy().append("\n").append(Component.translatable("screen.bleachmod.kit.cycle", offerIndex + 1, offers.size()));
        ctx.text("skill_tip", tip);
        return ctx;
    }

    @Override
    protected void onAction(String action) {
        if (action.startsWith("buy:")) {
            int index = Integer.parseInt(action.substring(4));
            if (index >= 0 && index < AttributeData.IDS.size())
                NetworkHandler.sendToServer(new PurchaseAttributeC2S(AttributeData.IDS.get(index)));
        } else if (action.equals("skill") && !offerId.isEmpty()) {
            NetworkHandler.sendToServer(new UpdateSkillC2S(offerId, UpdateSkillC2S.SkillAction.PURCHASE));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        LayoutInteraction.Hit hit = interaction.hitAt(mouseX, mouseY);
        if (button == 0 && hit != null && "preview".equals(hit.id())) {
            dragging = true;
            return true;
        }
        if (button == 1 && hit != null && "skill".equals(hit.action())) {
            offerIndex++;
            return true;
        }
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
