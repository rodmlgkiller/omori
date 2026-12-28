package com.omori.omorimod.stranger;

import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * What STRANGER does in its fight, each tick (as MirrorBrain does for OMORI?: by the keys and hits of a player, moved and
 * hurt by the server's own rules): after whoever of OMORI's is nearest, cutting with the GARDEN SHEARS up close, going
 * round; and every few seconds it stands and shoots its vines out of itself one after another at whom it is after
 * (WiltedVines). Now and then,
 * its GLADIUS (Gladius), the shears driven into the boards toward whom it is after, and held there; its roses (Roses) all
 * about it, when they are near; its tulips, row after row across the stage (Tulips); and its cacti (CactusField). Each
 * takes 50 of its JUICE; the last it can pay for is surely
 * its cacti (the user: "garantizados de aparecer cuando basil vaya a intentar recuperarse"), after which its knees give
 * way (StrangerDuel). Its attack with the shears is seen coming (StrangerDuel#strike).
 */
final class StrangerBrain {

    /** Ticks: before the first call of the vines; between one call's last vine back and the next call; between cuts. */
    static final int FIRST = 40, EVERY = 90, EVERY_MORE = 40, HITS = 20;
    /** Ticks: standing as it calls the cacti up (not its last: StrangerDuel); before the first; between one and the next. */
    static final int CACTI_CALLS = 30, CACTI_FIRST = 300, CACTI_EVERY = 760, CACTI_EVERY_MORE = 240;
    /** Ticks: in its stab (client/StrangerStabPose) for its gladioli; before the first; between one and the next. */
    static final int GLADIUS_CALLS = 30, GLADIUS_FIRST = 120, GLADIUS_EVERY = 200, GLADIUS_EVERY_MORE = 80;
    /** Ticks: standing as it calls its roses up; before the first; between one call and the next. */
    static final int ROSE_CALLS = 22, ROSE_FIRST = 170, ROSE_EVERY = 260, ROSE_EVERY_MORE = 100;
    /** Ticks: standing as it sends its tulips (client/StrangerSweepPose); before the first; between one call and the next. */
    static final int TULIPS_CALLS = 24, TULIPS_FIRST = 220, TULIPS_EVERY = 300, TULIPS_EVERY_MORE = 100;
    /** Out of its egg (no stage to cross), blocks: how far the one it is after may be for them. */
    private static final double TULIPS_TO = 14;
    /** Ticks after one of these calls before another begins. */
    private static final int REST = 24;
    /** Blocks: how near and far the one it is after is, for its gladioli; how near, for its roses. */
    private static final double GLADIUS_FROM = 2.5, GLADIUS_TO = 14, ROSE_NEAR = 8;
    /** How near it cuts from (blocks, centre to centre), and nearer than which it steps back. */
    static final double REACH = 3.0;
    private static final double CLOSE = 1.8;
    private static final float TURNS = 25;

    private final StrangerPlayer self;
    private int casting, nextCast = FIRST, nextHit = HITS, side = 1, sideFor = 40, casts, cactiCalls;
    /** For tests: its cacti asked for; its tulips. */
    private boolean cactiAsked, tulipsAsked;
    private int rest, nextGladius = GLADIUS_FIRST, nextRose = ROSE_FIRST, nextCacti = CACTI_FIRST, gladiusCalls, roseCalls;
    private int nextTulips = TULIPS_FIRST, tulipCalls;
    /** Of the vines of this call: how many are still to shoot, how many have, ticks till the next. */
    private int shots, shot, nextShot;
    /** Driven into the boards or sending its tulips: it looks where they go, not after anyone. */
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
        casting = rest = shots = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
    }

    /** For tests: its skills' timers as at the fight's start. */
    void freshForTests() {
        casting = rest = shots = 0;
        nextCast = FIRST;
        nextGladius = GLADIUS_FIRST;
        nextRose = ROSE_FIRST;
        nextCacti = CACTI_FIRST;
        nextTulips = TULIPS_FIRST;
    }

    /** A tick at its attack with the shears (StrangerDuel): the time to its skills goes on. */

    void waits() {
        rest = Math.max(0, rest - 1);
        nextCast--;
        nextGladius--;
        nextRose--;
        nextCacti--;
        nextTulips--;
    }

    /** How many times it has called the vines up. */
    int casts() {
        return casts;
    }

    /** For tests: how many vines its last call has shot, and how many it has still to. */
    int[] shots() {
        return new int[]{shot, shots};
    }

    /** For tests: the cacti now; its gladioli; its roses. */
    void cactiNow() {
        cactiAsked = true;
        casting = rest = 0;
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
    }

    void gladiusNow() {
        nextGladius = 0;
        casting = rest = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
    }

    void roseNow() {
        nextRose = 0;
        casting = rest = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
    }

    void tulipsNow() {
        tulipsAsked = true;
        casting = rest = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
    }

    void tick(List<ServerPlayer> targets, StrangerArena arena) {
        WiltedVines vines = StrangerFight.vines();
        CactusField cacti = StrangerFight.cacti();
        Gladius gladius = StrangerFight.gladius();
        Roses roses = StrangerFight.roses();
        Tulips tulips = StrangerFight.tulips();
        go(Vec3.ZERO, false, false);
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
        if (shots > 0) {
            // Standing, shooting them.
            shoot(target, vines, arena);
            return;
        }
        if (casting > 0) {
            casting--;
            return;
        }
        rest = Math.max(0, rest - 1);
        nextCast--;
        nextGladius--;
        nextRose--;
        nextCacti--;
        nextTulips--;
        Vec3 to = target.position().subtract(self.position()).multiply(1, 0, 1);
        double far = to.horizontalDistance();
        if (rest == 0) {
            // (Its JUICE for one skill more: that one surely its cacti, and its knees give way. Else its cacti as any
            // other of its skills, when its old ones are gone.)
            boolean last = JuiceUtil.get(self).current() < 2 * StrangerDuel.COST;
            if (last || cactiAsked || nextCacti <= 0 && !cacti.any()) {
                self.swing(InteractionHand.MAIN_HAND, true);
                cacti.sink();
                cacti.call(self, arena, random());
                spend();
                cactiCalls++;
                cactiAsked = false;
                nextCacti = CACTI_EVERY + random().nextInt(CACTI_EVERY_MORE);
                if (last) {
                    StrangerFight.duel().exhaust();
                    rest = REST;
                } else {
                    called(CACTI_CALLS);
                }
                return;
            }
            if (tulipsAsked || nextTulips <= 0 && !tulips.any() && (far <= TULIPS_TO || !(arena instanceof StrangerArena.Wild))) {
                send(target, tulips, arena);
                return;
            }
            if (nextRose <= 0 && !roses.any() && !roses.gripped(target.getUUID()) && far <= ROSE_NEAR) {
                self.swing(InteractionHand.MAIN_HAND, true);
                roses.cast(self, Roses.aim(self.position(), target.position(), arena, random()));
                spend();
                roseCalls++;
                nextRose = ROSE_EVERY + random().nextInt(ROSE_EVERY_MORE);
                called(ROSE_CALLS);
                return;
            }
            if (nextGladius <= 0 && !gladius.any() && far >= GLADIUS_FROM && far <= GLADIUS_TO) {
                stab(target, gladius, arena);
                return;
            }
            if (nextCast <= 0 && !vines.any()) {
                call(target, vines, arena);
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
        go(arena.steer(self.position(), way), runs, arena.rough() && self.horizontalCollision && self.onGround());
        if (nextHit > 0) {
            nextHit--;
        }
        if (far <= REACH && Math.abs(target.getY() - self.getY()) < 2 && nextHit == 0 && facing(target)
                && StrangerFight.duel().strike(self, target)) {
            nextHit = HITS - StrangerDuel.RECOVERS;
        }
    }

    /** What one of its skills takes of its JUICE. */
    private void spend() {
        Juice juice = JuiceUtil.get(self);
        JuiceUtil.setAndSync(self, juice.withCurrent(Math.max(0, juice.current() - StrangerDuel.COST)));
    }

    /** It stands for {@code ticks} as it calls; and lets a moment go by before the next call. */
    private void called(int ticks) {
        casting = ticks;
        rest = REST;
    }

    /** Its vines called up: it stands and shoots them out of itself one after another at whom it is after. */
    private void call(ServerPlayer target, WiltedVines vines, StrangerArena arena) {
        vines.calls(self);
        spend();
        shots = WiltedVines.LEAST + random().nextInt(WiltedVines.MOST - WiltedVines.LEAST + 1);
        shot = nextShot = 0;
        casts++;
        shoot(target, vines, arena);
    }

    /** The next of them, when its time comes: a snap of the shears, and a vine out of its body. */
    private void shoot(ServerPlayer target, WiltedVines vines, StrangerArena arena) {
        if (--nextShot > 0) {
            return;
        }
        Vec3 going = was.size() < 2 ? Vec3.ZERO : was.getLast().subtract(was.getFirst()).scale(1.0 / (was.size() - 1));
        double floor = arena.ground(target.getX(), target.getZ(), target.getY());
        WiltedVines.Vine vine = WiltedVines.aimed(self.position(), target.position(), going, shot % 3 == 2,
                Double.isNaN(floor) ? target.getY() - 1 : floor, random());
        self.swing(InteractionHand.MAIN_HAND, true);
        vines.cast(self, java.util.List.of(vine));
        shot++;
        nextShot = WiltedVines.APART + random().nextInt(WiltedVines.APART_MORE);
        if (--shots == 0) {
            // The last: it stands till it is back in it.
            called(vine.life());
            nextCast = EVERY + random().nextInt(EVERY_MORE);
        }
    }

    /** Turned on whom it is after, the shears raised and driven into the boards: the corridor marked where it points. */
    private void stab(ServerPlayer target, Gladius gladius, StrangerArena arena) {
        looks(target.getEyePosition(), 180);
        self.setXRot(0);
        gladius.cast(self, Gladius.aim(self.position(), Vec3.directionFromRotation(0, self.getYRot()), arena, random()));
        spend();
        gladiusCalls++;
        locked = true;
        nextGladius = GLADIUS_EVERY + random().nextInt(GLADIUS_EVERY_MORE);
        called(GLADIUS_CALLS);
    }

    /** Its tulips: turned the way their rows will go, a hand swept that way, the first of them marked at the edge. */
    private void send(ServerPlayer target, Tulips tulips, StrangerArena arena) {
        Tulips.Cast cast = Tulips.aim(self.position(), target.position(), arena, random());
        looks(self.getEyePosition().add(cast.way()), 180);
        self.setXRot(0);
        tulips.cast(self, cast);
        spend();
        tulipCalls++;
        tulipsAsked = false;
        locked = true;
        nextTulips = TULIPS_EVERY + random().nextInt(TULIPS_EVERY_MORE);
        called(TULIPS_CALLS);
    }

    /** How many times it has called the cacti up; its gladioli; its roses; its tulips. */
    int cactiCalls() {
        return cactiCalls;
    }

    int gladiusCalls() {
        return gladiusCalls;
    }

    int roseCalls() {
        return roseCalls;
    }

    int tulipCalls() {
        return tulipCalls;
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

    /** Its keys: that way (in the world), running or not, jumping up a step in its way or not. */
    private void go(Vec3 way, boolean runs, boolean jumps) {
        Vec3 ahead = Vec3.directionFromRotation(0, self.getYRot()), left = new Vec3(ahead.z, 0, -ahead.x);
        double length = way.horizontalDistance();
        if (length > 1) {
            way = way.scale(1 / length);
        }
        self.zza = (float) way.dot(ahead);
        self.xxa = (float) way.dot(left);
        self.setSprinting(runs && self.zza > 0.5F);
        self.setJumping(jumps);
    }
}
