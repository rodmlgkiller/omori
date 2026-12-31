package com.omori.omorimod.client;

import com.omori.omorimod.stranger.StrangerDuel;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;
import static com.omori.omorimod.client.FollowUpMotion.WRIST_AFTER;
import static com.omori.omorimod.client.FollowUpMotion.WRIST_CUT;
import static com.omori.omorimod.client.FollowUpMotion.WRIST_DRAWN;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * STRANGER's and OMORI's motions in STRANGER's fight (stranger/StrangerDuel; client/StrangerDuelClient), in
 * FollowUpMotion's ways. STRANGER holds its shears in its LEFT hand (its left arm the one that does things); OMORI its
 * knife in its right.
 */
final class StrangerMotion {

    private StrangerMotion() {
    }

    // ---------------------------------------------------------------- STRANGER: its attack, parries

    /** Down on its knees: bent over, head hung, the shears drooping by its left thigh, its right hand on its right. */
    private static final FollowUpMotion.Pose KNEEL = pose().torso(0.4F, 0, 0.03F).head(0.62F, 0, 0)
            .lArm(-0.42F, 0.12F, -0.14F, 0.18F).rArm(-0.85F, -0.2F, 0.1F, 0.75F)
            .lLeg(-0.12F, 0.05F, -0.08F, 1.72F).rLeg(-0.1F, -0.05F, 0.08F, 1.7F);
    /** ...and as it comes out of its HERBAL REMEDY, a little straighter. */
    private static final FollowUpMotion.Pose KNEEL_EASED = pose().torso(0.24F, 0, 0.02F).head(0.15F, 0, 0)
            .lArm(-0.28F, 0.1F, -0.14F, 0.2F).rArm(-0.7F, -0.18F, 0.1F, 0.6F)
            .lLeg(-0.12F, 0.05F, -0.08F, 1.72F).rLeg(-0.1F, -0.05F, 0.08F, 1.7F);
    /** Its blades' answer to OMORI's knife: braced on a knee, the shears pushing, its other hand behind them. */
    private static final FollowUpMotion.Pose BRACED = pose().torso(0.3F, 0.22F, 0.02F).head(-0.06F, -0.16F, 0)
            .lArm(-1.45F, 0.28F, -0.05F, 0.68F).rArm(-1.15F, -0.75F, 0.1F, 0.95F)
            .lLeg(-1.45F, 0.05F, -0.08F, 1.62F).rLeg(0.12F, -0.05F, 0.08F, 1.9F).root(0, 0, 0.05F);
    /** ...and OMORI's: lunging into it, its left hand bracing its knife arm. */
    private static final FollowUpMotion.Pose PUSHING = pose().torso(0.32F, -0.16F, -0.02F).head(-0.14F, 0.12F, 0)
            .rArm(-1.38F, -0.22F, 0.05F, 0.62F).lArm(-1.18F, 0.7F, -0.05F, 0.95F)
            .lLeg(-0.75F, 0, -0.06F, 0.72F).rLeg(0.62F, 0, 0.06F, 0.25F).root(0, 0, 0.08F);

    /**
     * Its attack with the shears (BASIL's basic attack), with their hand alone (the user, 2026-12-27: "con solo la mano
     * de las tijeras"): drawn back out to its left, the body turned with them, swung across in front and followed
     * through; its right hand left down at its side.
     */
    static final FollowUpMotion.Clip ATTACK = new FollowUpMotion.Maker().rest(0, pose())
            .pass(6, pose().torso(-0.08F, -0.36F, 0).head(0.04F, 0.22F, 0).lArm(-1.2F, -1.05F, -0.35F, 0.6F).rArm(0.14F, 0.05F, 0.12F, 0.22F)
                    .lLeg(-0.16F, 0, -0.04F, 0.22F).rLeg(0.22F, 0, 0.04F, 0.15F).root(0, 0, -0.08F))
            .rest(10.5F, pose().torso(-0.04F, -0.55F, -0.04F).head(0.04F, 0.36F, 0).lArm(-1.5F, -1.5F, -0.5F, 0.85F)
                    .rArm(0.2F, 0.08F, 0.18F, 0.25F).lLeg(-0.22F, 0, -0.05F, 0.46F).rLeg(0.32F, 0, 0.05F, 0.3F).root(0, -0.01F, -0.12F))
            .pass(15, pose().torso(0.34F, 0.3F, 0.03F).head(-0.14F, -0.18F, 0).lArm(-1.5F, 0.35F, 0, 0.12F).rArm(0.34F, -0.05F, 0.2F, 0.3F)
                    .lLeg(-0.76F, 0, -0.03F, 0.6F).rLeg(0.55F, 0, 0.03F, 0.2F).root(0, 0, 0.4F))
            .rest(17, pose().torso(0.42F, 0.56F, 0.04F).head(-0.16F, -0.36F, 0).lArm(-1.15F, 1.1F, 0.22F, 0.45F)
                    .rArm(0.3F, -0.08F, 0.22F, 0.3F).lLeg(-0.78F, 0, -0.03F, 0.64F).rLeg(0.58F, 0, 0.03F, 0.22F).root(0, 0, 0.42F))
            .rest(24, pose()).clip(24, 2, 5, true, false).blows(new float[]{15}, 0.6F, 0.6F);

    /** Its attack turned aside: thrown off it, arms flung, back on its heels. */
    static final FollowUpMotion.Clip STAGGER = new FollowUpMotion.Maker()
            .rest(0, pose().torso(0.3F, 0, 0).lArm(-1.45F, 0.4F, 0, 0.3F).rArm(-1.5F, -0.4F, 0, 0.3F)
                    .lLeg(-0.7F, 0, -0.03F, 0.55F).rLeg(0.5F, 0, 0.03F, 0.2F).root(0, 0, 0.3F))
            .pass(3, pose().torso(-0.36F, 0.16F, 0.05F).head(-0.32F, 0.1F, 0).lArm(-2.2F, -0.9F, -0.62F, 0.62F).rArm(-1.1F, 0.82F, 0.5F, 0.42F)
                    .lLeg(-0.38F, 0, -0.05F, 0.22F).rLeg(0.46F, 0, 0.06F, 0.38F).root(0, 0, -0.34F))
            .rest(8, pose().torso(-0.16F, 0.08F, 0.02F).head(0.08F, 0, 0).lArm(-1.2F, -0.5F, -0.35F, 0.7F).rArm(-0.5F, 0.5F, 0.3F, 0.5F)
                    .lLeg(-0.2F, 0, -0.04F, 0.3F).rLeg(0.4F, 0, 0.05F, 0.45F).root(0, 0, -0.26F))
            .rest(StrangerDuel.REELS, pose()).clip(StrangerDuel.REELS, 1, 4, true, false);

    /** A hit turned aside: the shears thrown up across its body into the blow, and flicked out. */
    static final FollowUpMotion.Clip PARRY = new FollowUpMotion.Maker().rest(0, pose())
            .pass(2, pose().torso(0.08F, 0.34F, 0).head(0.04F, -0.18F, 0).lArm(-1.45F, 0.78F, -0.2F, 1.45F).rArm(-0.55F, -0.35F, 0.1F, 1.05F)
                    .lLeg(-0.26F, 0, -0.03F, 0.32F).rLeg(0.3F, 0, 0.04F, 0.3F).root(0, 0, -0.1F))
            .pass(4, pose().torso(0.05F, -0.12F, 0).head(0, 0.05F, 0).lArm(-1.78F, -0.36F, -0.36F, 0.55F).rArm(-0.35F, -0.1F, 0.2F, 0.7F)
                    .lLeg(-0.22F, 0, -0.03F, 0.25F).rLeg(0.32F, 0, 0.04F, 0.3F).root(0, 0, -0.08F))
            .rest(6, pose().torso(0.04F, -0.14F, 0).lArm(-1.72F, -0.44F, -0.4F, 0.5F).rArm(-0.3F, -0.05F, 0.22F, 0.65F)
                    .lLeg(-0.22F, 0, -0.03F, 0.25F).rLeg(0.3F, 0, 0.04F, 0.28F).root(0, 0, -0.08F))
            .rest(11, pose()).clip(11, 1, 4, true, false);

    // ---------------------------------------------------------------- its juice spent

    /** Its knees give way and hit the boards. */
    static final FollowUpMotion.Clip FALL = new FollowUpMotion.Maker().rest(0, pose())
            .pass(4, pose().torso(0.16F, 0, 0).head(0.26F, 0, 0).lArm(0.05F, 0, -0.14F, 0.18F).rArm(0.05F, 0, 0.14F, 0.18F)
                    .lLeg(-0.52F, 0, -0.04F, 1.05F).rLeg(-0.46F, 0, 0.04F, 1.0F))
            .pass(9, pose().torso(0.46F, 0, 0.02F).head(0.5F, 0, 0).lArm(-0.3F, 0.08F, -0.2F, 0.3F).rArm(-0.6F, -0.15F, 0.2F, 0.6F)
                    .lLeg(-0.14F, 0.05F, -0.08F, 1.74F).rLeg(-0.12F, -0.05F, 0.08F, 1.72F))
            .pass(10.5F, pose().torso(0.55F, 0, 0.03F).head(0.72F, 0, 0).lArm(-0.55F, 0.12F, -0.16F, 0.22F).rArm(-0.95F, -0.22F, 0.12F, 0.8F)
                    .lLeg(-0.12F, 0.05F, -0.08F, 1.74F).rLeg(-0.1F, -0.05F, 0.08F, 1.72F))
            .rest(StrangerDuel.FALLS, KNEEL).clip(StrangerDuel.FALLS, 2, 0, false, false).blows(new float[]{9}, 0.6F, 0.6F);

    /** On its knees, tired: heaving, swaying a little. Into {@code v}. */
    static void tired(float t, float[] v) {
        System.arraycopy(KNEEL.v, 0, v, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.44F), lag = (float) Math.sin(t * 0.44F - 0.7F), sway = (float) Math.sin(t * 0.083F);
        v[TORSO_PITCH] += 0.065F * breath;
        v[TORSO_ROLL] += 0.035F * sway;
        v[HEAD_PITCH] += 0.05F * lag + 0.03F * Math.max(0, (float) Math.sin(t * 0.05F));
        v[HEAD_YAW] += 0.05F * sway;
        v[L_ARM_PITCH] -= 0.055F * breath;
        v[R_ARM_PITCH] -= 0.05F * breath;
        v[ROOT_Y] += 0.012F * breath;
    }

    private static final FollowUpMotion.Pose EATING = pose().torso(0.28F, 0, 0).head(0.3F, 0, 0).lArm(-0.36F, 0.1F, -0.14F, 0.2F)
            .rArm(-1.92F, -0.34F, 0.05F, 1.92F).lLeg(-0.12F, 0.05F, -0.08F, 1.72F).rLeg(-0.1F, -0.05F, 0.08F, 1.7F);

    /** Its HERBAL REMEDY on its knees: the leaf to its mouth, chewed; then eased. */
    static final FollowUpMotion.Clip REMEDY_KNEELING = eating(KNEEL, EATING, KNEEL_EASED);

    /** ...chewing: its head bobbing at each bite (ticks 7, 9, 12, 15), then lifted (its hearts). */
    private static FollowUpMotion.Clip eating(FollowUpMotion.Pose from, FollowUpMotion.Pose at, FollowUpMotion.Pose end) {
        return eating(from, null, at, end);
    }

