package com.omori.omorimod.client;

import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.FoesConfig;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * One of OMORI's enemies (or all the bosses, or all the rest, at once) as hard as one wants, from FoesScreen: its HEART, its
 * blows, its pace; the levels it is of where it is met; what it does with whoever is no OMORI; what it gives; each thing it
 * does; and what the fight told of beside it is reckoned with. Up and down go through them, left and right change them, a
 * number can be typed, DELETE has it back as it comes. Beside it, what it comes to: its figures, or those of the thing it
 * does that is pointed at, and how a fight with it goes, as it comes and as it is set.
 */
public class FoeScreen extends FoeRowsScreen {

    private static final int[] BUTTONS_X = {10, 160, 340, 510}, BUTTONS_W = {144, 174, 164, 120};
    /** How many of its stats come before the rest of it. */
    private static final List<FoeStat> STATS = List.of(FoeStat.HEART, FoeStat.DAMAGE, FoeStat.DEFENSE, FoeStat.SPEED, FoeStat.SIGHT, FoeStat.WAITS, FoeStat.WARNINGS, FoeStat.OFTEN),
            OTHERS = List.of(FoeStat.OTHERS_DAMAGE, FoeStat.OTHERS_HITS, FoeStat.OTHERS_XP), GIVES = List.of(FoeStat.EXP, FoeStat.CLAMS);

    private final FoesScreen all;
    /** The one (null: a group). */
    @Nullable
    private FoeSheet sheet;
    private final boolean bosses;
    /** Where it is being looked at; which of its levels there is being changed: 0 both, 1 the fewest, 2 the most. */
    private FoePlace place = FoePlace.EGG;
    private int ends;
    /** (A group:) whether it is the fights of whoever is no OMORI that are told. */
    private boolean other;

    FoeScreen(FoesScreen all, FoeSheet sheet) {
        super(sheet.title(), all);
        this.all = all;
        this.sheet = sheet;
        bosses = sheet.boss;
        place = sheet.home();
        rows();
    }

    FoeScreen(FoesScreen all, boolean bosses) {
        super(Component.translatable(KEY + (bosses ? "all.bosses" : "all.enemies")), all);
        this.all = all;
        this.bosses = bosses;
        rows();
    }

    @Override
    int rowsY() {
        return TOP + 5;
    }

    @Override
    int seen() {
        return 14;
    }

    // ---------------------------------------------------------------- the rows

    private void rows() {
        rows = new ArrayList<>();
        if (sheet == null) {
            String whose = FoeSettings.group(bosses), levels = FoeSettings.levels(bosses);
            rows.add(Row.header(title));
            rows.add(new Row("levels", Component.translatable(KEY + "levels.more"))
                    .value(() -> Component.literal(signed((int) chosen().number(levels, 0))))
                    .about(() -> Component.translatable(KEY + "levels.more.about"))
                    .change(step -> more(levels, (int) chosen().number(levels, 0) + step))
                    .typed(value -> more(levels, (int) Math.round(value)))
                    .comes(() -> chosen().any(levels) || chosen().number(levels, 0) != 0, () -> choose(chosen().with(levels, null))));
            for (List<FoeStat> some : List.of(STATS, GIVES, OTHERS)) {
                for (FoeStat stat : some) {
                    if (FoesConfig.inGroup(bosses, stat)) rows.add(stat(whose, stat));
                }
            }
        } else {
            one(sheet);
        }
        rows.add(Row.header(Component.translatable(KEY + "rows.fight")));
        fight();
        selected = 0;
        move(1);
    }

