package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsFear;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.Locale;

/**
 * /fear <targets> <drowning|heights|spiders> overcome|afraid [forest|world]: whether the fear still stops them in the
 * Vast Forest (forest, the default: OMORI overcomes them later in the story; here, by command; overcome, the fear's
 * place is walked freely, its ladders climbed) or everywhere else (world: the overworld, where beating it in its arena
 * overcomes it). The one is not the other. ... face: into the fear's arena (FearArena).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FearCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".fear.";

    private FearCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        var targets = Commands.argument("targets", EntityArgument.players());
        for (HsFear.Kind kind : HsFear.Kind.values()) {
            String name = kind.name().toLowerCase(Locale.ROOT);
            targets.then(Commands.literal(name)
                    .then(Commands.literal("overcome").executes(ctx -> set(ctx, kind, true, false))
                            .then(Commands.literal("forest").executes(ctx -> set(ctx, kind, true, false)))
                            .then(Commands.literal("world").executes(ctx -> set(ctx, kind, true, true))))
                    .then(Commands.literal("afraid").executes(ctx -> set(ctx, kind, false, false))
                            .then(Commands.literal("forest").executes(ctx -> set(ctx, kind, false, false)))
                            .then(Commands.literal("world").executes(ctx -> set(ctx, kind, false, true))))
                    .then(Commands.literal("face").executes(ctx -> face(ctx, kind))));
        }
        dispatcher.register(Commands.literal("fear").requires(source -> source.hasPermission(2)).then(targets));
    }

    /** Into the fear's arena (FearArena): beaten there, it is overcome (out of the Vast Forest). */
    private static int face(CommandContext<CommandSourceStack> context, HsFear.Kind kind) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            com.omori.omorimod.fear.FearArena.enter(player, com.omori.omorimod.fear.FearArena.Arena.of(kind));
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "face", player.getDisplayName(),
                    Component.translatable("headspace." + OmoriMod.MOD_ID + ".fear." + kind.name().toLowerCase(Locale.ROOT))), true);
        }
        return players.size();
    }

    private static int set(CommandContext<CommandSourceStack> context, HsFear.Kind kind, boolean overcome, boolean world)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            if (world) {
                Headspace.setOvercomeElsewhere(player, kind, overcome);
                if (!overcome) {
                    com.omori.omorimod.fear.WorldFears.forgive(player);
                }
            } else {
                Headspace.setOvercome(player, kind, overcome);
            }
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (overcome ? "overcome" : "afraid") + (world ? ".world" : ""),
                Component.translatable("headspace." + OmoriMod.MOD_ID + ".fear." + kind.name().toLowerCase(Locale.ROOT)), players.size()), true);
        return players.size();
    }
}
