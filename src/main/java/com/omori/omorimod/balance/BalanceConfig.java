package com.omori.omorimod.balance;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.DefeatConfig;
import com.omori.omorimod.item.KnifeKind;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * config/omori-balance.toml: how strong an OMORI is. As it comes (extremely, on purpose), or, at the highest level, as strong as
 * a player with the weapon and armor written here (balance/Balance reckons it, balance/BalanceRules writes it into
 * omori-server.toml). The same from the game: Mods, OMORI, Config (client/BalanceScreen) or /omoribalance.
 */
public final class BalanceConfig {

    /** Which OMORI there is: as it comes, or as strong as the player with the loadout. */
    public enum Use {
        OMORI, LOADOUT
    }

    /** The most and the least it can be asked to be worth (% of such a player). */
    public static final int LEAST_POWER = 10, MOST_POWER = 1000;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<Use> USE;
    private static final ModConfigSpec.ConfigValue<String> WEAPON, HELMET, CHESTPLATE, LEGGINGS, BOOTS;
    private static final ModConfigSpec.IntValue SHARPNESS, POWER;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> PROTECTION, HEART, ATTACK, DEFENSE;
    private static final Map<Gear.Stat, ModConfigSpec.DoubleValue> BY_HAND = new EnumMap<>(Gear.Stat.class);
    /** A number that is not written by hand: what its things say. */
    private static final double AS_SAID = -1;
    private static final ModConfigSpec.BooleanValue SKILLS, REGENERATION, PLOT_ARMOR, CRITICALS;
    private static final ModConfigSpec.ConfigValue<List<? extends Double>> KNIVES;
    private static final ModConfigSpec.DoubleValue BASIC_LEAST;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> SUMMARY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("How strong an OMORI is against players and Minecraft's creatures. (The mod's own enemies and bosses are as hard as",
                "ever to an OMORI of each level, whatever is chosen here.) In game: Mods, OMORI, Config; or /omoribalance.").push("strength");
        USE = named(builder, "use", "OMORI: as it comes, extremely strong, on purpose.",
                "LOADOUT: at the highest level (50, with the RED KNIFE), as strong as a player with the weapon and armor below, the two of",
                "them even one against one; the other levels go up to there. The game writes what that comes to into omori-server.toml",
                "(the numbers under [recommended]) as the world opens, or at once if it is open. They can be changed there by hand",
                "afterwards: they are only written again when something here changes.")
                .defineEnum("use", Use.OMORI);
        builder.pop();
        builder.comment("The player it is made as strong as: any item by its id, other mods' too (\"create_ironworks:steel_sword\"); \"\" for nothing.").push("loadout");
        WEAPON = named(builder, "weapon", "Its weapon.").define("weapon", "minecraft:netherite_sword");
        SHARPNESS = named(builder, "sharpness", "The level of Sharpness on it (0: none).").defineInRange("sharpness", 5, 0, Loadout.MOST);
        HELMET = named(builder, "helmet", "Its helmet.").define("helmet", "minecraft:netherite_helmet");
        CHESTPLATE = named(builder, "chestplate", "Its chestplate.").define("chestplate", "minecraft:netherite_chestplate");
        LEGGINGS = named(builder, "leggings", "Its leggings.").define("leggings", "minecraft:netherite_leggings");
        BOOTS = named(builder, "boots", "Its boots.").define("boots", "minecraft:netherite_boots");
        PROTECTION = named(builder, "protection", "The level of Protection on each of the four, in that order (0: none).")
                .defineList("protection", List.of(4, 4, 4, 4), () -> 0, value -> value instanceof Integer level && level >= 0 && level <= Loadout.MOST);
        builder.pop();
        builder.comment("What that player comes to, written by hand where its weapon and armor do not say it themselves: a gun, a staff, what some mods'",
                "swords and armors do by their own means. -1: as they say.").push("byHand");
        byHand(builder, Gear.Stat.DAMAGE, "What each of its hits takes, before armor (a bare hand: 1; a netherite sword: 8).");
        byHand(builder, Gear.Stat.SHARPNESS, "...and what its weapon's enchantments add to each (Sharpness 5: 3).");
        byHand(builder, Gear.Stat.SWINGS, "How many hits a second (a sword: 1.6; an axe: 1). More than 2 are not felt.");
        byHand(builder, Gear.Stat.ARMOR, "Its armor points (whole netherite: 20).");
        byHand(builder, Gear.Stat.TOUGHNESS, "...and their toughness (whole netherite: 12).");
        byHand(builder, Gear.Stat.PROTECTION, "The levels of Protection on all of it together (four pieces with Protection 4: 16); 20 is the most there is.");
        byHand(builder, Gear.Stat.HEALTH, "Its health (ten hearts: 20).");
        builder.pop();
        builder.comment("What is counted as the two of them fight (each as soon as its attack is whole again, nobody else near).").push("counted");
        POWER = named(builder, "power", "How much OMORI is to be worth, in % of such a player: 100, even; 200, as much as two of them; 50, half.")
                .defineInRange("power", 100, LEAST_POWER, MOST_POWER);
        SKILLS = named(builder, "skills", "OMORI's SKILLS (one every four seconds or so, while its JUICE lasts) and ATTACK AGAIN. false: its basic hits alone.")
                .define("skills", true);
        REGENERATION = named(builder, "regeneration", "The player has eaten well: it gets its health back as it fights.").define("regeneration", true);
        PLOT_ARMOR = named(builder, "plotArmor", "OMORI's PLOT ARMOR: the first blow that would defeat it does not.").define("plotArmor", true);
        CRITICALS = named(builder, "criticals", "Both jump for Minecraft's critical hits, every time.").define("criticals", false);
        builder.pop();
        builder.comment("Written by the game whenever something above changes: what it recommends for that. To have it used: use = \"LOADOUT\".").push("recommended");
        SUMMARY = named(builder, "summary", "In short.").defineListAllowEmpty("summary", List.of(), () -> "", value -> value instanceof String);
        HEART = named(builder, "heart", "HEART of each level, 1 to 50.").defineListAllowEmpty("heart", List.of(), () -> 0, value -> value instanceof Integer);
        ATTACK = named(builder, "attack", "ATTACK of each level.").defineListAllowEmpty("attack", List.of(), () -> 0, value -> value instanceof Integer);
        DEFENSE = named(builder, "defense", "DEFENSE of each level.").defineListAllowEmpty("defense", List.of(), () -> 0, value -> value instanceof Integer);
        KNIVES = named(builder, "knives", "What each knife hits for: SHINY KNIFE, KNIFE, DULL KNIFE, RUSTY KNIFE, RED KNIFE.")
                .defineListAllowEmpty("knives", List.of(), () -> 0.0, value -> value instanceof Number);
        BASIC_LEAST = named(builder, "basicLeast", "The least HEART a basic hit takes.").defineInRange("basicLeast", 0.0, 0.0, 2048.0);
        builder.pop();
        SPEC = builder.build();
    }

    private BalanceConfig() {
    }

    /** (Names of its own: some of these are other files' too.) */
    private static ModConfigSpec.Builder named(ModConfigSpec.Builder builder, String name, String... about) {
        return builder.comment(about).translation(OmoriMod.MOD_ID + ".configuration.balance." + name);
    }

    private static void byHand(ModConfigSpec.Builder builder, Gear.Stat stat, String about) {
        BY_HAND.put(stat, named(builder, "byHand." + stat.id, about).defineInRange(stat.id, AS_SAID, AS_SAID, stat.most));
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static Use use() {
        return get(USE);
    }

    public static Loadout loadout() {
        List<? extends Integer> levels = get(PROTECTION);
        Map<Gear.Stat, Double> byHand = new EnumMap<>(Gear.Stat.class);
        BY_HAND.forEach((stat, number) -> {
            if (get(number) >= 0) byHand.put(stat, stat.within(get(number)));
        });
        return new Loadout(Loadout.item(get(WEAPON)), get(SHARPNESS),
                List.of(Loadout.item(get(HELMET)), Loadout.item(get(CHESTPLATE)), Loadout.item(get(LEGGINGS)), Loadout.item(get(BOOTS))),
                levels.size() == Loadout.PIECES.size() ? List.copyOf(levels) : List.of(0, 0, 0, 0), byHand);
    }

    /** Those of its ids that are nothing's in this game (of a mod that is not there, misspelt): nothing is there. */
    static List<String> unknown() {
        return Stream.of(WEAPON, HELMET, CHESTPLATE, LEGGINGS, BOOTS).map(BalanceConfig::get)
                .filter(id -> !id.isBlank() && !id.trim().equals("minecraft:air") && Loadout.id(Loadout.item(id)).isEmpty()).toList();
    }

    /** What is counted besides the loadout. */
    public record Counted(int power, boolean skills, boolean regeneration, boolean plotArmor, boolean criticals) {

        /** What is asked of Balance with this and that loadout. */
        public Balance.Asked with(Loadout loadout) {
            return new Balance.Asked(loadout.gear(), power, skills, regeneration, plotArmor ? DefeatConfig.plotArmorGraceTicks() : 0, criticals);
        }
    }

    public static Counted counted() {
        return new Counted(get(POWER), get(SKILLS), get(REGENERATION), get(PLOT_ARMOR), get(CRITICALS));
    }

    /** All that is asked, in words: what the tables are written for (OmoriStatsConfig#writtenFor). */
    static String words() {
        Loadout loadout = loadout();
        return words(loadout.words() + " (" + loadout.numbers() + ")");
    }

    /** Whether those words (the tables') are for what is asked: with what it comes to, or as they were first written, without it. */
    static boolean asked(String words) {
        Loadout loadout = loadout();
        return words.equals(words()) || loadout.byHand().isEmpty() && words.equals(words(loadout.words()));
    }

    private static String words(String loadout) {
        Counted counted = counted();
        return String.format(Locale.ROOT, "%d%% of a player with %s; %s", counted.power, loadout, String.join(", ",
                counted.skills ? "skills" : "no skills", counted.regeneration ? "healing" : "no healing", counted.plotArmor ? "PLOT ARMOR" : "no PLOT ARMOR",
                counted.criticals ? "critical hits" : "no critical hits"));
    }

    /** Chosen: saved at once (and then written into the tables if that is what is to be used: BalanceRules). */
    public static void choose(Use use, Loadout loadout, Counted counted) {
        USE.set(use);
        WEAPON.set(Loadout.id(loadout.weapon()));
        SHARPNESS.set(loadout.sharpness());
        HELMET.set(Loadout.id(loadout.armor().get(0)));
        CHESTPLATE.set(Loadout.id(loadout.armor().get(1)));
        LEGGINGS.set(Loadout.id(loadout.armor().get(2)));
        BOOTS.set(Loadout.id(loadout.armor().get(3)));
        PROTECTION.set(loadout.protection());
        BY_HAND.forEach((stat, number) -> number.set(loadout.byHand().getOrDefault(stat, AS_SAID)));
        POWER.set(Math.clamp(counted.power, LEAST_POWER, MOST_POWER));
        SKILLS.set(counted.skills);
        REGENERATION.set(counted.regeneration);
        PLOT_ARMOR.set(counted.plotArmor);
        CRITICALS.set(counted.criticals);
        SPEC.save();
    }

    /** What the game recommends, written beside what was asked; whether anything of it was other than what was there. */
    static boolean recommend(Balance.Reckoned reckoned) {
        Balance.Tables tables = reckoned.tables();
        List<String> summary = List.of(
                String.format(Locale.ROOT, "For an OMORI worth %s.", words()),
                String.format(Locale.ROOT, "Level 50 with the RED KNIFE: HEART %d, DEFENSE %d, %.2f a hit (as it comes: HEART 360, DEFENSE 77, 22 a hit).",
                        tables.heart().getLast(), tables.defense().getLast(), tables.hit(Balance.LEVEL, KnifeKind.RED)),
                String.format(Locale.ROOT, "It wins %.0f of 100 fights with one such player. Two of those players take about %.0f seconds to bring each other down.",
                        reckoned.wins(), reckoned.seconds()));
        if (summary.equals(SUMMARY.get()) && tables.heart().equals(HEART.get()) && tables.attack().equals(ATTACK.get()) && tables.defense().equals(DEFENSE.get())
                && tables.knives().equals(KNIVES.get()) && tables.basicLeast() == BASIC_LEAST.get()) {
            return false;
        }
        SUMMARY.set(summary);
        HEART.set(tables.heart());
        ATTACK.set(tables.attack());
        DEFENSE.set(tables.defense());
        KNIVES.set(tables.knives());
        BASIC_LEAST.set(tables.basicLeast());
        SPEC.save();
        return true;
    }
}
