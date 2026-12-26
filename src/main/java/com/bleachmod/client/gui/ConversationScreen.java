package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutInteraction;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ConversationAnswerC2S;
import com.bleachmod.common.network.s2c.ConversationS2C;
import com.bleachmod.server.dialogue.ConversationService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;


/**
 * Somebody talking: their name, the line writing itself out and up to three numbered replies. The world stays in full view;
 * only the HUD and the hand step aside. The first click finishes the line, the next one goes on.
 */
public final class ConversationScreen extends LayoutScreen {
    private static final String LAYOUT = "conversation";
    /** Ticks without an answer from the server before the box gives up. */
    private static final int PATIENCE = 60;

    private ConversationS2C line;
    /** The line, wrapped and cut into boxes of as many rows as the layout shows. */
    private final TypedLine typed = new TypedLine();
    private int selected, waited;
    private boolean waiting;

    private ConversationScreen(ConversationS2C line) {
        super(line.name(), LAYOUT);
        this.line = line;
    }

    /** Shows a line, in the box that is already open if there is one. Never closes another screen. */
    public static void show(ConversationS2C line) {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof ConversationScreen open) open.receive(line);
        else if (mc.screen == null) mc.setScreen(new ConversationScreen(line));
    }

    private void receive(ConversationS2C next) {
        line = next;
        selected = waited = 0;
        waiting = false;
        typed.restart();
        wrap();
    }

    @Override
    protected void init() {
        typed.start();
        wrap();
    }

    private void wrap() { typed.wrap(font, line.text().getString(), LAYOUT, false); }

    /** The replies wait for the whole line. */
    private int replies() { return typed.lastPage() && !typed.writing() && !waiting ? line.replies().size() : 0; }

    @Override
    protected LayoutContext context() {
        int replies = replies();
        var context = new LayoutContext()
                .text("name", line.name())
                .text("line", typed.visible())
                .text("next_label", Component.translatable(typed.lastPage() && !line.more() && line.replies().isEmpty()
                        ? "screen.bleachmod.conversation.close" : "screen.bleachmod.conversation.next"))
                .flag("can_go_on", !typed.writing() && !waiting && (!typed.lastPage() || line.replies().isEmpty()));
        // They sit right above the box: with fewer than three, the slots on top stay empty.
        int first = ConversationService.MAX_REPLIES - replies;
        for (int i = 0; i < replies; i++) {
            int slot = first + i;
            context.flag("reply" + slot, true).flag("reply" + slot + "_selected", i == selected)
                    .text("reply" + slot + "_text", (i + 1) + " · " + line.replies().get(i).getString());
        }
        return context;
    }

    @Override
    protected void onAction(String action) {
        if (action.startsWith("reply:")) pick(Integer.parseInt(action.substring(6)) - (ConversationService.MAX_REPLIES - line.replies().size()));
        else goOn();
    }

    private void pick(int reply) {
        if (reply < 0 || reply >= replies()) return;
        send(reply);
    }

    /** Finishes the line, turns to the rest of it, asks for the next one or closes the box, whichever comes first. */
    private void goOn() {
        if (waiting) return;
        if (typed.writing()) typed.finish();
        else if (!typed.lastPage()) typed.turn();
        else if (!line.replies().isEmpty()) return;
        else if (line.more()) send(ConversationService.CONTINUE);
        else onClose();
    }

    private void send(int choice) {
        waiting = true;
        waited = 0;
        NetworkHandler.sendToServer(new ConversationAnswerC2S(line.token(), choice));
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return;
        var speaker = minecraft.level.getEntity(line.speakerId());
        if (speaker == null || speaker.distanceToSqr(minecraft.player) > ConversationService.REACH * ConversationService.REACH
                || waiting && ++waited > PATIENCE) onClose();
    }

    @Override
    public void mouseMoved(double x, double y) {
        LayoutInteraction.Hit hit = interaction.hitAt(x, y);
        if (hit != null && hit.action() != null && hit.action().startsWith("reply:"))
            selected = Integer.parseInt(hit.action().substring(6)) - (ConversationService.MAX_REPLIES - line.replies().size());
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        goOn();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int replies = replies();
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + replies) pick(key - GLFW.GLFW_KEY_1);
        else if (replies > 0 && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W)) selected = (selected + replies - 1) % replies;
        else if (replies > 0 && (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S)) selected = (selected + 1) % replies;
        else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            if (replies > 0) pick(selected);
            else goOn();
        } else return super.keyPressed(key, scan, modifiers);
        return true;
    }

    /** The place and the speaker are the picture: nothing darkens them. */
    @Override
    public void renderBackground(GuiGraphics graphics) {}

    // ---- what steps aside ----

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
    public static final class Curtain {
        private Curtain() {}

        private static boolean open() {
            var screen = Minecraft.getInstance().screen;
            return screen instanceof ConversationScreen || screen instanceof NpcTalkScreen;
        }

        /** Mission notices still show: a conversation is where missions begin and end. */
        @SubscribeEvent
        public static void hud(RenderGuiOverlayEvent.Pre event) {
            if (open() && !"bleach_toast".equals(event.getOverlay().id().getPath())) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void hand(RenderHandEvent event) { if (open()) event.setCanceled(true); }
    }

    // ---- captures ----

    void qaGoOn() { goOn(); }

    void qaPick(int reply) { pick(reply); }

}
