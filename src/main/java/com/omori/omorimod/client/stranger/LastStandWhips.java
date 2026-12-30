package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.client.CameraShake;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.stranger.StrangerArena;
import com.omori.omorimod.stranger.StrangerDust;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static com.omori.omorimod.client.stranger.LastStandDraw.argb;
import static com.omori.omorimod.client.stranger.LastStandDraw.ease;
import static com.omori.omorimod.client.stranger.LastStandDraw.hash;

/**
 * The tendrils STRANGER's SOMETHING whips the air with in its last stand (the user, 2026-12-30: "el ataque de los
 * tentaculos debe ser azotar al aire indiscriminadamente", with a drawing of someone out of whom many tentacles lash
 * every way as what is meant): each swung from one side to another, low over the boards or up in the air, one stroke
 * after another and none aimed at anyone, each piece of it lagging behind the one before, so that it curls as it is
 * swung and straightens with a crack as it stops. More of them and longer with each ring. Where one is at any tick is
 * worked out from that tick alone (and the attack's own beginning), the same for whoever sees it.
 *
 * <p>What they leave in the air: the sweep of each, pale, where it has just been; a crack where one snaps in the air;
 * splinters and dust where one comes down on the boards. And, when the server says one has struck someone, a tendril
 * across them as they are flung.
 */
final class LastStandWhips {

    /** How many there are by its third ring; how many of them are out from its first, and from its second. */
    static final int WHIPS = 16, FIRST = 7, SECOND = 11;
    /** Ticks a stroke takes, about, by ring (faster each: "con mas potencia"). */
    private static final float[] STROKE = {10.5F, 9.5F, 8.5F};
    /** Ticks each piece lags behind the one before. */
    private static final float LAG = 1.3F;
    /** Of its length, each of its four pieces. */
    private static final double[] PIECE = {0.27, 0.26, 0.25, 0.22};
    /** How high over the boards its hips are, down on its hands. */
    static final double HIPS = 0.45;
    /** The pale of what they leave in the air. */
    private static final int SWEEP = 0xEDE4F4;

    private LastStandWhips() {
    }

    // ---------------------------------------------------------------- where each is

    /** The ring it comes out at. */
    private static int born(int i) {
        return i < FIRST ? 0 : i < SECOND ? 1 : 2;
    }

    /** The tick of the attack it comes out at. */
    private static float start(long seed, int i) {
        return StrangerLastStand.from(born(i)) + hash(seed, i, 1) * 5;
    }

    /** How far the lashing reaches at that tick: its ring's radius, growing into the next as that begins. */
    private static double reach(float a) {
        double r0 = StrangerLastStand.radius(0), r1 = StrangerLastStand.radius(1), r2 = StrangerLastStand.radius(2);
        if (a < StrangerLastStand.SECOND) {
            return r0;
        }
        return a < StrangerLastStand.THIRD ? Mth.lerp(ease((a - StrangerLastStand.SECOND) / 8F), r0, r1)
                : Mth.lerp(ease((a - StrangerLastStand.THIRD) / 8F), r1, r2);
    }

    /** How long it is at that tick: coming out, and drawn back in as the attack ends. */
    private static double length(long seed, int i, float a) {
        float out = ease((a - start(seed, i)) / 5F) * (1 - ease((a - StrangerLastStand.ENDS) / 12F));
        return reach(a) * (0.7 + 0.35 * hash(seed, i, 9)) * out;
    }

    private static Vec3 root(int i) {
        return LastStandClient.center().add(Math.cos(i * 2.4) * 0.3, HIPS + 0.1 + 0.2 * ((i * 7) % 5) / 5.0, Math.sin(i * 2.4) * 0.3);
    }

