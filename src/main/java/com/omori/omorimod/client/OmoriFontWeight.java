package com.omori.omorimod.client;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Matrix;
import org.lwjgl.util.freetype.FreeType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Glyph shape fixes for the OMORI font, applied to the outline before FreeType rasterizes it, so the result stays on
 * the font's pixel grid. Used by the TrueType mixins for both measuring and drawing, so the sizes always match.
 * <ul>
 *     <li>Real bold: the outline is thickened (FreeType's synthetic emboldening). Minecraft's own bold instead draws
 *     the glyph twice, 1 unit apart, which on thin strokes just looks like a doubled copy.</li>
 *     <li>"/" is shrunk to the height of the digits, like in OMORI (the font's slash sticks out above them).</li>
 * </ul>
 */
public final class OmoriFontWeight {

    /** Family name inside omori_game.ttf. */
    private static final String OMORI_FAMILY = "OMORI_GAME";
    /** Outline growth as a share of the em size; FreeType's own synthetic bold uses 1/24. */
    private static final double STRENGTH_PER_EM = 1.0 / 18;
    /** omori_game.ttf: "/" is 55 units tall against 43 for the digits; scaled around the baseline. */
    private static final double SLASH_SCALE = 43.0 / 55;
    private static final long FIXED_ONE = 0x10000;

    private static final Map<Long, Boolean> OMORI_FACES = new ConcurrentHashMap<>();

    private OmoriFontWeight() {
    }

    public static boolean isOmoriFace(FT_Face face) {
        return OMORI_FACES.computeIfAbsent(face.address(), address -> OMORI_FAMILY.equals(face.family_nameString()));
    }

    /**
     * Replaces Minecraft's FT_Load_Glyph for the OMORI font: loads the outline of glyph {@code index}, reshapes it and
     * renders it, so the slot holds both the final metrics and the bitmap. Returns a FreeType error code.
     */
    public static int loadEmboldened(FT_Face face, int index) {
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

        // 26.6 pixels: em size in pixels * 64.
        long emPixels = FreeType.FT_MulFix(face.units_per_EM(), face.size().metrics().y_scale());
        long strength = Math.round(emPixels * STRENGTH_PER_EM);
        error = FreeType.FT_Outline_EmboldenXY(slot.outline(), strength, strength);
        if (error != 0) {
            return error;
        }
        // The outline grew by `strength` horizontally, so the glyph takes that much more room.
        slot.advance().x(slot.advance().x() + strength);
        return FreeType.FT_Render_Glyph(slot, FreeType.FT_RENDER_MODE_NORMAL);
    }
}
