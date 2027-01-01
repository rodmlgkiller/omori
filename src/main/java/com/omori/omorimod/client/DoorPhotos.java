package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector4f;

/**
 * BLACK SPACE's room with all of its doors there (STRANGER beaten: blackspace/BlackSpace.everyDoor): looking towards one of them, a
 * photo of the zone it leads to is over it, as big on the screen from afar as from near (the user, 2027-01-01: "añade que las puertas del
 * blackspace despues de derrotar a stranger tengan una foto polaroid de la zona a la que llevan al mira a su direccion y que esta sea del
 * mismo tamaño sin importar la distancia").
 * <p>
 * One at a time, the door's nearest the middle of the view, coming and going softly. The polaroid is OMORI's own, of FARAWAY's album;
 * the photos were taken in the mod's own zones (tools/DoorPhotos). Over the world, under everything else of the screen. On the
 * corner of SNOWY HILL's, its light bulb, while there is something new behind it (client/DoorBulb).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DoorPhotos {

    static final ResourceLocation LAYER = OmoriSprites.rl("door_photos");

    private static final String PHOTOS = "textures/blackspace/photos/";
    private static final ResourceLocation POLAROID = OmoriSprites.rl(PHOTOS + "polaroid.png");
    /** The polaroid's size, and where in it the photo goes and its size (tools/DoorPhotos has the same). */
    private static final int W = 264, H = 317, PHOTO_X = 10, PHOTO_Y = 20, PHOTO_W = 245, PHOTO_H = 232;
    /** How much of the screen's height it takes, whatever the distance; what is left free between it and its door, and round the screen (the same way). */
    private static final float HIGH = 0.33F, GAP = 0.018F, MARGIN = 0.012F;

    /** A door's size (WhiteSpaceObject.WHITE_DOOR's picture: 89 x 274, 137 px a block), half its width. */
    private static final double DOOR_HIGH = 2, DOOR_HALF = 0.325;
    /** A door is looked towards this near the middle of the view (degrees to the nearest of it: 0 on it), and no further away than it is drawn (blocks). */
    private static final double WITHIN = 13, AS_FAR_AS = 64;
    /** The one whose photo is up: it stays this much further out, and until another is this much nearer (or right in the middle). */
    private static final double LINGERS = 3, HOLDS = 1.5;
    /** How long a photo takes to come and to go (ms); the polaroid first, what is on it after. */
    private static final float COMES = 260, GOES = 130, DEVELOPS_AT = 0.35F;

    /** The door whose photo is up (-1: none), how much of it there is (0 to 1), and when that was last seen to. */
    private static int door = -1;
    private static float there;
    private static long seenAt;
    /** Where over its door it goes: the middle of its foot, as a part of the screen (y: far up when the door's top is over the view). */
    private static float x, y;
    /** For tests: what was last drawn (left, top, width, height: parts of the screen's height but the left's, of its width), and for which door. */
    private static float[] drawn = new float[4];
    private static int drawnDoor = -1;

    private DoorPhotos() {
    }

    /** That zone's photo. */
    public static ResourceLocation photo(int door) {
        return OmoriSprites.rl(PHOTOS + BlackSpace.mapBehind(door) + ".png");
    }

    @SubscribeEvent
    public static void onLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !BlackSpaceClient.inBlackSpace() || !BlackSpace.everyDoor(mc.player)) {
            door = -1;
            there = 0;
            return;
        }
        long now = Util.getMillis();
        float ms = Math.min(100, now - seenAt);
        seenAt = now;
        Vec3 eye = event.getCamera().getPosition(), look = new Vec3(event.getCamera().getLookVector());
        int wanted = mc.screen == null ? lookedTowards(eye, look, door) : -1;
        if (wanted == door && door >= 0) {
            there = Math.min(1, there + ms / COMES);
        } else {
            there = Math.max(0, there - ms / GOES);
            if (there == 0) {
                door = wanted;
            }
        }
        if (door < 0) {
            return;
        }
        // Over the door: in the middle of what is seen of it, on its top.
        Vec3 foot = Vec3.atBottomCenterOf(BlackSpace.doorAt(door));
        Vector4f seen = onScreen(event, nearest(foot, eye, look).subtract(eye)), top = onScreen(event, foot.add(0, DOOR_HIGH, 0).subtract(eye));
        if (seen.w > 0.05F) {
            x = (seen.x / seen.w + 1) / 2;
        }
        y = top.w > 0.05F ? (1 - top.y / top.w) / 2 : -1;
    }

    /** How much there is on the screen of that door's photo (0 to 1). */
    static float over(int door) {
        return door == DoorPhotos.door ? ease(there) : 0;
    }

    private static Vector4f onScreen(RenderLevelStageEvent event, Vec3 fromEye) {
        Vector4f at = new Vector4f((float) fromEye.x, (float) fromEye.y, (float) fromEye.z, 1);
        event.getModelViewMatrix().transform(at);
        return event.getProjectionMatrix().transform(at);
    }

    /** The door looked towards from {@code eye} ({@code up}: the one whose photo is up, -1: none), or -1. */
    public static int lookedTowards(Vec3 eye, Vec3 look, int up) {
        int best = -1;
        double least = Double.MAX_VALUE;
        for (int i = 0; i <= BlackSpace.STAGE_DOOR; i++) {
            Vec3 foot = Vec3.atBottomCenterOf(BlackSpace.doorAt(i));
            double far = Math.max(0.3, Math.hypot(foot.x - eye.x, foot.z - eye.z));
            double cos = nearest(foot, eye, look).subtract(eye).normalize().dot(look);
            double off = Math.max(0, Math.toDegrees(Math.acos(Mth.clamp(cos, -1, 1)) - Math.atan(DOOR_HALF / far)));
            if (far > AS_FAR_AS || off > (i == up ? WITHIN + LINGERS : WITHIN)) {
                continue;
            }
            // (Two right in the middle: the nearer, the other is behind it.)
            double score = (i == up && off > 0 ? Math.max(0.2, off - HOLDS) : off) + far * 0.002;
            if (score < least) {
                least = score;
                best = i;
            }
        }
        return best;
    }

    /** The place on a door's upright nearest the middle of the view. */
    private static Vec3 nearest(Vec3 foot, Vec3 eye, Vec3 look) {
        double flat = Math.max(1E-3, Math.hypot(look.x, look.z)), far = Math.hypot(foot.x - eye.x, foot.z - eye.z);
        return new Vec3(foot.x, Mth.clamp(eye.y + far * look.y / flat, foot.y, foot.y + DOOR_HIGH), foot.z);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        drawnDoor = -1;
        if (door < 0 || there <= 0 || !BlackSpaceClient.inBlackSpace()) {
            return;
        }
        float width = graphics.guiWidth(), height = graphics.guiHeight(), scale = HIGH * height / H, margin = MARGIN * height;
        float w = W * scale, h = H * scale;
        float left = Mth.clamp(x * width - w / 2, margin, width - w - margin);
        float top = Mth.clamp((y - GAP) * height - h, margin, height - h - margin);
        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, ease(there));
        graphics.blit(POLAROID, 0, 0, 0, 0, W, H, W, H);
        graphics.setColor(1, 1, 1, ease(Mth.clamp((there - DEVELOPS_AT) / (1 - DEVELOPS_AT), 0, 1)));
        graphics.blit(photo(door), PHOTO_X, PHOTO_Y, 0, 0, PHOTO_W, PHOTO_H, PHOTO_W, PHOTO_H);
        graphics.setColor(1, 1, 1, ease(there) * DoorBulb.there());
        DoorBulb.onPhoto(graphics, door, W, (top - margin) / scale);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
        drawnDoor = door;
        drawn = new float[]{left / width, top / height, w / height, h / height};
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    // ---------------------------------------------------------------- for tests

    /** The door whose photo was drawn the last time the screen was, or -1. */
    public static int drawnForTests() {
        return drawnDoor;
    }

    /** How much of it there is now (0 to 1). */
    public static float thereForTests() {
        return there;
    }

    /** Where, and how big: left (of the screen's width), top, width, height (of its height). */
    public static float[] placeForTests() {
        return drawn.clone();
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {

        private Setup() {
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(LAYER, DoorPhotos::render);
        }
    }
}
