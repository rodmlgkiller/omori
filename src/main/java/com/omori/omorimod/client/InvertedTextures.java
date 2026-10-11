package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Textures with their colours turned round (white to black, black to white; transparency kept), made once from the
 * texture's file: BLACK SPACE's room is WHITE SPACE's, inverted.
 */
public final class InvertedTextures {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ResourceLocation, ResourceLocation> MADE = new HashMap<>();

    private InvertedTextures() {
    }

    public static ResourceLocation of(ResourceLocation texture) {
        return MADE.computeIfAbsent(texture, InvertedTextures::make);
    }

    private static ResourceLocation make(ResourceLocation texture) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(texture.getNamespace(), "inverted/" + texture.getPath());
        try (InputStream in = mc.getResourceManager().open(texture)) {
            NativeImage image = NativeImage.read(in);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int c = image.getPixelRGBA(x, y);
                    // (ABGR: the three colours turned round whatever their order.)
                    image.setPixelRGBA(x, y, c & 0xFF000000 | ~c & 0xFFFFFF);
                }
            }
            mc.getTextureManager().register(id, new DynamicTexture(image));
            return id;
        } catch (Exception e) {
            LOGGER.warn("Couldn't invert {}", texture, e);
            return texture;
        }
    }
}
