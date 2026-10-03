package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Matrix;
import org.lwjgl.util.freetype.FreeType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Glyph shape fixes for the OMORI font files, applied to the outline before FreeType rasterizes it, so the result
 * stays on the font's pixel grid. Used by the TrueType mixins for both measuring and drawing, so the sizes always match.
 * <ul>
 *     <li>"/" is shrunk to the height of the digits, like in OMORI (the font's slash sticks out above them).</li>
 *     <li>Only in {@link #BOLD_FILE} (bar numbers): real bold, the outline is thickened (FreeType's synthetic
 *     emboldening). Minecraft's own bold instead draws the glyph twice, 1 unit apart, which looks like a doubled copy.</li>
 * </ul>
 */
public final class OmoriFontWeight {

    private static final ResourceLocation REGULAR_FILE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_game.ttf");
    /** A copy of omori_game.ttf, so its faces can be told apart from the regular ones (font omori:omori_bars). */
    private static final ResourceLocation BOLD_FILE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "omori_game_bars.ttf");
    /** Outline growth as a share of the em size; FreeType's own synthetic bold uses 1/24. */
    private static final double STRENGTH_PER_EM = 1.0 / 18;
    /** omori_game.ttf: "/" is 55 units tall against 43 for the digits; scaled around the baseline. */
    private static final double SLASH_SCALE = 43.0 / 55;
    private static final long FIXED_ONE = 0x10000;

    private enum Weight { REGULAR, BOLD }

    /** FT_Face address -> weight, for the faces loaded from the OMORI font files. */
    private static final Map<Long, Weight> OMORI_FACES = new ConcurrentHashMap<>();

    private OmoriFontWeight() {
    }

    /** Called when a TTF font provider is created (also on every resource reload, with new faces). */
    public static void registerFace(FT_Face face, ResourceLocation file) {
        if (BOLD_FILE.equals(file)) {
            OMORI_FACES.put(face.address(), Weight.BOLD);
        } else if (REGULAR_FILE.equals(file)) {
            OMORI_FACES.put(face.address(), Weight.REGULAR);
        } else {
            // A freed face's address can be reused by another font.
            OMORI_FACES.remove(face.address());
        }
    }

    public static boolean isOmoriFace(FT_Face face) {
        return OMORI_FACES.containsKey(face.address());
    }

    /**
     * Replaces Minecraft's FT_Load_Glyph for the OMORI font: loads the outline of glyph {@code index}, reshapes it and
     * renders it, so the slot holds both the final metrics and the bitmap. Returns a FreeType error code.
     */
    public static int loadReshaped(FT_Face face, int index) {
        int error = FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_NO_BITMAP);
        if (error != 0) {
            return error;
        }
        FT_GlyphSlot slot = face.glyph();

        if (index == FreeType.FT_Get_Char_Index(face, '/')) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                long scale = Math.round(FIXED_ONE * SLASH_SCALE);
                FreeType.FT_Outline_Transform(slot.outline(), FT_Matrix.calloc(stack).xx(scale).yy(scale));
            }
            slot.advance().x(Math.round(slot.advance().x() * SLASH_SCALE));
        }

        if (OMORI_FACES.get(face.address()) == Weight.BOLD) {
            // 26.6 pixels: em size in pixels * 64.
            long emPixels = FreeType.FT_MulFix(face.units_per_EM(), face.size().metrics().y_scale());
            long strength = Math.round(emPixels * STRENGTH_PER_EM);
            error = FreeType.FT_Outline_EmboldenXY(slot.outline(), strength, strength);
            if (error != 0) {
                return error;
            }
            // The outline grew by `strength` horizontally, so the glyph takes that much more room.
            slot.advance().x(slot.advance().x() + strength);
        }
        return FreeType.FT_Render_Glyph(slot, FreeType.FT_RENDER_MODE_NORMAL);
    }
}
