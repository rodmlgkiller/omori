package com.omori.omorimod.headspace;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.MariJamPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * What "Mari?" throws from her picnic's basket: at the bullies, things from a picnic, each its own trouble (CANDY:
 * DEFENSE DOWN, a JAM jar: jam over the eyes and broken glass, ROTTEN MILK: poison and wither, TOFU slows, POPCORN:
 * ATTACK DOWN, CHERRY SODA: SPEED DOWN; the stat downs go one tier lower with each hit, as OMORI's skills); at OMORI
 * (hurt), cookies like HERO's COOK (a quarter of its HEART back, HERO's animation and sounds). Nothing thrown hurts an
 * OMORI. Each bursts in its own colours where it lands (client/MariThrownRenderer draws them in colour).
 */
public class MariThrown extends ThrowableItemProjectile {

    /** ROTTEN MILK's poison and wither: 15 seconds. */
    private static final int ROTTEN_TICKS = 15 * 20;

    public enum Kind {
        CANDY(0xFF7EB6, 0xFFD6EA),
        JAM(0xC9304A, 0xF0506A),
        ROTTEN_MILK(0x8CC43C, 0xCFC58C),
        TOFU(0xFAF0D2, 0xE3CF9E),
        POPCORN(0xFFF6CC, 0xE8414E),
        CHERRY_SODA(0xE8505E, 0xFFE8EE),
        COOKIE(0xC9952E, 0x8A5E14);

        public static final Kind[] AT_BULLIES = {CANDY, JAM, ROTTEN_MILK, TOFU, POPCORN, CHERRY_SODA};

        /** Its colours, for the burst where it lands. */
        final int colour, colour2;

        Kind(int colour, int colour2) {
            this.colour = colour;
            this.colour2 = colour2;
        }

        /** The item it is carried as (which kind it is, for the client too). */
        public Item item() {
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

    public Kind kind() {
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
        if (!(level() instanceof ServerLevel) || !(result.getEntity() instanceof LivingEntity target) || target instanceof MariEntity) {
            return;
        }
        Kind kind = kind();
        boolean omori = JuiceUtil.isOmori(target);
        if (kind == Kind.COOKIE) {
            if (omori && target instanceof ServerPlayer player) {
                // HERO's COOK: his cookie eaten over it (and over its portrait), with his sounds (the cooking, four
                // bites, the heal), and a quarter of its HEART back with the last.
                SkillUtil.showAnimation(player, player, "mari:cookies", 0);
                sound(player, ModSounds.MARI_COOK.get());
                for (int bite : new int[]{10, 13, 16, 19}) {
                    SkillEffects.later(bite, () -> sound(player, ModSounds.MARI_MUNCH.get()));
                }
                SkillEffects.later(24, () -> {
                    if (SkillEffects.stillThere(player)) {
                        com.omori.omorimod.stats.AsItComes.heal(player, player.getMaxHealth() * 0.25F);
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
            case CANDY -> {
                target.hurt(source, 3);
                StatDowns.lower(target, ModEffects.DEFENSE_DOWN, 1, getOwner());
            }
            case JAM -> {
                target.hurt(source, 1);
                if (target instanceof ServerPlayer player) {
                    PacketDistributor.sendToPlayer(player, new MariJamPayload());
                }
            }
            case ROTTEN_MILK -> {
                target.hurt(source, 1);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, ROTTEN_TICKS, 0), getOwner());
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, ROTTEN_TICKS, 0), getOwner());
            }
            case TOFU -> {
                target.hurt(source, 2);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), getOwner());
            }
            case POPCORN -> {
                target.hurt(source, 1);
                StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, getOwner());
            }
            case CHERRY_SODA -> {
                target.hurt(source, 2);
                StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, getOwner());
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
            burst(level, kind());
            discard();
        }
    }

    /** Where it lands: bits of it in its colours; the JAM jar's glass breaking too. */
    private void burst(ServerLevel level, Kind kind) {
        double x = getX(), y = getY(), z = getZ();
        if (kind == Kind.COOKIE) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), x, y, z, 8, 0.1, 0.1, 0.1, 0.05);
            return;
        }
        for (int c : new int[]{kind.colour, kind.colour2}) {
            Vector3f rgb = new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
            level.sendParticles(new DustParticleOptions(rgb, 1.2F), x, y, z, 10, 0.25, 0.25, 0.25, 0.05);
        }
        if (kind == Kind.JAM) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), x, y, z, 16, 0.2, 0.2, 0.2, 0.1);
            level.playSound(null, x, y, z, SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.8F, 1.2F);
        }
    }
}
