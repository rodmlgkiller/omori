package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import javax.annotation.Nullable;

/**
 * The first arrival's camera (OmoriSource map 87, event 6 "introCamStart"): it starts at the top of the map, 24 tiles
 * north of OMORI, at OMORI's eye height and looking south. 210 frames after the map starts, event 6 walks down to the
 * player at 1/32 tile a frame (move speed 3) and the camera follows it, closing 1/600 of the gap in pixels each frame
 * (GALV_CamControl speed 600); 15 frames after it gets there, the camera goes to the player (speed 450), and 45 frames
 * later it is OMORI's own view again. The player is seen standing there all along (until the camera is in its head).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WhiteSpaceCameraPan {

    /** Event 6 starts at tile (28, 3), OMORI at (28, 27). */
    private static final double START_TILES = 24;
    /** Move speed 3: 2^3 / 256 tiles a frame. */
    private static final double EVENT_TILES_PER_FRAME = 8 / 256.0;
    /** GALV_CamControl: the camera closes (gap in pixels / speed) tiles a frame, 32 pixels a tile. */
    private static final double FOLLOW_EVENT = 32 / 600.0, FOLLOW_PLAYER = 32 / 450.0;
    private static final int TO_PLAYER_AFTER = 15, DONE_AFTER = TO_PLAYER_AFTER + 45;

    @Nullable
    private static Marker camera;
    private static double x, y, playerZ, eventZ, cameraZ;
    private static float yaw, pitch;
    private static int simulated, arrivedAt;
    private static boolean arrived;

    private WhiteSpaceCameraPan() {
    }

    /** Brings the camera to frame {@code frame} of the intro (it arrived in WHITE SPACE at {@code arrival}). */
    static void update(float frame, int arrival, int panStart) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        if (camera == null) {
            camera = new Marker(EntityType.MARKER, mc.level);
            x = player.getX();
            y = player.getEyeY();
            playerZ = player.getZ();
            eventZ = cameraZ = playerZ - START_TILES * WhiteSpace.TILE;
            yaw = player.getYRot();
            pitch = player.getXRot();
            simulated = arrival;
            arrived = false;
            // (At its own eye height at once, not eased down from the player's.)
            CameraFix.cameraOn(camera);
        }
        // OMORI's frames, one at a time.
        while (simulated < frame) {
            if (simulated >= panStart && !arrived) {
                eventZ = Math.min(playerZ, eventZ + EVENT_TILES_PER_FRAME * WhiteSpace.TILE);
                if (eventZ >= playerZ) {
                    arrived = true;
                    arrivedAt = simulated;
                }
            }
            double follow = arrived && simulated >= arrivedAt + TO_PLAYER_AFTER ? FOLLOW_PLAYER : FOLLOW_EVENT;
            cameraZ += (eventZ - cameraZ) * follow;
            simulated++;
        }
        camera.moveTo(x, y, cameraZ, yaw, pitch);
        camera.setOldPosAndRot();
    }

    /** Whether the camera is OMORI's own view again. */
    static boolean done() {
        return camera != null && arrived && simulated >= arrivedAt + DONE_AFTER && Math.abs(cameraZ - playerZ) < 0.05;
    }

    /** Back to the player's own eyes. */
    static void stop() {
        if (camera != null) {
            camera = null;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                // Straight at the player's eye height: eased up from the marker's (none), the view bounced off the floor.
                CameraFix.cameraOn(mc.player);
            }
        }
    }

    /** For tests: whether the camera is coming down right now. */
    public static boolean panning() {
        return camera != null;
    }

    /** Not from inside its own head, as the camera gets there. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (camera != null && event.getEntity() == Minecraft.getInstance().player && playerZ - cameraZ < 0.8) {
            event.setCanceled(true);
        }
    }
}
