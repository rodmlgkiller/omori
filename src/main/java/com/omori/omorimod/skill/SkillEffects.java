package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * What each skill does, as in OMORI's battles. Like in OMORI, the effect lands when the skill's animation is over
 * ({@link Skill#effectDelayTicks()}), if the target is still there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SkillEffects {

    private static final class Pending {
        final Skill skill;
        final ServerPlayer caster;
        final LivingEntity target;
        int ticksLeft;

        Pending(Skill skill, ServerPlayer caster, LivingEntity target, int ticksLeft) {
            this.skill = skill;
            this.caster = caster;
            this.target = target;
            this.ticksLeft = ticksLeft;
        }
    }

    /** Effects waiting for their animation to end. Only touched on the server thread. */
    private static final List<Pending> PENDING = new ArrayList<>();

    private SkillEffects() {
    }

    static void schedule(Skill skill, ServerPlayer caster, LivingEntity target) {
        if (skill.effectDelayTicks() <= 0) {
            apply(skill, caster, target);
        } else {
            PENDING.add(new Pending(skill, caster, target, skill.effectDelayTicks()));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        // Copy: an effect may cause another cast.
        for (Pending pending : List.copyOf(PENDING)) {
            if (--pending.ticksLeft > 0) {
                continue;
            }
            PENDING.remove(pending);
            // A target that died, despawned or changed dimension in the meantime is spared.
            if (pending.target.isAlive() && !pending.target.isRemoved()) {
                apply(pending.skill, pending.caster, pending.target);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    private static void apply(Skill skill, ServerPlayer caster, LivingEntity target) {
        switch (skill) {
            case SAD_POEM -> sadPoem(caster, target);
            case STAB -> stab(caster, target);
            case BREAD_SLICE -> breadSlice(caster, target);
        }
    }

    /**
     * SAD POEM: inflicts SAD. A target that is already sad gets sadder (SAD, DEPRESSED, MISERABLE); one that is
     * MISERABLE "can't get any sadder". Any other emotion is replaced by SAD.
     */
    private static void sadPoem(ServerPlayer caster, LivingEntity target) {
        Emotion current = EmotionUtil.get(target);
        Emotion next = current.family() != Emotion.SAD ? Emotion.SAD
                : current == Emotion.SAD ? Emotion.DEPRESSED
                : current == Emotion.DEPRESSED ? Emotion.MISERABLE
                : null;
        if (next == null || !EmotionUtil.canFeel(target, next)) {
            caster.displayClientMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".skill.sad_poem.max",
                    target.getDisplayName()), true);
            return;
        }
        EmotionUtil.setAndSync(target, next);
    }

    /**
     * STAB: always a critical hit (see OmoriCombat). When OMORI is sad (SAD, DEPRESSED, MISERABLE) it deals ATTACK x 2
     * and ignores DEFENSE, here the target's armor; otherwise ATTACK x 1.5 against it. ATTACK is OMORI's attack damage
     * (knife + ATK/10, with its emotion).
     */
    private static void stab(ServerPlayer caster, LivingEntity target) {
        boolean sad = EmotionUtil.get(caster).family() == Emotion.SAD;
        float damage = (float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * (sad ? 2 : 1.5F);
        target.hurt(OmoriDamageTypes.source(caster, sad ? OmoriDamageTypes.SKILL_PIERCING : OmoriDamageTypes.SKILL_CRITICAL), damage);
    }

    /**
     * BREAD SLICE: ATTACK x 2.5 against the target's DEFENSE (armor); it can be critical by LUCK. A foe it defeats
     * leaves OMORI a slice of BREAD.
     */
    private static void breadSlice(ServerPlayer caster, LivingEntity target) {
        float damage = (float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2.5F;
        target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), damage);
        if (target.isDeadOrDying()) {
            PocketUtil.give(caster, PocketItem.BREAD);
        }
    }
}
