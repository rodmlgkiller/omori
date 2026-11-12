package com.omori.omorimod.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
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
 * two blocks before who asks, facing it; "Test1", "Test2"... up to eight at once. With a player's 20 of health, in
 * nothing.</li>
 * <li>/testplayer hp (1 to 1024): with that much health instead (the user's: "/testplayer hp 100").</li>
 * <li>... armored: in a whole set of netherite armor, unbreakable, each piece with Protection IV (the user's:
 * "/testplayer hp 100 armored"); /testplayer armored: so, with a player's 20.</li>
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
                .executes(ctx -> put(ctx, TestPlayers.HP, false))
                .then(Commands.literal("armored").executes(ctx -> put(ctx, TestPlayers.HP, true)))
                .then(Commands.literal("hp")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, TestPlayers.MOST_HP))
                                .executes(ctx -> put(ctx, IntegerArgumentType.getInteger(ctx, "amount"), false))
                                .then(Commands.literal("armored").executes(ctx -> put(ctx, IntegerArgumentType.getInteger(ctx, "amount"), true)))))
                .then(Commands.literal("remove").executes(TestPlayerCommand::remove)));
    }

    private static int put(CommandContext<CommandSourceStack> context, int hp, boolean armored) throws CommandSyntaxException {
        ServerPlayer asker = context.getSource().getPlayerOrException();
        TestPlayer player = TestPlayers.before(asker, hp, armored);
        if (player == null) {
            context.getSource().sendFailure(Component.translatable(KEY + "full", TestPlayers.MOST));
            return 0;
        }
        Component how = Component.translatable(KEY + (armored ? "hp_armored" : "hp"), hp);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "put", player.getGameProfile().getName(), how), true);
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