    private void one(FoeSheet sheet) {
        String whose = FoeSettings.of(sheet);
        rows.add(Row.header(Component.translatable(KEY + "rows.stats")));
        STATS.stream().filter(sheet::has).forEach(stat -> rows.add(stat(whose, stat)));
        if (sheet.anyEmotion()) {
            rows.add(word("emotion", Component.translatable(KEY + "emotion"), () -> Component.translatable(KEY + "emotion.about"), FoeSettings.emotion(sheet), FoesConfig.ANY, FoesConfig.EMOTIONS,
                    word -> Component.translatable(KEY + "emotion." + word.toLowerCase(Locale.ROOT))));
        }
        rows.add(Row.header(Component.translatable(KEY + "rows.levels")));
        for (FoeSheet.Home home : sheet.homes()) {
            String name = FoeSettings.levels(sheet, home.place());
            rows.add(new Row("levels." + home.place().id, home.place().title()).of(home)
                    .value(() -> levels(between(home), selected < rows.size() && rows.get(selected).of == home))
                    .about(() -> Component.translatable(KEY + (sheet.boss ? "levels.boss.about" : "levels.about"), home.place().title()))
                    .change(step -> levels(home, ends == 2 ? 0 : step, ends == 1 ? 0 : step))
                    .use(() -> ends = (ends + 1) % 3)
                    .typed(value -> {
                        int[] now = between(home);
                        int to = (int) Math.round(value);
                        levels(home, ends == 2 ? 0 : to - now[0], ends == 1 ? 0 : to - now[1]);
                    })
                    .comes(() -> chosen().levels(name) != null, () -> choose(chosen().with(name, null))));
        }
        if (sheet.others() != null || OTHERS.stream().anyMatch(sheet::has)) {
            rows.add(Row.header(Component.translatable(KEY + "rows.others")));
        }
        if (sheet.others() != null) {
            rows.add(manner("others.are", FoeSettings.others(sheet), sheet.others()));
        }
        OTHERS.stream().filter(sheet::has).forEach(stat -> rows.add(stat(whose, stat)));
        if (sheet.creatures() != null) {
            rows.add(manner("others.creatures", FoeSettings.creatures(sheet), sheet.creatures()));
        }
        if (GIVES.stream().anyMatch(sheet::has)) {
            rows.add(Row.header(Component.translatable(KEY + "rows.gives")));
            GIVES.stream().filter(sheet::has).forEach(stat -> rows.add(stat(whose, stat)));
        }
        for (FoeSkill skill : sheet.skills()) {
            if (skill.always() && skill.knobs().isEmpty()) {
                continue;
            }
            rows.add(Row.header(skill.title()));
            if (!skill.always()) {
                String does = FoeSettings.does(sheet, skill);
                rows.add(new Row(skill.id(), Component.translatable(KEY + "does")).of(skill)
                        .value(() -> Component.translatable(KEY + (chosen().yes(does, true) ? "yes" : "no")))
                        .about(skill::about)
                        .change(step -> choose(chosen().with(does, chosen().yes(does, true) ? false : null)))
                        .comes(() -> !chosen().yes(does, true), () -> choose(chosen().with(does, null))));
            }
            for (FoeSkill.Knob knob : skill.knobs()) {
                String name = FoeSettings.knob(sheet, skill, knob);
                rows.add(new Row(skill.id() + "." + knob.key, knob.title()).of(skill)
                        .value(() -> times(chosen().number(name, 1)))
                        .about(() -> skill.about().copy().append(" ").append(knob.about()))
                        .change(step -> choose(chosen().with(sheet, skill, knob, stepped(chosen().number(name, 1), step))))
                        .typed(value -> choose(chosen().with(sheet, skill, knob, value)))
                        .comes(() -> chosen().number(name, 1) != 1, () -> choose(chosen().with(name, null))));
            }
        }
    }

    /** One of its numbers: how many times what it comes with (its DEFENSE: so much of a hundred). */
    private Row stat(String whose, FoeStat stat) {
        Supplier<Double> now = () -> chosen().number(FoeSettings.stat(whose, stat), stat.comes);
        boolean part = stat == FoeStat.DEFENSE;
        return new Row(stat.key, stat.title())
                .value(() -> part ? Component.literal(signed((int) Math.round(now.get() * 100)) + "%") : times(now.get()))
                .about(stat::about)
                .change(step -> choose(chosen().with(whose, stat, part ? now.get() + step * 0.05 : stepped(now.get(), step))))
                .typed(value -> choose(chosen().with(whose, stat, part ? value / 100 : value)))
                .comes(() -> now.get() != stat.comes, () -> choose(chosen().with(whose, stat, stat.comes)));
    }

    /** One of some words; {@code comes}: the one it is as it comes. */
    private Row word(String id, Component name, Supplier<Component> about, String set, String comes, List<String> words, java.util.function.Function<String, Component> said) {
        Supplier<String> now = () -> chosen().all().get(set) instanceof String word ? word : comes;
        return new Row(id, name)
                .value(() -> said.apply(now.get())).about(about)
                .change(step -> {
                    String next = words.get(Math.floorMod(words.indexOf(now.get()) + step, words.size()));
                    choose(chosen().with(set, next.equals(comes) ? null : next));
                })
                .comes(() -> !now.get().equals(comes), () -> choose(chosen().with(set, null)));
    }

