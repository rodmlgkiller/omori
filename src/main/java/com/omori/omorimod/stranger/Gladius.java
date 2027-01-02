package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.GladiusPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.ParticleTypes;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * STRANGER's GLADIUS (the user, 2026-12-27): "basil apuñala el suelo y se marca un pasillo rojo hacia la direccion a la
 * que esta apuntando, rapidamente despues de eso salen creciendo del suelo en patrones irregulares y mas dispersos entre
 * si flores gladius rosas en modelo de cubos [...] incinadas hacia la direccion opuesta de stranger, como estacas de puas,
 * estas al golpear haran un daño considerable que ignorara armadura".
 * Later the same day: "las gladius deben salir bas y en patrones mas irregulares el pasillo rojo es solo orientativo de
 * por donde van a salir pero que se salgan del patron" (more of them, more irregular, out of the corridor's lines).
 * <p>
 * It raises the shears and drives them into the boards (STABS): a red corridor shows along where it looks; MARKED ticks
 * after, pink gladioli come out in a wave going away from it: in clumps and gaps, many beside the corridor and past its
 * end (it only shows roughly where), each leaning away from it; they stand a while as stakes and sink back. Each call strikes one once, whether as they come out or walked into afterwards, and
 * nothing of armor or DEFENSE takes any of it away (StrangerFight#hitThrough).
 * <p>
 * The server keeps them and does their harm; each client draws them from the same times (client/stranger/GladiusRenderer).
 * <p>
 * Dry (its second phase, the user, 2026-12-28: harder and more disorderly): the blade splits the floor into three jagged
 * cracks and their branches, marked red; dead gladioli out of them in no order; after a while each one snaps over and
 * falls flat some way, sweeping the floor, before it crumbles.
 */
public final class Gladius {

    /**
     * Ticks: the shears raised; the corridor marked alone; a flower coming up; standing; going back down. The user
     * (2026-12-27): "que el ataque de las gladius sea un 25% mas rapido": from 10, 14 and 4, and a wave of 0.4 a block.
     */
    public static final int STABS = 8, MARKED = 11, GROWS = 3, STANDS = 50, SINKS = 12;
    /** Dry: the cracks marked alone; standing; toppling; lying before they crumble. */
    public static final int MARKED_DRY = 10, STANDS_DRY = 22, TOPPLES = 6, LIES = 10;
    /** Ticks a block along the corridor its wave takes; how much each flower may lag behind it. */
    public static final double WAVE = 0.32;
    private static final int LAG = 6;
    /** Blocks: the corridor's length at most and its width. */
    public static final double LENGTH = 16, WIDTH = 2.8;
    /** How far off the corridor's line they may come up, and past its end; how near one another (blocks). */
    public static final double SPREAD = 3.2, PAST = 1.5, APART = 0.6;
    /** How near its stem counts as struck (blocks, beyond the body's own box): its blossoms and leaves round it. */
    private static final double THICK = 0.22;

    /** One flower: its foot on the boards, when it comes up (ticks after the call), how big, its seed. */
    public record Flower(Vec3 at, int delay, float size, int seed) {
    }

    /**
     * One call: STRANGER's feet then, the way the corridor goes (flat), how long, its flowers; dry: its cracks too; the
     * ticks it is marked alone, and those its flowers stand.
     */
    public record Cast(Vec3 feet, Vec3 way, double length, List<Flower> flowers, boolean dry, List<List<Vec3>> cracks, int marked, int stands) {

        public Cast(Vec3 feet, Vec3 way, double length, List<Flower> flowers) {
            this(feet, way, length, flowers, false, List.of(), MARKED, STANDS);
        }

        /** Where the corridor starts: a step before its feet. */
        public Vec3 start() {
            return feet.add(way.scale(0.8));
        }

        /** Ticks after the call by which all of them are gone. */
        public int life() {
            return flowers.stream().mapToInt(Flower::delay).max().orElse(STABS + marked) + GROWS
                    + stands + (dry ? TOPPLES + LIES : SINKS);
        }
    }

    private static final class Standing {
        final long start;
        final Cast cast;
        final Set<UUID> struck = new HashSet<>();

        Standing(long start, Cast cast) {
            this.start = start;
            this.cast = cast;
        }
    }

    private final List<Standing> up = new ArrayList<>();

    /** Whether any of a call's is still marked, out or sinking. */
    public boolean any() {
        return !up.isEmpty();
    }

    /** For tests: the last call's, or null with none standing; how many ticks old it is. */
    @javax.annotation.Nullable
    public Cast lastForTests() {
        return up.isEmpty() ? null : up.get(up.size() - 1).cast;
    }

    public long ageForTests(ServerLevel level) {
        return up.isEmpty() ? -1 : level.getGameTime() - up.get(up.size() - 1).start;
    }


    /** How far out a flower is {@code age} ticks after the call: 0 not up (or gone), 1 standing. */
    public static double grown(Flower flower, float age) {
        return grown(flower, age, STANDS);
    }

    private static double grown(Flower flower, float age, int stands) {
        float t = age - flower.delay;
        if (t <= 0 || t >= GROWS + stands + SINKS) {
            return 0;
        }
        if (t < GROWS) {
            return t / GROWS;
        }
        return t < GROWS + stands ? 1 : 1 - (t - GROWS - stands) / SINKS;
    }

    /** The same for one of {@code cast}'s (a dry one stays whole till it crumbles). */
    public static double grown(Cast cast, Flower flower, float age) {
        if (!cast.dry) {
            return grown(flower, age, cast.stands);
        }
        float t = age - flower.delay;
        return t <= 0 || t >= GROWS + cast.stands + TOPPLES + LIES ? 0 : Math.min(1, t / GROWS);
    }

    /** The way its stem leans {@code age} ticks after the call: a dry one toppling over at its end, some way of its own. */
    public static Vec3 lean(Cast cast, Flower flower, float age) {
        Vec3 lean = lean(cast, flower);
        float t = age - flower.delay - GROWS - cast.stands;
        if (!cast.dry || t <= 0) {
            return lean;
        }
        double k = Math.min(1, t / TOPPLES);
        k *= k;
        double angle = RandomSource.create(flower.seed * 29L + 7).nextDouble() * Math.PI * 2;
        Vec3 down = new Vec3(Math.cos(angle), 0.08, Math.sin(angle)).normalize();
        return lean.scale(1 - k).add(down.scale(k)).normalize();
    }

    /** The way the stem of {@code flower} leans (from {@code cast}'s STRANGER: away from it, a little to a side). */
    public static Vec3 lean(Cast cast, Flower flower) {
        Vec3 away = flower.at.subtract(cast.feet).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? cast.way : away.normalize();
        RandomSource random = RandomSource.create(flower.seed * 17L + 3);
        double tilt = 0.35 + random.nextDouble() * 0.6, turn = (random.nextDouble() - 0.5) * 0.9;
        double cos = Math.cos(turn), sin = Math.sin(turn);
        Vec3 flat = new Vec3(away.x * cos - away.z * sin, 0, away.x * sin + away.z * cos);
        return flat.scale(Math.sin(tilt)).add(0, Math.cos(tilt), 0);
    }

    /** How long its stem is (blocks). */
    public static double height(Flower flower) {
        return 1.75 * flower.size;
    }

    /** The call: from {@code feet} along {@code toward} (flattened), on the boards or the ground ({@code arena}). */
    public static Cast aim(Vec3 feet, Vec3 toward, StrangerArena arena, RandomSource random) {
        Vec3 flat = new Vec3(toward.x, 0, toward.z);
        Vec3 way = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        double floor = arena.ground(feet.x, feet.z, feet.y);
        Vec3 foot = new Vec3(feet.x, Double.isNaN(floor) ? feet.y : floor, feet.z), side = new Vec3(-way.z, 0, way.x);
        Vec3 start = foot.add(way.scale(0.8));
        // As long as the boards (or the ground) go that way, at most LENGTH: its height followed, half a block at a time.
        List<Double> heights = new ArrayList<>(List.of(foot.y));
        double length = 0, height = foot.y;
        while (length < LENGTH) {
            Vec3 next = start.add(way.scale(length + 0.5));
            double ground = arena.holds(next.x, next.z, 0.3) ? arena.ground(next.x, next.z, height) : Double.NaN;
            if (Double.isNaN(ground)) {
                break;
            }
            height = ground;
            heights.add(height);
            length += 0.5;
        }
        length = Math.max(length, 2);
        int marked = StrangerFight.rules().warning(StrangerSheets.GLADIUS, MARKED);
        List<Flower> flowers = new ArrayList<>();
        // Clumps along the way, off its line to one side or the other, with gaps between them.
        for (double far = 0.3; far < length + PAST; far += 0.7 + random.nextDouble() * 1.1) {
            double off = random.nextGaussian() * 1.0;
            for (int i = 1 + random.nextInt(5); i > 0; i--) {
                double along = far + random.nextGaussian() * 0.55, aside = off + random.nextGaussian() * 0.6;
                grow(flowers, start, way, side, along, aside, foot, arena, heights, marked, random);
            }
        }
        // And strays, anywhere about it.
        for (int i = (int) (length * 0.6); i > 0; i--) {
            double along = random.nextDouble() * (length + PAST), aside = (random.nextDouble() - 0.5) * 2 * SPREAD;
            grow(flowers, start, way, side, along, aside, foot, arena, heights, marked, random);
        }
        return new Cast(foot, way, length, flowers, false, List.of(), marked, StrangerFight.rules().lasts(StrangerSheets.GLADIUS, STANDS));
    }

    /** A flower {@code along} the way from {@code start} and {@code aside} of it, if there is room for one. */
    private static void grow(List<Flower> flowers, Vec3 start, Vec3 way, Vec3 side, double along, double aside, Vec3 foot,
                             StrangerArena arena, List<Double> heights, int marked, RandomSource random) {
        Vec3 flat = start.add(way.scale(along)).add(side.scale(aside));
        if (along < 0 || Math.abs(aside) > SPREAD || !arena.holds(flat.x, flat.z, 0.25)
                || Math.hypot(flat.x - foot.x, flat.z - foot.z) < 1.1
                || flowers.stream().anyMatch(f -> Math.hypot(f.at.x - flat.x, f.at.z - flat.z) < APART)) {
            return;
        }
        double near = heights.get(Math.max(0, Math.min(heights.size() - 1, (int) Math.round(along / 0.5))));
        double ground = arena.ground(flat.x, flat.z, near);
        if (Double.isNaN(ground)) {
            return;
        }
        flowers.add(new Flower(new Vec3(flat.x, ground, flat.z), STABS + marked + (int) (along * WAVE) + random.nextInt(LAG),
                0.7F + random.nextFloat() * 0.65F, random.nextInt()));
    }

    /**
     * Its second phase's: from {@code feet} toward {@code toward}, three jagged cracks fanned out (and a branch or two off
     * them), dead gladioli along them coming up in no order.
     */
    public static Cast aimDry(Vec3 feet, Vec3 toward, StrangerArena arena, RandomSource random) {
        Vec3 flat = new Vec3(toward.x, 0, toward.z);
        Vec3 way = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        double floor = arena.ground(feet.x, feet.z, feet.y);
        Vec3 foot = new Vec3(feet.x, Double.isNaN(floor) ? feet.y : floor, feet.z), start = foot.add(way.scale(0.8));
        List<List<Vec3>> cracks = new ArrayList<>();
        for (double base : new double[]{-0.62, 0, 0.62}) {
            List<Vec3> crack = crack(start, way, base + (random.nextDouble() - 0.5) * 0.3, 11 + random.nextDouble() * 2.5, arena, random);
            if (crack.size() > 1) {
                cracks.add(crack);
            }
        }
        for (List<Vec3> crack : List.copyOf(cracks)) {
            if (crack.size() > 3 && random.nextBoolean()) {
                Vec3 from = crack.get(crack.size() / 2 - 1), to = from.subtract(start);
                double angle = Math.atan2(way.x * to.z - way.z * to.x, way.x * to.x + way.z * to.z)
                        + (random.nextBoolean() ? 1 : -1) * (0.8 + random.nextDouble() * 0.4);
                List<Vec3> branch = crack(from, way, angle, 3 + random.nextDouble() * 3, arena, random);
                if (branch.size() > 1) {
                    cracks.add(branch);
                }
            }
        }
        int marked = StrangerFight.rules().warning(StrangerSheets.GLADIUS, MARKED_DRY);
        List<Flower> flowers = new ArrayList<>();
        double longest = 2;
        for (List<Vec3> crack : cracks) {
            double along = 0, next = 0.4 + random.nextDouble() * 0.5;
            for (int i = 1; i < crack.size(); i++) {
                Vec3 a = crack.get(i - 1), b = crack.get(i);
                double piece = Math.hypot(b.x - a.x, b.z - a.z);
                while (next <= along + piece) {
                    Vec3 on = a.lerp(b, (next - along) / piece);
                    double x = on.x + random.nextGaussian() * 0.25, z = on.z + random.nextGaussian() * 0.25;
                    double far = Math.hypot(x - start.x, z - start.z);
                    double ground = arena.holds(x, z, 0.25) ? arena.ground(x, z, on.y) : Double.NaN;
                    if (!Double.isNaN(ground) && Math.hypot(x - foot.x, z - foot.z) >= 1.1
                            && flowers.stream().noneMatch(f -> Math.hypot(f.at.x - x, f.at.z - z) < APART * 0.9)) {
                        flowers.add(new Flower(new Vec3(x, ground, z), STABS + marked + (int) (far * 0.2) + random.nextInt(18),
                                0.6F + random.nextFloat() * 0.65F, random.nextInt()));
                    }
                    next += 0.55 + random.nextDouble() * 0.6;
                }
                along += piece;
            }
            longest = Math.max(longest, along);
        }
        return new Cast(foot, way, longest, flowers, true, cracks, marked, StrangerFight.rules().lasts(StrangerSheets.GLADIUS, STANDS_DRY));
    }

    /** A jagged crack on the floor from {@code from}, going about {@code angle} off {@code way}, {@code length} long at most. */
    private static List<Vec3> crack(Vec3 from, Vec3 way, double angle, double length, StrangerArena arena, RandomSource random) {
        List<Vec3> points = new ArrayList<>(List.of(from));
        Vec3 at = from;
        int zig = random.nextBoolean() ? 1 : -1;
        for (double gone = 0; gone < length; ) {
            double piece = 0.9 + random.nextDouble(), turned = angle + zig * (0.3 + random.nextDouble() * 0.5);
            zig = -zig;
            double cos = Math.cos(turned), sin = Math.sin(turned);
            Vec3 next = at.add((way.x * cos - way.z * sin) * piece, 0, (way.x * sin + way.z * cos) * piece);
            double ground = arena.holds(next.x, next.z, 0.3) ? arena.ground(next.x, next.z, at.y) : Double.NaN;
            if (Double.isNaN(ground)) {
                break;
            }
            at = new Vec3(next.x, ground, next.z);
            points.add(at);
            gone += piece;
        }
        return points;
    }

    /** The call made (and every client on the level told to draw it). */
    public void cast(StrangerPlayer stranger, Cast cast) {
        up.add(new Standing(stranger.level().getGameTime(), cast));
        PacketDistributor.sendToPlayersInDimension(stranger.serverLevel(), new GladiusPayload(cast));
    }

    /** Every tick of the fight: the blade into the boards, the flowers out of them, and whom they strike. */
    public void tick(StrangerPlayer stranger, List<ServerPlayer> targets) {
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        up.removeIf(s -> now - s.start >= s.cast.life());
        for (Standing s : up) {
            long age = now - s.start;
            if (age == STABS) {
                Vec3 blade = s.cast.start();
                play(level, blade, "skill.stab", 1.0F, 0.75F);
                play(level, blade, "blackspace.se.se_impact2", 0.6F, 0.7F);
                if (s.cast.dry) {
                    play(level, blade, "angry.crunch", 0.9F, 0.7F);
                }
                StrangerDust.burst(level, blade.x, blade.y + 0.04, blade.z, 0.15, 14);
            }
            for (int i = 0; i < s.cast.flowers.size(); i++) {
                Flower flower = s.cast.flowers.get(i);
                if (age == flower.delay) {
                    Vec3 at = flower.at;
                    if (i % 3 == 0) {
                        level.playSound(null, at.x, at.y, at.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 0.8F,
                                0.6F + level.random.nextFloat() * 0.3F);
                        play(level, at, "blackspace.se.se_tree_rustle", 0.35F, 1.3F);
                    }
                    StrangerDust.burst(level, at.x, at.y + 0.04, at.z, 0.12, 8);
                }
                if (s.cast.dry && age == flower.delay + GROWS + s.cast.stands && i % 2 == 0) {
                    level.playSound(null, flower.at.x, flower.at.y, flower.at.z, SoundEvents.BAMBOO_BREAK, SoundSource.HOSTILE, 0.7F,
                            0.6F + level.random.nextFloat() * 0.4F);
                }
                double grown = grown(s.cast, flower, age);
                if (grown <= 0) {
                    continue;
                }
                Vec3 tip = flower.at.add(lean(s.cast, flower, age).scale(height(flower) * grown));
                for (ServerPlayer target : targets) {
                    if (s.struck.contains(target.getUUID()) || !touches(target, flower.at, tip)) {
                        continue;
                    }
                    if (target.hurt(OmoriDamageTypes.gladius(stranger), StrangerFight.hitThrough(target, StrangerFight.GLADIUS
                            * StrangerFight.rules().power(StrangerSheets.GLADIUS)))) {
                        s.struck.add(target.getUUID());
                        level.playSound(null, target.getX(), target.getY() + 1, target.getZ(), SoundEvents.TRIDENT_HIT,
                                SoundSource.HOSTILE, 0.9F, 0.8F);
                        level.sendParticles(ParticleTypes.CHERRY_LEAVES, target.getX(), target.getY() + 1.2, target.getZ(), 12, 0.3, 0.4,
                                0.3, 0.02);
                    }
                }
            }
        }
    }

    /** Whether the stem from {@code foot} to {@code tip} goes through {@code whom} (or starts inside it). */
    public static boolean touches(ServerPlayer whom, Vec3 foot, Vec3 tip) {
        AABB box = whom.getBoundingBox().inflate(THICK);
        Vec3 up = foot.add(0, 0.05, 0);
        return box.contains(up) || box.contains(tip) || box.clip(up, tip).isPresent();
    }

    /** All of them gone at once (the fight over, or begun again). */
    public void clear(ServerLevel level) {
        if (!up.isEmpty()) {
            up.clear();
            PacketDistributor.sendToPlayersInDimension(level, new GladiusPayload(new Cast(Vec3.ZERO, Vec3.ZERO, 0, List.of())));
        }
    }

    private static void play(ServerLevel level, Vec3 at, String id, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z,
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)),
                SoundSource.HOSTILE, volume, Mth.clamp(pitch, 0.5F, 2));
    }
}
