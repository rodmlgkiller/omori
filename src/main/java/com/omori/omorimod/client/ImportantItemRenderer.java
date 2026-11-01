package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.tvgirl.ImportantItemEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * One of the POCKET's IMPORTANT things lying about as a KEY does (tvgirl/ImportantItemEntity): its item's picture (32 px
 * a frame, its frames one under the other, each 8 ticks as its .mcmeta has them), standing upright, turned towards the
 * camera, a pixel deep, its edges black, as KeyRenderer draws KEYS. Drawn only for omori players that haven't got it
 * (creative: half see-through, once got); no shadow.
 */
public class ImportantItemRenderer extends EntityRenderer<ImportantItemEntity> {

    private static final float SIZE = 1;
    private static final int PX = 32, FRAME_MS = 400;
    /** Each picture's pixels there (read once), how many frames it has. */
    private static final Map<ResourceLocation, boolean[]> MASKS = new HashMap<>();
    private static final Map<ResourceLocation, Integer> FRAMES = new HashMap<>();

    public ImportantItemRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    /** That thing's picture: its item's texture. */
    static ResourceLocation texture(PocketItem item) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/item/" + item.id() + ".png");
    }

    /** How many 32 px frames its picture has (read once). */
    static int frames(ResourceLocation texture) {
        return FRAMES.computeIfAbsent(texture, t -> {
            var resource = Minecraft.getInstance().getResourceManager().getResource(t);
            if (resource.isEmpty()) {
                return 1;
            }
            try (var in = resource.get().open(); var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                return Math.max(1, image.getHeight() / Math.max(1, image.getWidth()));
            } catch (Exception e) {
                return 1;
            }
        });
    }

    /** Its frame now. */
    static int frame(ResourceLocation texture) {
        return (int) (Util.getMillis() / FRAME_MS % frames(texture));
    }

    @Override
    public void render(ImportantItemEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        PocketItem item = entity.item();
        if (item == null || !ImportantItemEntity.clientSees.test(entity)) {
            return;
        }
        ResourceLocation texture = texture(item);
        int frames = frames(texture), frame = frame(texture);
        boolean[] mask = MASKS.computeIfAbsent(texture, t -> HeadspaceAnchorRenderer.readMask(t, PX, PX * frames));
        float v0 = frame / (float) frames, v1 = (frame + 1) / (float) frames;
        pose.pushPose();
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(entity.getPosition(partialTick));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        // Got already (only seen in creative): half see-through.
        boolean owned = !entity.forPlayer(Minecraft.getInstance().player);
        int color = owned ? 0x80FFFFFF : 0xFFFFFFFF;
        VertexConsumer consumer = buffers.getBuffer(owned ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture));
        float half = SIZE / 2, front = SIZE / PX / 2, back = -front;
        vertex(consumer, pose, matrix, -half, SIZE, front, 0, v0, light, color);
        vertex(consumer, pose, matrix, -half, 0, front, 0, v1, light, color);
        vertex(consumer, pose, matrix, half, 0, front, 1, v1, light, color);
        vertex(consumer, pose, matrix, half, SIZE, front, 1, v0, light, color);
        vertex(consumer, pose, matrix, half, SIZE, back, 1, v0, light, color);
        vertex(consumer, pose, matrix, half, 0, back, 1, v1, light, color);
        vertex(consumer, pose, matrix, -half, 0, back, 0, v1, light, color);
        vertex(consumer, pose, matrix, -half, SIZE, back, 0, v0, light, color);
        // Its pixels' edges between them, black.
        int black = color & 0xFF000000;
        float px = SIZE / PX;
        for (int py = 0; py < PX; py++) {
            for (int pxi = 0; pxi < PX; pxi++) {
                if (!opaque(mask, frame, pxi, py)) {
                    continue;
                }
                boolean up = !opaque(mask, frame, pxi, py - 1), down = !opaque(mask, frame, pxi, py + 1);
                boolean left = !opaque(mask, frame, pxi - 1, py), right = !opaque(mask, frame, pxi + 1, py);
                if (!up && !down && !left && !right) {
                    continue;
                }
                float x0 = -half + pxi * px, x1 = x0 + px, y1 = SIZE - py * px, y0 = y1 - px;
                float u = (pxi + 0.5F) / PX, v = (frame * PX + py + 0.5F) / (PX * frames);
                if (up) side(consumer, pose, matrix, x0, y1, back, x0, y1, front, x1, y1, front, x1, y1, back, u, v, light, black);
                if (down) side(consumer, pose, matrix, x0, y0, front, x0, y0, back, x1, y0, back, x1, y0, front, u, v, light, black);
                if (left) side(consumer, pose, matrix, x0, y1, back, x0, y0, back, x0, y0, front, x0, y1, front, u, v, light, black);
                if (right) side(consumer, pose, matrix, x1, y1, front, x1, y0, front, x1, y0, back, x1, y1, back, u, v, light, black);
            }
        }
        pose.popPose();
    }

    private static boolean opaque(boolean[] mask, int frame, int x, int y) {
        return x >= 0 && y >= 0 && x < PX && y < PX && mask[(frame * PX + y) * PX + x];
    }

    private static void side(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float u, float v, int light, int color) {
        vertex(consumer, pose, matrix, ax, ay, az, u, v, light, color);
        vertex(consumer, pose, matrix, bx, by, bz, u, v, light, color);
        vertex(consumer, pose, matrix, cx, cy, cz, u, v, light, color);
        vertex(consumer, pose, matrix, dx, dy, dz, u, v, light, color);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, float u, float v,
                               int light, int color) {
        consumer.addVertex(matrix, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose.last(), 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(ImportantItemEntity entity) {
        PocketItem item = entity.item();
        return texture(item == null ? PocketItem.REMOTE_EXECUTOR : item);
    }
}
