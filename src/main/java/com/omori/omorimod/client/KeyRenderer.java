package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.hangman.KeyEntity;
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

/**
 * A HANGMAN KEY: OMORI's BLACKLETTERS sprite, standing upright and turned towards the camera, stepping through its 3
 * frames like the KEYS on OMORI's maps, a pixel deep (its edges black). Drawn only for omori players that haven't picked it up (KeyEntity.clientSees);
 * no shadow, no name.
 */
public class KeyRenderer extends EntityRenderer<KeyEntity> {

    /** One block wide: OMORI's 32 px KEY on its 32 px tile. */
    private static final float SIZE = 1;
    /** One of its pixels deep. */
    private static final float DEPTH = SIZE / KeySprites.SIZE;
    /** Which of the KEYS' drawings' pixels are there (read once). */
    private static boolean[] mask;

    public KeyRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public void render(KeyEntity key, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // (STRANGER's, in its church: drawn with what hangs there, clear of the church's dark.)
        if (!KeyEntity.clientSees.test(key) || com.omori.omorimod.client.stranger.HungTalk.draws(key)) {
            return;
        }
        // A KEY already picked up (only seen in creative): half transparent.
        boolean owned = HangmanClient.owned(key);
        draw(key.letter(), owned ? 0x80FFFFFF : 0xFFFFFFFF, light, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(key.getPosition(partialTick)), 0,
                pose, buffers.getBuffer(owned ? RenderType.entityTranslucent(KeySprites.MAP) : RenderType.entityCutoutNoCull(KeySprites.MAP)));
    }

    /** One with a light of its own (client/stranger/HungTalk), its foot at the pose: turned over by {@code turn} (radians) about its middle. */
    public static void bright(char letter, boolean owned, Vec3 toCamera, float turn, PoseStack pose, MultiBufferSource buffers) {
        draw(letter, owned ? 0x80FFFFFF : 0xFFFFFFFF, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, toCamera, turn, pose,
                buffers.getBuffer(owned ? BrightTypes.fading(KeySprites.MAP) : BrightTypes.bright(KeySprites.MAP)));
    }

    private static void draw(char letter, int color, int light, Vec3 toCamera, float turn, PoseStack pose, VertexConsumer consumer) {
        int[] uv = KeySprites.mapFrame(letter, KeySprites.steppingFrame(Util.getMillis()));
        float u0 = uv[0] / (float) KeySprites.MAP_W, u1 = (uv[0] + KeySprites.SIZE) / (float) KeySprites.MAP_W;
        float v0 = uv[1] / (float) KeySprites.MAP_H, v1 = (uv[1] + KeySprites.SIZE) / (float) KeySprites.MAP_H;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        if (turn != 0) {
            pose.rotateAround(Axis.ZP.rotation(turn), 0, SIZE / 2, 0);
        }
        Matrix4f matrix = pose.last().pose();
        float half = SIZE / 2, front = DEPTH / 2, back = -DEPTH / 2;
        // Its picture in front and behind, a pixel apart.
        vertex(consumer, pose, matrix, -half, SIZE, front, u0, v0, light, color);
        vertex(consumer, pose, matrix, -half, 0, front, u0, v1, light, color);
        vertex(consumer, pose, matrix, half, 0, front, u1, v1, light, color);
        vertex(consumer, pose, matrix, half, SIZE, front, u1, v0, light, color);
        vertex(consumer, pose, matrix, half, SIZE, back, u1, v0, light, color);
        vertex(consumer, pose, matrix, half, 0, back, u1, v1, light, color);
        vertex(consumer, pose, matrix, -half, 0, back, u0, v1, light, color);
        vertex(consumer, pose, matrix, -half, SIZE, back, u0, v0, light, color);
        // Its pixels' edges between them, black (like the Vast Forest's trees').
        if (mask == null) {
            mask = HeadspaceAnchorRenderer.readMask(KeySprites.MAP, KeySprites.MAP_W, KeySprites.MAP_H);
        }
        int black = color & 0xFF000000;
        float px = SIZE / KeySprites.SIZE;
        for (int py = 0; py < KeySprites.SIZE; py++) {
            for (int pxi = 0; pxi < KeySprites.SIZE; pxi++) {
                if (!opaque(uv, pxi, py)) continue;
                boolean up = !opaque(uv, pxi, py - 1), down = !opaque(uv, pxi, py + 1);
                boolean left = !opaque(uv, pxi - 1, py), right = !opaque(uv, pxi + 1, py);
                if (!up && !down && !left && !right) continue;
                float x0 = -half + pxi * px, x1 = x0 + px, y1 = SIZE - py * px, y0 = y1 - px;
                float u = (uv[0] + pxi + 0.5F) / KeySprites.MAP_W, v = (uv[1] + py + 0.5F) / KeySprites.MAP_H;
                if (up) side(consumer, pose, matrix, x0, y1, back, x0, y1, front, x1, y1, front, x1, y1, back, u, v, light, black);
                if (down) side(consumer, pose, matrix, x0, y0, front, x0, y0, back, x1, y0, back, x1, y0, front, u, v, light, black);
                if (left) side(consumer, pose, matrix, x0, y1, back, x0, y0, back, x0, y0, front, x0, y1, front, u, v, light, black);
                if (right) side(consumer, pose, matrix, x1, y1, front, x1, y0, front, x1, y0, back, x1, y1, back, u, v, light, black);
            }
        }
        pose.popPose();
    }

    /** Whether the KEY's pixel (x, y) of its drawing at uv is there. */
    private static boolean opaque(int[] uv, int x, int y) {
        return x >= 0 && y >= 0 && x < KeySprites.SIZE && y < KeySprites.SIZE && mask[(uv[1] + y) * KeySprites.MAP_W + uv[0] + x];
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
    public ResourceLocation getTextureLocation(KeyEntity key) {
        return KeySprites.MAP;
    }
}
