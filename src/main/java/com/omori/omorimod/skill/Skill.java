package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * OMORI's skills (omori.fandom.com/wiki/OMORI#SKILLS): learned at OMORI's level, equipped in up to 4 slots from the
 * SKILLS menu, chosen with the skill wheel and cast on a target for JUICE. Effects live in {@link SkillEffects}.
 *
 * @param unlockLevel  the OMORI level that teaches it (1 = basic skill), or {@link #NOT_BY_LEVEL}
 * @param juiceCost    JUICE spent on every cast
 * @param targetsSelf  whether it makes sense to cast it on yourself (right click while targeting)
 * @param effectDelayTicks  ticks between the cast (JUICE, animation, sound) and the effect, like OMORI plays the
 *                          skill's animation before its effect
 * @param durationTicks  how long the skill is in use (its animation): no other skill can be cast meanwhile, and its
 *                       own {@link #COOLDOWN_TICKS} start counting when it ends
 */
public enum Skill {
    // The book animation lasts 34 x 80 ms: the target turns sad when it ends, as in OMORI.
    SAD_POEM("sad_poem", 1, 5, true, 54, 54),
    // The knife animation lasts 1.28 s and strikes after 640 ms.
    STAB("stab", 3, 13, false, 13, 26),
    // The knife slash (320 ms), then it hits; a defeated foe shows the slice of bread (1.12 s).
    BREAD_SLICE("bread_slice", 5, 10, false, 7, 29),
    // The red hands taunt for 1.92 s, then it hits.
    MOCK("mock", 7, 20, false, 36, 38),
    // Five cuts in three hits over 1.68 s, spread over up to three foes in sight (see SkillEffects).
    HACK_AWAY("hack_away", 10, 30, false, 13, 34),
    // Not learned by level (SHAWN teaches it in OMORI): see SkillUtil#grant. The eye opens 0.56 s in.
    OBSERVE("observe", Skill.NOT_BY_LEVEL, 0, false, 11, 35),
    // A quick cross cut (400 ms) that strikes on its 2nd frame. "Acts first": see ignoresBusy and SkillEffects.
    LUCKY_SLICE("lucky_slice", 12, 15, false, 2, 8),
    // Red hands point at the foe from all around, a question mark, then it bursts at 1.2 s (2.32 s in all).
    TRICK("trick", 15, 20, false, 24, 47),
    // SAD POEM's book on OMORI (2.7 s) while a sheet of paper is written on and torn on the foe; it hits when the
    // paper tears, at 800 ms (OmoriSource, animations 5 and 19).
    PAINFUL_TRUTH("painful_truth", 19, 10, false, 16, 54),
    // Nine red hands close in around the foe and hold it (2.4 s); it hits when the hold ends, at 2.08 s.
    SHUN("shun", 20, 20, false, 42, 48),
    // An eye opens over the foe (2.4 s); the stats go down when it is wide open, at 1.04 s.
    STARE("stare", 25, 45, false, 21, 48),
    // Plays TRICK, SHUN or MOCK on a HAPPY, SAD or ANGRY foe, a solid hit otherwise; each lands when its own
    // animation gets there (see SkillEffects#exploit). In use as long as the longest of them.
    EXPLOIT("exploit", 30, 30, false, 3, 48),
    // A flurry of 14 cuts on every foe in sight (4.32 s), the last one a big slash at 3.92 s: each cut hits.
    FINAL_STRIKE("final_strike", 35, 50, false, 78, 87),
    // OMORI ROUTE skills (granted, see SkillUtil#grant). Red hands close in on the foe (1.25 s) and hit it 4 times.
    RED_HANDS("red_hands", Skill.NOT_BY_LEVEL, 75, false, 6, 25),
    // The fears (CommonEvents 955-957): the screen darkens around the fear for 2.33 s, then every foe in sight is hit.
    VERTIGO("vertigo", Skill.NOT_BY_LEVEL, 45, false, 47, 50),
    CRIPPLE("cripple", Skill.NOT_BY_LEVEL, 45, false, 47, 50),
    SUFFOCATE("suffocate", Skill.NOT_BY_LEVEL, 45, false, 47, 50);

    /** Learned some other way than by level (see SkillUtil#grant). */
    public static final int NOT_BY_LEVEL = -1;

    /** After a skill is over, it can't be used again for 3 seconds. */
    public static final int COOLDOWN_TICKS = 60;

    private final String id;
    private final int unlockLevel;
    private final int juiceCost;
    private final boolean targetsSelf;
    private final int effectDelayTicks;
    private final int durationTicks;

    Skill(String id, int unlockLevel, int juiceCost, boolean targetsSelf, int effectDelayTicks, int durationTicks) {
        this.id = id;
        this.unlockLevel = unlockLevel;
        this.juiceCost = juiceCost;
        this.targetsSelf = targetsSelf;
        this.effectDelayTicks = effectDelayTicks;
        this.durationTicks = durationTicks;
    }

    /**
     * Whether its animation and sound happen on the target (STAB, BREAD SLICE, MOCK, OBSERVE) rather than on OMORI
     * (SAD POEM).
     * HACK AWAY plays one slash on each foe it hits.
     */
    public boolean playsOnTarget() {
        return this != SAD_POEM;
    }

    /** Hits several foes: every living entity in sight is a target, and the skill picks among them (HACK AWAY). */
    public boolean multiTarget() {
        return this == HACK_AWAY || hitsAll();
    }

    /** Hits every target in sight at once (FINAL STRIKE, VERTIGO, CRIPPLE, SUFFOCATE). */
    public boolean hitsAll() {
        return this == FINAL_STRIKE || this == VERTIGO || this == CRIPPLE || this == SUFFOCATE;
    }

    /** How long, once the skill is over, before it can be used again: 3 s, or 40 s for OBSERVE. */
    public int cooldownTicks() {
        return this == OBSERVE ? 40 * 20 : COOLDOWN_TICKS;
    }

    /**
     * LUCKY SLICE "acts first": it can be cast while another skill is still in use (without cutting that one's
     * time short).
     */
    public boolean ignoresBusy() {
        return this == LUCKY_SLICE;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public String id() {
        return id;
    }

    public int unlockLevel() {
        return unlockLevel;
    }

    public int juiceCost() {
        return juiceCost;
    }

    public int effectDelayTicks() {
        return effectDelayTicks;
    }

    public boolean targetsSelf() {
        return targetsSelf;
    }

    public Component displayName() {
        return Component.translatable("skill." + OmoriMod.MOD_ID + "." + id);
    }

    public Component description() {
        return Component.translatable("skill." + OmoriMod.MOD_ID + "." + id + ".description");
    }

    @Nullable
    public static Skill byId(String id) {
        return Arrays.stream(values()).filter(skill -> skill.id.equals(id)).findFirst().orElse(null);
    }
}
