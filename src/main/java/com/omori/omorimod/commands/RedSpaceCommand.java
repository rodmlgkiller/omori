package com.omori.omorimod.commands;

import com.mojang.brigadier.context.CommandContext;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.redspace.RedSpace;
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

/** /redspace [targets]: to RED SPACE. /redspace <targets> leave: back to where they were. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class RedSpaceCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".redspace.";

    private RedSpaceCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("redspace")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "enter", RedSpace::send))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "enter", RedSpace::send))
                        .then(Commands.literal("leave")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "leave", RedSpace::leave)))));
    }

    private static int run(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, String action,
                           Consumer<ServerPlayer> operation) {
        targets.forEach(operation);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, targets.size()), true);
        return targets.size();
    }
}
