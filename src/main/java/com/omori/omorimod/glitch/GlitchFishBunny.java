package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** FISH BUNNY and a pufferfish: it swims about over the DEEP WELL's sand, and at whoever comes near, a little slower than them. */
public class GlitchFishBunny extends GlitchSwimmer {

    public GlitchFishBunny(EntityType<? extends GlitchFishBunny> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.FLYING_SPEED, 0.4);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.FISH_BUNNY;
    }

    @Override
    protected double chase() {
        return 0.45;
    }

    @Override
    protected void hit(LivingEntity target) {
        playSound(SoundEvents.PUFFER_FISH_STING, 1, getVoicePitch());
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.PUFFER_FISH_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.PUFFER_FISH_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.PUFFER_FISH_DEATH;
    }
}
