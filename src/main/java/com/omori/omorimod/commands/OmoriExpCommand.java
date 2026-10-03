package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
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

/** /omoriexp <targets> [add <exp> | set <exp> | level <level>]: without an action it reports level and EXP. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriExpCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".exp.";

    private OmoriExpCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("omoriexp")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(OmoriExpCommand::query)
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                        .executes(ctx -> change(ctx, OmoriExp::addAndSync))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> change(ctx, OmoriExp::setTotalAndSync))))
                        .then(Commands.literal("level")
                                .then(Commands.argument("amount",
                                                IntegerArgumentType.integer(OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL))
                                        .executes(ctx -> change(ctx, OmoriExp::setLevelAndSync))))
                )
        );
    }

    private static int change(CommandContext<CommandSourceStack> context, BiConsumer<ServerPlayer, Integer> operation)
            throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int amount = IntegerArgumentType.getInteger(context, "amount");
        for (ServerPlayer target : targets) {
            operation.accept(target, amount);
        }
        if (targets.size() == 1) {
            report(context.getSource(), targets.iterator().next(), true);
        } else {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "set.multiple", targets.size()), true);
        }
        return targets.size();
    }

    private static int query(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            report(context.getSource(), target, false);
        }
        return targets.size();
    }

    /** "<player>: level L, EXP X (Y to the next level)". */
    private static void report(CommandSourceStack source, ServerPlayer target, boolean broadcast) {
        int total = OmoriExp.getTotal(target);
        int level = OmoriLevels.levelFor(total);
        int toNext = level >= OmoriLevels.MAX_LEVEL ? 0 : OmoriLevels.totalFor(level + 1) - total;
        source.sendSuccess(() -> Component.translatable(KEY + "query", target.getDisplayName(), level, total, toNext),
                broadcast);
    }
}
