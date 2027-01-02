package com.omori.omorimod.twoside;

import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.followup.AngryFollowUps;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.followup.FrenzyChart;
import com.omori.omorimod.followup.HappyFollowUps;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.AngryStepPayload;
import com.omori.omorimod.network.HappyStepPayload;
import com.omori.omorimod.network.MementoStepPayload;
import com.omori.omorimod.network.SadStepPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.skill.SkillTimers;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.stats.EmotionCombat;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.toy.ToyUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What OMORI? does, as a player would (MirrorOmori): each tick it says which way it goes, where it looks, and whether it hits;
 * now and then, what else. It only does what a player's client can ask for, and the server's own rules say the rest.
 * <ul>
 *     <li>It sees where OMORI was a moment ago (SEES_LATE), and turns no faster than a hand does.</li>
 *     <li>Up close: in as its blow is charged, out of reach and round to a side as it is not; away from who winds up a skill or
 *     keeps the end of a third follow-up for it; low on HEART, off to eat something first.</li>
 *     <li>Skills: of those it has, the one that is worth most now ({@link #worth}): what each does on what OMORI feels, the
 *     HEART and JUICE there is, how near it is.</li>
 *     <li>Its knife: the PERFECT one's goes the moment someone is in its reach (the user's: "que tenga el tiempo de reaccion
 *     perfecto que tenia antes"); the other's not before a player would have seen them (REACTS).</li>
 *     <li>Follow-ups: of the three it has for what it feels it picks one, each as likely as the others, and saves up its ENERGY
 *     until it can do that one ({@link #plan}; the user's: "haz que tenga un 33% de elegir ahorrar hasta poder tirar ese follow
 *     up, de esa manera sera un 33% de probabilidad en cada uno"); then it picks again. What a player's hands do of them (FINAL STRIKE's timing, FRENZY's marks, TRICKSHOT's leap, TERMINATE's
 *     lines, MEMENTO MORI's words) it does too: the PERFECT one perfectly, the other as someone good at it does, wrong now and
 *     then.</li>
 * </ul>
 */
public final class MirrorBrain {

    /** How long ago what it sees was (ticks); how fast it turns (degrees a tick). */
    private static final int SEES_LATE = 3;
    private static final float TURNS = 34;
    /**
     * How long someone has been in its reach before the IMPERFECT one's knife goes (ticks: a little more than the 250 ms or so
     * anyone takes to do something about what they see), and up to so much more.
     */
    public static final int REACTS = 6, REACTS_MORE = 4;
    /** How often the IMPERFECT one gets each right: FINAL STRIKE's cuts, FRENZY's marks, TRICKSHOT's leap, TERMINATE's lines, a phrase of MEMENTO MORI's at the first go. */
    private static final float TIMES = 0.86F, MARKS = 0.975F, LEAPS = 0.9F, LINES = 0.85F, TYPES = 0.88F;
    /** With the ENERGY for the one it picked, how long it waits for the moment to do it (ticks) before it picks again. */
    private static final int PATIENCE = 600;
    /** Between a skill and the next at least so long, and up to so much more (ticks). */
    public static final int SKILL_EVERY = 55, SKILL_MORE = 45;
    /** ...and a follow-up and the next, whatever ENERGY it has; after it has eaten, after a toy, before it looks in its POCKET again. */
    public static final int FOLLOW_UP_EVERY = 50, FOLLOW_UP_MORE = 60, EATEN = 60, PLAYED = 40;
    /**
     * From one of each to the next as it comes, in a fight (ticks, measured at level 30): what holds it back is not the above
     * but its JUICE, its ENERGY, how low in HEART it is. Set to wait longer, it waits as many times this ({@link #again}).
     */
    public static final int SKILLS_APART = 135, FOLLOW_UPS_APART = 1000, SNACKS_APART = 400, TOYS_APART = 1500;

    private final MirrorOmori self;
    private final ArrayDeque<Vec3> seen = new ArrayDeque<>();
    @Nullable
    private ServerPlayer foe;
    private int ticks, side = 1, sideFor, nextSkill, nextFollowUp, nextItem, nextSnack, nextToy, flees, dodges, stuck, detour, detours, driven, word;
    /** Until when (ticks) a blow may still be its toy's. */
    private int toyed = -1;
    private int inReach, reacts, plan = -1, planFor = PATIENCE, wordIn;
    private boolean slips;
    @Nullable
    private FollowUp drives;
    /** (For tests: those it has done, in order.) */
    public final java.util.List<FollowUp> usedForTests = new java.util.ArrayList<>();
    /** (For tests: which of its three each was.) */
    public final java.util.List<Integer> tiersForTests = new java.util.ArrayList<>();
    /** Running off to have room for the follow-up it has saved up for: so many ticks more; not again before then. */
    private int room, roomAgain;
    private static final int ROOM = 40, ROOM_AGAIN = 160;
    private double fast;
    /** For tests: what it has done, by name; whether it only stands there. */
    public final Map<Did, Integer> did = new EnumMap<>(Did.class);
    public static boolean holdForTests;
    /** (And how often it did what its hands do right, and wrong.) */
    public int rights, wrongs;

    @Nullable
    public FollowUp doingForTests() {
        return drives;
    }

    public enum Did {
        HIT, SKILL, FOLLOW_UP, EAT, TOY, DODGE, FLEE
    }

    MirrorBrain(MirrorOmori self) {
        this.self = self;
        nextSkill = rules().wait(StrangerSheets.MIRROR_SKILLS, 40);
        nextFollowUp = rules().wait(StrangerSheets.MIRROR_FOLLOW_UPS, 60);
        nextItem = rules().wait(30);
    }

    /** How long till it may do that again, {@code comes} as it comes: set to wait longer, as many times what there is from one to the next then. */
    private static int again(FoeSkill skill, int comes, int apart) {
        int set = rules().wait(skill, comes);
        return set <= comes ? set : Math.max(set, rules().wait(skill, apart));
    }

    private static FoeRules rules() {
        return MirrorRules.rules();
    }

    /** Which of what it does a blow of its is: its knife's, a skill's, a follow-up's or its toy's. */
    public FoeSkill blow(DamageSource source) {
        return !source.is(OmoriDamageTypes.IS_SKILL) ? StrangerSheets.MIRROR_KNIFE
                : ticks <= toyed && source.is(OmoriDamageTypes.SKILL_FIXED_CERTAIN) ? StrangerSheets.MIRROR_TOYS
                : drives != null ? StrangerSheets.MIRROR_FOLLOW_UPS : StrangerSheets.MIRROR_SKILLS;
    }

    private void did(Did what) {
        did.merge(what, 1, Integer::sum);
    }

    private RandomSource random() {
        return self.getRandom();
    }

    // ---------------------------------------------------------------- a tick

    void tick() {
        ticks++;
        go(Vec3.ZERO, false, false);
        foe = self.foes().stream().filter(p -> !p.isCreative())
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(self) * (p == foe ? 0.6 : 1))).orElse(null);
        if (foe == null) {
            seen.clear();
            return;
        }
        if (seen.isEmpty() || seen.peekLast().distanceToSqr(foe.position()) > 64) {
            seen.clear();
        }
        seen.addLast(foe.position());
        while (seen.size() > SEES_LATE + 1) {
            seen.removeFirst();
        }
        looks(seen.peekFirst().add(0, foe.getBbHeight() * 0.8, 0), TURNS);
        double near = apart();
        if (near > reach() + 0.4) {
            inReach = 0;
        } else if (near <= reach() && inReach++ == 0) {
            reacts = perfect() ? 0 : rules().warning(StrangerSheets.MIRROR_KNIFE, REACTS + random().nextInt(REACTS_MORE + 1));
        }
        planFor--;
        if (!self.fights() || holdForTests) {
            return;
        }
        if (follows()) {
            return;
        }
        if (FollowUps.held(self)) {
            return;
        }
        nextSkill--;
        nextFollowUp--;
        nextItem--;
        nextSnack--;
        nextToy--;
        double far = apart();
        if (!items(far) && !followUp(far)) {
            skill(far);
        }
        moves(far);
    }

    private boolean perfect() {
        return self.version() == MirrorOmori.Version.PERFECT;
    }

    /** Whether it gets that right this time: the PERFECT one, always. */
    private boolean right(float often) {
        boolean is = perfect() || random().nextFloat() < often;
        rights += is ? 1 : 0;
        wrongs += is ? 0 : 1;
        return is;
    }

    private double reach() {
        return self.entityInteractionRange() - 0.35;
    }

    /** How far apart the two are (blocks between their bodies). */
    private double apart() {
        return self.position().subtract(foe.position()).horizontalDistance() - (self.getBbWidth() + foe.getBbWidth()) / 2;
    }

    private void looks(Vec3 at, float most) {
        Vec3 to = at.subtract(self.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        yaw = self.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - self.getYRot()), -most, most);
        self.setYRot(yaw);
        self.setYHeadRot(yaw);
        self.setXRot(Mth.clamp(self.getXRot() + Mth.clamp(pitch - self.getXRot(), -most, most), -90, 90));
    }

    /** Its keys: that way (in the world), running or not, jumping or not. */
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

    // ---------------------------------------------------------------- where it goes, and its knife

    /** Whether OMORI has the end of a third follow-up ready for whom its knife hits first, or runs flat out. */
    private boolean dreads() {
        return AngryFollowUps.phaseForTests(foe) == AngryFollowUps.PRIMED || MementoMori.phaseForTests(foe) == 1
                || HappyFollowUps.phaseForTests(foe) == HappyFollowUps.RUNNING;
    }

    private float health() {
        return self.getHealth() / self.getMaxHealth();
    }

    private void moves(double far) {
        Vec3 to = foe.position().subtract(self.position()).multiply(1, 0, 1);
        to = to.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : to.normalize();
        if (--sideFor <= 0) {
            side = random().nextBoolean() ? 1 : -1;
            sideFor = 14 + random().nextInt(26);
        }
        Vec3 aside = new Vec3(to.z, 0, -to.x).scale(side), way;
        boolean stance = SadFollowUps.goingForTests(self) == FollowUp.STABBING_STANCE, runs = true, jumps = false;
        float charge = self.getAttackStrengthScale(0.5F), theirs = foe.getAttackStrengthScale(0.5F);
        double reach = reach();
        boolean ready = charge >= (stance ? 0.99F : 0.93F);
        if (dodges <= 0 && SkillTimers.busyTicks(foe) > 8 && far < 9 && random().nextFloat() < 0.12F && rules().may(StrangerSheets.MIRROR_DODGES)) {
            dodges = 12;
            did(Did.DODGE);
        }
        if (flees > 0) {
            // Off, round the place rather than into its edge; facing where it runs.
            flees--;
            way = to.scale(-1).add(aside.scale(0.5)).add(inward().scale(1.6));
            looks(self.getEyePosition().add(way.scale(5)), 60);
            jumps = self.onGround() && random().nextFloat() < 0.35F;
        } else if (dodges > 0) {
            dodges--;
            way = aside.add(to.scale(far < 4 ? -0.6 : 0));
            jumps = self.onGround() && dodges == 8;
        } else if (room > 0) {
            room--;
            way = to.scale(-1).add(aside.scale(0.3)).add(inward().scale(1.6));
            looks(self.getEyePosition().add(way.scale(5)), 60);
        } else if (dreads() && far < 7 && health() < 0.9F) {
            // Kept off, its blow still there for whoever comes too near.
            way = to.scale(-1).add(aside.scale(0.9));
        } else if (far > reach + 0.4) {
            way = to.add(aside.scale(far > 9 ? 0.15 : 0.4));
            jumps = self.onGround() && far > 7 && random().nextFloat() < 0.3F;
        } else if (ready) {
            way = to.scale(far > 1.2 ? 1 : 0.1).add(aside.scale(0.5));
        } else if (theirs > 0.8F && far < 3.2) {
            // Its own blow not charged, OMORI's is: out of its reach.
            way = to.scale(-1).add(aside.scale(0.8));
            runs = false;
            jumps = self.onGround() && random().nextFloat() < 0.08F;
        } else {
            way = aside.add(to.scale(far > 2 ? 0.4 : -0.3));
            runs = false;
        }
        if (flees <= 0) {
            way = way.add(inward());
        }
        // (Against a mirror's frame: round it.)
        // One way all along until it is past it; the other way next time, and for longer.
        stuck = self.horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
        if (far <= reach + 0.4) {
            detour = 0;
            detours = 0;
        } else if (stuck > 3 && detour <= 0) {
            side = detours % 2 == 0 ? side : -side;
            detour = Math.min(60, 14 + 12 * detours++);
            stuck = 0;
        }
        if (flees > 0) {
            way = stuck > 0 ? way.add(aside.scale(1.5)) : way;
        } else if (detour > 0) {
            detour--;
            sideFor = Math.max(sideFor, 2);
            aside = new Vec3(to.z, 0, -to.x).scale(side);
            way = aside.add(to.scale(self.horizontalCollision ? -0.35 : 0.15)).add(inward());
        }
        // (Out of TWOSIDE there are steps to jump up.)
        go(way, runs, jumps || self.loose() && self.horizontalCollision && self.onGround());
        if (ready && far <= reach && inReach >= reacts && Math.abs(foe.getY() - self.getY()) < 2.2 && facing() && self.hasLineOfSight(foe) && !recovering()) {
            hits();
        }
    }

    private boolean recovering() {
        return SadFollowUps.recovering(self);
    }

    private boolean facing() {
        Vec3 to = foe.position().subtract(self.position()).multiply(1, 0, 1);
        return to.lengthSqr() < 0.3 || to.normalize().dot(Vec3.directionFromRotation(0, self.getYRot())) > 0.86;
    }

    private void hits() {
        self.swing(InteractionHand.MAIN_HAND, true);
        self.attack(foe);
        did(Did.HIT);
    }

    /** Away from the edge of the place, more the nearer it is. */
    private Vec3 inward() {
        if (self.loose()) {
            return Vec3.ZERO;
        }
        Vec3 off = self.position().subtract(MirrorFight.middle());
        double most = 25;
        return new Vec3(Math.abs(off.x) > most ? -Math.signum(off.x) : 0, 0, Math.abs(off.z) > most ? -Math.signum(off.z) : 0);
    }

    // ---------------------------------------------------------------- its POCKET

    private boolean items(double far) {
        if (nextItem > 0) {
            return false;
        }
        PocketItem eats = null, drinks = null;
        Toy hurts = null, feels = null;
        for (PocketItem item : PocketItem.values()) {
            if (PocketUtil.get(self).count(item) > 0) {
                Toy toy = Toy.of(item);
                if (toy == null) {
                    eats = item.heart() > 0 ? item : eats;
                    drinks = item.juice() > 0 && item.heart() == 0 ? item : drinks;
                } else if (toy == Toy.BIG_RUBBER_BAND) {
                    hurts = toy;
                } else {
                    feels = toy;
                }
            }
        }
        float juice = JuiceUtil.get(self).current() / (float) Math.max(1, JuiceUtil.get(self).max());
        boolean snack = !PocketUtil.onSnackCooldown(self) && nextSnack <= 0 && rules().may(StrangerSheets.MIRROR_SNACKS), low = health() < 0.42F, dry = juice < 0.2F;
        if (snack && (low && eats != null || dry && drinks != null)) {
            // (Not under its knife: off first, unless there is hardly any HEART left to go off with.)
            if (far > 5 || health() < 0.15F || flees == 1) {
                if (MirrorRules.eats(self, low && eats != null ? eats : drinks)) {
                    self.swing(InteractionHand.OFF_HAND, true);
                    did(Did.EAT);
                    flees = 0;
                    nextSnack = again(StrangerSheets.MIRROR_SNACKS, EATEN, SNACKS_APART);
                    nextItem = Math.min(EATEN, nextSnack);
                    return true;
                }
            } else if (flees <= 0) {
                flees = 45;
                did(Did.FLEE);
            }
            return false;
        }
        if (far < 16 && random().nextFloat() < 0.02F && !PocketUtil.onCooldown(self, PocketItem.Category.TOYS) && nextToy <= 0 && rules().may(StrangerSheets.MIRROR_TOYS)) {
            if (hurts != null && health() < 0.85F && use(hurts, foe)) {
                return true;
            }
            if (feels != null) {
                Emotion makes = feels == Toy.SPARKLER ? Emotion.HAPPY : feels == Toy.PRESENT ? Emotion.ANGRY : Emotion.SAD;
                if (gain(makes, EmotionUtil.get(foe)) > 1.15) {
                    return use(feels, self);
                }
                if (gain(EmotionUtil.get(self), makes) > 1.15) {
                    return use(feels, foe);
                }
            }
        }
        return false;
    }

    private boolean use(Toy toy, ServerPlayer on) {
        if (ToyUtil.use(self, toy, true, List.of(on))) {
            self.swing(InteractionHand.OFF_HAND, true);
            did(Did.TOY);
            nextToy = again(StrangerSheets.MIRROR_TOYS, PLAYED, TOYS_APART);
            nextItem = Math.min(PLAYED, nextToy);
            toyed = ticks + toy.effectDelayTicks() + 1;
            return true;
        }
        return false;
    }

    /** How much better off it would be feeling that, against one feeling that, than it is now (OMORI's HAPPY over ANGRY over SAD). */
    private double gain(Emotion own, Emotion theirs) {
        return standing(own, theirs) / Math.max(0.1, standing(EmotionUtil.get(self), EmotionUtil.get(foe)));
    }

    private static double standing(Emotion own, Emotion theirs) {
        return EmotionCombat.damageMultiplier(own, theirs) / Math.max(0.1, EmotionCombat.damageMultiplier(theirs, own));
    }

    // ---------------------------------------------------------------- its skills

    private void skill(double far) {
        if (nextSkill > 0 || flees > 0 || recovering() || far > 18 || SkillTimers.busyTicks(self) > 0 || !rules().may(StrangerSheets.MIRROR_SKILLS)) {
            return;
        }
        SkillData has = SkillUtil.get(self);
        Skill best = null;
        double most = 30;
        for (int slot = 0; slot < SkillData.SLOTS; slot++) {
            Skill skill = has.skill(slot);
            if (skill == null || SkillTimers.cooldownTicks(self, skill) > 0 || JuiceUtil.get(self).current() < OmoriBattle.skillCost(self, skill)) {
                continue;
            }
            double worth = worth(skill, far) + random().nextInt(17) - 8;
            if (worth > most) {
                most = worth;
                best = skill;
            }
        }
        nextSkill = 6;
        if (best != null) {
            ServerPlayer on = best == Skill.SAD_POEM && gain(Emotion.SAD, EmotionUtil.get(foe)) > gain(EmotionUtil.get(self), Emotion.SAD) ? self : foe;
            int had = JuiceUtil.get(self).current();
            if (SkillUtil.cast(self, best, List.of(on))) {
                self.swing(InteractionHand.MAIN_HAND, true);
                did(Did.SKILL);
                nextSkill = best.durationTicks() + again(StrangerSheets.MIRROR_SKILLS, SKILL_EVERY / 2 + random().nextInt(SKILL_MORE), SKILLS_APART);
                // (Set to wait less, it takes as much less of its JUICE: it is that it waits for.)
                int took = had - JuiceUtil.get(self).current(), less = took - rules().wait(StrangerSheets.MIRROR_SKILLS, took);
                if (less > 0) {
                    JuiceUtil.setAndSync(self, JuiceUtil.get(self).withCurrent(JuiceUtil.get(self).current() + less));
                }
            }
        }
    }

    /** What that skill is worth now (about 30: nothing much; 60 and up: now). */
    private double worth(Skill skill, double far) {
        Emotion theirs = EmotionUtil.get(foe), own = EmotionUtil.get(self);
        Emotion family = theirs.family();
        float left = foe.getHealth() / foe.getMaxHealth(), juice = JuiceUtil.get(self).current() / (float) Math.max(1, JuiceUtil.get(self).max());
        double worth = switch (skill) {
            case SAD_POEM -> 24 + 90 * (Math.max(gain(Emotion.SAD, theirs), gain(own, Emotion.SAD)) - 1);
            case STAB -> own.family() == Emotion.SAD ? 62 : 48;
            case BREAD_SLICE -> left < 0.2F ? 60 : 40;
            case MOCK -> family == Emotion.ANGRY ? 66 : 26;
            case HACK_AWAY -> own.family() == Emotion.ANGRY ? 64 : 50;
            case OBSERVE -> did.getOrDefault(Did.SKILL, 0) == 0 ? 55 : 10;
            case LUCKY_SLICE -> own.family() == Emotion.HAPPY ? 60 : 44;
            case TRICK -> family == Emotion.HAPPY ? 68 : 26;
            case PAINFUL_TRUTH -> gain(Emotion.SAD, Emotion.SAD) > 1.1 ? 56 : 40;
            case SHUN -> family == Emotion.SAD ? 68 : 26;
            case STARE -> foe.hasEffect(com.omori.omorimod.effect.ModEffects.DEFENSE_DOWN) ? 5 : 54;
            case EXPLOIT -> family == Emotion.HAPPY || family == Emotion.SAD || family == Emotion.ANGRY ? 66 : 46;
            case FINAL_STRIKE -> 58 + 16 * (1 - left);
            case RED_HANDS -> 64;
            case VERTIGO, CRIPPLE, SUFFOCATE -> 56;
        };
        // (Dear for the JUICE there is left: less so.)
        return worth - (juice < 0.5F ? 14.0 * OmoriBattle.skillCost(self, skill) / 50 : 0) - (far > 12 ? 6 : 0);
    }

    // ---------------------------------------------------------------- its follow-ups

    /** One of its three, if it is the moment. */
    private boolean followUp(double far) {
        if (nextFollowUp > 0 || flees > 0 || FollowUps.busy(self) || FollowUps.armed(self) != null || !rules().may(StrangerSheets.MIRROR_FOLLOW_UPS)) {
            return false;
        }
        int energy = OmoriBattle.energy(self);
        FollowUp[] set = FollowUp.of(EmotionUtil.get(self));
        if (plan < 0) {
            plan = pick(random());
            planFor = PATIENCE;
        }
        FollowUp wants = set[plan], what = null;
        if (energy >= wants.energy(self) && FollowUps.why(self, wants) == null) {
            what = switch (wants) {
                case SPRINT -> far > 6 ? wants : null;
                case TRIP -> far < 9 ? wants : null;
                case TRICKSHOT -> far > HappyFollowUps.TRICKSHOT_NEAREST + 1 && far < 40 ? wants : null;
                case LACERATION -> far < 2.8 ? wants : null;
                case STABBING_STANCE -> far < 6 ? wants : null;
                case DEFENSIVE_RECOVERY -> health() < 0.95F ? wants : null;
                case FINAL_STRIKE -> far < 6 ? wants : null;
                case FRENZY -> far > 4 && far < 16 ? wants : null;
                // (Sat down, or behind its arms, a good while: only with room.)
                case TERMINATE, MEMENTO_MORI -> far > 8 || health() > 0.6F && far > 5 ? wants : null;
                default -> far < 5 ? wants : null;
            };
            boolean needsRoom = switch (wants) {
                case SPRINT, TRICKSHOT, FRENZY, TERMINATE, MEMENTO_MORI -> true;
                default -> false;
            };
            if (what == null && room <= 0 && ticks >= roomAgain && needsRoom && far < 8) {
                // (It has saved up for that one, and there is no room for it: off to make some.)
                room = ROOM;
                roomAgain = ticks + ROOM_AGAIN;
            }
            if (what == null && planFor <= 0) {
                // (The moment for it doesn't come: another.)
                plan = -1;
            }
        } else {
            // (Still saving up: it waits for the moment only once it can.)
            planFor = PATIENCE;
        }
        nextFollowUp = room > 0 ? 1 : 5;
        if (what == null || FollowUps.why(self, what) != null) {
            return false;
        }
        if (what == FollowUp.TRICKSHOT) {
            HappyFollowUps.use(self, what, foe);
        } else {
            FollowUps.choose(self, what);
        }
        if (FollowUps.armed(self) != what && !FollowUps.busy(self)) {
            return false;
        }
        did(Did.FOLLOW_UP);
        room = 0;
        usedForTests.add(what);
        tiersForTests.add(plan);
        plan = -1;
        nextFollowUp = again(StrangerSheets.MIRROR_FOLLOW_UPS, FOLLOW_UP_EVERY + random().nextInt(FOLLOW_UP_MORE), FOLLOW_UPS_APART);
        return true;
    }

    /** Which of its three follow-ups it saves up for next: each a third of the times. */
    public static int pick(net.minecraft.util.RandomSource random) {
        return random.nextInt(3);
    }

    /**
     * What its own hands and feet do of a follow-up that is going on: whether that is all it does now. (A player's client says
     * and does these: client/FollowUpClient, HappyClient, AngryClient, SadClient, MementoScreen.)
     */
    private boolean follows() {
        FollowUp now = FollowUps.running(self);
        now = now != null ? now : HappyFollowUps.goingForTests(self);
        now = now != null ? now : AngryFollowUps.goingForTests(self);
        now = now != null ? now : SadFollowUps.goingForTests(self);
        if (now == null && MementoMori.phaseForTests(self) >= 0) {
            now = FollowUp.MEMENTO_MORI;
        }
        if (now != drives) {
            drives = now;
            driven = 0;
            word = 0;
            fast = 0;
            slips = !right(LEAPS);
            wordIn = types();
        }
        if (now == null) {
            return false;
        }
        int t = driven++;
        switch (now) {
            case TRIP -> {
                if (t < FollowUps.TRIP_SHOVE) {
                    steps(FollowUps.TRIP_GAP, FollowUps.TRIP_SHOVE - 1 - t, FollowUps.TRIP_FASTEST);
                }
                return true;
            }
            case FINAL_STRIKE -> {
                if (t < FollowUps.FINAL_STRIKE_STEPS_IN) {
                    steps(FollowUps.FINAL_STRIKE_NEAR, FollowUps.FINAL_STRIKE_STEPS_IN - t, 0.5);
                }
                int[] cuts = SkillEffects.finalStrikeCuts();
                for (int i = 0; i < cuts.length; i++) {
                    if (cuts[i] == t) {
                        FollowUps.timed(self, i, right(TIMES));
                    }
                }
                return true;
            }
            case TRICKSHOT -> {
                return shoots();
            }
            case FRENZY -> {
                return drivesOn();
            }
            case TERMINATE -> {
                return charges(t);
            }
            case DEFENSIVE_RECOVERY -> {
                double far = apart();
                boolean heals = health() < 0.97F && far > 4.5 && JuiceUtil.get(self).current() >= SadFollowUps.healCost(self);
                SadFollowUps.step(self, SadStepPayload.MODE, heals ? SadFollowUps.HEALS : far < 4.5 ? SadFollowUps.PARRIES : SadFollowUps.NO_MODE);
                if (!heals && far >= 4.5) {
                    go(foe.position().subtract(self.position()).normalize().scale(-1).add(inward()), false, false);
                }
                return true;
            }
            case MEMENTO_MORI -> {
                if (MementoMori.phaseForTests(self) == 0) {
                    // (Its words typed as fast as hands do; the IMPERFECT one's, wrong at times, and begun again.)
                    if (++word > wordIn) {
                        word = 0;
                        wordIn = types();
                        MementoMori.step(self, MementoStepPayload.PHRASE, MementoMori.doneForTests(self));
                    }
                    return true;
                }
                return MementoMori.phaseForTests(self) > 1;
            }
            case LACERATION, CRIPPLING_STAB -> {
                return true;
            }
            // (SPRINT, STABBING STANCE, ATTACK AGAIN: it goes on fighting.)
            default -> {
                return false;
            }
        }
    }

    /** How long its next phrase takes it to type (ticks). */
    private int types() {
        return perfect() ? 30 : 72 + random().nextInt(42) + (right(TYPES) ? 0 : 60 + random().nextInt(100));
    }

    /** Along the ground to {@code gap} blocks from OMORI, there in so many ticks. */
    private void steps(double gap, int left, double fastest) {
        Vec3 to = foe.position().subtract(self.position()).multiply(1, 0, 1);
        double far = to.length(), goes = Mth.clamp((far - (self.getBbWidth() + foe.getBbWidth()) / 2 - gap) / Math.max(1, left), -fastest, fastest);
        push(far < 1e-3 ? Vec3.ZERO : to.scale(goes / far));
    }

    /** Moved so far this tick (what its legs would add gone; the ground's drag made up for). */
    private void push(Vec3 by) {
        self.setDeltaMovement(by.x, Math.min(0, self.getDeltaMovement().y), by.z);
        self.hasImpulse = true;
    }

    /** TRICKSHOT: its knife thrown, it runs at whom it is in, faster and faster, and leaps in time to kick it. */
    private boolean shoots() {
        if (HappyFollowUps.phaseForTests(self) != HappyFollowUps.STUCK) {
            fast = HappyFollowUps.CHARGE_FROM;
            if (HappyFollowUps.phaseForTests(self) == HappyFollowUps.KICKING && foe != null) {
                steps(0.2, 3, 1);
            }
            return true;
        }
        fast = Math.min(HappyFollowUps.CHARGE_FASTEST, fast + HappyFollowUps.CHARGE_FASTER);
        Vec3 to = foe.position().subtract(self.position()).multiply(1, 0, 1);
        push(to.lengthSqr() < 1e-3 ? Vec3.ZERO : to.normalize().scale(fast));
        // (Too late, once in so many: it runs right into it.)
        if (apart() < (slips ? 0.1 : HappyFollowUps.LEAPS_FROM + fast * HappyFollowUps.KICK_AT * 0.6)) {
            HappyFollowUps.step(self, HappyStepPayload.LEAP, 0, 0);
            self.setDeltaMovement(self.getDeltaMovement().x, 0.3, self.getDeltaMovement().z);
        }
        return true;
    }

    /** FRENZY: its run at OMORI, its hit, and OMORI driven on before it, its marks kept up with. */
    private boolean drivesOn() {
        int phase = HappyFollowUps.phaseForTests(self);
        double runs = self.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) * 2.8;
        if (phase == HappyFollowUps.RUNNING) {
            Vec3 to = foe.position().subtract(self.position()).multiply(1, 0, 1);
            push(to.lengthSqr() < 1e-3 ? Vec3.ZERO : to.normalize().scale(runs * HappyFollowUps.RUN_FASTER));
            if (apart() < self.entityInteractionRange() - 0.6 && facing() && self.getAttackStrengthScale(0.5F) > 0.9F) {
                hits();
            }
            word = 0;
        } else if (phase == HappyFollowUps.PUSHING) {
            // (Round, never out of the place; whoever is before it goes where its own client says.)
            Vec3 ahead = Vec3.directionFromRotation(0, self.getYRot()), off = self.loose() ? Vec3.ZERO : MirrorFight.middle().subtract(self.position()).multiply(1, 0, 1);
            Vec3 way = off.length() > 14 ? ahead.scale(4).add(off.normalize()) : ahead;
            looks(self.getEyePosition().add(way.normalize().scale(5)), 5);
            push(Vec3.directionFromRotation(0, self.getYRot()).scale(runs * HappyFollowUps.PUSH_FASTER));
            List<FrenzyChart.Mark> marks = FrenzyChart.marks();
            for (int i = FrenzyChart.FREE; i < marks.size(); i++) {
                if (Math.round(marks.get(i).at()) == word) {
                    HappyFollowUps.step(self, HappyStepPayload.NOTE, i, right(MARKS) ? 1 : 0);
                }
            }
            word++;
        }
        return true;
    }

    /** TERMINATE: its wrath gathered behind its arms, line by line, let go of when there is enough or OMORI is upon it; then for its knife. */
    private boolean charges(int t) {
        int phase = AngryFollowUps.phaseForTests(self);
        if (phase != AngryFollowUps.GUARDING) {
            return phase != AngryFollowUps.PRIMED;
        }
        if (t > AngryFollowUps.LINE_FIRST && t % 11 == 0) {
            AngryFollowUps.step(self, AngryStepPayload.LINE, word++, perfect() ? Math.round(AngryFollowUps.LINE_MOST * 1000)
                    : right(LINES) ? 90 + random().nextInt(230) : 0);
        }
        if (t > 150 || t > 70 && apart() < 2.5 && random().nextFloat() < 0.1F) {
            AngryFollowUps.step(self, AngryStepPayload.RELEASE, 0, 0);
        }
        return true;
    }
}
