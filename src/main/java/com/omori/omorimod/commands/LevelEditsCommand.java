package com.omori.omorimod.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.LevelEdits;
import com.omori.omorimod.network.LevelEditPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * /leveledits: the Vast Forest's heights changed with the LEVEL WAND (headspace/LevelEdits): how many tiles, per map, and
 * where they are kept; /leveledits clear [map]: undone (the maps as their files have them).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class LevelEditsCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".leveledits.";

    private LevelEditsCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("leveledits").requires(source -> source.hasPermission(2))
                .executes(LevelEditsCommand::list)
                .then(Commands.literal("clear")
                        .executes(c -> clear(c, null))
                        .then(Commands.argument("map", IntegerArgumentType.integer(0)).executes(c -> clear(c, IntegerArgumentType.getInteger(c, "map"))))));
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        Map<Integer, Integer> counts = LevelEdits.counts();
        if (counts.isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable(KEY + "none"), false);
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable(KEY + "list", counts.toString(), LevelEdits.file().toString()), false);
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int clear(CommandContext<CommandSourceStack> c, @Nullable Integer map) {
        Map<Integer, List<int[]>> cleared = LevelEdits.clear(map);
        ServerLevel forest = c.getSource().getServer().getLevel(Headspace.LEVEL);
        if (forest != null) {
            for (var e : cleared.entrySet()) {
                Headspace.relayOut(forest, e.getKey());
                PacketDistributor.sendToPlayersInDimension(forest, new LevelEditPayload(e.getKey(), e.getValue()));
            }
        }
        c.getSource().sendSuccess(() -> Component.translatable(KEY + "cleared", cleared.keySet().toString()), true);
        return cleared.size();
    }
}
