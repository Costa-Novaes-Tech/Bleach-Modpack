package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.client.gui.layout.ArtScreen;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.client.gui.layout.LayoutRenderer;
import com.bleachmod.client.gui.mission.JournalArt;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ChooseFirstZanpakutoC2S;
import com.bleachmod.common.visual.FirstZanpakutoTimeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Inner World: the carousel of the first Zanpakuto and the "seal the pact" warning. Cards live on the 1260x792 design
 * screen (the same one the scene ends on); title, buttons and window come from gui_layouts/first_zanpakuto.json. Closing
 * costs nothing and damage closes it; the server re-validates the choice.
 */
public final class FirstZanpakutoScreen extends ArtScreen {
    /** Ticks to pass from the last frame of the scene to the carousel. */
    private static final int INTRO_TICKS = 8;
    private static final int DARK_WATER = 0xFF030716, SHADE = 0xB0020510, NIGHT = 0x0A1638;

    private final Screen parent;
    private final ZanpakutoCarousel carousel = new ZanpakutoCarousel(
            ZanpakutoCard.ALL.stream().map(ZanpakutoCard::id).toList(),
            id -> ZanpakutoCard.ALL.stream().anyMatch(card -> card.id().equals(id) && card.available()));
    /** Where the turn in progress started, in cards; it runs down to zero over {@link ZanpakutoCarousel#STEP_TICKS}. */
    private float turnFrom;
    private int turnTicks = ZanpakutoCarousel.STEP_TICKS, introTicks = INTRO_TICKS, previous;
    private float partial, health = -1;
    private boolean tabbed, held;
    private net.minecraft.world.level.Level level;

    public FirstZanpakutoScreen(Screen parent) {
        super(Component.translatable("screen.bleachmod.first_zanpakuto.title"), "first_zanpakuto");
        this.parent = parent;
    }

    /** Opened by the scene: starts on its last frame. */
    static FirstZanpakutoScreen afterScene() {
        FirstZanpakutoScreen screen = new FirstZanpakutoScreen(null);
        if (!VisualComfort.reducedMotion()) screen.introTicks = 0;
        return screen;
    }

    /** QA capture only (InnerWorldQaBootstrap). */
    boolean asking() { return carousel.asking(); }

    /** QA capture only: stops a turn halfway so a frame can be taken, and lets it go again. */
    void hold(boolean on) {
        held = on;
        if (on) {
            turnTicks = ZanpakutoCarousel.STEP_TICKS / 2;
            partial = 0;
        }
    }

    /** QA capture only. */
    boolean moving() { return turnTicks < ZanpakutoCarousel.STEP_TICKS; }

    /** QA capture only: the card at the center. */
    String selected() { return carousel.selected(); }

    @Override
    protected void init() {
        if (level == null && minecraft.player != null) {
            level = minecraft.level;
            health = minecraft.player.getHealth() + minecraft.player.getAbsorptionAmount();
        }
        buildTargets();
    }

    /** The invisible controls of the current step; Tab follows this order. */
    private void buildTargets() {
        clearWidgets();
        if (carousel.asking()) {
            target("back", () -> say("seal.back"), this::back);
            target("seal", () -> say("seal.confirm"), this::seal);
            focus("back");
        } else {
            target("prev", () -> say("previous"), () -> turn(-1));
            target("choose", this::cardNarration, this::ask);
            target("next", () -> say("next"), () -> turn(1));
            focus("choose");
        }
    }

    private static Component say(String key, Object... args) {
        return Component.translatable("screen.bleachmod.first_zanpakuto." + key, args);
    }

    private static Component name(String id) { return Component.translatable("item.bleachmod." + id); }

    private ZanpakutoCard card() { return ZanpakutoCard.ALL.get(carousel.current()); }

    private Component cardNarration() {
        return say("narration", name(card().id()), card().phrase(), carousel.current() + 1, carousel.size(),
                say(carousel.available() ? "choose" : "soon_button"));
    }

