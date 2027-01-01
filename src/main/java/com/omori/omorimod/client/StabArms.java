package com.omori.omorimod.client;

import com.omori.omorimod.battle.OmoriDefeat;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Both OMORI's hands on its knife in its STAB (client/DefeatClient). Where the knife is before its chest is what is set
 * here, and its arms go to it, bent at their elbows (client/BentLimbs) and these out to its sides: so the knife goes into
 * its chest along its own length, straight, its arms folding up behind it, and its blade is seen under them all the way.
 * (Its arms straight, as they were until 2027-01-01, had to come down over it to drive it in: they hid its blade just as
 * it went in.)
 * <p>
 * Its edge UP, towards its face, its back towards the floor: the user's ("me parece ver que el cuchillo se clavó con el
 * filo hacia abajo en vez de hacia arriba"; on 2026-10-11 they had asked for it down and not to one side).
 * <p>
 * Pixels, in its chest's own space: from its neck, y down it, its front at z -2, its right at -x; {@code t}: its STAB's
 * time.
 */
final class StabArms {

    /** Where the knife goes in: this far down its chest from its neck, in the middle of it. */
    private static final float CHEST = 7, FRONT = -2;
    /**
     * How far down into it its blade goes (radians under straight in): held before it and driven in; and its hands raised
     * for the blow.
     */
    private static final float DOWN = 0.80F, RAISED = 0.95F;
    /** From the middle of its handle to its blade's tip. */
    private static final float BLADE = 12.5F * DefeatClient.KNIFE_SCALE;
    /**
     * From the middle of its handle to its chest, along its blade: held before it, its tip just short of it; drawn back for
     * the blow; and driven in.
     */
    private static final float HELD = BLADE + 0.5F, BACK = BLADE + 1.4F, DRIVEN = BLADE - 2.5F;
    /**
     * Its fists on the handle: as far apart as they are wide, side by side (slim arms, a pixel more), their middles this
     * much over the handle's, towards its edge (its handle through the lower part of them, its blade out under them).
     */
    private static final float APART = 3, OVER = 1;
    /** An arm: from its shoulder to its elbow, from there to the middle of its fist. */
    private static final float UPPER = 4, FORE = 5;

    private StabArms() {
    }

    /** Its hands raised for the blow: 0 to 1 (and there until it is driven in). */
    private static float raised(float t) {
        return OmoriDefeat.smoother((t - (OmoriDefeat.STAB_HIT - 8)) / 6);
    }

    private static float at(float t, float held, float raised, float driven) {
        return Mth.lerp(DefeatClient.stabThrust(t), Mth.lerp(raised(t), held, raised), driven);
    }

    private static float down(float t) {
        return at(t, DOWN, RAISED, DOWN);
    }

    /** The spot of its chest the knife is aimed at. */
    static Vector3f chest() {
        return new Vector3f(0, CHEST, FRONT);
    }

    /** The way its blade goes, from its handle to its tip: into its chest, down. */
    static Vector3f blade(float t) {
        return new Vector3f(0, Mth.sin(down(t)), Mth.cos(down(t)));
    }

    /** The way its edge looks, square to its blade: up. */
    static Vector3f edge(float t) {
        return new Vector3f(0, -Mth.cos(down(t)), Mth.sin(down(t)));
    }

    /** The middle of its handle. */
    static Vector3f handle(float t) {
        return chest().sub(blade(t).mul(at(t, HELD, BACK, DRIVEN)));
    }

    /** From the middle of its right ({@code side} -1) or left (1) fist to the handle's, held with both. */
    static Vector3f inFist(int side, boolean slim, float t) {
        return edge(t).mul(-OVER).add(-side * apart(slim) / 2, 0, 0);
    }

    private static float apart(boolean slim) {
        return slim ? APART : APART + 1;
    }

    /**
     * Its arms {@code much} of the way from how the model has them to holding the knife where it is at {@code t}, its
     * chest bent forward {@code hunch} (and its shoulders where DefeatClient.bend puts them); {@code elbows}: how much
     * they bend (BentLimbs: right, left), the same way.
     */
    static void hold(HumanoidModel<?> model, float hunch, float t, boolean slim, float much, float[] elbows) {
        if (much <= 0) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            ModelPart arm = side < 0 ? model.rightArm : model.leftArm;
            Vector3f fist = handle(t).sub(inFist(side, slim, t)), shoulder = new Vector3f(side * 5, 2, 0);
            Matrix3f turned = new Matrix3f();
            Vector3f aside = new Vector3f();
            float bend = 0;
            // (An arm is to one side of its joint, and the middle of its fist with it: allowed for, a few times over.)
            for (int pass = 0; pass < 4; pass++) {
                Vector3f to = new Vector3f(fist).sub(aside).sub(shoulder);
                float far = Math.min(to.length(), UPPER + FORE - 0.01F);
                to.normalize();
                bend = Mth.PI - acos((UPPER * UPPER + FORE * FORE - far * far) / (2 * UPPER * FORE));
                float lean = acos((UPPER * UPPER + far * far - FORE * FORE) / (2 * UPPER * far));
                // (Its elbow straight out to its side.)
                Vector3f elbow = new Vector3f(side, 0, 0);
                elbow.sub(new Vector3f(to).mul(elbow.dot(to))).normalize();
                Vector3f upper = new Vector3f(to).mul(Mth.cos(lean)).add(new Vector3f(elbow).mul(Mth.sin(lean)));
                // Its forearm folds forward from its upper arm, as an elbow does: what is before an arm (its own -z) is
                // where its forearm goes, its hinge square to both.
                Vector3f hinge = new Vector3f(to).mul(far).sub(new Vector3f(upper).mul(UPPER)).cross(upper).normalize();
                turned.set(hinge, upper, new Vector3f(hinge).cross(upper));
                aside = turned.transform(new Vector3f(side * (slim ? 0.5F : 1), 0, 0));
            }
            Quaternionf held = new Quaternionf().rotationX(hunch).mul(new Quaternionf().setFromNormalized(turned));
            Vector3f angles = FollowUpClient.angles(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).slerp(held, much));
            arm.setRotation(angles.x, angles.y, angles.z);
            int elbow = side < 0 ? 0 : 1;
            elbows[elbow] = Mth.lerp(much, elbows[elbow], -bend);
        }
    }

    private static float acos(float a) {
        return (float) Math.acos(Mth.clamp(a, -1, 1));
    }
}
