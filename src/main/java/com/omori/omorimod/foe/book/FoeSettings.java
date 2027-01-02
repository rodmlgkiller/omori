package com.omori.omorimod.foe.book;

import com.omori.omorimod.emotion.Emotion;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * What is set of OMORI's enemies, and only that: whatever is not in it is as it comes. By the same names as in omori-foes.toml
 * ("foes.sprout_mole.heart"): a number, a yes or no, a word, or two levels. A copy each time something of it changes, so that the
 * screen has its own while it is being changed.
 */
public final class FoeSettings {

    public static final FoeSettings AS_IT_COMES = new FoeSettings(Map.of());

    private final Map<String, Object> set;

    FoeSettings(Map<String, Object> set) {
        this.set = Map.copyOf(set);
    }

    // ---------------------------------------------------------------- their names

    /** All of one's, or of a group's ("general.bosses", "general.enemies"). */
    public static String of(FoeSheet sheet) {
        return "foes." + sheet.id;
    }

    public static String group(boolean bosses) {
        return "general." + (bosses ? "bosses" : "enemies");
    }

    public static String stat(String whose, FoeStat stat) {
        return whose + "." + stat.key;
    }

    /** (Of a group: how many more levels each of them is of, wherever it is.) */
    public static String levels(boolean bosses) {
        return group(bosses) + ".levels";
    }

    public static String levels(FoeSheet sheet, FoePlace place) {
        return of(sheet) + ".levels." + place.id;
    }

    public static String others(FoeSheet sheet) {
        return of(sheet) + ".others.are";
    }

    public static String creatures(FoeSheet sheet) {
        return of(sheet) + ".others.creatures";
    }

    public static String emotion(FoeSheet sheet) {
        return of(sheet) + ".emotion";
    }

    public static String does(FoeSheet sheet, FoeSkill skill) {
        return of(sheet) + ".skills." + skill.id() + ".does";
    }

    public static String knob(FoeSheet sheet, FoeSkill skill, FoeSkill.Knob knob) {
        return of(sheet) + ".skills." + skill.id() + "." + knob.key;
    }

    // ---------------------------------------------------------------- read

    public double number(String name, double comes) {
        return set.get(name) instanceof Number number ? number.doubleValue() : comes;
    }

    public boolean yes(String name, boolean comes) {
        return set.get(name) instanceof Boolean yes ? yes : comes;
    }

    /** How it is with the players who are no OMORI. */
    public Others withOthers(FoeSheet sheet) {
        return set.get(others(sheet)) instanceof String word ? Others.valueOf(word) : sheet.others() == null ? Others.ATTACKS : sheet.others();
    }

    /** ...and with whatever else is alive. */
    public Others withCreatures(FoeSheet sheet) {
        return set.get(creatures(sheet)) instanceof String word ? Others.valueOf(word) : sheet.creatures() == null ? Others.ATTACKS : sheet.creatures();
    }

    /** The emotion it comes with, or null: any, as it comes. */
    @org.jetbrains.annotations.Nullable
    public Emotion itsEmotion(FoeSheet sheet) {
        return set.get(emotion(sheet)) instanceof String word ? Emotion.valueOf(word) : null;
    }

    /** {the fewest, the most}, or null: as it comes. */
    @org.jetbrains.annotations.Nullable
    public int[] levels(String name) {
        // (One alone: that one and no other.)
        return set.get(name) instanceof List<?> two && !two.isEmpty() ? new int[]{((Number) two.getFirst()).intValue(), ((Number) two.getLast()).intValue()} : null;
    }

    public Map<String, Object> all() {
        return set;
    }

    /** Whether anything whose name begins so is set ("" for anything at all). */
    public boolean any(String whose) {
        return whose.isEmpty() ? !set.isEmpty() : set.keySet().stream().anyMatch(name -> name.startsWith(whose + "."));
    }

    // ---------------------------------------------------------------- changed

    /** That set; null: as it comes. */
    public FoeSettings with(String name, @org.jetbrains.annotations.Nullable Object value) {
        Map<String, Object> now = new TreeMap<>(set);
        if (value == null) {
            now.remove(name);
        } else {
            now.put(name, value);
        }
        return new FoeSettings(now);
    }

    public FoeSettings with(String whose, FoeStat stat, double value) {
        double within = stat.within(value);
        return with(stat(whose, stat), within == stat.comes ? null : (Object) within);
    }

    public FoeSettings with(FoeSheet sheet, FoeSkill skill, FoeSkill.Knob knob, double value) {
        double within = knob.within(value);
        return with(knob(sheet, skill, knob), within == 1 ? null : (Object) within);
    }

    /** Only what bears on that one (and on those it is fought together with, or sets on one): its own, and what is for all of its group. */
    public FoeSettings about(FoeSheet sheet) {
        Set<String> whose = new HashSet<>();
        Stream.concat(Stream.of(sheet), Stream.concat(sheet.with().stream(), sheet.skills().stream().map(FoeSkill::by)).map(FoeBook::of).filter(Objects::nonNull))
                .forEach(one -> whose.addAll(List.of(of(one) + ".", group(one.boss) + ".")));
        Map<String, Object> now = new TreeMap<>(set);
        now.keySet().removeIf(name -> whose.stream().noneMatch(name::startsWith));
        return new FoeSettings(now);
    }

    /** How many things are set of that one, or of that group. */
    public int many(String whose) {
        return (int) set.keySet().stream().filter(name -> name.startsWith(whose + ".")).count();
    }

    /** All of those whose names begin so as they come. */
    public FoeSettings without(String whose) {
        Map<String, Object> now = new TreeMap<>(set);
        now.keySet().removeIf(name -> name.startsWith(whose + "."));
        return new FoeSettings(now);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FoeSettings settings && settings.set.equals(set);
    }

    @Override
    public int hashCode() {
        return set.hashCode();
    }

    @Override
    public String toString() {
        return set.toString();
    }
}
