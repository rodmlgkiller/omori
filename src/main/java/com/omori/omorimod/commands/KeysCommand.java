package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.hangman.KeyEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * /keys <targets>: their HANGMAN KEYS. /keys <targets> give <letter|all> (silently), pickup <letter> (with OMORI's
 * pickup scene), take <letter|all>, reset (no KEYS, not inert).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class KeysCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".keys.";

    private KeysCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        List<String> letters = new ArrayList<>();
        letters.add("all");
        for (char letter : Hangman.ALPHABET.toCharArray()) {
            letters.add(String.valueOf(letter).toLowerCase(Locale.ROOT));
        }
        dispatcher.register(Commands.literal("keys")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(KeysCommand::show)
                        .then(Commands.literal("give").then(Commands.argument("letter", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(letters, builder))
                                .executes(ctx -> change(ctx, true))))
                        .then(Commands.literal("take").then(Commands.argument("letter", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(letters, builder))
                                .executes(ctx -> change(ctx, false))))
                        .then(Commands.literal("pickup").then(Commands.argument("letter", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(letters.subList(1, letters.size()), builder))
                                .executes(KeysCommand::pickUp)))
                        .then(Commands.literal("reset").executes(KeysCommand::reset))));
    }

    /** The letters a "letter" argument names: one letter, or "all". */
    private static String letters(CommandContext<CommandSourceStack> context) {
        String letter = StringArgumentType.getString(context, "letter").toUpperCase(Locale.ROOT);
        if (letter.equals("ALL")) {
            return Hangman.ALPHABET;
        }
        return letter.length() == 1 && Hangman.ALPHABET.contains(letter) ? letter : "";
    }

    private static int change(CommandContext<CommandSourceStack> context, boolean give) throws CommandSyntaxException {
        String letters = letters(context);
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        if (letters.isEmpty()) {
            return 0;
        }
        for (ServerPlayer target : targets) {
            KeyData data = Hangman.get(target);
            for (char letter : letters.toCharArray()) {
                data = give ? data.with(letter) : data.without(letter);
            }
            Hangman.set(target, data);
        }
        String shown = StringArgumentType.getString(context, "letter").toUpperCase(Locale.ROOT);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (give ? "give" : "take"), shown, targets.size()), true);
        return targets.size();
    }

    private static int pickUp(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String letters = letters(context);
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        if (letters.length() != 1) {
            return 0;
        }
        for (ServerPlayer target : targets) {
            KeyEntity.pickUp(target, letters.charAt(0));
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "give", letters, targets.size()), true);
        return targets.size();
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        targets.forEach(target -> Hangman.set(target, KeyData.EMPTY));
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "reset", targets.size()), true);
        return targets.size();
    }

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            KeyData data = Hangman.get(target);
            if (data.letters().isEmpty()) {
                context.getSource().sendSuccess(() -> Component.translatable(KEY + "none", target.getDisplayName()), false);
            } else {
                String list = String.join(" ", data.letters()) + " (" + Hangman.state(data) + (data.inert() ? ", inert" : "") + ")";
                context.getSource().sendSuccess(() -> Component.translatable(KEY + "list", target.getDisplayName(), list), false);
            }
        }
        return targets.size();
    }
}
