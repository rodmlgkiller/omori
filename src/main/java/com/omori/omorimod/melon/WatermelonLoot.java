package com.omori.omorimod.melon;

import com.omori.omorimod.pocket.PocketItem;
import net.minecraft.util.RandomSource;

import java.util.List;

/**
 * What OMORI's WATERMELONS hold (OmoriSource Map002's "melon..." templates, copied onto the maps by their contents),
 * by the stage of OMORI each is (four of each kind, placed where they belong). Green ones a SNACK or a TOY; blue ones a
 * CHARM (OmoriSource Map002's armor melons). In each stage, the ones OMORI's own melons hold there (the VAST FOREST's,
 * ORANGE OASIS's, PYREFLY FOREST's from its maps; later ones by how much they heal, as OMORI's shops have them).
 */
public final class WatermelonLoot {

    /** OMORI's chapters. */
    public enum Stage {
        /** The VAST FOREST, OTHERWORLD, PINWHEEL FOREST, ORANGE OASIS, the PYREFLY FOREST (until BASIL is saved). */
        ONE,
        /** BASIL saved: SWEETHEART'S CASTLE, the UNDERWATER HIGHWAY, the LAST RESORT, the DEEP WELL. */
        TWO,
        /** HUMPHREY (the SLIME GIRLS), THE ABYSS. */
        THREE,
        /** BLACK SPACE and after. */
        FOUR;

        /** The stage OMORI is at, at a level (its levels then). */
        public static Stage forLevel(int level) {
            return level <= 10 ? ONE : level <= 20 ? TWO : level <= 35 ? THREE : FOUR;
        }
    }

    /** One thing it can hold, how likely (weight). */
    public record Entry<T>(T thing, int weight) {
    }

    private static <T> Entry<T> e(T thing, int weight) {
        return new Entry<>(thing, weight);
    }

    /** The green ones' (SNACKS and TOYS), by stage. */
    public static List<Entry<PocketItem>> items(Stage stage) {
        return switch (stage) {
            // OMORI's own: CANDY, APPLE JUICE, JACKS, TOFU, PLUM JUICE, POPCORN, SPARKLER, BANANA SMOOTHIE, CHERRY SODA,
            // POETRY BOOK, DANDELION, LIFE JAM (the VAST FOREST, the train station's, ORANGE OASIS).
            case ONE -> List.of(e(PocketItem.TOFU, 6), e(PocketItem.CANDY, 10), e(PocketItem.SMORES, 6), e(PocketItem.POPCORN, 6),
                    e(PocketItem.APPLE_JUICE, 10), e(PocketItem.PLUM_JUICE, 8), e(PocketItem.BANANA_SMOOTHIE, 10), e(PocketItem.CHERRY_SODA, 6),
                    e(PocketItem.JACKS, 6), e(PocketItem.SPARKLER, 5), e(PocketItem.DANDELION, 4), e(PocketItem.POETRY_BOOK, 4),
                    e(PocketItem.RUBBER_BAND, 4), e(PocketItem.LIFE_JAM, 2));
            // The PYREFLY FOREST's and on: GRANOLA BAR, CHICKEN WING, FRIES, BREADFRUIT JUICE, BLUEBERRY SMOOTHIE, TOMATO,
            // PRESENT, DONUT, MANGO SMOOTHIE, PEACH SODA, ORANGE JUICE...
            case TWO -> List.of(e(PocketItem.GRANOLA_BAR, 8), e(PocketItem.NACHOS, 6), e(PocketItem.CHICKEN_WING, 8), e(PocketItem.FRIES, 8),
                    e(PocketItem.CHOCOLATE, 5), e(PocketItem.DONUT, 4), e(PocketItem.TOMATO, 4), e(PocketItem.BREADFRUIT_JUICE, 8),
                    e(PocketItem.MANGO_SMOOTHIE, 8), e(PocketItem.BERRY_SMOOTHIE, 6), e(PocketItem.STAR_FRUIT_SODA, 5), e(PocketItem.LEMONADE, 5),
                    e(PocketItem.PEACH_SODA, 4), e(PocketItem.PRESENT, 4), e(PocketItem.CONFETTI, 4), e(PocketItem.BIG_RUBBER_BAND, 3),
                    e(PocketItem.LIFE_JAM, 2));
            case THREE -> List.of(e(PocketItem.HOT_DOG, 8), e(PocketItem.WAFFLE, 7), e(PocketItem.PANCAKE, 7), e(PocketItem.PIZZA_SLICE, 6),
                    e(PocketItem.RAMEN, 4), e(PocketItem.CHEESE_WHEEL, 4), e(PocketItem.WHOLE_CHICKEN, 3), e(PocketItem.ORANGE_JUICE, 8),
                    e(PocketItem.MELON_SMOOTHIE, 7), e(PocketItem.TASTY_SODA, 6), e(PocketItem.GRAPE_SODA, 4), e(PocketItem.DYNAMITE, 4),
                    e(PocketItem.RAIN_CLOUD, 4), e(PocketItem.AIR_HORN, 3), e(PocketItem.LIFE_JAM, 3));
            case FOUR -> List.of(e(PocketItem.FISH_TACO, 8), e(PocketItem.CHEESEBURGER, 7), e(PocketItem.SPAGHETTI, 4), e(PocketItem.WHOLE_PIZZA, 4),
                    e(PocketItem.COMBO_MEAL, 3), e(PocketItem.SNO_CONE, 2), e(PocketItem.PINEAPPLE_JUICE, 8), e(PocketItem.S_BERRY_SMOOTHIE, 7),
                    e(PocketItem.BOTTLED_WATER, 6), e(PocketItem.WATERMELON_JUICE, 3), e(PocketItem.DYNAMITE, 4), e(PocketItem.AIR_HORN, 4),
                    e(PocketItem.LIFE_JAM, 3), e(PocketItem.JAM_PACKETS, 2));
        };
    }

