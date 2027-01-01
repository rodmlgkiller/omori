package com.omori.omorimod.stats;

import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * OMORI's stats: the table values of a level (see {@link OmoriStatsConfig}), plus what its knife gives besides its
 * attack damage and a charm, changed by an emotion. As the config has them ({@link #current}), or with the tables as they
 * come ({@link #asItComes}: what the mod's own fights are reckoned in, AsItComes).
 */
public record OmoriStats(int heart, int juice, double attack, double defense, double speed, double luck, double hit) {

    /**
     * The stats an omori player has right now: its level's table row, plus its knife's (item/KnifeRules) and its
     * charm's (at its battle ENERGY), with its emotion applied.
     */
    public static OmoriStats current(Player player) {
        return of(player, EmotionUtil.get(player), false);
    }

    /**
     * The same, were it feeling nothing. What an emotion multiplies as a whole (an OMORI's whole hit, how fast its attack
     * comes back: OmoriStatsApplier) is counted on these: on its ATK and its SPEED as its emotion has them, it would
     * count twice.
     */
    public static OmoriStats unfelt(Player player) {
        return of(player, Emotion.NEUTRAL, false);
    }

    /** What it would have were the tables as they come: its level, its knife, its charm, its ENERGY and what it feels, as they are. */
    public static OmoriStats asItComes(Player player) {
        return of(player, EmotionUtil.get(player), true);
    }

    /** The same, were it feeling nothing (as {@link #unfelt}). */
    static OmoriStats unfeltAsItComes(Player player) {
        return of(player, Emotion.NEUTRAL, true);
    }

    private static OmoriStats of(Player player, Emotion emotion, boolean asItComes) {
        int level = OmoriExp.getLevel(player);
        KnifeKind knife = KnifeRules.kind(player);
        OmoriStats stats = (asItComes ? defaultsForLevel(level) : forLevel(level))
                .with(knife, CharmUtil.worn(player), OmoriBattle.energy(player), asItComes ? Worth.ONE : Worth.of(level, knife)).withEmotion(emotion);
        // SNO-CONE: LUCK +20% too (its ATTACK, DEFENSE and SPEED act in OmoriCombat and as attribute modifiers).
        return player.hasEffect(ModEffects.SNO_CONE) ? new OmoriStats(stats.heart, stats.juice, stats.attack, stats.defense,
                stats.speed, stats.luck * (1 + ModEffects.SNO_CONE_BOOST), stats.hit) : stats;
    }

    /** Used by the EQUIP menu, to preview another charm. */
    public static OmoriStats of(int level, KnifeKind knife, @Nullable Charm charm, Emotion emotion, int energy) {
        return forLevel(level).with(knife, charm, energy, Worth.of(level, knife)).withEmotion(emotion);
    }

    /**
     * What each point of HEART, JUICE, ATTACK and DEFENSE that a knife or a CHARM gives is worth: one with the tables as they
     * come. With others, as many times what they give an OMORI of that level (of ATTACK: its whole hit, its knife's part
     * too), so that a CHARM does as much for an OMORI whatever its stats: FLOWER CROWN's +100 HEART is a quarter more of
     * 360, and it would be twice over of 90. (SPEED, LUCK and HIT are shares of something already: as they are.)
     */
    public record Worth(double heart, double juice, double attack, double defense) {

        public static final Worth ONE = new Worth(1, 1, 1, 1);

        public static Worth of(int level, KnifeKind knife) {
            OmoriStats now = forLevel(level), comes = defaultsForLevel(level);
            return new Worth(now.heart / (double) comes.heart, now.juice / (double) comes.juice,
                    (OmoriStatsConfig.knife(knife) + now.attack / 10) / (knife.attack() + comes.attack / 10), now.defense / comes.defense);
        }
    }

    /**
     * With what one of OMORI's knives gives besides its attack damage, its DEF, SPD and LUCK (OMORI's weapons' table,
     * item/KnifeKind; its ATK is no stat here: it is what the knife itself hits for, ShinyKnifeItem), and what a charm does:
     * its flat bonuses (and those that grow with ENERGY) first, then CONTRACT-like HEART / JUICE percentages (never below 1).
     */
    private OmoriStats with(KnifeKind knife, @Nullable Charm charm, int energy, Worth worth) {
        OmoriStats held = new OmoriStats(heart, juice, attack, defense + knife.defense() * worth.defense, speed + knife.speed(), luck + knife.luck(), hit);
        if (charm == null) {
            return held;
        }
        int[] byEnergy = charm.energyBonus(energy);
        return new OmoriStats(
                Math.max(1, (int) Math.round((heart + charm.heart() * worth.heart) * charm.heartFactor())),
                Math.max(1, (int) Math.round((juice + charm.juice() * worth.juice) * charm.juiceFactor())),
                Math.max(0, attack + (charm.attack() + byEnergy[0]) * worth.attack), Math.max(0, held.defense + (charm.defense() + byEnergy[1]) * worth.defense),
                Math.max(0, held.speed + charm.speed() + byEnergy[2]), Math.max(0, held.luck + charm.luck() + byEnergy[3]),
                Math.max(0, hit + charm.hit()));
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
