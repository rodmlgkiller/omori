package com.omori.omorimod.stranger;

import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.WiltedVinesPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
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
 */
public final class WiltedVines {

    /** Ticks: the thread alone; stuck there (longer than the hurt cooldown, so that drawn back it can hurt again). */
    public static final int TELEGRAPH = 16, HOLD = 12;
    /** Blocks a tick: shooting out; drawn back. */
    public static final double SPEED = 0.75, BACK = 1.0;
    /** As many a call; ticks from one to the next: APART and up to APART_MORE - 1 more. */
    public static final int LEAST = 9, MOST = 14, APART = 3, APART_MORE = 6;
    /** How near its way counts as struck (blocks, beyond the body's own box). */
    private static final double THICK = 0.2;
    /** Past where it aims, so that it goes through (blocks). */
    private static final double THROUGH = 0.9;
    /** How far off where it aims (a spread, blocks): sideways; up and down. */
    private static final double OFF = 0.35, OFF_UP = 0.3;
    /** Of the ones that lead OMORI: by as far as it goes while the thread shows, at most this far (blocks). */
    private static final double LEAD_FAR = 2.5;

    /**
     * One vine: out of {@code from} to {@code to} the crooked way of its {@code seed} (VineShape), {@code delay} ticks
     * after it is called its thread shows.
     */
    public record Vine(Vec3 from, Vec3 to, int delay, int seed, VineShape shape) {

        public Vine(Vec3 from, Vec3 to, int delay, int seed) {
            this(from, to, delay, seed, VineShape.of(from, to, seed));
        }

        /** Ticks it takes shooting out. */
        public int extend() {
            return Math.max(2, Mth.ceil(shape.length / SPEED));
        }

        /** Ticks it takes being drawn back. */
        public int retract() {
            return Math.max(2, Mth.ceil(shape.length / BACK));
        }

        /** Ticks from its thread showing to its end. */
        public int life() {
            return TELEGRAPH + extend() + HOLD + retract();
        }

        /** How many blocks of it are out {@code age} ticks after its own start: 0 while only the thread shows, and once gone. */
        public double out(float age) {
            float t = age - TELEGRAPH;
            int extend = extend(), retract = retract();
            if (t < 0 || t >= extend + HOLD + retract) {
                return 0;
            }
            float out = t < extend ? (t + 1) / extend : t < extend + HOLD ? 1 : 1 - (t - extend - HOLD + 1) / retract;
            return shape.length * Mth.clamp(out, 0, 1);
        }
    }

    private static final class Volley {
        final long start;
        final List<Vine> vines;
        /** Whom each has struck: bit 0 on the way out, bit 1 on the way back. */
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
                double out = vine.out(age);
                if (out <= 0) {
                    continue;
                }
                if (age == TELEGRAPH) {
                    level.playSound(null, vine.from().x, vine.from().y, vine.from().z, SoundEvents.TRIDENT_THROW.value(),
                            SoundSource.HOSTILE, 0.35F, 0.55F + level.random.nextFloat() * 0.2F);
                }
                int phase = age - TELEGRAPH < vine.extend() + HOLD ? 1 : 2;
                for (ServerPlayer target : targets) {
                    int[] struck = volley.struck.computeIfAbsent(target.getUUID(), u -> new int[volley.vines.size()]);
                    if ((struck[i] & phase) != 0 || !touches(target, vine, out)) {
                        continue;
                    }
                    if (target.hurt(OmoriDamageTypes.wiltedVines(stranger), StrangerFight.hitOn(target, StrangerFight.VINE))) {
                        struck[i] |= phase;
                        StrangerFight.bleed(target, stranger);
                        level.playSound(null, target.getX(), target.getY() + 1, target.getZ(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                                SoundSource.HOSTILE, 0.8F, 0.6F);
                    }
                }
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
        double angle = random.nextDouble() * Math.PI * 2, r = 0.2 + random.nextDouble() * 0.25;
        Vec3 from = body.add(Math.cos(angle) * r, 0.6 + random.nextDouble(), Math.sin(angle) * r);
        Vec3 ahead = leads ? new Vec3(going.x, 0, going.z).scale(TELEGRAPH) : Vec3.ZERO;
        if (ahead.length() > LEAD_FAR) {
            ahead = ahead.normalize().scale(LEAD_FAR);
        }
        Vec3 at = feet.add(ahead).add(random.nextGaussian() * OFF, 0.95 + random.nextGaussian() * OFF_UP, random.nextGaussian() * OFF);
        Vec3 to = at.add(at.subtract(from).normalize().scale(THROUGH));
        if (to.y < floor + 0.15) {
            to = new Vec3(to.x, floor + 0.15, to.z);
        }
        return new Vine(from, to, 0, random.nextInt());
    }
}
