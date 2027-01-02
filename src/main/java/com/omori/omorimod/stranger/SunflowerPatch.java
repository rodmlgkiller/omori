package com.omori.omorimod.stranger;

import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's SUNFLOWERS of its fight ({@link StrangerSunflower}: one to three, apart from each other) and the little
 * ones that drop out of its dried ones ({@link StrangerLittleOne}).
 */
public final class SunflowerPatch {

    /** How many at once. */
    public static final int MOST_FLOWERS = 3;
    /** Blocks between two of them, if there is room; little ones about at once, at most. */
    public static final double APART = 8;
    public static final int MOST_LITTLE = 8;

    /** For tests: how many the next call brings up (0: one to three, at random). */
    public static int countForTests;

    private final List<StrangerSunflower> flowers = new ArrayList<>();
    private final List<StrangerLittleOne> little = new ArrayList<>();
    private final List<StrangerPetal> petals = new ArrayList<>();

    /** The server's turn of its sunflowers and their petals in flight (StrangerFight, every tick). */
    void tick() {
        for (StrangerSunflower flower : List.copyOf(flowers)) {
            if (!flower.isRemoved() && flower.level() instanceof ServerLevel level) {
                flower.serve(level);
            }
        }
        for (StrangerPetal petal : List.copyOf(petals)) {
            if (!petal.isRemoved() && petal.level() instanceof ServerLevel level) {
                petal.fly(level);
            }
        }
        petals.removeIf(Entity::isRemoved);
    }

    /** A petal of {@code owner}'s from there that way. */
    void shoot(StrangerPlayer owner, Vec3 from, Vec3 way) {
        petals.add(StrangerPetal.shoot(owner, from, way));
    }

    /** One to three of them in the arena, apart from each other, from STRANGER and from whom it fights. */
    void cast(StrangerPlayer self, StrangerArena arena, List<ServerPlayer> targets, RandomSource random) {
        boolean dry = StrangerFight.dry();
        int count = countForTests > 0 ? countForTests : StrangerFight.rules().many(StrangerSheets.SUNFLOWERS, 1 + random.nextInt(MOST_FLOWERS));
        for (Vec3 at : spots(self, arena, targets, count, random)) {
            // (Turned to the nearest as they come up.)
            ServerPlayer near = targets.stream().min((a, b) -> Double.compare(a.position().distanceToSqr(at), b.position().distanceToSqr(at)))
                    .orElse(null);
            Vec3 to = (near == null ? self.position() : near.position()).subtract(at);
            flowers.add(StrangerSunflower.at(self, at, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), dry));
        }
    }

    private static List<Vec3> spots(StrangerPlayer self, StrangerArena arena, List<ServerPlayer> targets, int count, RandomSource random) {
        ServerLevel level = self.serverLevel();
        AABB box = arena.scatter(self.position());
        List<Vec3> spots = new ArrayList<>();
        for (int tries = 0; tries < 400 && spots.size() < count; tries++) {
            double x = Mth.lerp(random.nextDouble(), box.minX + 2, box.maxX - 2), z = Mth.lerp(random.nextDouble(), box.minZ + 2, box.maxZ - 2);
            double y = arena.holds(x, z, 2) ? arena.ground(x, z, self.getY()) : Double.NaN;
            if (Double.isNaN(y) || Math.abs(y - self.getY()) > 4) {
                continue;
            }
            Vec3 at = new Vec3(x, y, z);
            // (Where there is little room, nearer each other.)
            double apart = tries < 250 ? APART : APART / 2;
            if (spots.stream().anyMatch(s -> s.distanceToSqr(at) < apart * apart) || at.distanceToSqr(self.position()) < 16
                    || tries < 250 && targets.stream().anyMatch(p -> p.position().distanceToSqr(at) < 25)
                    || !level.noCollision(new AABB(x - 0.4, y + 0.05, z - 0.4, x + 0.4, y + 2.8, z + 0.4))) {
                continue;
            }
            spots.add(at);
        }
        return spots;
    }

    /** A little one out of a dried one's head at {@code from}, if there are not too many about. */
    boolean drop(StrangerPlayer owner, Vec3 from) {
        little.removeIf(Entity::isRemoved);
        if (little.size() >= StrangerFight.rules().many(StrangerSheets.LITTLE_ONES, MOST_LITTLE)) {
            return false;
        }
        ServerLevel level = owner.serverLevel();
        RandomSource random = level.random;
        StrangerLittleOne one = StrangerEntities.LITTLE_ONE.get().create(level);
        one.owner(owner);
        one.moveTo(from.x + (random.nextDouble() - 0.5) * 0.6, from.y - 0.4, from.z + (random.nextDouble() - 0.5) * 0.6,
                random.nextFloat() * 360, 0);
        one.setDeltaMovement((random.nextDouble() - 0.5) * 0.3, 0.12, (random.nextDouble() - 0.5) * 0.3);
        level.addFreshEntity(one);
        little.add(one);
        return true;
    }

    /** Whether any of them is still up. */
    public boolean any() {
        flowers.removeIf(Entity::isRemoved);
        return !flowers.isEmpty();
    }

    /** The clash, or the fight over: they go back into the floor; their petals and little ones gone. */
    void sink(ServerLevel level) {
        flowers.forEach(StrangerSunflower::sink);
        little.forEach(one -> {
            if (!one.isRemoved()) {
                one.vanish();
            }
        });
        little.clear();
        petals.forEach(Entity::discard);
        petals.clear();
    }

    /** All gone at once. */
    void clear(ServerLevel level) {
        flowers.forEach(Entity::discard);
        flowers.clear();
        sink(level);
    }

    /** For tests: one of {@code owner}'s petals from there that way. */
    public void petalForTests(StrangerPlayer owner, Vec3 from, Vec3 way) {
        shoot(owner, from, way);
    }

    /** For tests: a little one of {@code owner}'s put where it stands. */
    public void adoptForTests(StrangerPlayer owner, StrangerLittleOne one) {
        one.owner(owner);
        owner.serverLevel().addFreshEntity(one);
        little.add(one);
    }

    public List<StrangerSunflower> flowers() {
        flowers.removeIf(Entity::isRemoved);
        return flowers;
    }

    public List<StrangerLittleOne> little() {
        little.removeIf(Entity::isRemoved);
        return little;
    }
}
