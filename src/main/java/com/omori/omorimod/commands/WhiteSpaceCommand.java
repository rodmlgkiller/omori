package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * /whitespace [targets]: to WHITE SPACE. /whitespace <targets> leave: back to where they were. /whitespace <targets>
 * reset: their WHITE SPACE story starts over (the first arrival, the four things, the knife).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WhiteSpaceCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".whitespace.";

    private WhiteSpaceCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("whitespace")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "enter", WhiteSpace::send))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "enter", WhiteSpace::send))
                        .then(Commands.literal("leave")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "leave", WhiteSpace::leave)))
                        .then(Commands.literal("reset")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "reset", WhiteSpaceStory::reset)))));
    }

    private static int run(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, String action,
                           Consumer<ServerPlayer> operation) throws CommandSyntaxException {
        targets.forEach(operation);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, targets.size()), true);
        return targets.size();
    }
}
