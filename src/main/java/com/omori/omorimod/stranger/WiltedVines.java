package com.omori.omorimod.stranger;

import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.WiltedVinesPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's FLOWER CROWN (the user's name for it; in the mod it comes from: WILTED VINES), 2026-12-27: "las vines que
 * salen de esa skill modelo de cubos con los pinchos en sprite normal. estas vines primero marcaran con un hilo rojo
 * parpadeando hacia donde van a salir y despues saldran superapido empalando a esa posicion, estas ignoraran iframes y
 * seguiran haciendo daño mientras se retraen desde donde salieron". Changed the same day: "que las vines mejor salgan
 * todas disparadas desde basil y salgan menos y sean mas lentas pero salgan con timings diferentes apuntando hacia omori
 * con ligeros offsets en la punteria".
 * <p>
 * The server keeps them and does their harm; each client draws them from the same times (client/stranger/VinesRenderer).
 * STRANGER stands and shoots them out of itself one after another (StrangerBrain), each at where OMORI is then (one in
 * three at where it is going), a little off. A vine: the thread blinks from where it comes out to where it goes
 * (TELEGRAPH), it shoots out (SPEED), stays stuck (HOLD) and is drawn back into where it came from (BACK). Each hurts
 * someone once on its way out and once more on its way back, but, the user's ("mejor que las vines no ignoren
 * iframes"), never one in their hurt cooldown: it hurts them once that is over, if it is still on them then.
 * <p>
 * Dry ({@link Vine#dry}; its second phase, the user, 2026-12-28: "una version con las plantas secas [...] mas difficiles
 * y desordenados"): more of them, in bursts, some out of the boards about OMORI; a shorter thread; and, instead of
 * drawing back, each one snaps where it ends after a moment, its splinters hurting whom they are by. Later the same day:
 * "que en la fase 2 las vines secas sean un 50% mas lentas en crecer una vez ya han aparecido y un 50% mas lentas tambien
 * en desacerse" (read as half the speed: twice as long growing out of the thread's mark, twice as long coming apart).
 */
public final class WiltedVines {

    /** Ticks: the thread alone; stuck there (longer than the hurt cooldown, so that drawn back it can hurt again). */
    public static final int TELEGRAPH = 16, HOLD = 12;
    /** Blocks a tick: shooting out; drawn back. */
    public static final double SPEED = 0.75, BACK = 1.0;
    /** As many a call; ticks from one to the next: APART and up to APART_MORE - 1 more. */
    public static final int LEAST = 9, MOST = 14, APART = 3, APART_MORE = 6;
    /**
     * Dry: the thread (the user's: twice the 11 it had, so they come out at half the pace); stuck before it snaps; ticks
     * it is seen crumbling after (the user's: twice the 8 it had).
     */
    public static final int TELEGRAPH_DRY = 22, HOLD_DRY = 9, CRUMBLES = 16;
    /** Dry: times as long from one to the next as its bursts had them (the user's: twice). */
    public static final int SPACED_DRY = 2;
    /** Dry: blocks a tick shooting out (the user's: half the 1.05 it had; slower than a fresh one now). */
    public static final double SPEED_DRY = 0.525;
    /** Dry: as many a call (the user's: half the 14 to 20 it had). */
    public static final int LEAST_DRY = 7, MOST_DRY = 10;
    /** Dry: how near the end of one that snaps its splinters reach (blocks), and of a vine's hit what they take. */
    public static final double SNAP_REACH = 1.1;
    public static final float SNAP_SHARE = 0.75F;
    /** How near its way counts as struck (blocks, beyond the body's own box). */
    private static final double THICK = 0.2;
    /** Past where it aims, so that it goes through (blocks). */
    private static final double THROUGH = 0.9;
    /** How far off where it aims (a spread, blocks): sideways; up and down. */
    private static final double OFF = 0.35, OFF_UP = 0.3, OFF_DRY = 0.55;
    /** Of the ones that lead OMORI: by as far as it goes while the thread shows, at most this far (blocks). */
    private static final double LEAD_FAR = 2.5;

    /**
     * One vine: out of {@code from} to {@code to} the crooked way of its {@code seed} (VineShape), {@code delay} ticks
     * after it is called its thread shows, {@code telegraph} ticks the thread alone; {@code dry}: of its second phase.
     */
    public record Vine(Vec3 from, Vec3 to, int delay, int seed, boolean dry, int telegraph, VineShape shape) {

        public Vine(Vec3 from, Vec3 to, int delay, int seed) {
            this(from, to, delay, seed, false);
        }

        public Vine(Vec3 from, Vec3 to, int delay, int seed, boolean dry) {
            this(from, to, delay, seed, dry, dry ? TELEGRAPH_DRY : TELEGRAPH);
        }

        public Vine(Vec3 from, Vec3 to, int delay, int seed, boolean dry, int telegraph) {
            this(from, to, delay, seed, dry, telegraph, VineShape.of(from, to, seed, dry));
        }

        /** Ticks it takes shooting out. */
        public int extend() {
            return Math.max(2, Mth.ceil(shape.length / (dry ? SPEED_DRY : SPEED)));
        }

        /** Ticks it stays stuck. */
        public int hold() {
            return dry ? HOLD_DRY : HOLD;
        }

        /** Ticks it takes being drawn back (a dry one: crumbling after it snaps). */
        public int retract() {
            return dry ? CRUMBLES : Math.max(2, Mth.ceil(shape.length / BACK));
        }

        /** Ticks from its thread showing to its end. */
        public int life() {
            return telegraph() + extend() + hold() + retract();
        }

        /** Ticks from its thread showing to its snapping (a dry one). */
        public int snapsAt() {
            return telegraph() + extend() + hold();
        }

        /**
         * How many blocks of it are out {@code age} ticks after its own start: 0 while only the thread shows, and once
         * gone (a dry one gone as it snaps: its pieces only seen).
         */
        public double out(float age) {
            float t = age - telegraph();
            int extend = extend(), hold = hold(), back = dry ? 0 : retract();
            if (t < 0 || t >= extend + hold + back) {
                return 0;
            }
            float out = t < extend ? (t + 1) / extend : t < extend + hold ? 1 : 1 - (t - extend - hold + 1) / back;
            return shape.length * Mth.clamp(out, 0, 1);
        }
    }

    private static final class Volley {
        final long start;
        final List<Vine> vines;
        /** Whom each has struck: bit 0 on the way out, bit 1 on the way back, bit 2 its splinters. */
        final Map<UUID, int[]> struck = new HashMap<>();

        Volley(long start, List<Vine> vines) {
            this.start = start;
            this.vines = vines;
        }
    }

    private final List<Volley> volleys = new ArrayList<>();

    /** Whether there is any of them left. */
    public boolean any() {
        return !volleys.isEmpty();
    }

    /** For tests: each vine there is now, and the tick its volley began. */
    public Map<Vine, Long> liveForTests() {
        Map<Vine, Long> live = new LinkedHashMap<>();
        volleys.forEach(v -> v.vines.forEach(vine -> live.put(vine, v.start)));
        return live;
    }

    /** STRANGER calls them up (before the first of them shoots). */
    public void calls(StrangerPlayer stranger) {
        stranger.level().playSound(null, stranger.getX(), stranger.getY() + 1, stranger.getZ(),
                SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        com.omori.omorimod.OmoriMod.MOD_ID, "blackspace.se.se_bs_scare2")), SoundSource.HOSTILE, 0.9F, 0.5F);
    }

    /** These {@code vines} from now on (and every client on the level told to draw them). */
    public void cast(StrangerPlayer stranger, List<Vine> vines) {
        volleys.add(new Volley(stranger.level().getGameTime(), vines));
        PacketDistributor.sendToPlayersInDimension(stranger.serverLevel(), new WiltedVinesPayload(vines));
    }

    /** Every tick of the fight: the ones out strike whom they touch. */
    public void tick(StrangerPlayer stranger, List<ServerPlayer> targets) {
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        volleys.removeIf(volley -> volley.vines.stream().allMatch(vine -> now - volley.start - vine.delay() >= vine.life()));
        for (Volley volley : volleys) {
            for (int i = 0; i < volley.vines.size(); i++) {
                Vine vine = volley.vines.get(i);
                long age = now - volley.start - vine.delay();
                if (vine.dry() && age == vine.snapsAt()) {
                    snap(stranger, targets, volley, i, vine);
                    continue;
                }
                double out = vine.out(age);
                if (out <= 0) {
                    continue;
                }
                if (age == vine.telegraph()) {
                    level.playSound(null, vine.from().x, vine.from().y, vine.from().z, SoundEvents.TRIDENT_THROW.value(),
                            SoundSource.HOSTILE, 0.35F, 0.55F + level.random.nextFloat() * 0.2F);
                    if (vine.dry()) {
                        level.playSound(null, vine.from().x, vine.from().y, vine.from().z, SoundEvents.BAMBOO_BREAK,
                                SoundSource.HOSTILE, 0.5F, 0.55F + level.random.nextFloat() * 0.2F);
                    }
                }
                int phase = age - vine.telegraph() < vine.extend() + vine.hold() ? 1 : 2;
                for (ServerPlayer target : targets) {
                    int[] struck = volley.struck.computeIfAbsent(target.getUUID(), u -> new int[volley.vines.size()]);
                    if ((struck[i] & phase) != 0 || !touches(target, vine, out)) {
                        continue;
                    }
                    if (target.hurt(OmoriDamageTypes.wiltedVines(stranger), StrangerFight.hitOf(StrangerSheets.VINES, target, StrangerFight.VINE))) {
                        struck[i] |= phase;
                        StrangerFight.bleed(target, stranger, bleeds());
                        level.playSound(null, target.getX(), target.getY() + 1, target.getZ(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                                SoundSource.HOSTILE, 0.8F, 0.6F);
                    }
                }
            }
        }
    }

    /** How long one they have struck bleeds. */
    private static int bleeds() {
        return StrangerFight.rules().lasts(StrangerSheets.VINES, StrangerFight.BLEEDS);
    }

    /** A dry one breaks where it ends: its splinters into whom they are by. */
    private void snap(StrangerPlayer stranger, List<ServerPlayer> targets, Volley volley, int i, Vine vine) {
        ServerLevel level = stranger.serverLevel();
        Vec3 tip = vine.to();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()), tip.x, tip.y, tip.z,
                28, 0.4, 0.3, 0.4, 0.12);
        level.playSound(null, tip.x, tip.y, tip.z, SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 0.7F,
                1.3F + level.random.nextFloat() * 0.4F);
        level.playSound(null, tip.x, tip.y, tip.z, SoundEvents.BAMBOO_BREAK, SoundSource.HOSTILE, 0.8F, 0.7F);
        for (ServerPlayer target : targets) {
            int[] struck = volley.struck.computeIfAbsent(target.getUUID(), u -> new int[volley.vines.size()]);
            if ((struck[i] & 4) != 0 || target.getBoundingBox().distanceToSqr(tip) > SNAP_REACH * SNAP_REACH) {
                continue;
            }
            if (target.hurt(OmoriDamageTypes.wiltedVines(stranger), StrangerFight.hitOf(StrangerSheets.VINES, target, StrangerFight.VINE * SNAP_SHARE))) {
                struck[i] |= 4;
                StrangerFight.bleed(target, stranger, bleeds());
            }
        }
    }

    /** Whether {@code vine}, grown {@code out} blocks, goes through {@code whom} (VineShape#touches). */
    public static boolean touches(ServerPlayer whom, Vine vine, double out) {
        AABB box = whom.getBoundingBox().inflate(THICK);
        return vine.shape().touches(box, out);
    }

    /** All of them gone at once (the fight over, or begun again). */
    public void clear(ServerLevel level) {
        if (!volleys.isEmpty()) {
            volleys.clear();
            PacketDistributor.sendToPlayersInDimension(level, new WiltedVinesPayload(List.of()));
        }
    }

    /**
     * One shot out of STRANGER (its feet at {@code body}) after the one whose feet are at {@code feet}, moving {@code going}
     * a tick: out of its body at the middle of that one (where it is, or, {@code leads}, where it will be if it keeps on),
     * a little off, and on past it; never into the boards at {@code floor}.
     */
    public static Vine aimed(Vec3 body, Vec3 feet, Vec3 going, boolean leads, double floor, RandomSource random) {
        int thread = StrangerFight.rules().warning(StrangerSheets.VINES, TELEGRAPH);
        Vec3 from = out(body, random);
        Vec3 to = through(from, feet, going, leads, floor, thread, OFF, random);
        return new Vine(from, to, 0, random.nextInt(), false, thread);
    }

    /** A dry one: the same, or, {@code rooted}, out of the boards a few blocks about that one (the arena's ground). */
    public static Vine aimedDry(Vec3 body, Vec3 feet, Vec3 going, boolean leads, boolean rooted, double floor, StrangerArena arena,
                                RandomSource random) {
        Vec3 from = null;
        for (int tries = 0; rooted && from == null && tries < 6; tries++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 2.2 + random.nextDouble() * 2.6;
            double x = feet.x + Math.cos(angle) * far, z = feet.z + Math.sin(angle) * far;
            double ground = arena.holds(x, z, 0.4) ? arena.ground(x, z, feet.y) : Double.NaN;
            if (!Double.isNaN(ground) && Math.abs(ground - feet.y) < 2) {
                from = new Vec3(x, ground + 0.05, z);
            }
        }
        if (from == null) {
            from = out(body, random);
        }
        int thread = StrangerFight.rules().warning(StrangerSheets.VINES, TELEGRAPH_DRY);
        Vec3 to = through(from, feet, going, leads, floor, thread, OFF_DRY, random);
        return new Vine(from, to, 0, random.nextInt(), true, thread);
    }

    /** A spot on STRANGER's body it comes out of. */
    private static Vec3 out(Vec3 body, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2, r = 0.2 + random.nextDouble() * 0.25;
        return body.add(Math.cos(angle) * r, 0.6 + random.nextDouble(), Math.sin(angle) * r);
    }

    /** Where it goes: through the middle of the one it is after, a little off, never into the boards. */
    private static Vec3 through(Vec3 from, Vec3 feet, Vec3 going, boolean leads, double floor, int thread, double off,
                                RandomSource random) {
        Vec3 ahead = leads ? new Vec3(going.x, 0, going.z).scale(thread) : Vec3.ZERO;
        if (ahead.length() > LEAD_FAR) {
            ahead = ahead.normalize().scale(LEAD_FAR);
        }
        Vec3 at = feet.add(ahead).add(random.nextGaussian() * off, 0.95 + random.nextGaussian() * OFF_UP, random.nextGaussian() * off);
        Vec3 to = at.add(at.subtract(from).normalize().scale(THROUGH));
        if (to.y < floor + 0.15) {
            to = new Vec3(to.x, floor + 0.15, to.z);
        }
        return to;
    }
}
