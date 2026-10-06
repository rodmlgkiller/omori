package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Black and white copies of player skins (for omori players): the skin's own texture read back from the GPU once it is
 * there, each pixel turned to its gray (same brightness), kept as a texture of its own.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class GraySkins {

    private static final Logger LOGGER = LogUtils.getLogger();
    /** Skin texture -> its gray copy. */
    private static final Map<ResourceLocation, ResourceLocation> GRAY = new HashMap<>();
    /** Skins not ready yet (still downloading): tried again a bit later. */
    private static final Map<ResourceLocation, Long> NOT_READY = new HashMap<>();
    private static final long RETRY_MS = 500;

    private GraySkins() {
    }

    public static PlayerSkin gray(PlayerSkin skin) {
        ResourceLocation gray = gray(skin.texture());
        return gray == skin.texture() ? skin
                : new PlayerSkin(gray, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
    }

    private static ResourceLocation gray(ResourceLocation skin) {
        ResourceLocation gray = GRAY.get(skin);
        if (gray != null) {
            return gray;
        }
        // Read back on the render thread only, and not every frame while a skin is still on its way.
        Long tried = NOT_READY.get(skin);
        if (!RenderSystem.isOnRenderThread() || tried != null && Util.getMillis() - tried < RETRY_MS) {
            return skin;
        }
        try {
            NativeImage image = read(skin);
            if (image == null) {
                NOT_READY.put(skin, Util.getMillis());
                return skin;
            }
            toGray(image);
            gray = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                    "gray_skin/" + skin.getNamespace() + "/" + skin.getPath());
            Minecraft.getInstance().getTextureManager().register(gray, new DynamicTexture(image));
            GRAY.put(skin, gray);
            NOT_READY.remove(skin);
            return gray;
        } catch (RuntimeException e) {
            LOGGER.warn("Couldn't make a gray copy of skin {}", skin, e);
            GRAY.put(skin, skin);
            return skin;
        }
    }

    /** The skin's pixels as they are on the GPU, or null while it isn't there yet (nothing drawn in it). */
    private static NativeImage read(ResourceLocation skin) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(skin);
        RenderSystem.bindTexture(texture.getId());
        int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0) {
            return null;
        }
        NativeImage image = new NativeImage(width, height, false);
        image.downloadTexture(0, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((image.getPixelRGBA(x, y) >>> 24) != 0) {
                    return image;
                }
            }
        }
        image.close();
        return null;
    }

    private static void toGray(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                // ABGR.
                int pixel = image.getPixelRGBA(x, y);
                int r = pixel & 0xFF, g = pixel >> 8 & 0xFF, b = pixel >> 16 & 0xFF;
                int gray = Math.round(0.299F * r + 0.587F * g + 0.114F * b);
                image.setPixelRGBA(x, y, pixel & 0xFF000000 | gray << 16 | gray << 8 | gray);
            }
        }
    }

    /** The gray copies go with the world (other skins next time). */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GRAY.forEach((skin, gray) -> {
            if (gray != skin) {
                Minecraft.getInstance().getTextureManager().release(gray);
            }
        });
        GRAY.clear();
        NOT_READY.clear();
    }
}
