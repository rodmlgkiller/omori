package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** What each skill does, as in OMORI's battles. */
public final class SkillEffects {

    private SkillEffects() {
    }

    static void apply(Skill skill, ServerPlayer caster, LivingEntity target) {
        switch (skill) {
            case SAD_POEM -> sadPoem(caster, target);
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
}
