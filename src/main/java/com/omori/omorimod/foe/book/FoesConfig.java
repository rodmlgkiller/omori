package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.exp.OmoriLevels;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * config/omori-foes.toml: OMORI's enemies and bosses, each of them as hard as one wants: what all the bosses, and all the rest,
 * are multiplied by; and each one's own levels (by where it is met), HEART, blows, pace, what it gives, how it is with those
 * who are no OMORI, and each thing it does. With nothing changed in it they are as they come. The same from the game: Mods, OMORI,
 * Config (client/FoesScreen) or /omorifoes. What is changed is so at once, in a world that is open too.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FoesConfig {

    public static final ModConfigSpec SPEC;
    /** The emotions one can be made to come with, by their names; whichever, as it comes. */
    public static final String ANY = "ANY";
    public static final List<String> EMOTIONS = List.of(ANY, "NEUTRAL", "HAPPY", "SAD", "ANGRY");
    private static final List<String> MANNERS = java.util.Arrays.stream(Others.values()).map(Enum::name).toList();
    /** Each value of the file by its name, and what it is as it comes. */
    private static final Map<String, ModConfigSpec.ConfigValue<?>> VALUES = new LinkedHashMap<>();

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("OMORI's enemies and bosses. In game: Mods, OMORI, Config; or /omorifoes. Every number is how many times what each of them comes with",
                "(1: as it comes; 2: twice as much; 0.5: half), but where it says otherwise. What is under [general] is for all of them at once, besides each one's own.",
                "",
                "  heart: its HEART. damage: what its blows take. defense: the part of each hit it does not feel (0.25: a quarter of it; under 0, more than the hit).",
                "  speed: how fast it goes. sight: how far off it sees anyone. often: how often it comes out among those that come out where it does (0: never).",
                "  waits: how long from one thing it does to the next. warnings: how long its blows are seen coming.",
                "  exp, clams: what it gives an OMORI, beaten.",
                "  emotion: the one it comes with: ANY (as it comes: NEUTRAL most often), NEUTRAL, HAPPY, SAD or ANGRY.",
                "  others: those who are no OMORI. are: ATTACKS (after them as after an OMORI), DEFENDS (nothing to do with them until they hurt it) or IGNORES",
                "    (nothing to do with them, whatever they do). damage: what its blows take of them, besides damage. hits: what theirs take of it. xp: Minecraft's",
                "    experience it gives. creatures: the same as are, with whatever else is alive.",
                "  levels: [the fewest, the most] OMORI levels it is of where it is met; [] as it comes. (A boss: the level of the strongest OMORI there, within them.)",
                "  skills: each thing it does. does: whether it does it. power: what it takes (or gives back). many: how many it brings. wait: how long till it",
                "    does it again. warning: how long it is seen coming. lasts: how long what it leaves lasts.").push("general");
        for (boolean bosses : new boolean[]{true, false}) {
            builder.comment(bosses ? "All the bosses: those fought for their own sake, with their bar over the screen." : "All the rest.").push(bosses ? "bosses" : "enemies");
            put(FoeSettings.levels(bosses), builder.comment("So many levels more (or fewer) than each of them is of, wherever it is.")
                    .<Number>define("levels", () -> 0, whole(-OmoriLevels.MAX_LEVEL, OmoriLevels.MAX_LEVEL)));
            for (FoeStat stat : FoeStat.values()) {
                if (inGroup(bosses, stat)) {
                    number(builder, FoeSettings.group(bosses), stat);
                }
            }
            builder.pop();
        }
        builder.pop();
        builder.push("foes");
        for (FoeSheet sheet : FoeBook.all()) {
            builder.comment(words(sheet)).push(sheet.id);
            for (FoeStat stat : FoeStat.values()) {
                if (sheet.has(stat)) {
                    number(builder, FoeSettings.of(sheet), stat);
                }
            }
            if (sheet.anyEmotion()) {
                put(FoeSettings.emotion(sheet), word(builder, "emotion", ANY, EMOTIONS));
            }
            if (sheet.others() != null) {
                put(FoeSettings.others(sheet), word(builder, "others.are", sheet.others().name(), MANNERS));
            }
            if (sheet.creatures() != null) {
                put(FoeSettings.creatures(sheet), word(builder, "others.creatures", sheet.creatures().name(), MANNERS));
            }
            for (FoeSheet.Home home : sheet.homes()) {
                put(FoeSettings.levels(sheet, home.place()), builder.comment(levels(home)).<Integer>defineListAllowEmpty("levels." + home.place().id, List.of(), () -> 1,
                        whole(OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL)));
            }
            for (FoeSkill skill : sheet.skills()) {
                if (skill.always() && skill.knobs().isEmpty()) {
                    continue;
                }
                builder.comment(words(skill)).push("skills." + skill.id());
                if (!skill.always()) {
                    put(FoeSettings.does(sheet, skill), builder.define("does", true));
                }
                for (FoeSkill.Knob knob : skill.knobs()) {
                    put(FoeSettings.knob(sheet, skill, knob), builder.<Number>define(knob.key, () -> 1.0, between(knob.least, knob.most)));
                }
                builder.pop(2);
            }
            builder.pop();
        }
        builder.pop();
        SPEC = builder.build();
    }

    private FoesConfig() {
    }

    /** Whether a group has that number: the one for all of them at once. */
    public static boolean inGroup(boolean bosses, FoeStat stat) {
        return !bosses || stat != FoeStat.OFTEN && stat != FoeStat.SIGHT;
    }

    private static void put(String name, ModConfigSpec.ConfigValue<?> value) {
        VALUES.put(name, value);
    }

    private static ModConfigSpec.ConfigValue<String> word(ModConfigSpec.Builder builder, String name, String comes, List<String> words) {
        // (Nothing there yet in a file just made: no word.)
        return builder.define(name, () -> comes, value -> value instanceof String word && words.contains(word));
    }

    private static void number(ModConfigSpec.Builder builder, String whose, FoeStat stat) {
        put(FoeSettings.stat(whose, stat), builder.<Number>define(stat.key, () -> stat.comes, between(stat.least, stat.most)));
    }

    private static Predicate<Object> between(double least, double most) {
        return value -> value instanceof Number number && number.doubleValue() >= least && number.doubleValue() <= most;
    }

    private static Predicate<Object> whole(int least, int most) {
        return value -> value instanceof Integer number && number >= least && number <= most;
    }

    // ---------------------------------------------------------------- what the file tells of each

    private static String words(FoeSheet sheet) {
        int level = sheet.homes().isEmpty() ? sheet.kind.fewestLevel() : sheet.homes().getFirst().fewest();
        int[] gives = sheet.gives(sheet.home(), level);
        return String.format(Locale.ROOT, "%s. As it comes, at level %d: HEART %d; a blow of its, %s of the HEART of an OMORI of its level (%s on anyone else); %d EXP, %d CLAMS.",
                sheet.id.toUpperCase(Locale.ROOT).replace('_', ' '), level, Math.round(sheet.heart(level) * (sheet.homes().isEmpty() ? 1 : sheet.homes().getFirst().times())),
                part(sheet.kind.share()), plain(sheet.kind.minecraftDamage()), gives[0], gives[1]);
    }

    private static String levels(FoeSheet.Home home) {
        return home.fewest() == home.most() ? String.valueOf(home.fewest()) : home.fewest() + " to " + home.most();
    }

    private static String words(FoeSkill skill) {
        List<String> said = new ArrayList<>();
        if (skill.share() > 0) {
            said.add(part(skill.share()) + " of HEART" + (skill.blows() > 1 ? ", " + skill.blows() + " times" : ""));
        }
        if (skill.heals() > 0) {
            said.add(part(skill.heals()) + " of its HEART back");
        }
        if (skill.brings() > 0) {
            said.add("brings " + skill.brings());
        }
        if (skill.most() > 0) {
            said.add("every " + seconds(skill.least()) + (skill.most() > skill.least() ? " to " + seconds(skill.most()) : "") + " s");
        }
        if (skill.chance() < 1) {
            said.add(part(skill.chance()) + " of the times it could");
        }
        if (skill.warning() > 0) {
            said.add("seen coming for " + seconds(skill.warning()) + " s");
        }
        if (skill.lasts() > 0) {
            said.add("what it leaves lasts " + seconds(skill.lasts()) + " s");
        }
        return said.isEmpty() ? "As it comes." : "As it comes: " + String.join("; ", said) + ".";
    }

    private static String plain(double number) {
        return number == Math.rint(number) ? String.valueOf((long) number) : String.format(Locale.ROOT, "%.1f", number);
    }

    private static String part(double share) {
        return plain(share * 100) + " %";
    }

    private static String seconds(int ticks) {
        return plain(ticks / 20.0);
    }

    // ---------------------------------------------------------------- read, written

    private static Object get(ModConfigSpec.ConfigValue<?> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** What the file says, but for what is as it comes. */
    private static FoeSettings read() {
        Map<String, Object> set = new TreeMap<>();
        VALUES.forEach((name, value) -> {
            Object now = get(value);
            if (!same(now, value.getDefault())) {
                set.put(name, now);
            }
        });
        return new FoeSettings(set);
    }

    private static boolean same(Object one, Object other) {
        return one instanceof Number a && other instanceof Number b ? a.doubleValue() == b.doubleValue() : one.equals(other);
    }

    /**
     * These from now on, written in the file. (FML reads a file again on its own, in another thread, half a second after it is
     * written. What it had begun to read before this takes the place of what is set here, or of part of it: then it is set again.)
     */
    public static synchronized void choose(FoeSettings settings) {
        int times = 0;
        do {
            VALUES.forEach((name, value) -> set(value, settings.all().get(name)));
            SPEC.save();
        } while (!holds(settings) && ++times < 4);
        FoeRules.use(read());
    }

    /** Whether what is loaded now is that, all of it. */
    private static boolean holds(FoeSettings settings) {
        return VALUES.entrySet().stream().allMatch(each -> same(each.getValue().getRaw(), wanted(each.getValue(), settings.all().get(each.getKey()))));
    }

    private static <T> void set(ModConfigSpec.ConfigValue<T> value, @org.jetbrains.annotations.Nullable Object to) {
        T wanted = wanted(value, to);
        if (!same(value.getRaw(), wanted)) {
            value.set(wanted);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T wanted(ModConfigSpec.ConfigValue<T> value, @org.jetbrains.annotations.Nullable Object to) {
        return to == null ? value.getDefault() : (T) to;
    }

    /** What is written means for that name, or null if it cannot be that: a number, true or false, one of its words, one or two levels. */
    @org.jetbrains.annotations.Nullable
    public static Object read(String name, String written) {
        ModConfigSpec.ConfigValue<?> value = VALUES.get(name);
        if (value == null) {
            return null;
        }
        Object comes = value.getDefault(), said;
        try {
            said = switch (comes) {
                case Boolean ignored -> written.equalsIgnoreCase("true") ? Boolean.TRUE : written.equalsIgnoreCase("false") ? Boolean.FALSE : null;
                case String ignored -> written.toUpperCase(Locale.ROOT);
                case List<?> ignored -> {
                    List<Integer> levels = new ArrayList<>();
                    for (String one : written.replaceAll("[\\[\\],-]", " ").strip().split("\\s+")) {
                        if (!one.isEmpty()) levels.add(Integer.parseInt(one));
                    }
                    if (levels.size() == 1) levels.add(levels.getFirst());
                    yield levels.size() > 2 ? null : levels.stream().sorted().toList();
                }
                case Integer ignored -> Integer.parseInt(written);
                default -> Double.parseDouble(written);
            };
        } catch (NumberFormatException nothing) {
            return null;
        }
        return said != null && value.getSpec().test(said) ? said : null;
    }

    /** Whether that is what it comes with. */
    public static boolean comes(String name, Object value) {
        return same(value, VALUES.get(name).getDefault());
    }

    /** The words it can be, if it is one of a few. */
    public static List<String> words(String name) {
        ModConfigSpec.ConfigValue<?> value = VALUES.get(name);
        return value == null ? List.of() : value.getDefault() instanceof Boolean ? List.of("true", "false") : !(value.getDefault() instanceof String) ? List.of()
                : name.endsWith(".emotion") ? EMOTIONS : MANNERS;
    }

    /** Whether there is anything of that name to set. */
    public static boolean knows(String name) {
        return VALUES.containsKey(name);
    }

    /** All the names there are. */
    public static List<String> names() {
        return List.copyOf(VALUES.keySet());
    }

    @SubscribeEvent
    public static void onLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            FoeRules.use(read());
        }
    }

    @SubscribeEvent
    public static void onReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SPEC) {
            FoeRules.use(read());
        }
    }
}
