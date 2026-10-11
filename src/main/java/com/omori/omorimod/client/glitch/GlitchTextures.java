package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

/**
 * Each glitch's pictures, corrupted its own way (from its seed): its OMORI drawing (cut to what is drawn, made coarse,
 * and made solid: VoxelSprite) and its mob's skin. Corruptions, some or none of each: colours turned (hue, channels,
 * inverted, few colours, two-tone), in all of it or a patch; one's colours from the other's; rows slid sideways;
 * missing-texture squares; bits of the other picture in it; dead pixels; holes through the drawing. Made when first
 * drawn, let go when not drawn for a while (and on resource reloads).
 */
final class GlitchTextures {

    private static final int MAGENTA = abgr(255, 248, 0, 248), BLACK = abgr(255, 0, 0, 0);
    private static final long FORGET_AFTER_MS = 30_000;

    /** One glitch's drawing: its texture, made solid, its size in pixels. */
    record Drawing(ResourceLocation texture, VoxelSprite mesh, int width, int height) {
    }

    private static final Map<ResourceLocation, NativeImage> SOURCES = new HashMap<>();
    private static final Map<Long, Made<Drawing>> DRAWINGS = new HashMap<>();
    private static final Map<String, Made<ResourceLocation>> SKINS = new HashMap<>();
    private static long sweptAt;

    private static final class Made<T> {
        final T thing;
        final ResourceLocation[] textures;
        long usedAt;

        Made(T thing, ResourceLocation... textures) {
            this.thing = thing;
            this.textures = textures;
        }
    }

    private GlitchTextures() {
    }

    /** The glitch's drawing, {@code halfDepth} pixels deep each way at its thickest. */
    static Drawing drawing(GlitchDesign design, float halfDepthShare) {
        sweep();
        long key = (long) design.kind.ordinal() << 32 | design.seed & 0xFFFFFFFFL;
        Made<Drawing> made = DRAWINGS.get(key);
        if (made == null) {
            Random random = new Random(design.seed ^ 0x5EED5EEDL);
            NativeImage source = source(sprite(design.sprite));
            NativeImage image = shrink(source, design.pixels);
            NativeImage other = source(design.skin(false));
            corrupt(image, other, random, design, true);
            float halfDepth = halfDepthShare * image.getHeight();
            float radius = design.round * Math.min(image.getWidth(), image.getHeight()) / 2F;
            // A few steps (two for the small drawings, made of few big pixels).
            int levels = design.small ? 2 : Mth.clamp(Math.round(halfDepth / 3), 3, 5);
            VoxelSprite mesh = VoxelSprite.of(image, halfDepth, Math.max(1.5F, radius), levels);
            image.close();
            ResourceLocation texture = register("glitch/" + Integer.toHexString(design.seed) + "_" + design.kind.ordinal() + "/drawing", mesh.atlas);
            made = new Made<>(new Drawing(texture, mesh, mesh.width, mesh.height), texture);
            DRAWINGS.put(key, made);
        }
        made.usedAt = System.currentTimeMillis();
        return made.thing;
    }

    /** Its mob's skin {@code skin}, corrupted as this glitch's. */
    static ResourceLocation skin(GlitchDesign design, ResourceLocation skin) {
        String key = design.kind.ordinal() + ":" + design.seed + ":" + skin;
        Made<ResourceLocation> made = SKINS.get(key);
        if (made == null) {
            Random random = new Random(design.seed ^ 0x5C1A5C1AL);
            NativeImage source = source(skin);
            NativeImage image = new NativeImage(source.getWidth(), source.getHeight(), true);
            image.copyFrom(source);
            corrupt(image, source(sprite(design.sprite)), random, design, false);
            String name = skin.getPath().replace("textures/entity/", "").replace(".png", "").replace('/', '_');
            ResourceLocation texture = register("glitch/" + Integer.toHexString(design.seed) + "_" + design.kind.ordinal() + "/" + name, image);
            made = new Made<>(texture, texture);
            SKINS.put(key, made);
        }
        made.usedAt = System.currentTimeMillis();
        return made.thing;
    }

