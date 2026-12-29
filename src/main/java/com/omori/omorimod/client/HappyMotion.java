package com.omori.omorimod.client;

import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.FollowUpMotion.Cut;
import com.omori.omorimod.client.FollowUpMotion.Maker;
import com.omori.omorimod.client.FollowUpMotion.Pose;
import com.omori.omorimod.client.FollowUpMotion.Stroke;

import java.util.List;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.GROUND;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_WRIST;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;
import static com.omori.omorimod.client.FollowUpMotion.cutting;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * The motions of a HAPPY OMORI's follow-ups (followup/HappyFollowUps: SPRINT, TRICKSHOT, FRENZY; client/HappyClient
 * poses the player's model by them), made as client/FollowUpMotion's are and out of the same things (its poses, its
 * clips, its cuts made with its knife's edge): only numbers, drawn outside the game by tools/FollowUpPreview.
 * <p>
 * What goes on for as long as it lasts is a loop gone round as its player really moves, not a clip with a length of its
 * own: its run ({@link #run}: a stride's cycle, by how far it has gone; the faster, the further it leans and the more its
 * arms trail behind it), its cuts as it drives a target on ({@link Flurry}: one as each mark is due, each another way,
 * its legs running under them), and those it is done to ({@link #pinned}, {@link #driven}).
 */
public final class HappyMotion {

    /** A stride's cycle: its right foot down, passing, its left foot down, passing. */
    public static final float CYCLE = 8;

    private HappyMotion() {
    }

    /** That pose the other way round: what was its right's is its left's. (Its knife stays in its right hand: as its left arm was.) */
    static Pose mirrored(Pose of) {
        Pose p = of.copy();
        float[] v = p.v, w = of.v;
        v[ROOT_X] = -w[ROOT_X];
        v[ROOT_YAW] = -w[ROOT_YAW];
        v[TORSO_YAW] = -w[TORSO_YAW];
        v[TORSO_ROLL] = -w[TORSO_ROLL];
        v[HEAD_YAW] = -w[HEAD_YAW];
        v[HEAD_ROLL] = -w[HEAD_ROLL];
        for (int i = 0; i < 4; i++) {
            float sign = i == 1 || i == 2 ? -1 : 1;
            v[R_ARM_PITCH + i] = sign * w[L_ARM_PITCH + i];
            v[L_ARM_PITCH + i] = sign * w[R_ARM_PITCH + i];
            v[R_LEG_PITCH + i] = sign * w[L_LEG_PITCH + i];
            v[L_LEG_PITCH + i] = sign * w[R_LEG_PITCH + i];
        }
        v[R_ARM_SPIN] = -w[L_ARM_SPIN];
        v[L_ARM_SPIN] = -w[R_ARM_SPIN];
        return p;
    }

    /** A loop of four poses a quarter of {@link #CYCLE} apart, gone round and round: never at rest, the same at its end as at its beginning. */
    private static Clip loop(Pose a, Pose b, Pose c, Pose d) {
        float q = CYCLE / 4;
        return new Maker().pass(-2 * q, c).pass(-q, d).pass(0, a).pass(q, b).pass(2 * q, c).pass(3 * q, d).pass(4 * q, a).pass(5 * q, b).pass(6 * q, c)
                .clip(CYCLE, 0, 0, false, false);
    }

    // ---------------------------------------------------------------- its run

    /** Running, its arms going with its legs; and flat out, low, its arms trailing behind it, its knife back. */
    private static final Clip PUMPING, FLAT_OUT;

    static {
        // (Its right foot down before it: its left arm forward, its right shoulder back.)
        Pose down = pose().ground(0.55F).torso(0.4F, 0.2F, 0.03F).head(0.04F, -0.12F, 0)
                .rArm(0.85F, 0.1F, 0.2F, 1.45F).lArm(-1.05F, -0.1F, -0.2F, 1.7F)
                .rLeg(-1.0F, 0.02F, 0, 0.32F).lLeg(0.75F, 0, 0, 0.55F).root(0, 0.06F, 0).wrist(FollowUpMotion.WRIST_HELD * 0.5F);
        // (Over it: its left leg coming through, folded up behind it.)
        Pose over = pose().ground(1).torso(0.46F, 0.02F, 0).head(-0.03F, 0, 0)
                .rArm(0.1F, 0.05F, 0.15F, 1.6F).lArm(-0.2F, -0.05F, -0.15F, 1.6F)
                .rLeg(-0.05F, 0.02F, 0, 0.3F).lLeg(-0.25F, 0, 0, 1.95F).root(0, -0.03F, 0).wrist(FollowUpMotion.WRIST_HELD * 0.5F);
        PUMPING = loop(down, over, mirrored(down), mirrored(over));
        Pose flatDown = pose().ground(0.5F).torso(0.72F, 0.1F, 0.02F).head(0.05F, -0.06F, 0)
                .rArm(1.2F, 0.15F, 0.42F, 0.22F).lArm(1.15F, -0.15F, -0.45F, 0.2F)
                .rLeg(-1.15F, 0.02F, 0, 0.3F).lLeg(0.9F, 0, 0, 0.5F).root(0, 0.07F, 0).wrist(FollowUpMotion.WRIST_HELD);
        Pose flatOver = pose().ground(1).torso(0.78F, 0, 0).head(0, 0, 0)
                .rArm(1.28F, 0.12F, 0.38F, 0.3F).lArm(1.25F, -0.12F, -0.4F, 0.3F)
                .rLeg(-0.1F, 0.02F, 0, 0.35F).lLeg(-0.35F, 0, 0, 2.05F).root(0, -0.04F, 0).wrist(FollowUpMotion.WRIST_HELD);
        FLAT_OUT = loop(flatDown, flatOver, mirrored(flatDown), mirrored(flatOver));
    }

    /**
     * Its run, {@code phase} of a stride's cycle in (round and round), {@code much} of it showing through how it would be
     * standing (0: none; 1: all), {@code flat} of the way from running with its arms going to flat out (0 to 1): into
     * {@code v}.
     */
    public static void run(float phase, float flat, float[] v) {
        float at = ((phase % CYCLE) + CYCLE) % CYCLE;
        float[] a = new float[CHANNELS], b = new float[CHANNELS];
        PUMPING.sample(at, a);
        FLAT_OUT.sample(at, b);
        float k = FollowUpMotion.ease(flat);
        for (int c = 0; c < CHANNELS; c++) {
            v[c] = a[c] + (b[c] - a[c]) * k;
        }
    }

    /** A stride's cycle of its run as a clip (tools/FollowUpPreview draws it): with its arms going ({@code flat} false), or flat out. */
    public static Clip runClip(boolean flat) {
        return flat ? FLAT_OUT : PUMPING;
    }

    // ---------------------------------------------------------------- SPRINT's dash

    /**
     * SPRINT's dash past its target's side (its cut as it goes by, on tick {@code cut}): out of its run, low, its knife
     * across itself and its chest wound round after it; through and out to its side at arm's length as its target goes by
     * there, all of it turned after its arm, its edge first; carried on round, its head back at what it cut; and into its
     * run again.
     */
    public static Clip dash(float cut, float length) {
        Pose wound = cutting(FollowUpMotion.OUT_ACROSS, -0.95F, 0.5F, 0.75F).rArm(-1.25F, -1.35F, 0, 1.5F).head(-0.3F, 0.2F, 0)
                .rLeg(-1.05F, 0.02F, 0, 0.35F).lLeg(0.8F, 0, 0, 0.5F).root(0, -0.08F, 0);
        Pose through = cutting(FollowUpMotion.THROUGH, 0.1F, 0.45F, 0.95F).root(0, -0.14F, 0);
        Pose out = cutting(FollowUpMotion.OUT_SIDE, 0.95F, 0.32F, 1.0F).rArm(-1.5F, 1.25F, 0.2F, 0.12F).head(-0.2F, 0.55F, 0).root(0, -0.16F, 0);
        Pose round = cutting(FollowUpMotion.OUT_SIDE, 1.15F, 0.25F, 0.8F).rArm(-1.35F, 1.6F, 0.35F, 0.25F).head(-0.15F, 0.8F, 0).root(0, -0.1F, 0);
        Pose on = pose();
        run(CYCLE / 2, 1, on.v);
        wound.wrist(FollowUpMotion.WRIST_DRAWN);
        through.wrist(FollowUpMotion.WRIST_CUT);
        out.wrist(FollowUpMotion.WRIST_AFTER);
        round.wrist(FollowUpMotion.WRIST_AFTER);
        Stroke stroke = new Stroke(through, wound, out, round);
        for (int pass = 0; pass < 2; pass++) {
            stroke.turn(FollowUpMotion.hand(out.v).sub(FollowUpMotion.hand(wound.v)), 0);
        }
        Maker maker = new Maker().rest(0, wound).rest(cut - 2.2F, wound).pass(cut - 0.6F, through).pass(cut + 0.5F, out).rest(cut + 2.2F, round)
                .rest(length, on);
        FollowUpMotion.edgeAsItLands(maker, List.of(stroke), new int[]{Math.round(cut)}, length, () -> FollowUpMotion.offFloor(round));
        return maker.clip(length, 1.2F, 2.6F, true, false).blows(new float[]{cut}, 0.5F, 0.5F);
    }

    // ---------------------------------------------------------------- TRICKSHOT

    /**
     * TRICKSHOT's throw (its knife leaves its hand on tick {@code lets}): side on to whom it throws at, its knife back by
     * its ear, its other hand out at it, its weight on its back leg; then all of it round and over its front leg, its arm
     * whipped out after it; on down across itself; and off after its knife, leaning into its run.
     */
    public static Clip toss(float lets, float length) {
        Pose set = pose().torso(0.12F, 0.35F, 0).head(-0.05F, -0.2F, 0).rArm(-1.1F, 0.5F, 0.2F, 1.5F).lArm(-0.7F, -0.2F, -0.1F, 0.7F)
                .rLeg(0.2F, 0.2F, 0, 0.35F).lLeg(-0.3F, -0.1F, 0, 0.35F).root(0, 0, -0.04F);
        Pose cocked = pose().torso(-0.14F, 1.05F, 0.1F).head(0.08F, -0.7F, 0).rArm(-2.45F, 0.8F, 0.3F, 1.75F).lArm(-1.45F, -0.4F, -0.1F, 0.1F)
                .rLeg(0.42F, 0.32F, 0, 0.6F).lLeg(-0.62F, -0.15F, 0, 0.22F).root(0, -0.02F, -0.14F).wrist(0.2F);
        Pose whipped = pose().torso(0.5F, -0.8F, -0.1F).head(-0.42F, 0.45F, 0).rArm(-1.8F, -0.15F, 0.05F, 0.08F).lArm(0.7F, 0.1F, -0.45F, 0.6F)
                .rLeg(0.85F, 0.2F, 0, 0.32F).lLeg(-0.8F, -0.1F, 0, 0.9F).root(0, -0.03F, 0.36F).wrist(1.2F);
        Pose across = pose().torso(0.74F, -1.0F, -0.15F).head(-0.6F, 0.5F, 0).rArm(-0.7F, -0.95F, 0, 0.3F).lArm(0.95F, 0.1F, -0.5F, 0.4F)
                .rLeg(0.95F, 0.2F, 0, 0.5F).lLeg(-0.95F, -0.1F, 0, 1.15F).root(0, -0.06F, 0.46F);
        Pose off = pose();
        run(0, 1, off.v);
        return new Maker().rest(0, set).rest(lets - 1.8F, cocked).pass(lets, whipped).rest(lets + 2, across).rest(length, off)
                .clip(length, 1.4F, 2.5F, true, false);
    }

    /**
     * TRICKSHOT's drop kick (it leaves the floor as it begins; both feet into its target on tick {@code kick}): a last step,
     * low, its arms back; up and forward off it, its arms thrown up; drawn up into a ball in the air, going over backwards,
     * its feet coming round before it; then both legs shot out straight, all of it laid out flat behind its feet, its arms
     * flung wide (and stopped dead there a moment as it lands); off its target, its knees taking it, round onto its feet;
     * down in a crouch, a hand to the floor, its knife back in its other; and up.
     */
    public static Clip dropkick(float kick, float length) {
        Pose step = pose().torso(0.62F, 0, 0).head(-0.4F, 0, 0).rArm(0.95F, 0.1F, 0.3F, 0.35F).lArm(0.9F, -0.1F, -0.3F, 0.35F)
                .rLeg(-0.55F, 0.05F, 0, 1.15F).lLeg(0.35F, 0, 0, 0.95F).root(0, -0.02F, 0);
        Pose up = pose().ground(0).turned(0, 0.12F).torso(0.15F, 0, 0).head(-0.2F, 0, 0).rArm(-2.3F, 0.15F, 0.2F, 0.3F).lArm(-2.35F, -0.15F, -0.2F, 0.3F)
                .rLeg(0.4F, 0.03F, 0, 0.2F).lLeg(0.6F, 0, 0, 0.35F).root(0, 0.05F, 0);
        Pose ball = pose().ground(0).turned(0, -0.72F).torso(0.55F, 0, 0).head(0.1F, 0, 0).rArm(-0.75F, 0.1F, 1.1F, 0.5F).lArm(-0.75F, -0.1F, -1.1F, 0.5F)
                .rLeg(-1.9F, 0.06F, 0, 2.1F).lLeg(-1.95F, -0.06F, 0, 2.15F).root(0, 0.1F, 0);
        Pose coiled = pose().ground(0).turned(0, -1.22F).torso(0.42F, 0, 0).head(0.3F, 0, 0).rArm(-1.0F, 0.1F, 1.2F, 0.35F).lArm(-1.0F, -0.1F, -1.2F, 0.35F)
                .rLeg(-1.55F, 0.06F, 0, 1.75F).lLeg(-1.6F, -0.06F, 0, 1.8F).root(0, 0.14F, 0);
        Pose out = pose().ground(0).turned(0, -1.4F).torso(0.12F, 0, 0).head(0.5F, 0, 0).rArm(-1.45F, 0.1F, 1.35F, 0.12F).lArm(-1.45F, -0.1F, -1.35F, 0.12F)
                .rLeg(-0.1F, 0.05F, 0, 0).lLeg(-0.14F, -0.05F, 0, 0).root(0, 0.16F, 0.12F);
        Pose off = pose().ground(0).turned(0, -1.05F).torso(0.45F, 0, 0).head(0.3F, 0, 0).rArm(-1.2F, 0.1F, 1.0F, 0.5F).lArm(-1.2F, -0.1F, -1.0F, 0.5F)
                .rLeg(-1.0F, 0.06F, 0, 1.45F).lLeg(-1.05F, -0.06F, 0, 1.5F).root(0, 0.14F, 0);
        Pose over = pose().ground(0).turned(0, -0.4F).torso(0.5F, 0, 0).head(-0.1F, 0, 0).rArm(-0.9F, 0.2F, 0.9F, 0.6F).lArm(-0.9F, -0.2F, -0.9F, 0.6F)
                .rLeg(-0.6F, 0.1F, 0, 1.0F).lLeg(-0.75F, -0.1F, 0, 1.2F).root(0, 0.06F, 0);
        Pose landed = pose().torso(0.8F, 0.12F, 0).head(-0.42F, 0, 0).rArm(-0.5F, 0.4F, 0.6F, 0.7F).lArm(-1.0F, -0.1F, -0.15F, 0.25F)
                .rLeg(-1.15F, 0.2F, 0, 2.05F).lLeg(-1.3F, -0.2F, 0, 2.2F).root(0, 0, -0.1F);
        Pose rising = pose().torso(0.38F, 0.05F, 0).head(-0.15F, 0, 0).rArm(-0.3F, 0.1F, 0.2F, 0.5F).lArm(-0.3F, -0.05F, -0.12F, 0.5F)
                .rLeg(-0.55F, 0.1F, 0, 1.0F).lLeg(-0.65F, -0.1F, 0, 1.15F);
        float lands = kick + 6.5F;
        return new Maker().rest(0, step).pass(1.6F, up).pass(kick - 3.2F, ball).pass(kick - 1.2F, coiled).pass(kick, out).rest(kick + 1.4F, out.copy().root(0, 0.16F, 0.2F))
                .pass(kick + 3, off).pass(kick + 5, over).rest(lands + 1.2F, landed).pass(length - 5, rising).rest(length, pose())
                .clip(length, 0.8F, 3, false, false).blows(new float[]{kick}, 1.4F, 1.4F);
    }

    /**
     * One with TRICKSHOT's knife in it ({@code t}: ticks since it was hit; it is knocked back for {@code settles} of them):
     * thrown back by it, its arms flung out, its chest in round it; then held there, bent over it, its hands by its hilt,
     * its knees giving, swaying a little.
     */
    public static void pinned(float t, float settles, float[] v) {
        Pose struck = pose().ground(0.4F).torso(-0.5F, 0.1F, 0).head(-0.3F, 0, 0).rArm(-1.7F, 0.45F, 0.55F, 0.7F).lArm(-1.9F, -0.45F, -0.55F, 0.6F)
                .rLeg(-0.45F, 0.1F, 0, 0.7F).lLeg(-0.2F, -0.1F, 0, 0.45F).root(0, 0.04F, 0);
        Pose held = pose().torso(0.3F, 0.08F, 0).head(0.42F, 0, 0).rArm(-0.95F, -0.55F, 0, 1.65F).lArm(-1.0F, 0.55F, 0, 1.7F)
                .rLeg(0.22F, 0.14F, 0, 0.6F).lLeg(-0.2F, -0.14F, 0, 0.68F).root(0, 0, -0.04F);
        float k = FollowUpMotion.ease((t - settles * 0.45F) / (settles * 0.8F)), sway = (float) Math.sin(t * 0.22F) * 0.04F * k;
        Pose now = struck.towards(held, k);
        System.arraycopy(now.v, 0, v, 0, CHANNELS);
        v[TORSO_ROLL] += sway;
        v[HEAD_ROLL] -= sway * 0.6F;
    }

    // ---------------------------------------------------------------- FRENZY

    /**
     * FRENZY's start: down like a runner on its marks, a hand to the floor, its knife back, its back leg out behind it;
     * held, sinking a little more; and off, all of it thrown forward off its front leg.
     */
    public static Clip windup(float length) {
        Pose marks = pose().torso(0.98F, 0.1F, 0).head(-0.78F, 0, 0).rArm(1.0F, 0.2F, 0.35F, 0.55F).lArm(-0.62F, -0.1F, -0.1F, 0.12F)
                .rLeg(0.55F, 0.1F, 0, 0.95F).lLeg(-1.12F, -0.05F, 0, 1.65F).root(0, 0, -0.1F).wrist(FollowUpMotion.WRIST_HELD);
        Pose sunk = pose().torso(1.06F, 0.12F, 0).head(-0.7F, 0, 0).rArm(1.15F, 0.2F, 0.4F, 0.4F).lArm(-0.6F, -0.1F, -0.1F, 0.1F)
                .rLeg(0.6F, 0.1F, 0, 1.05F).lLeg(-1.2F, -0.05F, 0, 1.8F).root(0, -0.03F, -0.14F).wrist(FollowUpMotion.WRIST_HELD);
        Pose off = pose().ground(0.6F).torso(0.8F, -0.15F, 0).head(-0.7F, 0, 0).rArm(-0.9F, 0.1F, 0.2F, 1.5F).lArm(1.0F, -0.1F, -0.3F, 0.9F)
                .rLeg(-1.25F, 0.02F, 0, 1.3F).lLeg(0.95F, 0, 0, 0.15F).root(0, 0.05F, 0.3F).wrist(FollowUpMotion.WRIST_HELD);
        Pose on = pose();
        run(0, 1, on.v);
        return new Maker().rest(0, pose()).rest(length * 0.36F, marks).rest(length * 0.74F, sunk).pass(length * 0.9F, off).rest(length, on)
                .clip(length, 1.5F, 1.2F, false, false);
    }

    /**
     * Stopping out of a flat-out run: its feet dug in before it, all of it thrown back against its going, its arms out; its
     * knees taking the last of it; and up.
     */
    public static Clip brake(float length) {
        Pose dug = pose().torso(-0.32F, 0.25F, 0).head(0.24F, -0.15F, 0).rArm(-1.0F, 0.35F, 0.7F, 0.45F).lArm(-1.15F, -0.3F, -0.65F, 0.4F)
                .rLeg(-0.25F, 0.25F, 0, 0.95F).lLeg(-0.98F, -0.1F, 0, 0.25F).root(0, -0.06F, -0.05F);
        Pose low = pose().torso(0.25F, 0.15F, 0).head(-0.15F, -0.1F, 0).rArm(-0.5F, 0.25F, 0.4F, 0.6F).lArm(-0.6F, -0.2F, -0.4F, 0.6F)
                .rLeg(-0.2F, 0.2F, 0, 1.0F).lLeg(-0.85F, -0.1F, 0, 0.95F).root(0, -0.04F, 0);
        Pose from = pose();
        run(CYCLE / 2, 1, from.v);
        return new Maker().rest(0, from).pass(length * 0.22F, dug).rest(length * 0.5F, dug.towards(low, 0.4F)).pass(length * 0.72F, low).rest(length, pose())
                .clip(length, 1.0F, 3, false, false);
    }

    /**
     * Its cuts as it drives its target on: every way a knife cuts (the eight of a cutting diagram: level, one way and
     * back; down and up along each diagonal; straight down, straight up), so that no two running are the same (the user's,
     * having played it: "que haya variaciones en la animacion de los cortes para que no sea todo el rato la misma animacion
     * de corte": each lane had a cut of its own, and its first lane is alone for its first seconds: one cut over and over).
     */
    public static final int BACK = 0, ACROSS = 1, DOWN_ACROSS = 2, UP_BACK = 3, DOWN_BACK = 4, RISE = 5, CHOP = 6, UPPER = 7, KINDS = 8;
    /**
     * Where its knife arm ends a cut that goes up: out straight, up on its side, up across itself, up before it
     * (FollowUpMotion's places up there have its elbow bent, its hand by its head: where a cut down begins. A cut ended
     * so, its arm turned about itself for its edge, has its forearm folded back down before it).
     */
    private static final float[] HIGH_OUT = {-2.6F, 0.75F, 0.25F, 0.3F}, HIGH_OVER = {-2.5F, -0.7F, 0, 0.35F}, HIGH_BEFORE = {-2.85F, 0, 0.05F, 0.2F};
    private static final Cut[] CUT_KINDS = {FollowUpMotion.BACK, FollowUpMotion.ACROSS, FollowUpMotion.DOWN_ACROSS,
            new Cut(FollowUpMotion.LOW_ACROSS, FollowUpMotion.THROUGH, HIGH_OUT, -0.8F, 0.75F, 0.05F),
            new Cut(FollowUpMotion.HIGH_ACROSS, FollowUpMotion.THROUGH, FollowUpMotion.LOW_SIDE, -0.8F, 0.8F, 0.26F),
            new Cut(FollowUpMotion.LOW_SIDE, FollowUpMotion.THROUGH_LOW, HIGH_OVER, 0.55F, -0.6F, 0.02F),
            FollowUpMotion.CHOP,
            new Cut(FollowUpMotion.LOW_BEFORE, FollowUpMotion.THROUGH_LOW, HIGH_BEFORE, -0.2F, 0.15F, -0.06F)};
    /**
     * Which of them follow each without its arm having to go anywhere first: each begins about where the one before left
     * its knife (out to its side; across itself; low across; up on its side; low on its side; up across; low before it;
     * over its head). The first of each: back along the way it came.
     */
    private static final int[][] FOLLOWS = {{ACROSS, DOWN_ACROSS, RISE}, {BACK, DOWN_BACK, UP_BACK}, {UP_BACK, BACK, UPPER}, {DOWN_ACROSS, ACROSS, CHOP},
            {RISE, ACROSS, UPPER}, {DOWN_BACK, BACK, CHOP}, {UPPER, UP_BACK, RISE}, {CHOP, DOWN_ACROSS, DOWN_BACK}};
    /** A cut of those: drawn at its beginning, through its target at {@link #CUT_AT}, after at {@link #CUT_TICKS}. */
    public static final float CUT_AT = 2, CUT_TICKS = 4;
    /**
     * How much of its body goes with a cut (its chest's turn, of what the cut would have): the quickest, its arm's doing
     * for the most part; one with time before it and after, more of it; one it spins into, all of it.
     */
    private static final float[] MUCH = {0.5F, 0.7F, 0.95F};
    private static final Clip[][] CUTS = new Clip[KINDS][MUCH.length];
    /** The way its knife goes through its target in each of them: {to its right, up, forward}, as it faces; a length of one. */
    private static final float[][][] WAYS = new float[KINDS][MUCH.length][];

    static {
        for (int kind = 0; kind < KINDS; kind++) {
            Cut cut = CUT_KINDS[kind];
            for (int m = 0; m < MUCH.length; m++) {
                // (Pressing in on what it drives on: leaning into it all the while.)
                float much = MUCH[m];
                Pose from = cutting(cut.from(), cut.twistFrom() * much, cut.lean() * 0.4F + 0.3F, 0.1F);
                Pose through = cutting(cut.through(), (cut.twistFrom() + cut.twistTo()) / 2 * much * 0.7F, cut.lean() * 0.8F + 0.34F, 0.2F);
                Pose to = cutting(cut.to(), cut.twistTo() * much, cut.lean() + 0.3F, 0.2F);
                from.wrist(FollowUpMotion.WRIST_DRAWN);
                through.wrist(FollowUpMotion.WRIST_CUT);
                to.wrist(FollowUpMotion.WRIST_AFTER);
                Stroke stroke = new Stroke(through, from, to);
                for (int pass = 0; pass < 2; pass++) {
                    stroke.turn(FollowUpMotion.hand(to.v).sub(FollowUpMotion.hand(from.v)), 0);
                }
                Maker maker = new Maker().rest(0, from).pass(CUT_AT, through).rest(CUT_TICKS, to);
                FollowUpMotion.edgeAsItLands(maker, List.of(stroke), new int[]{Math.round(CUT_AT)}, CUT_TICKS, () -> FollowUpMotion.offFloor(to));
                Clip clip = maker.clip(CUT_TICKS, 0, 0, true, false);
                CUTS[kind][m] = clip;
                // (The model's own space: its left, down, back.)
                org.joml.Vector3f way = FollowUpMotion.handWay(clip, CUT_AT).normalize();
                WAYS[kind][m] = new float[]{-way.x, -way.y, -way.z};
            }
        }
    }

    /** One of its cuts as it drives its target on (which of the eight), with as much of its body in it as a cut with time enough has; as a clip (tools/FollowUpPreview draws it). */
    public static Clip cutClip(int kind) {
        return CUTS[Math.floorMod(kind, KINDS)][1];
    }

    /** Its upper half (its chest, its head, its arms) as that pose has it, into {@code v}; its legs and its place are its run's. */
    private static void upperOf(float[] pose, float[] v) {
        for (int c = TORSO_PITCH; c <= L_ELBOW; c++) {
            v[c] = pose[c];
        }
        v[R_ARM_SPIN] = pose[R_ARM_SPIN];
        v[R_WRIST] = pose[R_WRIST];
    }

    /** Between its cuts, none to make for a while (its last one made): its knife up before it, ready; its upper half into {@code v}. */
    public static void ready(float[] v) {
        Pose ready = cutting(FollowUpMotion.LOW_BEFORE, -0.2F, 0.42F, 0.1F).rArm(-1.2F, -0.3F, 0.05F, 1.3F).wrist(FollowUpMotion.WRIST_HELD);
        upperOf(ready.v, v);
        v[R_ARM_SPIN] = 0;
    }

    /**
     * Its legs and hips, stood before what cannot be driven on (STRANGER in its vines), cutting it {@code t} ticks into its
     * drive: its feet wide, its left one forward; lunging into each of its cuts and back off it, its hips gone over the way
     * its knife goes. Into {@code v}, all of it (its upper half is its cuts': {@link Flurry#upper}, over this).
     */
    public static void planted(float t, Flurry cuts, float[] v) {
        float into = cuts.into(t), side = cuts.aside(t);
        Pose stood = pose().root(-0.06F * side, 0, 0.06F + 0.16F * into)
                .torso(0.2F + 0.12F * into, 0, 0)
                .rLeg(0.52F + 0.14F * into, 0.22F, -0.09F * side, 0.34F - 0.14F * into)
                .lLeg(-0.42F - 0.3F * into, -0.18F, -0.09F * side, 0.46F + 0.46F * into);
        System.arraycopy(stood.v, 0, v, 0, CHANNELS);
    }

    /**
     * FRENZY's cuts, all of them in turn: one as each of {@code times} comes (ticks since it began to drive its target on:
     * its marks' own), each begun about where the one before left its knife, no two running the same, every way of the
     * eight used as much as any other; and, now and then while they still come slowly enough for it, one it spins right
     * round into (a turn of all of it to its right, its head kept on its target for as long as a neck lets it, its knife
     * coming round level with the whole of it behind it). The same every time, everywhere: made once from a count of its own.
     */
    public static final class Flurry {
        /** A cut it spins into needs this long since the one before it (ticks); one in so many cuts at most; over this long after it lands. */
        private static final float SPIN_NEEDS = 4.6F, SPIN_AFTER = 0.6F;
        private static final int SPIN_EVERY = 6;
        private final float[] times;
        private final int[] kinds, much;
        private final boolean[] spins;

        public Flurry(float[] times) {
            int n = times.length;
            this.times = times.clone();
            kinds = new int[n];
            much = new int[n];
            spins = new boolean[n];
            int[] used = new int[KINDS];
            long seed = 0x4652454E5A59L;
            int sinceSpin = 2, spun = 0;
            for (int j = 0; j < n; j++) {
                float before = j == 0 ? 99 : times[j] - times[j - 1], after = j + 1 < n ? times[j + 1] - times[j] : 99;
                int kind;
                if (j == 0) {
                    // (The hit that sets it off, out of its run, its arms behind it: forward and across.)
                    kind = ACROSS;
                } else if (before >= SPIN_NEEDS && ++sinceSpin >= SPIN_EVERY && after >= 2.5F && kinds[j - 1] != BACK && kinds[j - 1] != UP_BACK
                        && kinds[j - 1] != DOWN_BACK) {
                    // (Round to its right: its knife comes back across to its right, level, or down from its other
                    // shoulder. Not after a cut that went that way already: put off to the cut after it.)
                    kind = spun++ % 2 == 0 ? BACK : DOWN_BACK;
                    spins[j] = true;
                    sinceSpin = 0;
                } else {
                    // Of those that follow the last, not the one before it again (one way and back, over and over, is one
                    // cut twice); of the rest, the one it has made least so far.
                    int[] next = FOLLOWS[kinds[j - 1]];
                    seed = seed * 6364136223846793005L + 1442695040888963407L;
                    int first = (int) ((seed >>> 33) % next.length), best = -1;
                    for (int i = 0; i < next.length; i++) {
                        int one = next[(first + i) % next.length];
                        if ((j < 2 || one != kinds[j - 2]) && (best < 0 || used[one] < used[best])) {
                            best = one;
                        }
                    }
                    kind = best < 0 ? next[first] : best;
                }
                kinds[j] = kind;
                used[kind]++;
                float room = Math.min(before, after) / 8F;
                much[j] = spins[j] ? 2 : room < 0.6F ? 0 : room < 0.8F ? 1 : 2;
            }
        }

        public int count() {
            return times.length;
        }

        /** Which of the eight its cut number {@code cut} is. */
        public int kind(int cut) {
            return kinds[cut];
        }

        /** Whether it spins right round into that cut. */
        public boolean spins(int cut) {
            return spins[cut];
        }

        /** The way its knife goes through its target in that cut: {to its right, up, forward}, as it faces; a length of one. */
        public float[] way(int cut) {
            return WAYS[kinds[cut]][much[cut]];
        }

        /** The last of its cuts that has landed {@code t} ticks in (the first, before it has). */
        private int landed(float t) {
            int j = 0;
            while (j + 1 < times.length && times[j + 1] <= t) {
                j++;
            }
            return j;
        }

        /** How far into one of its cuts it is {@code t} ticks in: 1 as it lands, nothing a few ticks to either side. */
        public float into(float t) {
            int j = landed(t);
            float near = Math.abs(t - times[j]);
            if (j + 1 < times.length) {
                near = Math.min(near, times[j + 1] - t);
            }
            return FollowUpMotion.ease(1 - near / 3);
        }

        /** Which way its knife is going across its target {@code t} ticks in: to its right (1) or its left (-1), from one cut's way to the next's. */
        public float aside(float t) {
            int j = landed(t);
            float from = way(j)[0];
            if (j + 1 >= times.length || t <= times[j]) {
                return from;
            }
            return from + (way(j + 1)[0] - from) * FollowUpMotion.ease((t - times[j]) / (times[j + 1] - times[j]));
        }

        /**
         * That cut {@code at} ticks from its landing (before it: less than nothing), with {@code before} ticks to draw it
         * in (from the cut before it) and {@code after} to carry it through (until the next): its pose into {@code out}.
         */
        private void cut(int cut, float at, float before, float after, float[] out) {
            float t = at < 0 ? CUT_AT + at * CUT_AT / Math.max(0.5F, Math.min(before, 3)) : CUT_AT + at * (CUT_TICKS - CUT_AT) / Math.max(0.5F, Math.min(after, 3));
            CUTS[kinds[cut]][much[cut]].sample(Math.max(0, Math.min(CUT_TICKS, t)), out);
        }

        /** How far round to its right all of it is {@code t} ticks in, for the cut it spins into (radians: none, to a whole turn as that cut has landed). */
        private float spun(int cut, float t) {
            float gap = times[cut] - times[cut - 1], from = times[cut - 1] + 0.15F * gap, to = times[cut] + SPIN_AFTER;
            return t <= from || t >= to ? 0 : (float) (2 * Math.PI) * FollowUpMotion.ease((t - from) / (to - from));
        }

        /**
         * Its cuts {@code t} ticks into its drive: its chest, its head and its arms into {@code v} (its legs are its run's),
         * and what turns the whole of it (a spin). A cut for each mark, through its target as that mark is due (a mark
         * missed: a cut that meets nothing); from one cut into the next over what there is between the two; none left: its
         * knife up before it, ready.
         */
        public void upper(float t, float[] v) {
            int n = times.length, j = 0;
            while (j + 1 < n && times[j + 1] <= t) {
                j++;
            }
            float[] a = new float[CHANNELS], b = new float[CHANNELS];
            float since = t - times[j];
            if (j + 1 >= n) {
                cut(j, since, 3, 3, a);
                ready(b);
                blend(a, b, FollowUpMotion.ease((since - 2) / 3F), v);
            } else {
                float gap = times[j + 1] - times[j], part = gap * 2 / 3;
                cut(j, since, part, part, a);
                cut(j + 1, t - times[j + 1], part, part, b);
                blend(a, b, FollowUpMotion.ease(since / gap * 3 - 1), v);
            }
            // A spin: into the cut to come, or the last of the one that has just landed.
            float round = j + 1 < n && spins[j + 1] ? spun(j + 1, t) : 0;
            if (round == 0 && j > 0 && spins[j]) {
                round = spun(j, t);
            }
            if (round > 0) {
                v[ROOT_YAW] -= round;
                v[HEAD_YAW] -= spot(round);
            }
        }

        /** Its upper half from {@code a} to {@code b}, {@code k} of the way, into {@code v} (its knife arm turned about itself the shorter way round). */
        private static void blend(float[] a, float[] b, float k, float[] v) {
            for (int c = TORSO_PITCH; c <= L_ELBOW; c++) {
                v[c] = a[c] + (b[c] - a[c]) * k;
            }
            float round = (float) (2 * Math.PI), turn = b[R_ARM_SPIN] - a[R_ARM_SPIN];
            turn -= round * Math.round(turn / round);
            v[R_ARM_SPIN] = a[R_ARM_SPIN] + turn * k;
            v[R_WRIST] = a[R_WRIST] + (b[R_WRIST] - a[R_WRIST]) * k;
        }

        /**
         * Its head as all of it goes {@code round} to its right (radians, to a whole turn), how far round to its left of the
         * rest of it: left on its target for as long as a neck lets it, whipped round to its other shoulder as its back is
         * to it, and on its target again from there as the rest of it comes round. As a dancer's.
         */
        private static float spot(float round) {
            float most = FollowUpMotion.NECK_ROUND - 0.25F, half = (float) Math.PI, whips = 0.5F;
            if (round < half - whips) {
                return Math.min(round, most);
            }
            if (round <= half + whips) {
                return most * (half - round) / whips;
            }
            return -Math.min(2 * half - round, most);
        }
    }

    /**
     * One driven on before a FRENZY ({@code phase}: its own stride's, going backwards): leaning back from it, its arms up
     * before its face, its feet scrabbling back under it; knocked by each cut (the caller's: FollowUpMotion.jolt's way).
     */
    public static void driven(float phase, float[] v) {
        float at = ((phase % CYCLE) + CYCLE) % CYCLE, s = (float) Math.sin(at / CYCLE * 2 * Math.PI), c = (float) Math.cos(at / CYCLE * 2 * Math.PI);
        Pose p = pose().ground(0.8F).torso(-0.36F, 0.08F * s, 0).head(0.3F, 0, 0).rArm(-0.55F, -0.6F, 0, 1.7F).lArm(-1.1F, 0.6F, 0, 1.85F)
                .rLeg(0.15F + 0.5F * s, 0.1F, 0, 0.55F + 0.45F * Math.max(0, c)).lLeg(0.15F - 0.5F * s, -0.1F, 0, 0.55F + 0.45F * Math.max(0, -c))
                .root(0, 0.02F * Math.abs(c), -0.05F);
        System.arraycopy(p.v, 0, v, 0, CHANNELS);
    }

    /**
     * FRENZY's last cut (through its target on tick {@code cut}): all of it wound up to its left, up on its toes, its knife
     * right across itself; then round and through with the whole of it, a long low stride, out to its side at arm's
     * length (stopped dead there as it lands: its target thrown); held, low, skidding to a stop; and up.
     */
    public static Clip finish(float cut, float length) {
        Pose wound = cutting(FollowUpMotion.OUT_ACROSS, -1.15F, 0.05F, 0.05F).rArm(-1.35F, -1.5F, 0, 1.35F).lArm(-1.2F, -0.3F, -0.2F, 0.4F)
                .head(-0.05F, 0.35F, 0).root(0, 0.14F, -0.16F);
        Pose through = cutting(FollowUpMotion.THROUGH, 0.05F, 0.36F, 0.85F).root(0, -0.08F, 0.2F);
        Pose out = cutting(FollowUpMotion.OUT_SIDE, 1.15F, 0.42F, 1.05F).rArm(-1.5F, 1.3F, 0.25F, 0.08F).head(-0.25F, 0.5F, 0).root(0, -0.14F, 0.3F);
        Pose held = cutting(FollowUpMotion.OUT_SIDE, 1.2F, 0.5F, 1.0F).rArm(-1.38F, 1.5F, 0.35F, 0.2F).head(-0.1F, 0.6F, 0).root(0, -0.16F, 0.3F);
        Pose up = cutting(FollowUpMotion.LOW_BEFORE, -0.15F, 0.1F, 0.05F).rArm(-0.7F, -0.2F, 0.05F, 0.9F);
        wound.wrist(FollowUpMotion.WRIST_DRAWN);
        through.wrist(FollowUpMotion.WRIST_CUT + 0.1F);
        out.wrist(FollowUpMotion.WRIST_AFTER);
        held.wrist(FollowUpMotion.WRIST_HELD);
        Stroke stroke = new Stroke(through, wound, out, held);
        for (int pass = 0; pass < 2; pass++) {
            stroke.turn(FollowUpMotion.hand(out.v).sub(FollowUpMotion.hand(wound.v)), 0);
        }
        float round = (float) (2 * Math.PI);
        Runnable between = () -> {
            FollowUpMotion.offFloor(out);
            FollowUpMotion.offFloor(held);
            up.spin(round * Math.round(through.v[R_ARM_SPIN] / round));
        };
        Maker maker = new Maker().rest(0, wound.towards(pose(), 0.5F)).rest(cut - 2.6F, wound).pass(cut, through).rest(cut + 1.6F, out).rest(cut + 8, held)
                .rest(length, up);
        FollowUpMotion.edgeAsItLands(maker, List.of(stroke), new int[]{Math.round(cut)}, length, between);
        return maker.clip(length, 1.6F, 5, true, false).blows(new float[]{cut}, 2.2F, 2.2F);
    }

    /**
     * FRENZY come to nothing: a foot goes from under it, its arms up; over forwards onto its hands and round in a ball,
     * once; out of it onto a knee, both hands driving its knife into the ground before it; so, sliding, its head down, the
     * ground tearing; slower; its head up; and to its feet, its knife out of the ground.
     * <p>
     * (Over in a ball: tipped all the way round about its feet's place, and that place moved so that it is its middle that
     * stays put, a ball's height over the floor, not its feet: drawn up so, its middle is {@code up} over its feet's place
     * and {@code before} before it; the ball is {@code ball} across by half.)
     */
    public static Clip fail(float length) {
        float ball = 0.45F, up = 0.8F, before = 0.28F;
        Pose slipped = pose().ground(0.5F).turned(0, -0.3F).torso(-0.35F, 0.15F, 0).head(0.25F, 0, 0).rArm(-2.3F, 0.5F, 0.5F, 0.5F).lArm(-2.5F, -0.5F, -0.5F, 0.4F)
                .rLeg(0.3F, 0.1F, 0, 0.6F).lLeg(-1.45F, -0.05F, 0, 0.25F).root(0, 0.05F, 0);
        Pose pitched = pose().ground(0.3F).turned(0, 0.75F).torso(0.7F, 0, 0).head(0.4F, 0, 0).rArm(-1.9F, 0.2F, 0.2F, 0.4F).lArm(-1.9F, -0.2F, -0.2F, 0.4F)
                .rLeg(0.5F, 0.05F, 0, 0.7F).lLeg(0.1F, -0.05F, 0, 1.0F).root(0, 0.02F, 0);
        Maker maker = new Maker().rest(0, pose()).pass(2.2F, slipped).pass(4.6F, pitched);
        // Round in a ball, a quarter of the way at a time.
        float from = 6, to = 13;
        for (int i = 1; i <= 4; i++) {
            float turn = (float) (Math.PI / 2 * i);
            Pose p = pose().ground(0).turned(0, turn).torso(1.2F, 0, 0).head(0.8F, 0, 0).rArm(-1.3F, -0.2F, 0, 1.8F).lArm(-1.3F, 0.2F, 0, 1.8F)
                    .rLeg(-1.9F, 0.05F, 0, 2.2F).lLeg(-1.95F, -0.05F, 0, 2.25F)
                    .root(0, ball - (up * (float) Math.cos(turn) - before * (float) Math.sin(turn)),
                            before - (up * (float) Math.sin(turn) + before * (float) Math.cos(turn)));
            maker.pass(from + (to - from) * i / 4F, p);
        }
        // (The same, said upright: nothing seen of the change.)
        Pose upright = pose().ground(0).turned(0, 0).torso(1.2F, 0, 0).head(0.8F, 0, 0).rArm(-1.3F, -0.2F, 0, 1.8F).lArm(-1.3F, 0.2F, 0, 1.8F)
                .rLeg(-1.9F, 0.05F, 0, 2.2F).lLeg(-1.95F, -0.05F, 0, 2.25F).root(0, ball - up, 0);
        // (Its knife straight out along its arm, as a thing is driven down: its point in the ground before its knee.)
        Pose planted = pose().torso(0.9F, 0.1F, 0).head(0.15F, 0, 0).rArm(-0.72F, -0.42F, 0, 0.12F).lArm(-0.72F, 0.44F, 0, 0.12F)
                .rLeg(0.35F, 0.12F, 0, 1.95F).lLeg(-1.4F, -0.1F, 0, 1.55F).root(0, 0, 0).wrist(1.5F);
        Pose slid = pose().torso(0.8F, 0.08F, 0).head(-0.3F, 0, 0).rArm(-0.68F, -0.42F, 0, 0.18F).lArm(-0.68F, 0.44F, 0, 0.18F)
                .rLeg(0.3F, 0.12F, 0, 1.9F).lLeg(-1.35F, -0.1F, 0, 1.5F).root(0, 0, 0).wrist(1.5F);
        Pose rising = pose().torso(0.4F, 0, 0).head(-0.2F, 0, 0).rArm(-0.7F, -0.2F, 0.05F, 0.9F).lArm(-0.4F, -0.05F, -0.12F, 0.5F)
                .rLeg(-0.2F, 0.1F, 0, 0.9F).lLeg(-0.75F, -0.1F, 0, 1.1F);
        return maker.pass(to + 0.02F, upright).rest(to + 3, planted).rest(length - 8, slid).pass(length - 3.5F, rising).rest(length, pose())
                .clip(length, 0.8F, 2.5F, false, false);
    }
}
