package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceChase;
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
 * reset: their WHITE SPACE story starts over (the first arrival, the four things, the knife). /whitespace [targets]
 * chase [chasers]: an OMORI chased into WHITE SPACE, to try it alone (WhiteSpaceChase#tryOut: 1 to 5 made up after it).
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
                .then(chase(false))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "enter", WhiteSpace::send))
                        .then(Commands.literal("leave")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "leave", WhiteSpace::leave)))
                        .then(Commands.literal("reset")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "reset", WhiteSpaceStory::reset)))
                        .then(chase(true))));
    }

    /** "chase [chasers]": for the targets given before it, or the one who runs it. */
    private static ArgumentBuilder<CommandSourceStack, ?> chase(boolean targeted) {
        return Commands.literal("chase")
                .executes(ctx -> chase(ctx, targeted ? EntityArgument.getPlayers(ctx, "targets") : List.of(ctx.getSource().getPlayerOrException()), 1))
                .then(Commands.argument("chasers", IntegerArgumentType.integer(1, WhiteSpaceChase.MOST_TRIED))
                        .executes(ctx -> chase(ctx, targeted ? EntityArgument.getPlayers(ctx, "targets") : List.of(ctx.getSource().getPlayerOrException()),
                                IntegerArgumentType.getInteger(ctx, "chasers"))));
    }

    /** Each OMORI of {@code targets} chased into WHITE SPACE by {@code chasers} made up (WhiteSpaceChase#tryOut). */
    private static int chase(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, int chasers) {
        int chased = 0;
        for (ServerPlayer target : targets) {
            if (WhiteSpaceChase.tryOut(target, chasers)) {
                chased++;
            }
        }
        if (chased == 0) {
            context.getSource().sendFailure(Component.translatable(KEY + "chase.not_omori"));
            return 0;
        }
        int count = chased;
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "chase", count, chasers), true);
        return count;
    }

    private static int run(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, String action,
                           Consumer<ServerPlayer> operation) throws CommandSyntaxException {
        targets.forEach(operation);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, targets.size()), true);
        return targets.size();
    }
}
