package com.omori.omorimod.client;

import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.client.stranger.CocoonRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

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

    /** What is moved out from what wraps one keeps this far from the eyes. */
    private static final double EYES = 0.3;

    private DrawnOver() {
    }

    /**
     * What is drawn on the body of {@code entity}, as a rule {@code usual} blocks before its middle, {@code far} blocks from
     * the eyes: how far before it then, further while something wraps it (STRANGER's vines), so that it is seen over that.
     * Drawn {@link #shrink} its size there, it looks as big as ever.
     */
    static double before(LivingEntity entity, double usual, double far) {
        double reach = CocoonRenderer.reachOver(entity);
        return reach <= usual ? usual : Math.max(usual, Math.min(reach, far - EYES));
    }

    static float shrink(double usual, double before, double far) {
        return before <= usual ? 1 : (float) ((far - before) / (far - usual));
    }

    /**
     * How far the head of {@code entity} is, as it is drawn, from where it is as it stands (blocks): what a follow-up does to
     * it throws it down, lays it on its back, bends it over (the clients of the follow-ups pose it, over where it stands).
     */
    static Vec3 headMoved(LivingEntity entity, float partialTick) {
        Vector3f head = MementoClient.head(entity, partialTick);
        head = head != null ? head : AngryClient.head(entity, partialTick);
        head = head != null ? head : HappyClient.head(entity, partialTick);
        head = head != null ? head : FollowUpClient.head(entity, partialTick);
        if (head == null) {
            return Vec3.ZERO;
        }
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD, sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        return new Vec3(head.x * cos - head.z * sin, head.y - FollowUpMotion.HEAD_UP, head.x * sin + head.z * cos);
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
        // (Wrapped in STRANGER's vines: what goes over its head goes over them.)
        return new Spot(Vec3.ZERO, entity.getBbHeight(), entity.getBbWidth(), Math.max(entity.getBbHeight(), CocoonRenderer.topOver(entity)));
    }
}