    /**
     * Where it points {@code tau} ticks after it came out (at the attack's tick {@code born}): the way round (radians) and
     * how far up. One stroke after another: each to another side (more often back the way it came), low over the boards,
     * at a middling height or up in the air, arcing on its way.
     */
    private static float[] aim(long seed, int i, float born, float tau) {
        float t0 = 0, turn = hash(seed, i, 2) * Mth.TWO_PI, lift = lift(seed, i, 0);
        int sign = hash(seed, i, 3) < 0.5F ? -1 : 1;
        for (int n = 0; n < 80; n++) {
            int key = i * 131 + n;
            float takes = STROKE[Math.max(0, StrangerLastStand.lashing(born + t0))] * (0.75F + 0.6F * hash(seed, key, 4));
            if (hash(seed, key, 5) < 0.62F) {
                sign = -sign;
            }
            float turn1 = turn + sign * (1.4F + 2.1F * hash(seed, key, 6)), lift1 = lift(seed, i, n + 1);
            if (tau < t0 + takes) {
                // (Never long at rest between two strokes.)
                float u = (tau - t0) / takes, s = u < 0.5F ? 2 * u * u : 1 - 2 * (1 - u) * (1 - u);
                float arc = (hash(seed, key, 8) - 0.3F) * 0.9F;
                return new float[]{turn + (turn1 - turn) * s, Mth.clamp(lift + (lift1 - lift) * s + arc * Mth.sin(Mth.PI * s), -0.15F, 1.35F)};
            }
            t0 += takes;
            turn = turn1;
            lift = lift1;
        }
        return new float[]{turn, lift};
    }

    private static float lift(long seed, int i, int n) {
        float kind = hash(seed, i * 131 + n, 7), h = hash(seed, i * 131 + n, 10);
        return kind < 0.42F ? -0.12F + 0.3F * h : kind < 0.74F ? 0.25F + 0.45F * h : 0.75F + 0.55F * h;
    }

    /** Its root and the ends of its four pieces at that tick of the attack: never under the boards nor over the ceiling. */
    static Vec3[] shape(long seed, int i, float a) {
        float born = start(seed, i), tau = a - born;
        double length = length(seed, i, a), floor = LastStandClient.min().y + 0.1, roof = LastStandClient.max().y - 0.12;
        Vec3[] p = new Vec3[5];
        p[0] = root(i);
        float own = hash(seed, i, 12) * 6.28F;
        for (int k = 0; k < 4; k++) {
            float[] aim = aim(seed, i, born, Math.max(0, tau - k * LAG));
            // (A wave running out along it all the while: it coils and loops as it is swung, more toward its tip.)
            float coil = 0.22F + 0.16F * k;
            double turn = aim[0] + coil * 1.25F * Mth.sin(own + k * 1.35F - tau * 0.42F);
            double lift = Mth.clamp(aim[1] + coil * 0.8F * Mth.cos(own * 1.7F + k * 1.15F - tau * 0.33F), -0.3F, 1.45F);
            double flat = Math.cos(lift) * length * PIECE[k];
            Vec3 next = p[k].add(Math.cos(turn) * flat, Math.sin(lift) * length * PIECE[k], Math.sin(turn) * flat);
            p[k + 1] = new Vec3(next.x, Mth.clamp(next.y, floor, roof), next.z);
        }
        return p;
    }

    private static boolean lashing(float a) {
        return a >= StrangerLastStand.SCREAM && a < StrangerLastStand.ENDS + 12;
    }

    // ---------------------------------------------------------------- drawn

    /** The tendrils themselves; how many. */
    static int draw(MultiBufferSource buffers, PoseStack pose, Vec3 camera, float a) {
        strikes(buffers, pose, camera);
        if (!lashing(a)) {
            return 0;
        }
        long seed = LastStandClient.attackAt();
        int ring = Math.max(0, StrangerLastStand.lashing(Math.min(a, StrangerLastStand.ENDS - 1))), drawn = 0;
        for (int i = 0; i < WHIPS; i++) {
            if (a < start(seed, i)) {
                continue;
            }
            Vec3[] p = shape(seed, i, a);
            if (p[4].distanceToSqr(p[0]) < 0.04) {
                continue;
            }
            Vec3[] way = new Vec3[5];
            for (int k = 0; k < 5; k++) {
                way[k] = p[k].subtract(p[0]);
            }
            LastStandDraw.tendril(buffers, pose, camera, p[0], a * 0.8F + i * 17, way, 0.24F + 0.07F * ring + 0.08F * hash(seed, i, 11), 1,
                    LastStandClient.min().y + 0.04, LastStandClient.max().y - 0.05, 18, i * 13 + 3);
            drawn++;
        }
        return drawn;
    }

