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
 */
public enum Skill {
    // The book animation lasts 34 x 80 ms: the target turns sad when it ends, as in OMORI.
    SAD_POEM("sad_poem", 1, 5, true, 54);

    private final String id;
    private final int unlockLevel;
    private final int juiceCost;
    private final boolean targetsSelf;
    private final int effectDelayTicks;

    Skill(String id, int unlockLevel, int juiceCost, boolean targetsSelf, int effectDelayTicks) {
        this.id = id;
        this.unlockLevel = unlockLevel;
        this.juiceCost = juiceCost;
        this.targetsSelf = targetsSelf;
        this.effectDelayTicks = effectDelayTicks;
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
