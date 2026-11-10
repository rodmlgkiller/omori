package com.omori.omorimod.client;

import com.omori.omorimod.abyss.AbbiEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Where what is drawn over a living thing goes (OMORI's hand picking it: SkillTargeting; a skill's animation:
 * SkillAnimations; the knife's slash: SlashEffects; its damage's props: EntityOverlays; OBSERVE's eye: ObservedMarkers; a
 * fear: FearEffects): most often by its own hitbox, its middle and the top of its head. ABBI lies across her lair from
 * wall to wall, fourteen blocks of her behind her unseen wall: over her, in front of whatever of her whoever looks has
 * before its eyes (AbbiRenderer.spot), as if something of the size of a big foe stood there.
 */
final class DrawnOver {

    /**
     * @param from where it counts as standing, from its own feet (blocks)
     * @param tall how tall it counts as: a picture over it is as big as that, its middle half way up it
     * @param wide how wide it counts as
     * @param top  how high over where it stands the top of its head counts as (the hand, its props, the eye: over that)
     */
    record Spot(Vec3 from, float tall, float wide, float top) {
    }

    private DrawnOver() {
    }

    /** Where what is drawn over {@code entity} goes. What is being shown over it already stays where it began. */
    static Spot of(LivingEntity entity, float partialTick) {
        return of(entity, partialTick, false);
    }

    /** The same; {@code now}: wherever it is by now (the hand, following one's eyes), whatever is shown there already. */
    static Spot of(LivingEntity entity, float partialTick, boolean now) {
        if (entity instanceof AbbiEntity abbi) {
            return AbbiRenderer.spot(abbi, partialTick, now);
        }
        return new Spot(Vec3.ZERO, entity.getBbHeight(), entity.getBbWidth(), entity.getBbHeight());
    }
}
