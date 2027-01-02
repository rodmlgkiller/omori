package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.TulipsPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.DustParticleOptions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's TULIPS (the user, 2026-12-28): "que stranger tenga otra habilidad base que hara crecer una fila de tulipanes,
 * ya sea a lo largo o a lo ancho que empezara en un borde del escenario pero se desplazara enterrandose y reemergiendo una
 * y otra vez hasta llegar al otro lado del escenario, esta tambien debera tener indicadores rojos como los cactus al
 * salir, y adapta esta habilidad para que funcione fuera del escenario en el caso del spawn egg".
 * <p>
 * It turns the way they will go and sweeps a hand that way (client/StrangerSweepPose). The first row is marked red at one
 * edge, as its cacti are, and bursts out of the boards; it stands a moment, goes under, and comes up a hop further on, its
 * mark shown as the row before rises, and so to the other edge: along the stage or across it, from either end. Out of its
 * egg, the same over a square of ground round it reaching past whom it is after, each tulip at its ground's height. Each
 * time a row comes up it strikes once whom it comes up under, or who walks into it, tossing them up a little: jumping
 * over it, or letting it go by, is safe.
 * <p>
 * The server keeps them and does their harm; each client draws them from the same times (client/stranger/TulipsRenderer).
 * <p>
 * Dry (its second phase, the user, 2026-12-28: harder and more disorderly): two calls crossing each other, their rows
 * jumping at uneven times and lengths, now and then back, with a hole or two in them that moves from row to row.
 */
public final class Tulips {

    /** Ticks: the first row marked before it comes up; from one row to the next; coming up; standing; going under. */
    public static final int MARKS = 20, EVERY = 12, RISES = 3, STANDS = 7, SINKS = 4;
    /**
     * Blocks from one row to the next: this and up to that much more, uneven so no spot is left between them for good
     * (the last against the far edge).
     */
    public static final double HOP = 1.7, HOP_MORE = 0.6;
    /** Blocks between a tulip and the next in a row (at most: they are spread over its whole width). */
    public static final double APART = 0.75;
    /** Blocks: how near a tulip's stem a body is struck (across); feet higher over its ground than this are clear of it. */
    public static final double NEAR = 0.6, OVER = 0.75;
    /** How far in from its field's edges the first and last rows are, and the ends of each. */
    private static final double IN = 0.5;
    /** Dry: ticks from one row to the next, at least and that much more; blocks from one to the next, and back. */
    public static final int EVERY_DRY = 8, EVERY_DRY_MORE = 10;
    private static final double HOP_DRY = 1.3, HOP_DRY_MORE = 1.6, BACK = 0.9, BACK_MORE = 0.9;
    private static final float BACKS = 0.22F;

    /** One row: the age (ticks after the call) it comes up at, its tulips' feet. */
    public record Row(int at, List<Vec3> tulips) {
    }

    /** One call: the way the rows go (flat, along x or z), a seed for their look, the rows in turn; dry ones. */
    public record Cast(Vec3 way, int seed, List<Row> rows, boolean dry) {

        public Cast(Vec3 way, int seed, List<Row> rows) {
            this(way, seed, rows, false);
        }

        /** Ticks after the call by which the last is gone. */
        public int life() {
            return rows.isEmpty() ? 0 : rows.getLast().at + RISES + STANDS + SINKS + 1;
        }

        /** The age from which row {@code k}'s red mark shows: as the row before comes up (the first: at once). */
        public int markFrom(int k) {
            return k == 0 ? 0 : rows.get(k - 1).at;
        }
    }

    private static final class Standing {
        final long start;
        final Cast cast;
        /** Who has been struck by which rows. */
        final Map<UUID, java.util.BitSet> struck = new HashMap<>();

        Standing(long start, Cast cast) {
            this.start = start;
            this.cast = cast;
        }
    }

    private final List<Standing> up = new ArrayList<>();

    /** Whether any of a call's rows is still to come up, out or going under. */
    public boolean any() {
        return !up.isEmpty();
    }