    /** ...the same, by way of {@code by} (at tick 2.5) if it is far from its eating. */
    private static FollowUpMotion.Clip eating(FollowUpMotion.Pose from, FollowUpMotion.Pose by, FollowUpMotion.Pose at,
                                              FollowUpMotion.Pose end) {
        FollowUpMotion.Pose bite = at.copy();
        bite.v[HEAD_PITCH] += 0.12F;
        FollowUpMotion.Pose chew = at.copy();
        chew.v[HEAD_PITCH] -= 0.1F;
        FollowUpMotion.Pose relief = end.copy();
        relief.v[HEAD_PITCH] -= 0.3F;
        relief.v[TORSO_PITCH] -= 0.08F;
        FollowUpMotion.Maker maker = new FollowUpMotion.Maker().rest(0, from);
        if (by != null) {
            maker.pass(2.5F, by);
        }
        return maker.rest(5, at).pass(7, bite).pass(8, chew).pass(9, bite).pass(10.5F, chew)
                .pass(12, bite).pass(13.5F, chew).pass(15, bite).rest(19, chew).rest(StrangerDuel.RESTORES + 3, relief)
                .rest(StrangerDuel.HERBAL, end).clip(StrangerDuel.HERBAL, 0, 0, false, false);
    }

    /** Up again: a foot planted, pushed up off it. */
    static final FollowUpMotion.Clip RISE = new FollowUpMotion.Maker().rest(0, KNEEL_EASED)
            .pass(5, pose().torso(0.5F, 0, 0).head(0.18F, 0, 0).lArm(-0.55F, 0, -0.2F, 0.4F).rArm(-0.95F, -0.1F, 0.15F, 0.65F)
                    .lLeg(-1.45F, 0.03F, -0.06F, 1.5F).rLeg(0.35F, -0.03F, 0.06F, 1.75F))
            .pass(11, pose().torso(0.24F, 0, 0).head(0.02F, 0, 0).lArm(-0.2F, 0, -0.14F, 0.25F).rArm(-0.3F, 0, 0.12F, 0.3F)
                    .lLeg(-0.62F, 0.02F, -0.05F, 0.8F).rLeg(0.24F, 0, 0.04F, 0.55F))
            .rest(StrangerDuel.RISES, pose()).clip(StrangerDuel.RISES, 0, 4, false, false);

    // ---------------------------------------------------------------- the clash and its ends

    /** STRANGER's in the clash ({@code push} the more it is giving way), trembling. Into {@code v}. */
    static void braced(float t, float push, float[] v) {
        System.arraycopy(BRACED.v, 0, v, 0, CHANNELS);
        v[TORSO_PITCH] -= 0.22F * push;
        v[HEAD_PITCH] -= 0.1F * push;
        tremble(t, 0.9F + 0.6F * Math.abs(push), v, L_ARM_PITCH);
    }

    /** OMORI's in the clash ({@code push} the more it is giving way), trembling. Into {@code v}. */
    static void pushing(float t, float push, float[] v) {
        System.arraycopy(PUSHING.v, 0, v, 0, CHANNELS);
        v[TORSO_PITCH] -= 0.24F * push;
        v[HEAD_PITCH] -= 0.08F * push;
        tremble(t + 17, 0.9F + 0.6F * Math.abs(push), v, R_ARM_PITCH);
    }

    static void tremble(float t, float much, float[] v, int blade) {
        v[TORSO_PITCH] += 0.014F * much * (float) Math.sin(t * 2.7F);
        v[TORSO_YAW] += 0.02F * much * (float) Math.sin(t * 3.9F + 1);
        v[blade] += 0.035F * much * (float) Math.sin(t * 3.3F);
        v[blade + 1] += 0.025F * much * (float) Math.sin(t * 4.1F + 2);
        v[HEAD_PITCH] += 0.01F * much * (float) Math.sin(t * 3.0F);
    }

    /** Shoved off by OMORI, its guard broken, then slashed across its belly and thrown back, holding it. */
    static final FollowUpMotion.Clip SHOVED = new FollowUpMotion.Maker().rest(0, BRACED)
            .pass(3, pose().torso(-0.24F, 0.14F, 0.04F).head(-0.3F, 0, 0).lArm(-2.0F, -0.78F, -0.55F, 0.5F).rArm(-1.0F, 0.95F, 0.55F, 0.4F)
                    .lLeg(-0.62F, 0, -0.04F, 0.65F).rLeg(0.52F, 0, 0.05F, 0.95F).root(0, 0, -0.1F))
            .pass(11, pose().torso(-0.04F, 0.05F, 0).head(0, 0, 0).lArm(-1.0F, -0.45F, -0.4F, 0.7F).rArm(-0.6F, 0.6F, 0.35F, 0.6F)
                    .lLeg(-0.55F, 0, -0.04F, 0.85F).rLeg(0.45F, 0, 0.05F, 1.0F).root(0, 0, -0.04F))
            .pass(StrangerDuel.SLASH_AT + 1, pose().torso(0.12F, -0.6F, -0.12F).head(0.24F, -0.34F, 0).lArm(-0.45F, -0.3F, -0.45F, 0.6F)
                    .rArm(-0.9F, 0.55F, 0.35F, 0.55F).lLeg(-0.68F, 0, -0.05F, 1.0F).rLeg(0.48F, 0, 0.05F, 0.9F))
            .rest(StrangerDuel.SLASH_AT + 5, pose().torso(0.62F, -0.26F, -0.04F).head(0.46F, -0.1F, 0).lArm(-0.3F, 0.1F, -0.16F, 0.35F)
                    .rArm(-0.72F, -0.72F, 0, 1.72F).lLeg(-0.74F, 0, -0.05F, 1.1F).rLeg(0.5F, 0, 0.05F, 0.95F).root(0, 0, -0.08F))
            .rest(StrangerDuel.WIN_REMEDY, pose().torso(0.55F, -0.2F, -0.03F).head(0.55F, -0.05F, 0).lArm(-0.35F, 0.1F, -0.16F, 0.3F)
                    .rArm(-0.8F, -0.68F, 0, 1.75F).lLeg(-0.7F, 0, -0.05F, 1.05F).rLeg(0.45F, 0, 0.05F, 0.95F))
            .clip(StrangerDuel.WIN_REMEDY, 0, 0, true, false).blows(new float[]{StrangerDuel.SLASH_AT}, 1.2F, 1.2F);

    /** Its HERBAL REMEDY as it rises after being thrown: from holding its belly, up to stand. */
    static final FollowUpMotion.Clip REMEDY_RISING = new FollowUpMotion.Maker()
            .rest(0, pose().torso(0.55F, -0.2F, -0.03F).head(0.55F, -0.05F, 0).lArm(-0.35F, 0.1F, -0.16F, 0.3F).rArm(-0.8F, -0.68F, 0, 1.75F)
                    .lLeg(-0.7F, 0, -0.05F, 1.05F).rLeg(0.45F, 0, 0.05F, 0.95F))
            .rest(5, pose().torso(0.32F, -0.08F, 0).head(0.32F, 0, 0).lArm(-0.3F, 0.08F, -0.15F, 0.25F).rArm(-1.95F, -0.34F, 0.05F, 1.9F)
                    .lLeg(-0.5F, 0, -0.05F, 0.75F).rLeg(0.34F, 0, 0.05F, 0.65F))
            .pass(7, pose().torso(0.33F, -0.06F, 0).head(0.45F, 0, 0).lArm(-0.3F, 0.08F, -0.15F, 0.25F).rArm(-1.95F, -0.34F, 0.05F, 1.9F)
                    .lLeg(-0.5F, 0, -0.05F, 0.75F).rLeg(0.34F, 0, 0.05F, 0.65F))
            .pass(9.5F, pose().torso(0.31F, -0.05F, 0).head(0.24F, 0, 0).lArm(-0.3F, 0.08F, -0.15F, 0.25F).rArm(-1.92F, -0.34F, 0.05F, 1.9F)
                    .lLeg(-0.48F, 0, -0.05F, 0.72F).rLeg(0.34F, 0, 0.05F, 0.62F))
            .pass(12, pose().torso(0.3F, -0.04F, 0).head(0.42F, 0, 0).lArm(-0.3F, 0.08F, -0.15F, 0.25F).rArm(-1.95F, -0.34F, 0.05F, 1.9F)
                    .lLeg(-0.46F, 0, -0.05F, 0.7F).rLeg(0.33F, 0, 0.05F, 0.6F))
            .pass(15, pose().torso(0.28F, -0.02F, 0).head(0.26F, 0, 0).lArm(-0.28F, 0.08F, -0.15F, 0.25F).rArm(-1.9F, -0.34F, 0.05F, 1.9F)
                    .lLeg(-0.45F, 0, -0.05F, 0.68F).rLeg(0.32F, 0, 0.05F, 0.58F))
            .rest(StrangerDuel.RESTORES + 3, pose().torso(0.06F, 0, 0).head(-0.2F, 0, 0).lArm(-0.15F, 0.05F, -0.12F, 0.2F)
                    .rArm(-0.4F, -0.05F, 0.14F, 0.4F).lLeg(-0.3F, 0, -0.05F, 0.4F).rLeg(0.22F, 0, 0.05F, 0.3F))
            .rest(StrangerDuel.HERBAL + 6, pose()).clip(StrangerDuel.HERBAL + 6, 0, 5, false, false);

    /** Its stab, breaking through the clash, and the kick that sends OMORI flying. */
    static final FollowUpMotion.Clip STAB_KICK = new FollowUpMotion.Maker().rest(0, BRACED)
            .pass(4, pose().torso(0.1F, -0.46F, 0).head(0.02F, 0.3F, 0).lArm(-0.62F, -0.26F, -0.2F, 1.72F).rArm(-1.22F, -0.2F, 0.3F, 0.62F)
                    .lLeg(-0.72F, 0, -0.05F, 0.82F).rLeg(0.36F, 0, 0.05F, 0.72F).root(0, 0, -0.06F))
            .pass(StrangerDuel.STAB_AT, pose().torso(0.34F, 0.52F, 0).head(0.08F, -0.36F, 0).lArm(-1.45F, 0.24F, 0, 0.06F).rArm(-0.3F, 0.52F, 0.4F, 0.52F)
                    .lLeg(-0.86F, 0, -0.05F, 0.72F).rLeg(0.56F, 0, 0.05F, 0.26F).root(0, 0, 0.18F))
            .rest(StrangerDuel.STAB_AT + 3, pose().torso(0.38F, 0.56F, 0).head(0.1F, -0.4F, 0).lArm(-1.43F, 0.26F, 0, 0.05F)
                    .rArm(-0.25F, 0.55F, 0.42F, 0.5F).lLeg(-0.88F, 0, -0.05F, 0.74F).rLeg(0.58F, 0, 0.05F, 0.26F).root(0, 0, 0.2F))
            .pass(15, pose().torso(-0.08F, 0.05F, 0).head(0.1F, 0, 0).lArm(-0.95F, -0.5F, -0.42F, 0.82F).rArm(-0.55F, 0.72F, 0.62F, 0.52F)
                    .rLeg(-1.15F, 0.05F, 0.05F, 1.85F).lLeg(-0.08F, 0, -0.06F, 0.26F))
            .pass(StrangerDuel.KICK_AT, pose().torso(-0.4F, 0, 0).head(0.28F, 0, 0).lArm(-0.72F, -0.68F, -0.62F, 0.62F).rArm(-0.42F, 0.86F, 0.76F, 0.46F)
                    .rLeg(-1.58F, 0, 0.04F, 0.04F).lLeg(0.1F, 0, -0.06F, 0.2F).root(0, 0, 0.12F))
            .rest(StrangerDuel.KICK_AT + 3, pose().torso(-0.38F, 0, 0).head(0.26F, 0, 0).lArm(-0.7F, -0.66F, -0.6F, 0.6F)
                    .rArm(-0.4F, 0.84F, 0.74F, 0.46F).rLeg(-1.5F, 0, 0.04F, 0.08F).lLeg(0.1F, 0, -0.06F, 0.22F).root(0, 0, 0.12F))
            .rest(StrangerDuel.LOSE_REMEDY, pose().lArm(-0.2F, 0, -0.14F, 0.25F).rArm(-0.15F, 0, 0.14F, 0.25F))
            .clip(StrangerDuel.LOSE_REMEDY, 0, 0, true, false)
            .blows(new float[]{StrangerDuel.STAB_AT, StrangerDuel.KICK_AT}, 0.8F, 1.2F);

