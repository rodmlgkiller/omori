package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import javax.annotation.Nullable;

import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The Vast Forest's ground pictures as drawn: their files (textures/headspace/&lt;id&gt;.png) without the grass and
 * flowers that now stand up on their own (HsMap things of style 14). Where a ground still shows one exactly as it stands
 * (the hand-painted grounds keep theirs), it is painted over with that tile's own ground colour; and its water and other
 * moving tiles as they were drawn are see-through, moving under it (HeadspaceWater). The files themselves stay as they are.
 */
public final class HeadspaceGrounds {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TILE = 32;
    /** Each map's ground as drawn, and its variants (by name). */
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();
    /** Each map's tiles' moving water or tiles under their ground (HeadspaceWater: NONE, LOOSE, a kind; y * width + x). */
    private static final Map<String, int[]> UNDER = new HashMap<>();
    /** How many pixels of grass and flowers were painted out of each map's ground as drawn (tests). */
    private static final Map<String, Integer> ERASED = new HashMap<>();

    /** Grounds being worked out off the render thread (ready), by map's key; taken as they are made. */
    private static final Map<String, CompletableFuture<Drawn>> DRAWING = new HashMap<>();

    /** A ground worked out: its picture if not its file's as it is, what was painted out, what moves under it. */
    private record Drawn(@Nullable NativeImage image, int erased, @Nullable int[] under) {
    }

    private HeadspaceGrounds() {
    }

    /**
     * Whether a map's ground can be had now: else it is being worked out in the background meanwhile (reading and
     * cleaning its pictures on the render thread froze it a third of a second a map, walking into the forest).
     */
    static boolean ready(HsMap map, int variant) {
        if (variant != 0 || MADE.containsKey(name(map, variant))) {
            return true;
        }
        return DRAWING.computeIfAbsent(map.key, key -> CompletableFuture.supplyAsync(() -> draw(map, 0), Util.backgroundExecutor())).isDone();
    }

    public static ResourceLocation of(HsMap map) {
        return of(map, 0);
    }

    /**
     * A map's ground as it is drawn for a variant: 0 as it is; else (the FOGGY BRIDGE's pier) without the walkways the
     * variant's bits name (FoggyPier.Piece's ordinals): their tiles drawn as the map's others there (FoggyPier.Piece.patch).
     */
    public static ResourceLocation of(HsMap map, int variant) {
        return MADE.computeIfAbsent(name(map, variant), key -> make(map, variant));
    }

    /** A map's ground's name: its files' (HsMap.key: a later look has its own), and its variant if not as it is. */
    private static String name(HsMap map, int variant) {
        return map.key + (variant == 0 ? "" : "_v" + variant);
    }

    private static int under(HsMap map, int tx, int ty, int variant) {
        of(map, variant);
        int[] tiles = UNDER.get(name(map, variant));
        return tiles != null && tx >= 0 && ty >= 0 && tx < map.width && ty < map.height ? tiles[ty * map.width + tx] : HeadspaceWater.NONE;
    }

    /** How many pixels of grass and flowers were painted out of a map's ground as drawn (0 till it is made). */
    public static int erased(int mapId) {
        return ERASED.getOrDefault(Integer.toString(mapId), 0);
    }

    /** Whether a map's tile has the forest's water moving under its ground (HeadspaceWater). */
    public static boolean water(HsMap map, int tx, int ty) {
        return water(map, tx, ty, 0);
    }

    public static boolean water(HsMap map, int tx, int ty, int variant) {
        return under(map, tx, ty, variant) == HeadspaceWater.LOOSE;
    }

    /** The kind of the map's moving tiles under a tile's ground (HeadspaceWater), or HeadspaceWater.NONE. */
    public static int moving(HsMap map, int tx, int ty) {
        return moving(map, tx, ty, 0);
    }

    public static int moving(HsMap map, int tx, int ty, int variant) {
        return Math.max(HeadspaceWater.NONE, under(map, tx, ty, variant));
    }

