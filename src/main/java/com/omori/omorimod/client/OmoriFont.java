package com.omori.omorimod.client;

import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The OMORI font (assets/omori/font/omori.json). While the local player has the omori class it replaces the default
 * font everywhere (see FontMixin); characters it lacks (accents, ñ...) fall back to the vanilla glyphs.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriFont {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori");
    /** Same font rasterized at 1 pixel per unit: the stronger pixel look of the heart / juice bar numbers. */
    public static final ResourceLocation BARS_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_bars");
    /** Same font rasterized finer for the OMORI menu, where text is bigger: the thin strokes of P, F... survive. */
    public static final ResourceLocation MENU_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_menu");
    /**
     * OMORI's other font (OMORI_GAME.ttf, its "\fn<OMORI_GAME>"), as finely as MENU_ID: what STRANGER says is written in
     * it (OMORI's bs_basils_shadow.yaml; the user, 2026-12-20: "la fuente de texto de stranger sera la misma que la de el
     * juego").
     */
    public static final ResourceLocation STRANGER_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_stranger");

    /** Updated once per tick: the font is looked up per glyph, so this must stay a plain field read. */
    private static volatile boolean replacingDefault;

    private OmoriFont() {
    }

    public static boolean replaces(ResourceLocation font) {
        return replacingDefault && Style.DEFAULT_FONT.equals(font);
    }

    /** OMORI draws its text without drop shadows, so while the font replaces the default no text gets one. */
    public static boolean dropShadow(boolean dropShadow) {
        return dropShadow && !replacingDefault;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        replacingDefault = mc.player != null && OmoriClientConfig.USE_OMORI_FONT.get()
                && ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI);
    }
}
