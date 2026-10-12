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
 * /fear <targets> <drowning|heights|spiders> overcome|afraid: whether the Vast Forest's fear still stops them (OMORI
 * overcomes them later in the story; here, by command). Overcome, the fear's place is walked freely (the ladder up to
 * KITE KID's pinwheels can be climbed). ... face: into the fear's arena (FearArena), where beating it overcomes it.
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
                    .then(Commands.literal("overcome").executes(ctx -> set(ctx, kind, true)))
                    .then(Commands.literal("afraid").executes(ctx -> set(ctx, kind, false)))
                    .then(Commands.literal("face").executes(ctx -> face(ctx, kind))));
        }
        dispatcher.register(Commands.literal("fear").requires(source -> source.hasPermission(2)).then(targets));
    }

    /** Into the fear's arena (FearArena): beaten there, it is overcome. */
    private static int face(CommandContext<CommandSourceStack> context, HsFear.Kind kind) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            com.omori.omorimod.fear.FearArena.enter(player, com.omori.omorimod.fear.FearArena.Arena.of(kind));
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "face", player.getDisplayName(),
                    Component.translatable("headspace." + OmoriMod.MOD_ID + ".fear." + kind.name().toLowerCase(Locale.ROOT))), true);
        }
        return players.size();
    }

    private static int set(CommandContext<CommandSourceStack> context, HsFear.Kind kind, boolean overcome) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            Headspace.setOvercome(player, kind, overcome);
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (overcome ? "overcome" : "afraid"),
                Component.translatable("headspace." + OmoriMod.MOD_ID + ".fear." + kind.name().toLowerCase(Locale.ROOT)), players.size()), true);
        return players.size();
    }
}
