import com.omori.omorimod.faceless.Cordon;

import java.util.Random;

/**
 * MEAT ROOM's survival by itself, without the game: twenty faceless ones and an OMORI that never hits back, only runs; how
 * many times a minute it is hit when all of them go straight for it, and when they shut its ways (faceless/Cordon).
 * javac -d cls src/main/java/com/omori/omorimod/faceless/Cordon.java tools/headspace/CordonSim.java; java -cp cls CordonSim [ones] [speed]
 */
public final class CordonSim {

    static final double[] ROOM = {0.5, 0.5, 59.5, 59.5};
    static final int SECONDS = 90, RUNS = 8;

    interface Runs {
        /** Which way it goes now (radians), or NaN: it stands. */
        double way(double x, double z, double[][] ones, int tick, double speed);
    }

    public static void main(String[] args) {
        int many = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        double[] speeds = args.length > 1 ? new double[]{Double.parseDouble(args[1])} : new double[]{4.32, 5.61};
        for (double speed : speeds) {
            System.out.printf("%d of them, OMORI at %.2f blocks a second: hits a minute, all after it / shutting its ways%n", many, speed);
            for (int radius : new int[]{4, 7, 10, 15, 22}) {
                show("a circle of " + radius, circle(radius), many, speed);
            }
            show("round the walls", square(3), many, speed);
            show("wherever there is most room", evader(), many, speed);
        }
    }

    static void show(String name, Runs runs, int many, double speed) {
        System.out.printf("  %-30s %6.1f  %6.1f%n", name, run(runs, many, speed, false), run(runs, many, speed, true));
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
            double[][] ones = new double[many][], posts = new double[many][], was = new double[0][];
            double[] pace = new double[many];
            int[] hitting = new int[many], wait = new int[many];
            boolean[] chasing = new boolean[many];
            for (int i = 0; i < many; i++) {
                double a = random.nextDouble() * 2 * Math.PI, r = 6 + random.nextDouble() * 10;
                ones[i] = new double[]{Math.max(1, Math.min(59, x + Math.cos(a) * r)), Math.max(1, Math.min(59, z + Math.sin(a) * r))};
                double v = 0.21 + random.nextDouble() * 0.05;
                pace[i] = v * v * 1.5 * 0.98 / 0.454;
            }
            int safe = 0;
            for (int tick = 0; tick < SECONDS * 20; tick++) {
                double way = runs.way(x, z, ones, tick, speed);
                x = Math.max(0.3, Math.min(59.7, x + Math.cos(way) * speed / 20));
                z = Math.max(0.3, Math.min(59.7, z + Math.sin(way) * speed / 20));
                was = Cordon.and(was, new double[]{x, z}, Cordon.SEEN);
                safe--;
                if (cordon && tick % 5 == 0) {
                    posts = Cordon.posts(Cordon.runner(was), ones, chasing, 3.5, ROOM);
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
                    Cordon.Runner r = Cordon.runner(was);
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
