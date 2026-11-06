package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
 * request [1-6]: asking for that one of its requests (nothing given for it yet; what it gave before stays given; the 6th,
 * TV GIRL's, typed in for it), or, alone, which it asks for now. /recycle remove: its coming undone (not there, as new;
 * passing the mark again, it glitches into being again).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class RecycleCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".recycle.";

    private RecycleCommand() {
    }

    /** What a request asks for and gives, for its messages: its number, its things, what it gives. */
    private static Object[] said(int index) {
        RecycleMachine.Request request = RecycleMachine.REQUESTS.get(index);
        return new Object[]{index + 1, RecycleMachine.describe(request), request.reward().get().getHoverName()};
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
                // One of its requests in particular (1 to 7; TV GIRL's typed in then), nothing given for it yet; alone, which
                // it asks for now.
                .then(Commands.literal("request")
                        .executes(context -> {
                            var server = context.getSource().getServer();
                            int now = RecycleMachine.request(server);
                            boolean asking = now < RecycleMachine.REQUESTS.size() && (now != RecycleMachine.TV_GIRLS_REQUEST || RecycleMachine.typedIn(server));
                            context.getSource().sendSuccess(() -> asking ? Component.translatable(KEY + "request.now", said(now))
                                    : Component.translatable(KEY + "request.none"), false);
                            return now + 1;
                        })
                        .then(Commands.argument("request", IntegerArgumentType.integer(1, RecycleMachine.REQUESTS.size())).executes(context -> {
                            int request = IntegerArgumentType.getInteger(context, "request");
                            if (request - 1 == RecycleMachine.TV_GIRLS_REQUEST) {
                                RecycleMachine.typeIn(context.getSource().getServer());
                            }
                            RecycleMachine.ask(context.getSource().getServer(), request - 1);
                            context.getSource().sendSuccess(() -> Component.translatable(KEY + "request", said(request - 1)), true);
                            return request;
                        })))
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
