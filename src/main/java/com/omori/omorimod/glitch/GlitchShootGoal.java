package com.omori.omorimod.glitch;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.function.Consumer;

/**
 * From afar (arrows, bolts, spells, bullets): it goes towards whoever it is after until it is in reach and sees them
 * (or stays put, with no {@code speed}), turned to them, and every so often lets fly ({@code shoot}). While it
 * shoots it is aggressive (drawn aiming).
 */
class GlitchShootGoal extends Goal {

    private final GlitchMob mob;
    private final double speed;
    private final int every;
    private final float reach;
    private final Consumer<LivingEntity> shoot;
    private int wait;

    GlitchShootGoal(GlitchMob mob, double speed, int every, float reach, Consumer<LivingEntity> shoot) {
        this.mob = mob;
        this.speed = speed;
        this.every = every;
        this.reach = reach;
        this.shoot = shoot;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        wait = mob.rules().waitBasic(every / 2);
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        boolean sees = mob.getSensing().hasLineOfSight(target), inReach = mob.distanceToSqr(target) <= reach * reach;
        if (speed > 0) {
            if (!inReach || !sees) {
                mob.getNavigation().moveTo(target, speed);
            } else {
                mob.getNavigation().stop();
            }
        }
        mob.getLookControl().setLookAt(target, 30, 30);
        if (--wait <= 0 && sees && inReach) {
            shoot.accept(target);
            wait = mob.rules().waitBasic(every + mob.getRandom().nextInt(every / 2 + 1));
        }
    }
}
