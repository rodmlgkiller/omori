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

    /** They come up about {@code stranger}, over the stage ({@code stage}: its boards at minY). */
    public void call(StrangerPlayer stranger, AABB stage, RandomSource random) {
        middle = new Vec3(stranger.getX(), stage.minY, stranger.getZ());
        List<Vec3> spots = new ArrayList<>();
        List<Integer> waits = new ArrayList<>();
        ring(spots, waits, 14, 1.7, 0, 0, stage, random, 0);
        ring(spots, waits, 16, 3.3, Math.PI / 16, 3, stage, random, 6);
        for (int tries = 0, added = 0; tries < 600 && added < 36; tries++) {
            Vec3 at = new Vec3(stage.minX + 0.7 + random.nextDouble() * (stage.getXsize() - 1.4), stage.minY,
                    stage.minZ + 0.7 + random.nextDouble() * (stage.getZsize() - 1.4));
            double far = at.distanceTo(middle);
            if (far < 4.2 || spots.stream().anyMatch(s -> s.distanceTo(at) < 2.1)) {
                continue;
            }
            spots.add(at);
            waits.add((int) Math.min(22, 8 + far) + random.nextInt(4));
            added++;
        }
        for (int i = 0; i < spots.size(); i++) {
            cacti.add(StrangerCactus.at(stranger, spots.get(i), MARKS + waits.get(i), STANDS + random.nextInt(STANDS_MORE + 1)));
        }
    }

    /** A ring of up to {@code count} at {@code far} about the middle, {@code gaps} of them left out; on the boards only. */
    private void ring(List<Vec3> spots, List<Integer> waits, int count, double far, double turned, int gaps, AABB stage,
                      RandomSource random, int wait) {
        int first = random.nextInt(count);
        for (int i = 0; i < count; i++) {
            if (gaps > 0 && Math.floorMod(i - first, count / gaps) == 0) {
                continue;
            }
            double angle = turned + i * Math.PI * 2 / count;
            Vec3 at = new Vec3(middle.x + Math.cos(angle) * far, middle.y, middle.z + Math.sin(angle) * far);
            if (at.x > stage.minX + 0.4 && at.x < stage.maxX - 0.4 && at.z > stage.minZ + 0.4 && at.z < stage.maxZ - 0.4) {
                spots.add(at);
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
