package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.GuiTextures;
import com.bleachmod.client.gui.layout.LayoutContext;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.client.gui.layout.LayoutRenderer;
import com.bleachmod.client.gui.layout.LayoutScreen;
import com.bleachmod.client.gui.mission.JournalArt;
import com.bleachmod.client.gui.mission.MissionPaper;
import com.bleachmod.client.input.ModKeybinds;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.c2s.ClaimQuestRewardC2S;
import com.bleachmod.common.network.c2s.OrderActionC2S;
import com.bleachmod.common.network.c2s.QuestActionC2S;
import com.bleachmod.common.network.c2s.UpdateSkillC2S;
import com.bleachmod.common.order.OrderProgression;
import com.bleachmod.common.quest.NpcTalk;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.QuestStatus;
import com.bleachmod.common.quest.QuestTimeline;
import com.bleachmod.common.quest.RukiaOpeningQuest;
import com.bleachmod.common.quest.StoryQuestService;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Talking with an NPC: the line in the box, the parchment of the subject standing above it on the left and up to three
 * numbered replies on the right. What there is to talk about comes from {@link NpcTalk}; the server answers every action
 * and the box goes on when its data arrives. The HUD and the hand step aside as in the {@link ConversationScreen}.
 */
public final class NpcTalkScreen extends LayoutScreen {
    private static final String LAYOUT = "npc_talk";
    /** Art pixels of the layout: the paper stands on the box, the replies hang from it. */
    private static final int PAPER_X = 8, PAPER_W = 344, PAPER_BASE = 412, PAPER_MIN = 200, PAPER_MAX = 408,
            PAPER_ROOM = 30, REPLY_X = 598, REPLY_W = 320, REPLY_BASE = 424;
    private static final int META = 0xFF6B5540, RED = 0xFF8B1A1A, GOLD = 0xFFF4D35E;
    /** Ticks without an answer from the server before the box gives up, and the least between two requests. */
    private static final int PATIENCE = 60, COOLDOWN = 6;
    private static final Pattern SPEAKER = Pattern.compile("^\\p{Lu}\\p{L}{1,15}: ");

    /** One numbered reply. {@code topic} is the subject it shows on the parchment when highlighted. */
    private record Reply(Component text, Component sub, Component right, boolean enabled, NpcTalk.Topic topic, Runnable run) {}

    /** What the box shows now: the open subject (null while choosing), its line and its replies. */
    private record View(NpcTalk.Topic open, List<NpcTalk.Topic> topics, Component speech, List<Reply> replies) {}

    private final String npcId;
    private final int entityId;
    private final TypedLine typed = new TypedLine();
    private View view;
    private String chosen;
    private String shown = "";
    private NpcTalk.Topic highlighted;
    private int selected, listPage, paperScroll, paperMax, sinceSent;
    private String sent;
    private boolean learning, learned;

    private NpcTalkScreen(String npcId, int entityId) {
        super(Component.translatable("entity.bleachmod.npc_" + npcId), LAYOUT);
        this.npcId = npcId;
        this.entityId = entityId;
    }

    /** Opens the talk with an NPC; a cannon sphere in tuning goes to its own screen. */
    public static void open(String npcId, int entityId) {
        NpcTalkScreen talk = new NpcTalkScreen(npcId, entityId);
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(talk.sphereRunning(mc) ? new NpcQuestScreen(npcId, entityId) : talk);
    }

    private PlayerData data() {
        return minecraft == null || minecraft.player == null ? null : PlayerCapability.get(minecraft.player).orElse(null);
    }

    private QuestNpcEntity npc() {
        return minecraft != null && minecraft.level != null && minecraft.level.getEntity(entityId) instanceof QuestNpcEntity npc
                ? npc : null;
    }

    private boolean sphereRunning(Minecraft mc) {
        if (mc.player == null || mc.level == null || !(mc.level.getEntity(entityId) instanceof QuestNpcEntity npc)) return false;
        PlayerData d = PlayerCapability.get(mc.player).orElse(null);
        return d != null && NpcTalk.sphereQuest(d, npc) != null;
    }