    private static ResourceLocation file(String id, String kind) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/" + id + kind + ".png");
    }

    private static ResourceLocation make(HsMap map, int variant) {
        CompletableFuture<Drawn> early = variant == 0 ? DRAWING.remove(map.key) : null;
        Drawn drawn = early != null ? early.join() : draw(map, variant);
        if (variant == 0) {
            ERASED.put(map.key, drawn.erased());
        }
        if (drawn.under() != null) {
            UNDER.put(name(map, variant), drawn.under());
        }
        if (drawn.image() == null) {
            return file(map.key, "");
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "headspace_ground/" + name(map, variant));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(drawn.image()));
        return id;
    }

    /** A map's ground worked out from its files (any thread). */
    private static Drawn draw(HsMap map, int variant) {
        ResourceLocation file = file(map.key, "");
        boolean decor = map.things.stream().anyMatch(HsMap.Thing::decor);
        // (The forest's water: the Vast Forest's own maps only; what moves of BLACK SPACE's is in its own list of tiles.)
        boolean forest = Headspace.levelOf(map.id) == Headspace.LEVEL;
        if (!decor && !forest && !HeadspaceWater.moves(map)) {
            return new Drawn(null, 0, null);
        }
        Minecraft mc = Minecraft.getInstance();
        try (InputStream in = mc.getResourceManager().open(file)) {
            NativeImage ground = NativeImage.read(in);
            int erased = 0;
            if (decor) {
                try (InputStream atlasIn = mc.getResourceManager().open(file(map.key, "_things")); NativeImage atlas = NativeImage.read(atlasIn)) {
                    erased = erase(map, ground, atlas);
                }
            }
            patch(ground, variant);
            int[] under = HeadspaceWater.cutOut(map, ground, forest);
            if (erased == 0 && under == null && variant == 0) {
                ground.close();
                return new Drawn(null, 0, null);
            }
            LOGGER.debug("Vast Forest map {}: {} ground pixels of grass and flowers painted over, moving water or tiles under {} tiles", map.id,
                    erased, under == null ? 0 : Arrays.stream(under).filter(k -> k != HeadspaceWater.NONE).count());
            return new Drawn(ground, erased, under);
        } catch (Exception e) {
            LOGGER.warn("Couldn't clean the ground of map {}", map.id, e);
            return new Drawn(null, 0, null);
        }
    }

    /** The ground without the walkways a variant's bits name (FoggyPier.Piece.patch: tiles of its own copied over them). */
    private static void patch(NativeImage ground, int variant) {
        for (com.omori.omorimod.headspace.FoggyPier.Piece piece : com.omori.omorimod.headspace.FoggyPier.Piece.values()) {
            if ((variant & 1 << piece.ordinal()) == 0) {
                continue;
            }
            for (int[] copy : piece.patch()) {
                // (From the ground as drawn: what is copied is never itself one copied over.)
                for (int y = 0; y < TILE; y++) {
                    for (int x = 0; x < TILE; x++) {
                        ground.setPixelRGBA(copy[2] * TILE + x, copy[3] * TILE + y, ground.getPixelRGBA(copy[0] * TILE + x, copy[1] * TILE + y));
                    }
                }
            }
        }
    }

    /** Paints the standing grass and flowers out of the ground; how many pixels. */
    private static int erase(HsMap map, NativeImage ground, NativeImage atlas) {
        int w = ground.getWidth(), h = ground.getHeight();
        boolean[] erase = new boolean[w * h];
        int count = 0;
        for (HsMap.Thing t : map.things) {
            if (!t.decor()) {
                continue;
            }
            for (int py = 0; py < t.h(); py++) {
                for (int px = 0; px < t.w(); px++) {
                    int ax = t.u() + px, ay = t.v() + py, gx = t.left() + px, gy = t.top() + py;
                    if (ax >= atlas.getWidth() || ay >= atlas.getHeight() || gx < 0 || gy < 0 || gx >= w || gy >= h) {
                        continue;
                    }
                    int c = atlas.getPixelRGBA(ax, ay);
                    if ((c >>> 24) >= 128 && ground.getPixelRGBA(gx, gy) == c && !erase[gy * w + gx]) {
                        erase[gy * w + gx] = true;
                        count++;
                    }
                }
            }
        }
        if (count == 0) {
            return 0;
        }
        // Each tile: its most common colour among what stays.
        for (int ty = 0; ty < h; ty += TILE) {
            for (int tx = 0; tx < w; tx += TILE) {
                boolean any = false;
                Map<Integer, Integer> colours = new HashMap<>();
                for (int y = ty; y < Math.min(h, ty + TILE); y++) {
                    for (int x = tx; x < Math.min(w, tx + TILE); x++) {
                        if (erase[y * w + x]) {
                            any = true;
                        } else if ((ground.getPixelRGBA(x, y) >>> 24) >= 128) {
                            colours.merge(ground.getPixelRGBA(x, y), 1, Integer::sum);
                        }
                    }
                }
                if (!any || colours.isEmpty()) {
                    continue;
                }
                int fill = colours.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
                for (int y = ty; y < Math.min(h, ty + TILE); y++) {
                    for (int x = tx; x < Math.min(w, tx + TILE); x++) {
                        if (erase[y * w + x]) {
                            ground.setPixelRGBA(x, y, fill);
                        }
                    }
                }
            }
        }
        return count;
    }
}