    /** Its HERBAL REMEDY standing, after its kick. */
    static final FollowUpMotion.Clip REMEDY_STANDING = new FollowUpMotion.Maker()
            .rest(0, pose().lArm(-0.2F, 0, -0.14F, 0.25F).rArm(-0.15F, 0, 0.14F, 0.25F))
            .rest(5, pose().torso(0.1F, 0, 0).head(0.3F, 0, 0).rArm(-1.95F, -0.34F, 0.05F, 1.9F).lArm(-0.15F, 0, -0.12F, 0.2F))
            .pass(7, pose().torso(0.11F, 0, 0).head(0.42F, 0, 0).rArm(-1.95F, -0.34F, 0.05F, 1.9F).lArm(-0.15F, 0, -0.12F, 0.2F))
            .pass(9.5F, pose().torso(0.1F, 0, 0).head(0.22F, 0, 0).rArm(-1.92F, -0.34F, 0.05F, 1.9F).lArm(-0.15F, 0, -0.12F, 0.2F))
            .pass(12, pose().torso(0.1F, 0, 0).head(0.4F, 0, 0).rArm(-1.95F, -0.34F, 0.05F, 1.9F).lArm(-0.15F, 0, -0.12F, 0.2F))
            .pass(15, pose().torso(0.09F, 0, 0).head(0.22F, 0, 0).rArm(-1.9F, -0.34F, 0.05F, 1.9F).lArm(-0.15F, 0, -0.12F, 0.2F))
            .rest(StrangerDuel.RESTORES + 3, pose().torso(-0.05F, 0, 0).head(-0.22F, 0, 0).rArm(-0.35F, 0, 0.16F, 0.4F).lArm(-0.1F, 0, -0.14F, 0.2F))
            .rest(StrangerDuel.HERBAL + 2, pose()).clip(StrangerDuel.HERBAL + 2, 0, 5, false, false);

    // ---------------------------------------------------------------- OMORI's

    /** OMORI's shove out of the clash, then its knife across STRANGER's belly from left to right, its edge first. */
    static final FollowUpMotion.Clip SHOVE_SLASH = shoveSlash();

    private static FollowUpMotion.Clip shoveSlash() {
        FollowUpMotion.Pose shove = pose().torso(0.46F, 0, 0).head(-0.22F, 0, 0).rArm(-1.62F, -0.14F, 0, 0.14F).lArm(-1.56F, 0.24F, 0, 0.14F)
                .lLeg(-0.96F, 0, -0.05F, 0.76F).rLeg(0.72F, 0, 0.05F, 0.16F).root(0, 0, 0.16F);
        FollowUpMotion.Pose drawn = FollowUpMotion.cutting(FollowUpMotion.OUT_ACROSS, -0.82F, 0.22F, 0.2F).rArm(-1.22F, -1.3F, 0, 1.55F);
        FollowUpMotion.Pose through = FollowUpMotion.cutting(FollowUpMotion.THROUGH, 0.08F, 0.34F, 0.55F).rArm(-1.3F, -0.05F, 0.05F, 0.12F);
        FollowUpMotion.Pose out = FollowUpMotion.cutting(FollowUpMotion.OUT_SIDE, 0.86F, 0.26F, 0.45F).rArm(-1.3F, 1.08F, 0.2F, 0.3F);
        FollowUpMotion.Pose drift = FollowUpMotion.cutting(FollowUpMotion.OUT_SIDE, 0.94F, 0.18F, 0.35F).rArm(-1.38F, 1.2F, 0.3F, 0.38F);
        drawn.wrist(WRIST_DRAWN);
        through.wrist(WRIST_CUT);
        out.wrist(WRIST_AFTER);
        drift.wrist(WRIST_AFTER);
        FollowUpMotion.Stroke slash = new FollowUpMotion.Stroke(through, drawn, out, drift);
        slash.turn(FollowUpMotion.hand(out.v).sub(FollowUpMotion.hand(drawn.v)), 0);
        float cut = StrangerDuel.SLASH_AT;
        FollowUpMotion.Maker maker = new FollowUpMotion.Maker().rest(0, PUSHING).pass(3.5F, shove).rest(cut - 4, drawn).pass(cut, through)
                .pass(cut + 1.6F, out).rest(cut + 7, drift).rest(StrangerDuel.WIN_RELEASE, pose().rArm(-0.5F, 0.2F, 0.15F, 0.4F));
        FollowUpMotion.edgeAsItLands(maker, List.of(slash), new int[]{Math.round(cut)}, StrangerDuel.WIN_RELEASE, () -> {
        });
        return maker.clip(StrangerDuel.WIN_RELEASE, 0, 4, true, false).blows(new float[]{cut}, 1.2F, 1.2F);
    }

    /** OMORI stabbed, folded over it, then kicked off its feet and back, staggering, to stand again. */
    static final FollowUpMotion.Clip STABBED = new FollowUpMotion.Maker().rest(0, PUSHING)
            .pass(4, pose().torso(-0.05F, -0.05F, 0).head(-0.12F, 0, 0).rArm(-1.1F, 0.55F, 0.3F, 0.9F).lArm(-0.9F, -0.35F, -0.3F, 0.8F)
                    .lLeg(-0.6F, 0, -0.06F, 0.65F).rLeg(0.55F, 0, 0.06F, 0.35F))
            .pass(StrangerDuel.STAB_AT + 1, pose().torso(0.66F, 0.1F, 0.04F).head(0.5F, 0, 0).rArm(-0.1F, -0.06F, 0.22F, 0.15F).wrist(1.6F)
                    .lArm(-0.8F, 0.55F, -0.05F, 1.55F).lLeg(-0.5F, 0, -0.05F, 0.8F).rLeg(0.45F, 0, 0.05F, 0.6F).root(0, 0, -0.06F))
            .rest(StrangerDuel.KICK_AT - 1, pose().torso(0.72F, 0.12F, 0.05F).head(0.56F, 0, 0).rArm(-0.06F, -0.06F, 0.24F, 0.12F).wrist(1.65F)
                    .lArm(-0.78F, 0.58F, -0.05F, 1.6F).lLeg(-0.48F, 0, -0.05F, 0.85F).rLeg(0.42F, 0, 0.05F, 0.65F).root(0, 0, -0.06F))
            .pass(StrangerDuel.KICK_AT + 2, pose().torso(-0.5F, 0, 0).head(0.3F, 0, 0).rArm(-1.25F, 0.32F, 0.5F, 0.5F).lArm(-1.25F, -0.32F, -0.5F, 0.5F)
                    .lLeg(-0.85F, 0, -0.06F, 0.35F).rLeg(-0.45F, 0, 0.06F, 0.55F).root(0, 0.04F, 0))
            .pass(StrangerDuel.KICK_AT + 9, pose().torso(-0.18F, 0.1F, 0).head(0.2F, 0, 0).rArm(-0.65F, 0.6F, 0.6F, 0.45F).lArm(-0.8F, -0.55F, -0.6F, 0.45F)
                    .lLeg(-0.35F, 0, -0.06F, 0.5F).rLeg(0.55F, 0, 0.06F, 0.95F))
            .rest(StrangerDuel.KICK_AT + 15, pose().torso(0.32F, 0, 0).head(0.18F, 0, 0).rArm(-0.45F, 0.3F, 0.35F, 0.5F).lArm(-0.8F, 0.5F, -0.05F, 1.45F)
                    .lLeg(-0.55F, 0, -0.06F, 0.75F).rLeg(0.4F, 0, 0.06F, 0.9F))
            .rest(StrangerDuel.LOSE_RELEASE, pose().torso(0.14F, 0, 0).head(0.06F, 0, 0).rArm(-0.2F, 0.1F, 0.18F, 0.3F).lArm(-0.45F, 0.3F, -0.1F, 0.9F)
                    .lLeg(-0.2F, 0, -0.04F, 0.3F).rLeg(0.18F, 0, 0.04F, 0.35F))
            .clip(StrangerDuel.LOSE_RELEASE, 0, 4, true, false)
            .blows(new float[]{StrangerDuel.STAB_AT, StrangerDuel.KICK_AT}, 1.0F, 1.4F);

    // ---------------------------------------------------------------- low in HEART: its second clash

    // (The user, 2026-12-31: "cuando stranger salta con las tijeras omori levanta los 2 brazos pero el cuchillo no esta
    // sujeto para que bloquee desde ese angulo": it pointed back over OMORI's head, and the shears went by it, through
    // OMORI. Now each pose of the two is worked out from where the blades meet: OMORI's knife across before its brow, its
    // edge up at the shears, its other hand under its blade; the shears down over it, across it.)

    /** Which way OMORI's knife lies as it stops the shears (its model's space): across to its left, its point a little down and ahead. */
    private static final Vector3f ACROSS = new Vector3f(0.85F, 0.44F, -0.28F).normalize();
    /** ...which way its edge faces: up and ahead, to what comes down on it. */
    private static final Vector3f UP_AT_IT = new Vector3f(0, -0.95F, -0.3F).normalize();
    /** How far along its knife from its fist the shears are stopped, and where its other hand is under it (pixels). */
    private static final float STOPS = 5.4F, PALM = 9.0F;
    /** Which way the shears point as they are stopped (STRANGER's model's space: ahead and a little down), and how far along them from its fist (pixels). */
    private static final Vector3f DOWN_ON_IT = new Vector3f(0, 0.24F, -0.97F).normalize();
    private static final float STOPPED = 7.6F;

    /** OMORI's pose with its knife there, held to stop the shears: its fist at that point (its model's space), its other hand under the blade. */
    private static FollowUpMotion.Pose blocks(FollowUpMotion.Pose p, float x, float y, float z) {
        Vector3f fist = new Vector3f(x, y, z), to = new Vector3f(fist);
        for (int i = 0; i < 4; i++) {
            MementoMotion.reach(p.v, false, to.x, to.y, to.z);
            // (Its knife turned in its fist: which way it points, then which way its edge does.)
            Quaternionf fore = FollowUpMotion.armWay(p.v, p.v[FollowUpMotion.R_ARM_SPIN]).rotateX(-p.v[R_ELBOW]).conjugate();
            Vector3f way = fore.transform(new Vector3f(ACROSS)), edge = fore.transform(new Vector3f(UP_AT_IT));
            p.v[FollowUpMotion.R_WRIST] = (float) Math.asin(Math.max(-1, Math.min(1, way.y)));
            p.v[FollowUpMotion.R_TWIST] = (float) Math.atan2(-way.x, -way.z);
            edge.rotateY(-p.v[FollowUpMotion.R_TWIST]).rotateX(-p.v[FollowUpMotion.R_WRIST]);
            p.v[FollowUpMotion.R_FLIP] = (float) Math.atan2(-edge.x, edge.y);
            // (Turned so, it is held a little off where a fist holds it: its arm moved by as much.)
            to.add(fist).sub(onKnife(p.v, 0, 0));
        }
        Vector3f palm = onKnife(p.v, PALM, -1.3F);
        MementoMotion.reach(p.v, true, palm.x, palm.y, palm.z);
        return p;
    }

    /** A point of its knife in that pose (its model's space): so far along it from its fist, so far towards its edge (pixels). */
    private static Vector3f onKnife(float[] v, float along, float towardsEdge) {
        return SadMotion.onKnife(v, FollowUpMotion.GRIP_X, FollowUpMotion.GRIP_Y + towardsEdge, FollowUpMotion.GRIP_Z - along);
    }

    /** How far its other hand is from its knife's blade in that pose (pixels). */
    static float palmOff(float[] v) {
        Vector3f palm = AngryMotion.leftHand(v);
        float least = Float.MAX_VALUE;
        for (float along = 3.5F; along <= 11.5F; along += 0.25F) {
            least = Math.min(least, palm.distance(onKnife(v, along, 0)));
        }
        return least;
    }

