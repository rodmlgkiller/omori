package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.OmoriAvatar;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * How omori players look (OmoriAvatar): OMORI's skin, or a copy of their own skin in black and white or in grays (the
 * skin's texture read back from the GPU once it is there, each pixel turned, kept as a texture of its own).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class AvatarSkins {

    private static final Logger LOGGER = LogUtils.getLogger();
    /** OMORI's own skin (slim arms: its body type is forced with it). */
    private static final ResourceLocation OMORI = OmoriSprites.rl("textures/entity/omori_skin.png");
    /** (Skin texture, avatar) -> its copy. */
    private static final Map<String, ResourceLocation> COPIES = new HashMap<>();
    /** Skins not ready yet (still downloading): tried again a bit later. */
    private static final Map<ResourceLocation, Long> NOT_READY = new HashMap<>();
    private static final long RETRY_MS = 500;
    /** Brightness (0-255) from which a pixel is white in black and white. */
    private static final float THRESHOLD = 128;

    private static final ResourceLocation STRANGER = OmoriSprites.rl("textures/entity/stranger_skin.png");
    /** ...its head broken open (tools/stranger/BrokenArt; the hole itself is its model's: client/StrangerWounds). */
    private static final ResourceLocation STRANGER_BROKEN = OmoriSprites.rl("textures/entity/stranger_skin_broken.png");

    private AvatarSkins() {
    }

    /**
     * STRANGER's skin (headspace/StrangerPlayer): the user's, its colours a tenth of what they were, a fifth as bright
     * (tools/stranger/SkinArt), with their arms 3 pixels wide.
     */
    public static PlayerSkin stranger(boolean broken) {
        return new PlayerSkin(broken ? STRANGER_BROKEN : STRANGER, null, null, null, PlayerSkin.Model.SLIM, true);
    }

    public static PlayerSkin of(Player player, PlayerSkin skin) {
        return of(player.getData(ModAttachments.AVATAR), skin);
    }

    /** {@code skin} as an OMORI player with {@code avatar} looks. */
    public static PlayerSkin of(OmoriAvatar avatar, PlayerSkin skin) {
        if (avatar == OmoriAvatar.OMORI) {
            return new PlayerSkin(OMORI, null, skin.capeTexture(), skin.elytraTexture(), PlayerSkin.Model.SLIM, skin.secure());
        }
        ResourceLocation copy = copy(skin.texture(), avatar);
        return copy == skin.texture() ? skin
                : new PlayerSkin(copy, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
    }

    /** {@code skin} with its colours inverted (SuccumbBlink). */
    public static PlayerSkin inverted(PlayerSkin skin) {
        ResourceLocation copy = copy(skin.texture(), "inverted", AvatarSkins::invert);
        return copy == skin.texture() ? skin
                : new PlayerSkin(copy, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
    }

    /** {@code skin} as OMORI?'s (twoside/MirrorOmori): a fifth greyer, cracked all over as a mirror is. */
    public static PlayerSkin cracked(PlayerSkin skin) {
        ResourceLocation copy = copyOf(skin.texture(), "cracked", com.omori.omorimod.client.twoside.CrackedSkin::of);
        return copy == skin.texture() ? skin
                : new PlayerSkin(copy, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
    }

    /**
     * {@code skin} full of holes and burnt round them (client/stranger/HoledSkin): the shell that comes through its door
     * after STRANGER's last stand.
     */
    public static PlayerSkin holed(PlayerSkin skin) {
        boolean slim = skin.model() == PlayerSkin.Model.SLIM;
        ResourceLocation copy = copyOf(skin.texture(), slim ? "holed_slim" : "holed", image -> com.omori.omorimod.client.stranger.HoledSkin.of(image, slim));
        return copy == skin.texture() ? skin
                : new PlayerSkin(copy, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
    }

    private static ResourceLocation copy(ResourceLocation skin, OmoriAvatar avatar) {
        return copy(skin, avatar.getSerializedName(), image -> turn(image, avatar));
    }

    private static ResourceLocation copy(ResourceLocation skin, String name, java.util.function.Consumer<NativeImage> turn) {
        return copyOf(skin, name, image -> {
            turn.accept(image);
            return image;
        });
    }

    private static ResourceLocation copyOf(ResourceLocation skin, String name, java.util.function.UnaryOperator<NativeImage> turn) {
        String key = skin + "/" + name;
        ResourceLocation copy = COPIES.get(key);
        if (copy != null) {
            return copy;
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
            image = turn.apply(image);
            copy = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, name + "_skin/" + skin.getNamespace() + "/" + skin.getPath());
            Minecraft.getInstance().getTextureManager().register(copy, new DynamicTexture(image));
            COPIES.put(key, copy);
            NOT_READY.remove(skin);
            return copy;
        } catch (RuntimeException e) {
            LOGGER.warn("Couldn't make a {} copy of skin {}", name, skin, e);
            COPIES.put(key, skin);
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

    /** Each pixel to its gray (same brightness), or to black or white by it. */
    private static void turn(NativeImage image, OmoriAvatar avatar) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                // ABGR.
                int pixel = image.getPixelRGBA(x, y);
                int r = pixel & 0xFF, g = pixel >> 8 & 0xFF, b = pixel >> 16 & 0xFF;
                float brightness = 0.299F * r + 0.587F * g + 0.114F * b;
                int value = avatar == OmoriAvatar.MONOCHROME ? (brightness < THRESHOLD ? 0 : 0xFF) : Math.round(brightness);
                image.setPixelRGBA(x, y, pixel & 0xFF000000 | value << 16 | value << 8 | value);
            }
        }
    }

    /** Each pixel's colour inverted (its transparency as it was). */
    private static void invert(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getPixelRGBA(x, y);
                image.setPixelRGBA(x, y, pixel & 0xFF000000 | ~pixel & 0x00FFFFFF);
            }
        }
    }

    /** The copies go with the world (other skins next time). */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        COPIES.forEach((key, copy) -> {
            if (!key.startsWith(copy + "/")) {
                Minecraft.getInstance().getTextureManager().release(copy);
            }
        });
        COPIES.clear();
        NOT_READY.clear();
    }
}
