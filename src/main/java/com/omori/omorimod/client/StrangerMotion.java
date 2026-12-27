package com.omori.omorimod.client;

import com.omori.omorimod.stranger.StrangerDuel;

import java.util.List;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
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
        FollowUpMotion.Pose bite = at.copy();
        bite.v[HEAD_PITCH] += 0.12F;
        FollowUpMotion.Pose chew = at.copy();
        chew.v[HEAD_PITCH] -= 0.1F;
        FollowUpMotion.Pose relief = end.copy();
        relief.v[HEAD_PITCH] -= 0.3F;
        relief.v[TORSO_PITCH] -= 0.08F;
        return new FollowUpMotion.Maker().rest(0, from).rest(5, at).pass(7, bite).pass(8, chew).pass(9, bite).pass(10.5F, chew)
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

    private static void tremble(float t, float much, float[] v, int blade) {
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
}