    private Row manner(String id, String set, Others comes) {
        return word(id, Component.translatable(KEY + id), () -> Component.translatable(KEY + id + ".about"), set, comes.name(),
                java.util.Arrays.stream(Others.values()).map(Enum::name).toList(), word -> Others.valueOf(word).title());
    }

    /** What the fight told of is reckoned with: nothing of the enemy's own. */
    private void fight() {
        if (sheet == null) {
            rows.add(new Row("fight.against", Component.translatable(KEY + "fight.against"))
                    .value(() -> Component.translatable(KEY + (other ? "fight.against.other" : "fight.against.omori")))
                    .about(() -> Component.translatable(KEY + "fight.against.about"))
                    .change(step -> other = !other));
        } else {
            rows.add(number("fight.omori", () -> FoeFights.omori, 0, OmoriLevels.MAX_LEVEL, 1, value -> FoeFights.omori = value,
                    () -> FoeFights.omori == 0 ? Component.translatable(KEY + "fight.omori.own", FoeFights.omoriLevel(sheet, place)) : Component.literal(String.valueOf(FoeFights.omori)),
                    () -> FoeCard.words(sheet, place, chosen(), false)));
            rows.add(new Row("fight.other", Component.translatable(KEY + "fight.other"))
                    .value(() -> Component.literal(">")).about(() -> FoeCard.words(sheet, place, chosen(), true).copy().append(" ").append(Component.translatable(KEY + "fight.other.about")))
                    .use(() -> minecraft.setScreen(new BalanceScreen(this))));
        }
        rows.add(number("fight.dodges", () -> FoeFights.dodges, 0, 100, 5, value -> FoeFights.dodges = value, () -> Component.literal(FoeFights.dodges + "%"),
                () -> Component.translatable(KEY + "fight.dodges.about")));
        if (!bosses) {
            rows.add(number("fight.many", () -> FoeFights.many, 1, 10, 1, value -> FoeFights.many = value, () -> Component.literal(String.valueOf(FoeFights.many)),
                    () -> Component.translatable(KEY + "fight.many.about")));
        }
        if (sheet != null && sheet.homes().size() > 1) {
            List<FoePlace> places = sheet.homes().stream().map(FoeSheet.Home::place).toList();
            rows.add(new Row("fight.place", Component.translatable(KEY + "fight.place")).value(() -> place.title()).about(() -> Component.translatable(KEY + "fight.place.about"))
                    .change(step -> place = places.get(Math.floorMod(places.indexOf(place) + step, places.size()))));
        }
    }

    private static Row number(String id, Supplier<Integer> now, int least, int most, int by, Consumer<Integer> set, Supplier<Component> said, Supplier<Component> about) {
        return new Row(id, Component.translatable(KEY + id)).value(said).about(about)
                .change(step -> set.accept(Mth.clamp(now.get() + step * by, least, most)))
                .typed(value -> set.accept(Mth.clamp((int) Math.round(value), least, most)));
    }

    // ---------------------------------------------------------------- numbers

    /** By tenths up to twice, by halves up to ten times, by fives up to fifty, by fifties past it. */
    static double stepped(double now, int step) {
        double over = step > 0 ? now + 1e-9 : now - 1e-9, by = over < 2 ? 0.1 : over < 10 ? 0.5 : over < 50 ? 5 : 50;
        return Math.round((step > 0 ? Math.floor(now / by + 1e-6) + step : Math.ceil(now / by - 1e-6) + step) * by * 1000) / 1000.0;
    }

    static Component times(double times) {
        return Component.literal("x" + Loadout.number(times));
    }

    private static String signed(int number) {
        return (number > 0 ? "+" : "") + number;
    }

    private static void more(String name, int levels) {
        int within = Mth.clamp(levels, -OmoriLevels.MAX_LEVEL, OmoriLevels.MAX_LEVEL);
        choose(chosen().with(name, within == 0 ? null : within));
    }

    /** {the fewest, the most} it is of there, as set (what is for all of its group not counted: that is another row, elsewhere). */
    private int[] between(FoeSheet.Home home) {
        int[] set = chosen().levels(FoeSettings.levels(sheet, home.place()));
        return set == null ? new int[]{home.fewest(), home.most()} : set;
    }

