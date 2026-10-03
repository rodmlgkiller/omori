package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * OMORI's skills (omori.fandom.com/wiki/OMORI#SKILLS): learned at OMORI's level, equipped in up to 4 slots from the
 * SKILLS menu, chosen with the skill wheel and cast on a target for JUICE. Effects live in {@link SkillEffects}.
 *
 * @param unlockLevel  the OMORI level that teaches it (1 = basic skill)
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
    // The knife slash (320 ms), then the slice of bread (1.12 s): it hits as the bread appears.
    BREAD_SLICE("bread_slice", 5, 10, false, 7, 29);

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

    /** Whether its animation and sound happen on the target (STAB, BREAD SLICE) rather than on OMORI (SAD POEM). */
    public boolean playsOnTarget() {
        return this != SAD_POEM;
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