    @Override
    protected void init() {
        typed.atOnce = ClientVisualConfig.REDUCE_MOTION.get();
        typed.start();
        refresh(true);
    }

    // ---- what is on screen ----

    private View build() {
        PlayerData d = data();
        QuestNpcEntity npc = npc();
        if (d == null || npc == null) return new View(null, List.of(), Component.empty(), List.of());
        List<NpcTalk.Topic> topics = new ArrayList<>(NpcTalk.topics(d, npc,
                OrderProgression.count(minecraft.player.getInventory(), ModItems.MASK_FRAGMENT.get())));
        NpcTalk.Topic open = null;
        if (learned) {
            // The line said right after learning, even when another subject is waiting.
            open = NpcTalk.learnedShunpo(true);
            topics.removeIf(t -> t.kind() == NpcTalk.Kind.SHUNPO);
            topics.add(open);
        } else if (topics.size() == 1) open = topics.get(0);
        else for (var topic : topics) if (topic.id().equals(chosen)) open = topic;
        if (open == null) return new View(null, topics, NpcTalk.listSpeech(npcId, topics), list(d, topics));
        return new View(open, topics, open.speech(), answers(d, open, topics.size() > 1));
    }

    /** The action of the subject, the way back to the list and the way out. */
    private List<Reply> answers(PlayerData d, NpcTalk.Topic topic, boolean others) {
        List<Reply> replies = new ArrayList<>();
        var action = topic.action();
        if (action != null) {
            boolean shows = !action.enabled() || topic.kind() == NpcTalk.Kind.LURE;
            replies.add(new Reply(action.label(), shows ? action.detail() : null, action.enabled() ? action.cost() : null,
                    action.enabled(), topic, () -> send(topic)));
        }
        if (others) replies.add(new Reply(text("other"), null, null, true, topic, () -> {
            chosen = null;
            learned = false;
        }));
        boolean training = topic.kind() == NpcTalk.Kind.SHUNPO && topic.action() != null && NpcTalk.missingDodges(d) > 0
                && Reference.RACE_SHINIGAMI.equals(d.getCharacter().getRace());
        replies.add(new Reply(text(training ? "train" : topic.state() == NpcTalk.State.LEARNED ? "bye" : "not_now"),
                null, null, true, topic, this::onClose));
        return replies;
    }

    /** Up to three subjects at once; with more, two and a turn of the page. */
    private List<Reply> list(PlayerData d, List<NpcTalk.Topic> topics) {
        List<Reply> replies = new ArrayList<>();
        if (topics.isEmpty()) return replies;
        boolean paged = topics.size() > 3;
        int pages = paged ? (topics.size() + 1) / 2 : 1;
        listPage %= pages;
        int from = paged ? listPage * 2 : 0;
        for (var topic : topics.subList(from, Math.min(topics.size(), from + (paged ? 2 : 3))))
            replies.add(new Reply(subjectName(topic), subjectState(d, topic), null, true, topic, () -> chosen = topic.id()));
        if (paged) replies.add(new Reply(text("more"), text("page", topics.size() - 2, listPage + 1, pages), null, true,
                null, () -> listPage = (listPage + 1) % pages));
        else if (topics.size() == 2) replies.add(new Reply(text("not_now"), null, null, true, null, this::onClose));
        return replies;
    }

    private static Component subjectName(NpcTalk.Topic topic) {
        return switch (topic.kind()) {
            case SHUNPO -> text("shunpo.title");
            case LURE -> text("trade_lure");
            case MISSION -> Component.translatable(topic.quest().getTitle());
        };
    }

