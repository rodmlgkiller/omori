package com.omori.omorimod.effect;

import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * OMORI's stat downs (ATTACK / DEFENSE / SPEED DOWN, see {@link ModEffects}): each one goes down in tiers of 10%, to at
 * most 3 tiers (-30%). Lowering a stat again raises its tier and starts its time again.
 */
public final class StatDowns {

    public static final int MAX_TIER = 3;
    public static final double PER_TIER = 0.1;
    /** One minute, like MOCKED. */
    public static final int TICKS = 20 * 60;
    /** "Greatly reduce" in OMORI's skill texts: straight to the lowest tier (like MOCK's -30%). */
    public static final int GREATLY = MAX_TIER;

    private StatDowns() {
    }

    /** The stat-down tier the entity has (0 = none). */
    public static int tier(LivingEntity entity, Holder<MobEffect> effect) {
        MobEffectInstance instance = entity.getEffect(effect);
        return instance == null ? 0 : Math.min(MAX_TIER, instance.getAmplifier() + 1);
    }

    /** 1 - 0.1 x tier: what's left of the stat. */
    public static double multiplier(LivingEntity entity, Holder<MobEffect> effect) {
        return 1 - PER_TIER * tier(entity, effect);
    }

    /**
     * Lowers the stat by {@code tiers} (never below -30%), with OMORI's stat down sound. Returns false when it was
     * already as low as it gets.
     */
    public static boolean lower(LivingEntity target, Holder<MobEffect> effect, int tiers, @Nullable Entity source) {
        return lower(target, effect, tiers, source, true);
    }

    /** Same, with or without the sound (several stats lowered at once play it once). */
    public static boolean lower(LivingEntity target, Holder<MobEffect> effect, int tiers, @Nullable Entity source, boolean sound) {
        return lower(target, effect, tiers, source, sound, TICKS);
    }

    /** Same, for so long (an enemy's, as its settings say: foe/book/FoeRules#lasts; 0: nothing of it). */
    public static boolean lower(LivingEntity target, Holder<MobEffect> effect, int tiers, @Nullable Entity source, boolean sound, int ticks) {
        if (ticks <= 0) {
            return false;
        }
        int current = tier(target, effect);
        int next = Math.min(MAX_TIER, current + tiers);
        // Refreshed even at the lowest tier, so it lasts its full time again.
        target.addEffect(new MobEffectInstance(effect, ticks, next - 1), source);
        if (sound) {
            ModSounds.playAt(target, ModSounds.STAT_DOWN);
        }
        return next > current;
    }

    /**
     * The reverse, for the stat UP effects (DEFENSE UP, SPEED UP): up by {@code tiers}, at most +30%, for a minute, with
     * OMORI's stat up sound.
     */
    public static void raise(LivingEntity target, Holder<MobEffect> effect, int tiers) {
        raise(target, effect, tiers, TICKS);
    }

    /** Same, for so long (0: nothing of it). */
    public static void raise(LivingEntity target, Holder<MobEffect> effect, int tiers, int ticks) {
        if (ticks <= 0) {
            return;
        }
        int next = Math.min(MAX_TIER, tier(target, effect) + tiers);
        target.addEffect(new MobEffectInstance(effect, ticks, next - 1), target);
        ModSounds.playAt(target, ModSounds.STAT_UP);
    }
}
