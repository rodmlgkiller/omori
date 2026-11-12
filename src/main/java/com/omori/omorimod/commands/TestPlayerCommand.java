package com.omori.omorimod.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /testplayer (the user's: "un comando que ponga un jugador falso donde estés", to try on a player what is done to
 * players, as TRIP): for whoever runs the world.
 * <ul>
 * <li>/testplayer: one more test player (testplayer/TestPlayer: a player with nobody behind it, seen and hurt as any)
 * two blocks before who asks, facing it; "Test1", "Test2"... up to eight at once.</li>
 * <li>/testplayer remove: all of them taken away.</li>
 * </ul>
 * Each is a player by its name to every other command (/emotion Test1 sad, /effect give Test1 ..., /tp Test1 ...).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class TestPlayerCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".testplayer.";

    private TestPlayerCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("testplayer")
                .requires(source -> source.hasPermission(2))
                .executes(TestPlayerCommand::put)
                .then(Commands.literal("remove").executes(TestPlayerCommand::remove)));
    }

    private static int put(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer asker = context.getSource().getPlayerOrException();
        TestPlayer player = TestPlayers.before(asker);
        if (player == null) {
            context.getSource().sendFailure(Component.translatable(KEY + "full", TestPlayers.MOST));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "put", player.getGameProfile().getName()), true);
        return TestPlayers.count();
    }

    private static int remove(CommandContext<CommandSourceStack> context) {
        int gone = TestPlayers.removeAll();
        if (gone == 0) {
            context.getSource().sendFailure(Component.translatable(KEY + "none"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "removed", gone), true);
        return gone;
    }
}
