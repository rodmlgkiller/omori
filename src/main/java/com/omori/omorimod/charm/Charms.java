package com.omori.omorimod.charm;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Every CHARM of OMORI's HEADSPACE (OmoriSource Armors.json), by id. */
public final class Charms {

    private static final Map<String, Charm> BY_ID = new LinkedHashMap<>();

    static {
        add(Charm.builder("gold_watch_fake", "\"GOLD\" WATCH", "Most definitely-probably-not-really made of gold.", "Useless in battle."));
        add(Charm.builder("three_d_glasses", "3D GLASSES", "Now has one more D than 2D glasses.", "DEF +3").defense(3));
        add(Charm.builder("three_leaf_clover", "3-LEAF CLOVER", "Just a regular clover.", "LUCK +3").luck(3));
        add(Charm.builder("four_leaf_clover", "4-LEAF CLOVER", "If you find one, it's supposed to make you lucky!", "LUCK +4, HEART +4").heart(4).luck(4));
        add(Charm.builder("five_leaf_clover", "5-LEAF CLOVER", "Is it even a clover at this point?", "LUCK increases with more ENERGY.").energy(e -> new int[]{0, 0, 0, e + 2}));
        add(Charm.builder("appendix", "APPENDIX", "Does nothing.", ""));
        add(Charm.builder("baby_chicken", "BABY CHICKEN", "You can't be sad while holding a baby chicken.", "HEART +30, Wearer starts HAPPY in battle.").heart(30).effect(CharmEffect.START_HAPPY));
        add(Charm.builder("backpack", "BACKPACK", "A convenient storage device.", "DEF +2").defense(2));
        add(Charm.builder("baseball_cap", "BASEBALL CAP", "A mystical hat dating back to 199X.", "DEF +10, SPD +15").defense(10).speed(15));
        add(Charm.builder("binoculars", "BINOCULARS", "Two noculars. Noculars x2.", "DEF +2, Increases HIT RATE.").defense(2).hit(200));
        add(Charm.builder("blanket", "BLANKET", "Soft, fluffy, and protects you from monsters.", "DEF +1, HEART +10").heart(10).defense(1));
        add(Charm.builder("book", "BOOK", "Contains a wealth of knowledge within it.", "Wearer gains 50% more EXP.").exp(1.5));
        add(Charm.builder("bottle_cap", "BOTTLE CAP", "Pretty neat.", "HEART +10").heart(10));
        add(Charm.builder("bow_tie", "BOW-TIE", "A simple and elegant bow.", "DEF +4").defense(4));
        add(Charm.builder("bracelet", "BRACELET", "A simple bracelet.", "DEF +1").defense(1));
        add(Charm.builder("breadphones", "BREADPHONES", "Two rolls of bread.", "HEART +10, DEF +5, SNACKS heal twice as much.").heart(10).defense(5).effect(CharmEffect.SNACKS_X2));
        add(Charm.builder("bubble_wrap", "BUBBLE WRAP", "Therapeutic packaging.", "DEF +3").defense(3));
        add(Charm.builder("bunny_ears", "BUNNY EARS", "Helps you hear better.", "DEF +3, SPD +12").defense(3).speed(12));
        add(Charm.builder("cactus", "CACTUS", "Spiky on the outside, soft on the inside.", "DEF +3, ATK +3").attack(3).defense(3));
        add(Charm.builder("cat_ears", "CAT EARS", "Gives you catlike reflexes!", "DEF +1, SPD +10").defense(1).speed(10));
        add(Charm.builder("cellphone", "CELLPHONE", "Absolutely indestructible.", "DEF +10").defense(10));
        add(Charm.builder("clam_coin", "CLAM COIN", "Said to bring great wealth and fortune!", "Doubles the amount of CLAMS earned.").effect(CharmEffect.CLAMS_X2));
        add(Charm.builder("cool_glasses", "COOL GLASSES", "Even cooler when worn indoors.", "ATK +5, DEF +5").attack(5).defense(5));
        add(Charm.builder("cough_mask", "COUGH MASK", "Keeps germs close to your face.", "Increases ALL STATS.").all(25, 25, 10, 10, 10, 10, 0));
        add(Charm.builder("daisy", "DAISY", "A daisy from DAISY.", "HEART +10, Wearer starts HAPPY in battle.").heart(10).effect(CharmEffect.START_HAPPY));
        add(Charm.builder("eye_patch", "EYE PATCH", "The first step to becoming a pirate.", "ATK +7, but reduces HIT RATE.").attack(7).hit(-25));
        add(Charm.builder("faux_tail", "FAUX TAIL", "Not a real tail.", "SPD +15").speed(15));
        add(Charm.builder("fedora", "FEDORA", "MR. JAWSUM pulls it off.", "DEF +5, LUCK +5").defense(5).luck(5));
        add(Charm.builder("finger", "FINGER", "A dismembered finger. Still fresh.", "ATK +10, DEF -5, Wearer starts ANGRY in battle.").attack(10).defense(-5).effect(CharmEffect.START_ANGRY));
        add(Charm.builder("flower_clip", "FLOWER CLIP", "A nice gift.", "DEF +2, Wearer starts HAPPY in battle.").defense(2).effect(CharmEffect.START_HAPPY));
        add(Charm.builder("fox_tail", "FOX TAIL", "A real fox tail!", "SPEED increases with more ENERGY.").energy(e -> new int[]{0, 0, 3 * e + 5, 0}));
        add(Charm.builder("friendship_bracelet", "FRIENDSHIP BRACELET", "A bracelet that embodies friendship.", "HEART +10, JUICE +10").heart(10).juice(10));
        add(Charm.builder("nerdy_glasses", "NERDY GLASSES", "Automatically makes you look smarter.", "DEF +5, Increases HIT RATE.").defense(5).hit(200));
        add(Charm.builder("gold_watch", "GOLD WATCH", "Definitely 100% gold. You can tell by the weight.", "SPD -10").speed(-10));
        add(Charm.builder("hard_hat", "HARD HAT", "More difficult than an easy hat.", "DEF +6").defense(6));
        add(Charm.builder("headband", "HEADBAND", "Used to keep the hair out of your face.", "Raises most STATS.").all(0, 20, 10, 3, 15, 0, 0));
        add(Charm.builder("heart_string", "HEART STRING", "Fragile. Treat well.", "HEART +30, Wearer starts HAPPY in battle.").heart(30).effect(CharmEffect.START_HAPPY));
        add(Charm.builder("high_heels", "HIGH HEELS", "Makes you taller! KEL would probably like these.", "ATK +10, SPD -10").attack(10).speed(-10));
        add(Charm.builder("homework", "HOMEWORK", "The bane of every child's existence.", "Wearer starts SAD in battle.").effect(CharmEffect.START_SAD));
        add(Charm.builder("inner_tube", "INNER TUBE", "Makes swimming easier, yet harder.", "DEFENSE increases with more ENERGY.").energy(e -> new int[]{0, e + 2, 0, 0}));
        add(Charm.builder("lucky_token", "LUCKY TOKEN", "Prevents TOAST if wearer has more than 1 HEART.", "LUCK +10").luck(10).effect(CharmEffect.SECOND_CHANCE));
        add(Charm.builder("magical_bean", "MAGICAL BEAN", "", "Wearer starts battle with a random EMOTION.").effect(CharmEffect.START_RANDOM));
        add(Charm.builder("monocle", "MONOCLE", "Designed for the rich and people with one eye.", "ALL STATS +1").all(1, 1, 1, 1, 1, 1, 1));
        add(Charm.builder("mustache", "MUSTACHE", "The pride of every gentleman.", "ATK +5, LUCK +10").attack(5).luck(10));
        add(Charm.builder("onion_ring", "ONION RING", "Just one.", "HEART +20, JUICE +20").heart(20).juice(20));
        add(Charm.builder("oven_mitts", "OVEN MITTS", "Fashionable and practical.", "DEF +13, HEART +30").heart(30).defense(13));
        add(Charm.builder("paper_bag", "PAPER BAG", "Wear it over your head.", "DEF +13, HEART +40, Prevents EMOTION.").heart(40).defense(13).effect(CharmEffect.NO_EMOTION));
        add(Charm.builder("hector", "HECTOR", "Can talk, but is very shy.", "He is a good friend."));
        add(Charm.builder("pretty_bow", "PRETTY BOW", "A polkadot bow. Too flashy for your taste.", "HEART +50, ATK +10, DEF +3").heart(50).attack(10).defense(3));
        add(Charm.builder("punching_bag", "PUNCHING BAG", "Has a picture of KEL on it.", "Wearer starts ANGRY in battle.").effect(CharmEffect.START_ANGRY));
        add(Charm.builder("rabbit_foot", "RABBIT FOOT", "A little yucky, but keeps you lucky.", "SPD +15, LUCK +10").speed(15).luck(10));
        add(Charm.builder("red_ribbon", "RED RIBBON", "A pretty red ribbon.", "DEF +5, ATTACK increases with more ENERGY.").defense(5).energy(e -> new int[]{2 * e + 1, 0, 0, 0}));
        add(Charm.builder("deep_poetry_book", "DEEP POETRY BOOK", "Touches the soul deeply.", "Wearer starts SAD in battle.").effect(CharmEffect.START_SAD));
        add(Charm.builder("rubber_duck", "RUBBER DUCK", "A cute rubber duck. Doesn't like you very much.", "DEF +7").defense(7));
        add(Charm.builder("sales_tag", "SALES TAG", "Who can resist a sale?", "Reduces cost of the first SKILL used in each battle by 50%.").effect(CharmEffect.SKILL_DISCOUNT));
        add(Charm.builder("seashell_necklace", "SEASHELL NECKLACE", "To help you remember your friends...", "DEF +5, HEART +25, JUICE +25").heart(25).juice(25).defense(5));
        add(Charm.builder("seer_goggles", "SEER GOGGLES", "Goggles that know everything.", "DEF +1, LUCK +3, Increases HIT RATE.").defense(1).luck(3).hit(200));
        add(Charm.builder("top_hat", "TOP HAT", "Hope it's not haunted...", "DEF +13, LUCK +13, HEART +13").heart(13).defense(13).luck(13));
        add(Charm.builder("hector_jr", "HECTOR JR", "Can talk, but is very shy.", "Stats increase with more ENERGY.").energy(e -> new int[]{e + 1, e + 1, e + 1, e}));
        add(Charm.builder("wedding_ring", "WEDDING RING", "Ruthlessly discarded by SWEETHEART.", "Increases ALL STATS. Wearer starts HAPPY.").all(10, 10, 3, 3, 3, 3, 0).effect(CharmEffect.START_HAPPY));
        add(Charm.builder("wishbone", "WISHBONE", "For all your wish-making needs.", "LUCK +7").luck(7));
        add(Charm.builder("veggie_kid", "VEGGIE KID", "A young vegetable.", "HEART +15, JUICE +15").heart(15).juice(15));
        add(Charm.builder("watering_pail", "WATERING PAIL", "Embodies the spirit of SPRING.", "JUICE +10").juice(10));
        add(Charm.builder("rake", "RAKE", "Embodies the spirit of FALL.", "ATK +3").attack(3));
        add(Charm.builder("scarf", "SCARF", "Embodies the spirit of WINTER.", "DEF +3").defense(3));
        add(Charm.builder("cotton_ball", "COTTON BALL", "A fluffy ball of cotton.", "DEF +1, SPD +3").defense(1).speed(3));
        add(Charm.builder("flashlight", "FLASHLIGHT", "Brightens up a room.", "DEF +4").defense(4));
        add(Charm.builder("universal_remote", "UNIVERSAL REMOTE", "Can change the universe.", "Increases ALL STATS.").all(10, 10, 5, 5, 5, 5, 0));
        add(Charm.builder("chefs_hat", "CHEF'S HAT", "The pride of every chef.", "DEF +15, Restores 5% JUICE every 3 seconds.").defense(15).effect(CharmEffect.JUICE_REGEN));
        add(Charm.builder("tv_remote", "TV REMOTE", "Changes channels on the TV.", "DEF +2, HEART +5").heart(5).defense(2));
        add(Charm.builder("sunscreen", "SUNSCREEN", "Embodies the spirit of SUMMER.", "HEART +15").heart(15));
        add(Charm.builder("contract", "CONTRACT", "A powerful piece of paper.", "Trades HEART and JUICE for other STATS.")
                .attack(20).defense(20).speed(20).luck(20).heartFactor(0.2).juiceFactor(0.2));
        add(Charm.builder("flower_crown", "FLOWER CROWN", "A precious gift made by BASIL.", "HEART +100, JUICE +25").heart(100).juice(25));
        add(Charm.builder("abbis_eye", "ABBI'S EYE", "ABBI's remains.", "Foes within 16 blocks are always OBSERVED.")
                .attack(40).speed(40).luck(40).hit(100).heartFactor(0.1).juiceFactor(0.01).effect(CharmEffect.OBSERVE_AROUND));
        add(Charm.builder("tulip_hairstick", "TULIP HAIRSTICK", "Plain, simple, and bulbous.", "HEART +50, Wearer gains more EXP.").heart(50).exp(1.5));
        add(Charm.builder("gladiolus_hairband", "GLADIOLUS HAIRBAND", "Represents strength of character.", "ATK +10, LUCK +10, Increases HIT RATE.").attack(10).luck(10).hit(100));
        add(Charm.builder("cactus_hairclip", "CACTUS HAIRCLIP", "A very sturdy and resilient plant.", "DEF +15, HEART +15").heart(15).defense(15));
        add(Charm.builder("rose_hairclip", "ROSE HAIRCLIP", "Versatile and universally loved.", "Increases ALL STATS.").all(15, 15, 5, 5, 5, 5, 100));
    }

    private Charms() {
    }

    private static void add(Charm.Builder builder) {
        Charm charm = builder.build();
        BY_ID.put(charm.id(), charm);
    }

    @Nullable
    public static Charm get(String id) {
        return BY_ID.get(id);
    }

    public static Collection<Charm> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
