package com.omori.omorimod.toy;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * What each TOY does (OmoriSource Items.json):
 * <ul>
 *     <li>JACKS: 25 damage to every foe, SPEED down a stage. RUBBER BAND: 50 to a foe, DEFENSE down a stage. BIG RUBBER
 *     BAND: 150, DEFENSE down a stage. DYNAMITE: 150 to every foe. Fixed damage, ignoring DEFENSE (armor), never
 *     critical, no variance; only DYNAMITE can MISS. In this mod's numbers: x 75 / 400, as for SUFFOCATE.</li>
 *     <li>SPARKLER / POETRY BOOK / PRESENT: HAPPY / SAD / ANGRY on a friend or foe, one stage more if it already feels
 *     it (up to MANIC / MISERABLE / FURIOUS). CONFETTI / RAIN CLOUD / AIR HORN: the same on every friend.</li>
 *     <li>DANDELION: back to NEUTRAL.</li>
 * </ul>
 */
public final class ToyEffects {

    /** OMORI's fixed toy damage scaled like SUFFOCATE's (400 -> 75). */
    private static final float DAMAGE_SCALE = 75 / 400F;

    private ToyEffects() {
    }

    static void apply(Toy toy, ServerPlayer user, List<LivingEntity> targets) {
        for (LivingEntity target : targets) {
            if (toy != Toy.CONFETTI && toy != Toy.RAIN_CLOUD && toy != Toy.AIR_HORN || target == user) {
                // The group toys sound once, on the user.
                ModSounds.playAt(toy.target() == Toy.Target.FRIENDS ? user : target, ModSounds.forToy(toy));
            }
            if (toy == Toy.JACKS || toy == Toy.BIG_RUBBER_BAND || toy == Toy.DYNAMITE) {
                SkillUtil.showAnimation(user, target, "toy:" + toy.id(), 0);
            }
        }
        SkillEffects.later(toy.effectDelayTicks(), () -> {
            for (LivingEntity target : targets) {
                if (SkillEffects.stillThere(target)) {
                    effect(toy, user, target);
                }
            }
        });
    }

    private static void effect(Toy toy, ServerPlayer user, LivingEntity target) {
        switch (toy) {
            case JACKS -> hurt(user, target, 25, OmoriDamageTypes.SKILL_FIXED_CERTAIN, ModEffects.SPEED_DOWN);
            case RUBBER_BAND -> hurt(user, target, 50, OmoriDamageTypes.SKILL_FIXED_CERTAIN, ModEffects.DEFENSE_DOWN);
            case BIG_RUBBER_BAND -> hurt(user, target, 150, OmoriDamageTypes.SKILL_FIXED_CERTAIN, ModEffects.DEFENSE_DOWN);
            case DYNAMITE -> hurt(user, target, 150, OmoriDamageTypes.SKILL_FIXED, null);
            case SPARKLER, CONFETTI -> moreOf(user, target, Emotion.HAPPY);
            case POETRY_BOOK, RAIN_CLOUD -> moreOf(user, target, Emotion.SAD);
            case PRESENT, AIR_HORN -> moreOf(user, target, Emotion.ANGRY);
            case DANDELION -> EmotionUtil.setAndSync(target, Emotion.NEUTRAL);
            // Revive "Mari?" from TOAST (OMORI: LIFE JAM half her HEART, the others all of it); her JUICE full.
            case LIFE_JAM, DINO_JAM, JAM_PACKETS -> {
                if (target instanceof com.omori.omorimod.headspace.MariEntity mari && mari.isToast()) {
                    mari.revive(toy == Toy.LIFE_JAM ? 0.5F : 1);
                    com.omori.omorimod.sound.ModSounds.playAt(mari, com.omori.omorimod.sound.ModSounds.HEAL_HEART);
                }
            }
        }
    }

    /** OMORI's damage (scaled), then a stat a stage down if it landed. */
    private static void hurt(ServerPlayer user, LivingEntity target, int omoriDamage, ResourceKey<DamageType> type,
                             net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> statDown) {
        boolean hit = target.hurt(OmoriDamageTypes.source(user, type), omoriDamage * DAMAGE_SCALE * com.omori.omorimod.stats.AsItComes.attackTimes(user, target));
        if (hit && statDown != null && SkillEffects.stillThere(target)) {
            StatDowns.lower(target, statDown, 1, user);
        }
    }

    /**
     * One stage more of {@code family}: the first stage if it feels something else, the next one if it already feels
     * it; at the last stage it "can't get any happier / sadder / angrier".
     */
    private static void moreOf(ServerPlayer user, LivingEntity target, Emotion family) {
        Emotion current = EmotionUtil.get(target);
        Emotion next = current.family() != family ? family : nextStage(current);
        if (next == null || !EmotionUtil.canFeel(target, next)) {
            OmoriMessages.show(user, Component.translatable("message." + OmoriMod.MOD_ID + ".toy.max."
                    + family.id(), target.getDisplayName()));
            return;
        }
        EmotionUtil.setAndSync(target, next);
    }

    private static Emotion nextStage(Emotion emotion) {
        return switch (emotion) {
            case HAPPY -> Emotion.ECSTATIC;
            case ECSTATIC -> Emotion.MANIC;
            case SAD -> Emotion.DEPRESSED;
            case DEPRESSED -> Emotion.MISERABLE;
            case ANGRY -> Emotion.ENRAGED;
            case ENRAGED -> Emotion.FURIOUS;
            default -> null;
        };
    }
}