    /** All of it let go (resources reloaded). */
    static void clear() {
        DRAWINGS.values().forEach(GlitchTextures::release);
        SKINS.values().forEach(GlitchTextures::release);
        DRAWINGS.clear();
        SKINS.clear();
        SOURCES.values().forEach(NativeImage::close);
        SOURCES.clear();
    }

    private static void sweep() {
        long now = System.currentTimeMillis();
        if (now - sweptAt < 5000) {
            return;
        }
        sweptAt = now;
        for (Map<?, ? extends Made<?>> map : java.util.List.<Map<?, ? extends Made<?>>>of(DRAWINGS, SKINS)) {
            for (Iterator<? extends Made<?>> it = map.values().iterator(); it.hasNext(); ) {
                Made<?> made = it.next();
                if (now - made.usedAt > FORGET_AFTER_MS) {
                    release(made);
                    it.remove();
                }
            }
        }
    }

    private static void release(Made<?> made) {
        for (ResourceLocation texture : made.textures) {
            Minecraft.getInstance().getTextureManager().release(texture);
        }
    }

    private static ResourceLocation register(String path, NativeImage image) {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path);
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
        return location;
    }

    static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/glitch/" + name + ".png");
    }

    private static NativeImage source(ResourceLocation location) {
        return SOURCES.computeIfAbsent(location, l -> {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(l)) {
                return NativeImage.read(in);
            } catch (Exception e) {
                LogUtils.getLogger().warn("Couldn't read {}", l, e);
                NativeImage missing = new NativeImage(16, 16, true);
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        missing.setPixelRGBA(x, y, (x / 8 + y / 8) % 2 == 0 ? MAGENTA : BLACK);
                    }
                }
                return missing;
            }
        });
    }

    // ---------------------------------------------------------------- the drawing made coarse

    /** What is drawn of the picture (its solid pixels' box), at most {@code most} pixels high (averaged down). */
    static NativeImage shrink(NativeImage source, int most) {
        int x0 = source.getWidth(), y0 = source.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if (a(source.getPixelRGBA(x, y)) >= 128) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        if (x1 < 0) {
            x0 = y0 = 0;
            x1 = source.getWidth() - 1;
            y1 = source.getHeight() - 1;
        }
        int cw = x1 - x0 + 1, ch = y1 - y0 + 1;
        int h = Math.min(ch, most), w = Math.max(1, Math.round(cw * h / (float) ch));
        NativeImage out = new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int sx0 = x0 + x * cw / w, sx1 = Math.max(sx0 + 1, x0 + (x + 1) * cw / w);
                int sy0 = y0 + y * ch / h, sy1 = Math.max(sy0 + 1, y0 + (y + 1) * ch / h);
                int solid = 0, all = 0;
                long r = 0, g = 0, b = 0;
                for (int sy = sy0; sy < sy1; sy++) {
                    for (int sx = sx0; sx < sx1; sx++) {
                        int p = source.getPixelRGBA(sx, sy);
                        all++;
                        if (a(p) >= 128) {
                            solid++;
                            r += r(p);
                            g += g(p);
                            b += b(p);
                        }
                    }
                }
                if (solid * 2 >= all && solid > 0) {
                    out.setPixelRGBA(x, y, abgr(255, (int) (r / solid), (int) (g / solid), (int) (b / solid)));
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- corruption

    private static void corrupt(NativeImage image, NativeImage other, Random random, GlitchDesign design, boolean drawing) {
        if (random.nextFloat() < 0.25F) {
            remap(image, palette(other, random, 6));
        }
        if (random.nextFloat() < (drawing ? 0.55F : 0.6F)) {
            int mode = 1 + random.nextInt(6);
            int[] patch = random.nextFloat() < 0.6F ? whole(image) : patch(image, random, 0.3F, 0.8F);
            colours(image, patch, mode, random);
        }
        if (random.nextFloat() < 0.35F) {
            int[] patch = patch(image, random, 0.2F, 0.5F);
            colours(image, patch, 1 + random.nextInt(6), random);
        }
        for (int i = random.nextInt(4); i > 0; i--) {
            slide(image, random);
        }
        int squares = design.missing > 0 ? 1 + random.nextInt(2) : random.nextFloat() < 0.15F ? 1 : 0;
        for (int i = 0; i < squares; i++) {
            missing(image, patch(image, random, 0.15F, 0.4F), Math.max(1, image.getWidth() / (drawing ? 12 : 16)));
        }
        for (int i = random.nextInt(drawing ? 3 : 4); i > 0; i--) {
            bleed(image, other, random);
        }
        if (random.nextFloat() < 0.6F) {
            deadPixels(image, random, 0.005F + random.nextFloat() * 0.03F);
        }
        if (drawing && random.nextFloat() < 0.3F) {
            for (int i = 1 + random.nextInt(2); i > 0; i--) {
                int[] p = patch(image, random, 0.05F, 0.15F);
                for (int y = p[1]; y < p[3]; y++) {
                    for (int x = p[0]; x < p[2]; x++) {
                        image.setPixelRGBA(x, y, 0);
                    }
                }
            }
        }
    }

    private static int[] whole(NativeImage image) {
        return new int[]{0, 0, image.getWidth(), image.getHeight()};
    }

    /** A random box of the picture, each side between those shares of the picture's: {x0, y0, x1, y1}. */
    private static int[] patch(NativeImage image, Random random, float least, float most) {
        int w = image.getWidth(), h = image.getHeight();
        int pw = Math.max(1, (int) (w * (least + random.nextFloat() * (most - least))));
        int ph = Math.max(1, (int) (h * (least + random.nextFloat() * (most - least))));
        int x = random.nextInt(Math.max(1, w - pw + 1)), y = random.nextInt(Math.max(1, h - ph + 1));
        return new int[]{x, y, Math.min(w, x + pw), Math.min(h, y + ph)};
    }

    /** Its colours turned: 1 hue, 2 and 3 channels round, 4 inverted, 5 few colours, 6 two-tone. */
    private static void colours(NativeImage image, int[] p, int mode, Random random) {
        float hue = 0.15F + random.nextFloat() * 0.7F;
        int[] tones = {Mth.hsvToRgb(random.nextFloat(), 1, 1), Mth.hsvToRgb(random.nextFloat(), 0.8F, 0.35F)};
        for (int y = p[1]; y < p[3]; y++) {
            for (int x = p[0]; x < p[2]; x++) {
                int c = image.getPixelRGBA(x, y), a = a(c), r = r(c), g = g(c), b = b(c);
                if (a < 128) {
                    continue;
                }
                switch (mode) {
                    case 1 -> {
                        float[] hsv = hsv(r, g, b);
                        int rgb = Mth.hsvToRgb((hsv[0] + hue) % 1, hsv[1], hsv[2]);
                        c = abgr(a, rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF);
                    }
                    case 2 -> c = abgr(a, g, b, r);
                    case 3 -> c = abgr(a, b, r, g);
                    case 4 -> c = abgr(a, 255 - r, 255 - g, 255 - b);
                    case 5 -> c = abgr(a, r >= 128 ? 255 : 0, g >= 128 ? 255 : 0, b >= 128 ? 255 : 0);
                    default -> {
                        float l = (0.3F * r + 0.59F * g + 0.11F * b) / 255;
                        int hi = tones[0], lo = tones[1];
                        c = abgr(a, (int) Mth.lerp(l, lo >> 16 & 0xFF, hi >> 16 & 0xFF), (int) Mth.lerp(l, lo >> 8 & 0xFF, hi >> 8 & 0xFF),
                                (int) Mth.lerp(l, lo & 0xFF, hi & 0xFF));
                    }
                }
                image.setPixelRGBA(x, y, c);
            }
        }
    }

    /** A few rows slid sideways (round the picture's width). */
    private static void slide(NativeImage image, Random random) {
        int w = image.getWidth(), h = image.getHeight();
        int y0 = random.nextInt(h), rows = 1 + random.nextInt(Math.max(1, h / 8));
        int by = (1 + random.nextInt(Math.max(1, w / 3))) * (random.nextBoolean() ? 1 : -1);
        int[] row = new int[w];
        for (int y = y0; y < Math.min(h, y0 + rows); y++) {
            for (int x = 0; x < w; x++) {
                row[x] = image.getPixelRGBA(x, y);
            }
            for (int x = 0; x < w; x++) {
                image.setPixelRGBA(Math.floorMod(x + by, w), y, row[x]);
            }
        }
    }

    /** Minecraft's missing texture (magenta and black squares) over what is drawn in the box. */
    private static void missing(NativeImage image, int[] p, int square) {
        for (int y = p[1]; y < p[3]; y++) {
            for (int x = p[0]; x < p[2]; x++) {
                if (a(image.getPixelRGBA(x, y)) >= 128) {
                    image.setPixelRGBA(x, y, ((x / square + y / square) & 1) == 0 ? MAGENTA : BLACK);
                }
            }
        }
    }

    /** A bit of the other picture over what is drawn somewhere in this one (stretched to fit). */
    private static void bleed(NativeImage image, NativeImage other, Random random) {
        int[] to = patch(image, random, 0.15F, 0.45F), from = patch(other, random, 0.2F, 0.6F);
        int tw = to[2] - to[0], th = to[3] - to[1], fw = from[2] - from[0], fh = from[3] - from[1];
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                int c = other.getPixelRGBA(from[0] + x * fw / tw, from[1] + y * fh / th);
                int here = image.getPixelRGBA(to[0] + x, to[1] + y);
                if (a(c) >= 128 && a(here) >= 128) {
                    image.setPixelRGBA(to[0] + x, to[1] + y, c | 0xFF000000);
                }
            }
        }
    }

    private static void deadPixels(NativeImage image, Random random, float share) {
        int w = image.getWidth(), h = image.getHeight();
        for (int i = (int) (w * h * share); i > 0; i--) {
            int x = random.nextInt(w), y = random.nextInt(h);
            if (a(image.getPixelRGBA(x, y)) >= 128) {
                int rgb = Mth.hsvToRgb(random.nextFloat(), 1, 1);
                image.setPixelRGBA(x, y, abgr(255, rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF));
            }
        }
    }

    /** Up to {@code n} colours of what is drawn in a picture. */
    private static int[] palette(NativeImage image, Random random, int n) {
        int[] colours = new int[n];
        int found = 0;
        for (int tries = 0; tries < 400 && found < n; tries++) {
            int c = image.getPixelRGBA(random.nextInt(image.getWidth()), random.nextInt(image.getHeight()));
            if (a(c) >= 128) {
                colours[found++] = c;
            }
        }
        return java.util.Arrays.copyOf(colours, Math.max(found, 1));
    }

    /** Each colour to the nearest of the palette's. */
    private static void remap(NativeImage image, int[] palette) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getPixelRGBA(x, y);
                if (a(c) < 128) {
                    continue;
                }
                int best = palette[0];
                long bestDistance = Long.MAX_VALUE;
                for (int p : palette) {
                    long dr = r(p) - r(c), dg = g(p) - g(c), db = b(p) - b(c), d = dr * dr * 3 + dg * dg * 4 + db * db * 2;
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = p;
                    }
                }
                image.setPixelRGBA(x, y, best & 0xFFFFFF | c & 0xFF000000);
            }
        }
    }

    private static float[] hsv(int r, int g, int b) {
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min, h;
        if (d == 0) {
            h = 0;
        } else if (max == r) {
            h = ((g - b) / d + 6) % 6 / 6;
        } else if (max == g) {
            h = ((b - r) / d + 2) / 6;
        } else {
            h = ((r - g) / d + 4) / 6;
        }
        return new float[]{h, max == 0 ? 0 : d / max, max / 255F};
    }

    // (NativeImage keeps its pixels as ABGR.)
    static int a(int c) {
        return c >>> 24;
    }

    static int r(int c) {
        return c & 0xFF;
    }

    static int g(int c) {
        return c >> 8 & 0xFF;
    }

    static int b(int c) {
        return c >> 16 & 0xFF;
    }

    static int abgr(int a, int r, int g, int b) {
        return a << 24 | b << 16 | g << 8 | r;
    }
}