    /** What each leaves in the air where it has just been: the arc its end has swept, paler the faster it goes. */
    static void sweeps(VertexConsumer out, PoseStack.Pose pose, float a) {
        snaps(out, pose);
        if (!lashing(a)) {
            return;
        }
        long seed = LastStandClient.attackAt();
        float step = 0.24F;
        int steps = 8;
        for (int i = 0; i < WHIPS; i++) {
            if (a < start(seed, i) + 2) {
                continue;
            }
            Vec3 tipWas = null, midWas = null;
            float alphaWas = 0;
            for (int k = 0; k <= steps; k++) {
                Vec3[] p = shape(seed, i, a - k * step);
                Vec3 tip = LastStandDraw.spline(p, 1), mid = LastStandDraw.spline(p, 0.8F);
                if (k > 0) {
                    double speed = tip.distanceTo(tipWas) / step;
                    float alpha = (float) Mth.clamp((speed - 0.8) / 2.4, 0, 1) * 0.5F * (1 - (k - 0.5F) / steps);
                    int c0 = argb(Math.max(alphaWas, alpha), SWEEP), c1 = argb(alpha, SWEEP), none = SWEEP;
                    if (alpha > 0.004F || alphaWas > 0.004F) {
                        LastStandDraw.quad(out, pose, tipWas, c0, tip, c1, mid, none, midWas, none);
                    }
                    alphaWas = alpha;
                }
                tipWas = tip;
                midWas = mid;
            }
        }
    }

    // ---------------------------------------------------------------- what they do to the air and the boards

    /** Where one has snapped in the air, or struck: a burst of pale lines for a moment. */
    private record Snap(Vec3 at, long born, float size, int seed) {
    }

    private static final List<Snap> SNAPS = new ArrayList<>();
    private static final Vec3[] TIP = new Vec3[WHIPS], TIP_WAS = new Vec3[WHIPS];
    /** The ticks (of the attack) a sound of each kind was last made at: not all of them at once. */
    private static int swished = -99, cracked = -99, smashed = -99;
    private static long seedOf = -1;

    static void clear() {
        SNAPS.clear();
        STRIKES.clear();
        FLUNG.clear();
        java.util.Arrays.fill(TIP, null);
        java.util.Arrays.fill(TIP_WAS, null);
        swished = cracked = smashed = -99;
        seedOf = -1;
    }

    static void tick(ClientLevel level, float a) {
        long now = level.getGameTime();
        SNAPS.removeIf(s -> now - s.born > 4);
        STRIKES.removeIf(s -> now - s.at > 12);
        flown(level, now);
        long seed = LastStandClient.attackAt();
        if (!lashing(a) || seed != seedOf) {
            java.util.Arrays.fill(TIP, null);
            java.util.Arrays.fill(TIP_WAS, null);
            seedOf = seed;
            if (!lashing(a)) {
                return;
            }
        }
        int tick = (int) a, ring = Math.max(0, StrangerLastStand.lashing(Math.min(a, StrangerLastStand.ENDS - 1)));
        Vec3 min = LastStandClient.min(), max = LastStandClient.max();
        double floor = min.y, roof = max.y;
        Entity me = Minecraft.getInstance().player;
        for (int i = 0; i < WHIPS; i++) {
            if (a < start(seed, i) + 1) {
                continue;
            }
            Vec3[] p = shape(seed, i, a);
            Vec3 tip = p[4], was = TIP[i], before = TIP_WAS[i];
            TIP_WAS[i] = was;
            TIP[i] = tip;
            if (was == null || before == null || a >= StrangerLastStand.ENDS) {
                continue;
            }
            double now1 = tip.distanceTo(was), then = was.distanceTo(before);
            // (The boards and the ceiling are the room's: past its sides there is only the air.)
            boolean within = tip.x > min.x && tip.x < max.x && tip.z > min.z && tip.z < max.z;
            boolean down = within && tip.y <= floor + 0.3, up = within && tip.y >= roof - 0.4;
            if (then > 1.5 && now1 < then * 0.6) {
                // It stops short: on the boards, a blow; in the air, a crack.
                if (down) {
                    slam(level, tip, floor, ring, tick, me);
                } else {
                    snap(level, tip, ring, tick);
                }
            } else if (down && now1 > 1 && level.random.nextInt(2) == 0) {
                scrape(level, tip, was, floor);
            }
            if (up && now1 > 0.7 && ring == 2 && level.random.nextInt(3) == 0) {
                LastStandRenderer.rubbleAt(level, new Vec3(tip.x, roof - 0.3, tip.z));
            }
            if (now1 > 1.4 && now1 > then * 1.35 && tick - swished >= 2) {
                swished = tick;
                Vec3 mid = p[2];
                sound(level, mid, level.random.nextInt(3) == 0 ? "angry.laceration_wind" : "blackspace.se.gen_swish", 0.5F + 0.2F * ring,
                        0.95F - 0.15F * ring + level.random.nextFloat() * 0.2F);
            }
        }
    }

