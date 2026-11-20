package com.omori.omorimod.client;

import com.omori.omorimod.client.AngryOwnEyes.Key;
import com.omori.omorimod.client.AngryOwnEyes.Maker;
import com.omori.omorimod.client.AngryOwnEyes.Take;

import static com.omori.omorimod.client.AngryOwnEyes.AHEAD;
import static com.omori.omorimod.client.AngryOwnEyes.CHANNELS;
import static com.omori.omorimod.client.AngryOwnEyes.ELBOW;
import static com.omori.omorimod.client.AngryOwnEyes.PITCH;
import static com.omori.omorimod.client.AngryOwnEyes.RIGHT;
import static com.omori.omorimod.client.AngryOwnEyes.ROLL;
import static com.omori.omorimod.client.AngryOwnEyes.UP;
import static com.omori.omorimod.client.AngryOwnEyes.YAW;
import static com.omori.omorimod.client.AngryOwnEyes.key;

/**
 * A SAD OMORI's follow-ups as their own player sees them (the user's: "importante que el jugador pueda ver la animacion
 * de estar preparandose para parrear con el cuchillo"): its arms before its own eyes, moment by moment, made as
 * client/AngryOwnEyes' takes are and out of the same things (what a moment says, how its arm is put from it: there;
 * tools/OwnEyesPreview draws these too). client/SadClient draws them instead of the hand the game holds out.
 * <ul>
 * <li>{@link #guard}: its knife arm brought up before its neck, its knife turned over in its fist on the way (held the
 * other way round, as client/SadMotion has it for all to see: the user's "reverse grip"): its forearm across under its
 * eyes, from its right to its fist a little past their middle, its blade back along the far side of it, from its fist
 * to past its elbow, its edge away from it, its flat to be seen from above.</li>
 * <li>{@link #parry}: a blow turned aside: its forearm thrown up and out into it, its blade along it; then its arm swept
 * open through who struck, level, from its left to its right, its blade still back along it, its edge first; carried out
 * past its right side; and back up before its neck.</li>
 * <li>{@link #raise}, {@link #raised}: its knife arm up beside its head: its fist high at its right, its forearm standing
 * under it, its knife turned over in its fist, pointing forward and down across its view; drawn up and back tighter the
 * more its next stab is charged.</li>
 * <li>{@link #stab}: a stab of it: drawn back a little more, then driven forward and down to before its eyes' middle,
 * its knife's point down into what is there; pressed in; and back up.</li>
 * <li>{@link #heal}: its left hand brought to its chest: its left forearm up from under its view, across towards its own
 * middle, its hand out of sight on its chest; said as a right arm's would be, the other way round (client/SadClient
 * draws it so, and lets what it holds down out of its view meanwhile, as the game itself puts away what is held).</li>
 * </ul>
 */
public final class SadOwnEyes {

    private SadOwnEyes() {
    }

    /**
     * Its knife turned over in its fist (out of the bottom of it, as client/SadMotion has it for all to see): held up, and as
     * it is driven in. A little less turned than there: before its own eyes its forearm stands nearly upright, and its
     * knife is to be seen going forward and down across its view, not down along its own arm.
     */
    private static final float WRIST_OVER = 2.7F, WRIST_IN = 2.6F;

    // ---------------------------------------------------------------- DEFENSIVE RECOVERY: before its neck

    /**
     * Its knife held the other way round (client/SadMotion's): back along its forearm, opened out from it as its arm sweeps,
     * and after; turned over about its own length: half a turn here, no more (for all to see, it is tipped a little
     * further, its flat to who stands before it; before its own eyes that would show it its blade edge on).
     */
    private static final float WRIST_BACK = SadMotion.WRIST_BACK, WRIST_SWEPT = SadMotion.WRIST_SWEPT, WRIST_SWEPT_OUT = SadMotion.WRIST_SWEPT_OUT,
            FLIP_OUT = (float) Math.PI;

    /**
     * Before its neck: its fist left of its eyes' middle, under them; its forearm in from its right, its inner side to
     * itself and down (its arm turned over as it comes up: the back of its forearm to who comes); its blade back along the
     * far side of it, to its right, its edge away and up: across the bottom of its view, under whom it looks at, its flat
     * to be seen.
     */
    private static Key guarding() {
        return key().at(-0.3F, -0.4F, 0.66F).points(-58, 0, -120).holds(WRIST_BACK, 0.15F).flipped(FLIP_OUT);
    }

    /**
     * Its knife arm brought up before its neck, over {@code ticks}: from as the game holds its knife out, its forearm
     * turned over and its knife turned over in its fist on the way (round by the back of its fist, never through its arm).
     */
    public static Take guard(float ticks) {
        Key coming = key().at(0.12F, -0.46F, 0.64F).points(-40, 16, -60).holds(2.75F, 0.32F).flipped(FLIP_OUT * 0.55F);
        return new Maker().rest(0, AngryOwnEyes.held()).pass(ticks * 0.5F, coming).rest(ticks, guarding()).take(ticks);
    }

