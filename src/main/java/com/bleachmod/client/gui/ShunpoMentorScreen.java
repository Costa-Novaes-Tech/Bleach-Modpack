package com.bleachmod.client.gui;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.data.StatusData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.UpdateSkillC2S;
import com.bleachmod.entity.QuestNpcEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/**
 * Interactive training menu for Yoruichi, teaching Shunpo once 3 dodges and 100 SP are met.
 */
public final class ShunpoMentorScreen extends Screen {
    private static final int SHUNPO_COST = 100;
    private final String npcId;
    private final int entityId;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private Button learnButton;

    public ShunpoMentorScreen(String npcId, int entityId) {
        super(Component.translatable("screen.bleachmod.shunpo_mentor.title"));
        this.npcId = npcId;
        this.entityId = entityId;
    }

    private PlayerData data() {
        return minecraft == null || minecraft.player == null
                ? null : PlayerCapability.get(minecraft.player).orElse(null);
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, width - 20);
        panelHeight = Math.min(200, height - 48);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2 - 10;

        int buttonY = top + panelHeight + 6;
        learnButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.bleachmod.shunpo_mentor.learn", SHUNPO_COST),
                button -> NetworkHandler.sendToServer(
                        new UpdateSkillC2S("shunpo", UpdateSkillC2S.SkillAction.PURCHASE, entityId)
                )
        ).bounds(left, buttonY, (panelWidth - 6) / 2, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.done"),
                button -> onClose()
        ).bounds(left + (panelWidth + 6) / 2, buttonY, (panelWidth - 6) / 2, 20).build());

        refreshButtonState();
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) {
            onClose();
            return;
        }
        Entity entity = minecraft.level.getEntity(entityId);
        if (!(entity instanceof QuestNpcEntity) || minecraft.player.distanceToSqr(entity) > 64.0D) {
            onClose();
            return;
        }
        refreshButtonState();
    }

    private void refreshButtonState() {
        if (learnButton == null) {
            return;
        }
        PlayerData data = data();
        if (data == null) {
            learnButton.active = false;
            return;
        }
        boolean isShinigami = "shinigami".equals(data.getCharacter().getRace());
        boolean alreadyLearned = data.getSkills().getLevel("shunpo") >= 1;
        boolean dodgesMet = data.getStatus().getDodgePracticeCount() >= StatusData.SHUNPO_REQUIRED_DODGES;
        boolean enoughSp = data.getResources().getTrainingPoints() >= SHUNPO_COST;
        boolean notExhausted = !data.getResources().isStaminaExhausted();
        learnButton.active = !alreadyLearned && isShinigami && dodgesMet && enoughSp && notExhausted;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xCC11131A);
        graphics.renderOutline(left, top, panelWidth, panelHeight, 0xFF555E70);

        graphics.drawCenteredString(font, title, width / 2, top + 14, 0xFFFFFFFF);
        graphics.drawString(font, Component.translatable("screen.bleachmod.shunpo_mentor.subtitle"), left + 16, top + 36, 0xFFB8C2D1);

        PlayerData data = data();
        if (data != null) {
            boolean isShinigami = "shinigami".equals(data.getCharacter().getRace());
            int dodges = data.getStatus().getDodgePracticeCount();
            int sp = (int) Math.floor(data.getResources().getTrainingPoints());
            boolean learned = data.getSkills().getLevel("shunpo") >= 1;

            int y = top + 64;
            graphics.drawString(font, Component.translatable("screen.bleachmod.shunpo_mentor.race_req"),
                    left + 16, y, isShinigami ? 0xFF7BE88C : 0xFFE87B7B);
            y += 18;
            graphics.drawString(font, Component.translatable("screen.bleachmod.shunpo_mentor.dodges",
                    dodges, StatusData.SHUNPO_REQUIRED_DODGES),
                    left + 16, y, dodges >= StatusData.SHUNPO_REQUIRED_DODGES ? 0xFF7BE88C : 0xFFE8C87B);
            y += 18;
            graphics.drawString(font, Component.translatable("screen.bleachmod.shunpo_mentor.cost",
                    SHUNPO_COST, sp),
                    left + 16, y, sp >= SHUNPO_COST ? 0xFF7BE88C : 0xFFE8C87B);
            y += 26;

            if (learned) {
                double mastery = data.getCharacter().getMastery("hoho", "shunpo");
                graphics.drawString(font, Component.translatable("screen.bleachmod.shunpo_mentor.learned",
                        String.format("%.1f", mastery)), left + 16, y, 0xFF7BE88C);
            } else {
                graphics.drawWordWrap(font, Component.translatable("screen.bleachmod.shunpo_mentor.hint"),
                        left + 16, y, panelWidth - 32, 0xFFD0D7E2);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
