package com.bleachmod.server.commands;

import com.bleachmod.common.data.CharacterData;
import com.bleachmod.common.data.PlayerCapability;
import com.bleachmod.server.world.*;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Predicate;

import static net.minecraft.commands.Commands.literal;

/** /bleachdev innerworld scene benihime: the scenes of the inner world of Benihime without a quest. Takes the player there first when needed. */
final class SewnCommands {
    private SewnCommands() { }
    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("innerworld").then(literal("scene").then(literal("benihime").executes(DevCommandTree::help).then(literal("arrival").executes(c -> run(c, "arrival", SewnWorldService::arrive))).then(literal("name").executes(c -> run(c, "name", SewnWorldService::name))).then(literal("close").executes(c -> run(c, "close", SewnWorldService::reset))))));
    }
    private static int run(CommandContext<CommandSourceStack> c, String what, Predicate<ServerPlayer> scene) throws CommandSyntaxException {
        var player = c.getSource().getPlayerOrException(); if (player.level().dimension() != BleachDimensions.INNER_WORLD_BENIHIME) {
            var data = PlayerCapability.get(player).orElse(null); var block = data == null ? InnerWorldService.Block.UNAVAILABLE : InnerWorldService.enter(player, data, CharacterData.BENIHIME); if (block != InnerWorldService.Block.OK) { c.getSource().sendFailure(Component.translatable("command.bleachmod.sewn.refused", block.name())); return 0; } }
        if (!scene.test(player)) { c.getSource().sendFailure(Component.translatable("command.bleachmod.sewn.already")); return 0; } c.getSource().sendSuccess(() -> Component.translatable("command.bleachmod.sewn." + what), false); return 1;
    }
}
