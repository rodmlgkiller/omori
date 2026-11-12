package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ShakePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The view swings left and right (only the view turns, not the player): a non-omori player hit by a skill (short,
 * fading out), or OMORI's screen shake (e.g. WHITE SPACE's rumble when the knife falls).
 * <p>
 * And the view knocked down and back ({@link #blow}): what OMORI's own battle animations do to its screen as a blow
 * lands (their "ft_doShake" timing).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CameraShake {

    /** A skill hit: one swing left and back right every 80 ms, for 320 ms, fading. */
    private static final long HIT_MS = 320, HIT_PERIOD_MS = 80;
    private static final float HIT_DEGREES = 2.5F;
    /** OMORI's screen: this tall (pixels), a frame of it this long (60 a second). */
    private static final float OMORI_SCREEN_H = 480, OMORI_FRAME_MS = 1000F / 60;

    private static long start = Long.MIN_VALUE / 2;
    private static long duration = HIT_MS, period = HIT_PERIOD_MS;
    private static float degrees = HIT_DEGREES;
    private static boolean fading = true;
    /**
     * A blow's knock going on: since when, and how far down OMORI's screen is moved by it frame by frame (pixels of its
     * 480; none before its first frame, none after its last).
     */
    private static long blowStart = Long.MIN_VALUE / 2;
    private static float[] blowMoves = new float[0];
    /** For tests: the most the view has been turned by a blow since it began (degrees); how many blows there have been. */
    private static float blowMost;
    private static int blows;

    static {
        ShakePayload.clientHandler = () -> shake(HIT_MS, HIT_PERIOD_MS, HIT_DEGREES, true);
    }

    private CameraShake() {
    }

    /** Shakes for {@code durationMs}, a swing every {@code periodMs}, {@code degrees} each way. */
    public static void shake(long durationMs, long periodMs, float degreesEachWay, boolean fadeOut) {
        start = Freeze.now();
        duration = durationMs;
        period = periodMs;
        degrees = degreesEachWay;
        fading = fadeOut;
    }

    /**
     * The view knocked as OMORI's screen is when a blow lands in one of its battle animations: a timing of the animation
     * whose sound is "ft_doShake" (no sound: OMORI's plugin Aries001_AnimationScreenEffects takes it for a screen shake,
     * and the timing's flash for what kind: its red is how hard, 255 for 9; its green how fast, 255 for 9; its duration
     * how long, frames of a 60th of a second), OMORI's shake being its "Vertical" one: its whole picture moved down and
     * let back, twice {@link #omoriShake} pixels of its 480. Here the view turns up by as much of the screen and back
     * (what is seen moves down): the same knock, whatever the field of view.
     */
    public static void blow(int red, int green, int frames) {
        blowMoves = omoriShake(red * 9 / 255F, green * 9 / 255F, frames);
        blowStart = Freeze.now();
        blowMost = 0;
        blows++;
    }

    /**
     * OMORI's vertical screen shake gone through frame by frame (Game_Screen.updateShakeOscillate of its plugin, as it is
     * there): how far its picture is moved on each frame (pixels: twice its "shake"), to the frame it is back at rest.
     */
    static float[] omoriShake(float power, float speed, int frames) {
        float[] moves = new float[64];
        float shake = 0;
        int direction = 1, count = 0;
        while ((frames > 0 || shake != 0) && count < moves.length) {
            float delta = power * 2 * speed * direction / 5;
            if (frames <= 1 && shake * (shake + delta) < 0) {
                shake = 0;
            } else {
                shake += delta;
            }
            if (shake > power * 2) {
                direction = -1;
            }
            if (shake < -power * 2) {
                direction = 1;
            }
            power *= 0.9F;
            frames--;
            moves[count++] = 2 * shake;
        }
        return java.util.Arrays.copyOf(moves, count);
    }

    /** For tests: whether the camera is shaking right now. */
    public static boolean shaking() {
        return Freeze.now() - start < duration;
    }

    /** For tests: how far down OMORI's screen is moved by a blow's knock now (pixels of its 480; 0: none going on). */
    public static float blowForTests() {
        return blowAt(Freeze.now() - blowStart);
    }

    /** For tests: how many blows have knocked the view so far. */
    public static int blowsForTests() {
        return blows;
    }

    /** For tests: how far the last blow moves OMORI's screen, frame by frame (pixels of its 480). */
    public static float[] blowMovesForTests() {
        return blowMoves.clone();
    }

    /** For tests: the most the view was turned by the last blow, as it was drawn (degrees). */
    public static float blowMostForTests() {
        return blowMost;
    }

    /** How far OMORI's screen is moved that long into a blow's knock (from frame to frame, evenly). */
    private static float blowAt(long elapsed) {
        float frame = elapsed / OMORI_FRAME_MS;
        if (elapsed < 0 || frame >= blowMoves.length) {
            return 0;
        }
        int before = (int) frame;
        float from = before == 0 ? 0 : blowMoves[before - 1], to = blowMoves[before];
        return Mth.lerp(frame - before, from, to);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        long now = Freeze.now();
        float moved = blowAt(now - blowStart);
        if (moved != 0) {
            // (That share of the screen's height, as an angle of the view: its field of view is the screen's height.)
            double fov = Math.toRadians(Minecraft.getInstance().options.fov().get());
            float turn = (float) Math.toDegrees(Math.atan(moved / OMORI_SCREEN_H * 2 * Math.tan(fov / 2)));
            blowMost = Math.max(blowMost, Math.abs(turn));
            event.setPitch(event.getPitch() - turn);
        }
        long elapsed = now - start;
        if (elapsed < 0 || elapsed >= duration) {
            return;
        }
        float fade = fading ? 1 - (float) elapsed / duration : 1;
        event.setYaw(event.getYaw() + degrees * fade * Mth.sin((float) (2 * Math.PI * elapsed / period)));
    }
}
