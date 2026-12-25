package com.omori.omorimod.client;

import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.FollowUpMotion.Maker;
import com.omori.omorimod.client.FollowUpMotion.Pose;

import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.ease;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * OMORI's motions round SOMETHING's game (stalker/SomethingStalker; client/SomethingPoseClient poses the players by them):
 * down onto the floor as in its MEMENTO MORI and its arms over its eyes; held so while it must not look; broken out of
 * that by SOMETHING; up again once it is gone. And its own arms as it sees them come over its eyes. Only numbers in here.
 */
public final class GazeMotion {

    /** Ticks: sat down; its eyes covered and all dark (the game starts); broken out of it; up again. */
    public static final float SIT = 13, COVERED = 36, BROKEN = 46, UP = 22;
    /** When, covering its eyes, the dark starts to fall, and how long it takes to be all of it. */
    public static final float DARK_FROM = 22, DARK_FOR = 12;
    /** How far its eyes come down sat (blocks). */
    public static final float EYES_DOWN = 0.82F;

    private static final Pose SAT = sat(), SHUT = shut(0), PRESSED = shut(1);
    private static final Clip COVER = cover(), BREAK = broken(), RISE = up();

    private GazeMotion() {
    }

    /** Sat on the floor, its knees drawn up before its chest ({@link MementoMotion}'s way of sitting). */
    private static Pose legsDrawn(float lean) {
        return pose().ground(0).root(0, MementoMotion.HIPS_DOWN, MementoMotion.HIPS_BACK).torso(lean, 0, 0)
                .rLeg(-2.5F, 0.07F, 0, 2.0F).lLeg(-2.5F, -0.07F, 0, 2.0F);
    }

    /** Sat, its arms round its shins. */
    private static Pose sat() {
        Pose p = legsDrawn(0.26F).head(0.25F, 0, 0).rArm(-0.6F, -0.5F, 0.1F, 0.9F).lArm(-0.6F, 0.5F, -0.1F, 0.9F);
        MementoMotion.reach(p.v, false, -0.8F, 7.0F, -8.3F);
        MementoMotion.reach(p.v, true, 0.8F, 7.8F, -8.6F);
        return p;
    }

    /** Sat, its forearms crossed over its eyes, its head into them ({@code hard}: pressed closer). */
    private static Pose shut(float hard) {
        Pose p = legsDrawn(0.24F + 0.05F * hard).head(0.26F + 0.1F * hard, 0, 0).rArm(-1.9F, -0.5F, 0.1F, 1.4F).lArm(-1.9F, 0.5F, -0.1F, 1.4F);
        MementoMotion.reach(p.v, false, 1.2F - 0.3F * hard, -3.2F, -8.2F + 0.6F * hard);
        MementoMotion.reach(p.v, true, -1.2F + 0.3F * hard, -1.4F, -8.8F + 0.6F * hard);
        return p;
    }

    /** From how it stood: down onto the floor, then its arms up and crossed over its eyes. */
    private static Clip cover() {
        Pose giving = pose().torso(0.3F, 0, 0).head(0.3F, 0, 0).rArm(-0.2F, 0, 0.1F, 0.3F).lArm(-0.2F, 0, -0.1F, 0.3F)
                .rLeg(-0.7F, 0.05F, 0, 1.3F).lLeg(-0.7F, -0.05F, 0, 1.3F).root(0, 0, -0.06F);
        Pose low = pose().ground(0.5F).torso(0.5F, 0, 0).head(0.4F, 0, 0).rArm(-0.5F, -0.1F, 0.2F, 0.6F).lArm(-0.5F, 0.1F, -0.2F, 0.6F)
                .rLeg(-1.5F, 0.06F, 0, 2.25F).lLeg(-1.5F, -0.06F, 0, 2.25F).root(0, -0.34F, -0.16F);
        // (Its hands coming up out to the sides of its face before they cross before it.)
        Pose lifting = legsDrawn(0.2F).head(0.1F, 0, 0).rArm(-1.3F, -0.1F, 0.45F, 1.5F).lArm(-1.3F, 0.1F, -0.45F, 1.5F);
        return new Maker().rest(0, pose()).pass(4, giving).pass(8, low).rest(SIT, SAT).pass(21, lifting).rest(29, SHUT).rest(COVERED, PRESSED)
                .clip(COVERED, 1.5F, 0, false, false);
    }