    /** For tests: the last call's, or null with none standing. */
    @Nullable
    public Cast last() {
        return up.isEmpty() ? null : up.getLast().cast;
    }

    /** For tests: the calls standing. */
    public List<Cast> standingForTests() {
        return up.stream().map(s -> s.cast).toList();
    }

    /** For tests: how many ticks old the last call is. */
    public long age(ServerLevel level) {

        return up.isEmpty() ? -1 : level.getGameTime() - up.getLast().start;
    }

    /** How far out of the ground row {@code row} is {@code age} ticks after the call: 0 under, 1 standing. */
    public static float grown(Row row, float age) {
        float t = age - row.at;
        if (t <= 0 || t >= RISES + STANDS + SINKS) {
            return 0;
        }
        if (t < RISES) {
            return t / RISES;
        }
        return t < RISES + STANDS ? 1 : 1 - (t - RISES - STANDS) / SINKS;
    }

    /**
     * A call from STRANGER at {@code stranger} after one at {@code target}, over the arena's field: along x or z, from one
     * side of it or the other.
     */
    public static Cast aim(Vec3 stranger, Vec3 target, StrangerArena arena, RandomSource random) {
        double floor = arena.ground(stranger.x, stranger.z, stranger.y);
        Vec3 middle = new Vec3(stranger.x, Double.isNaN(floor) ? stranger.y : floor, stranger.z);
        AABB field = arena.field(middle, target.subtract(stranger).horizontalDistance() + 4);
        boolean alongX = random.nextBoolean(), forward = random.nextBoolean();
        double sign = forward ? 1 : -1;
        Vec3 way = alongX ? new Vec3(sign, 0, 0) : new Vec3(0, 0, sign);
        double length = (alongX ? field.getXsize() : field.getZsize()) - 2 * IN, width = (alongX ? field.getZsize() : field.getXsize()) - 2 * IN;
        // How far along each row is: a hop at a time, stretched to end against the far edge.
        int hops = Math.max(1, (int) Math.round(length / (HOP + HOP_MORE / 2)));
        double[] hop = new double[hops];
        double sum = 0;
        for (int i = 0; i < hops; i++) {
            hop[i] = HOP + random.nextDouble() * HOP_MORE;
            sum += hop[i];
        }
        double[] far = new double[hops + 1];
        for (int i = 0; i < hops; i++) {
            far[i + 1] = far[i] + hop[i] * length / sum;
        }
        int[] comes = new int[far.length];
        for (int k = 0; k < far.length; k++) {
            comes[k] = seen(MARKS + k * EVERY);
        }
        return new Cast(way, random.nextInt(), rows(middle, field, alongX, forward, far, comes, false, arena, random));
    }

    /**
     * Its second phase's: the same along x or z (as said), from either side, but its rows at uneven times and lengths,
     * now and then back, with holes; the first marked {@code delay} ticks later.
     */
    public static Cast aimDry(Vec3 stranger, Vec3 target, StrangerArena arena, RandomSource random, boolean alongX, int delay) {
        double floor = arena.ground(stranger.x, stranger.z, stranger.y);
        Vec3 middle = new Vec3(stranger.x, Double.isNaN(floor) ? stranger.y : floor, stranger.z);
        AABB field = arena.field(middle, target.subtract(stranger).horizontalDistance() + 4);
        boolean forward = random.nextBoolean();
        Vec3 way = alongX ? new Vec3(forward ? 1 : -1, 0, 0) : new Vec3(0, 0, forward ? 1 : -1);
        double length = (alongX ? field.getXsize() : field.getZsize()) - 2 * IN;
        List<Double> alongs = new ArrayList<>(List.of(0.0));
        double on = 0;
        boolean back = true;
        while (on < length - 0.6 && alongs.size() < 24) {
            if (!back && on > 2.2 && random.nextFloat() < BACKS) {
                on -= BACK + random.nextDouble() * BACK_MORE;
                back = true;
            } else {
                on += HOP_DRY + random.nextDouble() * HOP_DRY_MORE;
                back = false;
            }
            alongs.add(Math.min(on, length));
        }
        double[] far = alongs.stream().mapToDouble(Double::doubleValue).toArray();
        int[] comes = new int[far.length];
        comes[0] = MARKS + delay;
        for (int k = 1; k < far.length; k++) {
            comes[k] = comes[k - 1] + EVERY_DRY + random.nextInt(EVERY_DRY_MORE + 1);
        }
        for (int k = 0; k < far.length; k++) {
            comes[k] = seen(comes[k]);
        }
        return new Cast(way, random.nextInt(), rows(middle, field, alongX, forward, far, comes, true, arena, random), true);
    }