    /** STRANGER's pose with the shears down on OMORI's knife, where that pose of OMORI's holds it: both hands on them. */
    private static FollowUpMotion.Pose bears(FollowUpMotion.Pose p, FollowUpMotion.Pose omori, float apart) {
        Vector3f at = opposite(omori.v, onKnife(omori.v, STOPS, 2.2F), p.v, apart).sub(new Vector3f(DOWN_ON_IT).mul(STOPPED));
        MementoMotion.reach(p.v, true, at.x, at.y, at.z);
        MementoMotion.reach(p.v, false, at.x - 3.4F, at.y + 0.6F, at.z + 1.2F);
        return p;
    }

    /** A point of one's (its model's space, in that pose) in that of the one it faces, in that pose, {@code apart} blocks from it. */
    static Vector3f opposite(float[] one, Vector3f at, float[] other, float apart) {
        float block = 0.9375F / 16;
        float left = at.x * block + one[FollowUpMotion.ROOT_X], up = (24 - at.y) * block + one[ROOT_Y] - FollowUpMotion.drop(one),
                ahead = -at.z * block + one[FollowUpMotion.ROOT_Z];
        return new Vector3f((-left - other[FollowUpMotion.ROOT_X]) / block, 24 - (up - other[ROOT_Y] + FollowUpMotion.drop(other)) / block,
                -(apart - ahead - other[FollowUpMotion.ROOT_Z]) / block);
    }

    /** OMORI down on a knee under it, the more it gives way the lower the knife and the further back its chest ({@code much}: -1 to 1). */
    private static FollowUpMotion.Pose under(float much) {
        float lost = Math.max(0, much), won = Math.max(0, -much);
        return blocks(pose().torso(-0.04F - 0.2F * lost + 0.1F * won, 0.06F, 0).head(-0.4F + 0.08F * lost + 0.05F * won, 0.05F, 0)
                        .rArm(-2.3F, -0.1F, 0.1F, 0.5F).lArm(-1.9F, 0.5F, -0.1F, 0.6F)
                        .lLeg(-1.48F, 0, -0.06F, 1.55F).rLeg(0.25F, 0, 0.08F, 1.9F),
                -4.8F, -5.2F + 2.4F * lost - 0.9F * won, -5.7F + 0.6F * lost + 0.4F * won);
    }

    /** ...and STRANGER over it, both hands on the shears, its weight on them, the further forward the more OMORI gives way. */
    private static FollowUpMotion.Pose over(float much, FollowUpMotion.Pose omori) {
        return bears(pose().torso(0.3F + 0.12F * much, 0.16F, 0).head(0.2F + 0.05F * much, -0.1F, 0)
                .lArm(-2.0F, 0.4F, -0.1F, 0.5F).rArm(-1.9F, -0.3F, 0.1F, 0.6F)
                .lLeg(-0.5F, 0, -0.06F, 0.45F).rLeg(0.5F, 0, 0.06F, 0.15F).root(0, 0.03F, 0.06F + 0.05F * much), omori, StrangerDuel.OVER);
    }

    /** The two of them as OMORI wins it, as neither does, and as it gives way. */
    private static final FollowUpMotion.Pose[] UNDER = {under(-1), under(0), under(1)}, OVER = {over(-1, UNDER[0]), over(0, UNDER[1]), over(1, UNDER[2])};
    private static final FollowUpMotion.Pose BLOCKING = UNDER[1], BEARING = OVER[1];

    /** Where the two are, OMORI giving way that much (-1 to 1; both by the same, so their blades stay together): STRANGER's weight thrown on them again and again. */
    private static float giving(float t, float push) {
        return Math.max(-1.1F, Math.min(1.1F, push + 0.16F * heave(t, 17)));
    }

    private static void through(FollowUpMotion.Pose[] three, float k, float[] v) {
        for (int c = 0; c < CHANNELS; c++) {
            float a = three[0].v[c], b = three[1].v[c], d = three[2].v[c];
            v[c] = b + k * (d - a) / 2 + k * k * ((d + a) / 2 - b);
        }
    }

    /** STRANGER's in the second clash ({@code push} the more it is giving way). Into {@code v}. */
    static void bearing(float t, float push, float[] v) {
        through(OVER, giving(t, -push), v);
        tremble(t, 0.7F + 0.4F * Math.abs(push), v, L_ARM_PITCH);
    }

    /** OMORI's in the second clash ({@code push} the more it is giving way). Into {@code v}. */
    static void blocking(float t, float push, float[] v) {
        through(UNDER, giving(t, push), v);
        tremble(t + 17, 0.7F + 0.5F * Math.max(0, push), v, R_ARM_PITCH);
    }

    /** Where STRANGER's shears point in it (as {@link #shearsPinning}'s): over OMORI's knife, their flat to whoever sees the two from beside. */
    static float[] shearsBearing() {
        return between(ONTO, ONTO, 0, 1);
    }

    /**
     * ...and as it leaps down on it (LEAP's ticks): up off its hand's own hold as its arms go up, back over its head at the
     * top, then over and down in front of it, faster and faster, to where they are stopped.
     */
    static float[] shearsLeap(float t) {
        float much = FollowUpMotion.ease((t - StrangerDuel.LEAP_FROM) / 3), top = StrangerDuel.LEAP_LANDS - 3F;
        if (much <= 0) {
            return null;
        }
        float down = Math.max(0, Math.min(1, (t - top) / 3)), lands = (float) Math.atan2(ONTO[1], ONTO[0]);
        float angle = WOUND + (lands - WOUND) * (float) Math.pow(down, 1.5);
        return new float[]{much, (float) Math.cos(angle), (float) Math.sin(angle), 0, 0, 0, 1};
    }

    /** What {@code aim} says, but only so much of it: on its way back to how its hand holds them. */
    static float[] less(float[] aim, float much) {
        float[] out = aim.clone();
        out[0] *= much;
        return out;
    }

    /** (Ahead, up, to its left: their blades' way; then their flat's.) */
    private static final float[] ONTO = {-DOWN_ON_IT.z, -DOWN_ON_IT.y, DOWN_ON_IT.x, 0, 0, 1};
    /** How far up and back they are at the top of its leap (radians: from straight ahead). */
    private static final float WOUND = 2.5F;

    /** OMORI's knife up to meet the shears as they come down on it; and driven down by them, its knee to the boards. */
    private static final FollowUpMotion.Pose MET = blocks(pose().torso(0.06F, 0.06F, 0).head(-0.45F, 0.05F, 0).rArm(-2.3F, -0.1F, 0.1F, 0.4F)
            .lArm(-1.9F, 0.5F, -0.1F, 0.5F).lLeg(-0.85F, 0, -0.06F, 1.0F).rLeg(0.3F, 0, 0.08F, 1.0F), -4.8F, -6.0F, -5.4F),
            DRIVEN = blocks(pose().torso(-0.16F, 0.06F, 0).head(-0.3F, 0.05F, 0).rArm(-2.0F, -0.1F, 0.1F, 0.9F).lArm(-1.7F, 0.5F, -0.1F, 1.0F)
                    .lLeg(-1.6F, 0, -0.06F, 1.75F).rLeg(0.3F, 0, 0.08F, 2.0F), -4.8F, -2.8F, -5.2F);

    /** STRANGER thrown off, gathered, leaping up with the shears high and down onto OMORI's knife. */
    static final FollowUpMotion.Clip LEAP = new FollowUpMotion.Maker().rest(0, BRACED)
            .pass(3, pose().torso(-0.38F, 0.12F, 0.06F).head(-0.3F, 0, 0).lArm(-2.1F, -0.85F, -0.5F, 0.5F).rArm(-1.2F, 0.9F, 0.5F, 0.4F)
                    .lLeg(-0.7F, 0, -0.05F, 0.6F).rLeg(0.4F, 0, 0.05F, 0.9F).root(0, 0.02F, -0.1F))
            .rest(8, pose().torso(0.55F, -0.1F, 0).head(-0.35F, 0.08F, 0).lArm(-0.25F, 0.35F, -0.25F, 0.55F).rArm(-0.5F, -0.1F, 0.25F, 0.35F)
                    .lLeg(-1.05F, 0, -0.05F, 1.5F).rLeg(0.55F, 0, 0.05F, 1.25F))
            .rest(StrangerDuel.LEAP_FROM - 1, pose().torso(0.75F, 0, 0).head(-0.55F, 0, 0).lArm(0.65F, 0.2F, -0.3F, 1.0F)
                    .rArm(0.55F, -0.1F, 0.3F, 0.9F).lLeg(-1.25F, 0, -0.05F, 1.9F).rLeg(0.35F, 0, 0.05F, 1.7F))
            .pass(StrangerDuel.LEAP_FROM + 2, pose().torso(-0.2F, 0, 0).head(0.1F, 0, 0).lArm(-2.85F, 0.18F, -0.1F, 0.35F)
                    .rArm(-2.75F, -0.3F, 0.1F, 0.45F).lLeg(0.4F, 0, -0.04F, 1.1F).rLeg(0.15F, 0, 0.04F, 1.5F).ground(0))
            .pass(StrangerDuel.LEAP_FROM + 5, pose().torso(-0.36F, 0, 0).head(0.28F, 0, 0).lArm(-3.25F, 0.15F, -0.12F, 0.45F)
                    .rArm(-3.15F, -0.32F, 0.12F, 0.5F).lLeg(-0.7F, 0, -0.04F, 1.7F).rLeg(-0.2F, 0, 0.04F, 1.9F).ground(0))
            // (Down with all of it onto OMORI's knife, its feet not down yet; then they are, its weight on it.)
            .pass(StrangerDuel.LEAP_LANDS, bears(pose().torso(0.42F, 0.16F, 0).head(0.3F, -0.1F, 0).lArm(-1.7F, 0.4F, -0.1F, 0.4F)
                    .rArm(-1.6F, -0.3F, 0.1F, 0.5F).lLeg(-0.95F, 0, -0.06F, 1.2F).rLeg(-0.1F, 0, 0.06F, 1.25F).root(0, 0.26F, 0).ground(0),
                    MET, StrangerDuel.OVER - StrangerDuel.DRIVEN_BACK))
            .pass(StrangerDuel.LEAP_LANDS + 4, bears(pose().torso(0.5F, 0.16F, 0).head(0.24F, -0.1F, 0).lArm(-1.9F, 0.4F, -0.1F, 0.5F)
                    .rArm(-1.8F, -0.3F, 0.1F, 0.6F).lLeg(-0.7F, 0, -0.06F, 0.95F).rLeg(0.5F, 0, 0.06F, 0.55F).root(0, 0, 0.1F),
                    DRIVEN, StrangerDuel.OVER))
            .rest(StrangerDuel.LEAP_TWO, BEARING).clip(StrangerDuel.LEAP_TWO, 0, 0, false, false)
            .blows(new float[]{StrangerDuel.LEAP_LANDS}, 0.8F, 1.2F);

    /** OMORI, its shove spent, seeing it come down on it: the knife thrown up, a knee to the boards under the blow. */
    static final FollowUpMotion.Clip CAUGHT = new FollowUpMotion.Maker().rest(0, PUSHING)
            .pass(6, pose().torso(0.5F, -0.1F, 0).head(-0.2F, 0.1F, 0).rArm(-1.1F, -0.25F, 0.05F, 0.35F).lArm(-0.6F, 0.5F, -0.05F, 0.7F)
                    .lLeg(-0.9F, 0, -0.05F, 0.95F).rLeg(0.7F, 0, 0.05F, 0.35F))
            .rest(12, pose().torso(0.02F, -0.15F, 0).head(-0.12F, 0.12F, 0).rArm(-0.75F, 0.15F, 0.15F, 0.75F)
                    .lArm(-0.45F, -0.15F, -0.15F, 0.55F).lLeg(-0.35F, 0, -0.05F, 0.35F).rLeg(0.35F, 0, 0.05F, 0.3F))
            // (The knife turned across and its other hand to it, before its chest; both up to meet it.)
            .pass(17.5F, blocks(pose().torso(0.02F, -0.1F, 0).head(-0.5F, 0.05F, 0).rArm(-1.4F, -0.1F, 0.1F, 0.9F).lArm(-1.2F, 0.5F, -0.1F, 0.9F)
                    .lLeg(-0.45F, 0, -0.05F, 0.55F).rLeg(0.4F, 0, 0.06F, 0.45F), -5.2F, 0.4F, -6.6F))
            .pass(StrangerDuel.LEAP_LANDS, MET)
            .pass(StrangerDuel.LEAP_LANDS + 4, DRIVEN)
            .rest(StrangerDuel.LEAP_TWO, BLOCKING).clip(StrangerDuel.LEAP_TWO, 0, 0, true, false)
            .blows(new float[]{StrangerDuel.LEAP_LANDS}, 0.8F, 1.2F);

