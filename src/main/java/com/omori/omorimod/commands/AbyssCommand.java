package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiPools;
import com.omori.omorimod.abyss.AbyssBuilder;
import com.omori.omorimod.abyss.AbyssLayout;
import com.omori.omorimod.abyss.TheAbyss;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * /abyss: THE ABYSS's state (abyss/TheAbyss), for whoever runs the world:
 * <ul>
 * <li>/abyss enter [targets]: down into it, at its ENTRANCE, as through one of the DEEP WELL's holes; /abyss leave
 * [targets]: back up, as by a ray of light; /abyss floor (entrance, hub, lower_1 .. lower_4, lair) [targets]: to that
 * floor, where OMORI comes to it;</li>
 * <li>/abyss abbi revive: ABBI back in her lair, asleep, never fought (the HANGMAN back with her), however she was left
 * and as often as it is asked (she wakes as soon as anyone not just watching comes near, whatever it plays as); spare:
 * forgiven; kill: gone, her EYE left where she was;</li>
 * <li>/abyss tentacles: her pools across HEADSPACE (abyss/AbbiPools), where each is, what it brings and how it is for
 * whoever asks; tp (1 .. 5): set down in front of one; reset [targets]: theirs as before any gave (their knife the SHINY
 * KNIFE again), to be given again;</li>
 * <li>/abyss regenerate: THE ABYSS built again from its maps, its creatures and figures put back (whoever is down there
 * set down at its ENTRANCE); /abyss reset: all of it as the first time (regenerated, ABBI asleep);</li>
 * <li>/abyss status: how it is.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class AbyssCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".abyss.";

    private AbyssCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("abyss")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enter")
                        .executes(ctx -> enter(ctx, List.of(ctx.getSource().getPlayerOrException()), AbyssLayout.Floor.ENTRANCE))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> enter(ctx, EntityArgument.getPlayers(ctx, "targets"), AbyssLayout.Floor.ENTRANCE))))
                .then(Commands.literal("leave")
                        .executes(ctx -> leave(ctx, List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> leave(ctx, EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("floor")
                        .then(Commands.argument("floor", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(AbyssLayout.Floor.values()).map(f -> f.key), builder))
                                .executes(ctx -> enter(ctx, List.of(ctx.getSource().getPlayerOrException()), floor(ctx)))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> enter(ctx, EntityArgument.getPlayers(ctx, "targets"), floor(ctx))))))
                .then(Commands.literal("abbi")
                        .then(Commands.literal("revive").executes(ctx -> abbi(ctx, TheAbyss.Abbi.THERE)))
                        .then(Commands.literal("spare").executes(ctx -> abbi(ctx, TheAbyss.Abbi.SPARED)))
                        .then(Commands.literal("kill").executes(ctx -> abbi(ctx, TheAbyss.Abbi.GONE))))
                .then(Commands.literal("tentacles")
                        .executes(AbyssCommand::tentacles)
                        .then(Commands.literal("tp").then(Commands.argument("pool", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, AbbiPools.POOLS.size()))
                                .executes(ctx -> tentacleTp(ctx, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "pool")))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> tentaclesReset(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> tentaclesReset(ctx, EntityArgument.getPlayers(ctx, "targets"))))))
                .then(Commands.literal("regenerate").executes(AbyssCommand::regenerate))
                .then(Commands.literal("reset").executes(AbyssCommand::reset))
                .then(Commands.literal("status").executes(AbyssCommand::status)));
    }

    /** ABBI's pools across HEADSPACE (abyss/AbbiPools): where each is, what it brings, and how it is for whoever asks. */
    private static int tentacles(CommandContext<CommandSourceStack> context) {
        ServerPlayer asking = context.getSource().getPlayer();
        for (AbbiPools.Pool pool : AbbiPools.POOLS) {
            BlockPos at = AbbiPools.pos(pool);
            Component state = Component.translatable(KEY + "tentacles." + (asking != null && AbbiPools.emptyFor(asking, pool) ? "empty" : "there"));
            context.getSource().sendSuccess(() -> Component.translatable(KEY + "tentacles.pool", pool.index() + 1,
                    Component.translatable("abyss." + OmoriMod.MOD_ID + ".pool.at." + pool.key()), at.getX(), at.getY(), at.getZ(),
                    AbbiPools.giftName(pool), state), false);
        }
        return AbbiPools.POOLS.size();
    }

    /** Whoever asks, set down in front of one of them. */
    private static int tentacleTp(CommandContext<CommandSourceStack> context, int number) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        AbbiPools.Pool pool = AbbiPools.POOLS.get(number - 1);
        if (pool.map() == com.omori.omorimod.headspace.Headspace.NEIGHBORS_ROOM) {
            com.omori.omorimod.neighbors.NeighborsRoom.arrive(player);
            BlockPos at = AbbiPools.pos(pool);
            player.teleportTo(player.serverLevel(), at.getX() + 3.5, at.getY(), at.getZ() + 0.5, 90, 10);
        } else {
            if (!com.omori.omorimod.headspace.ForestSegments.open(player.server, pool.map())) {
                throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.translatable(KEY + "tentacles.closed")).create();
            }
            // (The tile under it, looking up at it.)
            com.omori.omorimod.headspace.Headspace.go(player, pool.map(), pool.tx(), pool.ty() + 1, 8);
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "tentacles.tp", number,
                Component.translatable("abyss." + OmoriMod.MOD_ID + ".pool.at." + pool.key())), true);
        return 1;
    }

    private static int tentaclesReset(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets) {
        for (ServerPlayer target : targets) {
            AbbiPools.reset(target);
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "tentacles.reset", targets.size()), true);
        return targets.size();
    }

    private static AbyssLayout.Floor floor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        AbyssLayout.Floor floor = AbyssLayout.Floor.of(StringArgumentType.getString(context, "floor"));
        if (floor == null) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.translatable(KEY + "no_floor")).create();
        }
        return floor;
    }

    private static int enter(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets, AbyssLayout.Floor floor) {
        for (ServerPlayer target : targets) {
            TheAbyss.sendTo(target, floor);
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "enter", targets.size(), floor.key), true);
        return targets.size();
    }

    private static int leave(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets) {
        int left = 0;
        for (ServerPlayer target : targets) {
            if (TheAbyss.isIn(target.level())) {
                TheAbyss.up(target);
                left++;
            }
        }
        int count = left;
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "leave", count), true);
        return left;
    }

    private static int abbi(CommandContext<CommandSourceStack> context, TheAbyss.Abbi fate) {
        MinecraftServer server = context.getSource().getServer();
        if (fate == TheAbyss.Abbi.THERE) {
            // (However she was left: gone, forgiven, beaten with nothing said yet, in the middle of her fight.)
            TheAbyss.revive(server);
        } else {
            // (Gone by command: her EYE is left there again.)
            TheAbyss.setAbbi(server, TheAbyss.Abbi.THERE);
            TheAbyss.setAbbi(server, fate);
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "abbi." + fate.name().toLowerCase(java.util.Locale.ROOT)), true);
        return 1;
    }

    private static int regenerate(CommandContext<CommandSourceStack> context) {
        ServerLevel abyss = context.getSource().getServer().getLevel(TheAbyss.LEVEL);
        if (abyss == null) {
            return 0;
        }
        TheAbyss.renew(abyss);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "regenerate"), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> context) {
        TheAbyss.reset(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "reset"), true);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        MinecraftServer server = context.getSource().getServer();
        TheAbyss.Abbi fate = TheAbyss.abbi(server);
        int built = TheAbyss.built(server);
        ServerLevel abyss = server.getLevel(TheAbyss.LEVEL);
        int there = abyss == null ? 0 : abyss.players().size();
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "status", Component.translatable(KEY + "abbi.is." + fate.name().toLowerCase(java.util.Locale.ROOT)),
                Component.translatable(KEY + (built >= AbyssBuilder.VERSION ? "built" : built > 0 ? "built.old" : "built.not")), there), false);
        if (fate == TheAbyss.Abbi.GONE) {
            context.getSource().sendSuccess(() -> Component.translatable(KEY + (TheAbyss.eyeTaken(server) ? "eye.taken" : "eye.left")), false);
        }
        return 1;
    }
}
