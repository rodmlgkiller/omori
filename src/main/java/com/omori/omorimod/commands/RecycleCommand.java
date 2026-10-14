package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.recycle.RecycleMachine;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /recycle reset: the playground's RECYCLING MACHINE as new (asking for its first things, nothing given). /recycle
 * remove: its coming undone (not there, as new; passing the mark again, it glitches into being again).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class RecycleCommand {

    private RecycleCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("recycle").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reset").executes(context -> {
                    RecycleMachine.reset(context.getSource().getServer());
                    context.getSource().sendSuccess(() -> Component.translatable("command." + OmoriMod.MOD_ID + ".recycle.reset"), true);
                    return 1;
                }))
                // Its coming undone (ForestStory back to before it): gone, as new; walking past the mark again, it comes.
                .then(Commands.literal("remove").executes(context -> {
                    var server = context.getSource().getServer();
                    if (!ForestStory.machineThere(server)) {
                        context.getSource().sendFailure(Component.translatable("command." + OmoriMod.MOD_ID + ".recycle.not_there"));
                        return 0;
                    }
                    ForestStory.reset(server, ForestStory.Stage.WARNED);
                    RecycleMachine.reset(server);
                    context.getSource().sendSuccess(() -> Component.translatable("command." + OmoriMod.MOD_ID + ".recycle.remove"), true);
                    return 1;
                })));
    }
}
