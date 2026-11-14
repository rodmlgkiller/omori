package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.RedOrb;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.BattleState;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * /followup: an OMORI's follow-ups (followup/FollowUps).
 * <ul>
 * <li>/followup info [player]: how far it has come (THE ABYSS's red sphere not found; absorbed, TV GIRL waiting for it;
 * it has its follow-ups), its ENERGY, the one it has ready. Its own: anyone; another player's: whoever runs the
 * world.</li>
 * <li>/followup stage (none, absorbed, unlocked) [targets]; /followup energy (0 to 10) [targets]: in a fight from now,
 * with that much; /followup ready (attack_again, trip, final_strike) [targets]: that one ready, whatever its ENERGY bar
 * says (it still takes its ENERGY when it happens); /followup orb: to THE ABYSS, a few steps before its red sphere. All
 * for whoever runs the world.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FollowUpCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".followup.";
    private static final String[] STAGES = {"none", "absorbed", "unlocked"};
    /** /followup orb: how far before the sphere (to its west, where one comes up to it from) it sets one down. */
    private static final double ORB_BEFORE = 9;

    private FollowUpCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("followup")
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> info(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("stage")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("stage", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(STAGES, builder))
                                .executes(ctx -> stage(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> stage(ctx, EntityArgument.getPlayers(ctx, "targets"))))))
                .then(Commands.literal("energy")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("energy", IntegerArgumentType.integer(0, BattleState.MAX_ENERGY))
                                .executes(ctx -> energy(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> energy(ctx, EntityArgument.getPlayers(ctx, "targets"))))))
                .then(Commands.literal("ready")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("followup", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(FollowUp.values()).map(FollowUp::id), builder))
                                .executes(ctx -> ready(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> ready(ctx, EntityArgument.getPlayers(ctx, "targets"))))))
                .then(Commands.literal("orb")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> orb(ctx))));
    }

    /** What is told of a player's follow-ups (each line by itself: the tests read them too). */
    public static List<Component> lines(ServerPlayer player) {
        FollowUp ready = FollowUps.armed(player) != null ? FollowUps.armed(player) : com.omori.omorimod.followup.HappyFollowUps.goingForTests(player);
        return List.of(
                Component.translatable(KEY + "stage", player.getDisplayName(), Component.translatable(KEY + "stage." + STAGES[FollowUps.stage(player)])),
                Component.translatable(KEY + "energy", OmoriBattle.energy(player), BattleState.MAX_ENERGY,
                        Component.translatable(KEY + (FollowUps.barShown(player) ? "bar.shown" : "bar.hidden"))),
                ready == null ? Component.translatable(KEY + "ready.none") : Component.translatable(KEY + "ready", ready.displayName(), ready.energy(player)));
    }

    private static int info(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        for (Component line : lines(player)) {
            ctx.getSource().sendSuccess(() -> line, false);
        }
        return FollowUps.stage(player);
    }

    private static int stage(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) throws CommandSyntaxException {
        int stage = Arrays.asList(STAGES).indexOf(StringArgumentType.getString(ctx, "stage"));
        if (stage < 0) {
            throw new SimpleCommandExceptionType(Component.translatable(KEY + "no_stage")).create();
        }
        for (ServerPlayer player : targets) {
            FollowUps.setStage(player, stage);
            ctx.getSource().sendSuccess(() -> lines(player).get(0), true);
        }
        return targets.size();
    }

    private static int energy(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
        int energy = IntegerArgumentType.getInteger(ctx, "energy");
        for (ServerPlayer player : targets) {
            OmoriBattle.setEnergyForTests(player, energy);
            ctx.getSource().sendSuccess(() -> lines(player).get(1), true);
        }
        return targets.size();
    }

    private static int ready(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) throws CommandSyntaxException {
        FollowUp what = FollowUp.byId(StringArgumentType.getString(ctx, "followup"));
        if (what == null) {
            throw new SimpleCommandExceptionType(Component.translatable(KEY + "no_followup")).create();
        }
        if (what == FollowUp.TRICKSHOT) {
            // (It needs whom to throw at: picked on its wheel.)
            throw new SimpleCommandExceptionType(Component.translatable(KEY + "needs_target", what.displayName())).create();
        }
        int done = 0;
        for (ServerPlayer player : targets) {
            if (FollowUps.armForTests(player, what)) {
                done++;
                ctx.getSource().sendSuccess(() -> lines(player).get(2), true);
            } else {
                ctx.getSource().sendFailure(Component.translatable(KEY + "locked", player.getDisplayName()));
            }
        }
        return done;
    }

    /** To THE ABYSS, a few steps to the west of its red sphere, looking at it. */
    private static int orb(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        TheAbyss.sendTo(player, new Vec3(RedOrb.X - ORB_BEFORE, RedOrb.FLOOR.y + 1, RedOrb.Z), -90);
        ctx.getSource().sendSuccess(() -> Component.translatable(KEY + "orb"), true);
        return 1;
    }
}
