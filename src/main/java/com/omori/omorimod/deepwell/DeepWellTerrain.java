package com.omori.omorimod.deepwell;

/**
 * The DEEP WELL's sea floor, the same everywhere for everyone (no world seed: the client places its things on it as the
 * server builds it): sand in dunes over rolling hills, long trenches cut deep through it, rocks standing up out of it
 * here and there; flat round the sunken ship at its middle (where OMORI comes down). Above the floor, only the sea (air,
 * as the DEEP WELL is swum through: DeepWell) up to its top, SURFACE.
 */
public final class DeepWellTerrain {

    /** The sea floor's height about (the sand's top), the sea's top (swum up past: back at the beach). */
    public static final int FLOOR = 48, SURFACE = 160;
    /** Flat sand this far round the middle (blocks), its hills coming back over as far again. */
    public static final int HUB = 56, HUB_BLEND = 40;
    /** The world's bottom here (the dimension's min y: data/omori/dimension_type/deep_well.json). */
    public static final int BOTTOM = 0;

    private DeepWellTerrain() {
    }

    /** A lattice point's value, -1..1 (its own each salt). */
    private static double lattice(int ix, int iz, int salt) {
        int h = ix * 0x27D4EB2D ^ iz * 0x165667B1 ^ salt * 0x3C6EF372;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x7FFFFF - 1.0;
    }

    /** Smooth value noise at (x, z), -1..1 (about: mostly much less). */
    public static double noise(double x, double z, int salt) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        double sx = fx * fx * (3 - 2 * fx), sz = fz * fz * (3 - 2 * fz);
        double a = lattice(ix, iz, salt), b = lattice(ix + 1, iz, salt), c = lattice(ix, iz + 1, salt), d = lattice(ix + 1, iz + 1, salt);
        double top = a + (b - a) * sx, bottom = c + (d - c) * sx;
        return top + (bottom - top) * sz;
    }

    /** A hash of a whole place (x, z) and a salt: 0..1. */
    public static double hash(int x, int z, int salt) {
        return (lattice(x, z, salt) + 1) / 2;
    }

    /** How far (0..1) a place is out of the flat middle. */
    private static double outOfHub(double x, double z) {
        double d = Math.sqrt(x * x + z * z);
        double f = Math.max(0, Math.min(1, (d - HUB) / HUB_BLEND));
        return f * f * (3 - 2 * f);
    }

    // ---------------------------------------------------------------- sites

    /** One square of the sea, one site (OMORI's places: client/DeepWellDecor) about the middle of each (blocks). */
    public static final int SITE = 176;
    /** Round a site's middle: sand, no rock nor trench, its hills low, this far (blocks), coming back over as far again. */
    private static final double SITE_FLAT = 27, SITE_BLEND = 15;

    /** What a site is (the middle's: the sunken ship). */
    public enum Site {SHIP, REEF, FARM, ROAD, SUBMARINE, ANGLER}

    /** The square (i, j)'s site. */
    public static Site site(int i, int j) {
        if (i == 0 && j == 0) {
            return Site.SHIP;
        }
        Site[] kinds = {Site.REEF, Site.FARM, Site.ROAD, Site.SUBMARINE, Site.ANGLER, Site.REEF};
        return kinds[(int) (hash(i, j, 41) * kinds.length) % kinds.length];
    }

    /** Where the square (i, j)'s site's middle is (blocks: x, z). */
    public static double[] siteAt(int i, int j) {
        if (i == 0 && j == 0) {
            return new double[]{0, 0};
        }
        double jx = (hash(i, j, 42) - 0.5) * SITE * 0.45, jz = (hash(i, j, 43) - 0.5) * SITE * 0.45;
        return new double[]{i * SITE + jx, j * SITE + jz};
    }

    /** How far (0..1) a place is out of the clearing round the nearest site. */
    private static double outOfSites(double x, double z) {
        int ci = (int) Math.floor(x / SITE + 0.5), cj = (int) Math.floor(z / SITE + 0.5);
        double nearest = Double.MAX_VALUE;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                double[] at = siteAt(i, j);
                double dx = x - at[0], dz = z - at[1];
                nearest = Math.min(nearest, dx * dx + dz * dz);
            }
        }
        double f = Math.max(0, Math.min(1, (Math.sqrt(nearest) - SITE_FLAT) / SITE_BLEND));
        return f * f * (3 - 2 * f);
    }

    // ---------------------------------------------------------------- the floor

    /** How deep a trench is cut there (0 none .. 1 its bottom): along lines where a big, slow noise crosses 0. */
    public static double trench(double x, double z) {
        return trench(x, z, outOfSites(x, z));
    }

    private static double trench(double x, double z, double outOfSites) {
        double ridge = Math.abs(noise(x / 230.0, z / 230.0, 4) + 0.35 * noise(x / 61.0, z / 61.0, 7));
        double t = ridge < 0.14 ? 1 - ridge / 0.14 : 0;
        return t * t * (3 - 2 * t) * outOfHub(x, z) * outOfSites;
    }

    /** The sea floor's top at (x, z): the y of its last block of sand. */
    public static int floor(int x, int z) {
        double sites = outOfSites(x, z);
        double dunes = 2.2 * noise(x / 19.0, z / 19.0, 1) + 1.1 * noise(x / 7.0, z / 7.0, 2);
        double hills = (11 * noise(x / 130.0, z / 130.0, 3) + 4 * noise(x / 47.0, z / 47.0, 8)) * (0.35 + 0.65 * sites);
        double h = (dunes + hills) * outOfHub(x, z) - 30 * trench(x, z, sites);
        // (The middle a little dished, as a crater the ship lies in.)
        double d = Math.sqrt((double) x * x + (double) z * z);
        if (d < HUB) {
            h -= 1.5 * (1 - d / HUB);
        }
        return FLOOR + (int) Math.floor(h);
    }

    /** How tall a rock stands up out of the floor at (x, z) (blocks), 0 none: in clumps, not in the middle, the sites nor in trenches. */
    public static int rock(int x, int z) {
        double r = 0.75 * noise(x / 17.0, z / 17.0, 5) + 0.35 * noise(x / 5.0, z / 5.0, 6);
        double sites = outOfSites(x, z);
        double out = outOfHub(x, z) * (1 - trench(x, z, sites)) * sites;
        r *= out;
        if (r < 0.42) {
            return 0;
        }
        return 1 + (int) ((r - 0.42) / 0.5 * 20);
    }

    /** The top of what stands at (x, z) (a rock's, else the floor's): where things are set down. */
    public static int top(int x, int z) {
        return floor(x, z) + rock(x, z);
    }

    /** Whether a place is sand to set things on (no rock). */
    public static boolean sand(int x, int z) {
        return rock(x, z) == 0;
    }
}
