package com.omori.omorimod.client;

import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.FollowUpMotion.Maker;
import com.omori.omorimod.client.FollowUpMotion.Pose;

import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.LYING;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;
import static com.omori.omorimod.client.FollowUpMotion.asLying;
import static com.omori.omorimod.client.FollowUpMotion.cutting;
import static com.omori.omorimod.client.FollowUpMotion.ease;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * The motions of a SAD OMORI's MEMENTO MORI (followup/MementoMori; client/MementoClient poses the players' models by
 * them, as client/FollowUpMotion says how): each a clip of key poses of the whole body, or a way of sitting gone on with.
 * Nothing of Minecraft's is in here: only numbers (tools/FollowUpPreview draws these too).
 * <ul>
 * <li>Sat down with its words ({@link #sitDown}, {@link #huddle}): the user's picture of it: on the floor, its knees
 * drawn up before its chest, its arms round its shins, its back bent over them and its head low over its knees (its face
 * to be seen still: the shadow that comes over it is); breathing,
 * and curled the tighter the more of its words are typed.</li>
 * <li>Up again ({@link #rise}), slowly: its head first, a hand to the floor, its legs under it; stood, its head still
 * low.</li>
 * <li>What it ends in ({@link #execute}): one cut down across whom its knife just hit (which puts it on the floor); onto
 * it, astride it on its knees, its knife turned over in its fist, point down, both hands on it; up over its head and down
 * into it, quickly, so many times; then up once more, all the way, held there a moment, shaking, and down with all of
 * it: stopped dead as it lands; bent over it, breathing; and off it, up.</li>
 * <li>The player it is done to ({@link #pinned}, {@link #stabbed}): cut down onto its back; lying there, thrown by each
 * stab (its chest and its head up off the floor, its arms and legs starting), by the last one most; limp; and, slowly,
 * up.</li>
 * </ul>
 */
public final class MementoMotion {

    private MementoMotion() {
    }

    // ---------------------------------------------------------------- sat down with its words

    /**
     * Sat on the floor, its knees drawn up, its arms round its shins, its back bent over them, its head low over its knees:
     * {@code tight} (0 to 1) the tighter curled.
     */
    private static Pose huddled(float tight) {
        return LOOSE.towards(TIGHT, Math.max(0, Math.min(1, tight)));
    }

    /** As it sits, none of its words typed and all of them (worked out once: {@link #huddledAt}); anything between, between them. */
    private static final Pose LOOSE = huddledAt(0, -1.5F), TIGHT = huddledAt(1, LOOSE.v[FollowUpMotion.R_ARM_SPIN]);

    private static Pose huddledAt(float tight, float near) {
        // (Its hips on the floor; its thighs up before its chest, its shins down to the floor before them (as steep whatever
        // its thighs do: its feet stay where they are); its hands before its shins just under its knees, one over the
        // other, its elbows bent: its arms round them. Its knife hangs from its fist out before its feet, to its left, its
        // point just over the floor.)
        Pose p = pose().ground(0).root(0, HIPS_DOWN - 0.013F * tight, HIPS_BACK)
                .torso(0.3F + 0.08F * tight, 0, 0).head(0.5F + 0.12F * tight, 0, 0)
                .rArm(-0.6F, -0.5F, 0.1F, 0.9F).lArm(-0.6F, 0.5F, -0.1F, 0.9F)
                .rLeg(-2.5F - 0.06F * tight, 0.05F, 0, 2.0F + 0.06F * tight).lLeg(-2.5F - 0.06F * tight, -0.05F, 0, 2.0F + 0.06F * tight);
        pointAlong(p, new org.joml.Vector3f(0.55F, 0.52F, -0.65F), 0.6F, 6.5F - 0.2F * tight, -8.0F + 0.3F * tight, near);
        reach(p.v, true, -0.6F, 7.55F - 0.2F * tight, -8.55F + 0.3F * tight);
        return p;
    }

    /**
     * That pose's knife arm turned about itself, and its knife in its fist, until its knife's point is out along
     * {@code way} from its fist (the model's own space) as nearly as can be, its hand kept at that point all the while (its
     * arm's turn moves its hand, its elbow bent: {@link #reach} again for each turn tried); of the turns as good, the
     * nearest to {@code near}.
     */
    static void pointAlong(Pose p, org.joml.Vector3f way, float x, float y, float z, float near) {
        org.joml.Vector3f to = new org.joml.Vector3f(way).normalize(), at = new org.joml.Vector3f(x, y, z);
        float[] best = null;
        float most = -9;
        // (No further round than an arm turns from how it is held: a little over half a turn either way.)
        for (int i = -22; i <= 22; i++) {
            float spin = near + i * (float) Math.PI / 36;
            float[] v = p.v.clone();
            v[FollowUpMotion.R_ARM_SPIN] = spin;
            reach(v, false, x, y, z);
            float off = FollowUpMotion.hand(v).distance(at);
            org.joml.Quaternionf fore = FollowUpMotion.armWay(v, spin).rotateX(-v[R_ELBOW]);
            for (int j = 0; j <= 42; j++) {
                // (Its knife in its fist: from across its arm round to out of the bottom of its fist, and a little back towards its elbow.)
                float wrist = j * (float) Math.PI / 36;
                org.joml.Vector3f blade = fore.transform(new org.joml.Vector3f(0, (float) Math.sin(wrist), -(float) Math.cos(wrist)));
                // (Its hand where it is to be matters more than its knife's way; and its arm no further round than it has to be.)
                float good = blade.dot(to) - 0.5F * off - 0.02F * Math.abs(spin - near);
                if (good > most) {
                    most = good;
                    best = v.clone();
                    best[FollowUpMotion.R_WRIST] = wrist;
                }
            }
        }
        System.arraycopy(best, 0, p.v, 0, best.length);
    }

    /**
     * How far its hips are let down to sit on the floor (blocks): until the heels of its feet and the backs of its thighs
     * are on it (a leg's twelve pixels, less what its legs, four pixels thick, drawn up as {@link #huddled} has them, come
     * to under its hips: about a pixel and a half).
     */
    static final float HIPS_DOWN = -0.661F;
    /** ...and back of where it stood (blocks): its feet stay about where they were, as one sits down. */
    static final float HIPS_BACK = -0.25F;

    /**
     * That pose's arm (its knife arm, or its left) moved, from about how it is, until its hand is at that point (pixels, the
     * model's own space: x to its left, y down from its neck, z back): a step at a time, each of its turns and its elbow in
     * turn, no further than an arm goes (as client/SadMotion puts a hand somewhere).
     */
    static void reach(float[] v, boolean left, float x, float y, float z) {
        org.joml.Vector3f to = new org.joml.Vector3f(x, y, z);
        int[] moves = left ? new int[]{L_ARM_PITCH, FollowUpMotion.L_ARM_YAW, L_ELBOW, L_ARM_ROLL} : new int[]{R_ARM_PITCH, FollowUpMotion.R_ARM_YAW, R_ELBOW, R_ARM_ROLL};
        float[] least = left ? new float[]{-3.3F, -0.6F, 0.02F, -0.9F} : new float[]{-3.3F, -1.75F, 0.02F, -0.5F};
        float[] most = left ? new float[]{0.9F, 1.75F, 2.5F, 0.5F} : new float[]{0.9F, 0.6F, 2.5F, 0.9F};
        float off = (left ? AngryMotion.leftHand(v) : FollowUpMotion.hand(v)).distance(to);
        for (float step = 0.4F; step > 0.004F; step *= 0.6F) {
            for (int round = 0; round < 8; round++) {
                boolean better = false;
                for (int m = 0; m < moves.length; m++) {
                    for (int way = -1; way <= 1; way += 2) {
                        float was = v[moves[m]];
                        v[moves[m]] = Math.max(least[m], Math.min(most[m], was + way * step));
                        float now = (left ? AngryMotion.leftHand(v) : FollowUpMotion.hand(v)).distance(to);
                        if (now < off - 1e-4F) {
                            off = now;
                            better = true;
                        } else {
                            v[moves[m]] = was;
                        }
                    }
                }
                if (!better) {
                    break;
                }
            }
        }
    }

    /** How long it takes to sit down (ticks). */
    public static final float SIT_TICKS = 13;
    private static final Clip SIT = sitDown(SIT_TICKS);

    /** Down onto the floor from how it stood: its knees giving, its hips back and down, sat, its knees drawn up and its arms round them, its head down last. */
    public static Clip sitDown(float length) {
        Pose giving = pose().torso(0.3F, 0, 0).head(0.3F, 0, 0).rArm(-0.2F, 0, 0.1F, 0.3F).lArm(-0.2F, 0, -0.1F, 0.3F)
                .rLeg(-0.7F, 0.05F, 0, 1.3F).lLeg(-0.7F, -0.05F, 0, 1.3F).root(0, 0, -0.06F);
        Pose low = pose().ground(0.5F).torso(0.5F, 0, 0).head(0.5F, 0, 0).rArm(-0.5F, -0.1F, 0.1F, 0.6F).lArm(-0.5F, 0.1F, -0.1F, 0.6F)
                .rLeg(-1.5F, 0.06F, 0, 2.25F).lLeg(-1.5F, -0.06F, 0, 2.25F).root(0, -0.34F, -0.16F);
        Pose sat = huddled(0).copy().head(0.5F, 0, 0).rArm(-0.5F, -0.15F, 0.1F, 0.6F).lArm(-0.5F, 0.15F, -0.1F, 0.6F);
        return new Maker().rest(0, pose()).pass(length * 0.3F, giving).pass(length * 0.58F, low).pass(length * 0.8F, sat).rest(length, huddled(0))
                .clip(length, 1.5F, 0, false, false);
    }

    /**
     * Sat down with its words, {@code t} ticks in ({@code tight}: how much of its words are typed, 0 to 1): down onto the
     * floor, then as it sits: breathing slowly, rocking a little, curled the tighter.
     */
    public static void huddle(float t, float tight, float[] v) {
        if (t < SIT_TICKS) {
            SIT.sample(t, v);
            return;
        }
        System.arraycopy(huddled(tight).v, 0, v, 0, v.length);
        float breath = (float) Math.sin(t * 0.085), rock = (float) Math.sin(t * 0.052 + 1.1);
        v[TORSO_PITCH] += 0.022F * breath + 0.02F * rock * (0.4F + tight);
        v[HEAD_PITCH] += 0.012F * breath + 0.02F * rock * (0.4F + tight);
        v[R_ARM_PITCH] -= 0.012F * breath;
        v[L_ARM_PITCH] -= 0.012F * breath;
        v[ROOT_Y] += 0.004F * breath;
    }

    /**
     * Up again ({@code length} ticks), from how it sat ({@code tight} 1): its head up off its knees first, slowly; a hand
     * to the floor; its legs under it; and up, its chest last, its head low still. {@code bowed}: all its words typed, it
     * ends as it then stands and goes about ({@link #trudge}: bowed, its head hung, its arms let fall), which goes on from
     * there; else stood as anyone, and out to how the game has it.
     */
    public static Clip rise(float length, boolean bowed) {
        Pose looks = huddled(1).copy().head(0.25F, 0, 0).torso(0.5F, 0, 0);
        Pose hand = pose().ground(0).root(0, HIPS_DOWN + 0.06F, HIPS_BACK + 0.04F).torso(0.5F, 0.12F, 0.05F).head(0.3F, 0, 0)
                .rArm(-0.7F, -0.3F, 0.1F, 0.9F).lArm(-0.2F, 0, -0.5F, 0.12F)
                .rLeg(-2.3F, 0.08F, 0, 1.85F).lLeg(-2.3F, -0.1F, 0, 1.9F).wrist(1.3F);
        Pose squat = pose().torso(0.8F, 0.05F, 0).head(0.35F, 0, 0).rArm(-0.5F, 0.1F, 0.15F, 0.6F).lArm(-0.55F, -0.1F, -0.2F, 0.5F)
                .rLeg(-1.2F, 0.15F, 0, 2.1F).lLeg(-1.3F, -0.15F, 0, 2.2F).root(0, 0, 0.06F);
        Pose half = pose().torso(0.5F, 0, 0).head(0.5F, 0, 0).rArm(-0.12F, 0.05F, 0.1F, 0.25F).lArm(-0.12F, -0.05F, -0.1F, 0.25F)
                .rLeg(-0.55F, 0.1F, 0, 1.0F).lLeg(-0.6F, -0.1F, 0, 1.1F);
        Pose stood = bowed ? slumped() : pose().torso(0.1F, 0, 0).head(0.42F, 0, 0).rArm(0.04F, 0, 0.06F, 0.1F).lArm(0.04F, 0, -0.06F, 0.1F);
        return new Maker().rest(0, huddled(1)).rest(length * 0.26F, looks).pass(length * 0.42F, hand)
                // (Onto its feet: the same squat said sat, its hips on the floor, then said stood: nothing seen of the change.)
                .rest(length * 0.58F, sitting(squat)).rest(length * 0.58F + 0.02F, squat).pass(length * 0.78F, half).rest(length, stood)
                .clip(length, 0, bowed ? 0 : 5, false, false);
    }

    // ---------------------------------------------------------------- up, what it ends in ahead of it

    /**
     * How far its chest is sunk forward, up with all its words typed, and how far its head hangs (radians); how far its
     * knife is let turn in its fist, its point down (of a quarter turn: out along its arm).
     */
    private static final float LEANS = 0.3F, HEAD_HANGS = 0.68F, KNIFE_HANGS = 0.7F;

    /**
     * Stood, all its words typed, the hit that sets off what it ends in ahead of it (the user's: "al completar el
     * minijuego cuando omori tiene el golpe que activa la habilidad preparado su animacion de caminar sera depresiva con la
     * cabeza caida y los brazos dejados caer arrastrando los pies"): bowed, its chest sunk forward over its hips, its head
     * hung, its arms let fall from its shoulders (straight down, as they hang: before its chest by as much as it leans),
     * its knife loose in its fist, its point down; its knees a little given.
     */
    private static Pose slumped() {
        return pose().torso(LEANS, 0, 0).head(HEAD_HANGS, 0, 0).rArm(-LEANS + 0.02F, 0, 0.05F, 0.1F).lArm(-LEANS + 0.02F, 0, -0.05F, 0.1F)
                .rLeg(-0.05F, 0.02F, 0, 0.12F).lLeg(-0.05F, -0.02F, 0, 0.12F).wrist(KNIFE_HANGS);
    }

    /** A stride's cycle of its going about: eight moments, one apart (its right foot put down, its weight on it, its left dragged up to it, and past it; then the other way round). */
    public static final float STRIDE = 8;
    private static final Pose STOOD = slumped();
    private static final Clip TRUDGE;

    static {
        // (As one walks who has nothing left: short steps, its feet never off the floor, the one behind left there and
        // then dragged up along it; its weight let down onto each foot, its knee giving under it, all of it sinking, its
        // head a moment after; its arms dead weight, hardly swinging, and late; its chest over the foot it stands on.)
        // Its right foot put down before it, flat, hardly ahead; its left behind it, on the floor still.
        Pose contact = slumped().torso(LEANS, 0.05F, 0).head(HEAD_HANGS - 0.03F, -0.03F, 0)
                .rArm(-LEANS + 0.08F, 0, 0.05F, 0.08F).lArm(-LEANS - 0.04F, 0, -0.05F, 0.14F)
                .rLeg(-0.3F, 0.02F, 0, 0.06F).lLeg(0.32F, -0.02F, 0, 0.08F);
        // Its weight let down onto it: its knee giving, all of it sinking; its left foot left where it was.
        Pose down = slumped().torso(LEANS + 0.07F, 0.03F, 0.035F).head(HEAD_HANGS + 0.03F, -0.02F, 0.02F)
                .rArm(-LEANS + 0.1F, 0, 0.06F, 0.08F).lArm(-LEANS - 0.06F, 0, -0.04F, 0.16F)
                .rLeg(-0.36F, 0.02F, 0, 0.7F).lLeg(0.4F, -0.02F, 0, 0.05F).root(-0.012F, -0.012F, 0);
        // Over it: its left foot dragged up to it along the floor, its knee no more bent than keeps it on it; its head at its lowest.
        Pose passing = slumped().torso(LEANS + 0.03F, 0, 0.045F).head(HEAD_HANGS + 0.09F, 0, 0.03F)
                .rArm(-LEANS + 0.07F, 0, 0.06F, 0.1F).lArm(-LEANS - 0.03F, 0, -0.04F, 0.14F)
                .rLeg(-0.12F, 0.02F, 0, 0.3F).lLeg(0.1F, -0.02F, 0, 0.32F).root(-0.016F, 0, 0);
        // ...and on past it, low, to be put down before it.
        Pose reach = slumped().torso(LEANS - 0.02F, -0.03F, 0.02F).head(HEAD_HANGS + 0.03F, 0.02F, 0.01F)
                .rArm(-LEANS + 0.02F, 0, 0.05F, 0.11F).lArm(-LEANS + 0.02F, 0, -0.05F, 0.11F)
                .rLeg(0.2F, 0.02F, 0, 0.06F).lLeg(-0.24F, -0.02F, 0, 0.22F).root(-0.006F, 0, 0);
        Pose[] half = {contact, down, passing, reach}, all = new Pose[8];
        for (int i = 0; i < 4; i++) {
            all[i] = half[i];
            all[4 + i] = HappyMotion.mirrored(half[i]);
        }
        // (Round and round: never at rest, the same at its end as at its beginning.)
        Maker maker = new Maker();
        for (int i = -3; i <= 11; i++) {
            maker.pass(i * STRIDE / 8, all[Math.floorMod(i, 8)]);
        }
        TRUDGE = maker.clip(STRIDE, 0, 0, false, false);
    }

    /**
     * Stood and going about, all its words typed: {@code phase} of a stride's cycle in (round and round, by how far it has
     * gone), {@code moving} of it showing through how it stands (0: stood still; 1: walking), its steps {@code steps} as
     * long (1: as it walks), {@code t} ticks since it got up (its breath; stood still, its weight from one foot to the
     * other): into {@code v}.
     */
    public static void trudge(float phase, float moving, float steps, float t, float[] v) {
        float at = ((phase % STRIDE) + STRIDE) % STRIDE, k = ease(moving);
        float[] walk = new float[FollowUpMotion.CHANNELS];
        TRUDGE.sample(at, walk);
        for (int c = 0; c < v.length; c++) {
            float far = c == R_LEG_PITCH || c == L_LEG_PITCH ? steps : 1;
            v[c] = STOOD.v[c] + (walk[c] - STOOD.v[c]) * k * far;
        }
        // Its breath, slow, its head after its chest; every so often a deeper one, let out: all of it lower for it.
        float breath = (float) Math.sin(t * 0.075), after = (float) Math.sin(t * 0.075 - 0.7);
        float sigh = (float) Math.pow(Math.max(0, Math.sin(t * 0.0375 - 1.2)), 6);
        v[TORSO_PITCH] += 0.014F * breath + 0.04F * sigh;
        v[HEAD_PITCH] += 0.012F * after + 0.05F * sigh;
        // (Its arms hang as they do, whatever its chest does under them.)
        v[R_ARM_PITCH] -= 0.014F * breath + 0.04F * sigh;
        v[L_ARM_PITCH] -= 0.014F * breath + 0.04F * sigh;
        float sway = (float) Math.sin(t * 0.031) * (1 - k);
        v[TORSO_ROLL] += 0.018F * sway;
        v[HEAD_ROLL] += 0.03F * sway;
        v[FollowUpMotion.ROOT_X] += 0.006F * sway;
        v[R_ARM_ROLL] -= 0.012F * sway;
        v[L_ARM_ROLL] -= 0.012F * sway;
    }

    /**
     * Its hand's swing as it hits, on its arm as its going about has it ({@code attack}: how far into it, 0 to 1, as the
     * game says; {@code look}: how far down it looks, radians; {@code left}: its left hand's): the game's own swing (its
     * arm up before it and down, its chest turned with it), which is what sets off what it ends in.
     */
    public static void swing(float[] v, float attack, float look, boolean left) {
        if (attack <= 0) {
            return;
        }
        float turn = (float) Math.sin(Math.sqrt(attack) * Math.PI * 2) * 0.2F * (left ? -1 : 1);
        float f = 1 - attack;
        f *= f;
        f *= f;
        float down = (float) Math.sin((1 - f) * Math.PI), across = (float) Math.sin(attack * Math.PI);
        int arm = left ? L_ARM_PITCH : R_ARM_PITCH;
        v[TORSO_YAW] += turn;
        v[arm] -= down * 1.2F + across * -(look - 0.7F) * 0.75F;
        v[arm + 1] += turn;
        v[arm + 2] += across * (left ? 0.4F : -0.4F);
        v[left ? L_ELBOW : R_ELBOW] += 0.2F * down;
    }

    /** A squat on its feet said as one sat: its hips where they are, nothing let down for its legs (what a clip goes to from sat with no start). */
    private static Pose sitting(Pose squat) {
        Pose p = squat.copy();
        p.v[ROOT_Y] = squat.v[ROOT_Y] - FollowUpMotion.drop(squat.v);
        p.v[FollowUpMotion.GROUND] = 0;
        return p;
    }

    // ---------------------------------------------------------------- what it ends in

    /** A point said as the model stands upright (pixels: y down from its neck), where it is with its chest leaning and turned as that pose has it. */
    private static org.joml.Vector3f withChest(float[] v, float x, float y, float z) {
        org.joml.Quaternionf torso = new org.joml.Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
        return torso.transform(new org.joml.Vector3f(x, y - 12, z)).add(0, 12, 0);
    }

    /** How far before its hips whom it is on is stabbed (pixels), and how far its knife leans forward as it goes in (of how far down it goes). */
    public static final float STAB_AHEAD = 13;
    private static final float STAB_LEANS = 0.44F;
    /** How long its knife is from where it is held to its point (pixels). */
    private static final float KNIFE_LONG = 11.6F;
    /** How its knife arm is turned about itself in its stabs, about (found for the first of them worked out; the others': the nearest to it). */
    private static float stabSpin = Float.NaN;

    /** That pose's knife put so (its fist there, its point along that way), its other hand on it too. */
    private static Pose gripped(Pose p, org.joml.Vector3f fist, org.joml.Vector3f way) {
        pointAlong(p, way, fist.x, fist.y, fist.z, Float.isNaN(stabSpin) ? 0 : stabSpin);
        if (Float.isNaN(stabSpin)) {
            stabSpin = p.v[FollowUpMotion.R_ARM_SPIN];
        }
        AngryMotion.bothHands(p.v);
        return p;
    }

    /**
     * Astride whom it is done to, on its knees, its knife up before its brow in both fists, out of the bottom of them, its
     * point down at that one's chest: {@code back} the further up and back (all of it leaning back, risen off its heels).
     */
    private static Pose raised(float back, float side) {
        Pose p = pose().torso(-0.05F - 0.42F * back, 0.07F * side, 0.05F * side).head(0.45F - 0.3F * back, 0, 0)
                .rArm(-2.2F, -0.4F, 0.1F, 0.4F).lArm(-2.2F, 0.4F, -0.1F, 0.4F)
                .rLeg(-0.28F + 0.16F * back, 0.38F, 0.2F, 1.9F - 0.45F * back).lLeg(-0.28F + 0.16F * back, -0.38F, -0.2F, 1.9F - 0.45F * back);
        org.joml.Vector3f fist = withChest(p.v, -1.5F, -4.0F - 0.6F * back, -6.5F);
        float floor = 24 - FollowUpMotion.drop(p.v) * 16;
        return gripped(p, fist, new org.joml.Vector3f(0, floor - 2.5F, -STAB_AHEAD).sub(fist));
    }

    /**
     * ...and down into it: bent over it, both arms driven down before it, its knife's point in that one's chest, before
     * its knees: {@code deep} the further (all the way: in to its fists, its arms straight down).
     */
    private static Pose driven(float deep, float side) {
        Pose p = pose().torso(0.5F + 0.3F * deep, -0.05F * side, -0.04F * side).head(0.85F + 0.1F * deep, 0, 0)
                .rArm(-1.2F, -0.4F, 0.06F, 0.8F).lArm(-1.2F, 0.4F, -0.06F, 0.8F)
                .rLeg(-0.4F - 0.2F * deep, 0.38F, 0.2F, 2.0F + 0.12F * deep).lLeg(-0.4F - 0.2F * deep, -0.38F, -0.2F, 2.0F + 0.12F * deep);
        float floor = 24 - FollowUpMotion.drop(p.v) * 16;
        org.joml.Vector3f way = new org.joml.Vector3f(0, 1, -STAB_LEANS).normalize();
        // (Its point: in that one, a little over the floor; all the way: through it and into the floor, as much of its knife as that is.)
        org.joml.Vector3f point = new org.joml.Vector3f(-0.4F, floor - 2.5F + 6.5F * deep, -STAB_AHEAD);
        return gripped(p, new org.joml.Vector3f(point).sub(new org.joml.Vector3f(way).mul(KNIFE_LONG)), way);
    }

    /**
     * What it ends in ({@code length} ticks): the cut that puts whom its knife hit down (landing on tick {@code cut}); onto
     * it; {@code quick} stabs with both hands (the first on {@code first}, {@code every} ticks apart); and its last one, on
     * {@code last}: up all the way before it, held, and down with all of it; bent over it; off it and up.
     */
    public static Clip execute(float cut, float first, float every, int quick, float last, float length) {
        // The cut: from up on its side down across, its weight going into it.
        Pose drawn = cutting(FollowUpMotion.HIGH_SIDE, 0.8F, -0.12F, 0).spin(0.7F).wrist(FollowUpMotion.WRIST_DRAWN);
        Pose through = cutting(FollowUpMotion.THROUGH_LOW, -0.25F, 0.34F, 0.5F).spin(0.75F).wrist(FollowUpMotion.WRIST_CUT);
        Pose after = cutting(FollowUpMotion.LOW_ACROSS, -0.9F, 0.5F, 0.62F).spin(0.8F).wrist(FollowUpMotion.WRIST_AFTER);
        // Onto it: a stride, off its feet, its knife turned over in its fist as its other hand comes to it.
        Pose leaping = pose().ground(0.3F).torso(0.3F, -0.2F, 0).head(0.3F, 0, 0).rArm(-1.5F, -0.3F, 0.1F, 0.9F).lArm(-1.3F, 0.3F, -0.1F, 0.9F)
                .rLeg(-1.1F, 0.25F, 0.1F, 1.5F).lLeg(-0.2F, -0.25F, -0.1F, 1.2F).root(0, 0.18F, 0).wrist(2.4F);
        // (Drawn back as it steps in; wound up all the way and held a moment; then through at full speed.)
        Pose wound = cutting(FollowUpMotion.HIGH_SIDE, 0.98F, -0.17F, 0).spin(0.7F).wrist(FollowUpMotion.WRIST_DRAWN);
        Maker maker = new Maker().rest(0, drawn).rest(cut - 2.6F, wound).pass(cut, through).pass(cut + 2.6F, after).pass(cut + 6.5F, leaping).rest(first - 3.4F, raised(0.15F, 1));
        float[] blows = new float[quick + 2];
        blows[0] = cut;
        for (int i = 0; i < quick; i++) {
            float at = first + i * every, side = i % 2 == 0 ? 1 : -1;
            blows[1 + i] = at;
            maker.pass(at - 1.5F, raised(0.1F, side)).pass(at, driven(0.25F, side)).pass(at + 0.9F, driven(0.1F, -side));
        }
        float lastQuick = first + (quick - 1) * every;
        blows[quick + 1] = last;
        // Its last: up slowly, all the way, off its heels; held there; then down with all of it.
        maker.pass(lastQuick + 5, raised(0.55F, 0)).rest(last - 6.5F, raised(1, 0)).rest(last - 2.2F, raised(1.08F, 0))
                .pass(last, driven(1, 0)).rest(last + 3, driven(0.92F, 0))
                // Bent over it, breathing; then off it: a foot under it, and up.
                .rest(last + 11, driven(0.7F, 0).head(0.95F, 0, 0))
                .pass(length - 8, pose().torso(0.55F, 0.1F, 0).head(0.5F, 0, 0).rArm(-0.5F, 0.05F, 0.12F, 0.5F).lArm(-0.45F, -0.05F, -0.12F, 0.5F)
                        .rLeg(-0.9F, 0.2F, 0.05F, 1.7F).lLeg(-0.35F, -0.2F, -0.05F, 1.2F).wrist(2.2F))
                .rest(length, pose().torso(0.12F, 0, 0).head(0.4F, 0, 0).rArm(0.04F, 0, 0.06F, 0.1F).lArm(0.04F, 0, -0.06F, 0.1F));
        return maker.clip(length, 1.5F, 4, false, false).blows(blows, 0.55F, 5);
    }

    /** How much of the way onto whom it is done to it is, {@code t} ticks in: none until its cut has landed; all of it before its first stab; off it again after its last. */
    public static float onIt(float t, float cut, float first, float last, float length) {
        return ease((t - cut - 2.4F) / (first - 3.4F - cut - 2.4F)) * (1 - ease((t - (length - 13)) / 9));
    }

    /** Shaking as it holds its knife up before its last stab (from {@code from} to {@code to}, ticks): the more the longer. */
    public static void quiver(float[] v, float t, float from, float to) {
        if (t < from || t > to) {
            return;
        }
        float k = (t - from) / (to - from), a = (float) Math.sin(t * 6.3), b = (float) Math.sin(t * 8.1 + 0.9);
        v[R_ARM_ROLL] += 0.05F * k * a;
        v[L_ARM_ROLL] += 0.05F * k * a;
        v[R_ARM_PITCH] += 0.03F * k * b;
        v[L_ARM_PITCH] += 0.03F * k * b;
        v[TORSO_ROLL] += 0.025F * k * b;
        v[HEAD_ROLL] += 0.03F * k * a;
    }

    // ---------------------------------------------------------------- the player it is done to

    /**
     * Done to it (a player; {@code length} ticks): cut down (on tick {@code cut}): knocked off its feet onto its back,
     * {@code lands} ticks on; lying there until its last stab ({@code last}) and a while after, limp; then up on its
     * elbows, sat, its legs under it, and up. (Each stab's start: {@link #stabbed}.)
     */
    public static Clip pinned(float cut, float lands, float last, float length) {
        float flat = -(float) Math.PI / 2;
        Pose wary = pose().torso(-0.08F, 0.1F, 0).head(0.1F, 0, 0).rArm(-0.5F, -0.4F, 0, 1.3F).lArm(-0.8F, 0.4F, 0, 1.5F)
                .rLeg(0.2F, 0.1F, 0, 0.3F).lLeg(-0.15F, -0.1F, 0, 0.35F).root(0, 0, -0.04F);
        Pose struck = pose().ground(0.6F).turned(0, -0.4F).torso(-0.5F, 0.15F, 0).head(0.4F, 0, 0).rArm(-1.6F, 0.3F, 0.3F, 0.5F).lArm(-1.7F, -0.3F, -0.3F, 0.5F)
                .rLeg(-0.5F, 0.1F, 0, 0.8F).lLeg(-0.3F, -0.1F, 0, 0.5F).root(0, 0.06F, 0);
        Pose falling = pose().ground(0).turned(0, -1.1F).torso(-0.2F, 0.05F, 0).head(0.5F, 0, 0).rArm(-2.3F, 0.4F, 0.4F, 0.3F).lArm(-2.2F, -0.4F, -0.4F, 0.4F)
                .rLeg(-0.9F, 0.15F, 0, 0.6F).lLeg(-0.7F, -0.15F, 0, 0.9F).root(0, 0.12F, 0);
        Pose landed = pose().ground(0).turned(0, flat).torso(0.14F, 0, 0).head(-0.25F, 0, 0).rArm(-0.5F, 0, 1.2F, 0.5F).lArm(-0.5F, 0, -1.2F, 0.5F)
                .rLeg(-0.45F, 0.2F, 0.1F, 0.5F).lLeg(-0.3F, -0.2F, -0.1F, 0.4F).root(0, LYING - 0.04F, 0);
        // (Lying out under it: its arms out to its sides, its legs apart, astride of which it is knelt on.)
        Pose lying = pose().ground(0).turned(0, flat).torso(0, 0, 0).head(0.1F, 0, 0).rArm(-0.2F, 1.3F, 1.35F, 0.3F).lArm(-0.2F, 0, -1.35F, 0.3F)
                .rLeg(-0.04F, 0.3F, 0.16F, 0.08F).lLeg(-0.06F, -0.3F, -0.16F, 0.1F).root(0, LYING, 0);
        Pose limp = pose().ground(0).turned(0, flat).torso(-0.03F, 0, 0).head(-0.05F, 0.5F, 0).rArm(-0.1F, 1.45F, 1.45F, 0.12F).lArm(-0.08F, 0, -1.45F, 0.15F)
                .rLeg(0, 0.4F, 0.2F, 0.04F).lLeg(-0.02F, -0.4F, -0.2F, 0.05F).root(0, LYING - 0.01F, 0);
        Pose elbows = pose().ground(0).turned(0, flat).torso(0.6F, 0, 0).head(0.5F, 0, 0).rArm(0.75F, 0.1F, 0.35F, 1.3F).lArm(0.75F, -0.1F, -0.35F, 1.3F)
                .rLeg(-0.1F, 0.25F, 0.1F, 0.2F).lLeg(-0.6F, -0.2F, -0.1F, 1.2F).root(0, LYING, 0);
        Pose sat = pose().ground(0).turned(0, flat).torso(1.25F, 0, 0).head(1.0F, 0, 0).rArm(0.35F, 0.15F, 0.3F, 0.4F).lArm(-0.3F, -0.2F, -0.2F, 0.9F)
                .rLeg(-0.5F, 0.2F, 0.05F, 1.0F).lLeg(-0.75F, -0.2F, -0.05F, 1.45F).root(0, LYING, 0);
        Pose squat = pose().torso(0.75F, 0, 0).head(-0.3F, 0, 0).rArm(-0.75F, 0.15F, 0.15F, 0.7F).lArm(-0.8F, -0.15F, -0.15F, 0.8F)
                .rLeg(-1.15F, 0.2F, 0, 2.05F).lLeg(-1.3F, -0.2F, 0, 2.2F).root(0, 0, -0.1F);
        Pose rising = pose().torso(0.38F, 0, 0).head(-0.15F, 0, 0).rArm(-0.25F, 0.05F, 0.12F, 0.45F).lArm(-0.3F, -0.05F, -0.12F, 0.5F)
                .rLeg(-0.55F, 0.1F, 0, 1.0F).lLeg(-0.65F, -0.1F, 0, 1.15F);
        float down = cut + lands, sits = length - 16, squats = length - 10.5F;
        return new Maker().rest(0, wary).pass(cut, struck).pass(cut + lands * 0.5F, falling).pass(down - 0.6F, landed).rest(down + 2.5F, lying)
                .rest(last - 0.5F, lying).rest(last + 6, limp).rest(length - 25, limp).pass(length - 20.5F, elbows).rest(sits, sat)
                // (Onto its feet: the same squat said lying, then said standing: nothing seen of the change.)
                .rest(squats, asLying(squat)).rest(squats + 0.02F, squat).pass(length - 5, rising).rest(length, pose())
                .clip(length, 1.2F, 2.5F, false, false);
    }

    /**
     * Thrown by the stabs that have landed on it by {@code t}, as it lies (each dying away in a few ticks; the last of
     * them {@code lastTimes} as much): its chest and its head up off the floor, its arms and its legs starting, all of it
     * a little off the floor.
     */
    public static void stabbed(float[] v, float t, float[] stabs, float lastTimes) {
        for (int i = 0; i < stabs.length; i++) {
            float since = t - stabs[i];
            if (since < 0 || since > 10) {
                continue;
            }
            float much = i == stabs.length - 1 ? lastTimes : 1;
            float k = (float) (Math.exp(-since / (1.6 + much * 0.5)) * Math.min(1, since / 0.5)) * much, side = i % 2 == 0 ? 1 : -1;
            v[TORSO_PITCH] += 0.26F * k;
            v[TORSO_YAW] += 0.08F * k * side;
            v[TORSO_ROLL] += 0.06F * k * side;
            v[HEAD_PITCH] += 0.36F * k;
            v[HEAD_YAW] += 0.1F * k * side;
            v[R_ARM_PITCH] -= 0.3F * k;
            v[L_ARM_PITCH] -= 0.3F * k;
            v[R_ELBOW] += 0.3F * k;
            v[L_ELBOW] += 0.3F * k;
            v[R_LEG_PITCH] -= 0.22F * k;
            v[L_LEG_PITCH] -= 0.22F * k;
            v[R_KNEE] += 0.3F * k;
            v[L_KNEE] += 0.3F * k;
            v[ROOT_Y] += 0.035F * k;
            v[ROOT_Z] -= 0.01F * k;
        }
    }
}
