package com.omori.omorimod.stranger;

import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * What STRANGER does in its fight, each tick (as MirrorBrain does for OMORI?: by the keys and hits of a player, moved and
 * hurt by the server's own rules): after whoever of OMORI's is nearest, cutting with the GARDEN SHEARS up close, going
 * round; and every few seconds it stands, raises the shears and the vines' threads show (WiltedVines). Now and then,
 * its cacti (CactusField): while its rings stand about it, it stays among them; its GLADIUS (Gladius), the shears driven
 * into the boards toward whom it is after, and held there; its roses (Roses) all about it, when they are near.
 */
final class StrangerBrain {

    /** Ticks: standing as it calls the vines up; before the first; between one call and the next; between cuts. */
    static final int CALLS = 22, FIRST = 40, EVERY = 90, EVERY_MORE = 40, HITS = 20;
    /** Ticks: standing as it calls the cacti up; before the first; after the last of them is gone till the next. */
    static final int CACTI_CALLS = 30, CACTI_FIRST = 200, CACTI_AFTER = 200;
    /** Ticks: in its stab (client/StrangerStabPose) for its gladioli; before the first; between one and the next. */
    static final int GLADIUS_CALLS = 38, GLADIUS_FIRST = 120, GLADIUS_EVERY = 200, GLADIUS_EVERY_MORE = 80;
    /** Ticks: standing as it calls its roses up; before the first; between one call and the next. */
    static final int ROSE_CALLS = 22, ROSE_FIRST = 170, ROSE_EVERY = 260, ROSE_EVERY_MORE = 100;
    /** Ticks after one of these calls before another begins. */
    private static final int REST = 24;
    /** Blocks: how near and far the one it is after is, for its gladioli; how near, for its roses. */
    private static final double GLADIUS_FROM = 2.5, GLADIUS_TO = 14, ROSE_NEAR = 8;
    /** How near it cuts from (blocks, centre to centre), and nearer than which it steps back. */
    private static final double REACH = 3.0, CLOSE = 1.8;
    private static final float TURNS = 25;

    private final StrangerPlayer self;
    private int casting, nextCast = FIRST, nextHit = HITS, side = 1, sideFor = 40, casts, nextCacti = CACTI_FIRST, cactiCalls;
    private int rest, nextGladius = GLADIUS_FIRST, nextRose = ROSE_FIRST, gladiusCalls, roseCalls;
    /** Driven into the boards: it looks where the corridor goes, not after anyone. */
    private boolean locked;
    private UUID after;
    /** Where the one it is after was, the last few ticks (where it is going). */
    private final ArrayDeque<Vec3> was = new ArrayDeque<>();

    StrangerBrain(StrangerPlayer self) {
        this.self = self;
    }

    /** For tests: the next call now. */
    void callNow() {
        nextCast = 0;
        casting = rest = 0;
    }

    /** How many times it has called the vines up. */
    int casts() {
        return casts;
    }

    /** For tests: the cacti now; its gladioli; its roses. */
    void cactiNow() {
        nextCacti = 0;
        casting = rest = 0;
    }

    void gladiusNow() {
        nextGladius = 0;
        casting = rest = 0;
    }

    void roseNow() {
        nextRose = 0;
        casting = rest = 0;
    }

    void tick(List<ServerPlayer> targets, AABB stage) {
        WiltedVines vines = StrangerFight.vines();
        CactusField cacti = StrangerFight.cacti();
        Gladius gladius = StrangerFight.gladius();
        Roses roses = StrangerFight.roses();
        go(Vec3.ZERO, false);
        ServerPlayer target = targets.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(self))).orElse(null);
        if (target == null) {
            was.clear();
            return;
        }
        if (!target.getUUID().equals(after)) {
            after = target.getUUID();
            was.clear();
        }
        was.addLast(target.position());
        while (was.size() > 6) {
            was.removeFirst();
        }
        locked &= casting > 0;
        if (!locked) {
            looks(target.getEyePosition(), TURNS);
        }
        if (casting > 0) {
            casting--;
            return;
        }
        rest = Math.max(0, rest - 1);
        nextCast--;
        nextGladius--;
        nextRose--;
        Vec3 to = target.position().subtract(self.position()).multiply(1, 0, 1);
        double far = to.horizontalDistance();
        if (rest == 0) {
            if (!cacti.any() && --nextCacti <= 0) {
                self.swing(InteractionHand.MAIN_HAND, true);
                cacti.call(self, stage, random());
                cactiCalls++;
                nextCacti = CACTI_AFTER;
                called(CACTI_CALLS);
                return;
            }
            if (nextRose <= 0 && !roses.any() && !roses.gripped(target.getUUID()) && far <= ROSE_NEAR) {
                self.swing(InteractionHand.MAIN_HAND, true);
                roses.cast(self, Roses.aim(self.position(), target.position(), stage, random()));
                roseCalls++;
                nextRose = ROSE_EVERY + random().nextInt(ROSE_EVERY_MORE);
                called(ROSE_CALLS);
                return;
            }
            if (nextGladius <= 0 && !gladius.any() && far >= GLADIUS_FROM && far <= GLADIUS_TO) {
                stab(target, gladius, stage);
                return;
            }
            if (nextCast <= 0 && !vines.marking(self.level().getGameTime())) {
                call(target, vines, stage);
                return;
            }
        }
        Vec3 near = far < 1e-4 ? Vec3.directionFromRotation(0, self.getYRot()) : to.normalize();
        Vec3 way;
        boolean runs = false;
        if (far > REACH - 0.5) {
            way = near;
            runs = far > 6;
        } else {
            // Round it, this way or that.
            if (--sideFor <= 0) {
                side = -side;
                sideFor = 30 + random().nextInt(40);
            }
            way = new Vec3(-near.z, 0, near.x).scale(side * 0.7);
            if (far < CLOSE) {
                way = way.subtract(near.scale(0.6));
            }
        }
        // Its cacti's rings about it: it stays among them, and lets whom it is after come to it.
        Vec3 hold = cacti.about() >= 4 ? cacti.middle() : null;
        if (hold != null) {
            Vec3 back = hold.subtract(self.position()).multiply(1, 0, 1);
            if (far > REACH - 0.5) {
                way = back.lengthSqr() > 0.09 ? back.normalize() : Vec3.ZERO;
            } else if (self.position().add(way.scale(0.4)).subtract(hold).horizontalDistance() > 0.7) {
                way = back.normalize();
            }
            runs = false;
        }
        go(inside(way, stage), runs);
        if (nextHit > 0) {
            nextHit--;
        }
        if (far <= REACH && Math.abs(target.getY() - self.getY()) < 2 && nextHit == 0
                && self.getAttackStrengthScale(0.5F) > 0.9F && facing(target)) {
            self.swing(InteractionHand.MAIN_HAND, true);
            self.attack(target);
            nextHit = HITS;
        }
    }

    /** It stands for {@code ticks} as it calls; and lets a moment go by before the next call. */
    private void called(int ticks) {
        casting = ticks;
        rest = REST;
    }

    /** The shears raised: the vines' threads show about the one it is after, and it stands as they do. */
    private void call(ServerPlayer target, WiltedVines vines, AABB stage) {
        Vec3 going = was.size() < 2 ? Vec3.ZERO : was.getLast().subtract(was.getFirst()).scale(1.0 / (was.size() - 1));
        self.swing(InteractionHand.MAIN_HAND, true);
        vines.cast(self, WiltedVines.volley(target.position(), going, stage.minY, random()));
        casts++;
        nextCast = EVERY + random().nextInt(EVERY_MORE);
        called(CALLS);
    }

    /** Turned on whom it is after, the shears raised and driven into the boards: the corridor marked where it points. */
    private void stab(ServerPlayer target, Gladius gladius, AABB stage) {
        looks(target.getEyePosition(), 180);
        self.setXRot(0);
        gladius.cast(self, Gladius.aim(self.position(), Vec3.directionFromRotation(0, self.getYRot()), stage, random()));
        gladiusCalls++;
        locked = true;
        nextGladius = GLADIUS_EVERY + random().nextInt(GLADIUS_EVERY_MORE);
        called(GLADIUS_CALLS);
    }

    /** How many times it has called the cacti up; its gladioli; its roses. */
    int cactiCalls() {
        return cactiCalls;
    }

    int gladiusCalls() {
        return gladiusCalls;
    }

    int roseCalls() {
        return roseCalls;
    }

    private RandomSource random() {
        return self.getRandom();
    }

    private boolean facing(ServerPlayer target) {
        Vec3 to = target.position().subtract(self.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, self.getYRot()).dot(to) > 0.7;
    }

    private void looks(Vec3 at, float most) {
        Vec3 to = at.subtract(self.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        yaw = self.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - self.getYRot()), -most, most);
        self.setYRot(yaw);
        self.setYHeadRot(yaw);
        self.setXRot(Mth.clamp(self.getXRot() + Mth.clamp(pitch - self.getXRot(), -most, most), -90, 90));
    }

    /** Never off the stage's boards: a way out of them turned back. */
    private Vec3 inside(Vec3 way, AABB stage) {
        double x = self.getX() + way.x * 0.6, z = self.getZ() + way.z * 0.6, edge = 0.8;
        double wx = x < stage.minX + edge ? Math.max(way.x, 0.6) : x > stage.maxX - edge ? Math.min(way.x, -0.6) : way.x;
        double wz = z < stage.minZ + edge ? Math.max(way.z, 0.6) : z > stage.maxZ - edge ? Math.min(way.z, -0.6) : way.z;
        return new Vec3(wx, 0, wz);
    }

    /** Its keys: that way (in the world), running or not. */
    private void go(Vec3 way, boolean runs) {
        Vec3 ahead = Vec3.directionFromRotation(0, self.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x);
        double length = way.horizontalDistance();
        if (length > 1) {
            way = way.scale(1 / length);
        }
        self.zza = (float) way.dot(ahead);
        self.xxa = (float) way.dot(left);
        self.setSprinting(runs && self.zza > 0.5F);
        self.setJumping(false);
    }
}
