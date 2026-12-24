package com.omori.omorimod.client.twoside;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * OMORI?'s skin (twoside/MirrorOmori) out of that of the OMORI it is of: its colours a fifth of the way to grey (the user's:
 * "un 20% mas gris"), and cracks across each side of it, light on what is dark and dark on what is light. On twice as many
 * pixels, for the cracks to be thinner than the skin's own; the same every time.
 */
public final class CrackedSkin {

    private static final int FINER = 2;
    private static final float GREYER = 0.2F;
    /** Each part of a player's skin: where its unfolded box begins, and its width, height and depth (skin pixels). */
    private static final int[][] PARTS = {{0, 0, 8, 8, 8}, {32, 0, 8, 8, 8}, {16, 16, 8, 12, 4}, {16, 32, 8, 12, 4}, {40, 16, 3, 12, 4}, {40, 32, 3, 12, 4},
            {32, 48, 3, 12, 4}, {48, 48, 3, 12, 4}, {0, 16, 4, 12, 4}, {0, 32, 4, 12, 4}, {16, 48, 4, 12, 4}, {0, 48, 4, 12, 4}};

    private CrackedSkin() {
    }

    public static NativeImage of(NativeImage skin) {
        int w = skin.getWidth(), h = skin.getHeight();
        NativeImage out = new NativeImage(w * FINER, h * FINER, false);
        for (int y = 0; y < h * FINER; y++) {
            for (int x = 0; x < w * FINER; x++) {
                out.setPixelRGBA(x, y, greyer(skin.getPixelRGBA(x / FINER, y / FINER)));
            }
        }
        skin.close();
        float scale = w * FINER / 64F;
        RandomSource random = RandomSource.create(0x4F4D4F5249L);
        for (int[] part : PARTS) {
            int u = part[0], v = part[1], pw = part[2], ph = part[3], pd = part[4];
            // (Its four sides one after another, as they are round it: a crack goes on from one to the next.)
            web(out, random, u * scale, (v + pd) * scale, (2 * pw + 2 * pd) * scale, ph * scale);
            web(out, random, (u + pd) * scale, v * scale, pw * scale, pd * scale);
        }
        return out;
    }

    private static int greyer(int abgr) {
        int out = abgr & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= Math.round(Mth.lerp(GREYER, abgr >> shift & 0xFF, 128)) << shift;
        }
        return out;
    }

    /** Broken from a place or two on it: lines out from each, bending, branching. */
    private static void web(NativeImage out, RandomSource random, float x0, float y0, float w, float h) {
        int from = Math.max(1, Math.round(w * h / 700));
        for (int i = 0; i < from; i++) {
            float x = x0 + w * (i + 0.25F + 0.5F * random.nextFloat()) / from, y = y0 + h * (0.2F + 0.6F * random.nextFloat());
            float first = random.nextFloat() * Mth.TWO_PI;
            int lines = 3 + random.nextInt(2);
            for (int l = 0; l < lines; l++) {
                line(out, random, x, y, first + Mth.TWO_PI * l / lines + (random.nextFloat() - 0.5F) * 0.7F, 7 + random.nextInt(10), x0, y0, w, h, 1);
            }
        }
    }

    private static void line(NativeImage out, RandomSource random, float x, float y, float way, int length, float x0, float y0, float w, float h, int branches) {
        for (int i = 0; i < length; i++) {
            if (x < x0 || y < y0 || x >= x0 + w || y >= y0 + h) {
                return;
            }
            mark(out, (int) x, (int) y);
            x += Mth.cos(way);
            y += Mth.sin(way);
            if (random.nextFloat() < 0.3F) {
                way += (random.nextFloat() - 0.5F) * 1.5F;
            }
            if (branches > 0 && i > 2 && random.nextFloat() < 0.16F) {
                line(out, random, x, y, way + (random.nextBoolean() ? 0.9F : -0.9F), length / 2, x0, y0, w, h, branches - 1);
            }
        }
    }

    private static void mark(NativeImage out, int x, int y) {
        if (x < 0 || y < 0 || x >= out.getWidth() || y >= out.getHeight()) {
            return;
        }
        int is = out.getPixelRGBA(x, y);
        if (is >>> 24 < 128) {
            return;
        }
        int bright = ((is & 0xFF) + (is >> 8 & 0xFF) + (is >> 16 & 0xFF)) / 3;
        out.setPixelRGBA(x, y, bright > 110 ? 0xFF332F2E : 0xFFD6D0CC);
    }
}
