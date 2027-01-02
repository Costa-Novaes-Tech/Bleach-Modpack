package com.bleachmod.server.commands;

import com.bleachmod.entity.ZanpakutoSpiritEntity;
import com.bleachmod.entity.ZanpakutoSpiritEntity.Stance;
import com.bleachmod.registry.ModEntities;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.*;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import java.util.*;

import static net.minecraft.commands.Commands.*;

/** /bleachdev spirit: calls a Zanpakuto spirit and puts it in any stance, to look at it. */
final class SpiritCommands {
    private static final double AHEAD = 4, NEAR = 48;
    private static final List<String> SPIRITS = List.of("senbonzakura", "benihime");
    private SpiritCommands() { }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("spirit").executes(DevCommandTree::help)
                .then(literal("summon").then(argument("spirit", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(SPIRITS, b))
                        .executes(c -> summon(c, Stance.IDLE)).then(stance().executes(c -> summon(c, read(c))))))
                .then(literal("pose").then(stance().executes(SpiritCommands::pose)))
                .then(literal("clear").executes(SpiritCommands::clear)));
    }
    private static RequiredArgumentBuilder<CommandSourceStack, String> stance() { return argument("pose", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Stance.values()).map(Stance::id), b)); }
    private static Stance read(CommandContext<CommandSourceStack> c) { return Stance.byId(StringArgumentType.getString(c, "pose")); }

    private static int summon(CommandContext<CommandSourceStack> c, Stance stance) throws CommandSyntaxException {
        String id = StringArgumentType.getString(c, "spirit"); if (!SPIRITS.contains(id)) return fail(c, "unknown_spirit", id); if (stance == null) return fail(c, "unknown_pose", StringArgumentType.getString(c, "pose"));
        ServerPlayer player = c.getSource().getPlayerOrException(); EntityType<ZanpakutoSpiritEntity> type = id.equals("benihime") ? ModEntities.SPIRIT_BENIHIME.get() : ModEntities.SPIRIT_SENBONZAKURA.get();
        near(player).stream().filter(s -> s.getType() == type).forEach(ZanpakutoSpiritEntity::discard);
        var spirit = type.create(player.serverLevel()); if (spirit == null) return 0; float yaw = player.getYRot() * Mth.DEG_TO_RAD; double x = player.getX() - Mth.sin(yaw) * AHEAD, z = player.getZ() + Mth.cos(yaw) * AHEAD; float back = player.getYRot() + 180;
        spirit.moveTo(x, player.getY(), z, back, 0); spirit.setYHeadRot(back); spirit.setYBodyRot(back); spirit.yBodyRotO = spirit.yHeadRotO = back; spirit.setStance(stance); player.serverLevel().addFreshEntity(spirit);
        c.getSource().sendSuccess(() -> Component.translatable("command.bleachmod.spirit.summoned", type.getDescription(), name(stance)), false); return 1;
    }
    private static int pose(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var stance = read(c); if (stance == null) return fail(c, "unknown_pose", StringArgumentType.getString(c, "pose")); var all = near(c.getSource().getPlayerOrException()); if (all.isEmpty()) return fail(c, "none");
        all.forEach(s -> s.setStance(stance)); c.getSource().sendSuccess(() -> Component.translatable("command.bleachmod.spirit.posed", all.size(), name(stance)), false); return all.size();
    }
    private static int clear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var all = near(c.getSource().getPlayerOrException()); all.forEach(ZanpakutoSpiritEntity::discard); c.getSource().sendSuccess(() -> Component.translatable("command.bleachmod.spirit.cleared", all.size()), false); return all.size();
    }
    private static List<ZanpakutoSpiritEntity> near(ServerPlayer player) { return player.serverLevel().getEntitiesOfClass(ZanpakutoSpiritEntity.class, player.getBoundingBox().inflate(NEAR)); }
    private static Component name(Stance stance) { return Component.translatable("command.bleachmod.spirit.pose." + stance.id()); }
    private static int fail(CommandContext<CommandSourceStack> c, String key, Object... args) { c.getSource().sendFailure(Component.translatable("command.bleachmod.spirit." + key, args)); return 0; }
}
