package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.neighbors.NeighborsStory;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlock;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * WHITE SPACE's things as OMORI draws them, but solid: their picture cut out with a little thickness, like Minecraft's
 * items (both faces, the back one mirrored, and the edge of every pixel), posed on the block's floor (standing,
 * lying, or as an open laptop) and facing the block's way (the LIGHTBULB turns to the camera), stepping through
 * its frames. The LIGHTBULB's string goes on up out of sight. Always full bright,
 * with no shading, like the rest of WHITE SPACE.
 */
public class WhiteSpaceObjectRenderer implements BlockEntityRenderer<WhiteSpaceObjectBlockEntity> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation STRING = OmoriSprites.rl("textures/whitespace/ws_string.png");
    /** [SF]WS_String: 1 x 434 px, at the sheet's 32 px a block. */
    private static final float STRING_LENGTH = 434 / 32F, STRING_WIDTH = 1 / 32F;
    /** Blocks away at which a block is about this many screen pixels (a 960 px high window, Minecraft's 70 degrees). */
    private static final float STRING_PIXELS_AWAY = 480;

    /** Which pixels of each texture are there (alpha at least half), read once from the texture's file. */
    private static final Map<ResourceLocation, Mask> MASKS = new HashMap<>();
    /** The pixel edges of each frame: x, y, side (0 left, 1 right, 2 top, 3 bottom), in the frame's pixels. */
    private static final Map<String, int[]> EDGES = new HashMap<>();

    private record Mask(int width, int height, boolean[] opaque) {
        boolean at(int x, int y) {
            return x >= 0 && y >= 0 && x < width && y < height && opaque[y * width + x];
        }
    }

    /**
     * Whether what is drawn now has its colours turned round (BLACK SPACE's room: its things, its doors black, but its
     * BLACK KEY and WHITE SPACE's own LAPTOP, the way back there).
     */
    private static boolean inverted;

    @Override
    public void render(WhiteSpaceObjectBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        WhiteSpaceObject object = entity.object();
        boolean black = BlackSpaceClient.inBlackSpace();
        if (black && BlackSpace.hiddenFor(Minecraft.getInstance().player, entity.getBlockPos(), object)) {
            // (Not there for this player: a door it went through, the BLACK KEY it took.)
            return;
        }
        inverted = black && object != WhiteSpaceObject.BLACK_KEY
                && !(object == WhiteSpaceObject.LAPTOP && entity.getBlockState().getValue(WhiteSpaceObjectBlock.USED));
        try {
            draw(entity, pose, buffers, object);
        } finally {
            inverted = false;
        }
    }

    /** The texture drawn: the sheet's, or its colours turned round. */
    private static ResourceLocation drawn(ResourceLocation texture) {
        return inverted ? InvertedTextures.of(texture) : texture;
    }

    private void draw(WhiteSpaceObjectBlockEntity entity, PoseStack pose, MultiBufferSource buffers, WhiteSpaceObject object) {
        WhiteSpaceObject.Sheet sheet = object.sheet();
        ResourceLocation texture = OmoriSprites.rl(sheet.texture);
        int[] frame = object == WhiteSpaceObject.NR_TOASTER ? toasterFrame(entity) : object.frame(Util.getMillis());
        Direction facing = entity.getBlockState().hasProperty(WhiteSpaceObjectBlock.FACING)
                ? entity.getBlockState().getValue(WhiteSpaceObjectBlock.FACING) : Direction.SOUTH;
        switch (object.pose()) {
            case TABLE -> {
                drawTable(buffers.getBuffer(RenderType.entitySolid(WHITE)), pose);
                return;
            }
            case POST -> {
                drawPost(buffers.getBuffer(RenderType.entitySolid(WHITE)), pose, entity, object);
                return;
            }
            case FLOOR_DECOR -> {
                drawFloorDecor(buffers.getBuffer(RenderType.entityCutoutNoCull(drawn(texture))), pose, entity, sheet);
                return;
            }
            default -> {
            }
        }

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (object.pose() == WhiteSpaceObject.Pose.FACING_CAMERA) {
            Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .subtract(Vec3.atBottomCenterOf(entity.getBlockPos()));
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        }
        // Moved off the block's middle (right, up, forward as it faces), in blocks.
        pose.translate(object.offsetX(), object.offsetY(), object.offsetZ());
        if (object.pose() == WhiteSpaceObject.Pose.TENTACLE) {
            drawTentacle(buffers, pose, texture, sheet, frame);
            pose.popPose();
            return;
        }
        // One unit is one pixel of the picture; the front (+z) faces the block's way.
        float pixel = 1 / sheet.pixelsPerBlock;
        pose.scale(pixel, pixel, pixel);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(drawn(texture)));
        int w = sheet.frameWidth, h = sheet.frameHeight, depth = Math.round(sheet.depthPixels);
        if (object.pose() == WhiteSpaceObject.Pose.ON_WALL) {
            // Against the block's back face (the wall behind it).
            pose.translate(0, 0, -sheet.pixelsPerBlock / 2 + sheet.depthPixels / 2);
        }
        switch (object.pose()) {
            case CAT -> drawCat(consumer, buffers, pose, texture, sheet, entity, facing);
            case LYING -> {
                // Face up, resting on the floor, its top away from the front.
                pose.translate(0, sheet.depthPixels / 2, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.translate(-w / 2F, -h / 2F, 0);
                drawCutOut(consumer, pose, texture, sheet, frame[0], frame[1], w, h);
            }
            case LAPTOP -> drawLaptop(consumer, pose, texture, sheet, frame[0], frame[1], depth);
            case BOX -> drawTissueBox(consumer, pose, texture, sheet);
            case FACING_CAMERA -> {
                // As it first was: just the flat picture, and its string going up in the same plane.
                Matrix4f matrix = pose.last().pose();
                float tw = sheet.width, th = sheet.height;
                quad(consumer, pose, matrix, -w / 2F, 0, 0, w / 2F, h, 0, frame[0] / tw, (frame[1] + h) / th,
                        (frame[0] + w) / tw, frame[1] / th);
                if (object == WhiteSpaceObject.LIGHTBULB) {
                    // 1/32 of a block is less than a screen pixel from afar (the camera coming down from the top of
                    // the map): never thinner than about one and a half.
                    double distance = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                            .distanceTo(Vec3.atCenterOf(entity.getBlockPos()));
                    float width = Math.max(STRING_WIDTH, (float) distance / STRING_PIXELS_AWAY);
                    float stringWidth = width * sheet.pixelsPerBlock, stringLength = STRING_LENGTH * sheet.pixelsPerBlock;
                    quad(buffers.getBuffer(RenderType.entityCutoutNoCull(STRING)), pose, matrix,
                            -stringWidth / 2, h, 0, stringWidth / 2, h + stringLength, 0, 0, 1, 1, 0);
                }
            }
            default -> {
                // Its bottom middle on the block's floor.
                pose.translate(-w / 2F, 0, 0);
                float doorAngle = object == WhiteSpaceObject.WHITE_DOOR ? doorAngle(entity) : 0;
                if (doorAngle > 0) {
                    // Open: black where the door was, the door swung out on its hinge (its front left edge).
                    float front = sheet.depthPixels / 2;
                    drawDoorway(buffers.getBuffer(RenderType.entitySolid(WHITE)), pose, w, h);
                    // Asking for another buffer ended the door's: ask again.
                    consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(drawn(texture)));
                    pose.translate(0, 0, front);
                    pose.mulPose(Axis.YP.rotationDegrees(-doorAngle));
                    pose.translate(0, 0, -front);
                }
                drawCutOut(consumer, pose, texture, sheet, frame[0], frame[1], w, h);
            }
        }
        pose.popPose();
        if (object == WhiteSpaceObject.WHITE_DOOR || object == WhiteSpaceObject.NR_EXIT_DOOR) {
            drawDoorShadow(pose, buffers.getBuffer(RenderType.entityTranslucent(WHITE)), facing, object.offsetX());
        }
    }

    private static final ResourceLocation WHITE = OmoriSprites.rl("textures/whitespace/white.png");

    // ---------------------------------------------------------------- NEIGHBOR'S ROOM

    /**
     * The toaster (map 88, event 13): DW_NEIGHBOURSROOM's toaster empty; making TOAST plays its 8 drawings, 8 frames
     * each (setCustomFrameXY 0,5 to 1,7), then the TOAST stays in it (character 5).
     */
    private static final int TOASTER_ROW = 4, TOASTER_POPPING = 8, TOASTER_STEP_FRAMES = 8;

    private static int[] toasterFrame(WhiteSpaceObjectBlockEntity entity) {
        WhiteSpaceObject toaster = WhiteSpaceObject.NR_TOASTER;
        if (!entity.getBlockState().getValue(WhiteSpaceObjectBlock.USED)) {
            return toaster.cellPixels(0, TOASTER_ROW);
        }
        int step = NeighborsStory.toasting(entity)
                ? (int) ((Util.getMillis() - entity.doorEventAt()) * 60 / 1000 / TOASTER_STEP_FRAMES) : TOASTER_POPPING;
        return toaster.cellPixels(step < TOASTER_POPPING ? 1 + step : 1 + TOASTER_POPPING, TOASTER_ROW);
    }

    /** NB_CATEYES on the cat's face: where in the cat's picture (from its top left), and its size. */
    private static final int EYES_X = 6, EYES_Y = 57, EYES_W = 133, EYES_H = 34, EYES_FRAMES = 13;
    private static final ResourceLocation CAT_EYES = OmoriSprites.rl("textures/neighbors/cat_eyes.png");
    /** The cat's picture row at the wall's top (its legs hang down the wall). */
    private static final int CAT_WALL_ROW = 110;
    /** How far to the side of the cat the eyes look all the way there. */
    private static final double EYES_FULL_ANGLE = Math.toRadians(55);

    /**
     * The big yellow cat over the wall ([SF]Silent_Cat; map 88, events 33 and 1), its eyes on whoever looks at it: in
     * OMORI they look left, down or right as OMORI walks about; here the pupils follow the camera all the way.
     */
    private static void drawCat(VertexConsumer consumer, MultiBufferSource buffers, PoseStack pose, ResourceLocation texture,
                                WhiteSpaceObject.Sheet sheet, WhiteSpaceObjectBlockEntity entity, Direction facing) {
        int w = sheet.frameWidth, h = sheet.frameHeight;
        pose.translate(-w / 2F, -(h - CAT_WALL_ROW), 0);
        drawCutOut(consumer, pose, texture, sheet, 0, 0, w, h);
        int frame = catEyesFrame(entity.getBlockPos(), facing, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        Matrix4f matrix = pose.last().pose();
        float z = sheet.depthPixels / 2 + 0.05F, left = EYES_X, bottom = h - EYES_Y - EYES_H;
        float th = EYES_H * EYES_FRAMES;
        VertexConsumer eyesConsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(CAT_EYES));
        quad(eyesConsumer, pose, matrix, left, bottom, z, left + EYES_W, bottom + EYES_H, z, 0, (frame + 1) * EYES_H / th, 1,
                frame * EYES_H / th);
    }

    /**
     * Which of the eyes' drawings the cat at {@code pos} shows to a camera at {@code camera}: 0 (pupils all the way to
     * its left) to 12 (right), 6 looking straight ahead.
     */
    public static int catEyesFrame(BlockPos pos, Direction facing, Vec3 camera) {
        // Where the camera is, seen from the eyes, turned into the cat's own axes (x right, z in front).
        Vec3 eyes = Vec3.atBottomCenterOf(pos).add(0, (CAT_WALL_ROW - EYES_Y - EYES_H / 2F) / WhiteSpaceObject.Sheet.NR_CAT.pixelsPerBlock, 0);
        Vec3 to = camera.subtract(eyes).yRot((float) Math.toRadians(facing.toYRot()));
        double angle = Math.atan2(to.x, Math.max(to.z, 0.01));
        int frame = Math.round((EYES_FRAMES - 1) / 2F * (1 + (float) Mth.clamp(angle / EYES_FULL_ANGLE, -1, 1)));
        return Mth.clamp(frame, 0, EYES_FRAMES - 1);
    }

    /** The table (map 88, tiles 9 to 11, 17 and 18): its white top with a purple edge, on four legs. */
    private static final float TABLE_TOP = 1, TABLE_THICK = 3 / 16F, LEG = 3 / 16F, EDGE = 1 / 16F;
    private static final int TABLE_WHITE = 0xFFFDF8FF, TABLE_PURPLE = 0xFF6A1BF2;

    private static void drawTable(VertexConsumer consumer, PoseStack pose) {
        float w = NeighborsRoom.TABLE_W, d = NeighborsRoom.TABLE_D, bottom = TABLE_TOP - TABLE_THICK;
        box(consumer, pose, 0, bottom, 0, w, TABLE_TOP, d, TABLE_PURPLE);
        box(consumer, pose, EDGE, bottom + 0.001F, EDGE, w - EDGE, TABLE_TOP + 0.001F, d - EDGE, TABLE_WHITE);
        for (float[] corner : new float[][]{{0, 0}, {w - LEG, 0}, {0, d - LEG}, {w - LEG, d - LEG}}) {
            box(consumer, pose, corner[0] + EDGE, 0, corner[1] + EDGE, corner[0] + LEG, bottom, corner[1] + LEG, TABLE_PURPLE);
        }
    }

    /**
     * What lies on NEIGHBOR'S ROOM's floor, one picture over the whole floor (from its north-west corner, 16 px a
     * block), just above it.
     */
    private static void drawFloorDecor(VertexConsumer consumer, PoseStack pose, WhiteSpaceObjectBlockEntity entity,
                                       WhiteSpaceObject.Sheet sheet) {
        BlockPos pos = entity.getBlockPos();
        float x0 = NeighborsRoom.WEST - pos.getX(), z0 = NeighborsRoom.NORTH - pos.getZ();
        float x1 = x0 + sheet.frameWidth / sheet.pixelsPerBlock, z1 = z0 + sheet.frameHeight / sheet.pixelsPerBlock;
        // Tile rows 14 and 15 (by the wall) where they are; the rest as much further as the room is longer.
        float split = 4, v = split * sheet.pixelsPerBlock / sheet.frameHeight, longer = NeighborsRoom.ROOM_LONGER;
        floorQuad(consumer, pose, x0, z0, x1, z0 + split, 0, v);
        floorQuad(consumer, pose, x0, z0 + split + longer, x1, z1 + longer, v, 1);
    }

    private static void floorQuad(VertexConsumer consumer, PoseStack pose, float x0, float z0, float x1, float z1, float v0, float v1) {
        Matrix4f m = pose.last().pose();
        float y = 0.003F;
        vertex(consumer, pose, m, x0, y, z0, 0, v0);
        vertex(consumer, pose, m, x0, y, z1, 0, v1);
        vertex(consumer, pose, m, x1, y, z1, 1, v1);
        vertex(consumer, pose, m, x1, y, z0, 1, v0);
    }

    /** The stairs' posts: white, with a lamp on top; on the stairs' outer edges. */
    private static final float POST_W = 0.2F, POST_H = 1.6F, LAMP_W = 0.36F, LAMP_H = 0.4F;
    private static final int POST_WHITE = 0xFFFFFFFF, LAMP_PINK = 0xFFF6C6E2, LAMP_PURPLE = 0xFF8C6BF2;

    private static void drawPost(VertexConsumer consumer, PoseStack pose, WhiteSpaceObjectBlockEntity entity, WhiteSpaceObject object) {
        int x = entity.getBlockPos().getX();
        float cx = 0.5F + (x <= NeighborsRoom.STAIRS_WEST ? -0.4F : 0.4F), cz = 0.5F + object.offsetZ();
        box(consumer, pose, cx - POST_W / 2, 0, cz - POST_W / 2, cx + POST_W / 2, POST_H, cz + POST_W / 2, POST_WHITE);
        float l = LAMP_W / 2;
        box(consumer, pose, cx - l, POST_H, cz - l, cx + l, POST_H + LAMP_H * 0.35F, cz + l, LAMP_PURPLE);
        box(consumer, pose, cx - l * 0.9F, POST_H + LAMP_H * 0.35F, cz - l * 0.9F, cx + l * 0.9F, POST_H + LAMP_H, cz + l * 0.9F, LAMP_PINK);
    }

    /**
     * The TENTACLE (map 88, event 20): its puddle flat on the floor and the TENTACLE standing on it, a cut-out with
     * some thickness like MEWO, both stepping through their drawings (the puddle's row, the TENTACLE's just under it).
     */
    private static void drawTentacle(MultiBufferSource buffers, PoseStack pose, ResourceLocation texture, WhiteSpaceObject.Sheet sheet,
                                     int[] frame) {
        pose.pushPose();
        float pixel = 1 / sheet.pixelsPerBlock;
        pose.scale(pixel, pixel, pixel);
        int w = sheet.frameWidth, h = sheet.frameHeight;
        float tw = sheet.width, th = sheet.height, y = 0.002F * sheet.pixelsPerBlock;
        Matrix4f m = pose.last().pose();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(drawn(texture)));
        vertex(consumer, pose, m, -w / 2F, y, -h / 2F, frame[0] / tw, frame[1] / th);
        vertex(consumer, pose, m, -w / 2F, y, h / 2F, frame[0] / tw, (frame[1] + h) / th);
        vertex(consumer, pose, m, w / 2F, y, h / 2F, (frame[0] + w) / tw, (frame[1] + h) / th);
        vertex(consumer, pose, m, w / 2F, y, -h / 2F, (frame[0] + w) / tw, frame[1] / th);
        pose.translate(-w / 2F, 0, 0);
        drawCutOut(consumer, pose, texture, sheet, frame[0], frame[1] + h, w, h);
        pose.popPose();
    }

    /** A box of one colour (all six faces). */
    private static void box(VertexConsumer consumer, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1,
                            int color) {
        Matrix4f m = pose.last().pose();
        float[][] faces = {
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}};
        for (float[] f : faces) {
            for (int v = 0; v < 4; v++) {
                colorVertex(consumer, pose, m, f[v * 3], f[v * 3 + 1], f[v * 3 + 2], color);
            }
        }
    }

    /**
     * The WHITE DOOR opening and closing as OMORI's does (PresetAnimations forceDreamworldDoorOpen / Close: the
     * !OBJ_DW_DOORS drawings, one every 8 frames, 6 opening and 7 closing), here as the angle it has swung out.
     */
    private static final float[] DOOR_OPENING = {0, 15, 30, 55, 80, 105}, DOOR_CLOSING = {80, 55, 30, 15, 10, 5, 0};
    private static final int DOOR_STEP_FRAMES = 8;

    private static float doorAngle(WhiteSpaceObjectBlockEntity entity) {
        if (entity.doorEvent() == 0) {
            return 0;
        }
        float[] angles = entity.doorEvent() == WhiteSpaceObjectBlockEntity.OPEN ? DOOR_OPENING : DOOR_CLOSING;
        int step = (int) ((Util.getMillis() - entity.doorEventAt()) * 60 / 1000 / DOOR_STEP_FRAMES);
        return angles[Math.min(step, angles.length - 1)];
    }

    /** The colour every textured vertex gets (white; less opaque while drawWhiteDoor fades a door in or out). */
    private static int vertexColor = 0xFFFFFFFF;

    /** The WHITE DOOR's swing {@code ticks} after it started opening ({@code opening}) or closing, as the room's does. */
    public static float doorAngle(boolean opening, float ticks) {
        float[] angles = opening ? DOOR_OPENING : DOOR_CLOSING;
        int step = (int) (Math.max(0, ticks) * 3 / DOOR_STEP_FRAMES);
        return angles[Math.min(step, angles.length - 1)];
    }

    /**
     * The WHITE DOOR as the room's (battle/WhiteDoorEntity's renderer): its bottom middle at the pose, its front facing
     * +z, swung open {@code angle} degrees (the black doorway behind), {@code alpha} opaque (it comes out of nothing).
     */
    public static void drawWhiteDoor(PoseStack pose, MultiBufferSource buffers, float angle, float alpha) {
        drawWhiteDoor(pose, buffers, angle, alpha, false);
    }

    /** The same, or BLACK SPACE's black door ({@code black}: its colours turned round, the doorway white). */
    public static void drawWhiteDoor(PoseStack pose, MultiBufferSource buffers, float angle, float alpha, boolean black) {
        boolean was = inverted;
        inverted = black;
        try {
            drawDoor(pose, buffers, angle, alpha);
        } finally {
            inverted = was;
        }
    }

    private static void drawDoor(PoseStack pose, MultiBufferSource buffers, float angle, float alpha) {
        int a = Math.round(Mth.clamp(alpha, 0, 1) * 255);
        if (a < 4) {
            return;
        }
        WhiteSpaceObject object = WhiteSpaceObject.WHITE_DOOR;
        WhiteSpaceObject.Sheet sheet = object.sheet();
        ResourceLocation texture = OmoriSprites.rl(sheet.texture);
        int[] frame = object.frame(Util.getMillis());
        boolean solid = a == 255;
        pose.pushPose();
        float pixel = 1 / sheet.pixelsPerBlock;
        pose.scale(pixel, pixel, pixel);
        int w = sheet.frameWidth, h = sheet.frameHeight;
        pose.translate(-w / 2F, 0, 0);
        vertexColor = a << 24 | 0xFFFFFF;
        try {
            if (angle > 0) {
                Matrix4f matrix = pose.last().pose();
                VertexConsumer doorway = buffers.getBuffer(solid ? RenderType.entitySolid(WHITE) : RenderType.entityTranslucent(WHITE));
                colorVertex(doorway, pose, matrix, 0, h, 0, a << 24);
                colorVertex(doorway, pose, matrix, 0, 0, 0, a << 24);
                colorVertex(doorway, pose, matrix, w, 0, 0, a << 24);
                colorVertex(doorway, pose, matrix, w, h, 0, a << 24);
                float front = sheet.depthPixels / 2;
                pose.translate(0, 0, front);
                pose.mulPose(Axis.YP.rotationDegrees(-angle));
                pose.translate(0, 0, -front);
            }
            drawCutOut(buffers.getBuffer(solid ? RenderType.entityCutoutNoCull(drawn(texture)) : RenderType.entityTranslucent(drawn(texture))),
                    pose, texture, sheet, frame[0], frame[1], w, h);
        } finally {
            vertexColor = 0xFFFFFFFF;
        }
        pose.popPose();
    }

    /** The black behind the open door, seen from the front only. */
    private static void drawDoorway(VertexConsumer consumer, PoseStack pose, float w, float h) {
        Matrix4f matrix = pose.last().pose();
        colorVertex(consumer, pose, matrix, 0, h, 0, BLACK);
        colorVertex(consumer, pose, matrix, 0, 0, 0, BLACK);
        colorVertex(consumer, pose, matrix, w, 0, 0, BLACK);
        colorVertex(consumer, pose, matrix, w, h, 0, BLACK);
    }

    private static final int BLACK = 0xFF000000;

    /**
     * The faint shadow the WHITE DOOR casts (ws_door): a cone on the floor in front of it, as wide as the door where it
     * starts and opening out as it goes (in OMORI's picture its sides open 1.25 px a pixel; less here, the floor not
     * being seen from the front). It fades away towards its end and its sides. In blocks, from the block's middle.
     */
    private static final float SHADOW_START = 1 / 16F, SHADOW_LENGTH = 2.2F, SHADOW_NEAR = 0.33F, SHADOW_FAR = 1.7F;
    /** Darkest (at the door, in its middle), and how much of each side fades out. */
    private static final float SHADOW_ALPHA = 0.08F, SHADOW_SOFT_SIDES = 0.45F;
    private static final int SHADOW_STEPS = 8;

    private static void drawDoorShadow(PoseStack pose, VertexConsumer consumer, Direction facing, float offsetX) {
        pose.pushPose();
        pose.translate(0.5, 0.004, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(offsetX, 0, 0);
        Matrix4f matrix = pose.last().pose();
        // Across: fully faded at the edges (-1, 1), whole in the middle.
        float[] across = {-1, -(1 - SHADOW_SOFT_SIDES), 1 - SHADOW_SOFT_SIDES, 1};
        float[] sides = {0, 1, 1, 0};
        for (int i = 0; i < SHADOW_STEPS; i++) {
            float t0 = i / (float) SHADOW_STEPS, t1 = (i + 1) / (float) SHADOW_STEPS;
            for (int j = 0; j < across.length - 1; j++) {
                shadowVertex(consumer, pose, matrix, t0, across[j], sides[j]);
                shadowVertex(consumer, pose, matrix, t1, across[j], sides[j]);
                shadowVertex(consumer, pose, matrix, t1, across[j + 1], sides[j + 1]);
                shadowVertex(consumer, pose, matrix, t0, across[j + 1], sides[j + 1]);
            }
        }
        pose.popPose();
    }

    /** A point of the cone: {@code t} along it (0 at the door), {@code s} across it (-1 to 1). */
    private static void shadowVertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float t, float s, float side) {
        float halfWidth = Mth.lerp(t, SHADOW_NEAR, SHADOW_FAR);
        float fade = (1 - t) * (1 - t);
        int alpha = Math.round(SHADOW_ALPHA * fade * side * 255);
        colorVertex(consumer, pose, matrix, s * halfWidth, 0, SHADOW_START + t * SHADOW_LENGTH, alpha << 24);
    }

    private static void colorVertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, int color) {
        if (inverted) {
            color = color & 0xFF000000 | ~color & 0xFFFFFF;
        }
        consumer.addVertex(matrix, x, y, z).setColor(color).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** The laptop's keyboard and screen: where they are in its 32 px frame. */
    private static final int LAPTOP_X = 7, LAPTOP_W = 18, SCREEN_Y = 9, SCREEN_H = 12, KEYBOARD_Y = 21, KEYBOARD_H = 10;
    /** How far back the open screen leans. */
    private static final float SCREEN_LEAN = 15;

    /**
     * An open laptop on the floor, made of OMORI's laptop picture: the keyboard flat, its hinge at the back, and the
     * screen (still flickering) standing up from the hinge, leaning back a little.
     */
    private static void drawLaptop(VertexConsumer consumer, PoseStack pose, ResourceLocation texture, WhiteSpaceObject.Sheet sheet,
                                   int u, int v, int depth) {
        float hinge = -KEYBOARD_H / 2F;
        pose.pushPose();
        pose.translate(0, depth / 2F, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(-LAPTOP_W / 2F, hinge, 0);
        drawCutOut(consumer, pose, texture, sheet, u + LAPTOP_X, v + KEYBOARD_Y, LAPTOP_W, KEYBOARD_H);
        pose.popPose();
        pose.pushPose();
        pose.translate(0, depth, hinge);
        pose.mulPose(Axis.XP.rotationDegrees(-SCREEN_LEAN));
        pose.translate(-LAPTOP_W / 2F, 0, -depth / 2F);
        // Its back is the lid: plain black (the screen's own black frame pixel), not a second screen.
        drawCutOut(consumer, pose, texture, sheet, u + LAPTOP_X, v + SCREEN_Y, LAPTOP_W, SCREEN_H,
                new int[]{u + LAPTOP_X, v + SCREEN_Y});
        pose.popPose();
    }

    // The TISSUE BOX (textures/whitespace/tissue_box.png): its size and where its faces are, in pixels.
    private static final int BOX_W = 18, BOX_H = 9, BOX_D = 10;
    private static final int[] BOX_FRONT = {0, 0}, BOX_SIDE = {18, 0}, BOX_TOP = {0, 9}, BOX_BLACK = {28, 0};
    private static final int TISSUE_U = 18, TISSUE_V = 10, TISSUE_W = 12, TISSUE_H = 6;
    /** How much of the tissue is down in the slot. */
    private static final int TISSUE_SUNK = 1;

    /**
     * The TISSUE BOX as a box, after its sprite: black with every edge white, and the tissue (the user's design) in the slot
     * on top (one thin sheet).
     */
    private static void drawTissueBox(VertexConsumer consumer, PoseStack pose, ResourceLocation texture, WhiteSpaceObject.Sheet sheet) {
        Matrix4f matrix = pose.last().pose();
        float tw = sheet.width, th = sheet.height;
        float x0 = -BOX_W / 2F, x1 = BOX_W / 2F, z0 = -BOX_D / 2F, z1 = BOX_D / 2F;
        // Front (+z) and back.
        quad(consumer, pose, matrix, x0, 0, z1, x1, BOX_H, z1, BOX_FRONT[0] / tw, (BOX_FRONT[1] + BOX_H) / th,
                (BOX_FRONT[0] + BOX_W) / tw, BOX_FRONT[1] / th);
        quad(consumer, pose, matrix, x0, 0, z0, x1, BOX_H, z0, BOX_FRONT[0] / tw, (BOX_FRONT[1] + BOX_H) / th,
                (BOX_FRONT[0] + BOX_W) / tw, BOX_FRONT[1] / th);
        // Sides: the right one as the sprite shows it (its front edge next to the front), the left one the same.
        side(consumer, pose, matrix, x1, 0, z1, x1, BOX_H, z0, BOX_SIDE[0] / tw, (BOX_SIDE[1] + BOX_H) / th,
                (BOX_SIDE[0] + BOX_D) / tw, BOX_SIDE[1] / th);
        side(consumer, pose, matrix, x0, 0, z1, x0, BOX_H, z0, BOX_SIDE[0] / tw, (BOX_SIDE[1] + BOX_H) / th,
                (BOX_SIDE[0] + BOX_D) / tw, BOX_SIDE[1] / th);
        // Top (its front row at the front) and bottom.
        flat(consumer, pose, matrix, x0, BOX_H, z0, x1, BOX_H, z1, BOX_TOP[0] / tw, BOX_TOP[1] / th,
                (BOX_TOP[0] + BOX_W) / tw, (BOX_TOP[1] + BOX_D) / th);
        float[] black = texel(BOX_BLACK, tw, th);
        flat(consumer, pose, matrix, x0, 0, z0, x1, 0, z1, black[0], black[1], black[2], black[3]);
        // The tissue: one thin sheet standing in the slot.
        pose.pushPose();
        pose.translate(-TISSUE_W / 2F, BOX_H - TISSUE_SUNK, 0);
        drawCutOut(consumer, pose, texture, sheet, TISSUE_U, TISSUE_V, TISSUE_W, TISSUE_H, null);
        pose.popPose();
    }

    /** The middle of one texel (u0, v0, u1, v1): a face all of that one colour. */
    private static float[] texel(int[] pixel, float tw, float th) {
        return new float[]{(pixel[0] + 0.25F) / tw, (pixel[1] + 0.25F) / th, (pixel[0] + 0.75F) / tw, (pixel[1] + 0.75F) / th};
    }

    private static void quad(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x0, float y0, float z0,
                             float x1, float y1, float z1, float[] uv) {
        quad(consumer, pose, matrix, x0, y0, z0, x1, y1, z1, uv[0], uv[1], uv[2], uv[3]);
    }

    private static void drawCutOut(VertexConsumer consumer, PoseStack pose, ResourceLocation texture, WhiteSpaceObject.Sheet sheet,
                                   int u, int v, int w, int h) {
        drawCutOut(consumer, pose, texture, sheet, u, v, w, h, null);
    }

    /**
     * The w x h picture at (u, v) of the texture: front, back and pixel edges, {@code depthPixels} thick around z 0.
     * With {@code backPixel}, the back is all that pixel's colour instead of the picture mirrored.
     */
    private static void drawCutOut(VertexConsumer consumer, PoseStack pose, ResourceLocation texture, WhiteSpaceObject.Sheet sheet,
                                   int u, int v, int w, int h, @Nullable int[] backPixel) {
        Matrix4f matrix = pose.last().pose();
        float tw = sheet.width, th = sheet.height;
        float front = sheet.depthPixels / 2, back = -front;
        // Rows go down in the picture and up in the world.
        quad(consumer, pose, matrix, 0, 0, front, w, h, front, u / tw, (v + h) / th, (u + w) / tw, v / th);
        if (backPixel == null) {
            quad(consumer, pose, matrix, 0, 0, back, w, h, back, u / tw, (v + h) / th, (u + w) / tw, v / th);
        } else {
            quad(consumer, pose, matrix, 0, 0, back, w, h, back, texel(backPixel, tw, th));
        }
        int[] edges = edges(texture, u, v, w, h);
        for (int e = 0; e < edges.length; e += 3) {
            int x = edges[e], y = edges[e + 1], side = edges[e + 2];
            float u0 = (u + x) / tw, u1 = (u + x + 1) / tw, v0 = (v + y) / th, v1 = (v + y + 1) / th;
            float top = h - y, bottom = h - y - 1;
            switch (side) {
                case 0 -> side(consumer, pose, matrix, x, bottom, back, x, top, front, u0, v1, u1, v0);
                case 1 -> side(consumer, pose, matrix, x + 1, bottom, back, x + 1, top, front, u0, v1, u1, v0);
                case 2 -> flat(consumer, pose, matrix, x, top, back, x + 1, top, front, u0, v0, u1, v1);
                default -> flat(consumer, pose, matrix, x, bottom, back, x + 1, bottom, front, u0, v0, u1, v1);
            }
        }
    }

    /** The outward edges of a frame's pixels, worked out once per frame. */
    private static int[] edges(ResourceLocation texture, int u, int v, int w, int h) {
        return EDGES.computeIfAbsent(texture + "@" + u + "," + v + "," + w + "x" + h, key -> {
            Mask mask = MASKS.computeIfAbsent(texture, WhiteSpaceObjectRenderer::readMask);
            List<Integer> list = new ArrayList<>();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (!mask.at(u + x, v + y)) {
                        continue;
                    }
                    int[][] around = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
                    for (int side = 0; side < 4; side++) {
                        int nx = around[side][0], ny = around[side][1];
                        boolean inside = nx >= 0 && ny >= 0 && nx < w && ny < h;
                        if (!inside || !mask.at(u + nx, v + ny)) {
                            list.add(x);
                            list.add(y);
                            list.add(side);
                        }
                    }
                }
            }
            return list.stream().mapToInt(Integer::intValue).toArray();
        });
    }

    private static Mask readMask(ResourceLocation texture) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isPresent()) {
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                boolean[] opaque = new boolean[image.getWidth() * image.getHeight()];
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        opaque[y * image.getWidth() + x] = (image.getPixelRGBA(x, y) >>> 24) >= 128;
                    }
                }
                return new Mask(image.getWidth(), image.getHeight(), opaque);
            } catch (Exception e) {
                LOGGER.warn("Couldn't read {} for its edges", texture, e);
            }
        }
        return new Mask(0, 0, new boolean[0]);
    }

    /** A face in an x-y plane (z0 = z1) or a side face standing in a y-z plane (x0 = x1). */
    private static void quad(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x0, float y0, float z0,
                             float x1, float y1, float z1, float u0, float v0, float u1, float v1) {
        vertex(consumer, pose, matrix, x0, y1, z0, u0, v1);
        vertex(consumer, pose, matrix, x0, y0, z0, u0, v0);
        vertex(consumer, pose, matrix, x1, y0, z1, u1, v0);
        vertex(consumer, pose, matrix, x1, y1, z1, u1, v1);
    }

    /** A pixel's left or right edge: x fixed, from (y0, z0) to (y1, z1). */
    private static void side(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y0, float z0,
                             float x1, float y1, float z1, float u0, float v0, float u1, float v1) {
        vertex(consumer, pose, matrix, x, y1, z0, u0, v1);
        vertex(consumer, pose, matrix, x, y0, z0, u0, v0);
        vertex(consumer, pose, matrix, x, y0, z1, u1, v0);
        vertex(consumer, pose, matrix, x, y1, z1, u1, v1);
    }

    /** A pixel's top or bottom edge: y fixed, from (x0, z0) to (x1, z1). */
    private static void flat(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x0, float y, float z0,
                             float x1, float y1, float z1, float u0, float v0, float u1, float v1) {
        vertex(consumer, pose, matrix, x0, y, z0, u0, v0);
        vertex(consumer, pose, matrix, x0, y, z1, u0, v1);
        vertex(consumer, pose, matrix, x1, y, z1, u1, v1);
        vertex(consumer, pose, matrix, x1, y, z0, u1, v0);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, float u, float v) {
        // Every face lit as if from above: no shading anywhere.
        consumer.addVertex(matrix, x, y, z).setColor(vertexColor).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /**
     * The door is two blocks high (with its shadow in front) and the LIGHTBULB's string much more: drawn while any of
     * it is in view.
     */
    @Override
    public AABB getRenderBoundingBox(WhiteSpaceObjectBlockEntity entity) {
        WhiteSpaceObject object = entity.object();
        if (object.place() == WhiteSpaceObject.Place.NEIGHBORS_ROOM) {
            // The big ones: the cat, the leaves, the tree, the table.
            WhiteSpaceObject.Sheet sheet = object.sheet();
            float size = object.pose() == WhiteSpaceObject.Pose.TABLE ? NeighborsRoom.TABLE_W
                    : Math.max(sheet.frameWidth, sheet.frameHeight) / sheet.pixelsPerBlock;
            return new AABB(entity.getBlockPos()).inflate(size + 1);
        }
        return new AABB(entity.getBlockPos()).inflate(SHADOW_LENGTH + 0.5, 0, SHADOW_LENGTH + 0.5).expandTowards(0, STRING_LENGTH + 2, 0);
    }
}