    /**
     * Its eyes covered, {@code t} ticks into it: down and covering (to {@link #COVERED}), then held, breathing, shivering.
     */
    public static void covering(float t, float[] v) {
        if (t < COVERED) {
            COVER.sample(t, v);
            return;
        }
        System.arraycopy(PRESSED.v, 0, v, 0, v.length);
        float breath = (float) Math.sin((t - COVERED) * 0.12), shiver = (float) Math.sin(t * 1.9) * (float) (0.6 + 0.4 * Math.sin(t * 0.071));
        v[TORSO_PITCH] += 0.03F * breath + 0.006F * shiver;
        v[HEAD_PITCH] += 0.02F * breath;
        v[HEAD_ROLL] += 0.014F * shiver;
        v[TORSO_ROLL] += 0.012F * (float) Math.sin(t * 0.06);
        v[R_ARM_PITCH] += 0.016F * shiver;
        v[L_ARM_PITCH] -= 0.016F * shiver;
        v[ROOT_Y] += 0.004F * breath;
    }

    /**
     * Broken out of it: its head snapping up, its arms thrown apart, caught on its hands behind it; looking round over its
     * shoulder at what is there; and hauled back off its seat, its hands reaching for what is before it.
     */
    private static Clip broken() {
        Pose flinch = legsDrawn(0.1F).head(-0.15F, 0, 0).rArm(-1.7F, 0, 0.55F, 1.2F).lArm(-1.7F, 0, -0.55F, 1.2F);
        Pose flung = legsDrawn(-0.2F).head(-0.5F, 0, 0).rArm(-1.1F, 0.1F, 1.25F, 0.3F).lArm(-1.1F, -0.1F, -1.25F, 0.3F)
                .rLeg(-2.0F, 0.18F, 0, 1.3F).lLeg(-2.3F, -0.14F, 0, 1.8F);
        Pose propped = legsDrawn(-0.42F).head(-0.45F, 0, 0).rArm(0.75F, 0, 0.35F, 0.15F).lArm(0.75F, 0, -0.35F, 0.15F)
                .rLeg(-1.85F, 0.16F, 0, 1.0F).lLeg(-2.2F, -0.14F, 0, 1.7F);
        Pose round = propped.copy().torso(-0.34F, 0.45F, 0).head(-0.4F, 0.95F, 0.12F).rArm(0.7F, 0, 0.3F, 0.15F).lArm(-0.5F, 0.3F, -0.5F, 0.7F);
        Pose hauled = legsDrawn(-0.75F).root(0, MementoMotion.HIPS_DOWN - 0.03F, MementoMotion.HIPS_BACK - 0.3F).head(0.1F, -0.15F, 0)
                .rArm(-2.1F, -0.15F, 0.15F, 0.2F).lArm(-2.3F, 0.15F, -0.15F, 0.35F).rLeg(-1.65F, 0.1F, 0, 0.35F).lLeg(-1.9F, -0.1F, 0, 0.9F);
        Pose gone = hauled.copy().root(0, MementoMotion.HIPS_DOWN - 0.05F, MementoMotion.HIPS_BACK - 0.62F).torso(-0.95F, -0.1F, 0).head(0.35F, 0.2F, 0)
                .rArm(-2.6F, -0.1F, 0.1F, 0.1F).lArm(-2.4F, 0.1F, -0.1F, 0.15F).rLeg(-1.7F, 0.1F, 0, 0.6F).lLeg(-1.5F, -0.1F, 0, 0.2F);
        return new Maker().rest(0, PRESSED).pass(2.5F, flinch).pass(5, flung).rest(10, propped).pass(17, round).rest(21, round)
                .pass(27, hauled).rest(BROKEN, gone).clip(BROKEN, 0.5F, 0, false, false);
    }

