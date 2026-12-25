package com.omori.omorimod.client;

import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.FollowUpMotion.Maker;
import com.omori.omorimod.client.FollowUpMotion.Pose;

import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.ease;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * OMORI's motions out of the black door over it (fear/FearExit; client/FearExitClient poses the players by them): held
 * in its doorway, limp; falling, its arms up and out, its legs kicking; and breaking its fall: down into a deep crouch,
 * a knee and a hand on the ground, a moment there, and up. Only numbers in here.
 */
public final class FearExitMotion {

    /** Ticks: breaking its fall, from touching the ground to standing. */
    public static final float LAND = 30;

    private static final Pose HELD = held(), FALLING = falling();
    private static final Clip LANDING = landing();

    private FearExitMotion() {
    }

    private static Pose held() {
        return pose().torso(0.15F, 0, 0).head(0.35F, 0, 0).rArm(-0.3F, 0, 0.35F, 0.4F).lArm(-0.2F, 0, -0.45F, 0.3F)
                .rLeg(-0.5F, 0.08F, 0, 0.9F).lLeg(-0.15F, -0.08F, 0, 0.5F);
    }

    private static Pose falling() {
        return pose().torso(0.05F, 0, 0).head(0.3F, 0, 0).rArm(-2.5F, 0, 0.7F, 0.35F).lArm(-2.4F, 0, -0.8F, 0.4F)
                .rLeg(-0.75F, 0.1F, 0.05F, 1.2F).lLeg(-0.25F, -0.1F, -0.05F, 0.7F);
    }

    /** Held in the doorway, {@code t} ticks: hanging, swaying a little. */
    public static void held(float t, float[] v) {
        System.arraycopy(HELD.v, 0, v, 0, v.length);
        float sway = (float) Math.sin(t * 0.21);
        v[TORSO_ROLL] += 0.05F * sway;
        v[R_ARM_PITCH] += 0.07F * sway;
        v[L_ARM_PITCH] -= 0.07F * sway;
        v[R_LEG_PITCH] -= 0.06F * sway;
        v[L_LEG_PITCH] += 0.06F * sway;
    }

    /** Falling, {@code t} ticks: from hanging, its arms thrown up, its legs kicking. */
    public static void falling(float t, float[] v) {
        float k = ease(t / 4), kick = (float) Math.sin(t * 0.9), other = (float) Math.sin(t * 0.9 + 2.2);
        for (int i = 0; i < v.length; i++) {
            v[i] = HELD.v[i] + (FALLING.v[i] - HELD.v[i]) * k;
        }
        v[R_LEG_PITCH] += 0.25F * k * kick;
        v[L_LEG_PITCH] += 0.25F * k * other;
        v[R_KNEE] += 0.25F * k * Math.max(0, -kick);
        v[L_KNEE] += 0.25F * k * Math.max(0, -other);
        v[R_ARM_ROLL] += 0.2F * k * other;
        v[L_ARM_ROLL] += 0.2F * k * kick;
        v[HEAD_PITCH] += 0.06F * k * kick;
        v[TORSO_PITCH] += 0.05F * k * other;
    }

    /**
     * Breaking its fall: its feet first, down through its knees onto one of them and its right hand, its left arm out to
     * keep its balance; it sinks a little more, gets its breath, and pushes up.
     */
    private static Clip landing() {
        Pose touch = pose().ground(1).torso(0.25F, 0, 0).head(0.1F, 0, 0).rArm(-1.2F, 0, 0.6F, 0.4F).lArm(-1.1F, 0, -0.7F, 0.4F)
                .rLeg(-0.6F, 0.08F, 0, 1.0F).lLeg(-0.5F, -0.08F, 0, 0.9F);
        Pose down = pose().ground(1).torso(0.85F, 0.12F, 0).head(-0.2F, 0, 0).rArm(-0.95F, 0, 0.05F, 0.1F).lArm(-0.25F, 0, -1.15F, 0.25F)
                .rLeg(-1.65F, 0.12F, 0, 2.3F).lLeg(0.15F, -0.08F, 0, 1.75F).root(0, -0.36F, -0.12F);
        Pose sunk = down.copy().torso(0.98F, 0.1F, 0).head(0.15F, 0, 0).lArm(-0.15F, 0, -0.85F, 0.35F).root(0, -0.4F, -0.12F);
        Pose breath = down.copy().torso(0.72F, 0.08F, 0).head(-0.3F, 0, 0).lArm(-0.3F, 0, -0.45F, 0.5F).root(0, -0.34F, -0.12F);
        Pose rising = pose().ground(1).torso(0.35F, 0, 0).head(0, 0, 0).rArm(-0.2F, 0, 0.12F, 0.3F).lArm(-0.2F, 0, -0.12F, 0.3F)
                .rLeg(-0.75F, 0.05F, 0, 1.25F).lLeg(-0.5F, -0.05F, 0, 0.95F).root(0, 0, -0.04F);
        return new Maker().rest(0, FALLING).pass(1.5F, touch).pass(5, down).rest(9, sunk).rest(17, breath).pass(23, rising).rest(LAND, pose())
                .clip(LAND, 0, 4, false, false);
    }

    /** Breaking its fall, {@code t} ticks from touching the ground; how much of the pose shows. */
    public static float landing(float t, float[] v) {
        LANDING.sample(Math.min(t, LAND), v);
        return 1 - ease((t - (LAND - 5)) / 5);
    }

    /** How far its eyes come down as it breaks its fall (0 to 1 of the deepest). */
    public static float dip(float t) {
        return t < 5 ? ease(t / 5) : t < 14 ? 1 : 1 - ease((t - 14) / (LAND - 14));
    }
}
