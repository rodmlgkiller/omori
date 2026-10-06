package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsAnchorBlockEntity;
import com.omori.omorimod.headspace.HsMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Draws 16 x 16 tiles of a Vast Forest map from its anchor (see Headspace): OMORI's art, 16 pixels a block. The
 * floor (all but ABOVE ALL) lies at y 1; the forest is raised FOREST_HEIGHT blocks with the whole picture on top and
 * the tiles over it on its sides (OMORI's view from above and in front); the trees' tops (ABOVE ALL) over walkable
 * tiles hang at that height; the small things (trees on their own, rocks, the stump...) stand up on their bottom
 * tile with some depth. FOREST PLAYGROUND's mirror shows whoever stands in front of it; the spider web hangs in
 * PYREFLY FOREST.
 */
public class HeadspaceAnchorRenderer implements BlockEntityRenderer<HsAnchorBlockEntity> {

    public static final float FOREST_HEIGHT = 4;
    /** Pixels a block (OMORI's 32-pixel tiles are 2 blocks). */
    private static final float PX = 16;
    private static final float THING_DEPTH = 4 / PX;
    private static final int T = 32, SIZE = Headspace.CHUNK;

    private static final ResourceLocation MIRROR = OmoriSprites.rl("textures/headspace/dw_mirror.png");
    private static final ResourceLocation WEB = OmoriSprites.rl("textures/headspace/objects_web.png");

    /** Quads to draw with one texture: x, y, z, u, v for each of their 4 corners. */
    private record Part(ResourceLocation texture, float[] data) {
    }

    private static final Map<Long, List<Part>> CHUNKS = new HashMap<>();
    private static final Map<Integer, boolean[]> THING_MASKS = new HashMap<>();

    private static ResourceLocation texture(int id, String kind) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/" + id + "_" + kind + ".png");
    }

    @Override
    public void render(HsAnchorBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = entity.getBlockPos();
        int id = Headspace.mapAt(pos.getX());
        if (id < 0) {
            return;
        }
        HsMap map = Headspace.map(id);
        int cx = (pos.getX() - Headspace.originX(id)) / 2, cy = pos.getZ() / 2;
        List<Part> parts = CHUNKS.computeIfAbsent(((long) id << 40) | ((long) cx << 20) | cy, key -> build(map, cx, cy));
        Matrix4f matrix = pose.last().pose();
        for (Part part : parts) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(part.texture));
            float[] d = part.data;
            for (int i = 0; i < d.length; i += 5) {
                vertex(consumer, pose, matrix, d[i], d[i + 1], d[i + 2], d[i + 3], d[i + 4]);
            }
        }
        if (id == Headspace.PLAYGROUND && inChunk(cx, cy, Headspace.MIRROR_X, Headspace.MIRROR_Y)) {
            drawMirror(pose, buffers, id, cx, cy);
        }
        if (id == WEB_MAP && inChunk(cx, cy, WEB_X, WEB_Y)) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(WEB));
            // $objects_Web: 96 x 64, its first drawing; <SPRITE OFFSET Y: +8>.
            float x0 = 2 * (WEB_X - cx) + 1 - 3, z = 2 * (WEB_Y - cy) + 1 + 0.5F;
            quadXY(consumer, pose, matrix, x0, 1, x0 + 6, 5, z, 0, 0, 96 / 288F, 64 / 256F);
        }
    }

    private static final int WEB_MAP = 152, WEB_X = 11, WEB_Y = 10;

    private static boolean inChunk(int cx, int cy, int x, int y) {
        return x >= cx && x < cx + SIZE && y >= cy && y < cy + SIZE;
    }

    /**
     * DW_MIRROR (12 x 8 drawings of 32 x 64): empty (its first character), or, to whoever stands in front of it, OMORI
     * (the second) turned the way they are (MIRROR_EFFECT, variable 17).
     */
    private static void drawMirror(PoseStack pose, MultiBufferSource buffers, int id, int cx, int cy) {
        Player player = Minecraft.getInstance().player;
        int column = 0, row = 0;
        if (player != null && Headspace.mapAt(player.getX()) == id
                && Mth.floor(Headspace.tileX(id, player.getX())) == Headspace.MIRROR_X
                && Mth.floor(Headspace.tileY(player.getZ())) == Headspace.MIRROR_Y + 1) {
            column = 3 + 1;
            row = switch (Headspace.facing(player.getYRot())) {
                case 4 -> 1;
                case 6 -> 2;
                case 8 -> 3;
                default -> 0;
            };
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(MIRROR));
        float x0 = 2 * (Headspace.MIRROR_X - cx), z = 2 * (Headspace.MIRROR_Y - cy) + 1;
        float u0 = column * 32 / 384F, v0 = row * 64 / 512F;
        quadXY(consumer, pose, pose.last().pose(), x0, 1, x0 + 2, 5, z, u0, v0, u0 + 32 / 384F, v0 + 64 / 512F);
    }

    /** An upright picture facing south (and north) at z, from (x0, y0) to (x1, y1). */
    private static void quadXY(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x0, float y0, float x1, float y1, float z,
                               float u0, float v0, float u1, float v1) {
        vertex(consumer, pose, matrix, x0, y1, z, u0, v0);
        vertex(consumer, pose, matrix, x0, y0, z, u0, v1);
        vertex(consumer, pose, matrix, x1, y0, z, u1, v1);
        vertex(consumer, pose, matrix, x1, y1, z, u1, v0);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, float u, float v) {
        consumer.addVertex(matrix, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    // ---------------------------------------------------------------- building a part of a map, once

    private static final class Quads {
        final List<Float> data = new ArrayList<>();

        void add(float x, float y, float z, float u, float v) {
            data.add(x);
            data.add(y);
            data.add(z);
            data.add(u);
            data.add(v);
        }

        /** A flat quad at height y over x0..x1, z0..z1, its picture u0..u1 (west to east), v0..v1 (north to south). */
        void flat(float x0, float z0, float x1, float z1, float y, float u0, float v0, float u1, float v1) {
            add(x0, y, z0, u0, v0);
            add(x0, y, z1, u0, v1);
            add(x1, y, z1, u1, v1);
            add(x1, y, z0, u1, v0);
        }

        /** An upright quad from (x0, z0) to (x1, z1), y0..y1; the picture's top at y1. */
        void upright(float x0, float z0, float x1, float z1, float y0, float y1, float u0, float v0, float u1, float v1) {
            add(x0, y1, z0, u0, v0);
            add(x0, y0, z0, u0, v1);
            add(x1, y0, z1, u1, v1);
            add(x1, y1, z1, u1, v0);
        }

        boolean isEmpty() {
            return data.isEmpty();
        }

        float[] array() {
            float[] out = new float[data.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = data.get(i);
            }
            return out;
        }
    }

    private static List<Part> build(HsMap map, int cx, int cy) {
        float tw = map.width * T, th = map.height * T;
        Quads low = new Quads(), full = new Quads(), canopy = new Quads(), things = new Quads();
        float top = 1 + FOREST_HEIGHT;
        for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
            for (int tx = cx; tx < Math.min(map.width, cx + SIZE); tx++) {
                float x = 2 * (tx - cx), z = 2 * (ty - cy);
                float u0 = tx * T / tw, u1 = (tx + 1) * T / tw, v0 = ty * T / th, v1 = (ty + 1) * T / th;
                char cell = map.cell(tx, ty);
                if (cell == '#') {
                    full.flat(x, z, x + 2, z + 2, top, u0, v0, u1, v1);
                    // Its sides show the tile and the one over it (in OMORI's picture: what stands there).
                    float sv0 = Math.max(0, ty - 1) * T / th, sv1 = Math.min(map.height, Math.max(0, ty - 1) + 2) * T / th;
                    if (side(map, tx, ty + 1)) full.upright(x, z + 2, x + 2, z + 2, 1, top, u0, sv0, u1, sv1);
                    if (side(map, tx, ty - 1)) full.upright(x, z, x + 2, z, 1, top, u0, sv0, u1, sv1);
                    if (side(map, tx - 1, ty)) full.upright(x, z, x, z + 2, 1, top, u0, sv0, u1, sv1);
                    if (side(map, tx + 1, ty)) full.upright(x + 2, z, x + 2, z + 2, 1, top, u0, sv0, u1, sv1);
                } else {
                    low.flat(x, z, x + 2, z + 2, 1, u0, v0, u1, v1);
                    if (cell == ',' && nextToForest(map, tx, ty)) {
                        canopy.flat(x, z, x + 2, z + 2, top, u0, v0, u1, v1);
                    }
                }
            }
        }
        boolean[] mask = THING_MASKS.computeIfAbsent(map.id, id -> readMask(texture(id, "things"), map.atlasWidth, map.atlasHeight));
        for (HsMap.Thing thing : map.things) {
            int tileX = (thing.left() + thing.w() / 2) / T, tileY = thing.planeZ() / T;
            if (inChunk(cx, cy, tileX, tileY)) {
                addThing(things, mask, map, thing, cx, cy);
            }
        }
        List<Part> parts = new ArrayList<>();
        if (!low.isEmpty()) parts.add(new Part(texture(map.id, "low"), low.array()));
        if (!full.isEmpty()) parts.add(new Part(texture(map.id, "full"), full.array()));
        if (!canopy.isEmpty()) parts.add(new Part(texture(map.id, "canopy"), canopy.array()));
        if (!things.isEmpty()) parts.add(new Part(texture(map.id, "things"), things.array()));
        return parts;
    }

    /** The trees' tops hang over walkable tiles only next to the forest (not as loose bits in the air). */
    private static boolean nextToForest(HsMap map, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (map.cell(x + dx, y + dy) == '#') {
                    return true;
                }
            }
        }
        return false;
    }

    /** A raised tile's side shows where the next tile is walkable (and in the map). */
    private static boolean side(HsMap map, int x, int y) {
        return x >= 0 && y >= 0 && x < map.width && y < map.height && map.cell(x, y) != '#';
    }

    /**
     * A thing standing on its plane: its picture in front and behind, and its pixels' edges between (runs of edges
     * along a row or a column as one quad: each texel keeps its colour).
     */
    private static void addThing(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t, int cx, int cy) {
        float aw = map.atlasWidth, ah = map.atlasHeight;
        float left = t.left() / PX - 2 * cx, z = t.planeZ() / PX - 2 * cy;
        float height = t.h() / PX, front = z + THING_DEPTH / 2, back = z - THING_DEPTH / 2;
        float u0 = t.u() / aw, v0 = t.v() / ah, u1 = (t.u() + t.w()) / aw, v1 = (t.v() + t.h()) / ah;
        quads.upright(left, front, left + t.w() / PX, front, 1, 1 + height, u0, v0, u1, v1);
        quads.upright(left, back, left + t.w() / PX, back, 1, 1 + height, u0, v0, u1, v1);
        // Tops and bottoms of pixels: runs along each row.
        for (int y = 0; y < t.h(); y++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                int x = 0;
                while (x < t.w()) {
                    if (!edge(mask, map, t, x, y, 0, dir)) {
                        x++;
                        continue;
                    }
                    int end = x;
                    while (end + 1 < t.w() && edge(mask, map, t, end + 1, y, 0, dir)) end++;
                    float py = 1 + (t.h() - y - (dir < 0 ? 0 : 1)) / PX;
                    float tu0 = (t.u() + x) / aw, tu1 = (t.u() + end + 1) / aw, tv0 = (t.v() + y + 0.25F) / ah, tv1 = (t.v() + y + 0.75F) / ah;
                    quads.flat(left + x / PX, back, left + (end + 1) / PX, front, py, tu0, tv0, tu1, tv1);
                    x = end + 1;
                }
            }
        }
        // Left and right sides of pixels: runs along each column.
        for (int x = 0; x < t.w(); x++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                int y = 0;
                while (y < t.h()) {
                    if (!edge(mask, map, t, x, y, dir, 0)) {
                        y++;
                        continue;
                    }
                    int end = y;
                    while (end + 1 < t.h() && edge(mask, map, t, x, end + 1, dir, 0)) end++;
                    float px = left + (x + (dir < 0 ? 0 : 1)) / PX;
                    float tu0 = (t.u() + x + 0.25F) / aw, tu1 = (t.u() + x + 0.75F) / aw, tv0 = (t.v() + y) / ah, tv1 = (t.v() + end + 1) / ah;
                    quads.upright(px, back, px, front, 1 + (t.h() - end - 1) / PX, 1 + (t.h() - y) / PX, tu0, tv0, tu1, tv1);
                    y = end + 1;
                }
            }
        }
    }

    /** Whether pixel (x, y) of the thing shows and its neighbour (dx, dy) doesn't. */
    private static boolean edge(boolean[] mask, HsMap map, HsMap.Thing t, int x, int y, int dx, int dy) {
        if (!opaque(mask, map, t, x, y)) {
            return false;
        }
        int nx = x + dx, ny = y + dy;
        return nx < 0 || ny < 0 || nx >= t.w() || ny >= t.h() || !opaque(mask, map, t, nx, ny);
    }

    private static boolean opaque(boolean[] mask, HsMap map, HsMap.Thing t, int x, int y) {
        int ax = t.u() + x, ay = t.v() + y;
        return ax < map.atlasWidth && ay < map.atlasHeight && mask.length > 0 && mask[ay * map.atlasWidth + ax];
    }

    private static boolean[] readMask(ResourceLocation texture, int w, int h) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        boolean[] mask = new boolean[w * h];
        if (resource.isPresent()) {
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < Math.min(h, image.getHeight()); y++) {
                    for (int x = 0; x < Math.min(w, image.getWidth()); x++) {
                        mask[y * w + x] = (image.getPixelRGBA(x, y) >>> 24) >= 128;
                    }
                }
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("Couldn't read {}", texture, e);
            }
        }
        return mask;
    }

    /** Resources reloaded (or another world): built again. */
    public static void forget() {
        CHUNKS.clear();
        THING_MASKS.clear();
    }

    @Override
    public AABB getRenderBoundingBox(HsAnchorBlockEntity entity) {
        BlockPos pos = entity.getBlockPos();
        return new AABB(pos.getX() - 4, 0, pos.getZ() - 4, pos.getX() + 2 * SIZE + 4, 16, pos.getZ() + 2 * SIZE + 4);
    }

    @Override
    public boolean shouldRenderOffScreen(HsAnchorBlockEntity entity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 192;
    }
}
