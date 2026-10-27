package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.hector.Hector;
import com.omori.omorimod.hector.HectorSettings;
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
 * /hector, for trying out what HECTOR tells OMORI (hector/Hector):
 * <ul>
 * <li>/hector status [targets]: what he tells each, when he can say each line again, the nearest player and whether
 * one is watching, whether OMORI is in a combat with another player;</li>
 * <li>/hector say near|watching [targets]: his line now (nothing checked);</li>
 * <li>/hector set near|watching on|off [targets]: what he tells, as chosen in the menu;</li>
 * <li>/hector cooldown reset [targets]: both his lines ready again.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class HectorCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".hector.";

    private HectorCommand() {
    }

    private interface Each {
        void run(ServerPlayer player);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        var root = Commands.literal("hector").requires(source -> source.hasPermission(2));
        root.then(Commands.literal("status")
                .executes(ctx -> status(ctx, java.util.List.of(ctx.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> status(ctx, EntityArgument.getPlayers(ctx, "targets")))));
        var say = Commands.literal("say");
        var set = Commands.literal("set");
        for (Hector.Line line : Hector.Line.values()) {
            String name = line.name().toLowerCase(Locale.ROOT);
            say.then(each(Commands.literal(name), "say." + name, player -> Hector.tell(player, line)));
            var setLine = Commands.literal(name);
            for (boolean on : new boolean[]{true, false}) {
                setLine.then(each(Commands.literal(on ? "on" : "off"), "set." + name + "." + (on ? "on" : "off"), player -> {
                    HectorSettings now = Hector.settings(player);
                    Hector.set(player, line == Hector.Line.NEAR ? now.withNear(on) : now.withWatching(on));
                }));
            }
            set.then(setLine);
        }
        root.then(say).then(set);
        root.then(Commands.literal("cooldown").then(each(Commands.literal("reset"), "cooldown", Hector::resetCooldowns)));
        dispatcher.register(root);
    }

    /** The node done for the one running it, or for [targets]: then "done" said. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> each(
            com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> node, String done, Each action) {
        return node.executes(ctx -> run(ctx, java.util.List.of(ctx.getSource().getPlayerOrException()), done, action))
                .then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), done, action)));
    }

    private static int run(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, String done, Each action) {
        targets.forEach(action::run);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + done, targets.size()), true);
        return targets.size();
    }

    private static int status(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets) throws CommandSyntaxException {
        for (ServerPlayer target : targets) {
            HectorSettings settings = Hector.settings(target);
            ServerPlayer near = Hector.near(target), watching = Hector.watching(target);
            String nearest = near == null ? "-" : near.getName().getString() + " (" + Math.round(near.distanceTo(target)) + ")";
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "status", target.getDisplayName(), Hector.has(target),
                    onOff(settings.near()), Hector.cooldownLeft(target, Hector.Line.NEAR) / 20, onOff(settings.watching()),
                    Hector.cooldownLeft(target, Hector.Line.WATCHING) / 20, nearest, watching == null ? "-" : watching.getName().getString(),
                    OmoriBattle.inPlayerCombat(target)), false);
        }
        return targets.size();
    }

    private static String onOff(boolean on) {
        return on ? "on" : "off";
    }
}
