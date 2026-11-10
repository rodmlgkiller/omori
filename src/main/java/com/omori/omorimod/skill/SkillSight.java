package com.omori.omorimod.skill;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Something OMORI's skills and toys are aimed at, and seen, some other way than most (SkillUtil.sees, SkillUtil.aimedAt;
 * client/SkillTargeting): aimed at wherever of it is in front of one's eyes, not at its middle; seen whatever unseen wall
 * of its own stands in front of it. ABBI, lying across her lair from wall to wall behind hers, and her guards
 * (abyss/AbbiEntity, abyss/AbbiTentacle).
 */
public interface SkillSight {

    /** The point of it that one looking from {@code eye} along {@code look} has before its eyes (not on it: the nearest of it). */
    Vec3 aimedAt(Vec3 eye, Vec3 look);

    /** Whether that one sees it: nothing between them but what it stands behind itself. */
    boolean seenBy(LivingEntity viewer);
}
