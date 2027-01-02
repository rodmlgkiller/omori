package com.omori.omorimod.stranger;

import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * What STRANGER does in its fight, each tick (as MirrorBrain does for OMORI?: by the keys and hits of a player, moved and
 * hurt by the server's own rules): after whoever of OMORI's is nearest, cutting with the GARDEN SHEARS up close, going
 * round; and every few seconds it stands and shoots its vines out of itself one after another at whom it is after
 * (WiltedVines). Now and then,
 * its GLADIUS (Gladius), the shears driven into the boards toward whom it is after, and held there; its roses (Roses) all
 * about it, when they are near; its tulips, row after row across the stage (Tulips); its sunflowers, one to three, apart
 * from each other (SunflowerPatch); and its cacti (CactusField). Each takes 50 of its JUICE; the last it can pay for is surely
 * its cacti (the user: "garantizados de aparecer cuando basil vaya a intentar recuperarse"), after which its knees give
 * way (StrangerDuel). Its attack with the shears is seen coming (StrangerDuel#strike).
 * <p>
 * Its second phase (BASIL's SOMETHING round it, everything of its dried up: the user, 2026-12-28, "mas difficiles y
 * desordenados"): its skills come sooner and in no set order, now and then one on the heels of another; its vines shoot
 * in bursts, some out of the ground about whom it is after; its tulips cross from two sides at once; its sunflowers drop
 * little ones that come back to it. Its JUICE spent, no cacti then: down on its hands and knees at once (StrangerDuel).
 * <p>
 * Each of its waits, and which of its skills it has, as the settings of OMORI's enemies say (StrangerFight#rules).
 */
public final class StrangerBrain {

    /** Ticks: before the first call of the vines; between one call's last vine back and the next call; between cuts. */
    public static final int FIRST = 40, EVERY = 90, EVERY_MORE = 40, HITS = 20;
    /** Ticks: standing as it calls the cacti up (not its last: StrangerDuel); before the first; between one and the next. */
    public static final int CACTI_CALLS = 30, CACTI_FIRST = 300, CACTI_EVERY = 760, CACTI_EVERY_MORE = 240;
    /** Ticks: in its stab (client/StrangerStabPose) for its gladioli; before the first; between one and the next. */
    public static final int GLADIUS_CALLS = 30, GLADIUS_FIRST = 120, GLADIUS_EVERY = 200, GLADIUS_EVERY_MORE = 80;
    /** Ticks: standing as it calls its roses up; before the first; between one call and the next. */
    public static final int ROSE_CALLS = 22, ROSE_FIRST = 170, ROSE_EVERY = 260, ROSE_EVERY_MORE = 100;
    /** Ticks: standing as it sends its tulips (client/StrangerSweepPose); before the first; between one call and the next. */
    public static final int TULIPS_CALLS = 24, TULIPS_FIRST = 220, TULIPS_EVERY = 300, TULIPS_EVERY_MORE = 100;
    /** Ticks: standing as it calls its sunflowers up; before the first; between one call and the next. */
    public static final int SUNFLOWERS_CALLS = 30, SUNFLOWERS_FIRST = 150, SUNFLOWERS_EVERY = 900, SUNFLOWERS_EVERY_MORE = 300;
    /** Out of its egg (no stage to cross), blocks: how far the one it is after may be for them. */
    private static final double TULIPS_TO = 14;
    /** Ticks after one of these calls before another begins. */
    private static final int REST = 24;
    /**
     * Its second phase: how much sooner its skills come back; ticks after one before another; how often one comes on the
     * heels of another, and after how long; of its vines, how many come out of the ground about whom it is after; the
     * first of each.
     */
    private static final float DRY_SOONER = 0.65F, DOUBLES = 0.3F, ROOTED = 0.45F;
    private static final int REST_DRY = 14, AGAIN_DRY = 6, VINES_DRY = 30, GLADIUS_DRY = 70, ROSE_DRY = 110, TULIPS_DRY = 150,
            CACTI_DRY = 220, SUNFLOWERS_DRY = 90;
    /** Its second phase, held braced: ticks without one of its skills thrown, past which one comes all the same. */
    static final int HELD_BACK = 100;
    /** Blocks: how near and far the one it is after is, for its gladioli; how near, for its roses. */
    private static final double GLADIUS_FROM = 2.5, GLADIUS_TO = 14, ROSE_NEAR = 8;
    /** How near it cuts from (blocks, centre to centre), and nearer than which it steps back. */
    static final double REACH = 3.0;
    private static final double CLOSE = 1.8;
    private static final float TURNS = 25;

    private final StrangerPlayer self;
    private int casting, nextCast, nextHit, side = 1, sideFor = 40, casts, cactiCalls;
    /** For tests: its cacti asked for; its tulips, vines, gladioli, roses. */
    private boolean cactiAsked, tulipsAsked, vinesAsked, gladiusAsked, roseAsked;
    private int rest, nextGladius, nextRose, nextCacti, gladiusCalls, roseCalls;
    private int nextTulips, tulipCalls;
    private int nextSunflowers, sunflowerCalls;
    private boolean sunflowersAsked;
    /** Of the vines of this call: how many are still to shoot, how many have, ticks till the next. */
    private int shots, shot, nextShot;
    /** Driven into the boards or sending its tulips: it looks where they go, not after anyone. */
    private boolean locked;
    /** Ticks since it last threw one of its skills (each vine counts); whether its vines are coming out of it braced. */
    private int unthrown;
    private boolean pressed;
    private UUID after;
    /** Where the one it is after was, the last few ticks (where it is going). */
    private final ArrayDeque<Vec3> was = new ArrayDeque<>();

    StrangerBrain(StrangerPlayer self) {
        this.self = self;
        nextHit = rules().waitBasic(HITS);
        from(FIRST, GLADIUS_FIRST, ROSE_FIRST, TULIPS_FIRST, CACTI_FIRST, SUNFLOWERS_FIRST);
    }

    private static FoeRules rules() {
        return StrangerFight.rules();
    }

    /** So long till the first of each of its skills. */
    private void from(int vines, int gladius, int roses, int tulips, int cacti, int sunflowers) {
        FoeRules rules = rules();
        nextCast = rules.wait(StrangerSheets.VINES, vines);
        nextGladius = rules.wait(StrangerSheets.GLADIUS, gladius);
        nextRose = rules.wait(StrangerSheets.ROSES, roses);
        nextTulips = rules.wait(StrangerSheets.TULIPS, tulips);
        nextCacti = rules.wait(StrangerSheets.CACTI, cacti);
        nextSunflowers = rules.wait(StrangerSheets.SUNFLOWERS, sunflowers);
    }

    /** So long till that one of its skills comes again: sooner in its second phase. */
    private int again(FoeSkill skill, int every, int more) {
        int ticks = every + random().nextInt(more);
        return rules().wait(skill, StrangerFight.dry() ? sooner(ticks) : ticks);
    }

    /** Whether it has any of its skills (those of its JUICE). */
    private static boolean hasSkills() {
        return StrangerFight.does(StrangerSheets.VINES) || StrangerFight.does(StrangerSheets.GLADIUS) || StrangerFight.does(StrangerSheets.ROSES)
                || StrangerFight.does(StrangerSheets.TULIPS) || growsSunflowers() || StrangerFight.does(StrangerSheets.CACTI);
    }

    /** Whether it grows its SUNFLOWERS: dried, they are there for the LITTLE ONES in them. */
    private static boolean growsSunflowers() {
        return StrangerFight.does(StrangerSheets.SUNFLOWERS) && (!StrangerFight.dry() || StrangerFight.does(StrangerSheets.LITTLE_ONES));
    }

    /** Its second phase begins: its skills' timers anew, its vines first. */
    void withers() {
        casting = rest = shots = unthrown = 0;
        locked = pressed = false;
        from(VINES_DRY, GLADIUS_DRY, ROSE_DRY, TULIPS_DRY, CACTI_DRY, SUNFLOWERS_DRY);
    }

    /** For tests: the next call now. */
    void callNow() {
        vinesAsked = true;
        nextCast = 0;
        casting = rest = shots = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
        nextSunflowers = Math.max(nextSunflowers, SUNFLOWERS_EVERY);
    }

    /** For tests: its skills' timers as at the fight's start. */
    void freshForTests() {
        casting = rest = shots = unthrown = 0;
        pressed = false;
        cactiAsked = tulipsAsked = vinesAsked = gladiusAsked = roseAsked = sunflowersAsked = false;
        from(FIRST, GLADIUS_FIRST, ROSE_FIRST, TULIPS_FIRST, CACTI_FIRST, SUNFLOWERS_FIRST);
    }

    /** For tests: its sunflowers now. */
    void sunflowersNow() {
        sunflowersAsked = true;
        casting = rest = shots = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
    }

    /** A tick at its attack or its tendril's (StrangerDuel): the time to its skills goes on. */
    void waits() {
        unthrown++;
        rest = Math.max(0, rest - 1);
        nextCast--;
        nextGladius--;
        nextRose--;
        nextCacti--;
        nextTulips--;
        nextSunflowers--;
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
        nextSunflowers = Math.max(nextSunflowers, SUNFLOWERS_EVERY);
    }

    void gladiusNow() {
        gladiusAsked = true;
        nextGladius = 0;
        casting = rest = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
        nextSunflowers = Math.max(nextSunflowers, SUNFLOWERS_EVERY);
    }

    void roseNow() {
        roseAsked = true;
        nextRose = 0;
        casting = rest = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextTulips = Math.max(nextTulips, TULIPS_EVERY);
        nextSunflowers = Math.max(nextSunflowers, SUNFLOWERS_EVERY);
    }

    void tulipsNow() {
        tulipsAsked = true;
        casting = rest = 0;
        nextCacti = Math.max(nextCacti, CACTI_EVERY);
        nextSunflowers = Math.max(nextSunflowers, SUNFLOWERS_EVERY);
    }

    /** It covers itself (StrangerCocoon): what it was calling up or shooting left off, and a moment before the next. */
    void interrupt() {
        if (shots > 0) {
            nextCast = rules().wait(StrangerSheets.VINES, EVERY + random().nextInt(EVERY_MORE));
        }
        shots = casting = 0;
        locked = pressed = false;
        rest = Math.max(rest, rests());
        go(Vec3.ZERO, false, false);
    }

    /**
     * Its second phase, braced against the hits on it (StrangerFight#think): hit after hit can hold it so, and none of its
     * skills comes (the user, 2026-12-30: "al estar stuneado al recibir golpes stranger siga lanzando abilidades si lleva
     * mas de 5 segundos sin lanzar nada"). More than 5 s without one, one comes all the same, braced as it is; its vines,
     * then or held up, go on to the last of them.
     */
    void braced(List<ServerPlayer> targets, StrangerArena arena) {
        ServerPlayer target = follows(targets);
        if (target == null || !StrangerFight.dry() || !pressed && unthrown <= rules().wait(HELD_BACK)) {
            return;
        }
        if (shots > 0) {
            pressed = true;
            shoot(target, StrangerFight.vines(), arena);
            return;
        }
        pressed = false;
        // (Its JUICE short of one: none; down it goes, as ever (StrangerDuel#heldTooLong).)
        if (JuiceUtil.get(self).current() < StrangerDuel.cost()) {
            return;
        }
        double far = target.position().subtract(self.position()).horizontalDistance();
        float yaw = self.getYRot(), pitch = self.getXRot();
        // (One that is ready; else one that is not yet, its timer or no.)
        if (!dryCall(targets, target, far, arena, false)) {
            dryCall(targets, target, far, arena, true);
        }
        // (Not left standing to call it after, nor turned from who is at it.)
        casting = 0;
        locked = false;
        self.setYRot(yaw);
        self.setYHeadRot(yaw);
        self.setXRot(pitch);
        pressed = shots > 0;
    }

    /** Whom it is after now, the nearest, noting where they have been the last few ticks; or null. */
    private ServerPlayer follows(List<ServerPlayer> targets) {
        ServerPlayer target = targets.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(self))).orElse(null);
        if (target == null) {
            was.clear();
            return null;
        }
        if (!target.getUUID().equals(after)) {
            after = target.getUUID();
            was.clear();
        }
        was.addLast(target.position());
        while (was.size() > 6) {
            was.removeFirst();
        }
        return target;
    }

    void tick(List<ServerPlayer> targets, StrangerArena arena) {
        WiltedVines vines = StrangerFight.vines();

        CactusField cacti = StrangerFight.cacti();
        Gladius gladius = StrangerFight.gladius();
        Roses roses = StrangerFight.roses();
        Tulips tulips = StrangerFight.tulips();
        go(Vec3.ZERO, false, false);
        unthrown++;
        ServerPlayer target = follows(targets);
        if (target == null) {
            return;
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
        nextSunflowers--;
        Vec3 to = target.position().subtract(self.position()).multiply(1, 0, 1);
        double far = to.horizontalDistance();
        if (nextCast <= 0 && !hasSkills()) {
            // (None of its skills to do: its JUICE goes all the same, or its knees would never give way.)
            spend();
            nextCast = again(StrangerSheets.VINES, EVERY, EVERY_MORE);
        }
        if (rest == 0 && StrangerFight.dry()) {
            if (dryCall(targets, target, far, arena, false)) {
                return;
            }
        } else if (rest == 0) {
            // (Its JUICE for one skill more: that one surely its cacti, and its knees give way. Else its cacti as any
            // other of its skills, when its old ones are gone.)
            boolean last = JuiceUtil.get(self).current() < 2 * StrangerDuel.cost();
            if (last) {
                if (StrangerFight.does(StrangerSheets.CACTI)) {
                    raiseCacti(targets, arena);
                } else {
                    spend();
                }
                StrangerFight.duel().exhaust();
                rest = REST;
                return;
            }
            if (cactiAsked || nextCacti <= 0 && !cacti.any() && StrangerFight.does(StrangerSheets.CACTI)) {
                raiseCacti(targets, arena);
                called(CACTI_CALLS);
                return;
            }
            if (sunflowersAsked || nextSunflowers <= 0 && !StrangerFight.sunflowers().any() && growsSunflowers()) {
                grow(targets, arena);
                return;
            }
            if (tulipsAsked || nextTulips <= 0 && !tulips.any() && (far <= TULIPS_TO || !(arena instanceof StrangerArena.Wild))
                    && StrangerFight.does(StrangerSheets.TULIPS)) {
                send(target, tulips, arena);
                return;
            }
            if (nextRose <= 0 && !roses.any() && !roses.gripped(target.getUUID()) && far <= ROSE_NEAR
                    && (roseAsked || StrangerFight.does(StrangerSheets.ROSES))) {
                bloom(target, roses, arena);
                return;
            }
            if (nextGladius <= 0 && !gladius.any() && far >= GLADIUS_FROM && far <= GLADIUS_TO
                    && (gladiusAsked || StrangerFight.does(StrangerSheets.GLADIUS))) {
                stab(target, gladius, arena);
                return;
            }
            if (nextCast <= 0 && !vines.any() && (vinesAsked || StrangerFight.does(StrangerSheets.VINES))) {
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
            nextHit = rules().waitBasic(HITS - StrangerDuel.RECOVERS);
        }
    }

    /**
     * Its second phase's next skill, if one is ready: any of them, in no order (its last still its cacti; a test's asked
     * for first); now and then another on its heels. {@code anyTime}: whatever their timers, its vines if nothing else.
     */
    private boolean dryCall(List<ServerPlayer> targets, ServerPlayer target, double far, StrangerArena arena, boolean anyTime) {
        CactusField cacti = StrangerFight.cacti();
        Gladius gladius = StrangerFight.gladius();
        Roses roses = StrangerFight.roses();
        Tulips tulips = StrangerFight.tulips();
        WiltedVines vines = StrangerFight.vines();
        List<Runnable> ready = new ArrayList<>();
        Runnable chosen = null;
        Runnable field = () -> {
            raiseCacti(targets, arena);
            called(CACTI_CALLS);
        };
        // (No JUICE for another: no cacti in this phase (the user, 2026-12-30); down on its hands and knees.)
        if (JuiceUtil.get(self).current() < StrangerDuel.cost()) {
            casting = 0;
            StrangerFight.duel().exhaust();
            rest = REST;
            return true;
        }
        if (cactiAsked) {
            chosen = field;
        } else if ((anyTime || nextCacti <= 0) && !cacti.any() && StrangerFight.does(StrangerSheets.CACTI)) {
            ready.add(field);
        }
        if (sunflowersAsked) {
            chosen = () -> grow(targets, arena);
        } else if ((anyTime || nextSunflowers <= 0) && !StrangerFight.sunflowers().any() && growsSunflowers()) {
            ready.add(() -> grow(targets, arena));
        }
        if (tulipsAsked) {
            chosen = () -> send(target, tulips, arena);
        } else if ((anyTime || nextTulips <= 0) && !tulips.any() && (far <= TULIPS_TO || !(arena instanceof StrangerArena.Wild))
                && StrangerFight.does(StrangerSheets.TULIPS)) {
            ready.add(() -> send(target, tulips, arena));
        }
        if (roseAsked) {
            chosen = () -> bloom(target, roses, arena);
        } else if ((anyTime || nextRose <= 0) && !roses.any() && !roses.gripped(target.getUUID()) && far <= ROSE_NEAR
                && StrangerFight.does(StrangerSheets.ROSES)) {
            ready.add(() -> bloom(target, roses, arena));
        }
        if (gladiusAsked) {
            chosen = () -> stab(target, gladius, arena);
        } else if ((anyTime || nextGladius <= 0) && !gladius.any() && far >= GLADIUS_FROM && far <= GLADIUS_TO
                && StrangerFight.does(StrangerSheets.GLADIUS)) {
            ready.add(() -> stab(target, gladius, arena));
        }
        if (vinesAsked) {
            chosen = () -> call(target, vines, arena);
        } else if ((anyTime || nextCast <= 0) && !vines.any() && StrangerFight.does(StrangerSheets.VINES)) {
            ready.add(() -> call(target, vines, arena));
        }
        if (chosen == null) {
            if (ready.isEmpty()) {
                if (!anyTime || !StrangerFight.does(StrangerSheets.VINES)) {
                    return false;
                }
                ready.add(() -> call(target, vines, arena));
            }
            chosen = ready.get(random().nextInt(ready.size()));
        }
        chosen.run();
        // (On the heels of this one, another: not while it shoots its vines, which holds it anyway.)
        if (shots == 0 && random().nextFloat() < DOUBLES) {
            rest = rules().wait(AGAIN_DRY);
            casting = Math.min(casting, 16);
        }
        return true;
    }

    /** Its cacti called up (dried ones in its second phase), and their share of its JUICE taken. */
    private void raiseCacti(List<ServerPlayer> targets, StrangerArena arena) {
        CactusField cacti = StrangerFight.cacti();
        self.swing(InteractionHand.MAIN_HAND, true);
        cacti.sink();
        boolean dry = StrangerFight.dry();
        if (dry) {
            cacti.callDry(self, arena, random(), targets);
        } else {
            cacti.call(self, arena, random());
        }
        spend();
        cactiCalls++;
        cactiAsked = false;
        nextCacti = again(StrangerSheets.CACTI, CACTI_EVERY, CACTI_EVERY_MORE);
    }

    /**
     * Its cocoon burst (StrangerCocoon), its JUICE gone at a stroke: its cacti at once, and its knees give way, as after
     * the last of its skills (in its second phase, no cacti: onto its hands and knees).
     */
    void collapse(List<ServerPlayer> targets, StrangerArena arena) {
        shots = casting = 0;
        locked = pressed = false;
        go(Vec3.ZERO, false, false);
        if (!StrangerFight.dry() && StrangerFight.does(StrangerSheets.CACTI)) {
            raiseCacti(targets, arena);
        }

        StrangerFight.duel().collapse(self);
        rest = REST;
    }

    /** Ticks of its second phase for {@code ticks} of its first. */
    private static int sooner(int ticks) {
        return (int) (ticks * DRY_SOONER);
    }

    /** Its sunflowers called up, apart from each other (the dried ones drop little ones: StrangerSunflower). */
    private void grow(List<ServerPlayer> targets, StrangerArena arena) {
        self.swing(InteractionHand.MAIN_HAND, true);
        StrangerFight.sunflowers().cast(self, arena, targets, random());
        spend();
        sunflowerCalls++;
        sunflowersAsked = false;
        nextSunflowers = again(StrangerSheets.SUNFLOWERS, SUNFLOWERS_EVERY, SUNFLOWERS_EVERY_MORE);
        called(SUNFLOWERS_CALLS);
    }

    /** Its roses called up all about it. */
    private void bloom(ServerPlayer target, Roses roses, StrangerArena arena) {
        boolean dry = StrangerFight.dry();
        self.swing(InteractionHand.MAIN_HAND, true);
        roses.cast(self, dry ? Roses.aimDry(self.position(), target.position(), arena, random())
                : Roses.aim(self.position(), target.position(), arena, random()));
        spend();
        roseCalls++;
        roseAsked = false;
        nextRose = again(StrangerSheets.ROSES, ROSE_EVERY, ROSE_EVERY_MORE);
        called(ROSE_CALLS);
    }

    /** What one of its skills takes of its JUICE. */
    private void spend() {
        unthrown = 0;
        Juice juice = JuiceUtil.get(self);
        JuiceUtil.setAndSync(self, juice.withCurrent(Math.max(0, juice.current() - StrangerDuel.cost())));
    }

    /** It stands for {@code ticks} as it calls; and lets a moment go by before the next call. */
    private void called(int ticks) {
        casting = ticks;
        rest = rests();
    }

    private static int rests() {
        return rules().wait(StrangerFight.dry() ? REST_DRY : REST);
    }

    /** Its vines called up: it stands and shoots them out of itself one after another at whom it is after. */
    private void call(ServerPlayer target, WiltedVines vines, StrangerArena arena) {
        vines.calls(self);
        spend();
        boolean dry = StrangerFight.dry();
        int least = dry ? WiltedVines.LEAST_DRY : WiltedVines.LEAST, most = dry ? WiltedVines.MOST_DRY : WiltedVines.MOST;
        shots = Math.max(1, rules().many(StrangerSheets.VINES, least + random().nextInt(most - least + 1)));
        vinesAsked = false;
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
        double under = Double.isNaN(floor) ? target.getY() - 1 : floor;
        boolean dry = StrangerFight.dry();
        // (Dry: half of them leading it, some up out of the ground about it, in bursts.)
        WiltedVines.Vine vine = dry
                ? WiltedVines.aimedDry(self.position(), target.position(), going, shot % 2 == 1, random().nextFloat() < ROOTED, under,
                arena, random())
                : WiltedVines.aimed(self.position(), target.position(), going, shot % 3 == 2, under, random());
        self.swing(InteractionHand.MAIN_HAND, true);
        vines.cast(self, java.util.List.of(vine));
        unthrown = 0;
        shot++;
        nextShot = !dry ? WiltedVines.APART + random().nextInt(WiltedVines.APART_MORE)
                : WiltedVines.SPACED_DRY * (random().nextInt(5) == 0 ? 9 + random().nextInt(6) : 1 + random().nextInt(3));
        if (--shots == 0) {
            pressed = false;
            // The last: it stands till it is back in it.
            called(vine.life());
            nextCast = again(StrangerSheets.VINES, EVERY, EVERY_MORE);
        }
    }

    /** Turned on whom it is after, the shears raised and driven into the boards: the corridor marked where it points. */
    private void stab(ServerPlayer target, Gladius gladius, StrangerArena arena) {
        boolean dry = StrangerFight.dry();
        looks(target.getEyePosition(), 180);
        self.setXRot(0);
        Vec3 facing = Vec3.directionFromRotation(0, self.getYRot());
        gladius.cast(self, dry ? Gladius.aimDry(self.position(), facing, arena, random())
                : Gladius.aim(self.position(), facing, arena, random()));
        spend();
        gladiusCalls++;
        gladiusAsked = false;
        locked = true;
        nextGladius = again(StrangerSheets.GLADIUS, GLADIUS_EVERY, GLADIUS_EVERY_MORE);
        called(GLADIUS_CALLS);
    }

    /** Its tulips: turned the way their rows will go, a hand swept that way, the first of them marked at the edge. */
    private void send(ServerPlayer target, Tulips tulips, StrangerArena arena) {
        boolean dry = StrangerFight.dry(), first = random().nextBoolean();
        Tulips.Cast cast = dry ? Tulips.aimDry(self.position(), target.position(), arena, random(), first, 0)
                : Tulips.aim(self.position(), target.position(), arena, random());
        looks(self.getEyePosition().add(cast.way()), 180);
        self.setXRot(0);
        tulips.cast(self, cast);
        if (dry) {
            // (A second sweep crossing the first, a moment behind.)
            tulips.cast(self, Tulips.aimDry(self.position(), target.position(), arena, random(), !first, 16));
        }
        spend();
        tulipCalls++;
        tulipsAsked = false;
        locked = true;
        nextTulips = again(StrangerSheets.TULIPS, TULIPS_EVERY, TULIPS_EVERY_MORE);
        called(TULIPS_CALLS);
    }


    /** How many times it has called the cacti up; its gladioli; its roses; its tulips; its sunflowers. */
    int sunflowerCalls() {
        return sunflowerCalls;
    }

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
