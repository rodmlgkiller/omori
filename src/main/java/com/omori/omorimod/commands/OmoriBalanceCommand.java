package com.omori.omorimod.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Balance;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.balance.Worn;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

/**
 * /omoribalance: how strong an OMORI is (balance/BalanceConfig), for whoever runs the world: what client/BalanceScreen does,
 * where there is no screen for it (a server of someone else's).
 * <ul>
 * <li>/omoribalance: which OMORI there is, what it comes to, and what is recommended for the loadout written.</li>
 * <li>/omoribalance copy [player]: what that player holds and wears, of any mod, taken as the loadout (Worn). (Any other,
 * and what is counted: omori-balance.toml.)</li>
 * <li>/omoribalance apply: the recommended numbers written into OMORI's stats; /omoribalance default: OMORI's own back.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriBalanceCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".omoribalance.";

    private OmoriBalanceCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("omoribalance").requires(source -> source.hasPermission(2))
                .executes(OmoriBalanceCommand::tell)
                .then(Commands.literal("apply").executes(ctx -> use(ctx, BalanceConfig.Use.LOADOUT)))
                .then(Commands.literal("default").executes(ctx -> use(ctx, BalanceConfig.Use.OMORI)))
                .then(Commands.literal("copy").executes(ctx -> copy(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).executes(ctx -> copy(ctx, EntityArgument.getPlayer(ctx, "player"))))));
    }

    /** What is told (each line by itself: the tests read them too). */
    public static List<Component> lines() {
        Balance.Asked asked = BalanceConfig.counted().with(BalanceConfig.loadout());
        OmoriStats row = OmoriStats.forLevel(Balance.LEVEL);
        Balance.Tables now = BalanceRules.now();
        Balance.Reckoned recommended = BalanceRules.recommended();
        return List.of(
                BalanceRules.written() ? Component.translatable(KEY + "used.loadout", OmoriStatsConfig.writtenFor())
                        : Component.translatable(KEY + "used." + (OmoriStatsConfig.changed() ? "hand" : "default")),
                Component.translatable(KEY + "now", now.heart().getLast(), now.defense().getLast(), hit(now), Math.round(Balance.wins(now, row, asked)),
                        String.format(Locale.ROOT, "%.1f", Balance.worth(now, row, asked))),
                Component.translatable(KEY + "recommended", told(BalanceConfig.loadout()), recommended.tables().heart().getLast(),
                        recommended.tables().defense().getLast(), hit(recommended.tables()), Math.round(recommended.wins())));
    }

    private static String told(Loadout loadout) {
        return loadout.words() + " (" + loadout.numbers() + ")";
    }

    private static String hit(Balance.Tables tables) {
        return String.format(Locale.ROOT, "%.1f", tables.hit(Balance.LEVEL, KnifeKind.RED));
    }

    private static int tell(CommandContext<CommandSourceStack> ctx) {
        lines().forEach(line -> ctx.getSource().sendSuccess(() -> line, false));
        return 1;
    }

    private static int use(CommandContext<CommandSourceStack> ctx, BalanceConfig.Use use) {
        BalanceRules.apply(use, BalanceConfig.loadout(), BalanceConfig.counted());
        ctx.getSource().sendSuccess(() -> Component.translatable(KEY + (use == BalanceConfig.Use.LOADOUT ? "applied" : "default")), true);
        return 1;
    }

    private static int copy(CommandContext<CommandSourceStack> ctx, ServerPlayer player) throws CommandSyntaxException {
        Loadout worn = Worn.of(player);
        if (worn.bare()) {
            ctx.getSource().sendFailure(Component.translatable(KEY + "nothing", player.getDisplayName()));
            return 0;
        }
        BalanceConfig.choose(BalanceConfig.use(), worn, BalanceConfig.counted());
        ctx.getSource().sendSuccess(() -> Component.translatable(KEY + "copied", told(worn)), true);
        return tell(ctx);
    }
}