    @Override
    public Component getNarrationMessage() {
        if (!carousel.asking()) return title;
        var text = say("seal.title").copy();
        for (Component line : warning()) text.append(CommonComponents.NARRATION_SEPARATOR).append(line);
        return text;
    }

    private List<Component> warning() {
        Component name = name(carousel.selected());
        return List.of(say("seal.heard", name), say("seal.mastery", name), say("seal.asauchi"), say("seal.later"));
    }

    // ---- actions ----

    private float turning() {
        if (turnTicks >= ZanpakutoCarousel.STEP_TICKS) return 0;
        float left = 1 - Math.min(1, (turnTicks + partial) / ZanpakutoCarousel.STEP_TICKS);
        return turnFrom * left;
    }

    private void turn(int direction) {
        float now = turning();
        int was = carousel.current();
        if (!carousel.turn(direction)) return;
        previous = was;
        introTicks = INTRO_TICKS;
        if (!VisualComfort.reducedMotion()) {
            turnFrom = now + Integer.signum(direction);
            turnTicks = 0;
            partial = 0;
        }
        click();
        narrate();
    }

    private void ask() {
        if (!carousel.ask()) return;
        introTicks = INTRO_TICKS;
        turnTicks = ZanpakutoCarousel.STEP_TICKS;
        click();
        buildTargets();
        triggerImmediateNarration(false);
    }

    private void back() {
        carousel.back();
        click();
        buildTargets();
    }

    private void seal() {
        String identity = carousel.seal();
        if (identity == null) return;
        click();
        NetworkHandler.sendToServer(new ChooseFirstZanpakutoC2S(identity));
        onClose();
    }

