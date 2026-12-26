package com.bleachmod.client.gui;

import com.bleachmod.Reference;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quest.Quest;
import com.bleachmod.common.quest.QuestNpcLocations;
import com.bleachmod.common.quest.QuestProgress;
import com.bleachmod.common.quest.RukiaHouseEncounter;
import com.bleachmod.common.quest.QuestRegistry;
import com.bleachmod.common.world.KarakuraSites;
import com.bleachmod.common.world.StoryLocations;
import com.bleachmod.common.world.StorySite;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.server.world.BleachDimensions;
import com.bleachmod.server.world.DangaiPassageService;
import com.bleachmod.server.world.HistoryWorld;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Opt-in real-client playthrough of the whole Substituto arc (missions 1 to 10) in a fresh normal world. It only drives
 * what a player has: right-click on NPCs, the NPC screen buttons, the journal actions and melee. Server-side shortcuts
 * (teleporting next to NPCs, lowering a boss's Health, an invulnerable player, the Dangai checkpoints) are listed in the
 * report as ATALHO; anything that had to be forced is listed as INTERVENCAO. Development only, never in production.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class ArcQaBootstrap {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String PREFIX = "Arc-QA-";
    private static final String ARC = "shinigami_substitute:";

    private static boolean created;
    private static int ticks;
    private static File gameDir;
    private static File arcDir;
    private static File reportFile;
    private static int shotNo;
    private static volatile String pendingShot;
    private static volatile boolean done;
    private static volatile boolean housePresent;

    // ---- step engine ----

    private interface Micro { boolean run(Minecraft mc); }

    private record Step(String group, String desc, int timeout, boolean soft, Micro micro) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<String> GROUPS = new ArrayList<>();
    private static int index;
    private static int st; // ticks spent in the current step
    private static String currentGroup;
    private static boolean planned;
    private static boolean failed;

    private ArcQaBootstrap() {}

    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production
                && Boolean.getBoolean("bleachmod.arcQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize()
                .toString().replace('\\', '/').endsWith("/run/arc-qa");
    }

    // ---- report ----

    private static void report(String line) {
        LOG.info("ArcQa {}", line);
        if (reportFile == null) return;
        try {
            Files.writeString(reportFile.toPath(), line + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) { /* the log line is enough */ }
    }

    private static void atalho(String text) { report("ATALHO: " + text); }

    private static void intervention(String text) { report("INTERVENCAO: " + text); }

    // ---- server / data helpers ----

    private static ServerPlayer sp(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        return server == null || mc.player == null ? null : server.getPlayerList().getPlayer(mc.player.getUUID());
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> task) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (player != null) {
                try { task.accept(player); } catch (RuntimeException error) { LOG.warn("ArcQa server task failed", error); }
            }
        });
    }

    private static PlayerData data(Minecraft mc) {
        return mc.player == null ? null : PlayerCapability.get(mc.player).orElse(null);
    }

    private static String key(int n) { return ARC + n; }

    private static QuestProgress progress(Minecraft mc, int n) {
        var d = data(mc);
        return d == null ? null : d.getPlayerQuestData().getProgress(key(n));
    }

    private static boolean accepted(Minecraft mc, int n) {
        var d = data(mc);
        return d != null && d.getPlayerQuestData().isAccepted(key(n));
    }

    private static boolean completed(Minecraft mc, int n) {
        var d = data(mc);
        return d != null && d.getPlayerQuestData().isCompleted(key(n));
    }

    private static int objective(Minecraft mc, int n, int i) {
        var p = progress(mc, n);
        return p == null ? 0 : p.getObjectiveProgress(i);
    }

    private static boolean encounter(Minecraft mc, int n) {
        var p = progress(mc, n);
        return p != null && p.isEncounterStarted();
    }

    private static boolean claimed(Minecraft mc, int n) {
        Quest quest = QuestRegistry.getQuest(key(n));
        var p = progress(mc, n);
        if (quest == null || p == null || !completed(mc, n)) return false;
        for (int i = 0; i < quest.getRewards().size(); i++) if (!p.isRewardClaimed(i)) return false;
        return n != 1 || p.isStarterAsauchiGranted();
    }

    private static QuestNpcEntity npc(Minecraft mc, String id, String context, double max) {
        QuestNpcEntity best = null;
        if (mc.level == null || mc.player == null) return null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof QuestNpcEntity n && n.isAlive() && n.getNpcId().equals(id)
                    && (context == null || n.getQuestContext().equals(context)) && n.distanceTo(mc.player) <= max
                    && (best == null || n.distanceTo(mc.player) < best.distanceTo(mc.player))) best = n;
        }
        return best;
    }

    private static void look(Minecraft mc, Vec3 target) {
        Vec3 eye = mc.player.getEyePosition();
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        mc.player.setYRot((float) (Mth.atan2(dz, dx) * 57.29577951308232) - 90F);
        mc.player.setXRot((float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 57.29577951308232));
        mc.player.yRotO = mc.player.getYRot();
        mc.player.xRotO = mc.player.getXRot();
        mc.player.setYHeadRot(mc.player.getYRot());
    }

    /** Standing spot (sturdy floor, free body) around {@code around}, rings {@code minR..maxR}; null if none. */
    private static Vec3 spot(ServerLevel level, Vec3 around, int minR, int maxR, int up, int down) {
        level.getChunk(BlockPos.containing(around));
        for (int r = minR; r <= maxR; r++) {
            for (int angle = 0; angle < 360; angle += 30) {
                double x = Math.floor(around.x + Math.cos(Math.toRadians(angle)) * r) + .5;
                double z = Math.floor(around.z + Math.sin(Math.toRadians(angle)) * r) + .5;
                level.getChunk(BlockPos.containing(x, around.y, z));
                for (int dy = up; dy >= -down; dy--) {
                    BlockPos pos = BlockPos.containing(x, around.y + dy, z);
                    if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) continue;
                    AABB box = new AABB(x - .3, pos.getY(), z - .3, x + .3, pos.getY() + 1.8, z + .3);
                    if (level.noCollision(box) && !level.containsAnyLiquid(box)) return new Vec3(x, pos.getY(), z);
                }
            }
        }
        // Open terrain: read the ground from the heightmap.
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(around));
        return level.getBlockState(top.below()).isAir() ? null : new Vec3(top.getX() + .5, top.getY(), top.getZ() + .5);
    }

    /** Stands {@code distance} blocks south of the house's front edge on the approach axis; looks at the house or down the street. */
    private static void houseView(ServerPlayer p, int distance, int lookAhead) {
        var site = KarakuraSites.get(p.server).site(StorySite.ICHIGO_HOUSE).orElse(null);
        if (site == null) return;
        ServerLevel level = p.server.overworld();
        BlockPos o = site.origin();
        int x = RukiaHouseEncounter.RUKIA_OFFSET.getX();
        Vec3 at = spot(level, Vec3.atBottomCenterOf(o.offset(x, 0, 63 + distance)), 0, 2, 6, 6);
        if (at == null) return;
        Vec3 target = distance > 10 ? Vec3.atCenterOf(o.offset(x - 14, 10, 40))
                : Vec3.atBottomCenterOf(o.offset(x, 1, 63 + lookAhead)).add(0, 1.2, 0);
        teleportFacing(p, level, at.add(0, distance > 10 ? 2 : 0, 0), target);
    }

    private static void teleportFacing(ServerPlayer p, ServerLevel level, Vec3 at, Vec3 target) {
        double dx = target.x - at.x, dy = target.y - (at.y + 1.62), dz = target.z - at.z;
        float yaw = (float) (Mth.atan2(dz, dx) * 57.29577951308232) - 90F;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 57.29577951308232);
        p.teleportTo(level, at.x, at.y, at.z, yaw, pitch);
    }

    // ---- plan builders ----

    private static void add(String group, String desc, int timeout, boolean soft, Micro micro) {
        if (!GROUPS.contains(group)) GROUPS.add(group);
        STEPS.add(new Step(group, desc, timeout, soft, micro));
    }

    private static void add(String group, String desc, Micro micro) { add(group, desc, 1800, false, micro); }

    private static void act(String group, String desc, Consumer<Minecraft> action) {
        add(group, desc, 200, false, mc -> { action.accept(mc); return true; });
    }

    private static void delay(String group, int ticks) {
        add(group, "delay " + ticks, ticks + 50, false, mc -> st >= ticks);
    }

    private static void until(String group, String desc, int timeout, BooleanSupplier cond) {
        add(group, desc, timeout, false, mc -> cond.getAsBoolean());
    }

    /** Captures {@code NN-name.png}, three ticks after the step starts so the screen settles. */
    private static void shot(String group, String name) { shot(group, name, false); }

    private static void shot(String group, String name, boolean hideGui) {
        final String[] taken = {null};
        add(group, "shot " + name, 400, false, mc -> {
            if (st == 3) {
                mc.options.hideGui = hideGui;
                taken[0] = String.format("%02d-%s", ++shotNo, name);
                pendingShot = taken[0];
                report("SHOT " + taken[0] + ".png");
            }
            if (taken[0] != null && pendingShot == null) { mc.options.hideGui = false; return true; }
            return false;
        });
    }

    private static void closeScreen(String group) {
        act(group, "close screen", mc -> mc.setScreen(null));
    }

    /** Server teleports the player next to the NPC (or to its expected site, so the NPC provisioning can run). */
    private static void approach(String group, String npcId, String context) {
        add(group, "approach " + npcId + "/" + context, 1800, false, mc -> {
            if (mc.screen != null && !(mc.screen instanceof NpcTalkScreen)) mc.setScreen(null);
            QuestNpcEntity near = npc(mc, npcId, context, 4.6);
            if (near != null) { look(mc, near.getEyePosition()); return true; }
            if (st % 60 != 1) return false;
            server(mc, p -> approachServer(p, npcId, context));
            return false;
        });
    }

    private static void approachServer(ServerPlayer p, String npcId, String context) {
        var server = p.server;
        ServerLevel level = null;
        Vec3 center = null;
        Entity entity = null;
        var wp = QuestNpcLocations.get(server).resolveContext(npcId, context, Level.OVERWORLD.location(), null, p.getX(), p.getY(), p.getZ());
        if (wp != null) {
            level = server.overworld();
            entity = level.getEntity(wp.entityId());
            center = entity != null ? entity.position() : Vec3.atBottomCenterOf(wp.pos());
        } else {
            var located = StoryLocations.locate(context, KarakuraSites.get(server));
            if (located.isPresent()) {
                level = server.getLevel(located.get().dimension());
                center = Vec3.atBottomCenterOf(located.get().pos());
            }
        }
        if (level == null) { LOG.info("ArcQa approach {}/{}: no known location yet", npcId, context); return; }
        Vec3 at = spot(level, center, 2, 4, 3, 4);
        if (at == null) { LOG.info("ArcQa approach {}/{}: no standing spot near {}", npcId, context, center); return; }
        teleportFacing(p, level, at, center.add(0, 1.2, 0));
        LOG.info("ArcQa approach {}/{} -> {} (npc {})", npcId, context, at, entity != null ? "loaded" : "not loaded yet");
    }

    /** Turns the camera to the NPC (client side) once it is within range, so the next screenshot frames it. */
    private static void faceNpc(String group, String npcId, String context) {
        add(group, "face " + npcId + "/" + context, 900, false, mc -> {
            QuestNpcEntity n = npc(mc, npcId, context, 12);
            if (n == null) {
                if (st % 60 == 1) server(mc, p -> approachServer(p, npcId, context));
                return false;
            }
            look(mc, n.getEyePosition());
            return st >= 10;
        });
    }

    /** Right-click the NPC until its quest screen opens. */
    private static void talk(String group, String npcId, String context) {
        add(group, "talk " + npcId + "/" + context, 900, false, mc -> {
            if (mc.screen instanceof NpcTalkScreen || mc.screen instanceof NpcQuestScreen) return true;
            if (mc.screen != null) { mc.setScreen(null); return false; }
            if (st % 15 != 1) return false;
            QuestNpcEntity n = npc(mc, npcId, context, 5.5);
            if (n == null) return false;
            look(mc, n.getEyePosition());
            mc.gameMode.interact(mc.player, n, InteractionHand.MAIN_HAND);
            return false;
        });
    }

    private static List<Button> buttons(Minecraft mc) {
        List<Button> result = new ArrayList<>();
        if (mc.screen == null) return result;
        for (var child : mc.screen.children()) if (child instanceof Button b && b.visible) result.add(b);
        return result;
    }

    /** Presses the main button of the NPC screen (bottom row, leftmost), waiting until it is active. */
    private static void pressMain(String group, String desc) {
        add(group, "press " + desc, 900, false, mc -> {
            if (mc.screen instanceof NpcTalkScreen talk) {
                String label = talk.qaAct();
                if (label == null) return false;
                report("PRESS \"" + label + "\" (" + desc + ")");
                return true;
            }
            if (!(mc.screen instanceof NpcQuestScreen)) return false;
            var all = buttons(mc);
            if (all.isEmpty()) return false;
            int maxY = all.stream().mapToInt(Button::getY).max().orElse(0);
            Button main = all.stream().filter(b -> b.getY() == maxY).min(java.util.Comparator.comparingInt(Button::getX)).orElse(null);
            if (main == null || !main.active) return false;
            report("PRESS \"" + main.getMessage().getString() + "\" (" + desc + ")");
            main.onPress();
            return true;
        });
    }

    private static void openJournal(String group) {
        add(group, "open journal", 200, false, mc -> {
            if (!(mc.screen instanceof JournalScreen)) { if (st == 1) mc.setScreen(new JournalScreen()); return false; }
            return st >= 12;
        });
    }

    private static void journalSelect(String group, int n) {
        add(group, "journal select " + n, 100, false, mc -> {
            if (!(mc.screen instanceof JournalScreen screen)) return false;
            try {
                var f = JournalScreen.class.getDeclaredField("selected");
                f.setAccessible(true);
                f.set(screen, key(n));
            } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
            return st >= 4;
        });
    }

    private static void journalAction(String group, String action) {
        add(group, "journal " + action, 100, false, mc -> {
            if (!(mc.screen instanceof JournalScreen screen)) return false;
            if (st == 1) { report("JOURNAL " + action); screen.onAction(action); }
            if (st == 20) { String notice = journalNotice(); if (notice != null) report("NOTICE: " + notice); }
            return st >= 22;
        });
    }

    /** Claims through the journal until every reward is delivered. */
    private static void claim(String group, int n) {
        openJournal(group);
        journalSelect(group, n);
        shot(group, "q" + n + "-diario-recompensa-pendente");
        add(group, "claim " + n, 600, false, mc -> {
            if (!(mc.screen instanceof JournalScreen screen)) { mc.setScreen(new JournalScreen()); return false; }
            if (claimed(mc, n)) return true;
            if (st % 40 == 1) screen.onAction("claim");
            return false;
        });
        shot(group, "q" + n + "-diario-recompensa-recebida");
        closeScreen(group);
    }

    private static String journalNotice() {
        try {
            var f = JournalScreen.class.getDeclaredField("noticeText");
            f.setAccessible(true);
            var text = (net.minecraft.network.chat.Component) f.get(null);
            return text == null ? null : text.getString();
        } catch (ReflectiveOperationException error) { return null; }
    }

    // ---- combat ----

    private static final AtomicReference<List<Integer>> ACTORS = new AtomicReference<>(List.of());

    /**
     * Fights the quest's actors: lowers their Health on the server (ATALHO), stands next to the first one and attacks
     * through the client's attack packet. After a few failed rounds, one server-side player-attack hit finishes it.
     */
    private static void kill(String group, int n, int objectiveIndex, int required) {
        final int[] rounds = {0};
        add(group, "kill m" + n, 2400, false, mc -> {
            if (objective(mc, n, objectiveIndex) >= required) return true;
            if (st % 10 == 1) {
                final boolean force = rounds[0] >= 12;
                rounds[0]++;
                server(mc, p -> killServer(p, key(n), force));
            }
            if (st % 10 == 5) {
                for (int id : ACTORS.get()) {
                    Entity e = mc.level.getEntity(id);
                    if (e != null && e.isAlive() && e.distanceTo(mc.player) <= 5.5) {
                        look(mc, e.getBoundingBox().getCenter());
                        mc.gameMode.attack(mc.player, e);
                        mc.player.swing(InteractionHand.MAIN_HAND);
                        break;
                    }
                }
            }
            return false;
        });
    }

    /** Puts the camera in front of the quest's actors (server teleport) so the combat screenshot shows them. */
    private static void frame(String group, int n, int distance) {
        add(group, "frame m" + n, 400, false, mc -> {
            if (st % 10 == 1) server(mc, p -> {
                var alive = new ArrayList<Mob>();
                for (Entity e : p.serverLevel().getAllEntities()) {
                    var tag = e.getPersistentData();
                    if (e instanceof Mob m && m.isAlive() && key(n).equals(tag.getString(Reference.TAG_QUEST_KEY))
                            && tag.hasUUID(Reference.TAG_QUEST_OWNER) && p.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) alive.add(m);
                }
                ACTORS.set(alive.stream().map(Entity::getId).toList());
                if (alive.isEmpty()) return;
                Mob target = alive.stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElseThrow();
                Vec3 at = spot(p.serverLevel(), target.position(), distance, distance + 3, 4, 4);
                if (at != null) teleportFacing(p, p.serverLevel(), at, target.getBoundingBox().getCenter());
            });
            for (int id : ACTORS.get()) {
                Entity e = mc.level.getEntity(id);
                if (e != null && e.isAlive()) { look(mc, e.getBoundingBox().getCenter()); break; }
            }
            return st >= 50 && !ACTORS.get().isEmpty();
        });
    }

    private static void killServer(ServerPlayer p, String questKey, boolean force) {
        List<Mob> alive = new ArrayList<>();
        for (Entity e : p.serverLevel().getAllEntities()) {
            var tag = e.getPersistentData();
            if (e instanceof Mob m && m.isAlive() && questKey.equals(tag.getString(Reference.TAG_QUEST_KEY))
                    && tag.hasUUID(Reference.TAG_QUEST_OWNER) && p.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) alive.add(m);
        }
        ACTORS.set(alive.stream().map(Entity::getId).toList());
        if (alive.isEmpty()) return;
        Mob target = alive.stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElseThrow();
        for (Mob m : alive) if (m.getHealth() > 1F) m.setHealth(1F);
        if (p.distanceToSqr(target) > 16) {
            Vec3 at = spot(p.serverLevel(), target.position(), 2, 3, 3, 3);
            if (at != null) teleportFacing(p, p.serverLevel(), at, target.getBoundingBox().getCenter());
        }
        if (force) {
            LOG.info("ArcQa kill {}: client attacks did not land, forcing one server-side player attack", questKey);
            target.hurt(p.damageSources().playerAttack(p), 1000F);
        }
    }

    // ---- plan ----

    private static boolean historyWorld() {
        return "history".equals(System.getProperty("bleachmod.arcQaWorld", "normal"));
    }

    private static void plan() {
        planned = true;
        if (historyWorld()) { planHistory(); return; }
        String g = "SETUP";
        if (!Boolean.getBoolean("bleachmod.arcQaNoHouse")) {
            // The generated house on its prepared ground, then the leveled street in front of it.
            act(g, "to the street in front of the house", mc -> server(mc, p -> houseView(p, 14, 40)));
            closeScreen(g);
            delay(g, 240);
            closeScreen(g);
            delay(g, 20);
            shot(g, "casa-fachada", true);
            act(g, "to the front door, facing the street", mc -> server(mc, p -> houseView(p, 2, 40)));
            closeScreen(g);
            delay(g, 240);
            closeScreen(g);
            delay(g, 20);
            shot(g, "casa-rua-da-frente", true);
        }
        add(g, "house, shop and underground field generated for this seed", 100, Boolean.getBoolean("bleachmod.arcQaNoHouse"), mc -> housePresent);
        act(g, "difficulty chooser", mc -> mc.setScreen(new JournalScreen()));
        add(g, "choose difficulty", 400, false, mc -> {
            var d = data(mc);
            if (d != null && d.getPlayerQuestData().isDifficultyChosen()) return true;
            if (mc.screen instanceof JournalScreen screen && st % 30 == 20) screen.onAction("diff:1");
            return false;
        });
        shot(g, "diario-primeira-abertura");
        closeScreen(g);

        // 1. Rukia in the house.
        g = "M1 MAIN-SUB-01";
        // The opening has no giver: the journal accepts it, Rukia then starts the fight.
        openJournal(g);
        journalSelect(g, 1);
        shot(g, "m1-diario-missao-oferecida");
        journalAction(g, "start");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 1));
        closeScreen(g);
        approach(g, "rukia", "karakura_inicio");
        talk(g, "rukia", "karakura_inicio");
        shot(g, "m1-dialogo-rukia");
        pressMain(g, "lutar");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 1) && objective(Minecraft.getInstance(), 1, 0) >= 1);
        closeScreen(g);
        delay(g, 60);
        frame(g, 1, 8);
        shot(g, "m1-combate-hollow-boss");
        kill(g, 1, 1, 1);
        delay(g, 20);
        approach(g, "rukia", "karakura_inicio");
        talk(g, "rukia", "karakura_inicio");
        pressMain(g, "receber");
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 1));
        closeScreen(g);
        claim(g, 1);

        // 2. Orihime.
        g = "M2 MAIN-SUB-02";
        approach(g, "rukia", "karakura_orihime");
        talk(g, "rukia", "karakura_orihime");
        shot(g, "m2-dialogo-rukia-orihime");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 2));
        delay(g, 12);
        pressMain(g, "lutar");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 2) && objective(Minecraft.getInstance(), 2, 0) >= 1);
        closeScreen(g);
        delay(g, 60);
        frame(g, 2, 8);
        shot(g, "m2-combate-irmao-orihime");
        kill(g, 2, 1, 1);
        delay(g, 20);
        approach(g, "rukia", "karakura_orihime");
        talk(g, "rukia", "karakura_orihime");
        pressMain(g, "receber");
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 2));
        closeScreen(g);
        claim(g, 2);

        // 3. Sado and the Shrieker.
        g = "M3 MAIN-SUB-03";
        approach(g, "sado_yasutora", "karakura_periquito");
        talk(g, "sado_yasutora", "karakura_periquito");
        shot(g, "m3-dialogo-sado");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 3));
        delay(g, 12);
        pressMain(g, "lutar");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 3) && objective(Minecraft.getInstance(), 3, 0) >= 1);
        closeScreen(g);
        delay(g, 60);
        frame(g, 3, 8);
        shot(g, "m3-combate-shrieker");
        kill(g, 3, 1, 1);
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 3));
        claim(g, 3);

        // 4. Urahara's shop and Kon (panel start).
        g = "M4 MAIN-SUB-04";
        approach(g, "urahara", "karakura_loja");
        faceNpc(g, "urahara", "karakura_loja");
        shot(g, "m4-loja-urahara-dialogo-prox");
        talk(g, "urahara", "karakura_loja");
        shot(g, "m4-dialogo-urahara");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 4));
        closeScreen(g);
        openJournal(g);
        shot(g, "m4-diario-onde-escola");
        add(g, "approach kon", 1800, false, mc -> {
            if (mc.screen != null) mc.setScreen(null);
            QuestNpcEntity near = npc(mc, "kon", "karakura_escola", 40);
            if (near != null) return true;
            if (st % 60 == 1) server(mc, p -> approachServer(p, "kon", "karakura_escola"));
            return false;
        });
        openJournal(g);
        journalSelect(g, 4);
        journalAction(g, "start");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 4));
        closeScreen(g);
        delay(g, 60);
        frame(g, 4, 8);
        shot(g, "m4-combate-hollow");
        kill(g, 4, 1, 1);
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 4));
        claim(g, 4);

        // 5. Cemetery, Rukia and the Grand Fisher (NPC start).
        g = "M5 MAIN-SUB-05";
        openJournal(g);
        journalSelect(g, 5);
        shot(g, "m5-diario-oferecida-fale-com");
        closeScreen(g);
        approach(g, "rukia", "karakura_cemiterio");
        add(g, "cemetery wide view", 300, true, mc -> {
            if (st == 1) server(mc, ArcQaBootstrap::cemeteryView);
            return st >= 80;
        });
        shot(g, "m5-cemiterio-tumulo-vista-ampla", true);
        approach(g, "rukia", "karakura_cemiterio");
        faceNpc(g, "rukia", "karakura_cemiterio");
        shot(g, "m5-cemiterio-tumulo-rukia");
        talk(g, "rukia", "karakura_cemiterio");
        shot(g, "m5-dialogo-rukia-cemiterio");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 5));
        delay(g, 12);
        pressMain(g, "iniciar");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 5) && objective(Minecraft.getInstance(), 5, 0) >= 1);
        closeScreen(g);
        delay(g, 80);
        frame(g, 5, 12);
        shot(g, "m5-combate-grand-fisher");
        kill(g, 5, 1, 1);
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 5));
        claim(g, 5);

        // 6. Uryu (06A, three hollows) and the Menos (06B, panel).
        g = "M6 MAIN-SUB-06A";
        approach(g, "uryuu", "karakura_isca");
        talk(g, "uryuu", "karakura_isca");
        shot(g, "m6a-dialogo-uryu-isca");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 6));
        delay(g, 12);
        pressMain(g, "iniciar");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 6) && objective(Minecraft.getInstance(), 6, 0) >= 1);
        closeScreen(g);
        delay(g, 60);
        frame(g, 6, 9);
        shot(g, "m6a-combate-tres-hollows");
        kill(g, 6, 1, 3);
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 6));
        claim(g, 6);

        g = "M7 MAIN-SUB-06B";
        openJournal(g);
        journalSelect(g, 7);
        shot(g, "m6b-diario-menos-oferecida");
        journalAction(g, "start");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 7));
        closeScreen(g);
        add(g, "approach uryu menos", 1800, false, mc -> {
            QuestNpcEntity near = npc(mc, "uryuu", "karakura_menos", 40);
            if (near != null) return true;
            if (st % 60 == 1) server(mc, p -> approachServer(p, "uryuu", "karakura_menos"));
            return false;
        });
        faceNpc(g, "uryuu", "karakura_menos");
        shot(g, "m6b-uryu-menos-campo");
        openJournal(g);
        journalSelect(g, 7);
        journalAction(g, "start");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 7));
        closeScreen(g);
        delay(g, 100);
        frame(g, 7, 22);
        shot(g, "m6b-combate-menos");
        kill(g, 7, 1, 1);
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 7));
        claim(g, 7);

        // 7. Kon in the street and Renji (panel).
        g = "M8 MAIN-SUB-07";
        openJournal(g);
        journalSelect(g, 8);
        shot(g, "m7-diario-onde-kon");
        journalAction(g, "start");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 8));
        closeScreen(g);
        add(g, "approach kon street", 1800, false, mc -> {
            QuestNpcEntity near = npc(mc, "kon", "karakura_prisao", 40);
            if (near != null) return true;
            if (st % 60 == 1) server(mc, p -> approachServer(p, "kon", "karakura_prisao"));
            return false;
        });
        faceNpc(g, "kon", "karakura_prisao");
        shot(g, "m7-kon-rua-da-casa");
        openJournal(g);
        journalSelect(g, 8);
        journalAction(g, "start");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 8));
        closeScreen(g);
        delay(g, 100);
        frame(g, 8, 10);
        shot(g, "m7-combate-renji-rua");
        kill(g, 8, 1, 1);
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 8));
        claim(g, 8);

        // 9. PREP-01 in Urahara's field (pursuit, then duel).
        g = "M9 MAIN-SUB-PREP-01";
        openJournal(g);
        journalSelect(g, 9);
        shot(g, "prep01-diario-fale-com-urahara");
        closeScreen(g);
        approach(g, "urahara", "karakura_campo");
        faceNpc(g, "urahara", "karakura_campo");
        shot(g, "prep01-subsolo-urahara-ururu");
        talk(g, "urahara", "karakura_campo");
        shot(g, "prep01-dialogo-urahara-subsolo");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 9));
        delay(g, 12);
        pressMain(g, "iniciar perseguicao");
        until(g, "encounter", 300, () -> encounter(Minecraft.getInstance(), 9));
        closeScreen(g);
        delay(g, 200);
        shot(g, "prep01-treino-perseguicao-em-andamento");
        add(g, "pursuit ends", 2800, false, mc -> objective(mc, 9, 0) >= 1);
        approach(g, "urahara", "karakura_campo");
        talk(g, "urahara", "karakura_campo");
        pressMain(g, "duelo");
        until(g, "duel encounter", 300, () -> encounter(Minecraft.getInstance(), 9));
        closeScreen(g);
        delay(g, 60);
        shot(g, "prep01-duelo-urahara");
        add(g, "duel hit", 1800, false, mc -> {
            if (objective(mc, 9, 1) >= 1 || completed(mc, 9)) return true;
            if (st % 20 == 1) server(mc, ArcQaBootstrap::duelServer);
            if (st % 20 == 6) for (int id : ACTORS.get()) {
                Entity e = mc.level.getEntity(id);
                if (e != null && e.isAlive() && e.distanceTo(mc.player) <= 5.5) {
                    look(mc, e.getBoundingBox().getCenter());
                    mc.gameMode.attack(mc.player, e);
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }
            }
            return false;
        });
        until(g, "completed", 300, () -> completed(Minecraft.getInstance(), 9));
        claim(g, 9);

        // 10. Senkaimon, Dangai, arrival.
        g = "M10 MAIN-SUB-08";
        openJournal(g);
        journalSelect(g, 10);
        shot(g, "m8-diario-onde-senkaimon");
        closeScreen(g);
        approach(g, "urahara", "karakura_passagem");
        add(g, "view senkaimon", 300, false, mc -> {
            if (st == 1) server(mc, ArcQaBootstrap::senkaimonView);
            return st >= 60;
        });
        shot(g, "m8-senkaimon-aberto", true);
        approach(g, "urahara", "karakura_passagem");
        talk(g, "urahara", "karakura_passagem");
        shot(g, "m8-dialogo-urahara-passagem");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 10));
        delay(g, 12);
        pressMain(g, "atravessar");
        add(g, "enter dangai", 600, false, mc -> mc.level != null && mc.level.dimension().location().equals(BleachDimensions.DANGAI.location()));
        closeScreen(g);
        delay(g, 40);
        shot(g, "m8-dangai-entrada", false);
        add(g, "dangai checkpoints", 1500, false, mc -> {
            if (completed(mc, 10)) return true;
            if (st % 40 == 1) server(mc, ArcQaBootstrap::dangaiWalk);
            return false;
        });
        until(g, "completed", 600, () -> completed(Minecraft.getInstance(), 10));
        delay(g, 40);
        shot(g, "m8-chegada-portao-do-rukongai", false);
        act(g, "turn around on the platform", mc -> { mc.player.setYRot(mc.player.getYRot() + 180F); mc.player.setXRot(8F); });
        delay(g, 10);
        shot(g, "m8-plataforma-portao-do-rukongai-vista", true);
        claim(g, 10);
        openJournal(g);
        journalAction(g, "arc:0");
        shot(g, "saga-conclusao-diario");
        closeScreen(g);

        // Aerial and exterior views at the end (every site exists by now).
        g = "VISTAS";
        add(g, "sites back to overworld", 600, true, mc -> {
            if (st == 1) server(mc, ArcQaBootstrap::backToHouse);
            return st >= 40;
        });
        add(g, "shop exterior", 600, true, mc -> {
            if (st == 1) server(mc, p -> shopView(p, 0));
            return st >= 160;
        });
        shot(g, "loja-por-fora", true);
        add(g, "shop interior", 300, true, mc -> {
            if (st == 1) server(mc, p -> shopView(p, 1));
            return st >= 100;
        });
        shot(g, "loja-por-dentro-urahara-tessai-ururu-jinta", true);
        add(g, "hatch", 300, true, mc -> {
            if (st == 1) server(mc, p -> shopView(p, 2));
            return st >= 60;
        });
        shot(g, "alcapao", true);
        add(g, "ladder", 300, true, mc -> {
            if (st == 1) server(mc, p -> shopView(p, 3));
            return st >= 120;
        });
        shot(g, "escada-subsolo", true);
        add(g, "aerial", 3600, true, mc -> {
            if (st == 1) { mc.options.renderDistance().set(16); mc.options.fov().set(90); server(mc, ArcQaBootstrap::aerial); }
            if (st < 200) return false;
            return aerialLoaded(mc) || st > 3000;
        });
        shot(g, "vista-aerea-casa-loja-cemiterio", true);
        act(g, "finish", mc -> finish("complete"));
    }

    // ---- History Mode: mission 08 only ----

    private static volatile boolean histShop;
    private static volatile boolean histField;
    private static volatile boolean histRoute;
    private static volatile boolean histUrahara;

    private static void completeServer(ServerPlayer p, int... missions) {
        var source = p.createCommandSourceStack().withPermission(4);
        for (int n : missions) {
            p.server.getCommands().performPrefixedCommand(source, "bleachdev quest complete \"" + key(n) + "\"");
            report("INTERVENCAO: /bleachdev quest complete " + key(n));
        }
    }

    private static void pollHistory(Minecraft mc) {
        server(mc, p -> {
            var sites = KarakuraSites.get(p.server);
            histShop = sites.site(StorySite.URAHARA_SHOP).isPresent();
            histField = sites.site(StorySite.URAHARA_UNDERGROUND).isPresent();
            histRoute = DangaiPassageService.route(p.server).isPresent();
            histUrahara = QuestNpcLocations.get(p.server).resolveContext("urahara", "karakura_passagem",
                    Level.OVERWORLD.location(), null, 0, 0, 0) != null;
        });
    }

    private static void reportHistorySites(ServerPlayer p) {
        var sites = KarakuraSites.get(p.server);
        BlockPos anchor = sites.anchor();
        for (StorySite site : List.of(StorySite.URAHARA_SHOP, StorySite.URAHARA_UNDERGROUND, StorySite.DANGAI)) {
            var info = sites.site(site).orElse(null);
            if (info == null) { report("SITE " + site + " = ausente"); continue; }
            double dist = anchor == null ? -1 : Math.sqrt(info.origin().distSqr(new BlockPos(anchor.getX(), info.origin().getY(), anchor.getZ())));
            report("SITE " + site + " origem=" + info.origin().toShortString() + " dim=" + info.dimension() + " ancora=" + (anchor == null ? "?" : anchor.toShortString())
                    + " distancia_horizontal=" + (int) dist + " fallback_superficie=" + info.fallback());
        }
        var soul = HistoryWorld.destination(HistoryWorld.SOUL_SOCIETY);
        report("HISTORY spawn soul_society=" + soul.map(d -> d.dimensionId() + " " + d.x() + "," + d.y() + "," + d.z()).orElse("ausente")
                + " spawn human_world=" + HistoryWorld.destination(HistoryWorld.HUMAN_WORLD).map(d -> d.x() + "," + d.y() + "," + d.z()).orElse("ausente"));
    }

    private static void planHistory() {
        String g = "SETUP";
        intervention("Modo Historia: o arco 1-9 nao e jogado; a captura cobre so a missao 08 (MAIN-SUB-08). Missoes 1-9 sao concluidas por /bleachdev quest complete (1-3 antes da loja, 4-9 depois)");
        act(g, "difficulty chooser", mc -> mc.setScreen(new JournalScreen()));
        add(g, "choose difficulty", 400, false, mc -> {
            var d = data(mc);
            if (d != null && d.getPlayerQuestData().isDifficultyChosen()) return true;
            if (mc.screen instanceof JournalScreen screen && st % 30 == 20) screen.onAction("diff:1");
            return false;
        });
        closeScreen(g);

        // Missions 1-3 by dev command: the Kon mission (04) becoming visible is what makes the real lazy placement run.
        g = "H1 INTERVENCAO missoes 1-3";
        act(g, "complete 1-3", mc -> server(mc, p -> completeServer(p, 1, 2, 3)));
        until(g, "missions 1-3 completed", 400, () -> completed(Minecraft.getInstance(), 3));
        closeScreen(g);

        g = "H2 loja e subsolo (colocacao preguicosa real)";
        add(g, "shop and underground placed by UraharaShopEvents", 14000, false, mc -> {
            if (st % 20 == 1) pollHistory(mc);
            return histShop && histField;
        });
        act(g, "report sites", mc -> server(mc, ArcQaBootstrap::reportHistorySites));
        add(g, "shop exterior", 600, true, mc -> {
            if (st == 1) { mc.options.renderDistance().set(16); server(mc, p -> shopView(p, 0)); }
            return st >= 200;
        });
        shot(g, "loja-por-fora-fora-da-cidade", true);
        add(g, "hatch", 300, true, mc -> {
            if (st == 1) server(mc, p -> shopView(p, 2));
            return st >= 80;
        });
        shot(g, "alcapao", true);
        add(g, "ladder foot", 300, true, mc -> {
            if (st == 1) server(mc, p -> shopView(p, 3));
            return st >= 140;
        });
        shot(g, "subsolo-pe-da-escada", true);

        g = "H3 INTERVENCAO missoes 4-9";
        act(g, "complete 4-9", mc -> server(mc, p -> completeServer(p, 4, 5, 6, 7, 8, 9)));
        until(g, "missions 4-9 completed", 600, () -> completed(Minecraft.getInstance(), 9));
        add(g, "dangai corridor, Urahara at the gate and campaign entry (DangaiPassageService.activateIfNeeded)", 3600, false, mc -> {
            if (st % 20 == 1) pollHistory(mc);
            Quest q = QuestRegistry.getQuest(key(10));
            return histRoute && histUrahara && q != null && q.getStory().pendingContent().isBlank();
        });
        act(g, "report sites", mc -> server(mc, ArcQaBootstrap::reportHistorySites));

        g = "M10 MAIN-SUB-08";
        openJournal(g);
        journalSelect(g, 10);
        shot(g, "m8-diario-onde-senkaimon");
        closeScreen(g);
        approach(g, "urahara", "karakura_passagem");
        add(g, "view senkaimon", 300, false, mc -> {
            if (st == 1) server(mc, ArcQaBootstrap::senkaimonView);
            return st >= 80;
        });
        shot(g, "senkaimon-aberto", true);
        approach(g, "urahara", "karakura_passagem");
        talk(g, "urahara", "karakura_passagem");
        shot(g, "dialogo-urahara-passagem");
        pressMain(g, "aceitar");
        until(g, "accepted", 200, () -> accepted(Minecraft.getInstance(), 10));
        delay(g, 12);
        pressMain(g, "atravessar");
        add(g, "enter dangai", 600, false, mc -> mc.level != null && mc.level.dimension().location().equals(BleachDimensions.DANGAI.location()));
        closeScreen(g);
        delay(g, 40);
        shot(g, "dangai-entrada", false);
        add(g, "dangai checkpoints", 1500, false, mc -> {
            if (completed(mc, 10)) return true;
            if (mc.level != null && mc.level.dimension().location().equals(BleachDimensions.SOUL_SOCIETY.location())) return true;
            if (st % 40 == 1) server(mc, ArcQaBootstrap::dangaiWalk);
            return false;
        });
        add(g, "arrival in the Soul Society map", 600, false, mc -> mc.level != null
                && mc.level.dimension().location().equals(BleachDimensions.SOUL_SOCIETY.location()));
        closeScreen(g);
        add(g, "arrival chunks", 600, false, mc -> mc.level != null && mc.player != null && st >= 100
                && mc.level.getChunkSource().hasChunk(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4));
        act(g, "report arrival", mc -> server(mc, p -> {
            var soul = HistoryWorld.destination(HistoryWorld.SOUL_SOCIETY).orElse(null);
            report("ARRIVAL dim=" + p.level().dimension().location() + " pos=" + p.blockPosition().toShortString()
                    + " spawn_do_mapa=" + (soul == null ? "?" : soul.x() + "," + soul.y() + "," + soul.z()));
        }));
        delay(g, 60);
        shot(g, "chegada-soul-society", false);
        act(g, "turn away from the wall at the spawn", mc -> { mc.player.setYRot(mc.player.getYRot() + 180F); mc.player.setXRot(6F); });
        delay(g, 10);
        shot(g, "chegada-soul-society-vista", true);
        until(g, "completed", 600, () -> completed(Minecraft.getInstance(), 10));
        claim(g, 10);
        openJournal(g);
        journalSelect(g, 10);
        shot(g, "diario-missao-concluida");
        openJournal(g);
        journalAction(g, "arc:0");
        shot(g, "saga-conclusao-diario");
        closeScreen(g);

        g = "RETORNO";
        atalho("retorno por item de viagem do Modo Historia (travel_human_world) usado pelo servidor; o Dangai tem seu proprio Senkaimon de retorno so no mundo normal");
        add(g, "return to the human world", 600, true, mc -> {
            if (st == 1) server(mc, p -> {
                var stack = new net.minecraft.world.item.ItemStack(com.bleachmod.init.ModItems.TRAVEL_HUMAN_WORLD.get());
                p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                stack.use(p.serverLevel(), p, InteractionHand.MAIN_HAND);
            });
            return st >= 160 && mc.level != null && mc.level.dimension() == Level.OVERWORLD
                    && mc.level.getChunkSource().hasChunk(mc.player.blockPosition().getX() >> 4, mc.player.blockPosition().getZ() >> 4);
        });
        delay(g, 40);
        shot(g, "retorno-mundo-humano", false);
        act(g, "finish", mc -> finish("complete"));
    }

    // ---- scripted server views ----

    private static void duelServer(ServerPlayer p) {
        List<Mob> found = new ArrayList<>();
        for (Entity e : p.serverLevel().getAllEntities()) {
            var tag = e.getPersistentData();
            if (e instanceof Mob m && m.isAlive() && key(9).equals(tag.getString(Reference.TAG_QUEST_KEY))
                    && tag.hasUUID(Reference.TAG_QUEST_OWNER) && p.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER))) found.add(m);
        }
        ACTORS.set(found.stream().map(Entity::getId).toList());
        if (found.isEmpty()) return;
        Mob actor = found.get(0);
        // Strike from behind: outside Urahara's frontal cone the blow counts.
        Vec3 back = Vec3.directionFromRotation(0, actor.getYRot()).scale(-1.6);
        Vec3 at = actor.position().add(back.x, 0, back.z);
        var level = p.serverLevel();
        if (level.noCollision(new AABB(at.x - .3, at.y, at.z - .3, at.x + .3, at.y + 1.8, at.z + .3)))
            teleportFacing(p, level, at, actor.getBoundingBox().getCenter());
    }

    private static void cemeteryView(ServerPlayer p) {
        var cemetery = KarakuraSites.get(p.server).site(StorySite.CEMETERY).orElse(null);
        if (cemetery == null) { LOG.info("ArcQa cemeteryView: no cemetery"); return; }
        ServerLevel level = p.server.getLevel(cemetery.dimensionKey());
        BlockPos grave = cemetery.marker("grave_masaki").orElse(cemetery.origin());
        BlockPos entrance = cemetery.marker("entrance").orElse(grave.offset(0, 0, 14));
        Vec3 dir = new Vec3(entrance.getX() - grave.getX(), 0, entrance.getZ() - grave.getZ());
        dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 want = Vec3.atBottomCenterOf(grave).add(dir.scale(9)).add(0, 2, 0);
        Vec3 at = spot(level, want, 0, 2, 3, 3);
        if (at != null) teleportFacing(p, level, at, Vec3.atBottomCenterOf(grave).add(0, 1.2, 0));
        LOG.info("ArcQa cemetery grave={} entrance={} viewpoint={}", grave, entrance, at);
    }

    private static void senkaimonView(ServerPlayer p) {
        var sites = KarakuraSites.get(p.server);
        sites.site(StorySite.URAHARA_UNDERGROUND).flatMap(s -> s.marker("senkaimon")).ifPresent(gate -> {
            ServerLevel level = p.server.overworld();
            Vec3 center = Vec3.atBottomCenterOf(gate).add(0, 2.5, 0);
            Vec3 at = spot(level, Vec3.atBottomCenterOf(gate).add(-6, 0, 0), 0, 3, 3, 3);
            if (at != null) teleportFacing(p, level, at.add(0, 0.5, 0), center);
            LOG.info("ArcQa senkaimon marker {} viewpoint {}", gate, at);
        });
    }

    /** 0 exterior, 1 interior toward the counter, 2 hatch, 3 ladder foot in the field. */
    private static void shopView(ServerPlayer p, int mode) {
        var sites = KarakuraSites.get(p.server);
        var shop = sites.site(StorySite.URAHARA_SHOP).orElse(null);
        if (shop == null) { LOG.info("ArcQa shopView: no shop"); return; }
        ServerLevel level = p.server.getLevel(shop.dimensionKey());
        BlockPos door = shop.marker("door").orElse(shop.origin());
        BlockPos urahara = shop.marker("npc:urahara").orElse(door);
        Vec3 dir = new Vec3(urahara.getX() - door.getX(), 0, urahara.getZ() - door.getZ());
        dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, -1) : dir.normalize();
        if (mode == 0) {
            Vec3 want = Vec3.atBottomCenterOf(door).subtract(dir.scale(16));
            level.getChunk(BlockPos.containing(want));
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(want));
            Vec3 center = Vec3.atBottomCenterOf(door).add(dir.scale(5)).add(0, 3, 0);
            teleportFacing(p, level, new Vec3(top.getX() + .5, top.getY() + 1, top.getZ() + .5), center);
        } else if (mode == 1) {
            // Five blocks in front of the counter, toward the door, looking at the middle of the four NPCs.
            Vec3 at = Vec3.atBottomCenterOf(urahara).subtract(dir.scale(5));
            Vec3 ok = spot(level, at, 0, 1, 1, 1);
            BlockPos tessai = shop.marker("npc:tessai").orElse(urahara), ururu = shop.marker("npc:ururu").orElse(urahara), jinta = shop.marker("npc:jinta").orElse(urahara);
            Vec3 mid = new Vec3((urahara.getX() + tessai.getX() + ururu.getX() + jinta.getX()) / 4.0 + .5, urahara.getY() + 1.4,
                    (urahara.getZ() + tessai.getZ() + ururu.getZ() + jinta.getZ()) / 4.0 + .5);
            Vec3 from = (ok == null ? at : ok).add(0, 1.3, 0);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            teleportFacing(p, level, from, mid);
            LOG.info("ArcQa shop interior viewpoint={} door={} urahara={}", ok == null ? at : ok, door, urahara);
        } else if (mode == 2) {
            BlockPos hatch = shop.marker("hatch").orElse(door);
            Vec3 at = spot(level, Vec3.atBottomCenterOf(hatch), 2, 3, 2, 2);
            if (at != null) teleportFacing(p, level, at, Vec3.atBottomCenterOf(hatch));
        } else {
            var field = sites.site(StorySite.URAHARA_UNDERGROUND).orElse(null);
            if (field == null) return;
            BlockPos bottom = field.marker("ladder_bottom").orElse(field.origin());
            Vec3 at = spot(level, Vec3.atBottomCenterOf(bottom), 2, 4, 2, 2);
            if (at != null) teleportFacing(p, level, at, Vec3.atBottomCenterOf(bottom).add(0, 6, 0));
        }
    }

    private static void backToHouse(ServerPlayer p) {
        var sites = KarakuraSites.get(p.server);
        var shop = sites.site(StorySite.URAHARA_SHOP).orElse(null);
        if (shop == null) return;
        ServerLevel level = p.server.getLevel(shop.dimensionKey());
        Vec3 at = spot(level, Vec3.atBottomCenterOf(shop.marker("door").orElse(shop.origin())), 2, 5, 3, 3);
        if (at != null) p.teleportTo(level, at.x, at.y, at.z, 0, 0);
    }

    private static final AtomicReference<List<BlockPos>> SITE_CENTERS = new AtomicReference<>(List.of());

    private static void aerial(ServerPlayer p) {
        var sites = KarakuraSites.get(p.server);
        List<BlockPos> centers = new ArrayList<>();
        for (StorySite site : List.of(StorySite.ICHIGO_HOUSE, StorySite.URAHARA_SHOP, StorySite.CEMETERY))
            sites.site(site).ifPresent(info -> centers.add(info.origin()));
        SITE_CENTERS.set(centers);
        if (centers.isEmpty()) return;
        int minX = centers.stream().mapToInt(BlockPos::getX).min().orElse(0), maxX = centers.stream().mapToInt(BlockPos::getX).max().orElse(0);
        int minZ = centers.stream().mapToInt(BlockPos::getZ).min().orElse(0), maxZ = centers.stream().mapToInt(BlockPos::getZ).max().orElse(0);
        // Template footprints are up to 72 x 63; centers are origins, so pad the box.
        double x = (minX + maxX) / 2.0 + 30, z = (minZ + maxZ) / 2.0 + 30;
        ServerLevel level = p.server.overworld();
        double spread = Math.max(maxZ - minZ, (maxX - minX) / 1.77) / 2.0;
        double y = Math.min(300, spread + 75);
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level, x, y, z, 0, 90);
        LOG.info("ArcQa aerial centers={} at {} {} {} spread={}", centers, x, y, z, spread);
        report("SITES finais: casa=" + centers.get(0).toShortString() + " loja/cemiterio=" + centers.subList(1, centers.size()).stream().map(BlockPos::toShortString).toList());
    }

    private static boolean aerialLoaded(Minecraft mc) {
        var centers = SITE_CENTERS.get();
        if (centers.isEmpty() || mc.level == null) return false;
        for (BlockPos c : centers) if (!mc.level.getChunkSource().hasChunk(c.getX() >> 4, c.getZ() >> 4)) return false;
        return true;
    }

    private static void dangaiWalk(ServerPlayer p) {
        var route = DangaiPassageService.route(p.server);
        if (route.isEmpty() || p.level().dimension() != BleachDimensions.DANGAI) return;
        ServerLevel level = p.serverLevel();
        // The active run advances when the player is inside a checkpoint's radius; move to the next one not yet reached.
        for (var point : route.get().points()) {
            if (point.pos().distToCenterSqr(p.position()) <= point.radius() * point.radius()) continue;
            if (!reached.contains(point.pos())) {
                reached.add(point.pos());
                Vec3 at = Vec3.atBottomCenterOf(point.pos());
                p.teleportTo(level, at.x, at.y, at.z, 0, 0);
                LOG.info("ArcQa dangai checkpoint -> {}", point.pos());
                return;
            }
        }
    }

    private static final List<BlockPos> reached = new ArrayList<>();

    // ---- diagnostics / driver ----

    private static void diagnose(Minecraft mc) {
        StringBuilder sb = new StringBuilder("DIAG dim=" + (mc.level == null ? "?" : mc.level.dimension().location())
                + " pos=" + (mc.player == null ? "?" : mc.player.blockPosition().toShortString()) + " screen="
                + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
        var d = data(mc);
        if (d != null) for (int n = 1; n <= 10; n++) {
            var p = d.getPlayerQuestData().getProgress(key(n));
            sb.append(" | q").append(n).append('=').append(d.getPlayerQuestData().getStatus(key(n)));
            if (p != null) sb.append(" enc=").append(p.isEncounterStarted()).append(" o0=").append(p.getObjectiveProgress(0))
                    .append(" o1=").append(p.getObjectiveProgress(1));
        }
        report(sb.toString());
        String notice = journalNotice();
        if (notice != null) report("DIAG last journal notice: " + notice);
        for (Button b : buttons(mc)) report("DIAG button \"" + b.getMessage().getString() + "\" active=" + b.active + " y=" + b.getY() + " x=" + b.getX());
        if (mc.level != null && mc.player != null) {
            for (Entity e : mc.level.entitiesForRendering())
                if (e instanceof QuestNpcEntity n && n.distanceTo(mc.player) < 120)
                    report("DIAG npc " + n.getNpcId() + "/" + n.getQuestContext() + " at " + n.blockPosition().toShortString()
                            + " dist=" + (int) n.distanceTo(mc.player));
        }
        server(mc, p -> {
            var sites = KarakuraSites.get(p.server);
            for (StorySite site : StorySite.values())
                report("DIAG site " + site + " = " + sites.site(site).map(i -> i.origin().toShortString() + " " + i.dimension()).orElse("absent"));
            report("DIAG anchor=" + sites.anchor());
        });
    }

    private static void finish(String why) {
        if (done) return;
        done = true;
        if (currentGroup != null && !failed && "complete".equals(why)) closeGroup(currentGroup, "OK");
        report("FINISH " + why);
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
    }

    private static void closeGroup(String group, String result) {
        report(String.format("[%s] %s", result, group));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || done) return;
        var mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
            // A fresh options.txt starts with the first-run accessibility prompt; leave it like a player's "Continue".
            mc.options.onboardAccessibility = false;
            mc.options.save();
            mc.setScreen(new TitleScreen());
            return;
        }
        if (!created && mc.screen instanceof TitleScreen) {
            created = true;
            gameDir = mc.gameDirectory;
            arcDir = new File(gameDir, "screenshots/" + System.getProperty("bleachmod.arcQaDir", "arc"));
            arcDir.mkdirs();
            var stale = arcDir.listFiles();
            if (stale != null) for (File old : stale) if (old.isFile()) old.delete();
            reportFile = new File(arcDir, "arc-qa-report.txt");
            try { Files.deleteIfExists(reportFile.toPath()); } catch (Exception ignored) { /* fresh report */ }
            String name = PREFIX + System.currentTimeMillis();
            long seed = Long.getLong("bleachmod.arcQaSeed", 102926L);
            boolean history = historyWorld();
            report("Arc QA start world=" + name + " seed=" + seed + " preset=" + (history ? "bleachmod:history_mode" : "normal") + " structures=on");
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            var settings = new LevelSettings(name, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.NORMAL,
                    true, rules, WorldDataConfiguration.DEFAULT);
            boolean deepFlat = "flat".equals(System.getProperty("bleachmod.arcQaWorld", "normal"));
            if (deepFlat) report("INTERVENCAO: mundo plano profundo (bedrock, 56 de pedra, 4 de terra, grama; bioma planicie, estruturas ligadas) no lugar do terreno normal");
            mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(seed, true, false), registry -> {
                var presetKey = history
                        ? net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.WORLD_PRESET,
                                new net.minecraft.resources.ResourceLocation("bleachmod", "history_mode"))
                        : (deepFlat ? WorldPresets.FLAT : WorldPresets.NORMAL);
                var dimensions = registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                        .getHolderOrThrow(presetKey).value().createWorldDimensions();
                if (!deepFlat) return dimensions;
                var plains = registry.registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                        .getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
                var flat = new net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings(java.util.Optional.empty(), plains, List.of());
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1, net.minecraft.world.level.block.Blocks.BEDROCK));
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(56, net.minecraft.world.level.block.Blocks.STONE));
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(4, net.minecraft.world.level.block.Blocks.DIRT));
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1, net.minecraft.world.level.block.Blocks.GRASS_BLOCK));
                flat.updateLayers();
                return dimensions.replaceOverworldGenerator(registry, new net.minecraft.world.level.levelgen.FlatLevelSource(flat));
            });
        }
        if (mc.player == null || mc.level == null || !mc.hasSingleplayerServer()
                || !mc.getSingleplayerServer().getWorldData().getLevelName().startsWith(PREFIX)) return;
        ticks++;
        if (ticks == 30) setup(mc);
        if (ticks < 60 || failed) return;
        // Overall guard: the Gradle run is wrapped in a 1500 s timeout; stop a little before it.
        if (ticks > 20 * (historyWorld() ? 3300 : 1380)) { report("TRAVOU: overall tick budget exhausted"); diagnose(mc); finishSoon("timeout"); return; }
        if (!planned) plan();
        if (index >= STEPS.size()) { finish("complete"); return; }
        Step step = STEPS.get(index);
        if (!step.group().equals(currentGroup)) {
            if (currentGroup != null) closeGroup(currentGroup, "OK");
            currentGroup = step.group();
            report("--- " + currentGroup);
        }
        st++;
        boolean ok;
        try { ok = step.micro().run(mc); }
        catch (RuntimeException error) { LOG.warn("ArcQa step error", error); ok = false; }
        if (ok) {
            index++;
            st = 0;
            return;
        }
        if (st > step.timeout()) {
            report("TRAVOU: " + step.group() + " no passo '" + step.desc() + "' (" + step.timeout() + " ticks)" + (step.soft() ? " [passo opcional, segue]" : ""));
            diagnose(mc);
            pendingShot = String.format("%02d-travou-%s", ++shotNo, step.group().split(" ")[0].toLowerCase(java.util.Locale.ROOT));
            if (step.soft()) { index++; st = 0; return; }
            closeGroup(step.group(), "TRAVOU");
            failed = true;
            finishSoon("blocked");
        }
    }

    private static int finishAt = -1;

    private static void finishSoon(String why) {
        finishAt = ticks + 60;
        pendingWhy = why;
    }

    private static String pendingWhy = "blocked";

    @SubscribeEvent
    public static void late(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finishAt < 0 || ticks < finishAt) return;
        finishAt = -1;
        finish(pendingWhy);
    }

    private static void setup(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        mc.options.guiScale().set(2);
        mc.options.onboardAccessibility = false;
        mc.options.renderDistance().set(12);
        mc.options.gamma().set(1.0);
        mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
        mc.resizeDisplay();
        mc.getTutorial().stop();
        mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
        mc.setScreen(null);
        atalho("jogador invulneravel, brilho maximo, nuvens desligadas, dia fixo, sem mobs ambiente; personagem Shinigami criado por initializeShinigami (como o JournalQaBootstrap)");
        server(mc, player -> {
            var level = player.serverLevel();
            level.setDayTime(6000);
            level.setWeatherParameters(6000, 0, false, false);
            PlayerCapability.get(player).ifPresent(data -> {
                data.initializeShinigami();
                data.getStatus().setHasCreatedCharacter(true);
                SyncHelper.full(player);
                SyncHelper.progression(player);
            });
            player.setInvulnerable(true);
            var sites = KarakuraSites.get(player.server);
            housePresent = sites.site(StorySite.ICHIGO_HOUSE).isPresent() && sites.site(StorySite.URAHARA_SHOP).isPresent()
                    && sites.site(StorySite.URAHARA_UNDERGROUND).isPresent();
            for (StorySite site : StorySite.values())
                report("SITE " + site + " = " + sites.site(site).map(i -> i.origin().toShortString()).orElse("ausente") + " anchor=" + sites.anchor());
        });
        atalho("teletransporte pelo servidor ate perto de cada NPC/local; vida dos chefes reduzida a 1 antes do golpe; checkpoints do Dangai por teletransporte");
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || pendingShot == null || arcDir == null) return;
        var mc = Minecraft.getInstance();
        String name = pendingShot;
        try {
            arcDir.mkdirs();
            Screenshot.grab(gameDir, System.getProperty("bleachmod.arcQaDir", "arc") + "/" + name + ".png", mc.getMainRenderTarget(), message -> {});
        } catch (Exception error) { LOG.warn("ArcQa capture failed", error); }
        pendingShot = null;
    }
}
