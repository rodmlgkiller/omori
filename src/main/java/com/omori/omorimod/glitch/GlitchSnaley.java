package com.omori.omorimod.glitch;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * SNALEY and a glow squid: big, slow, rare (DeepWellSpawner: one at a time); now and then, close to whoever it is after,
 * a burst of its glowing ink that blinds all round it a moment.
 */
public class GlitchSnaley extends GlitchSwimmer {

    /** Ink: how close whoever it is after must be, how far round it blinds, how long (ticks). */
    private static final double INK_NEAR = 7, INK_REACH = 6;
    private static final int INK_BLIND = 50;
    private int inkIn = 100;

    public GlitchSnaley(EntityType<? extends GlitchSnaley> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.FLYING_SPEED, 0.3);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.SNALEY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !(level() instanceof ServerLevel server)) {
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && --inkIn <= 0) {
            inkIn = rules().wait(GlitchSheets.INK, 140 + random.nextInt(80));
            if (distanceToSqr(target) < INK_NEAR * INK_NEAR && rules().may(GlitchSheets.INK)) {
                ink(server);
            }
        }
    }

    /** Its ink all round it: whoever is in it blinded a moment. */
    public void ink(ServerLevel server) {
        playSound(SoundEvents.GLOW_SQUID_SQUIRT, 1.5F, 0.7F);
        server.sendParticles(ParticleTypes.GLOW_SQUID_INK, getX(), getY(0.5), getZ(), 70, 1.4, 1.0, 1.4, 0.05);
        server.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 40, 1.0, 0.8, 1.0, 0.03);
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(INK_REACH))) {
            int blind = rules().lasts(GlitchSheets.INK, INK_BLIND);
            if (!player.isCreative() && !player.isSpectator() && !ignores(player) && blind > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blind, 0, false, true), this);
            }
        }
    }

    @Override
    protected double chase() {
        return 0.3;
    }

    @Override
    protected double wander() {
        return 0.08;
    }

    @Override
    protected boolean canSkipNow() {
        // (Too big to skip about.)
        return false;
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.GLOW_SQUID_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.GLOW_SQUID_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.GLOW_SQUID_DEATH;
    }
}
