package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.whitespace.FloorDrawingBlockEntity;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * What OMORI has drawn on WHITE SPACE's floor, around where OMORI wakes up (this block): the black rectangle
 * ([SF]WS_Floor, 128 x 97 px: from the left edge of tile 26 and the top of row 26) and the LIGHTBULB's grey shadow
 * (DW_OBJECTS_WSNB character 5 facing up, OMORI's "shadow" event), laid on the floor under it; the room's tiles
 * {@link WhiteSpace#TILE}
 * blocks wide. In BLACK SPACE (map 264) the rectangle is white, and there is no LIGHTBULB: only its string hangs down
 * to where it was.
 */
public class FloorDrawingRenderer implements BlockEntityRenderer<FloorDrawingBlockEntity> {

    private static final ResourceLocation RECTANGLE = OmoriSprites.rl("textures/whitespace/ws_floor.png");
    private static final ResourceLocation SHEET = OmoriSprites.rl("textures/whitespace/dw_objects_wsnb.png");
    private static final ResourceLocation STRING = OmoriSprites.rl("textures/whitespace/ws_string.png");
    /** Just above the floor, the shadow a hair above the rectangle. */
    private static final float RECTANGLE_Y = 1.001F, SHADOW_Y = 1.002F;
    /** OMORI's spot is tile (28, 27); this block is its middle's block. Positions in tiles from that tile's middle. */
    private static final float RECT_LEFT = -2.5F, RECT_TOP = -1.5F, RECT_W = 128 / 32F, RECT_H = 97 / 32F;
    /** The shadow's frame: character 5, row 3, pattern 1; its oval's middle is at (16.5, 29.5) of the frame. */
    private static final int SHADOW_U = 128, SHADOW_V = 224;
    private static final float OVAL_X = 16.5F, OVAL_Y = 29.5F;
    /** [SF]WS_String: 1 x 434 px, at 32 px a block; never thinner than about a screen pixel and a half from afar. */
    private static final float STRING_LENGTH = 434 / 32F, STRING_WIDTH = 1 / 32F, STRING_PIXELS_AWAY = 480;

    @Override
    public void render(FloorDrawingBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean black = BlackSpaceClient.inBlackSpace();
        // From tiles (from the middle of OMORI's tile) to this block's coordinates.
        float tile = WhiteSpace.TILE, middle = 0.5F;
        float x0 = middle + RECT_LEFT * tile, z0 = middle + RECT_TOP * tile;
        flat(buffers.getBuffer(RenderType.entityCutoutNoCull(black ? InvertedTextures.of(RECTANGLE) : RECTANGLE)), pose, x0, z0,
                x0 + RECT_W * tile, z0 + RECT_H * tile, RECTANGLE_Y, 0, 0, 1, 1);
        if (black) {
            drawString(pose, buffers, entity.getBlockPos());
            return;
        }
        // The shadow keeps its own size (32 px a block), its oval right under the LIGHTBULB.
        BlockPos bulb = WhiteSpace.ROOM.get(WhiteSpaceObject.LIGHTBULB).pos().subtract(entity.getBlockPos());
        float ovalX = bulb.getX() + middle, ovalZ = bulb.getZ() + middle;
        float sx0 = ovalX - OVAL_X / 32, sz0 = ovalZ - OVAL_Y / 32;
        flat(buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET)), pose, sx0, sz0, sx0 + 1, sz0 + 1, SHADOW_Y,
                SHADOW_U / 384F, SHADOW_V / 256F, (SHADOW_U + 32) / 384F, (SHADOW_V + 32) / 256F);
    }

    /** BLACK SPACE: the LIGHTBULB's string, white, hanging down to where the LIGHTBULB was, turned to the camera. */
    private static void drawString(PoseStack pose, MultiBufferSource buffers, BlockPos self) {
        BlockPos at = BlackSpace.STRING.subtract(self);
        Vec3 bottom = Vec3.atBottomCenterOf(BlackSpace.STRING);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 toCamera = camera.subtract(bottom);
        float width = Math.max(STRING_WIDTH, (float) camera.distanceTo(bottom.add(0, STRING_LENGTH / 2, 0)) / STRING_PIXELS_AWAY);
        pose.pushPose();
        pose.translate(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(InvertedTextures.of(STRING)));
        float w = width / 2;
        vertex(consumer, pose, matrix, -w, STRING_LENGTH, 0, 0, 0);
        vertex(consumer, pose, matrix, -w, 0, 0, 0, 1);
        vertex(consumer, pose, matrix, w, 0, 0, 1, 1);
        vertex(consumer, pose, matrix, w, STRING_LENGTH, 0, 1, 0);
        pose.popPose();
    }

    /** A picture lying on the floor, its top row to the north. */
    private static void flat(VertexConsumer consumer, PoseStack pose, float x0, float z0, float x1, float z1, float y,
                             float u0, float v0, float u1, float v1) {
        Matrix4f matrix = pose.last().pose();
        vertex(consumer, pose, matrix, x0, y, z0, u0, v0);
        vertex(consumer, pose, matrix, x0, y, z1, u0, v1);
        vertex(consumer, pose, matrix, x1, y, z1, u1, v1);
        vertex(consumer, pose, matrix, x1, y, z0, u1, v0);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, float u, float v) {
        consumer.addVertex(matrix, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    @Override
    public AABB getRenderBoundingBox(FloorDrawingBlockEntity entity) {
        // (Up to the top of BLACK SPACE's string.)
        return new AABB(entity.getBlockPos()).inflate(8, 1, 8).expandTowards(0, BlackSpace.STRING.getY() + STRING_LENGTH, 0);
    }

    @Override
    public boolean shouldRenderOffScreen(FloorDrawingBlockEntity entity) {
        return true;
    }
}
