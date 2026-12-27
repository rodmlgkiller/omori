package com.omori.omorimod.stranger;

import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The cacti STRANGER calls up at once (StrangerCactus; the user: "llenar el estadio de cactus prioritariamente rodeando a
 * stranger para cubrirlo"): two rings about STRANGER, the inner one shut, the outer one open here and there, and the rest
 * over the stage; marked on the boards, coming up in a wave outward, each standing 20 to 30 seconds.
 */
public final class CactusField {

    /** Ticks each stands: 20 to 30 seconds. */
    public static final int STANDS = 400, STANDS_MORE = 200;
    /** The red mark, at least (ticks). */
    public static final int MARKS = 20;

    private final List<StrangerCactus> cacti = new ArrayList<>();
    @Nullable
    private Vec3 middle;

    /** Whether any of them is left. */
    public boolean any() {
        cacti.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        return !cacti.isEmpty();
    }

    /** How many are left in the ring about STRANGER. */
    public int about() {
        cacti.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        if (middle == null) {
            return 0;
        }
        return (int) cacti.stream().filter(c -> c.position().multiply(1, 0, 1).distanceTo(middle.multiply(1, 0, 1)) < 2.4).count();
    }

    /** Where the rings are about, or null. */
    @Nullable
    public Vec3 middle() {
        return any() ? middle : null;
    }

    public List<StrangerCactus> cacti() {
        any();
        return List.copyOf(cacti);
    }

    /** They come up about {@code stranger}, over the stage (or the ground about: {@code arena}). */
    public void call(StrangerPlayer stranger, StrangerArena arena, RandomSource random) {
        double floor = arena.ground(stranger.getX(), stranger.getZ(), stranger.getY());
        middle = new Vec3(stranger.getX(), Double.isNaN(floor) ? stranger.getY() : floor, stranger.getZ());
        List<Vec3> spots = new ArrayList<>();
        List<Integer> waits = new ArrayList<>();
        ring(spots, waits, 14, 1.7, 0, 0, arena, random, 0);
        ring(spots, waits, 16, 3.3, Math.PI / 16, 3, arena, random, 6);
        AABB box = arena.scatter(middle);
        for (int tries = 0, added = 0; tries < 600 && added < 36; tries++) {
            double x = box.minX + 0.7 + random.nextDouble() * (box.getXsize() - 1.4),
                    z = box.minZ + 0.7 + random.nextDouble() * (box.getZsize() - 1.4);
            double far = Math.hypot(x - middle.x, z - middle.z);
            if (far < 4.2 || spots.stream().anyMatch(s -> Math.hypot(s.x - x, s.z - z) < 2.1)) {
                continue;
            }
            double y = arena.ground(x, z, middle.y);
            if (Double.isNaN(y)) {
                continue;
            }
            spots.add(new Vec3(x, y, z));
            waits.add((int) Math.min(22, 8 + far) + random.nextInt(4));
            added++;
        }
        for (int i = 0; i < spots.size(); i++) {
            cacti.add(StrangerCactus.at(stranger, spots.get(i), MARKS + waits.get(i), STANDS + random.nextInt(STANDS_MORE + 1)));
        }
    }

    /** A ring of up to {@code count} at {@code far} about the middle, {@code gaps} of them left out; on the ground only. */
    private void ring(List<Vec3> spots, List<Integer> waits, int count, double far, double turned, int gaps, StrangerArena arena,
                      RandomSource random, int wait) {
        int first = random.nextInt(count);
        for (int i = 0; i < count; i++) {
            if (gaps > 0 && Math.floorMod(i - first, count / gaps) == 0) {
                continue;
            }
            double angle = turned + i * Math.PI * 2 / count;
            double x = middle.x + Math.cos(angle) * far, z = middle.z + Math.sin(angle) * far;
            double y = arena.holds(x, z, 0.4) ? arena.ground(x, z, middle.y) : Double.NaN;
            if (!Double.isNaN(y)) {
                spots.add(new Vec3(x, y, z));
                waits.add(wait + random.nextInt(5));
            }
        }
    }

    /** All of them back into the floor (the fight over). */
    public void sink() {
        cacti.forEach(StrangerCactus::sink);
    }

    /** All of them gone at once (begun again). */
    public void clear() {
        cacti.forEach(net.minecraft.world.entity.Entity::discard);
        cacti.clear();
        middle = null;
    }
}