    private Component subjectState(PlayerData d, NpcTalk.Topic topic) {
        var action = topic.action();
        if (topic.kind() == NpcTalk.Kind.LURE) return action.detail();
        if (topic.kind() == NpcTalk.Kind.SHUNPO) {
            if (action == null) return text("shunpo.learned");
            return action.enabled() ? text("shunpo.ready").copy().append(" · ").append(action.cost()) : action.detail();
        }
        Component state = topic.state() == NpcTalk.State.LOCKED
                ? topic.notice() != null && StoryQuestService.pendingReason(topic.quest()) != null ? text("reason.pending")
                : journal("state.locked") : missionState(d, topic.quest());
        if ("yoruichi".equals(npcId)) return text("mission", state);
        int sp = NpcTalk.sp(topic.quest());
        return sp == 0 ? state : state.copy().append(" · ").append(Component.translatable("screen.bleachmod.character.sp",
                MenuTabs.number(sp)));
    }

    private static boolean readyToFinish(PlayerData d, Quest quest) {
        QuestProgress p = d.getPlayerQuestData().getProgress(quest.getQuestKey());
        return RukiaOpeningQuest.isStaged(quest) && !RukiaOpeningQuest.isChad(quest) && p != null
                && p.getStatus() == QuestStatus.ACCEPTED && RukiaOpeningQuest.stage(p) == 2;
    }

    private static Component missionState(PlayerData d, Quest quest) {
        if (readyToFinish(d, quest)) return text("ready_to_finish");
        return journal(d.getPlayerQuestData().isAccepted(quest.getQuestKey()) ? "state.accepted" : "state.available");
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bleachmod.npc_talk." + key, args);
    }

    private static Component journal(String key) {
        return Component.translatable("screen.bleachmod.journal." + key);
    }

    /** Takes the data of this moment; a new line starts writing and the highlight goes to the first reply that works. */
    private void refresh(boolean rewrap) {
        view = build();
        String line = SPEAKER.matcher(view.speech().getString()).replaceFirst("");
        boolean changed = !line.equals(shown);
        if (changed) {
            shown = line;
            typed.restart();
            paperScroll = 0;
        }
        if (changed || rewrap) typed.wrap(font, line, LAYOUT, true);
        if (changed || selected >= view.replies().size()) selectFirst();
        if (!view.replies().isEmpty() && view.replies().get(selected).topic() != null) highlighted = view.replies().get(selected).topic();
    }

    private void selectFirst() {
        selected = 0;
        for (int i = 0; i < view.replies().size(); i++) if (view.replies().get(i).enabled()) {
            selected = i;
            return;
        }
    }

    /** The replies wait for the whole line and for the server. */
    private List<Reply> replies() {
        return sent == null && typed.lastPage() && !typed.writing() ? view.replies() : List.of();
    }

    // ---- what the replies do ----

