package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * What each skill does, as in OMORI's battles. Like in OMORI, the effect lands when the skill's animation gets there
 * ({@link Skill#effectDelayTicks()}), if the target is still there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SkillEffects {

    /** HACK AWAY: three hits, each on a random foe among the targets, 8 ticks apart. */
    private static final int HACK_AWAY_HITS = 3, HACK_AWAY_INTERVAL_TICKS = 8;
    /** A slash lands this long after its animation starts. */
    private static final int HACK_AWAY_SLASH_TICKS = 4;

    private static final class Pending {
        final Runnable action;
        int ticksLeft;

        Pending(Runnable action, int ticksLeft) {
            this.action = action;
            this.ticksLeft = ticksLeft;
        }
    }

    /** Effects waiting for their animation. Only touched on the server thread. */
    private static final List<Pending> PENDING = new ArrayList<>();

    private SkillEffects() {
    }

    private static void later(int ticks, Runnable action) {
        if (ticks <= 0) {
            action.run();
        } else {
            PENDING.add(new Pending(action, ticks));
        }
    }

    private static boolean stillThere(LivingEntity target) {
        return target.isAlive() && !target.isRemoved();
    }

    /** Schedules the skill's effect on its target(s); a target that died or left in the meantime is spared. */
    static void schedule(Skill skill, ServerPlayer caster, List<LivingEntity> targets) {
        if (skill == Skill.HACK_AWAY) {
            hackAway(caster, targets);
            return;
        }
        LivingEntity target = targets.get(0);
        later(skill.effectDelayTicks(), () -> {
            if (stillThere(target)) {
                apply(skill, caster, target);
            }
        });
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        // Copy: an effect may schedule another.
        for (Pending pending : List.copyOf(PENDING)) {
            if (--pending.ticksLeft <= 0) {
                PENDING.remove(pending);
                pending.action.run();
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
            case MOCK -> mock(caster, target);
            case HACK_AWAY -> hackAwayHit(caster, target);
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

    /**
     * MOCK: ATTACK x 3 against the target's DEFENSE (armor). An ANGRY (or ENRAGED, FURIOUS) foe is also MOCKED for a
     * minute: the damage it deals is greatly reduced (OMORI: "greatly reduce its ATTACK").
     */
    private static void mock(ServerPlayer caster, LivingEntity target) {
        float damage = (float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * 3;
        target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), damage);
        if (stillThere(target) && EmotionUtil.get(target).family() == Emotion.ANGRY) {
            target.addEffect(new MobEffectInstance(ModEffects.MOCKED, ModEffects.MOCKED_TICKS), caster);
        }
    }

    /**
     * HACK AWAY: three hits, each on a foe picked at random among the targets still standing (the same one can be
     * hit more than once). Each shows its slash on the foe it hits, to everyone around.
     */
    private static void hackAway(ServerPlayer caster, List<LivingEntity> targets) {
        for (int hit = 0; hit < HACK_AWAY_HITS; hit++) {
            later(hit * HACK_AWAY_INTERVAL_TICKS, () -> {
                List<LivingEntity> standing = targets.stream().filter(SkillEffects::stillThere).toList();
                if (standing.isEmpty()) {
                    return;
                }
                LivingEntity target = standing.get(caster.getRandom().nextInt(standing.size()));
                SkillUtil.showAnimation(caster, target, Skill.HACK_AWAY);
                later(HACK_AWAY_SLASH_TICKS, () -> {
                    if (stillThere(target)) {
                        hackAwayHit(caster, target);
                    }
                });
            });
        }
    }

    /** One HACK AWAY slash: ATTACK x 2 against DEFENSE (armor), x 2.25 when OMORI is ANGRY. */
    private static void hackAwayHit(ServerPlayer caster, LivingEntity target) {
        boolean angry = EmotionUtil.get(caster).family() == Emotion.ANGRY;
        float damage = (float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * (angry ? 2.25F : 2);
        target.hurt(OmoriDamageTypes.source(caster, OmoriDamageTypes.SKILL), damage);
    }
}