    private void levels(FoeSheet.Home home, int fewest, int most) {
        int[] now = between(home);
        if (fewest == most) {
            // (The two of them together: no nearer each other at the end of the levels.)
            fewest = most = Mth.clamp(fewest, OmoriLevels.MIN_LEVEL - now[0], OmoriLevels.MAX_LEVEL - now[1]);
        }
        int a = Mth.clamp(now[0] + fewest, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL), b = Mth.clamp(now[1] + most, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL);
        // (One end past the other takes it along.)
        if (a > b) {
            if (fewest != 0) b = a;
            else a = b;
        }
        choose(chosen().with(FoeSettings.levels(sheet, home.place()), a == home.fewest() && b == home.most() ? null : List.of(a, b)));
    }

    /** The two of them, the one being changed (or both) as bright as what is set. */
    private Component levels(int[] two, boolean pointed) {
        if (two[0] == two[1] && (ends == 0 || !pointed)) {
            return Component.literal(String.valueOf(two[0]));
        }
        MutableComponent fewest = Component.literal(String.valueOf(two[0])), most = Component.literal(String.valueOf(two[1]));
        if (pointed && ends > 0) {
            (ends == 1 ? most : fewest).withColor(GREY & 0xFFFFFF);
        }
        return fewest.append(Component.literal(" - ").withColor(GREY & 0xFFFFFF)).append(most);
    }

    // ---------------------------------------------------------------- what can be done

    @Override
    int[] buttonsX() {
        return BUTTONS_X;
    }

    @Override
    int[] buttonsW() {
        return BUTTONS_W;
    }

    @Override
    Component button(int at) {
        return Component.translatable(KEY + List.of("button.apply", sheet == null ? "button.comes" : "button.comes.one", sheet == null ? "button.other_group" : "button.next", "button.back").get(at));
    }

    @Override
    Component aboutButton(int at) {
        return Component.translatable(KEY + List.of("button.apply.about", sheet == null ? "button.comes.group.about" : "button.comes.one.about",
                sheet == null ? "button.other_group.about" : "button.next.about", "button.back.about").get(at));
    }

    @Override
    boolean can(int at) {
        return at != 0 || mine();
    }

    @Override
    void press(int at) {
        switch (at) {
            case 0 -> apply();
            case 1 -> {
                choose(chosen().without(sheet == null ? FoeSettings.group(bosses) : FoeSettings.of(sheet)));
                done = Component.translatable(KEY + (waiting() ? "done.comes.one" : "done.nothing"));
                play(ModSounds.MENU_SELECT);
            }
            case 2 -> {
                play(ModSounds.MENU_SELECT);
                minecraft.setScreen(sheet == null ? new FoeScreen(all, !bosses) : new FoeScreen(all, all.beside(sheet, 1)));
            }
            default -> onClose();
        }
    }

    // ---------------------------------------------------------------- drawn

    /** Some of them, to tell at a glance how hard they are: every boss; of the rest, one of each place. */
    static List<FoeSheet> some(boolean bosses) {
        List<FoeSheet> some = new ArrayList<>();
        for (FoeSheet sheet : FoeBook.all()) {
            boolean known = some.stream().anyMatch(other -> bosses ? !other.family().isEmpty() && other.family().equals(sheet.family()) : other.home() == sheet.home());
            if (sheet.boss == bosses && !known) some.add(sheet);
        }
        return some.subList(0, Math.min(some.size(), 16));
    }

    @Override
    void panel(GuiGraphics graphics) {
        if (sheet == null) {
            FoeCard.many(this, graphics, some(bosses), chosen(), other);
            return;
        }
        Row row = selected >= 0 && selected < rows.size() ? rows.get(selected) : null;
        FoePlace at = row != null && row.of instanceof FoeSheet.Home home ? home.place() : place;
        FoeCard.draw(this, graphics, sheet, at, chosen(), row != null && row.of instanceof FoeSkill skill ? skill : null);
    }

    // ---------------------------------------------------------------- used

    @Override
    public boolean charTyped(char letter, int modifiers) {
        return digit(letter);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_W -> move(-1);
            case GLFW.GLFW_KEY_S -> move(1);
            case GLFW.GLFW_KEY_A -> key(GLFW.GLFW_KEY_LEFT);
            case GLFW.GLFW_KEY_D -> key(GLFW.GLFW_KEY_RIGHT);
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_SPACE -> use();
            case GLFW.GLFW_KEY_X -> onClose();
            case GLFW.GLFW_KEY_DELETE -> asItComes();
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!typing.isEmpty()) typing = typing.substring(0, typing.length() - 1);
            }
            default -> {
                return key(key) || super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }
}
