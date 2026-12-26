package com.bleachmod.client.hud;


import com.bleachmod.client.ClientVisualConfig;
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
import com.bleachmod.common.quest.QuestWaypoint;
import com.bleachmod.common.quest.StoryQuestService;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Right-edge tracker for the active order, quest and pinned path. */
public final class TrackedQuestHud {
    private static final int GOLD = 0xE8C547;
    private static final int MUTED = 0xBDB5CA;
    private static final int LINE_HEIGHT = 8;
    private static final float SMALL = 5F / 7, TITLE = 6F / 7;
    private static final TrackedQuestLayout LAYOUT = new TrackedQuestLayout();
    private static final TextCache OBJECTIVE = new TextCache(), PATH = new TextCache(), ORDER = new TextCache(), NAME = new TextCache();
    private static final int ORDER_RED = 0xE8584C;
    private static WeakReference<net.minecraft.client.multiplayer.ClientPacketListener> connection = new WeakReference<>(null);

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
        if (connection.get() != mc.player.connection) {
            connection = new WeakReference<>(mc.player.connection);
            LAYOUT.clear();
        }
        if (accepted.isEmpty()) LAYOUT.clear();
        if (accepted.isEmpty() && path == null && order == null) return;
        int width = Math.min(200, Math.max(100, Math.round(screenWidth * .32F)));
        width = Math.min(width, screenWidth - StatusPanel.right(screenWidth, screenHeight) - 18);
        if (width < 100) return;
        int y = screenHeight < 200 ? 30 : 54;
        int bottom = Math.min(screenHeight - 65, screenHeight * 2 / 3);
        if (hasZanpakutoGuide) bottom = Math.min(bottom, (int) ZanpakutoHud.topEdge(screenWidth, screenHeight) - 6);
        if (bottom < 80) return;
        if (order != null) y = renderOrder(mc, graphics, order, screenWidth, y, width, bottom);
        if (!accepted.isEmpty() && y + 15 <= bottom)
            y = renderQuest(mc, graphics, data, accepted.get(0), accepted.size() - 1, playerData.getStatus().isHudInCombat(),
                    order != null, screenWidth, y, width, bottom);
        if (path != null) renderPath(mc, graphics, playerData.getCharacter(), path, screenWidth, y, width, bottom);
    }

    private record Objective(String text, String counter) {
        Objective(Component text) { this(text.getString(), ""); }
    }
    private record Navigation(String name, String detail, String dimension, QuestWaypoint target) {}

    private static int renderQuest(Minecraft mc, GuiGraphics g, PlayerQuestData data, Quest quest, int more,
                                   boolean combat, boolean order, int edge, int y, int width, int bottom) {
        String id = quest.getQuestKey();
        Objective objective = objective(quest, data.getProgress(id));
        Navigation nav = navigation(mc, quest, data.getWaypoint(id));
        var key = new TrackedQuestLayout.Key(id, objective.text, mc.player.level().dimension().location().toString(), nav.dimension);
        float open = LAYOUT.expansion(key, Util.getMillis(), combat || order || y + 31 > bottom, ClientVisualConfig.REDUCE_MOTION.get());
        boolean full = open > 0;
        boolean needle = !combat && nav.target != null;
        int inset = needle ? (full ? 28 : 20) : 7;
        int room = (int) ((width - inset - 7) / SMALL);
        String detail = combat ? "" : nav.detail;
        if (!full && !detail.isEmpty()) {
            // The task is worth more than the distance; the compass stays either way.
            int task = mc.font.width(objective.counter.isEmpty() ? objective.text : objective.text + " " + objective.counter);
            if (task + 10 + mc.font.width(detail) > room) detail = "";
            else room -= mc.font.width(detail) + 10;
        }
        var lines = OBJECTIVE.fit(mc, objective.text, objective.counter, room, full && y + 39 <= bottom);
        int extra = (lines.count() - 1) * LINE_HEIGHT;
        int h = 15 + extra + Math.round(16 * open);
        int right = edge - inset;
        int alpha = Math.round(255 * open);
        int textY = y + 5 + Math.round(open * 9);
        String title = full ? NAME.fit(mc, Component.translatable(quest.getTitle()).getString(), "",
                (int) ((width - inset - 7) / TITLE), false).first() : "";
        String place = full ? location(mc, nav, room) : detail;
        int longest = Math.max(mc.font.width(lines.first()), mc.font.width(lines.second()));
        if (!full && !detail.isEmpty()) longest += mc.font.width(detail) + 10;
        int span = Math.round(Math.max(mc.font.width(title) * TITLE, Math.max(longest, mc.font.width(place)) * SMALL));
        shade(g, edge, y, Math.min(width, span + inset + (needle ? 8 : 12)), h, GOLD);
        boolean showMore = full && more > 0 && textY + extra + 26 <= bottom;
        if (alpha >= 4) {
            draw(mc, g, title, right, Math.max(y - 2, textY - 10), TITLE, alpha << 24 | 0xFFE48A);
            draw(mc, g, place, right, textY + extra + 8, SMALL, alpha << 24 | GOLD);
            if (showMore)
                draw(mc, g, Component.translatable("hud.bleachmod.quests.more", more).getString(),
                        edge - 7, textY + extra + 19, SMALL, alpha << 24 | MUTED);
        }
        if (!full && !detail.isEmpty()) {
            draw(mc, g, detail, right, y + 5, SMALL, GOLD);
            right -= Math.round((mc.font.width(detail) + 10) * SMALL);
        }
        draw(mc, g, lines.first(), right, textY, SMALL, 0xFFFFFF);
        if (lines.count() == 2) draw(mc, g, lines.second(), right, textY + 8, SMALL, 0xFFFFFF);
        if (needle) {
            var target = nav.target;
            double dx = target.pos().getX() + .5 - mc.player.getX(), dz = target.pos().getZ() + .5 - mc.player.getZ();
            g.pose().pushPose();
            g.pose().translate(edge - 11 - 4 * open, y + h / 2, 0);
            float scale = SMALL + (1 - SMALL) * open;
            g.pose().scale(scale, scale, 1);
            compass(g, 0, 0, Math.toRadians(target.relativeBearing(mc.player.getX(), mc.player.getZ(), mc.player.getYRot())),
                    dx * dx + dz * dz < 1, 0xFFE8C547);
            g.pose().popPose();
        }
        return showMore ? textY + extra + 29 : Math.max(y + h + 4, textY + extra + (full ? 17 : 10));
    }

    private static void shade(GuiGraphics g, int edge, int y, int width, int height, int strip) {
        int x = edge - width, stop = x + Math.round(width / 1.7F);
        g.pose().pushPose();
        g.pose().translate(x, y + height, 0);
        g.pose().mulPose(Axis.ZN.rotationDegrees(90));
        g.fillGradient(0, 0, height, stop - x, 0x000A0C1A, 0xC80A0C1A);
        g.pose().popPose();
        g.fill(stop, y, edge, y + height, 0xC80A0C1A);
        g.fill(edge - 2, y, edge, y + height, 0xFF000000 | strip);
    }

    private static void draw(Minecraft mc, GuiGraphics g, String text, int right, int y, float scale, int color) {
        if (text.isEmpty()) return;
        g.pose().pushPose();
        g.pose().translate(right, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(mc.font, text, -mc.font.width(text), 0, color, true);
        g.pose().popPose();
    }

    private static final class TextCache {
        private String text, counter;
        private int width;
        private boolean wrap;
        private TrackedQuestLayout.Lines lines;

        TrackedQuestLayout.Lines fit(Minecraft mc, String value, String suffix, int limit, boolean two) {
            if (!value.equals(text) || !suffix.equals(counter) || width != limit || wrap != two) {
                text = value;
                counter = suffix;
                width = limit;
                wrap = two;
                lines = TrackedQuestLayout.fit(text, counter, width, wrap, mc.font::width, mc.font::plainSubstrByWidth);
            }
            return lines;
        }
    }

    /** The tracked Denreishinki order, with the same compass as a quest; returns the y below it. */
    private static int renderOrder(Minecraft mc, GuiGraphics graphics, com.bleachmod.client.order.OrderClientEvents.Tracked tracked,
                                   int edge, int y, int width, int bottom) {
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
        var titles = ORDER.fit(mc, heading.getString(), "", (int) ((width - 14) / TITLE), true);
        int body = Math.max(24, lines.size() * LINE_HEIGHT);
        int cardHeight = 8 + titles.count() * 9 + body + (chain ? 7 : 0);
        if (y + cardHeight > bottom) return y;
        shade(graphics, edge, y, width, cardHeight, ORDER_RED);
        draw(mc, graphics, titles.first(), edge - 7, y + 4, TITLE, ORDER_RED);
        draw(mc, graphics, titles.second(), edge - 7, y + 13, TITLE, ORDER_RED);
        int textY = y + 4 + titles.count() * 9;
        int inset = 7;
        if (tracked.sameDimension()) {
            int cx = edge - 16, cy = textY + 12;
            double bearing = tracked.bearing(mc.player.getYRot()), fan = tracked.fanHalfAngle();
            int color = (110 + (int) (145 * tracked.pulse())) << 24 | ORDER_RED;
            compass(graphics, cx, cy, Math.toRadians(bearing), false, color);
            for (double degrees = bearing - fan; fan > 0 && degrees <= bearing + fan; degrees += 6) {
                int px = cx + (int) Math.round(Math.sin(Math.toRadians(degrees)) * 10);
                int py = cy - (int) Math.round(Math.cos(Math.toRadians(degrees)) * 10);
                graphics.fill(px - 1, py - 1, px + 1, py + 1, color);
            }
            inset = 30;
        }
        for (Component line : lines) {
            String text = line.getString();
            float scale = Math.min(SMALL, (width - inset - 6F) / Math.max(1, mc.font.width(text)));
            draw(mc, graphics, text, edge - inset, textY + 1, scale, MUTED);
            textY += LINE_HEIGHT;
        }
        if (chain) {
            long since = mc.level.getGameTime() - com.bleachmod.client.order.ClientOrderState.lastSyncGameTime();
            int left = com.bleachmod.client.order.OrderSignal.chainTicks(order.plusChainTicks, since);
            int links = 12, lit = (int) Math.ceil(links * Math.min(1.0, left / (double) Math.max(1, order.plusChainTotal)));
            int link = (width - 16) / links, linkY = y + cardHeight - 8;
            for (int i = 0; i < links; i++)
                graphics.renderOutline(edge - 8 - (links - i) * link, linkY, link + 1, 5, i < lit ? 0xFF000000 | ORDER_RED : 0xFF4A4358);
        }
        return y + cardHeight + 4;
    }

    private static void renderPath(Minecraft mc, GuiGraphics graphics, CharacterData character, PathModel.PathEntry path,
                                   int edge, int y, int width, int bottom) {
        if (y + 15 > bottom) return;
        String text = Component.translatable("hud.bleachmod.path",
                PathTexts.name(character, path), PathTexts.shortState(character, path)).getString();
        var lines = PATH.fit(mc, text, "", (int) ((width - 14) / SMALL), y + 23 <= bottom);
        int color = path.state() == PathModel.State.AVAILABLE && path.affordable() ? 0x9BE8A0 : MUTED;
        shade(graphics, edge, y, width, 7 + lines.count() * LINE_HEIGHT, 0x71647F);
        draw(mc, graphics, lines.first(), edge - 7, y + 5, SMALL, color);
        draw(mc, graphics, lines.second(), edge - 7, y + 13, SMALL, color);
    }

    private static String shorten(Minecraft mc, String text, int width) {
        if (mc.font.width(text) <= width) return text;
        return mc.font.plainSubstrByWidth(text, Math.max(0, width - mc.font.width("…"))).stripTrailing() + "…";
    }

    private static String location(Minecraft mc, Navigation nav, int room) {
        if (nav.name.isEmpty()) return shorten(mc, nav.detail, room);
        if (nav.detail.isEmpty()) return shorten(mc, nav.name, room);
        int space = room - mc.font.width(", " + nav.detail);
        if (space < 12) return shorten(mc, nav.detail, room);
        return shorten(mc, nav.name, space) + ", " + nav.detail;
    }

    private static Navigation navigation(Minecraft mc, Quest quest, QuestWaypoint waypoint) {
        if (!quest.isStory() && quest.getQuestGiver().isBlank()) return new Navigation("", "", "", null);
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
        if (com.bleachmod.common.quest.ZanpakutoQuestline.identity(quest.getQuestKey()) != null)
            return new Navigation(name.getString(), "", "", null); // B4: no place.
        if (waypoint == null)
            return new Navigation("", Component.translatable("hud.bleachmod.quests.location_unknown", name).getString(), "", null);
        String id = waypoint.dimension().toString();
        if (!waypoint.dimension().equals(mc.player.level().dimension().location())) {
            Component dimension = switch (id) {
                case "minecraft:overworld" -> Component.translatable("hud.bleachmod.quests.overworld");
                case "minecraft:the_nether" -> Component.translatable("hud.bleachmod.quests.nether");
                case "minecraft:the_end" -> Component.translatable("hud.bleachmod.quests.end");
                case "bleachmod:soul_society" -> Component.translatable("hud.bleachmod.campaign.soul_society");
                default -> Component.literal(id);
            };
            return new Navigation(name.getString(), dimension.getString(), id, null);
        }
        long metres = waypoint.distanceMetres(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        return new Navigation(name.getString(), metres + " m", id, waypoint);
    }

    // Horizontal half-widths of the reference dial at each distance from its centre.
    private static final int[] RIM = {9, 9, 9, 8, 8, 7, 7, 6, 4, 2};
    private static final int[] FACE = {8, 8, 7, 7, 7, 6, 5, 4, 1};

    /** Orders retain the forward notch and pulse; quests use a solid gold rim. */
    private static void compass(GuiGraphics g, int cx, int cy, double angle, boolean arrived, int needle) {
        boolean dial = needle == (0xFF000000 | GOLD);
        if (dial) {
            for (int row = -9; row <= 9; row++) {
                int r = Math.abs(row), outer = RIM[r];
                g.fill(cx - outer, cy + row, cx + outer + 1, cy + row + 1, needle);
                if (r < FACE.length) g.fill(cx - FACE[r], cy + row, cx + FACE[r] + 1, cy + row + 1, 0xFF0A0E20);
            }
        } else {
            for (int degrees = 0; degrees < 360; degrees += 12) {
                double radians = Math.toRadians(degrees);
                int x = cx + (int) Math.round(Math.sin(radians) * 9);
                int y = cy - (int) Math.round(Math.cos(radians) * 9);
                g.fill(x, y, x + 1, y + 1, 0xFF71647F);
            }
            g.fill(cx - 1, cy - 11, cx + 2, cy - 9, 0xFFFFFFFF);
        }
        if (arrived) { g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFE8C547); return; }
        int tipX = cx + (int) Math.round(Math.sin(angle) * 7);
        int tipY = cy - (int) Math.round(Math.cos(angle) * 7);
        int tail = dial ? 3 : 0;
        line(g, cx - (int) Math.round(Math.sin(angle) * tail), cy + (int) Math.round(Math.cos(angle) * tail), tipX, tipY, needle);
        for (double wing = -.65; wing <= .65; wing += 1.3)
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

    private static Objective objective(Quest quest, QuestProgress progress) {
        // The cannon orb, once handed over: practise with it, then take it back to Kukaku.
        if (CampaignMission.Activity.forQuest(quest) == CampaignMission.Activity.CANNON && progress.getSphereGauge() != null
                || CampaignMission.Activity.forQuest(quest) == CampaignMission.Activity.CANNON && CampaignMission.stage(quest, progress) == 1) {
            var player = Minecraft.getInstance().player;
            boolean practise = CampaignMission.stage(quest, progress) == 0 && player != null
                    && com.bleachmod.common.quest.CannonSphere.carries(player.getInventory());
            return new Objective(Component.translatable("hud.bleachmod.campaign." + (practise ? "sphere_train" : "sphere_talk")));
        }
        if (CampaignMission.manages(quest) && !progress.isEncounterStarted()) {
            if (StoryQuestService.pendingReason(quest) != null)
                return new Objective(Component.translatable("hud.bleachmod.quests.content_pending"));
            int stage = CampaignMission.stage(quest, progress);
            if (stage < quest.getObjectives().size()) return new Objective(quest.getObjectives().get(stage).describe());
        }
        if (KonSchoolQuest.isStaged(quest) && !progress.isEncounterStarted()) {
            return new Objective(quest.getObjectives().get(0).describe());
        }
        boolean sword = com.bleachmod.common.quest.ZanpakutoQuestline.identity(quest.getQuestKey()) != null; // B4
        if (sword && StoryQuestService.pendingReason(quest) != null)
            return new Objective(Component.translatable("hud.bleachmod.quests.content_pending"));
        if (!sword && quest.isStory() && !com.bleachmod.common.quest.RukiaOpeningQuest.isStaged(quest) && !progress.isEncounterStarted()) {
            var pending = com.bleachmod.common.quest.StoryQuestService.pendingReason(quest);
            return new Objective(Component.translatable(pending != null ? "hud.bleachmod.quests.content_pending" : "hud.bleachmod.quests.begin"));
        }
        if (com.bleachmod.common.quest.RukiaOpeningQuest.isStaged(quest)
                && com.bleachmod.common.quest.RukiaOpeningQuest.stage(progress) == 1
                && com.bleachmod.common.quest.StoryQuestService.pendingReason(quest) != null)
            return new Objective(Component.translatable("hud.bleachmod.quests.content_pending"));
        for (int i = 0; i < quest.getObjectives().size(); i++) {
            var objective = quest.getObjectives().get(i);
            int required = progress.getRequired(i, objective.getRequired());
            int done = progress.getObjectiveProgress(i);
            if (done >= required || (!com.bleachmod.common.quest.RukiaOpeningQuest.isStaged(quest) && !QuestService.isObjectiveActive(quest, progress, i))
                    || !StoryQuestService.visibleObjective(quest, progress, i)) continue;
            return new Objective(objective.describe().getString(), required > 1 ? done + "/" + required : "");
        }
        return new Objective(Component.translatable(quest.getTitle()));
    }
}
