package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.FoggyPier;
import com.omori.omorimod.headspace.MailboxShop;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.headspace.MariShop;
import com.omori.omorimod.headspace.MariStory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /mari reset|summon|revive|follow|stay|restock|shop|pier [player]: the world's "Mari?" by command (the player: the one running
 * it, if none is given).
 * <ul>
 * <li>reset: gone for good, as if she had never appeared (her cinematic comes again at the playground);</li>
 * <li>summon: there next to the player, following it (no cinematic);</li>
 * <li>revive: back on her feet from TOAST, HEART and JUICE full;</li>
 * <li>follow / stay: she follows the player, or waits where she is for it;</li>
 * <li>restock: the MAILBOX's things back in stock;</li>
 * <li>shop [none|back|open]: where her lemonade stand and shop are in the story (MariShop), or put there: before
 * the stand, the stand over (the MAILBOX still at the playground), her shop; she follows the player.</li>
 * <li>pier [none|arrived|lost|found|done]: how far the player has come on the FOGGY BRIDGE's pier with her (FoggyPier),
 * or put there.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MariCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".mari.";

    private MariCommand() {
    }

    private interface Action {
        boolean run(ServerPlayer player) throws CommandSyntaxException;
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("mari").requires(source -> source.hasPermission(2));
        add(root, "reset", player -> {
            MariStory.reset(player);
            return true;
        });
        add(root, "summon", player -> MariStory.summonFor(player) != null);
        add(root, "revive", player -> {
            MariEntity mari = MariStory.find(player.server);
            if (mari == null || !mari.isToast()) {
                return false;
            }
            mari.revive();
            return true;
        });
        add(root, "follow", player -> {
            MariEntity mari = MariStory.find(player.server);
            if (mari == null) {
                return false;
            }
            mari.setOwner(player.getUUID());
            return true;
        });
        add(root, "stay", player -> {
            MariEntity mari = MariStory.find(player.server);
            if (mari == null) {
                return false;
            }
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.getNavigation().stop();
            return true;
        });
        add(root, "restock", player -> {
            MailboxShop.restock(player);
            return true;
        });
        root.then(Commands.literal("shop")
                .executes(ctx -> {
                    String now = MariShop.stage(ctx.getSource().getServer()).name().toLowerCase(java.util.Locale.ROOT);
                    ctx.getSource().sendSuccess(() -> Component.translatable(KEY + "shop", now), false);
                    return 1;
                })
                .then(Commands.argument("stage", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"none", "back", "open"}, builder))
                        .executes(ctx -> shop(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> shop(ctx, EntityArgument.getPlayer(ctx, "player"))))));
        root.then(Commands.literal("pier")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    String now = FoggyPier.stage(player).name().toLowerCase(java.util.Locale.ROOT);
                    ctx.getSource().sendSuccess(() -> Component.translatable(KEY + "pier", player.getDisplayName(), now), false);
                    return 1;
                })
                .then(Commands.argument("stage", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(FoggyPier.Stage.values())
                                .map(s -> s.name().toLowerCase(java.util.Locale.ROOT)), builder))
                        .executes(ctx -> pier(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> pier(ctx, EntityArgument.getPlayer(ctx, "player"))))));
        dispatcher.register(root);
    }

    /** /mari pier [stage] [player]: how far the player has come on the FOGGY BRIDGE's pier with her, or put there. */
    private static int pier(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        String id = StringArgumentType.getString(context, "stage").toLowerCase(java.util.Locale.ROOT);
        FoggyPier.Stage stage = java.util.Arrays.stream(FoggyPier.Stage.values())
                .filter(s -> s.name().toLowerCase(java.util.Locale.ROOT).equals(id)).findFirst().orElse(null);
        if (stage == null) {
            context.getSource().sendFailure(Component.translatable(KEY + "pier.unknown", id));
            return 0;
        }
        FoggyPier.set(player, stage);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "pier.set", player.getDisplayName(), id), true);
        return 1;
    }

    private static int shop(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        String id = StringArgumentType.getString(context, "stage").toLowerCase(java.util.Locale.ROOT);
        MariShop.Stage stage = switch (id) {
            case "none" -> MariShop.Stage.NONE;
            case "back" -> MariShop.Stage.BACK;
            case "open" -> MariShop.Stage.OPEN;
            default -> null;
        };
        if (stage == null || !MariShop.toStage(player, stage)) {
            context.getSource().sendFailure(Component.translatable(KEY + "shop.unknown", id));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "shop." + id), true);
        return 1;
    }

    private static void add(LiteralArgumentBuilder<CommandSourceStack> root, String name, Action action) {
        root.then(Commands.literal(name)
                .executes(ctx -> run(ctx, name, ctx.getSource().getPlayerOrException(), action))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> run(ctx, name, EntityArgument.getPlayer(ctx, "player"), action))));
    }

    private static int run(CommandContext<CommandSourceStack> context, String name, ServerPlayer player, Action action)
            throws CommandSyntaxException {
        if (!action.run(player)) {
            // (No "Mari?" loaded, or not TOAST for revive.)
            context.getSource().sendFailure(Component.translatable(KEY + name + ".none"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + name, player.getDisplayName()), true);
        return 1;
    }
}
