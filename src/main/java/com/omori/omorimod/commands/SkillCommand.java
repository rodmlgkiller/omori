package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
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
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Debug: /skill <targets> grant|revoke <skill|all> gives or takes skills whatever the level (OBSERVE is only learned
 * this way for now); /skill <targets> lists the skills they know.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SkillCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".skill.";
    private static final String ALL = "all";

    private SkillCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("skill")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(SkillCommand::list)
                        .then(Commands.literal("grant")
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ids(), builder))
                                        .executes(ctx -> change(ctx, "grant", SkillUtil::grant))))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ids(), builder))
                                        .executes(ctx -> change(ctx, "revoke", SkillUtil::revoke))))));
    }

    private static Stream<String> ids() {
        return Stream.concat(Stream.of(ALL), Arrays.stream(Skill.values()).map(Skill::id));
    }

    private static int change(CommandContext<CommandSourceStack> context, String action,
                              BiConsumer<ServerPlayer, Skill> operation) throws CommandSyntaxException {
        String argument = StringArgumentType.getString(context, "skill");
        Skill one = Skill.byId(argument);
        List<Skill> skills = argument.equals(ALL) ? List.of(Skill.values()) : one == null ? List.of() : List.of(one);
        if (skills.isEmpty()) {
            context.getSource().sendFailure(Component.translatable(KEY + "error.unknown", argument));
            return 0;
        }
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            skills.forEach(skill -> operation.accept(target, skill));
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, argument, targets.size()), true);
        return targets.size();
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer target : targets) {
            String learned = SkillUtil.learned(target).stream().map(Skill::id).collect(Collectors.joining(", "));
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "list", target.getDisplayName(),
                    learned.isEmpty() ? "-" : learned), false);
        }
        return targets.size();
    }
}
