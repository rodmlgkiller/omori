package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.headspace.StrangerHung;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * A light bulb over the door to SNOWY HILL, in BLACK SPACE's room, while STRANGER, hung in the CHURCH OF SOMETHING behind it, has
 * something to say to this client's player (headspace/StrangerHung.waits): TV GIRL's own sign (the user, 2027-01-01: "podrias
 * colocar en el blackspace despues de derrotar a stranger que apareza un indicador de bombilla como el que aparece en tv
 * girl cuando tiene algo que decir encima de la puerta del blackspace que lleva a la church of something para indicar que
 * hay algo nuevo que ver, una vez el jugador hable con stranger lo puedes quitar").
 * <p>
 * Looked towards, that door has its photo over it (client/DoorPhotos), which would cover it: the bulb is on that photo's
 * corner then, and back over the door as the photo goes.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DoorBulb {

    /** The door it is over, how high over its foot (the door is 2 high), and how wide it is there (blocks). */
    private static final int DOOR = BlackSpace.SNOWY_HILL_DOOR;
    private static final double UP = 2.12;
    private static final float WIDE = 1.3F;
    /** On the photo: this wide of it (the polaroid's own pixels: 264 across), this far of it out over its corner, to its right and up. */
    private static final float ON_PHOTO = 92, OUT = 34;
    /** How long it takes to come and to go (ms). */
    private static final float EASES = 220;

    /** How much of it there is (0 to 1), and when that was last seen to. */
    private static float there;
    private static long seenAt;
    /** For tests: when it was last drawn over the door and on its photo (Freeze's clock; -1: never), and where on the screen that was. */
    private static long overDoorAt = -1, onPhotoAt = -1;
    private static float[] onPhoto = new float[4];

    private DoorBulb() {
    }

    private static float age() {
        return Freeze.now() / 50F;
    }

    /** Whether it is up for this client's player now: STRANGER has something to say to them, and no scene is on. */
    public static boolean shown() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && BlackSpaceClient.inBlackSpace() && StrangerHung.waits(mc.player) && !(mc.screen instanceof SceneScreen);
    }

    @SubscribeEvent
    public static void onLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        long now = Util.getMillis();
        float step = Math.min(100, now - seenAt) / EASES;
        seenAt = now;
        if (!BlackSpaceClient.inBlackSpace()) {
            there = 0;
            return;
        }
        there = Mth.approach(there, shown() ? 1 : 0, step);
        // (What of it is on the photo is not over the door.)
        float alpha = there * (1 - DoorPhotos.over(DOOR));
        if (alpha <= 0.02F) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(BlackSpace.doorAt(DOOR)).add(0, UP, 0).subtract(event.getCamera().getPosition());
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        pose.translate(at.x, at.y, at.z);
        QuestBalloon.draw(pose, buffers, event.getCamera().rotation(), age(), WIDE, alpha);
        // (As it is from however far: nothing of the room's dark over it.)
        float fog = RenderSystem.getShaderFogStart();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        buffers.endLastBatch();
        buffers.endBatch();
        RenderSystem.setShaderFogStart(fog);
        overDoorAt = Freeze.now();
    }

    /**
     * On the photo of {@code door}, if it is that one's: on its upper right corner, whole on the screen ({@code top}: how far down the
     * screen the photo's top is, less what is kept free round it; all in the polaroid's own pixels, {@code wide} across).
     */
    static void onPhoto(GuiGraphics graphics, int door, int wide, float top) {
        if (door != DOOR || there <= 0) {
            return;
        }
        float left = wide - ON_PHOTO + OUT, up = Math.max(-top, OUT - QuestBalloon.tall(ON_PHOTO));
        QuestBalloon.draw(graphics, age(), left, up, ON_PHOTO);
        onPhotoAt = Freeze.now();
        onPhoto = new float[]{left, up, ON_PHOTO, QuestBalloon.tall(ON_PHOTO)};
    }

    /** How much of it there is (0 to 1), its coming and going eased. */
    static float there() {
        return there * there * (3 - 2 * there);
    }

    // ---------------------------------------------------------------- for tests

    /** Whether it was drawn over its door in the last moments. */
    public static boolean overDoorForTests() {
        return overDoorAt >= 0 && Freeze.now() - overDoorAt < 300;
    }

    /** Whether it was drawn on its photo in the last moments. */
    public static boolean onPhotoForTests() {
        return onPhotoAt >= 0 && Freeze.now() - onPhotoAt < 300;
    }

    /** Where on the photo, and how big: left, top, width, height (the polaroid's pixels). */
    public static float[] placeForTests() {
        return onPhoto.clone();
    }
}
