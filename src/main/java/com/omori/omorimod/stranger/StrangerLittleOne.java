package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A LITTLE ONE out of one of STRANGER's dried sunflowers (the user, 2026-12-28): "una nueva criatura con el sprite
 * extruido de el juego original que buscara moverse hacia stranger y al tocarlo stranger recuperara 20 de vida y 50 de
 * juice y desaparecera". OMORI's "Lil Basil", the black mound with an eye (drawn by
 * client/stranger/LittleOneRenderer). Any hit finishes it, and nothing is had of it (no CLAMS: clams/ClamsUtil; no
 * experience, no drops); its feet take no falls; it is gone with the fight.
 */
public final class StrangerLittleOne extends PathfinderMob {

    /** What it gives STRANGER back (the user's). */
    public static final float HEART = 20;
    public static final int JUICE = 50;
    /** Ticks it lasts at most. */
    private static final int LIVES = 1200;

    @Nullable
    private StrangerPlayer owner;

    public StrangerLittleOne(EntityType<? extends StrangerLittleOne> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    void owner(StrangerPlayer owner) {
        this.owner = owner;
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide && isAlive()) {
            if (owner == null || owner.isRemoved() || !owner.fights() || tickCount >= LIVES || getY() < owner.getY() - 8) {
                vanish();
                return;
            }
            if (getBoundingBox().inflate(0.1).intersects(owner.getBoundingBox())) {
                absorbed();
                return;
            }
            // (A moment to land, then after it.)
            if (tickCount > 8 && onGround() && tickCount % 8 == 0 && !getNavigation().moveTo(owner, 1.0)) {
                getMoveControl().setWantedPosition(owner.getX(), owner.getY(), owner.getZ(), 1.0);
            }
        }
        super.aiStep();
    }

    /** Into STRANGER: it has of its HEART and JUICE back, and nothing of it is left. */
    private void absorbed() {
        ServerLevel level = (ServerLevel) level();
        float heals = Math.min(HEART, owner.getMaxHealth() - owner.getHealth());
        if (heals > 0) {
            // (Its healing is its own: LivingHealEvent is shut for it, StrangerFight#onHeal.)
            owner.setHealth(owner.getHealth() + heals);
            Popups.showAround(owner, Popup.HP_HEAL, Popup.displayAmount(heals));
        }
        Juice juice = JuiceUtil.get(owner);
        JuiceUtil.setAndSync(owner, juice.withCurrent(juice.current() + JUICE));
        Vec3 into = owner.position().add(0, 1, 0).subtract(position());
        for (int i = 0; i < 10; i++) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX() + into.x * i / 10, getY() + 0.3 + into.y * i / 10,
                    getZ() + into.z * i / 10, 1, 0.05, 0.05, 0.05, 0.01);
        }
        sound(level, "abyss.ft_gloop", 1.0F, 1.5F);
        discard();
    }

    /** Gone in a puff (the fight over, or cleared for the clash). */
    public void vanish() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.15, getZ(), 5, 0.12, 0.08, 0.12, 0.01);
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.15, getZ(), 8, 0.15, 0.1, 0.15, 0.04);
        }
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean shouldDropLoot() {
        return false;
    }

    private void sound(ServerLevel level, String id, float volume, float pitch) {
        level.playSound(null, getX(), getY() + 0.3, getZ(), sound(id), SoundSource.HOSTILE, volume, pitch);
    }

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id));
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound("abyss.ft_gloop");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sound("abyss.se_little_basil1");
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
