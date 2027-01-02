package com.omori.omorimod.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.foe.book.Difficulty;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeWords;
import com.omori.omorimod.foe.book.FoesConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * /omorifoes: how hard OMORI's enemies and bosses are (foe/book/FoesConfig), for whoever runs the world: what client/FoesScreen
 * does, where there is no screen for it (a server of someone else's).
 * <ul>
 * <li>/omorifoes: how they are now. /omorifoes difficulty [one of the five]: all of them at once.</li>
 * <li>/omorifoes show [enemy]: its figures, as it is set. /omorifoes fight [enemy] [OMORI's level]: how a fight with it goes.</li>
 * <li>/omorifoes set [name] [value]: anything of omori-foes.toml, by its name in it (foes.kel.damage 1.5;
 * foes.sprout_mole.levels.vast_forest 5 12). /omorifoes reset [enemy]: that one (or all of them) as it comes.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriFoesCommand {

    private static final String KEY = "command." + OmoriMod.MOD_ID + ".omorifoes.", CARD = "foes." + OmoriMod.MOD_ID + ".screen.";
    /** Of a hundred blows seen coming, how many miss whoever fights it, in the fights told of: as in the screen, unless asked otherwise there. */
    private static final int DODGES = 50;
    private static final DynamicCommandExceptionType NOBODY = new DynamicCommandExceptionType(who -> Component.translatable(KEY + "nobody", who)),
            NO_NAME = new DynamicCommandExceptionType(what -> Component.translatable(KEY + "no_name", what)),
            NO_VALUE = new DynamicCommandExceptionType(what -> Component.translatable(KEY + "no_value", what));

    private OmoriFoesCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> difficulty = Commands.literal("difficulty");
        for (Difficulty one : Difficulty.values()) {
            difficulty.then(Commands.literal(one.id()).executes(ctx -> use(ctx, one.on(FoeRules.settings()), Component.translatable(KEY + "difficulty", one.title()))));
        }
        event.getDispatcher().register(Commands.literal("omorifoes").requires(source -> source.hasPermission(2))
                .executes(ctx -> say(ctx, now()))
                .then(difficulty)
                .then(Commands.literal("show").then(foe().executes(ctx -> say(ctx, lines(foe(ctx))))))
                .then(Commands.literal("fight").then(foe().executes(ctx -> fight(ctx, 0))
                        .then(Commands.argument("level", IntegerArgumentType.integer(OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL)).executes(ctx -> fight(ctx, IntegerArgumentType.getInteger(ctx, "level"))))))
                .then(Commands.literal("set").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(FoesConfig.names(), builder))
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(FoesConfig.words(StringArgumentType.getString(ctx, "name")), builder))
                                .executes(OmoriFoesCommand::set))))
                .then(Commands.literal("reset").executes(ctx -> use(ctx, FoeSettings.AS_IT_COMES, Component.translatable(KEY + "reset.all")))
                        .then(foe().executes(ctx -> {
                            FoeSheet sheet = foe(ctx);
                            return use(ctx, FoeRules.settings().without(FoeSettings.of(sheet)), Component.translatable(KEY + "reset", sheet.title()));
                        }))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> foe() {
        return Commands.argument("enemy", StringArgumentType.word()).suggests((ctx, builder) -> SharedSuggestionProvider.suggest(FoeBook.all().stream().map(sheet -> sheet.id), builder));
    }

    private static FoeSheet foe(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String who = StringArgumentType.getString(ctx, "enemy");
        FoeSheet sheet = FoeBook.of(who);
        if (sheet == null) {
            throw NOBODY.create(who);
        }
        return sheet;
    }

    private static int say(CommandContext<CommandSourceStack> ctx, List<Component> lines) {
        lines.forEach(line -> ctx.getSource().sendSuccess(() -> line, false));
        return 1;
    }

    private static int use(CommandContext<CommandSourceStack> ctx, FoeSettings settings, Component said) {
        FoesConfig.choose(settings);
        ctx.getSource().sendSuccess(() -> said, true);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, "name"), written = StringArgumentType.getString(ctx, "value");
        if (!FoesConfig.knows(name)) {
            throw NO_NAME.create(name);
        }
        Object value = FoesConfig.read(name, written);
        if (value == null) {
            throw NO_VALUE.create(written);
        }
        return use(ctx, FoeRules.settings().with(name, FoesConfig.comes(name, value) ? null : value), Component.translatable(KEY + "set", name, written));
    }

    // ---------------------------------------------------------------- what is told (the tests read it too)

    /** All of them: how hard, and which have anything of their own set. */
    public static List<Component> now() {
        FoeSettings settings = FoeRules.settings();
        Difficulty difficulty = Difficulty.of(settings);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "now", difficulty == null ? Component.translatable(CARD + "difficulty.own") : difficulty.title()));
        MutableComponent own = Component.empty();
        int many = 0;
        for (FoeSheet sheet : FoeBook.all()) {
            int set = settings.many(FoeSettings.of(sheet));
            if (set > 0) {
                own.append(many++ > 0 ? ", " : "").append(sheet.title()).append(" (" + set + ")");
            }
        }
        lines.add(many == 0 ? Component.translatable(KEY + "own.none") : Component.translatable(KEY + "own", own));
        return lines;
    }

    /** One of them, as it is set. */
    public static List<Component> lines(FoeSheet sheet) {
        FoeRules rules = new FoeRules(FoeRules.settings(), sheet);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty().append(sheet.title()).append(": ").append(sheet.about()));
        for (FoeSheet.Home home : sheet.homes()) {
            int[] levels = rules.levels(home.place());
            int[] gives = sheet.gives(home.place(), levels[1]);
            lines.add(Component.translatable(KEY + "show.place", home.place().title(), FoeWords.levels(levels), FoeWords.number(FoeWords.heart(rules, home.place(), levels[1])),
                    FoeWords.number(rules.exp(gives[0])), FoeWords.number(rules.clams(gives[1]))));
        }
        int level = rules.levels(sheet.home())[1];
        for (FoeSkill skill : sheet.skills()) {
            MutableComponent does = Component.empty();
            if (skill.share() > 0) {
                does.append(" ").append(Component.translatable(KEY + "show.takes", FoeWords.takes(rules, skill, sheet.home(), level),
                        FoeWords.hearts(FoeWords.blowOnOthers(rules, skill, sheet.home(), level))));
            }
            if (skill.heals() > 0) does.append(" ").append(Component.translatable(KEY + "show.heals", FoeWords.part(rules.heals(skill))));
            if (skill.brings() > 0) does.append(" ").append(Component.translatable(KEY + "show.many", rules.many(skill)));
            if (skill.most() > 0) does.append(" ").append(Component.translatable(KEY + "show.every", FoeWords.seconds(rules.wait(skill, skill.least()), rules.wait(skill, skill.most()))));
            if (skill.warning() > 0) does.append(" ").append(Component.translatable(KEY + "show.warning", FoeWords.seconds(rules.warning(skill), rules.warning(skill))));
            lines.add(Component.translatable(KEY + (rules.may(skill) ? "show.skill" : "show.skill.not"), skill.title(), skill.about(), does));
        }
        if (sheet.others() != null) {
            lines.add(Component.translatable(KEY + "show.others", rules.others().title()));
        }
        FoeRules.settings().all().forEach((name, value) -> {
            if (name.startsWith(FoeSettings.of(sheet) + ".")) lines.add(Component.translatable(KEY + "show.set", name, String.valueOf(value)));
        });
        return lines;
    }

    private static int fight(CommandContext<CommandSourceStack> ctx, int level) throws CommandSyntaxException {
        return say(ctx, fight(foe(ctx), level));
    }

    /** How a fight with it goes: for an OMORI of that level (0: the one it is meant for), and for a player with what omori-balance.toml says. */
    public static List<Component> fight(FoeSheet sheet, int level) {
        FoePlace place = sheet.home();
        int omori = level > 0 ? level : FoeDuel.meant(sheet, place);
        FoeSettings settings = FoeRules.settings();
        List<Component> lines = new ArrayList<>();
        for (boolean other : new boolean[]{false, true}) {
            FoeDuel.Told told = FoeDuel.reckon(settings, sheet, place, FoeDuel.met(settings, sheet, place, omori), 1, new FoeDuel.Rival(omori, other ? BalanceConfig.loadout().gear() : null, DODGES));
            lines.add(Component.translatable(KEY + (other ? "fight.other" : "fight.omori"), sheet.title(), other ? BalanceConfig.loadout().words() : omori,
                    Component.translatable(CARD + "hard." + told.hard()), Math.round(told.wins()), Math.round(told.seconds())));
        }
        return lines;
    }
}
