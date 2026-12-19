package com.bleachmod.client.hud;

import com.bleachmod.Reference;
import com.bleachmod.client.gui.JournalScreen;
import com.bleachmod.client.gui.NpcQuestScreen;
import com.bleachmod.client.gui.StoryToastManager;
import com.bleachmod.client.gui.layout.GuiLayouts;
import com.bleachmod.client.gui.layout.LayoutGeometry;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.c2s.QuestActionC2S;
import com.bleachmod.common.quest.*;
import com.bleachmod.entity.AcidwireEntity;
import com.bleachmod.entity.HollowEntity;
import com.bleachmod.entity.QuestNpcEntity;
import com.bleachmod.registry.ModEntities;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.io.File;
import java.nio.file.*;
import java.util.UUID;
import java.util.function.Consumer;

/** Opt-in model/quest demonstration in a fresh disposable real Minecraft client world. */
@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class AcidwireQaBootstrap {
    private static final String KEY=RukiaOpeningQuest.ORIHIME_KEY;
    private static final String CHAD=RukiaOpeningQuest.CHAD_KEY;
    private static final String BAIT = "shinigami_substitute:6";
    private static final String CANNON = CampaignMission.Activity.CANNON.key();
    private static boolean created;
    private static volatile boolean busy;
    private static volatile RuntimeException failure;
    private static int ticks,waiting,rukiaId,previewId,xpBefore;
    private static volatile int chadId, shopId, baitId, cannonId;
    private static UUID rukia,preview,victim,firstActor;
    private static File evidence;
    private static String capture;
    private static boolean enabled() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production && Boolean.getBoolean("bleachmod.acidwireQa")
                && Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().toString().replace('\\','/').endsWith("/run/acidwire-qa");
    }
    private static void require(boolean condition,String message) { if(!condition)throw new IllegalStateException(message); }
    private static void server(Consumer<ServerPlayer> action) {
        var mc=Minecraft.getInstance(); var id=mc.player.getUUID(); busy=true;
        mc.getSingleplayerServer().execute(()->{
            try { var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id); action.accept(p);
                com.bleachmod.server.events.QuestNavigationEvents.refresh(p); SyncHelper.full(p);
            } catch(RuntimeException error){failure=error;}finally{busy=false;}
        });
    }
    private static void action(QuestActionC2S.Action action,int npc) { NetworkHandler.sendToServer(new QuestActionC2S(action,KEY,npc)); }
    private static AcidwireEntity actor(ServerPlayer p) {
        var progress=PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")).getPlayerQuestData().getProgress(KEY);
        var entity=p.serverLevel().getEntity(progress.getEncounterActor());
        require(entity instanceof AcidwireEntity && entity.isAlive(),"Real Acidwire quest actor missing");
        return (AcidwireEntity)entity;
    }
    private static QuestNpcEntity rukia(ServerPlayer p) { return (QuestNpcEntity)p.serverLevel().getEntity(rukia); }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!enabled())return;
        var mc=Minecraft.getInstance();
        if(!created&&mc.screen instanceof TitleScreen){
            created=true; var name="Acidwire-QA-"+System.currentTimeMillis(); evidence=new File(mc.gameDirectory,"evidence/"+name);
            var rules=new GameRules(); rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null); rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);
            var settings=new LevelSettings(name,GameType.CREATIVE,false,net.minecraft.world.Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT);
            mc.getTutorial().setStep(TutorialSteps.NONE); mc.options.languageCode="pt_br"; mc.getLanguageManager().setSelected("pt_br"); mc.reloadResourcePacks();
            mc.createWorldOpenFlows().createFreshLevel(name,settings,new WorldOptions(110326,false,false),
                    registry->registry.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if(mc.player==null||!mc.hasSingleplayerServer()||!mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("Acidwire-QA-"))return;
        if(failure!=null)throw failure; if(busy)return; ticks++;
        var data=PlayerCapability.get(mc.player).orElse(null);
        boolean ready=ticks==250?data!=null&&data.getPlayerQuestData().isAccepted(KEY)
                :ticks==275||ticks==605||ticks==705?mc.screen instanceof NpcQuestScreen
                :ticks==320?data!=null&&data.getPlayerQuestData().getProgress(KEY)!=null&&data.getPlayerQuestData().getProgress(KEY).isEncounterStarted()
                :ticks==405?mc.player.isAlive()&&data!=null&&RukiaOpeningQuest.isRetryPending(data.getPlayerQuestData().getProgress(KEY))
                :ticks==470||ticks==540?data!=null&&data.getPlayerQuestData().getProgress(KEY).isEncounterStarted()
                :ticks==565?data!=null&&RukiaOpeningQuest.stage(data.getPlayerQuestData().getProgress(KEY))==2
                :ticks==650?data!=null&&data.getPlayerQuestData().isCompleted(KEY)
                :ticks==755?mc.screen instanceof NpcQuestScreen && chadId>0
                :ticks==775?data!=null&&data.getPlayerQuestData().isAccepted(CHAD)
                :ticks==825?data!=null&&RukiaOpeningQuest.isRetryPending(data.getPlayerQuestData().getProgress(CHAD))
                :ticks==940?mc.screen instanceof NpcQuestScreen && shopId>0
                :ticks==975?data!=null&&data.getPlayerQuestData().isAccepted(KonSchoolQuest.KEY)
                :ticks==1090?data!=null&&data.getPlayerQuestData().getProgress(KonSchoolQuest.KEY).isEncounterStarted()
                :ticks==1150?data!=null&&data.getPlayerQuestData().isCompleted(KonSchoolQuest.KEY)
                :ticks==1260?mc.screen instanceof NpcQuestScreen && baitId>0
                :ticks==1290?data!=null&&data.getPlayerQuestData().isAccepted(BAIT)
                :ticks==1340?data!=null&&data.getPlayerQuestData().getProgress(BAIT).isEncounterStarted()
                :ticks==1420?data!=null&&data.getPlayerQuestData().isCompleted(BAIT)
                :ticks==1470?mc.screen instanceof NpcQuestScreen && cannonId>0
                :ticks==1510?data!=null&&data.getPlayerQuestData().getProgress(CANNON)!=null
                        &&data.getPlayerQuestData().getProgress(CANNON).getSphereGauge()!=null
                :ticks==1570?data!=null&&data.getPlayerQuestData().getProgress(CANNON).getObjectiveProgress(0)==1
                :ticks==1600?data!=null&&data.getPlayerQuestData().isCompleted(CANNON):true;
        if(!ready){if(++waiting>300)throw new IllegalStateException("Acidwire QA sync timeout "+ticks);ticks--;return;}waiting=0;
        if(ticks==20){
            mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(null);
            server(p->{
                var d=PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));d.initializeShinigami();d.getPlayerQuestData().completeQuest(RukiaOpeningQuest.KEY);
                var npc=ModEntities.NPC_RUKIA.get().create(p.serverLevel());npc.moveTo(20.5,-60,.5,180,0);npc.setQuestContext("karakura_orihime");p.serverLevel().addFreshEntity(npc);rukia=npc.getUUID();rukiaId=npc.getId();
                com.bleachmod.server.events.OrihimeQuestEvents.provision(p);
                var a=ModEntities.ACIDWIRE.get().create(p.serverLevel());a.moveTo(.5,-60,.5,180,0);
                a.goalSelector.removeAllGoals(g->true);a.targetSelector.removeAllGoals(g->true);p.serverLevel().addFreshEntity(a);preview=a.getUUID();previewId=a.getId();
                p.connection.teleport(.5,-60,-10.5,0,-12);
            });
        }
        if(ticks>20&&ticks<45)mc.setScreen(null);
        if(ticks==60)capture="01-acidwire-front-idle";
        if(ticks==75)server(p->p.connection.teleport(10.5,-60,.5,90,-12));
        if(ticks==95)capture="02-acidwire-side-idle";
        if(ticks==110)server(p->p.connection.teleport(.5,-60,10.5,180,-12));
        if(ticks==125)capture="03-acidwire-rear-idle";
        if(ticks==130)server(p->{p.connection.teleport(5.5,-60,-10.5,0,-12);((AcidwireEntity)p.serverLevel().getEntity(preview)).getNavigation().moveTo(8.5,-60,.5,1);});
        if(ticks==140)capture="04-acidwire-walk";
        if(ticks==175)server(p->{
            var a=(AcidwireEntity)p.serverLevel().getEntity(preview);a.getNavigation().stop();a.moveTo(.5,-60,.5,180,0);
            var z=EntityType.HUSK.create(p.serverLevel());z.setNoAi(true);z.setPos(.5,-60,-2);p.serverLevel().addFreshEntity(z);victim=z.getUUID();
            a.setTarget(z);a.beginAttack(z);require(a.isAttacking(),"Authored attack did not start in client");p.connection.teleport(6.5,-60,-5.5,45,-12);
        });
        if(ticks==179)capture="05-acidwire-claw-windup";
        if(ticks==187)capture="06-acidwire-claw-impact";
        if(ticks==193)capture="07-acidwire-claw-recovery";
        if(ticks==215){server(p->{p.serverLevel().getEntity(preview).discard();p.serverLevel().getEntity(victim).discard();});mc.setScreen(null);action(QuestActionC2S.Action.START,-1);}
        if(ticks==250)server(p->{var n=rukia(p);p.connection.teleport(n.getX(),n.getY(),n.getZ()-2,0,0);n.mobInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND);});
        if(ticks==280)capture="08-quest-introduction";
        if(ticks==295){mc.setScreen(null);action(QuestActionC2S.Action.BEGIN,rukiaId);}
        if(ticks==320)server(p->{var a=actor(p);firstActor=a.getUUID();p.connection.teleport(a.getX(),a.getY(),a.getZ()-9,0,-12);});
        if(ticks==335)capture="09-real-acidwire-quest-boss";
        if(ticks==350)server(p->p.kill());
        if(ticks==380)mc.player.respawn();
        if(ticks==405)server(p->{var n=rukia(p);p.connection.teleport(n.getX(),n.getY(),n.getZ()-3,0,0);
            var progress=PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")).getPlayerQuestData().getProgress(KEY);
            require(progress.getObjectiveProgress(0)==1&&rukia.equals(progress.getStoryTargetUuid()),"Player death lost introduction or Rukia");
            require(p.serverLevel().getEntity(firstActor)==null,"Player death left previous Acidwire");});
        if(ticks==425)capture="10-player-respawn-combat-checkpoint";
        if(ticks==440)action(QuestActionC2S.Action.BEGIN,-1);
        if(ticks==470)server(p->{var a=actor(p);require(!firstActor.equals(a.getUUID()),"Retry reused Acidwire actor");a.hurt(p.damageSources().generic(),100000);
            RukiaOpeningQuest.recoverMissingEncounter(p);require(RukiaOpeningQuest.isRetryPending(PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability")).getPlayerQuestData().getProgress(KEY)),"Environmental death left combat limbo");});
        if(ticks==490)capture="11-environmental-death-retry";
        if(ticks==510)action(QuestActionC2S.Action.BEGIN,-1);
        if(ticks==540)server(p->{actor(p).hurt(p.damageSources().playerAttack(p),100000);xpBefore=p.totalExperience;
            var d=PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));require(RukiaOpeningQuest.stage(d.getPlayerQuestData().getProgress(KEY))==2&&!d.getPlayerQuestData().isCompleted(KEY),"Owner kill skipped return stage");
            require(!QuestAvailabilityChecker.isVisible(d,QuestRegistry.getQuest("shinigami_substitute:3")),"Chad unlocked before final dialogue");});
        if(ticks==565)capture="12-victory-return-stage";
        if(ticks==580)server(p->{var n=rukia(p);p.connection.teleport(n.getX(),n.getY(),n.getZ()-2,0,0);n.mobInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND);});
        if(ticks==610)capture="13-final-dialogue";
        if(ticks==625){mc.setScreen(null);action(QuestActionC2S.Action.BEGIN,rukiaId);}
        if(ticks==650)server(p->{var d=PlayerCapability.get(p).orElseThrow(() -> new IllegalStateException("Missing capability"));require(p.totalExperience==xpBefore,"Final dialogue must leave the reward in the journal");QuestService.claimReward(p,KEY,-1);require(p.totalExperience==xpBefore+100,"Journal claim did not give exactly100XP");
            RukiaOpeningQuest.dialogue(p,rukia(p),KEY);QuestService.claimReward(p,KEY,-1);require(p.totalExperience==xpBefore+100,"Repeated claim duplicatedXP");
            require(QuestAvailabilityChecker.isVisible(d,QuestRegistry.getQuest("shinigami_substitute:3")),"Final dialogue did not unlock Chad");});
        if(ticks==675)capture="14-quest-complete-reward";
        if(ticks==690)server(p->rukia(p).mobInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND));
        if(ticks==715)capture="15-completed-dialogue-reward-claimed";
        if(ticks==735)server(p->{
            var waypoint=QuestNpcLocations.get(p.server).resolveContext(RukiaOpeningQuest.CHAD_NPC,
                    RukiaOpeningQuest.CHAD_CONTEXT,p.serverLevel().dimension().location(),null,p.getX(),p.getY(),p.getZ());
            require(waypoint!=null && p.serverLevel().getEntity(waypoint.entityId()) instanceof QuestNpcEntity,"Chad was not provisioned after Orihime");
            var chad=(QuestNpcEntity)p.serverLevel().getEntity(waypoint.entityId());
            chadId=chad.getId();
            p.connection.teleport(chad.getX(),chad.getY(),chad.getZ()-4,0,0);
            chad.mobInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        if(ticks==760)NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.START,CHAD,chadId));
        if(ticks==780)capture="16-chad-introduction";
        if(ticks==790){mc.setScreen(null);capture="17-chad-compass";}
        if(ticks==805)NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.BEGIN,CHAD,chadId));
        if(ticks==825)server(p->{
            var quests=PlayerCapability.get(p).orElseThrow(()->new IllegalStateException("Missing capability")).getPlayerQuestData();
            require(quests.getProgress(CHAD).getObjectiveProgress(0)==1 && !quests.isCompleted(CHAD),"Chad dialogue skipped or lost the introduction");
            require(quests.getWaypoint(CHAD).entityId().equals(p.serverLevel().getEntity(chadId).getUUID()),"Compass did not keep the contextual Chad while Shrieker is pending");
        });
        if(ticks==835)capture="18-chad-combat-pending";
        if(ticks>=855) schoolStage(mc);
        if(ticks>=1170) campaignStage(mc);
    }

    private static void schoolStage(Minecraft mc) {
        String key = KonSchoolQuest.KEY;
        if (ticks == 855) {
            StoryToastManager.clear();
            mc.gui.getChat().clearMessages(false);
            // Shrieker is still pending in the bundled campaign. Set up only the prerequisite in this disposable world.
            server(p -> PlayerCapability.get(p).ifPresent(data -> data.getPlayerQuestData().completeQuest(CHAD)));
        }
        if (ticks == 925) server(p -> {
            var shop = schoolNpc(p, KonSchoolQuest.GIVER, KonSchoolQuest.SHOP);
            var school = schoolNpc(p, KonSchoolQuest.TARGET, KonSchoolQuest.SCHOOL);
            require(shop.distanceToSqr(school) > KonSchoolQuest.START_RADIUS * KonSchoolQuest.START_RADIUS,
                    "The two fallback anchors overlap the start radius");
            shopId = shop.getId();
            p.connection.teleport(shop.getX(), shop.getY(), shop.getZ()-3, 0, 0);
            shop.mobInteract(p, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        if (ticks == 945) capture = "19-urahara-offer";
        if (ticks == 955) NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.START, key, shopId));
        if (ticks == 975) { mc.setScreen(null); StoryToastManager.clear(); }
        if (ticks == 980) capture = "20-kon-school-compass";
        if (ticks == 995) mc.setScreen(new JournalScreen());
        if (ticks == 1010) require(clickJournal(mc, 140, 246), "Could not select the fourth quest in the Journal");
        if (ticks == 1018) {
            require(!clickJournal(mc, 110, 460), "Journal start was enabled at the shop");
            capture = "21-journal-away-from-school";
        }
        if (ticks == 1030) server(p -> {
            var school = schoolNpc(p, KonSchoolQuest.TARGET, KonSchoolQuest.SCHOOL);
            p.connection.teleport(school.getX(), school.getY(), school.getZ()-5, 0, 0);
        });
        if (ticks == 1040) NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.BEGIN, key, shopId));
        if (ticks == 1050) server(p -> PlayerCapability.get(p).ifPresent(data -> require(
                !data.getPlayerQuestData().getProgress(key).isEncounterStarted(), "An NPC packet started the school encounter")));
        if (ticks == 1055) capture = "22-journal-at-school";
        if (ticks == 1065) require(clickJournal(mc, 110, 460), "Journal start was disabled at the school");
        if (ticks == 1090) {
            mc.setScreen(null);
            StoryToastManager.clear();
            server(p -> {
                var target = schoolHollow(p);
                p.connection.teleport(target.getX(), target.getY(), target.getZ()-9, 0, 0);
            });
        }
        if (ticks == 1110) capture = "23-school-hollow-compass";
        if (ticks == 1125) server(p -> {
            schoolHollow(p).hurt(p.damageSources().playerAttack(p), 100000);
            PlayerCapability.get(p).ifPresent(data -> require(data.getPlayerQuestData().isCompleted(key)
                    && data.getPlayerQuestData().getWaypoint(key) == null
                    && QuestAvailabilityChecker.isVisible(data, QuestRegistry.getQuest("shinigami_substitute:5")),
                    "School victory did not clear navigation and unlock Grand Fisher"));
        });
        if (ticks == 1150) capture = "24-school-epilogue";
    }

    private static void campaignStage(Minecraft mc) {
        if (ticks == 1170) {
            StoryToastManager.clear(); mc.gui.getChat().clearMessages(false);
            server(p -> PlayerCapability.get(p).ifPresent(d -> d.getPlayerQuestData().completeQuest("shinigami_substitute:5")));
        }
        if (ticks == 1240) server(p -> {
            var uryu = schoolNpc(p, "uryuu", "karakura_isca");
            baitId = uryu.getId();
            p.connection.teleport(uryu.getX(), uryu.getY(), uryu.getZ()-3, 0, 0);
            uryu.mobInteract(p, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        if (ticks == 1265) capture = "25-uryu-offer";
        if (ticks == 1275) NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.START, BAIT, baitId));
        if (ticks == 1290) {
            mc.setScreen(null); StoryToastManager.clear();
            server(p -> {
                var quests = PlayerCapability.get(p).orElseThrow(IllegalStateException::new).getPlayerQuestData();
                require(baitActors(p).isEmpty() && quests.getWaypoint(BAIT).entityId().equals(p.serverLevel().getEntity(baitId).getUUID()),
                        "Acceptance spawned the wave or pointed at the wrong NPC");
            });
        }
        if (ticks == 1300) capture = "26-uryu-compass";
        if (ticks == 1315) NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.BEGIN, BAIT, baitId));
        if (ticks == 1340) server(p -> {
            var quests = PlayerCapability.get(p).orElseThrow(IllegalStateException::new).getPlayerQuestData();
            var wave = baitActors(p);
            var marker = quests.getWaypoint(BAIT);
            require(wave.size() == 3 && wave.stream().anyMatch(actor -> actor.getUUID().equals(marker.entityId())),
                    "The bait did not create the authored wave and compass");
            var actor = p.serverLevel().getEntity(marker.entityId());
            p.connection.teleport(actor.getX(), actor.getY(), actor.getZ()-8, 0, 0);
        });
        if (ticks == 1350) capture = "27-quincy-wave-compass";
        if (ticks == 1360) server(p -> baitActors(p).get(0).hurt(p.damageSources().playerAttack(p), 100000));
        if (ticks == 1380) { StoryToastManager.clear(); capture = "28-quincy-wave-remaining"; }
        if (ticks == 1395) server(p -> {
            baitActors(p).forEach(actor -> actor.hurt(p.damageSources().playerAttack(p), 100000));
            var data = PlayerCapability.get(p).orElseThrow(IllegalStateException::new);
            var menos = QuestRegistry.getQuest("shinigami_substitute:7");
            require(data.getPlayerQuestData().isCompleted(BAIT) && QuestAvailabilityChecker.isVisible(data, menos)
                    && StoryQuestService.pendingReason(menos) != null, "Bait victory did not unlock only the authored Menos gate");
        });
        if (ticks == 1420) capture = "29-quincy-wave-epilogue";
        if (ticks == 1445) server(AcidwireQaBootstrap::prepareCannonFixture);
        if (ticks == 1480) NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.START, CANNON, cannonId));
        if (ticks == 1495) NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.BEGIN, CANNON, cannonId));
        if (ticks == 1515 || ticks == 1525 || ticks == 1535)
            NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.SPHERE_UP, CANNON, cannonId));
        if (ticks == 1540) capture = "30-kukaku-sphere-controls";
        if (ticks == 1575) capture = "31-kukaku-launch-ready";
        if (ticks == 1585) {
            mc.setScreen(null);
            NetworkHandler.sendToServer(new QuestActionC2S(QuestActionC2S.Action.BEGIN, CANNON, cannonId));
        }
        if (ticks == 1610) capture = "32-kukaku-arrival";
        if (ticks == 1630) {
            com.mojang.logging.LogUtils.getLogger().info("Acidwire QA complete: {}. Quincy wave and cannon verified.", evidence);
            mc.stop();
        }
    }

    private static java.util.List<HollowEntity> baitActors(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(HollowEntity.class, player.getBoundingBox().inflate(48), actor -> {
            var tag = actor.getPersistentData();
            return actor.isAlive() && BAIT.equals(tag.getString(Reference.TAG_QUEST_KEY)) && tag.hasUUID(Reference.TAG_QUEST_OWNER)
                    && player.getUUID().equals(tag.getUUID(Reference.TAG_QUEST_OWNER));
        });
    }

    private static void prepareCannonFixture(ServerPlayer player) {
        var pos = player.blockPosition().offset(5, 0, 8);
        var arrival = pos.offset(18, 0, 0);
        Path root = player.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve(Reference.MOD_ID);
        try {
            var file = root.resolve("quests/shinigami_soul_society/03.json");
            var json = com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            json.getAsJsonObject("story").addProperty("dimension", "minecraft:overworld"); // The disposable QA world is flat.
            Files.writeString(file, json.toString());
            Files.writeString(root.resolve("campaign_sites.json"), "{\"" + CANNON + "\":{\"arena_radius\":5,\"arrival\":["
                    + arrival.getX() + "," + arrival.getY() + "," + arrival.getZ()
                    + "],\"sphere\":{\"low\":25,\"high\":45,\"step\":10,\"hold_ticks\":30,\"drift_ticks\":40}}}");
            QuestRegistry.loadAll(player.server);
        } catch (java.io.IOException error) { throw new IllegalStateException("Could not configure disposable cannon QA", error); }
        PlayerCapability.get(player).ifPresent(data -> {
            data.getStatus().clearCombat();
            data.getPlayerQuestData().completeQuest("shinigami_substitute:10");
            data.getPlayerQuestData().completeQuest("shinigami_soul_society:2");
        });
        var kukaku = ModEntities.NPC_KUKAKU.get().create(player.serverLevel());
        kukaku.moveTo(pos.getX()+.5, pos.getY(), pos.getZ()+.5);
        kukaku.setQuestContext("ss_canhao");
        require(player.serverLevel().addFreshEntity(kukaku), "Kūkaku QA anchor could not spawn");
        cannonId = kukaku.getId();
        player.connection.teleport(kukaku.getX(), kukaku.getY(), kukaku.getZ()-3, 0, 0);
        SyncHelper.questRegistry(player);
        kukaku.mobInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private static QuestNpcEntity schoolNpc(ServerPlayer player, String id, String context) {
        var point = QuestNpcLocations.get(player.server).resolveContext(id, context, player.level().dimension().location(),
                null, player.getX(), player.getY(), player.getZ());
        require(point != null && player.serverLevel().getEntity(point.entityId()) instanceof QuestNpcEntity,
                "Missing contextual NPC " + id + " / " + context);
        return (QuestNpcEntity) player.serverLevel().getEntity(point.entityId());
    }

    private static HollowEntity schoolHollow(ServerPlayer player) {
        var data = PlayerCapability.get(player).orElseThrow(() -> new IllegalStateException("Missing capability"));
        var quests = data.getPlayerQuestData();
        var point = quests.getWaypoint(KonSchoolQuest.KEY);
        var actor = player.serverLevel().getEntity(quests.getProgress(KonSchoolQuest.KEY).getEncounterActor());
        require(actor instanceof HollowEntity && point != null && point.entityId().equals(actor.getUUID()),
                "School HUD did not track the spawned Hollow");
        return (HollowEntity) actor;
    }

    private static boolean clickJournal(Minecraft mc, int x, int y) {
        var layout = GuiLayouts.get("journal");
        var placement = LayoutGeometry.place(layout, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        double screenX = placement.toScreenX(x), screenY = placement.toScreenY(y);
        return mc.screen instanceof JournalScreen journal && journal.mouseClicked(screenX, screenY, 0)
                && journal.mouseReleased(screenX, screenY, 0);
    }
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!enabled()||capture==null)return;
        var mc=Minecraft.getInstance();var name=capture+".png";capture=null;
        try{Files.createDirectories(evidence.toPath());Screenshot.grab(evidence,name,mc.getMainRenderTarget(),message->{});
            int attackTick=-1;boolean attacking=false;
            if(mc.level!=null&&mc.level.getEntity(previewId) instanceof AcidwireEntity a){attackTick=a.getAttackTick();attacking=a.isAttacking();}
            Files.writeString(evidence.toPath().resolve("frames.jsonl"),"{\"file\":\"screenshots/"+name+"\",\"tick\":"+ticks+",\"attackTick\":"+attackTick+",\"attacking\":"+attacking+",\"source\":\"Minecraft Screenshot.grab framebuffer\"}\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        }catch(Exception error){throw new IllegalStateException("Acidwire QA capture",error);}
    }
}
