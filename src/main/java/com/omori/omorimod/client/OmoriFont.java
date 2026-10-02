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

    /** Updated once per tick: the font is looked up per glyph, so this must stay a plain field read. */
    private static volatile boolean replacingDefault;

    private OmoriFont() {
    }

    public static boolean replaces(ResourceLocation font) {
        return replacingDefault && Style.DEFAULT_FONT.equals(font);
    }

    /** Text in this font ends up drawn with the OMORI font (asked for explicitly, or replacing the default). */
    public static boolean isOmori(ResourceLocation font) {
        return ID.equals(font) || replaces(font);
    }

    /** OMORI text is always bold: its strokes are too thin at Minecraft's text size otherwise. */
    public static boolean forceBold(boolean bold, Style style) {
        return bold || isOmori(style.getFont());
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
