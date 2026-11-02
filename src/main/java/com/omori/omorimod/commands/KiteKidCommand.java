package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.kitekid.KiteKidFight;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;

/**
 * /kitekid <targets> reset|beaten|status: KITE KID (kitekid/KiteKidFight) there again for them on his island (reset:
 * as if never beaten), never again (beaten: as if they had), or which.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class KiteKidCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".kitekid.";

    private KiteKidCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("kitekid").requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("reset").executes(ctx -> set(ctx, false)))
                        .then(Commands.literal("beaten").executes(ctx -> set(ctx, true)))
                        .then(Commands.literal("status").executes(KiteKidCommand::status))));
    }

    private static int set(CommandContext<CommandSourceStack> context, boolean beaten) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        players.forEach(player -> KiteKidFight.setBeaten(player, beaten));
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (beaten ? "beaten" : "reset"), players.size()), true);
        return players.size();
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + (KiteKidFight.beatenBy(player) ? "status.beaten" : "status.not"),
                    player.getDisplayName()), false);
        }
        return players.size();
    }
}
