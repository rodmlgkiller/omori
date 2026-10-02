package com.omori.omorimod.client;

import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FreeType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Real bold for the OMORI font: FreeType thickens each glyph's outline before it is rasterized (what FreeType calls
 * synthetic emboldening). Minecraft's own bold instead draws the glyph twice, 1 unit apart, which on thin strokes just
 * looks like a doubled copy. Used by the TrueType mixins for both measuring and drawing, so the sizes always match.
 */
public final class OmoriFontWeight {

    /** Family name inside omori_game.ttf. */
    private static final String OMORI_FAMILY = "OMORI_GAME";
    /** Outline growth as a share of the em size; FreeType's own synthetic bold uses 1/24. */
    private static final double STRENGTH_PER_EM = 1.0 / 18;

    private static final Map<Long, Boolean> OMORI_FACES = new ConcurrentHashMap<>();

    private OmoriFontWeight() {
    }

    public static boolean isOmoriFace(FT_Face face) {
        return OMORI_FACES.computeIfAbsent(face.address(), address -> OMORI_FAMILY.equals(face.family_nameString()));
    }

    /**
     * Loads glyph {@code index} the way Minecraft asked to (only {@code render} matters: true when a bitmap is wanted,
     * false when only its metrics are), but with the outline emboldened. Returns a FreeType error code.
     */
    public static int loadEmboldened(FT_Face face, int index) {
        int error = FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_NO_BITMAP);
        if (error != 0) {
            return error;
        }
        FT_GlyphSlot slot = face.glyph();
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
