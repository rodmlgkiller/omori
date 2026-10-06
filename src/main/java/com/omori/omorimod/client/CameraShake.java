package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ShakePayload;
import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The view swings left and right (only the view turns, not the player): a non-omori player hit by a skill (short,
 * fading out), or OMORI's screen shake (e.g. WHITE SPACE's rumble when the knife falls).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CameraShake {

    /** A skill hit: one swing left and back right every 80 ms, for 320 ms, fading. */
    private static final long HIT_MS = 320, HIT_PERIOD_MS = 80;
    private static final float HIT_DEGREES = 2.5F;

    private static long start = Long.MIN_VALUE / 2;
    private static long duration = HIT_MS, period = HIT_PERIOD_MS;
    private static float degrees = HIT_DEGREES;
    private static boolean fading = true;

    static {
        ShakePayload.clientHandler = () -> shake(HIT_MS, HIT_PERIOD_MS, HIT_DEGREES, true);
    }

    private CameraShake() {
    }

    /** Shakes for {@code durationMs}, a swing every {@code periodMs}, {@code degrees} each way. */
    public static void shake(long durationMs, long periodMs, float degreesEachWay, boolean fadeOut) {
        start = Util.getMillis();
        duration = durationMs;
        period = periodMs;
        degrees = degreesEachWay;
        fading = fadeOut;
    }

    /** For tests: whether the camera is shaking right now. */
    public static boolean shaking() {
        return Util.getMillis() - start < duration;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        long elapsed = Util.getMillis() - start;
        if (elapsed < 0 || elapsed >= duration) {
            return;
        }
        float fade = fading ? 1 - (float) elapsed / duration : 1;
        event.setYaw(event.getYaw() + degrees * fade * Mth.sin((float) (2 * Math.PI * elapsed / period)));
    }
}