    /**
     * When a row comes up, {@code comes} ticks after the call as it comes: each of them is marked as the one before comes up,
     * so seen for longer, or for less, the whole of it goes by as much slower, or faster.
     */
    private static int seen(int comes) {
        return StrangerFight.rules().warning(StrangerSheets.TULIPS, comes);
    }

    /** The rows over {@code field}: row {@code k} {@code far[k]} along it, coming up at {@code comes[k]}; holes in dry ones. */
    private static List<Row> rows(Vec3 middle, AABB field, boolean alongX, boolean forward, double[] far, int[] comes, boolean holes,
                                  StrangerArena arena, RandomSource random) {
        double sign = forward ? 1 : -1;
        double length = (alongX ? field.getXsize() : field.getZsize()) - 2 * IN, width = (alongX ? field.getZsize() : field.getXsize()) - 2 * IN;
        // The tulips' places: across the width, a little out of line, none past the edges.
        int lanes = Math.max(2, (int) Math.ceil(width / APART) + 1);
        double start = alongX ? (forward ? field.minX + IN : field.maxX - IN) : (forward ? field.minZ + IN : field.maxZ - IN);
        double side = (alongX ? field.minZ : field.minX) + IN;
        double[][] xs = new double[far.length][lanes], zs = new double[far.length][lanes];
        for (int k = 0; k < far.length; k++) {
            for (int j = 0; j < lanes; j++) {
                double along = start + sign * Mth.clamp(far[k] + (random.nextDouble() - 0.5) * 0.3, -0.3, length + 0.3);
                double across = side + Mth.clamp(j * width / (lanes - 1) + (random.nextDouble() - 0.5) * 0.24, -0.2, width + 0.2);
                xs[k][j] = alongX ? along : across;
                zs[k][j] = alongX ? across : along;
            }
        }
        // Their ground: from the row nearest the middle outward, each lane at the height it was at, one row before.
        int near = 0;
        for (int k = 1; k < far.length; k++) {
            if (Math.abs(start + sign * far[k] - (alongX ? middle.x : middle.z))
                    < Math.abs(start + sign * far[near] - (alongX ? middle.x : middle.z))) {
                near = k;
            }
        }
        Vec3[][] at = new Vec3[far.length][lanes];
        for (int j = 0; j < lanes; j++) {
            double height = middle.y;
            for (int k = near; k < far.length; k++) {
                height = place(at[k], j, xs[k][j], zs[k][j], height, arena);
            }
            height = at[near][j] != null ? at[near][j].y : middle.y;
            for (int k = near - 1; k >= 0; k--) {
                height = place(at[k], j, xs[k][j], zs[k][j], height, arena);
            }
        }
        List<Row> rows = new ArrayList<>(far.length);
        for (int k = 0; k < far.length; k++) {
            // (A dry row's hole or two: two lanes wide each, somewhere else from one row to the next.)
            java.util.BitSet missing = new java.util.BitSet();
            for (int hole = holes && lanes > 6 ? random.nextInt(3) : 0; hole > 0; hole--) {
                int lane = random.nextInt(lanes - 1);
                missing.set(lane, lane + 2);
            }
            List<Vec3> tulips = new ArrayList<>(lanes);
            for (int j = 0; j < lanes; j++) {
                if (at[k][j] != null && !missing.get(j)) {
                    tulips.add(at[k][j]);
                }
            }
            rows.add(new Row(comes[k], tulips));
        }
        return rows;
    }

