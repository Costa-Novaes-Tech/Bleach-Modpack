package com.bleachmod.client.hud;

import com.bleachmod.client.gui.PathTexts;
import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.progression.PathModel;
import com.bleachmod.common.quest.CampaignMission;
import com.bleachmod.common.quest.KonSchoolQuest;
import com.bleachmod.common.quest.PlayerQuestData;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestService;
import com.bleachmod.common.quest.QuestType;
import com.bleachmod.common.quest.QuestWaypoint;
import com.bleachmod.common.quest.StoryQuestService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/** Accepted quests, ordered by importance, with the tracked quest expanded at the top. */
public final class TrackedQuestHud {
    private static final int GOLD = 0xE8C547;
    private static final int MUTED = 0xBDB5CA;
    private static final int LINE_HEIGHT = 11;
    private static final int MAX_CARDS = 3;
    private static final int ORDER_RED = 0xE8584C;

    private TrackedQuestHud() {}

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
        PlayerCapability.get(mc.player).ifPresent(data ->
                render(mc, graphics, data, width, height,
                        data.isDataLoaded() && data.getStatus().hasCreatedCharacter()
                                && "shinigami".equals(data.getCharacter().getRace())));
    };

    private static void render(Minecraft mc, GuiGraphics graphics, PlayerData playerData, int screenWidth, int screenHeight, boolean hasZanpakutoGuide) {
        PlayerQuestData data = playerData.getPlayerQuestData();
        List<Quest> accepted = data.getAcceptedQuestsForHud().stream()
                .filter(q -> !q.isStory() || hasZanpakutoGuide).toList();
        PathModel.PathEntry path = PathTracker.current(playerData);
        var order = com.bleachmod.client.order.OrderClientEvents.tracked();
        if (accepted.isEmpty() && path == null && order == null) return;
        int width = Math.min(224, screenWidth / 2 - 12);
        var status = com.bleachmod.client.gui.layout.GuiLayouts.get("hud_status");
        if (status != null) {
            var placement = com.bleachmod.client.gui.layout.LayoutGeometry.place(status, screenWidth, screenHeight);
            width = Math.min(width, (int) (screenWidth - placement.x() - status.width() * placement.scale() - 18));
        }
        if (width < 100) return;
        int x = screenWidth - width - 6;
        int y = 8;
        int bottom = Math.min(screenHeight - 65, screenHeight * 2 / 3);
        if (hasZanpakutoGuide) bottom = Math.min(bottom, (int) ZanpakutoHud.topEdge(screenWidth, screenHeight) - 6);
        if (bottom < 80) return;
        // A tracked order takes the expanded slot; the quests collapse below it.
        if (order != null) y = renderOrder(mc, graphics, order, x, y, width, bottom);
        if (!accepted.isEmpty()) {
            graphics.drawString(mc.font, Component.translatable("hud.bleachmod.quests.title", accepted.size()), x + 6, y, MUTED, false);
            y += 14;
        }
        int shown = 0;
        for (Quest quest : accepted) {
            if (shown == MAX_CARDS) break;
            boolean tracked = shown == 0 && order == null;
            QuestProgress progress = data.getProgress(quest.getQuestKey());
            List<FormattedCharSequence> titles = mc.font.split(Component.translatable(quest.getTitle()), width - 16);
            int titleLines = Math.min(titles.size(), tracked && bottom >= 120 ? 2 : 1);
            List<FormattedCharSequence> objectives = objectiveLines(mc, quest, progress, width - 16);
            int objectiveLines = Math.min(objectives.size(), tracked && bottom >= 120 ? 2 : 1);
            boolean navigation = quest.isStory() || !quest.getQuestGiver().isBlank();
            QuestWaypoint waypoint = data.getWaypoint(quest.getQuestKey());
            boolean compact = bottom < 120;
            if (compact && navigation) objectiveLines = 0;
            int navHeight = navigation ? (tracked ? (compact ? 22 : 28) : 12) : 0;
            int cardHeight = (compact ? 18 : 22) + (titleLines + objectiveLines) * LINE_HEIGHT + navHeight;
            // Reserve room for overflow, keeping the tracker clear of the hotbar.
            if (y + cardHeight + 14 > bottom) break;
            graphics.fill(x, y, x + width, y + cardHeight, tracked ? 0xD9171321 : 0xB3171321);
            graphics.fill(x, y, x + 2, y + cardHeight, tracked ? 0xFFE8C547 : 0xFF71647F);
            String label = quest.getType() == QuestType.SAGA ? "hud.bleachmod.quests.story" : "hud.bleachmod.quests.side";
            Component heading = Component.translatable(label);
            if (tracked) heading = heading.copy().append(" · ").append(Component.translatable("hud.bleachmod.quests.tracked"));
            graphics.drawString(mc.font, heading, x + 8, y + 5, tracked ? GOLD : MUTED, false);
            int textY = y + 18;
            for (int i = 0; i < titleLines; i++) {
                graphics.drawString(mc.font, titles.get(i), x + 8, textY, 0xFFFFFF, false);
                textY += LINE_HEIGHT;
            }
            for (int i = 0; i < objectiveLines; i++) {
                graphics.drawString(mc.font, objectives.get(i), x + 8, textY, MUTED, false);
                textY += LINE_HEIGHT;
            }
            if (navigation) renderNavigation(mc, graphics, quest, waypoint, x + 8, textY, width - 16, tracked, navHeight);
            y += cardHeight + 4;
            shown++;
        }
        if (path != null) y = renderPath(mc, graphics, playerData.getCharacter(), path, x, y, width, bottom);
        if (shown < accepted.size()) {
            graphics.drawString(mc.font, Component.translatable("hud.bleachmod.quests.more", accepted.size() - shown), x + 6, y, MUTED, false);
        }
    }

    /** The tracked Denreishinki order, with the same compass as a quest; returns the y below it. */
    private static int renderOrder(Minecraft mc, GuiGraphics graphics, com.bleachmod.client.order.OrderClientEvents.Tracked tracked,
                                   int x, int y, int width, int bottom) {
        var order = tracked.order();
        Component type = com.bleachmod.common.order.OrderCards.name(order);
        Component heading = Component.translatable("bleachmod.order.toast.title", type);
        List<Component> lines = new ArrayList<>();
        if (!tracked.sameDimension())
            lines.add(Component.translatable("hud.bleachmod.quests.other_dimension",
                    Component.translatable("bleachmod.order.area", order.areaRadius), Component.literal(order.dimension.toString())));
        else if (tracked.weak() && tracked.fanHalfAngle() > 0)
            lines.add(Component.translatable("bleachmod.order.area", order.areaRadius));
        else if (tracked.fleeing()) lines.add(Component.translatable("bleachmod.order.fleeing"));
        else if (!tracked.weak()) lines.add(Component.literal(Math.round(tracked.distance()) + " m"));
        if (order.type == com.bleachmod.common.order.OrderType.PACK && order.arrived)
            lines.add(Component.translatable("bleachmod.order.pack_counter", order.kills, order.required));
        if (order.expiresAt > 0) lines.add(Component.translatable("bleachmod.order.journal.field.window")
                .append(": " + com.bleachmod.client.order.OrderSignal.countdown(order.expiresAt - mc.level.getGameTime())));
        boolean chain = order.type == com.bleachmod.common.order.OrderType.PLUS_RESCUE && order.arrived && !order.plusTurned;
        if (chain) lines.add(Component.translatable("bleachmod.order.journal.field.soul_at_risk"));
        var titles = mc.font.split(heading, width - 16);
        int titleLines = Math.min(titles.size(), 2);
        int body = Math.max(24, lines.size() * LINE_HEIGHT);
        int cardHeight = 8 + titleLines * LINE_HEIGHT + body + (chain ? 7 : 0);
        if (y + cardHeight + 14 > bottom) return y;
        graphics.fill(x, y, x + width, y + cardHeight, 0xD9171321);
        graphics.fill(x, y, x + 2, y + cardHeight, 0xFF000000 | ORDER_RED);
        int textY = y + 5;
        for (int i = 0; i < titleLines; i++, textY += LINE_HEIGHT)
            graphics.drawString(mc.font, titles.get(i), x + 8, textY, ORDER_RED, false);
        int inset = 8;
        if (tracked.sameDimension()) {
            int cx = x + 18, cy = textY + 12;
            double bearing = tracked.bearing(mc.player.getYRot()), fan = tracked.fanHalfAngle();
            int color = (110 + (int) (145 * tracked.pulse())) << 24 | ORDER_RED;
            compass(graphics, cx, cy, Math.toRadians(bearing), false, color);
            for (double degrees = bearing - fan; fan > 0 && degrees <= bearing + fan; degrees += 6) {
                int px = cx + (int) Math.round(Math.sin(Math.toRadians(degrees)) * 10);
                int py = cy - (int) Math.round(Math.cos(Math.toRadians(degrees)) * 10);
                graphics.fill(px - 1, py - 1, px + 1, py + 1, color);
            }
            inset = 34;
        }
        for (Component line : lines) {
            graphics.drawString(mc.font, mc.font.plainSubstrByWidth(line.getString(), width - inset - 4), x + inset, textY + 2, MUTED, false);
            textY += LINE_HEIGHT;
        }
        if (chain) {
            long since = mc.level.getGameTime() - com.bleachmod.client.order.ClientOrderState.lastSyncGameTime();
            int left = com.bleachmod.client.order.OrderSignal.chainTicks(order.plusChainTicks, since);
            int links = 12, lit = (int) Math.ceil(links * Math.min(1.0, left / (double) Math.max(1, order.plusChainTotal)));
            int link = (width - 16) / links, linkY = y + cardHeight - 8;
            for (int i = 0; i < links; i++)
                graphics.renderOutline(x + 8 + i * link, linkY, link + 1, 5, i < lit ? 0xFF000000 | ORDER_RED : 0xFF4A4358);
        }
        return y + cardHeight + 4;
    }

    /** One card in the quest style for the pinned path entry; returns the y below it. */
    private static int renderPath(Minecraft mc, GuiGraphics graphics, CharacterData character, PathModel.PathEntry path,
                                  int x, int y, int width, int bottom) {
        List<FormattedCharSequence> lines = mc.font.split(Component.translatable("hud.bleachmod.path",
                PathTexts.name(character, path), PathTexts.shortState(character, path)), width - 16);
        int count = Math.min(lines.size(), 2);
        int cardHeight = 8 + count * LINE_HEIGHT;
        if (y + cardHeight + 14 > bottom) return y;
        graphics.fill(x, y, x + width, y + cardHeight, 0xB3171321);
        graphics.fill(x, y, x + 2, y + cardHeight, 0xFF71647F);
        for (int i = 0; i < count; i++) graphics.drawString(mc.font, lines.get(i), x + 8, y + 4 + i * LINE_HEIGHT,
                path.state() == PathModel.State.AVAILABLE && path.affordable() ? 0x9BE8A0 : MUTED, false);
        return y + cardHeight + 4;
    }

    private static void renderNavigation(Minecraft mc, GuiGraphics g, Quest quest, QuestWaypoint waypoint,
                                         int x, int y, int width, boolean tracked, int height) {
        var where = com.bleachmod.common.quest.QuestTimeline.where(quest, com.bleachmod.common.quest.QuestStatus.ACCEPTED,
                waypoint, com.bleachmod.client.network.ClientKarakuraSites.view());
        String nameKey = where.nameKey().isEmpty()
                ? "entity.bleachmod.npc_" + (quest.isStory() ? quest.getStory().targetNpc() : quest.getQuestGiver())
                : where.nameKey();
        // A mission without a server waypoint still points at its story site when the site is known.
        if (waypoint == null && where.pos() != null) {
            waypoint = new QuestWaypoint(new java.util.UUID(0L, 0L), "site", where.pos().dimension().location(), where.pos().pos());
        }
        Component name = Component.translatable(nameKey);
        boolean sameDimension = waypoint != null && waypoint.dimension().equals(mc.player.level().dimension().location());
        Component text;
        if (com.bleachmod.common.quest.ZanpakutoQuestline.identity(quest.getQuestKey()) != null) text = name; // B4: no place.
        else if (waypoint == null) text = Component.translatable("hud.bleachmod.quests.location_unknown", name);
        else if (!sameDimension) {
            String id = waypoint.dimension().toString();
            Component dimension = switch (id) {
                case "minecraft:overworld" -> Component.translatable("hud.bleachmod.quests.overworld");
                case "minecraft:the_nether" -> Component.translatable("hud.bleachmod.quests.nether");
                case "minecraft:the_end" -> Component.translatable("hud.bleachmod.quests.end");
                case "bleachmod:soul_society" -> Component.translatable("hud.bleachmod.campaign.soul_society");
                default -> Component.literal(id);
            };
            text = Component.translatable("hud.bleachmod.quests.other_dimension", name, dimension);
        } else text = Component.translatable("hud.bleachmod.quests.distance", name,
                waypoint.distanceMetres(mc.player.getX(), mc.player.getY(), mc.player.getZ()));

        int inset = tracked && sameDimension ? 27 : 0;
        if (inset > 0) {
            double dx = waypoint.pos().getX() + .5 - mc.player.getX();
            double dz = waypoint.pos().getZ() + .5 - mc.player.getZ();
            compass(g, x + 10, y + height / 2, Math.toRadians(waypoint.relativeBearing(
                    mc.player.getX(), mc.player.getZ(), mc.player.getYRot())), dx * dx + dz * dz < 1, 0xFFE8C547);
        }
        var lines = mc.font.split(text, width - inset);
        int limit = Math.min(lines.size(), tracked && height >= 22 ? 2 : 1);
        int textY = y + Math.max(0, (height - limit * LINE_HEIGHT) / 2);
        for (int i = 0; i < limit; i++)
            g.drawString(mc.font, lines.get(i), x + inset, textY + i * LINE_HEIGHT, sameDimension ? GOLD : MUTED, false);
    }

    /** Fixed forward notch with a rotating destination needle; no inventory item required. */
    private static void compass(GuiGraphics g, int cx, int cy, double angle, boolean arrived, int needle) {
        for (int degrees = 0; degrees < 360; degrees += 12) {
            double radians = Math.toRadians(degrees);
            int x = cx + (int) Math.round(Math.sin(radians) * 9);
            int y = cy - (int) Math.round(Math.cos(radians) * 9);
            g.fill(x, y, x + 1, y + 1, 0xFF71647F);
        }
        g.fill(cx - 1, cy - 11, cx + 2, cy - 9, 0xFFFFFFFF);
        if (arrived) { g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFE8C547); return; }
        int tipX = cx + (int) Math.round(Math.sin(angle) * 7);
        int tipY = cy - (int) Math.round(Math.cos(angle) * 7);
        line(g, cx, cy, tipX, tipY, needle);
        for (double wing : new double[]{-.65, .65})
            line(g, tipX, tipY, tipX - (int) Math.round(Math.sin(angle + wing) * 4),
                    tipY + (int) Math.round(Math.cos(angle + wing) * 4), needle);
    }

    private static void line(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            int x = (int) Math.round(x1 + (x2 - x1) * t), y = (int) Math.round(y1 + (y2 - y1) * t);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static List<FormattedCharSequence> objectiveLines(Minecraft mc, Quest quest, QuestProgress progress, int width) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (CampaignMission.manages(quest) && !progress.isEncounterStarted()) {
            if (StoryQuestService.pendingReason(quest) != null)
                return mc.font.split(Component.translatable("hud.bleachmod.quests.content_pending"), width);
            int stage = CampaignMission.stage(quest, progress);
            if (stage < quest.getObjectives().size()) return mc.font.split(quest.getObjectives().get(stage).describe(), width);
        }
        if (KonSchoolQuest.isStaged(quest) && !progress.isEncounterStarted()) {
            return mc.font.split(quest.getObjectives().get(0).describe(), width);
        }
        boolean sword = com.bleachmod.common.quest.ZanpakutoQuestline.identity(quest.getQuestKey()) != null; // B4
        if (sword && StoryQuestService.pendingReason(quest) != null)
            return mc.font.split(Component.translatable("hud.bleachmod.quests.content_pending"), width);
        if (!sword && quest.isStory() && !com.bleachmod.common.quest.RukiaOpeningQuest.isStaged(quest) && !progress.isEncounterStarted()) {
            var pending = com.bleachmod.common.quest.StoryQuestService.pendingReason(quest);
            return mc.font.split(Component.translatable(pending != null ? "hud.bleachmod.quests.content_pending" : "hud.bleachmod.quests.begin"), width);
        }
        if (com.bleachmod.common.quest.RukiaOpeningQuest.isStaged(quest)
                && com.bleachmod.common.quest.RukiaOpeningQuest.stage(progress) == 1
                && com.bleachmod.common.quest.StoryQuestService.pendingReason(quest) != null)
            return mc.font.split(Component.translatable("hud.bleachmod.quests.content_pending"), width);
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            var objective = quest.getObjectives().get(i);
            int required = progress.getRequired(i, objective.getRequired());
            int done = progress.getObjectiveProgress(i);
            if (done >= required || (!com.bleachmod.common.quest.RukiaOpeningQuest.isStaged(quest) && !QuestService.isObjectiveActive(quest, progress, i))
                    || !StoryQuestService.visibleObjective(quest, progress, i)) continue;
            lines.addAll(mc.font.split(Component.literal("[" + done + "/" + required + "] ").append(objective.describe()), width));
        }
        return lines;
    }
}