    /** Broken out of it, {@code t} ticks in: the clip, and its struggle against being hauled. */
    public static void broken(float t, float[] v) {
        BREAK.sample(Math.min(t, BROKEN), v);
        // (Kicking, its hands clawing.)
        float fight = ease((t - 22) / 6);
        if (fight > 0) {
            float a = (float) Math.sin(t * 1.25), b = (float) Math.sin(t * 1.25 + 2.4);
            v[R_LEG_PITCH] += 0.3F * fight * a;
            v[R_KNEE] += 0.45F * fight * Math.max(0, -a);
            v[L_LEG_PITCH] += 0.3F * fight * b;
            v[L_KNEE] += 0.45F * fight * Math.max(0, -b);
            v[R_ARM_PITCH] += 0.18F * fight * b;
            v[L_ARM_PITCH] += 0.18F * fight * a;
            v[HEAD_YAW] += 0.14F * fight * a;
            v[TORSO_ROLL] += 0.06F * fight * b;
        }
    }

    /** Up again: its arms down from its eyes, a moment sat, and onto its feet. */
    private static Clip up() {
        Pose looks = sat().head(-0.05F, 0, 0);
        Pose low = pose().ground(0.5F).torso(0.55F, 0, 0).head(0.15F, 0, 0).rArm(0.15F, 0, 0.2F, 0.3F).lArm(-0.5F, 0.1F, -0.2F, 0.6F)
                .rLeg(-1.4F, 0.06F, 0, 2.2F).lLeg(-1.5F, -0.06F, 0, 2.25F).root(0, -0.34F, -0.14F);
        Pose giving = pose().torso(0.28F, 0, 0).head(0.05F, 0, 0).rArm(-0.1F, 0, 0.1F, 0.25F).lArm(-0.1F, 0, -0.1F, 0.25F)
                .rLeg(-0.55F, 0.05F, 0, 1.0F).lLeg(-0.55F, -0.05F, 0, 1.0F).root(0, 0, -0.05F);
        return new Maker().rest(0, PRESSED).pass(5, looks).rest(7.5F, looks).pass(13, low).pass(17, giving).rest(UP, pose()).clip(UP, 0, 4, false, false);
    }

    /** Up again, {@code t} ticks in, into {@code v}; how much of it shows. */
    public static float rising(float t, float[] v) {
        RISE.sample(t, v);
        return RISE.weight(t);
    }

    /** How dark it is before its eyes, {@code t} ticks into covering them (0 to 1). */
    public static float dark(float t) {
        return ease((t - DARK_FROM) / DARK_FOR);
    }

    /** How far its eyes have come down, {@code t} ticks into covering them (0 to 1). */
    public static float down(float t) {
        return ease((t - 2) / (SIT - 1));
    }

    // ---------------------------------------------------------------- its own arms, before its eyes

    /**
     * One of its arms as it sees it come over its eyes (the right one; the left is its mirror): from out of sight below, up
     * beside its face and across it, pressed close. {@code higher}: how much higher its fist ends than the middle.
     */
    private static AngryOwnEyes.Take over(float higher, float late) {
        AngryOwnEyes.Key gone = AngryOwnEyes.key().at(0.5F, -1.0F, 0.55F).points(-60, 60, 180).holds(0, 0.6F);
        AngryOwnEyes.Key rising = AngryOwnEyes.key().at(0.24F, -0.44F + higher, 0.55F + late * 0.06F).points(-80, 66, 180).holds(0, 0.8F);
        AngryOwnEyes.Key near = AngryOwnEyes.key().at(-0.08F, -0.06F + higher, 0.52F + late * 0.06F).points(-96, 50, 180).holds(0, 0.9F);
        AngryOwnEyes.Key over = AngryOwnEyes.key().at(-0.24F, 0.08F + higher, 0.46F + late * 0.07F).points(-102, 40, 180).holds(0, 1.0F);
        AngryOwnEyes.Key pressed = AngryOwnEyes.key().at(-0.24F, 0.08F + higher, 0.36F + late * 0.07F).points(-104, 40, 180).holds(0, 1.0F);
        return new AngryOwnEyes.Maker().rest(0, gone).rest(14 + late, gone).pass(19 + late, rising).pass(25 + late, near).rest(30 + late, over)
                .rest(COVERED, pressed).take(COVERED);
    }

    public static final AngryOwnEyes.Take OWN_RIGHT = over(0.07F, -1), OWN_LEFT = over(0.03F, 0);
}
