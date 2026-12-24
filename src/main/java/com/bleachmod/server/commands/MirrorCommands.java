package com.bleachmod.server.commands;

import com.bleachmod.common.world.mirror.*;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import static net.minecraft.commands.Commands.literal;

/** /bleachdev mirror: three pairs of trees over the mirror, in the sky above whoever calls it. */
final class MirrorCommands {
    private MirrorCommands() { }
    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("mirror").executes(DevCommandTree::help)
                .then(literal("open").executes(c -> open(c, true)).then(literal("plain").executes(c -> open(c, false))))
                .then(literal("clear").executes(MirrorCommands::clear)));
    }
    private static int open(CommandContext<CommandSourceStack> c, boolean reflection) throws CommandSyntaxException {
        var player = c.getSource().getPlayerOrException(); var level = player.serverLevel(); int y = Math.min(level.getMaxBuildHeight() - MirrorAvenue.TOP - 4, Math.max(player.getBlockY() + MirrorAvenue.DEEP + 24, 200)); var middle = new BlockPos(player.getBlockX(), y, player.getBlockZ());
        if (!MirrorStage.open(player, middle, reflection)) { c.getSource().sendFailure(Component.translatable("command.bleachmod.mirror.refused")); return 0; }
        player.teleportTo(level, middle.getX() + .5, middle.getY() + 1.05, middle.getZ() + .5, 0, 4); player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); player.fallDistance = 0;
        c.getSource().sendSuccess(() -> Component.translatable(reflection ? "command.bleachmod.mirror.opened" : "command.bleachmod.mirror.opened_plain"), false); return 1;
    }
    private static int clear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (!MirrorStage.close(c.getSource().getPlayerOrException())) { c.getSource().sendFailure(Component.translatable("command.bleachmod.mirror.none")); return 0; }
        c.getSource().sendSuccess(() -> Component.translatable("command.bleachmod.mirror.cleared"), false); return 1;
    }
}
