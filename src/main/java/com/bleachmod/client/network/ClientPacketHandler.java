package com.bleachmod.client.network;

import com.bleachmod.client.gui.StoryToastManager;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.network.s2c.AppearanceSyncS2C;
import com.bleachmod.common.network.s2c.PlayerSyncS2C;
import com.bleachmod.common.network.s2c.ProgressionSyncS2C;
import com.bleachmod.common.network.s2c.ResourceSyncS2C;
import com.bleachmod.common.network.s2c.StoryToastS2C;
import com.bleachmod.common.network.s2c.SyncQuestRegistryS2C;
import com.bleachmod.common.network.s2c.OpenNpcQuestScreenS2C;
import com.bleachmod.common.quest.QuestRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void handlePlayerSync(PlayerSyncS2C msg) {
        apply(msg.playerId(), msg.nbt());
    }

    public static void handleResourceSync(ResourceSyncS2C msg) {
        apply(msg.playerId(), msg.nbt());
    }

    public static void handleProgressionSync(ProgressionSyncS2C msg) {
        apply(msg.playerId(), msg.nbt());
    }

    public static void handleAppearanceSync(AppearanceSyncS2C msg) {
        if (msg.nbt()!=null && msg.nbt().getBoolean("devCombatReset")) {
            com.bleachmod.client.model.HigashiExecutionVisuals.cancelOwnerPresentation(msg.playerId());
            com.bleachmod.client.model.ShunpoVisuals.cancel(msg.playerId());
            return;
        }
        apply(msg.playerId(), msg.nbt());
    }

    public static void handleQuestRegistry(SyncQuestRegistryS2C msg) {
        com.bleachmod.common.evolution.FormRegistry.replaceFromNetwork(msg.formsJson());
        com.bleachmod.common.progression.PriceTable.replaceFromNetwork(msg.pricesJson());
        QuestRegistry.replaceFromNetwork(msg.sagasJson(), msg.questsJson());
    }

    public static void handleKarakuraSites(com.bleachmod.common.network.s2c.KarakuraSitesS2C msg) {
        ClientKarakuraSites.replace(msg);
    }

    public static void handleToast(StoryToastS2C msg) {
        StoryToastManager.show(msg);
    }

    public static void handleConversation(com.bleachmod.common.network.s2c.ConversationS2C msg) {
        com.bleachmod.client.gui.ConversationScreen.show(msg);
    }

    public static void handleFeedback(ActionFeedbackS2C msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            Component text = Component.Serializer.fromJson(msg.json());
            mc.player.displayClientMessage(text, false);
            if (text != null) com.bleachmod.client.gui.JournalScreen.postNotice(text);
        }
    }

    public static void handleTechniqueResult(com.bleachmod.common.network.s2c.TechniqueResultS2C msg) {
        Component text = msg.json() != null ? Component.Serializer.fromJson(msg.json())
                : com.bleachmod.common.technique.TechniqueRefusal.text(
                        new com.bleachmod.common.technique.TechniqueRefusal.Refusal(msg.reason(), msg.value()), msg.slot());
        com.bleachmod.client.posture.ClientPosture.onRefusal(msg.slot(), msg.reason(), msg.value(), text);
    }

    public static void handleOpenAppearanceEditor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerCapability.get(mc.player).ifPresent(data -> {
            if (data.getStatus().hasCreatedCharacter())
                mc.setScreen(new com.bleachmod.client.gui.CharacterAppearanceScreen(data.getCharacter().getRace(), false));
        });
    }

    public static void handleMirrorWorld(com.bleachmod.common.network.s2c.MirrorWorldS2C msg) { com.bleachmod.client.world.MirrorWorldClient.accept(msg); }

    public static void handleJinzenState(com.bleachmod.common.network.s2c.JinzenStateS2C msg) {
        com.bleachmod.client.hud.JinzenHud.onState(msg);
    }

    public static void handleOpenFirstZanpakutoScreen() {
        Minecraft mc = Minecraft.getInstance();
        // The scene after the first meditation opens the choice itself when it ends.
        if (mc.screen instanceof com.bleachmod.client.gui.FirstZanpakutoSceneScreen scene) { scene.choiceReady(); return; }
        mc.setScreen(new com.bleachmod.client.gui.FirstZanpakutoScreen(mc.screen));
    }

    public static void handleOpenNpcQuestScreen(OpenNpcQuestScreenS2C msg) {
        com.bleachmod.client.gui.NpcTalkScreen.open(msg.npcId(), msg.entityId());
    }

    private static void apply(int playerId, CompoundTag nbt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || nbt == null) {
            return;
        }
        Entity entity = mc.level.getEntity(playerId);
        if(nbt.contains("benihimeEntrance")) com.bleachmod.client.cinematic.BenihimeEntranceClient.accept(playerId,nbt.getCompound("benihimeEntrance"));
        if(nbt.contains("hyorinmaruCinematic")) com.bleachmod.client.cinematic.HyorinmaruCinematicClient.accept(playerId,nbt.getCompound("hyorinmaruCinematic"));
        if(nbt.contains("senbonzakuraCinematic")) com.bleachmod.client.cinematic.SenbonzakuraCinematicClient.accept(playerId,nbt.getCompound("senbonzakuraCinematic"));
        if(nbt.contains("quincyForm")) com.bleachmod.client.cinematic.QuincyVollstandigVisuals.accept(playerId,nbt.getCompound("quincyForm"));
        if(nbt.contains("ryujinBankaiEntrance")) com.bleachmod.client.cinematic.RyujinBankaiEntranceClient.accept(playerId,nbt.getCompound("ryujinBankaiEntrance"));
        if(nbt.contains("signatureView")) com.bleachmod.client.model.SignatureActionVisuals.accept(playerId,nbt.getCompound("signatureView"));
        if (nbt.contains("releaseView")) com.bleachmod.client.model.ZanpakutoReleaseAnimation.accept(playerId, nbt.getCompound("releaseView"));
        if (nbt.contains("elementalView")) com.bleachmod.client.model.ElementalActionVisuals.accept(playerId, nbt.getCompound("elementalView"));
        if (nbt.contains("shunpoView")) com.bleachmod.client.model.ShunpoVisuals.accept(playerId, nbt.getCompound("shunpoView"));
        if (nbt.contains("eyepatch")) com.bleachmod.client.kido.NozarashiArts.eyepatch(playerId, nbt.getInt("eyepatch"));
        if (entity instanceof Player player) {
            PlayerCapability.get(player).ifPresent(data -> {
                if (!nbt.contains("schemaVersion")) nbt.putBoolean(com.bleachmod.common.data.PlayerData.PARTIAL_SYNC, true);
                data.load(nbt);
                if (nbt.contains("senbonHud")) data.getStatus().readSenbonHud(nbt.getCompound("senbonHud"));
                if(nbt.contains("benihimeHud"))data.getStatus().readBenihimeHud(nbt.getCompound("benihimeHud"));
                if (nbt.contains("jinzen")) data.getStatus().setShownMeditating(nbt.getBoolean("jinzen"));
                if (nbt.contains("posture")) data.getStatus().setShownPosture(
                        com.bleachmod.common.posture.CombatPosture.byId(nbt.getInt("posture")));
                if (nbt.contains("guardView")) data.getGuard().readSnapshot(nbt.getCompound("guardView"));
                if (nbt.contains("statusView")) data.getStatus().readObserverSnapshot(nbt.getCompound("statusView"));
                if (nbt.contains("quincyView")) data.getQuincy().readObserverSnapshot(nbt.getCompound("quincyView"));
                if (nbt.contains("techniqueHud")) data.getStatus().readTechniqueHud(nbt.getCompound("techniqueHud"));
            });
        }
    }
}
