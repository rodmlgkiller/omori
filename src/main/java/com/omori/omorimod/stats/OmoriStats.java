package com.omori.omorimod.stats;

import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * OMORI's stats: the table values of a level (see {@link OmoriStatsConfig}), plus what its knife gives besides its
 * attack damage and a charm, changed by an emotion.
 */
public record OmoriStats(int heart, int juice, double attack, double defense, double speed, double luck, double hit) {

    /**
     * The stats an omori player has right now: its level's table row, plus its knife's (item/KnifeRules) and its
     * charm's (at its battle ENERGY), with its emotion applied.
     */
    public static OmoriStats current(Player player) {
        return current(player, EmotionUtil.get(player));
    }

    /**
     * The same, were it feeling nothing. What an emotion multiplies as a whole (an OMORI's whole hit, how fast its attack
     * comes back: OmoriStatsApplier) is counted on these: on its ATK and its SPEED as its emotion has them, it would
     * count twice.
     */
    public static OmoriStats unfelt(Player player) {
        return current(player, Emotion.NEUTRAL);
    }

    private static OmoriStats current(Player player, Emotion emotion) {
        OmoriStats stats = of(OmoriExp.getLevel(player), com.omori.omorimod.item.KnifeRules.kind(player), CharmUtil.worn(player),
                emotion, OmoriBattle.energy(player));
        // SNO-CONE: LUCK +20% too (its ATTACK, DEFENSE and SPEED act in OmoriCombat and as attribute modifiers).
        return player.hasEffect(ModEffects.SNO_CONE) ? new OmoriStats(stats.heart, stats.juice, stats.attack, stats.defense,
                stats.speed, stats.luck * (1 + ModEffects.SNO_CONE_BOOST), stats.hit) : stats;
    }

    /** Also used by the EQUIP menu to preview another charm. */
    public static OmoriStats of(int level, com.omori.omorimod.item.KnifeKind knife, @Nullable Charm charm, Emotion emotion, int energy) {
        return forLevel(level).withKnife(knife).withCharm(charm, energy).withEmotion(emotion);
    }

    /**
     * What one of OMORI's knives gives besides its attack damage: its DEF, SPD and LUCK (OMORI's weapons' table,
     * item/KnifeKind). Its ATK is no stat here: it is what the knife itself hits for (ShinyKnifeItem).
     */
    public OmoriStats withKnife(com.omori.omorimod.item.KnifeKind knife) {
        return new OmoriStats(heart, juice, attack, defense + knife.defense(), speed + knife.speed(), luck + knife.luck(), hit);
    }

    public static OmoriStats forLevel(int level) {
        int index = Math.clamp(level, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL) - 1;
        return new OmoriStats(
                value(OmoriStatsConfig.HEART, OmoriStatsConfig.DEFAULT_HEART, index),
                value(OmoriStatsConfig.JUICE, OmoriStatsConfig.DEFAULT_JUICE, index),
                value(OmoriStatsConfig.ATTACK, OmoriStatsConfig.DEFAULT_ATTACK, index),
                value(OmoriStatsConfig.DEFENSE, OmoriStatsConfig.DEFAULT_DEFENSE, index),
                value(OmoriStatsConfig.SPEED, OmoriStatsConfig.DEFAULT_SPEED, index),
                value(OmoriStatsConfig.LUCK, OmoriStatsConfig.DEFAULT_LUCK, index),
                value(OmoriStatsConfig.HIT, OmoriStatsConfig.DEFAULT_HIT, index));
    }

    /**
     * Flat bonuses (and those that grow with ENERGY) first, then CONTRACT-like HEART / JUICE percentages (never below
     * 1).
     */
    public OmoriStats withCharm(@Nullable Charm charm, int energy) {
        if (charm == null) {
            return this;
        }
        int[] byEnergy = charm.energyBonus(energy);
        return new OmoriStats(
                Math.max(1, (int) Math.round((heart + charm.heart()) * charm.heartFactor())),
                Math.max(1, (int) Math.round((juice + charm.juice()) * charm.juiceFactor())),
                Math.max(0, attack + charm.attack() + byEnergy[0]), Math.max(0, defense + charm.defense() + byEnergy[1]),
                Math.max(0, speed + charm.speed() + byEnergy[2]), Math.max(0, luck + charm.luck() + byEnergy[3]),
                Math.max(0, hit + charm.hit()));
    }

    /** HEART and JUICE are never changed by emotions; the rest is multiplied, and HIT loses the emotion's penalty ({@link #hitFeeling}). */
    public OmoriStats withEmotion(Emotion emotion) {
        EmotionEffects effects = EmotionEffects.of(emotion);
        return new OmoriStats(heart, juice, attack * effects.attack(), defense * effects.defense(),
                speed * effects.speed(), luck * effects.luck(), hitFeeling(hit, effects.hitPenalty()));
    }

    /**
     * HIT with an emotion's penalty off it (HAPPY 10, ECSTATIC 20, MANIC 30). What a charm gives over the hundred
     * (BINOCULARS' +200, the GLADIOLUS HAIRBAND's +100...) makes up for only a share of that penalty
     * (emotions.hitCharmCancels: half of it): 100 - 30 + 15 for a MANIC OMORI with BINOCULARS, which still misses 15 hits
     * in 100. As in OMORI all of it made up for all of it (300 - 30: never a MISS), and the one thing against the HAPPY
     * emotions was gone for a charm (the user's: "la desventaja de manic de fallar mas golpes puede ser nullificada con
     * los binoculars"). With no penalty to take off, it is left as it is (what the menu shows of a charm's HIT).
     */
    static double hitFeeling(double hit, double penalty) {
        if (penalty <= 0) {
            return hit;
        }
        double over = Math.max(0, hit - 100);
        return Math.max(0, Math.min(hit, 100) - penalty + Math.min(over, penalty * OmoriStatsConfig.hitCharmCancels()));
    }

    /** A level's row of the table as it comes (OmoriStatsConfig's defaults), whatever the config says. */
    public static OmoriStats defaultsForLevel(int level) {
        int index = Math.clamp(level, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL) - 1;
        return new OmoriStats(OmoriStatsConfig.DEFAULT_HEART.get(index), OmoriStatsConfig.DEFAULT_JUICE.get(index),
                OmoriStatsConfig.DEFAULT_ATTACK.get(index), OmoriStatsConfig.DEFAULT_DEFENSE.get(index),
                OmoriStatsConfig.DEFAULT_SPEED.get(index), OmoriStatsConfig.DEFAULT_LUCK.get(index),
                OmoriStatsConfig.DEFAULT_HIT.get(index));
    }

    private static final AtomicInteger TABLE_VERSION = new AtomicInteger();

    /** Grows each time the table may have changed (the config reloaded): who took its stats from it takes them again. */
    public static int tableVersion() {
        return TABLE_VERSION.get();
    }

    /** The config reloaded (OmoriStatsApplier). */
    public static void tableChanged() {
        TABLE_VERSION.incrementAndGet();
    }

    /** The configured value, or the default one if the config isn't loaded yet or its list is not 50 long. */
    private static int value(ModConfigSpec.ConfigValue<List<? extends Integer>> config, List<Integer> defaults, int index) {
        if (OmoriStatsConfig.SPEC.isLoaded()) {
            List<? extends Integer> values = config.get();
            if (values.size() == OmoriLevels.MAX_LEVEL) {
                return values.get(index);
            }
        }
        return defaults.get(index);
    }
}
