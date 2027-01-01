package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.pocket.PocketData;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.stairs.HandStairsStory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * /pocket <targets>: lists their POCKET. /pocket <targets> give|take <item|all> [amount] puts SNACKS / TOYS in it or
 * takes them out (the Minecraft items can also be had with /give). The KEY of the RECITAL STAGE's hall, a part of BLACK
 * SPACE's story, only by its own name: not one of "all".
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class PocketCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".pocket.";
    private static final String ALL = "all";

    private PocketCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("pocket")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(PocketCommand::list)
                        .then(Commands.literal("give").then(itemArgument(1)))
                        .then(Commands.literal("take").then(itemArgument(-1)))));
    }

    /** <item|all> [amount], adding (sign 1) or taking (sign -1). */
    private static RequiredArgumentBuilder<CommandSourceStack, String> itemArgument(int sign) {
        return Commands.argument("item", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                        Stream.concat(Stream.of(ALL), Arrays.stream(PocketItem.values()).map(PocketItem::id)), builder))
                .executes(ctx -> change(ctx, sign, 1))
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 999))
                        .executes(ctx -> change(ctx, sign, IntegerArgumentType.getInteger(ctx, "amount"))));
    }

    private static int change(CommandContext<CommandSourceStack> context, int sign, int amount) throws CommandSyntaxException {
        String argument = StringArgumentType.getString(context, "item");
        List<PocketItem> items;
        if (argument.equals(ALL)) {
            items = Arrays.stream(PocketItem.values()).filter(item -> item != PocketItem.HALL_KEY).toList();
        } else if (PocketItem.byId(argument) != null) {
            items = List.of(PocketItem.byId(argument));
        } else {
            context.getSource().sendFailure(Component.translatable(KEY + "error.unknown", argument));
            return 0;
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            for (PocketItem item : items) {
                if (item == PocketItem.HALL_KEY) {
                    // (One or none, and what it opens with it.)
                    if (sign > 0) {
                        HandStairsStory.give(target);
                    } else {
                        HandStairsStory.lose(target);
                    }
                    continue;
                }
                // Never below zero.
                int change = sign > 0 ? amount : -Math.min(amount, PocketUtil.get(target).count(item));
                if (change != 0) {
                    PocketUtil.add(target, item, change);
                }
            }
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (sign > 0 ? "give" : "take"), argument, amount,
                targets.size()), true);
        return targets.size();
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            PocketData data = PocketUtil.get(target);
            String contents = Arrays.stream(PocketItem.values()).filter(item -> data.count(item) > 0)
                    .map(item -> item.id() + " x" + data.count(item)).collect(Collectors.joining(", "));
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "list", target.getDisplayName(),
                    contents.isEmpty() ? "-" : contents), false);
        }
        return targets.size();
    }
}
