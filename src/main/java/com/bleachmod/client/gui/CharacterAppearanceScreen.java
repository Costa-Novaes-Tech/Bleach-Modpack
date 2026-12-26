package com.bleachmod.client.gui;

import com.bleachmod.client.BleachTextures;
import com.bleachmod.client.appearance.AppearanceClient;
import com.bleachmod.client.gui.layout.ArtScreen;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutInteraction;
import com.bleachmod.client.gui.layout.LayoutRenderer;
import com.bleachmod.client.gui.mission.JournalArt;
import com.bleachmod.common.appearance.AppearanceCatalog;
import com.bleachmod.common.appearance.AppearanceData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ConfirmCharacterC2S;
import com.bleachmod.common.network.c2s.UpdateAppearanceC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Character look editor. Opened after the race choice (creating) or by a server-granted editing window.
 * The preview is local only: nothing reaches the server until Confirm, which the server validates.
 * Layout: gui_layouts/appearance.json.
 */
public class CharacterAppearanceScreen extends ArtScreen {
    private static final String KEY = "screen.bleachmod.appearance.";
    private static final int LABEL = 0xFFA9B8CC, PICKED = 0xFFFFE066, DIM = 0xFF8F9BAA, WHITE = 0xFFFFFFFF;
    /** Positions inside a piece row, in art pixels. */
    private static final int ARROW_LEFT = 136, ARROW_RIGHT = 588, ARROW_W = 26, ARROW_H = 30, THUMBS = 170, THUMB_STEP = 46;
    /** Positions inside a color row: the swatches start here. */
    private static final int SWATCHES = 140, ORIGINAL_W = 96, ORIGINAL_STEP = 104, SWATCH_W = 32, SWATCH_STEP = 38;
    private static final String[] COLORS = {"skin_color", "hair_color", "eye_color"};

    private final String race;
    private final boolean creating;
    private final AppearanceData look;
    private final AppearanceCatalog catalog = AppearanceCatalog.get();
    /** Categories with something to choose, one row each. */
    private final List<String> categories = new ArrayList<>();
    private final PieceThumbnails thumbnails = new PieceThumbnails();
    private boolean pending;
    /** Preview turntable: the model turns only while the player drags it. */
    private float previewYaw = -18F;
    private boolean draggingPreview;
    private String hovered;

    public CharacterAppearanceScreen(String race, boolean creating) {
        super(Component.translatable("screen.bleachmod.appearance"), "appearance");
        this.race = race;
        this.creating = creating;
        AppearanceData current = null;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (!creating && mc.player != null)
            current = PlayerCapability.get(mc.player).resolve().map(d -> d.getAppearance().copy()).orElse(null);
        look = current != null ? current : new AppearanceData();
        if (current == null) {
            look.applyDefaults(catalog, race);
            look.setUseVanillaSkin(false);
        } else if (current.piece("base").isEmpty()) {
            boolean vanilla = current.usesVanillaSkin();
            look.applyDefaults(catalog, race);
            look.setUseVanillaSkin(vanilla);
        }
        for (String category : AppearanceCatalog.CATEGORIES)
            if (options(category).size() >= 2) categories.add(category);
    }

    private boolean five() {
        return categories.size() > 4;
    }

    private String pieceRow(int i) {
        return (five() ? "tall" : "piece") + i;
    }

    @Override
    protected void init() {
        target("classic", () -> modelNarration("classic"), () -> press("classic"));
        target("slim", () -> modelNarration("slim"), () -> press("slim"));
        target("skin", this::skinLabel, () -> press("skin"));
        for (int i = 0; i < categories.size(); i++) {
            String id = pieceRow(i);
            target(id, () -> rowNarration(id), () -> activate(id));
        }
        for (int i = 0; i < COLORS.length; i++) {
            String id = "color" + i;
            target(id, () -> rowNarration(id), () -> activate(id));
        }
        target("random", () -> Component.translatable(KEY + "random"), () -> press("random"));
        target("reset", () -> Component.translatable(KEY + "reset"), () -> press("reset"));
        target("back", this::backLabel, () -> press("back"));
        target("confirm", () -> Component.translatable(KEY + "confirm"), () -> press("confirm"));
    }