    /**
     * The blue ones' CHARMS (charm/Charms ids), by stage: only the ones OMORI's blue melons hold (Map002's melon
     * templates copied onto the maps, and the melons placed by hand), in the stage where they are; except the OLD SHOE's
     * four hairclips, the strongest, which the user put in the fourth stage (none of OMORI's melons are in BLACK SPACE).
     */
    public static List<String> charms(Stage stage) {
        return switch (stage) {
            // OTHERWORLD (JUNKYARD (I), JUNKYARD ENTRANCE, OUTSKIRTS, OTHERWORLD LAKE), PINWHEEL FOREST WEST (both), ORANGE
            // OASIS (and TOAST's grave once the BREAD TWINS are beaten), the PYREFLY FOREST (PYREFLY IV, TO LOST FOREST).
            case ONE -> List.of("gold_watch_fake", "backpack", "blanket", "red_ribbon", "bracelet", "three_leaf_clover", "wishbone",
                    "breadphones", "cat_ears", "faux_tail", "magical_bean");
            // BASIL saved: SWEETHEART DUNGEON 3; the UNDERWATER HIGHWAY (PEARL CAVE, PUZZLE CAVE); the LAST RESORT (hotel
            // rooms, MR. JAWSUM's office).
            case TWO -> List.of("fox_tail", "inner_tube", "gold_watch", "clam_coin", "fedora", "punching_bag");
            // HUMPHREY: the SLIME GIRLS' lair (MOLLY, MARINA's maze, MEDUSA's river and the room before her), THE ABYSS.
            case THREE -> List.of("homework", "heart_string", "onion_ring", "appendix", "baseball_cap", "paper_bag");
            // The OLD SHOE's (in OMORI once BASIL is saved).
            case FOUR -> List.of("tulip_hairstick", "gladiolus_hairband", "cactus_hairclip", "rose_hairclip");
        };
    }

    /** One of them, by weight. */
    public static <T> T roll(List<Entry<T>> entries, RandomSource random) {
        int total = entries.stream().mapToInt(Entry::weight).sum();
        int pick = random.nextInt(total);
        for (Entry<T> entry : entries) {
            pick -= entry.weight();
            if (pick < 0) return entry.thing();
        }
        return entries.get(entries.size() - 1).thing();
    }

    private WatermelonLoot() {
    }
}
