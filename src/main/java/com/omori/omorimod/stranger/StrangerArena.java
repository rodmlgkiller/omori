package com.omori.omorimod.stranger;

import com.omori.omorimod.headspace.Headspace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where STRANGER fights: the RECITAL STAGE's boards ({@link Boards}), or, out of its spawn egg (headspace/LooseStranger),
 * whatever ground there is about ({@link Wild}; the user, 2026-12-27: "que los cactus del basil generado por spawn egg
 * salgan en cualquier parte no solo en el escenario").
 */
public interface StrangerArena {

    /** The top of the ground at (x, z), looked for about height {@code near}, to call something up on or put someone; NaN: none. */
    double ground(double x, double z, double near);

    /** Whether (x, z) is in it, {@code edge} blocks in from its sides. */
    boolean holds(double x, double z, double edge);

    /** Where its cacti scatter about {@code middle}. */
    AABB scatter(Vec3 middle);

    /** Where its tulips go across (Tulips): the boards, or a square of ground about {@code middle}, {@code reach} each way. */
    AABB field(Vec3 middle, double reach);

    /** From {@code from} towards {@code to}, as far as there is room to put someone. */
    Vec3 toward(Vec3 from, Vec3 to);

    /** Its way ({@code way}, flat) from {@code at}, turned back where it would leave it. */
    Vec3 steer(Vec3 at, Vec3 way);

    /** Whether it has steps to jump up (the stage is flat). */
    boolean rough();

    /** Whether that is on the RECITAL STAGE (in the sequences' dimension). */
    static boolean onStage(Level level, double x, double y, double z) {
        return level.dimension().equals(Headspace.levelOf(Headspace.RECITAL_STAGE)) && Headspace.mapAt(x, y, z) == Headspace.RECITAL_STAGE;
    }

    /**
     * The top of the ground at (x, z) looked for about {@code near}: up out of a step (at most 3), then down (at most 8).
     * Fences and walls (taller than a block) are no ground; NaN: none.
     */
    static double floor(BlockGetter level, double x, double z, double near) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(x), bz = Mth.floor(z), y = Mth.floor(near + 0.5);
        for (int up = 0; up < 3 && solid(level, at.set(bx, y, bz)); up++) {
            y++;
        }
        if (solid(level, at.set(bx, y, bz))) {
            return Double.NaN;
        }
        for (int down = 0; !solid(level, at.set(bx, y - 1, bz)); down++) {
            if (down >= 8) {
                return Double.NaN;
            }
            y--;
        }
        VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
        double top = shape.max(Direction.Axis.Y);
        return top > 1.01 ? Double.NaN : y - 1 + top;
    }

    private static boolean solid(BlockGetter level, BlockPos at) {
        return !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }

    /** The RECITAL STAGE: flat boards within {@code box} (their top its minY). */
    record Boards(AABB box) implements StrangerArena {

        @Override
        public double ground(double x, double z, double near) {
            return holds(x, z, 0) ? box.minY : Double.NaN;
        }

        @Override
        public boolean holds(double x, double z, double edge) {
            return x > box.minX + edge && x < box.maxX - edge && z > box.minZ + edge && z < box.maxZ - edge;
        }

        @Override
        public AABB scatter(Vec3 middle) {
            return box;
        }

        @Override
        public AABB field(Vec3 middle, double reach) {
            return box;
        }

        /** Never off the boards: a little in from their edge. */
        @Override
        public Vec3 toward(Vec3 from, Vec3 to) {
            return new Vec3(Mth.clamp(to.x, box.minX + 0.6, box.maxX - 0.6), to.y, Mth.clamp(to.z, box.minZ + 0.6, box.maxZ - 0.6));
        }

        @Override
        public Vec3 steer(Vec3 at, Vec3 way) {
            double x = at.x + way.x * 0.6, z = at.z + way.z * 0.6, edge = 0.8;
            double wx = x < box.minX + edge ? Math.max(way.x, 0.6) : x > box.maxX - edge ? Math.min(way.x, -0.6) : way.x;
            double wz = z < box.minZ + edge ? Math.max(way.z, 0.6) : z > box.maxZ - edge ? Math.min(way.z, -0.6) : way.z;
            return new Vec3(wx, 0, wz);
        }

        @Override
        public boolean rough() {
            return false;
        }
    }

    /** Out of its egg: the ground about, wherever it is; it does not go further than {@link #LEASH} from where it was put. */
    record Wild(Level level, Vec3 home) implements StrangerArena {

        static final double LEASH = 40, SCATTER = 11, FIELD_MOST = 18;

        @Override
        public double ground(double x, double z, double near) {
            return floor(level, x, z, near);
        }

        @Override
        public boolean holds(double x, double z, double edge) {
            return true;
        }

        @Override
        public AABB scatter(Vec3 middle) {
            return new AABB(middle.x - SCATTER, middle.y, middle.z - SCATTER, middle.x + SCATTER, middle.y + 8, middle.z + SCATTER);
        }

        /** As wide as its cacti's, wider to reach past whom it is after. */
        @Override
        public AABB field(Vec3 middle, double reach) {
            double half = Mth.clamp(reach, SCATTER, FIELD_MOST);
            return new AABB(middle.x - half, middle.y, middle.z - half, middle.x + half, middle.y + 8, middle.z + half);
        }

        /** A step of a quarter block at a time, over the ground (a step up or down at most), while someone fits there. */
        @Override
        public Vec3 toward(Vec3 from, Vec3 to) {
            Vec3 way = new Vec3(to.x - from.x, 0, to.z - from.z);
            double far = way.length();
            double y = floor(level, from.x, from.z, from.y);
            Vec3 last = new Vec3(from.x, Double.isNaN(y) ? from.y : y, from.z);
            if (far < 1e-3) {
                return last;
            }
            for (double gone = 0.25; gone <= far + 1e-6; gone += 0.25) {
                double x = from.x + way.x * gone / far, z = from.z + way.z * gone / far, ground = floor(level, x, z, last.y);
                if (Double.isNaN(ground) || Math.abs(ground - last.y) > 1.05
                        || !level.noCollision(new AABB(x - 0.3, ground + 0.05, z - 0.3, x + 0.3, ground + 1.75, z + 0.3))) {
                    break;
                }
                last = new Vec3(x, ground, z);
            }
            return last;
        }

        @Override
        public Vec3 steer(Vec3 at, Vec3 way) {
            Vec3 next = at.add(way.scale(0.6));
            if (next.subtract(home).horizontalDistance() > LEASH) {
                Vec3 back = home.subtract(at).multiply(1, 0, 1);
                return back.lengthSqr() < 1e-4 ? Vec3.ZERO : back.normalize();
            }
            return way;
        }

        @Override
        public boolean rough() {
            return true;
        }
    }
}
