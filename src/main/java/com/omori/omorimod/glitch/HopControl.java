package com.omori.omorimod.glitch;

import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoeStat;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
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
            looksAhead(push * speedModifier * faster * CARRIES);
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
        // (As much longer as it is set faster, but not past where it is going, nor past whoever it is after.)
        pending = faster <= 1 ? usual * faster : Mth.clamp(left() / CARRIES, usual, usual * faster);
        mob.getJumpControl().jump();
    }

    /**
     * Set faster than it comes, its hops go over the next places of its way without setting foot in them: it would turn back for
     * the first of those each time it came down, or hop far off to a side for one right beside it. So on from the nearest to
     * where it is, and for the one a hop of {@code hop} blocks would take it to (or as far on as there is nothing between).
     */
    private void looksAhead(double hop) {
        Path way = mob.getNavigation().getPath();
        if (way == null || way.isDone()) {
            return;
        }
        int next = way.getNextNodeIndex();
        while (next + 1 < way.getNodeCount() && far(way, next + 1) <= far(way, next)) {
            next++;
        }
        while (next + 1 < way.getNodeCount() && far(way, next) < hop && clear(way, next + 1)) {
            next++;
        }
        if (next > way.getNextNodeIndex()) {
            way.setNextNodeIndex(next);
            Vec3 to = way.getNextEntityPos(mob);
            wantedX = to.x;
            wantedZ = to.z;
        }
    }

    private double far(Path way, int place) {
        return way.getEntityPosAtNode(mob, place).distanceTo(mob.position());
    }

    private boolean clear(Path way, int place) {
        Vec3 up = new Vec3(0, 0.6, 0);
        return mob.level().clip(new ClipContext(mob.position().add(up), way.getEntityPosAtNode(mob, place).add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
                .getType() == HitResult.Type.MISS;
    }

    /** How far it has still to go: where it is going, no further than whoever it is after. */
    private float left() {
        LivingEntity after = mob.getTarget();
        double there = new Vec3(wantedX - mob.getX(), 0, wantedZ - mob.getZ()).length();
        return (float) (after == null ? there : Math.min(there, after.position().subtract(mob.position()).horizontalDistance()));
    }

    /** The push of the jump now happening (once). */
    float takePush() {
        float p = pending;
        pending = 0;
        return p;
    }
}
