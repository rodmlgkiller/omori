package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * /charm <targets>: lists their CHARMS. /charm <targets> give|take <charm|all>, /charm <targets> equip <charm|none>.
 * Until charms can be found in the world, this is how players get them.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class CharmCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".charm.";
    private static final String ALL = "all", NONE = "none";

    private CharmCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("charm")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(CharmCommand::list)
                        .then(Commands.literal("give")
                                .then(Commands.argument("charm", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ids(ALL), builder))
                                        .executes(ctx -> change(ctx, "give", (data, ids) -> {
                                            for (String id : ids) {
                                                data = data.with(id);
                                            }
                                            return data;
                                        }))))
                        .then(Commands.literal("take")
                                .then(Commands.argument("charm", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ids(ALL), builder))
                                        .executes(ctx -> change(ctx, "take", (data, ids) -> {
                                            for (String id : ids) {
                                                data = data.without(id);
                                            }
                                            return data;
                                        }))))
                        .then(Commands.literal("equip")
                                .then(Commands.argument("charm", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ids(NONE), builder))
                                        .executes(ctx -> change(ctx, "equip",
                                                (data, ids) -> data.with(ids.get(0)).equip(ids.get(0))))))
                )
        );
    }

    private static Stream<String> ids(String extra) {
        return Stream.concat(Stream.of(extra), Charms.all().stream().map(Charm::id));
    }

    private static int change(CommandContext<CommandSourceStack> context, String action,
                              BiFunction<CharmData, List<String>, CharmData> operation) throws CommandSyntaxException {
        String argument = StringArgumentType.getString(context, "charm");
        List<String> ids;
        if (action.equals("equip") && argument.equals(NONE)) {
            ids = List.of("");
        } else if (!action.equals("equip") && argument.equals(ALL)) {
            ids = Charms.all().stream().map(Charm::id).toList();
        } else if (Charms.get(argument) != null) {
            ids = List.of(argument);
        } else {
            context.getSource().sendFailure(Component.translatable(KEY + "error.unknown", argument));
            return 0;
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            CharmData data = CharmUtil.get(target);
            CharmData changed = ids.get(0).isEmpty() ? data.equip("") : operation.apply(data, ids);
            CharmUtil.setAndSync(target, changed);
        }
        String shown = argument;
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, shown, targets.size()), true);
        return targets.size();
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            CharmData data = CharmUtil.get(target);
            String owned = data.ownedCharms().stream().map(Charm::id).collect(Collectors.joining(", "));
            String worn = data.equipped().isEmpty() ? "-" : data.equipped();
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "list",
                    target.getDisplayName(), worn, owned.isEmpty() ? "-" : owned), false);
        }
        return targets.size();
    }
}
