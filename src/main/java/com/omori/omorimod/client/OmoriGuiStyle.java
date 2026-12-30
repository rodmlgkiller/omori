package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.mixin.client.TextureAtlasAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The pictures of every screen (how the screens are laid out: OmoriWindows) in the style of OMORI's menu
 * (OmoriMenuScreen: black windows with a white edge, white words) while the
 * player is an OMORI (OmoriClientConfig.omoriGuis): Minecraft's container screens (and other mods' in its style), the
 * recipe book, the advancements' window, buttons, sliders, text fields, checkboxes, the hotbar, tooltips. What they
 * draw is drawn from OMORI versions of their pictures (GuiGraphicsMixin, OmoriGuiColors), made from the ones loaded,
 * whatever the resource pack: the containers' textures (textures/gui/container/..., the recipe book's, the
 * advancements' window) and the GUI sprites (the gui atlas's container/, recipe_book/, widget/, hud/hotbar...).
 * OMORI's hand by the button pointed at; Minecraft's dark grey words on those windows white (GuiGraphicsMixin),
 * tooltips black with a white edge. OMORI's own screens are already in it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriGuiStyle {

    private static final Logger LOGGER = LogUtils.getLogger();
    public static final ResourceLocation GUI_ATLAS = ResourceLocation.withDefaultNamespace("textures/atlas/gui.png");
    private static final ResourceLocation GUI_ATLAS_OMORI = OmoriSprites.rl("gui_style/atlas/gui.png");
    /** The textures drawn again (their paths' start), and the gui atlas's sprites (their names' start). */
    private static final String[] TEXTURES = {"textures/gui/container/", "textures/gui/recipe_book.png", "textures/gui/advancements/window.png"};
    private static final String[] SPRITES = {"container/", "recipe_book/", "widget/", "hud/hotbar", "advancements/tab_"};
    /** Minecraft's words written dark grey on its light grey windows. */
    private static final int LABEL = 0x404040;
    /** OMORI's hand by the button pointed at: how big (of its own size), how far left of it; buttons narrower get none. */
    private static final float HAND_SCALE = 0.6F;
    private static final int HAND_GAP = 3, HAND_MIN_WIDTH = 40;
    /** Over the buttons, under the tooltips (z 400). */
    private static final int HAND_Z = 100;

    /** The textures made (the loaded one -> OMORI's; the same if it isn't in Minecraft's style). */
    private static final Map<ResourceLocation, ResourceLocation> MADE = new HashMap<>();
    /** The containers' textures without their windows (OmoriWindows draws those), and where what is left begins. */
    private record Clear(ResourceLocation made, int top, boolean[] rows) {
    }

    private static final Map<ResourceLocation, Clear> CLEAR = new HashMap<>();
    /** The atlas's sprites its OMORI version was made from (a new map each time it is put together again). */
    private static Object atlasFrom;
    private static boolean atlasMade;
    /** Whether the screen drawn now has drawn a window of OMORI's (its words then white). */
    private static boolean windowDrawn;

    private OmoriGuiStyle() {
    }

    /** Whether the screens are in OMORI's style now. */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && OmoriClientConfig.OMORI_GUIS.get() && OmoriUnmask.looksOmori(mc.player);
    }

    /** GuiGraphicsMixin: what a picture drawn on the screen is drawn from. */
    public static ResourceLocation texture(ResourceLocation texture) {
        if (!active() || !RenderSystem.isOnRenderThread()) {
            return texture;
        }
        if (texture.equals(GUI_ATLAS)) {
            return atlas();
        }
        if (texture.getNamespace().equals(OmoriMod.MOD_ID) || !starts(texture.getPath(), TEXTURES)) {
            return texture;
        }
        if (OmoriWindows.overWindows() && texture.getPath().startsWith(TEXTURES[0])) {
            Clear clear = CLEAR.computeIfAbsent(texture, OmoriGuiStyle::makeClear);
            OmoriWindows.seen(clear.top(), clear.rows());
            windowDrawn |= clear.top() >= 0;
            return clear.made();
        }
        ResourceLocation made = MADE.computeIfAbsent(texture, OmoriGuiStyle::make);
        if (made != texture) {
            windowDrawn = true;
        }
        return made;
    }

    /** GuiGraphicsMixin: the colour words are written in (Minecraft's dark grey ones, on a window of OMORI's, white). */
    public static int color(int color) {
        return (color & 0xFFFFFF) == LABEL && windowDrawn && Minecraft.getInstance().screen != null && active() ? color | 0xFFFFFF : color;
    }

    private static boolean starts(String path, String[] starts) {
        for (String start : starts) {
            if (path.startsWith(start)) return true;
        }
        return false;
    }

    /** A container's texture drawn again (the one loaded), if it is in Minecraft's style. */
    private static ResourceLocation make(ResourceLocation texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture)) {
            NativeImage image = NativeImage.read(in);
            int w = image.getWidth(), h = image.getHeight();
            int[] px = pixels(image, 0, 0, w, h);
            if (!OmoriGuiColors.texture(px, w, h)) {
                image.close();
                return texture;
            }
            put(image, px, 0, 0, w, h);
            ResourceLocation made = OmoriSprites.rl("gui_style/" + texture.getNamespace() + "/" + texture.getPath());
            // Registering it again (after a reload) closes the one made before.
            Minecraft.getInstance().getTextureManager().register(made, new DynamicTexture(image));
            return made;
        } catch (Exception e) {
            LOGGER.warn("OMORI's screens: couldn't draw {} again", texture, e);
            return texture;
        }
    }

    /** A container's texture with nothing but its slots and drawings, if it is in Minecraft's style. */
    private static Clear makeClear(ResourceLocation texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture)) {
            NativeImage image = NativeImage.read(in);
            int w = image.getWidth(), h = image.getHeight();
            int[] px = pixels(image, 0, 0, w, h);
            if (!OmoriGuiColors.clear(px, w, h)) {
                image.close();
                return new Clear(texture, -1, new boolean[0]);
            }
            put(image, px, 0, 0, w, h);
            // Which of its rows have something drawn (within a container's width), and the first.
            boolean[] rows = new boolean[h];
            int top = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < Math.min(w, 176); x++) rows[y] |= px[y * w + x] >>> 24 != 0;
                if (rows[y] && top < 0) top = y;
            }
            ResourceLocation made = OmoriSprites.rl("gui_clear/" + texture.getNamespace() + "/" + texture.getPath());
            Minecraft.getInstance().getTextureManager().register(made, new DynamicTexture(image));
            return new Clear(made, Math.max(0, top), rows);
        } catch (Exception e) {
            LOGGER.warn("OMORI's screens: couldn't clear {}", texture, e);
            return new Clear(texture, -1, new boolean[0]);
        }
    }

    /** The GUI sprites' atlas's OMORI version (made again whenever the atlas is put together again). */
    private static ResourceLocation atlas() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (!(textures.getTexture(GUI_ATLAS) instanceof TextureAtlas atlas)) {
            return GUI_ATLAS;
        }
        Map<ResourceLocation, TextureAtlasSprite> sprites = ((TextureAtlasAccessor) atlas).omori$sprites();
        if (sprites != atlasFrom) {
            atlasFrom = sprites;
            atlasMade = makeAtlas(textures, atlas, sprites);
        }
        return atlasMade ? GUI_ATLAS_OMORI : GUI_ATLAS;
    }

    private static boolean makeAtlas(TextureManager textures, TextureAtlas atlas, Map<ResourceLocation, TextureAtlasSprite> sprites) {
        try {
            RenderSystem.bindTexture(atlas.getId());
            int w = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int h = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            NativeImage image = new NativeImage(w, h, false);
            image.downloadTexture(0, false);
            // The sprites as loaded first (one pointed at is drawn from the one that isn't).
            Map<ResourceLocation, int[]> loaded = new HashMap<>();
            for (Map.Entry<ResourceLocation, TextureAtlasSprite> e : sprites.entrySet()) {
                if (e.getKey().getNamespace().equals(OmoriMod.MOD_ID) || !starts(e.getKey().getPath(), SPRITES)) continue;
                TextureAtlasSprite sprite = e.getValue();
                loaded.put(e.getKey(), pixels(image, sprite.getX(), sprite.getY(), sprite.contents().width(), sprite.contents().height()));
            }
            for (Map.Entry<ResourceLocation, int[]> e : loaded.entrySet()) {
                ResourceLocation id = e.getKey();
                TextureAtlasSprite sprite = sprites.get(id);
                int sw = sprite.contents().width(), sh = sprite.contents().height();
                int[] px = e.getValue().clone();
                if (OmoriGuiColors.sprite(id.getPath(), px, sw, sh, other -> loaded.get(id.withPath(other)))) {
                    put(image, px, sprite.getX(), sprite.getY(), sw, sh);
                }
            }
            // Registering it again closes the one made before.
            textures.register(GUI_ATLAS_OMORI, new DynamicTexture(image));
            return true;
        } catch (Exception e) {
            LOGGER.warn("OMORI's screens: couldn't draw the GUI sprites again", e);
            return false;
        }
    }

    /** A part of a picture's pixels, ARGB (NativeImage's are ABGR). */
    private static int[] pixels(NativeImage image, int x0, int y0, int w, int h) {
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int abgr = image.getPixelRGBA(x0 + x, y0 + y);
                px[y * w + x] = abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
            }
        }
        return px;
    }

    private static void put(NativeImage image, int[] px, int x0, int y0, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = px[y * w + x];
                image.setPixelRGBA(x0 + x, y0 + y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
            }
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        windowDrawn = false;
    }

    /** OMORI's hand by the button pointed at (or chosen with the keys), as in OMORI's menus; the ones in lists too. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (active() && !(event.getScreen() instanceof OmoriMenuScreen)) {
            hands(event.getGuiGraphics(), event.getScreen().children(), event.getMouseX(), event.getMouseY(), 0);
        }
    }

    private static void hands(GuiGraphics graphics, List<? extends GuiEventListener> children, int mouseX, int mouseY, int depth) {
        for (GuiEventListener child : children) {
            if (child instanceof AbstractButton button) {
                // (The pause menu's have theirs in their row.)
                if (OmoriWindows.row(button)) continue;
                if (button.visible && button.active && button.getWidth() >= HAND_MIN_WIDTH
                        && (button.isFocused() || button.isMouseOver(mouseX, mouseY))) {
                    graphics.pose().pushPose();
                    graphics.pose().translate(button.getX() - OmoriMenuScreen.HAND_W * HAND_SCALE - HAND_GAP,
                            button.getY() + (button.getHeight() - OmoriMenuScreen.HAND_H * HAND_SCALE) / 2F, HAND_Z);
                    graphics.pose().scale(HAND_SCALE, HAND_SCALE, 1);
                    OmoriMenuScreen.hand(graphics, 0, 0, true);
                    graphics.pose().popPose();
                }
            } else if (child instanceof ContainerEventHandler container && depth < 4) {
                hands(graphics, container.children(), mouseX, mouseY, depth + 1);
            }
        }
    }

    /** Tooltips black with a white edge. */
    @SubscribeEvent
    public static void onTooltipColor(RenderTooltipEvent.Color event) {
        if (active()) {
            event.setBackground(OmoriGuiColors.BLACK);
            event.setBorderStart(OmoriGuiColors.WHITE);
            event.setBorderEnd(OmoriGuiColors.WHITE);
        }
    }

    /** Resources loaded again (another resource pack): the containers' textures made again as they are used. */
    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Reload {

        private Reload() {
        }

        @SubscribeEvent
        public static void onRegister(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> {
                MADE.clear();
                CLEAR.clear();
                OmoriWindows.forget();
            });
        }
    }
}
