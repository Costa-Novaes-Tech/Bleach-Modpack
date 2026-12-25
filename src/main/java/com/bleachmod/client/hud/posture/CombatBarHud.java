package com.bleachmod.client.hud.posture;

import com.bleachmod.mixin.client.GuiMessageAccessor;
import com.bleachmod.Reference;
import com.bleachmod.client.hud.FoodHud;
import com.bleachmod.client.hud.ReleaseMark;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.client.posture.ClientPosture;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.posture.CombatPosture;
import com.bleachmod.common.posture.SlotStatus;
import com.bleachmod.common.technique.TechniqueRefusal;
import com.bleachmod.init.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** Combat hotbar: medal, four technique slots and items 5-9 in place of the vanilla hotbar while in posture. */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class CombatBarHud {
    private static final long NAMES_MS = 3000, MESSAGE_MS = 1500, SHAKE_MS = 200, FLASH_MS = 300;
    /** Room the bar takes from the bottom; vanilla food, armor and air are pushed above it. */
    private static final int VANILLA_LIFT = 50;
    /** Extra room for the horse jump meter, drawn between the bar and the food. */
    private static final int JUMP_ROOM = 8, JUMP_RAISE = 21;

    private static final SlotStatus.Cooldown[] COOLDOWNS = new SlotStatus.Cooldown[4];
    private static final long[] READY_AT = new long[4];
    private static long ticks;
    private static boolean jumpRaised;

    // What the last frame that drew the bar showed; null when it was not drawn.
    private static SlotState[] shownSlots;
    private static String shownKey, shownMedal;
    private static CombatPosture shownPosture;
    private static FormTransition transition;
    private static int flipped;
    private static long namesFrom;

    private static ClientPosture.LastRefusal seen, message;
    private static long refusedAt;
    private static int refusedSlot;

    static {
        reset();
    }

    private CombatBarHud() { }

    private static void reset() {
        for (int i = 0; i < 4; i++) {
            COOLDOWNS[i] = new SlotStatus.Cooldown();
            READY_AT[i] = 0;
        }
        shownSlots = null;
        shownKey = null;
        transition = null;
        seen = message = null;
        refusedAt = 0;
    }

    @Nullable
    private static PlayerData data() {
        var player = Minecraft.getInstance().player;
        if (player == null) return null;
        var data = PlayerCapability.get(player).orElse(null);
        return data != null && data.isDataLoaded() && data.getStatus().hasCreatedCharacter() ? data : null;
    }

    /** The vanilla hotbar gives way to ours. */
    private static boolean replacesHotbar() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !ClientVisualConfig.COMBAT_BAR.get())
            return false;
        var data = data();
        return data != null && ClientPosture.current() != CombatPosture.NONE;
    }

    /** True while the bar is on screen, so other HUD pieces can step aside. */
    public static boolean visible() {
        return replacesHotbar() && !(Minecraft.getInstance().screen instanceof LayoutScreen);
    }

    /** True while the item belt of the bar is on screen. */
    public static boolean beltVisible(int screenWidth) {
        return visible() && new SlotStatus.Layout(screenWidth, false).beltShown();
    }

    /** The release that is on, null without one. */
    public static ReleaseMark release(PlayerData data) {
        if (!SlotState.released(data)) return null;
        if (SlotState.quincy(data)) return ReleaseMark.VOLLSTANDIG;
        return ReleaseMark.of(data.getCharacter().getZanpakutoIdentity(), data.getCharacter().getActiveForm());
    }

    @SubscribeEvent
    public static void cancelVanilla(RenderGuiOverlayEvent.Pre event) {
        var overlay = event.getOverlay();
        boolean hotbar = overlay == VanillaGuiOverlay.HOTBAR.type();
        if (!hotbar && overlay != VanillaGuiOverlay.EXPERIENCE_BAR.type() && overlay != VanillaGuiOverlay.ITEM_NAME.type())
            return;
        if (!replacesHotbar()) return;
        event.setCanceled(true);
        if (hotbar && Minecraft.getInstance().gui instanceof ForgeGui gui) {
            int lift = (int) Math.ceil(VANILLA_LIFT * new SlotStatus.Layout(event.getWindow().getGuiScaledWidth(), false).scale()) + (Minecraft.getInstance().player.jumpableVehicle() != null ? JUMP_ROOM : 0);
            gui.leftHeight = Math.max(gui.leftHeight, lift);
            gui.rightHeight = Math.max(gui.rightHeight, lift);
        }
    }

    // Lowest priority: an overlay another listener cancels gets no Post, and the pose would leak.
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void raiseJumpMeter(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.JUMP_BAR.type() || !replacesHotbar()) return;
        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().translate(0, -JUMP_RAISE, 0);
        jumpRaised = true;
    }

    @SubscribeEvent
    public static void restoreJumpMeter(RenderGuiOverlayEvent.Post event) {
        if (!jumpRaised || event.getOverlay() != VanillaGuiOverlay.JUMP_BAR.type()) return;
        event.getGuiGraphics().pose().popPose();
        jumpRaised = false;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        var mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        ticks++;
        var data = data();
        if (data == null) return;
        int[] values = data.getStatus().getHudCooldowns();
        boolean sound = false;
        for (int i = 0; i < 4; i++) {
            if (COOLDOWNS[i].update(values[i], ticks) && ClientPosture.current() != CombatPosture.NONE
                    && ClientPosture.current() != CombatPosture.HAKUDA) {
                READY_AT[i] = System.currentTimeMillis();
                sound = true;
            }
        }
        if (sound) play(ModSounds.POSTURE_READY.get());
        refusal();
    }

    private static void refusal() {
        var last = ClientPosture.lastRefusal();
        if (last == null || last == seen) return;
        boolean repeat = seen != null && message != null && SlotStatus.repeats(message.slot(), message.reason(),
                message.timeMs(), last.slot(), last.reason(), last.timeMs());
        seen = last;
        refusedAt = last.timeMs();
        refusedSlot = last.slot();
        if (repeat) return;
        message = last;
        play(ModSounds.POSTURE_REFUSED.get());
    }

    private static void play(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1F));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    public static final IGuiOverlay OVERLAY = (gui, g, partialTick, width, height) -> {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || mc.screen instanceof LayoutScreen) return;
        var data = data();
        if (data == null) return;
        long now = System.currentTimeMillis();
        CombatPosture posture = ClientPosture.current();
        int floor = height - Math.max(gui.leftHeight, gui.rightHeight) - 1;
        if (posture != CombatPosture.NONE && ClientVisualConfig.COMBAT_BAR.get()) {
            bar(mc, g, data, posture, width, height, floor, now, ticks + partialTick);
        } else {
            shownSlots = null;
            transition = null;
            if (SlotState.released(data)) smallMedal(mc, g, data, width, height);
            message(g, mc.font, width, floor, now);
        }
    };

    private static void smallMedal(Minecraft mc, GuiGraphics g, PlayerData data, int width, int height) {
        String form = SlotState.formTheme(data).medal;
        int x = width / 2 - 91 - 4 - SlotPainter.medalWidth(form, 22);
        if (!mc.player.getOffhandItem().isEmpty() && mc.player.getMainArm() == HumanoidArm.RIGHT) x -= 29;
        SlotPainter.medal(g, form, x, height - 23, 22);
    }

    /** The refusal line, its bottom at floor. Returns whether it was drawn. */
    private static boolean message(GuiGraphics g, Font font, int width, int floor, long now) {
        if (message == null || now - message.timeMs() >= MESSAGE_MS) return false;
        var lines = font.split(message.text(), width - 24);
        int y = floor - lines.size() * 10 - 3;
        for (var line : lines) {
            int w = font.width(line);
            g.fill((width - w) / 2 - 8, y, (width + w) / 2 + 8, y + 13, 0xD73C080E);
            g.drawString(font, line, (width - w) / 2, y + 3, 0xFFFFCEC4, true);
            y += 10;
        }
        return true;
    }

    private static void bar(Minecraft mc, GuiGraphics g, PlayerData data, CombatPosture posture, int width, int height,
                            int floor, long now, double time) {
        var layout = new SlotStatus.Layout(width, false);
        var font = mc.font;
        int y = height - 40;
        var theme = posture == CombatPosture.HAKUDA ? SlotState.Theme.HAKUDA : SlotState.formTheme(data);
        String identity = data.getCharacter().getZanpakutoIdentity();

        if (posture == CombatPosture.ZANJUTSU && CharacterData.ASAUCHI.equals(identity)) {
            shownSlots = null;
            var text = TechniqueRefusal.text(new TechniqueRefusal.Refusal(TechniqueRefusal.Reason.ASAUCHI, 0), 0);
            int medal = SlotPainter.medalWidth("sealed", 34);
            int x = layout.slotsLeft() - 4 - medal;
            shrink(g, layout, width, height);
            background(g, layout, y);
            SlotPainter.medal(g, "sealed", x, y - 2, 34);
            var lines = font.split(text, 132);
            for (int i = 0; i < lines.size(); i++)
                g.drawString(font, lines.get(i), layout.slotsLeft() + 2, y + 17 - lines.size() * 5 + i * 10, 0xFFF0F4FA, true);
            // Keys 5-9 still pick items.
            if (layout.beltShown()) belt(mc, g, layout, y, theme);
            g.pose().popPose();
            food(g, layout, width, height);
            message(g, font, width, floor, now);
            return;
        }

        SlotState[] slots = SlotState.read(data, posture, COOLDOWNS, time);
        String form = SlotState.quincy(data) ? Boolean.toString(data.getQuincy().isVollstandigActive())
                : data.getCharacter().getActiveForm();
        String key = posture + "|" + identity + "|" + form;
        boolean reduced = ClientVisualConfig.REDUCE_MOTION.get();
        if (shownSlots == null || shownPosture != posture) {
            transition = null;
            namesFrom = now;
        } else if (!key.equals(shownKey)) {
            boolean sealing = "sealed".equals(form) || "false".equals(form);
            boolean drained = sealing && !"false".equals(form) && !data.getResources().areCostsDisabled()
                    && data.getResources().getCurrentReiatsu()
                    <= data.getResources().getMaxReiatsu() * (Reference.REVERT_REIATSU_RATIO + .02F);
            var mode = reduced ? FormTransition.Mode.FADE : drained ? FormTransition.Mode.DRAINED
                    : sealing ? FormTransition.Mode.SEAL : FormTransition.Mode.RELEASE;
            transition = new FormTransition(shownSlots, shownMedal, mode, now);
            flipped = 0;
            // The server's reason line sits where the names would be.
            namesFrom = drained ? 0 : now + transition.length();
        }
        shownKey = key;
        shownPosture = posture;
        if (transition != null && transition.done(now)) transition = null;
        if (transition == null) {
            shownSlots = slots;
            shownMedal = theme.medal;
        }

        shrink(g, layout, width, height);
        background(g, layout, y);
        // Hakuda has no form of its own: the medal only reminds of a release that is still running.
        if (posture != CombatPosture.HAKUDA || SlotState.released(data)) {
            String medal = posture == CombatPosture.HAKUDA ? SlotState.formTheme(data).medal : theme.medal;
            if (transition != null) medal = transition.medal(medal, now);
            SlotPainter.medal(g, medal, layout.slotsLeft() - 4 - SlotPainter.medalWidth(medal, 34), y - 2, 34);
        }

        KeyMapping[] keys = ModKeybinds.combatSlots();
        for (int i = 0; i < 4; i++) {
            var face = transition == null ? new FormTransition.Face(slots[i], 1, 1, false) : transition.face(i, slots[i], now);
            boolean refused = refusedSlot == i + 1 && now - refusedAt < SHAKE_MS;
            int x = layout.slotX(i) + (refused && !reduced ? ((now - refusedAt) / 40 % 2 == 0 ? 2 : -2) : 0);
            float flash = 1 - (now - READY_AT[i]) / (float) FLASH_MS;
            if (face.alpha() < 1) fade(g, face.alpha());
            SlotPainter.slot(g, font, x, y, face.slot(), i + 1, keys[i].getTranslatedKeyMessage(), refused,
                    reduced ? 0 : flash, face.width());
            if (face.alpha() < 1) fade(g, 1);
            if (face.turning()) {
                if ((flipped & 1 << i) == 0) {
                    flipped |= 1 << i;
                    play(ModSounds.POSTURE_SLOT_FLIP.get());
                }
                if (transition.mode == FormTransition.Mode.RELEASE) streak(g, x, y, face.slot().theme().light);
            }
        }
        if (layout.beltShown()) belt(mc, g, layout, y, theme);
        g.pose().popPose();
        food(g, layout, width, height);

        if (!message(g, font, width, floor, now)) names(g, font, data, posture, slots, keys, theme, width, floor, now);
    }

    /** The bar shrinks around the bottom centre; its names and messages keep their size. */
    private static void shrink(GuiGraphics g, SlotStatus.Layout layout, int width, int height) {
        g.pose().pushPose();
        g.pose().translate(width / 2F, height, 0);
        g.pose().scale(layout.scale(), layout.scale(), 1);
        g.pose().translate(-width / 2F, -height, 0);
    }

    private static void fade(GuiGraphics g, float alpha) {
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
    }

    /** Slanted light over the turning slot, kept inside the bar. */
    private static void streak(GuiGraphics g, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 20);
        for (int row = 0; row < 36; row++) {
            int left = x + 19 - row / 4;
            g.fill(left, y + row, left + 4, y + row + 1, SlotPainter.argb(210, color));
        }
        g.pose().popPose();
    }

    /** Own backing so the bar reads over any scenery. */
    private static void background(GuiGraphics g, SlotStatus.Layout layout, int y) {
        int x = layout.slotsLeft();
        for (int row = 4; row <= 30; row++) {
            int left = row <= 22 ? x - 32 - (row - 4) * 12 / 18 : x - 44 + (row - 22) * 10 / 8;
            int right = layout.right() + 8 - (row - 4) * 6 / 26;
            g.fill(left, y + row, right, y + row + 1, 0x78040810);
        }
    }

    /** Rice balls over the belt, in full size: only their place follows the scale of the bar. */
    private static void food(GuiGraphics g, SlotStatus.Layout layout, int width, int height) {
        float scale = layout.scale(), centre = width / 2F, right = layout.beltX() + 5 * layout.beltStep() - 1;
        FoodHud.belt(g, centre + (layout.beltX() - centre) * scale, centre + (right - centre) * scale, height - 34 * scale);
    }

    private static void belt(Minecraft mc, GuiGraphics g, SlotStatus.Layout layout, int y, SlotState.Theme theme) {
        var inventory = mc.player.getInventory();
        for (int i = 0; i < 5; i++) {
            int x = layout.beltX() + i * layout.beltStep(), top = y + 7;
            if (layout.beltFramed()) {
                g.fill(x, top, x + 17, top + 17, 0x96060A12);
                g.renderOutline(x + 1, top + 1, 15, 15, SlotPainter.argb(165,
                        (theme.color >> 1) & 0x7F7F7F));
            }
            var stack = inventory.getItem(4 + i);
            if (!stack.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + (layout.beltFramed() ? 2.5F : 0), top + 2, 0);
                g.pose().scale(.75F, .75F, 1);
                g.renderItem(stack, 0, 0);
                g.renderItemDecorations(mc.font, stack, 0, 0);
                g.pose().popPose();
            }
            var key = mc.options.keyHotbarSlots[4 + i].getTranslatedKeyMessage().getString();
            SlotPainter.centered(g, mc.font, mc.font.plainSubstrByWidth(key, layout.beltStep()),
                    x + (layout.beltFramed() ? 9 : 6), top + 18, 0xC8C8D0DC, true);
        }
    }

    /** Vanilla action bar messages are drawn right above the reserved height, where the names go: while one is up, the names step above it. */
    private static final int MESSAGE_ROOM = 15;

    public static int messageLift() {
        return ((GuiMessageAccessor) Minecraft.getInstance().gui).bleachmod$overlayMessageTime() > 0 ? MESSAGE_ROOM : 0;
    }

    /** Text at x, narrower when it would pass {@code room}: a technique name is never cut. */
    private static void fitted(GuiGraphics g, Font font, String text, int x, int y, int room, boolean right) {
        int w = font.width(text);
        float scale = Math.min(1F, room / (float) w);
        g.pose().pushPose();
        g.pose().translate(right ? x - w * scale : x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, 0xFFF0F4FA, true);
        g.pose().popPose();
    }

    private static void names(GuiGraphics g, Font font, PlayerData data, CombatPosture posture, SlotState[] slots,
                              KeyMapping[] keys, SlotState.Theme theme, int width, int floor, long now) {
        boolean recent = now >= namesFrom && now - namesFrom < NAMES_MS;
        boolean always = ClientVisualConfig.COMBAT_BAR_NAMES.get();
        if (transition != null || !recent && !always) return;
        int cx = width / 2, half = Math.min(200, cx - 12);
        floor -= messageLift();
        boolean hakuda = posture == CombatPosture.HAKUDA;
        int lines = 0;
        if (hakuda) {
            if (recent) {
                var hint = font.split(Component.translatable("hud.bleachmod.posture.hakuda_hint"), width - 16);
                lines = hint.size();
                for (int i = 0; i < lines; i++)
                    g.drawCenteredString(font, hint.get(i), cx, floor - (lines - i) * 10, 0xFFF0F4FA);
            }
        } else {
            lines = 2;
            for (int i = 0; i < 4; i++) {
                if (slots[i].name() == null) continue;
                String text = keys[i].getTranslatedKeyMessage().getString() + "  " + slots[i].name().getString();
                fitted(g, font, text, i % 2 == 0 ? cx - 6 : cx + 8, floor - 20 + i / 2 * 10, half, i % 2 == 0);
            }
        }
        if (!recent) return;
        String title = font.plainSubstrByWidth(SlotState.title(data, posture).getString(), width - 60);
        int brush = Math.max(100, font.width(title) + 44), top = floor - lines * 10 - 19;
        RenderSystem.enableBlend();
        g.blit(Reference.id("textures/gui/ui/title_brush_small.png"), cx - brush / 2, top, brush, 18, 0, 0, 198, 36, 198, 36);
        SlotPainter.centered(g, font, title, cx - 4, top + 5, SlotPainter.argb(255, theme.light), true);
    }
}
