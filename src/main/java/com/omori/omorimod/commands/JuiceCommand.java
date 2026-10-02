package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.function.BiFunction;

/** /juice <targets> [set|add|max <amount>]: without an action it reports the current juice. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class JuiceCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".juice.";

    private JuiceCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("juice")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(JuiceCommand::query)
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> change(ctx, (juice, amount) -> juice.withCurrent(amount)))))
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                        .executes(ctx -> change(ctx, (juice, amount) -> juice.withCurrent(juice.current() + amount)))))
                        .then(Commands.literal("max")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> change(ctx, Juice::withMax))))
                )
        );
    }

    private static int change(CommandContext<CommandSourceStack> context, BiFunction<Juice, Integer, Juice> operation)
            throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int amount = IntegerArgumentType.getInteger(context, "amount");
        for (ServerPlayer target : targets) {
            JuiceUtil.setAndSync(target, operation.apply(JuiceUtil.get(target), amount));
        }
        if (targets.size() == 1) {
            ServerPlayer target = targets.iterator().next();
            Juice juice = JuiceUtil.get(target);
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "set.single",
                    target.getDisplayName(), juice.current(), juice.max()), true);
        } else {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "set.multiple", targets.size()), true);
        }
        return targets.size();
    }

    private static int query(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            Juice juice = JuiceUtil.get(target);
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "query",
                    target.getDisplayName(), juice.current(), juice.max()), false);
        }
        return targets.size();
    }
}
