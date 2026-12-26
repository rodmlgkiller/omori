package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.glitch.VoxelSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * OMORI's own drawing of a watermelon (tools/melon/MelonSprites: green, the item; blue, the CHARM; whole or broken open)
 * made solid (VoxelSprite), turned to whoever looks. As big as the block's melon at the same size.
 */
final class MelonSprite {

    /** A pixel of the drawing in blocks, at size 1: its 28 rows as high as the block's melon with its stalk. */
    private static final float PIXEL = 0.75F / 16;

    private record Made(VoxelSprite mesh, ResourceLocation texture) {
    }

    private static final Map<String, Made> MADE = new HashMap<>();

    private MelonSprite() {
    }

    private static Made made(boolean charm, boolean broken) {
        String name = (charm ? "charm" : "melon") + (broken ? "_broken" : "");
        return MADE.computeIfAbsent(name, n -> {
            ResourceLocation from = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/melon/" + n + ".png");
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(from); NativeImage image = NativeImage.read(in)) {
                VoxelSprite mesh = broken ? VoxelSprite.of(image, 5, 4, 3) : VoxelSprite.of(image, 10, 10, 5);
                ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "melon_solid/" + n);
                Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(mesh.atlas));
                return new Made(mesh, texture);
            } catch (IOException e) {
                throw new IllegalStateException("No drawing " + from, e);
            }
        });
    }

    static void clear() {
        MADE.values().forEach(m -> Minecraft.getInstance().getTextureManager().release(m.texture));
        MADE.clear();
    }

    /**
     * One, its middle where the pose is (which is as the entity's: from the camera's eye, not turned with it), {@code size}
     * as the block's, leaning {@code tip} degrees.
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, boolean charm, boolean broken, float size, float tip, int colour) {
        Made made = made(charm, broken);
        Matrix4f m = pose.last().pose();
        // (Where it is from the camera, how big the pose draws things there; turned to the camera from that.)
        float x = m.m30(), y = m.m31(), z = m.m32(), grown = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
        float scale = PIXEL * size * grown;
        PoseStack to = new PoseStack();
        to.translate(x, y, z);
        to.mulPose(com.mojang.math.Axis.YP.rotation((float) Mth.atan2(x, z)));
        to.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(tip));
        to.scale(scale, scale, scale);
        to.translate(0, -made.mesh.height / 2F, 0);
        made.mesh.render(to, buffers.getBuffer(RenderType.entityCutoutNoCull(made.texture)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
    }
}
