package com.omori.omorimod.something;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

import java.util.ArrayList;
import java.util.List;

import static com.omori.omorimod.something.SomethingSkill.*;

/**
 * OMORI's SOMETHINGS, as they are in OMORI (no glitch): SOMETHING; the three fears' (SOMETHING in the dark: the fear of
 * heights; in the walls: of spiders, with its BABY SPIDERS; in the water: of drowning, its water rising as it is hurt);
 * and BLACK SPACE's six "???" (CINDI, DOROTHI, LILLI, MERCI, NANCI, SALLI). SOMETHING itself never dies (see
 * SomethingMob). None of them feels any emotion (always NEUTRAL: no HAPPY DOROTHI nor ANGRY NANCI either).
 * <p>
 * As strong as in OMORI, for an OMORI of their level: one of their hits takes the share of HEART it took there (their
 * skills' formulas, against OMORI's DEFENSE and HEART at that level: ATTACK x 2 - DEFENSE; ENGULF 30% of the most HEART;
 * DRAG DOWN half of what is left...); they take OMORI's share of the hits OMORI's party gave them there (a quarter: their
 * HP over OMORI's hit, ATTACK x 2 - their DEFENSE, over four); and they act once a turn, a turn every 3 seconds, picking
 * what to do as their AI did (each skill tried in turn, with its chance). Beaten, what they gave (EXP, CLAMS: the fears
 * 10000 and 1000, the BABY SPIDERS 500 and 100, the others nothing, as in BLACK SPACE).
 * <p>
 * The fears (bosses) are the exception: fought alone, not by a party of four, their hits are each a fixed amount fair for
 * an OMORI of their level, never a share of what the one they hit has (14-24% of that OMORI's HEART, about the
 * strongest glitches' 15% and over): their ATTACK, SHOVE, and SOMETHING IN THE WATER's WATER ATTACK, DRAG DOWN, WHIRLPOOL.
 * And they grow stronger in the order they are met: SOMETHING IN THE DARK (levels 40-46), IN THE WALLS (42-48), IN THE
 * WATER (44-50), each of them of higher levels, taking more of OMORI's hits and hitting harder than the one before.
 */
public enum SomethingKind implements FoeKind {
    //      id                       levels   hits  share   Minecraft's  EXP    CLAMS reach  speed  attack anim  turn: skill, chance...
    SOMETHING("something", 20, 30, 4, 0.30F, 6, 0, 0, 2.5F, 0.2F, -1, new Object[]{ENGULF, 1F}),
    SOMETHING_IN_THE_DARK("something_in_the_dark", 40, 46, 28 * 1.3F, 0.15F, 10, 10000, 1000, 5, 0.12F, 140,
            new Object[]{ATTACK, 0.35F, LAUGH, 0.15F, REDUCE_ATTACK_ALL, 0.25F, DEFENCE_UP, 0.3F, SHOVE, 1F}),
    SOMETHING_IN_THE_WALLS("something_in_the_walls", 42, 48, 37.4F, 0.17F, 11, 10000, 1000, 5, 0.12F, 287,
            new Object[]{ATTACK, 0.25F, NOTHING, 0.15F, SPIN_WEB, 0.2F, ATTACK_ALL, 1F}),
    BABY_SPIDER("something_baby_spider", 42, 48, 1, 0.063F, 2, 500, 100, 1.6F, 0.35F, 127,
            new Object[]{ATTACK, 0.35F, CRAWL, 1F}),
    SOMETHING_IN_THE_WATER("something_in_the_water", 44, 50, 32 * 1.2F, 0.19F, 12, 10000, 1000, 6, 0.1F, 140,
            new Object[]{WATER_ATTACK, 0.4F, NOTHING, 0.25F, DRAG_DOWN, 0.4F, WHIRLPOOL, 1F}),
    CINDI("something_cindi", 35, 45, 2, 0.457F, 8, 0, 0, 3, 0.25F, 144, new Object[]{ATTACK, 0.65F, NOTHING, 0.4F, SLAM, 1F}),
    DOROTHI("something_dorothi", 35, 45, 2, 0.348F, 6, 0, 0, 3, 0.25F, 129,
            new Object[]{ATTACK, 0.65F, NOTHING, 0.4F, ATTACK_TWICE, 1F}),
    LILLI("something_lilli", 35, 45, 2, 0.355F, 6, 0, 0, 3, 0.2F, 144, new Object[]{ATTACK, 0.4F, NOTHING, 0.3F, SAD_EYES, 1F}),
    MERCI("something_merci", 35, 45, 2, 0.413F, 7, 0, 0, 3, 0.25F, 144,
            new Object[]{ATTACK, 0.6F, NOTHING, 0.35F, MELODY, 0.4F, SCREAM, 1F}),
    NANCI("something_nanci", 35, 45, 3, 0.406F, 7, 0, 0, 3, 0.22F, 129, new Object[]{ATTACK, 0.75F, NOTHING, 1F}),
    SALLI("something_salli", 35, 45, 2, 0.29F, 6, 0, 0, 3, 0.3F, 144,
            new Object[]{ATTACK, 0.65F, NOTHING, 0.35F, SPEED_UP, 0.35F, DODGE, 1F}),
    // THE ABYSS's anglerfish (OMORI's ANGI: 960 HEART, ATTACK 75, DEFENSE 74; ATTACK x 2 - DEFENSE against a level 40-45
    // OMORI, its CRUNCH x 3; "its stomach growls": nothing).
    ANGI("something_angi", 35, 45, 3, 0.39F, 7, 0, 0, 3, 0.18F, 129, new Object[]{ATTACK, 0.65F, NOTHING, 0.45F, CRUNCH, 1F});

