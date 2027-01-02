package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.something.SomethingEntities;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * What BASIL's SOMETHING calls up out of the floor as STRANGER, in its second phase, has no JUICE left (the user,
 * 2026-12-30: "comenzaran a salir escarbando del suelo a cierta distancia little ones 5-10 en posiciones aleatorias, que
 * intentaran ir a curar a stranger, ademas saldran escarbando del suelo 1-2 variantes communes de something como las que
 * hay en el abbys pero con el nivel del jugador omori"): LITTLE ONES ({@link StrangerLittleOne}) after STRANGER, and one
 * or two of THE ABYSS's common SOMETHINGS after OMORI, at that OMORI's level. Each digs its way up where it comes.
 * The SOMETHINGS stay until beaten (never more than two of them at once); all of it goes with the fight.
 * <p>
 * A LITTLE ONE stuck on its way digs down and comes up elsewhere (StrangerLittleOne, {@link #elsewhere}); one not to it
 * in {@link #REACHES_IN} ticks, and STRANGER gets up as if none were left (the user, 2026-12-30).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class StrangerCall {

    /** LITTLE ONES a call brings, at least and at most; SOMETHINGS about at once, at most. */
    public static final int LEAST_LITTLE = 5, MOST_LITTLE = 10, MOST_SOMETHINGS = 2;
    /** Ticks a LITTLE ONE, a SOMETHING, takes to dig its way up. */
    public static final int LITTLE_DIGS = 30, SOMETHING_DIGS = 44;
    /** Ticks a LITTLE ONE has to reach STRANGER (the user, 2026-12-30: "si tarda mas de 20 segundos"). */
    public static final int REACHES_IN = 400;
    /** Bits of dust thrown up at once, every 3 ticks, by a LITTLE ONE's hole and by a SOMETHING's. */
    private static final int DUST = 5, BIG_DUST = 12;
    /** THE ABYSS's common ones. */
    private static final SomethingKind[] KINDS = {SomethingKind.ANGI, SomethingKind.LILLI, SomethingKind.MERCI};
    /** On its SOMETHINGS: gone with the fight, and never to come back out of a saved world. */
    private static final String TAG = "omori_stranger_called";

    /** For tests: how many LITTLE ONES, SOMETHINGS (0: at random) the next call brings. */
    public static int littleForTests, somethingsForTests;

    /** One due to come out, at that tick of the call. */
    private record Due(int at, Vec3 spot, @Nullable SomethingKind kind) {
    }

    /** One digging its way up: from {@code depth} under the floor at {@code spot}, over {@code takes} ticks. */
    private static final class Digging {
        final Mob mob;
        final Vec3 spot;
        final float depth;
        final int takes;
        int t;

        Digging(Mob mob, Vec3 spot, float depth, int takes) {
            this.mob = mob;
            this.spot = spot;
            this.depth = depth;
            this.takes = takes;
        }
    }

    private final List<Due> due = new ArrayList<>();
    private final List<Digging> digging = new ArrayList<>();
    /** This call's LITTLE ONES; every SOMETHING of its calls still about. */
    private final List<StrangerLittleOne> little = new ArrayList<>();
    private final List<SomethingMob> somethings = new ArrayList<>();
    private int t;
    /** The level its SOMETHINGS come at: that of the OMORI it was called against. */
    private int level = 1;

    /** A call: its LITTLE ONES and SOMETHINGS to come, apart from each other, at some distance, over the next moments. */
    void call(StrangerPlayer self, StrangerArena arena, List<ServerPlayer> targets, RandomSource random) {
        t = 0;
        due.clear();
        little.removeIf(Entity::isRemoved);
        somethings.removeIf(s -> !s.isAlive());
        StrangerFight.fighters(self.serverLevel()).stream().filter(JuiceUtil::isOmori)
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(self))).ifPresent(p -> level = OmoriExp.getLevel(p));

        // (As many as the settings have it call, or none of them.)
        FoeRules rules = StrangerFight.rules();
        int count = littleForTests > 0 ? littleForTests
                : rules.many(StrangerSheets.LITTLE_ONES, LEAST_LITTLE + random.nextInt(MOST_LITTLE - LEAST_LITTLE + 1));
        count = StrangerFight.does(StrangerSheets.LITTLE_ONES) ? count : 0;
        List<Vec3> taken = new ArrayList<>();
        int i = 0;
        for (Vec3 spot : spots(self, arena, targets, count, 6, 13, 2, taken, random)) {
            due.add(new Due(2 + i++ * 3 + random.nextInt(3), spot, null));
        }
        int more = somethingsForTests > 0 ? somethingsForTests : rules.many(StrangerSheets.SOMETHINGS, 1 + random.nextInt(MOST_SOMETHINGS));
        more = Math.min(more, rules.many(StrangerSheets.SOMETHINGS, MOST_SOMETHINGS) - somethings.size());
        more = StrangerFight.does(StrangerSheets.SOMETHINGS) ? more : 0;
        int k = 0;
        for (Vec3 spot : spots(self, arena, targets, more, 6, 13, 4, taken, random)) {
            due.add(new Due(8 + k++ * 16, spot, KINDS[random.nextInt(KINDS.length)]));
        }
    }

    /**
     * {@code count} spots on the ground of the arena, {@code from} to {@code to} blocks from STRANGER, {@code apart} from
     * each other and from {@code taken} (added to it), not on top of anyone; fewer choosy when there is little room.
     */
    private static List<Vec3> spots(StrangerPlayer self, StrangerArena arena, List<ServerPlayer> targets, int count, double from,
                                    double to, double apart, List<Vec3> taken, RandomSource random) {
        ServerLevel world = self.serverLevel();
        List<Vec3> spots = new ArrayList<>();
        for (int tries = 0; tries < 600 && spots.size() < count; tries++) {
            boolean choosy = tries < 300;
            double angle = random.nextDouble() * Math.PI * 2, far = Mth.lerp(random.nextDouble(), choosy ? from : 3, to);
            double x = self.getX() + Math.cos(angle) * far, z = self.getZ() + Math.sin(angle) * far;
            double y = arena.holds(x, z, 1) ? arena.ground(x, z, self.getY()) : Double.NaN;
            if (Double.isNaN(y) || Math.abs(y - self.getY()) > 4) {
                continue;
            }
            Vec3 at = new Vec3(x, y, z);
            double near = choosy ? apart : apart / 2;
            if (taken.stream().anyMatch(s -> s.distanceToSqr(at) < near * near)
                    || choosy && targets.stream().anyMatch(p -> p.position().distanceToSqr(at) < 9)
                    || !world.noCollision(new AABB(x - 0.35, y + 0.05, z - 0.35, x + 0.35, y + 1.4, z + 0.35))) {
                continue;
            }
            spots.add(at);
            taken.add(at);
        }
        return spots;
    }

    /** The server's tick of it (StrangerFight, while it fights): those due come out, and those digging come up. */
    void tick(StrangerPlayer self, List<ServerPlayer> targets) {
        ServerLevel world = self.serverLevel();
        if (!due.isEmpty()) {
            t++;
            for (Iterator<Due> it = due.iterator(); it.hasNext(); ) {
                Due one = it.next();
                if (t >= one.at()) {
                    it.remove();
                    if (one.kind() == null) {
                        comeLittle(self, one.spot());
                    } else {
                        comeSomething(world, one.spot(), one.kind(), targets);
                    }
                }
            }
        }
        for (Iterator<Digging> it = digging.iterator(); it.hasNext(); ) {
            if (dig(world, it.next(), targets)) {
                it.remove();
            }
        }
        somethings.removeIf(s -> s.isRemoved());
        if (self.tickCount % 10 == 0) {
            for (SomethingMob something : somethings) {
                after(something, targets);
            }
        }
    }

    private void comeLittle(StrangerPlayer self, Vec3 spot) {
        ServerLevel world = self.serverLevel();
        StrangerLittleOne one = StrangerEntities.LITTLE_ONE.get().create(world);
        if (one == null) {
            return;
        }
        one.owner(self);
        one.calledAt = world.getGameTime();
        Vec3 to = self.position().subtract(spot);
        one.moveTo(spot.x, spot.y - 0.75, spot.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 0);
        under(one, spot, 0.75F, LITTLE_DIGS);
        world.addFreshEntity(one);
        little.add(one);
    }

    private void comeSomething(ServerLevel world, Vec3 spot, SomethingKind kind, List<ServerPlayer> targets) {
        SomethingMob something = SomethingEntities.type(kind).create(world);
        if (something == null) {
            return;
        }
        float depth = something.getBbHeight() * 1.25F + 0.2F;
        float yaw = 0;
        ServerPlayer near = nearest(spot, targets);
        if (near != null) {
            yaw = (float) Math.toDegrees(Math.atan2(-(near.getX() - spot.x), near.getZ() - spot.z));
        }
        something.setOmoriLevel(level);
        something.moveTo(spot.x, spot.y - depth, spot.z, yaw, 0);
        something.finalizeSpawn(world, world.getCurrentDifficultyAt(BlockPos.containing(spot)), MobSpawnType.MOB_SUMMONED, null);
        // (Beaten, nothing for it; after nobody but whom the fight is with: never STRANGER, nor its LITTLE ONES.)
        something.calledByStranger();
        something.addTag(TAG);
        something.setPersistenceRequired();
        under(something, spot, depth, SOMETHING_DIGS);
        world.addFreshEntity(something);
        somethings.add(something);
    }

    /** Held under the floor, still, till it has dug its way up. */
    private void under(Mob mob, Vec3 spot, float depth, int takes) {
        mob.setNoAi(true);
        mob.noPhysics = true;
        digging.add(new Digging(mob, spot, depth, takes));
    }

    /** A tick of its digging; whether it is done with it (up, or gone). */
    private boolean dig(ServerLevel world, Digging one, List<ServerPlayer> targets) {
        Mob mob = one.mob;
        if (mob.isRemoved() || !mob.isAlive()) {
            return true;
        }
        float k = Math.min(1, ++one.t / (float) one.takes);
        // (In heaves: up a little, slipping back, up again.)
        float up = Mth.clamp(k + 0.06F * Mth.sin(k * Mth.PI * 5) * (1 - k), 0, 1);
        mob.setPos(one.spot.x, one.spot.y - one.depth * (1 - up), one.spot.z);
        dust(world, one.spot, one.t, mob instanceof SomethingMob);
        if (k < 1) {
            return false;
        }
        mob.noPhysics = false;
        mob.setNoAi(false);
        if (mob instanceof SomethingMob something) {
            after(something, targets);
        }
        return true;
    }

    /**
     * The floor breaking where one digs at {@code spot}, its {@code t}th tick: the dust STRANGER's feet raise as it is
     * pushed back, thrown out all round (the user, 2026-12-30: "las mismas que genera stranger al ser empuujado y
     * levantar polvo"); {@code big}: a SOMETHING's hole.
     */
    static void dust(ServerLevel world, Vec3 spot, int t, boolean big) {
        if (t % 3 == 1) {
            StrangerDust.burst(world, spot.x, spot.y + 0.04, spot.z, big ? 0.4 : 0.14, big ? BIG_DUST : DUST);
        }
        if (t % 7 == 1) {
            sound(world, spot, SoundEvents.ROOTED_DIRT_BREAK, big ? 1.1F : 0.7F, big ? 0.55F : 0.85F);
            sound(world, spot, TheAbyss.sound("blackspace.se.ft_sand"), big ? 0.9F : 0.5F, big ? 0.6F : 1.1F);
        }
    }

    /**
     * Where a LITTLE ONE stuck at {@code from} comes up again: on the ground a few blocks from STRANGER, away from where
     * it was stuck, with a straight way to it; failing that, close by it. Null: nowhere.
     */
    @Nullable
    static Vec3 elsewhere(StrangerPlayer self, Vec3 from, RandomSource random) {
        StrangerArena arena = StrangerFight.arena();
        ServerLevel world = self.serverLevel();
        for (int tries = 0; tries < 400; tries++) {
            boolean choosy = tries < 300;
            double angle = random.nextDouble() * Math.PI * 2;
            double far = Mth.lerp(random.nextDouble(), choosy ? 4 : 1.5, choosy ? 8 : 4);
            double x = self.getX() + Math.cos(angle) * far, z = self.getZ() + Math.sin(angle) * far;
            double y = arena.holds(x, z, 1) ? arena.ground(x, z, self.getY()) : Double.NaN;
            if (Double.isNaN(y) || Math.abs(y - self.getY()) > 4 || !room(world, x, y, z)) {
                continue;
            }
            Vec3 at = new Vec3(x, y, z);
            if (!choosy || at.distanceToSqr(from) >= 9 && straight(world, arena, at, self.position())) {
                return at;
            }
        }
        return null;
    }

    /** Whether there is room for a LITTLE ONE standing there. */
    private static boolean room(ServerLevel world, double x, double y, double z) {
        return world.noCollision(new AABB(x - 0.25, y + 0.02, z - 0.25, x + 0.25, y + 0.32, z + 0.25));
    }

    /** Whether one on the ground at {@code from} can walk straight to {@code to}. */
    private static boolean straight(ServerLevel world, StrangerArena arena, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double length = way.horizontalDistance(), y = from.y;
        for (double gone = 0.4; gone < length - 0.6; gone += 0.4) {
            double x = from.x + way.x * gone / length, z = from.z + way.z * gone / length;
            double ground = arena.ground(x, z, y);
            if (Double.isNaN(ground) || Math.abs(ground - y) > 1 || !room(world, x, ground, z)) {
                return false;
            }
            y = ground;
        }
        return true;
    }

    /** It goes after the nearest of whom the fight is with. */
    private void after(SomethingMob something, List<ServerPlayer> targets) {
        if (something.isNoAi()) {
            return;
        }
        ServerPlayer near = nearest(something.position(), targets);
        if (something.getTarget() != near) {
            something.setTarget(near);
        }
    }

    @Nullable
    private static ServerPlayer nearest(Vec3 from, List<ServerPlayer> targets) {
        return targets.stream().min(Comparator.comparingDouble(p -> p.position().distanceToSqr(from))).orElse(null);
    }

    /**
     * Whether all this call's LITTLE ONES have come and are gone (beaten, or taken by STRANGER). One on its way
     * {@link #REACHES_IN} ticks: all those still about dig back down and are gone, and that is it.
     */
    boolean over() {
        little.removeIf(one -> one.isRemoved() || !one.isAlive());
        if (little.stream().anyMatch(one -> one.level().getGameTime() - one.calledAt >= REACHES_IN)) {
            due.removeIf(d -> d.kind() == null);
            little.forEach(StrangerLittleOne::leave);
            little.clear();
        }
        return little.isEmpty() && due.stream().noneMatch(d -> d.kind() == null);
    }

    /** All of it gone (the fight over, begun again). */
    void clear(ServerLevel world) {
        little.forEach(one -> {
            if (!one.isRemoved()) {
                one.vanish();
            }
        });
        little.clear();
        due.clear();
        digging.clear();
        for (SomethingMob something : somethings) {
            if (!something.isRemoved()) {
                world.sendParticles(ParticleTypes.SQUID_INK, something.getX(), something.getY() + 1, something.getZ(), 24, 0.4, 0.6,
                        0.4, 0.03);
                something.discard();
            }
        }
        somethings.clear();
    }

    /** For tests: this call's LITTLE ONES still about; its calls' SOMETHINGS. */
    public List<StrangerLittleOne> little() {
        little.removeIf(Entity::isRemoved);
        return little;
    }

    public List<SomethingMob> somethings() {
        somethings.removeIf(Entity::isRemoved);
        return somethings;
    }

    /** One of its SOMETHINGS saved with the world (a server stopped in the fight): not brought back. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG)) {
            event.setCanceled(true);
        }
    }

    private static void sound(ServerLevel world, Vec3 at, SoundEvent sound, float volume, float pitch) {
        world.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }
}