    @Override
    protected void onAction(String action) {
        switch (action) {
            case "choose" -> ask();
            case "back" -> back();
            case "seal" -> seal();
            default -> { }
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public void tick() {
        var player = minecraft.player;
        if (player == null) return;
        // Hurt, killed or taken to another dimension: the choice stays pending on the server.
        float now = player.getHealth() + player.getAbsorptionAmount();
        if (minecraft.level != level || !player.isAlive() || now < health || player.hurtTime > 0) {
            minecraft.setScreen(null);
            return;
        }
        health = now;
        if (!held && turnTicks < ZanpakutoCarousel.STEP_TICKS) turnTicks++;
        if (introTicks < INTRO_TICKS) introTicks++;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (carousel.asking()) back();
            else onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) tabbed = true;
        if (!carousel.asking()) {
            boolean left = key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A;
            boolean right = key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D;
            if (left || right) {
                turn(right ? 1 : -1);
                return true;
            }
            if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && focusedId() == null) {
                ask();
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0) turn(delta > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !carousel.asking()) {
            if (inside("prev", mouseX, mouseY) != null) { turn(-1); return true; }
            if (inside("next", mouseX, mouseY) != null) { turn(1); return true; }
            int side = neighbourAt(mouseX, mouseY);
            if (side != 0) { turn(side); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** -1 or 1 when the point is over the card beside the center one, 0 otherwise. */
    private int neighbourAt(double mouseX, double mouseY) {
        float unit = unit();
        double x = (mouseX - left()) / unit, y = (mouseY - top()) / unit;
        for (int side = -1; side <= 1; side += 2) {
            var place = ZanpakutoCarousel.place(side);
            float half = place.height() * ZanpakutoCard.WIDTH / ZanpakutoCard.HEIGHT / 2;
            if (Math.abs(x - place.x()) < half && Math.abs(y - 372) < place.height() / 2) return side;
        }
        return 0;
    }

    // ---- drawing ----

    private float unit() { return Math.min(width / 1260F, height / 792F); }

    private float left() { return width / 2F - 630 * unit(); }

    private float top() { return height / 2F - 396 * unit(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        partial = held ? 0 : partialTick;
        super.render(g, mouseX, mouseY, partialTick);
        focusRing(g);
    }

    /** The backdrop of the chosen world and the cards, under the layout. */
    @Override
    public void renderBackground(GuiGraphics g) {
        g.fill(0, 0, width, height, DARK_WATER);
        float fade = Math.min(1, (introTicks + (introTicks < INTRO_TICKS ? partial : 0)) / INTRO_TICKS);
        if (fade < 1) SceneFrames.cards(g, width, height, FirstZanpakutoTimeline.END - FirstZanpakutoTimeline.ARRIVAL_END, 1);
        float turn = turning();
        if (turn != 0) backdrop(g, ZanpakutoCard.ALL.get(previous).id(), fade);
        backdrop(g, card().id(), fade * (1 - Math.min(1, Math.abs(turn))));
        cards(g, turn, fade);
    }

    private void backdrop(GuiGraphics g, String id, float alpha) {
        if (alpha <= 0) return;
        ResourceLocation texture = Reference.id("textures/gui/zanpakuto/backdrop_" + id + ".png");
        // 80x50 blurred paintings, stretched: linear filtering keeps them soft.
        minecraft.getTextureManager().getTexture(texture).setFilter(true, false);
        float scale = Math.max(width / 80F, height / 50F), w = 80 * scale, h = 50 * scale;
        SceneDraw.texture(g, texture, (width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2,
                0, 0, 1, 1, (int) (alpha * 255) << 24 | 0xFFFFFF);
    }

    /** The cards stand where the scene left them, so only their side lights fade on the way in, never the cards. */
    private void cards(GuiGraphics g, float turn, float fade) {
        int size = carousel.size();
        List<Integer> farFirst = new ArrayList<>(IntStream.range(0, size).boxed().toList());
        farFirst.sort(Comparator.comparingDouble(
                (Integer i) -> -Math.abs(ZanpakutoCarousel.offset(i, carousel.current(), turn, size))));
        for (int i : farFirst) {
            float offset = ZanpakutoCarousel.offset(i, carousel.current(), turn, size);
            var place = ZanpakutoCarousel.place(offset);
            card(g, ZanpakutoCard.ALL.get(i), place.x(), place.height(), place.dim(), place.alpha(),
                    1 + (.7F * Math.max(0, 1 - Math.abs(offset)) - 1) * fade);
        }
    }

    private void card(GuiGraphics g, ZanpakutoCard card, float x, float h, float dim, float alpha, float glow) {
        float unit = unit();
        card.draw(g, left() + x * unit, top() + (372 - h / 2) * unit, h * unit, dim, alpha, height * 2F, glow);
    }

    /** Lets a painter draw in screen units again, whatever the layout scale. */
    private void screenSpace(GuiGraphics g) {
        LayoutGeometry.Placement placement = placement();
        g.pose().scale(1 / placement.scale(), 1 / placement.scale(), 1);
        g.pose().translate(-placement.x(), -placement.y(), 0);
    }

    @Override
    protected LayoutContext context() {
        boolean intro = introTicks < INTRO_TICKS, asking = carousel.asking();
        return new LayoutContext()
                .text("title", title)
                .flag("shown", !intro)
                .flag("blank_title", !intro && blankTitle())
                .flag("asking", asking)
                .flag("can_choose", !intro && carousel.available())
                .flag("coming", !intro && !carousel.available())
                .flag("selected", true)
                .flag("never", false)
                .painter("under", (g, w, h) -> under(g))
                .painter("prev", (g, w, h) -> arrow(g, w, h, -1))
                .painter("next", (g, w, h) -> arrow(g, w, h, 1))
                .painter("shade", (g, w, h) -> shade(g))
                .painter("warning", (g, w, h) -> warning(g, w));
    }

    /** Position marks, "1 de 5" and the key hint, below the center card. */
    private void under(GuiGraphics g) {
        if (introTicks < INTRO_TICKS) return;
        int size = carousel.size();
        g.pose().pushPose();
        g.pose().translate(0, -420, 0);
        for (int i = 0; i < size; i++) {
            ZanpakutoCard card = ZanpakutoCard.ALL.get(i);
            boolean at = i == carousel.current();
            int side = at ? 10 : 6, x = 460 - size * 7 + i * 14 + 7;
            int color = card.available() || at ? card.color() : mix(NIGHT, card.color(), .45F);
            g.fill(x - side / 2 - 1, 431 - side / 2, x + side / 2 + 1, 433 + side / 2, 0xE602040E);
            g.fill(x - side / 2, 432 - side / 2, x + side / 2, 432 + side / 2, 0xFF000000 | color);
        }
        JournalArt.text(g, font, say("position", carousel.current() + 1, size), 460 + size * 7 + 14, 428,
                JournalArt.BODY, 0xFFA9B8CC, true);
        Component hint = say(carousel.available() ? "hint" : "hint_soon");
        JournalArt.centred(g, font, hint, 460, 500, Math.min(JournalArt.BODY, 900F / font.width(hint)), 0xFFA9B8CC);
        g.pose().popPose();
    }

    private void arrow(GuiGraphics g, int w, int h, int direction) {
        if (introTicks < INTRO_TICKS || turning() != 0) return;
        g.pose().pushPose();
        g.pose().scale(w / 56F, h / 47F, 1F);
        LayoutRenderer.drawSliceCell(g, JournalArt.gui("ui/button_wide.png"), 1, 4, 0, 0, 56, 47, 18, 10, 18, 10);
        g.pose().popPose();
        for (int i = 0; i < 5; i++) {
            int x = w / 2 + direction * (3 - i) - 1;
            g.fill(x, h / 2 - 1 - i * 3 / 2, x + 3, h / 2 + 1 - i * 3 / 2, 0xFFFFFFFF);
            g.fill(x, h / 2 - 1 + i * 3 / 2, x + 3, h / 2 + 1 + i * 3 / 2, 0xFFFFFFFF);
        }
    }

    /** Dims the carousel and shows the chosen card beside the window. */
    private void shade(GuiGraphics g) {
        g.flush();
        ZanpakutoCard.forgetDepth(); // the carousel's texts must stay under the shade
        g.pose().pushPose();
        screenSpace(g);
        g.fill(0, 0, width, height, SHADE);
        card(g, card(), 248, 486, 0, 1, 1);
        g.pose().popPose();
    }

    private void warning(GuiGraphics g, int w) {
        JournalArt.title(g, font, say("seal.title"), w / 2F, 58, w - 80, 1.7F, -3F, true);
        List<Component> lines = warning();
        List<List<FormattedCharSequence>> bullets = new ArrayList<>();
        float scale = JournalArt.LARGE;
        int total;
        do {
            bullets.clear();
            total = 0;
            for (Component line : lines.subList(1, lines.size())) {
                var wrapped = JournalArt.wrap(font, line, w - 76, scale);
                bullets.add(wrapped);
                total += wrapped.size();
            }
            scale -= .25F;
        } while (total > 6 && scale >= 1.25F);
        scale += .25F;
        float line = 9.5F * scale;
        var heard = JournalArt.wrap(font, lines.get(0), w - 56, scale);
        float y = heard.size() > 1 ? 88 : 96;
        for (var part : heard) {
            JournalArt.text(g, font, part, 40, y, scale, 0xFF000000 | card().bright(), true);
            y += line;
        }
        y = 132;
        for (var bullet : bullets) {
            g.fill(40, (int) y + 3, 45, (int) (y + 29), 0xFFF80030);
            float at = y;
            for (var part : bullet) {
                JournalArt.text(g, font, part, 56, at, scale, 0xFFF2F6FF, true);
                at += line;
            }
            y += Math.max(46, bullet.size() * line + 8);
        }
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8)
            out |= (int) ((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        return out;
    }

    /** The focus ring shows on the warning, and on the carousel once the player moves with Tab. */
    private void focusRing(GuiGraphics g) {
        LayoutGeometry.Placement placement = placement();
        String id = focusedId();
        if (id == null || placement == null || introTicks < INTRO_TICKS || !carousel.asking() && !tabbed) return;
        g.pose().pushPose();
        g.pose().translate(placement.x(), placement.y(), 0);
        g.pose().scale(placement.scale(), placement.scale(), 1);
        focusRing(g, id);
        g.pose().popPose();
    }
}
