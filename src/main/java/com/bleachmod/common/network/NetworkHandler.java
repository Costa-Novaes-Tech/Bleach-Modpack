package com.bleachmod.common.network;

import com.bleachmod.Reference;
import com.bleachmod.common.network.c2s.ClaimQuestRewardC2S;
import com.bleachmod.common.network.c2s.ConfirmCharacterC2S;
import com.bleachmod.common.network.c2s.ExecuteActionC2S;
import com.bleachmod.common.network.c2s.ExecuteTechniqueC2S;
import com.bleachmod.common.network.c2s.ExecuteTechniqueSlotC2S;
import com.bleachmod.common.network.c2s.QuestActionC2S;
import com.bleachmod.common.network.c2s.SelectFormC2S;
import com.bleachmod.common.network.c2s.SetTrackedQuestC2S;
import com.bleachmod.common.network.c2s.UpdateSkillC2S;
import com.bleachmod.common.network.c2s.UpdateStatC2S;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import com.bleachmod.common.network.s2c.AppearanceSyncS2C;
import com.bleachmod.common.network.s2c.PlayerSyncS2C;
import com.bleachmod.common.network.s2c.ProgressionSyncS2C;
import com.bleachmod.common.network.s2c.ResourceSyncS2C;
import com.bleachmod.common.network.s2c.StoryToastS2C;
import com.bleachmod.common.network.s2c.SyncQuestRegistryS2C;
import com.bleachmod.common.network.s2c.OpenNpcQuestScreenS2C;
import com.bleachmod.common.network.s2c.DamageIndicatorS2C;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import java.util.Optional;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Reference.id("network"),
            () -> Reference.NETWORK_PROTOCOL,
            Reference.NETWORK_PROTOCOL::equals,
            Reference.NETWORK_PROTOCOL::equals
    );

    private static int id;

    private NetworkHandler() {
    }

    public static void register() {
        // Guard is appended below to preserve the previous discriminators.
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.PurchaseAttributesC2S.class,
            com.bleachmod.common.network.c2s.PurchaseAttributesC2S::encode, com.bleachmod.common.network.c2s.PurchaseAttributesC2S::decode,
            com.bleachmod.common.network.c2s.PurchaseAttributesC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, QuestActionC2S.class, QuestActionC2S::encode, QuestActionC2S::decode, QuestActionC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ClaimQuestRewardC2S.class, ClaimQuestRewardC2S::encode, ClaimQuestRewardC2S::decode, ClaimQuestRewardC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SetTrackedQuestC2S.class, SetTrackedQuestC2S::encode, SetTrackedQuestC2S::decode, SetTrackedQuestC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SelectFormC2S.class, SelectFormC2S::encode, SelectFormC2S::decode, SelectFormC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, UpdateStatC2S.class, UpdateStatC2S::encode, UpdateStatC2S::decode, UpdateStatC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ExecuteActionC2S.class, ExecuteActionC2S::encode, ExecuteActionC2S::decode, ExecuteActionC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ExecuteTechniqueC2S.class, ExecuteTechniqueC2S::encode, ExecuteTechniqueC2S::decode, ExecuteTechniqueC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ExecuteTechniqueSlotC2S.class, ExecuteTechniqueSlotC2S::encode, ExecuteTechniqueSlotC2S::decode, ExecuteTechniqueSlotC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, UpdateSkillC2S.class, UpdateSkillC2S::encode, UpdateSkillC2S::decode, UpdateSkillC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ConfirmCharacterC2S.class, ConfirmCharacterC2S::encode, ConfirmCharacterC2S::decode, ConfirmCharacterC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PlayerSyncS2C.class, PlayerSyncS2C::encode, PlayerSyncS2C::decode, PlayerSyncS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ResourceSyncS2C.class, ResourceSyncS2C::encode, ResourceSyncS2C::decode, ResourceSyncS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ProgressionSyncS2C.class, ProgressionSyncS2C::encode, ProgressionSyncS2C::decode, ProgressionSyncS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, AppearanceSyncS2C.class, AppearanceSyncS2C::encode, AppearanceSyncS2C::decode, AppearanceSyncS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, SyncQuestRegistryS2C.class, SyncQuestRegistryS2C::encode, SyncQuestRegistryS2C::decode, SyncQuestRegistryS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, StoryToastS2C.class, StoryToastS2C::encode, StoryToastS2C::decode, StoryToastS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ActionFeedbackS2C.class, ActionFeedbackS2C::encode, ActionFeedbackS2C::decode, ActionFeedbackS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, DamageIndicatorS2C.class, DamageIndicatorS2C::encode, DamageIndicatorS2C::decode, DamageIndicatorS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, OpenNpcQuestScreenS2C.class, OpenNpcQuestScreenS2C::encode, OpenNpcQuestScreenS2C::decode, OpenNpcQuestScreenS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.DodgeC2S.class,
                com.bleachmod.common.network.c2s.DodgeC2S::encode, com.bleachmod.common.network.c2s.DodgeC2S::decode,
                com.bleachmod.common.network.c2s.DodgeC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.GuardC2S.class,
                com.bleachmod.common.network.c2s.GuardC2S::encode, com.bleachmod.common.network.c2s.GuardC2S::decode,
                com.bleachmod.common.network.c2s.GuardC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.SenbonPetalsS2C.class,
                com.bleachmod.common.network.s2c.SenbonPetalsS2C::encode, com.bleachmod.common.network.s2c.SenbonPetalsS2C::decode,
                com.bleachmod.common.network.s2c.SenbonPetalsS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.BenihimeFrameS2C.class,
                com.bleachmod.common.network.s2c.BenihimeFrameS2C::encode,com.bleachmod.common.network.s2c.BenihimeFrameS2C::decode,
                com.bleachmod.common.network.s2c.BenihimeFrameS2C::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++,com.bleachmod.common.network.s2c.HigashiExecutionS2C.class,
                com.bleachmod.common.network.s2c.HigashiExecutionS2C::encode,com.bleachmod.common.network.s2c.HigashiExecutionS2C::decode,
                com.bleachmod.common.network.s2c.HigashiExecutionS2C::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.ReleaseCinematicS2C.class, com.bleachmod.common.network.s2c.ReleaseCinematicS2C::encode, com.bleachmod.common.network.s2c.ReleaseCinematicS2C::decode, com.bleachmod.common.network.s2c.ReleaseCinematicS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.UpdateAppearanceC2S.class, com.bleachmod.common.network.c2s.UpdateAppearanceC2S::encode, com.bleachmod.common.network.c2s.UpdateAppearanceC2S::decode, com.bleachmod.common.network.c2s.UpdateAppearanceC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.OpenAppearanceEditorS2C.class, com.bleachmod.common.network.s2c.OpenAppearanceEditorS2C::encode, com.bleachmod.common.network.s2c.OpenAppearanceEditorS2C::decode, com.bleachmod.common.network.s2c.OpenAppearanceEditorS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.ShunpoC2S.class, com.bleachmod.common.network.c2s.ShunpoC2S::encode, com.bleachmod.common.network.c2s.ShunpoC2S::decode, com.bleachmod.common.network.c2s.ShunpoC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.ChooseFirstZanpakutoC2S.class, com.bleachmod.common.network.c2s.ChooseFirstZanpakutoC2S::encode, com.bleachmod.common.network.c2s.ChooseFirstZanpakutoC2S::decode, com.bleachmod.common.network.c2s.ChooseFirstZanpakutoC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.JinzenInputC2S.class, com.bleachmod.common.network.c2s.JinzenInputC2S::encode, com.bleachmod.common.network.c2s.JinzenInputC2S::decode, com.bleachmod.common.network.c2s.JinzenInputC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.JinzenStateS2C.class, com.bleachmod.common.network.s2c.JinzenStateS2C::encode, com.bleachmod.common.network.s2c.JinzenStateS2C::decode, com.bleachmod.common.network.s2c.JinzenStateS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.OpenFirstZanpakutoScreenS2C.class, com.bleachmod.common.network.s2c.OpenFirstZanpakutoScreenS2C::encode, com.bleachmod.common.network.s2c.OpenFirstZanpakutoScreenS2C::decode, com.bleachmod.common.network.s2c.OpenFirstZanpakutoScreenS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.SetMissionDifficultyC2S.class, com.bleachmod.common.network.c2s.SetMissionDifficultyC2S::encode, com.bleachmod.common.network.c2s.SetMissionDifficultyC2S::decode, com.bleachmod.common.network.c2s.SetMissionDifficultyC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.KarakuraSitesS2C.class, com.bleachmod.common.network.s2c.KarakuraSitesS2C::encode, com.bleachmod.common.network.s2c.KarakuraSitesS2C::decode, com.bleachmod.common.network.s2c.KarakuraSitesS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.SyncOrderTemplatesS2C.class, com.bleachmod.common.network.s2c.SyncOrderTemplatesS2C::encode, com.bleachmod.common.network.s2c.SyncOrderTemplatesS2C::decode, com.bleachmod.common.network.s2c.SyncOrderTemplatesS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.OrderSyncS2C.class, com.bleachmod.common.network.s2c.OrderSyncS2C::encode, com.bleachmod.common.network.s2c.OrderSyncS2C::decode, com.bleachmod.common.network.s2c.OrderSyncS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.OrderAlertS2C.class, com.bleachmod.common.network.s2c.OrderAlertS2C::encode, com.bleachmod.common.network.s2c.OrderAlertS2C::decode, com.bleachmod.common.network.s2c.OrderAlertS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.LureStateS2C.class, com.bleachmod.common.network.s2c.LureStateS2C::encode, com.bleachmod.common.network.s2c.LureStateS2C::decode, com.bleachmod.common.network.s2c.LureStateS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.OrderActionC2S.class, com.bleachmod.common.network.c2s.OrderActionC2S::encode, com.bleachmod.common.network.c2s.OrderActionC2S::decode, com.bleachmod.common.network.c2s.OrderActionC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.OrderCueS2C.class, com.bleachmod.common.network.s2c.OrderCueS2C::encode, com.bleachmod.common.network.s2c.OrderCueS2C::decode, com.bleachmod.common.network.s2c.OrderCueS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.PostureC2S.class, com.bleachmod.common.network.c2s.PostureC2S::encode, com.bleachmod.common.network.c2s.PostureC2S::decode, com.bleachmod.common.network.c2s.PostureC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.TechniqueResultS2C.class, com.bleachmod.common.network.s2c.TechniqueResultS2C::encode, com.bleachmod.common.network.s2c.TechniqueResultS2C::decode, com.bleachmod.common.network.s2c.TechniqueResultS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.FlowCastS2C.class, com.bleachmod.common.network.s2c.FlowCastS2C::encode, com.bleachmod.common.network.s2c.FlowCastS2C::decode, com.bleachmod.common.network.s2c.FlowCastS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.FlowTaskS2C.class, com.bleachmod.common.network.s2c.FlowTaskS2C::encode, com.bleachmod.common.network.s2c.FlowTaskS2C::decode, com.bleachmod.common.network.s2c.FlowTaskS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.ImpactS2C.class, com.bleachmod.common.network.s2c.ImpactS2C::encode, com.bleachmod.common.network.s2c.ImpactS2C::decode, com.bleachmod.common.network.s2c.ImpactS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.AreaWarningS2C.class, com.bleachmod.common.network.s2c.AreaWarningS2C::encode, com.bleachmod.common.network.s2c.AreaWarningS2C::decode, com.bleachmod.common.network.s2c.AreaWarningS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.OwnParticlesS2C.class, com.bleachmod.common.network.s2c.OwnParticlesS2C::encode, com.bleachmod.common.network.s2c.OwnParticlesS2C::decode, com.bleachmod.common.network.s2c.OwnParticlesS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.AreaWarningEndS2C.class, com.bleachmod.common.network.s2c.AreaWarningEndS2C::encode, com.bleachmod.common.network.s2c.AreaWarningEndS2C::decode, com.bleachmod.common.network.s2c.AreaWarningEndS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.SenkeiS2C.class, com.bleachmod.common.network.s2c.SenkeiS2C::encode, com.bleachmod.common.network.s2c.SenkeiS2C::decode, com.bleachmod.common.network.s2c.SenkeiS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.MirrorWorldS2C.class, com.bleachmod.common.network.s2c.MirrorWorldS2C::encode, com.bleachmod.common.network.s2c.MirrorWorldS2C::decode, com.bleachmod.common.network.s2c.MirrorWorldS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.PetalCaptivesS2C.class, com.bleachmod.common.network.s2c.PetalCaptivesS2C::encode, com.bleachmod.common.network.s2c.PetalCaptivesS2C::decode, com.bleachmod.common.network.s2c.PetalCaptivesS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.HakuteikenS2C.class, com.bleachmod.common.network.s2c.HakuteikenS2C::encode, com.bleachmod.common.network.s2c.HakuteikenS2C::decode, com.bleachmod.common.network.s2c.HakuteikenS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.BenihimeArtS2C.class, com.bleachmod.common.network.s2c.BenihimeArtS2C::encode, com.bleachmod.common.network.s2c.BenihimeArtS2C::decode, com.bleachmod.common.network.s2c.BenihimeArtS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.SenbonArtS2C.class, com.bleachmod.common.network.s2c.SenbonArtS2C::encode, com.bleachmod.common.network.s2c.SenbonArtS2C::decode, com.bleachmod.common.network.s2c.SenbonArtS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.SewnSceneS2C.class, com.bleachmod.common.network.s2c.SewnSceneS2C::encode, com.bleachmod.common.network.s2c.SewnSceneS2C::decode, com.bleachmod.common.network.s2c.SewnSceneS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.ConversationS2C.class, com.bleachmod.common.network.s2c.ConversationS2C::encode, com.bleachmod.common.network.s2c.ConversationS2C::decode, com.bleachmod.common.network.s2c.ConversationS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.ConversationAnswerC2S.class, com.bleachmod.common.network.c2s.ConversationAnswerC2S::encode, com.bleachmod.common.network.c2s.ConversationAnswerC2S::decode, com.bleachmod.common.network.c2s.ConversationAnswerC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.SphereStateS2C.class, com.bleachmod.common.network.s2c.SphereStateS2C::encode, com.bleachmod.common.network.s2c.SphereStateS2C::decode, com.bleachmod.common.network.s2c.SphereStateS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.BladeArtS2C.class, com.bleachmod.common.network.s2c.BladeArtS2C::encode, com.bleachmod.common.network.s2c.BladeArtS2C::decode, com.bleachmod.common.network.s2c.BladeArtS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.RyujinArtS2C.class, com.bleachmod.common.network.s2c.RyujinArtS2C::encode, com.bleachmod.common.network.s2c.RyujinArtS2C::decode, com.bleachmod.common.network.s2c.RyujinArtS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.NozarashiArtS2C.class, com.bleachmod.common.network.s2c.NozarashiArtS2C::encode, com.bleachmod.common.network.s2c.NozarashiArtS2C::decode, com.bleachmod.common.network.s2c.NozarashiArtS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.c2s.EyepatchC2S.class, com.bleachmod.common.network.c2s.EyepatchC2S::encode, com.bleachmod.common.network.c2s.EyepatchC2S::decode, com.bleachmod.common.network.c2s.EyepatchC2S::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.DaigurenS2C.class, com.bleachmod.common.network.s2c.DaigurenS2C::encode, com.bleachmod.common.network.s2c.DaigurenS2C::decode, com.bleachmod.common.network.s2c.DaigurenS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, com.bleachmod.common.network.s2c.FlameArtS2C.class, com.bleachmod.common.network.s2c.FlameArtS2C::encode, com.bleachmod.common.network.s2c.FlameArtS2C::decode, com.bleachmod.common.network.s2c.FlameArtS2C::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    public static void sendToTrackingAndSelf(Object message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), message);
    }

    public static void sendToPlayer(Object message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
