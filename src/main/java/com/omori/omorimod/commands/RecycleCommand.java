package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.recycle.RecycleMachine;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /recycle reset: the playground's RECYCLING MACHINE as new (asking for its first things, nothing given). */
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
                })));
    }
}
