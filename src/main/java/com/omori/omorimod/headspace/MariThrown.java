package com.omori.omorimod.headspace;

import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.MariJamPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What "Mari?" throws from her picnic's basket: at the bullies, things from a picnic, each its own trouble (CANDY
 * hurts, JAM PACKETS cover the eyes, ROTTEN MILK poisons, TOFU slows, POPCORN blinds a moment, CHERRY SODA makes the
 * head spin); at OMORI (hurt), cookies like HERO's COOK (75% of its HEART back, HERO's animation and sounds). Nothing
 * thrown hurts an OMORI.
 */
public class MariThrown extends ThrowableItemProjectile {

    public enum Kind {
        CANDY, JAM, ROTTEN_MILK, TOFU, POPCORN, CHERRY_SODA, COOKIE;

        public static final Kind[] AT_BULLIES = {CANDY, JAM, ROTTEN_MILK, TOFU, POPCORN, CHERRY_SODA};

        Item item() {
            return switch (this) {
                case CANDY -> PocketItem.CANDY.item();
                case JAM -> PocketItem.JAM_PACKETS.item();
                case ROTTEN_MILK -> PocketItem.ROTTEN_MILK.item();
                case TOFU -> PocketItem.TOFU.item();
                case POPCORN -> PocketItem.POPCORN.item();
                case CHERRY_SODA -> PocketItem.CHERRY_SODA.item();
                case COOKIE -> Items.COOKIE;
            };
        }
    }

    public MariThrown(EntityType<? extends MariThrown> type, Level level) {
        super(type, level);
    }

    public MariThrown(Level level, LivingEntity thrower, Kind kind) {
        super(ModEntities.MARI_THROWN.get(), thrower, level);
        setItem(new ItemStack(kind.item()));
    }

    @Override
    protected Item getDefaultItem() {
        return PocketItem.CANDY.item();
    }

    private Kind kind() {
        ItemStack stack = getItem();
        for (Kind kind : Kind.values()) {
            if (stack.is(kind.item())) {
                return kind;
            }
        }
        return Kind.CANDY;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!(level() instanceof ServerLevel level) || !(result.getEntity() instanceof LivingEntity target) || target instanceof MariEntity) {
            return;
        }
        Kind kind = kind();
        boolean omori = JuiceUtil.isOmori(target);
        if (kind == Kind.COOKIE) {
            if (omori && target instanceof ServerPlayer player) {
                // HERO's COOK: his cookie eaten over it (and over its portrait), with his sounds (the cooking, four
                // bites, the heal), and 75% of its HEART back with the last.
                SkillUtil.showAnimation(player, player, "mari:cookies", 0);
                sound(player, ModSounds.MARI_COOK.get());
                for (int bite : new int[]{10, 13, 16, 19}) {
                    SkillEffects.later(bite, () -> sound(player, ModSounds.MARI_MUNCH.get()));
                }
                SkillEffects.later(24, () -> {
                    if (SkillEffects.stillThere(player)) {
                        player.heal(player.getMaxHealth() * 0.75F);
                        sound(player, ModSounds.MARI_HEART_HEAL.get());
                    }
                });
            }
            return;
        }
        if (omori) {
            return;
        }
        var source = damageSources().thrown(this, getOwner());
        switch (kind) {
            case CANDY -> target.hurt(source, 3);
            case JAM -> {
                target.hurt(source, 1);
                if (target instanceof ServerPlayer player) {
                    PacketDistributor.sendToPlayer(player, new MariJamPayload());
                }
            }
            case ROTTEN_MILK -> {
                target.hurt(source, 1);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0), getOwner());
            }
            case TOFU -> {
                target.hurt(source, 2);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), getOwner());
            }
            case POPCORN -> {
                target.hurt(source, 1);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), getOwner());
            }
            case CHERRY_SODA -> {
                target.hurt(source, 2);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0), getOwner());
            }
            default -> {
            }
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1, 1);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 8, 0.1, 0.1, 0.1, 0.05);
            discard();
        }
    }
}
