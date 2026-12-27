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

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's FLOWER CROWN (the user's name for it; in the mod it comes from: WILTED VINES), 2026-12-27: "las vines que
 * salen de esa skill modelo de cubos con los pinchos en sprite normal. estas vines primero marcaran con un hilo rojo
 * parpadeando hacia donde van a salir y despues saldran superapido empalando a esa posicion, estas ignoraran iframes y
 * seguiran haciendo daño mientras se retraen desde donde salieron, saldran de 20-42 disparadas, seran un patron muy
 * dificil de esquivar".
 * <p>
 * The server keeps them and does their harm; each client draws them from the same times (client/stranger/VinesRenderer).
 * A vine: the thread blinks from where it will come out to where it goes (TELEGRAPH), it shoots out (EXTEND), stays
 * stuck (HOLD) and is drawn back into where it came from (RETRACT). Each hurts someone once on its way out and once
 * more on its way back, whatever their hurt cooldown (the damage type is in minecraft:bypasses_cooldown).
 */
public final class WiltedVines {

    /** Ticks: the thread alone; shooting out; stuck there; drawn back. */
    public static final int TELEGRAPH = 16, EXTEND = 3, HOLD = 8, RETRACT = 8, LIFE = TELEGRAPH + EXTEND + HOLD + RETRACT;
    /** As many at once, the user's: "saldran de 20-42 disparadas". */
    public static final int LEAST = 20, MOST = 42;
    /** How near its way counts as struck (blocks, beyond the body's own box). */
    private static final double THICK = 0.2;
    /** Past where it aims, so that it goes through (blocks). */
    private static final double THROUGH = 0.9;

    /**
     * One vine: out of {@code from} to {@code to} the crooked way of its {@code seed} (VineShape), {@code delay} ticks
     * after the cast its thread shows.
     */
    public record Vine(Vec3 from, Vec3 to, int delay, int seed, VineShape shape) {

        public Vine(Vec3 from, Vec3 to, int delay, int seed) {
            this(from, to, delay, seed, VineShape.of(from, to, seed));
        }

        /** How many blocks of it are out {@code age} ticks after its own start: 0 while only the thread shows, and once gone. */
        public double out(float age) {
            float t = age - TELEGRAPH;
            if (t < 0 || t >= EXTEND + HOLD + RETRACT) {
                return 0;
            }
            float out = t < EXTEND ? (t + 1) / EXTEND : t < EXTEND + HOLD ? 1 : 1 - (t - EXTEND - HOLD + 1) / RETRACT;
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

    /** Whether any vine of a volley's is still only marked (no new volley over it). */
    public boolean marking(long now) {
        return volleys.stream().anyMatch(v -> v.vines.stream().anyMatch(vine -> now - v.start - vine.delay() < TELEGRAPH));
    }

    /** Whether there is any of them left. */
    public boolean any() {
        return !volleys.isEmpty();
    }

    /** A volley: {@code vines} from now on (and every client on the level told to draw them). */
    public void cast(StrangerPlayer stranger, List<Vine> vines) {
        volleys.add(new Volley(stranger.level().getGameTime(), vines));
        ServerLevel level = stranger.serverLevel();
        PacketDistributor.sendToPlayersInDimension(level, new WiltedVinesPayload(vines));
        level.playSound(null, stranger.getX(), stranger.getY() + 1, stranger.getZ(),
                SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        com.omori.omorimod.OmoriMod.MOD_ID, "blackspace.se.se_bs_scare2")), SoundSource.HOSTILE, 0.9F, 0.5F);
    }

    /** Every tick of the fight: the ones out strike whom they touch. */
    public void tick(StrangerPlayer stranger, List<ServerPlayer> targets) {
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        volleys.removeIf(volley -> volley.vines.stream().allMatch(vine -> now - volley.start - vine.delay() >= LIFE));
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
                int phase = age - TELEGRAPH < EXTEND + HOLD ? 1 : 2;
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
     * A volley after {@code target} (its feet at {@code feet}, moving {@code going} a tick) on a floor at {@code floor}:
     * 20 to 42 vines. A third or so go for it: where it is, or where it will be if it keeps on, from the sides, from
     * over it, out of the floor under it; the rest cross the place about it, so there is little room to get out of the
     * way.
     */
    public static List<Vine> volley(Vec3 feet, Vec3 going, double floor, RandomSource random) {
        int count = LEAST + random.nextInt(MOST - LEAST + 1);
        int aimed = Math.max(7, count / 3);
        List<Vine> vines = new ArrayList<>(count);
        Vec3 ahead = new Vec3(going.x, 0, going.z).scale(TELEGRAPH + EXTEND);
        for (int i = 0; i < count; i++) {
            boolean after = i < aimed;
            Vec3 at;
            if (after) {
                Vec3 there = i % 2 == 0 ? feet : feet.add(ahead);
                at = there.add(random.nextGaussian() * 0.25, 0.5 + random.nextDouble() * 1.0, random.nextGaussian() * 0.25);
            } else {
                double angle = random.nextDouble() * Math.PI * 2, far = 1.5 + random.nextDouble() * 5.5;
                at = new Vec3(feet.x + Math.cos(angle) * far, floor + 0.3 + random.nextDouble() * 1.7, feet.z + Math.sin(angle) * far);
            }
            Vec3 from;
            // (Those after it come each in its own way; the others from the sides.)
            int way = after ? i % 4 : 0;
            if (way == 3) {
                // Out of the floor, straight up through where it was aimed.
                from = new Vec3(at.x, floor + 0.05, at.z);
                at = new Vec3(at.x, floor + 2.4, at.z);
            } else {
                double angle = random.nextDouble() * Math.PI * 2;
                double far = way == 2 ? 1 + random.nextDouble() * 2.5 : 8 + random.nextDouble() * 4;
                double high = way == 2 ? 6 + random.nextDouble() * 2 : 0.15 + random.nextDouble() * 3.6;
                from = new Vec3(at.x + Math.cos(angle) * far, floor + high, at.z + Math.sin(angle) * far);
            }
            Vec3 dir = at.subtract(from).normalize();
            Vec3 to = way == 3 ? at : at.add(dir.scale(THROUGH));
            // (Never into the boards.)
            if (to.y < floor + 0.15) {
                to = new Vec3(to.x, floor + 0.15, to.z);
            }
            int delay = after ? i * 22 / aimed + random.nextInt(3) : random.nextInt(20);
            vines.add(new Vine(from, to, delay, random.nextInt()));
        }
        return vines;
    }
}
