package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** /emotion <targets> [<emotion>]: without an emotion it reports the current one. Only living entities count. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class EmotionCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".emotion.";

    private EmotionCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("emotion")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.entities())
                        .executes(EmotionCommand::query)
                        .then(Commands.argument("emotion", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Emotion.IDS, builder))
                                .executes(EmotionCommand::set)
                        )
                )
        );
    }

    private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String id = StringArgumentType.getString(context, "emotion").toLowerCase(Locale.ROOT);
        Optional<Emotion> parsed = Emotion.byId(id);
        if (parsed.isEmpty()) {
            source.sendFailure(Component.translatable(KEY + "error.invalid", id));
            return 0;
        }
        Emotion emotion = parsed.get();

        List<LivingEntity> targets = livingTargets(context);
        if (targets.isEmpty()) {
            source.sendFailure(Component.translatable(KEY + "error.no_living"));
            return 0;
        }

        List<LivingEntity> immune = targets.stream().filter(target -> !EmotionUtil.canFeel(target, emotion)).toList();
        for (LivingEntity target : immune) {
            source.sendFailure(Component.translatable(KEY + "error.immune", target.getDisplayName(), emotion.displayName()));
        }
        targets = targets.stream().filter(target -> !immune.contains(target)).toList();
        if (targets.isEmpty()) {
            return 0;
        }

        for (LivingEntity target : targets) {
            if (EmotionUtil.setAndSync(target, emotion) && target instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".emotion.updated",
                        emotion.displayName()));
            }
        }

        List<LivingEntity> affected = targets;
        if (affected.size() == 1) {
            source.sendSuccess(() -> Component.translatable(KEY + "set.single",
                    affected.get(0).getDisplayName(), emotion.displayName()), true);
        } else {
            source.sendSuccess(() -> Component.translatable(KEY + "set.multiple",
                    affected.size(), emotion.displayName()), true);
        }
        return affected.size();
    }

    private static int query(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        List<LivingEntity> targets = livingTargets(context);
        if (targets.isEmpty()) {
            source.sendFailure(Component.translatable(KEY + "error.no_living"));
            return 0;
        }
        for (LivingEntity target : targets) {
            source.sendSuccess(() -> Component.translatable(KEY + "query",
                    target.getDisplayName(), EmotionUtil.get(target).displayName()), false);
        }
        return targets.size();
    }

    private static List<LivingEntity> livingTargets(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return EntityArgument.getEntities(context, "targets").stream()
                .filter(LivingEntity.class::isInstance)
                .map(LivingEntity.class::cast)
                .toList();
    }
}