    private static void snap(ClientLevel level, Vec3 at, int ring, int tick) {
        SNAPS.add(new Snap(at, level.getGameTime(), 0.7F + 0.3F * ring, level.random.nextInt()));
        for (int k = 0; k < 3; k++) {
            level.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, (level.random.nextDouble() - 0.5) * 0.8, (level.random.nextDouble() - 0.5) * 0.8,
                    (level.random.nextDouble() - 0.5) * 0.8);
        }
        if (tick - cracked >= 3) {
            cracked = tick;
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 0.55F + 0.2F * ring,
                    1.7F + level.random.nextFloat() * 0.3F, false);
        }
    }

    private static void slam(ClientLevel level, Vec3 tip, double floor, int ring, int tick, Entity me) {
        BlockState boards = boards(level, tip, floor);
        for (int k = 0; k < 7 + ring * 3; k++) {
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, boards), tip.x + (level.random.nextDouble() - 0.5) * 0.5, floor + 0.1,
                    tip.z + (level.random.nextDouble() - 0.5) * 0.5, (level.random.nextDouble() - 0.5) * 0.4, 0.2 + level.random.nextDouble() * 0.3,
                    (level.random.nextDouble() - 0.5) * 0.4);
        }
        StrangerDust.burst(level, tip.x, floor + 0.05, tip.z, 0.3, 6 + 3 * ring);
        level.addParticle(ParticleTypes.SQUID_INK, tip.x, floor + 0.08, tip.z, 0, 0.02, 0);
        SNAPS.add(new Snap(new Vec3(tip.x, floor + 0.15, tip.z), level.getGameTime(), 0.6F + 0.25F * ring, level.random.nextInt()));
        if (tick - smashed >= 3) {
            smashed = tick;
            sound(level, tip, "something.se.gen_just_smash", 0.6F + 0.25F * ring, 0.9F - 0.12F * ring + level.random.nextFloat() * 0.15F);
            if (ring == 2 && me != null && me.position().distanceTo(tip) < 5) {
                CameraShake.shake(220, 50, 2.2F, true);
            }
        }
    }

    /** Dragged fast along the boards: their dust thrown the way it goes. */
    private static void scrape(ClientLevel level, Vec3 tip, Vec3 was, double floor) {
        Vec3 way = tip.subtract(was).multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(0.12);
        StrangerDust.throwOne(level, tip.x, floor + 0.05, tip.z, way.x, 0.06 + level.random.nextDouble() * 0.08, way.z);
        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, boards(level, tip, floor)), tip.x, floor + 0.1, tip.z, way.x * 2, 0.22,
                way.z * 2);
    }

    /** What the floor there is made of, for its splinters: the stage's boards, or the ground itself. */
    private static BlockState boards(ClientLevel level, Vec3 at, double floor) {
        if (!StrangerArena.onStage(level, at.x, floor, at.z)) {
            BlockState under = level.getBlockState(BlockPos.containing(at.x, floor - 0.5, at.z));
            if (!under.isAir()) {
                return under;
            }
        }
        return Blocks.SPRUCE_PLANKS.defaultBlockState();
    }

    private static void sound(ClientLevel level, Vec3 at, String name, float volume, float pitch) {
        SoundEvent sound = TheAbyss.sound(name);
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch, false);
    }

    private static void snaps(VertexConsumer out, PoseStack.Pose pose) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || SNAPS.isEmpty()) {
            return;
        }
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        for (Snap s : SNAPS) {
            float age = mc.level.getGameTime() - s.born + partial;
            if (age < 0 || age > 3.5F) {
                continue;
            }
            float fade = 1 - age / 3.5F;
            for (int k = 0; k < 7; k++) {
                double turn = hash(s.seed, k, 1) * Math.PI * 2, tilt = (hash(s.seed, k, 2) - 0.5) * 2.4;
                Vec3 way = new Vec3(Math.cos(turn) * Math.cos(tilt), Math.sin(tilt), Math.sin(turn) * Math.cos(tilt));
                double from = s.size * 0.12 * age, to = s.size * (0.3 + 0.32 * age) * (0.6 + 0.6 * hash(s.seed, k, 3));
                LastStandDraw.ribbon(out, pose, s.at.add(way.scale(from)), 0.05, argb(fade, 0xFFFFFF), s.at.add(way.scale(to)), 0.012,
                        argb(fade * 0.5F, SWEEP));
            }
        }
    }

    // ---------------------------------------------------------------- one struck

    /** Someone struck: where they were, when (the world's tick). */
    private record Strike(Vec3 where, long at, int seed) {
    }

    /** Those flung, for the dust they leave on their way: their entity, and the tick they were struck at. */
    private record Flung(int entity, long at) {
    }

    private static final List<Strike> STRIKES = new ArrayList<>();
    private static final List<Flung> FLUNG = new ArrayList<>();

    /** The server says one of them has struck that one: a tendril across them, and what it knocks out of them. */
    static void struck(ClientLevel level, int entity, long at) {
        Entity hit = level.getEntity(entity);
        if (hit == null) {
            return;
        }
        Vec3 where = hit.position(), mid = where.add(0, hit.getBbHeight() * 0.5, 0);
        STRIKES.add(new Strike(where, at, (int) (at * 31 + entity)));
        FLUNG.add(new Flung(entity, at));
        SNAPS.add(new Snap(mid, level.getGameTime(), 1.7F, (int) at + entity));
        for (int k = 0; k < 14; k++) {
            level.addParticle(ParticleTypes.CRIT, mid.x, mid.y, mid.z, (level.random.nextDouble() - 0.5) * 1.3, level.random.nextDouble() * 0.7,
                    (level.random.nextDouble() - 0.5) * 1.3);
        }
        StrangerDust.burst(level, where.x, where.y + 0.05, where.z, 0.3, 10);
        if (hit == Minecraft.getInstance().player) {
            CameraShake.shake(380, 55, 3.4F, true);
        }
    }

    /** The dust of the boards behind whoever was flung a moment ago. */
    private static void flown(ClientLevel level, long now) {
        for (Iterator<Flung> it = FLUNG.iterator(); it.hasNext(); ) {
            Flung f = it.next();
            Entity entity = level.getEntity(f.entity);
            if (entity == null || now - f.at > 16) {
                it.remove();
                continue;
            }
            // (Not before the eyes of the one flung.)
            Minecraft mc = Minecraft.getInstance();
            if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
                continue;
            }
            for (int k = 0; k < 2; k++) {
                StrangerDust.throwOne(level, entity.getX() + (level.random.nextDouble() - 0.5) * 0.4, entity.getY() + 0.1 + level.random.nextDouble() * 0.5,
                        entity.getZ() + (level.random.nextDouble() - 0.5) * 0.4, 0, 0.03, 0);
            }
        }
    }

    /** The tendril that struck each: swung across where they stood as they are flung, and drawn back. */
    private static void strikes(MultiBufferSource buffers, PoseStack pose, Vec3 camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || STRIKES.isEmpty()) {
            return;
        }
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 root = LastStandClient.center().add(0, HIPS + 0.2, 0);
        for (Strike s : STRIKES) {
            float age = mc.level.getGameTime() - s.at + partial;
            if (age < 0 || age > 10) {
                continue;
            }
            Vec3 flat = s.where.subtract(root).multiply(1, 0, 1);
            double far = flat.length(), length = far + 1.3;
            Vec3 to = far < 1e-3 ? new Vec3(1, 0, 0) : flat.scale(1 / far);
            float swung = Mth.clamp(age / 3.2F, 0, 1);
            double sweep = Mth.lerp(1 - (1 - swung) * (1 - swung), -0.95, 0.75) * ((s.seed & 1) == 0 ? 1 : -1);
            float reach = age < 1 ? 0.7F + 0.3F * age : 1 - ease((age - 4.5F) / 5.5F);
            if (reach <= 0.02F) {
                continue;
            }
            Vec3[] way = {Vec3.ZERO, to.yRot((float) (sweep * 0.3)).scale(length * 0.34).add(0, 0.5, 0),
                    to.yRot((float) (sweep * 0.65)).scale(length * 0.68).add(0, 0.55, 0), to.yRot((float) sweep).scale(length).add(0, 0.35, 0)};
            LastStandDraw.tendril(buffers, pose, camera, root, age * 2 + s.seed, way, 0.36F, reach, LastStandClient.min().y + 0.04,
                    LastStandClient.max().y - 0.05, 14, s.seed & 63);
        }
    }
}
