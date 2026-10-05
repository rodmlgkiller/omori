package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.slf4j.Logger;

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

    /** Which pixels of each texture are there (alpha at least half), read once from the texture's file. */
    private static final Map<ResourceLocation, Mask> MASKS = new HashMap<>();
    /** The pixel edges of each frame: x, y, side (0 left, 1 right, 2 top, 3 bottom), in the frame's pixels. */
    private static final Map<String, int[]> EDGES = new HashMap<>();

    private record Mask(int width, int height, boolean[] opaque) {
        boolean at(int x, int y) {
            return x >= 0 && y >= 0 && x < width && y < height && opaque[y * width + x];
        }
    }

    @Override
    public void render(WhiteSpaceObjectBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        WhiteSpaceObject object = entity.object();
        WhiteSpaceObject.Sheet sheet = object.sheet();
        ResourceLocation texture = OmoriSprites.rl(sheet.texture);
        int[] frame = object.frame(Util.getMillis());
        Direction facing = entity.getBlockState().hasProperty(WhiteSpaceObjectBlock.FACING)
                ? entity.getBlockState().getValue(WhiteSpaceObjectBlock.FACING) : Direction.SOUTH;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (object.pose() == WhiteSpaceObject.Pose.FACING_CAMERA) {
            Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .subtract(Vec3.atBottomCenterOf(entity.getBlockPos()));
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        }
        // One unit is one pixel of the picture; the front (+z) faces the block's way.
        float pixel = 1 / sheet.pixelsPerBlock;
        pose.scale(pixel, pixel, pixel);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        int w = sheet.frameWidth, h = sheet.frameHeight, depth = Math.round(sheet.depthPixels);
        switch (object.pose()) {
            case LYING -> {
                // Face up, resting on the floor, its top away from the front.
                pose.translate(0, sheet.depthPixels / 2, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.translate(-w / 2F, -h / 2F, 0);
                drawCutOut(consumer, pose, texture, sheet, frame[0], frame[1], w, h);
            }
            case LAPTOP -> drawLaptop(consumer, pose, texture, sheet, frame[0], frame[1], depth);
            default -> {
                // Its bottom middle on the block's floor.
                pose.translate(-w / 2F, 0, 0);
                drawCutOut(consumer, pose, texture, sheet, frame[0], frame[1], w, h);
            }
        }
        pose.popPose();

        if (object == WhiteSpaceObject.LIGHTBULB) {
            float top = sheet.frameHeight * pixel;
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            VertexConsumer string = buffers.getBuffer(RenderType.entityCutoutNoCull(STRING));
            Matrix4f matrix = pose.last().pose();
            // Two crossed strips, so the string is seen from anywhere.
            quad(string, pose, matrix, -STRING_WIDTH / 2, top, 0, STRING_WIDTH / 2, top + STRING_LENGTH, 0, 0, 0, 1, 1);
            quad(string, pose, matrix, 0, top, -STRING_WIDTH / 2, 0, top + STRING_LENGTH, STRING_WIDTH / 2, 0, 0, 1, 1);
            pose.popPose();
        }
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
        drawCutOut(consumer, pose, texture, sheet, u + LAPTOP_X, v + SCREEN_Y, LAPTOP_W, SCREEN_H);
        pose.popPose();
    }

    /** The w x h picture at (u, v) of the texture: front, back and pixel edges, {@code depthPixels} thick around z 0. */
    private static void drawCutOut(VertexConsumer consumer, PoseStack pose, ResourceLocation texture, WhiteSpaceObject.Sheet sheet,
                                   int u, int v, int w, int h) {
        Matrix4f matrix = pose.last().pose();
        float tw = sheet.width, th = sheet.height;
        float front = sheet.depthPixels / 2, back = -front;
        // Rows go down in the picture and up in the world.
        quad(consumer, pose, matrix, 0, 0, front, w, h, front, u / tw, (v + h) / th, (u + w) / tw, v / th);
        quad(consumer, pose, matrix, 0, 0, back, w, h, back, u / tw, (v + h) / th, (u + w) / tw, v / th);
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
        consumer.addVertex(matrix, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** The door is two blocks high and the LIGHTBULB's string much more: drawn while any of it is in view. */
    @Override
    public AABB getRenderBoundingBox(WhiteSpaceObjectBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(0.5, 0, 0.5).expandTowards(0, STRING_LENGTH + 2, 0);
    }
}
