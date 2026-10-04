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
 * A non-omori player hit by a skill: the camera swings left and right a few times, fading out (only the view turns,
 * not the player).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CameraShake {

    private static final long DURATION_MS = 320;
    /** One swing left and back right. */
    private static final long PERIOD_MS = 80;
    private static final float DEGREES = 2.5F;

    private static long start = Long.MIN_VALUE / 2;

    static {
        ShakePayload.clientHandler = () -> start = Util.getMillis();
    }

    private CameraShake() {
    }

    /** For tests: whether the camera is shaking right now. */
    public static boolean shaking() {
        return Util.getMillis() - start < DURATION_MS;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        long elapsed = Util.getMillis() - start;
        if (elapsed < 0 || elapsed >= DURATION_MS) {
            return;
        }
        float fade = 1 - (float) elapsed / DURATION_MS;
        event.setYaw(event.getYaw() + DEGREES * fade * Mth.sin((float) (2 * Math.PI * elapsed / PERIOD_MS)));
    }
}