    private Component modelNarration(String model) {
        return CommonComponents.optionNameValue(Component.translatable(KEY + "model"), Component.translatable(KEY + "model." + model));
    }

    private Component rowNarration(String id) {
        int index = id.charAt(id.length() - 1) - '0';
        if (id.startsWith("color")) {
            int color = colorOf(index);
            return CommonComponents.optionNameValue(Component.translatable(KEY + COLORS[index]),
                    color < 0 ? Component.translatable(KEY + "default_color") : Component.literal(hex(color)));
        }
        String category = categories.get(index);
        return CommonComponents.optionNameValue(Component.translatable(KEY + category), pieceName(look.piece(category)));
    }

    private Component skinLabel() {
        return Component.translatable(KEY + "vanilla", Component.translatable(look.usesVanillaSkin() ? "gui.yes" : "gui.no"));
    }

    private Component backLabel() {
        return creating ? Component.translatable(KEY + "back") : Component.translatable("gui.cancel");
    }

    // ---- what the controls do ----

    /** A button activated by keyboard: the same as a click, sound included. */
    private void press(String action) {
        if ("confirm".equals(action) && pending) return;
        click();
        onAction(action);
        narrate();
    }

    private void activate(String id) {
        click();
        adjust(id, 1, false);
    }

    @Override
    protected boolean adjust(String id, int direction, boolean fine) {
        boolean piece = id.startsWith("piece") || id.startsWith("tall");
        if (!piece && !id.startsWith("color")) return false;
        int index = id.charAt(id.length() - 1) - '0';
        if (piece) {
            String category = categories.get(index);
            List<String> options = options(category);
            look.setPiece(category, options.get(Math.floorMod(Math.max(0, options.indexOf(look.piece(category))) + direction, options.size())));
        } else {
            List<Integer> colors = colors(index);
            if (colors.isEmpty()) return true;
            setColor(index, colors.get(Math.floorMod(Math.max(0, colors.indexOf(colorOf(index))) + direction, colors.size())));
        }
        narrate();
        return true;
    }

    @Override
    protected void onAction(String action) {
        switch (action) {
            case "classic" -> look.setSlim(false);
            case "slim" -> look.setSlim(true);
            case "skin" -> look.setUseVanillaSkin(!look.usesVanillaSkin());
            case "random" -> randomize();
            case "reset" -> {
                boolean vanilla = look.usesVanillaSkin();
                look.applyDefaults(catalog, race);
                look.setUseVanillaSkin(vanilla);
            }
            case "back" -> {
                if (creating) minecraft.setScreen(new ConfirmRaceScreen());
                else onClose();
            }
            case "confirm" -> confirm();
            default -> { }
        }
    }

    private void confirm() {
        if (creating) {
            NetworkHandler.sendToServer(new ConfirmCharacterC2S(race, look.save()));
            pending = true;
        } else {
            NetworkHandler.sendToServer(new UpdateAppearanceC2S(look.save()));
            onClose();
        }
    }

    // ---- catalog ----

    private List<String> options(String category) {
        List<String> out = new ArrayList<>();
        if (AppearanceCatalog.OPTIONAL.contains(category)) out.add("");
        catalog.pieces(category, race).forEach(p -> out.add(p.id()));
        return out;
    }

    /** The colors of row {@code index}; hair and eyes start with "Original". */
    private List<Integer> colors(int index) {
        List<Integer> out = new ArrayList<>();
        if (index > 0) out.add(AppearanceData.PIECE_DEFAULT);
        out.addAll(catalog.palette(index == 0 ? "skinColors" : index == 1 ? "hairColors" : "eyeColors"));
        return out;
    }

    private int colorOf(int index) {
        return index == 0 ? look.skinColor() : index == 1 ? look.hairColor() : look.eyeColor();
    }

