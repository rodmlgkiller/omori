package com.omori.omorimod.commands;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.fear.WorldFears;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.stalker.SomethingChase;
import com.omori.omorimod.stalker.SomethingStalker;
import com.omori.omorimod.stalker.StalkConfig;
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
import java.util.function.Predicate;

/**
 * /something [targets] to try SOMETHING out (without targets: whoever says it).
 * <ul>
 * <li>event: it comes to watch them now, already near its fullest, and all goes on from there.
 * <li>minigame (or chase): its chase now.
 * <li>appear, fear &lt;0-1&gt;, reset, status: it appears once; that afraid of it; it goes, the quiet starting again;
 * how things stand.
 * <li>water|dark|spiders event: that fear of the overworld takes them now (SOMETHING IN THE ...).
 * <li>water minigame: under the water of its fight, a black hand coming for them.
 * </ul>
 * Only an OMORI, out of the mod's dimensions, can be watched or taken.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SomethingCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".something.";
    /** How afraid of it an "event" starts them: a few seconds of looking at it short of its fullest. */
    private static final float EVENT_FEAR = 0.85F;

    private SomethingCommand() {
    }

    private interface Who {
        Collection<ServerPlayer> of(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var something = Commands.literal("something").requires(source -> source.hasPermission(2));
        add(something, context -> List.of(context.getSource().getPlayerOrException()));
        var targets = Commands.argument("targets", EntityArgument.players());
        add(targets, context -> EntityArgument.getPlayers(context, "targets"));
        event.getDispatcher().register(something.then(targets));
    }

    private static void add(ArgumentBuilder<CommandSourceStack, ?> node, Who who) {
        node.then(Commands.literal("event").executes(ctx -> each(ctx, who, "event", player -> {
                    if (!SomethingStalker.appearNow(player)) {
                        return false;
                    }
                    SomethingStalker.setFear(player, EVENT_FEAR);
                    return true;
                })))
                .then(Commands.literal("minigame").executes(ctx -> each(ctx, who, "minigame", SomethingStalker::gameNow)))
                .then(Commands.literal("appear").executes(ctx -> each(ctx, who, "appear", SomethingStalker::appearNow)))
                .then(Commands.literal("chase").executes(ctx -> each(ctx, who, "chase", SomethingStalker::takeNow)))
                .then(Commands.literal("fear").then(Commands.argument("fear", FloatArgumentType.floatArg(0, 1))
                        .executes(ctx -> each(ctx, who, "fear", player -> {
                            if (!SomethingStalker.watchable(player)) {
                                return false;
                            }
                            SomethingStalker.setFear(player, FloatArgumentType.getFloat(ctx, "fear"));
                            return true;
                        }))))
                .then(Commands.literal("reset").executes(ctx -> each(ctx, who, "reset", player -> {
                    SomethingStalker.reset(player);
                    SomethingChase.endForTests(player);
                    return true;
                })))
                .then(Commands.literal("status").executes(ctx -> status(ctx, who)));
        for (HsFear.Kind kind : HsFear.Kind.values()) {
            String name = kind == HsFear.Kind.DROWNING ? "water" : kind == HsFear.Kind.HEIGHTS ? "dark" : "spiders";
            var fear = Commands.literal(name).then(Commands.literal("event").executes(ctx -> each(ctx, who, name + ".event", player -> {
                if (!WorldFears.out(player.level().dimension()) || WorldFears.taking(player) || SomethingChase.active(player)) {
                    return false;
                }
                WorldFears.takeForTests(player, kind);
                return true;
            })));
            if (kind == HsFear.Kind.DROWNING) {
                fear.then(Commands.literal("minigame").executes(ctx -> each(ctx, who, "water.minigame", player -> {
                    if (WorldFears.taking(player) || SomethingChase.active(player)) {
                        return false;
                    }
                    FearArena.grabNow(player);
                    return true;
                })));
            }
            node.then(fear);
        }
    }

    private static int each(CommandContext<CommandSourceStack> context, Who who, String what, Predicate<ServerPlayer> act)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = who.of(context);
        int done = 0;
        for (ServerPlayer player : players) {
            if (act.test(player)) {
                done++;
                context.getSource().sendSuccess(() -> Component.translatable(KEY + what, player.getDisplayName()), true);
            } else {
                context.getSource().sendFailure(Component.translatable(KEY + (what.contains(".") ? "cannot.fear" : "cannot"),
                        player.getDisplayName()));
            }
        }
        return done;
    }

    private static int status(CommandContext<CommandSourceStack> context, Who who) throws CommandSyntaxException {
        Collection<ServerPlayer> players = who.of(context);
        for (ServerPlayer player : players) {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "status", player.getDisplayName(),
                    String.format("%.1f", SomethingStalker.outThere(player) / 1200.0), String.format("%.1f", StalkConfig.quietTicks() / 1200.0),
                    Math.round(SomethingStalker.fear(player) * 100),
                    Component.translatable(KEY + (SomethingChase.active(player) ? "status.chased"
                            : SomethingStalker.stalking(player) ? "status.watched" : "status.quiet"))), false);
        }
        return players.size();
    }
}
