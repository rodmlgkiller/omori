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
    /** ATTACK UP (HERO?'s whistle): each hit 10 %, 20 %, 30 % harder (stats/OmoriCombat), as StatDowns' tiers. */
    public static final DeferredHolder<MobEffect, MobEffect> ATTACK_UP = EFFECTS.register("attack_up",
            () -> new OmoriEffect(MobEffectCategory.BENEFICIAL, 0xE04646));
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
     * VULNERABLE (ABBI's TENTACLES' WEAKEN: "let its guard down"; given by abyss/AbbiTentacle.weaken, eight seconds; and an
     * ANGRY OMORI's CRIPPLING STAB, a minute: followup/AngryFollowUps): the next hit that lands on it, one of OMORI's
     * enemies' or an OMORI's own, goes right in the HEART (x {@link #VULNERABLE_HIT}, a critical's sound), and it is over,
     * heard to break ({@link Vulnerable}: a skill or a follow-up of an OMORI's that lands more than one hit is one hit to
     * it, over with its last); not hit meanwhile, it wears off, unheard. Omori players see its broken heart over whoever
     * has it ({@link VulnerableSync}, client/VulnerableMarkers). Icon: a cracked heart.
     */
    public static final DeferredHolder<MobEffect, MobEffect> VULNERABLE = EFFECTS.register("vulnerable",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x8A3CC8));
    public static final float VULNERABLE_HIT = 1.5F;

    /**
     * BLEEDING (an ANGRY OMORI's LACERATION, half a minute, and its TERMINATE's stab, ten seconds for each point of its
     * wrath: followup/AngryFollowUps): every two seconds it loses a share of the HEART it has left, whatever it wears or has
     * on it, heard and seen ({@link Bleeding}). Omori players see its heart over whoever has it ({@link BleedingSync},
     * client/BleedingMarkers). Icon: a drop of blood.
     */
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = EFFECTS.register("bleeding", BleedingEffect::new);

    /**
     * JUICE LEAK (a SAD OMORI's: the cut that answers a blow turned aside in its DEFENSIVE RECOVERY, twenty seconds; each
     * stab of its STABBING STANCE, twenty seconds more, forty-five at most: followup/SadFollowUps): every two seconds it
     * loses a tenth of all its JUICE (a player with none left: as much of its food's saturation), which falls to the ground
     * for omori players to take up ({@link JuiceLeak}, juice/JuiceDropEntity). Omori players see a drop of JUICE over
     * whoever has it ({@link JuiceLeakSync}, client/JuiceLeakMarkers). Icon: OMORI's own drop of JUICE, dripping.
     */
    public static final DeferredHolder<MobEffect, MobEffect> JUICE_LEAK = EFFECTS.register("juice_leak", JuiceLeakEffect::new);

    public static final float OBSERVED_MISS_CHANCE = 0.75F;
    /** Ten seconds. */
    public static final int OBSERVED_TICKS = 20 * 10;

    /** MOCK takes 30% off right away (the user's choice: OMORI's lowest ATTACK DOWN tier). */
    public static final float MOCKED_DAMAGE_MULTIPLIER = 0.7F;
    /** One minute. */
    public static final int MOCKED_TICKS = 20 * 60;

    /**
     * JUICE EXHAUSTION (the last stab of a SAD OMORI's MEMENTO MORI, a minute: followup/MementoMori): while it lasts, what
     * would give whoever has it HEART back goes to its JUICE instead, a point for a point, as long as its JUICE is not
     * full ({@link JuiceExhaustion}). Omori players see its heart over whoever has it, in JUICE's colours, beating each
     * time that happens (client/JuiceExhaustionMarkers). Icon: that heart.
     */
    public static final DeferredHolder<MobEffect, MobEffect> JUICE_EXHAUSTION = EFFECTS.register("juice_exhaustion",
            () -> new OmoriEffect(MobEffectCategory.HARMFUL, 0x14696F));

    private ModEffects() {
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path);
    }

    /** BLEEDING: ticked every tick it lasts ({@link Bleeding#tick}). */
    private static final class BleedingEffect extends MobEffect {
        BleedingEffect() {
            super(MobEffectCategory.HARMFUL, 0x9E0B12);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(net.minecraft.world.entity.LivingEntity entity, int amplifier) {
            Bleeding.tick(entity);
            return true;
        }
    }

    /** JUICE LEAK: ticked every tick it lasts ({@link JuiceLeak#tick}). */
    private static final class JuiceLeakEffect extends MobEffect {
        JuiceLeakEffect() {
            super(MobEffectCategory.HARMFUL, 0x20ABB2);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(net.minecraft.world.entity.LivingEntity entity, int amplifier) {
            JuiceLeak.tick(entity);
            return true;
        }
    }

    /** MobEffect's constructor is protected; OMORI's effects only carry data, their rules live elsewhere. */
    private static final class OmoriEffect extends MobEffect {
        OmoriEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
