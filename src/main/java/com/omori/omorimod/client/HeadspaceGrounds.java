package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.HsMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The Vast Forest's ground pictures as drawn: their files (textures/headspace/&lt;id&gt;.png) without the grass and
 * flowers that now stand up on their own (HsMap things of style 14). Where a ground still shows one exactly as it stands
 * (the hand-painted grounds keep theirs), it is painted over with that tile's own ground colour; the files themselves
 * stay as they are.
 */
public final class HeadspaceGrounds {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TILE = 32;
    private static final Map<Integer, ResourceLocation> MADE = new HashMap<>();

    private HeadspaceGrounds() {
    }

    public static ResourceLocation of(HsMap map) {
        return MADE.computeIfAbsent(map.id, id -> make(map));
    }

    private static ResourceLocation file(int id, String kind) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/" + id + kind + ".png");
    }

    private static ResourceLocation make(HsMap map) {
        ResourceLocation file = file(map.id, "");
        if (map.things.stream().noneMatch(HsMap.Thing::decor)) {
            return file;
        }
        Minecraft mc = Minecraft.getInstance();
        try (InputStream in = mc.getResourceManager().open(file); InputStream atlasIn = mc.getResourceManager().open(file(map.id, "_things"))) {
            NativeImage ground = NativeImage.read(in);
            int erased;
            try (NativeImage atlas = NativeImage.read(atlasIn)) {
                erased = erase(map, ground, atlas);
            }
            if (erased == 0) {
                ground.close();
                return file;
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "headspace_ground/" + map.id);
            mc.getTextureManager().register(id, new DynamicTexture(ground));
            LOGGER.debug("Vast Forest map {}: {} ground pixels of grass and flowers painted over", map.id, erased);
            return id;
        } catch (Exception e) {
            LOGGER.warn("Couldn't clean the ground of map {}", map.id, e);
            return file;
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
