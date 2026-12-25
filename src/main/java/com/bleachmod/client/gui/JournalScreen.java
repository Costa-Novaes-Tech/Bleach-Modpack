package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.GuiLayout;
import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.gui.order.DeviceScreenWidget;
import com.bleachmod.client.order.ClientOrderState;
import com.bleachmod.common.order.*;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.*;
import com.bleachmod.client.network.ClientKarakuraSites;
import net.minecraft.core.GlobalPos;
import com.bleachmod.common.quest.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Mission line (M14-05A). Layout: gui_layouts/journal.json. Three columns: arcs / Zanpakuto chains / Orders on
 * the left, the timeline of the chosen group in the middle ({@link #ROWS} dots at a time) and the chosen mission
 * on the parchment (what happened, what to do, where, reward). The mission difficulty chooser takes the
 * parchment on the first opening and when the player presses "Trocar". On the Orders group the list shows the
 * Denreishinki order cards and the parchment shows the device screen of the chosen order.
 */
public final class JournalScreen extends LayoutScreen {
    static final int ROWS = 5;
    static final int GROUP_ROWS = 7;
    static final int OBJECTIVES = 3;
    static final int REWARDS = 3;
    private static final MissionDifficulty[] LEVELS = MissionDifficulty.values();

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
    private String selectedGroup;
    private String selected;
    private int first;
    private int groupFirst;
    private boolean picking;
    private UUID selectedOrder;
    private boolean startOnOrders;
    private int mouseX;
    private int mouseY;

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

    private QuestTimeline.Group group() {
        return groups.stream().filter(g -> g.id().equals(selectedGroup)).findFirst().orElse(null);
    }

    private List<QuestTimeline.Entry> entries() {
        QuestTimeline.Group g = group();
        return g == null || !g.unlocked() ? List.of() : g.entries();
    }

    private Quest quest() {
        return entries().stream().map(QuestTimeline.Entry::quest).filter(q -> q.getQuestKey().equals(selected)).findFirst().orElse(null);
    }

    private QuestTimeline.Entry entry() {
        return entries().stream().filter(e -> e.key().equals(selected)).findFirst().orElse(null);
    }

    private boolean choosing() {
        PlayerData d = data();
        // Orders do not use the mission difficulty, so that tab never forces the first-time chooser.
        return d != null && (picking || (!d.getPlayerQuestData().isDifficultyChosen() && !ordersTab()));
    }

    /** True on the Orders group for a player who can receive orders. */
    private boolean ordersTab() {
        return QuestTimeline.ORDERS_ID.equals(selectedGroup) && ClientOrderState.stage() != OrderDeviceStage.NONE;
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

    @Override
    protected void init() {
        groups = build();
        // Open on the group that has something to do: an accepted or claimable mission first.
        selectedGroup = null;
        for (var wanted : List.of(QuestTimeline.State.ACCEPTED, QuestTimeline.State.CLAIMABLE, QuestTimeline.State.AVAILABLE)) {
            for (var g : groups) {
                if (g.unlocked() && g.entries().stream().anyMatch(e -> e.state() == wanted)) { selectedGroup = g.id(); break; }
            }
            if (selectedGroup != null) break;
        }
        if (selectedGroup == null && !groups.isEmpty()) selectedGroup = groups.get(0).id();
        if (startOnOrders) {
            startOnOrders = false;
            selectedGroup = QuestTimeline.ORDERS_ID;
            picking = false;
        }
        pickEntry();
    }

    /** Chooses the mission shown on the parchment: the one that is moving, else the first of the group. */
    private void pickEntry() {
        first = 0;
        selected = null;
        selectedOrder = null;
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
        int index = indexOfSelected();
        if (index >= 0) first = Math.max(0, Math.min(index - 1, Math.max(0, list.size() - ROWS)));
        clampScroll();
    }

    private int indexOfSelected() {
        var list = entries();
        for (int i = 0; i < list.size(); i++) if (list.get(i).key().equals(selected)) return i;
        return -1;
    }

    @Override
    public void tick() {
        List<QuestTimeline.Group> current = build();
        if (!current.equals(groups)) {
            groups = current;
            if (group() == null) {
                selectedGroup = groups.isEmpty() ? null : groups.get(0).id();
                pickEntry();
            } else if (quest() == null && order() == null) pickEntry();
        }
        // Orders arrive and leave while the journal is open.
        if (ordersTab() && order() == null && (selectedOrder != null || (quest() == null && !cards().isEmpty()))) pickEntry();
        clampScroll();
    }

    private void clampScroll() {
        first = Math.max(0, Math.min(first, Math.max(0, rowCount() - ROWS)));
        groupFirst = Math.max(0, Math.min(groupFirst, Math.max(0, groups.size() - GROUP_ROWS)));
    }

    private static Component stateName(QuestTimeline.State state) {
        return Component.translatable("screen.bleachmod.journal.state." + state.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected LayoutContext context() {
        LayoutContext ctx = new LayoutContext();
        PlayerData d = data();
        ctx.text("title", title);
        boolean choosing = choosing();
        boolean locking = d != null && d.getPlayerQuestData().hasDifficultyLockingQuest();
        boolean chosen = d != null && d.getPlayerQuestData().isDifficultyChosen();
        ctx.flag("choosing", choosing);
        ctx.flag("diff_chosen", chosen);
        ctx.flag("can_change_diff", chosen && !choosing && !locking);
        ctx.text("diff_tip", locking && chosen ? Component.translatable("message.bleachmod.mission_difficulty.mission_accepted") : Component.empty());
        if (d != null) ctx.text("diff_label", Component.translatable("screen.bleachmod.journal.difficulty.current",
                Component.translatable(d.getPlayerQuestData().getMissionDifficulty().langKey())));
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

        // Left column: arcs, Zanpakuto chains, orders.
        for (int i = 0; i < GROUP_ROWS; i++) {
            int index = groupFirst + i;
            boolean visible = index < groups.size();
            ctx.flag("arc" + i + "_visible", visible);
            if (!visible) continue;
            QuestTimeline.Group g = groups.get(index);
            Component name = g.unlocked() ? Component.translatable(g.nameKey()) : Component.translatable("screen.bleachmod.journal.arc_locked");
            if (g.hasClaimable()) name = name.copy().append(" !");
            ctx.text("arc" + i + "_name", name);
            ctx.text("arc" + i + "_tip", g.unlocked() ? Component.translatable(g.nameKey()) : Component.empty());
            ctx.flag("arc" + i + "_selected", g.id().equals(selectedGroup));
            ctx.flag("arc" + i + "_locked", !g.unlocked());
            ctx.flag("arc" + i + "_done", g.unlocked() && !g.entries().isEmpty()
                    && g.entries().stream().allMatch(e -> e.state() == QuestTimeline.State.COMPLETED));
            int active = QuestTimeline.ORDERS_ID.equals(g.id()) ? OrderCards.activeCount(ClientOrderState.get()) : 0;
            ctx.flag("arc" + i + "_badge", active > 0);
            if (active > 0) ctx.text("arc" + i + "_badge", Integer.toString(active));
        }

        // Center: timeline of the selected group.
        QuestTimeline.Group g = group();
        boolean hasGroup = g != null && !choosing;
        ctx.flag("tl_visible", hasGroup);
        List<OrderInstance> cards = hasGroup ? cards() : List.of();
        boolean emptyGroup = hasGroup && g.isEmptyState() && cards.isEmpty();
        ctx.flag("tl_open", hasGroup && g.unlocked() && !emptyGroup);
        ctx.flag("tl_timeline", hasGroup && g.unlocked() && !emptyGroup && cards.isEmpty());
        ctx.flag("tl_empty_on", emptyGroup);
        ctx.flag("empty_panel", emptyGroup);
        if (emptyGroup) {
            ctx.text("tl_empty", Component.translatable(g.emptyKey()));
            ctx.text("empty_title", Component.translatable(g.nameKey()));
            ctx.text("empty_text", Component.translatable(g.emptyKey()));
            ctx.text("empty_detail", Component.translatable(g.emptyKey() + ".detail"));
        }
        ctx.flag("tl_locked", hasGroup && !g.unlocked());
        if (g != null) {
            ctx.text("tl_title", g.unlocked() ? Component.translatable(g.nameKey()) : Component.translatable("screen.bleachmod.journal.arc_locked"));
            ctx.text("tl_locked_name", Component.translatable("screen.bleachmod.journal.arc_locked"));
            ctx.text("tl_locked_req", g.requirementSaga() == null ? Component.empty()
                    : Component.translatable("screen.bleachmod.journal.arc_requirement", Component.translatable(g.requirementSaga().getName())));
        }
        List<QuestTimeline.Entry> list = entries();
        for (int i = 0; i < ROWS; i++) {
            // Order cards come first; any repeatable quest of the Orders group follows them.
            int index = first + i - cards.size();
            boolean card = hasGroup && index < 0;
            ctx.flag("card" + i + "_visible", card);
            if (card) card(ctx, i, cards.get(first + i));
            boolean visible = hasGroup && index >= 0 && index < list.size();
            ctx.flag("row" + i + "_visible", visible);
            if (!visible) continue;
            QuestTimeline.Entry e = list.get(index);
            ctx.text("row" + i + "_name", Component.translatable(e.quest().getTitle()));
            ctx.text("row" + i + "_tip", Component.translatable(e.quest().getTitle()));
            ctx.flag("row" + i + "_selected", e.key().equals(selected));
            ctx.flag("row" + i + "_done", e.state() == QuestTimeline.State.COMPLETED);
            ctx.flag("row" + i + "_locked", e.state() == QuestTimeline.State.LOCKED);
            ctx.flag("row" + i + "_tagged", e.tagged());
            if (e.tagged()) ctx.text("row" + i + "_tag", Component.translatable(e.tagKey()));
            for (var s : QuestTimeline.State.values())
                ctx.flag("row" + i + "_s_" + s.name().toLowerCase(Locale.ROOT), e.state() == s);
        }
        int scrollable = Math.max(0, cards.size() + list.size() - ROWS);
        ctx.value("list_scroll", scrollable == 0 ? 0F : first / (float) scrollable);
        ctx.flag("can_up", first > 0);
        ctx.flag("can_down", first < scrollable);

        // Right: the chosen mission.
        QuestTimeline.Entry entry = entry();
        Quest q = entry == null ? null : entry.quest();
        boolean valid = q != null && d != null && !choosing;
        ctx.flag("detail", valid);
        ctx.flag("has_brush", valid || choosing || emptyGroup);
        QuestProgress p = valid ? d.getPlayerQuestData().getProgress(selected) : null;
        QuestStatus status = valid ? d.getPlayerQuestData().getStatus(selected) : QuestStatus.NOT_STARTED;
        boolean stampSuccess = false;
        if (valid) {
            boolean released = entry.state() != QuestTimeline.State.LOCKED;
            ctx.text("quest_title", Component.translatable(q.getTitle()));
            ctx.text("quest_desc", released ? Component.translatable(q.getDescription()) : Component.translatable("screen.bleachmod.journal.not_yet"));
            Component notice = null;
            if (status != QuestStatus.SUCCESS) notice = StoryQuestService.pendingReason(q);
            if (p != null && !p.matchesDefinition(q)) notice = Component.translatable("message.bleachmod.quest.changed");
            else if (status == QuestStatus.NOT_STARTED && !QuestAvailabilityChecker.isAvailable(d, selected)
                    && entry.state() == QuestTimeline.State.LOCKED)
                notice = Component.translatable("screen.bleachmod.quest_locked");
            // M14-05E: on a Peaceful world a combat mission waits; the panel says why while it lasts.
            if (notice == null && status != QuestStatus.SUCCESS && entry.state() != QuestTimeline.State.LOCKED
                    && com.bleachmod.common.quest.MissionDifficultyService.isCombatMission(q)
                    && com.bleachmod.common.quest.MissionDifficultyService.isPeaceful(minecraft == null ? null : minecraft.level))
                notice = Component.translatable(com.bleachmod.common.quest.MissionDifficultyService.PEACEFUL_BLOCKED);
            ctx.flag("has_notice", notice != null);
            if (notice != null) ctx.text("notice", notice);
            Component meta = stateName(entry.state()).copy().append(" · ").append(Component.translatable(q.getLine().langKey()));
            if (entry.tagged()) meta = meta.copy().append(" (").append(Component.translatable(entry.tagKey())).append(")");
            ctx.text("quest_meta", meta);
            ctx.flag("detail_meta", notice == null);
            // M14-05D: the difficulty seal stays in the save only; the journal does not show it.

            for (int i = 0; i < OBJECTIVES; i++) {
                boolean visible = released && i < q.getObjectives().size() && StoryQuestService.visibleObjective(q, p, i);
                ctx.flag("obj" + i + "_visible", visible);
                if (!visible) continue;
                var o = q.getObjectives().get(i);
                int done = p == null ? 0 : p.getObjectiveProgress(i);
                int required = p == null ? o.getRequired() : p.getRequired(i, o.getRequired());
                boolean complete = status == QuestStatus.SUCCESS || done >= required;
                ctx.text("obj" + i + "_text", o.describe().copy().append(" [" + Math.min(done, required) + "/" + required + "]"));
                ctx.flag("obj" + i + "_done", complete);
                ctx.flag("obj" + i + "_failed", status == QuestStatus.FAILED && done < required);
            }
            ctx.text("where_text", whereText(d, q, status));
            int row = 0;
            for (int i = 0; i < q.getRewards().size() && row < REWARDS; i++, row++) {
                boolean claimed = p != null && p.isRewardClaimed(i);
                ctx.text("rew" + row + "_text", q.getRewards().get(i).describe().copy()
                        .append(claimed ? " · " : "").append(claimed ? Component.translatable("screen.bleachmod.journal.claimed") : Component.empty()));
            }
            if (RukiaOpeningQuest.isOpening(q) && row < REWARDS) {
                boolean granted = p != null && p.isStarterAsauchiGranted();
                ctx.text("rew" + row + "_text", Component.translatable("bleachmod.reward.asauchi")
                        .append(granted ? " · " : "").append(granted ? Component.translatable("screen.bleachmod.journal.claimed") : Component.empty()));
                row++;
            }
            for (int i = 0; i < REWARDS; i++) ctx.flag("rew" + i + "_visible", released && i < row);
            stampSuccess = status == QuestStatus.SUCCESS;
        } else {
            ctx.flag("has_notice", false);
            ctx.flag("detail_meta", false);
            for (int i = 0; i < OBJECTIVES; i++) ctx.flag("obj" + i + "_visible", false);
            for (int i = 0; i < REWARDS; i++) ctx.flag("rew" + i + "_visible", false);
        }

        boolean compatible = p == null || p.matchesDefinition(q);
        boolean retryOpening = valid && RukiaOpeningQuest.isStaged(q) && !RukiaOpeningQuest.isChad(q)
                && RukiaOpeningQuest.isRetryPending(p);
        boolean begin = valid && q.isStory() && com.bleachmod.common.quest.ZanpakutoQuestline.identity(q.getQuestKey()) == null && p != null && p.getStatus() == QuestStatus.ACCEPTED && !p.isEncounterStarted()
                && (!RukiaOpeningQuest.isStaged(q) || retryOpening)
                && !CampaignMission.startsAtNpc(q)
                && (!(KonSchoolQuest.isStaged(q) || CampaignMission.isEncounter(q))
                    || KonSchoolQuest.isNearDestination(minecraft.player, q, d.getPlayerQuestData().getWaypoint(selected)));
        // A mission an NPC offers is accepted by talking to that NPC; the server refuses the journal's button for it.
        boolean atNpc = valid && entry.state() == QuestTimeline.State.AVAILABLE && offeredByNpc(q);
        ctx.text("start_label", atNpc ? Component.translatable("screen.bleachmod.journal.talk_to", npcName(q, true))
                : Component.translatable(valid && RukiaOpeningQuest.isStaged(q)
                ? retryOpening ? "bleachmod.story.sub_01.retry" : "screen.bleachmod.npc_quests.accept" : "screen.bleachmod.journal.start"));
        ctx.flag("can_start", valid && compatible && ((q.getQuestGiver().isBlank() && QuestAvailabilityChecker.isAvailable(d, selected))
                || (begin && StoryQuestService.pendingReason(q) == null)));
        Component feedback = activeNotice();
        ctx.flag("has_feedback", feedback != null);
        if (feedback != null) ctx.text("feedback", feedback);
        ctx.flag("can_claim", valid && compatible && d.getPlayerQuestData().isCompleted(selected) && QuestTimeline.hasPendingReward(q, p));
        ctx.flag("can_track", valid && d.getPlayerQuestData().isAccepted(selected));
        boolean tracked = valid && selected.equals(d.getPlayerQuestData().getPreferredTrackedQuestId());
        ctx.text("track_label", Component.translatable(tracked ? "hud.bleachmod.quests.automatic" : "screen.bleachmod.journal.track"));
        ordersContext(ctx, choosing, cards);
        boolean portuguese = minecraft != null && minecraft.getLanguageManager().getSelected().toLowerCase(Locale.ROOT).startsWith("pt");
        ctx.flag("stamp_pt", stampSuccess && portuguese);
        ctx.flag("stamp_en", stampSuccess && !portuguese);
        return ctx;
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
        boolean tab = ordersTab() && !choosing;
        OrderData orders = ClientOrderState.get();
        OrderDeviceStage stage = ClientOrderState.stage();
        boolean device = stage == OrderDeviceStage.OWN_DEVICE || stage == OrderDeviceStage.SUBSTITUTE_BADGE;
        OrderInstance o = tab ? order() : null;
        long now = gameTime();

        ctx.flag("start_on", !tab || quest() != null);
        if (tab && !cards.isEmpty()) {
            int active = OrderCards.activeCount(orders);
            if (active > 0) ctx.text("tl_title", Component.translatable("bleachmod.order.journal.title_active", active));
        }

        ctx.flag("order_detail", o != null);
        ctx.flag("order_radar", o != null && device);
        ctx.flag("order_relay", o != null && !device);
        ctx.flag("order_soul", o != null && OrderCards.displayType(o) == OrderType.PLUS_RESCUE
                && (o.state == OrderState.OFFERED || o.state == OrderState.ACTIVE));
        if (o != null) {
            ctx.flag("has_brush", true);
            ctx.text("order_title", OrderCards.name(o));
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

        ctx.flag("order_dnd", tab);
        ctx.text("order_dnd_label", Component.translatable(orders.doNotDisturb
                ? "bleachmod.order.journal.dnd_on" : "bleachmod.order.journal.dnd_off"));
        long wait = Math.max(0, orders.requestReadyAt - now);
        ctx.flag("order_request", tab && device && quest() == null);
        ctx.flag("order_can_request", wait == 0);
        ctx.text("order_request_label", wait == 0 ? Component.translatable("bleachmod.order.journal.request")
                : Component.translatable("bleachmod.order.journal.request_wait", OrderCards.countdown(wait)));

        ctx.flag("order_report", tab);
        var report = OrderCards.report(orders);
        int line = 0;
        for (var entry : report.entrySet()) {
            ctx.text("report" + line, Component.translatable("bleachmod.order.journal.report.line",
                    Component.translatable(OrderCards.typeKey(entry.getKey())), entry.getValue()));
            line++;
        }
        if (tab && line == 0) ctx.text("report0", Component.translatable("bleachmod.order.journal.report.none"));
        for (int i = 0; i < OrderType.values().length; i++) ctx.flag("report" + i + "_visible", tab && i < Math.max(1, line));
        int seals = OrderCards.seals(OrderCards.total(orders));
        for (int i = 0; i < OrderCards.SEAL_THRESHOLDS.length; i++) {
            ctx.flag("seal" + i + "_on", tab && i < seals);
            ctx.flag("seal" + i + "_off", tab && i >= seals);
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

    @Override
    protected void onAction(String action) {
        PlayerData d = data();
        if (action.startsWith("arc:")) {
            int index = groupFirst + Integer.parseInt(action.substring(4));
            if (index < groups.size() && !groups.get(index).id().equals(selectedGroup)) {
                selectedGroup = groups.get(index).id();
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
            } else if (index - cards.size() < entries().size()) {
                selected = entries().get(index - cards.size()).key();
                selectedOrder = null;
            }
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
            case "scroll_up" -> first--;
            case "scroll_down" -> first++;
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
            case "character" -> minecraft.setScreen(new CharacterScreen());
            default -> {
            }
        }
        clampScroll();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        // The wheel moves the left column when the cursor is over it, otherwise the timeline.
        var layout = GuiLayouts.get("journal");
        boolean overGroups = false;
        if (layout != null) {
            var placement = LayoutGeometry.place(layout, width, height);
            overGroups = mouseX < placement.toScreenX(210);
        }
        if (overGroups) groupFirst -= (int) Math.signum(delta);
        else first -= (int) Math.signum(delta);
        clampScroll();
        return true;
    }
}
