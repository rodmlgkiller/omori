package com.omori.omorimod.something;

/**
 * What a SOMETHING does on its turn (its skills in OMORI: Skills.json, the enemies' AI). Each with OMORI's animation
 * (Animations.json, rendered to textures/effect/something/(id).png; -1: none), the frame it strikes on, and its sounds
 * by frame (something.se.*). Animations run at 15 frames a second, as in OMORI.
 */
public enum SomethingSkill {
    /** Nothing (or LIAR, which does nothing out of BLACK SPACE's BASIL): its turn goes by. */
    NOTHING(-1, 0),
    /** Its basic hit (the animation is its kind's: see SomethingKind#attackAnimation). */
    ATTACK(-1, 0),
    /** Two hits. */
    ATTACK_TWICE(123, 2, 2, "ba_basic_attack_solid"),
    /** A hard hit (CINDI's: ATTACK x 3 - DEFENSE). */
    SLAM(123, 2, 2, "ba_basic_attack_solid"),
    /** A hit on everyone near (SOMETHING IN THE WALLS). */
    ATTACK_ALL(287, 3, 3, "ba_stab"),
    /** SOMETHING's: dragged into the shadows, 30% of the most HEART. */
    ENGULF(150, 20, 0, "se_evil5", 10, "ba_something_engulf"),
    /** Hands grab everyone: everyone's ATTACK down. */
    REDUCE_ATTACK_ALL(164, 6, 3, "ba_grab"),
    /** "The fear grows larger": its DEFENSE up, and it grows. */
    DEFENCE_UP(218, 0, 0, "ba_stat_up2"),
    /** Shoved down the stairs: a hit (ATTACK, as is), thrown back, AFRAID. */
    SHOVE(209, 5, 5, "ba_basic_attack_soft"),
    /** Webs: SPEED down, cobwebs round the target for a while. */
    SPIN_WEB(176, 8, 0, "ba_web"),
    /** SOMETHING IN THE WATER's hit: 15% of the most HEART. */
    WATER_ATTACK(140, 3, 0, "se_bs_scare3"),
    /** Dragged under: half of the HEART left, pulled in, out of breath. */
    DRAG_DOWN(197, 4, 0, "se_bs_drowning"),
    /** A whirlpool: 10% of the most HEART to everyone near, pulled in, SPEED down. */
    WHIRLPOOL(140, 3, 0, "se_bs_scare3"),
    /** Its SPEED up (SALLI). */
    SPEED_UP(218, 0, 0, "ba_stat_up2"),
    /** SALLI's: the next hit on it misses. */
    DODGE(-1, 0),
    /** LILLI's: its target's ATTACK down. */
    SAD_EYES(149, 17, 17, "se_droplet"),
    /** MERCI's: its target HAPPY (or happier). */
    MELODY(299, 0, 0, "se_bs_popping"),
    /** MERCI's: a scream (ATTACK x 2, through DEFENSE), AFRAID. */
    SCREAM(-1, 0, 0, "se_bs_scare5"),
    /** DOROTHI's: itself HAPPY (or happier). */
    SELF_HAPPY(218, 0, 0, "ba_stat_up2"),
    /** NANCI's: itself ANGRY (or angrier). */
    SELF_ANGRY(218, 0, 0, "ba_stat_up2"),
    /** BASIL's SOMETHING's hit: hardly a scratch, but its target's battle ENERGY down. */
    BASIL_ATTACK(199, 0, 0, "se_bs_deep_swell"),
    /** The SOMETHING IN THE DARK's laugh (its "nothing"). */
    LAUGH(-1, 0, 0, "se_evil5"),
    /** A BABY SPIDER's crawling about (its "nothing"). */
    CRAWL(-1, 0, 0, "se_bugs4");

    /** Its animation (-1: none) and the frame it strikes on. */
    public final int animation, strikeFrame;
    /** Its sounds: frame, name, frame, name... */
    final Object[] sounds;

    SomethingSkill(int animation, int strikeFrame, Object... sounds) {
        this.animation = animation;
        this.strikeFrame = strikeFrame;
        this.sounds = sounds;
    }

    /** Ticks from the start of its animation to frame {@code frame} (15 frames a second). */
    static int ticks(int frame) {
        return Math.round(frame * 4 / 3F);
    }
}
