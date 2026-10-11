package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * A picture all round the camera, behind everything (a box whose sides it covers over and over, at the maps' scale of
 * 16 pixels a block): BLACK SPACE's sequences' parallaxes, seen above, around, and below their drawings.
 */
public final class SkyBox {

    /** Half the box's side (blocks). */
    private static final float SIZE = 60;
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();
    private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();

    private SkyBox() {
    }

    /** The picture, pixelsPerBlock its scale, moved along by (du, dv) pictures. */
    public static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, float pixelsPerBlock,
                            float du, float dv) {
        int[] size = SIZES.computeIfAbsent(texture, SkyBox::size);
        RenderType type = TYPES.computeIfAbsent(texture, RedSpaceRenderTypes::sky);
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        float s = SIZE, ru = 2 * s * pixelsPerBlock / size[0], rv = 2 * s * pixelsPerBlock / size[1];
        float u0 = du % 1, v0 = dv % 1, u1 = u0 + ru, v1 = v0 + rv;
        // Each side: its corners from bottom left, going round (seen from inside).
        float[][][] sides = {
                {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}},
                {{s, -s, s}, {-s, -s, s}, {-s, s, s}, {s, s, s}},
                {{-s, -s, s}, {-s, -s, -s}, {-s, s, -s}, {-s, s, s}},
                {{s, -s, -s}, {s, -s, s}, {s, s, s}, {s, s, -s}},
                {{-s, s, -s}, {s, s, -s}, {s, s, s}, {-s, s, s}},
                {{-s, -s, s}, {s, -s, s}, {s, -s, -s}, {-s, -s, -s}}};
        for (float[][] p : sides) {
            c.addVertex(m, p[0][0], p[0][1], p[0][2]).setUv(u0, v1).setColor(0xFFFFFFFF);
            c.addVertex(m, p[1][0], p[1][1], p[1][2]).setUv(u1, v1).setColor(0xFFFFFFFF);
            c.addVertex(m, p[2][0], p[2][1], p[2][2]).setUv(u1, v0).setColor(0xFFFFFFFF);
            c.addVertex(m, p[3][0], p[3][1], p[3][2]).setUv(u0, v0).setColor(0xFFFFFFFF);
        }
        buffers.endBatch(type);
    }

    /** The picture's width and height (pixels), read once from its file. */
    private static int[] size(ResourceLocation texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(in)) {
            return new int[]{image.getWidth(), image.getHeight()};
        } catch (Exception e) {
            return new int[]{512, 512};
        }
    }
}
