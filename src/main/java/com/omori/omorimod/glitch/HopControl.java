package com.omori.omorimod.glitch;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * Getting about in hops (the rabbit's, the slime's): turned where it goes, still on the ground between hops, pushed
 * forward at each ({@link #push}, read by the mob's jump).
 */
class HopControl extends MoveControl {

    private final int minDelay, maxDelay;
    private final float push;
    private int delay;
    /** Its push for the jump about to happen (0 when none). */
    float pending;

    HopControl(Mob mob, int minDelay, int maxDelay, float push) {
        super(mob);
        this.minDelay = minDelay;
        this.maxDelay = maxDelay;
        this.push = push;
    }

    @Override
    public void tick() {
        if (operation != Operation.MOVE_TO) {
            mob.setZza(0);
            return;
        }
        operation = Operation.WAIT;
        double dx = wantedX - mob.getX(), dz = wantedZ - mob.getZ();
        if (dx * dx + dz * dz < 2.5E-7) {
            mob.setZza(0);
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
        mob.setYRot(rotlerp(mob.getYRot(), yaw, 60));
        mob.yBodyRot = mob.getYRot();
        if (!mob.onGround()) {
            mob.setSpeed((float) (speedModifier * mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)));
            return;
        }
        if (--delay > 0) {
            mob.setSpeed(0);
            mob.setZza(0);
            return;
        }
        delay = minDelay + mob.getRandom().nextInt(maxDelay - minDelay + 1);
        mob.setSpeed((float) (speedModifier * mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)));
        pending = (float) (push * speedModifier) * (mob instanceof com.omori.omorimod.foe.OmoriFoe foe ? foe.rules().times(com.omori.omorimod.foe.book.FoeStat.SPEED) : 1);
        mob.getJumpControl().jump();
    }

    /** The push of the jump now happening (once). */
    float takePush() {
        float p = pending;
        pending = 0;
        return p;
    }
}
