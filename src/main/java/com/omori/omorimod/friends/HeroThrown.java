package com.omori.omorimod.friends;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.headspace.MariThrown;
import com.omori.omorimod.network.MariJamPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * What HERO? throws: "Mari?"'s picnic food at OMORI, with the same trouble each (MariThrown) and a small hit, nothing of
 * OMORI's given back; and cookies to one of the three, that find whoever they are for.
 */
public class HeroThrown extends MariThrown {

    /** ROTTEN MILK's poison and wither (shorter than hers: OMORI has three of them on it), TOFU's slowness. */
    private static final int ROTTEN_TICKS = 5 * 20, TOFU_TICKS = 60;
    private static final int COOKIE_LONGEST = 60;

    /** A cookie: whom it is for. */
    @Nullable
    private FriendBoss to;

    public HeroThrown(EntityType<? extends HeroThrown> type, Level level) {
        super(type, level);
    }

    private static HeroThrown make(HeroBoss hero, Kind kind) {
        HeroThrown thrown = new HeroThrown(FriendEntities.HERO_THROWN.get(), hero.level());
        thrown.setOwner(hero);
        thrown.setItem(new ItemStack(kind.item()));
        thrown.setPos(hero.getX(), hero.getEyeY() - 0.1, hero.getZ());
        return thrown;
    }

    static HeroThrown food(HeroBoss hero, LivingEntity target) {
        HeroThrown thrown = make(hero, hero.anyFood());
        double dx = target.getX() - hero.getX(), dz = target.getZ() - hero.getZ(), flat = Math.sqrt(dx * dx + dz * dz);
        thrown.shoot(dx, target.getY(0.5) - thrown.getY() + flat * 0.12, dz, 1.3F, 2);
        return thrown;
    }

    static HeroThrown cookie(HeroBoss hero, FriendBoss friend) {
        HeroThrown thrown = make(hero, Kind.COOKIE);
        thrown.to = friend;
        if (friend == hero) {
            thrown.setPos(hero.getX(), hero.getEyeY() + 0.5, hero.getZ());
            thrown.setDeltaMovement(0, 0.25, 0);
        } else {
            thrown.setDeltaMovement(friend.position().subtract(hero.position()).normalize().scale(0.4).add(0, 0.3, 0));
        }
        return thrown;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved() || kind() != Kind.COOKIE) {
            return;
        }
        if (to == null || !to.isAlive() || to.isRemoved()) {
            discard();
            return;
        }
        Vec3 way = to.position().add(0, to.getBbHeight() * 0.6, 0).subtract(position());
        if (tickCount > 5 && way.length() < 1.1 || tickCount > COOKIE_LONGEST) {
            HeroBoss.eats(to);
            discard();
            return;
        }
        if (tickCount > 4) {
            // (To whoever it is for, wherever they run.)
            setDeltaMovement(getDeltaMovement().scale(0.55).add(way.normalize().scale(0.55)));
            hasImpulse = true;
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return kind() != Kind.COOKIE && entity instanceof LivingEntity one && OmoriFoe.prey(one) && !(getOwner() instanceof OmoriFoe foe && foe.ignores(one))
                && super.canHitEntity(entity);
    }

    /** (A cookie goes past what is in its way to whoever it is for.) */
    @Override
    protected void onHit(net.minecraft.world.phys.HitResult result) {
        if (kind() != Kind.COOKIE) {
            super.onHit(result);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel) || !(result.getEntity() instanceof LivingEntity target) || !(getOwner() instanceof HeroBoss hero)
                || !target.hurt(damageSources().mobProjectile(this, hero), hero.damageTo(target))) {
            return;
        }
        hero.playSe("something.se.ba_basic_attack_soft", 0.9F, 1.3F);
        switch (kind()) {
            case CANDY -> StatDowns.lower(target, ModEffects.DEFENSE_DOWN, 1, hero);
            case JAM -> {
                if (target instanceof ServerPlayer player) {
                    PacketDistributor.sendToPlayer(player, new MariJamPayload());
                }
            }
            case ROTTEN_MILK -> {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, ROTTEN_TICKS, 0), hero);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, ROTTEN_TICKS, 0), hero);
            }
            case TOFU -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TOFU_TICKS, 1), hero);
            case POPCORN -> StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, hero);
            case CHERRY_SODA -> StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, hero);
            default -> {
            }
        }
    }
}
