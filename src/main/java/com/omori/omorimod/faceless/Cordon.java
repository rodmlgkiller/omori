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
 *     <li>on its way, each to a point of it that it can be at before OMORI is. Its way: the one it took the last time it ran by
 *     there, if it did (whoever goes round and round, however it is, comes back); else on along the wall, corner after corner, if
 *     it runs by one (the user: "corriendo por el perimetro de la zona no me consiguieron atrapar"); else as it is running and
 *     turning now;</li>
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
    /** One after another on its way: so long between them (seconds). */
    private static final double AFTER = 1.2;
    /** Slower than this OMORI isn't going anywhere. */
    private static final double STILL = 0.8;

    /** One OMORI's way so far: told where it is every tick. */
    public static final class Track {

        /** The last ticks; and every fourth of a second for a good while. */
        private static final int SEEN = 17, EVERY = 5, LONG = 240;
        /** By a wall: this near (blocks). By where it was: this near, so long ago at least (fourths of a second). */
        private static final double BY_WALL = 5, BY_WAY = 3;
        private static final int LONG_AGO = 14;

        private double[][] was = new double[0][];
        private final List<double[]> trail = new ArrayList<>();
        private int ticks;

        public void add(double x, double z) {
            double[] now = {x, z};
            if (was.length > 0 && far(was[was.length - 1], now) > 3) {
                // (Somewhere else at once: a way of its own.)
                was = new double[0][];
                trail.clear();
            }
            was = Arrays.copyOfRange(was, Math.max(0, was.length + 1 - SEEN), was.length + 1);
            was[was.length - 1] = now;
            if (ticks++ % EVERY == 0) {
                trail.add(now);
                if (trail.size() > LONG) {
                    trail.remove(0);
                }
            }
        }

        /** Where it is and how it goes, and where it will go if it goes on so. */
        public Runner runner(double[] room) {
            Runner plain = runner();
            if (plain.speed() <= STILL) {
                return plain;
            }
            double length = 0;
            for (int i = 1; i < was.length; i++) {
                length += far(was[i - 1], was[i]);
            }
            double pace = length * 20 / (was.length - 1);
            double[][] way = again(plain, pace);
            if (way == null) {
                way = byWall(plain, pace, room);
            }
            return way == null ? plain : new Runner(plain.x, plain.z, plain.vx, plain.vz, plain.turn, way);
        }

        /** The same, only how it goes now (its way not looked for). */
        public Runner runner() {
            int n = was.length, half = n / 2;
            double[] now = was[n - 1];
            if (n < 5) {
                return new Runner(now[0], now[1], 0, 0, 0, null);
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
            return new Runner(now[0], now[1], vx, vz, Math.max(-2.5, Math.min(2.5, turn)), null);
        }

        /** It has run by here before, the same way: as it went on then, round and round. */
        private double[][] again(Runner now, double pace) {
            int n = trail.size(), at = -1;
            double least = BY_WAY;
            for (int i = 1; i < n - LONG_AGO; i++) {
                double[] here = trail.get(i), next = trail.get(i + 1), last = trail.get(i - 1);
                double dx = next[0] - last[0], dz = next[1] - last[1], d = Math.hypot(dx, dz), off = Math.hypot(here[0] - now.x, here[1] - now.z);
                // (The last time rather than one long ago.)
                if (d > 0.5 && off + (n - i) * 0.01 < least && (dx * now.vx + dz * now.vz) / d / now.speed() > 0.75) {
                    least = off + (n - i) * 0.01;
                    at = i;
                }
            }
            if (at < 0) {
                return null;
            }
            double[][] way = new double[(int) (LATEST / WAY_STEP) + 2][];
            double[] on = {now.x, now.z};
            int next = at + 1;
            for (int k = 0; k < way.length; k++) {
                way[k] = on;
                double left = pace * WAY_STEP;
                for (int tries = 0; left > 1e-6 && tries < 2 * n; tries++) {
                    double[] to = trail.get(next);
                    double d = far(on, to);
                    if (d > left) {
                        on = new double[]{on[0] + (to[0] - on[0]) * left / d, on[1] + (to[1] - on[1]) * left / d};
                        left = 0;
                    } else {
                        on = to;
                        left -= d;
                        next = next + 1 < n ? next + 1 : at + 1;
                    }
                }
            }
            return way;
        }

        /** It runs along a wall: on along it and round the corners, as far from it as it is. */
        private double[][] byWall(Runner now, double pace, double[] room) {
            double w = now.x - room[0], n = now.z - room[1], e = room[2] - now.x, s = room[3] - now.z;
            double in = Math.min(Math.min(w, e), Math.min(n, s)), acrossX = Math.min(w, e), acrossZ = Math.min(n, s);
            if (in > BY_WALL) {
                return null;
            }
            boolean corner = acrossX < BY_WALL && acrossZ < BY_WALL;
            double along = Math.abs(acrossX < acrossZ ? now.vz : now.vx) / now.speed();
            if (!corner && along < 0.8) {
                return null;
            }
            in = Math.max(0, in);
            double[] ring = {room[0] + in, room[1] + in, room[2] - in, room[3] - in};
            double midX = (room[0] + room[2]) / 2, midZ = (room[1] + room[3]) / 2;
            // Which way round: over all it has just run.
            double round = 0;
            for (int i = 1; i < was.length; i++) {
                round += (was[i][0] - midX) * (was[i][1] - was[i - 1][1]) - (was[i][1] - midZ) * (was[i][0] - was[i - 1][0]);
            }
            double[][] corners = {{ring[0], ring[1]}, {ring[2], ring[1]}, {ring[2], ring[3]}, {ring[0], ring[3]}};
            // The side it is on, by the wall it is nearest to (north, east, south, west); its end that way round.
            int side = in >= n - 1e-9 ? 0 : in >= e - 1e-9 ? 1 : in >= s - 1e-9 ? 2 : 3;
            int step = round > 0 ? 1 : 3, next = round > 0 ? (side + 1) % 4 : side;
            double[][] way = new double[(int) (LATEST / WAY_STEP) + 2][];
            double[] on = {now.x, now.z};
            for (int k = 0; k < way.length; k++) {
                way[k] = on;
                double left = pace * WAY_STEP;
                for (int tries = 0; left > 1e-6 && tries < 8; tries++) {
                    double[] to = corners[next];
                    double d = far(on, to);
                    if (d > left) {
                        on = new double[]{on[0] + (to[0] - on[0]) * left / d, on[1] + (to[1] - on[1]) * left / d};
                        left = 0;
                    } else {
                        on = to;
                        left -= d;
                        next = (next + step) % 4;
                    }
                }
            }
            return way;
        }
    }

    /** How far apart in time the points of a way known are (seconds). */
    private static final double WAY_STEP = 0.25;

    /** Where OMORI is, how it runs (blocks a second) and turns (radians a second); its way from now on, if it is known. */
    public record Runner(double x, double z, double vx, double vz, double turn, double[][] way) {

        double speed() {
            return Math.hypot(vx, vz);
        }

        /** Where it will be in {@code t} seconds, going on as it goes; never out of the room: come to a wall, it goes on along it. */
        double[] in(double t, double[] room) {
            if (way != null) {
                double k = Math.min(t / WAY_STEP, way.length - 1.001);
                double[] a = way[(int) k], b = way[(int) k + 1];
                double f = k - (int) k;
                return within(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, room);
            }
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
     * @param pace    how fast each of them goes (blocks a second)
     * @param room    the room's floor: {least x, least z, most x, most z}
     */
    public static double[][] posts(Runner runner, double[][] ones, boolean[] chasing, double[] pace, double[] room) {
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
        // Near it: to where they meet (one after it too, if OMORI is coming its way).
        for (int i : chasers) {
            posts[i] = meets(runner, ones[i], pace[i], room);
        }
        for (int i : List.copyOf(free)) {
            if (far[i] < LUNGE) {
                double[] at = meets(runner, ones[i], pace[i], room);
                if (at != null) {
                    posts[i] = at;
                    free.remove((Integer) i);
                }
            }
        }

        List<double[]> taken = new ArrayList<>();
        if (runner.speed() > STILL) {
            // On its way, the soonest point first, for the nearest that can be there in time: one after another first (each has its
            // blow: hit, OMORI isn't hit again for half a second), then either side of it.
            for (int row = 0; row < 2; row++) {
                double last = -9;
                for (double t = SOONEST; t <= LATEST && !free.isEmpty(); t += STEP) {
                    double[] on = runner.in(t, room), next = runner.in(t + 0.1, room);
                    double dx = next[0] - on[0], dz = next[1] - on[1], d = Math.max(1e-6, Math.hypot(dx, dz));
                    for (double aside : row == 0 ? new double[]{0} : new double[]{APART, -APART}) {
                        double[] post = within(on[0] - dz / d * aside, on[1] + dx / d * aside, room);
                        if (row == 0 && t - last < AFTER - 1e-6 || taken.stream().anyMatch(o -> far(o, post) < APART * 0.95)) {
                            continue;
                        }
                        int who = nearest(free, ones, pace, post);
                        if (who >= 0 && far(ones[who], post) / pace[who] <= t - EARLY) {
                            posts[who] = post;
                            taken.add(post);
                            free.remove((Integer) who);
                            last = t;
                        }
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
            int who = nearest(free, ones, pace, post);
            posts[who] = post;
            there.add(post);
            free.remove((Integer) who);
        }
        return posts;
    }

    /** The one of them that would be there first, or -1. */
    private static int nearest(List<Integer> free, double[][] ones, double[] pace, double[] to) {
        return free.stream().min(Comparator.comparingDouble(i -> Math.hypot(ones[i][0] - to[0], ones[i][1] - to[1]) / pace[i])).orElse(-1);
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

    private static double far(double[] a, double[] b) {
        return Math.hypot(a[0] - b[0], a[1] - b[1]);
    }
}