    /**
     * A blow turned aside (its knife's answer falls on tick {@code cut}; {@code length} ticks in all): its forearm up and
     * out into the blow before its eyes, its blade along it; swept open and through, level, from its left to its right,
     * its blade back along its forearm (towards itself, as its arm points ahead), its edge going first; carried out past
     * its right side; and back before its neck.
     */
    public static Take parry(float cut, float length) {
        Key met = key().at(-0.14F, -0.14F, 0.8F).points(-50, 26, -115).holds(WRIST_BACK - 0.12F, 0.3F).flipped(FLIP_OUT);
        Key through = key().at(0.12F, -0.32F, 0.92F).points(-2, 22, -90).holds(WRIST_SWEPT, 0.12F).flipped(FLIP_OUT);
        Key out = key().at(0.78F, -0.34F, 0.52F).points(64, 20, -78).holds(WRIST_SWEPT_OUT, 0.15F).flipped(FLIP_OUT);
        Key carried = key().at(0.98F, -0.5F, 0.38F).points(84, 8, -74).holds(WRIST_SWEPT_OUT, 0.2F).flipped(FLIP_OUT);
        Key eased = key().at(0.42F, -0.42F, 0.58F).points(-10, 14, -100).holds(WRIST_BACK - 0.1F, 0.3F).flipped(FLIP_OUT);
        return new Maker().rest(0, guarding()).pass(cut * 0.45F, met).pass(cut, through).pass(cut + 1.3F, out).rest(cut + 2.6F, carried)
                .pass(cut + 4.6F, eased).rest(length, guarding()).take(length);
    }

    // ---------------------------------------------------------------- STABBING STANCE

    /**
     * Up beside its head: its fist high at the right of its view, its forearm in from past its right edge (its elbow out of
     * sight: an arm held up beside its head is hardly in its own eyes at all), its knife out of the bottom of its fist, across
     * its view forward and down towards its middle.
     */
    private static Key up() {
        return key().at(0.56F, 0.2F, 0.5F).points(-40, 37, 0).holds(WRIST_OVER, 1.3F);
    }

    /** ...and drawn tight: higher and further back. */
    private static Key taut() {
        return key().at(0.64F, 0.27F, 0.44F).points(-40, 42, 0).holds(WRIST_OVER, 1.1F);
    }

    /** Its knife arm brought up beside its head, over {@code ticks}: from as the game holds its knife out. */
    public static Take raise(float ticks) {
        Key coming = key().at(0.54F, -0.2F, 0.58F).points(-26, 44, 4).holds(1.8F, 0.8F);
        return new Maker().rest(0, AngryOwnEyes.held()).pass(ticks * 0.5F, coming).rest(ticks, up()).take(ticks);
    }

    /** Its knife held up beside its head, {@code charged} of the way to its next stab (0 to 1), {@code t} ticks in: into {@code v}. */
    public static void raised(float t, float charged, float[] v) {
        float k = FollowUpMotion.ease(charged);
        float[] a = up().v, b = taut().v;
        for (int c = 0; c < CHANNELS; c++) {
            v[c] = a[c] + (b[c] - a[c]) * k;
        }
        // (Breathing; and trembling a little as it is drawn tight.)
        float breath = (float) Math.sin(t * 0.2F), tense = k * k * (float) Math.sin(t * 2.9F);
        v[UP] += 0.006F * breath + 0.003F * tense;
        v[RIGHT] += 0.002F * tense;
        v[PITCH] += 0.01F * breath;
    }

    /**
     * A stab of it (it lands on tick {@code at}; {@code length} ticks in all): drawn back a little more; driven forward and
     * down to before its eyes' middle, its forearm coming level, its knife's point down into what is there; pressed in;
     * drawn out; and back up beside its head.
     */
    public static Take stab(float at, float length) {
        Key wound = key().at(0.68F, 0.3F, 0.4F).points(-38, 46, 0).holds(WRIST_OVER, 1.0F);
        Key driven = key().at(0.2F, -0.06F, 0.92F).points(-14, 20, 0).holds(WRIST_IN, 0.05F);
        Key pressed = key().at(0.18F, -0.16F, 0.98F).points(-14, 10, 0).holds(WRIST_IN, 0.05F);
        Key drawn = key().at(0.4F, 0.06F, 0.72F).points(-30, 30, 0).holds(2.65F, 0.6F);
        return new Maker().rest(0, up()).pass(at * 0.45F, wound).pass(at, driven).rest(at + 1.4F, pressed).pass(at + 4.2F, drawn).rest(length, up())
                .take(length);
    }

    // ---------------------------------------------------------------- DEFENSIVE RECOVERY: its hand on its chest

    /**
     * Its left hand brought to its chest, over {@code ticks} (said as a right arm's, the other way round: to its right
     * here is to its left): up from under its view, its forearm across towards its own middle and back to itself, its
     * hand going out of sight under its eyes.
     */
    public static Take heal(float ticks) {
        // (Just under its view as it begins, no further: from further down most of its way up went unseen, and its hand
        // was there all at once.)
        Key under = key().at(0.46F, -0.5F, 0.5F).points(-50, 22, 0).holds(0, 0.4F);
        Key coming = key().at(0.2F, -0.32F, 0.48F).points(-70, 18, 0).holds(0, 0.42F);
        return new Maker().rest(0, under).pass(ticks * 0.5F, coming).rest(ticks, onChest()).take(ticks);
    }

    private static Key onChest() {
        return key().at(0.03F, -0.2F, 0.5F).points(-78, 16, 0).holds(0, 0.45F);
    }

    /** Its left hand on its chest, {@code t} ticks in: breathing slowly, its arm going with its chest. Into {@code v} (as {@link #heal}: the other way round). */
    public static void healing(float t, float[] v) {
        System.arraycopy(onChest().v, 0, v, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.16F);
        v[UP] += 0.012F * breath;
        v[AHEAD] += 0.006F * breath;
        v[PITCH] += 0.015F * breath;
        v[ELBOW] += 0.01F * breath;
        v[YAW] += 0;
        v[ROLL] += 0;
    }
}
