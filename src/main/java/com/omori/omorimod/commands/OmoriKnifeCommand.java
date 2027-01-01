package com.omori.omorimod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.item.KnifeData;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * /omoriknife: an OMORI's knife (item/KnifeRules: the one it has, how it wears).
 * <ul>
 * <li>/omoriknife info [player]: the knife it has and what it gives, how much HEART it has taken off others with it out of
 * how much wears it into the next one (and which that is), and with all its knives ever. Its own: anyone; another
 * player's: whoever runs the world. (Nothing of what it digs as, nor on the knives themselves: the user's.)</li>
 * <li>/omoriknife set (shiny_knife, knife, dull_knife, rusty_knife, red_knife) [targets]: their knife made that one,
 * new; /omoriknife damage set|add (amount) [targets]: what they have dealt with the knife they have (it wears as it
 * would). Both for whoever runs the world.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriKnifeCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".omoriknife.";
    /** The most that can be asked for at once (well past what all its knives take together). */
    private static final float MOST = 1_000_000;

    private OmoriKnifeCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("omoriknife")
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> info(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("set")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("knife", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(KnifeKind.values()).map(KnifeKind::id), builder))
                                .executes(ctx -> set(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> set(ctx, EntityArgument.getPlayers(ctx, "targets"))))))
                .then(Commands.literal("damage")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set").then(Commands.argument("amount", FloatArgumentType.floatArg(0, MOST))
                                .executes(ctx -> damage(ctx, false, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> damage(ctx, false, EntityArgument.getPlayers(ctx, "targets"))))))
                        .then(Commands.literal("add").then(Commands.argument("amount", FloatArgumentType.floatArg(0, MOST))
                                .executes(ctx -> damage(ctx, true, List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> damage(ctx, true, EntityArgument.getPlayers(ctx, "targets"))))))));
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%,.0f", Math.floor(value));
    }

    /** What is told of a player's knife (each line by itself: the tests read them too). */
    public static List<Component> lines(ServerPlayer player) {
        KnifeData data = KnifeRules.data(player);
        KnifeKind worn = data.worn(), next = data.next();
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable(KEY + "knife", player.getDisplayName(), worn.caps(), worn.stats(true, player), OmoriExp.getLevel(player)));
        lines.add(Component.translatable("knife." + OmoriMod.MOD_ID + "." + worn.id() + ".description"));
        if (next != null) {
            float needs = data.needs();
            lines.add(Component.translatable(KEY + "wear", number(data.dealt()), number(needs),
                    (int) Math.floor(100.0 * Math.min(data.dealt(), needs) / needs), number(Math.max(0, needs - data.dealt())), next.caps(), next.stats(true, player)));
        } else if (data.red()) {
            lines.add(Component.translatable(KEY + "red", number(data.dealt()), data.kind().caps()));
        } else {
            lines.add(Component.translatable(KEY + "last", number(data.dealt())));
        }
        lines.add(Component.translatable(KEY + "total", number(data.total())));
        return lines;
    }

    private static int info(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException {
        if (!KnifeRules.isOmori(player)) {
            throw new SimpleCommandExceptionType(Component.translatable(KEY + "no_omori", player.getDisplayName())).create();
        }
        for (Component line : lines(player)) {
            context.getSource().sendSuccess(() -> line, false);
        }
        return (int) KnifeRules.data(player).dealt();
    }

    private static int set(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> targets) throws CommandSyntaxException {
        String id = StringArgumentType.getString(context, "knife");
        KnifeKind kind = Arrays.stream(KnifeKind.values()).filter(k -> k.id().equals(id)).findFirst()
                .orElseThrow(() -> new SimpleCommandExceptionType(Component.translatable(KEY + "no_knife")).create());
        for (ServerPlayer target : targets) {
            KnifeRules.become(target, kind);
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "set", targets.size(), kind.caps()), true);
        return targets.size();
    }

    private static int damage(CommandContext<CommandSourceStack> context, boolean add, Collection<ServerPlayer> targets) {
        float amount = FloatArgumentType.getFloat(context, "amount");
        for (ServerPlayer target : targets) {
            if (add) {
                KnifeRules.dealt(target, amount);
            } else {
                KnifeRules.setDealt(target, amount);
            }
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (add ? "damage.add" : "damage.set"), number(amount), targets.size()), true);
        return targets.size();
    }
}
