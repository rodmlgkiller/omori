package com.omori.omorimod.faceless;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * How MEAT ROOM's faceless ones go about OMORI together (the user, 2026-12-23: with five already after it, "los demas intenten
 * moverse para bloquear puntos de huida"). They are slower than OMORI: running round in circles, the whole of them would
 * trail behind it for ever. So the nearest CHASERS go straight for it, and the others go where it is going to be:
 * <ul>
 *     <li>on its way, as it is running and turning now (a circle is a circle: it will come round to where one waits), each
 *     to a point of it that it can be at before OMORI is;</li>
 *     <li>those left over, to wherever there is most room to run to, not far from it, so that none is left.</li>
 * </ul>
 * Whoever of them it comes near goes to meet it. All on the flat, in blocks and seconds, nothing of the game's in it:
 * tools/headspace/CordonSim runs it by itself.
 */
public final class Cordon {

    /** How many go straight for OMORI. */
    public static final int CHASERS = 5;
    /** One that waits goes to meet it from this near, if it can within so long (seconds); one that was already going keeps at it this much further off than another. */
    private static final double LUNGE = 7, MEETS = 2.2, KEEPS = 1.5;
    /** OMORI's way looked at from so soon to so far (seconds), and how much sooner than it one has to be there. */
    private static final double SOONEST = 0.6, LATEST = 15, STEP = 0.3, EARLY = 0.35;
    /** How far apart their posts are; the room looked over every so many blocks; how far before OMORI is what counts most (seconds). */
    private static final double APART = 2, GRID = 2.5, BEFORE = 2.5;
    /** How much a block nearer to that counts, against a block further from the others. */
    private static final double NEARER = 0.25;
    /** Slower than this OMORI isn't going anywhere. */
    private static final double STILL = 0.8;

    /** Where OMORI is, how it runs (blocks a second) and turns (radians a second). */
    public record Runner(double x, double z, double vx, double vz, double turn) {

        double speed() {
            return Math.hypot(vx, vz);
        }

        /** Where it will be in {@code t} seconds, going on as it goes; never out of the room: come to a wall, it goes on along it. */
        double[] in(double t, double[] room) {
            double px = x, pz = z, way = Math.atan2(vz, vx), speed = speed();
            for (double s = 0; s < t - 1e-9; s += 0.1) {
                way += turn * 0.1;
                double c = Math.cos(way), n = Math.sin(way);
                if (px + c * speed * 0.1 < room[0] || px + c * speed * 0.1 > room[2]) {
                    way = Math.PI / 2 * (Math.abs(n) > 0.3 && pz + n * 2 > room[1] && pz + n * 2 < room[3] ? Math.signum(n) : pz * 2 < room[1] + room[3] ? 1 : -1);
                } else if (pz + n * speed * 0.1 < room[1] || pz + n * speed * 0.1 > room[3]) {
                    way = Math.abs(c) > 0.3 && px + c * 2 > room[0] && px + c * 2 < room[2] ? c > 0 ? 0 : Math.PI : px * 2 < room[0] + room[2] ? 0 : Math.PI;
                }
                px = clamp(px + Math.cos(way) * speed * 0.1, room[0], room[2]);
                pz = clamp(pz + Math.sin(way) * speed * 0.1, room[1], room[3]);
            }
            return new double[]{px, pz};
        }
    }

    private Cordon() {
    }

    /**
     * Where each of them goes: null, straight for OMORI; else its post.
     *
     * @param ones    where they are ({x, z})
     * @param chasing which of them were going straight for it
     * @param pace    how fast they walk (blocks a second)
     * @param room    the room's floor: {least x, least z, most x, most z}
     */
    public static double[][] posts(Runner runner, double[][] ones, boolean[] chasing, double pace, double[] room) {
        double[][] posts = new double[ones.length][];
        double[] far = new double[ones.length];
        for (int i = 0; i < ones.length; i++) {
            far[i] = Math.hypot(ones[i][0] - runner.x, ones[i][1] - runner.z);
        }
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < ones.length; i++) {
            free.add(i);
        }
        free.sort(Comparator.comparingDouble(i -> far[i] - (chasing[i] ? KEEPS : 0)));
        List<Integer> chasers = new ArrayList<>(free.subList(0, Math.min(CHASERS, free.size())));
        free.removeAll(chasers);
        // Near it: to where they meet.
        for (int i : List.copyOf(free)) {
            if (far[i] < LUNGE) {
                double[] at = meets(runner, ones[i], pace, room);
                if (at != null) {
                    posts[i] = at;
                    free.remove((Integer) i);
                }
            }
        }

