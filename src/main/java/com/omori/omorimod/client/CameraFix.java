package com.omori.omorimod.client;

import com.omori.omorimod.mixin.client.CameraAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Minecraft eases the camera's eye height towards its entity's (half the way a tick): switched from a cinematic camera
 * (a marker: no eye height) back to the player, the view would rise from its feet, a bounce. Set at once instead.
 * A cinematic is seen as in first person whatever the player's camera mode (F5): CameraMixin.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.omori.omorimod.OmoriMod.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class CameraFix {

    private CameraFix() {
    }

    /** The camera out of the player's head (a cinematic): no hands, no knife held in front of it. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onRenderHand(net.neoforged.neoforge.client.event.RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && (mc.getCameraEntity() != mc.player || BlackSpaceScene.ownEyes())) {
            event.setCanceled(true);
        }
    }

    /**
     * Whether a cinematic has the camera now: on its own (a marker, cameraOn), or OMORI's eyes turned for it (a fear
     * showing itself, MARI's picture, a scene looking at something, the sky from the long ladder). Seen from there
     * whatever the camera mode.
     */
    public static boolean cinematic() {
        return Minecraft.getInstance().getCameraEntity() instanceof net.minecraft.world.entity.Marker
                || FearRevealClient.playing() || MariCinematic.running() || ForestStoryClient.turning() || LadderClient.lookingUp()
                || BlackSpaceScene.ownEyes();
    }

    /** Whether the view is as in first person: the camera mode's, or a cinematic's (whatever the mode). */
    public static boolean firstPerson() {
        return Minecraft.getInstance().options.getCameraType().isFirstPerson() || cinematic();
    }

    /** The camera on {@code entity}, at its own eye height straight away. */
    public static void cameraOn(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        mc.setCameraEntity(entity);
        CameraAccessor camera = (CameraAccessor) mc.gameRenderer.getMainCamera();
        // (Its entity too: a tick before the next frame would ease it towards the old one's.)
        camera.omori$setEntity(entity);
        camera.omori$setEyeHeight(entity.getEyeHeight());
        camera.omori$setEyeHeightOld(entity.getEyeHeight());
    }
}
