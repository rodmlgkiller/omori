package com.omori.omorimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.HsMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The Vast Forest's grounds' moving tiles as OMORI animates them. Its water (DW_VastForest's tile 38: its three pictures
 * 38, 39, 70, then 39 again, a fifth of a second each) is still that tile's first picture, tile by tile, wherever it was
 * drawn and not painted over since (its banks, the hand-painted grounds, the cliff faces painted out stay as they are):
 * those pixels are made see-through (HeadspaceGrounds), and under them one tile's picture is drawn, changed as it goes.
 * The rest (the sea and its waves on the shore, PYREFLY FOREST's water, falls and buds...) the same way, from what each
 * map's tiles there are made of (tools/headspace/Moving.java: headspace/&lt;id&gt;_moving.json, its cells' pictures
 * textures/headspace/&lt;id&gt;_moving.png): each kind of stack drawn as it is now in a picture of the map's, under the
 * tiles of it where the ground still shows it as drawn. HeadspaceAnchorRenderer draws them, in the Vast Forest and its
 * rifts alike.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HeadspaceWater {

    private static final Logger LOGGER = LogUtils.getLogger();
    /** Its three pictures, one under the other (DW_VastForest's tiles 38, 39, 70). */
    private static final ResourceLocation FRAMES = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/water.png");
    /** The picture of it drawn now. */
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "headspace_water");
    private static final int TILE = 32;
    /** Which picture in turn, each so long (ms): OMORI's animation of the tile. */
    private static final int[] ORDER = {0, 1, 2, 1};
    private static final long FRAME_MS = 200;
    /**
     * How much of a tile must be that water (pixels) for it to move there: less is something else drawn in its colours,
     * but next to a tile of it (a sliver of it along a bank).
     */
    private static final int SMALLEST = 32;
    /** What a ground's tile has under it: nothing, the forest's water; else its kind of moving tiles (0 up). */
    public static final int NONE = -1, LOOSE = -2;
    /** The moving tiles' pictures: so many kinds a row, each with a pixel round it as its edge (nothing of the next shows). */
    private static final int ROW = 16, SLOT = TILE + 2;

    @Nullable
    private static NativeImage frames;
    private static boolean unreadable;
    @Nullable
    private static DynamicTexture texture;
    private static int shown = -1;
    /** Each map's moving tiles (none: empty). */
    private static final Map<String, Optional<Moving>> MOVING = new java.util.concurrent.ConcurrentHashMap<>();

    private HeadspaceWater() {
    }

    /** A map's moving tiles: its kinds (each its layers' frames: cell, ms, cell, ms...), its cells' pictures, its tiles. */
    private static final class Moving {
        final String id;
        final int[][][] frames;
        final int[][] totals;
        final NativeImage cells;
        final int[][] tiles;
        final int[][] showing;
        @Nullable
        DynamicTexture texture;
        @Nullable
        ResourceLocation location;

        Moving(String id, int[][][] frames, NativeImage cells, int[][] tiles) {
            this.id = id;
            this.frames = frames;
            this.cells = cells;
            this.tiles = tiles;
            totals = new int[frames.length][];
            showing = new int[frames.length][];
            for (int k = 0; k < frames.length; k++) {
                totals[k] = new int[frames[k].length];
                showing[k] = new int[frames[k].length];
                Arrays.fill(showing[k], -1);
                for (int l = 0; l < frames[k].length; l++) {
                    for (int f = 1; f < frames[k][l].length; f += 2) totals[k][l] += frames[k][l][f];
                }
            }
        }

        /** Which frame (its index) a layer shows at that time. */
        int frame(int kind, int layer, long ms) {
            int total = totals[kind][layer];
            if (total == 0) {
                return 0;
            }
            long m = ms % total;
            int[] f = frames[kind][layer];
            for (int i = 0; i < f.length; i += 2) {
                if (m < f[i + 1]) return i / 2;
                m -= f[i + 1];
            }
            return 0;
        }

        /** A kind drawn with these frames (each layer's, in turn), layer over layer: its pixels (as NativeImage's). */
        int[] composite(int kind, int[] frameOf) {
            int[] out = new int[TILE * TILE];
            for (int l = 0; l < frames[kind].length; l++) {
                int cell = frames[kind][l][frameOf[l] * 2], cx = cell % ROW * TILE, cy = cell / ROW * TILE;
                for (int p = 0; p < TILE * TILE; p++) out[p] = over(out[p], cells.getPixelRGBA(cx + p % TILE, cy + p / TILE));
            }
            return out;
        }

        int columns() {
            return Math.min(ROW, frames.length);
        }

        int rows() {
            return (frames.length + ROW - 1) / ROW;
        }

        /** Now's pictures of the kinds that changed (all of them the first time); whether any did. */
        boolean show(long ms) {
            NativeImage pixels = texture == null ? null : texture.getPixels();
            if (pixels == null) {
                return false;
            }
            boolean changed = false;
            for (int k = 0; k < frames.length; k++) {
                int[] now = new int[frames[k].length];
                boolean same = true;
                for (int l = 0; l < now.length; l++) {
                    now[l] = frame(k, l, ms);
                    same &= now[l] == showing[k][l];
                }
                if (same) continue;
                showing[k] = now;
                int[] c = composite(k, now);
                int sx = k % ROW * SLOT, sy = k / ROW * SLOT;
                // (Its edge round it: its own outer pixels again.)
                for (int y = -1; y <= TILE; y++) {
                    for (int x = -1; x <= TILE; x++) {
                        int px = Math.max(0, Math.min(TILE - 1, x)), py = Math.max(0, Math.min(TILE - 1, y));
                        pixels.setPixelRGBA(sx + 1 + x, sy + 1 + y, c[py * TILE + px]);
                    }
                }
                changed = true;
            }
            return changed;
        }
    }

    /** One pixel over another (as OMORI's tiles are drawn: over what is under, by its opacity). */
    static int over(int dst, int src) {
        int sa = src >>> 24, da = dst >>> 24;
        if (sa == 255 || da == 0) {
            return sa == 0 ? dst : src;
        }
        if (sa == 0) {
            return dst;
        }
        int oa = sa + da * (255 - sa) / 255, out = oa << 24;
        for (int shift = 0; shift < 24; shift += 8) {
            int s = src >> shift & 255, d = dst >> shift & 255;
            out |= (s * sa + d * da * (255 - sa) / 255) / oa << shift;
        }
        return out;
    }

    /** A map's moving tiles by its files' name (HsMap.key; read once); null if it has none. */
    @Nullable
    private static Moving moving(String id) {
        return MOVING.computeIfAbsent(id, HeadspaceWater::read).orElse(null);
    }

    /** Whether a map has moving tiles of its own. */
    public static boolean moves(HsMap map) {
        return moving(map.key) != null;
    }

    private static Optional<Moving> read(String id) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation json = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "headspace/" + id + "_moving.json");
        ResourceLocation png = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/" + id + "_moving.png");
        if (mc.getResourceManager().getResource(json).isEmpty()) {
            return Optional.empty();
        }
        try (InputStream in = mc.getResourceManager().open(json); InputStream cellsIn = mc.getResourceManager().open(png)) {
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray kinds = root.getAsJsonArray("kinds");
            int[][][] frames = new int[kinds.size()][][];
            for (int k = 0; k < kinds.size(); k++) {
                JsonArray layers = kinds.get(k).getAsJsonArray();
                frames[k] = new int[layers.size()][];
                for (int l = 0; l < layers.size(); l++) {
                    JsonArray fs = layers.get(l).getAsJsonArray();
                    frames[k][l] = new int[fs.size() * 2];
                    for (int f = 0; f < fs.size(); f++) {
                        frames[k][l][f * 2] = fs.get(f).getAsJsonArray().get(0).getAsInt();
                        frames[k][l][f * 2 + 1] = fs.get(f).getAsJsonArray().get(1).getAsInt();
                    }
                }
            }
            JsonArray ts = root.getAsJsonArray("tiles");
            int[][] tiles = new int[ts.size()][];
            for (int i = 0; i < ts.size(); i++) {
                JsonArray t = ts.get(i).getAsJsonArray();
                tiles[i] = new int[]{t.get(0).getAsInt(), t.get(1).getAsInt(), t.get(2).getAsInt()};
            }
            return Optional.of(new Moving(id, frames, NativeImage.read(cellsIn), tiles));
        } catch (Exception e) {
            LOGGER.warn("Couldn't read map {}'s moving tiles", id, e);
            return Optional.empty();
        }
    }

    /** Its pictures (read once); null if they couldn't be. */
    @Nullable
    private static synchronized NativeImage frames() {
        if (frames == null && !unreadable) {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(FRAMES)) {
                frames = NativeImage.read(in);
            } catch (Exception e) {
                unreadable = true;
                LOGGER.warn("Couldn't read {}", FRAMES, e);
            }
        }
        return frames;
    }

    /** The texture drawn under the forest's water (made the first time, showing now's picture). */
    public static ResourceLocation texture() {
        if (texture == null) {
            texture = new DynamicTexture(TILE, TILE, false);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
            show();
        }
        return TEXTURE;
    }

    /** The texture drawn under a map's moving tiles (made the first time, showing them as they are now). */
    public static ResourceLocation movingTexture(String id) {
        Moving m = moving(id);
        if (m == null) {
            return TEXTURE;
        }
        if (m.texture == null) {
            m.texture = new DynamicTexture(m.columns() * SLOT, m.rows() * SLOT, true);
            m.location = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "headspace_moving/" + id);
            Minecraft.getInstance().getTextureManager().register(m.location, m.texture);
            m.show(Util.getMillis());
            m.texture.upload();
        }
        return m.location;
    }

    /** Where in its map's texture a kind of moving tiles is (u0, v0, u1, v1). */
    public static float[] uv(String id, int kind) {
        Moving m = moving(id);
        if (m == null) {
            return new float[]{0, 0, 1, 1};
        }
        float w = m.columns() * SLOT, h = m.rows() * SLOT;
        float u0 = (kind % ROW * SLOT + 1) / w, v0 = (kind / ROW * SLOT + 1) / h;
        return new float[]{u0, v0, u0 + TILE / w, v0 + TILE / h};
    }

    /** For tests: the forest's water's picture shown now (0 to 2; -1 before any). */
    public static int shownForTests() {
        return shown;
    }

    /** For tests: what a map's moving tiles' kind shows now (each layer's frame), or null. */
    @Nullable
    public static int[] showingForTests(int id, int kind) {
        return showingForTests(Integer.toString(id), kind);
    }

    @Nullable
    public static int[] showingForTests(String id, int kind) {
        Moving m = MOVING.getOrDefault(id, Optional.empty()).orElse(null);
        return m == null || m.texture == null ? null : m.showing[kind].clone();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (texture != null) {
            show();
        }
        long now = Util.getMillis();
        for (Optional<Moving> m : MOVING.values()) {
            if (m.isPresent() && m.get().texture != null && m.get().show(now)) {
                m.get().texture.upload();
            }
        }
    }

    /** Now's picture, if it isn't the one shown. */
    private static void show() {
        NativeImage all = frames();
        NativeImage now = texture == null ? null : texture.getPixels();
        int frame = ORDER[(int) (Util.getMillis() / FRAME_MS % ORDER.length)];
        if (all == null || now == null || frame == shown) {
            return;
        }
        for (int y = 0; y < TILE; y++) {
            for (int x = 0; x < TILE; x++) {
                now.setPixelRGBA(x, y, all.getPixelRGBA(x, frame * TILE + y));
            }
        }
        texture.upload();
        shown = frame;
    }

    /**
     * A ground's moving tiles as it shows them (each pixel as its tiles first draw it there), on the tiles whose own picture
     * is drawn flat and nowhere else (HeadspaceAnchorRenderer#ownPictureFlat), made see-through for them moving under it:
     * the map's own (Moving.java's; BLACK SPACE's: tools/church/Recut.java's), then, in the Vast Forest, the forest's water
     * on the tiles left. What each tile has under it (NONE, LOOSE,
     * or a kind; index y * width + x), null if none has any.
     */
    @Nullable
    static int[] cutOut(HsMap map, NativeImage ground, boolean forest) {
        int[] under = new int[map.width * map.height];
        Arrays.fill(under, NONE);
        boolean any = false;
        Moving moving = moving(map.key);
        if (moving != null) {
            int[] first = new int[0];
            for (int[] t : moving.tiles) {
                int tx = t[0], ty = t[1], kind = t[2], x0 = tx * TILE, y0 = ty * TILE;
                if (tx < 0 || ty < 0 || tx >= map.width || ty >= map.height || kind < 0 || kind >= moving.frames.length
                        || x0 + TILE > ground.getWidth() || y0 + TILE > ground.getHeight() || !HeadspaceAnchorRenderer.ownPictureFlat(map, tx, ty)) {
                    continue;
                }
                if (first.length != moving.frames[kind].length) first = new int[moving.frames[kind].length];
                int[] drawn = moving.composite(kind, first);
                int cut = 0;
                for (int p = 0; p < TILE * TILE; p++) {
                    int x = x0 + p % TILE, y = y0 + p / TILE;
                    if ((drawn[p] >>> 24) > 0 && ground.getPixelRGBA(x, y) == drawn[p]) {
                        ground.setPixelRGBA(x, y, 0);
                        cut++;
                    }
                }
                if (cut > 0) {
                    under[ty * map.width + tx] = kind;
                    any = true;
                }
            }
        }
        NativeImage water = forest ? frames() : null;
        if (water == null) {
            return any ? under : null;
        }
        // The forest's water: how much of each tile left is it.
        int[] count = new int[map.width * map.height];
        for (int ty = 0; ty < map.height; ty++) {
            for (int tx = 0; tx < map.width; tx++) {
                int x0 = tx * TILE, y0 = ty * TILE;
                if (under[ty * map.width + tx] != NONE || x0 + TILE > ground.getWidth() || y0 + TILE > ground.getHeight()
                        || !HeadspaceAnchorRenderer.ownPictureFlat(map, tx, ty)) {
                    continue;
                }
                for (int y = 0; y < TILE; y++) {
                    for (int x = 0; x < TILE; x++) {
                        if (ground.getPixelRGBA(x0 + x, y0 + y) == water.getPixelRGBA(x, y)) count[ty * map.width + tx]++;
                    }
                }
            }
        }
        for (int ty = 0; ty < map.height; ty++) {
            for (int tx = 0; tx < map.width; tx++) {
                int i = ty * map.width + tx;
                boolean byWater = tx > 0 && count[i - 1] >= SMALLEST || tx + 1 < map.width && count[i + 1] >= SMALLEST
                        || ty > 0 && count[i - map.width] >= SMALLEST || ty + 1 < map.height && count[i + map.width] >= SMALLEST;
                if (count[i] == 0 || count[i] < SMALLEST && !byWater) {
                    continue;
                }
                int x0 = tx * TILE, y0 = ty * TILE;
                for (int y = 0; y < TILE; y++) {
                    for (int x = 0; x < TILE; x++) {
                        if (ground.getPixelRGBA(x0 + x, y0 + y) == water.getPixelRGBA(x, y)) ground.setPixelRGBA(x0 + x, y0 + y, 0);
                    }
                }
                under[i] = LOOSE;
                any = true;
            }
        }
        return any ? under : null;
    }
}