    /** Its turn: once every this many ticks (a turn of OMORI's, 3 seconds). */
    public static final int TURN_TICKS = 60;

    public final String id;
    private final int fewestLevel, mostLevel;
    private final float hits;
    private final float share, minecraftDamage;
    private final int exp, clams;
    /** How near it must be to act on someone (blocks between them), and how fast it goes. */
    public final float reach, speed;
    /** Its ATTACK's animation (Animations.json). */
    public final int attackAnimation;
    private final Object[] turn;
    private final List<SomethingSkill> does = new ArrayList<>();
    /** What it does on a turn with none of them. */
    private final SomethingSkill idle;

    SomethingKind(String id, int fewestLevel, int mostLevel, float hits, float share, float minecraftDamage, int exp, int clams,
                  float reach, float speed, int attackAnimation, Object[] turn) {
        this.id = id;
        this.fewestLevel = fewestLevel;
        this.mostLevel = mostLevel;
        this.hits = hits;
        this.share = share;
        this.minecraftDamage = minecraftDamage;
        this.exp = exp;
        this.clams = clams;
        this.reach = reach;
        this.speed = speed;
        this.attackAnimation = attackAnimation;
        this.turn = turn;
        SomethingSkill none = NOTHING;
        for (int i = 0; i < turn.length; i += 2) {
            SomethingSkill skill = (SomethingSkill) turn[i];
            if (skill.idle()) {
                none = skill;
            } else {
                does.add(skill);
            }
        }
        idle = none;
    }

    /** What it may do on a turn, in the order its AI tries it (SomethingMob picks; the settings have a say: foe/book/SomethingSheets). */
    public List<SomethingSkill> does() {
        return does;
    }

    /** ...and what it does with none of them: nothing. */
    public SomethingSkill idle() {
        return idle;
    }

    /** How many of its turns are that one, as it comes: each of its skills tried in turn, with its chance (its AI's "Random N%"). */
    public float chanceOf(SomethingSkill skill) {
        float left = 1;
        for (int i = 0; i < turn.length; i += 2) {
            float chance = left * (Float) turn[i + 1];
            if (turn[i] == skill) {
                return chance;
            }
            left -= chance;
        }
        return 0;
    }

    /** So long from one time it does that to the next, as it comes (ticks; on the whole). */
    public int every(SomethingSkill skill) {
        return Math.round(TURN_TICKS / chanceOf(skill));
    }

    /** So long from the start of that one's animation to its blow (ticks). */
    public int strikesAt(SomethingSkill skill) {
        return SomethingSkill.ticks(skill != ATTACK ? skill.strikeFrame : switch (attackAnimation) {
            // (Its ATTACK's: the screen's shake in OMORI.)
            case 140, 287 -> 3;
            case 127 -> 1;
            case 144 -> 11;
            case 129 -> 2;
            default -> 0;
        });
    }

    /**
     * The share of HEART (of an OMORI of its level: a fixed amount) a skill's hit takes (its own formula's, where it isn't
     * its ATTACK's; the fears', fair for one OMORI alone).
     */
    public float shareOf(SomethingSkill skill) {
        return switch (skill) {
            // ATTACK x 3 - DEFENSE; ATTACK x 2 (no DEFENSE): against a level 40-45 OMORI.
            case SLAM -> 0.783F;
            case CRUNCH -> 0.68F;
            case SCREAM -> 0.609F;
            // SOMETHING IN THE DARK's ATTACK as is (no DEFENSE); SOMETHING IN THE WATER's skills (in OMORI 15% of the most
            // HEART, half of what is left, 10% of the most: here as much of its level's OMORI's, whoever is hit).
            case SHOVE -> 0.14F;
            case WATER_ATTACK -> 0.19F;
            case DRAG_DOWN -> 0.24F;
            case WHIRLPOOL -> 0.12F;
            default -> share;
        };
    }

    /** Whether it is one of the common ones: the six "???", neither SOMETHING itself nor a fear nor one of its spiders. */
    public boolean common() {
        return switch (this) {
            case CINDI, DOROTHI, LILLI, MERCI, NANCI, SALLI -> true;
            default -> false;
        };
    }

    /** Whether it is one of the fears (a boss: its bar over the screen, unmoved by hits). */
    public boolean fear() {
        return this == SOMETHING_IN_THE_DARK || this == SOMETHING_IN_THE_WALLS || this == SOMETHING_IN_THE_WATER;
    }

    @Override
    public int fewestLevel() {
        return fewestLevel;
    }

    @Override
    public int mostLevel() {
        return mostLevel;
    }

    @Override
    public float hits() {
        return hits;
    }

    @Override
    public float share() {
        return share;
    }

    @Override
    public float minecraftDamage() {
        return minecraftDamage;
    }

    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{exp, clams};
    }

    @Override
    public int orbs() {
        return fear() ? 60 : this == BABY_SPIDER ? 3 : 20;
    }
}
