package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** OMORI's status effects. */
public final class ModEffects {

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, OmoriMod.MOD_ID);

    /**
     * MOCKED (from MOCK on an ANGRY foe, OMORI's "greatly reduce its ATTACK"): the damage it deals is multiplied by
     * {@link #MOCKED_DAMAGE_MULTIPLIER} while it lasts (see OmoriCombat). Icon: one of MOCK's red hands.
     */
    public static final DeferredHolder<MobEffect, MobEffect> MOCKED = EFFECTS.register("mocked",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0xC8102E));

    /**
     * OBSERVED (from OBSERVE): its attacks on omori players, melee or projectiles, miss {@link #OBSERVED_MISS_CHANCE}
     * of the time (see OmoriCombat). Omori players see an eye over it. Icon: OBSERVE's eye.
     */
    public static final DeferredHolder<MobEffect, MobEffect> OBSERVED = EFFECTS.register("observed",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x3C3C3C));

    public static final float OBSERVED_MISS_CHANCE = 0.75F;
    /** Ten seconds. */
    public static final int OBSERVED_TICKS = 20 * 10;

    public static final float MOCKED_DAMAGE_MULTIPLIER = 0.6F;
    /** One minute. */
    public static final int MOCKED_TICKS = 20 * 60;

    private ModEffects() {
    }

    /** MobEffect's constructor is protected; OMORI's effects only carry data, their rules live elsewhere. */
    private static final class OmoriEffect extends MobEffect {
        OmoriEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
