package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutInteraction;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.AttributeData;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.evolution.FormNames;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.PurchaseAttributesC2S;
import com.bleachmod.common.progression.AttributeCart;
import com.bleachmod.common.progression.AttributeEffects;
import com.bleachmod.common.progression.PathModel;
import com.bleachmod.common.technique.ShikaiTrial;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Character sheet (key K): who the player is, the seven attributes as a figure and as a list, and a cart of points that is
 * only paid on Confirm. Forms and techniques live on the tab of the power. Layout: gui_layouts/character.json, where
 * attribute i follows {@link AttributeData#IDS} (also the order of attribute_icons.png).
 */
public final class CharacterScreen extends LayoutScreen {
    /** Clockwise around the figure, from the top; the list follows the same order. */
    static final List<String> CORNERS = List.of(AttributeData.ZANJUTSU, AttributeData.HAKUDA, AttributeData.KIDOU, AttributeData.CONTROL,
            AttributeData.RESERVE, AttributeData.RESISTANCE, AttributeData.VITALITY);
    private static final int MANY = 10;

    private final AttributeCart cart = new AttributeCart();
    private float previewYaw;
    private boolean dragging;

    public CharacterScreen() { super(Component.translatable("screen.bleachmod.status"), "character"); }

    private PlayerData data() {
        return minecraft == null || minecraft.player == null ? null : PlayerCapability.get(minecraft.player).orElse(null);
    }

    private static int points(PlayerData data) { return (int) data.getResources().getTrainingPoints(); }

    private static Component name(String attribute) { return Component.translatable("attribute.bleachmod." + attribute); }

    private static Component sp(String key, int value) { return Component.translatable("screen.bleachmod.character." + key, MenuTabs.number(value)); }

    /** The sword's name, once it has been heard. */
    static Component swordName(CharacterData character) {
        String identity = character.getZanpakutoIdentity();
        return ShikaiTrial.required(identity) && !character.isFormDiscovered("shikai")
                ? Component.translatable("dialog.bleachmod.zanpakuto.unheard") : Component.translatable("item.bleachmod." + identity);
    }

    @Override
    protected LayoutContext context() {
        var context = new LayoutContext().text("title", title);
        var data = data();
        MenuTabs.context(context, MenuTabs.CHARACTER, data);
        if (data == null) return context;
        identity(context, data);
        attributes(context, data);
        return context;
    }

    private void identity(LayoutContext context, PlayerData data) {
        var character = data.getCharacter();
        var resources = data.getResources();
        boolean sword = !PathModel.build(data).isEmpty();
        context.entity("player", minecraft.player).number("preview_yaw", previewYaw)
                .text("player_name", minecraft.player.getName())
                .text("player_title", Component.translatable("screen.bleachmod.character.title." + character.getRace()))
                .text("health", MenuTabs.number(minecraft.player.getMaxHealth()))
                .text("stamina", MenuTabs.number(Math.round(resources.getMaxStamina())))
                .text("reiatsu", MenuTabs.number(resources.getMaxReiatsu()))
                .text("bp", MenuTabs.number(Math.round(data.getBattlePower())))
                .flag("has_sword", sword)
                .text("sword", swordName(character))
                .text("form", FormNames.of(character, character.getActiveForm()));
    }

    private void attributes(LayoutContext context, PlayerData data) {
        var attributes = data.getAttributes();
        int points = points(data), total = cart.total(attributes), pending = PathModel.pendingSp(data), cap = data.attributeCap();
        int[] now = new int[CORNERS.size()], then = new int[CORNERS.size()];
        for (int i = 0; i < CORNERS.size(); i++) {
            String id = CORNERS.get(i);
            int owned = attributes.points(id), picked = cart.picked(id), cost = attributes.cost(id);
            now[i] = owned;
            then[i] = owned + picked;
            Component held = cap == AttributeData.NO_CAP ? Component.translatable("screen.bleachmod.character.points", owned)
                    : Component.translatable("screen.bleachmod.character.points_cap", owned, cap);
            String row = "row" + i + "_";
            context.text(row + "name", name(id))
                    .text(row + "level", picked > 0 ? change(owned, picked) : Integer.toString(owned))
                    .text(row + "cost", cost < 0 ? Component.translatable("screen.bleachmod.max")
                            : picked == 0 && owned >= cap ? Component.translatable("screen.bleachmod.character.phase_limit")
                            : sp("sp", picked > 0 ? attributes.quote(java.util.Map.of(id, picked)) : cost))
                    .text(row + "tip", Component.translatable("attribute.bleachmod." + id + ".desc").append("\n").append(held))
                    .text(row + "level_tip", held)
                    .flag(row + "picked", picked > 0)
                    .flag(row + "more", cart.canAdd(attributes, id, points, cap));
        }
        context.painter("radar", (graphics, width, height) -> AttributeRadar.draw(graphics, width / 2F, 172, 96, now, then));

        boolean picking = !cart.isEmpty();
        String last = cart.last();
        context.flag("picking", picking).flag("can_confirm", picking && total >= 0 && total <= points)
                .text("total", picking ? sp("total", total) : sp("balance", points))
                .text("left", picking ? sp("left", points - total) : pending > 0 ? sp("pending", pending) : Component.empty())
                .text("change", picking ? Component.empty().append(name(last)).append(" " + change(attributes.points(last), cart.picked(last)))
                        : Component.translatable("screen.bleachmod.character.hint"))
                .text("effect", picking ? AttributeEffects.describe(last, attributes.points(last), attributes.points(last) + cart.picked(last)) : Component.empty());
    }

    private static String change(int level, int picked) { return level + " › " + (level + picked); }

    @Override
    protected void onAction(String action) {
        var data = data();
        if (data == null || MenuTabs.open(action, MenuTabs.CHARACTER)) return;
        int amount = hasShiftDown() ? MANY : 1;
        if (action.startsWith("more:")) cart.add(data.getAttributes(), CORNERS.get(index(action)), amount, points(data), data.attributeCap());
        else if (action.startsWith("less:")) cart.remove(CORNERS.get(index(action)), amount);
        else if ("clear".equals(action)) cart.clear();
        else if ("confirm".equals(action) && !cart.isEmpty()) {
            NetworkHandler.sendToServer(new PurchaseAttributesC2S(cart.levels(), cart.total(data.getAttributes())));
            cart.clear();
        }
    }

    private static int index(String action) { return Integer.parseInt(action.substring(action.indexOf(':') + 1)); }

    /** QA bootstrap only. */
    void qaAction(String action) { onAction(action); }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (ModKeybinds.STATUS.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        LayoutInteraction.Hit hit = interaction.hitAt(mouseX, mouseY);
        if (button == 0 && hit != null && "preview".equals(hit.id())) return dragging = true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!dragging || button != 0) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        previewYaw = (previewYaw - (float) dragX * 2.0F) % 360.0F;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button != 0 || !dragging) return super.mouseReleased(mouseX, mouseY, button);
        dragging = false;
        return true;
    }
}
