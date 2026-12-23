import com.omori.omorimod.faceless.Cordon;

import java.util.Random;

/**
 * MEAT ROOM's survival by itself, without the game: twenty faceless ones and an OMORI that never hits back, only runs; how
 * many times a minute it is hit when all of them go straight for it, and when they shut its ways (faceless/Cordon).
 * javac -d cls src/main/java/com/omori/omorimod/faceless/Cordon.java tools/headspace/CordonSim.java; java -cp cls CordonSim [ones] [speed] [of them running, 0 to 1]
 */
public final class CordonSim {

    static final double[] ROOM = {0.5, 0.5, 59.5, 59.5};
    static final int SECONDS = 90, RUNS = 8;

    interface Runs {
        /** Which way it goes now (radians), or NaN: it stands. */
        double way(double x, double z, double[][] ones, int tick, double speed);
    }

    static double RUNNERS = 0;

    public static void main(String[] args) {
        RUNNERS = args.length > 2 ? Double.parseDouble(args[2]) : 0;
        int many = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        double[] speeds = args.length > 1 ? new double[]{Double.parseDouble(args[1])} : new double[]{4.32, 5.61, 7.13};
        for (double speed : speeds) {
            System.out.printf("%d of them, OMORI at %.2f blocks a second: hits a minute, all after it / shutting its ways%n", many, speed);
            for (int radius : new int[]{4, 7, 10, 15, 22}) {
                show("a circle of " + radius, circle(radius), many, speed);
            }
            for (double in : new double[]{0.35, 1, 3, 6}) {
                show("round the walls, " + in + " from them", square(in), many, speed);
            }
            show("an oval, 24 by 9", oval(), many, speed);
            show("round the walls, dodging", dodging(square(1.5)), many, speed);
            show("a circle of 12, dodging", dodging(circle(12)), many, speed);
            show("wherever there is most room", evader(), many, speed);
        }
    }

    static void show(String name, Runs runs, int many, double speed) {
        System.out.printf("  %-34s %6.1f  %6.1f%n", name, run(runs, many, speed, false), run(runs, many, speed, true));
    }

    static Runs circle(double radius) {
        return (x, z, ones, tick, speed) -> {
            double a = Math.atan2(z - 30, x - 30), off = Math.hypot(x - 30, z - 30) - radius;
            return a + Math.PI / 2 + Math.max(-1.2, Math.min(1.2, off * 0.5));
        };
    }

    static Runs square(double in) {
        return (x, z, ones, tick, speed) -> {
            double lo = in, hi = 60 - in;
            if (z <= lo + 0.5 && x < hi) return 0;
            if (x >= hi - 0.5 && z < hi) return Math.PI / 2;
            if (z >= hi - 0.5 && x > lo) return Math.PI;
            return -Math.PI / 2;
        };
    }

    static Runs oval() {
        return (x, z, ones, tick, speed) -> {
            double a = Math.atan2((z - 30) / 9, (x - 30) / 24), off = Math.hypot((x - 30) / 24, (z - 30) / 9) - 1;
            double way = Math.atan2(9 * Math.cos(a), -24 * Math.sin(a)), in = Math.atan2(30 - z, 30 - x);
            double k = Math.max(-0.8, Math.min(0.8, off * 4));
            return Math.atan2(Math.sin(way) + k * Math.sin(in), Math.cos(way) + k * Math.cos(in));
        };
    }

    /** That way, but going round whoever of them is before it (it sees them some four blocks off). */
    static Runs dodging(Runs runs) {
        return (x, z, ones, tick, speed) -> {
            double wish = runs.way(x, z, ones, tick, speed), best = -1e9, way = wish;
            for (int k = -10; k <= 10; k++) {
                double a = wish + k * Math.PI / 18, clear = 2.6;
                for (double s = 0.5; s <= 4.5; s += 0.5) {
                    double px = x + Math.cos(a) * s, pz = z + Math.sin(a) * s;
                    if (px < 0.3 || pz < 0.3 || px > 59.7 || pz > 59.7) clear = Math.min(clear, s < 1 ? 0 : 1.2);
                    for (double[] o : ones) clear = Math.min(clear, Math.hypot(px - o[0], pz - o[1]));
                }
                double value = clear + 0.9 * Math.cos(a - wish);
                if (value > best) {
                    best = value;
                    way = a;
                }
            }
            return way;
        };
    }