    private void setColor(int index, int color) {
        if (index == 0) look.setSkinColor(color);
        else if (index == 1) look.setHairColor(color);
        else look.setEyeColor(color);
    }

    private Component pieceName(String id) {
        if (id.isEmpty()) return Component.translatable(KEY + "none");
        String who = catalog.piece(id).map(AppearanceCatalog.Piece::inspiredBy).orElse(id);
        return Component.translatableWithFallback("appearance.bleachmod.inspired." + who, prettyName(who));
    }

    /** "kenpachi_zaraki" -> "Kenpachi Zaraki", for pieces without a translation yet. */
    private static String prettyName(String id) {
        StringBuilder out = new StringBuilder();
        for (String word : id.split("_")) {
            if (word.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    private static String hex(int rgb) {
        return String.format("#%06X", rgb);
    }

    private void randomize() {
        Random random = new Random();
        for (String category : AppearanceCatalog.CATEGORIES) {
            List<String> options = options(category);
            List<String> filled = options.stream().filter(s -> !s.isEmpty()).toList();
            if (!filled.isEmpty()) look.setPiece(category, filled.get(random.nextInt(filled.size())));
        }
        List<Integer> skin = catalog.palette("skinColors"), hair = catalog.palette("hairColors"), eyes = catalog.palette("eyeColors");
        if (!skin.isEmpty()) look.setSkinColor(skin.get(random.nextInt(skin.size())));
        if (!hair.isEmpty()) look.setHairColor(random.nextBoolean() ? AppearanceData.PIECE_DEFAULT : hair.get(random.nextInt(hair.size())));
        if (!eyes.isEmpty()) look.setEyeColor(random.nextBoolean() ? AppearanceData.PIECE_DEFAULT : eyes.get(random.nextInt(eyes.size())));
        look.setUseVanillaSkin(false);
    }

    // ---- drawing ----

    @Override
    public void renderBackground(GuiGraphics graphics) {
        if (creating || minecraft.level == null)
            cover(graphics, BleachTextures.CONFIRM_BG, BleachTextures.CONFIRM_BG_W, BleachTextures.CONFIRM_BG_H, 0x8C030711);
        else graphics.fill(0, 0, width, height, 0x9E030711);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        hovered = rowAt(mouseX, mouseY);
        if (minecraft.player != null) AppearanceClient.preview(minecraft.player.getUUID(), look);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected LayoutContext context() {
        var context = new LayoutContext()
                .text("title", Component.translatable(KEY + "title"))
                .flag("blank_title", blankTitle())
                .entity("player", minecraft.player).number("preview_yaw", previewYaw)
                .text("skin_label", skinLabel())
                .text("back_label", backLabel())
                .flag("classic", !look.isSlim()).flag("slim", look.isSlim())
                .flag("vanilla", look.usesVanillaSkin())
                .flag("five", five()).flag("pending", pending).flag("always", true)
                .painter("focus", (g, w, h) -> {
                    String id = focusedId();
                    if (id != null && !isRow(id)) focusRing(g, id);
                });
        for (int i = 0; i < categories.size(); i++) {
            int index = i;
            context.painter(pieceRow(i), (g, w, h) -> paintPieces(g, w, h, index));
        }
        for (int i = 0; i < COLORS.length; i++) {
            int index = i;
            context.painter("color" + i, (g, w, h) -> paintColors(g, w, h, index));
        }
        return context;
    }

    private static boolean isRow(String id) {
        return id.startsWith("piece") || id.startsWith("tall") || id.startsWith("color");
    }

    /** The row under the mouse wins over the one with the keyboard focus. */
    private boolean active(String id) {
        return hovered != null ? hovered.equals(id) : id.equals(focusedId());
    }

    private boolean panel(GuiGraphics g, int w, int h, String id) {
        boolean active = active(id);
        g.fill(0, 0, w, h, active ? 0xAA0A2350 : 0x82030A1C);
        frame(g, 0, 0, w, h, active ? 0xFFA8E6FF : 0xFF1E6FB8, 1);
        return active;
    }

    private void paintPieces(GuiGraphics g, int w, int h, int row) {
        String category = categories.get(row);
        boolean active = panel(g, w, h, pieceRow(row));
        List<String> options = options(category);
        boolean optional = AppearanceCatalog.OPTIONAL.contains(category);
        int current = Math.max(0, options.indexOf(look.piece(category)));
        int top = h >= 52 ? 11 : 7, second = h >= 52 ? 30 : 24;
        JournalArt.text(g, font, Component.translatable(KEY + category), 10, top, JournalArt.BODY, active ? PICKED : LABEL, true);
        String count = (optional ? current : current + 1) + "/" + (optional ? options.size() - 1 : options.size());
        JournalArt.text(g, font, Component.literal(count), 128 - font.width(count) * JournalArt.BODY, top, JournalArt.BODY, DIM, true);
        fitted(g, pieceName(options.get(current)), 10, second, 118, JournalArt.BODY, WHITE);
        int arrowY = (h - ARROW_H) / 2;
        arrow(g, ARROW_LEFT, arrowY, -1, active);
        arrow(g, ARROW_RIGHT, arrowY, 1, active);

        int size = Math.min(42, h - 6), y = (h - size) / 2;
        boolean chest = "outfit".equals(category);
        for (int k = -4; k <= 4; k++) {
            int x = THUMBS + (k + 4) * THUMB_STEP + (42 - size) / 2;
            g.fill(x, y, x + size, y + size, k == 0 ? 0xFF0E2A55 : 0xFF07142C);
            AppearanceData shown = look.copy();
            shown.setPiece(category, options.get(Math.floorMod(current + k, options.size())));
            if ("eyes".equals(category) || "mouth".equals(category)) shown.setPiece("hair", "");
            if (chest) thumbnails.add(catalog, shown, true, x + 1, y + size / 2F - (size - 2) * .375F, size - 2, (size - 2) * .75F);
            else thumbnails.add(catalog, shown, false, x + 4, y + 4, size - 8, size - 8);
        }
        thumbnails.draw(g);
        for (int k = -4; k <= 4; k++) {
            int x = THUMBS + (k + 4) * THUMB_STEP + (42 - size) / 2;
            if (k != 0) g.fill(x, y, x + size, y + size, 0x5A030A1C);
            frame(g, x, y, size, size, k == 0 ? PICKED : 0xFF23528C, k == 0 ? 2 : 1);
        }
    }

    private void arrow(GuiGraphics g, int x, int y, int direction, boolean lit) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(ARROW_W / 56F, ARROW_H / 47F, 1F);
        LayoutRenderer.drawSliceCell(g, JournalArt.gui("ui/button_wide.png"), lit ? 1 : 0, 4, 0, 0, 56, 47, 18, 10, 18, 10);
        g.pose().popPose();
        for (int i = 0; i < 5; i++) {
            int cx = x + 12 + direction * (3 - i);
            int dy = Math.round(i * 1.6F);
            g.fill(cx, y + ARROW_H / 2 - 1 - dy, cx + 2, y + ARROW_H / 2 + 1 - dy, WHITE);
            g.fill(cx, y + ARROW_H / 2 - 1 + dy, cx + 2, y + ARROW_H / 2 + 1 + dy, WHITE);
        }
    }

    private void paintColors(GuiGraphics g, int w, int h, int index) {
        boolean active = panel(g, w, h, "color" + index);
        fitted(g, Component.translatable(KEY + COLORS[index]), 10, 9, 124, JournalArt.BODY, active ? PICKED : LABEL);
        int current = colorOf(index), x = SWATCHES;
        int original = index == 0 ? -1 : originalColor(index);
        for (int color : colors(index)) {
            boolean picked = current == color;
            if (color < 0) {
                g.fill(x, 5, x + ORIGINAL_W, 23, 0xFF07142C);
                g.fill(x + 3, 8, x + 17, 20, 0xFF000000 | original);
                fitted(g, Component.translatable(KEY + "default_color"), x + 22, 9, ORIGINAL_W - 26, JournalArt.BODY, WHITE);
                frame(g, x, 5, ORIGINAL_W, 18, picked ? PICKED : 0xFF23528C, picked ? 2 : 1);
                x += ORIGINAL_STEP;
            } else {
                g.fill(x, 5, x + SWATCH_W, 23, 0xFF000000 | color);
                frame(g, x, 5, SWATCH_W, 18, picked ? PICKED : 0xFF0B1830, picked ? 2 : 1);
                x += SWATCH_STEP;
            }
        }
        String value = hex(current < 0 ? original : current);
        JournalArt.text(g, font, Component.literal(value), w - 12 - font.width(value) * JournalArt.BODY, 9, JournalArt.BODY, DIM, true);
    }

    /** What "Original" looks like: the color of the piece being worn. */
    private int originalColor(int index) {
        return catalog.piece(look.piece(index == 1 ? "hair" : "eyes")).map(AppearanceCatalog.Piece::defaultColor).orElse(0x777777);
    }

    private void fitted(GuiGraphics g, Component line, float x, float y, int room, float size, int color) {
        float scale = Math.min(size, room / (float) Math.max(1, font.width(line)));
        JournalArt.text(g, font, line, x, y + (size - scale) * 3.5F, scale, color, true);
    }

    // ---- mouse ----

    private String rowAt(double mouseX, double mouseY) {
        for (int i = 0; i < categories.size(); i++) if (inside(pieceRow(i), mouseX, mouseY) != null) return pieceRow(i);
        for (int i = 0; i < COLORS.length; i++) if (inside("color" + i, mouseX, mouseY) != null) return "color" + i;
        return null;
    }

    /** A click on an arrow, a miniature or a color of a row. */
    private void clickRow(String id, double x, double y) {
        if (id.startsWith("color")) {
            int index = id.charAt(id.length() - 1) - '0';
            int left = SWATCHES;
            for (int color : colors(index)) {
                int w = color < 0 ? ORIGINAL_W : SWATCH_W;
                if (x >= left && x < left + w && y >= 5 && y < 23) {
                    click();
                    setColor(index, color);
                    return;
                }
                left += color < 0 ? ORIGINAL_STEP : SWATCH_STEP;
            }
            return;
        }
        if (x >= ARROW_LEFT && x < ARROW_LEFT + ARROW_W) activateBy(id, -1);
        else if (x >= ARROW_RIGHT && x < ARROW_RIGHT + ARROW_W) activateBy(id, 1);
        else if (x >= THUMBS && x < THUMBS + 9 * THUMB_STEP) activateBy(id, (int) ((x - THUMBS) / THUMB_STEP) - 4);
    }

    private void activateBy(String id, int steps) {
        click();
        if (steps != 0) adjust(id, steps, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            String row = rowAt(mouseX, mouseY);
            if (row != null) {
                double[] at = inside(row, mouseX, mouseY);
                focus(row);
                clickRow(row, at[0], at[1]);
                return true;
            }
            LayoutInteraction.Hit hit = interaction.hitAt(mouseX, mouseY);
            if (hit != null && "preview".equals(hit.id())) return draggingPreview = true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        String row = rowAt(mouseX, mouseY);
        if (row == null || delta == 0) return false;
        adjust(row, delta > 0 ? -1 : 1, false);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingPreview && button == 0) {
            previewYaw = (previewYaw - (float) dragX * 2.0F) % 360.0F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingPreview) {
            draggingPreview = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void tick() {
        if (pending && minecraft.player != null)
            PlayerCapability.get(minecraft.player).ifPresent(data -> { if (data.getStatus().hasCreatedCharacter()) onClose(); });
    }

    @Override
    public void removed() {
        AppearanceClient.endPreview();
        thumbnails.release();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !creating;
    }
}
