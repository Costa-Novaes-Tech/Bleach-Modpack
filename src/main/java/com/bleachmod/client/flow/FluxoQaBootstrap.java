package com.bleachmod.client.flow;

import com.bleachmod.Reference;
import com.bleachmod.client.ClientVisualConfig;
import com.bleachmod.client.comfort.VisualComfort;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.data.PlayerData;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.quincy.*;
import com.bleachmod.common.technique.*;
import com.bleachmod.mixin.client.CameraPositionAccessor;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

/**
 * QA capture of flows, impact and comfort: -PfluxoQa=true -PfluxoQaCases=file -PfluxoQaOut=folder, in run/fluxo-qa.
 * The game clock advances exactly 1/fps second per recorded frame, so the video is smooth even on a software renderer.
 * The sound is the game's own mix, taken in the same steps (see FluxoSound).
 * One case per line: name zanpakuto form action[@tick],... ticks camera distance [option=value;...]
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)
public final class FluxoQaBootstrap {
    static final int FPS = Integer.getInteger("bleachmod.fluxoQaFps", 30);
    /** action: s1..s4, combo, draw, stun, seal, release, flow, cancel, blow (blow12: as strong as that), slash and punch (the first target, with a sword or with its hands), behind (the last one, with a sword), arrow, glyph0..glyph6 (glyph0o = my own; glyph7 = the widest one, thirty-five blocks), screen, screenAccess. */
    record Case(String name, String id, String form, String cast, int ticks, String cam, double dist, String options) { }
    private static final List<Case> CASES = new ArrayList<>();
    private static boolean created, ready;
    private static int index = -1, wait, lastTick;
    private static Case run;
    private static volatile Vec3 origin;
    private static volatile boolean prepared;
    private static long startTick, serverStart;
    private static Process encoder; private static OutputStream pipe; private static int frame;
    // virtual clock
    private static volatile boolean virtual; private static volatile long virtualNanos; private static long offset;

    static boolean enabled() { return Boolean.getBoolean("bleachmod.fluxoQa"); }
    static final boolean BENCH = Boolean.getBoolean("bleachmod.fluxoQaBench");
    /** Position in the recording, in frames, of a moment so many ticks away from the frame being drawn. */
    public static double frameAt(double ticks) { return frame + ticks * FPS / 20; }
    /** The body the camera is looking from, or -1. */
    public static int captive() { return GardenRenderer.captiveView; }
    public static boolean recording() { return pipe != null; }
    private FluxoQaBootstrap() { }

    private static void load() {
        try { for (String l : Files.readAllLines(Path.of(System.getProperty("bleachmod.fluxoQaCases")))) {
            l = l.strip(); if (l.isEmpty() || l.startsWith("#")) continue;
            var a = l.split("\\s+");
            CASES.add(new Case(a[0], a[1], a[2], a[3], Integer.parseInt(a[4]), a[5], Double.parseDouble(a[6]), a.length > 7 ? a[7] : ""));
        } } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private static void clockOn() {
        long now = System.nanoTime() + offset; virtualNanos = now; virtual = true;
    }
    private static void clockOff() { offset = virtualNanos - System.nanoTime(); virtual = false; }

    private static void server(java.util.function.Consumer<ServerPlayer> t) {
        var mc = Minecraft.getInstance(); var s = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        s.execute(() -> { try { t.accept(s.getPlayerList().getPlayer(id)); } catch (Throwable e) { LogUtils.getLogger().error("FLUXO server task", e); } });
    }
    private static void cmd(ServerPlayer p, String c) {
        p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), c);
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !enabled()) return;
        var mc = Minecraft.getInstance(); mc.getMusicManager().stopPlaying(); if (pipe == null) FluxoSound.discard(.05); // only the sound of what is shown
        if (!created && mc.screen instanceof TitleScreen) {
            created = true; load();
            Util.timeSource = () -> virtual ? virtualNanos : System.nanoTime() + offset;
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null); rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            String n = "Fluxo-" + System.currentTimeMillis();
            var settings = new LevelSettings(n, GameType.SURVIVAL, false, net.minecraft.world.Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(n, settings, new WorldOptions(102926, false, false),
                    r -> r.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            return;
        }
        if (mc.player == null || !mc.hasSingleplayerServer()) return;
        wait++;
        if (!ready) {
            mc.setScreen(null);
            if (wait == 20) {
                mc.options.pauseOnLostFocus = false; mc.options.framerateLimit().set(260); mc.options.enableVsync().set(false); LogUtils.getLogger().info("FLUXO GL {} | {} | java {}", org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER), org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_VERSION), System.getProperty("java.version")); mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                server(p -> { p.serverLevel().setDayTime(1800); var d = PlayerCapability.get(p).orElse(null);
                    d.initializeShinigami(); d.getStatus().setHasCreatedCharacter(true); p.setInvulnerable(true); SyncHelper.full(p); SyncHelper.progression(p); });
            }
            if (wait > 80) { ready = true; wait = 0; }
            return;
        }
        if (run != null && ClientVisualConfig.REDUCE_MOTION.get() != reduced) ClientVisualConfig.REDUCE_MOTION.set(reduced); // the watcher of the file may put back an older copy when several options are written at once
        if (mc.screen != null && run != null && !run.cast.startsWith("screen")) mc.setScreen(null);
        if (run == null) {
            if (wait < 5) return;
            if (++index >= CASES.size()) { LogUtils.getLogger().info("FLUXO DONE"); Runtime.getRuntime().halt(0); }
            GardenRenderer.captiveView = -1; run = CASES.get(index); options(run.options); prepared = false; wait = 0; mc.options.setCameraType(run.cam.equals("first") ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); var c = run; int i = index;
            LogUtils.getLogger().info("FLUXO case {}", c.name);
            server(p -> prepare(p, c, i));
            return;
        }
        if (pipe == null) {
            mc.player.setYRot(sewn ? 180 : 0); mc.player.setXRot(run.name.contains("olhando") ? -28 : run.name.contains("s4") && run.id.equals("quincy") ? 9 : run.id.equals("quincy") ? 0 : pitch); mc.player.yBodyRot = 0; mc.player.yHeadRot = 0;
            if (prepared && wait > (mirror.isEmpty() && !sewn && !inner ? 70 : 240)) begin(); // stage chunks and the previous case's particles settle
            return;
        }
        for (var x : mc.level.entitiesForRendering()) if (x instanceof com.bleachmod.entity.QuestNpcEntity || x instanceof net.minecraft.world.entity.player.Player && x != mc.player && !CROWD.contains(x)) { x.setPos(x.getX(), -300, x.getZ()); x.setInvisible(true); }
        int age = (int) (com.bleachmod.client.impact.ImpactClock.ticks() - startTick); // the world's own time is set again by the server and may skip the tick of an action
        com.bleachmod.client.kido.DragonArts.through = com.bleachmod.client.kido.DaigurenBody.through = com.bleachmod.client.kido.NozarashiArts.through = com.bleachmod.client.kido.RyujinArts.through = com.bleachmod.client.kido.FlameArts.through = eyes >= 0 && eyes < TARGETS.size() ? TARGETS.get(eyes).getId() : -1;
        if (eyes >= 0 && mc.level.getEntity(com.bleachmod.client.kido.DragonArts.through) instanceof LivingEntity seen) { seen.setInvisible(true); mc.particleEngine.setLevel(mc.level); } // the camera stands inside it, and so do the hearts of a blow far stronger than any of the game
        if (age != lastTick) { if (age % 4 == 0) LogUtils.getLogger().info("FLUXO t={} particles={} flowMs={} quads={}", age, mc.particleEngine.countParticles(), FlowRenderer.buildNs / 1e6, FlowRenderer.vertices / 4); lastTick = age; script(mc, age); if (strolling) stroll(mc, age); if (tour) { mc.options.keyUp.setDown(age > 4 && age < 100); double w = age / 20.0; mc.player.setYRot((float) (42 * Math.sin(w * 1.15) * Math.min(1, w / 1.5))); mc.player.setXRot((float) (8 + 30 * Math.sin(w * .95 + .3))); } if (turn && age >= 6 && age < 36) mc.player.setYRot((float) (32 * Math.sin((age - 6) / 30.0 * Math.PI * 2))); if (walking) server(p -> { if (!TARGETS.isEmpty()) { var t = TARGETS.get(0); double x = origin.x + .5 * Math.sin(age * .25); t.teleportTo(x, t.getY(), t.getZ()); } }); }
        if (age >= run.ticks || run.cast.startsWith("screen") && frame >= 30) end(); // a screen pauses the world
    }

    /** flash=FULL|REDUCED|OFF, shake=0..100, motion=true (reduced), pause=true|false, warning=NORMAL|HIGH_CONTRAST, particles=ALL|DECREASED|MINIMAL, gui=true (screen flashes need it), move=true (the target walks from side to side), foes=N (N targets all around, 0 for none), targets=N (more than three stand in front), night=true, free=true (the targets have weight and no will, so a blow moves them as in the game), indoors=true (a closed hall), crowd=N (N more players swing at the same time, to measure the trail), line=true (three targets straight ahead, at 3, 9 and 15 blocks), turn=true (our player looks from side to side while the attack is prepared), hand=left, casts=N with Benihime (N of the crowd use the same art: only its look), block=wall|roof|step|low (low: a ceiling three blocks high; six blocks ahead; right over the head; a step of one block), pitch=N (degrees our player looks down), forms=true (the crowd wears the form of the Hakuteiken), life=N (of each target, in place of 2000: a hundred or more shakes off the cold sooner), soil=true (natural ground, four blocks deep: what opens the terrain opens it), reiatsu=F and breath=F (how full those bars are, 0 to 1), shield=true (something in the other hand), abreast=true (the three targets side by side), snow=true (the court is snow, with a thin layer over it on one side), mob=ID (what stands as target, in place of the husk), skin=wide|slim (the model of the crowd). */
    private static void options(String text) {
        ClientVisualConfig.EXECUTION_CAMERA.set(!text.contains("cine=false")); // cine=false: directed combat cameras off
        var o = new HashMap<>(Map.of("flash", "REDUCED", "shake", "50", "motion", "false", "pause", "true", "warning", "NORMAL", "particles", "ALL", "gui", "false", "move", "false", "crowd", "0")); o.putIfAbsent("walk", "false"); o.putIfAbsent("rough", "false"); o.putIfAbsent("casts", "0");
        for (String part : text.split(";")) if (part.contains("=")) o.put(part.substring(0, part.indexOf('=')), part.substring(part.indexOf('=') + 1));
        snow = Boolean.parseBoolean(o.get("snow")); soil = Boolean.parseBoolean(o.get("soil")); plants = Boolean.parseBoolean(o.get("plants")); abreast = Boolean.parseBoolean(o.get("abreast")); reiatsu = Float.parseFloat(o.getOrDefault("reiatsu", "-1")); breath = Float.parseFloat(o.getOrDefault("breath", "1")); shield = Boolean.parseBoolean(o.get("shield")); eyes = Integer.parseInt(o.getOrDefault("eyes", "-1")); roll = Float.parseFloat(o.getOrDefault("roll", "0")); life = Integer.parseInt(o.getOrDefault("life", "2000")); mob = o.getOrDefault("mob", "minecraft:husk"); skin = o.getOrDefault("skin", "");
        mirror = o.getOrDefault("mirror", ""); inner = Boolean.parseBoolean(o.get("inner")); tour = Boolean.parseBoolean(o.get("tour")); sewn = Boolean.parseBoolean(o.get("sewn")); com.bleachmod.client.world.sewn.SewnWorldClient.bare = Boolean.parseBoolean(o.get("bare")); aside = Float.parseFloat(o.getOrDefault("aside", "0")); facing = Float.parseFloat(o.getOrDefault("facing", "180")); fast = Boolean.parseBoolean(o.get("fast")); Minecraft.getInstance().options.graphicsMode().set(fast ? GraphicsStatus.FAST : GraphicsStatus.FANCY);
        var arm = o.getOrDefault("hand", "right").equals("left") ? net.minecraft.world.entity.HumanoidArm.LEFT : net.minecraft.world.entity.HumanoidArm.RIGHT; if (Minecraft.getInstance().options.mainHand().get() != arm) { Minecraft.getInstance().options.mainHand().set(arm); Minecraft.getInstance().options.broadcastOptions(); }
        pitch = Float.parseFloat(o.getOrDefault("pitch", "4")); walking = Boolean.parseBoolean(o.get("move")); strolling = Boolean.parseBoolean(o.get("walk")); rough = Boolean.parseBoolean(o.get("rough")); casts = Integer.parseInt(o.get("casts")); bosses = Integer.parseInt(o.getOrDefault("bosses", "1")); foes = Integer.parseInt(o.getOrDefault("foes", "-1")); line = Boolean.parseBoolean(o.get("line")); turn = Boolean.parseBoolean(o.get("turn")); block = o.getOrDefault("block", ""); forms = Boolean.parseBoolean(o.get("forms")); victims = Integer.parseInt(o.getOrDefault("targets", foes < 0 ? "3" : "" + foes)); free = Boolean.parseBoolean(o.get("free")); night = Boolean.parseBoolean(o.get("night")); indoors = Boolean.parseBoolean(o.get("indoors")); com.bleachmod.client.ground.GroundGlyph.asRival = Boolean.parseBoolean(o.getOrDefault("rival", "false")); crowd = Integer.parseInt(o.get("crowd")); ClientVisualConfig.FLASHES.set(VisualComfort.FlashMode.valueOf(o.get("flash"))); ClientVisualConfig.SHAKE.set(Integer.parseInt(o.get("shake")));
        ClientVisualConfig.REDUCE_MOTION.set(Boolean.valueOf(o.get("motion"))); reduced = Boolean.parseBoolean(o.get("motion")); ClientVisualConfig.HIT_PAUSE.set(Boolean.valueOf(o.get("pause"))); ClientVisualConfig.AREA_WARNING.set(VisualComfort.AreaWarning.valueOf(o.get("warning")));
        Minecraft.getInstance().options.hideGui = !Boolean.parseBoolean(o.get("gui")); Minecraft.getInstance().options.particles().set(ParticleStatus.valueOf(o.get("particles")));
    }

    @SubscribeEvent public static void dmg(net.minecraftforge.event.entity.living.LivingDamageEvent e) {
        if (enabled() && run != null && (TARGETS.contains(e.getEntity()) || e.getEntity() instanceof ServerPlayer)) LogUtils.getLogger().info("FLUXODMG {} t={} n={} a={}", run.name, e.getEntity().level().getGameTime() - serverStart - 8, TARGETS.indexOf(e.getEntity()), e.getAmount());
    }
    /** Every sound of the case, on the same count of ticks as its actions: what hurts without one is mute. */
    @SubscribeEvent public static void heard(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        if (enabled() && run != null && pipe != null && e.getOriginalSound() != null) LogUtils.getLogger().info("FLUXOSOM {} t={} {}", run.name, com.bleachmod.client.impact.ImpactClock.ticks() - startTick, e.getOriginalSound().getLocation());
    }
    private static int LATER_WALK = -1;
    private static void script(Minecraft mc, int age) {
        if (LATER_WALK >= 0) { mc.options.keyUp.setDown(age < LATER_WALK); if (age >= LATER_WALK) LATER_WALK = -1; }
        LATER.removeIf(l -> { if (l.tick > age) return false; com.bleachmod.client.particle.BenihimeArts.accept(l.message); return true; });
        int at = 8; var c = run;
        for (String part : c.cast.split(",")) {
            String[] x = part.split("@"); int t = x.length > 1 ? Integer.parseInt(x[1]) : at; String what = x[0];
            if (what.equals("bag")) { if (age >= t && mc.screen == null) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); continue; } // his inventory
            if (what.equals("throw")) { if (age == t) server(p -> { var i = new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX() + 1.2, p.getY() + .2, p.getZ() + 1.6, p.getMainHandItem().copy(), 0, 0, 0); i.setNeverPickUp(); p.level().addFreshEntity(i); }); continue; } // the same sword on the ground
            if (what.equals("combo") || what.equals("combo3")) { mc.options.keyAttack.setDown(age >= t && age < t + (what.equals("combo") ? 60 : 28)); /* combo3: three blows, and he lets go */ if (c.id.equals("nozarashi") && age >= t && age < t + 60 && (age - t) % 20 == 0) net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()); continue; }
            if (what.equals("draw")) {
                if (age == t) mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
                mc.options.keyUse.setDown(age >= t && age < t + 24);
                if (age == t + 24 && mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
                continue;
            }
            if (what.startsWith("go") && sewn) { mc.options.keyUp.setDown(age >= t && age < t + Integer.parseInt(what.substring(2))); if (age >= t && age < t + 60) mc.player.setYRot(180 + 28 * (float) Math.sin((age - t) * .07)); continue; }
            if (what.matches("(fwd|run|sneak|side)\\d+")) { boolean on = age >= t && age < t + Integer.parseInt(what.replaceAll("\\D", "")); if (on || age == t + Integer.parseInt(what.replaceAll("\\D", ""))) { mc.options.keyUp.setDown(on && !what.startsWith("side")); mc.options.keyLeft.setDown(on && what.startsWith("side")); mc.options.keySprint.setDown(on && what.startsWith("run")); mc.options.keyShift.setDown(on && what.startsWith("sneak")); if (!on) mc.player.setSprinting(false); } continue; }
            if (inner && what.equals("jump")) { mc.options.keyJump.setDown(age >= t && age < t + 2); continue; }
            if (inner && what.equals("blink")) { if (age == t) { var way = mc.player.getLookAngle().multiply(1, 0, 1).normalize().scale(7); mc.player.setPos(mc.player.position().add(way)); } continue; } // as far as a Shunpo, in one tick
            if (sewn && what.startsWith("look:")) { var to = what.split(":"); double k = Math.min(1, (age - t) / 24.0); if (age >= t && age <= t + 24) { k = k * k * (3 - 2 * k); mc.player.setYRot(180 + (float) (Double.parseDouble(to[1]) * k)); mc.player.setXRot((float) (pitch + (Double.parseDouble(to[2]) - pitch) * k)); } continue; } // look:turn:pitch, from the north
            if (age != t) continue;
            if (sewn && (what.startsWith("me:") || what.startsWith("she:"))) { var to = what.split(":"); double tx = origin.x + Double.parseDouble(to[1]), tz = origin.z + Double.parseDouble(to[2]); server(p -> { if (to[0].equals("me")) p.teleportTo(p.serverLevel(), tx, origin.y, tz, 180, 4); else { var s = com.bleachmod.server.world.SewnWorldService.spirit(p); float yaw = Float.parseFloat(to[3]); s.moveTo(tx, origin.y, tz, yaw, 0); s.setYBodyRot(yaw); s.setYHeadRot(yaw); } }); continue; } // me:x:z and she:x:z:yaw, from the middle
            if (sewn && List.of("arrival", "name", "close").contains(what)) { server(p -> { if (what.equals("arrival")) com.bleachmod.server.world.SewnWorldService.arrive(p); else if (what.equals("name")) com.bleachmod.server.world.SewnWorldService.name(p); else com.bleachmod.server.world.SewnWorldService.reset(p); }); continue; }
            if (what.startsWith("glyph")) { int k = what.charAt(5) - '0'; com.bleachmod.client.ground.GroundGlyph.warn(new com.bleachmod.common.network.s2c.AreaWarningS2C(9000 + k, what.length() > 6 ? mc.player.getId() : 0, k % 7, com.bleachmod.common.visual.WarningArea.circle(k == 7 ? 35 : 3), origin.add(0, 0, 6), k == 7 ? 1.2F : -1, .9F, 26, 0, 0, what.length() <= 6)); continue; }
            if (what.equals("name")) { server(p -> LogUtils.getLogger().info("FLUXO name {}", com.bleachmod.server.world.MirrorWorldPlaces.name(p))); continue; }
            if (what.equals("arrive")) { server(p -> { var d = PlayerCapability.get(p).orElse(null); com.bleachmod.server.world.InnerWorldService.leave(p, d); com.bleachmod.server.world.MirrorWorldPlaces.visit(p); }); continue; }
            if (what.equals("walk")) { LATER_WALK = age + 12; continue; } // our player walks off for a moment
            if (what.equals("flow")) { var target = mc.level.getEntity(TARGETS.get(0).getId()); FlowClient.cast(new com.bleachmod.common.network.s2c.FlowCastS2C(mc.player.getId(), 0, target.getId(), target.position().add(0, 1.1, 0), 7, 0)); continue; } // the look alone: no damage
            if (what.equals("screen")) { mc.setScreen(new com.bleachmod.client.comfort.VisualComfortScreen(null)); continue; }
            if (what.equals("screenAccess")) { mc.setScreen(new net.minecraft.client.gui.screens.AccessibilityOptionsScreen(null, mc.options)); continue; }
            if (spirits(c)) { var stance = com.bleachmod.entity.ZanpakutoSpiritEntity.Stance.byId(what); if (stance != null) server(p -> TARGETS.forEach(s -> { if (s instanceof com.bleachmod.entity.ZanpakutoSpiritEntity spirit) spirit.setStance(stance); })); continue; }
            if (what.equals("hide") || what.equals("show")) { server(p -> NozarashiTechniqueService.showEyepatch(p, what.equals("show"))); continue; } // the choice of the player about the eyepatch
            if (what.equals("away")) { mc.player.getInventory().selected = (mc.player.getInventory().selected + 1) % 9; continue; } // the sword stays with him, out of his hand
            if (what.equals("stun")) { server(p -> { var g = PlayerCapability.get(p).orElse(null).getGuard(); g.reset(); g.request(p.level().getGameTime()); g.absorb(1e6F); }); continue; } // the guard breaks: stunned
            if (what.equals("slay")) { server(p -> { TARGETS.get(0).kill(); TARGETS.get(1).discard(); }); continue; } // one dies and another is gone
            if (what.equals("seal")) { server(p -> { PlayerCapability.get(p).orElse(null).getCharacter().setActiveForm("zanpakuto", "sealed"); SyncHelper.appearance(p); }); continue; }
            if (what.equals("trio")) { server(p -> { var d = PlayerCapability.get(p).orElse(null); d.getStatus().clearCooldowns(); d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu()); HyorinmaruTechniqueService.executeSlot(p, d, 1); }); continue; } // the three of the Bankai, which no slot reaches today
            if (what.equals("preparo")) { server(p -> FlameArtService.prepares(true)); continue; } // R-1: the next Taimatsu gets ready for four ticks before it hurts
            if (what.equals("drain")) { server(p -> PlayerCapability.get(p).orElse(null).getResources().setCurrentReiatsu(0)); continue; }
            if (what.equals("wound")) { server(p -> p.setHealth(6)); continue; } // something to heal
            if (what.equals("die")) { server(p -> { p.setInvulnerable(false); p.kill(); }); continue; }
            if (what.equals("rise")) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); mc.player.setDeltaMovement(0, .55, .25); continue; }
            if (what.equals("cancel")) { FlowClient.task(com.bleachmod.common.network.s2c.FlowTaskS2C.cancel(mc.player.getId())); continue; }
            if (what.equals("s3") && c.id.equals("senbonzakura") && c.form.equals("bankai")) { // the swords of more casters: the look alone
                for (int k = 0; k < Math.min(casts, CROWD.size()); k++) { var from = CROWD.get(k); com.bleachmod.client.particle.SenkeiSwords.accept(new com.bleachmod.common.network.s2c.SenkeiS2C(from.getId(), t < 25 ? com.bleachmod.common.network.s2c.SenkeiS2C.STAND : com.bleachmod.common.network.s2c.SenkeiS2C.AIM, 0, from.position(), t < 25 ? List.of() : TARGETS.stream().map(net.minecraft.world.entity.Entity::getId).toList())); }
            } else if (c.id.equals("hyorinmaru") && c.form.equals("shikai")) { if (what.equals("s1")) for (int k = 0; k < Math.min(casts, CROWD.size()); k++) { var from = CROWD.get(k); com.bleachmod.client.kido.FrostArts.accept(new com.bleachmod.common.network.s2c.BladeArtS2C(800000 + ++arts, from.getId(), com.bleachmod.common.network.s2c.BladeArtS2C.DRAGON, 0, from.position(), from.position(), 0, 0, List.of())); } // its look alone
            } else if (c.id.equals("benihime")) { if (what.length() == 2 && what.startsWith("s")) for (int k = 0; k < Math.min(casts, CROWD.size()); k++) other(mc, k, what.charAt(1) - '0', age);
            } else for (int k = 0; k < Math.min(casts, CROWD.size()) && what.startsWith("s"); k++) { // the same technique from the crowd: only its look, to measure several at once
                var flow = c.form.equals("bankai") ? com.bleachmod.common.visual.FlowTimeline.PETAL_FIVE : com.bleachmod.common.visual.FlowTimeline.values()[new int[]{1, 0, 2, 3}[what.charAt(1) - '1']]; var from = CROWD.get(k); var to = mc.level.getEntity(TARGETS.get(k % TARGETS.size()).getId()); boolean aimed = flow == com.bleachmod.common.visual.FlowTimeline.PETAL_FIVE || flow == com.bleachmod.common.visual.FlowTimeline.PETAL_CUT || flow == com.bleachmod.common.visual.FlowTimeline.PETAL_STREAM;
                FlowClient.cast(new com.bleachmod.common.network.s2c.FlowCastS2C(from.getId(), flow.ordinal(), aimed ? to.getId() : -1, to.position().add(0, 1.1, 0), 11 + k, 0));
            }
            server(p -> { var d = PlayerCapability.get(p).orElse(null);
                if (what.equals("arrow")) { var from = TARGETS.get(TARGETS.size() - 1); var arrow = new net.minecraft.world.entity.projectile.Arrow(p.level(), from); var way = p.position().add(0, 1.2, 0).subtract(arrow.position()); arrow.shoot(way.x, way.y + way.horizontalDistance() * .06, way.z, 1.8F, 0); p.setInvulnerable(false); p.invulnerableTime = 0; p.level().addFreshEntity(arrow); return; } // a real one, from the last target
                if (what.equals("slash") || what.equals("punch") || what.equals("behind")) { var who = (net.minecraft.world.entity.Mob) TARGETS.get(what.equals("behind") ? TARGETS.size() - 1 : 0); who.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, what.equals("punch") ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD)); who.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); p.setInvulnerable(false); p.invulnerableTime = 0; float before = p.getHealth(); boolean hurt = who.doHurtTarget(p); LogUtils.getLogger().info("FLUXO {} hurt={} lost={} effects={}", what, hurt, before - p.getHealth(), p.getActiveEffects()); p.setHealth(p.getMaxHealth()); return; } // as the creature does it, with what it carries
                if (what.startsWith("blow")) { p.setInvulnerable(false); p.invulnerableTime = 0; p.hurt(p.damageSources().mobAttack(TARGETS.get(0)), what.length() > 4 ? Float.parseFloat(what.substring(4)) : 2); p.setInvulnerable(true); p.setHealth(p.getMaxHealth()); return; } // the target hits our player
                if (what.startsWith("b") && what.length() == 2) { for (var b : TARGETS) LogUtils.getLogger().info("FLUXO boss {} attack {} -> {}", c.name, what, ((com.bleachmod.entity.StoryBossEntity) b).beginAttack(what.charAt(1) - '0', p)); return; }
                if (what.equals("stop")) { TARGETS.forEach(b -> ((com.bleachmod.entity.StoryBossEntity) b).cancelAttack()); return; }
                if (what.startsWith("s")) { int slot = what.charAt(1) - '0';
                    d.getStatus().clearCooldowns(); d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu()); if (breath < 1) { d.getResources().fillStamina(); d.getResources().spendStamina(d.getResources().getMaxStamina() * (1 - breath)); } if (reiatsu >= 0) d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu() * reiatsu);
                    boolean q = QuincyTechniqueService.isQuincy(d);
                    if (q) QuincyTechniqueService.executeSlot(p, d, slot, 1, 0); else {
                        float r0 = d.getResources().getCurrentReiatsu(); TechniqueService.executeSlot(p, d, slot); String ok = SignatureAnimationService.snapshot(p).toString();
                        LogUtils.getLogger().info("FLUXO cast {} slot {} t={} -> {}", c.name, slot, p.level().getGameTime() - serverStart - 8, ok); }
                } else if (what.equals("release")) {
                    if (QuincyTechniqueService.isQuincy(d)) QuincyVollstandigService.toggle(p, d);
                    else { d.getCharacter().setSelectedForm("zanpakuto", c.form.equals("sealed") ? "shikai" : "bankai");
                        com.bleachmod.server.events.FormModeHandler.instantTransform(p, d); }
                } });
        }
    }

    /** What a second Benihime would be told to draw, on the same ticks as the server. */
    private record Later(int tick, com.bleachmod.common.network.s2c.BenihimeArtS2C message) { }
    private static final List<Later> LATER = new ArrayList<>(); private static final int[] NETS = new int[32]; private static int arts = 1_000_000;
    private static void other(Minecraft mc, int k, int slot, int age) {
        var who = CROWD.get(k); int id = who.getId(), art = ++arts; var from = who.position().add(0, 1, 0); var ids = TARGETS.stream().limit(16).map(net.minecraft.world.entity.Entity::getId).toList(); var middle = TARGETS.isEmpty() ? from.add(0, -1, 9) : TARGETS.get(0).position().add(1.5 * k + 1.5, 0, 1);
        java.util.function.BiConsumer<Integer, com.bleachmod.common.network.s2c.BenihimeArtS2C> at = (t, m) -> LATER.add(new Later(age + t, m));
        if (slot == 1) { at.accept(1, art(art, id, 0, 1, from, from.add(0, 0, 14), 0, List.of())); at.accept(12, art(art, id, 8, 12, from, from.add(0, 0, 14), 0, List.of())); }
        else if (slot == 2) { at.accept(1, art(art, id, 4, 1, who.position(), who.position(), 24, List.of())); at.accept(81, art(art, id, 8, 80, who.position(), who.position(), 0, List.of())); }
        else if (slot == 3) { NETS[k] = art; at.accept(1, art(art, id, 1, 1, who.position(), middle, 10, List.of())); at.accept(20, art(art, id, 2, 0, who.position(), middle, 10, ids)); }
        else if (NETS[k] != 0) { at.accept(1, art(NETS[k], id, 3, 1, who.position(), middle, 7.6F, ids)); at.accept(16, art(NETS[k], id, 7, 16, who.position(), middle, 7.6F, ids)); NETS[k] = 0; }
        else { at.accept(1, art(art, id, 5, 1, from, from.add(0, 0, 16), 0, List.of())); for (int t : new int[]{8, 18, 28}) at.accept(t, art(art, id, 6, t, from, from.add(0, 0, 16), 0, ids.subList(0, Math.min(2, ids.size())))); at.accept(29, art(art, id, 8, 28, from, from.add(0, 0, 16), 0, List.of())); }
    }
    private static com.bleachmod.common.network.s2c.BenihimeArtS2C art(int id, int owner, int task, int age, Vec3 from, Vec3 to, float size, List<Integer> targets) { return new com.bleachmod.common.network.s2c.BenihimeArtS2C(id, owner, task, age, from, to, size, targets); }
    /** The target whose eyes the camera stands at, or -1. */ private static int eyes = -1; /** Degrees the camera leans to a side, as in the scenes that shake it. */ private static float roll;
    private static float pitch = 4; private static boolean walking, strolling, rough; private static int casts, bosses, foes = -1, victims;
    /** That many targets around our player, the first one straight ahead. */
    private static boolean night, indoors, line, turn, forms; private static String block = "";
    /** Eight blocks to each side and seven high, with lamps. */
    private static void hall(net.minecraft.server.level.ServerLevel l, int x, int z) {
        for (int a = -9; a <= 9; a++) for (int b = -9; b <= 13; b++) for (int h = 0; h <= 7; h++) if (Math.abs(a) == 9 || b == -9 || b == 13 || h == 7) l.setBlock(new BlockPos(x + a, -60 + h, z + b), (h == 7 && Math.floorMod(a, 4) == 0 && Math.floorMod(b, 4) == 0 ? net.minecraft.world.level.block.Blocks.SEA_LANTERN : net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS).defaultBlockState(), 2);
    }
    /** Two files, all of them on the way of a dash. */
    private static double[][] file(int n) { var at = new double[n][]; for (int i = 0; i < n; i++) at[i] = new double[]{i % 2 == 0 ? -.8 : .8, 2.5 + 12.5 * i / (n - 1)}; return at; }
    private static double[][] ring(int n, double r) { var at = new double[n][]; for (int i = 0; i < n; i++) { double a = Math.PI * 2 * i / n, d = i % 2 == 0 ? r : r + 3; at[i] = new double[]{Math.sin(a) * d, Math.cos(a) * d}; } return at; }
    /** Zanpakuto spirits: the case is called for "spirit_senbonzakura", "spirit_benihime" or "spirit_both", the actions are their stances, and the camera may be orbit/angle/radius/height/aim[/degrees per tick], around the first of them. */
    private static boolean spirits(Case c) { return c.id.startsWith("spirit_"); }
    private static void spirits(net.minecraft.server.level.ServerLevel l, Case c, double x, double y, double z) {
        for (int k = 0; k < Math.max(1, bosses); k++) for (var type : List.of(com.bleachmod.registry.ModEntities.SPIRIT_SENBONZAKURA.get(), com.bleachmod.registry.ModEntities.SPIRIT_BENIHIME.get())) {
            if (!c.id.endsWith("both") && !net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(type).getPath().equals(c.id)) continue; var e = type.create(l);
            e.setPos(x + aside + TARGETS.size() * 2.4, y, z + c.dist); e.setYRot(facing); e.setYHeadRot(facing); e.setYBodyRot(facing); e.setUUID(new UUID(4, 40 + TARGETS.size())); l.addFreshEntity(e); TARGETS.add(e);
        }
    }
    /** While measuring: every spirit and one common character are drawn once more by the same call, before the game draws them, so that this is the drawing that moves hair and cloth. "sem envio" leaves out handing the buffer to the card. */
    @SubscribeEvent public static void weigh(net.minecraftforge.client.event.RenderLevelStageEvent e) {
        if (csv == null || run == null || !spirits(run) || e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return;
        var mc = Minecraft.getInstance(); var eye = e.getCamera().getPosition(); var buffers = mc.renderBuffers().bufferSource();
        for (var who : mc.level.entitiesForRendering()) if (who instanceof com.bleachmod.entity.ZanpakutoSpiritEntity || who instanceof com.bleachmod.entity.StoryRenjiEntity) weigh(who, mc.getEntityRenderDispatcher().getRenderer(who), e, eye, buffers);
    }
    private static <T extends net.minecraft.world.entity.Entity> void weigh(T who, net.minecraft.client.renderer.entity.EntityRenderer<? super T> renderer, net.minecraftforge.client.event.RenderLevelStageEvent e, Vec3 eye, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers) {
        var pose = e.getPoseStack(); var at = who.getPosition(e.getPartialTick()).subtract(eye); pose.pushPose(); pose.translate(at.x, at.y, at.z); long[] sent = {0}; long began = System.nanoTime();
        renderer.render(who, who.getYRot(), e.getPartialTick(), pose, type -> { long asked = System.nanoTime(); var b = buffers.getBuffer(type); sent[0] += System.nanoTime() - asked; return b; }, 0xF000F0); long all = System.nanoTime() - began; pose.popPose();
        csv.println("corpo " + run.name + "/" + net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(who.getType()).getPath() + "," + all + "," + sent[0]);
    }
    /** mirror=reflect|plain|ground: the case happens on the avenue, high in the air, or on a floor of stone in its place. The camera may be stage/x/y/z/x/y/z[/blocks per tick ahead], from the middle of the floor: the eye and what it looks at. */
    private static String mirror = ""; private static final int STAGE = 200;
    /** inner=true: the case happens in the inner world of Senbonzakura. "arrive" comes in again, "name" lets the name be heard. tour=true: our player walks ahead and looks around, up and into the water. Actions fwdN, runN, sneakN and sideN move our player for N ticks; jump and blink. */
    private static boolean inner, tour; private static long tickBegan;
    private static volatile int serverTicks;
    @SubscribeEvent public static void serverTicked(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END) serverTicks++; }
    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent e) { if (!enabled() || !BENCH || run == null || pipe == null) return; if (e.phase == TickEvent.Phase.START) tickBegan = System.nanoTime(); else { long ns = System.nanoTime() - tickBegan; synchronized (SERVER_NS) { SERVER_NS.add(ns); } } }
    private static final List<Long> SERVER_NS = new ArrayList<>();
    /** sewn=true: the case happens in the inner world of Benihime, looking north; actions arrival, name, close, goN (walk N ticks), me:x:z and she:x:z:yaw. The camera counts from the middle of the place. */
    private static boolean sewn;
    private static boolean reduced;
    private static float aside, facing; private static boolean fast;
    private static String mob = "minecraft:husk", skin = ""; private static boolean snow, free; private static boolean soil, /** With soil: grass and flowers grow on it. */ plants, shield, abreast; private static float reiatsu = -1, breath = 1; private static int life = 2000;
    private static net.minecraft.world.entity.Mob target(net.minecraft.server.level.ServerLevel l) {
        var made = (net.minecraft.world.entity.Mob) EntityType.byString(mob).orElseThrow(() -> new IllegalArgumentException("mob=" + mob)).create(l);
        if (made instanceof net.minecraft.world.entity.monster.Slime slime) slime.setSize(3, true);
        return made;
    }
    /** A made-up player whose default skin has the model asked for. */
    private static UUID crowdId(int i) {
        String model = skin.equals("slim") ? "slim" : "default"; int k = i;
        while (!skin.isEmpty() && !net.minecraft.client.resources.DefaultPlayerSkin.getSkinModelName(new UUID(77, k)).equals(model)) k += 100;
        return new UUID(77, k);
    }
    private static Vec3[] orbit(String cam, Vec3 o, double t, float partial) {
        var a = cam.split("/"); double angle = Math.toRadians(Double.parseDouble(a[1]) + (a.length > 5 ? Double.parseDouble(a[5]) * t : 0)), r = Double.parseDouble(a[2]); var level = Minecraft.getInstance().level;
        var who = TARGETS.isEmpty() ? null : level.getEntity(TARGETS.get(0).getId()); var at = who == null || a.length > 6 ? o.add(aside, 0, run.dist) : who.getPosition(partial);
        return new Vec3[]{at.add(Math.sin(angle) * r, Double.parseDouble(a[3]), Math.cos(angle) * r), at.add(0, Double.parseDouble(a[4]), 0)};
    }
    private static final List<String> BOSSES = List.of("menos", "fisher", "renji"); // attacks are b1, b2, b3 and b4, on our player
    /** The target walks across, at the speed of a zombie, and our player keeps looking at it. */
    private static void stroll(Minecraft mc, int age) {
        server(p -> { if (TARGETS.isEmpty()) return; var t = TARGETS.get(0); double x = origin.x + 2.4 * Math.sin(age * .055); int top = -60; while (!p.serverLevel().getBlockState(new BlockPos((int) Math.floor(x), top, (int) Math.floor(t.getZ()))).isAir()) top++; t.teleportTo(x, Math.max(t.getY(), top), t.getZ()); if (rough && !t.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)) t.setPos(x, top, t.getZ()); });
        if (TARGETS.isEmpty() || !(mc.level.getEntity(TARGETS.get(0).getId()) instanceof LivingEntity t)) return; var way = t.getEyePosition().subtract(mc.player.getEyePosition()); mc.player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z))); mc.player.setXRot((float) -Math.toDegrees(Math.atan2(way.y - .4, way.horizontalDistance())));
    }
    /** Steps and holes between both fighters. */
    private static void ruin(net.minecraft.server.level.ServerLevel l, int x, int z) {
        var r = new Random(3); for (int dx = -9; dx <= 9; dx++) for (int dz = 2; dz <= 15; dz++) { double k = r.nextDouble(), hill = 1.1 * Math.sin(dx * .55 + 1) + 1.1 * Math.sin(dz * .5) + k * .8; int up = hill > 2.2 && dz > 9 ? 2 : hill > .7 ? 1 : 0; if (Math.abs(dx) < 2 && dz < 4) up = 0;
            for (int h = 0; h < up; h++) l.setBlock(new BlockPos(x + dx, -60 + h, z + dz), (h == up - 1 ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : net.minecraft.world.level.block.Blocks.DIRT).defaultBlockState(), 2); if (hill < -1.6) l.setBlock(new BlockPos(x + dx, -61, z + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); }
    }
    private static int crowd; private static final List<net.minecraft.client.player.RemotePlayer> CROWD = new ArrayList<>();
    private static void crowd(Minecraft mc) {
        CROWD.forEach(p -> mc.level.removeEntity(p.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED)); CROWD.clear();
        for (int i = 0; i < crowd; i++) {
            var p = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(crowdId(i), "Crowd" + i)); int id = 900000 + i; p.setId(id); p.setPos(origin.x + 1.8 * (i + 1), origin.y, origin.z); p.xo = p.xOld = p.getX(); p.yo = p.yOld = p.getY(); p.zo = p.zOld = p.getZ();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, mc.player.getMainHandItem().copy()); PlayerCapability.get(p).ifPresent(d -> { d.getCharacter().setActiveForm("zanpakuto", run.form); if (forms) { d.getCharacter().bindZanpakuto("senbonzakura"); d.getCharacter().setSenbonBlade(2); } }); mc.level.addPlayer(id, p); CROWD.add(p);
        }
    }
    /** The crowd repeats the swing of our player. */
    public static void swung(net.minecraft.client.player.AbstractClientPlayer who, String animation, net.bettercombat.logic.AnimatedHand hand, float length, float upswing) {
        if (who == Minecraft.getInstance().player) for (var p : CROWD) ((net.bettercombat.client.animation.PlayerAttackAnimatable) p).playAttackAnimation(animation, hand, length, upswing);
    }
    private static final List<LivingEntity> TARGETS = new ArrayList<>();
    private static void prepare(ServerPlayer p, Case c, int i) {
        PlayerCapability.get(p).ifPresent(d -> { if (d.getInnerWorld().inside()) com.bleachmod.server.world.InnerWorldService.leave(p, d); });
        var l = p.serverLevel();
        TARGETS.forEach(net.minecraft.world.entity.Entity::discard); TARGETS.clear();
        SenbonzakuraTechniqueService.cancel(p); SignatureAnimationService.cancel(p); ReleaseAnimationService.cancel(p); RyujinTechniqueService.cancel(p); FlameArtService.prepares(false);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        int x = 200 + i * 160, z = 0; int y = -60;
        p.teleportTo(l, x + .5, y, z + .5, 0, 4); p.setDeltaMovement(Vec3.ZERO);
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) l.getChunk((x >> 4) + cx, cz);
        // Stage: stone court, a low wall and trees, for scale and parallax.
        var r = new Random(7);
        for (int dx = -22; dx <= 22; dx++) for (int dz = -14; dz <= 34; dz++) {
            double k = r.nextDouble();
            var b = Math.abs(dx) % 11 == 0 || (dz + 14) % 12 == 0 ? net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE : k < .75 ? net.minecraft.world.level.block.Blocks.STONE_BRICKS : k < .9 ? net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS : net.minecraft.world.level.block.Blocks.ANDESITE;
            l.setBlock(new BlockPos(x + dx, -61, z + dz), b.defaultBlockState(), 2);
        }
        for (int dx = -22; dx <= 22; dx++) for (int h = 0; h < 4; h++) for (int dz : new int[]{34}) l.setBlock(new BlockPos(x + dx, -60 + h, z + dz), (h == 3 ? net.minecraft.world.level.block.Blocks.DARK_OAK_SLAB : dx % 5 == 0 ? net.minecraft.world.level.block.Blocks.DARK_OAK_LOG : net.minecraft.world.level.block.Blocks.WHITE_TERRACOTTA).defaultBlockState(), 2);
        for (int dz = -14; dz <= 34; dz++) for (int h = 0; h < 4; h++) for (int dx : new int[]{22}) l.setBlock(new BlockPos(x + dx, -60 + h, z + dz), (h == 3 ? net.minecraft.world.level.block.Blocks.DARK_OAK_SLAB : dz % 5 == 0 ? net.minecraft.world.level.block.Blocks.DARK_OAK_LOG : net.minecraft.world.level.block.Blocks.WHITE_TERRACOTTA).defaultBlockState(), 2);
        if (rough) ruin(l, x, z);
        if (snow) for (int dx = -22; dx < 22; dx++) for (int dz = -14; dz < 34; dz++) { l.setBlock(new BlockPos(x + dx, -61, z + dz), net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState(), 2); if (dx > 0) l.setBlock(new BlockPos(x + dx, -60, z + dz), net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState(), 2); }
        for (int a = -3; a <= 3 && !block.isEmpty() && !block.equals("low") && !block.equals("behind"); a++) for (int b = 0; b < 3; b++) l.setBlock(block.equals("wall") ? new BlockPos(x + a, -60 + b, z + 6) : block.equals("roof") ? new BlockPos(x + a, -58, z + b - 1) : new BlockPos(x + a, -60, z + 6 + b), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2);
        for (int a = -13; a <= 13 && block.equals("low"); a++) for (int b = -4; b <= 24; b++) l.setBlock(new BlockPos(x + a, -57, z + b), net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2);
        for (int a = -5; a <= 5 && block.equals("behind"); a++) for (int b = 0; b < 5; b++) l.setBlock(new BlockPos(x + a, -60 + b, z - 3), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2);
        if (soil) for (int dx = -14; dx <= 14; dx++) for (int dz = -8; dz <= 20; dz++) for (int dy = 0; dy < 4; dy++) l.setBlock(new BlockPos(x + dx, -61 - dy, z + dz), (dy == 0 ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : dy == 1 ? net.minecraft.world.level.block.Blocks.DIRT : net.minecraft.world.level.block.Blocks.STONE).defaultBlockState(), 2);
        if (soil && plants) for (int dx = -14; dx <= 14; dx++) for (int dz = -8; dz <= 20; dz++) { int k = Math.floorMod(dx * 31 + dz * 57 + dx * dz * 7, 11); if (k < 6) l.setBlock(new BlockPos(x + dx, -60, z + dz), (k == 0 ? net.minecraft.world.level.block.Blocks.POPPY : k == 1 ? net.minecraft.world.level.block.Blocks.OXEYE_DAISY : k == 2 ? net.minecraft.world.level.block.Blocks.FERN : net.minecraft.world.level.block.Blocks.GRASS).defaultBlockState(), 2); }
        cmd(p, "time set " + (night ? 18000 : 1800)); if (indoors) hall(l, x, z);
        for (int[] t : new int[][]{{-14, 40}, {-4, 42}, {9, 39}, {18, 41}, {28, 30}, {29, 18}, {27, 5}, {30, -8}})
            cmd(p, "place feature minecraft:" + (t[0] % 2 == 0 ? "spruce" : "oak") + " " + (x + t[0]) + " -60 " + (z + t[1]));
        for (var e : l.getEntities(p, p.getBoundingBox().inflate(70))) if (!(e instanceof net.minecraft.world.entity.player.Player)) e.discard();
        var d = PlayerCapability.get(p).orElse(null);
        String who = p.getGameProfile().getName();
        boolean boss = BOSSES.contains(c.id), spirit = spirits(c); String kit = spirit && c.id.endsWith("benihime") ? "benihime" : boss || spirit ? "senbonzakura" : c.id; if (c.id.equals("quincy")) {
            cmd(p, "bleachdev kit quincy");
            QuincyVollstandigService.stop(p, d); d.getQuincy().grantVollstandig();
        } else {
            if (QuincyTechniqueService.isQuincy(d)) cmd(p, "bleachdev kit shinigami " + kit);
            cmd(p, "bleachdev bankai " + who + " " + kit);
            for (String f : List.of("sealed", "shikai", "bankai")) { d.getCharacter().unlockForm(f); d.getCharacter().setMastery("zanpakuto", f, 100); }
            d.getCharacter().grantOwnedKit(); d.getCharacter().preserveLegacyTechniques();
            d.getCharacter().setActiveForm("zanpakuto", c.form); d.getCharacter().setSelectedForm("zanpakuto", c.form);
            if (c.id.equals("senbonzakura") && c.form.equals("sealed")) { d.getSkills().registerOrUpdate("shunpo", 5); d.getSkills().setSkillLevel("shunpo", 1); } // the Senka goes through only for who learned it
        }
        cmd(p, "bleachdev reiatsu free"); cmd(p, "bleachdev cooldowns clear");
        d.getStatus().clearCooldowns(); d.getResources().setCurrentReiatsu(d.getResources().getMaxReiatsu());
        p.setHealth(p.getMaxHealth()); p.removeAllEffects(); p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, shield ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD) : net.minecraft.world.item.ItemStack.EMPTY);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(boss ? 400 : 20); p.setHealth(p.getMaxHealth()); p.setInvulnerable(!boss);
        if (boss) for (int k = 0; k < Math.max(1, bosses); k++) { // four of them attack at once to measure the cost
            var type = c.id.equals("menos") ? com.bleachmod.registry.ModEntities.STORY_MENOS.get() : c.id.equals("fisher") ? com.bleachmod.registry.ModEntities.STORY_GRAND_FISHER.get() : com.bleachmod.registry.ModEntities.STORY_RENJI_KARAKURA.get(); var e = (com.bleachmod.entity.StoryBossEntity) type.create(l);
            if (c.id.equals("renji")) { var tag = e.saveWithoutId(new net.minecraft.nbt.CompoundTag()); tag.putInt("StoryBossPhase", 2); e.load(tag); } double bx = x + .5 + (k % 2 == 0 ? k : -k - 1) * 1.6; int top = y; while (!l.getBlockState(new BlockPos((int) Math.floor(bx), top, (int) Math.floor(z + .5 + c.dist))).isAir()) top++;
            e.setPos(bx, top, z + .5 + c.dist); e.goalSelector.removeAllGoals(g -> true); e.targetSelector.removeAllGoals(g -> true); e.setYRot(180); e.setYHeadRot(180); e.setYBodyRot(180); l.addFreshEntity(e); TARGETS.add(e);
        }
        if (spirit) spirits(l, c, x + .5, y, z + .5);
        if (spirit && BENCH) { var e = com.bleachmod.registry.ModEntities.STORY_RENJI_KARAKURA.get().create(l); e.setPos(x + .5 + aside - 2.4, y, z + .5 + c.dist); e.setNoAi(true); e.setInvulnerable(true); l.addFreshEntity(e); TARGETS.add(e); } // the common character
        if (!c.cast.startsWith("release") && !boss && !spirit) {
            double z0 = c.dist;
            for (double[] t : c.cast.startsWith("combo") ? new double[][]{{0, 2.2}} : line ? victims > 3 ? file(victims) : new double[][]{{0, 3}, {0, 9}, {0, 15}} : abreast ? new double[][]{{.25, z0}, {-1.9, z0 - .2}, {2, z0 + .2}} : foes < 0 ? new double[][]{{0, z0}, {-2.6, z0 + 2.2}, {2.4, z0 + 1.4}} : ring(foes, z0)) { if (TARGETS.size() >= victims) break;
                var h = target(l); int top = y; while (!l.getBlockState(new BlockPos((int) Math.floor(x + .5 + t[0]), top, (int) Math.floor(z + .5 + t[1]))).isAir()) top++; h.setPos(x + .5 + t[0], top, z + .5 + t[1]); if (free) { h.goalSelector.removeAllGoals(g -> true); h.targetSelector.removeAllGoals(g -> true); } else h.setNoAi(true); h.setPersistenceRequired(); h.setSilent(true);
                h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(life); h.setHealth(life); h.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.6);
                h.setYRot(180); h.setYHeadRot(180); h.setYBodyRot(180); l.addFreshEntity(h); TARGETS.add(h);
            }
            for (int k = 3; foes < 0 && k < victims; k++) { // a crowd in front, up to twenty blocks away, inside the court
                var h = target(l); double a = k * 2.399963, far = 5 + 15 * Math.sqrt((k - 2.5) / 24); h.setPos(x + .5 + Math.sin(a) * far * .9, y, z + .5 + 6 + Math.cos(a) * far * .8); h.setNoAi(true); h.setPersistenceRequired(); h.setSilent(true);
                h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(life); h.setHealth(life); l.addFreshEntity(h); TARGETS.add(h);
            }
        }
        SyncHelper.full(p); SyncHelper.appearance(p); SyncHelper.progression(p);
        if (!mirror.isEmpty()) { var middle = new BlockPos(x, STAGE, z); long began = System.nanoTime(); com.bleachmod.common.world.mirror.MirrorStage.now(l, middle, mirror.equals("reflect"), true); LogUtils.getLogger().info("FLUXO mirror {} built in {} ms, blocks above, below and in all {} {} {}", mirror, (System.nanoTime() - began) / 1e6, com.bleachmod.common.world.mirror.MirrorAvenue.build(true).stream().filter(q -> q.at().getY() > 0).count(), com.bleachmod.common.world.mirror.MirrorAvenue.build(true).stream().filter(q -> q.at().getY() < 0).count(), com.bleachmod.common.world.mirror.MirrorAvenue.build(true).size());
            if (mirror.equals("ground")) for (var part : com.bleachmod.common.world.mirror.MirrorAvenue.build(false)) if (part.at().getY() == 0) l.setBlock(middle.offset(part.at()), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            double up = STAGE + 1 - y; p.teleportTo(l, x + .5, STAGE + 1, z + .5, 0, 4); for (var t : TARGETS) t.teleportTo(t.getX(), t.getY() + up, t.getZ()); }
        origin = new Vec3(x + .5, mirror.isEmpty() ? y : STAGE + 1, z + .5);
        if (inner) {
            long began = System.nanoTime(); d.getStatus().refreshCombat(0); var got = com.bleachmod.server.world.InnerWorldService.enter(p, d, "senbonzakura"); origin = p.position(); LogUtils.getLogger().info("FLUXO inner world {} in {} ms", got, (System.nanoTime() - began) / 1e6);
            for (var t : TARGETS) t.discard(); TARGETS.clear(); if (spirit) spirits(p.serverLevel(), c, origin.x, origin.y, origin.z);
        }
        if (sewn) { if (d.getInnerWorld().inside()) com.bleachmod.server.world.InnerWorldService.leave(p, d); LogUtils.getLogger().info("FLUXO sewn {}", com.bleachmod.server.world.InnerWorldService.enter(p, d, "benihime")); origin = Vec3.atBottomCenterOf(com.bleachmod.server.world.InnerWorldService.visitCenter(d.getInnerWorld().session())); }
        prepared = true;
    }

    private static void begin() {
        com.bleachmod.client.kido.FlameArts.reset();
        var mc = Minecraft.getInstance(); int w = mc.getMainRenderTarget().width, h = mc.getMainRenderTarget().height;
        try {
            Path out = Path.of(System.getProperty("bleachmod.fluxoQaOut")); Files.createDirectories(out);
            if (BENCH) { csv = new PrintWriter(new BufferedWriter(new FileWriter(out.resolve("frames.csv").toFile(), true))); pipe = OutputStream.nullOutputStream(); } else {
            encoder = new ProcessBuilder("ffmpeg", "-nostdin", "-loglevel", "error", "-f", "rawvideo", "-pixel_format", "rgba", "-video_size", w + "x" + h,
                    "-framerate", "" + FPS, "-i", "pipe:0", "-an", "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-pix_fmt", "yuv420p", "-y", out.resolve(run.name + ".mp4").toString())
                    .redirectError(out.resolve(run.name + ".log").toFile()).start();
            FluxoSound.begin(out.resolve(run.name + ".pcm")); pipe = new BufferedOutputStream(encoder.getOutputStream(), 1 << 20); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        server(p -> { for (var e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(70))) if (!(e instanceof net.minecraft.world.entity.player.Player) && !TARGETS.contains(e)) e.discard(); });
        serverStart = mc.level.getGameTime(); startTick = com.bleachmod.client.impact.ImpactClock.ticks(); LogUtils.getLogger().info("FLUXO begin {}", startTick); LATER.clear(); Arrays.fill(NETS, 0); crowd(mc); lastTick = -1; frame = 0; clockOn();
    }
    private static void end() {
        clockOff();
        try { pipe.close(); if (BENCH) { synchronized (SERVER_NS) { SERVER_NS.forEach(ns -> csv.println("tick " + run.name + "," + ns)); SERVER_NS.clear(); } csv.close(); csv = null; } else { encoder.waitFor(); FluxoSound.end(Path.of(System.getProperty("bleachmod.fluxoQaOut")).resolve(run.name + ".mp4"), run.name); } } catch (Exception e) { LogUtils.getLogger().error("FLUXO enc", e); }
        pipe = null; var mc = Minecraft.getInstance(); mc.options.keyAttack.setDown(false); mc.options.keyUse.setDown(false); mc.options.keyUp.setDown(false); mc.options.keyLeft.setDown(false); mc.options.keySprint.setDown(false); mc.options.keyShift.setDown(false); mc.options.keyJump.setDown(false);
        LogUtils.getLogger().info("FLUXO end {} frames={} lost={}", run.name, frame, TARGETS.stream().map(t -> life - t.getHealth()).toList());
        if (inner) LogUtils.getLogger().info("FLUXO place {}: slowest slice {} ms, slowest pair {} ms", run.name, com.bleachmod.server.world.MirrorWorldPlaces.slowestSliceNs / 1e6, com.bleachmod.server.world.MirrorWorldPlaces.slowestPairNs / 1e6);
        LogUtils.getLogger().info("FLUXO walked {} blocks={}", run.name, String.format(Locale.ROOT, "%.2f", Math.hypot(mc.player.getX() - origin.x, mc.player.getZ() - origin.z)));
        if (mc.screen != null) mc.setScreen(null);
        run = null; wait = 0;
    }

    private static PrintWriter csv; private static long painting;
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e) {
        if (!enabled() || pipe == null) return;
        if (e.phase == TickEvent.Phase.START) { if (csv != null) { org.lwjgl.opengl.GL11.glFinish(); painting = System.nanoTime(); } return; }
        if (csv != null) { org.lwjgl.opengl.GL11.glFinish(); csv.println("quadro " + run.name + "," + (System.nanoTime() - painting)); if (frame++ % 60 == 0) LogUtils.getLogger().info("FLUXO chunks {} {}", run.name, Minecraft.getInstance().levelRenderer.getChunkStatistics()); }
        if (frame == 0) LogUtils.getLogger().info("FLUXO first {}", Minecraft.getInstance().level.getGameTime() + Minecraft.getInstance().getFrameTime());
        if (csv != null && sewn) csv.println("costura " + run.name + "," + com.bleachmod.client.world.sewn.SewnWorldClient.skyNs + "," + com.bleachmod.client.world.sewn.SewnWorldClient.sceneNs + "," + com.bleachmod.client.world.sewn.SewnWorldClient.quads + "," + com.bleachmod.client.world.sewn.SewnWorldClient.faces + "," + com.bleachmod.client.world.sewn.SewnWorldClient.shownKind + " " + com.bleachmod.client.world.sewn.SewnWorldClient.shownAt);
        if (csv != null && com.bleachmod.client.impact.BladeTrail.buildNs > 0) csv.println("trail " + run.name + "," + com.bleachmod.client.impact.BladeTrail.buildNs + "," + com.bleachmod.client.impact.BladeTrail.drawNs + "," + com.bleachmod.client.impact.BladeTrail.quads);
        if (csv != null && com.bleachmod.client.kido.SealedArts.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.SealedArts.costNs + "," + com.bleachmod.client.kido.SealedArts.drawNs + "," + com.bleachmod.client.kido.SealedArts.drawn);
        if (csv != null && com.bleachmod.client.kido.SteelArts.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.SteelArts.costNs + "," + com.bleachmod.client.kido.SteelArts.drawNs + "," + com.bleachmod.client.kido.SteelArts.drawn);
        if (csv != null && com.bleachmod.client.kido.FrostArts.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.FrostArts.costNs + "," + com.bleachmod.client.kido.FrostArts.drawNs + "," + com.bleachmod.client.kido.FrostArts.drawn);
        if (csv != null && com.bleachmod.client.kido.NozarashiArts.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.NozarashiArts.costNs + "," + com.bleachmod.client.kido.NozarashiArts.drawNs + "," + com.bleachmod.client.kido.NozarashiArts.drawn);
        if (csv != null && com.bleachmod.client.kido.RyujinArts.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.RyujinArts.costNs + "," + com.bleachmod.client.kido.RyujinArts.drawNs + "," + com.bleachmod.client.kido.RyujinArts.drawn);
        if (csv != null && com.bleachmod.client.kido.SteelArts.drawn > 0) csv.println("aco " + run.name + "," + com.bleachmod.client.kido.SteelArts.costNs + "," + com.bleachmod.client.kido.SteelArts.drawNs + "," + com.bleachmod.client.kido.SteelArts.drawn);
        if (csv != null && com.bleachmod.client.kido.DragonArts.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.DragonArts.costNs + "," + com.bleachmod.client.kido.DragonArts.drawNs + "," + com.bleachmod.client.kido.DragonArts.drawn);
        if (csv != null && com.bleachmod.client.kido.DaigurenBody.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.DaigurenBody.costNs + "," + com.bleachmod.client.kido.DaigurenBody.drawNs + "," + com.bleachmod.client.kido.DaigurenBody.drawn);
        if (csv != null && com.bleachmod.client.kido.FlameArts.drawn > 0) csv.println("fogo " + run.name + "," + com.bleachmod.client.kido.FlameArts.costNs + "," + com.bleachmod.client.kido.FlameArts.drawNs + "," + com.bleachmod.client.kido.FlameArts.drawn + "," + com.bleachmod.client.light.OwnLight.glowNs + "," + com.bleachmod.client.light.OwnLight.fallNs + "," + com.bleachmod.client.kido.FlameArts.airNs);
        if (csv != null && com.bleachmod.client.kido.CrescentBody.drawn > 0) csv.println("kido " + run.name + "," + com.bleachmod.client.kido.CrescentBody.costNs + "," + com.bleachmod.client.kido.CrescentBody.drawNs + "," + com.bleachmod.client.kido.CrescentBody.drawn);
        if (csv != null && com.bleachmod.client.kido.DragonArts.drawn > 0) csv.println("luz " + run.name + "," + com.bleachmod.client.light.OwnLight.shineNs + "," + com.bleachmod.client.light.OwnLight.glowNs + "," + com.bleachmod.client.light.OwnLight.fallNs);
        if (csv != null && com.bleachmod.client.particle.BenihimeArts.drawn > 0) csv.println("beni " + run.name + "," + com.bleachmod.client.particle.BenihimeArts.costNs + "," + com.bleachmod.client.particle.BenihimeArts.drawn);
        if (csv != null) { if (com.bleachmod.client.particle.HakuteikenLight.quads > 0) csv.println("haku " + run.name + "," + com.bleachmod.client.particle.HakuteikenLight.costNs + "," + com.bleachmod.client.particle.HakuteikenLight.quads); if (com.bleachmod.client.world.MirrorWorldRenderer.costNs > 0) csv.println("mundo " + run.name + "," + com.bleachmod.client.world.MirrorWorldRenderer.costNs); if (com.bleachmod.client.particle.SenkeiSwords.quads > 0) csv.println("senkei " + run.name + "," + com.bleachmod.client.particle.SenkeiSwords.costNs + "," + com.bleachmod.client.particle.SenkeiSwords.quads); com.bleachmod.client.particle.SenkeiSwords.quads = 0; if (com.bleachmod.client.model.StoryRenjiRenderer.costNs > 0) csv.println("placas " + run.name + "," + com.bleachmod.client.model.StoryRenjiRenderer.costNs); if (com.bleachmod.client.ground.GroundGlyph.burstNs > 0) csv.println("fim " + run.name + "," + com.bleachmod.client.ground.GroundGlyph.burstNs); com.bleachmod.client.model.StoryRenjiRenderer.costNs = com.bleachmod.client.ground.GroundGlyph.burstNs = 0; }
        if (csv != null && com.bleachmod.client.ground.GroundGlyph.cells > 0) csv.println("aviso-calculo " + run.name + "," + (com.bleachmod.client.ground.GroundGlyph.drawNs - com.bleachmod.client.ground.GroundGlyph.sendNs));
        if (csv != null && com.bleachmod.client.ground.GroundGlyph.cells > 0) csv.println("aviso " + run.name + "," + com.bleachmod.client.ground.GroundGlyph.drawNs + "," + com.bleachmod.client.ground.GroundGlyph.warnNs + "," + com.bleachmod.client.ground.GroundGlyph.cells + "," + java.lang.management.ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> b.getCollectionTime()).sum());
        if (csv != null && !FlowClient.CASTS.isEmpty()) csv.println(run.name + "," + (com.bleachmod.client.impact.ImpactClock.now(0) - FlowClient.CASTS.get(0).start) + "," + FlowRenderer.buildNs + "," + FlowRenderer.drawNs + "," + FlowRenderer.pieces + "," + FlowRenderer.vertices);
        var mc = Minecraft.getInstance();
        if (sewn) LogUtils.getLogger().info("FLUXO sewnframe {} {} {} {}", run.name, frame, com.bleachmod.client.world.sewn.SewnWorldClient.shownKind, com.bleachmod.client.world.sewn.SewnWorldClient.shownAt);
        if (!BENCH) try (var img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            byte[] b = new byte[img.getWidth() * img.getHeight() * 4];
            ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(img.getPixelsRGBA()); pipe.write(b); frame++;
        } catch (IOException ex) { LogUtils.getLogger().error("FLUXO pipe", ex); }
        FluxoSound.frame(1.0 / FPS);
        int done = serverTicks; long before = virtualNanos / 50_000_000L; virtualNanos += 1_000_000_000L / FPS;
        // Do not outrun the integrated server: it paces itself on the same virtual clock.
        var s = mc.getSingleplayerServer();
        if (s != null && virtualNanos / 50_000_000L != before) {
            long limit = System.nanoTime() + 400_000_000L;
            while (serverTicks == done && System.nanoTime() < limit) Thread.onSpinWait(); // the server's own count is not volatile: read from here it never changed, and every frame waited until the limit
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (!enabled() || run == null || origin == null || (run.cam.equals("native") || run.cam.equals("first"))) return;
        var mc = Minecraft.getInstance(); Vec3 o = origin; Vec3 eye, at;
        double t = pipe == null ? 0 : com.bleachmod.client.impact.ImpactClock.now((float) e.getPartialTick()) - startTick;
        if (run.cam.startsWith("stage/")) { var a = run.cam.split("/"); double far = a.length > 7 ? Double.parseDouble(a[7]) * t : 0; eye = o.add(Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]) + far); at = o.add(Double.parseDouble(a[4]), Double.parseDouble(a[5]), Double.parseDouble(a[6]) + far); } else if (run.cam.startsWith("orbit/")) { var way = orbit(run.cam, o, t, (float) e.getPartialTick()); eye = way[0]; at = way[1]; } else switch (run.cam) {
            case "side" -> { eye = o.add(-9.5, 3.2, run.dist * .5 - 1); at = o.add(0, 1.3, run.dist * .5 + .5); }
            case "track" -> { var who = mc.player.getPosition((float) e.getPartialTick()); eye = who.add(-5.2, 2.1, 2.6); at = who.add(0, 1.2, .4); }
            case "wide" -> { eye = o.add(-11, 6.5, -7); at = o.add(0, 1, run.dist * .6); }
            case "d24" -> { eye = o.add(-24, 6, 4); at = o.add(0, 1.5, 4); }
            case "d48" -> { eye = o.add(-47, 11, 4); at = o.add(0, 1.5, 4); }
            case "far" -> { eye = o.add(-17, 11, -15); at = o.add(0, 2, 4); }
            case "away" -> { eye = o.add(-34, 20, -28); at = o.add(0, 1, 4); }
            case "blade" -> { eye = o.add(11.0, 2.4, 1.6); at = o.add(13.6, 2.0, .9); }
            case "hall" -> { eye = o.add(-7.6, 5.4, -7.4); at = o.add(1, .6, 5); }
            case "hero" -> { eye = o.add(-6.0, 3.0, -1.6); at = o.add(-.1, 1.25, run.dist * .5); }
            case "duel" -> { eye = o.add(-3.4, 1.7, 1.6); at = o.add(0, 1.15, 1.5); }
            case "arena" -> { eye = o.add(-9.5, 6.8, run.dist * .5 - 4.5); at = o.add(0, .8, run.dist * .5); }
            case "rival" -> { eye = o.add(1.2, 1.62, run.dist - .8); at = o.add(0, .6, 0); }
            case "captive" -> { var held = TARGETS.isEmpty() ? null : mc.level.getEntity(TARGETS.get(0).getId()); eye = held == null ? o.add(0, 1.6, run.dist) : held.getEyePosition((float) e.getPartialTick()); at = o.add(0, 1.2, 0); if (held != null) { held.setInvisible(true); GardenRenderer.captiveView = held.getId(); } }
            case "foe" -> { eye = o.add(-2.7, 1.9, run.dist - 2.4); at = o.add(0, 1.0, run.dist); }
            case "sky" -> { eye = o.add(-11, 17, run.dist * .5 - 9); at = o.add(0, 0, run.dist * .5 + 1); }
            case "top" -> { eye = o.add(-.5, 6.2, -2.6); at = o.add(0, 0, 5.0); }
            case "close" -> { eye = o.add(-4.6, 2.2, 1.0); at = o.add(0, 1.2, 3.4); }
            case "body" -> { eye = o.add(-3.2, 1.9, 3.0); at = o.add(0, 1.05, .6); }
            case "front" -> { eye = o.add(-2.6, 1.8, 5.2); at = o.add(0, 1.4, 0); }
            default -> { eye = o.add(-4.2, 3.0, -5.2); at = o.add(.4, 1.2, run.dist * .7); } // "back"
        }
        ((CameraPositionAccessor) e.getCamera()).bleachmod$setPosition(eye);
        Vec3 v = at.subtract(eye).normalize();
        e.setYaw((float) Math.toDegrees(Math.atan2(-v.x, v.z))); e.setPitch((float) -Math.toDegrees(Math.asin(v.y))); e.setRoll(roll); ((CameraPositionAccessor) e.getCamera()).bleachmod$setRotation(e.getYaw(), e.getPitch()); // or every particle would keep facing our player's eyes
    }
}
