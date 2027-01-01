package com.omori.omorimod.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.stairs.HandStairsStory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * /blackspace [targets]: to BLACK SPACE. /blackspace <targets> leave: back to where they were. /blackspace <targets>
 * reset: their way through it starts over. /blackspace <targets> sequence <1..19>: straight into one of its sequences.
 * /blackspace [targets] stranger: to STRANGER's fight. /blackspace [targets] stairs: to what comes after it. /blackspace
 * [targets] picnic: to what is at that staircase's top. /blackspace [targets] church: to the CHURCH OF SOMETHING as it is
 * once STRANGER is beaten.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BlackSpaceCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".blackspace.";

    private BlackSpaceCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("blackspace")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "enter", BlackSpace::send))
                // STRANGER's fight, begun again, and there (ChurchStranger#toFight).
                .then(Commands.literal("stranger")
                        .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "stranger", ChurchStranger::toFight)))
                // What comes after it: the stage with it beaten, the way down to the hall open (stairs/HandStairsStory#toHall).
                .then(Commands.literal("stairs")
                        .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "stairs", HandStairsStory::toHall)))
                // ...and what the staircase there leads to: "Mari?" at the playground's picnic, in the white (headspace/ByYourSide).
                .then(Commands.literal("picnic")
                        .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "picnic", HandStairsStory::toPicnic)))
                // The CHURCH OF SOMETHING, STRANGER hung there (stairs/HandStairsStory#toChurch).
                .then(Commands.literal("church")
                        .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), "church", HandStairsStory::toChurch)))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "enter", BlackSpace::send))
                        .then(Commands.literal("leave")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "leave", BlackSpace::leave)))
                        .then(Commands.literal("reset")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "reset", BlackSpace::reset)))
                        .then(Commands.literal("stranger")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "stranger", ChurchStranger::toFight)))
                        .then(Commands.literal("stairs")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "stairs", HandStairsStory::toHall)))
                        .then(Commands.literal("picnic")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "picnic", HandStairsStory::toPicnic)))
                        .then(Commands.literal("church")
                                .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), "church", HandStairsStory::toChurch)))
                        .then(Commands.literal("sequence")
                                .then(Commands.argument("number", IntegerArgumentType.integer(1, BlackSpaceSequence.ALL.size()))
                                        .executes(ctx -> {
                                            BlackSpaceSequence sequence = BlackSpaceSequence.ALL.get(IntegerArgumentType.getInteger(ctx, "number") - 1);
                                            return run(ctx, EntityArgument.getPlayers(ctx, "targets"), "sequence",
                                                    player -> BlackSpace.goTo(player, sequence));
                                        })))));
    }

    private static int run(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, String action,
                           Consumer<ServerPlayer> operation) {
        targets.forEach(operation);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + action, targets.size()), true);
        return targets.size();
    }
}
