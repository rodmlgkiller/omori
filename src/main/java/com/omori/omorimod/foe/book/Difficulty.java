package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * How hard OMORI's enemies are, all of them at once: five ways of setting what is for all the bosses and for all the rest
 * ([general] in omori-foes.toml), from one made to be played for its story to one where nothing is forgiven. Each one's own
 * settings are left as they are, and count besides.
 */
public enum Difficulty {
    STORY(0.5, 0.4, 1.5, 1.5),
    EASY(0.75, 0.7, 1.25, 1.25),
    AS_IT_COMES(1, 1, 1, 1),
    HARD(1.25, 1.3, 0.85, 0.85),
    NIGHTMARE(1.5, 1.7, 0.7, 0.7);

    private final Map<FoeStat, Double> stats = new EnumMap<>(FoeStat.class);

    Difficulty(double heart, double damage, double waits, double warnings) {
        stats.put(FoeStat.HEART, heart);
        stats.put(FoeStat.DAMAGE, damage);
        stats.put(FoeStat.WAITS, waits);
        stats.put(FoeStat.WARNINGS, warnings);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** How many times what it comes with. */
    public double times(FoeStat stat) {
        return stats.getOrDefault(stat, stat.comes);
    }

    /** All of them so: whatever else was set for all of them is as it comes. */
    public FoeSettings on(FoeSettings settings) {
        for (boolean bosses : new boolean[]{true, false}) {
            settings = settings.without(FoeSettings.group(bosses));
            for (Map.Entry<FoeStat, Double> stat : stats.entrySet()) {
                settings = settings.with(FoeSettings.group(bosses), stat.getKey(), stat.getValue());
            }
        }
        return settings;
    }

    /** Which of them that is, or null: none of them. */
    @Nullable
    public static Difficulty of(FoeSettings settings) {
        for (Difficulty one : values()) {
            if (one.on(settings).equals(settings)) return one;
        }
        return null;
    }

    public Component title() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".difficulty." + id());
    }

    public Component about() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".difficulty." + id() + ".about");
    }
}
