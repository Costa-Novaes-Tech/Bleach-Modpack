package com.bleachmod.common.network.c2s;

import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.common.network.NetworkHandler;
import com.bleachmod.common.network.SyncHelper;
import com.bleachmod.common.network.s2c.ActionFeedbackS2C;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpdateSkillC2S(String skill, SkillAction action, int mentorEntityId) {
    public UpdateSkillC2S(String skill, SkillAction action) {
        this(skill, action, -1);
    }

    public enum SkillAction {
        PURCHASE
    }

    public static void encode(UpdateSkillC2S msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.skill);
        buf.writeEnum(msg.action);
        buf.writeInt(msg.mentorEntityId);
    }

    public static UpdateSkillC2S decode(FriendlyByteBuf buf) {
        return new UpdateSkillC2S(buf.readUtf(), buf.readEnum(SkillAction.class), buf.readInt());
    }

    public static void handle(UpdateSkillC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            PlayerCapability.get(player).ifPresent(data -> {
                if (!data.getStatus().hasCreatedCharacter() || !player.isAlive() || !data.getStatus().allowUiAction(player.level().getGameTime())) return;
                if (msg.action == SkillAction.PURCHASE && com.bleachmod.common.ProgressionService.purchaseSkill(player, data, msg.skill, msg.mentorEntityId)) {
                    SyncHelper.full(player);
                } else {
                    // A purchase refused by the era says when it opens.
                    var entry = com.bleachmod.common.progression.PathModel.find(com.bleachmod.common.progression.PathModel.build(data), msg.skill);
                    Component why = entry != null && entry.state() == com.bleachmod.common.progression.PathModel.State.LOCKED
                            ? com.bleachmod.common.progression.BankaiEraGate.opensIn(entry.requiresEra())
                            : Component.translatable("message.bleachmod.skill.cannot_purchase");
                    NetworkHandler.sendToPlayer(ActionFeedbackS2C.of(why), player);
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