    /** A tulip of lane {@code j} at (x, z) on the ground there about {@code height}, if any; the height to go on from. */
    private static double place(Vec3[] row, int j, double x, double z, double height, StrangerArena arena) {
        double y = arena.ground(x, z, height);
        if (Double.isNaN(y)) {
            return height;
        }
        row[j] = new Vec3(x, y, z);
        return y;
    }

    /** The call made (and every client on the level told to draw it). */
    public void cast(StrangerPlayer stranger, Cast cast) {
        up.add(new Standing(stranger.level().getGameTime(), cast));
        PacketDistributor.sendToPlayersInDimension(stranger.serverLevel(), new TulipsPayload(cast));
        play(stranger.serverLevel(), stranger.position(), "blackspace.se.se_tree_rustle", 0.8F, cast.dry ? 0.5F : 0.6F);
        if (cast.dry) {
            play(stranger.serverLevel(), stranger.position(), "whitespace.mess_paper", 1.0F, 0.8F);
        }
    }

    /** Whether feet at {@code feet} are under a tulip of {@code row}: near its stem, not clear over it. */
    public static boolean under(Vec3 feet, Row row) {
        for (Vec3 tulip : row.tulips) {
            if (feet.y < tulip.y + OVER && feet.y > tulip.y - 1.2 && Math.hypot(feet.x - tulip.x, feet.z - tulip.z) < NEAR) {
                return true;
            }
        }
        return false;
    }

    /** Every tick of the fight: the rows as they come up and go under, and whom they strike. */
    public void tick(StrangerPlayer stranger, List<ServerPlayer> targets) {
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        up.removeIf(s -> now - s.start >= s.cast.life());
        for (Standing s : up) {
            long age = now - s.start;
            for (int k = 0; k < s.cast.rows.size(); k++) {
                Row row = s.cast.rows.get(k);
                if (row.tulips.isEmpty()) {
                    continue;
                }
                if (age == row.at || age == row.at + RISES + STANDS) {
                    Vec3 middle = row.tulips.get(row.tulips.size() / 2);
                    if (age == row.at) {
                        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.0F,
                                0.6F + level.random.nextFloat() * 0.25F);
                        play(level, middle, "blackspace.se.se_tree_rustle", 0.45F, 1.4F);
                    } else {
                        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 0.5F, 0.6F);
                    }
                }
                if (grown(row, age) <= 0.45F) {
                    continue;
                }
                for (ServerPlayer target : targets) {
                    java.util.BitSet rows = s.struck.computeIfAbsent(target.getUUID(), id -> new java.util.BitSet());
                    if (rows.get(k) || !under(target.position(), row)) {
                        continue;
                    }
                    if (target.hurt(OmoriDamageTypes.tulips(stranger), StrangerFight.hitOf(StrangerSheets.TULIPS, target, StrangerFight.TULIPS))) {
                        rows.set(k);
                        target.setDeltaMovement(s.cast.way.x * 0.15, 0.32, s.cast.way.z * 0.15);
                        target.hurtMarked = true;
                        level.playSound(null, target.getX(), target.getY() + 1, target.getZ(), SoundEvents.AZALEA_LEAVES_BREAK,
                                SoundSource.HOSTILE, 1.0F, 0.8F);
                        Vector3f petals = s.cast.dry ? new Vector3f(0.55F, 0.42F, 0.24F) : new Vector3f(0.94F, 0.93F, 0.9F);
                        level.sendParticles(new DustParticleOptions(petals, 1.3F), target.getX(), target.getY() + 0.5,
                                target.getZ(), 12, 0.35, 0.3, 0.35, 0.05);

                    }
                }
            }
        }
    }

    /** All of them gone at once (the fight over, or begun again). */
    public void clear(ServerLevel level) {
        if (!up.isEmpty()) {
            up.clear();
            PacketDistributor.sendToPlayersInDimension(level, new TulipsPayload(new Cast(Vec3.ZERO, 0, List.of())));
        }
    }

    private static void play(ServerLevel level, Vec3 at, String id, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z,
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)),
                SoundSource.HOSTILE, volume, Mth.clamp(pitch, 0.5F, 2));
    }
}
