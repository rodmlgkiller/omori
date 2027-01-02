package com.omori.omorimod.glitch;

import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoeStat;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Getting about in hops (the rabbit's, the slime's): turned where it goes, still on the ground between hops, pushed
 * forward at each ({@link #push}, read by the mob's jump).
 */
class HopControl extends MoveControl {

    /** A hop goes about so many times as far as its push (what the air leaves of it till it is down again). */
    private static final float CARRIES = 7;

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
        float faster = mob instanceof OmoriFoe foe ? foe.rules().times(FoeStat.SPEED) : 1;
        if (faster > 1 && mob.onGround()) {
            onFromHere();
        }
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
        float usual = (float) (push * speedModifier);
        // (As much longer as it is set faster, but not past whoever it is after.)
        pending = faster <= 1 ? usual * faster : Mth.clamp(left() / CARRIES, usual, usual * faster);
        mob.getJumpControl().jump();
    }

    /**
     * Set faster than it comes, its hops go over the next places of its way without setting foot in them, and it would turn back
     * for the first of those each time it came down: on from the nearest to where it is.
     */
    private void onFromHere() {
        Path way = mob.getNavigation().getPath();
        if (way == null || way.isDone()) {
            return;
        }
        int next = way.getNextNodeIndex();
        while (next + 1 < way.getNodeCount() && far(way, next + 1) <= far(way, next)) {
            next++;
        }
        if (next > way.getNextNodeIndex()) {
            way.setNextNodeIndex(Math.min(next + 1, way.getNodeCount() - 1));
            Vec3 to = way.getNextEntityPos(mob);
            wantedX = to.x;
            wantedZ = to.z;
        }
    }

    private double far(Path way, int place) {
        return way.getEntityPosAtNode(mob, place).distanceToSqr(mob.position());
    }

    /** How far it has still to go: to whoever it is after, or to the end of its way. */
    private float left() {
        LivingEntity after = mob.getTarget();
        Path way = mob.getNavigation().getPath();
        Vec3 to = after != null ? after.position() : way != null && way.getNodeCount() > 0 ? way.getEntityPosAtNode(mob, way.getNodeCount() - 1) : new Vec3(wantedX, 0, wantedZ);
        return (float) to.subtract(mob.position()).horizontalDistance();
    }

    /** The push of the jump now happening (once). */
    float takePush() {
        float p = pending;
        pending = 0;
        return p;
    }
}
