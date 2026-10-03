package com.omori.omorimod.stats;

import com.omori.omorimod.exp.OmoriLevels;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** OMORI's stats at one level (see {@link OmoriStatsConfig}). */
public record OmoriStats(int heart, int juice, int attack, int defense, int speed, int luck, int hit) {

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
