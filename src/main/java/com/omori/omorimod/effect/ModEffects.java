package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

    /*
     * OMORI's stat downs, in tiers like OMORI: amplifier 0, 1, 2 = tier 1, 2, 3 = -10%, -20%, -30% (never lower).
     * Applied with StatDowns. ATTACK DOWN: the damage it deals (see OmoriCombat); DEFENSE DOWN: more damage taken,
     * armor or not (see OmoriCombat); SPEED DOWN: movement and attack speed (attribute modifiers, x tier).
     */
    public static final DeferredHolder<MobEffect, MobEffect> ATTACK_DOWN = EFFECTS.register("attack_down",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0xE03C3C));
    public static final DeferredHolder<MobEffect, MobEffect> DEFENSE_DOWN = EFFECTS.register("defense_down",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x3C78E0));
    public static final DeferredHolder<MobEffect, MobEffect> SPEED_DOWN = EFFECTS.register("speed_down",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x3CC85A)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, rl("effect.speed_down"),
                            -StatDowns.PER_TIER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, rl("effect.speed_down"),
                            -StatDowns.PER_TIER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /*
     * Their reverse (from SNACKS: MILK, COFFEE), the same tiers (+10%, +20%, +30%), applied with StatDowns.raise.
     * DEFENSE UP: less damage taken (see OmoriCombat); SPEED UP: movement and attack speed.
     */
    public static final DeferredHolder<MobEffect, MobEffect> DEFENSE_UP = EFFECTS.register("defense_up",
            () -> new OmoriEffect(MobEffectCategory.BENEFICIAL, 0x3C78E0));
    public static final DeferredHolder<MobEffect, MobEffect> SPEED_UP = EFFECTS.register("speed_up",
            () -> new OmoriEffect(MobEffectCategory.BENEFICIAL, 0x3CC85A)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, rl("effect.speed_up"),
                            StatDowns.PER_TIER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, rl("effect.speed_up"),
                            StatDowns.PER_TIER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /**
     * SNO-CONE (OMORI's state: ATTACK, DEFENSE, SPEED and LUCK x 1.2): hits 20% harder, takes 20% less (see
     * OmoriCombat), 20% faster, and an omori player's LUCK +20% (see OmoriStats).
     */
    public static final DeferredHolder<MobEffect, MobEffect> SNO_CONE = EFFECTS.register("sno_cone",
            () -> new OmoriEffect(MobEffectCategory.BENEFICIAL, 0xE85AA0)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, rl("effect.sno_cone"),
                            ModEffects.SNO_CONE_BOOST, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, rl("effect.sno_cone"),
                            ModEffects.SNO_CONE_BOOST, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final double SNO_CONE_BOOST = 0.2;

    /**
     * DROWNING (SOMETHING IN THE WATER dragging it under): an omori player, who otherwise never runs out of breath under
     * water, loses breath and drowns like anyone while it lasts (see Breath). Icon: bubbles over the dark water.
     */
    public static final DeferredHolder<MobEffect, MobEffect> DROWNING = EFFECTS.register("drowning",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x1E3A6E));

    /**
     * VULNERABLE (ABBI's TENTACLES' WEAKEN: "let its guard down"; given by abyss/AbbiTentacle.weaken, eight seconds): the
     * next hit one of OMORI's enemies lands on it goes right in the HEART (x {@link #VULNERABLE_HIT}, a critical's sound),
     * and it is over (abyss/TheAbyss.onIncomingDamage); not hit meanwhile, it wears off. Icon: a cracked heart.
     */
    public static final DeferredHolder<MobEffect, MobEffect> VULNERABLE = EFFECTS.register("vulnerable",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x8A3CC8));
    public static final float VULNERABLE_HIT = 1.5F;

    public static final float OBSERVED_MISS_CHANCE = 0.75F;
    /** Ten seconds. */
    public static final int OBSERVED_TICKS = 20 * 10;

    /** MOCK takes 30% off right away (the user's choice: OMORI's lowest ATTACK DOWN tier). */
    public static final float MOCKED_DAMAGE_MULTIPLIER = 0.7F;
    /** One minute. */
    public static final int MOCKED_TICKS = 20 * 60;

    private ModEffects() {
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path);
    }

    /** MobEffect's constructor is protected; OMORI's effects only carry data, their rules live elsewhere. */
    private static final class OmoriEffect extends MobEffect {
        OmoriEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
