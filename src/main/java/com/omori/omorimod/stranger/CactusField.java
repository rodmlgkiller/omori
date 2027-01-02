package com.omori.omorimod.stranger;

import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.server.level.ServerPlayer;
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
    /** The cacti of each of its rings, and the gaps of the outer one; the rest, over the stage; its second phase's rest. */
    public static final int RING = 14, OUTER = 16, GAPS = 3, SCATTERED = 36, SCATTERED_DRY = 40;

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
        FoeRules rules = StrangerFight.rules();
        List<Vec3> spots = new ArrayList<>();
        List<Integer> waits = new ArrayList<>();
        ring(spots, waits, RING, 1.7, 0, 0, arena, random, 0);
        ring(spots, waits, OUTER, 3.3, Math.PI / 16, GAPS, arena, random, 6);
        AABB box = arena.scatter(middle);
        // (More of them, over the stage; fewer, of all of them: kept.)
        int rest = Math.max(SCATTERED, rules.many(StrangerSheets.CACTI, SCATTERED));
        for (int tries = 0, added = 0; tries < 600 && added < rest; tries++) {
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
        int marks = rules.warning(StrangerSheets.CACTI, MARKS);
        for (int i = 0; i < spots.size(); i++) {
            int stands = rules.lasts(StrangerSheets.CACTI, STANDS + random.nextInt(STANDS_MORE + 1));
            if (kept(i, spots.size())) {
                cacti.add(StrangerCactus.at(stranger, spots.get(i), marks + waits.get(i), stands));
            }
        }
    }

    /** Of {@code all} of them, whether that one comes up: fewer than they are, as the settings may have it, some here and there. */
    private static boolean kept(int i, int all) {
        int wanted = StrangerFight.rules().many(StrangerSheets.CACTI, all);
        return wanted >= all || (i + 1) * wanted / all > i * wanted / all;
    }

    /**
     * Its second phase's (dry, the user, 2026-12-28: harder and more disorderly): broken rings about it, the rest over the
     * stage, and some right where each of {@code targets} stands (marked red long enough to step away), all coming up
     * when they will; each bursting on its own after a while, or at a blow.
     */
    public void callDry(StrangerPlayer stranger, StrangerArena arena, RandomSource random, List<ServerPlayer> targets) {
        double floor = arena.ground(stranger.getX(), stranger.getZ(), stranger.getY());
        middle = new Vec3(stranger.getX(), Double.isNaN(floor) ? stranger.getY() : floor, stranger.getZ());
        FoeRules rules = StrangerFight.rules();
        List<Vec3> spots = new ArrayList<>();
        // (The wait before each comes up, and how long it stands before it bursts.)
        List<int[]> times = new ArrayList<>();
        for (ServerPlayer target : targets) {
            Vec3 feet = target.position();
            for (int i = 0; i < 3; i++) {
                double angle = random.nextDouble() * Math.PI * 2, far = i == 0 ? 0 : 1.3 + random.nextDouble() * 0.7;
                dry(spots, times, feet.x + Math.cos(angle) * far, feet.z + Math.sin(angle) * far, arena, 10, 26 + random.nextInt(50));
            }
        }
        for (int ring = 0; ring < 2; ring++) {
            int count = ring == 0 ? 13 : 17;
            double far = ring == 0 ? 1.7 : 3.4, turned = random.nextDouble();
            for (int i = 0; i < count; i++) {
                double angle = turned + i * Math.PI * 2 / count, out = far + (random.nextDouble() - 0.5) * (ring == 0 ? 0.4 : 1.1);
                if (random.nextInt(ring == 0 ? 4 : 3) == 0) {
                    continue;
                }
                dry(spots, times, middle.x + Math.cos(angle) * out, middle.z + Math.sin(angle) * out, arena, random.nextInt(24),
                        160 + random.nextInt(240));
            }
        }
        AABB box = arena.scatter(middle);
        int rest = Math.max(SCATTERED_DRY, rules.many(StrangerSheets.CACTI, SCATTERED_DRY));
        for (int tries = 0, added = 0; tries < 700 && added < rest; tries++) {
            double x = box.minX + 0.7 + random.nextDouble() * (box.getXsize() - 1.4),
                    z = box.minZ + 0.7 + random.nextDouble() * (box.getZsize() - 1.4);
            if (Math.hypot(x - middle.x, z - middle.z) < 4.2 || spots.stream().anyMatch(s -> Math.hypot(s.x - x, s.z - z) < 1.8)) {
                continue;
            }
            if (dry(spots, times, x, z, arena, random.nextInt(40), 30 + random.nextInt(200))) {
                added++;
            }
        }
        for (int i = 0; i < spots.size(); i++) {
            int marked = rules.warning(StrangerSheets.CACTI, MARKS) + times.get(i)[0];
            int stands = rules.lasts(StrangerSheets.CACTI, STANDS + random.nextInt(STANDS_MORE + 1));
            if (kept(i, spots.size())) {
                cacti.add(StrangerCactus.dryAt(stranger, spots.get(i), marked, stands,
                        marked + StrangerCactus.RISES + rules.lasts(StrangerSheets.CACTI, times.get(i)[1])));
            }
        }
    }

    /** A dry one's spot at (x, z), if there is ground there and no other too near. */
    private boolean dry(List<Vec3> spots, List<int[]> times, double x, double z, StrangerArena arena, int wait, int stands) {
        double y = arena.holds(x, z, 0.4) ? arena.ground(x, z, middle.y) : Double.NaN;
        if (Double.isNaN(y) || Math.hypot(x - middle.x, z - middle.z) < 0.9
                || spots.stream().anyMatch(s -> Math.hypot(s.x - x, s.z - z) < 0.85)) {
            return false;
        }
        spots.add(new Vec3(x, y, z));
        times.add(new int[]{wait, stands});
        return true;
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
