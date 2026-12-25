package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.GuiLayout;
import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.client.gui.layout.LayoutInteraction;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.gui.mission.HistoryLine;
import com.bleachmod.client.gui.mission.JournalArt;
import com.bleachmod.client.gui.mission.MissionNode;
import com.bleachmod.client.gui.mission.MissionPaper;
import com.bleachmod.client.gui.mission.SwordLine;
import com.bleachmod.client.gui.order.DeviceScreenWidget;
import com.bleachmod.client.network.ClientKarakuraSites;
import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.*;
import com.bleachmod.common.order.*;
import com.bleachmod.common.quest.*;
import com.bleachmod.common.quest.rewards.QuestReward;
import com.bleachmod.common.quest.rewards.TpsReward;
import com.bleachmod.common.technique.FirstZanpakutoChoice;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The missions tab. Layout: gui_layouts/journal.json; the parts that follow the data (arc list, map, parchment)
 * are painted by this screen. Three sub-tabs: History (arcs on the left, the map of the chosen arc, the mission on
 * the parchment), Zanpakuto (the sword's spirit and its line) and Orders (cards, report and Denreishinki). The
 * mission difficulty chooser takes the parchment on the first opening and from the footer.
 */
public final class JournalScreen extends LayoutScreen {
    static final int ROWS = 5;
    static final int ARC_ROWS = 7;
    private static final MissionDifficulty[] LEVELS = MissionDifficulty.values();

    private enum Tab { HISTORY, ZANPAKUTO, ORDERS }

    /** Story order of the arcs; a null number is shown as a diamond (anime-only). Only ids: closed arcs have no name. */
    private static final String[][] ARCS = {{"shinigami_substitute", "1"}, {"shinigami_soul_society", "2"}, {"bount", null},
            {"arrancar", "3"}, {"hueco_mundo", "4"}, {"amagai", null}, {"karakura_battle", "5"}, {"zanpakuto_rebellion", null},
            {"invading_army", null}, {"lost_agent", "6"}, {"blood_war", "7"}};
    private static final String SWORD_PREFIX = "zanpakuto_";

    /** One row of the arc column; {@code group} is null while the arc is not in the catalog. */
    private record Arc(String id, String number, QuestTimeline.Group group) {
        boolean open() { return group != null && group.unlocked(); }
    }

    /** What the centre shows: the points (already panned) and rails of the map or of the sword. */
    private record Line(List<MissionNode> nodes, List<HistoryLine.Rail> rails) {}

    /** A box in art pixels. */
    private record Box(int x, int y, int w, int h) {
        boolean contains(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    private static final Box MAP = new Box(242, 130, HistoryLine.WIDTH, HistoryLine.HEIGHT);
    private static final Box SWORD = new Box(228, 130, SwordLine.WIDTH, SwordLine.HEIGHT);
    private static final Box PAPER = new Box(590, 128, 314, 354);
    private static final Box SWORD_PAPER = new Box(574, 128, 330, 354);
    private static final Box ORDER_PAPER = new Box(372, 128, 532, 354);

    /** How long a refusal / feedback line stays in the journal's notice strip. */
    private static final long NOTICE_MILLIS = 6000L;
    private static Component noticeText;
    private static long noticeUntil;

    /** The server's last refusal or feedback line, shown inside the journal while it is open. */
    public static void postNotice(Component text) {
        if (text == null || text.getString().isBlank() || !(net.minecraft.client.Minecraft.getInstance().screen instanceof JournalScreen)) return;
        noticeText = text;
        noticeUntil = net.minecraft.Util.getMillis() + NOTICE_MILLIS;
    }

    private static Component activeNotice() {
        return noticeText != null && net.minecraft.Util.getMillis() < noticeUntil ? noticeText : null;
    }

    private List<QuestTimeline.Group> groups = List.of();
    private List<QuestTimeline.Entry> planned;
    private MissionGraph.Plan plan;
    private Tab tab = Tab.HISTORY;
    private String arcId;
    private String swordId;
    private String selected;
    private int first;
    private int arcFirst;
    private boolean picking;
    private UUID selectedOrder;
    private boolean startOnOrders;
    private int mouseX;
    private int mouseY;
    private float pan;
    private boolean recenter = true;
    private int paperScroll;
    private int paperMax;
    private boolean pressingMap;
    private boolean dragged;
    private double pressX;
    private float pressPan;

    public JournalScreen() {
        super(Component.translatable("screen.bleachmod.journal"), "journal");
    }

    /** Opens the journal on the Orders tab with the most urgent order selected. */
    public static void openOnOrders() {
        JournalScreen screen = new JournalScreen();
        screen.startOnOrders = true;
        net.minecraft.client.Minecraft.getInstance().setScreen(screen);
    }

    private PlayerData data() {
        return minecraft == null || minecraft.player == null ? null : PlayerCapability.get(minecraft.player).orElse(null);
    }

    private List<QuestTimeline.Group> build() {
        PlayerData d = data();
        return d == null ? List.of() : QuestTimeline.build(d);
    }

    // ---- what is on screen ----

    private List<Arc> arcs() {
        List<Arc> result = new ArrayList<>();
        List<QuestTimeline.Group> extra = new ArrayList<>(groups.stream().filter(g -> g.kind() == QuestTimeline.Kind.ARC).toList());
        for (String[] arc : ARCS) {
            var group = extra.stream().filter(g -> g.id().equals(arc[0])).findFirst().orElse(null);
            extra.remove(group);
            result.add(new Arc(arc[0], arc[1], group));
        }
        // Arcs of an administrator's catalog go to the end.
        for (var group : extra) result.add(new Arc(group.id(), Integer.toString(result.size() + 1), group));
        return result;
    }

    /** Sword lines of the player, by identity; a chosen sword without one is listed too. */
    private List<String> swords() {
        List<String> ids = new ArrayList<>();
        for (var g : groups)
            if (g.kind() == QuestTimeline.Kind.ZANPAKUTO && !g.entries().isEmpty()) ids.add(identity(g.id()));
        String own = ownSword();
        if (own != null && !ids.contains(own)) ids.add(0, own);
        return ids;
    }

    private String ownSword() {
        PlayerData d = data();
        if (d == null || !d.getCharacter().isFirstZanpakutoChosen()) return null;
        String identity = d.getCharacter().getZanpakutoIdentity();
        return CharacterData.ASAUCHI.equals(identity) ? null : identity;
    }

    private static String identity(String sagaId) {
        return sagaId.startsWith(SWORD_PREFIX) ? sagaId.substring(SWORD_PREFIX.length()) : sagaId;
    }

    private QuestTimeline.Group swordGroup() {
        return groups.stream().filter(g -> g.kind() == QuestTimeline.Kind.ZANPAKUTO && !g.entries().isEmpty()
                && identity(g.id()).equals(swordId)).findFirst().orElse(null);
    }

    private QuestTimeline.Group group() {
        return switch (tab) {
            case HISTORY -> groups.stream().filter(g -> g.kind() == QuestTimeline.Kind.ARC && g.id().equals(arcId)).findFirst().orElse(null);
            case ZANPAKUTO -> swordGroup();
            case ORDERS -> groups.stream().filter(g -> g.kind() == QuestTimeline.Kind.ORDERS).findFirst().orElse(null);
        };
    }

    private List<QuestTimeline.Entry> entries() {
        QuestTimeline.Group g = group();
        return g == null || !g.unlocked() ? List.of() : g.entries();
    }

    private Quest quest() {
        QuestTimeline.Entry e = entry();
        return e == null ? null : e.quest();
    }

    private QuestTimeline.Entry entry() {
        return entries().stream().filter(e -> e.key().equals(selected)).findFirst().orElse(null);
    }

    /** True while the centre draws the sword itself, with its own spirit, colours and background. */
    private boolean swordDrawn() {
        return tab == Tab.ZANPAKUTO && swordGroup() != null && SwordLine.has(swordId);
    }

    /** The Zanpakuto tab with nothing to walk: no sword yet, or a sword without a story. */
    private boolean swordClosed() {
        return tab == Tab.ZANPAKUTO && swordGroup() == null;
    }

    private boolean choosing() {
        PlayerData d = data();
        // Orders do not use the mission difficulty, so that tab never forces the first-time chooser.
        return d != null && (picking || (!d.getPlayerQuestData().isDifficultyChosen() && !ordersTab() && !swordClosed()));
    }

    /** True on the Orders tab for a player who can receive orders. */
    private boolean ordersTab() {
        return tab == Tab.ORDERS && ClientOrderState.stage() != OrderDeviceStage.NONE;
    }

    private long gameTime() {
        return minecraft == null || minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }

    /** The order cards of the open list, most urgent first. */
    private List<OrderInstance> cards() {
        return ordersTab() ? OrderCards.sorted(ClientOrderState.get().orders, gameTime()) : List.of();
    }

    private OrderInstance order() {
        return ordersTab() && selectedOrder != null ? ClientOrderState.get().find(selectedOrder) : null;
    }

    private int rowCount() {
        return cards().size() + entries().size();
    }

    // ---- selection ----

    @Override
    protected void init() {
        // A resized window keeps what the player was looking at.
        if (!groups.isEmpty()) return;
        groups = build();
        arcId = ARCS[0][0];
        swordId = ownSword();
        if (swordId == null && !swords().isEmpty()) swordId = swords().get(0);
        tab = Tab.HISTORY;
        // Open on the arc or sword that has something to do: an accepted or claimable mission first.
        open:
        for (var wanted : List.of(QuestTimeline.State.ACCEPTED, QuestTimeline.State.CLAIMABLE, QuestTimeline.State.AVAILABLE)) {
            for (var g : groups) {
                if (g.kind() == QuestTimeline.Kind.ORDERS || g.entries().stream().noneMatch(e -> e.state() == wanted)) continue;
                if (g.kind() == QuestTimeline.Kind.ARC) arcId = g.id();
                else {
                    tab = Tab.ZANPAKUTO;
                    swordId = identity(g.id());
                }
                break open;
            }
        }
        if (startOnOrders) {
            startOnOrders = false;
            tab = Tab.ORDERS;
            picking = false;
        }
        pickEntry();
        arcFirst = Math.max(0, arcIndex(arcId) - ARC_ROWS + 1);
    }

    private int arcIndex(String id) {
        var list = arcs();
        for (int i = 0; i < list.size(); i++) if (list.get(i).id().equals(id)) return i;
        return 0;
    }

    /** Chooses the mission shown on the parchment: the one that is moving, else the first of the group. */
    private void pickEntry() {
        first = 0;
        selected = null;
        selectedOrder = null;
        recenter = true;
        paperScroll = 0;
        var orders = cards();
        if (!orders.isEmpty()) {
            selectedOrder = orders.get(0).id;
            return;
        }
        var list = entries();
        for (var wanted : List.of(QuestTimeline.State.ACCEPTED, QuestTimeline.State.CLAIMABLE, QuestTimeline.State.AVAILABLE)) {
            for (var e : list) if (e.state() == wanted) { selected = e.key(); break; }
            if (selected != null) break;
        }
        if (selected == null && !list.isEmpty()) selected = list.get(0).key();
        clampScroll();
    }

    private void select(String key) {
        if (key == null || key.isEmpty()) return;
        selected = key;
        selectedOrder = null;
        paperScroll = 0;
    }

    @Override
    public void tick() {
        List<QuestTimeline.Group> current = build();
        if (!current.equals(groups)) {
            boolean empty = groups.isEmpty();
            groups = current;
            if (empty || (quest() == null && order() == null)) pickEntry();
        }
        // Orders arrive and leave while the journal is open.
        if (ordersTab() && order() == null && (selectedOrder != null || (quest() == null && !cards().isEmpty()))) pickEntry();
        clampScroll();
    }

    private void clampScroll() {
        first = Math.max(0, Math.min(first, Math.max(0, rowCount() - ROWS)));
        arcFirst = Math.max(0, Math.min(arcFirst, Math.max(0, arcs().size() - ARC_ROWS)));
        paperScroll = Math.max(0, Math.min(paperScroll, paperMax));
    }

    // ---- the line in the centre ----

    private Line line() {
        if (swordClosed() || tab == Tab.ORDERS) return new Line(List.of(), List.of());
        return swordDrawn() ? swordLine() : mapLine();
    }

    private Line swordLine() {
        var list = entries();
        int count = list.size() + 1;
        List<MissionNode> nodes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int[] at = SwordLine.position(swordId, i, count);
            var e = i < list.size() ? list.get(i) : null;
            nodes.add(new MissionNode(e == null ? "" : e.key(), e == null ? "?" : Integer.toString(i + 1),
                    Component.translatable(e == null ? "screen.bleachmod.journal.arc_locked" : e.quest().getTitle()),
                    e == null ? QuestTimeline.State.LOCKED : e.state(), false, at[0], at[1], MissionNode.Label.BELOW));
        }
        return new Line(nodes, List.of());
    }

    private static List<String> requires(Quest quest) {
        return quest.getPrerequisites().getConditions().stream()
                .filter(c -> c.type() == QuestPrerequisites.ConditionType.SAGA_QUEST)
                .map(c -> c.sagaId() + ":" + c.questId()).toList();
    }

    /** The map of an arc: {@link MissionGraph} gives columns and rows, this gives them pixels, names and the pan. */
    private Line mapLine() {
        var list = entries();
        if (list.isEmpty()) return new Line(List.of(), List.of());
        // The entries of a group are the same list until the groups are built again, so the plan is kept.
        if (list != planned) {
            plan = MissionGraph.of(list.stream().map(e -> new MissionGraph.Step(e.key(), requires(e.quest()), e.tagged())).toList());
            planned = list;
        }
        var points = plan.points();
        int[] width = new int[plan.columns()];
        for (var p : points) if (!p.side()) width[p.column()] = p.width();
        boolean branched = false;
        for (int w : width) branched |= w > 1;
        int centre = branched ? 190 : 196;

        int min = 0, max = 0, chosen = 0;
        for (var p : points) {
            max = Math.max(max, p.x());
            if (p.key().equals(selected)) chosen = p.x();
        }
        if (recenter) {
            // The chosen point sits a little right of the middle, so that whole columns show on both sides.
            pan = HistoryLine.WIDTH / 2F + (branched ? 16 : MissionGraph.QUEUE_GAP / 2F) - chosen;
            recenter = false;
        }
        int margin = 31;
        if (max - min <= HistoryLine.WIDTH - 2 * margin) pan = (HistoryLine.WIDTH - min - max) / 2F;
        else pan = Math.max(HistoryLine.WIDTH - margin - max, Math.min(margin - min, pan));

        List<MissionNode> nodes = new ArrayList<>();
        int number = 0;
        for (var p : points) {
            var e = list.stream().filter(x -> x.key().equals(p.key())).findFirst().orElseThrow();
            int y;
            MissionNode.Label label;
            if (p.side()) {
                boolean near = width[p.column()] > 1 || (p.column() + 1 < width.length && width[p.column() + 1] > 1);
                y = centre - (near ? 140 : 78) - 62 * p.branch();
                label = MissionNode.Label.ABOVE;
            } else {
                number++;
                int spread = p.width() <= 3 ? 88 : 176 / (p.width() - 1);
                y = centre + Math.round((p.branch() - (p.width() - 1) / 2F) * spread);
                boolean fork = p.width() == 1 && p.column() + 1 < width.length && width[p.column() + 1] > 1;
                boolean nearBranch = p.width() > 1 || (p.column() > 0 && width[p.column() - 1] > 1);
                label = fork ? MissionNode.Label.ABOVE
                        : nearBranch || p.column() % 2 == 0 ? MissionNode.Label.BELOW : MissionNode.Label.BELOW_LOW;
            }
            int id = e.quest().getNumericId();
            nodes.add(new MissionNode(p.key(), p.side() ? "S" : Integer.toString(id >= 0 ? id : number),
                    Component.translatable(e.quest().getTitle()), e.state(), p.side(), p.x() + Math.round(pan), y, label));
        }
        List<HistoryLine.Rail> rails = new ArrayList<>();
        for (var link : plan.links())
            rails.add(new HistoryLine.Rail(link.from(), link.to(),
                    nodes.get(link.side() && !nodes.get(link.to()).side() ? link.from() : link.to()).state() != QuestTimeline.State.LOCKED,
                    link.side()));
        if (tab == Tab.HISTORY) {
            // The story goes on before the first and after the last mission of an arc.
            var arcs = arcs();
            int index = arcIndex(arcId);
            for (int i = 0; i < points.size(); i++) {
                var p = points.get(i);
                if (p.side()) continue;
                boolean open = nodes.get(i).state() != QuestTimeline.State.LOCKED;
                if (index > 0 && p.column() == 0 && p.branch() == 0) rails.add(new HistoryLine.Rail(-1, i, open, false));
                if (index + 1 < arcs.size() && p.column() == plan.columns() - 1 && p.branch() == 0)
                    rails.add(new HistoryLine.Rail(i, -1, arcs.get(index + 1).open(), false));
            }
        }
        return new Line(nodes, rails);
    }

    // ---- values ----

    private static Component stateName(QuestTimeline.State state) {
        return Component.translatable("screen.bleachmod.journal.state." + state.name().toLowerCase(Locale.ROOT));
    }

    private static Component key(String key, Object... args) {
        return Component.translatable("screen.bleachmod.journal." + key, args);
    }

    private Component swordName(String identity) {
        PlayerData d = data();
        if (d != null && identity.equals(d.getCharacter().getZanpakutoIdentity())) return CharacterScreen.swordName(d.getCharacter());
        return Component.translatable("item.bleachmod." + identity);
    }

    private static boolean questIdle(QuestTimeline.Entry e) {
        return e.state() == QuestTimeline.State.COMPLETED;
    }

    @Override
    protected LayoutContext context() {
        LayoutContext ctx = new LayoutContext();
        PlayerData d = data();
        ctx.text("title", MenuTabs.name(MenuTabs.MISSIONS, d));
        MenuTabs.context(ctx, MenuTabs.MISSIONS, d);
        String[] subs = {"history", "zanpakuto_section", "orders"};
        for (int i = 0; i < subs.length; i++) {
            ctx.text("sub" + i + "_name", i == 1 ? MenuTabs.name(MenuTabs.POWER, d) : key(subs[i]));
            ctx.flag("sub" + i + "_on", tab.ordinal() == i);
        }

        boolean choosing = choosing();
        boolean locking = d != null && d.getPlayerQuestData().hasDifficultyLockingQuest();
        boolean chosen = d != null && d.getPlayerQuestData().isDifficultyChosen();
        ctx.flag("choosing", choosing);
        ctx.flag("diff_chosen", chosen);
        ctx.text("diff_tip", locking && chosen ? Component.translatable("message.bleachmod.mission_difficulty.mission_accepted") : Component.empty());
        ctx.flag("can_cancel_pick", choosing && chosen);
        MissionDifficulty current = d == null ? MissionDifficulty.NORMAL : d.getPlayerQuestData().getMissionDifficulty();
        for (int i = 0; i < LEVELS.length; i++) {
            MissionDifficulty level = LEVELS[i];
            ctx.text("diff" + i + "_name", Component.translatable(level.langKey()));
            ctx.text("diff" + i + "_desc", Component.translatable(level.isLocked()
                    ? "bleachmod.mission_difficulty.infernal.locked" : level.langKey() + ".desc"));
            ctx.flag("diff" + i + "_enabled", !level.isLocked());
            ctx.flag("diff" + i + "_current", chosen && level == current);
        }

        arcContext(ctx);
        List<OrderInstance> cards = cards();
        orderListContext(ctx, cards);
        ctx.flag("swords_many", tab == Tab.ZANPAKUTO && swords().size() > 1);
        ctx.flag("see_mission", swordClosed() && ownSword() == null && openingKey() != null);

        ctx.painter("shell", (g, w, h) -> paintShell(g));
        ctx.painter("badges", (g, w, h) -> paintBadges(g));
        ctx.painter("left", (g, w, h) -> paintLeft(g));
        ctx.painter("centre", (g, w, h) -> paintCentre(g));
        ctx.painter("paper", (g, w, h) -> paintPaper(g));
        ctx.painter("flames", (g, w, h) -> paintFlames(g));
        ctx.painter("footer", (g, w, h) -> paintFooter(g));

        missionContext(ctx, d, choosing);
        Component feedback = activeNotice();
        ctx.flag("feedback_main", feedback != null && tab != Tab.ORDERS);
        ctx.flag("feedback_orders", feedback != null && tab == Tab.ORDERS);
        if (feedback != null) ctx.text("feedback", feedback);
        ordersContext(ctx, choosing, cards);
        return ctx;
    }

    private void arcContext(LayoutContext ctx) {
        var arcs = arcs();
        for (int i = 0; i < ARC_ROWS; i++) {
            int index = arcFirst + i;
            boolean visible = tab == Tab.HISTORY && index < arcs.size();
            ctx.flag("arc" + i + "_visible", visible);
            if (!visible) continue;
            Arc arc = arcs.get(index);
            var g = arc.group();
            boolean chosen = arc.id().equals(arcId);
            boolean done = arc.open() && !g.entries().isEmpty() && g.entries().stream().allMatch(JournalScreen::questIdle);
            ctx.flag("arc" + i + "_enabled", g != null);
            ctx.flag("arc" + i + "_selected", chosen);
            ctx.flag("arc" + i + "_done", !chosen && done);
            ctx.flag("arc" + i + "_locked", !chosen && !arc.open());
            // A closed arc never shows its name, and neither does the requirement when that one is closed too.
            Component tip;
            if (g == null) tip = key("arc_not_ready");
            else if (g.unlocked()) tip = Component.translatable(g.nameKey());
            else tip = requirementText(g);
            ctx.text("arc" + i + "_tip", tip);
        }
    }

    private Component requirementText(QuestTimeline.Group g) {
        Saga previous = g.requirementSaga();
        if (previous == null) return key("arc_not_ready");
        boolean open = arcs().stream().anyMatch(a -> a.id().equals(previous.getId()) && a.open());
        return open ? key("arc_requirement", Component.translatable(previous.getName())) : key("arc_previous");
    }

    private void orderListContext(LayoutContext ctx, List<OrderInstance> cards) {
        var list = tab == Tab.ORDERS ? entries() : List.<QuestTimeline.Entry>of();
        for (int i = 0; i < ROWS; i++) {
            // Order cards come first; any repeatable quest of the Orders group follows them.
            int index = first + i - cards.size();
            boolean card = index < 0;
            ctx.flag("card" + i + "_visible", card);
            if (card) card(ctx, i, cards.get(first + i));
            boolean visible = index >= 0 && index < list.size();
            ctx.flag("row" + i + "_visible", visible);
            if (!visible) continue;
            QuestTimeline.Entry e = list.get(index);
            ctx.text("row" + i + "_name", Component.translatable(e.quest().getTitle()));
            ctx.text("row" + i + "_tip", Component.translatable(e.quest().getTitle()));
            ctx.flag("row" + i + "_selected", e.key().equals(selected));
            ctx.flag("row" + i + "_done", e.state() == QuestTimeline.State.COMPLETED);
            ctx.flag("row" + i + "_locked", e.state() == QuestTimeline.State.LOCKED);
            for (var s : QuestTimeline.State.values())
                ctx.flag("row" + i + "_s_" + s.name().toLowerCase(Locale.ROOT), e.state() == s);
        }
        int rows = cards.size() + list.size(), scrollable = Math.max(0, rows - ROWS);
        boolean scrolls = tab == Tab.HISTORY || (ordersTab() && scrollable > 0);
        ctx.flag("list_scrolls", scrolls);
        ctx.flag("list_long", tab == Tab.HISTORY);
        ctx.flag("list_short", scrolls && tab != Tab.HISTORY);
        ctx.flag("can_up", tab == Tab.HISTORY ? arcFirst > 0 : first > 0);
        ctx.flag("can_down", tab == Tab.HISTORY ? arcFirst < arcs().size() - ARC_ROWS : first < scrollable);

        boolean empty = tab == Tab.ORDERS && rows == 0;
        ctx.flag("tl_empty_on", empty);
        ctx.flag("empty_panel", empty && !choosing());
        if (empty) {
            // Without any way to receive orders the parchment says what is missing.
            String lang = "screen.bleachmod.journal.empty.orders" + (ordersTab() ? "" : "_none");
            ctx.text("tl_empty", Component.translatable(lang));
            ctx.text("empty_text", Component.translatable(lang));
            ctx.text("empty_detail", Component.translatable(lang + ".detail"));
        }
    }

    /** True when the accepted mission can be begun from the journal. */
    private boolean canBegin(PlayerData d, Quest q, QuestProgress p) {
        boolean retryOpening = RukiaOpeningQuest.isStaged(q) && !RukiaOpeningQuest.isChad(q) && RukiaOpeningQuest.isRetryPending(p);
        return q.isStory() && ZanpakutoQuestline.identity(q.getQuestKey()) == null && p != null && p.getStatus() == QuestStatus.ACCEPTED
                && !p.isEncounterStarted() && (!RukiaOpeningQuest.isStaged(q) || retryOpening)
                && !CampaignMission.startsAtNpc(q)
                && (!(KonSchoolQuest.isStaged(q) || CampaignMission.isEncounter(q))
                    || KonSchoolQuest.isNearDestination(minecraft.player, q, d.getPlayerQuestData().getWaypoint(selected)));
    }

    private boolean canStart(PlayerData d, Quest q) {
        QuestProgress p = d.getPlayerQuestData().getProgress(selected);
        if (p != null && !p.matchesDefinition(q)) return false;
        return (q.getQuestGiver().isBlank() && QuestAvailabilityChecker.isAvailable(d, selected))
                || (canBegin(d, q, p) && StoryQuestService.pendingReason(q) == null);
    }

    /** The buttons of the parchment. */
    private void missionContext(LayoutContext ctx, PlayerData d, boolean choosing) {
        Quest q = quest();
        boolean valid = q != null && d != null && !choosing && !swordClosed();
        boolean sword = swordDrawn();
        ctx.flag("btn_z", valid && sword);
        boolean canStart = false, atNpc = false, retry = false, tracked = false;
        if (valid) {
            QuestProgress p = d.getPlayerQuestData().getProgress(selected);
            boolean compatible = p == null || p.matchesDefinition(q);
            canStart = canStart(d, q);
            // A mission an NPC offers is accepted by talking to that NPC; the server refuses the journal's button for it.
            atNpc = entry().state() == QuestTimeline.State.AVAILABLE && offeredByNpc(q);
            retry = RukiaOpeningQuest.isStaged(q) && !RukiaOpeningQuest.isChad(q) && RukiaOpeningQuest.isRetryPending(p);
            ctx.text("start_label", atNpc ? key("talk_to", npcName(q, true))
                    : Component.translatable(RukiaOpeningQuest.isStaged(q)
                    ? retry ? "bleachmod.story.sub_01.retry" : "screen.bleachmod.npc_quests.accept" : "screen.bleachmod.journal.start"));
            ctx.flag("can_claim", compatible && d.getPlayerQuestData().isCompleted(selected) && QuestTimeline.hasPendingReward(q, p));
            ctx.flag("can_track", d.getPlayerQuestData().isAccepted(selected));
            tracked = selected.equals(d.getPlayerQuestData().getPreferredTrackedQuestId());
            ctx.flag("tracked", tracked);
        }
        ctx.flag("can_start", canStart);
        boolean start = canStart || atNpc;
        // "Talk to <name>" is a long label: it takes the row, since there is nothing to claim yet.
        ctx.flag("btn_h_talk", valid && !sword && atNpc);
        ctx.flag("btn_h_claim", valid && !sword && !atNpc);
        ctx.flag("btn_h_start", valid && !sword && start && !atNpc);
        ctx.flag("btn_z_start", valid && sword && start);
        ctx.flag("btn_h_track", valid && !sword && !start);
        ctx.flag("btn_z_track", valid && sword && !start);
        ctx.text("track_label", key(tracked ? "tracked" : "track"));
        ctx.text("track_tip", tracked ? key("tracked_tip") : Component.empty());
    }

    // ---- the parchment ----

    private Box paperBox() {
        if (tab == Tab.ORDERS) return choosing() ? PAPER : ORDER_PAPER;
        return swordDrawn() ? SWORD_PAPER : PAPER;
    }

    private void paintPaper(GuiGraphics g) {
        boolean choosing = choosing();
        if (swordClosed() && !choosing) return;
        Box box = paperBox();
        PlayerData d = data();
        Quest q = quest();
        if (tab == Tab.ORDERS && !choosing) {
            OrderInstance o = order();
            if (q != null && o == null) box = PAPER;
            else {
                Component heading = o != null ? OrderCards.name(o) : rowCount() == 0 ? key("orders") : null;
                MissionPaper.sheet(g, font, box.x(), box.y(), box.w(), box.h(), heading, o == null);
                paperMax = 0;
                return;
            }
        }
        Component heading = choosing ? key("difficulty.title") : q != null ? Component.translatable(q.getTitle())
                : key("arc_locked");
        MissionPaper.sheet(g, font, box.x(), box.y(), box.w(), box.h(), heading, !choosing);
        if (choosing || q == null || d == null || entry() == null) {
            paperMax = 0;
            return;
        }
        String own = swordDrawn() ? "missions/" + swordId + "/" : null;
        paperMax = paper(d, entry()).body(g, font, box.x(), box.y(), box.w(), box.h(),
                own == null ? "ui/section_header_small.png" : own + "section_header.png",
                own == null ? "ui/icon_flame_small.png" : own + "icon_flame.png",
                own == null ? 0xFF5FD4FF : 0xFFFFD0E2, paperScroll,
                (x, y, w, h) -> scissor(g, new Box(x, y, w, h)));
    }

    /** What happened, what to do, where and the reward of the chosen mission. */
    private MissionPaper paper(PlayerData d, QuestTimeline.Entry entry) {
        Quest q = entry.quest();
        QuestProgress p = d.getPlayerQuestData().getProgress(selected);
        QuestStatus status = d.getPlayerQuestData().getStatus(selected);
        boolean released = entry.state() != QuestTimeline.State.LOCKED;
        Component notice = null;
        if (status != QuestStatus.SUCCESS) notice = StoryQuestService.pendingReason(q);
        if (p != null && !p.matchesDefinition(q)) notice = Component.translatable("message.bleachmod.quest.changed");
        else if (status == QuestStatus.NOT_STARTED && !QuestAvailabilityChecker.isAvailable(d, selected) && !released)
            notice = Component.translatable("screen.bleachmod.quest_locked");
        // M14-05E: on a Peaceful world a combat mission waits; the panel says why while it lasts.
        if (notice == null && status != QuestStatus.SUCCESS && released && MissionDifficultyService.isCombatMission(q)
                && MissionDifficultyService.isPeaceful(minecraft == null ? null : minecraft.level))
            notice = Component.translatable(MissionDifficultyService.PEACEFUL_BLOCKED);

        Component line = tab == Tab.ZANPAKUTO ? MenuTabs.name(MenuTabs.POWER, d) : Component.translatable(q.getLine().langKey());
        Component meta = stateName(entry.state()).copy().append(" · ").append(line);
        if (entry.tagged()) meta = meta.copy().append(" (").append(Component.translatable(entry.tagKey())).append(")");
        // M14-05D: the difficulty seal stays in the save only; the journal does not show it.

        MissionPaper paper = new MissionPaper().meta(notice != null ? notice : meta, notice != null);
        paper.section(upper("what_happened"), List.of(MissionPaper.Item.text(
                released ? Component.translatable(q.getDescription()) : key("not_yet"))));
        List<MissionPaper.Item> todo = new ArrayList<>();
        for (int i = 0; released && i < q.getObjectives().size(); i++) {
            if (!StoryQuestService.visibleObjective(q, p, i)) continue;
            var o = q.getObjectives().get(i);
            int done = p == null ? 0 : p.getObjectiveProgress(i);
            int required = p == null ? o.getRequired() : p.getRequired(i, o.getRequired());
            boolean complete = status == QuestStatus.SUCCESS || done >= required;
            Component text = required > 1 ? o.describe().copy().append(" [" + Math.min(done, required) + "/" + required + "]") : o.describe();
            todo.add(new MissionPaper.Item(MissionPaper.Kind.OBJECTIVE, text,
                    complete ? 1 : status == QuestStatus.FAILED && done < required ? 2 : 0));
        }
        if (!todo.isEmpty()) paper.section(upper("what_to_do"), todo);
        paper.section(upper("where"), List.of(MissionPaper.Item.text(whereText(d, q, status))));
        if (released) paper.section(upper("reward"), rewards(entry, p));
        return paper;
    }

    private static Component upper(String name) {
        return Component.literal(key(name).getString().toUpperCase(Locale.ROOT));
    }

    private List<MissionPaper.Item> rewards(QuestTimeline.Entry entry, QuestProgress p) {
        Quest q = entry.quest();
        List<MissionPaper.Item> items = new ArrayList<>();
        for (int i = 0; i < q.getRewards().size(); i++) {
            QuestReward reward = q.getRewards().get(i);
            boolean sp = reward instanceof TpsReward;
            Component text = sp ? Component.translatable("screen.bleachmod.character.sp", MenuTabs.number(((TpsReward) reward).getAmount()))
                    : reward.describe();
            items.add(new MissionPaper.Item(sp ? MissionPaper.Kind.SP : MissionPaper.Kind.TEXT,
                    claimed(text, p != null && p.isRewardClaimed(i)), 0));
        }
        if (RukiaOpeningQuest.isOpening(q))
            items.add(MissionPaper.Item.text(claimed(Component.translatable("bleachmod.reward.asauchi"),
                    p != null && p.isStarterAsauchiGranted())));
        if (!items.isEmpty()) return items;
        // Without a prize the mission says what it opens.
        if (tab == Tab.ZANPAKUTO) {
            var list = entries();
            int next = list.indexOf(entry) + 1;
            return next < list.size()
                    ? List.of(new MissionPaper.Item(MissionPaper.Kind.MEDAL, key("opens", Component.translatable(list.get(next).quest().getTitle())), 0))
                    : List.of(MissionPaper.Item.text(key("advances_sword")));
        }
        return List.of(MissionPaper.Item.text(key(q.getLine() == QuestLine.MAIN ? "advances" : "no_reward")));
    }

    private static Component claimed(Component text, boolean claimed) {
        return claimed ? text.copy().append(" · ").append(key("claimed")) : text;
    }

    // ---- painters ----

    private void paintShell(GuiGraphics g) {
        if (swordDrawn()) {
            String own = "missions/" + swordId + "/";
            JournalArt.image(g, own + "background.png", 10, 52, 900, 436);
            g.fill(14, 66, 906, 128, 0xA5060312);
            JournalArt.slice(g, own + "frame.png", 0, 42, 920, 460, 200, 40, 190, 40);
        } else {
            JournalArt.image(g, "ui/window_fill.png", 5, 47, 910, 450);
            JournalArt.slice(g, "ui/window_frame.png", 0, 42, 920, 460, 200, 40, 190, 40);
        }
    }

    private void paintFlames(GuiGraphics g) {
        String own = swordDrawn() ? "missions/" + swordId + "/" : null;
        JournalArt.image(g, own == null ? "ui/corner_flame_left.png" : own + "flame_left.png", 0, 440, 52, 54);
        JournalArt.image(g, own == null ? "ui/corner_flame_right.png" : own + "flame_right.png", 868, 440, 52, 54);
    }

    /** "!" for a reward waiting in that tab; the number of active orders on Orders. */
    private void paintBadges(GuiGraphics g) {
        boolean[] claim = new boolean[2];
        for (var group : groups)
            if (group.kind() != QuestTimeline.Kind.ORDERS && group.hasClaimable())
                claim[group.kind() == QuestTimeline.Kind.ARC ? 0 : 1] = true;
        int active = OrderCards.activeCount(ClientOrderState.get());
        boolean orderClaim = groups.stream().anyMatch(x -> x.kind() == QuestTimeline.Kind.ORDERS && x.hasClaimable());
        String[] badges = {claim[0] ? "!" : null, claim[1] ? "!" : null,
                active > 0 ? Integer.toString(active) : orderClaim ? "!" : null};
        int[] right = {307, 603, 902};
        for (int i = 0; i < badges.length; i++) {
            if (badges[i] == null) continue;
            g.fill(right[i] - 20, 97, right[i] - 2, 115, 0xFFFFD34D);
            g.fill(right[i] - 19, 98, right[i] - 3, 114, 0xFFC0303A);
            JournalArt.centred(g, font, Component.literal(badges[i]), right[i] - 11 + 0.75F, 101, JournalArt.BODY, 0xFFFFFFFF);
        }
    }

    private void paintLeft(GuiGraphics g) {
        if (tab == Tab.HISTORY) paintArcs(g);
        else if (swordDrawn()) paintPortrait(g);
        // The wheel and these arrows move the list; the bar shows where it is.
        int rows = tab == Tab.HISTORY ? arcs().size() : rowCount(), shown = tab == Tab.HISTORY ? ARC_ROWS : ROWS;
        if (tab != Tab.HISTORY && !(ordersTab() && rows > shown)) return;
        int height = tab == Tab.HISTORY ? 318 : 210, offset = tab == Tab.HISTORY ? arcFirst : first;
        JournalArt.slice(g, "journal/scroll_track.png", 221, 147, 15, height, 5, 12, 5, 12);
        int range = height - 8, thumb = rows <= shown ? range : Math.max(24, range * shown / rows);
        int top = 151 + (rows <= shown ? 0 : (range - thumb) * offset / (rows - shown));
        JournalArt.region(g, "journal/scroll_thumb.png", 222, top, 12, 8, 0, 0, 12, 8);
        JournalArt.region(g, "journal/scroll_thumb.png", 222, top + 8, 12, thumb - 16, 0, 8, 12, 20);
        JournalArt.region(g, "journal/scroll_thumb.png", 222, top + thumb - 8, 12, 8, 0, 28, 12, 8);
    }

    private void paintArcs(GuiGraphics g) {
        var arcs = arcs();
        for (int i = 0; i < ARC_ROWS && arcFirst + i < arcs.size(); i++) {
            Arc arc = arcs.get(arcFirst + i);
            int m = 155 + i * 50;
            boolean open = arc.open();
            boolean done = open && !arc.group().entries().isEmpty() && arc.group().entries().stream().allMatch(JournalScreen::questIdle);
            int colour = open ? 0xFFFFFFFF : 0xFF9AA6B5;
            if (arc.number() == null) {
                for (int r = -6; r <= 6; r++) {
                    int half = 6 - Math.abs(r);
                    g.fill(34 - half, m + r, 35 + half, m + r + 1, open ? 0xFFB79BFF : 0xFF7C6FA0);
                }
            } else if (open) JournalArt.title(g, font, Component.literal(arc.number()), 34, m, 24, 1F, -3F, true);
            else JournalArt.centred(g, font, Component.literal(arc.number()), 34, m - 7, JournalArt.LARGE, colour);
            Component name = open ? Component.translatable(arc.group().nameKey()) : key("arc_locked");
            var lines = JournalArt.wrap(font, name, 140, JournalArt.BODY);
            int count = Math.min(2, lines.size()), top = m - 5 - (count - 1) * 6;
            for (int j = 0; j < count; j++)
                JournalArt.text(g, font, lines.get(j), 50, top + j * 13, JournalArt.BODY, colour, true);
            if (!open) JournalArt.image(g, "forms/lock.png", 194, m - 8, 13, 15);
            else if (arc.group().hasClaimable()) JournalArt.title(g, font, Component.literal("!"), 200, m, 16, 1F, -3F, true);
            else if (done) JournalArt.region(g, "journal/objective_marker.png", 192, m - 8, 16, 16, 16, 0, 16, 16);
        }
    }

    private void paintPortrait(GuiGraphics g) {
        String own = "missions/" + swordId + "/";
        JournalArt.image(g, own + "portrait.png", 26, 140, 188, 328);
        JournalArt.slice(g, own + "portrait_frame.png", 18, 132, 204, 344, 56, 110, 56, 110);
        JournalArt.title(g, font, swordName(swordId), 120, 436, 160, 1F, -3F, true);
    }

    private void paintCentre(GuiGraphics g) {
        if (tab == Tab.ORDERS) return;
        if (swordClosed()) {
            paintClosedSword(g);
            return;
        }
        Line line = line();
        if (swordDrawn()) {
            g.pose().pushPose();
            g.pose().translate(SWORD.x(), SWORD.y(), 0);
            scissor(g, SWORD);
            SwordLine.draw(g, font, swordId, line.nodes(), selected, net.minecraft.Util.getMillis());
            g.disableScissor();
            g.pose().popPose();
            Component name = swordName(swordId);
            PlayerData d = data();
            boolean unheard = d != null && !name.equals(Component.translatable("item.bleachmod." + swordId));
            JournalArt.title(g, font, unheard ? key("sword_path_unheard") : key("sword_path", name), 397, 153, 320, 1F, -3F, true);
            return;
        }
        JournalArt.region(g, "ui/scene_night.png", MAP.x(), MAP.y(), MAP.w(), MAP.h(), 86, 20, MAP.w(), MAP.h());
        g.fill(MAP.x(), MAP.y(), MAP.x() + MAP.w(), MAP.y() + MAP.h(), 0x46020817);
        JournalArt.border(g, MAP.x(), MAP.y(), MAP.w(), MAP.h());
        var group = group();
        if (group == null || !group.unlocked() || line.nodes().isEmpty()) {
            JournalArt.image(g, "forms/lock.png", 388, 224, 50, 60);
            JournalArt.title(g, font, key("arc_locked"), 413, 310, 300, 1.1F, -3F, true);
            Component why = group == null || group.unlocked() ? key("arc_not_ready") : requirementText(group);
            var rows = JournalArt.wrap(font, why, 300, JournalArt.BODY);
            for (int i = 0; i < rows.size(); i++)
                JournalArt.text(g, font, rows.get(i), 413 - font.width(rows.get(i)) * JournalArt.BODY / 2F, 336 + i * 14,
                        JournalArt.BODY, 0xFFD8E6F5, true);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(MAP.x(), MAP.y(), 0);
        scissor(g, new Box(MAP.x() + 1, MAP.y() + 1, MAP.w() - 2, MAP.h() - 2));
        HistoryLine.draw(g, font, line.nodes(), line.rails(), selected);
        g.disableScissor();
        g.pose().popPose();
        Component heading = tab == Tab.HISTORY ? Component.translatable(group.nameKey()) : key("sword_path", swordName(swordId));
        JournalArt.title(g, font, heading, 413, 151, 312, 1.1F, -3F, true);
    }

    /** No sword yet, or a sword whose story is not ready. */
    private void paintClosedSword(GuiGraphics g) {
        JournalArt.region(g, "ui/scene_night.png", 20, 130, 880, 350, 0, 35, 514, 205);
        g.fill(20, 130, 900, 480, 0x78020817);
        JournalArt.border(g, 20, 130, 880, 350);
        JournalArt.image(g, "forms/lock.png", 435, 166, 50, 60);
        boolean none = ownSword() == null;
        JournalArt.title(g, font, none ? key("sword_none") : swordName(swordId), 460, 257, 840, 1.1F, -3F, true);
        if (none) {
            JournalArt.centred(g, font, key("sword_none.missing"), 460, 284, JournalArt.LARGE, 0xFFD8E6F5);
            JournalArt.centred(g, font, key("sword_none.where"), 460, 306, JournalArt.LARGE, 0xFFA8E6FF);
        } else JournalArt.centred(g, font, key("sword_not_ready"), 460, 290, JournalArt.LARGE, 0xFFD8E6F5);
    }

    private void paintFooter(GuiGraphics g) {
        PlayerData d = data();
        if (d == null || !d.getPlayerQuestData().isDifficultyChosen()) return;
        Component level = Component.translatable(d.getPlayerQuestData().getMissionDifficulty().langKey())
                .withStyle(s -> s.withColor(0xFFE066));
        Component text = key("difficulty.current", level);
        JournalArt.text(g, font, text, 880 - font.width(text) * JournalArt.BODY, 508, JournalArt.BODY, 0xFFD8E6F5, true);
    }

    private void scissor(GuiGraphics g, Box box) {
        var placement = LayoutGeometry.place(GuiLayouts.get("journal"), width, height);
        g.enableScissor((int) Math.floor(placement.toScreenX(box.x())), (int) Math.floor(placement.toScreenY(box.y())),
                (int) Math.ceil(placement.toScreenX(box.x() + box.w())), (int) Math.ceil(placement.toScreenY(box.y() + box.h())));
    }

    private static void card(LayoutContext ctx, int i, OrderInstance o, long now, Component place) {
        ctx.text("card" + i + "_name", OrderCards.name(o));
        ctx.text("card" + i + "_place", place);
        ctx.text("card" + i + "_area", Component.translatable("bleachmod.order.area", o.areaRadius));
        ctx.text("card" + i + "_tag", OrderCards.tagLabel(o, now));
        for (OrderType type : OrderType.values())
            ctx.flag("card" + i + "_t_" + type.id(), OrderCards.displayType(o) == type);
        for (OrderCards.Tag tag : OrderCards.Tag.values())
            ctx.flag("card" + i + "_g_" + tag.name().toLowerCase(Locale.ROOT), OrderCards.tag(o) == tag);
    }

    private void card(LayoutContext ctx, int i, OrderInstance o) {
        card(ctx, i, o, gameTime(), placeText(o));
        ctx.flag("card" + i + "_selected", o.id.equals(selectedOrder));
        var hovered = interaction.hitAt(mouseX, mouseY);
        ctx.flag("card" + i + "_hover", hovered != null && hovered.id().equals("card" + i));
        ctx.flag("card" + i + "_missed", o.state == OrderState.MISSED);
    }

    private boolean sameDimension(OrderInstance o) {
        return minecraft != null && minecraft.player != null
                && o.dimension.equals(minecraft.player.level().dimension().location());
    }

    private double offsetX(OrderInstance o) {
        return minecraft == null || minecraft.player == null ? 0 : o.center.getX() + 0.5 - minecraft.player.getX();
    }

    private double offsetZ(OrderInstance o) {
        return minecraft == null || minecraft.player == null ? 0 : o.center.getZ() + 0.5 - minecraft.player.getZ();
    }

    /** Direction and distance rounded to 10 blocks; only the fact when it is another dimension. */
    private Component placeText(OrderInstance o) {
        if (!sameDimension(o)) return Component.translatable("bleachmod.order.journal.other_dimension");
        return Component.translatable("bleachmod.order.journal.place",
                OrderCards.directionName(offsetX(o), offsetZ(o)), OrderCards.roundedDistance(offsetX(o), offsetZ(o)));
    }

    /** The signal is a point once the player arrived; before that it is an area. */
    private static boolean fixedSignal(OrderInstance o) {
        return o.arrived || o.state == OrderState.CLAIMABLE;
    }

    private Component windowText(OrderInstance o) {
        long left = OrderCards.remaining(o, gameTime());
        return switch (o.state) {
            case OFFERED -> Component.translatable("bleachmod.order.journal.window.answer", OrderCards.countdown(left));
            case ACTIVE -> left < 0 ? Component.translatable("bleachmod.order.journal.window.open")
                    : Component.translatable("bleachmod.order.journal.window.until", OrderCards.countdown(left));
            case CLAIMABLE -> Component.translatable("bleachmod.order.journal.window.done");
            case MISSED -> Component.translatable("bleachmod.order.journal.window.missed");
        };
    }

    /** Parchment, buttons and report of the Orders tab. */
    private void ordersContext(LayoutContext ctx, boolean choosing, List<OrderInstance> cards) {
        boolean onTab = ordersTab() && !choosing;
        OrderData orders = ClientOrderState.get();
        OrderDeviceStage stage = ClientOrderState.stage();
        boolean device = stage == OrderDeviceStage.OWN_DEVICE || stage == OrderDeviceStage.SUBSTITUTE_BADGE;
        OrderInstance o = onTab ? order() : null;
        long now = gameTime();

        ctx.flag("order_detail", o != null);
        ctx.flag("order_radar", o != null && device);
        ctx.flag("order_relay", o != null && !device);
        ctx.flag("order_soul", o != null && OrderCards.displayType(o) == OrderType.PLUS_RESCUE
                && (o.state == OrderState.OFFERED || o.state == OrderState.ACTIVE));
        if (o != null) {
            ctx.text("order_meta", Component.translatable(device ? "bleachmod.order.journal.sender" : "entity.bleachmod.npc_rukia")
                    .copy().append(" · ").append(Component.translatable("bleachmod.order.journal.arrived_at", OrderCards.clock(o.arrivalDayTime))));
            ctx.text("order_class", OrderCards.name(o));
            ctx.text("order_local", placeText(o));
            ctx.text("order_window", windowText(o));
            ctx.text("order_signal", fixedSignal(o) ? Component.translatable("bleachmod.order.journal.signal.fixed")
                    : Component.translatable("bleachmod.order.journal.signal.weak").copy().append(": ")
                            .append(Component.translatable("bleachmod.order.area", o.areaRadius)));
            int[] reward = OrderCards.reward(o, OrderTemplateRegistry::get, OrderTemplateRegistry::byType);
            ctx.text("order_reward_sp", Component.translatable("bleachmod.order.journal.reward_sp", reward[0]));
            ctx.text("order_reward_fragments", reward[1] == 0 ? Component.empty()
                    : Component.translatable("bleachmod.order.journal.reward_fragments", reward[1]));
            ctx.value("order_chain", OrderCards.chainRatio(o));
            ctx.text("order_soul_state", o.plusTurned ? Component.translatable("bleachmod.order.toast.plus_turned") : Component.empty());

            boolean tracked = o.id.equals(orders.trackedOrder);
            ctx.text("order_track_label", Component.translatable(tracked
                    ? "bleachmod.order.journal.tracked" : "bleachmod.order.journal.track"));
            ctx.flag("order_can_track", !tracked && (o.state == OrderState.OFFERED || o.state == OrderState.ACTIVE));
        }
        ctx.flag("order_dismiss", o != null && o.state == OrderState.OFFERED);
        ctx.flag("order_claim", o != null && o.state != OrderState.OFFERED);
        ctx.flag("order_can_claim", o != null && o.state == OrderState.CLAIMABLE);

        ctx.flag("order_dnd", onTab);
        ctx.text("order_dnd_label", Component.translatable(orders.doNotDisturb
                ? "bleachmod.order.journal.dnd_on" : "bleachmod.order.journal.dnd_off"));
        long wait = Math.max(0, orders.requestReadyAt - now);
        ctx.flag("order_request", onTab && device);
        ctx.flag("order_can_request", wait == 0);
        ctx.text("order_request_label", wait == 0 ? Component.translatable("bleachmod.order.journal.request")
                : Component.translatable("bleachmod.order.journal.request_wait", OrderCards.countdown(wait)));

        ctx.flag("order_report", onTab);
        var report = OrderCards.report(orders);
        int line = 0;
        for (var entry : report.entrySet()) {
            ctx.text("report" + line, Component.translatable("bleachmod.order.journal.report.line",
                    Component.translatable(OrderCards.typeKey(entry.getKey())), entry.getValue()));
            line++;
        }
        if (onTab && line == 0) ctx.text("report0", Component.translatable("bleachmod.order.journal.report.none"));
        for (int i = 0; i < OrderType.values().length; i++) ctx.flag("report" + i + "_visible", onTab && i < Math.max(1, line));
        int seals = OrderCards.seals(OrderCards.total(orders));
        for (int i = 0; i < OrderCards.SEAL_THRESHOLDS.length; i++) {
            ctx.flag("seal" + i + "_on", onTab && i < seals);
            ctx.flag("seal" + i + "_off", onTab && i >= seals);
            ctx.text("seal" + i, Integer.toString(OrderCards.SEAL_THRESHOLDS[i]));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        super.render(graphics, mouseX, mouseY, partialTick);
        radar(graphics);
    }

    /** The radar over the device frame placed by the layout element "device". */
    private void radar(GuiGraphics graphics) {
        OrderInstance o = choosing() ? null : order();
        OrderDeviceStage stage = ClientOrderState.stage();
        var layout = GuiLayouts.get("journal");
        if (o == null || layout == null || minecraft == null || minecraft.player == null
                || (stage != OrderDeviceStage.OWN_DEVICE && stage != OrderDeviceStage.SUBSTITUTE_BADGE)) return;
        for (var element : layout.elements()) {
            if (!(element instanceof GuiLayout.Image frame) || !"device".equals(frame.common().id())) continue;
            float yaw = minecraft.player.getYRot();
            boolean here = sameDimension(o) && o.state != OrderState.MISSED;
            boolean fixed = fixedSignal(o);
            double dx = offsetX(o), dz = offsetZ(o);
            var signal = Component.translatable(fixed ? "bleachmod.order.journal.signal.fixed" : "bleachmod.order.journal.signal.weak");
            var header = Component.translatable("bleachmod.order.journal.screen_header",
                    signal.getString().toUpperCase(Locale.ROOT));
            var footer = !here ? placeText(o) : fixed ? Component.empty() : Component.translatable("bleachmod.order.area", o.areaRadius);
            var placement = LayoutGeometry.place(layout, width, height);
            graphics.pose().pushPose();
            graphics.pose().translate(placement.x(), placement.y(), 0);
            graphics.pose().scale(placement.scale(), placement.scale(), 1F);
            DeviceScreenWidget.render(graphics, font, frame.common().x(), frame.common().y(), frame.w(), frame.h(), header, footer,
                    new DeviceScreenWidget.Radar(here, OrderCards.relativeBearing(dx, dz, yaw), Math.sqrt(dx * dx + dz * dz),
                            o.areaRadius, fixed, net.minecraft.util.Mth.wrapDegrees(180F - yaw)),
                    net.minecraft.Util.getMillis());
            graphics.pose().popPose();
        }
    }

    private void sendOrder(OrderActionC2S.Action action, UUID id) {
        NetworkHandler.sendToServer(new OrderActionC2S(action, id));
    }

    /** True when the server only accepts this mission from an NPC (giver set, or an NPC start mode). */
    private static boolean offeredByNpc(Quest q) {
        return !q.getQuestGiver().isBlank() || (q.isStory() && q.getStory().startMode() == StoryQuestInfo.StartMode.NPC);
    }

    /** NPC name from the game's own lang keys; {@code offer} picks who offers the mission instead of who closes it. */
    private static Component npcName(Quest q, boolean offer) {
        String npc = offer && !q.getQuestGiver().isBlank() ? q.getQuestGiver()
                : q.isStory() ? q.getStory().targetNpc() : q.getQuestGiver();
        return npc == null || npc.isBlank() ? Component.literal("-") : Component.translatable("entity.bleachmod.npc_" + npc);
    }

    /** Who to see: the compass target of an accepted mission, otherwise the NPC that offers or closes it. */
    private Component whereText(PlayerData d, Quest q, QuestStatus status) {
        boolean offering = status != QuestStatus.ACCEPTED && status != QuestStatus.SUCCESS && offeredByNpc(q);
        QuestWaypoint waypoint = status == QuestStatus.ACCEPTED ? d.getPlayerQuestData().getWaypoint(selected) : null;
        QuestTimeline.Where where = QuestTimeline.where(q, status, waypoint, ClientKarakuraSites.view());
        if (where.nameKey().isEmpty()) return Component.literal("-");
        Component name = Component.translatable(where.nameKey());
        if (com.bleachmod.common.quest.ZanpakutoQuestline.identity(q.getQuestKey()) != null) return name; // B4: no place to find.
        if (minecraft == null || minecraft.player == null || (status != QuestStatus.ACCEPTED && !offering)) {
            return offering ? Component.translatable("screen.bleachmod.journal.talk_to", name) : name;
        }
        GlobalPos at = where.pos();
        if (at == null) return offering ? Component.translatable("screen.bleachmod.journal.talk_to", name)
                : Component.translatable("hud.bleachmod.quests.location_unknown", name);
        if (!at.dimension().location().equals(minecraft.player.level().dimension().location())) {
            Component dimension = switch (at.dimension().location().toString()) {
                case "minecraft:overworld" -> Component.translatable("hud.bleachmod.quests.overworld");
                case "minecraft:the_nether" -> Component.translatable("hud.bleachmod.quests.nether");
                case "minecraft:the_end" -> Component.translatable("hud.bleachmod.quests.end");
                case "bleachmod:soul_society" -> Component.translatable("hud.bleachmod.campaign.soul_society");
                default -> Component.literal(at.dimension().location().toString());
            };
            return Component.translatable("hud.bleachmod.quests.other_dimension", name, dimension);
        }
        long metres = Math.round(Math.sqrt(at.pos().distToCenterSqr(
                minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ())));
        return offering ? Component.translatable("screen.bleachmod.journal.talk_at", name, metres)
                : Component.translatable("hud.bleachmod.quests.distance", name, metres);
    }

    /** The quest that opens the Inner World, when this catalog has it in an arc. */
    private String openingKey() {
        for (var g : groups)
            if (g.kind() == QuestTimeline.Kind.ARC && g.entries().stream().anyMatch(e -> e.key().equals(FirstZanpakutoChoice.OPENING_QUEST)))
                return FirstZanpakutoChoice.OPENING_QUEST;
        return null;
    }

    private void open(Tab next) {
        if (tab == next) return;
        tab = next;
        pickEntry();
    }

    @Override
    protected void onAction(String action) {
        PlayerData d = data();
        if (MenuTabs.open(action, MenuTabs.MISSIONS)) return;
        if (action.startsWith("sub:")) {
            open(Tab.values()[Integer.parseInt(action.substring(4))]);
            return;
        }
        if (action.startsWith("arc:")) {
            var arcs = arcs();
            int index = arcFirst + Integer.parseInt(action.substring(4));
            if (index < arcs.size() && arcs.get(index).group() != null && (tab != Tab.HISTORY || !arcs.get(index).id().equals(arcId))) {
                tab = Tab.HISTORY;
                arcId = arcs.get(index).id();
                pickEntry();
            }
            return;
        }
        if (action.startsWith("sword:")) {
            var swords = swords();
            if (!swords.isEmpty()) {
                swordId = swords.get(Math.floorMod(swords.indexOf(swordId) + Integer.parseInt(action.substring(6)), swords.size()));
                pickEntry();
            }
            return;
        }
        if (action.startsWith("row:")) {
            var cards = cards();
            int index = first + Integer.parseInt(action.substring(4));
            if (index < cards.size()) {
                selectedOrder = cards.get(index).id;
                selected = null;
            } else if (index - cards.size() < entries().size()) select(entries().get(index - cards.size()).key());
            return;
        }
        if (action.startsWith("diff:")) {
            int index = Integer.parseInt(action.substring(5));
            if (index >= 0 && index < LEVELS.length && !LEVELS[index].isLocked()) {
                NetworkHandler.sendToServer(new SetMissionDifficultyC2S(LEVELS[index].name()));
                picking = false;
            }
            return;
        }
        switch (action) {
            case "diff_open" -> picking = true;
            case "diff_close" -> picking = false;
            case "scroll_up" -> { if (tab == Tab.HISTORY) arcFirst--; else first--; }
            case "scroll_down" -> { if (tab == Tab.HISTORY) arcFirst++; else first++; }
            case "see_mission" -> {
                tab = Tab.HISTORY;
                for (var g : groups)
                    if (g.entries().stream().anyMatch(e -> e.key().equals(FirstZanpakutoChoice.OPENING_QUEST))) arcId = g.id();
                pickEntry();
                select(FirstZanpakutoChoice.OPENING_QUEST);
            }
            case "start" -> {
                if (quest() != null) {
                    boolean begin = quest().isStory() && d != null && d.getPlayerQuestData().isAccepted(selected);
                    NetworkHandler.sendToServer(new QuestActionC2S(begin ? QuestActionC2S.Action.BEGIN : QuestActionC2S.Action.START, selected, -1));
                }
            }
            case "claim" -> {
                if (d != null && quest() != null && d.getPlayerQuestData().getProgress(selected) != null)
                    NetworkHandler.sendToServer(new ClaimQuestRewardC2S(selected, -1));
            }
            case "track" -> {
                if (d != null && quest() != null)
                    NetworkHandler.sendToServer(new SetTrackedQuestC2S(selected.equals(d.getPlayerQuestData().getPreferredTrackedQuestId()) ? "" : selected));
            }
            case "order_track" -> { if (order() != null) sendOrder(OrderActionC2S.Action.TRACK, selectedOrder); }
            case "order_claim" -> { if (order() != null) sendOrder(OrderActionC2S.Action.CLAIM, selectedOrder); }
            case "order_dismiss" -> { if (order() != null) sendOrder(OrderActionC2S.Action.DISMISS, selectedOrder); }
            case "order_request" -> sendOrder(OrderActionC2S.Action.REQUEST, null);
            case "order_dnd" -> sendOrder(OrderActionC2S.Action.TOGGLE_DND, null);
            default -> {
            }
        }
        clampScroll();
    }

    // ---- input ----

    private double artX(double screenX) {
        var placement = LayoutGeometry.place(GuiLayouts.get("journal"), width, height);
        return (screenX - placement.x()) / placement.scale();
    }

    private double artY(double screenY) {
        var placement = LayoutGeometry.place(GuiLayouts.get("journal"), width, height);
        return (screenY - placement.y()) / placement.scale();
    }

    private Box lineBox() {
        return tab == Tab.ORDERS || swordClosed() ? null : swordDrawn() ? SWORD : MAP;
    }

    /** The mission point under an art position, if any. */
    private String pointAt(double x, double y) {
        Box box = lineBox();
        if (box == null || !box.contains(x, y)) return null;
        for (var node : line().nodes()) if (node.contains(x - box.x(), y - box.y())) return node.key();
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        LayoutInteraction.Hit hit = interaction.hitAt(mouseX, mouseY);
        if (button == 0 && hit != null && "diff_footer".equals(hit.id())) {
            PlayerData d = data();
            if (d != null && !d.getPlayerQuestData().hasDifficultyLockingQuest() && !choosing()) {
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                onAction("diff_open");
            }
            return true;
        }
        Box box = lineBox();
        double x = artX(mouseX), y = artY(mouseY);
        if (button == 0 && hit == null && box != null && box.contains(x, y)) {
            pressingMap = true;
            dragged = false;
            pressX = x;
            pressPan = pan;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!pressingMap || button != 0) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        double moved = artX(mouseX) - pressX;
        // A shaky click is not a drag.
        dragged |= Math.abs(moved) > 4;
        if (dragged && !swordDrawn()) pan = pressPan + (float) moved;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!pressingMap || button != 0) return super.mouseReleased(mouseX, mouseY, button);
        pressingMap = false;
        String key = dragged ? null : pointAt(artX(mouseX), artY(mouseY));
        if (key != null && !key.isEmpty()) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            select(key);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        double x = artX(mouseX);
        int step = (int) Math.signum(delta);
        Box box = lineBox();
        if (x < 240) {
            if (tab == Tab.HISTORY) arcFirst -= step;
            else first -= step;
        } else if (box != null && x < box.x() + box.w() && x < paperBox().x()) pan += step * MissionGraph.QUEUE_GAP;
        else paperScroll -= step * 13;
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            var keys = line().nodes().stream().map(MissionNode::key).filter(k -> !k.isEmpty()).toList();
            int index = keys.indexOf(selected) + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            if (index >= 0 && index < keys.size()) {
                select(keys.get(index));
                recenter = true;
            }
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---- QA bootstraps ----

    public void qaAction(String action) { onAction(action); }

    public void qaSelect(String key) {
        select(key);
        recenter = true;
    }

    public String qaSelected() { return selected; }

    /** What the QA script checks after using the mouse. */
    public String qaState() {
        return "tab=" + tab + " arc=" + arcId + " arcFirst=" + arcFirst + " pan=" + Math.round(pan) + " selected=" + selected
                + " choosing=" + choosing();
    }

    /** Centre of a mission point in art pixels, or null while it is outside the canvas. */
    public int[] qaPoint(String key) {
        Box box = lineBox();
        if (box == null) return null;
        for (var node : line().nodes())
            if (node.key().equals(key) && node.x() >= 8 && node.x() <= box.w() - 8)
                return new int[] {box.x() + node.x(), box.y() + node.y()};
        return null;
    }

    public boolean qaCanStart() {
        PlayerData d = data();
        return d != null && quest() != null && canStart(d, quest());
    }
}
