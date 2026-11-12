package com.omori.omorimod.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where a cinematic's camera goes to see two things from one side (OMORI and THE ABYSS's red sphere:
 * WhiteSpaceSceneScreen; OMORI and whom its FINAL STRIKE falls on: FollowUpClient): off the line between them, as far
 * as the place lets it (the first place tried from which both are seen with nothing of the world between, and which is
 * not inside something); none: behind the first of them, over it.
 */
final class SideShot {

    private SideShot() {
    }

    /**
     * @param player whose world it is (and who a ray is not stopped by)
     * @param a      the first of them (OMORI's chest)
     * @param b      the other
     * @param y      how high the camera is (the world's)
     * @param back   how far towards behind {@code a} it is, as a share of how far out it is (0: square on to the two)
     * @param fars   how far out it is tried, in turn (each on either side)
     */
    static Vec3 of(Player player, Vec3 a, Vec3 b, double y, double back, double... fars) {
        Vec3 between = a.lerp(b, 0.5);
        Vec3 along = b.subtract(a).multiply(1, 0, 1);
        along = along.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, player.getYRot()) : along.normalize();
        Vec3 aside = new Vec3(-along.z, 0, along.x);
        for (double far : fars) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 at = new Vec3(between.x, y, between.z).add(aside.scale(far * side)).subtract(along.scale(far * back));
                if (player.level().getBlockState(BlockPos.containing(at)).isAir() && seen(player, at, a) && seen(player, at, b)
                        && seen(player, at, between)) {
                    return at;
                }
            }
        }
        Vec3 behind = a.subtract(along.scale(2.4)).add(0, 1.6, 0);
        return seen(player, a, behind) ? behind : a.add(0, 0.9, 0);
    }

    /** Whether nothing of the world is between those two points. */
    static boolean seen(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }
}
