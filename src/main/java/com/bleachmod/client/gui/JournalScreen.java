package com.bleachmod.client.gui;

import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.common.data.*;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.*;
import com.bleachmod.client.network.ClientKarakuraSites;
import net.minecraft.core.GlobalPos;
import com.bleachmod.common.quest.*;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/**
 * Mission line (M14-05A). Layout: gui_layouts/journal.json. Three columns: arcs / Zanpakuto chains / Orders on
 * the left, the timeline of the chosen group in the middle ({@link #ROWS} dots at a time) and the chosen mission
 * on the parchment (what happened, what to do, where, reward). The mission difficulty chooser takes the
 * parchment on the first opening and when the player presses "Trocar".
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

    public JournalScreen() {
        super(Component.translatable("screen.bleachmod.journal"), "journal");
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
        return d != null && (picking || !d.getPlayerQuestData().isDifficultyChosen());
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
        pickEntry();
    }

    /** Chooses the mission shown on the parchment: the one that is moving, else the first of the group. */
    private void pickEntry() {
        first = 0;
        selected = null;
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
            } else if (quest() == null) pickEntry();
        }
        clampScroll();
    }

    private void clampScroll() {
        first = Math.max(0, Math.min(first, Math.max(0, entries().size() - ROWS)));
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
        }

        // Center: timeline of the selected group.
        QuestTimeline.Group g = group();
        boolean hasGroup = g != null && !choosing;
        ctx.flag("tl_visible", hasGroup);
        boolean emptyGroup = hasGroup && g.isEmptyState();
        ctx.flag("tl_open", hasGroup && g.unlocked() && !emptyGroup);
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
            int index = first + i;
            boolean visible = hasGroup && index < list.size();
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
        int scrollable = Math.max(0, list.size() - ROWS);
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
        boolean begin = valid && q.isStory() && p != null && p.getStatus() == QuestStatus.ACCEPTED && !p.isEncounterStarted()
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
        boolean portuguese = minecraft != null && minecraft.getLanguageManager().getSelected().toLowerCase(Locale.ROOT).startsWith("pt");
        ctx.flag("stamp_pt", stampSuccess && portuguese);
        ctx.flag("stamp_en", stampSuccess && !portuguese);
        return ctx;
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
            int index = first + Integer.parseInt(action.substring(4));
            if (index < entries().size()) selected = entries().get(index).key();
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
            case "character" -> minecraft.setScreen(new StatusScreen());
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
