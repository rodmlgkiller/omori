package com.omori.omorimod.stats;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** OMORI's stats: the table values of a level (see {@link OmoriStatsConfig}), optionally changed by an emotion. */
public record OmoriStats(int heart, int juice, double attack, double defense, double speed, double luck, double hit) {

    /** The stats an omori player has right now: its level's table row with its emotion applied. */
    public static OmoriStats current(Player player) {
        return forLevel(OmoriExp.getLevel(player)).withEmotion(EmotionUtil.get(player));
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

    /** HEART and JUICE are never changed by emotions; the rest is multiplied, and HIT loses the emotion's penalty. */
    public OmoriStats withEmotion(Emotion emotion) {
        EmotionEffects effects = EmotionEffects.of(emotion);
        return new OmoriStats(heart, juice, attack * effects.attack(), defense * effects.defense(),
                speed * effects.speed(), luck * effects.luck(), Math.max(0, hit - effects.hitPenalty()));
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