    // ---------------------------------------------------------------- its third: astride OMORI

    /** Its knees either side of OMORI, the legs of the third clash. */
    private static FollowUpMotion.Pose astride(FollowUpMotion.Pose pose) {
        return pose.lLeg(-0.35F, 0, -0.62F, 2.0F).rLeg(-0.35F, 0, 0.62F, 2.0F);
    }

    /** STRANGER astride, both hands on the shears, pushing them down on OMORI. */
    private static final FollowUpMotion.Pose PINNING = astride(pose().torso(0.42F, 0, 0).head(0.2F, 0, 0)
            .lArm(-1.45F, 0.38F, -0.2F, 0.65F).rArm(-1.4F, -0.5F, 0.22F, 0.75F));
    /**
     * ...and reared up, the shears held to the sky over its head in both hands (the user, 2026-12-28: "con las tijeras
     * elevadas al cielo"): its arms forward of its head, for a model's hands reach only its crown straight up, and
     * from OMORI's eyes behind it, unseen.
     */
    private static final FollowUpMotion.Pose SKY = astride(pose().torso(-0.2F, 0, 0).head(0.45F, 0, 0)
            .lArm(-2.35F, 0.35F, -0.15F, 0.15F).rArm(-2.35F, -0.4F, 0.15F, 0.2F));
    /** OMORI flat on its back, both hands on its knife, holding the shears off its face. */
    private static final FollowUpMotion.Pose PINNED = pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).head(0.38F, 0, 0)
            .rArm(-1.48F, -0.38F, 0.05F, 0.75F).lArm(-1.38F, 0.5F, -0.05F, 0.85F)
            .lLeg(-0.04F, 0, -0.08F, 0.15F).rLeg(-0.45F, 0, 0.12F, 0.95F);

    /** STRANGER's in the third ({@code push} the more it wins, {@code strength} 0 to 1 as it grows). Into {@code v}. */
    static void pinning(float t, float push, float strength, float[] v) {
        // (It rears up, the shears to the sky, and drives them down on OMORI's knife again: harder and sooner as it goes.)
        float up = lifted(t, strength), struck = struck(t, strength);
        for (int c = 0; c < CHANNELS; c++) {
            v[c] = PINNING.v[c] + (SKY.v[c] - PINNING.v[c]) * up;
        }
        float down = 1 - up;
        v[TORSO_PITCH] += (0.14F * push + 0.1F * strength) * down + (0.12F + 0.12F * strength) * struck;
        v[HEAD_PITCH] += 0.08F * struck;
        v[L_ARM_PITCH] += 0.1F * push * down;
        v[R_ARM_PITCH] += 0.1F * push * down;
        v[HEAD_ROLL] += 0.12F * strength * (float) Math.sin(t * 0.9F);
        tremble(t, 1.4F + 1.6F * strength + 1.5F * struck, v, L_ARM_PITCH);
    }

    /**
     * How high its shears are over its head in its third clash at {@code t} ticks into it (0 pressing them down, 1 held to
     * the sky), as its strength grows (0 to 1): up, held there, driven down.
     */
    static float lifted(float t, float strength) {
        float p = cycle(t, strength);
        if (p < 0.4F) {
            return FollowUpMotion.ease(p / 0.4F);
        }
        if (p < 0.62F) {
            return 1;
        }
        if (p < 0.7F) {
            float x = (p - 0.62F) / 0.08F;
            return 1 - x * x;
        }
        return 0;
    }

    /** ...and how hard they have just come down on OMORI's knife (1: now, dying away). */
    static float struck(float t, float strength) {
        float p = cycle(t, strength);
        if (p < 0.7F) {
            return 0;
        }
        float left = 1 - (p - 0.7F) / 0.3F;
        return left * left;
    }

    // ---------------------------------------------------------------- where its shears point

    /**
     * Where its shears point as it uses them on OMORI's face (the user, 2026-12-28: "con las tijeras elevadas al cielo"):
     * held the other way round (a reverse grip), set by where their blades are to go rather than by its arm (which would
     * show them edge on, or past OMORI's eyes): {how much (0: as its hand holds them, 1: so), their blades' way (forward,
     * up, to its left: from its own body), the way their flat faces (the same)}; null: as its hand holds them.
     */
    static float[] shearsPinning(float t, float strength) {
        return between(PRESS, SKYWARD, lifted(t, strength), 1);
    }

    /** ...as it takes OMORI off its feet: swung up with them once astride, driven down onto its knife (STRANGER's TACKLE's ticks). */
    static float[] shearsTackle(float t) {
        if (t < StrangerDuel.TACKLE_HITS + 6) {
            return null;
        }
        if (t < StrangerDuel.TACKLE_STABS - 1) {
            return between(SKYWARD, SKYWARD, 0, FollowUpMotion.ease((t - StrangerDuel.TACKLE_HITS - 6) / (StrangerDuel.TACKLE_RAISE - StrangerDuel.TACKLE_HITS)));
        }
        return between(SKYWARD, PRESS, Math.min(1, (t - StrangerDuel.TACKLE_STABS + 1) / 3), 1);
    }

    /** ...and through OMORI (the third lost), then back as its hand holds them as it gets off (PLUNGE's ticks). */
    static float[] shearsPlunge(float t) {
        if (t < 3.5F) {
            return between(PRESS, SKYWARD, FollowUpMotion.ease(t / 3.5F), 1);
        }
        if (t < StrangerDuel.OFF_AT - 3) {
            float x = Math.min(1, (t - 3.5F) / (StrangerDuel.PLUNGE_AT - 3.5F));
            return between(SKYWARD, THROUGH, x * x, 1);
        }
        float much = 1 - FollowUpMotion.ease((t - StrangerDuel.OFF_AT + 3) / 7);
        return much <= 0 ? null : between(THROUGH, THROUGH, 0, much);
    }

    /** Their blades down onto OMORI's knife, across it; up over its head; through OMORI. */
    private static final float[] PRESS = {0.45F, -0.78F, -0.44F, 1, 0.45F, 0}, SKYWARD = {0.22F, 0.96F, -0.16F, 1, -0.2F, 0},
            THROUGH = {0.35F, -0.93F, 0, 1, 0.3F, 0.4F};

    /** ...let go of as the third is held and it recoils, back overhand in its fist (RECOILS' ticks). */
    static float[] shearsRecoil(float t) {
        float much = 1 - FollowUpMotion.ease(t / 10);
        return much <= 0 ? null : between(PRESS, PRESS, 0, much);
    }

    /** How far they are raised as it drives them through OMORI, the third lost (PLUNGE's ticks): up, then down. */
    static float plunged(float t) {
        return t < 3.5F ? FollowUpMotion.ease(t / 3.5F) : 1 - FollowUpMotion.ease((t - 3.5F) / (StrangerDuel.PLUNGE_AT - 3.5F));
    }

    /** How far its shears are raised to the sky as it takes OMORI off its feet (TACKLE's ticks; as {@link #lifted} has it). */
    static float raised(float t) {
        float up = Math.max(0, Math.min(1, (t - StrangerDuel.TACKLE_HITS - 8) / (StrangerDuel.TACKLE_RAISE + 6 - StrangerDuel.TACKLE_HITS - 8)));
        return t > StrangerDuel.TACKLE_STABS - 1 ? up * Math.max(0, 1 - (t - StrangerDuel.TACKLE_STABS + 1) / 3) : up;
    }

    private static float[] between(float[] from, float[] to, float k, float much) {
        float[] out = new float[7];
        out[0] = much;
        for (int i = 0; i < 6; i++) {
            out[i + 1] = from[i] + (to[i] - from[i]) * k;
        }
        return out;
    }

    private static float cycle(float t, float strength) {
        float q = t / (30 - 12 * strength);
        return q - (float) Math.floor(q);
    }

    /** OMORI's in the third ({@code push} the more it is giving way, {@code struck} a blow of the shears come down on it). Into {@code v}. */
    static void pinned(float t, float push, float struck, float[] v) {
        System.arraycopy(PINNED.v, 0, v, 0, CHANNELS);
        v[R_ARM_PITCH] -= 0.25F * push - 0.12F * struck;
        v[L_ARM_PITCH] -= 0.22F * push - 0.12F * struck;
        v[R_ELBOW] += 0.55F * Math.max(0, push) + 0.4F * struck;
        v[L_ELBOW] += 0.55F * Math.max(0, push) + 0.4F * struck;
        v[HEAD_PITCH] -= 0.15F * Math.max(0, push);
        v[R_KNEE] += 0.12F * (float) Math.sin(t * 0.6F);
        v[R_LEG_PITCH] += 0.06F * (float) Math.sin(t * 0.47F);
        tremble(t + 9, 1.6F + Math.max(0, push), v, R_ARM_PITCH);
    }

    /** Rearing up (negative) then thrown down (positive), once every {@code every} ticks. */
    private static float heave(float t, float every) {
        float p = (t % every) / every;
        return p < 0.6F ? -(float) Math.sin(Math.PI * p / 0.6F) * 0.55F : (float) Math.sin(Math.PI * (p - 0.6F) / 0.4F);
    }

    /** STRANGER thrown off, gathered, low into OMORI's middle, astride it, the shears to the sky, and down. */
    static final FollowUpMotion.Clip TACKLE = new FollowUpMotion.Maker().rest(0, BEARING)
            .pass(4, pose().torso(-0.48F, 0.18F, 0.1F).head(-0.36F, 0.05F, 0).lArm(-2.3F, -0.9F, -0.65F, 0.55F).rArm(-1.3F, 0.95F, 0.6F, 0.45F)
                    .lLeg(-0.6F, 0, -0.05F, 0.5F).rLeg(0.5F, 0, 0.05F, 0.8F))
            .rest(9, pose().torso(0.62F, 0, 0).head(-0.45F, 0, 0).lArm(0.45F, 0.15F, -0.2F, 0.95F).rArm(0.2F, -0.1F, 0.28F, 0.6F)
                    .lLeg(-1.15F, 0, -0.05F, 1.75F).rLeg(0.5F, 0, 0.05F, 1.5F))
            .pass(StrangerDuel.TACKLE_FROM + 2, pose().torso(1.1F, 0, 0).head(-0.85F, 0, 0).lArm(-1.55F, -0.35F, -0.25F, 0.55F)
                    .rArm(-1.75F, 0.25F, 0.35F, 0.3F).lLeg(0.55F, 0, -0.05F, 0.25F).rLeg(1.0F, 0, 0.05F, 0.55F).root(0, 0, 0.1F))
            .pass(StrangerDuel.TACKLE_HITS, pose().torso(0.95F, 0, 0).head(-0.6F, 0.1F, 0).lArm(-1.2F, 0.45F, 0, 0.7F)
                    .rArm(-1.25F, -0.5F, 0, 0.65F).lLeg(-0.2F, 0, -0.05F, 0.7F).rLeg(0.75F, 0, 0.05F, 0.8F))
            .rest(StrangerDuel.TACKLE_HITS + 8, astride(pose().torso(0.2F, 0, 0).head(0.35F, 0, 0).lArm(-0.7F, 0.3F, -0.2F, 0.7F)
                    .rArm(-0.8F, -0.4F, 0.2F, 0.7F)))
            .rest(StrangerDuel.TACKLE_RAISE + 6, astride(pose().torso(-0.28F, 0, 0).head(0.55F, 0, 0).lArm(-2.4F, 0.35F, -0.15F, 0.2F)
                    .rArm(-2.35F, -0.42F, 0.15F, 0.25F)))
            .rest(StrangerDuel.TACKLE_STABS - 1, astride(pose().torso(-0.38F, 0, 0).head(0.65F, 0, 0).lArm(-2.55F, 0.33F, -0.15F, 0.1F)
                    .rArm(-2.5F, -0.38F, 0.15F, 0.15F)))
            .pass(StrangerDuel.TACKLE_STABS + 2, astride(pose().torso(0.72F, 0, 0).head(0.32F, 0, 0).lArm(-1.05F, 0.32F, -0.08F, 0.2F)
                    .rArm(-1.0F, -0.48F, 0.1F, 0.3F)))
            .rest(StrangerDuel.TACKLE, PINNING).clip(StrangerDuel.TACKLE, 0, 0, false, false)
            .blows(new float[]{StrangerDuel.TACKLE_HITS, StrangerDuel.TACKLE_STABS + 2}, 0.8F, 1.3F);

    /** OMORI shoving it off (its knife still across, in both hands) and up to its feet, then taken off them and onto its back, the knife up to meet the shears. */
    static final FollowUpMotion.Clip TACKLED = new FollowUpMotion.Maker().rest(0, BLOCKING)
            .pass(4, blocks(pose().torso(0.24F, 0.06F, 0).head(-0.2F, 0, 0).rArm(-2.1F, -0.1F, 0.05F, 0.2F).lArm(-1.9F, 0.4F, -0.05F, 0.3F)
                    .lLeg(-0.9F, 0, -0.05F, 0.9F).rLeg(0.5F, 0, 0.06F, 0.6F), -4.8F, -3.6F, -8.6F))
            .rest(10, pose().torso(0.08F, -0.2F, 0).head(-0.02F, 0.2F, 0).rArm(-0.95F, 0.15F, 0.15F, 0.8F)
                    .lArm(-0.55F, -0.25F, -0.15F, 0.7F).lLeg(-0.4F, 0, -0.06F, 0.45F).rLeg(0.38F, 0, 0.06F, 0.35F))
            .rest(StrangerDuel.TACKLE_HITS - 3, pose().torso(-0.1F, 0, 0).head(0.05F, 0, 0).rArm(-1.5F, -0.25F, 0.05F, 0.9F)
                    .lArm(-1.35F, 0.4F, 0, 1.0F).lLeg(-0.35F, 0, -0.06F, 0.4F).rLeg(0.4F, 0, 0.06F, 0.4F))
            .pass(StrangerDuel.TACKLE_HITS + 2, pose().turned(0, -0.6F).root(0, 0.12F, 0).ground(0.3F).torso(-0.1F, 0, 0).head(0.45F, 0, 0)
                    .rArm(-2.2F, 0.5F, 0.4F, 0.5F).lArm(-2.2F, -0.5F, -0.4F, 0.5F).lLeg(-0.8F, 0, -0.1F, 0.4F).rLeg(-0.3F, 0, 0.1F, 0.7F))
            .pass(StrangerDuel.TACKLE_HITS + 6, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).head(-0.2F, 0, 0)
                    .rArm(-2.75F, 0.7F, 0.5F, 0.3F).lArm(-2.75F, -0.7F, -0.5F, 0.3F).lLeg(-0.55F, 0, -0.12F, 0.55F).rLeg(-0.35F, 0, 0.12F, 0.8F))
            .rest(StrangerDuel.TACKLE_HITS + 10, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).head(0.15F, 0, 0)
                    .rArm(-2.5F, 0.5F, 0.3F, 0.5F).lArm(-2.4F, -0.4F, -0.3F, 0.5F).lLeg(-0.05F, 0, -0.08F, 0.15F).rLeg(-0.45F, 0, 0.12F, 0.95F))
            .rest(StrangerDuel.TACKLE_RAISE + 9, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).head(0.55F, 0, 0)
                    .rArm(-1.7F, -0.3F, 0.05F, 0.5F).lArm(-1.6F, 0.45F, -0.05F, 0.6F).lLeg(-0.05F, 0, -0.08F, 0.15F).rLeg(-0.45F, 0, 0.12F, 0.95F))
            .pass(StrangerDuel.TACKLE_STABS + 2, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).head(0.2F, 0, 0)
                    .rArm(-1.75F, -0.4F, 0.05F, 1.35F).lArm(-1.6F, 0.5F, -0.05F, 1.45F).lLeg(-0.3F, 0, -0.1F, 0.5F).rLeg(-0.6F, 0, 0.14F, 1.2F))
            .rest(StrangerDuel.TACKLE, PINNED).clip(StrangerDuel.TACKLE, 0, 0, false, false)
            .blows(new float[]{StrangerDuel.TACKLE_HITS, StrangerDuel.TACKLE_STABS + 2}, 0.8F, 1.3F);

    // ---------------------------------------------------------------- the third lost

    /** The shears reared up once more and driven down, held; then off OMORI and up, to its remedy. */
    static final FollowUpMotion.Clip PLUNGE = new FollowUpMotion.Maker().rest(0, PINNING)
            .rest(3.5F, astride(pose().torso(-0.3F, 0, 0).head(0.5F, 0, 0).lArm(-2.45F, 0.33F, -0.15F, 0.15F).rArm(-2.4F, -0.4F, 0.15F, 0.2F)))
            .pass(StrangerDuel.PLUNGE_AT, astride(pose().torso(0.95F, 0, 0).head(0.15F, 0, 0).lArm(-0.7F, 0.28F, -0.05F, 0.08F)
                    .rArm(-0.65F, -0.46F, 0.08F, 0.15F)))
            .rest(StrangerDuel.OFF_AT - 3, astride(pose().torso(0.88F, 0.04F, 0).head(0.25F, 0, 0).lArm(-0.72F, 0.28F, -0.05F, 0.1F)
                    .rArm(-0.66F, -0.46F, 0.08F, 0.18F)))
            .pass(StrangerDuel.OFF_AT + 4, pose().torso(0.35F, 0, 0).head(0.3F, 0, 0).lArm(-0.6F, 0.1F, -0.12F, 0.3F)
                    .rArm(-0.5F, -0.1F, 0.14F, 0.35F).lLeg(-1.2F, 0, -0.1F, 1.4F).rLeg(0.2F, 0, 0.1F, 1.3F))
            .rest(StrangerDuel.PIN_REMEDY, pose().lArm(-0.2F, 0, -0.14F, 0.25F).rArm(-0.15F, 0, 0.14F, 0.25F))
            .clip(StrangerDuel.PIN_REMEDY, 0, 0, false, false).blows(new float[]{StrangerDuel.PLUNGE_AT}, 0.8F, 1.3F);

    /** OMORI run through where it lies: its arms give, its body jumps; curled over it, then up to sit and stand. */
    static final FollowUpMotion.Clip STABBED_DOWN = new FollowUpMotion.Maker().rest(0, PINNED)
            .pass(3.5F, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).head(0.1F, 0, 0).rArm(-2.0F, -0.35F, 0.1F, 1.4F)
                    .lArm(-1.9F, 0.45F, -0.1F, 1.5F).lLeg(-0.1F, 0, -0.08F, 0.3F).rLeg(-0.5F, 0, 0.12F, 1.0F))
            .pass(StrangerDuel.PLUNGE_AT + 1, pose().turned(0, -1.5708F).root(0, 0.17F, 0).ground(0).torso(0.25F, 0, 0).head(-0.35F, 0, 0)
                    .rArm(-0.6F, 0.7F, 0.5F, 0.6F).lArm(-0.6F, -0.7F, -0.5F, 0.6F).lLeg(-0.9F, 0, -0.12F, 0.9F).rLeg(-0.75F, 0, 0.14F, 0.9F))
            .rest(12, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).torso(0.12F, 0, 0.08F).head(0.3F, 0.2F, 0)
                    .rArm(-1.2F, -0.55F, 0, 1.8F).lArm(-1.1F, 0.55F, 0, 1.85F).lLeg(-0.8F, 0, -0.05F, 1.4F).rLeg(-0.9F, 0, 0.05F, 1.55F))
            .rest(26, pose().turned(0, -1.5708F).root(0, 0.14F, 0).ground(0).torso(0.14F, 0, 0.1F).head(0.34F, 0.3F, 0)
                    .rArm(-1.15F, -0.55F, 0, 1.85F).lArm(-1.05F, 0.55F, 0, 1.9F).lLeg(-0.75F, 0, -0.05F, 1.35F).rLeg(-0.85F, 0, 0.05F, 1.5F))
            .pass(35, pose().turned(0, -0.8F).root(0, 0.1F, 0).ground(0.3F).torso(0.45F, 0, 0).head(0.2F, 0, 0)
                    .rArm(-0.55F, -0.4F, 0.1F, 1.3F).lArm(0.6F, 0, -0.35F, 0.3F).lLeg(-1.3F, 0, -0.08F, 1.3F).rLeg(-0.7F, 0, 0.08F, 1.7F))
            .pass(41, pose().turned(0, -0.2F).torso(0.55F, 0, 0).head(0.1F, 0, 0).rArm(-0.55F, 0, 0.2F, 0.6F).lArm(-0.5F, 0, -0.2F, 0.6F)
                    .lLeg(-1.0F, 0, -0.06F, 1.35F).rLeg(0.25F, 0, 0.06F, 1.2F))
            .rest(StrangerDuel.PIN_RELEASE, pose()).clip(StrangerDuel.PIN_RELEASE, 0, 4, false, false)
            .blows(new float[]{StrangerDuel.PLUNGE_AT}, 0.8F, 1.3F);

    // ---------------------------------------------------------------- held 7 seconds

    /** OMORI's arms driven up in its fury, half off the boards. */
    static final FollowUpMotion.Clip FURY = new FollowUpMotion.Maker().rest(0, PINNED)
            .pass(4, pose().turned(0, -1.55F).root(0, 0.14F, 0).ground(0).head(0.3F, 0, 0).rArm(-1.5F, -0.4F, 0.05F, 1.2F)
                    .lArm(-1.4F, 0.5F, -0.05F, 1.3F).lLeg(-0.1F, 0, -0.08F, 0.2F).rLeg(-0.6F, 0, 0.12F, 1.2F))
            .rest(9, pose().turned(0, -1.3F).root(0, 0.16F, 0).ground(0).torso(0.3F, -0.1F, 0).head(0.55F, 0, 0).rArm(-1.7F, -0.3F, 0, 0.1F)
                    .lArm(-1.62F, 0.35F, 0, 0.12F).lLeg(-0.3F, 0, -0.08F, 0.3F).rLeg(-0.75F, 0, 0.12F, 1.4F))
            .rest(StrangerDuel.BLACK_AT, pose().turned(0, -1.28F).root(0, 0.16F, 0).ground(0).torso(0.32F, -0.12F, 0).head(0.6F, 0, 0)
                    .rArm(-1.72F, -0.32F, 0, 0.08F).lArm(-1.62F, 0.35F, 0, 0.1F).lLeg(-0.32F, 0, -0.08F, 0.32F).rLeg(-0.76F, 0, 0.12F, 1.42F))
            .clip(StrangerDuel.BLACK_AT, 0, 0, false, false);

    /** STRANGER flung back a little by it, on its knees still. */
    static final FollowUpMotion.Clip RECOILS = new FollowUpMotion.Maker().rest(0, PINNING)
            .pass(5, astride(pose().torso(0.4F, 0, 0).head(0.1F, 0, 0).lArm(-1.3F, 0.3F, -0.1F, 0.5F).rArm(-1.25F, -0.45F, 0.1F, 0.6F)))
            .rest(11, astride(pose().torso(-0.16F, 0.1F, 0).head(-0.2F, 0.1F, 0).lArm(-1.95F, 0.2F, -0.15F, 0.55F)
                    .rArm(-1.85F, -0.35F, 0.12F, 0.65F)))
            .rest(StrangerDuel.BLACK_AT, astride(pose().torso(-0.18F, 0.1F, 0).head(-0.2F, 0.1F, 0).lArm(-1.98F, 0.2F, -0.15F, 0.55F)
                    .rArm(-1.88F, -0.35F, 0.12F, 0.65F)))
            .clip(StrangerDuel.BLACK_AT, 0, 0, false, false);

    /** STRANGER sat slumped on the boards after OMORI's STAB, propped on its hands, its head hung to one side. */
    private static final FollowUpMotion.Pose FALLEN = pose().torso(0.12F, 0, 0.1F).head(0.28F, -0.14F, 0.14F)
            .lArm(0.45F, 0, -0.38F, 0.2F).rArm(0.4F, 0, 0.38F, 0.35F)
            .lLeg(-1.45F, -0.22F, -0.18F, 0.15F).rLeg(-1.5F, 0.18F, 0.14F, 0.55F);

    /** ...breathing, trembling (its lines from there; its second, it gets up: {@link #RISE_WEARY}). Into {@code v}. */
    static void fallen(float t, float[] v) {
        System.arraycopy(FALLEN.v, 0, v, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.3F);
        v[TORSO_PITCH] += 0.05F * breath;
        v[HEAD_PITCH] += 0.04F * (float) Math.sin(t * 0.3F - 0.6F);
        v[R_ARM_PITCH] += 0.015F * (float) Math.sin(t * 2.3F);
        v[L_ARM_PITCH] += 0.012F * (float) Math.sin(t * 2.6F + 1);
    }

    // ---------------------------------------------------------------- its second phase (the user, 2026-12-29)

    /**
     * Worn out, how it stands and walks from then on (the user: "con los brazos colgando y la cabeza hacia un lado para
     * mostrar que esta cansado"): hunched, its arms hanging straight down, its head fallen to one side, its knees slack.
     */
    static final FollowUpMotion.Pose WEARY = pose().torso(0.24F, 0, 0.07F).head(0.3F, 0, 0.42F)
            .lArm(-0.23F, 0.04F, -0.06F, 0.08F).rArm(-0.21F, -0.04F, 0.08F, 0.12F)
            .lLeg(-0.18F, 0.02F, -0.06F, 0.34F).rLeg(-0.05F, -0.02F, 0.06F, 0.18F);

    /**
     * ...breathing hard and slow, swaying; walking ({@code walk}, {@code speed}: its legs' as the game has them), dragging
     * itself along, its arms swinging loose after its steps. Into {@code v}.
     */
    static void weary(float t, float walk, float speed, float[] v) {
        System.arraycopy(WEARY.v, 0, v, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.17F), lag = (float) Math.sin(t * 0.17F - 0.8F), sway = (float) Math.sin(t * 0.061F);
        v[TORSO_PITCH] += 0.05F * breath;
        v[TORSO_ROLL] += 0.025F * sway;
        v[HEAD_PITCH] += 0.07F * lag;
        v[HEAD_ROLL] += 0.03F * sway;
        v[L_ARM_PITCH] -= 0.05F * breath;
        v[R_ARM_PITCH] -= 0.05F * breath;
        v[ROOT_Y] += 0.008F * breath;
        float gait = Math.min(1, speed * 2), step = (float) Math.sin(walk * 0.6662F - 0.7F);
        v[L_ARM_PITCH] += 0.24F * gait * step;
        v[R_ARM_PITCH] -= 0.24F * gait * step;
        v[TORSO_ROLL] += 0.06F * gait * (float) Math.sin(walk * 0.6662F);
        v[TORSO_PITCH] += 0.09F * gait;
        v[HEAD_PITCH] += 0.06F * gait * (float) Math.abs(Math.sin(walk * 0.6662F));
    }

    /**
     * Its attack in its second phase (the user: "temblando y mas cansado pero a mas velocidad"): the shears dragged up,
     * heavy, and thrown round with all its weight, almost falling after them; back to standing worn out. In
     * {@link #ATTACK}'s own ticks (its hit at 15), so it is paced as it is.
     */
    static final FollowUpMotion.Clip ATTACK_WEARY = new FollowUpMotion.Maker().rest(0, WEARY)
            .pass(4, pose().torso(0.36F, -0.18F, 0).head(0.36F, 0.1F, 0.38F).lArm(-0.55F, -0.62F, -0.35F, 0.75F).rArm(0.05F, 0, 0.14F, 0.3F)
                    .lLeg(-0.2F, 0, -0.05F, 0.45F).rLeg(0.2F, 0, 0.06F, 0.35F).root(0, 0, -0.04F))
            .rest(9.5F, pose().torso(0.04F, -0.6F, -0.14F).head(0.12F, 0.34F, 0.3F).lArm(-2.25F, -0.98F, -0.42F, 1.2F).rArm(0.4F, 0.1F, 0.3F, 0.42F)
                    .lLeg(-0.24F, 0, -0.06F, 0.62F).rLeg(0.36F, 0, 0.06F, 0.52F).root(0, 0, -0.16F))
            .pass(15, pose().torso(0.58F, 0.44F, 0.15F).head(0.02F, -0.24F, 0.22F).lArm(-1.2F, 0.5F, 0.1F, 0.14F).rArm(0.62F, -0.1F, 0.4F, 0.42F)
                    .lLeg(-0.94F, 0, -0.04F, 0.94F).rLeg(0.64F, 0, 0.04F, 0.3F).root(0, 0, 0.46F))
            .pass(18, pose().torso(0.82F, 0.68F, 0.24F).head(0.26F, -0.42F, 0.4F).lArm(-0.42F, 1.1F, 0.3F, 0.34F).rArm(0.12F, -0.2F, 0.52F, 0.66F)
                    .lLeg(-1.02F, 0, -0.04F, 1.18F).rLeg(0.74F, 0, 0.04F, 0.44F).root(0, 0, 0.54F))
            .rest(20, pose().torso(0.68F, 0.54F, 0.2F).head(0.4F, -0.28F, 0.46F).lArm(-0.34F, 0.88F, 0.2F, 0.45F).rArm(0.05F, -0.15F, 0.38F, 0.56F)
                    .lLeg(-0.88F, 0, -0.04F, 1.08F).rLeg(0.62F, 0, 0.04F, 0.52F).root(0, 0, 0.46F))
            .rest(24, WEARY).clip(24, 2, 5, true, false).blows(new float[]{15}, 0.7F, 0.7F);

    /** ...its trembling over it, hardest as it hauls the shears up. */
    static void strain(float t, float[] v) {
        float much = t < 12 ? 2.4F : Math.max(0.6F, 2.4F - (t - 12) * 0.3F);
        tremble(t * 1.15F, much, v, L_ARM_PITCH);
        v[HEAD_ROLL] += 0.03F * much * (float) Math.sin(t * 2.2F + 1);
    }

    /**
     * Its parry in its second phase (the user: "una animacion bloqueando temblando y con los 2 brazos"): the shears and
     * its other forearm thrown up crossed before its face, knocked back onto its heels, held, trembling, then let drop.
     */
    static final FollowUpMotion.Clip BRACE = new FollowUpMotion.Maker().rest(0, WEARY)
            .pass(2, pose().torso(0.02F, 0.2F, 0).head(0.22F, -0.14F, 0.14F).lArm(-1.45F, 0.52F, -0.1F, 1.45F).rArm(-1.38F, -0.55F, 0.1F, 1.5F)
                    .lLeg(-0.5F, 0, -0.06F, 0.65F).rLeg(0.38F, 0, 0.08F, 0.3F).root(0, 0, -0.04F))
            .pass(4, pose().torso(-0.3F, 0.14F, 0.05F).head(0.36F, -0.1F, 0.2F).lArm(-1.8F, 0.62F, -0.14F, 1.72F).rArm(-1.74F, -0.64F, 0.14F, 1.78F)
                    .lLeg(-0.8F, 0, -0.06F, 1.02F).rLeg(0.68F, 0, 0.08F, 0.62F).root(0, 0, -0.1F))
            .rest(9, pose().torso(-0.14F, 0.16F, 0).head(0.38F, -0.12F, 0.26F).lArm(-1.64F, 0.58F, -0.12F, 1.62F).rArm(-1.58F, -0.6F, 0.12F, 1.68F)
                    .lLeg(-0.68F, 0, -0.06F, 0.9F).rLeg(0.58F, 0, 0.08F, 0.5F).root(0, 0, -0.06F))
            .rest(StrangerDuel.BRACE, WEARY).clip(StrangerDuel.BRACE, 2, 4, true, false).blows(new float[]{4}, 0.8F, 0.8F);

    /** ...trembling under it, hard at first. */
    static void shudder(float t, float[] v) {
        float much = t < 1.5F ? t * 1.6F : Math.max(0, 2.8F - (t - 1.5F) * 0.22F);
        tremble(t * 1.3F, much, v, L_ARM_PITCH);
        tremble(t * 1.3F + 2, much, v, R_ARM_PITCH);
    }

    /**
     * After its first line (the user: "no niegue con la cabeza y mientras dice que esta cansado se levante"): off the
     * boards on its hands, a knee under it, up, swaying, to stand worn out. Held there.
     */
    static final FollowUpMotion.Clip RISE_WEARY = new FollowUpMotion.Maker().rest(0, FALLEN)
            .pass(7, pose().torso(0.55F, 0.08F, 0.14F).head(0.46F, 0, 0.22F).lArm(0.2F, 0, -0.42F, 0.25F).rArm(-0.75F, -0.2F, 0.26F, 0.5F)
                    .lLeg(-1.55F, -0.16F, -0.14F, 1.15F).rLeg(-1.15F, 0.1F, 0.12F, 1.55F))
            .pass(15, pose().torso(0.72F, 0, 0.1F).head(0.52F, 0, 0.3F).lArm(-0.72F, 0.1F, -0.26F, 0.3F).rArm(-0.98F, -0.15F, 0.2F, 0.6F)
                    .lLeg(-1.38F, 0.03F, -0.06F, 1.52F).rLeg(0.3F, -0.03F, 0.06F, 1.68F))
            .pass(23, pose().torso(0.44F, 0, 0.03F).head(0.46F, 0, 0.44F).lArm(-0.44F, 0.02F, -0.1F, 0.16F).rArm(-0.44F, -0.02F, 0.1F, 0.2F)
                    .lLeg(-0.48F, 0.02F, -0.05F, 0.74F).rLeg(0.1F, 0, 0.05F, 0.46F))
            .rest(StrangerDuel.RISES_WEARY, WEARY).clip(StrangerDuel.RISES_WEARY, 0, 0, true, false);

    /**
     * Saying it is tired, {@code since} then: getting up off the boards ({@link #RISE_WEARY}), trembling, to stand worn
     * out, breathing as its own stance does ({@code now}: the client's ticks; {@code t}: its motion's). Into {@code v}.
     */
    static void risen(float t, float now, float since, float[] v) {
        RISE_WEARY.sample(Math.min(since, RISE_WEARY.length), v);
        if (since < 4) {
            float[] was = new float[CHANNELS];
            fallen(t, was);
            float k = FollowUpMotion.ease(since / 4);
            for (int c = 0; c < CHANNELS; c++) {
                v[c] = was[c] + (v[c] - was[c]) * k;
            }
        }
        float stood = FollowUpMotion.ease((since - RISE_WEARY.length + 6) / 12);
        if (stood > 0) {
            float[] worn = new float[CHANNELS];
            weary(now, 0, 0, worn);
            for (int c = 0; c < CHANNELS; c++) {
                v[c] += (worn[c] - v[c]) * stood;
            }
        }
        tremble(t, 1.3F * (1 - stood) * FollowUpMotion.ease(since / 6), v, L_ARM_PITCH);
    }

    /** OMORI stood after it, its knife down, its shoulders heaving. */
    private static final FollowUpMotion.Pose AFTER = pose().torso(0.1F, 0, 0).head(0.28F, 0, 0).rArm(-0.08F, 0, 0.13F, 0.18F)
            .lArm(0.04F, 0, -0.13F, 0.22F).lLeg(-0.08F, 0, -0.04F, 0.1F).rLeg(0.08F, 0, 0.04F, 0.1F);

    static void after(float t, float[] v) {
        System.arraycopy(AFTER.v, 0, v, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.5F);
        v[TORSO_PITCH] += 0.06F * breath;
        v[HEAD_PITCH] += 0.03F * (float) Math.sin(t * 0.5F - 0.7F);
        v[R_ARM_PITCH] -= 0.04F * breath;
        v[L_ARM_PITCH] -= 0.04F * breath;
    }

    /** ...and its own again, as BASIL's SOMETHING takes hold of STRANGER. */
    static final FollowUpMotion.Clip LOWERS = new FollowUpMotion.Maker().rest(0, AFTER).rest(StrangerDuel.WRAPS, pose())
            .clip(StrangerDuel.WRAPS, 0, 6, false, false);

    // ---------------------------------------------------------------- its JUICE spent in its second phase (2026-12-30)

    /** Ticks it takes to drop onto its hands and knees. */
    static final int DRAINS = 16;

    /** Down on its hands and knees: its thighs upright, its shins back, its chest low over its hands, its head hung. */
    static final FollowUpMotion.Pose ALL_FOURS = pose().torso(1.22F, 0, 0.02F).head(0.98F, 0, 0.1F)
            .lArm(-1.2F, 0.08F, -0.12F, 0.2F).rArm(-1.26F, -0.06F, 0.12F, 0.24F)
            .lLeg(-0.08F, 0.03F, -0.09F, 1.62F).rLeg(-0.02F, -0.03F, 0.09F, 1.6F);

    /** Its knees go and it drops on them (the user: "caera de rodillas"), then forward onto its hands, catching itself. */
    static final FollowUpMotion.Clip DRAIN = new FollowUpMotion.Maker().rest(0, WEARY)
            .pass(4, pose().torso(0.18F, 0, 0.04F).head(0.34F, 0, 0.3F).lArm(-0.15F, 0, -0.14F, 0.2F).rArm(-0.15F, 0, 0.14F, 0.2F)
                    .lLeg(-0.55F, 0, -0.06F, 1.1F).rLeg(-0.45F, 0, 0.06F, 1.0F))
            .pass(8, pose().torso(0.5F, 0, 0.03F).head(0.55F, 0, 0.2F).lArm(-0.72F, 0.05F, -0.2F, 0.35F).rArm(-0.78F, -0.05F, 0.2F, 0.35F)
                    .lLeg(-0.1F, 0.03F, -0.09F, 1.72F).rLeg(-0.06F, -0.03F, 0.09F, 1.72F))
            .pass(12, pose().torso(1.34F, 0, 0.02F).head(1.25F, 0, 0.1F).lArm(-1.25F, 0.08F, -0.14F, 0.55F).rArm(-1.3F, -0.08F, 0.14F, 0.6F)
                    .lLeg(-0.08F, 0.03F, -0.09F, 1.62F).rLeg(-0.02F, -0.03F, 0.09F, 1.6F))
            .rest(DRAINS, ALL_FOURS).clip(DRAINS, 0, 0, false, false).blows(new float[]{8, 12}, 0.6F, 0.8F);

    /** ...there, heaving, shaking all over, its arms hardly holding it. Into {@code v}. */
    static void drained(float t, float[] v) {
        if (t < DRAINS) {
            DRAIN.sample(t, v);
        } else {
            System.arraycopy(ALL_FOURS.v, 0, v, 0, CHANNELS);
        }
        float in = FollowUpMotion.ease((t - 8) / 8);
        float breath = (float) Math.sin(t * 0.34F), lag = (float) Math.sin(t * 0.34F - 0.7F);
        v[TORSO_PITCH] += 0.05F * in * breath;
        v[HEAD_PITCH] += 0.07F * in * lag;
        v[HEAD_ROLL] += 0.05F * in * (float) Math.sin(t * 2.3F);
        v[L_ELBOW] += 0.14F * in * (0.5F + 0.5F * breath);
        v[R_ELBOW] += 0.14F * in * (0.5F + 0.5F * lag);
        tremble(t * 1.25F, 2.0F * in, v, L_ARM_PITCH);
        tremble(t * 1.25F + 2, 1.4F * in, v, R_ARM_PITCH);
    }

    /** Pushing itself up off its hands onto its knees. */
    static final FollowUpMotion.Pose PUSHED_UP = pose().torso(0.62F, 0, 0.02F).head(0.6F, 0, 0.14F)
            .lArm(-0.9F, 0.06F, -0.16F, 0.3F).rArm(-1.1F, -0.1F, 0.14F, 0.9F)
            .lLeg(-0.1F, 0.04F, -0.09F, 1.68F).rLeg(-0.08F, -0.04F, 0.09F, 1.66F);

    /** Its remedy then: up onto its knees off its hands, the leaf to its mouth, chewed; eased (played slower). */
    static final FollowUpMotion.Clip REMEDY_DRAINED = eating(ALL_FOURS, PUSHED_UP, EATING, KNEEL_EASED);

    /** Up from its hands without it: back onto its knees, a foot under it, up, to stand worn out. */
    static final FollowUpMotion.Clip RISE_DRAINED = new FollowUpMotion.Maker().rest(0, ALL_FOURS)
            .pass(4, pose().torso(0.7F, 0, 0).head(0.5F, 0, 0.2F).lArm(-0.8F, 0, -0.15F, 0.35F).rArm(-0.85F, 0, 0.15F, 0.35F)
                    .lLeg(-0.2F, 0.03F, -0.08F, 1.7F).rLeg(-0.15F, -0.03F, 0.08F, 1.7F))
            .pass(8, pose().torso(0.5F, 0, 0.02F).head(0.3F, 0, 0.3F).lArm(-0.55F, 0, -0.2F, 0.4F).rArm(-0.95F, -0.1F, 0.15F, 0.65F)
                    .lLeg(-1.45F, 0.03F, -0.06F, 1.5F).rLeg(0.35F, -0.03F, 0.06F, 1.75F))
            .pass(12, pose().torso(0.34F, 0, 0.05F).head(0.3F, 0, 0.36F).lArm(-0.25F, 0, -0.1F, 0.18F).rArm(-0.35F, 0, 0.1F, 0.25F)
                    .lLeg(-0.62F, 0.02F, -0.05F, 0.8F).rLeg(0.24F, 0, 0.04F, 0.55F))
            .rest(StrangerDuel.RISES, WEARY).clip(StrangerDuel.RISES, 0, 4, false, false);

    // ---------------------------------------------------------------- its last stand (2026-12-30)

    /** Raised on its hands, its chest off the boards, its head up (its eyes turned on whom it speaks to: StrangerDuelClient). */
    private static final FollowUpMotion.Pose LOOKING = pose().torso(0.86F, 0, 0.02F).head(0.3F, 0, 0.14F)
            .lArm(-0.95F, 0.1F, -0.16F, 0.08F).rArm(-1.0F, -0.08F, 0.16F, 0.1F)
            .lLeg(-0.08F, 0.03F, -0.09F, 1.62F).rLeg(-0.02F, -0.03F, 0.09F, 1.6F);

    /**
     * From {@link #drained} up to {@link #LOOKING}, {@code t} ticks into it. Into {@code v}. Still from then on (the user,
     * 2026-12-31: "que stranger deje de temblar despues de decir \"i have you now\""): every part of it goes over to that
     * pose, its chest's turning too (what its trembling was left in), and nothing of it but its breath moves.
     */
    static void looking(float t, float[] v) {
        drained(DRAINS + 40 + t, v);
        float[] up = new float[CHANNELS];
        System.arraycopy(LOOKING.v, 0, up, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.2F);
        up[TORSO_PITCH] += 0.025F * breath;
        float k = FollowUpMotion.ease(t / 9F);
        for (int c = 0; c < CHANNELS; c++) {
            v[c] += (up[c] - v[c]) * k;
        }
    }

    /** On both knees, upright, its arms slack at its sides (what it looks at, its own eyes' way). */
    static final FollowUpMotion.Pose FELLED_DOWN = pose().torso(-0.05F, 0, 0).head(0, 0, 0)
            .lArm(0.08F, 0, -0.17F, 0.12F).rArm(0.1F, 0, 0.17F, 0.12F)
            .lLeg(0.0F, 0.02F, -0.07F, 1.6F).rLeg(0.03F, -0.02F, 0.07F, 1.57F);

    /** Under STRANGER's light, its knees go and it drops on them (the user: "lo hara caer de rodillas al suelo"). */
    static final FollowUpMotion.Clip FELLED = new FollowUpMotion.Maker().rest(0, pose())
            .pass(4, pose().torso(0.18F, 0, 0.03F).head(0.18F, 0, 0.08F).lArm(-0.1F, 0, -0.14F, 0.2F).rArm(-0.12F, 0, 0.14F, 0.2F)
                    .lLeg(-0.45F, 0, -0.04F, 0.9F).rLeg(-0.35F, 0, 0.04F, 0.8F))
            .pass(9, pose().torso(0.1F, 0, 0).head(0.22F, 0, 0).lArm(-0.05F, 0, -0.22F, 0.25F).rArm(-0.05F, 0, 0.22F, 0.25F)
                    .lLeg(0.0F, 0.02F, -0.07F, 1.66F).rLeg(0.03F, -0.02F, 0.07F, 1.64F))
            .pass(13, pose().torso(0.2F, 0, 0).head(0.14F, 0, 0).lArm(0.02F, 0, -0.2F, 0.2F).rArm(0.02F, 0, 0.2F, 0.2F)
                    .lLeg(0.0F, 0.02F, -0.07F, 1.58F).rLeg(0.03F, -0.02F, 0.07F, 1.55F))
            .rest(20, FELLED_DOWN).clip(20, 2, 0, false, false).blows(new float[]{9}, 0.6F, 0.6F);

    /** ...and up off them again. */
    static final FollowUpMotion.Clip GOT_UP = new FollowUpMotion.Maker().rest(0, FELLED_DOWN)
            .pass(6, pose().torso(0.4F, 0, 0).head(0.1F, 0, 0).lArm(-0.3F, 0, -0.15F, 0.3F).rArm(-0.45F, 0, 0.15F, 0.45F)
                    .lLeg(-1.4F, 0, -0.04F, 1.5F).rLeg(0.3F, 0, 0.04F, 1.6F))
            .rest(16, pose()).clip(16, 0, 4, false, false);

    /** ...and up off its knees after it, to stand worn out. */
    static final FollowUpMotion.Clip RISE_WORN = new FollowUpMotion.Maker().rest(0, KNEEL_EASED)
            .pass(5, pose().torso(0.5F, 0, 0).head(0.24F, 0, 0.2F).lArm(-0.55F, 0, -0.2F, 0.4F).rArm(-0.95F, -0.1F, 0.15F, 0.65F)
                    .lLeg(-1.45F, 0.03F, -0.06F, 1.5F).rLeg(0.35F, -0.03F, 0.06F, 1.75F))
            .pass(11, pose().torso(0.3F, 0, 0.05F).head(0.28F, 0, 0.36F).lArm(-0.25F, 0, -0.12F, 0.2F).rArm(-0.32F, 0, 0.12F, 0.28F)
                    .lLeg(-0.62F, 0.02F, -0.05F, 0.8F).rLeg(0.24F, 0, 0.04F, 0.55F))
            .rest(StrangerDuel.RISES, WEARY).clip(StrangerDuel.RISES, 0, 4, false, false);
}