        List<double[]> taken = new ArrayList<>();
        if (runner.speed() > STILL) {
            // On its way: the soonest point first, for the nearest that can be there in time; and either side of it.
            for (double t = SOONEST; t <= LATEST && !free.isEmpty(); t += STEP) {
                double[] on = runner.in(t, room), next = runner.in(t + 0.1, room);
                double dx = next[0] - on[0], dz = next[1] - on[1], d = Math.max(1e-6, Math.hypot(dx, dz));
                for (double aside : new double[]{0, APART, -APART}) {
                    double[] post = within(on[0] - dz / d * aside, on[1] + dx / d * aside, room);
                    if (taken.stream().anyMatch(o -> Math.hypot(o[0] - post[0], o[1] - post[1]) < APART * 0.95)) {
                        continue;
                    }
                    int who = nearest(free, ones, post);
                    if (who >= 0 && Math.hypot(ones[who][0] - post[0], ones[who][1] - post[1]) / pace <= t - EARLY) {
                        posts[who] = post;
                        taken.add(post);
                        free.remove((Integer) who);
                    }
                }
            }
        }
        // Where there is most room: far from all the others, not far from where OMORI goes.
        List<double[]> there = new ArrayList<>(taken);
        chasers.forEach(i -> there.add(ones[i]));
        double[] goes = runner.in(BEFORE, room);
        while (!free.isEmpty()) {
            double best = -1e9;
            double[] post = goes;
            for (double x = room[0] + GRID / 2; x < room[2]; x += GRID) {
                for (double z = room[1] + GRID / 2; z < room[3]; z += GRID) {
                    double clear = 14;
                    for (double[] o : there) {
                        clear = Math.min(clear, Math.hypot(x - o[0], z - o[1]));
                    }
                    double value = clear - NEARER * Math.hypot(x - goes[0], z - goes[1]);
                    if (value > best) {
                        best = value;
                        post = new double[]{x, z};
                    }
                }
            }
            int who = nearest(free, ones, post);
            posts[who] = post;
            there.add(post);
            free.remove((Integer) who);
        }
        return posts;
    }

    private static int nearest(List<Integer> free, double[][] ones, double[] to) {
        return free.stream().min(Comparator.comparingDouble(i -> Math.hypot(ones[i][0] - to[0], ones[i][1] - to[1]))).orElse(-1);
    }

    /** Where one of them would meet it soonest, or null: not soon. */
    private static double[] meets(Runner runner, double[] one, double pace, double[] room) {
        for (double t = 0.1; t <= MEETS; t += 0.1) {
            double[] at = runner.in(t, room);
            if (Math.hypot(at[0] - one[0], at[1] - one[1]) <= pace * t + 0.6) {
                return at;
            }
        }
        return null;
    }

    private static double[] within(double x, double z, double[] room) {
        return new double[]{clamp(x, room[0], room[2]), clamp(z, room[1], room[3])};
    }

    private static double clamp(double v, double least, double most) {
        return Math.max(least, Math.min(most, v));
    }

    /** How something has been running: from where it was each of the last ticks (the oldest first; {x, z}). */
    public static Runner runner(double[][] was) {
        int n = was.length, half = n / 2;
        double[] now = was[n - 1];
        if (n < 5) {
            return new Runner(now[0], now[1], 0, 0, 0);
        }
        double seconds = half / 20.0;
        double vx = (now[0] - was[n - 1 - half][0]) / seconds, vz = (now[1] - was[n - 1 - half][1]) / seconds;
        double ox = (was[half][0] - was[0][0]) / seconds, oz = (was[half][1] - was[0][1]) / seconds;
        double turn = 0;
        if (Math.hypot(vx, vz) > STILL && Math.hypot(ox, oz) > STILL) {
            turn = Math.atan2(ox * vz - oz * vx, ox * vx + oz * vz) / seconds;
            // (That is its way half the time ago: where it goes now is a little further round.)
            double on = turn * seconds / 2, c = Math.cos(on), s = Math.sin(on), x = vx * c - vz * s;
            vz = vx * s + vz * c;
            vx = x;
        }
        // (Turning on the spot is no circle.)
        return new Runner(now[0], now[1], vx, vz, Math.max(-2.5, Math.min(2.5, turn)));
    }

    /** How many of the last ticks {@link #runner} is told of. */
    public static final int SEEN = 17;

    /** A copy of what was, one more at its end, {@code most} at most. */
    public static double[][] and(double[][] was, double[] now, int most) {
        double[][] all = Arrays.copyOf(was, was.length + 1);
        all[was.length] = now;
        return all.length > most ? Arrays.copyOfRange(all, all.length - most, all.length) : all;
    }
}
