package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.clams.ClamsUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.function.BiConsumer;

/** /clams <targets>: shows their CLAMS. /clams <targets> set|add|take <amount>. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ClamsCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".clams.";

    private ClamsCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("clams")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ClamsCommand::show)
                        .then(Commands.literal("set").then(Commands.argument("amount", IntegerArgumentType.integer(0, ClamsUtil.MAX))
                                .executes(ctx -> change(ctx, "set", ClamsUtil::set))))
                        .then(Commands.literal("add").then(Commands.argument("amount", IntegerArgumentType.integer(0, ClamsUtil.MAX))
                                .executes(ctx -> change(ctx, "add", ClamsUtil::add))))
                        .then(Commands.literal("take").then(Commands.argument("amount", IntegerArgumentType.integer(0, ClamsUtil.MAX))
                                .executes(ctx -> change(ctx, "take", (player, amount) -> ClamsUtil.add(player, -amount)))))));
    }

    private static int change(CommandContext<CommandSourceStack> context, String action,
                              BiConsumer<ServerPlayer, Integer> operation) throws CommandSyntaxException {
        int amount = IntegerArgumentType.getInteger(context, "amount");
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        targets.forEach(target -> operation.accept(target, amount));
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, amount, targets.size()), true);
        return targets.size();
    }

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "show", target.getDisplayName(),
                    ClamsUtil.get(target)), false);
        }
        return targets.size();
    }
}
