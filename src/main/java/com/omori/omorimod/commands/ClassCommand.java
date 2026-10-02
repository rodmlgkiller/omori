package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassAssignment;
import com.omori.omorimod.classes.ClassData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Locale;

/** /class <player> <identifier> [<subclass>] [animated] */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ClassCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".class.";

    private ClassCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("class")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("identifier", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggest(ClassData.VALID_IDS, builder))
                                .executes(ctx -> setClassAction(ctx, ClassData.NONE, false))
                                .then(Commands.literal("animated")
                                        .executes(ctx -> setClassAction(ctx, ClassData.NONE, true)))
                                .then(Commands.argument("subclass", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                ClassData.subclassesOf(normalize(context.getArgument("identifier", String.class))),
                                                builder))
                                        .executes(ctx -> setClassAction(ctx, StringArgumentType.getString(ctx, "subclass"), false))
                                        .then(Commands.literal("animated")
                                                .executes(ctx -> setClassAction(ctx, StringArgumentType.getString(ctx, "subclass"), true)))
                                )
                        )
                )
        );
    }

    private static int setClassAction(CommandContext<CommandSourceStack> context, String rawSubclass, boolean animated)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "target");
        String identifier = normalize(StringArgumentType.getString(context, "identifier"));
        String subclass = normalize(rawSubclass);

        switch (ClassAssignment.applyClass(targetPlayer, identifier, subclass)) {
            case SUCCESS -> {
                String displayName = ClassAssignment.displayName(identifier, subclass);
                source.sendSuccess(() -> Component.translatable(KEY + "set.success",
                        displayName, targetPlayer.getScoreboardName()), true);
                // "animated" is accepted for parity with SporeAdds; there is no cinematic yet.
                return 1;
            }
            case ALREADY_HAS -> source.sendFailure(Component.translatable(KEY + "error.already_has",
                    identifier + " (" + subclass + ")"));
            case INVALID_IDENTIFIER -> source.sendFailure(Component.translatable(KEY + "error.invalid_identifier",
                    identifier));
            case INVALID_SUBCLASS -> source.sendFailure(Component.translatable(KEY + "error.invalid_subclass",
                    identifier, subclass));
        }
        return 0;
    }

    private static String normalize(String id) {
        return id.toLowerCase(Locale.ROOT);
    }
}