    private void send(NpcTalk.Topic topic) {
        var action = topic.action();
        String key = topic.quest() == null ? null : topic.quest().getQuestKey();
        switch (action.command()) {
            case ACCEPT -> NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.START, key, entityId));
            case BEGIN -> {
                NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.BEGIN, key, entityId));
                if (action.claims()) Curtain.claimWhenCompleted(key);
                if (action.closes()) {
                    onClose();
                    return;
                }
            }
            case LEARN -> {
                NetworkHandler.sendToServer(new UpdateSkillC2S("shunpo", UpdateSkillC2S.SkillAction.PURCHASE, entityId));
                learning = true;
            }
            case TRADE -> NetworkHandler.sendToServer(new OrderActionC2S(OrderActionC2S.Action.TRADE_LURE, null));
        }
        chosen = topic.id();
        sent = signature(topic);
        sinceSent = 0;
    }

    private static String signature(NpcTalk.Topic topic) {
        var action = topic.action();
        return topic.id() + topic.state() + topic.speech().getString() + (action == null ? ""
                : action.label().getString() + action.enabled() + (action.detail() == null ? "" : action.detail().getString()));
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return;
        QuestNpcEntity npc = npc();
        if (npc == null || minecraft.player.distanceToSqr(npc) > NpcTalk.REACH_SQR) {
            onClose();
            return;
        }
        if (sphereRunning(minecraft)) {
            minecraft.setScreen(new NpcQuestScreen(npcId, entityId));
            return;
        }
        PlayerData d = data();
        if (learning && d != null && d.getSkills().getLevel("shunpo") >= 1) {
            learning = false;
            learned = true;
        }
        if (sent != null && ++sinceSent >= COOLDOWN) {
            View next = build();
            boolean same = next.topics().stream().anyMatch(t -> signature(t).equals(sent));
            if (learned || !same) sent = null;
            else if (sinceSent > PATIENCE) {
                onClose();
                return;
            }
        }
        refresh(false);
    }

    private void pick(int reply) {
        List<Reply> replies = replies();
        if (reply < 0 || reply >= replies.size() || !replies.get(reply).enabled()) return;
        click();
        replies.get(reply).run().run();
        if (minecraft != null && minecraft.screen == this) refresh(false);
    }

    private void highlight(int reply) {
        selected = reply;
        var topic = view.replies().get(reply).topic();
        if (topic != null && topic != highlighted) {
            highlighted = topic;
            paperScroll = 0;
        }
    }

    /** Finishes the line, turns to the rest of it or, with nothing to answer, closes the box. */
    private void goOn() {
        if (sent != null) return;
        if (typed.writing()) typed.finish();
        else if (!typed.lastPage()) typed.turn();
        else if (view.replies().isEmpty()) onClose();
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    protected void onAction(String action) { goOn(); }

    // ---- drawing ----

    @Override
    protected LayoutContext context() {
        boolean quiet = sent == null && !typed.writing();
        return new LayoutContext()
                .text("name", title)
                .text("line", typed.visible())
                .text("next_label", Component.translatable(typed.lastPage() && view.replies().isEmpty()
                        ? "screen.bleachmod.conversation.close" : "screen.bleachmod.conversation.next"))
                .flag("can_go_on", quiet && (!typed.lastPage() || view.replies().isEmpty()))
                .painter("paper", (g, w, h) -> paintPaper(g))
                .painter("replies", (g, w, h) -> paintReplies(g));
    }

    private void paintPaper(GuiGraphics g) {
        PlayerData d = data();
        NpcTalk.Topic topic = view.open() != null ? view.open() : highlighted;
        if (d == null || topic == null || view.topics().isEmpty()) return;
        Sheet sheet = sheet(d, topic);
        MissionPaper paper = sheet.paper().bottom(PAPER_ROOM);
        int h = Math.max(PAPER_MIN, Math.min(PAPER_MAX, paper.naturalHeight(font, PAPER_W)));
        int y = PAPER_BASE - h;
        if (view.topics().size() > 1) {
            g.setColor(0.72F, 0.72F, 0.72F, 1F);
            JournalArt.slice(g, "ui/parchment_journal.png", PAPER_X + 13, y - 9, PAPER_W, h, 60, 60, 60, 60);
            g.setColor(1F, 1F, 1F, 1F);
        }
        MissionPaper.sheet(g, font, PAPER_X, y, PAPER_W, h, sheet.title(), sheet.mask(), 0.5F);
        var placement = LayoutGeometry.place(GuiLayouts.get(LAYOUT), width, height);
        paperMax = paper.body(g, font, PAPER_X, y, PAPER_W, h, "ui/section_header_small.png", "ui/icon_flame_small.png",
                0xFF5FD4FF, paperScroll, (cx, cy, cw, ch) -> g.enableScissor(
                        (int) Math.floor(placement.toScreenX(cx)), (int) Math.floor(placement.toScreenY(cy)),
                        (int) Math.ceil(placement.toScreenX(cx + cw)), (int) Math.ceil(placement.toScreenY(cy + ch))));
        paperScroll = Math.min(paperScroll, paperMax);
    }

    private record Sheet(Component title, MissionPaper paper, boolean mask) {}

    private Sheet sheet(PlayerData d, NpcTalk.Topic topic) {
        return switch (topic.kind()) {
            case MISSION -> mission(d, topic);
            case SHUNPO -> shunpo(d);
            case LURE -> lure();
        };
    }

    private Sheet mission(PlayerData d, NpcTalk.Topic topic) {
        Quest q = topic.quest();
        QuestProgress p = d.getPlayerQuestData().getProgress(q.getQuestKey());
        QuestStatus status = d.getPlayerQuestData().getStatus(q.getQuestKey());
        boolean accepted = d.getPlayerQuestData().isAccepted(q.getQuestKey());
        boolean ready = readyToFinish(d, q);
        // The opening is offered with both steps, which her line already tells.
        boolean offer = RukiaOpeningQuest.isOpening(q) && !accepted;
        MissionPaper paper = new MissionPaper();
        // Some reasons of the catalog already end in a period, and the sentence around them adds another.
        if (topic.notice() != null) paper.meta(Component.literal(topic.notice().getString().replaceFirst("\\.\\.$", ".")), true);
        else paper.meta(missionState(d, q).copy().append(" · ").append(Component.translatable(q.getLine().langKey())), false);

        boolean inBox = view.open() != null && !topic.ownLine();
        if (!inBox && !ready) paper.section(upper("what_happened"), List.of(offer ? MissionPaper.Item.note()
                : MissionPaper.Item.text(Component.literal(SPEAKER.matcher(Component.translatable(RukiaOpeningQuest.isOpening(q)
                ? "bleachmod.dialogue.rukia.offer" : q.getDescription()).getString()).replaceFirst("")))));
        List<MissionPaper.Item> todo = new ArrayList<>();
        for (int i = offer ? 1 : 0; i < q.getObjectives().size(); i++) {
            if (!offer && !StoryQuestService.visibleObjective(q, p, i)) continue;
            var row = MissionRows.objective(q, p, status, i, 0);
            todo.add(row.state() == 1 ? new MissionPaper.Item(row.kind(), row.text(), 1, META) : row);
        }
        if (!todo.isEmpty()) paper.section(upper("what_to_do"), todo);
        List<MissionPaper.Item> rewards = MissionRows.prizes(q, p);
        if (ready && RukiaOpeningQuest.isOpening(q))
            rewards.add(new MissionPaper.Item(MissionPaper.Kind.EMBLEM, Component.translatable("item.bleachmod.asauchi"), 0));
        if (rewards.isEmpty()) rewards.add(MissionRows.noPrize(q));
        paper.section(upper("reward"), rewards);
        return new Sheet(Component.translatable(q.getTitle()), paper, true);
    }

    private Sheet shunpo(PlayerData d) {
        Component key = ModKeybinds.DODGE.getTranslatedKeyMessage();
        MissionPaper paper = new MissionPaper();
        if (d.getSkills().getLevel("shunpo") >= 1) {
            paper.meta(text("shunpo.learned"), false).section(header("you_learn"), List.of(
                    MissionPaper.Item.text(text("shunpo.effect", key)),
                    MissionPaper.Item.text(text("shunpo.mastery",
                            String.format(Locale.ROOT, "%.1f", d.getCharacter().getMastery("hoho", "shunpo"))))));
            return new Sheet(text("shunpo.title"), paper, false);
        }
        int missing = NpcTalk.missingDodges(d);
        boolean shinigami = Reference.RACE_SHINIGAMI.equals(d.getCharacter().getRace());
        boolean sp = d.getResources().getTrainingPoints() >= com.bleachmod.common.ProgressionService.SHUNPO_COST;
        boolean rested = !d.getResources().isStaminaExhausted();
        MissionPaper.Item paws = new MissionPaper.Item(MissionPaper.Kind.PAWS, NpcTalk.missingDodgesText(missing),
                d.getStatus().getDodgePracticeCount());
        List<MissionPaper.Item> lacking = new ArrayList<>(), met = new ArrayList<>();
        if (missing > 0) {
            lacking.add(paws);
            lacking.add(MissionPaper.Item.text(text("shunpo.how", key)));
        } else met.add(paws);
        (shinigami ? met : lacking).add(requirement(text("shunpo.shinigami"), shinigami));
        (sp ? met : lacking).add(requirement(NpcTalk.spText(d), sp));
        if (!rested) lacking.add(requirement(text("no_stamina"), false));
        if (lacking.isEmpty()) {
            paper.meta(text("shunpo.ready"), false).section(header("requirements"), met)
                    .section(header("you_learn"), List.of(MissionPaper.Item.text(text("shunpo.effect", key))));
        } else {
            paper.meta(text(missing > 0 ? "shunpo.practice" : "shunpo.not_yet"), true).section(header("lacking"), lacking);
            if (!met.isEmpty()) paper.section(header("already"), met);
        }
        return new Sheet(text("shunpo.title"), paper, false);
    }

    private Sheet lure() {
        int have = OrderProgression.count(minecraft.player.getInventory(), ModItems.MASK_FRAGMENT.get());
        MissionPaper paper = new MissionPaper().meta(text("lure.trade"), false).section(header("requirements"), List.of(
                requirement(text("lure_cost", OrderProgression.LURE_FRAGMENT_COST, have), have >= OrderProgression.LURE_FRAGMENT_COST)));
        return new Sheet(Component.translatable("item.bleachmod.hollow_lure"), paper, true);
    }

    private static MissionPaper.Item requirement(Component text, boolean met) {
        return new MissionPaper.Item(MissionPaper.Kind.OBJECTIVE, text, met ? 1 : 2, met ? META : RED);
    }

    private static Component header(String key) {
        return Component.literal(text(key).getString().toUpperCase(Locale.ROOT));
    }

    private static Component upper(String key) {
        return Component.literal(journal(key).getString().toUpperCase(Locale.ROOT));
    }

    /** Where each reply is, in art pixels: {y, height}. */
    private List<int[]> rows(List<Reply> replies) {
        int total = -2;
        for (var reply : replies) total += height(reply) + 2;
        List<int[]> rows = new ArrayList<>();
        int y = REPLY_BASE - total;
        for (var reply : replies) {
            rows.add(new int[]{y, height(reply)});
            y += height(reply) + 2;
        }
        return rows;
    }

    private static int height(Reply reply) { return reply.sub() == null ? 34 : 56; }

    private void paintReplies(GuiGraphics g) {
        List<Reply> replies = replies();
        List<int[]> rows = rows(replies);
        for (int i = 0; i < replies.size(); i++) {
            Reply reply = replies.get(i);
            int y = rows.get(i)[0], h = rows.get(i)[1];
            // normal, hover, selected, completed, locked
            int cell = !reply.enabled() ? i == selected ? 1 : 4 : i == selected ? 2 : 0;
            LayoutRenderer.drawSliceCell(g, JournalArt.gui("journal/quest_row.png"), cell, 5, REPLY_X, y, REPLY_W, h, 14, 10, 30, 10);
            float ty = y + (reply.sub() != null ? 17 : h / 2F - 5.2F);
            int color = reply.enabled() ? 0xFFFFFFFF : 0xFFA7B0BD;
            int room = REPLY_W - 76;
            if (reply.right() != null) {
                float w = font.width(reply.right()) * JournalArt.BODY;
                JournalArt.text(g, font, reply.right(), REPLY_X + REPLY_W - 28 - w, ty, JournalArt.BODY, GOLD, true);
                room -= Math.round(w) + 14;
            }
            JournalArt.text(g, font, Component.literal((i + 1) + " ·"), REPLY_X + 20, ty, JournalArt.BODY, color, true);
            fitted(g, reply.text(), REPLY_X + 46, ty, room, color);
            if (reply.sub() != null)
                fitted(g, reply.sub(), REPLY_X + 46, ty + 14.5F, REPLY_W - 76, reply.enabled() ? 0xFFFFE066 : 0xFFFF9C9C);
            if (!reply.enabled()) {
                var lock = GuiTextures.get(JournalArt.gui("forms/lock.png"));
                g.blit(lock.location(), REPLY_X + REPLY_W - 42, y + h / 2 - 8, 14, 16, 0, 0, lock.width(), lock.height(),
                        lock.width(), lock.height());
            }
        }
    }

    /** One line, shrunk to fit its room. */
    private void fitted(GuiGraphics g, Component line, float x, float y, int room, int color) {
        float scale = Math.min(JournalArt.BODY, room / (float) Math.max(1, font.width(line)));
        JournalArt.text(g, font, line, x, y + (JournalArt.BODY - scale) * 3.5F, scale, color, true);
    }

    /** The place and the speaker are the picture: nothing darkens them. */
    @Override
    public void renderBackground(GuiGraphics graphics) {}

    // ---- input ----

    private int replyAt(double x, double y) {
        var layout = GuiLayouts.get(LAYOUT);
        if (layout == null) return -1;
        var placement = LayoutGeometry.place(layout, width, height);
        double ax = (x - placement.x()) / placement.scale(), ay = (y - placement.y()) / placement.scale();
        List<int[]> rows = rows(replies());
        for (int i = 0; i < rows.size(); i++)
            if (ax >= REPLY_X && ax < REPLY_X + REPLY_W && ay >= rows.get(i)[0] && ay < rows.get(i)[0] + rows.get(i)[1]) return i;
        return -1;
    }

    @Override
    public void mouseMoved(double x, double y) {
        int reply = replyAt(x, y);
        if (reply >= 0) highlight(reply);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        if (button != 0) return true;
        int reply = replyAt(x, y);
        if (reply >= 0) {
            highlight(reply);
            pick(reply);
        } else goOn();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        paperScroll = Math.max(0, Math.min(paperMax, paperScroll - (int) (delta * 26)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int replies = replies().size();
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + replies) {
            highlight(key - GLFW.GLFW_KEY_1);
            pick(key - GLFW.GLFW_KEY_1);
        } else if (replies > 0 && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W)) highlight((selected + replies - 1) % replies);
        else if (replies > 0 && (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S)) highlight((selected + 1) % replies);
        else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            if (replies > 0) pick(selected);
            else goOn();
        } else return super.keyPressed(key, scan, modifiers);
        return true;
    }

    // ---- the reward promised by the return dialogue ----

    @Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
    public static final class Curtain {
        /** Longer than the server's gap between two interface actions, counted after the completion arrives. */
        private static final int SETTLE = 10, GIVE_UP = 100;
        private static String claim;
        private static int waited, completed;

        private Curtain() {}

        static void claimWhenCompleted(String questKey) {
            claim = questKey;
            waited = completed = 0;
        }

        /** The box already says who is talking; the name over the head would run behind the parchment. */
        @SubscribeEvent
        public static void nameTag(RenderNameTagEvent event) {
            if (Minecraft.getInstance().screen instanceof NpcTalkScreen talk && event.getEntity().getId() == talk.entityId)
                event.setResult(Event.Result.DENY);
        }

        /** Outlives the box, so that closing it early does not leave the reward behind. */
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || claim == null) return;
            var player = Minecraft.getInstance().player;
            PlayerData d = player == null ? null : PlayerCapability.get(player).orElse(null);
            if (d == null || ++waited > GIVE_UP) {
                claim = null;
                return;
            }
            if (!d.getPlayerQuestData().isCompleted(claim) || ++completed < SETTLE) return;
            var quest = com.bleachmod.common.quest.QuestRegistry.getQuest(claim);
            if (quest != null && QuestTimeline.hasPendingReward(quest, d.getPlayerQuestData().getProgress(claim)))
                NetworkHandler.sendToServer(new ClaimQuestRewardC2S(claim, -1));
            claim = null;
        }
    }

    // ---- captures ----

    /** Finishes and turns the pages until the replies show. */
    void qaRead() {
        while (typed.writing() || !typed.lastPage()) {
            if (typed.writing()) typed.finish();
            else typed.turn();
        }
    }

    void qaPick(int reply) {
        qaRead();
        pick(reply);
    }

    /** Takes the subject's action when it can be taken; returns its label, else null. */
    public String qaAct() {
        if (view == null || sent != null) return null;
        qaRead();
        if (view.open() == null) {
            if (!view.replies().isEmpty()) pick(0);
            return null;
        }
        if (view.open().action() == null || !view.open().action().enabled()) return null;
        String label = view.open().action().label().getString();
        pick(0);
        return label;
    }
}
