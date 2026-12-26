package com.bleachmod.client.gui.layout;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A full screen layout whose controls also work from the keyboard. Every control is an element of the layout; an invisible
 * {@link Target} stands over it so that Tab, the arrows, Enter, Space and the narrator behave as with vanilla widgets.
 * The mouse is handled by the screen itself, in art pixels.
 */
public abstract class ArtScreen extends LayoutScreen {
    private final List<Target> targets = new ArrayList<>();

    protected ArtScreen(Component title, String layoutId) {
        super(title, layoutId);
    }

    /** An invisible, focusable control over the element {@code id}. */
    public final class Target extends AbstractButton {
        private final String id;
        private final Supplier<Component> narration;
        private final Runnable press;

        private Target(String id, int x, int y, int w, int h, Supplier<Component> narration, Runnable press) {
            super(x, y, w, h, Component.empty());
            this.id = id;
            this.narration = narration;
            this.press = press;
        }

        public String id() {
            return id;
        }

        @Override
        public Component getMessage() {
            return narration.get();
        }

        @Override
        public void onPress() {
            press.run();
        }

        /** The press action plays its own sound: a locked choice stays silent. */
        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (key != GLFW.GLFW_KEY_ENTER && key != GLFW.GLFW_KEY_KP_ENTER && key != GLFW.GLFW_KEY_SPACE) return false;
            onPress();
            return true;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return false;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    @Override
    protected void clearWidgets() {
        super.clearWidgets();
        targets.clear();
    }

    /** Adds the target of element {@code id}; Tab follows the order of these calls. */
    protected void target(String id, Supplier<Component> narration, Runnable press) {
        int[] box = box(id);
        LayoutGeometry.Placement placement = placement();
        if (box == null || placement == null) return;
        Target target = new Target(id, Math.round(placement.toScreenX(box[0])), Math.round(placement.toScreenY(box[1])),
                Math.round(box[2] * placement.scale()), Math.round(box[3] * placement.scale()), narration, press);
        targets.add(target);
        addRenderableWidget(target);
    }

    /** Id of the control with keyboard focus, or null. */
    protected String focusedId() {
        return getFocused() instanceof Target target ? target.id() : null;
    }

    protected void focus(String id) {
        Target next = null;
        for (Target target : targets) if (target.id().equals(id)) next = target;
        if (getFocused() == next) return;
        if (getFocused() instanceof Target old) old.setFocused(false);
        setFocused(next);
        if (next != null) next.setFocused(true);
    }

    private void step(int direction) {
        if (targets.isEmpty()) return;
        int index = targets.indexOf(getFocused());
        int next = index < 0 ? direction > 0 ? 0 : targets.size() - 1 : Math.floorMod(index + direction, targets.size());
        focus(targets.get(next).id());
        narrate();
    }

    /** Reads the focused control again, after its value changed. */
    protected void narrate() {
        triggerImmediateNarration(true);
    }

    protected void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Left and right over a control that holds a value; false when this one holds none. */
    protected boolean adjust(String id, int direction, boolean fine) {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        boolean left = key == GLFW.GLFW_KEY_LEFT, right = key == GLFW.GLFW_KEY_RIGHT;
        if (left || right) {
            String id = focusedId();
            if (id == null || !adjust(id, right ? 1 : -1, hasShiftDown())) step(right ? 1 : -1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            step(key == GLFW.GLFW_KEY_DOWN ? 1 : -1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---- layout geometry ----

    protected LayoutGeometry.Placement placement() {
        GuiLayout layout = GuiLayouts.get(layoutId);
        return layout == null ? null : LayoutGeometry.place(layout, width, height);
    }

    private GuiLayout.Element element(String id) {
        GuiLayout layout = GuiLayouts.get(layoutId);
        if (layout != null)
            for (GuiLayout.Element element : layout.elements())
                if (element.common().id().equals(id)) return element;
        return null;
    }

    /** {x, y, w, h} of an element with a size, in art pixels, or null. */
    protected int[] box(String id) {
        GuiLayout.Element element = element(id);
        if (element == null) return null;
        int x = element.common().x(), y = element.common().y();
        if (element instanceof GuiLayout.Canvas canvas) return new int[]{x, y, canvas.w(), canvas.h()};
        if (element instanceof GuiLayout.Button button) return new int[]{x, y, button.w(), button.h()};
        if (element instanceof GuiLayout.Image image) return new int[]{x, y, image.w(), image.h()};
        return null;
    }

    /** The point in art pixels relative to the element's corner, or null when it is outside it. */
    protected double[] inside(String id, double mouseX, double mouseY) {
        int[] box = box(id);
        LayoutGeometry.Placement placement = placement();
        if (box == null || placement == null) return null;
        double x = (mouseX - placement.x()) / placement.scale() - box[0];
        double y = (mouseY - placement.y()) / placement.scale() - box[1];
        return x >= 0 && y >= 0 && x < box[2] && y < box[3] ? new double[]{x, y} : null;
    }

    // ---- drawing ----

    /** True when the title picture has no words for this language, so the layout writes them ("blank_title"). */
    protected boolean blankTitle() {
        return element("title") instanceof GuiLayout.Image image
                && LayoutRenderer.localized(image.texture()).equals(image.texture());
    }

    /** A picture that covers the whole screen, cropped to keep its shape, under a flat shade. */
    protected void cover(GuiGraphics g, ResourceLocation texture, int textureWidth, int textureHeight, int shade) {
        double scale = Math.max((double) width / textureWidth, (double) height / textureHeight);
        int w = (int) Math.ceil(textureWidth * scale), h = (int) Math.ceil(textureHeight * scale);
        g.blit(texture, (width - w) / 2, (height - h) / 2, w, h, 0, 0, textureWidth, textureHeight, textureWidth, textureHeight);
        g.fill(0, 0, width, height, shade);
    }

    /** A frame {@code t} art pixels thick, inside the box. */
    public static void frame(GuiGraphics g, int x, int y, int w, int h, int color, int t) {
        g.fill(x, y, x + w, y + t, color);
        g.fill(x, y + h - t, x + w, y + h, color);
        g.fill(x, y + t, x + t, y + h - t, color);
        g.fill(x + w - t, y + t, x + w, y + h - t, color);
    }

    /** The keyboard focus of a plain button: a light frame just around it. */
    protected void focusRing(GuiGraphics g, String id) {
        int[] box = box(id);
        if (box != null) frame(g, box[0] - 3, box[1] - 3, box[2] + 6, box[3] + 6, 0xFFA8E6FF, 2);
    }
}
