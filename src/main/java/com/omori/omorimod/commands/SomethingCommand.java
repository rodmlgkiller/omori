package com.omori.omorimod.commands;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stalker.SomethingChase;
import com.omori.omorimod.stalker.SomethingStalker;
import com.omori.omorimod.stalker.StalkConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.function.Predicate;

/**
 * /something <targets> appear|chase|fear <0-1>|reset|status: SOMETHING comes to watch them now; takes them to its chase
 * now; makes them that afraid of it; goes, the quiet starting again; or says how things stand (stalker/SomethingStalker).
 * Only an OMORI, out of the mod's dimensions, can be watched or taken.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SomethingCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".something.";

    private SomethingCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("something").requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("appear").executes(ctx -> each(ctx, "appear", SomethingStalker::appearNow)))
                        .then(Commands.literal("chase").executes(ctx -> each(ctx, "chase", SomethingStalker::takeNow)))
                        .then(Commands.literal("fear").then(Commands.argument("fear", FloatArgumentType.floatArg(0, 1))
                                .executes(ctx -> each(ctx, "fear", player -> {
                                    if (!SomethingStalker.watchable(player)) {
                                        return false;
                                    }
                                    SomethingStalker.setFear(player, FloatArgumentType.getFloat(ctx, "fear"));
                                    return true;
                                }))))
                        .then(Commands.literal("reset").executes(ctx -> each(ctx, "reset", player -> {
                            SomethingStalker.reset(player);
                            SomethingChase.endForTests(player);
                            return true;
                        })))
                        .then(Commands.literal("status").executes(SomethingCommand::status))));
    }

    private static int each(CommandContext<CommandSourceStack> context, String what, Predicate<ServerPlayer> act)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        int done = 0;
        for (ServerPlayer player : players) {
            if (act.test(player)) {
                done++;
                context.getSource().sendSuccess(() -> Component.translatable(KEY + what, player.getDisplayName()), true);
            } else {
                context.getSource().sendFailure(Component.translatable(KEY + "cannot", player.getDisplayName()));
            }
        }
        return done;
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "status", player.getDisplayName(),
                    String.format("%.1f", SomethingStalker.outThere(player) / 1200.0), String.format("%.1f", StalkConfig.quietTicks() / 1200.0),
                    Math.round(SomethingStalker.fear(player) * 100),
                    Component.translatable(KEY + (SomethingChase.active(player) ? "status.chased"
                            : SomethingStalker.stalking(player) ? "status.watched" : "status.quiet"))), false);
        }
        return players.size();
    }
}