    /** Someone who looks: the way that keeps furthest from every one of them for the next second and a half. */
    static Runs evader() {
        double[] last = {0};
        return (x, z, ones, tick, speed) -> {
            if (tick % 4 != 0) return last[0];
            double best = -1e9, way = last[0];
            for (int k = 0; k < 24; k++) {
                double a = k * Math.PI / 12, clear = 1e9;
                for (double t = 0.25; t <= 1.5; t += 0.25) {
                    double px = x + Math.cos(a) * speed * t, pz = z + Math.sin(a) * speed * t;
                    if (px < 0.5 || pz < 0.5 || px > 59.5 || pz > 59.5) clear = Math.min(clear, 0.5);
                    for (double[] o : ones) clear = Math.min(clear, Math.hypot(px - o[0], pz - o[1]) + t * 0.5);
                }
                double value = Math.min(clear, 8) + 0.6 * Math.cos(a - last[0]) - 0.02 * Math.hypot(x + Math.cos(a) * 8 - 30, z + Math.sin(a) * 8 - 30);
                if (value > best) {
                    best = value;
                    way = a;
                }
            }
            return last[0] = way;
        };
    }

    static double run(Runs runs, int many, double speed, boolean cordon) {
        long hits = 0;
        for (int seed = 0; seed < RUNS; seed++) {
            Random random = new Random(seed);
            double x = 37, z = 30;
            double[][] ones = new double[many][], posts = new double[many][];
            Cordon.Track track = new Cordon.Track();
            double[] pace = new double[many];
            int[] hitting = new int[many], wait = new int[many];
            boolean[] chasing = new boolean[many];
            for (int i = 0; i < many; i++) {
                double a = random.nextDouble() * 2 * Math.PI, r = 6 + random.nextDouble() * 10;
                ones[i] = new double[]{Math.max(1, Math.min(59, x + Math.cos(a) * r)), Math.max(1, Math.min(59, z + Math.sin(a) * r))};
                double v = 0.21 + random.nextDouble() * 0.05;
                pace[i] = v * v * 1.5 * 0.98 / 0.454 * (i < many * RUNNERS ? 1.4 : 1);
            }
            int safe = 0;
            for (int tick = 0; tick < SECONDS * 20; tick++) {
                double way = runs.way(x, z, ones, tick, speed);
                x = Math.max(0.3, Math.min(59.7, x + Math.cos(way) * speed / 20));
                z = Math.max(0.3, Math.min(59.7, z + Math.sin(way) * speed / 20));
                track.add(x, z);
                safe--;
                Cordon.Runner r = track.runner(ROOM);
                if (cordon && tick % 5 == 0) {
                    double[] about = new double[many];
                    for (int i = 0; i < many; i++) about[i] = 3.5 * (i < many * RUNNERS ? 1.4 : 1);
                    posts = Cordon.posts(r, ones, chasing, about, ROOM);
                    for (int i = 0; i < many; i++) chasing[i] = posts[i] == null;
                }
                for (int i = 0; i < many; i++) {
                    double far = Math.hypot(ones[i][0] - x, ones[i][1] - z);
                    wait[i]--;
                    if (hitting[i] > 0) {
                        if (--hitting[i] == 7 && far < 2 && safe <= 0) {
                            hits++;
                            safe = 10;
                        }
                        if (hitting[i] == 0) wait[i] = 26 + random.nextInt(10);
                        continue;
                    }
                    double soon = Math.hypot(ones[i][0] - x - r.vx() * 0.25, ones[i][1] - z - r.vz() * 0.25);
                    if (far < 1.45 || cordon && soon < 1.45 && far < 3.2) {
                        if (wait[i] <= 0) hitting[i] = 12;
                        continue;
                    }
                    double[] to = posts[i] == null ? new double[]{x, z} : posts[i];
                    double dx = to[0] - ones[i][0], dz = to[1] - ones[i][1], d = Math.hypot(dx, dz);
                    if (d > 0.4) {
                        ones[i][0] += dx / d * pace[i];
                        ones[i][1] += dz / d * pace[i];
                    }
                    // (They push one another apart.)
                    for (int j = 0; j < many; j++) {
                        double ax = ones[i][0] - ones[j][0], az = ones[i][1] - ones[j][1], a = Math.hypot(ax, az);
                        if (j != i && a < 0.6 && a > 1e-6) {
                            ones[i][0] += ax / a * 0.05;
                            ones[i][1] += az / a * 0.05;
                        }
                    }
                }
            }
        }
        return hits * 60.0 / SECONDS / RUNS;
    }
}
